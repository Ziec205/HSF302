package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.DishRecipeFormDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.inventory.DishIngredient;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Manages per-dish ingredient recipes (how much of each ingredient one portion of a dish consumes). */
public interface DishRecipeService {

    List<DishIngredient> findByDish(Integer dishId);

    Map<Integer, Long> countByDishIds(Collection<Integer> dishIds);

    DishRecipeFormDTO toForm(Integer dishId);

    List<DishIngredient> saveRecipe(Account admin, Integer dishId, DishRecipeFormDTO form);
}
