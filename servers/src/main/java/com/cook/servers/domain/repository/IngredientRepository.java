package com.cook.servers.domain.repository;

import com.cook.servers.domain.entity.Ingredient;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    List<Ingredient> findAllByUserIdOrderByExpireDateAsc(Long userId);

    Optional<Ingredient> findByIdAndUserId(Long id, Long userId);

    List<Ingredient> findTop50ByUserIdOrderByExpireDateAsc(Long userId);
}
