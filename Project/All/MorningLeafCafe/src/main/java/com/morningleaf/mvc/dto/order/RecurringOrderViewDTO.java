package com.morningleaf.mvc.dto.order;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Read-only view DTO for displaying a customer's weekly recurring plan (F8). */
public class RecurringOrderViewDTO {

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
