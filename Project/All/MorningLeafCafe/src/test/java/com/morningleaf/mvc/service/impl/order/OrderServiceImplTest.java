package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.FulfillmentType;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.payment.Payment;
import com.morningleaf.mvc.entity.payment.PaymentStatus;
import com.morningleaf.mvc.entity.payment.PaymentType;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.BranchDishRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.account.AntiSpamService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.inventory.StockService;
import com.morningleaf.mvc.service.order.CartService;
import com.morningleaf.mvc.service.order.DeliveryService;
import com.morningleaf.mvc.service.payment.PaymentService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Order status workflow of the staff (changeStatus) and the refund when an order is cancelled. Repositories and other services are mocked. */
class OrderServiceImplTest {
    private OrderRepository orderRepository;
    private StockService stockService;
    private PaymentService paymentService;
    private VoucherService voucherService;
    private AppSettings settings;
    private OrderServiceImpl orderService;

    private Branch branch;
    private Account staff;
    private Account customer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        orderRepository = Mockito.mock(OrderRepository.class);
        stockService = Mockito.mock(StockService.class);
        paymentService = Mockito.mock(PaymentService.class);
        voucherService = Mockito.mock(VoucherService.class);
        settings = Mockito.mock(AppSettings.class);
        when(settings.getFreeCancelHours()).thenReturn(2);

        ObjectProvider<VoucherService> vouchers = Mockito.mock(ObjectProvider.class);
        when(vouchers.getIfAvailable()).thenReturn(voucherService);
        orderService = new OrderServiceImpl(orderRepository, Mockito.mock(BranchRepository.class),
                Mockito.mock(PickupSlotRepository.class), Mockito.mock(BranchDishRepository.class),
                Mockito.mock(DishRepository.class), Mockito.mock(ComboRepository.class),
                Mockito.mock(SlotService.class), settings, paymentService,
                Mockito.mock(AccountService.class), Mockito.mock(DeliveryService.class), stockService,
                (ObjectProvider<CartService>) Mockito.mock(ObjectProvider.class), vouchers,
                (ObjectProvider<AntiSpamService>) Mockito.mock(ObjectProvider.class));

