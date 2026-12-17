package com.morningleaf.mvc.config;

import com.morningleaf.mvc.entity.order.OrderStatus;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * V1: display helpers for Thymeleaf, used as ${@fmt.vnd(order.totalAmount)} -> "65.000 ₫".
 * Money is stored in VND (whole numbers).
 */
@Component("fmt")
public class ViewFormat {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public String vnd(BigDecimal amount) {
        return number(amount) + " ₫";
    }

    /** Formats a whole VND number with dot thousand separators and no decimals: 50000.00 -> "50.000". */
    public String number(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", symbols).format(amount);
    }

    public String dateTime(LocalDateTime time) {
        return time == null ? "—" : time.format(DATE_TIME);
    }

    /** Vietnamese text of the codes that have no label of their own (payments, roles, accounts, branches, items). */
    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("UNPAID", "Chưa thanh toán"), Map.entry("DEPOSIT_PAID", "Đã đặt cọc"),
            Map.entry("PAID", "Đã thanh toán"), Map.entry("REFUND_PENDING", "Chờ hoàn tiền"),
            Map.entry("REFUNDED", "Đã hoàn tiền"),
            Map.entry("PENDING", "Đang chờ"), Map.entry("SUCCESS", "Hoàn tất"),
            Map.entry("FAILED", "Thất bại"), Map.entry("CANCELLED", "Đã hủy"),
            Map.entry("DEPOSIT", "Tiền cọc"), Map.entry("FULL", "Thanh toán toàn bộ"),
            Map.entry("REMAINING", "Phần còn lại"), Map.entry("REFUND", "Hoàn tiền"),
            Map.entry("CASH", "Tiền mặt"), Map.entry("BANK_TRANSFER", "QR ngân hàng"), Map.entry("E_WALLET", "QR ví điện tử"),
            Map.entry("ADMIN", "Quản trị viên"), Map.entry("MANAGER", "Quản lý"),
            Map.entry("STAFF", "Nhân viên"), Map.entry("CUSTOMER", "Khách hàng"),
            Map.entry("ACTIVE", "Đang hoạt động"), Map.entry("LOCKED", "Đã khóa"),
            Map.entry("OPEN", "Đang mở"), Map.entry("TEMPORARILY_CLOSED", "Tạm đóng"), Map.entry("CLOSED", "Đã đóng"),
            Map.entry("DISH", "Món"), Map.entry("COMBO", "Combo"));

    /** ${@fmt.label(order.paymentStatus)} -> "Đã thanh toán"; an unknown code is shown as it is. */
    public String label(Object code) {
        if (code == null) {
            return "";
        }
        if (code instanceof OrderStatus status) {
            return status.getLabel();
        }
        return LABELS.getOrDefault(code.toString(), code.toString());
    }
}
