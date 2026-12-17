package com.morningleaf.mvc.dto.order.response;

import com.morningleaf.mvc.entity.order.RecurringOrder;
import com.morningleaf.mvc.entity.order.RecurringOrderItem;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Read-only view DTO for displaying a customer's weekly recurring plan (F8). */
public class RecurringOrderViewDTO {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private Integer recurringOrderId;
    private String branchName;
    private String slotTimeRange;
    private List<String> days = new ArrayList<>();
    private LocalDate startDate;
    private LocalDate endDate;
    private String paymentMethod;
    private boolean active;
    private LocalDate lastGeneratedDate;
    private String note;
    private boolean skipNotice;
    private List<ItemRow> items = new ArrayList<>();

    public Integer getRecurringOrderId() {
        return recurringOrderId;
    }

    public void setRecurringOrderId(Integer recurringOrderId) {
        this.recurringOrderId = recurringOrderId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getSlotTimeRange() {
        return slotTimeRange;
    }

    public void setSlotTimeRange(String slotTimeRange) {
        this.slotTimeRange = slotTimeRange;
    }

    public List<String> getDays() {
        return days;
    }

    public void setDays(List<String> days) {
        this.days = days;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDate getLastGeneratedDate() {
        return lastGeneratedDate;
    }

    public void setLastGeneratedDate(LocalDate lastGeneratedDate) {
        this.lastGeneratedDate = lastGeneratedDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public boolean isSkipNotice() {
        return skipNotice;
    }

    public void setSkipNotice(boolean skipNotice) {
        this.skipNotice = skipNotice;
    }

    public List<ItemRow> getItems() {
        return items;
    }

    public void setItems(List<ItemRow> items) {
        this.items = items;
    }

    public static RecurringOrderViewDTO toDto(RecurringOrder plan) {
        RecurringOrderViewDTO dto = new RecurringOrderViewDTO();
        if (plan == null) {
            return dto;
        }
        dto.setRecurringOrderId(plan.getRecurringOrderId());
        dto.setBranchName(plan.getBranch() != null ? plan.getBranch().getBranchName() : "");
        if (plan.getSlot() != null) {
            dto.setSlotTimeRange(plan.getSlot().getStartTime().format(TIME_FMT)
                    + " – " + plan.getSlot().getEndTime().format(TIME_FMT));
        }
        if (plan.getDaysOfWeek() != null && !plan.getDaysOfWeek().isBlank()) {
            dto.setDays(Arrays.stream(plan.getDaysOfWeek().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList());
        }
        dto.setStartDate(plan.getStartDate());
        dto.setEndDate(plan.getEndDate());
        dto.setPaymentMethod(plan.getPaymentMethod() != null ? plan.getPaymentMethod().name() : "");
        dto.setActive(plan.isActive());
        dto.setLastGeneratedDate(plan.getLastGeneratedDate());
        dto.setNote(plan.getNote());
        dto.setSkipNotice(plan.getNote() != null
                && (plan.getNote().contains("[Bỏ qua ") || plan.getNote().contains("[Skipped ")));
        dto.setItems(plan.getItems().stream()
                .map(RecurringOrderViewDTO::toItemRow)
                .toList());
        return dto;
    }

    public RecurringOrder toEntity() {
        RecurringOrder entity = new RecurringOrder();
        entity.setRecurringOrderId(recurringOrderId);
        if (days != null && !days.isEmpty()) {
            entity.setDaysOfWeek(String.join(",", days));
        }
        entity.setStartDate(startDate);
        entity.setEndDate(endDate);
        if (paymentMethod != null && !paymentMethod.isBlank()) {
            entity.setPaymentMethod(PaymentMethod.valueOf(paymentMethod));
        }
        entity.setActive(active);
        entity.setLastGeneratedDate(lastGeneratedDate);
        entity.setNote(note);
        return entity;
    }

    private static ItemRow toItemRow(RecurringOrderItem item) {
        String name = item.getDish() != null
                ? item.getDish().getDishName()
                : (item.getCombo() != null ? item.getCombo().getComboName() : "Món");
        return new ItemRow(item.getQuantity(), name);
    }

    public static class ItemRow {
        private final int quantity;
        private final String name;

        public ItemRow(int quantity, String name) {
            this.quantity = quantity;
            this.name = name;
        }

        public int getQuantity() {
            return quantity;
        }

        public String getName() {
            return name;
        }
    }
}
