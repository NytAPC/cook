package com.cook.servers.dto.ai;

import java.util.List;

public record RecipeResponse(List<RecipeItem> items) {

    public record RecipeItem(
            String title,
            String description,
            List<String> ingredients,
            List<String> steps
    ) {}
}
