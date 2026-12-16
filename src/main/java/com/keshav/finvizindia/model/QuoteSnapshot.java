package com.keshav.finvizindia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One delayed quote observation for a stock. History is append-only;
 * the screener reads the newest snapshot per symbol.
 * source is YAHOO_DELAYED for fetched data or DEMO_SEED for the offline
 * placeholder data seeded on first run (never presented as real prices).
 */
@Entity
@Table(name = "quote_snapshots",
       indexes = @Index(name = "idx_snapshot_symbol_time", columnList = "symbol,fetchedAt"))
public class QuoteSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 24)
    private String symbol;

    private BigDecimal price;
    private BigDecimal previousClose;
    private BigDecimal changeAmount;
    private BigDecimal changePercent;
    private BigDecimal dayHigh;
    private BigDecimal dayLow;
    private Long volume;
    private BigDecimal week52High;
    private BigDecimal week52Low;

    @Column(length = 8)
    private String currency;

    @Column(nullable = false, length = 24)
    private String source;

    @Column(nullable = false)
    private Instant fetchedAt;

    protected QuoteSnapshot() {}

    public QuoteSnapshot(String symbol, BigDecimal price, BigDecimal previousClose,
                         BigDecimal dayHigh, BigDecimal dayLow, Long volume,
                         BigDecimal week52High, BigDecimal week52Low,
                         String currency, String source, Instant fetchedAt) {
        this.symbol = symbol;
        this.price = price;
        this.previousClose = previousClose;
        if (price != null && previousClose != null && previousClose.signum() != 0) {
            this.changeAmount = price.subtract(previousClose);
            this.changePercent = this.changeAmount
                    .multiply(BigDecimal.valueOf(100))
                    .divide(previousClose, 4, java.math.RoundingMode.HALF_UP);
        }
        this.dayHigh = dayHigh;
        this.dayLow = dayLow;
        this.volume = volume;
        this.week52High = week52High;
        this.week52Low = week52Low;
        this.currency = currency;
        this.source = source;
        this.fetchedAt = fetchedAt;
    }

    public Long getId() { return id; }
    public String getSymbol() { return symbol; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getPreviousClose() { return previousClose; }
    public BigDecimal getChangeAmount() { return changeAmount; }
    public BigDecimal getChangePercent() { return changePercent; }
    public BigDecimal getDayHigh() { return dayHigh; }
    public BigDecimal getDayLow() { return dayLow; }
    public Long getVolume() { return volume; }
    public BigDecimal getWeek52High() { return week52High; }
    public BigDecimal getWeek52Low() { return week52Low; }
    public String getCurrency() { return currency; }
    public String getSource() { return source; }
    public Instant getFetchedAt() { return fetchedAt; }
}
