package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.menu.request.BranchMenuDTO;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.inventory.BranchIngredient;
import com.morningleaf.mvc.entity.inventory.DishIngredient;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.inventory.BranchIngredientRepository;
import com.morningleaf.mvc.repository.inventory.DishIngredientRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class BranchMenuServiceImpl implements BranchMenuService {

    private static final int MIN_DAILY_QUOTA = 0;
    private static final int MAX_DAILY_QUOTA = 1000;
    private static final String COMBO_GROUP = "COMBO";
    private static final Set<OrderStatus> QUOTA_USING_STATUSES = EnumSet.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.PREPARING,
            OrderStatus.READY,
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.COMPLETED,
            OrderStatus.DELIVERED);

    private final BranchDishRepository branchDishRepository;
    private final ComboRepository comboRepository;
    private final OrderRepository orderRepository;
    private final DishRepository dishRepository;
    private final DishIngredientRepository dishIngredientRepository;
    private final BranchIngredientRepository branchIngredientRepository;
    private final AppSettings appSettings;

    public BranchMenuServiceImpl(BranchDishRepository branchDishRepository, ComboRepository comboRepository,
                                 OrderRepository orderRepository, DishRepository dishRepository,
                                 DishIngredientRepository dishIngredientRepository,
                                 BranchIngredientRepository branchIngredientRepository,
                                 AppSettings appSettings) {
        this.branchDishRepository = branchDishRepository;
        this.comboRepository = comboRepository;
        this.orderRepository = orderRepository;
        this.dishRepository = dishRepository;
        this.dishIngredientRepository = dishIngredientRepository;
        this.branchIngredientRepository = branchIngredientRepository;
        this.appSettings = appSettings;
    }

    @Override
    public List<BranchDish> findByBranch(Branch branch) {
        requireBranch(branch);
        return branchDishRepository.findByBranchOrderByDishDishNameAsc(branch);
    }

    @Override
    public List<MenuEntryView> buildMenu(Branch branch, LocalDate day) {
        requireBranch(branch);
        LocalDate menuDay = checkMenuDay(day);
        List<MenuEntryView> menu = new ArrayList<>();

        //A paused or closed branch takes no new orders, so it has nothing to order.
        if (!branch.isOpen()) {
            return menu;
        }

        for (BranchDish branchDish : branchDishRepository.findByBranchOrderByDishDishNameAsc(branch)) {
            if (isOnCatalogue(branchDish.getDish())) {
                menu.add(toDishEntry(branch, branchDish.getDish(), branchDish, menuDay));
            }
        }

        for (Combo combo : comboRepository.findByBranchAndActiveTrueOrderByComboNameAsc(branch)) {
            if (combo.isOrderableOn(menuDay)) {
                menu.add(buildComboEntry(branch, combo, menuDay));
            }
        }
        return menu;
    }

    @Override
    public MenuEntryView buildDishEntry(Branch branch, Dish dish, LocalDate day) {
        requireBranch(branch);
        if (dish == null) {
            throw new BusinessException("Vui lòng chọn món.");
        }
        LocalDate menuDay = checkMenuDay(day);

        //null when the branch does not sell this dish: the card is still shown, but cannot be ordered.
        BranchDish branchDish = branchDishRepository.findByBranchAndDish(branch, dish).orElse(null);
        return toDishEntry(branch, dish, branchDish, menuDay);
    }

    @Override
    public MenuEntryView buildComboEntry(Branch branch, Combo combo, LocalDate day) {
        requireBranch(branch);
        if (combo == null) {
            throw new BusinessException("Vui lòng chọn combo.");
        }
        LocalDate menuDay = checkMenuDay(day);

        MenuEntryView entry = new MenuEntryView();
        entry.setType(CartLine.Type.COMBO);
        entry.setId(combo.getComboId());
        entry.setName(combo.getComboName());

        entry.setDescription(combo.getDescription());
        entry.setImageUrl(combo.getImageUrl());

        entry.setGroup(COMBO_GROUP);
        entry.setCategoryName("Combo");
        entry.setPrice(combo.getComboPrice());

        entry.setOriginalPrice(combo.getOriginalPrice());

        List<String> includes = new ArrayList<>();
        for (ComboDish item : combo.getItems()) {
            includes.add(item.getQuantity() + " x " + item.getDish().getDishName());
        }
        entry.setIncludes(includes);

        int remaining = 0;

        if (isSameBranch(combo.getBranch(), branch) && branch.isOpen() && combo.isOrderableOn(menuDay)) {
            remaining = countRemainingCombos(branch, combo, menuDay);
        }
        entry.setRemaining(remaining);
        entry.setAvailable(remaining > 0);
        return entry;
    }

    @Override
    @Transactional
    public void saveEntry(Branch branch, BranchMenuDTO dto) {
        requireEditableBranch(branch);
        if (dto == null) {
            throw new BusinessException("Thiếu thông tin món trong thực đơn.");
        }
        if (dto.getDishId() == null) {
            throw new BusinessException("Vui lòng chọn món.");
        }
        if (dto.getDailyQuota() < MIN_DAILY_QUOTA || dto.getDailyQuota() > MAX_DAILY_QUOTA) {
            throw new BusinessException("Số phần mỗi ngày phải từ " + MIN_DAILY_QUOTA + " đến " + MAX_DAILY_QUOTA + ".");
        }

        Dish dish = dishRepository.findById(dto.getDishId()).orElse(null);
        if (dish == null) {
            throw new NotFoundException("Không tìm thấy món.");
        }

        //Same dish already on this branch menu so update it, or else, add a new row
        BranchDish branchDish = branchDishRepository.findByBranchAndDish(branch, dish).orElse(null);
        if (branchDish == null) {
            if (!isOnCatalogue(dish)) {
                throw new BusinessException(dish.getDishName() + " đang bị Admin ẩn nên không thể thêm vào thực đơn.");
            }
            branchDish = new BranchDish();
            branchDish.setBranch(branch);
            branchDish.setDish(dish);
        }

        branchDish.setDailyQuota(dto.getDailyQuota());
        branchDish.setAvailable(dto.isAvailable());
        branchDishRepository.save(branchDish);
    }

    @Override
    @Transactional
    public void removeEntry(Branch branch, Integer branchDishId) {
        requireEditableBranch(branch);
        BranchDish branchDish = getOwnEntry(branch, branchDishId);

        if (comboRepository.isDishUsedInActiveCombo(branchDish.getDish(), branch)) {
            throw new BusinessException(branchDish.getDish().getDishName()
                    + " đang thuộc một combo còn bán. Hãy tắt combo đó trước khi xóa món.");
        }
        branchDishRepository.delete(branchDish);
    }

    @Override
    @Transactional
    public void toggleAvailable(Branch branch, Integer branchDishId) {
        requireEditableBranch(branch);
        BranchDish branchDish = getOwnEntry(branch, branchDishId);

        branchDish.setAvailable(!branchDish.isAvailable());
        branchDishRepository.save(branchDish);
    }

    @Override
    public int remainingQuota(Branch branch, Dish dish, LocalDate day) {
        requireBranch(branch);
        if (dish == null) {
            throw new BusinessException("Vui lòng chọn món.");
        }
        LocalDate menuDay = checkMenuDay(day);

        BranchDish branchDish = branchDishRepository.findByBranchAndDish(branch, dish).orElse(null);
        if (branchDish == null) {
            return 0;
        }
        return countRemaining(branchDish, menuDay);
    }

    @Override
    public boolean isSoldAndAvailable(Branch branch, Dish dish) {
        if (branch == null || dish == null) {
            return false;
        }
        BranchDish branchDish = branchDishRepository.findByBranchAndDish(branch, dish).orElse(null);
        return branchDish != null && isSellable(branchDish);
    }

    @Override
    public List<Dish> findAddableDishes(Branch branch) {
        requireBranch(branch);
        Set<Integer> onMenu = new HashSet<>();
        for (BranchDish branchDish : branchDishRepository.findByBranchOrderByDishDishNameAsc(branch)) {
            onMenu.add(branchDish.getDish().getDishId());
        }

        List<Dish> addable = new ArrayList<>();
        for (Dish dish : dishRepository.findAllByOrderByDishNameAsc()) {
            if (!isOnCatalogue(dish)) {
                continue;
            }
            if (onMenu.contains(dish.getDishId())) {
                continue;
            }
            addable.add(dish);
        }
        return addable;
    }

    @Override
    public Dish getCatalogueDish(Integer dishId) {
        if (dishId == null) {
            throw new NotFoundException("Không tìm thấy món.");
        }
        Dish dish = dishRepository.findById(dishId).orElse(null);

        if (!isOnCatalogue(dish)) {
            throw new NotFoundException("Không tìm thấy món.");
        }
        return dish;
    }

    @Override
    public Combo getActiveCombo(Integer comboId) {
        if (comboId == null) {
            throw new NotFoundException("Không tìm thấy combo.");
        }
        Combo combo = comboRepository.findById(comboId).orElse(null);
        if (combo == null) {
            throw new NotFoundException("Không tìm thấy combo.");
        }
        if (!combo.isActive()) {
            throw new NotFoundException("Không tìm thấy combo.");
        }
        return combo;
    }

    private void requireBranch(Branch branch) {
        if (branch == null) {
            throw new BusinessException("Vui lòng chọn chi nhánh");
        }
    }

    private boolean isSameBranch(Branch first, Branch second) {
        return first != null && second != null && Objects.equals(first.getBranchId(), second.getBranchId());
    }

    private boolean isOnCatalogue(Dish dish) {
        if (dish == null) {
            return false;
        }
        // Admin hid the dish
        if (!dish.isActive()) {
            return false;
        }
        // Admin hid its category
        if (dish.getCategory() == null || !dish.getCategory().isActive()) {
            return false;
        }
        return true;
    }

    private LocalDate checkMenuDay(LocalDate day) {
        LocalDate today = LocalDate.now();
        if (day == null) {
            return today;
        }
        if (day.isBefore(today)) {
            throw new BusinessException("Không thể xem hoặc đặt món cho ngày đã qua.");
        }
        int maxDaysAhead = appSettings.getMaxDaysAhead();
        if (day.isAfter(today.plusDays(maxDaysAhead))) {
            throw new BusinessException("Chỉ được đặt trước tối đa " + maxDaysAhead + " ngày.");
        }
        return day;
    }

    private int countRemaining(BranchDish branchDish, LocalDate day) {
        Dish dish = branchDish.getDish();
        Branch branch = branchDish.getBranch();
        long ordered = orderRepository.sumDishOrdered(dish, branch, day, QUOTA_USING_STATUSES)
                + orderRepository.sumDishOrderedViaCombos(dish, branch, day, QUOTA_USING_STATUSES);
        long left = branchDish.getDailyQuota() - ordered;
        if (left <= 0) {
            return 0;
        }
        int quotaLeft = (int) left;

        // Future dates (tomorrow+): use planned daily quota; current shelf stock only caps TODAY's orders.
        if (day != null && day.isAfter(LocalDate.now())) {
            return quotaLeft;
        }

        // Today: cap available portions by the branch's current ingredient stock for this dish's recipe.
        List<DishIngredient> recipe = dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(dish);
        if (recipe.isEmpty()) {
            return quotaLeft;
        }
        int maxByStock = Integer.MAX_VALUE;
        for (DishIngredient di : recipe) {
            if (di.getIngredient() == null || !di.getIngredient().isActive()) {
                return 0;
            }
            if (di.getBaseQuantity() == null || di.getBaseQuantity().signum() <= 0) {
                continue;
            }
            BranchIngredient stock = branchIngredientRepository
                    .findByBranchAndIngredient(branch, di.getIngredient())
                    .orElse(null);
            BigDecimal availableQty = (stock != null && stock.getQuantity() != null)
                    ? stock.getQuantity()
                    : BigDecimal.ZERO;
            int canMake = availableQty.signum() <= 0
                    ? 0
                    : availableQty.divideToIntegralValue(di.getBaseQuantity()).intValue();
            maxByStock = Math.min(maxByStock, Math.max(0, canMake));
        }
        return Math.min(quotaLeft, maxByStock);
    }

    //Check if a branch is still active
    private void requireEditableBranch(Branch branch) {
        requireBranch(branch);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Chi nhánh đã đóng cửa, không thể thay đổi thực đơn.");
        }
    }

    private boolean isSellable(BranchDish branchDish) {
        return branchDish.isAvailable()
                && isOnCatalogue(branchDish.getDish())
                && !hasUnavailableIngredient(branchDish.getDish());
    }

    private boolean hasUnavailableIngredient(Dish dish) {
        if (dish == null) {
            return true;
        }
        return dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(dish).stream()
                .anyMatch(di -> di.getIngredient() == null || !di.getIngredient().isActive());
    }

    private BranchDish getOwnEntry(Branch branch, Integer branchDishId) {
        if (branchDishId == null) {
            throw new BusinessException("Vui lòng chọn món trong thực đơn.");
        }
        BranchDish branchDish = branchDishRepository.findById(branchDishId).orElse(null);
        if (branchDish == null) {
            throw new NotFoundException("Không tìm thấy món trong thực đơn.");
        }
        if (!isSameBranch(branchDish.getBranch(), branch)) {
            throw new BusinessException("Bạn chỉ được sửa thực đơn của chi nhánh mình.");
        }
        return branchDish;
    }

    private MenuEntryView toDishEntry(Branch branch, Dish dish, BranchDish branchDish, LocalDate day) {
        MenuEntryView entry = new MenuEntryView();
        entry.setType(CartLine.Type.DISH);
        entry.setId(dish.getDishId());
        entry.setName(dish.getDishName());

        entry.setDescription(dish.getDescription());
        entry.setImageUrl(dish.getThumbnailUrl());

        entry.setGroup(dish.getCategory().getType().name());
        entry.setCategoryName(dish.getCategory().getCategoryName());
        entry.setPrice(dish.getPrice());

        int remaining = 0;
        if (branchDish != null && branch.isOpen() && isSellable(branchDish)) {
            remaining = countRemaining(branchDish, day);
        }
        entry.setRemaining(remaining);
        entry.setAvailable(remaining > 0);
        return entry;
    }

    private int countRemainingCombos(Branch branch, Combo combo, LocalDate day) {
        if (combo.getItems().isEmpty()) {
            return 0;
        }
        int fewest = Integer.MAX_VALUE;
        for (ComboDish item : combo.getItems()) {
            if (item.getQuantity() <= 0) {
                return 0;
            }
            BranchDish branchDish = branchDishRepository.findByBranchAndDish(branch, item.getDish()).orElse(null);
            if (branchDish == null || !isSellable(branchDish)) {
                return 0;
            }
            int combosFromThisDish = countRemaining(branchDish, day) / item.getQuantity();
            fewest = Math.min(fewest, combosFromThisDish);
        }
        return fewest;
    }
}
