package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.dto.inventory.request.StockChangeDTO;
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
            throw new BusinessException("Order movements are recorded by the system.");
        }

        Ingredient ingredient = ingredientService.getById(form.getIngredientId());
        if (type == StockMovementType.IMPORT && !ingredient.isActive()) {
            throw new BusinessException(ingredient.getIngredientName() + " is no longer used, so it cannot be imported.");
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
                throw new BusinessException("Please write why the stock is adjusted.");
            }
            change = baseQty.subtract(current);
            if (change.signum() == 0) {
                throw new BusinessException("Stock is already " + StockRowDTO.format(current) + " " + symbol + ".");
            }
        } else if (type == StockMovementType.IMPORT) {
            if (baseQty.signum() <= 0) {
                throw new BusinessException("Import quantity must be more than 0.");
            }
            change = baseQty;
        } else {
            if (baseQty.signum() <= 0) {
                throw new BusinessException("Dispose quantity must be more than 0.");
            }
            if (baseQty.compareTo(current) > 0) {
                throw new BusinessException("Only " + StockRowDTO.format(current) + " " + symbol + " left, cannot dispose "
                        + StockRowDTO.format(baseQty) + " " + symbol + ".");
            }
            change = baseQty.negate();
        }

        BigDecimal balance = current.add(change);
        if (balance.compareTo(MAX_STOCK) > 0) {
            throw new BusinessException("Stock would be too large. Please check the quantity and unit.");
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
            throw new BusinessException("Please enter a minimum level.");
        }
        if (minQuantity.signum() < 0) {
            throw new BusinessException("Minimum level cannot be negative.");
        }
        if (minQuantity.compareTo(MAX_STOCK) > 0) {
            throw new BusinessException("Minimum level is too large.");
        }

        Ingredient ingredient = ingredientService.getById(ingredientId);
        BranchIngredient stock = lockStock(branch, ingredient);
        stock.setMinQuantity(minQuantity.setScale(6, RoundingMode.HALF_UP));
        stock.setUpdatedAt(LocalDateTime.now());
        branchIngredientRepository.save(stock);
    }

    private Branch requireOpenBranch(Account manager) {
        Branch branch = manager.getBranch();
        if (branch == null) {
            throw new BusinessException("You are not assigned to a branch yet.");
        }
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("This branch is closed. Its stock can no longer be changed.");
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
        throw new BusinessException("This unit cannot be used for " + ingredient.getIngredientName() + ".");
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
