package com.morningleaf.mvc.dto.order.response;

import com.morningleaf.mvc.dto.payment.response.PaymentViewDTO;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Read-only view DTO for Staff Queue (F3), Staff Order Detail (F4), and Manager Bulk Approval (F5). */
public class StaffOrderViewDTO {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private Integer orderId;
    private String code;
    private OrderType orderType;
    private OrderStatus status;
    private OrderPaymentStatus paymentStatus;
    private String paymentMethod;
    private LocalDate pickupDate;
    private String slotTimeRange;
    private LocalDateTime promisedAt;
    private LocalDateTime orderDate;

    private String customerName;
    private String customerPhone;
    private String customerEmail;
    private String branchName;

    private int totalQuantity;
    private BigDecimal subTotal = BigDecimal.ZERO;
    private BigDecimal preOrderDiscount = BigDecimal.ZERO;
    private BigDecimal voucherDiscount = BigDecimal.ZERO;
    private String voucherCode;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private BigDecimal depositRequired = BigDecimal.ZERO;
    private BigDecimal paidAmount = BigDecimal.ZERO;
    private BigDecimal remainingAmount = BigDecimal.ZERO;

    private boolean preOrder;
    private boolean recurring;
    private boolean late;
    private boolean lateCompensated;
    private String note;
    private String statusReason;

    // Delivery (pickup orders leave these empty)
    private boolean delivery;
    private String recipientName;
    private String recipientPhone;
    private String deliveryAddress;
    private String deliveryMapUrl;
    private BigDecimal deliveryDistanceKm;
    private BigDecimal deliveryFee = BigDecimal.ZERO;
    private LocalDateTime outForDeliveryAt;
    private LocalDateTime deliveredAt;

    private List<OrderItemViewDTO> items = new ArrayList<>();
    private List<PaymentViewDTO> payments = new ArrayList<>();

    public static StaffOrderViewDTO toDto(Order order, boolean late) {
        StaffOrderViewDTO dto = new StaffOrderViewDTO();
        if (order == null) {
            return dto;
        }
        dto.setOrderId(order.getOrderId());
        dto.setCode(order.getCode());
        dto.setOrderType(order.getOrderType());
        dto.setStatus(order.getStatus());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setPaymentMethod(order.getPaymentMethod() != null ? order.getPaymentMethod().name() : "");
        dto.setPickupDate(order.getPickupDate());
        dto.setSlotTimeRange(order.getSlot() != null
                ? order.getSlot().getStartTime().format(TIME_FMT) + " – " + order.getSlot().getEndTime().format(TIME_FMT)
                : "Chưa có khung giờ");
        dto.setPromisedAt(order.getPromisedAt());
        dto.setOrderDate(order.getOrderDate());
        if (order.getCustomer() != null) {
            dto.setCustomerName(order.getDisplayCustomerName());
            dto.setCustomerPhone(order.getDisplayCustomerPhone());
            dto.setCustomerEmail(order.isWalkIn() ? "" : order.getCustomer().getEmail());
        }
        if (order.getBranch() != null) {
            dto.setBranchName(order.getBranch().getBranchName());
        }
        dto.setTotalQuantity(order.getTotalQuantity());
        dto.setSubTotal(order.getSubTotal());
        dto.setPreOrderDiscount(order.getPreOrderDiscount());
        dto.setVoucherDiscount(order.getVoucherDiscount());
        dto.setVoucherCode(order.getVoucher() != null ? order.getVoucher().getCode() : null);
        dto.setTotalAmount(order.getTotalAmount());
        dto.setDepositRequired(order.getDepositRequired());
        dto.setPaidAmount(order.getPaidAmount());
        dto.setRemainingAmount(order.getRemainingAmount());
        dto.setPreOrder(order.isPreOrder());
        dto.setRecurring(order.getRecurringOrder() != null);
        dto.setLate(late);
        dto.setLateCompensated(order.isLateCompensated());
        dto.setNote(order.getNote());
        dto.setStatusReason(order.getStatusReason());
        dto.delivery = order.isDelivery();
        dto.recipientName = order.getRecipientName();
        dto.recipientPhone = order.getRecipientPhone();
        dto.deliveryAddress = order.getDeliveryAddress();
        dto.deliveryMapUrl = order.getDeliveryMapUrl();
        dto.deliveryDistanceKm = order.getDeliveryDistanceKm();
        dto.deliveryFee = order.getDeliveryFee();
        dto.outForDeliveryAt = order.getOutForDeliveryAt();
        dto.deliveredAt = order.getDeliveredAt();

        List<OrderItemViewDTO> itemRows = new ArrayList<>();
        order.getDishes().forEach(d -> itemRows.add(OrderItemViewDTO.toDto(d)));
        order.getCombos().forEach(c -> itemRows.add(OrderItemViewDTO.toDto(c)));
        dto.setItems(itemRows);

        dto.setPayments(order.getPayments().stream().map(PaymentViewDTO::toDto).toList());
        return dto;
    }

