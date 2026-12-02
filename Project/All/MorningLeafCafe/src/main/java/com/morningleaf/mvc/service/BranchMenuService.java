package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.time.LocalDate;
import java.util.List;

/** What each branch sells and today's quota (F-BM02, BR07, BR09, S7). */
public interface BranchMenuService {

    List<BranchMenuItem> findByBranch(Branch branch);

    /** Menu cards for customers: items and combos orderable at the branch on a day. */
    List<MenuEntryView> buildMenu(Branch branch, LocalDate day);

    MenuEntryView buildItemEntry(Branch branch, MenuItem item, LocalDate day);

    MenuEntryView buildComboEntry(Branch branch, Combo combo, LocalDate day);

    void saveEntry(Branch branch, BranchMenuDTO dto);

    void removeEntry(Branch branch, Integer branchMenuItemId);

    /** Staff and managers switch an item off when it runs out today (F-ST04). */
    void toggleAvailable(Branch branch, Integer branchMenuItemId);

    /** Portions of an item still free today at the branch (quota minus ordered). */
    int remainingQuota(Branch branch, MenuItem item, LocalDate day);

    boolean isSoldAndAvailable(Branch branch, MenuItem item);
}
