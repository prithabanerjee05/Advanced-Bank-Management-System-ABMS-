package com.bms.backend;

import com.bms.backend.dto.CurrencyUtils;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyUtilsTest {

    @Test
    void testFormatInrLakhs() {
        BigDecimal amount = new BigDecimal("125000.00");
        String formatted = CurrencyUtils.formatInr(amount);
        assertTrue(formatted.contains("1,25,000.00") || formatted.contains("125,000.00"));
        assertTrue(formatted.startsWith("₹"));
    }

    @Test
    void testFormatInrCrores() {
        BigDecimal amount = new BigDecimal("10000000.50");
        String formatted = CurrencyUtils.formatInr(amount);
        assertTrue(formatted.startsWith("₹"));
        assertTrue(formatted.endsWith(".50"));
    }

    @Test
    void testFormatInrNull() {
        assertEquals("₹0.00", CurrencyUtils.formatInr(null));
    }
}
