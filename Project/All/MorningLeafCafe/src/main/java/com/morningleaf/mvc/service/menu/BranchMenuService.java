package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.BranchMenuDTO;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import java.time.LocalDate;
import java.util.List;

public interface BranchMenuService {

    List<BranchDish> findByBranch(Branch branch);

    List<Dish> findAddableDishes(Branch branch);

    
    List<MenuEntryView> buildMenu(Branch branch, LocalDate day);

    MenuEntryView buildDishEntry(Branch branch, Dish dish, LocalDate day);

    MenuEntryView buildComboEntry(Branch branch, Combo combo, LocalDate day);

    Dish getCatalogueDish(Integer dishId);

    Combo getActiveCombo(Integer comboId);

    void saveEntry(Branch branch, BranchMenuDTO dto);

    void removeEntry(Branch branch, Integer branchDishId);

    
    void toggleAvailable(Branch branch, Integer branchDishId);

    
    int remainingQuota(Branch branch, Dish dish, LocalDate day);

    boolean isSoldAndAvailable(Branch branch, Dish dish);
}
