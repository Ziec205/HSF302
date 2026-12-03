package com.morningleaf.mvc.repository.menu;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComboRepository extends JpaRepository<Combo, Integer> {

    /** A Manager only sees and edits combos of his own branch. */
    List<Combo> findByBranchOrderByComboNameAsc(Branch branch);

    List<Combo> findByBranchAndActiveTrueOrderByComboNameAsc(Branch branch);

    boolean existsByBranchAndComboName(Branch branch, String comboName);

    boolean existsByBranchAndComboNameAndComboIdNot(Branch branch, String comboName, Integer comboId);

    @Query("select count(cd) > 0 from ComboDish cd where cd.dish = :dish")
    boolean isDishUsedInCombo(@Param("dish") Dish dish);

    @Query("select count(cd) > 0 from ComboDish cd where cd.dish = :dish and cd.combo.branch = :branch and cd.combo.active = true")
    boolean isDishUsedInActiveCombo(@Param("dish") Dish dish, @Param("branch") Branch branch);
}
