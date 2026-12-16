package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.ComboDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.BranchDish;
import java.util.List;

/** Combos are per branch: a Manager only manages combos of the branch he runs (BR08, F-BM05). */
public interface ComboService {

    List<Combo> findByBranch(Branch branch);

    List<Combo> findActiveByBranch(Branch branch);

    Combo getById(Integer id);

    /** Throws BusinessException when the combo is not in the manager's branch. */
    Combo getForManager(Account manager, Integer comboId);

    /** Dishes in the combo must be sold by the manager's branch. */
    Combo save(Account manager, ComboDTO dto);

    void toggleActive(Account manager, Integer comboId);

    ComboDTO toDto(Combo combo);

    /** Empty form with one line per dish the branch sells. */
    ComboDTO newForm(Branch branch);

    /** Available dishes for a branch, used to render the manager's combo form. */
    List<BranchDish> findAvailableDishes(Branch branch);
}
