package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.Unit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IngredientRepository extends JpaRepository<Ingredient, Integer> {

    List<Ingredient> findAllByOrderByIngredientIdDesc();

    List<Ingredient> findByActiveTrueOrderByIngredientNameAsc();

    boolean existsByIngredientNameIgnoreCase(String ingredientName);

    boolean existsByIngredientNameIgnoreCaseAndIngredientIdNot(String ingredientName, Integer ingredientId);

    boolean existsByBaseUnitAndActiveTrue(Unit baseUnit);

    boolean existsByBaseUnit(Unit baseUnit);
}
