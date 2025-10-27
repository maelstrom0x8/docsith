package com.aeros;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import software.amazon.awscdk.Duration;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.apigateway.Cors;
import software.amazon.awscdk.services.apigateway.CorsOptions;
import software.amazon.awscdk.services.apigateway.LambdaRestApi;
import software.amazon.awscdk.services.dynamodb.Attribute;
import software.amazon.awscdk.services.dynamodb.AttributeType;
import software.amazon.awscdk.services.dynamodb.BillingMode;
import software.amazon.awscdk.services.dynamodb.ProjectionType;
import software.amazon.awscdk.services.dynamodb.Table;
import software.amazon.awscdk.services.iam.Effect;
import software.amazon.awscdk.services.iam.PolicyStatement;
import software.amazon.awscdk.services.lambda.Code;
import software.amazon.awscdk.services.lambda.Function;
import software.amazon.awscdk.services.lambda.Runtime;
import software.amazon.awscdk.services.s3.Bucket;
import software.amazon.awscdk.services.s3.BucketNotification;
import software.amazon.awscdk.services.s3.EventType;
import software.amazon.awscdk.services.s3.NotificationKeyFilter;
import software.amazon.awscdk.services.s3.notifications.LambdaDestination;
import software.constructs.Construct;

public class CDKStack extends Stack {

  public CDKStack(final Construct scope, final String id, final StackProps props) {
    super(scope, id, props);

    String asset = System.getenv("FUNCTION_ASSET");
    if (asset == null || asset.isEmpty()) {
      asset = "../lambda/target/docsith-runner.jar";
    }

    // Create S3 bucket for document storage
    Bucket documentsBucket = Bucket.Builder.create(this, "DocumentsBucket")
        .bucketName("docsith-documents-" + this.getAccount())
        .versioned(false)
        .removalPolicy(RemovalPolicy.DESTROY)
        .cors(Arrays.asList(
            software.amazon.awscdk.services.s3.CorsRule.builder()
                .allowedMethods(Arrays.asList(
                    software.amazon.awscdk.services.s3.HttpMethods.GET,
                    software.amazon.awscdk.services.s3.HttpMethods.POST,
                    software.amazon.awscdk.services.s3.HttpMethods.PUT,
                    software.amazon.awscdk.services.s3.HttpMethods.DELETE,
                    software.amazon.awscdk.services.s3.HttpMethods.HEAD))
                .allowedOrigins(Arrays.asList("*"))
                .allowedHeaders(Arrays.asList("*"))
                .maxAge(3000)
                .build()))
        .build();

    Table documentsTable = Table.Builder.create(this, "DocumentsTable")
        .tableName("DocumentMetadata")
        .partitionKey(Attribute.builder()
            .name("documentId")
            .type(AttributeType.STRING)
            .build())
        .removalPolicy(RemovalPolicy.DESTROY)
        .build();

    Map<String, String> environment = new HashMap<>();
    environment.put("DOCUMENTS_TABLE_NAME", documentsTable.getTableName());
    environment.put("S3_BUCKET_NAME", documentsBucket.getBucketName());

    String geminiApiKey = (String) this.getNode().tryGetContext("geminiApiKey");
    String ocrSpaceApiKey = (String) this.getNode().tryGetContext("ocrSpaceApiKey");

    if (geminiApiKey == null) {
      geminiApiKey = System.getenv("GEMINI_API_KEY");
    }
    if (ocrSpaceApiKey == null) {
      ocrSpaceApiKey = System.getenv("OCRSPACE_API_KEY");
    }

    if (geminiApiKey != null) {
      environment.put("GEMINI_API_KEY", geminiApiKey);
    }
    if (ocrSpaceApiKey != null) {
      environment.put("OCRSPACE_API_KEY", ocrSpaceApiKey);
    }

    Function docsithFunction = Function.Builder.create(this, "DocsithFunction")
        .code(Code.fromAsset(asset))
        .functionName("docsith-processor")
        .memorySize(1024)
        .timeout(Duration.minutes(5))
        .handler("io.quarkus.amazon.lambda.runtime.QuarkusStreamHandler::handleRequest")
        .runtime(Runtime.JAVA_21)
        .environment(environment)
        .build();

    documentsBucket.grantReadWrite(docsithFunction);
    documentsTable.grantReadWriteData(docsithFunction);

    docsithFunction.addToRolePolicy(PolicyStatement.Builder.create()
        .effect(Effect.ALLOW)
        .actions(Arrays.asList("s3:PutObject", "s3:GetObject"))
        .resources(Arrays.asList(documentsBucket.getBucketArn() + "/*"))
        .build());


    LambdaRestApi api = LambdaRestApi.Builder.create(this, "DocsithApi")
        .handler(docsithFunction)
        .restApiName("Docsith API")
        .description("API for Docsith document processing")
        .defaultCorsPreflightOptions(CorsOptions.builder()
            .allowOrigins(Arrays.asList("*"))
            .allowMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"))
            .allowHeaders(
                Arrays.asList("Content-Type", "Authorization", "X-Amz-Date", "X-Api-Key", "X-Amz-Security-Token"))
            .build())
        .build();

    documentsBucket.addEventNotification(
        EventType.OBJECT_CREATED,
        new LambdaDestination(docsithFunction),
        NotificationKeyFilter.builder()
            .prefix("uploads/")
            .build());


    software.amazon.awscdk.CfnOutput.Builder.create(this, "ApiUrl")
        .description("API Gateway URL")
        .value(api.getUrl())
        .build();

    software.amazon.awscdk.CfnOutput.Builder.create(this, "BucketName")
        .description("S3 Bucket Name")
        .value(documentsBucket.getBucketName())
        .build();

    software.amazon.awscdk.CfnOutput.Builder.create(this, "TableName")
        .description("DynamoDB Table Name")
        .value(documentsTable.getTableName())
        .build();

    software.amazon.awscdk.CfnOutput.Builder.create(this, "FunctionName")
        .description("Lambda Function Name")
        .value(docsithFunction.getFunctionName())
        .build();
  }
}
