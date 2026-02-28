package com.cook.servers.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.cook.servers.dto.ingredient.IngredientResponse;
import com.cook.servers.dto.ingredient.IngredientUpsertRequest;
import com.cook.servers.service.IngredientService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingredients")
@RequiredArgsConstructor
public class IngredientController {

    private final IngredientService ingredientService;

    @GetMapping
    public List<IngredientResponse> listIngredients() {
        return ingredientService.listByUser(currentUserId());
    }

    @PostMapping
    public IngredientResponse createIngredient(@Valid @RequestBody IngredientUpsertRequest request) {
        return ingredientService.create(currentUserId(), request);
    }

    @PutMapping("/{id}")
    public IngredientResponse updateIngredient(
            @PathVariable("id") Long id,
            @Valid @RequestBody IngredientUpsertRequest request) {
        return ingredientService.update(currentUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    public void deleteIngredient(@PathVariable("id") Long id) {
        ingredientService.delete(currentUserId(), id);
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }
}
