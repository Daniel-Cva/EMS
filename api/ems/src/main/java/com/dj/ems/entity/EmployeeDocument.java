package com.dj.ems.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "employee_documents")
public class EmployeeDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private long employeeId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "doc_type", nullable = false, length = 30)
    private DocumentType docType;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_name", nullable = false, length = 100)
    private String storedFileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "verified", nullable = false)
    private boolean verified;

    @Column(name = "verified_by", length = 50)
    private String verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "uploaded_by", nullable = false, length = 50)
    private String uploadedBy;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    protected EmployeeDocument() {}

    public EmployeeDocument(long employeeId, DocumentType docType, String originalFileName,
                            String storedFileName, String contentType, long fileSize,
                            String uploadedBy, LocalDateTime uploadedAt) {
        this.employeeId = employeeId;
        this.docType = docType;
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public void verify(String actor, LocalDateTime now) {
        verified = true;
        verifiedBy = actor;
        verifiedAt = now;
    }

    public Long id() { return id; }
    public DocumentType docType() { return docType; }
    public String originalFileName() { return originalFileName; }
    public String storedFileName() { return storedFileName; }
    public String contentType() { return contentType; }
    public long fileSize() { return fileSize; }
    public boolean verified() { return verified; }
    public String verifiedBy() { return verifiedBy; }
    public LocalDateTime verifiedAt() { return verifiedAt; }
    public String uploadedBy() { return uploadedBy; }
    public LocalDateTime uploadedAt() { return uploadedAt; }
}
