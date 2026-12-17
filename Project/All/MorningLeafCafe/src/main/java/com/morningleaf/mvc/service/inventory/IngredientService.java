package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.IngredientConversionDTO;
import com.morningleaf.mvc.dto.inventory.request.IngredientDTO;
import com.morningleaf.mvc.dto.inventory.response.UnitOptionDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.IngredientUnitConversion;
import com.morningleaf.mvc.entity.inventory.Unit;

import java.math.BigDecimal;
import java.util.List;

public interface IngredientService {

    List<Ingredient> findAll();

    List<Ingredient> findActive();

    Ingredient getById(Integer id);

    Ingredient save(Account admin, IngredientDTO dto);

    void toggleActive(Account admin, Integer ingredientId);

    IngredientDTO toDto(Ingredient ingredient);

    List<IngredientUnitConversion> findConversions(Integer ingredientId);

    IngredientUnitConversion getConversionById(Integer conversionId);

    IngredientUnitConversion saveConversion(Account admin, IngredientConversionDTO dto);

    void toggleConversionActive(Account admin, Integer conversionId);

    
    List<UnitOptionDTO> getAllowedUnits(Ingredient ingredient);

    
    BigDecimal toBaseQuantity(Ingredient ingredient, BigDecimal quantity, Unit globalUnit, IngredientUnitConversion conversion);

    
    BigDecimal convertForIngredient(Ingredient ingredient, BigDecimal quantity, String fromUnitKey, String toUnitKey);
}
