package com.github.yildizmy.dto.response;

import lombok.Builder;

import java.util.UUID;

@Builder
public record CommandResponse(Long id, UUID referenceNumber, boolean replayed) {
}
