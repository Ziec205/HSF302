package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.IngredientUnitConversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IngredientUnitConversionRepository extends JpaRepository<IngredientUnitConversion, Integer> {

    List<IngredientUnitConversion> findByIngredientOrderByConversionIdAsc(Ingredient ingredient);

    List<IngredientUnitConversion> findByIngredientAndActiveTrueOrderByUnitNameAsc(Ingredient ingredient);

    boolean existsByIngredientAndUnitNameIgnoreCase(Ingredient ingredient, String unitName);

    boolean existsByIngredientAndUnitNameIgnoreCaseAndConversionIdNot(Ingredient ingredient, String unitName, Integer conversionId);
}
