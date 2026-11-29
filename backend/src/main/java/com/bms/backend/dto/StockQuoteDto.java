package com.bms.backend.dto;

import java.util.List;

public record StockQuoteDto(
        String symbol,
        String companyName,
        String exchange,
        double currentPrice,
        double change,
        double changePercent,
        double openPrice,
        double highPrice,
        double lowPrice,
        double previousClose,
        long volume,
        String currency,
        String lastUpdated,
        String dataSource,
        boolean isLive,
        List<Double> historicalPoints
) {}
