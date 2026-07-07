# PriceDip

[![CI](https://github.com/YAlperenBOZKURT/pricedip/actions/workflows/ci.yml/badge.svg)](https://github.com/YAlperenBOZKURT/pricedip/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)

I have a few products on my radar and I wait for the right discount before buying. Instead of checking prices manually all the time, I built PriceDip as a private app on my own VPS. It tracks links on a schedule, stores full history, and alerts only when a drop is genuinely meaningful. I also built it in a way that can grow over time, in case I decide to offer it as a service later.

## What it is

**PriceDip is a self-hosted price tracker with deal alerts.** You give it product URLs; it periodically fetches each page, extracts the price, and writes every check to history. Because it remembers what the price *really was*, it can tell a real deal from a fake one and only alerts on three events:

- **Real low** — the current price is the lowest of the last 30 days (window configurable), and there's enough history for that to mean something
- **Target hit** — the price dropped to the target you set
- **Back in stock** — a product you watch became available again

Alerts go to email, Discord or Telegram if you configure them — or just to the log if you don't. There's a small web UI with a price-history chart, and a REST API underneath it.

## How it works

Checking a price means hitting external sites, which is slow, rate-limited, and occasionally flaky. I don't want that inside request/response flow, so it's split like this:

1. A **scheduler** fans out lightweight "check this product" jobs onto a queue.
2. **Workers** consume the jobs independently: fetch the page, extract the price, store the result. Transient failures retry with backoff; jobs that keep failing land in a dead-letter queue instead of looping forever. A per-domain rate limit makes sure no shop gets hammered — rate-limited jobs are parked in a delay queue and come back automatically.
3. **Extraction is deterministic, or it fails honestly.** The chain tries, in order: a learned CSS rule for that domain (human-verified), JSON-LD structured data, meta/microdata tags, and finally common CSS price patterns. If nothing matches, the product is marked `NEEDS_HINT` — PriceDip **never saves a guessed price**, because one bad number poisons history and every alert built on top of it.
4. **Deal evaluation** runs after each successful check against stored history. If a shop bumps the price and then "discounts" it back, that still won't count as a real low — the window remembers the honest baseline.

When extraction fails for a shop, you can teach it: copy the price element's CSS selector from DevTools and post it to the hint endpoint. PriceDip verifies the selector actually yields a price before saving the rule — and from then on every product on that domain uses it.

```mermaid
flowchart LR
    subgraph api["API role"]
        REST["REST API<br/>/api/products"]
        SCHED["Scheduler<br/>(every CHECK_INTERVAL)"]
    end

    subgraph mq["RabbitMQ"]
        Q["check queue"]
        DELAY["delay queue<br/>(TTL → back to check)"]
        DLQ["dead-letter queue"]
    end

    subgraph worker["Worker role (scale me)"]
        RL{"domain<br/>rate limit?"}
        FETCH["fetch page<br/>(Jsoup)"]
        CHAIN["extraction chain<br/>learned rule → JSON-LD →<br/>meta tags → CSS heuristic"]
        DEAL["deal evaluation<br/>real low / target / restock"]
    end

    NOTIFY["notifier<br/>email · discord · telegram · noop"]
    PG[("PostgreSQL<br/>products · price_history<br/>selector_rules · alerts")]
    REDIS[("Redis<br/>latest price · cooldowns<br/>rate limits · locks")]

    REST -- "add / on-demand check" --> Q
    SCHED -- "fan out due checks" --> Q
    Q --> RL
    RL -- "limited: requeue with delay" --> DELAY
    DELAY --> Q
    RL -- ok --> FETCH
    FETCH -- "transient failure ×3 retries" --> DLQ
    FETCH --> CHAIN
    CHAIN -- "price found" --> PG
    CHAIN -- "price found" --> REDIS
    CHAIN -- "not found: NEEDS_HINT<br/>(never a fake price)" --> PG
    CHAIN --> DEAL
    DEAL -- "cooldown check" --> REDIS
    DEAL -- "record alert" --> PG
    DEAL --> NOTIFY
```

## Getting started

```bash
git clone https://github.com/YAlperenBOZKURT/pricedip.git && cd pricedip
cp .env.example .env        # optional: add notification credentials
docker compose up
```

Open `http://localhost:8080` and you're in. Add a product and let the history build up. RabbitMQ management UI is at `http://localhost:15672` (default `pricedip`/`pricedip`).

Everything works out of the box: default notifier just logs, so no external account/key is required. When one container isn't enough, the same image scales out — `APP_ROLE` decides whether a process runs API, worker, or both:

```bash
docker compose -f docker-compose.yml -f docker-compose.scale.yml up --build
# → 1 api container + 3 worker replicas sharing the queue
```

## Tech stack — what and why

| Tech | What I use it for |
|---|---|
| **Java 21 + Spring Boot 3** | One jar for everything; `APP_ROLE` maps to Spring profiles, so `api`, `worker` and `all` are the same artifact wearing different hats |
| **PostgreSQL** | Products, the append-only `price_history` table (the heart of the project), learned selector rules, sent alerts |
| **Flyway** | Owns the schema; Hibernate runs in `validate` mode and never touches DDL |
| **RabbitMQ** | The work queue between scheduler and workers, plus a TTL delay queue (requeue-with-delay for rate-limited jobs) and a dead-letter queue for jobs that keep failing |
| **Redis** | Short-lived state that doesn't belong in Postgres: per-domain rate-limit keys, idempotency locks so two workers never check the same product at once, the latest-price cache, and alert cooldowns |
| **Jsoup** | Fetches and parses product pages as static HTML — with a timeout, a body-size cap and an honest User-Agent |
| **MapStruct** | Compile-time mapping between entities and API DTOs, no reflection |
| **Testcontainers** | The integration test boots real Postgres/RabbitMQ/Redis in Docker and runs the whole add → check → history flow against a mock shop |
| **Vanilla JS + SVG** | The web UI — no framework, no build step, no CDN; the price chart is hand-rolled SVG |

More on the bigger decisions:

- **Modular monolith, not microservices.** The code is organized as feature modules (`modules/product`, `pricecheck`, `extraction`, `pricing`, `notification`), the queue already decouples producer from consumers, and `APP_ROLE` gives horizontal scaling today — while deployment and debugging stay single-artifact simple.
- **Postgres for history, not a search engine.** Price history is small, relational, append-only data queried by `(product_id, time window)` — a b-tree index answers that instantly.
- **Honest limitation:** pages are fetched as static HTML. Heavily client-side-rendered shops may not expose a price — though many still embed JSON-LD for SEO, which the chain picks up. Headless-browser rendering is future work.

## API

Add a product (starts an immediate first check):

```bash
curl -X POST localhost:8080/api/products \
  -H 'Content-Type: application/json' \
  -d '{"url": "https://shop.example.com/p/123", "targetPrice": 79.90}'
```

```bash
curl localhost:8080/api/products                          # list with current price/status
curl 'localhost:8080/api/products/1?window=30d'           # detail + history for charting
curl 'localhost:8080/api/products/1/history?window=7d'    # just the price points
curl -X POST localhost:8080/api/products/1/check          # on-demand check
curl -X DELETE localhost:8080/api/products/1
```

Change the target price or pause tracking:

```bash
curl -X PATCH localhost:8080/api/products/1 \
  -H 'Content-Type: application/json' \
  -d '{"targetPrice": 59.90, "paused": false}'
```

Teach a domain a selector when a product is `NEEDS_HINT` (the rule is stored only if it verifiably yields a price):

```bash
curl -X POST localhost:8080/api/products/1/hint \
  -H 'Content-Type: application/json' \
  -d '{"cssSelector": ".prc-dsc", "priceRegex": null}'
```

## Site compatibility

PriceDip works with any shop that exposes its price in static HTML — JSON-LD, meta tags, microdata, or a CSS-selectable element. Verified against the real markup of popular Turkish sites (July 2026):

| Site | Status | How |
|---|---|---|
| akakce.com | ✅ supported | JSON-LD (`Product`/`ProductGroup` → `AggregateOffer`); the tracked price is the **lowest offer across all listed shops** |
| incehesap.com | ✅ supported | schema.org microdata (`itemprop="price"` meta tags) |
| epey.com | ⚠️ partially supported | Some pages expose parseable static markup, but checks can intermittently fail behind Cloudflare JavaScript challenges |

Fair use: the worker enforces a per-domain rate limit, identifies itself in its User-Agent, and never retries aggressively. As a self-hosted tool you are the operator — respect each site's robots.txt and terms of service.

## Notifications

Set `NOTIFIER` in `.env` to `email`, `discord`, `telegram` or `noop` (default). Each channel needs only its own variables (see `.env.example`); missing credentials fall back to log-only with a warning — the app never crashes over a notifier, and alerts are still recorded in the database.

Messages are available in English and Turkish (`LANGUAGE=tr`). The web UI localizes itself independently — it follows the browser language and has an EN/TR toggle that remembers your choice.

| Channel | Needs |
|---|---|
| `email` | `SMTP_HOST`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_TO` (Gmail + app password works) |
| `discord` | `DISCORD_WEBHOOK_URL` |
| `telegram` | `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID` |
| `noop` | nothing — logs only |

## Development

```bash
./mvnw verify          # unit tests + integration test (integration part needs Docker)
docker compose up      # full stack
```

Licensed under [MIT](LICENSE).
