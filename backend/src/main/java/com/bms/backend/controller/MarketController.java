package com.bms.backend.controller;

import com.bms.backend.dto.MarketNewsDto;
import com.bms.backend.dto.MarketOverviewDto;
import com.bms.backend.dto.StockQuoteDto;
import com.bms.backend.service.MarketDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controller exposing authorized Stock Market Hub APIs.
 * Supports NIFTY 50, SENSEX, individual quotes, search, and official regulatory financial news.
 */
@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketDataService marketDataService;

    public MarketController(MarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @GetMapping("/indices")
    public ResponseEntity<List<MarketOverviewDto>> getIndices() {
        return ResponseEntity.ok(marketDataService.getAllIndices());
    }

    @GetMapping("/indices/{ticker}")
    public ResponseEntity<MarketOverviewDto> getIndex(@PathVariable String ticker) {
        return marketDataService.getIndexByTicker(ticker)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stocks")
    public ResponseEntity<List<StockQuoteDto>> searchStocks(@RequestParam(required = false) String query) {
        return ResponseEntity.ok(marketDataService.searchStocks(query));
    }

    @GetMapping("/stocks/{symbol}")
    public ResponseEntity<StockQuoteDto> getStock(@PathVariable String symbol) {
        return marketDataService.getStockBySymbol(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/news")
    public ResponseEntity<List<MarketNewsDto>> getMarketNews() {
        return ResponseEntity.ok(marketDataService.getMarketNews());
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getProviderStatus() {
        return ResponseEntity.ok(marketDataService.getProviderStatus());
    }
}
