package com.morningleaf.mvc.controller.admin.menu;

import com.morningleaf.mvc.dto.inventory.request.DishRecipeFormDTO;
import com.morningleaf.mvc.dto.inventory.response.UnitOptionDTO;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.inventory.DishRecipeService;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.menu.DishService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/dishes/{id}/recipe")
public class AdminDishRecipeController {

    private final DishService dishService;
    private final DishRecipeService dishRecipeService;
    private final IngredientService ingredientService;
    private final AccountService accountService;

    public AdminDishRecipeController(DishService dishService,
                                     DishRecipeService dishRecipeService,
                                     IngredientService ingredientService,
                                     AccountService accountService) {
        this.dishService = dishService;
        this.dishRecipeService = dishRecipeService;
        this.ingredientService = ingredientService;
        this.accountService = accountService;
    }

    @GetMapping
    public String page(@PathVariable Integer id, Model model) {
        Dish dish = dishService.getById(id);
        model.addAttribute("form", dishRecipeService.toForm(id));
        populate(model, dish);
        return "admin/menu/dish-recipe";
    }

    @PostMapping
    public String save(@PathVariable Integer id,
                       @ModelAttribute("form") DishRecipeFormDTO form,
                       Principal principal, Model model, RedirectAttributes redirect) {
        Dish dish = dishService.getById(id);
        try {
            dishRecipeService.saveRecipe(accountService.getByUsername(principal.getName()), id, form);
            redirect.addFlashAttribute("success", "Đã cập nhật công thức của món " + dish.getDishName() + ".");
            return "redirect:/admin/dishes/" + id + "/recipe";
        } catch (BusinessException | NotFoundException ex) {
            model.addAttribute("error", ex.getMessage());
            populate(model, dish);
            return "admin/menu/dish-recipe";
        }
    }

    private void populate(Model model, Dish dish) {
        List<Ingredient> allIngredients = ingredientService.findAll();
        Map<Integer, List<UnitOptionDTO>> unitOptionsByIngredient = new LinkedHashMap<>();
        for (Ingredient ing : allIngredients) {
            unitOptionsByIngredient.put(ing.getIngredientId(), ingredientService.getAllowedUnits(ing));
        }
        model.addAttribute("dish", dish);
        model.addAttribute("ingredients", allIngredients);
        model.addAttribute("unitOptionsByIngredient", unitOptionsByIngredient);
        model.addAttribute("savedLines", dishRecipeService.findByDish(dish.getDishId()));
    }
}
