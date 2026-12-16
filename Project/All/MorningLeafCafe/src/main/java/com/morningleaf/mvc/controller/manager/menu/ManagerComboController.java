package com.morningleaf.mvc.controller.manager.menu;

import com.morningleaf.mvc.dto.menu.request.ComboDTO;
import com.morningleaf.mvc.dto.menu.request.ComboLineDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.menu.ComboService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/combos")
public class ManagerComboController {
    private final ComboService combos;
    private final AccountService accounts;

    public ManagerComboController(ComboService combos, AccountService accounts) {
        this.combos = combos; this.accounts = accounts;
    }
    @GetMapping
    public String list(Principal principal, Model model) {
        Account manager = accounts.getByUsername(principal.getName());
        model.addAttribute("branch", manager.getBranch());
        model.addAttribute("combos", manager.getBranch() == null ? List.of() : combos.findByBranch(manager.getBranch()));
        return "manager/menu/combos";
    }
    @GetMapping("/new")
    public String create(Principal principal, Model model) {
        Account manager = accounts.getByUsername(principal.getName());
        if (manager.getBranch() == null) return "redirect:/manager/combos";
        return formPage(manager, combos.newForm(manager.getBranch()), model);
    }
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, Principal principal, Model model) {
        Account manager = accounts.getByUsername(principal.getName());
        return formPage(manager, combos.toDto(combos.getForManager(manager, id)), model);
    }
    @PostMapping({"/new", "/{id}/edit"})
    public String save(@PathVariable(required = false) Integer id, @Valid @ModelAttribute("form") ComboDTO form,
                       BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        Account manager = accounts.getByUsername(principal.getName());
        form.setComboId(id);
        if (!result.hasErrors()) {
            try {
                combos.save(manager, form);
                redirect.addFlashAttribute("success", "Combo saved successfully.");
                return "redirect:/manager/combos";
            } catch (BusinessException ex) { model.addAttribute("error", ex.getMessage()); }
        } else model.addAttribute("error", "Please correct the highlighted fields.");
        return formPage(manager, form, model);
    }
    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        combos.toggleActive(accounts.getByUsername(principal.getName()), id);
        redirect.addFlashAttribute("success", "Combo visibility updated.");
        return "redirect:/manager/combos";
    }
    private String formPage(Account manager, ComboDTO form, Model model) {
        if (manager.getBranch() == null) throw new BusinessException("You are not assigned to a branch.");
        Map<Integer, Integer> quantities = new HashMap<>();
        if (form.getLines() != null) for (ComboLineDTO line : form.getLines()) if (line != null) quantities.put(line.getDishId(), line.getQuantity());
        List<BranchDish> dishes = combos.findAvailableDishes(manager.getBranch());
        Set<Integer> availableIds = new HashSet<>();
        for (BranchDish item : dishes) availableIds.add(item.getDish().getDishId());
        if (quantities.entrySet().stream().anyMatch(entry -> entry.getValue() > 0 && !availableIds.contains(entry.getKey())))
            model.addAttribute("unavailableWarning", "Some previously selected dishes are no longer available. Review the selection before saving.");
        List<ComboLineDTO> lines = new ArrayList<>();
        for (BranchDish item : dishes) { ComboLineDTO line = new ComboLineDTO(); line.setDishId(item.getDish().getDishId()); line.setQuantity(quantities.getOrDefault(line.getDishId(), 0)); lines.add(line); }
        form.setLines(lines);
        model.addAttribute("form", form); model.addAttribute("dishes", dishes); model.addAttribute("branch", manager.getBranch());
        return "manager/menu/combo-form";
    }
}
