package com.dj.ems.dto;

import java.time.LocalDateTime;

import com.dj.ems.entity.DocumentType;

public record DocumentResponse(Long id, DocumentType docType, String originalFileName, String contentType,
                               long fileSize, boolean verified, String verifiedBy, LocalDateTime verifiedAt,
                               String uploadedBy, LocalDateTime uploadedAt) {}
