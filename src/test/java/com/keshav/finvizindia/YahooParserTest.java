package com.keshav.finvizindia;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.keshav.finvizindia.market.HttpYahooQuoteClient;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YahooParserTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @SuppressWarnings("unchecked")
    private Optional<Object> parse(String json) throws Exception {
        Method m = HttpYahooQuoteClient.class.getDeclaredMethod(
                "parseChartJson", com.fasterxml.jackson.databind.JsonNode.class);
        m.setAccessible(true);
        return (Optional<Object>) m.invoke(null, mapper.readTree(json));
    }

    @Test
    void parsesChartMeta() throws Exception {
        String json = """
            {"chart":{"result":[{"meta":{
              "currency":"INR","symbol":"RELIANCE.NS","exchangeName":"NSI",
              "regularMarketPrice":2500.5,"previousClose":2450.0,
              "regularMarketDayHigh":2520.0,"regularMarketDayLow":2440.0,
              "regularMarketVolume":1234567,
              "fiftyTwoWeekHigh":3000.0,"fiftyTwoWeekLow":2000.0
            }}],"error":null}}""";
        var quote = parse(json);
        assertTrue(quote.isPresent());
        var q = (com.keshav.finvizindia.market.YahooQuoteClient.YahooQuote) quote.get();
        assertEquals(0, new BigDecimal("2500.5").compareTo(q.price()));
        assertEquals(0, new BigDecimal("2450.0").compareTo(q.previousClose()));
        assertEquals(1234567L, q.volume());
        assertEquals("INR", q.currency());
    }

    @Test
    void fallsBackToChartPreviousClose() throws Exception {
        String json = """
            {"chart":{"result":[{"meta":{
              "regularMarketPrice":100,"chartPreviousClose":90
            }}],"error":null}}""";
        var q = (com.keshav.finvizindia.market.YahooQuoteClient.YahooQuote) parse(json).orElseThrow();
        assertEquals(0, new BigDecimal("90").compareTo(q.previousClose()));
    }

    @Test
    void emptyOnErrorPayload() throws Exception {
        assertTrue(parse("{\"chart\":{\"result\":null,\"error\":{\"code\":\"Not Found\"}}}").isEmpty());
        assertTrue(parse("{}").isEmpty());
    }
}
