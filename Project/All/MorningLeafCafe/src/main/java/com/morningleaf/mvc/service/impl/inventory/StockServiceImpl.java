package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.dto.inventory.request.StockChangeDTO;
import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.inventory.response.StockMovementViewDTO;
import com.morningleaf.mvc.dto.inventory.response.StockRowDTO;
import com.morningleaf.mvc.dto.inventory.response.UnitOptionDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.inventory.BranchIngredient;
import com.morningleaf.mvc.entity.inventory.DishIngredient;
import com.morningleaf.mvc.entity.inventory.Ingredient;
import com.morningleaf.mvc.entity.inventory.StockMovement;
import com.morningleaf.mvc.entity.inventory.StockMovementType;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.inventory.BranchIngredientRepository;
import com.morningleaf.mvc.repository.inventory.DishIngredientRepository;
import com.morningleaf.mvc.repository.inventory.StockMovementRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.inventory.StockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class StockServiceImpl implements StockService {
    /** Today's orders that will still take stock when they move to "Preparing". */
    private static final Set<OrderStatus> NOT_TAKEN_YET = EnumSet.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED);

    private static final BigDecimal MAX_STOCK = new BigDecimal("999999999999");

    private final BranchIngredientRepository branchIngredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final IngredientService ingredientService;
    private final BranchDishRepository branchDishRepository;
    private final DishIngredientRepository dishIngredientRepository;
    private final OrderRepository orderRepository;

    public StockServiceImpl(BranchIngredientRepository branchIngredientRepository,
                            StockMovementRepository stockMovementRepository,
                            IngredientService ingredientService,
                            BranchDishRepository branchDishRepository,
                            DishIngredientRepository dishIngredientRepository,
                            OrderRepository orderRepository) {
        this.branchIngredientRepository = branchIngredientRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.ingredientService = ingredientService;
        this.branchDishRepository = branchDishRepository;
        this.dishIngredientRepository = dishIngredientRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public List<StockRowDTO> findStock(Branch branch) {
        Map<Integer, BranchIngredient> stockById = new HashMap<>();
        for (BranchIngredient stock : branchIngredientRepository.findByBranch(branch)) {
            stockById.put(stock.getIngredient().getIngredientId(), stock);
        }

        List<StockRowDTO> rows = new ArrayList<>();
        for (Ingredient ingredient : ingredientService.findActive()) {
            BranchIngredient stock = stockById.remove(ingredient.getIngredientId());
            rows.add(StockRowDTO.toDto(ingredient, stock));
        }

        for (BranchIngredient stock : stockById.values()) {
            if (stock.getQuantity().signum() > 0) {
                rows.add(StockRowDTO.toDto(stock.getIngredient(), stock));
            }
        }
        return rows;
    }

    @Override
    public StockRowDTO findStockRow(Branch branch, Integer ingredientId) {
        Ingredient ingredient = ingredientService.getById(ingredientId);
        BranchIngredient stock = branchIngredientRepository.findByBranchAndIngredient(branch, ingredient).orElse(null);
        return StockRowDTO.toDto(ingredient, stock);
    }

    @Override
    public List<StockMovementViewDTO> findHistory(Branch branch, Integer ingredientId) {
        List<StockMovement> movements;
        if (ingredientId == null) {
            movements = stockMovementRepository.findTop20ByBranchOrderByMovementIdDesc(branch);
        } else {
            Ingredient ingredient = ingredientService.getById(ingredientId);
            movements = stockMovementRepository.findTop50ByBranchAndIngredientOrderByMovementIdDesc(branch, ingredient);
        }

        List<StockMovementViewDTO> rows = new ArrayList<>();
        for (StockMovement movement : movements) {
            rows.add(StockMovementViewDTO.toDto(movement));
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> findAffectedDishes(Branch branch, Integer ingredientId) {
        if (branch == null || ingredientId == null) {
            return List.of();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (BranchDish bd : branchDishRepository.findByBranchOrderByDishDishNameAsc(branch)) {
            for (DishIngredient di : dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(bd.getDish())) {
                if (di.getIngredient() != null && Objects.equals(di.getIngredient().getIngredientId(), ingredientId)) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("dishName", bd.getDish().getDishName());
                    item.put("baseQuantity", di.getBaseQuantity());
                    item.put("displayQty", di.getQuantity().stripTrailingZeros().toPlainString() + " " + di.getUnitDisplayLabel());
                    result.add(item);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> findFutureIngredientDemand(Branch branch) {
        if (branch == null) {
            return List.of();
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.plusDays(1);
        LocalDate end = today.plusDays(7);
        List<LocalDate> days = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            days.add(today.plusDays(i));
        }

        List<Order> futureOrders = orderRepository.findByBranchAndStatusIn(branch, OrderStatus.ACTIVE).stream()
                .filter(o -> o.getPickupDate() != null
                        && !o.getPickupDate().isBefore(start)
                        && !o.getPickupDate().isAfter(end))
                .toList();
        if (futureOrders.isEmpty()) {
            return List.of();
        }

        // Convert dish portions per day into required base-unit ingredient quantities per day.
        Map<Integer, Ingredient> ingredientById = new LinkedHashMap<>();
        Map<Integer, Map<LocalDate, BigDecimal>> requiredByIngAndDay = new LinkedHashMap<>();
        for (Order o : futureOrders) {
            LocalDate day = o.getPickupDate();
            Map<Dish, Integer> dishPortions = new LinkedHashMap<>();
            for (OrderDish od : o.getDishes()) {
                dishPortions.merge(od.getDish(), od.getQuantity(), Integer::sum);
            }
            for (OrderCombo oc : o.getCombos()) {
                for (ComboDish cd : oc.getCombo().getItems()) {
                    dishPortions.merge(cd.getDish(), cd.getQuantity() * oc.getQuantity(), Integer::sum);
                }
            }
            for (Map.Entry<Dish, Integer> entry : dishPortions.entrySet()) {
                int qty = entry.getValue();
                if (qty <= 0) continue;
                for (DishIngredient di : dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(entry.getKey())) {
                    if (di.getIngredient() == null || di.getBaseQuantity() == null || di.getBaseQuantity().signum() <= 0) {
                        continue;
                    }
                    Integer ingId = di.getIngredient().getIngredientId();
                    ingredientById.putIfAbsent(ingId, di.getIngredient());
                    BigDecimal needed = di.getBaseQuantity().multiply(BigDecimal.valueOf(qty));
                    requiredByIngAndDay
                            .computeIfAbsent(ingId, k -> new LinkedHashMap<>())
                            .merge(day, needed, BigDecimal::add);
                }
            }
        }

        Map<Integer, BigDecimal> stockById = new HashMap<>();
        for (BranchIngredient bi : branchIngredientRepository.findByBranch(branch)) {
            stockById.put(bi.getIngredient().getIngredientId(),
                    bi.getQuantity() != null ? bi.getQuantity() : BigDecimal.ZERO);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<Integer, Map<LocalDate, BigDecimal>> entry : requiredByIngAndDay.entrySet()) {
            Integer ingId = entry.getKey();
            Ingredient ing = ingredientById.get(ingId);
            String sym = ing.getBaseUnit() != null ? ing.getBaseUnit().getSymbol() : "";
            Map<LocalDate, BigDecimal> byDay = entry.getValue();

            List<String> dailyCells = new ArrayList<>();
            BigDecimal totalRequired = BigDecimal.ZERO;
            for (LocalDate d : days) {
                BigDecimal val = byDay.getOrDefault(d, BigDecimal.ZERO);
                totalRequired = totalRequired.add(val);
                if (val.signum() > 0) {
                    dailyCells.add(val.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + " " + sym);
                } else {
                    dailyCells.add("—");
                }
            }

            BigDecimal required = totalRequired.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
            BigDecimal inStock = stockById.getOrDefault(ingId, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
            BigDecimal shortage = required.subtract(inStock).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ingredientId", ingId);
            row.put("ingredientName", ing.getIngredientName());
            row.put("dailyCells", dailyCells);
            row.put("inStockText", inStock.toPlainString() + " " + sym);
            row.put("requiredText", required.toPlainString() + " " + sym);
            row.put("shortageText", shortage.signum() > 0 ? "+" + shortage.toPlainString() + " " + sym : "0 " + sym);
            row.put("needsRestock", shortage.signum() > 0);
            row.put("shortageValue", shortage);
            rows.add(row);
        }
        rows.sort((a, b) -> ((BigDecimal) b.get("shortageValue")).compareTo((BigDecimal) a.get("shortageValue")));
        return rows;
    }

    @Override
    @Transactional
    public void recordChange(Account manager, StockChangeDTO form) {
        Branch branch = requireOpenBranch(manager);
        StockMovementType type = form.getMovementType();
        if (!type.isManual()) {
            throw new BusinessException("Thay đổi kho theo đơn do hệ thống tự ghi.");
        }

        Ingredient ingredient = ingredientService.getById(form.getIngredientId());
        if (type == StockMovementType.IMPORT && !ingredient.isActive()) {
            throw new BusinessException(ingredient.getIngredientName() + " không còn được dùng nên không thể nhập kho.");
        }

        UnitOptionDTO unit = findUnit(ingredient, form.getUnitKey());
        BigDecimal baseQty = form.getQuantity().multiply(unit.getToBaseFactor()).setScale(6, RoundingMode.HALF_UP);
        String symbol = ingredient.getBaseUnit().getSymbol();
        String note = cleanNote(form.getNote());

        BranchIngredient stock = lockStock(branch, ingredient);
        BigDecimal current = stock.getQuantity();
        BigDecimal change;

        if (type == StockMovementType.ADJUST) {
            //Adjust: the Manager counted the shelf, so the typed quantity is the new stock.
            if (note == null) {
                throw new BusinessException("Vui lòng ghi lý do điều chỉnh kho.");
            }
            change = baseQty.subtract(current);
            if (change.signum() == 0) {
                throw new BusinessException("Tồn kho hiện đã là " + StockRowDTO.format(current) + " " + symbol + ".");
            }
        } else if (type == StockMovementType.IMPORT) {
            if (baseQty.signum() <= 0) {
                throw new BusinessException("Số lượng nhập phải lớn hơn 0.");
            }
            change = baseQty;
        } else {
            if (baseQty.signum() <= 0) {
                throw new BusinessException("Số lượng hủy phải lớn hơn 0.");
            }
            if (baseQty.compareTo(current) > 0) {
                throw new BusinessException("Chỉ còn " + StockRowDTO.format(current) + " " + symbol + ", không thể hủy "
                        + StockRowDTO.format(baseQty) + " " + symbol + ".");
            }
            change = baseQty.negate();
        }

        BigDecimal balance = current.add(change);
        if (balance.compareTo(MAX_STOCK) > 0) {
            throw new BusinessException("Tồn kho quá lớn. Vui lòng kiểm tra số lượng và đơn vị.");
        }

        LocalDateTime now = LocalDateTime.now();
        stock.setQuantity(balance);
        stock.setUpdatedAt(now);
        branchIngredientRepository.save(stock);

        StockMovement movement = new StockMovement();
        movement.setBranch(branch);
        movement.setIngredient(ingredient);
        movement.setMovementType(type);
        movement.setChangeQty(change);
        movement.setBalanceAfter(balance);
        movement.setInputQuantity(form.getQuantity());
        movement.setInputUnit(unitText(unit));
        movement.setNote(note);
        movement.setCreatedBy(manager);
        movement.setCreatedAt(now);
        stockMovementRepository.save(movement);
    }

    @Override
    @Transactional
    public void updateMinQuantity(Account manager, Integer ingredientId, BigDecimal minQuantity) {
        Branch branch = requireOpenBranch(manager);
        if (minQuantity == null) {
            throw new BusinessException("Vui lòng nhập mức tối thiểu.");
        }
        if (minQuantity.signum() < 0) {
            throw new BusinessException("Mức tối thiểu không được âm.");
        }
        if (minQuantity.compareTo(MAX_STOCK) > 0) {
            throw new BusinessException("Mức tối thiểu quá lớn.");
        }

        Ingredient ingredient = ingredientService.getById(ingredientId);
        BranchIngredient stock = lockStock(branch, ingredient);
        stock.setMinQuantity(minQuantity.setScale(6, RoundingMode.HALF_UP));
        stock.setUpdatedAt(LocalDateTime.now());
        branchIngredientRepository.save(stock);
    }

    @Override
    public List<IngredientNeedDTO> findIngredientNeeds(Branch branch, Map<Dish, Integer> portions) {
        // TreeMap keeps the ingredients sorted by id, so the list has the same order on every refresh.
        Map<Integer, BigDecimal> needById = new TreeMap<>();
        Map<Integer, Ingredient> ingredientById = new HashMap<>();
        for (Map.Entry<Dish, Integer> entry : portions.entrySet()) {
            addRecipe(entry.getKey(), entry.getValue(), needById, ingredientById);
        }

        List<IngredientNeedDTO> shortRows = new ArrayList<>();
        List<IngredientNeedDTO> enoughRows = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> entry : needById.entrySet()) {
            Ingredient ingredient = ingredientById.get(entry.getKey());
            IngredientNeedDTO row = new IngredientNeedDTO(ingredient.getIngredientId(), ingredient.getIngredientName(),
                    ingredient.getBaseUnit().getSymbol(), entry.getValue(), currentQuantity(branch, ingredient));
            if (row.isShort()) {
                shortRows.add(row);
            } else {
                enoughRows.add(row);
            }
        }

        // Short ingredients first, so the kitchen sees them at the top.
        shortRows.addAll(enoughRows);
        return shortRows;
    }

    @Override
    public void addOrderPortions(Order order, Map<Dish, Integer> portions) {
        for (OrderDish line : order.getDishes()) {
            addPortions(portions, line.getDish(), line.getQuantity());
        }
        // shortcut: uses the combo's dishes as they are now, not at order time; snapshot them if combos get edited mid-day
        for (OrderCombo line : order.getCombos()) {
            for (ComboDish item : line.getCombo().getItems()) {
                addPortions(portions, item.getDish(), item.getQuantity() * line.getQuantity());
            }
        }
    }

    @Override
    public void checkStockForNewOrder(Order order) {
        LocalDate today = LocalDate.now();
        if (!today.equals(order.getPickupDate())) {
            return; // later days are limited by the daily quota; the manager imports stock before then
        }

        Map<Dish, Integer> mine = new LinkedHashMap<>();
        addOrderPortions(order, mine);
        List<IngredientNeedDTO> myNeeds = findIngredientNeeds(order.getBranch(), mine);
        if (myNeeds.isEmpty()) {
            return; // no recipe: nothing to check
        }

        // Add today's accepted orders that have not taken their stock yet: they will need it too.
        Map<Dish, Integer> all = new LinkedHashMap<>(mine);
        for (Order other : orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(order.getBranch(), today)) {
            if (NOT_TAKEN_YET.contains(other.getStatus())) {
                addOrderPortions(other, all);
            }
        }

        // Only ingredients of this order can stop it; another dish being short is not this customer's problem.
        Set<Integer> myIngredients = new HashSet<>();
        for (IngredientNeedDTO need : myNeeds) {
            myIngredients.add(need.getIngredientId());
        }
        List<String> shortItems = new ArrayList<>();
        for (IngredientNeedDTO need : findIngredientNeeds(order.getBranch(), all)) {
            if (need.isShort() && myIngredients.contains(need.getIngredientId())) {
                shortItems.add(need.getIngredientName());
            }
        }
        if (!shortItems.isEmpty()) {
            throw new BusinessException("Chi nhánh không đủ nguyên liệu cho đơn hôm nay (" + String.join(", ", shortItems)
                    + "). Vui lòng bớt món hoặc chọn ngày khác.");
        }
    }

    @Override
    @Transactional
    public void useForOrder(Order order) {
        if (stockMovementRepository.existsByOrderAndMovementType(order, StockMovementType.ORDER_USE)) {
            return; // already taken once
        }

        Map<Dish, Integer> portions = new LinkedHashMap<>();
        addOrderPortions(order, portions);
        // TreeMap keeps ingredient ids sorted, so stock rows are always locked in the same order (no deadlock).
        Map<Integer, BigDecimal> needById = new TreeMap<>();
        Map<Integer, Ingredient> ingredientById = new HashMap<>();
        for (Map.Entry<Dish, Integer> entry : portions.entrySet()) {
            addRecipe(entry.getKey(), entry.getValue(), needById, ingredientById);
        }

        // Pass 1: lock and check every ingredient first, so nothing is taken when one of them is short.
        Branch branch = order.getBranch();
        Map<Integer, BranchIngredient> stockById = new HashMap<>();
        List<String> shortItems = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> entry : needById.entrySet()) {
            Ingredient ingredient = ingredientById.get(entry.getKey());
            BranchIngredient stock = lockStock(branch, ingredient);
            stockById.put(entry.getKey(), stock);

            BigDecimal need = entry.getValue();
            if (stock.getQuantity().compareTo(need) < 0) {
                String symbol = ingredient.getBaseUnit().getSymbol();
                shortItems.add(ingredient.getIngredientName() + " (cần " + StockRowDTO.format(need) + " " + symbol
                        + ", còn " + StockRowDTO.format(stock.getQuantity()) + " " + symbol + ")");
            }
        }
        if (!shortItems.isEmpty()) {
            throw new BusinessException("Không đủ nguyên liệu cho đơn " + order.getCode() + ": "
                    + String.join(", ", shortItems) + ".");
        }

        // Pass 2: take the stock, one ORDER_USE line per ingredient.
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Integer, BigDecimal> entry : needById.entrySet()) {
            BranchIngredient stock = stockById.get(entry.getKey());
            BigDecimal balance = stock.getQuantity().subtract(entry.getValue());
            stock.setQuantity(balance);
            stock.setUpdatedAt(now);
            branchIngredientRepository.save(stock);

            saveOrderMovement(order, ingredientById.get(entry.getKey()), StockMovementType.ORDER_USE,
                    entry.getValue().negate(), balance, "Dùng cho đơn " + order.getCode(), now);
        }
    }

    @Override
    @Transactional
    public void returnForOrder(Order order) {
        if (stockMovementRepository.existsByOrderAndMovementType(order, StockMovementType.ORDER_RETURN)) {
            return; // already given back once
        }

        // No ORDER_USE lines = the order was closed before "Preparing", so there is nothing to give back.
        List<StockMovement> usedLines = stockMovementRepository.findByOrderAndMovementTypeOrderByIngredientIngredientIdAsc(
                order, StockMovementType.ORDER_USE);
        LocalDateTime now = LocalDateTime.now();
        for (StockMovement used : usedLines) {
            BigDecimal back = used.getChangeQty().negate();
            BranchIngredient stock = lockStock(used.getBranch(), used.getIngredient());
            BigDecimal balance = stock.getQuantity().add(back);
            stock.setQuantity(balance);
            stock.setUpdatedAt(now);
            branchIngredientRepository.save(stock);

            saveOrderMovement(order, used.getIngredient(), StockMovementType.ORDER_RETURN,
                    back, balance, "Hoàn kho từ đơn " + order.getCode(), now);
        }
    }

    private void addPortions(Map<Dish, Integer> portions, Dish dish, int quantity) {
        Integer before = portions.get(dish);
        if (before == null) {
            portions.put(dish, quantity);
        } else {
            portions.put(dish, before + quantity);
        }
    }

    /** ORDER_USE / ORDER_RETURN lines have an order and no person (shown as "System"). */
    private void saveOrderMovement(Order order, Ingredient ingredient, StockMovementType type,
                                   BigDecimal change, BigDecimal balance, String note, LocalDateTime now) {
        StockMovement movement = new StockMovement();
        movement.setBranch(order.getBranch());
        movement.setIngredient(ingredient);
        movement.setMovementType(type);
        movement.setChangeQty(change);
        movement.setBalanceAfter(balance);
        movement.setOrder(order);
        movement.setNote(note);
        movement.setCreatedAt(now);
        stockMovementRepository.save(movement);
    }

    /** Adds the recipe of one dish, times the portions, to the needed amount of each ingredient (base unit). */
    private void addRecipe(Dish dish, int portions, Map<Integer, BigDecimal> needById, Map<Integer, Ingredient> ingredientById) {
        if (portions <= 0) {
            return;
        }
        for (DishIngredient recipeLine : dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(dish)) {
            Ingredient ingredient = recipeLine.getIngredient();
            BigDecimal perPortion = recipeLine.getBaseQuantity();
            if (ingredient == null || perPortion == null) {
                continue;
            }
            if (perPortion.signum() <= 0) {
                continue;
            }

            Integer id = ingredient.getIngredientId();
            BigDecimal need = perPortion.multiply(BigDecimal.valueOf(portions)).setScale(6, RoundingMode.HALF_UP);
            ingredientById.put(id, ingredient);
            BigDecimal before = needById.get(id);
            if (before == null) {
                needById.put(id, need);
            } else {
                needById.put(id, before.add(need));
            }
        }
    }

    /** Stock of the ingredient in the branch now. 0 when the branch never had it. */
    private BigDecimal currentQuantity(Branch branch, Ingredient ingredient) {
        Optional<BranchIngredient> found = branchIngredientRepository.findByBranchAndIngredient(branch, ingredient);
        if (found.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return found.get().getQuantity();
    }

    private Branch requireOpenBranch(Account manager) {
        Branch branch = manager.getBranch();
        if (branch == null) {
            throw new BusinessException("Bạn chưa được phân công chi nhánh.");
        }
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Chi nhánh đã đóng cửa, không thể thay đổi kho.");
        }
        return branch;
    }

    /** The locked stock row, or a new 0 row when the branch never had this ingredient. */
    private BranchIngredient lockStock(Branch branch, Ingredient ingredient) {
        Optional<BranchIngredient> found = branchIngredientRepository.findForUpdate(branch, ingredient);
        if (found.isPresent()) {
            return found.get();
        }

        BranchIngredient stock = new BranchIngredient();
        stock.setBranch(branch);
        stock.setIngredient(ingredient);
        return stock;
    }

    /** Only units Admin allows for this ingredient (V14): a global unit of its group or its own packaging. */
    private UnitOptionDTO findUnit (Ingredient ingredient, String unitKey) {
        for (UnitOptionDTO option : ingredientService.getAllowedUnits(ingredient)) {
            if (option.getKey().equals(unitKey)) {
                return option;
            }
        }
        throw new BusinessException("Không thể dùng đơn vị này cho " + ingredient.getIngredientName() + ".");
    }

    /** Labels look like "kg (Kilogram)" or "Bag 500g (= 500 g)": keep the part before " (". */
    private String unitText(UnitOptionDTO unit) {
        String label = unit.getLabel();
        int cut = label.indexOf(" (");
        if (cut > 0) {
            return label.substring(0, cut);
        }
        return label;
    }

    private String cleanNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }
}