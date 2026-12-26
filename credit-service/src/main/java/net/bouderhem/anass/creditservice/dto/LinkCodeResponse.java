package net.bouderhem.anass.creditservice.dto;

import java.time.Instant;

public record LinkCodeResponse(String code, Instant expiresAt) {
}
