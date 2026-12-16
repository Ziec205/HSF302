package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.BranchMenuDTO;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import java.time.LocalDate;
import java.util.List;

/** What each branch sells and today's quota (F-BM02, BR07, BR09, S7). */
public interface BranchMenuService {

    List<BranchDish> findByBranch(Branch branch);

    List<Dish> findAddableDishes(Branch branch);

    /** Menu cards for customers: items and combos orderable at the branch on a day. */
    List<MenuEntryView> buildMenu(Branch branch, LocalDate day);

    MenuEntryView buildDishEntry(Branch branch, Dish dish, LocalDate day);

    MenuEntryView buildComboEntry(Branch branch, Combo combo, LocalDate day);

    Dish getCatalogueDish(Integer dishId);

    Combo getActiveCombo(Integer comboId);

    void saveEntry(Branch branch, BranchMenuDTO dto);

    void removeEntry(Branch branch, Integer branchDishId);

    /** Staff and managers switch an item off when it runs out today (F-ST04). */
    void toggleAvailable(Branch branch, Integer branchDishId);

    /** Portions of an item still free today at the branch (quota minus ordered). */
    int remainingQuota(Branch branch, Dish dish, LocalDate day);

    boolean isSoldAndAvailable(Branch branch, Dish dish);
}
