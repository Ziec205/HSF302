package com.morningleaf.mvc.service.impl.inventory;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.inventory.*;
import com.morningleaf.mvc.entity.menu.Combo;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Taking ingredients for an order (ORDER_USE), giving them back (ORDER_RETURN) and the check for new orders. */
class StockServiceImplTest {
    private BranchIngredientRepository branchIngredientRepository;
    private StockMovementRepository stockMovementRepository;
    private DishIngredientRepository dishIngredientRepository;
    private OrderRepository orderRepository;
    private StockServiceImpl stockService;

    private Branch branch;
    private Ingredient coffeeBeans;
    private Ingredient milk;
    private Ingredient butter;
    private Dish latte;
    private Dish croissant;
    private BranchIngredient coffeeStock;
    private BranchIngredient milkStock;
    private BranchIngredient butterStock;

    @BeforeEach
    void setUp() {
        branchIngredientRepository = Mockito.mock(BranchIngredientRepository.class);
        stockMovementRepository = Mockito.mock(StockMovementRepository.class);
        dishIngredientRepository = Mockito.mock(DishIngredientRepository.class);
        orderRepository = Mockito.mock(OrderRepository.class);
        stockService = new StockServiceImpl(branchIngredientRepository, stockMovementRepository,
                Mockito.mock(IngredientService.class), Mockito.mock(BranchDishRepository.class),
                dishIngredientRepository, orderRepository);

        branch = new Branch();
        branch.setBranchId(1);
        coffeeBeans = ingredient(1, "Coffee Beans", "g");
        milk = ingredient(2, "Fresh Milk", "ml");
        butter = ingredient(3, "Butter", "g");

        // Latte = 18 g coffee + 180 ml milk, Croissant = 10 g butter
        latte = dish(1, "Latte");
        croissant = dish(2, "Butter Croissant");
        when(dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(latte))
                .thenReturn(List.of(recipeLine(latte, coffeeBeans, "18"), recipeLine(latte, milk, "180")));
        when(dishIngredientRepository.findByDishOrderByDishIngredientIdAsc(croissant))
                .thenReturn(List.of(recipeLine(croissant, butter, "10")));

        coffeeStock = stock(coffeeBeans, "1000");
        milkStock = stock(milk, "10000");
        butterStock = stock(butter, "500");
    }

    // ---------------------------------------------------------------- useForOrder

