package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.ComboDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.BranchDish;
import java.util.List;

public interface ComboService {

    List<Combo> findByBranch(Branch branch);

    List<Combo> findActiveByBranch(Branch branch);

    Combo getById(Integer id);

    
    Combo getForManager(Account manager, Integer comboId);

    
    Combo save(Account manager, ComboDTO dto);

    void toggleActive(Account manager, Integer comboId);

    ComboDTO toDto(Combo combo);

    
    ComboDTO newForm(Branch branch);

    
    List<BranchDish> findAvailableDishes(Branch branch);
}
