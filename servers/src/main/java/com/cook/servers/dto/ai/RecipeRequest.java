package com.cook.servers.dto.ai;

import jakarta.validation.constraints.Size;

public record RecipeRequest(
        @Size(max = 300, message = "style length must be <= 300")
        String style
) {}
