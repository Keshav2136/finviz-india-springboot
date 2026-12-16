# Finviz India - NSE/BSE Stock Screener

A Finviz-style stock screener for Indian equities, built with Java 21 and
Spring Boot 3.3. Server-rendered web UI (Thymeleaf) plus a JSON API over the
same service, JPA persistence with H2 by default and an optional Postgres
profile.

## Features

- **Screener** (`/`): filter ~30 seeded NSE/BSE large-caps by search text,
  sector, exchange, price range, % change range, minimum volume, and
  gainers/losers; sort by % change, price, volume, or symbol. Change cells
  are heat-coloured like Finviz.
- **Heatmap** (`/heatmap`): tile grid coloured by % change vs previous
  close, grouped by sector.
- **Stock detail** (`/stock/{symbol}`): latest snapshot plus append-only
  snapshot history.
- **JSON API**: `GET /api/stocks` (same filters), `GET /api/stocks/{symbol}`,
  `GET /api/heatmap`, `POST /api/refresh`, `GET /healthz`.
- **Delayed quotes**: refresh pulls Yahoo Finance chart data for `.NS` (NSE)
  and `.BO` (BSE) symbols - price, previous close, day range, volume, and
  52-week range. No API key needed.

## Data honesty

- Yahoo's chart endpoint is **unofficial and delayed**. It can rate-limit,
  change shape, or stop working; failures keep the previous snapshot and are
  reported in the refresh result. Respect Yahoo's terms of use. For real-time
  data you would need a broker/exchange feed (e.g. a demat account API).
- On first run the app seeds **demo placeholder snapshots** so the UI works
  offline. They are labelled `demo` / `DEMO_SEED` everywhere and are **not
  real prices**. Hit "Refresh Yahoo delayed quotes" to replace them.
- This is a screening/visualisation tool, **not investment advice**.

## Run

Requires JDK 21 and Maven.

```bash
mvn test
mvn spring-boot:run
# open http://127.0.0.1:8094/
```

Or build a jar: `mvn package && java -jar target/finviz-india-springboot-0.1.0.jar`

Default profile uses in-memory H2 (data resets on restart) and demo seed
snapshots. Set `APP_MARKET_YAHOO_ENABLED=false` to disable outbound Yahoo
calls entirely.

## Postgres / Supabase profile

```bash
docker compose up -d   # Postgres 16 on localhost:15439
SPRING_PROFILES_ACTIVE=postgres \
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:15439/finviz_india \
SPRING_DATASOURCE_USERNAME=app \
SPRING_DATASOURCE_PASSWORD=change-me \
mvn spring-boot:run
```

Supabase is plain Postgres: use its pooler host/port in the JDBC URL with
your project credentials. See `.env.example`. Never commit real credentials.

## Layout

```
src/main/java/com/keshav/finvizindia/
  FinvizIndiaApplication.java
  model/    Stock, QuoteSnapshot (JPA entities, append-only history)
  repo/     Spring Data repositories
  market/   YahooQuoteClient + HttpYahooQuoteClient (chart endpoint parser)
  service/  ScreenerService (seed universe, filters, sort, heatmap, refresh)
  web/      WebController (Thymeleaf pages), ApiController (JSON)
src/main/resources/templates/   screener.html, heatmap.html, detail.html
src/test/java/...               parser, service, and web/API tests
```

## Limits

- Fixed seeded universe (edit `ScreenerService.universe()` to change it);
  no fundamentals (P/E, market cap) because the keyless Yahoo chart endpoint
  does not provide them reliably.
- No login/auth, no scheduled auto-refresh (refresh is manual), single user.
- Add Spring Security and proper migrations before exposing beyond localhost.
