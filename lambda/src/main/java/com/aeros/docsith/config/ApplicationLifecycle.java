package com.aeros.docsith.config;

import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.model.FieldDefinition;
import com.aeros.docsith.model.FieldRequirement;
import com.aeros.docsith.model.FieldType;
import com.aeros.docsith.model.ValidationRules;
import com.aeros.docsith.service.DocumentTypeRegistry;

import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.logging.Logger;

/**
 * Application lifecycle management for initializing system components.
 */
@ApplicationScoped
public class ApplicationLifecycle {

    private static final Logger LOGGER = Logger.getLogger(ApplicationLifecycle.class.getName());
    
    private final DocumentTypeRegistry documentTypeRegistry;
    
    @Inject
    public ApplicationLifecycle(DocumentTypeRegistry documentTypeRegistry) {
        this.documentTypeRegistry = documentTypeRegistry;
    }
    
    /**
     * This method is called when the application starts.
     */
    void onStart(@Observes StartupEvent event) {
        LOGGER.info("Starting Docsith application");
        
        // Register predefined document types
        initializeDocumentTypes();
    }
    
    /**
     * This method is called when the application stops.
     */
    void onStop(@Observes ShutdownEvent event) {
        LOGGER.info("Stopping Docsith application");
    }
    
    /**
     * Initialize predefined document types.
     */
    private void initializeDocumentTypes() {
        LOGGER.info("Initializing predefined document types");
        
        // Register invoice document type
        documentTypeRegistry.RegisterDocumentType(createInvoiceDocumentType());
        
        // Register resume document type
        documentTypeRegistry.RegisterDocumentType(createResumeDocumentType());
    }
    
    /**
     * Create an invoice document type definition.
     */
    private DocumentType createInvoiceDocumentType() {
        List<FieldDefinition> fields = new ArrayList<>();
        
        fields.add(new FieldDefinition(
                "InvoiceNumber",
                FieldType.TEXT,
                FieldRequirement.REQUIRED,
                new HashSet<>(Arrays.asList("Invoice Number", "Invoice #", "Invoice ID")),
                new ValidationRules("^[A-Za-z0-9\\-]{3,20}$", 3, 20, null, null, null)
        ));
        
        fields.add(new FieldDefinition(
                "InvoiceDate",
                FieldType.DATE,
                FieldRequirement.REQUIRED,
                new HashSet<>(Arrays.asList("Date", "Invoice Date", "Issue Date")),
                new ValidationRules(null, null, null, null, null, "yyyy-MM-dd")
        ));
        
        fields.add(new FieldDefinition(
                "DueDate",
                FieldType.DATE,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Due Date", "Payment Due")),
                new ValidationRules(null, null, null, null, null, "yyyy-MM-dd")
        ));
        
        fields.add(new FieldDefinition(
                "TotalAmount",
                FieldType.CURRENCY,
                FieldRequirement.REQUIRED,
                new HashSet<>(Arrays.asList("Total", "Amount", "Total Amount", "Invoice Total")),
                new ValidationRules(null, null, null, 0.0, null, null)
        ));
        
        fields.add(new FieldDefinition(
                "VendorName",
                FieldType.ORGANIZATION,
                FieldRequirement.REQUIRED,
                new HashSet<>(Arrays.asList("Vendor", "Supplier", "Company", "From")),
                null
        ));
        
        fields.add(new FieldDefinition(
                "CustomerName",
                FieldType.TEXT,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Customer", "Client", "Billed To", "To")),
                null
        ));
        
        return new DocumentType(
                "invoice",
                "Invoice",
                "A document requesting payment for goods or services",
                fields
        );
    }
    
    /**
     * Create a resume document type definition.
     */
    private DocumentType createResumeDocumentType() {
        List<FieldDefinition> fields = new ArrayList<>();
        
        fields.add(new FieldDefinition(
                "FullName",
                FieldType.PERSON_NAME,
                FieldRequirement.REQUIRED,
                new HashSet<>(Arrays.asList("Name", "Full Name")),
                null
        ));
        
        fields.add(new FieldDefinition(
                "Email",
                FieldType.EMAIL,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Email Address", "Email")),
                new ValidationRules("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", null, null, null, null, null)
        ));
        
        fields.add(new FieldDefinition(
                "Phone",
                FieldType.PHONE,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Phone Number", "Tel", "Telephone")),
                null
        ));
        
        fields.add(new FieldDefinition(
                "Experience",
                FieldType.TEXT,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Work Experience", "Professional Experience")),
                null
        ));
        
        // Education
        fields.add(new FieldDefinition(
                "Education",
                FieldType.TEXT,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Education", "Academic Background", "Qualifications")),
                null
        ));
        
        fields.add(new FieldDefinition(
                "Skills",
                FieldType.TEXT,
                FieldRequirement.EXPECTED,
                new HashSet<>(Arrays.asList("Skills", "Technical Skills", "Competencies")),
                null
        ));
        
        return new DocumentType(
                "resume",
                "Resume/CV",
                "A document summarizing a person's education, skills and work experience",
                fields
        );
    }
}
