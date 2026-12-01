package com.smartxerox.order.dto;

import java.time.Instant;
import java.util.UUID;
public record DocumentMetadata(UUID id, String originalName, String mediaType, long fileSize,
                             String sha256, int pageCount, String scanStatus, Instant createdAt) {}
