package com.morningleaf.mvc.config;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
}