    public boolean isBulk() {
        return orderType == OrderType.BULK;
    }

    public boolean isFullyPaid() {
        return paymentStatus == OrderPaymentStatus.PAID
                && (remainingAmount == null || remainingAmount.signum() == 0);
    }

    public boolean isDepositPaid() {
        return paymentStatus == OrderPaymentStatus.DEPOSIT_PAID || paymentStatus == OrderPaymentStatus.PAID;
    }

    public boolean isTerminal() {
        return status == OrderStatus.COMPLETED
                || status == OrderStatus.CANCELLED
                || status == OrderStatus.REJECTED
                || status == OrderStatus.NO_SHOW
                || status == OrderStatus.EXPIRED
                || status == OrderStatus.DELIVERED
                || status == OrderStatus.DELIVERY_FAILED;
    }

    public OrderStatus getNextQuickStatus() {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case PENDING -> OrderStatus.CONFIRMED;
            case CONFIRMED -> OrderStatus.PREPARING;
            case PREPARING -> OrderStatus.READY;
            case READY -> !isFullyPaid() ? null : (delivery ? OrderStatus.OUT_FOR_DELIVERY : OrderStatus.COMPLETED);
            case OUT_FOR_DELIVERY -> OrderStatus.DELIVERED;
            default -> null;
        };
    }

    public String getNextQuickLabel() {
        OrderStatus next = getNextQuickStatus();
        if (next == null) {
            return null;
        }
        return switch (next) {
            case CONFIRMED -> "Xác nhận";
            case PREPARING -> "Bắt đầu chuẩn bị";
            case READY -> "Đã sẵn sàng";
            case COMPLETED -> "Hoàn thành";
            case OUT_FOR_DELIVERY -> "Bắt đầu giao";
            case DELIVERED -> "Đã giao";
            default -> next.name();
        };
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public void setOrderType(OrderType orderType) {
        this.orderType = orderType;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public OrderPaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(OrderPaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDate getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(LocalDate pickupDate) {
        this.pickupDate = pickupDate;
    }

    public String getSlotTimeRange() {
        return slotTimeRange;
    }

    public void setSlotTimeRange(String slotTimeRange) {
        this.slotTimeRange = slotTimeRange;
    }

    public LocalDateTime getPromisedAt() {
        return promisedAt;
    }

    public void setPromisedAt(LocalDateTime promisedAt) {
        this.promisedAt = promisedAt;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDateTime orderDate) {
        this.orderDate = orderDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(int totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public BigDecimal getSubTotal() {
        return subTotal;
    }

    public void setSubTotal(BigDecimal subTotal) {
        this.subTotal = subTotal;
    }

    public BigDecimal getPreOrderDiscount() {
        return preOrderDiscount;
    }

    public void setPreOrderDiscount(BigDecimal preOrderDiscount) {
        this.preOrderDiscount = preOrderDiscount;
    }

    public BigDecimal getVoucherDiscount() {
        return voucherDiscount;
    }

    public void setVoucherDiscount(BigDecimal voucherDiscount) {
        this.voucherDiscount = voucherDiscount;
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getDepositRequired() {
        return depositRequired;
    }

    public void setDepositRequired(BigDecimal depositRequired) {
        this.depositRequired = depositRequired;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    public void setRemainingAmount(BigDecimal remainingAmount) {
        this.remainingAmount = remainingAmount;
    }

    public boolean isPreOrder() {
        return preOrder;
    }

    public void setPreOrder(boolean preOrder) {
        this.preOrder = preOrder;
    }

    public boolean isRecurring() {
        return recurring;
    }

    public void setRecurring(boolean recurring) {
        this.recurring = recurring;
    }

    public boolean isLate() {
        return late;
    }

    public void setLate(boolean late) {
        this.late = late;
    }

    public boolean isLateCompensated() {
        return lateCompensated;
    }

    public void setLateCompensated(boolean lateCompensated) {
        this.lateCompensated = lateCompensated;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }

    public List<OrderItemViewDTO> getItems() {
        return items;
    }

    public void setItems(List<OrderItemViewDTO> items) {
        this.items = items;
    }

    public List<PaymentViewDTO> getPayments() {
        return payments;
    }

    public void setPayments(List<PaymentViewDTO> payments) {
        this.payments = payments;
    }

    public boolean isDelivery() {
        return delivery;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public String getDeliveryMapUrl() {
        return deliveryMapUrl;
    }

    public BigDecimal getDeliveryDistanceKm() {
        return deliveryDistanceKm;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public LocalDateTime getOutForDeliveryAt() {
        return outForDeliveryAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }
}
