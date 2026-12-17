package com.morningleaf.mvc.dto.order.request;

import com.morningleaf.mvc.entity.order.RecurringOrder;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import jakarta.validation.constraints.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;

/** Weekly recurring order form (F-CU10, BR32). */
public class RecurringOrderDTO {

    @NotNull(message = "Vui lòng chọn khung giờ nhận")
    private Integer slotId;

    @NotEmpty(message = "Vui lòng chọn ít nhất một ngày trong tuần")
    private List<DayOfWeek> days = new ArrayList<>();

    @NotNull(message = "Vui lòng chọn ngày bắt đầu")
    @Future(message = "Ngày bắt đầu phải ở trong tương lai")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    // Always BANK_TRANSFER: generated orders go through checkout, which takes QR payment only.
    private PaymentMethod paymentMethod;

    @Size(max = 500, message = "Ghi chú không được quá 500 ký tự")
    private String note;

    public Integer getSlotId() {
        return slotId;
    }

    public void setSlotId(Integer slotId) {
        this.slotId = slotId;
    }

    public List<DayOfWeek> getDays() {
        return days;
    }

    public void setDays(List<DayOfWeek> days) {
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

    public static RecurringOrderDTO toDto(RecurringOrder entity) {
        RecurringOrderDTO dto = new RecurringOrderDTO();
        if (entity == null) {
            return dto;
        }
        if (entity.getSlot() != null) {
            dto.setSlotId(entity.getSlot().getSlotId());
        }
        if (entity.getDaysOfWeek() != null && !entity.getDaysOfWeek().isBlank()) {
            dto.setDays(Arrays.stream(entity.getDaysOfWeek().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(DayOfWeek::valueOf)
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        dto.setStartDate(entity.getStartDate());
        dto.setEndDate(entity.getEndDate());
        dto.setPaymentMethod(entity.getPaymentMethod());
        dto.setNote(entity.getNote());
        return dto;
    }

    public RecurringOrder toEntity() {
        RecurringOrder entity = new RecurringOrder();
        if (days != null && !days.isEmpty()) {
            entity.setDaysOfWeek(days.stream()
                    .map(DayOfWeek::name)
                    .collect(Collectors.joining(",")));
        }
        entity.setStartDate(startDate);
        entity.setEndDate(endDate);
        if (paymentMethod != null) {
            entity.setPaymentMethod(paymentMethod);
        }
        entity.setNote(note);
        entity.setActive(true);
        return entity;
    }
}
