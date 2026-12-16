package com.keshav.finvizindia;

import com.keshav.finvizindia.service.ScreenerService;
import com.keshav.finvizindia.service.ScreenerService.Direction;
import com.keshav.finvizindia.service.ScreenerService.ScreenFilters;
import com.keshav.finvizindia.service.ScreenerService.Sort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = "app.market.yahoo-enabled=false")
class ScreenerServiceTest {

    @Autowired ScreenerService service;

    @Test
    void seedsUniverseWithDemoSnapshots() {
        var rows = service.screen(ScreenFilters.defaults());
        assertTrue(rows.size() >= 30);
        assertTrue(rows.stream().allMatch(r -> r.price() != null));
        assertTrue(rows.stream().allMatch(ScreenerService.StockRow::demo));
        assertTrue(rows.stream().anyMatch(r -> r.yahooSymbol().endsWith(".NS")));
        assertTrue(rows.stream().anyMatch(r -> r.yahooSymbol().endsWith(".BO")));
    }

    @Test
    void filtersBySectorExchangeAndDirection() {
        var it = service.screen(new ScreenFilters(null, "IT", "NSE", null, null, null, null,
                null, Direction.ALL, Sort.SYMBOL, true));
        assertFalse(it.isEmpty());
        assertTrue(it.stream().allMatch(r -> r.sector().equals("IT") && r.exchange().equals("NSE")));

        var gainers = service.screen(new ScreenFilters(null, null, null, null, null, null, null,
                null, Direction.GAINERS, Sort.CHANGE_PERCENT, false));
        assertTrue(gainers.stream().allMatch(r -> r.changePercent().signum() > 0));

        var losers = service.screen(new ScreenFilters(null, null, null, null, null, null, null,
                null, Direction.LOSERS, Sort.CHANGE_PERCENT, true));
        assertTrue(losers.stream().allMatch(r -> r.changePercent().signum() < 0));
    }

    @Test
    void filtersByPriceChangeVolumeAndQuery() {
        var rows = service.screen(new ScreenFilters("reliance", null, null,
                BigDecimal.ZERO, new BigDecimal("100000"), new BigDecimal("-100"),
                new BigDecimal("100"), 1L, Direction.ALL, Sort.SYMBOL, true));
        assertFalse(rows.isEmpty());
        assertTrue(rows.stream().allMatch(r ->
                r.symbol().contains("RELIANCE") || r.name().toLowerCase().contains("reliance")));
    }

    @Test
    void sortsDescendingByChangeByDefault() {
        var rows = service.screen(ScreenFilters.defaults());
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i - 1).changePercent()
                    .compareTo(rows.get(i).changePercent()) >= 0);
        }
    }

    @Test
    void rejectsInvertedRanges() {
        assertThrows(IllegalArgumentException.class, () -> service.screen(
                new ScreenFilters(null, null, null, new BigDecimal("500"),
                        new BigDecimal("100"), null, null, null,
                        Direction.ALL, Sort.PRICE, false)));
    }

    @Test
    void heatmapCoversUniverseWithHeatClasses() {
        var tiles = service.heatmap();
        assertEquals(service.screen(ScreenFilters.defaults()).size(), tiles.size());
        assertTrue(tiles.stream().allMatch(t -> t.heatClass().startsWith("heat-")));
    }

    @Test
    void refreshWithYahooDisabledKeepsData() {
        var result = service.refreshAll();
        assertEquals(0, result.updated());
        assertEquals(result.attempted(), result.failed());
        assertFalse(service.screen(ScreenFilters.defaults()).isEmpty());
    }
}
