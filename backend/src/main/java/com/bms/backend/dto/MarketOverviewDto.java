package com.bms.backend.dto;

import java.util.List;

public record MarketOverviewDto(
        String indexName,
        String ticker,
        double currentValue,
        double change,
        double changePercent,
        String status, // OPEN, CLOSED
        String currency,
        String lastUpdated,
        String dataSource,
        boolean isLive,
        List<Double> intradayPoints
) {}
