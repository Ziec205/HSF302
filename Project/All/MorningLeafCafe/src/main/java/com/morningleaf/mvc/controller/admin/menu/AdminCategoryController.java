package com.morningleaf.mvc.controller.admin.menu;

import com.morningleaf.mvc.dto.menu.request.CategoryDTO;
import com.morningleaf.mvc.entity.menu.CategoryType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.menu.CategoryService;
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

@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {
    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Integer edit,
                       @RequestParam(defaultValue = "false") boolean create, Model model) {
        model.addAttribute("form", edit == null ? new CategoryDTO() : categoryService.toDto(categoryService.getById(edit)));
        model.addAttribute("formOpen", create || edit != null);
        populatePage(model);
        return "admin/menu/categories";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") CategoryDTO form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        form.setCategoryId(null);
        return save(form, result, model, redirect);
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, @Valid @ModelAttribute("form") CategoryDTO form,
                       BindingResult result, Model model, RedirectAttributes redirect) {
        form.setCategoryId(id);
        return save(form, result, model, redirect);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect) {
        categoryService.toggleActive(id);
        redirect.addFlashAttribute("success", "Đã cập nhật trạng thái hiển thị danh mục");
        return "redirect:/admin/categories";
    }

    private String save(CategoryDTO form, BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                categoryService.save(form);
                redirect.addFlashAttribute("success", "Đã lưu danh mục");
                return "redirect:/admin/categories";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("formOpen", true);
        populatePage(model);
        return "admin/menu/categories";
    }

    private void populatePage(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("categoryTypes", CategoryType.values());
    }
}
