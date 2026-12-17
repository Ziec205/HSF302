package com.morningleaf.mvc.controller.admin.inventory;

import com.morningleaf.mvc.dto.inventory.request.IngredientConversionDTO;
import com.morningleaf.mvc.dto.inventory.request.IngredientDTO;
import com.morningleaf.mvc.dto.inventory.request.UnitDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.entity.inventory.UnitType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.inventory.UnitService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin/ingredients")
public class AdminIngredientController {

    private final IngredientService ingredientService;
    private final UnitService unitService;
    private final AccountService accountService;

    public AdminIngredientController(IngredientService ingredientService,
                                     UnitService unitService,
                                     AccountService accountService) {
        this.ingredientService = ingredientService;
        this.unitService = unitService;
        this.accountService = accountService;
    }

    @GetMapping
    public String page(@RequestParam(defaultValue = "ingredients") String tab,
                       @RequestParam(defaultValue = "false") boolean create,
                       @RequestParam(required = false) Integer edit,
                       @RequestParam(required = false) Integer conversions,
                       Model model) {
        String activeTab = "units".equalsIgnoreCase(tab) ? "units" : "ingredients";
        populateCommon(model, activeTab);

        if ("units".equals(activeTab)) {
            Unit editingUnit = edit == null ? null : unitService.getById(edit);
            model.addAttribute("unitForm", editingUnit == null ? new UnitDTO() : unitService.toDto(editingUnit));
            model.addAttribute("unitDialogOpen", create || edit != null);
            model.addAttribute("ingredientForm", new IngredientDTO());
            model.addAttribute("ingredientDialogOpen", false);
        } else {
            Ingredient editingIng = edit == null ? null : ingredientService.getById(edit);
            model.addAttribute("ingredientForm", editingIng == null ? new IngredientDTO() : ingredientService.toDto(editingIng));
            model.addAttribute("ingredientDialogOpen", create || edit != null);
            model.addAttribute("unitForm", new UnitDTO());
            model.addAttribute("unitDialogOpen", false);
        }

        if (conversions != null) {
            Ingredient target = ingredientService.getById(conversions);
            IngredientConversionDTO convDto = new IngredientConversionDTO();
            convDto.setIngredientId(target.getIngredientId());
            model.addAttribute("conversionTarget", target);
            model.addAttribute("conversionsList", ingredientService.findConversions(target.getIngredientId()));
            model.addAttribute("conversionForm", convDto);
            model.addAttribute("conversionDialogOpen", true);
        } else {
            model.addAttribute("conversionForm", new IngredientConversionDTO());
            model.addAttribute("conversionDialogOpen", false);
        }

        return "admin/inventory/ingredients";
    }

    @PostMapping("/new")
    public String createIngredient(@Valid @ModelAttribute("ingredientForm") IngredientDTO form,
                                   BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setIngredientId(null);
        return saveIngredient(form, result, principal, model, redirect);
    }

    @PostMapping("/{id}/edit")
    public String editIngredient(@PathVariable Integer id,
                                 @Valid @ModelAttribute("ingredientForm") IngredientDTO form,
                                 BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setIngredientId(id);
        return saveIngredient(form, result, principal, model, redirect);
    }

    @PostMapping("/{id}/toggle")
    public String toggleIngredient(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            ingredientService.toggleActive(admin(principal), id);
            redirect.addFlashAttribute("success", "Đã cập nhật trạng thái nguyên liệu.");
        } catch (BusinessException | NotFoundException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/ingredients?tab=ingredients";
    }

