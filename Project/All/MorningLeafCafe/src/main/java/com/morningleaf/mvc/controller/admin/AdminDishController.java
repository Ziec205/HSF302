package com.morningleaf.mvc.controller.admin;

import com.morningleaf.mvc.dto.menu.DishDTO;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.menu.CategoryService;
import com.morningleaf.mvc.service.menu.DishService;
import jakarta.validation.Valid;
import java.util.Comparator;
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

@Controller
@RequestMapping("/admin/dishes")
public class AdminDishController {
    private final DishService dishService;
    private final CategoryService categoryService;

    public AdminDishController(DishService dishService, CategoryService categoryService) {
        this.dishService = dishService;
        this.categoryService = categoryService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Integer categoryId,
                       @RequestParam(required = false) Integer edit,
                       @RequestParam(defaultValue = "false") boolean create, Model model) {
        model.addAttribute("form", edit == null ? new DishDTO() : dishService.toDto(dishService.getById(edit)));
        model.addAttribute("formOpen", create || edit != null);
        populatePage(model, categoryId);
        return "admin/dishes";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") DishDTO form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        form.setDishId(null);
        form.setThumbnailUrl(null);
        form.setActive(true);
        return save(form, result, model, redirect);
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, @Valid @ModelAttribute("form") DishDTO form,
                       BindingResult result, Model model, RedirectAttributes redirect) {
        Dish existing = dishService.getById(id);
        form.setDishId(id);
        form.setThumbnailUrl(existing.getThumbnailUrl());
        form.setActive(existing.isActive());
        return save(form, result, model, redirect);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect) {
        dishService.toggleActive(id);
        redirect.addFlashAttribute("success", "Dish visibility updated.");
        return "redirect:/admin/dishes";
    }

    private String save(DishDTO form, BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                dishService.save(form);
                redirect.addFlashAttribute("success", "Dish saved successfully.");
                return "redirect:/admin/dishes";
            } catch (BusinessException | NotFoundException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("formOpen", true);
        populatePage(model, null);
        return "admin/dishes";
    }

    private void populatePage(Model model, Integer categoryId) {
        var dishes = dishService.findAll().stream()
                .filter(dish -> categoryId == null || categoryId.equals(dish.getCategory().getCategoryId()))
                .sorted(Comparator.comparing(Dish::getDishId).reversed())
                .toList();
        model.addAttribute("dishes", dishes);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("selectedCategory", categoryId);
    }
}
