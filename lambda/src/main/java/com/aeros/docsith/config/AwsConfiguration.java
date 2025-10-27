package com.aeros.docsith.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.jboss.logging.Logger;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * AWS services configuration and CDI producers.
 */
@ApplicationScoped
public class AwsConfiguration {

    private static final Logger LOGGER = Logger.getLogger(AwsConfiguration.class);
    private static final String AWS_REGION = System.getenv().getOrDefault("AWS_REGION", "us-east-1");

    @Produces
    @ApplicationScoped
    public S3Client s3Client() {
        LOGGER.info("Creating S3Client for region: " + AWS_REGION);
        return S3Client.builder()
                .region(Region.of(AWS_REGION))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Produces
    @ApplicationScoped
    public S3Presigner s3Presigner() {
        LOGGER.info("Creating S3Presigner for region: " + AWS_REGION);
        return S3Presigner.builder()
                .region(Region.of(AWS_REGION))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Produces
    @ApplicationScoped
    public DynamoDbClient dynamoDbClient() {
        LOGGER.info("Creating DynamoDbClient for region: " + AWS_REGION);
        return DynamoDbClient.builder()
                .region(Region.of(AWS_REGION))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
