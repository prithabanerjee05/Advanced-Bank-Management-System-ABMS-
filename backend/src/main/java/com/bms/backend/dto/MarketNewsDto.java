package com.bms.backend.dto;

public record MarketNewsDto(
        String id,
        String title,
        String summary,
        String publisher,
        String publishedAt,
        String url,
        String category,
        String attributionNotice
) {}
