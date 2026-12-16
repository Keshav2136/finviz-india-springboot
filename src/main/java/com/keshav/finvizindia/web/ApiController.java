package com.keshav.finvizindia.web;

import com.keshav.finvizindia.service.ScreenerService;
import com.keshav.finvizindia.service.ScreenerService.Direction;
import com.keshav.finvizindia.service.ScreenerService.ScreenFilters;
import com.keshav.finvizindia.service.ScreenerService.Sort;
import com.keshav.finvizindia.service.ScreenerService.StockRow;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
public class ApiController {

    private final ScreenerService service;

    public ApiController(ScreenerService service) { this.service = service; }

    @GetMapping("/healthz")
    public Map<String, String> health() { return Map.of("status", "ok"); }

    @GetMapping("/api/stocks")
    public List<StockRow> stocks(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sector,
            @RequestParam(required = false) String exchange,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minChange,
            @RequestParam(required = false) BigDecimal maxChange,
            @RequestParam(required = false) Long minVolume,
            @RequestParam(required = false, defaultValue = "ALL") Direction direction,
            @RequestParam(required = false, defaultValue = "CHANGE_PERCENT") Sort sort,
            @RequestParam(required = false, defaultValue = "false") boolean ascending) {
        return service.screen(new ScreenFilters(q, sector, exchange, minPrice, maxPrice,
                minChange, maxChange, minVolume, direction, sort, ascending));
    }

    @GetMapping("/api/heatmap")
    public List<StockRow> heatmap() { return service.heatmap(); }

    @GetMapping("/api/stocks/{symbol}")
    public ResponseEntity<StockRow> stock(@PathVariable String symbol) {
        return service.find(symbol)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/api/refresh")
    public ScreenerService.RefreshResult refresh() { return service.refreshAll(); }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badFilter(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
    }
}
