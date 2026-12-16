package com.morningleaf.mvc.dto.order.request;

import com.morningleaf.mvc.entity.order.FulfillmentType;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Checkout form (F-CU05, F-CU06, F-CU07). */
public class CheckoutDTO {

    @NotNull(message = "Please choose a pickup date")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate pickupDate;

    @NotNull(message = "Please choose a pickup slot")
    private Integer slotId;

    @NotNull(message = "Please choose a payment method")
    private PaymentMethod paymentMethod;

    @Size(max = 500, message = "Note must not exceed 500 characters")
    private String note;

    private String checkoutToken;

    /** Optional PUBLIC code or code of a PERSONAL voucher in the wallet. */
    @Size(max = 50, message = "Voucher code is too long")
    private String voucherCode;

    /** Required when checking out as a non-registered guest. */
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String guestName;

    /** Required when checking out as a non-registered guest. */
    @Size(max = 20, message = "Phone number is too long")
    private String guestPhone;

    /** Pickup at the branch (default) or delivery to the recipient. */
    private FulfillmentType fulfillmentType = FulfillmentType.PICKUP;

    /** Delivery only: who receives the order (may differ from the buyer). */
    @Size(max = 100, message = "Recipient name must not exceed 100 characters")
    private String recipientName;

    @Size(max = 20, message = "Recipient phone is too long")
    private String recipientPhone;

    @Size(max = 255, message = "Delivery address must not exceed 255 characters")
    private String deliveryAddress;

    /** Point picked on the map; distance and fee are computed again on the server. */
    private BigDecimal deliveryLat;

    private BigDecimal deliveryLng;

    public LocalDate getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(LocalDate pickupDate) {
        this.pickupDate = pickupDate;
    }

    public Integer getSlotId() {
        return slotId;
    }

    public void setSlotId(Integer slotId) {
        this.slotId = slotId;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note == null ? null : note.trim();
    }

    public String getCheckoutToken() {
        return checkoutToken;
    }

    public void setCheckoutToken(String checkoutToken) {
        this.checkoutToken = checkoutToken == null ? null : checkoutToken.trim();
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode == null || voucherCode.isBlank() ? null : voucherCode.trim();
    }

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName == null || guestName.isBlank() ? null : guestName.trim();
    }

    public String getGuestPhone() {
        return guestPhone;
    }

    public void setGuestPhone(String guestPhone) {
        this.guestPhone = guestPhone == null || guestPhone.isBlank() ? null : guestPhone.trim();
    }

    public FulfillmentType getFulfillmentType() {
        return fulfillmentType;
    }

    public void setFulfillmentType(FulfillmentType fulfillmentType) {
        this.fulfillmentType = fulfillmentType == null ? FulfillmentType.PICKUP : fulfillmentType;
    }

    public boolean isDelivery() {
        return fulfillmentType == FulfillmentType.DELIVERY;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName == null || recipientName.isBlank() ? null : recipientName.trim();
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public void setRecipientPhone(String recipientPhone) {
        this.recipientPhone = recipientPhone == null || recipientPhone.isBlank() ? null : recipientPhone.trim();
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress == null || deliveryAddress.isBlank() ? null : deliveryAddress.trim();
    }

    public BigDecimal getDeliveryLat() {
        return deliveryLat;
    }

    public void setDeliveryLat(BigDecimal deliveryLat) {
        this.deliveryLat = deliveryLat;
    }

    public BigDecimal getDeliveryLng() {
        return deliveryLng;
    }

    public void setDeliveryLng(BigDecimal deliveryLng) {
        this.deliveryLng = deliveryLng;
    }
}
