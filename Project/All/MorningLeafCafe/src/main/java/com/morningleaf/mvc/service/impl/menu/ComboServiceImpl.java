package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.dto.menu.request.ComboDTO;
import com.morningleaf.mvc.dto.menu.request.ComboLineDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.*;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.service.menu.ComboService;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ComboServiceImpl implements ComboService {
    private final ComboRepository combos;
    private final BranchDishRepository branchDishes;

    public ComboServiceImpl(ComboRepository combos, BranchDishRepository branchDishes) {
        this.combos = combos;
        this.branchDishes = branchDishes;
    }

    public List<Combo> findByBranch(Branch branch) {
        return combos.findByBranchOrderByComboNameAsc(branch).stream()
                .sorted(Comparator.comparing(Combo::getComboId).reversed()).toList();
    }
    public List<Combo> findActiveByBranch(Branch branch) { return combos.findByBranchAndActiveTrueOrderByComboNameAsc(branch); }
    public Combo getById(Integer id) { return combos.findById(id).orElseThrow(() -> new BusinessException("Combo not found.")); }
    public Combo getForManager(Account manager, Integer id) {
        Branch branch = managerBranch(manager);
        Combo combo = getById(id);
        if (!Objects.equals(branch.getBranchId(), combo.getBranch().getBranchId())) throw new BusinessException("You cannot manage another branch's combo.");
        return combo;
    }

    @Transactional
    public Combo save(Account manager, ComboDTO dto) {
        Branch branch = managerBranch(manager);
        if (dto == null || dto.getComboName() == null || dto.getComboName().isBlank() || dto.getComboName().length() > 100)
            throw new BusinessException("Enter a valid combo name.");
        if (dto.getComboPrice() == null || dto.getComboPrice().signum() <= 0 || dto.getComboPrice().scale() > 2 || dto.getComboPrice().compareTo(new BigDecimal("99999999.99")) > 0)
            throw new BusinessException("Enter a valid combo price greater than zero.");
        if (!dto.isDateRangeValid()) throw new BusinessException("End date must not be before start date.");
        if ((dto.getDescription() != null && dto.getDescription().length() > 500) || (dto.getImageUrl() != null && dto.getImageUrl().length() > 500))
            throw new BusinessException("Description or image URL is too long.");
        Combo combo = dto.getComboId() == null ? new Combo() : getForManager(manager, dto.getComboId());
        boolean duplicate = dto.getComboId() == null ? combos.existsByBranchAndComboName(branch, dto.getComboName())
                : combos.existsByBranchAndComboNameAndComboIdNot(branch, dto.getComboName(), dto.getComboId());
        if (duplicate) throw new BusinessException("A combo with this name already exists in your branch.");
        Map<Integer, BranchDish> available = new HashMap<>();
        for (BranchDish item : findAvailableDishes(branch)) available.put(item.getDish().getDishId(), item);
        List<ComboDish> selected = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        BigDecimal original = BigDecimal.ZERO;
        int portions = 0;
        if (dto.getLines() != null) for (ComboLineDTO line : dto.getLines()) {
            if (line == null || line.getQuantity() < 0 || line.getQuantity() > 10) throw new BusinessException("Each quantity must be between 0 and 10.");
            if (line.getQuantity() == 0) continue;
            BranchDish item = available.get(line.getDishId());
            if (item == null || !ids.add(line.getDishId())) throw new BusinessException("Select each available branch dish only once.");
            portions += line.getQuantity();
            original = original.add(item.getDish().getPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
            ComboDish entry = new ComboDish(); entry.setCombo(combo); entry.setDish(item.getDish()); entry.setQuantity(line.getQuantity()); selected.add(entry);
        }
        if (portions < 2) throw new BusinessException("A combo must contain at least two portions.");
        if (dto.getComboPrice().compareTo(original) >= 0) throw new BusinessException("Combo price must be lower than the original price.");
        if (combo.getComboId() == null) { combo.setBranch(branch); combo.setCreatedBy(manager); }
        combo.setComboName(dto.getComboName()); combo.setDescription(dto.getDescription()); combo.setImageUrl(dto.getImageUrl());
        combo.setComboPrice(dto.getComboPrice()); combo.setStartDate(dto.getStartDate()); combo.setEndDate(dto.getEndDate());
        if (combo.getComboId() == null) combo.setActive(true);
        // Flush removed rows before inserting replacements to satisfy the unique combo/dish constraint.
        if (combo.getComboId() != null) { combo.getItems().clear(); combos.flush(); }
        combo.getItems().addAll(selected);
        return combos.save(combo);
    }

    @Transactional
    public void toggleActive(Account manager, Integer id) { Combo combo = getForManager(manager, id); combo.setActive(!combo.isActive()); }

    public ComboDTO toDto(Combo combo) {
        ComboDTO dto = new ComboDTO(); dto.setComboId(combo.getComboId()); dto.setComboName(combo.getComboName());
        dto.setDescription(combo.getDescription()); dto.setComboPrice(combo.getComboPrice()); dto.setImageUrl(combo.getImageUrl());
        dto.setStartDate(combo.getStartDate()); dto.setEndDate(combo.getEndDate()); dto.setActive(combo.isActive());
        for (ComboDish item : combo.getItems()) { ComboLineDTO line = new ComboLineDTO(); line.setDishId(item.getDish().getDishId()); line.setQuantity(item.getQuantity()); dto.getLines().add(line); }
        return dto;
    }
    public ComboDTO newForm(Branch branch) {
        ComboDTO dto = new ComboDTO();
        if (branch != null) for (BranchDish item : findAvailableDishes(branch)) { ComboLineDTO line = new ComboLineDTO(); line.setDishId(item.getDish().getDishId()); dto.getLines().add(line); }
        return dto;
    }
    public List<BranchDish> findAvailableDishes(Branch branch) {
        return branchDishes.findByBranchOrderByDishDishNameAsc(branch).stream()
                .filter(item -> item.isAvailable() && item.getDish().isActive() && item.getDish().getCategory().isActive()).toList();
    }
    private Branch managerBranch(Account manager) {
        if (manager == null || manager.getRole() != Role.MANAGER || manager.isLocked() || manager.getBranch() == null)
            throw new BusinessException("An active manager assigned to a branch is required.");
        return manager.getBranch();
    }
}