    @Test
    void useForOrderTakesTheRecipeOfTheWholeOrder() {
        // 2 Latte + 1 combo (1 Latte + 1 Croissant) = 3 Latte + 1 Croissant
        Order order = order(1, OrderStatus.CONFIRMED, LocalDate.now());
        addDish(order, latte, 2);
        addCombo(order, combo(latte, croissant), 1);

        stockService.useForOrder(order);

        assertEquals(0, new BigDecimal("946").compareTo(coffeeStock.getQuantity()));  // 1000 - 3 x 18
        assertEquals(0, new BigDecimal("9460").compareTo(milkStock.getQuantity()));   // 10000 - 3 x 180
        assertEquals(0, new BigDecimal("490").compareTo(butterStock.getQuantity()));  // 500 - 10

        // One ORDER_USE line per ingredient, not per dish
        ArgumentCaptor<StockMovement> saved = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository, times(3)).save(saved.capture());
        StockMovement coffeeLine = saved.getAllValues().get(0);
        assertEquals(StockMovementType.ORDER_USE, coffeeLine.getMovementType());
        assertEquals(0, new BigDecimal("-54").compareTo(coffeeLine.getChangeQty()));
        assertSame(order, coffeeLine.getOrder());
    }

    @Test
    void useForOrderTakesNothingWhenOneIngredientIsShort() {
        coffeeStock.setQuantity(new BigDecimal("30"));
        Order order = order(1, OrderStatus.CONFIRMED, LocalDate.now());
        addDish(order, latte, 2); // needs 36 g coffee
        addDish(order, croissant, 1);

        assertThrows(BusinessException.class, () -> stockService.useForOrder(order));

        verify(branchIngredientRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
        assertEquals(0, new BigDecimal("500").compareTo(butterStock.getQuantity()));
    }

    @Test
    void useForOrderDoesNothingTheSecondTime() {
        Order order = order(1, OrderStatus.PREPARING, LocalDate.now());
        addDish(order, latte, 1);
        when(stockMovementRepository.existsByOrderAndMovementType(order, StockMovementType.ORDER_USE)).thenReturn(true);

        stockService.useForOrder(order);

        verify(stockMovementRepository, never()).save(any());
        verifyNoInteractions(dishIngredientRepository);
    }

    // ---------------------------------------------------------------- returnForOrder

    @Test
    void returnForOrderGivesBackWhatWasTaken() {
        Order order = order(1, OrderStatus.PREPARING, LocalDate.now());
        coffeeStock.setQuantity(new BigDecimal("946"));
        milkStock.setQuantity(new BigDecimal("9460"));
        when(stockMovementRepository.findByOrderAndMovementTypeOrderByIngredientIngredientIdAsc(order, StockMovementType.ORDER_USE))
                .thenReturn(List.of(usedLine(order, coffeeBeans, "-54"), usedLine(order, milk, "-540")));

        stockService.returnForOrder(order);

        assertEquals(0, new BigDecimal("1000").compareTo(coffeeStock.getQuantity()));
        assertEquals(0, new BigDecimal("10000").compareTo(milkStock.getQuantity()));
        ArgumentCaptor<StockMovement> saved = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository, times(2)).save(saved.capture());
        assertEquals(StockMovementType.ORDER_RETURN, saved.getAllValues().get(0).getMovementType());
        assertEquals(0, new BigDecimal("54").compareTo(saved.getAllValues().get(0).getChangeQty()));
    }

    @Test
    void returnForOrderDoesNothingWhenTheOrderNeverTookStock() {
        // Cancelled while still CONFIRMED: no ORDER_USE lines
        Order order = order(1, OrderStatus.CONFIRMED, LocalDate.now());

        stockService.returnForOrder(order);

        verify(branchIngredientRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void returnForOrderDoesNothingTheSecondTime() {
        Order order = order(1, OrderStatus.CANCELLED, LocalDate.now());
        when(stockMovementRepository.existsByOrderAndMovementType(order, StockMovementType.ORDER_RETURN)).thenReturn(true);

        stockService.returnForOrder(order);

        verify(stockMovementRepository, never()).findByOrderAndMovementTypeOrderByIngredientIngredientIdAsc(any(), any());
        verify(stockMovementRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- checkStockForNewOrder

    @Test
    void newOrderForTodayCountsOrdersThatHaveNotTakenStockYet() {
        coffeeStock.setQuantity(new BigDecimal("50"));
        Order waiting = order(1, OrderStatus.CONFIRMED, LocalDate.now());
        addDish(waiting, latte, 1); // 18 g, not taken yet
        todayOrders(waiting);

        Order newOrder = order(null, OrderStatus.PENDING, LocalDate.now());
        addDish(newOrder, latte, 2); // 36 g -> 54 g in total, only 50 g left

        assertThrows(BusinessException.class, () -> stockService.checkStockForNewOrder(newOrder));
    }

    @Test
    void newOrderForTodaySkipsOrdersThatAlreadyTookStock() {
        coffeeStock.setQuantity(new BigDecimal("50"));
        Order cooking = order(1, OrderStatus.PREPARING, LocalDate.now());
        addDish(cooking, latte, 1); // already taken out of the 50 g
        todayOrders(cooking);

        Order newOrder = order(null, OrderStatus.PENDING, LocalDate.now());
        addDish(newOrder, latte, 2); // 36 g <= 50 g

        assertDoesNotThrow(() -> stockService.checkStockForNewOrder(newOrder));
    }

    @Test
    void newOrderForALaterDayIsNotChecked() {
        coffeeStock.setQuantity(BigDecimal.ZERO);
        Order newOrder = order(null, OrderStatus.PENDING, LocalDate.now().plusDays(1));
        addDish(newOrder, latte, 2);

        assertDoesNotThrow(() -> stockService.checkStockForNewOrder(newOrder));
        verifyNoInteractions(orderRepository);
    }

    // ---------------------------------------------------------------- helpers

    private Ingredient ingredient(int id, String name, String symbol) {
        Unit unit = new Unit();
        unit.setSymbol(symbol);
        Ingredient ingredient = new Ingredient();
        ingredient.setIngredientId(id);
        ingredient.setIngredientName(name);
        ingredient.setBaseUnit(unit);
        return ingredient;
    }

    private Dish dish(int id, String name) {
        Dish dish = new Dish();
        dish.setDishId(id);
        dish.setDishName(name);
        return dish;
    }

    private DishIngredient recipeLine(Dish dish, Ingredient ingredient, String perPortion) {
        DishIngredient line = new DishIngredient();
        line.setDish(dish);
        line.setIngredient(ingredient);
        line.setBaseQuantity(new BigDecimal(perPortion));
        return line;
    }

    /** Stock row returned by both the locked and the normal lookup. */
    private BranchIngredient stock(Ingredient ingredient, String quantity) {
        BranchIngredient stock = new BranchIngredient();
        stock.setBranch(branch);
        stock.setIngredient(ingredient);
        stock.setQuantity(new BigDecimal(quantity));
        when(branchIngredientRepository.findForUpdate(branch, ingredient)).thenReturn(Optional.of(stock));
        when(branchIngredientRepository.findByBranchAndIngredient(branch, ingredient)).thenReturn(Optional.of(stock));
        return stock;
    }

    private Order order(Integer id, OrderStatus status, LocalDate pickupDate) {
        Order order = new Order();
        order.setOrderId(id);
        order.setBranch(branch);
        order.setStatus(status);
        order.setPickupDate(pickupDate);
        return order;
    }

    private void addDish(Order order, Dish dish, int quantity) {
        OrderDish line = new OrderDish();
        line.setOrder(order);
        line.setDish(dish);
        line.setQuantity(quantity);
        order.getDishes().add(line);
    }

    private Combo combo(Dish first, Dish second) {
        Combo combo = new Combo();
        for (Dish dish : List.of(first, second)) {
            ComboDish item = new ComboDish();
            item.setCombo(combo);
            item.setDish(dish);
            item.setQuantity(1);
            combo.getItems().add(item);
        }
        return combo;
    }

    private void addCombo(Order order, Combo combo, int quantity) {
        OrderCombo line = new OrderCombo();
        line.setOrder(order);
        line.setCombo(combo);
        line.setQuantity(quantity);
        order.getCombos().add(line);
    }

    private StockMovement usedLine(Order order, Ingredient ingredient, String change) {
        StockMovement line = new StockMovement();
        line.setBranch(branch);
        line.setIngredient(ingredient);
        line.setOrder(order);
        line.setMovementType(StockMovementType.ORDER_USE);
        line.setChangeQty(new BigDecimal(change));
        return line;
    }

    private void todayOrders(Order... orders) {
        List<Order> list = new ArrayList<>(List.of(orders));
        when(orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(eq(branch), any(LocalDate.class)))
                .thenReturn(list);
    }
}
