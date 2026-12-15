package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Integer> {
    List<StockMovement> findTop20ByBranchOrderByMovementIdDesc(Branch branch);

    List<StockMovement> findTop50ByBranchAndIngredientOrderByMovementIdDesc(Branch branch, Ingredient ingredient);
}
