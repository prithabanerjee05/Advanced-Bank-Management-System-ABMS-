package com.bms.backend.dto;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * CurrencyUtils
 * 
 * Provides consistent currency representation for the Indian Rupee (INR, ₹).
 * Adheres to Indian number formatting rules:
 * - Lakhs and Crores formatting (e.g., ₹1,25,000.00).
 * - Underlying values remain precise BigDecimals.
 */
public final class CurrencyUtils {

    public static final String DEFAULT_CURRENCY = "INR";
    public static final String CURRENCY_SYMBOL = "₹";

    private CurrencyUtils() {}

    /**
     * Formats a BigDecimal into Indian numbering format: ₹#,##,##0.00
     */
    public static String formatInr(BigDecimal amount) {
        if (amount == null) {
            return CURRENCY_SYMBOL + "0.00";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("en", "IN"));
        symbols.setCurrencySymbol(CURRENCY_SYMBOL);
        DecimalFormat format = new DecimalFormat("₹##,##,##0.00", symbols);
        return format.format(amount);
    }
}
