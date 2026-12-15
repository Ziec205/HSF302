package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.inventory.BranchIngredient;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BranchIngredientRepository extends JpaRepository<BranchIngredient, Integer> {
    List<BranchIngredient> findByBranch(Branch branch);

    Optional<BranchIngredient> findByBranchAndIngredient(Branch branch, Ingredient ingredient);

    /** Locks the stock row so two changes (or two orders) cannot both read the old quantity. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select bi from BranchIngredient bi where bi.branch = :branch and bi.ingredient = :ingredient")
    Optional<BranchIngredient> findForUpdate(@Param("branch") Branch branch, @Param("ingredient") Ingredient ingredient);
}
