package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.StockChangeDTO;
import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.inventory.response.StockMovementViewDTO;
import com.morningleaf.mvc.dto.inventory.response.StockRowDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface StockService {

    List<StockRowDTO> findStock(Branch branch);

    StockRowDTO findStockRow(Branch branch, Integer ingredientId);


    List<StockMovementViewDTO> findHistory(Branch branch, Integer ingredientId);


    List<Map<String, Object>> findAffectedDishes(Branch branch, Integer ingredientId);


    List<Map<String, Object>> findFutureIngredientDemand(Branch branch);

    void recordChange(Account manager, StockChangeDTO form);


    void updateMinQuantity(Account manager, Integer ingredientId, BigDecimal minQuantity);

    /** Ingredients the dishes need (recipe x portions) next to the branch stock. Short ones come first. */
    List<IngredientNeedDTO> findIngredientNeeds(Branch branch, Map<Dish, Integer> portions);

    /** Recipe x portions of the whole order (dishes and the dishes inside combos), added into portions. */
    void addOrderPortions(Order order, Map<Dish, Integer> portions);

    /**
     * New order for today: the branch must have the ingredients for it, on top of today's orders
     * that are accepted but have not taken their stock yet. Orders for later days are not checked.
     */
    void checkStockForNewOrder(Order order);

    /** Takes the recipe ingredients of the whole order out of the branch stock (ORDER_USE). Fails when stock is short. */
    void useForOrder(Order order);

    /** Gives back what useForOrder took (ORDER_RETURN). Does nothing when the order never took stock. */
    void returnForOrder(Order order);
}
