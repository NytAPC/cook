package com.cook.servers.dto.ingredient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record IngredientResponse(
        Long id,
        String name,
        BigDecimal quantity,
        String unit,
        LocalDate expireDate,
        String note,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
