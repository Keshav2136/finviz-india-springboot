package com.keshav.finvizindia.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Yahoo Finance chart endpoint client. This is an unofficial, keyless
 * endpoint serving delayed quotes; it can rate-limit or change shape,
 * so every failure is swallowed into Optional.empty() and the caller
 * keeps the previous snapshot. Respect Yahoo's terms of use.
 */
@Component
public class HttpYahooQuoteClient implements YahooQuoteClient {

    private static final Logger log = LoggerFactory.getLogger(HttpYahooQuoteClient.class);

    private final boolean enabled;
    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public HttpYahooQuoteClient(
            @Value("${app.market.yahoo-enabled:true}") boolean enabled,
            @Value("${app.market.yahoo-base-url:https://query1.finance.yahoo.com}") String baseUrl) {
        this.enabled = enabled;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Override
    public Optional<YahooQuote> fetch(String yahooSymbol) {
        if (!enabled) return Optional.empty();
        try {
            String url = baseUrl + "/v8/finance/chart/"
                    + URLEncoder.encode(yahooSymbol, StandardCharsets.UTF_8)
                    + "?interval=1d&range=5d";
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "Mozilla/5.0 (compatible; finviz-india-springboot/0.1)")
                    .header("Accept", "application/json")
                    .GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Yahoo quote for {} returned HTTP {}", yahooSymbol, response.statusCode());
                return Optional.empty();
            }
            return parseChartJson(mapper.readTree(response.body()));
        } catch (Exception e) {
            log.warn("Yahoo quote fetch failed for {}: {}", yahooSymbol, e.getMessage());
            return Optional.empty();
        }
    }

    /** Parses chart.result[0].meta. Static and pure so it is unit-testable offline. */
    static Optional<YahooQuote> parseChartJson(JsonNode root) {
        JsonNode meta = root.path("chart").path("result").path(0).path("meta");
        if (meta.isMissingNode() || !meta.hasNonNull("regularMarketPrice")) {
            return Optional.empty();
        }
        BigDecimal previousClose = decimal(meta, "previousClose");
        if (previousClose == null) previousClose = decimal(meta, "chartPreviousClose");
        return Optional.of(new YahooQuote(
                decimal(meta, "regularMarketPrice"),
                previousClose,
                decimal(meta, "regularMarketDayHigh"),
                decimal(meta, "regularMarketDayLow"),
                meta.hasNonNull("regularMarketVolume") ? meta.get("regularMarketVolume").asLong() : null,
                decimal(meta, "fiftyTwoWeekHigh"),
                decimal(meta, "fiftyTwoWeekLow"),
                meta.hasNonNull("currency") ? meta.get("currency").asText() : "INR"));
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).decimalValue() : null;
    }
}
