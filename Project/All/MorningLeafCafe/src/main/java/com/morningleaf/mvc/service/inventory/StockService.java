package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.StockChangeDTO;
import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.inventory.response.StockMovementViewDTO;
import com.morningleaf.mvc.dto.inventory.response.StockRowDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Dish;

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
}
