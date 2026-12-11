package com.dj.ems.service;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.dj.ems.dto.DocumentResponse;
import com.dj.ems.entity.DocumentType;
import com.dj.ems.entity.EmployeeDocument;
import com.dj.ems.repository.EmployeeDocumentRepository;
import com.dj.ems.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentService {
    private static final Logger LOG = LoggerFactory.getLogger(DocumentService.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final String ENTITY_TYPE = "DOCUMENT";

    private final EmployeeRepository employees;
    private final EmployeeDocumentRepository documents;
    private final AuditService audit;
    private final Clock clock;
    private final Path directory;

    public DocumentService(EmployeeRepository employees, EmployeeDocumentRepository documents, AuditService audit,
                           Clock clock, @Value("${ems.documents.upload-directory}") String directory) {
        this.employees = employees;
        this.documents = documents;
        this.audit = audit;
        this.clock = clock;
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(long employeeId) {
        if (!employees.existsByIdAndDeletedFalse(employeeId)) {
            throw employeeNotFound();
        }
        return documents.findByEmployeeIdOrderByUploadedAtDescIdDesc(employeeId)
                .stream().map(this::response).toList();
    }

    @Transactional
    public DocumentResponse upload(long employeeId, MultipartFile file, DocumentType docType, String actor, String ip) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a nonempty file");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "File must be 5 MB or smaller");
        }
        String originalName = originalName(file.getOriginalFilename());
        FileType type = FileType.fromName(originalName);
        if (!type.contentType.equalsIgnoreCase(file.getContentType())) {
            throw invalidType();
        }

        String storedName = UUID.randomUUID().toString();
        Path destination = storedPath(storedName);
        try (var input = new BufferedInputStream(file.getInputStream())) {
            input.mark(type.signature.length);
            byte[] header = input.readNBytes(type.signature.length);
            if (!Arrays.equals(header, type.signature)) {
                throw invalidType();
            }
            input.reset();

            employees.findActiveForUpdate(employeeId).orElseThrow(this::employeeNotFound);
            Files.createDirectories(directory);
            try (var output = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            removeFile(destination);
                        }
                    }
                });
                input.transferTo(output);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not store employee document", exception);
        }

        EmployeeDocument document = documents.save(new EmployeeDocument(employeeId, docType, originalName, storedName,
                type.contentType, file.getSize(), actor, LocalDateTime.now(clock)));
        audit.record("DOC_UPLOAD", ENTITY_TYPE, document.id(), actor, ip, List.of("docType", "fileSize"));
        return response(document);
    }

    @Transactional(readOnly = true)
    public Download download(long id) {
        EmployeeDocument document = documents.findActiveById(id).orElseThrow(this::documentNotFound);
        try {
            var content = new InputStreamResource(Files.newInputStream(
                    storedPath(document.storedFileName()), LinkOption.NOFOLLOW_LINKS));
            return new Download(document.originalFileName(), document.contentType(), document.fileSize(), content);
        } catch (NoSuchFileException exception) {
            throw documentNotFound();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read stored document", exception);
        }
    }

    @Transactional
    public DocumentResponse verify(long id, String actor, String ip) {
        EmployeeDocument document = documents.findActiveForUpdate(id).orElseThrow(this::documentNotFound);
        if (!document.verified()) {
            document.verify(actor, LocalDateTime.now(clock));
            audit.record("DOC_VERIFY", ENTITY_TYPE, id, actor, ip, List.of("verified", "verifiedBy", "verifiedAt"));
        }
        return response(document);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long id, String actor, String ip) {
        EmployeeDocument document = documents.findActiveForUpdate(id).orElseThrow(this::documentNotFound);
        Path path = storedPath(document.storedFileName());
        documents.delete(document);
        audit.record("DOC_DELETE", ENTITY_TYPE, id, actor, ip, List.of());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                removeFile(path);
            }
        });
    }

    private Path storedPath(String storedName) {
        return directory.resolve(UUID.fromString(storedName).toString());
    }

    private void removeFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            LOG.error("Could not remove stored document file {}", path.getFileName(), exception);
        }
    }

    private String originalName(String value) {
        if (value == null) {
            throw invalidType();
        }
        int separator = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        String name = value.substring(separator + 1).strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 255
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid document file name");
        }
        return name;
    }

    private DocumentResponse response(EmployeeDocument document) {
        return new DocumentResponse(document.id(), document.docType(), document.originalFileName(),
                document.contentType(), document.fileSize(), document.verified(), document.verifiedBy(),
                document.verifiedAt(), document.uploadedBy(), document.uploadedAt());
    }

    private ResponseStatusException employeeNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found");
    }

    private ResponseStatusException documentNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
    }

    private static ResponseStatusException invalidType() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Upload a PDF, PNG, or JPEG file");
    }

    public record Download(String filename, String contentType, long fileSize, InputStreamResource content) {}

    private enum FileType {
        PDF("application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46, 0x2d}),
        PNG("image/png", new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a}),
        JPEG("image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});

        private final String contentType;
        private final byte[] signature;

        FileType(String contentType, byte[] signature) {
            this.contentType = contentType;
            this.signature = signature;
        }

        static FileType fromName(String name) {
            int dot = name.lastIndexOf('.');
            String extension = dot > 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
            return switch (extension) {
                case "pdf" -> PDF;
                case "png" -> PNG;
                case "jpg", "jpeg" -> JPEG;
                default -> throw invalidType();
            };
        }
    }
}
