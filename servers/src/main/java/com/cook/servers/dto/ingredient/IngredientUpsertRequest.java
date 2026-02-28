package com.cook.servers.dto.ingredient;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record IngredientUpsertRequest(
        @NotBlank(message = "name must not be blank")
        @Size(max = 80, message = "name length must be <= 80")
        String name,
        @NotNull(message = "quantity must not be null")
        @DecimalMin(value = "0.0", inclusive = false, message = "quantity must be > 0")
        BigDecimal quantity,
        @NotBlank(message = "unit must not be blank")
        @Size(max = 16, message = "unit length must be <= 16")
        String unit,
        @NotNull(message = "expireDate must not be null")
        LocalDate expireDate,
        @Size(max = 300, message = "note length must be <= 300")
        String note
) {}
