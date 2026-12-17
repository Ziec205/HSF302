package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.dto.inventory.request.IngredientConversionDTO;
import com.morningleaf.mvc.dto.inventory.request.IngredientDTO;
import com.morningleaf.mvc.dto.inventory.response.UnitOptionDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.IngredientUnitConversion;
import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.inventory.DishIngredientRepository;
import com.morningleaf.mvc.repository.inventory.IngredientRepository;
import com.morningleaf.mvc.repository.inventory.IngredientUnitConversionRepository;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.inventory.UnitService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class IngredientServiceImpl implements IngredientService {

    private static final int FACTOR_SCALE = 6;

    private final IngredientRepository ingredientRepository;
    private final IngredientUnitConversionRepository conversionRepository;
    private final DishIngredientRepository dishIngredientRepository;
    private final UnitService unitService;

    public IngredientServiceImpl(IngredientRepository ingredientRepository,
                                 IngredientUnitConversionRepository conversionRepository,
                                 DishIngredientRepository dishIngredientRepository,
                                 UnitService unitService) {
        this.ingredientRepository = ingredientRepository;
        this.conversionRepository = conversionRepository;
        this.dishIngredientRepository = dishIngredientRepository;
        this.unitService = unitService;
    }

    @Override
    public List<Ingredient> findAll() {
        return ingredientRepository.findAllByOrderByIngredientIdDesc();
    }

    @Override
    public List<Ingredient> findActive() {
        return ingredientRepository.findByActiveTrueOrderByIngredientNameAsc();
    }

    @Override
    public Ingredient getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Không tìm thấy nguyên liệu");
        }
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nguyên liệu"));
    }

    @Override
    @Transactional
    public Ingredient save(Account admin, IngredientDTO dto) {
        requireAdmin(admin);
        if (dto == null || dto.getIngredientName() == null || dto.getIngredientName().isBlank()
                || dto.getBaseUnitId() == null) {
            throw new BusinessException("Vui lòng nhập tên nguyên liệu và đơn vị gốc");
        }

        Integer id = dto.getIngredientId();
        boolean duplicate = id == null
                ? ingredientRepository.existsByIngredientNameIgnoreCase(dto.getIngredientName())
                : ingredientRepository.existsByIngredientNameIgnoreCaseAndIngredientIdNot(dto.getIngredientName(), id);
        if (duplicate) {
            throw new BusinessException("Tên nguyên liệu đã tồn tại: " + dto.getIngredientName());
        }

        Unit chosenUnit = unitService.getById(dto.getBaseUnitId());
        if (!chosenUnit.isActive()) {
            throw new BusinessException("Đơn vị gốc phải đang hoạt động");
        }

        Ingredient ingredient = id == null ? new Ingredient() : getById(id);
        if (id != null && ingredient.getBaseUnit() != null
                && !Objects.equals(ingredient.getBaseUnit().getUnitId(), chosenUnit.getUnitId())) {
            boolean hasConversions = !conversionRepository.findByIngredientOrderByConversionIdAsc(ingredient).isEmpty();
            boolean inRecipes = dishIngredientRepository.existsByIngredient(ingredient);
            if (hasConversions || inRecipes) {
                throw new BusinessException(
                        "Không thể đổi đơn vị gốc vì nguyên liệu đã có quy đổi đóng gói hoặc công thức món");
            }
        }

        ingredient.setIngredientName(dto.getIngredientName());
        ingredient.setBaseUnit(chosenUnit);
        if (id == null) {
            ingredient.setCreatedBy(admin);
        }
        return ingredientRepository.save(ingredient);
    }

    @Override
    @Transactional
    public void toggleActive(Account admin, Integer ingredientId) {
        requireAdmin(admin);
        Ingredient ingredient = getById(ingredientId);
        ingredient.setActive(!ingredient.isActive());
        ingredientRepository.save(ingredient);
    }

    @Override
    public IngredientDTO toDto(Ingredient ingredient) {
        IngredientDTO dto = new IngredientDTO();
        dto.setIngredientId(ingredient.getIngredientId());
        dto.setIngredientName(ingredient.getIngredientName());
        dto.setBaseUnitId(ingredient.getBaseUnit() == null ? null : ingredient.getBaseUnit().getUnitId());
        return dto;
    }

    @Override
    public List<IngredientUnitConversion> findConversions(Integer ingredientId) {
        Ingredient ingredient = getById(ingredientId);
        return conversionRepository.findByIngredientOrderByConversionIdAsc(ingredient);
    }

    @Override
    public IngredientUnitConversion getConversionById(Integer conversionId) {
        if (conversionId == null) {
            throw new NotFoundException("Không tìm thấy quy đổi đơn vị");
        }
        return conversionRepository.findById(conversionId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy quy đổi đơn vị"));
    }

    @Override
    @Transactional
    public IngredientUnitConversion saveConversion(Account admin, IngredientConversionDTO dto) {
        requireAdmin(admin);
        if (dto == null || dto.getIngredientId() == null || dto.getUnitName() == null || dto.getUnitName().isBlank()
                || dto.getToBaseFactor() == null || dto.getToBaseFactor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Vui lòng nhập nguyên liệu, tên đơn vị đóng gói và hệ số quy đổi lớn hơn 0");
        }
        Ingredient ingredient = getById(dto.getIngredientId());
        Integer id = dto.getConversionId();
        boolean duplicate = id == null
                ? conversionRepository.existsByIngredientAndUnitNameIgnoreCase(ingredient, dto.getUnitName())
                : conversionRepository.existsByIngredientAndUnitNameIgnoreCaseAndConversionIdNot(ingredient, dto.getUnitName(), id);
        if (duplicate) {
            throw new BusinessException("Đơn vị đóng gói '" + dto.getUnitName() + "' đã có cho " + ingredient.getIngredientName());
        }

        IngredientUnitConversion conversion = id == null ? new IngredientUnitConversion() : getConversionById(id);
        if (id != null && !Objects.equals(conversion.getIngredient().getIngredientId(), ingredient.getIngredientId())) {
            throw new BusinessException("Quy đổi không thuộc nguyên liệu này");
        }
        conversion.setIngredient(ingredient);
        conversion.setUnitName(dto.getUnitName());
        conversion.setToBaseFactor(dto.getToBaseFactor().setScale(FACTOR_SCALE, RoundingMode.HALF_UP));
        return conversionRepository.save(conversion);
    }

    @Override
    @Transactional
    public void toggleConversionActive(Account admin, Integer conversionId) {
        requireAdmin(admin);
        IngredientUnitConversion conversion = getConversionById(conversionId);
        conversion.setActive(!conversion.isActive());
        conversionRepository.save(conversion);
    }

    @Override
    public List<UnitOptionDTO> getAllowedUnits(Ingredient ingredient) {
        if (ingredient == null || ingredient.getBaseUnit() == null) {
            return List.of();
        }
        Unit base = ingredient.getBaseUnit();
        List<UnitOptionDTO> options = new ArrayList<>();
        for (var entry : unitService.findReachableFactorsToBase(base).entrySet()) {
            Unit u = entry.getKey();
            options.add(new UnitOptionDTO(
                    "U:" + u.getUnitId(),
                    u.getSymbol() + " (" + u.getUnitName() + ")",
                    entry.getValue(),
                    base.getSymbol(),
                    false));
        }
        for (IngredientUnitConversion c : conversionRepository.findByIngredientAndActiveTrueOrderByUnitNameAsc(ingredient)) {
            options.add(new UnitOptionDTO(
                    "C:" + c.getConversionId(),
                    c.getUnitName() + " (= " + c.getToBaseFactor().stripTrailingZeros().toPlainString() + " " + base.getSymbol() + ")",
                    c.getToBaseFactor(),
                    base.getSymbol(),
                    true));
        }
        return options;
    }

    @Override
    public BigDecimal toBaseQuantity(Ingredient ingredient, BigDecimal quantity,
                                     Unit globalUnit, IngredientUnitConversion conversion) {
        if (ingredient == null || ingredient.getBaseUnit() == null) {
            throw new BusinessException("Vui lòng chọn nguyên liệu");
        }
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Số lượng phải lớn hơn 0");
        }
        if ((globalUnit == null && conversion == null) || (globalUnit != null && conversion != null)) {
            throw new BusinessException("Chọn đơn vị chung hoặc đơn vị đóng gói riêng, không chọn cả hai");
        }
        if (globalUnit != null) {
            return unitService.convert(quantity, globalUnit, ingredient.getBaseUnit());
        }
        if (!Objects.equals(conversion.getIngredient().getIngredientId(), ingredient.getIngredientId())) {
            throw new BusinessException("Đơn vị đóng gói '" + conversion.getUnitName()
                    + "' không thuộc " + ingredient.getIngredientName());
        }
        return quantity.multiply(conversion.getToBaseFactor()).setScale(FACTOR_SCALE, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal convertForIngredient(Ingredient ingredient, BigDecimal quantity, String fromUnitKey, String toUnitKey) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Số lượng không được âm");
        }
        BigDecimal fromFactor = resolveFactor(ingredient, fromUnitKey);
        BigDecimal toFactor = resolveFactor(ingredient, toUnitKey);
        return quantity.multiply(fromFactor).divide(toFactor, FACTOR_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveFactor(Ingredient ingredient, String unitKey) {
        if (unitKey == null || unitKey.isBlank()) {
            throw new BusinessException("Vui lòng chọn đơn vị");
        }
        if (unitKey.startsWith("U:")) {
            Integer unitId = parseId(unitKey.substring(2));
            Unit u = unitService.getById(unitId);
            return unitService.convert(BigDecimal.ONE, u, ingredient.getBaseUnit());
        }
        if (unitKey.startsWith("C:")) {
            Integer convId = parseId(unitKey.substring(2));
            IngredientUnitConversion c = getConversionById(convId);
            if (!Objects.equals(c.getIngredient().getIngredientId(), ingredient.getIngredientId())) {
                throw new BusinessException("Đơn vị đóng gói '" + c.getUnitName() + "' không thuộc " + ingredient.getIngredientName());
            }
            return c.getToBaseFactor();
        }
        throw new BusinessException("Đơn vị không hợp lệ");
    }

    private static Integer parseId(String raw) {
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException ex) {
            throw new BusinessException("Đơn vị không hợp lệ");
        }
    }

    private static void requireAdmin(Account admin) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Chỉ Admin đang hoạt động mới được quản lý nguyên liệu");
        }
    }
}
