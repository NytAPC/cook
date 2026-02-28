package com.cook.servers.service;

import com.cook.servers.common.BizException;
import com.cook.servers.domain.entity.Ingredient;
import com.cook.servers.domain.repository.IngredientRepository;
import com.cook.servers.dto.ingredient.IngredientResponse;
import com.cook.servers.dto.ingredient.IngredientUpsertRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IngredientService {

    private final IngredientRepository ingredientRepository;

    public List<IngredientResponse> listByUser(Long userId) {
        return ingredientRepository.findAllByUserIdOrderByExpireDateAsc(userId).stream()
                .map(IngredientService::toResponse)
                .toList();
    }

    @Transactional
    public IngredientResponse create(Long userId, IngredientUpsertRequest request) {
        Ingredient ingredient = new Ingredient();
        ingredient.setUserId(userId);
        applyUpsertFields(ingredient, request);
        ingredientRepository.save(ingredient);
        return toResponse(ingredient);
    }

    @Transactional
    public IngredientResponse update(Long userId, Long ingredientId, IngredientUpsertRequest request) {
        Ingredient ingredient = ingredientRepository.findByIdAndUserId(ingredientId, userId)
                .orElseThrow(() -> new BizException("ingredient not found"));
        applyUpsertFields(ingredient, request);
        ingredientRepository.save(ingredient);
        return toResponse(ingredient);
    }

    @Transactional
    public void delete(Long userId, Long ingredientId) {
        Ingredient ingredient = ingredientRepository.findByIdAndUserId(ingredientId, userId)
                .orElseThrow(() -> new BizException("ingredient not found"));
        ingredientRepository.delete(ingredient);
    }

    private void applyUpsertFields(Ingredient ingredient, IngredientUpsertRequest request) {
        ingredient.setName(request.name().trim());
        ingredient.setQuantity(request.quantity());
        ingredient.setUnit(request.unit().trim());
        ingredient.setExpireDate(request.expireDate());
        ingredient.setNote(request.note() == null ? "" : request.note().trim());
    }

    private static IngredientResponse toResponse(Ingredient ingredient) {
        return new IngredientResponse(
                ingredient.getId(),
                ingredient.getName(),
                ingredient.getQuantity(),
                ingredient.getUnit(),
                ingredient.getExpireDate(),
                ingredient.getNote(),
                ingredient.getCreatedAt(),
                ingredient.getUpdatedAt()
        );
    }
}
