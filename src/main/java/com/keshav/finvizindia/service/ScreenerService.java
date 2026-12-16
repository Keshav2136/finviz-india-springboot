package com.keshav.finvizindia.service;

import com.keshav.finvizindia.market.YahooQuoteClient;
import com.keshav.finvizindia.model.QuoteSnapshot;
import com.keshav.finvizindia.model.Stock;
import com.keshav.finvizindia.repo.QuoteSnapshotRepository;
import com.keshav.finvizindia.repo.StockRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ScreenerService {

    public enum Sort { CHANGE_PERCENT, PRICE, VOLUME, SYMBOL }
    public enum Direction { GAINERS, LOSERS, ALL }

    /** All fields optional; null/blank means "no filter". */
    public record ScreenFilters(String query, String sector, String exchange,
                                BigDecimal minPrice, BigDecimal maxPrice,
                                BigDecimal minChangePercent, BigDecimal maxChangePercent,
                                Long minVolume, Direction direction,
                                Sort sort, boolean ascending) {
        public static ScreenFilters defaults() {
            return new ScreenFilters(null, null, null, null, null, null, null, null,
                    Direction.ALL, Sort.CHANGE_PERCENT, false);
        }
    }

    /** One screener/heatmap row: stock plus its newest snapshot (may be null). */
    public record StockRow(String symbol, String yahooSymbol, String name, String sector,
                           String exchange, BigDecimal price, BigDecimal changeAmount,
                           BigDecimal changePercent, BigDecimal dayHigh, BigDecimal dayLow,
                           Long volume, BigDecimal week52High, BigDecimal week52Low,
                           String currency, String source, Instant fetchedAt) {
        /** CSS bucket for heatmap colouring. */
        @com.fasterxml.jackson.annotation.JsonProperty("heatClass")
        public String heatClass() {
            if (changePercent == null) return "heat-flat";
            double c = changePercent.doubleValue();
            if (c >= 2.0) return "heat-strong-up";
            if (c > 0.1) return "heat-up";
            if (c <= -2.0) return "heat-strong-down";
            if (c < -0.1) return "heat-down";
            return "heat-flat";
        }
        @com.fasterxml.jackson.annotation.JsonProperty("demo")
        public boolean demo() { return "DEMO_SEED".equals(source); }
    }

    public record RefreshResult(int attempted, int updated, int failed) {}

    private final StockRepository stocks;
    private final QuoteSnapshotRepository snapshots;
    private final YahooQuoteClient yahoo;

    public ScreenerService(StockRepository stocks, QuoteSnapshotRepository snapshots,
                           YahooQuoteClient yahoo) {
        this.stocks = stocks;
        this.snapshots = snapshots;
        this.yahoo = yahoo;
    }

    // ---- seeding -------------------------------------------------------

    @PostConstruct
    @Transactional
    public void seedIfEmpty() {
        if (stocks.count() > 0) return;
        List<Stock> universe = universe();
        stocks.saveAll(universe);
        Instant now = Instant.now();
        // Deterministic placeholder snapshots so the UI, filters and heatmap
        // work offline. Clearly labelled DEMO_SEED everywhere they appear;
        // a Yahoo refresh replaces them with delayed real quotes.
        for (Stock s : universe) snapshots.save(demoSnapshot(s, now));
    }

    static List<Stock> universe() {
        return List.of(
            nse("RELIANCE", "Reliance Industries", "Energy"),
            nse("TCS", "Tata Consultancy Services", "IT"),
            nse("HDFCBANK", "HDFC Bank", "Banking"),
            nse("INFY", "Infosys", "IT"),
            nse("ICICIBANK", "ICICI Bank", "Banking"),
            nse("HINDUNILVR", "Hindustan Unilever", "FMCG"),
            nse("ITC", "ITC", "FMCG"),
            nse("SBIN", "State Bank of India", "Banking"),
            nse("BHARTIARTL", "Bharti Airtel", "Telecom"),
            nse("KOTAKBANK", "Kotak Mahindra Bank", "Banking"),
            nse("LT", "Larsen & Toubro", "Infrastructure"),
            nse("AXISBANK", "Axis Bank", "Banking"),
            nse("ASIANPAINT", "Asian Paints", "Consumer"),
            nse("MARUTI", "Maruti Suzuki", "Auto"),
            nse("TITAN", "Titan Company", "Consumer"),
            nse("SUNPHARMA", "Sun Pharma", "Pharma"),
            nse("ULTRACEMCO", "UltraTech Cement", "Materials"),
            nse("WIPRO", "Wipro", "IT"),
            nse("NESTLEIND", "Nestle India", "FMCG"),
            nse("BAJAJ-AUTO", "Bajaj Auto", "Auto"),
            nse("POWERGRID", "Power Grid Corp", "Energy"),
            nse("NTPC", "NTPC", "Energy"),
            nse("ONGC", "Oil & Natural Gas Corp", "Energy"),
            nse("JSWSTEEL", "JSW Steel", "Materials"),
            nse("TATASTEEL", "Tata Steel", "Materials"),
            nse("ADANIENT", "Adani Enterprises", "Infrastructure"),
            nse("BAJFINANCE", "Bajaj Finance", "Finance"),
            nse("HCLTECH", "HCLTech", "IT"),
            nse("M&M", "Mahindra & Mahindra", "Auto"),
            bse("RELIANCE", "Reliance Industries (BSE)", "Energy"),
            bse("TCS", "Tata Consultancy Services (BSE)", "IT"),
            bse("HDFCBANK", "HDFC Bank (BSE)", "Banking")
        );
    }

    private static Stock nse(String symbol, String name, String sector) {
        return new Stock(symbol, symbol + ".NS", name, sector, "NSE");
    }

    private static Stock bse(String ticker, String name, String sector) {
        // Yahoo uses ticker.BO for BSE (numeric BSE codes 404 on the chart
        // endpoint); suffix the stored symbol to keep it unique vs the NSE row.
        return new Stock(ticker + "-BSE", ticker + ".BO", name, sector, "BSE");
    }

    private static QuoteSnapshot demoSnapshot(Stock s, Instant now) {
        int h = Math.abs(s.getSymbol().hashCode());
        BigDecimal previousClose = BigDecimal.valueOf(100 + (h % 2900));
        double pct = ((h % 801) - 400) / 100.0; // -4.00% .. +4.00%
        BigDecimal price = previousClose
                .multiply(BigDecimal.valueOf(1 + pct / 100))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal high = price.multiply(BigDecimal.valueOf(1.01)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal low = price.multiply(BigDecimal.valueOf(0.99)).setScale(2, RoundingMode.HALF_UP);
        long volume = 50_000L + (h % 9_950_000);
        return new QuoteSnapshot(s.getSymbol(), price, previousClose, high, low, volume,
                price.multiply(BigDecimal.valueOf(1.25)).setScale(2, RoundingMode.HALF_UP),
                price.multiply(BigDecimal.valueOf(0.75)).setScale(2, RoundingMode.HALF_UP),
                "INR", "DEMO_SEED", now);
    }

    // ---- queries -------------------------------------------------------

    @Transactional(readOnly = true)
    public List<StockRow> screen(ScreenFilters f) {
        validate(f);
        List<StockRow> rows = stocks.findAllByOrderBySectorAscSymbolAsc().stream()
                .map(this::toRow)
                .filter(r -> matches(r, f))
                .sorted(comparator(f))
                .toList();
        return rows;
    }

    /** Heatmap tiles: every stock, grouped by sector, biggest movers first in each. */
    @Transactional(readOnly = true)
    public List<StockRow> heatmap() {
        return stocks.findAllByOrderBySectorAscSymbolAsc().stream()
                .map(this::toRow)
                .sorted(Comparator.comparing(StockRow::sector)
                        .thenComparing(StockRow::changePercent,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> sectors() {
        return stocks.findAll().stream().map(Stock::getSector).distinct().sorted().toList();
    }

    @Transactional(readOnly = true)
    public Optional<StockRow> find(String symbol) {
        return stocks.findBySymbolIgnoreCase(symbol).map(this::toRow);
    }

    @Transactional(readOnly = true)
    public List<QuoteSnapshot> history(String symbol) {
        return snapshots.findTop20BySymbolOrderByFetchedAtDescIdDesc(symbol.toUpperCase(Locale.ROOT));
    }

    private StockRow toRow(Stock s) {
        QuoteSnapshot q = snapshots
                .findTopBySymbolOrderByFetchedAtDescIdDesc(s.getSymbol()).orElse(null);
        if (q == null) {
            return new StockRow(s.getSymbol(), s.getYahooSymbol(), s.getName(), s.getSector(),
                    s.getExchange(), null, null, null, null, null, null, null, null,
                    "INR", null, null);
        }
        return new StockRow(s.getSymbol(), s.getYahooSymbol(), s.getName(), s.getSector(),
                s.getExchange(), q.getPrice(), q.getChangeAmount(), q.getChangePercent(),
                q.getDayHigh(), q.getDayLow(), q.getVolume(), q.getWeek52High(),
                q.getWeek52Low(), q.getCurrency(), q.getSource(), q.getFetchedAt());
    }

    private static void validate(ScreenFilters f) {
        if (f.minPrice() != null && f.maxPrice() != null
                && f.minPrice().compareTo(f.maxPrice()) > 0) {
            throw new IllegalArgumentException("minPrice must not exceed maxPrice");
        }
        if (f.minChangePercent() != null && f.maxChangePercent() != null
                && f.minChangePercent().compareTo(f.maxChangePercent()) > 0) {
            throw new IllegalArgumentException("minChangePercent must not exceed maxChangePercent");
        }
    }

    private static boolean matches(StockRow r, ScreenFilters f) {
        if (f.query() != null && !f.query().isBlank()) {
            String q = f.query().toLowerCase(Locale.ROOT);
            if (!r.symbol().toLowerCase(Locale.ROOT).contains(q)
                    && !r.name().toLowerCase(Locale.ROOT).contains(q)) return false;
        }
        if (f.sector() != null && !f.sector().isBlank()
                && !r.sector().equalsIgnoreCase(f.sector())) return false;
        if (f.exchange() != null && !f.exchange().isBlank()
                && !r.exchange().equalsIgnoreCase(f.exchange())) return false;
        if (f.minPrice() != null && (r.price() == null
                || r.price().compareTo(f.minPrice()) < 0)) return false;
        if (f.maxPrice() != null && (r.price() == null
                || r.price().compareTo(f.maxPrice()) > 0)) return false;
        if (f.minChangePercent() != null && (r.changePercent() == null
                || r.changePercent().compareTo(f.minChangePercent()) < 0)) return false;
        if (f.maxChangePercent() != null && (r.changePercent() == null
                || r.changePercent().compareTo(f.maxChangePercent()) > 0)) return false;
        if (f.minVolume() != null && (r.volume() == null || r.volume() < f.minVolume())) return false;
        Direction d = f.direction() == null ? Direction.ALL : f.direction();
        if (d == Direction.GAINERS
                && (r.changePercent() == null || r.changePercent().signum() <= 0)) return false;
        if (d == Direction.LOSERS
                && (r.changePercent() == null || r.changePercent().signum() >= 0)) return false;
        return true;
    }

    private static Comparator<StockRow> comparator(ScreenFilters f) {
        Sort sort = f.sort() == null ? Sort.CHANGE_PERCENT : f.sort();
        Comparator<StockRow> c = switch (sort) {
            case PRICE -> Comparator.comparing(StockRow::price,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case VOLUME -> Comparator.comparing(StockRow::volume,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case SYMBOL -> Comparator.comparing(StockRow::symbol);
            case CHANGE_PERCENT -> Comparator.comparing(StockRow::changePercent,
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };
        return f.ascending() ? c : c.reversed();
    }

    // ---- refresh -------------------------------------------------------

    /**
     * Fetches delayed Yahoo quotes for the whole universe and appends new
     * snapshots. Failures keep the previous snapshot; nothing is deleted.
     */
    @Transactional
    public RefreshResult refreshAll() {
        int updated = 0, failed = 0;
        List<Stock> all = stocks.findAll();
        for (Stock s : all) {
            Optional<YahooQuoteClient.YahooQuote> quote = yahoo.fetch(s.getYahooSymbol());
            if (quote.isEmpty()) { failed++; continue; }
            YahooQuoteClient.YahooQuote q = quote.get();
            snapshots.save(new QuoteSnapshot(s.getSymbol(), q.price(), q.previousClose(),
                    q.dayHigh(), q.dayLow(), q.volume(), q.week52High(), q.week52Low(),
                    q.currency(), "YAHOO_DELAYED", Instant.now()));
            updated++;
        }
        return new RefreshResult(all.size(), updated, failed);
    }
}
