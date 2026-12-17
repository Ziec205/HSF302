package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.inventory.DishIngredient;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.IngredientUnitConversion;
import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.entity.menu.Dish;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DishIngredientRepository extends JpaRepository<DishIngredient, Integer> {

    List<DishIngredient> findByDishOrderByDishIngredientIdAsc(Dish dish);

    void deleteByDish(Dish dish);

    boolean existsByIngredient(Ingredient ingredient);

    boolean existsByUnit(Unit unit);

    boolean existsByConversion(IngredientUnitConversion conversion);

    @Query("SELECT di.dish.dishId, COUNT(di) FROM DishIngredient di WHERE di.dish.dishId IN :dishIds GROUP BY di.dish.dishId")
    List<Object[]> countByDishIds(@Param("dishIds") Collection<Integer> dishIds);
}
