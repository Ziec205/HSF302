package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.dto.inventory.request.DishRecipeFormDTO;
import com.morningleaf.mvc.dto.inventory.request.DishRecipeLineDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.inventory.DishIngredient;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.IngredientUnitConversion;
import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.inventory.DishIngredientRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.service.inventory.DishRecipeService;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.inventory.UnitService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DishRecipeServiceImpl implements DishRecipeService {

    private final DishRepository dishRepository;
    private final DishIngredientRepository dishIngredientRepository;
    private final IngredientService ingredientService;
    private final UnitService unitService;

    public DishRecipeServiceImpl(DishRepository dishRepository,
                                 DishIngredientRepository dishIngredientRepository,
                                 IngredientService ingredientService,
                                 UnitService unitService) {
        this.dishRepository = dishRepository;
        this.dishIngredientRepository = dishIngredientRepository;
        this.ingredientService = ingredientService;
        this.unitService = unitService;
    }

    @Override
    public List<DishIngredient> findByDish(Integer dishId) {
        Dish dish = getDish(dishId);
        return dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(dish);
    }

    @Override
    public Map<Integer, Long> countByDishIds(Collection<Integer> dishIds) {
        Map<Integer, Long> counts = new HashMap<>();
        if (dishIds == null || dishIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : dishIngredientRepository.countByDishIds(dishIds)) {
            counts.put((Integer) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Override
    public DishRecipeFormDTO toForm(Integer dishId) {
        DishRecipeFormDTO form = new DishRecipeFormDTO();
        List<DishRecipeLineDTO> lines = new ArrayList<>();
        for (DishIngredient item : findByDish(dishId)) {
            DishRecipeLineDTO line = new DishRecipeLineDTO();
            line.setIngredientId(item.getIngredient().getIngredientId());
            line.setQuantity(item.getQuantity().stripTrailingZeros());
            line.setUnitKey(item.getUnitKey());
            lines.add(line);
        }
        form.setLines(lines);
        return form;
    }

    @Override
    @Transactional
    public List<DishIngredient> saveRecipe(Account admin, Integer dishId, DishRecipeFormDTO form) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Chỉ Admin đang hoạt động mới được quản lý công thức món");
        }
        Dish dish = getDish(dishId);
        List<DishRecipeLineDTO> rawLines = form == null ? List.of() : form.getLines();

        Set<Integer> seenIngredients = new HashSet<>();
        List<DishIngredient> toSave = new ArrayList<>();

        for (DishRecipeLineDTO line : rawLines) {
            if (line == null || (line.getIngredientId() == null && line.getQuantity() == null
                    && (line.getUnitKey() == null || line.getUnitKey().isBlank()))) {
                continue;
            }
            if (line.getIngredientId() == null) {
                throw new BusinessException("Vui lòng chọn nguyên liệu cho mọi dòng công thức");
            }
            if (!seenIngredients.add(line.getIngredientId())) {
                throw new BusinessException("Mỗi nguyên liệu chỉ xuất hiện một lần trong công thức");
            }
            if (line.getQuantity() == null || line.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Lượng nguyên liệu phải lớn hơn 0");
            }
            if (line.getUnitKey() == null || line.getUnitKey().isBlank()) {
                throw new BusinessException("Vui lòng chọn đơn vị cho mọi dòng công thức");
            }

            Ingredient ingredient = ingredientService.getById(line.getIngredientId());
            Unit globalUnit = null;
            IngredientUnitConversion conversion = null;

            String key = line.getUnitKey().trim();
            if (key.startsWith("U:")) {
                globalUnit = unitService.getById(parseId(key.substring(2)));
            } else if (key.startsWith("C:")) {
                conversion = ingredientService.getConversionById(parseId(key.substring(2)));
            } else {
                throw new BusinessException("Đơn vị không hợp lệ cho " + ingredient.getIngredientName());
            }

            BigDecimal qty = line.getQuantity().setScale(3, RoundingMode.HALF_UP);
            BigDecimal baseQty = ingredientService.toBaseQuantity(ingredient, qty, globalUnit, conversion);

            DishIngredient entity = new DishIngredient();
            entity.setDish(dish);
            entity.setIngredient(ingredient);
            entity.setQuantity(qty);
            entity.setUnit(globalUnit);
            entity.setConversion(conversion);
            entity.setBaseQuantity(baseQty);
            toSave.add(entity);
        }

        dishIngredientRepository.deleteByDish(dish);
        dishIngredientRepository.flush();
        return dishIngredientRepository.saveAll(toSave);
    }

    private Dish getDish(Integer dishId) {
        if (dishId == null) {
            throw new NotFoundException("Không tìm thấy món");
        }
        return dishRepository.findById(dishId).orElseThrow(() -> new NotFoundException("Không tìm thấy món"));
    }

    private static Integer parseId(String raw) {
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException ex) {
            throw new BusinessException("Đơn vị không hợp lệ");
        }
    }
}
