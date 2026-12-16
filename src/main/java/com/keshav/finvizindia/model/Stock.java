package com.keshav.finvizindia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** One listed company in the screener universe (NSE or BSE). */
@Entity
@Table(name = "stocks", uniqueConstraints = @UniqueConstraint(columnNames = "symbol"))
public class Stock {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Exchange ticker without suffix, e.g. RELIANCE. */
    @Column(nullable = false, length = 24)
    private String symbol;

    /** Yahoo Finance symbol: RELIANCE.NS (NSE) or RELIANCE.BO (BSE). */
    @Column(nullable = false, length = 32)
    private String yahooSymbol;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 64)
    private String sector;

    /** NSE or BSE. */
    @Column(nullable = false, length = 8)
    private String exchange;

    protected Stock() {}

    public Stock(String symbol, String yahooSymbol, String name, String sector, String exchange) {
        this.symbol = symbol;
        this.yahooSymbol = yahooSymbol;
        this.name = name;
        this.sector = sector;
        this.exchange = exchange;
    }

    public Long getId() { return id; }
    public String getSymbol() { return symbol; }
    public String getYahooSymbol() { return yahooSymbol; }
    public String getName() { return name; }
    public String getSector() { return sector; }
    public String getExchange() { return exchange; }
}
