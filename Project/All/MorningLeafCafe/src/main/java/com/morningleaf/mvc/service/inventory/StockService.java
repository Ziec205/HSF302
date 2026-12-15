package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.StockChangeDTO;
import com.morningleaf.mvc.dto.inventory.StockMovementViewDTO;
import com.morningleaf.mvc.dto.inventory.StockRowDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;

import java.math.BigDecimal;
import java.util.List;

public interface StockService {
    /** Every active ingredient (0 if the branch has none) plus inactive ones the branch still holds. */
    List<StockRowDTO> findStock(Branch branch);

    StockRowDTO findStockRow(Branch branch, Integer ingredientId);

    /** Latest 20 changes of the branch, or latest 50 of one ingredient when ingredientId is not null. */
    List<StockMovementViewDTO> findHistory(Branch branch, Integer ingredientId);

    void recordChange(Account manager, StockChangeDTO form);

    /** minQuantity is in the ingredient's base unit; 0 turns the low-stock warning off. */
    void updateMinQuantity(Account manager, Integer ingredientId, BigDecimal minQuantity);
}
