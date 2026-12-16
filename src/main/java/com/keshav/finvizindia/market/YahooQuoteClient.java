package com.keshav.finvizindia.market;

import java.math.BigDecimal;
import java.util.Optional;

/** Fetches one delayed quote. Empty when disabled, offline, or unparsable. */
public interface YahooQuoteClient {

    record YahooQuote(BigDecimal price, BigDecimal previousClose,
                      BigDecimal dayHigh, BigDecimal dayLow, Long volume,
                      BigDecimal week52High, BigDecimal week52Low, String currency) {}

    /** @param yahooSymbol e.g. RELIANCE.NS (NSE) or RELIANCE.BO (BSE) */
    Optional<YahooQuote> fetch(String yahooSymbol);
}