        branch = new Branch();
        branch.setBranchId(1);
        staff = account(10, "staff1", Role.STAFF, branch);
        customer = account(20, "customer1", Role.CUSTOMER, null);
    }

    // ------------------------------------------------------------------ status workflow

    @Test
    void startPreparingTakesTheIngredients() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);

        orderService.changeStatus(staff, 1, OrderStatus.PREPARING, null);

        assertEquals(OrderStatus.PREPARING, order.getStatus());
        verify(stockService).useForOrder(order);
        assertSame(staff, order.getStaff());
    }

    @Test
    void readySavesTheTime() {
        Order order = order(1, OrderStatus.PREPARING, FulfillmentType.PICKUP);

        orderService.changeStatus(staff, 1, OrderStatus.READY, null);

        assertEquals(OrderStatus.READY, order.getStatus());
        assertNotNull(order.getReadyAt());
    }

    @Test
    void cannotSkipAStep() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);

        assertThrows(BusinessException.class, () -> orderService.changeStatus(staff, 1, OrderStatus.READY, null));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(stockService, never()).useForOrder(any());
    }

    @Test
    void completeNeedsTheOrderFullyPaid() {
        Order order = order(1, OrderStatus.READY, FulfillmentType.PICKUP);
        order.setTotalAmount(new BigDecimal("50000"));
        pay(order, PaymentType.DEPOSIT, "20000");
        order.setPaymentStatus(OrderPaymentStatus.DEPOSIT_PAID);

        assertThrows(BusinessException.class, () -> orderService.changeStatus(staff, 1, OrderStatus.COMPLETED, null));
        assertEquals(OrderStatus.READY, order.getStatus());
    }

    @Test
    void completeAPaidOrderCountsItForTheCustomer() {
        Order order = order(1, OrderStatus.READY, FulfillmentType.PICKUP);
        order.setTotalAmount(new BigDecimal("50000"));
        pay(order, PaymentType.FULL, "50000");
        order.setPaymentStatus(OrderPaymentStatus.PAID);

        orderService.changeStatus(staff, 1, OrderStatus.COMPLETED, null);

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertNotNull(order.getCompletedAt());
        assertEquals(1, customer.getCompletedOrders());
    }

    @Test
    void deliveryOrderGoesOutOnlyWhenPaid() {
        Order order = order(1, OrderStatus.READY, FulfillmentType.DELIVERY);
        order.setTotalAmount(new BigDecimal("60000"));

        assertThrows(BusinessException.class,
                () -> orderService.changeStatus(staff, 1, OrderStatus.OUT_FOR_DELIVERY, null));

        pay(order, PaymentType.FULL, "60000");
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        orderService.changeStatus(staff, 1, OrderStatus.OUT_FOR_DELIVERY, null);
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
    }

    @Test
    void staffCannotApproveABulkOrder() {
        Order order = order(1, OrderStatus.AWAITING_APPROVAL, FulfillmentType.PICKUP);
        order.setOrderType(OrderType.BULK);

        assertThrows(BusinessException.class, () -> orderService.changeStatus(staff, 1, OrderStatus.CONFIRMED, null));
        assertEquals(OrderStatus.AWAITING_APPROVAL, order.getStatus());
    }

    @Test
    void staffOfAnotherBranchDoesNotSeeTheOrder() {
        order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);
        Branch other = new Branch();
        other.setBranchId(2);
        Account otherStaff = account(11, "staff2", Role.STAFF, other);

        assertThrows(NotFoundException.class,
                () -> orderService.changeStatus(otherStaff, 1, OrderStatus.PREPARING, null));
    }

    // ------------------------------------------------------------------ cancel and refund (BR31)

    @Test
    void customerCancelsEarlyAndGetsEverythingBack() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);
        order.setPromisedAt(LocalDateTime.now().plusHours(5)); // more than 2 hours before pickup
        order.setTotalAmount(new BigDecimal("100000"));
        order.setDepositRequired(new BigDecimal("50000"));
        pay(order, PaymentType.FULL, "100000");

        orderService.cancelByCustomer(customer, 1);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertNotNull(order.getCancelledAt());
        assertEquals(1, customer.getCancelCount());
        verify(paymentService).requestRefund(eq(order), eq(customer), eq(new BigDecimal("100000")), anyString());
        verify(stockService).returnForOrder(order);
    }

    @Test
    void customerCancelsLateAndTheDepositIsKept() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);
        order.setPromisedAt(LocalDateTime.now().plusMinutes(30)); // less than 2 hours before pickup
        order.setTotalAmount(new BigDecimal("100000"));
        order.setDepositRequired(new BigDecimal("50000"));
        pay(order, PaymentType.FULL, "100000");

        assertEquals(new BigDecimal("50000"), orderService.refundIfCancelledNow(order));
        orderService.cancelByCustomer(customer, 1);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(paymentService).requestRefund(eq(order), eq(customer), eq(new BigDecimal("50000")), anyString());
    }

    @Test
    void customerCancelsLateAfterPayingOnlyTheDepositAndGetsNothingBack() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);
        order.setPromisedAt(LocalDateTime.now().plusMinutes(30));
        order.setTotalAmount(new BigDecimal("100000"));
        order.setDepositRequired(new BigDecimal("50000"));
        pay(order, PaymentType.DEPOSIT, "50000");

        orderService.cancelByCustomer(customer, 1);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(paymentService, never()).requestRefund(any(), any(), any(), anyString());
        verify(paymentService).recalculate(order);
    }

    @Test
    void unpaidOrderIsCancelledWithoutRefund() {
        Order order = order(1, OrderStatus.PENDING, FulfillmentType.PICKUP);
        order.setTotalAmount(new BigDecimal("40000"));

        orderService.cancelByCustomer(customer, 1);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(paymentService).cancelPending(order);
        verify(paymentService, never()).requestRefund(any(), any(), any(), anyString());
    }

    @Test
    void customerCannotCancelOnceTheKitchenStarted() {
        Order order = order(1, OrderStatus.PREPARING, FulfillmentType.PICKUP);
        pay(order, PaymentType.FULL, "40000");

        assertThrows(BusinessException.class, () -> orderService.cancelByCustomer(customer, 1));
        assertEquals(OrderStatus.PREPARING, order.getStatus());
        verify(paymentService, never()).requestRefund(any(), any(), any(), anyString());
    }

    @Test
    void customerCannotCancelSomeoneElsesOrder() {
        order(1, OrderStatus.PENDING, FulfillmentType.PICKUP);
        Account stranger = account(21, "customer2", Role.CUSTOMER, null);

        assertThrows(NotFoundException.class, () -> orderService.cancelByCustomer(stranger, 1));
    }

    @Test
    void storeCancelRefundsEverythingAndGivesAVoucher() {
        Order order = order(1, OrderStatus.PREPARING, FulfillmentType.PICKUP);
        order.setPromisedAt(LocalDateTime.now().plusMinutes(30)); // even late, the store pays everything back
        order.setTotalAmount(new BigDecimal("100000"));
        order.setDepositRequired(new BigDecimal("50000"));
        pay(order, PaymentType.FULL, "100000");

        orderService.changeStatus(staff, 1, OrderStatus.CANCELLED, "Hết nguyên liệu");

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertTrue(order.getStatusReason().contains("Hết nguyên liệu"));
        verify(paymentService).requestRefund(eq(order), eq(staff), eq(new BigDecimal("100000")), anyString());
        verify(stockService).returnForOrder(order);
        verify(voucherService).issueAutomatic(eq(customer), eq(VoucherPurpose.CANCEL_COMPENSATION), eq(order), anyString());
    }

    @Test
    void storeCancelNeedsAReason() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);

        assertThrows(BusinessException.class, () -> orderService.changeStatus(staff, 1, OrderStatus.CANCELLED, " "));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void storeCannotCancelAReadyOrder() {
        Order order = order(1, OrderStatus.READY, FulfillmentType.PICKUP);
        pay(order, PaymentType.FULL, "40000");

        assertThrows(BusinessException.class,
                () -> orderService.changeStatus(staff, 1, OrderStatus.CANCELLED, "Khách đổi ý"));
        verify(paymentService, never()).requestRefund(any(), any(), any(), anyString());
    }

    @Test
    void refundCountsWhatWasAlreadyRefunded() {
        Order order = order(1, OrderStatus.CONFIRMED, FulfillmentType.PICKUP);
        order.setTotalAmount(new BigDecimal("100000"));
        pay(order, PaymentType.FULL, "100000");
        pay(order, PaymentType.REFUND, "30000");

        orderService.changeStatus(staff, 1, OrderStatus.CANCELLED, "Quán đóng cửa");

        verify(paymentService).requestRefund(eq(order), eq(staff), eq(new BigDecimal("70000")), anyString());
    }

    // ------------------------------------------------------------------ helpers

    private Order order(int id, OrderStatus status, FulfillmentType type) {
        Order order = new Order();
        order.setOrderId(id);
        order.setBranch(branch);
        order.setCustomer(customer);
        order.setStatus(status);
        order.setFulfillmentType(type);
        order.setOrderType(OrderType.NORMAL);
        order.setPromisedAt(LocalDateTime.now().plusDays(1));
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));
        return order;
    }

    private static void pay(Order order, PaymentType type, String amount) {
        Payment payment = new Payment();
        payment.setPaymentType(type);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(new BigDecimal(amount));
        order.getPayments().add(payment);
    }

    private static Account account(int id, String username, Role role, Branch branch) {
        Account account = new Account();
        account.setAccountId(id);
        account.setUsername(username);
        account.setRole(role);
        account.setBranch(branch);
        return account;
    }
}
