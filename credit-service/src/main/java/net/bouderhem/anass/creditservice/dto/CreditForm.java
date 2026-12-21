package net.bouderhem.anass.creditservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreditForm(
        @NotNull @DecimalMin("1000") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2)
        BigDecimal amount,
        @NotNull @Min(6) @Max(360)
        Integer durationMonths) {
}