package com.dj.ems.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;

import com.dj.ems.dto.DocumentResponse;
import com.dj.ems.entity.DocumentType;
import com.dj.ems.service.DocumentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearerAuth")
class DocumentController {
    private final DocumentService documents;

    DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping(path = "/employees/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@PathVariable long id, @RequestPart MultipartFile file,
                                    @RequestParam DocumentType docType, Principal actor, HttpServletRequest http) {
        return documents.upload(id, file, docType, actor.getName(), http.getRemoteAddr());
    }

    @GetMapping("/employees/{id}/documents")
    public List<DocumentResponse> list(@PathVariable long id) {
        return documents.list(id);
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable long id) {
        DocumentService.Download document = documents.download(id);
        String attachment = ContentDisposition.attachment()
                .filename(document.filename(), StandardCharsets.UTF_8).build().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment)
                .contentLength(document.fileSize())
                .contentType(MediaType.parseMediaType(document.contentType()))
                .body(document.content());
    }

    @PatchMapping("/documents/{id}/verify")
    public DocumentResponse verify(@PathVariable long id, Principal actor, HttpServletRequest http) {
        return documents.verify(id, actor.getName(), http.getRemoteAddr());
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, Principal actor, HttpServletRequest http) {
        documents.delete(id, actor.getName(), http.getRemoteAddr());
    }
}
