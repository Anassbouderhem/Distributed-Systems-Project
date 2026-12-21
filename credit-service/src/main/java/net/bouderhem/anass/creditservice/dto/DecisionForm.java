package net.bouderhem.anass.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionForm(
        @NotNull Boolean accepted,
        @NotBlank @Size(max = 250) String reason) {
}