    @PostMapping("/{id}/conversions/new")
    public String addConversion(@PathVariable Integer id,
                                @Valid @ModelAttribute("conversionForm") IngredientConversionDTO form,
                                BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setIngredientId(id);
        form.setConversionId(null);
        if (!result.hasErrors()) {
            try {
                ingredientService.saveConversion(admin(principal), form);
                redirect.addFlashAttribute("success", "Đã thêm đơn vị đóng gói.");
                return "redirect:/admin/ingredients?tab=ingredients&conversions=" + id;
            } catch (BusinessException | NotFoundException ex) {
                model.addAttribute("conversionError", ex.getMessage());
            }
        }
        populateCommon(model, "ingredients");
        Ingredient target = ingredientService.getById(id);
        model.addAttribute("ingredientForm", new IngredientDTO());
        model.addAttribute("ingredientDialogOpen", false);
        model.addAttribute("unitForm", new UnitDTO());
        model.addAttribute("unitDialogOpen", false);
        model.addAttribute("conversionTarget", target);
        model.addAttribute("conversionsList", ingredientService.findConversions(id));
        model.addAttribute("conversionDialogOpen", true);
        return "admin/inventory/ingredients";
    }

    @PostMapping("/{id}/conversions/{conversionId}/toggle")
    public String toggleConversion(@PathVariable Integer id, @PathVariable Integer conversionId,
                                   Principal principal, RedirectAttributes redirect) {
        try {
            ingredientService.toggleConversionActive(admin(principal), conversionId);
            redirect.addFlashAttribute("success", "Đã cập nhật trạng thái đơn vị đóng gói.");
        } catch (BusinessException | NotFoundException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/ingredients?tab=ingredients&conversions=" + id;
    }

    @PostMapping("/units/new")
    public String createUnit(@Valid @ModelAttribute("unitForm") UnitDTO form,
                             BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setUnitId(null);
        return saveUnit(form, result, principal, model, redirect);
    }

    @PostMapping("/units/{id}/edit")
    public String editUnit(@PathVariable Integer id,
                           @Valid @ModelAttribute("unitForm") UnitDTO form,
                           BindingResult result, Principal principal, Model model, RedirectAttributes redirect) {
        form.setUnitId(id);
        return saveUnit(form, result, principal, model, redirect);
    }

    @PostMapping("/units/{id}/toggle")
    public String toggleUnit(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            unitService.toggleActive(admin(principal), id);
            redirect.addFlashAttribute("success", "Đã cập nhật trạng thái đơn vị.");
        } catch (BusinessException | NotFoundException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/ingredients?tab=units";
    }

    private String saveIngredient(IngredientDTO form, BindingResult result, Principal principal,
                                  Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                ingredientService.save(admin(principal), form);
                redirect.addFlashAttribute("success", "Đã lưu nguyên liệu.");
                return "redirect:/admin/ingredients?tab=ingredients";
            } catch (BusinessException | NotFoundException ex) {
                model.addAttribute("ingredientError", ex.getMessage());
            }
        }
        populateCommon(model, "ingredients");
        model.addAttribute("ingredientDialogOpen", true);
        model.addAttribute("unitForm", new UnitDTO());
        model.addAttribute("unitDialogOpen", false);
        model.addAttribute("conversionForm", new IngredientConversionDTO());
        model.addAttribute("conversionDialogOpen", false);
        return "admin/inventory/ingredients";
    }

    private String saveUnit(UnitDTO form, BindingResult result, Principal principal,
                            Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                unitService.save(admin(principal), form);
                redirect.addFlashAttribute("success", "Đã lưu đơn vị.");
                return "redirect:/admin/ingredients?tab=units";
            } catch (BusinessException | NotFoundException ex) {
                model.addAttribute("unitError", ex.getMessage());
            }
        }
        populateCommon(model, "units");
        model.addAttribute("unitDialogOpen", true);
        model.addAttribute("ingredientForm", new IngredientDTO());
        model.addAttribute("ingredientDialogOpen", false);
        model.addAttribute("conversionForm", new IngredientConversionDTO());
        model.addAttribute("conversionDialogOpen", false);
        return "admin/inventory/ingredients";
    }

    private void populateCommon(Model model, String activeTab) {
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("ingredients", ingredientService.findAll());
        model.addAttribute("units", unitService.findAll());
        model.addAttribute("activeUnits", unitService.findActive());
        model.addAttribute("unitTypes", UnitType.values());
        model.addAttribute("unitConversionLabels", unitService.findConversionLabelsByUnit());
    }

    private Account admin(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
