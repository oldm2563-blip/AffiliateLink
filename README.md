# AffiliateLink

Affiliate marketing platform (Spring Boot 4.1, Spring Modulith, MySQL) with business metrics, traces and logs exported over OpenTelemetry to Grafana.

## Run locally (dev)

1. Copy `.env.example` to `.env` and change every password.
2. Start the infrastructure: `docker compose up -d` (MySQL, Mailpit, and `grafana/otel-lgtm`).
3. Start the application with the `dev` profile:
   - Maven: `SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run`
   - IntelliJ: Run configuration → Active profiles: `dev`.

The `dev` profile imports `.env`, shows text logs at DEBUG and samples 100 % of the traces.

## Run in production (prod)

Build once, then run the same JAR with the `prod` profile:

```
./mvnw clean package
SPRING_PROFILES_ACTIVE=prod java -jar target/affiliatelink-0.0.1-SNAPSHOT.jar
```

In prod, secrets come only from environment variables (no `.env`), Hibernate only validates the schema, SQL is not shown, logs are ECS JSON on the console, and errors never include messages or stack traces.

### Environment variables

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | yes | – | MySQL connection |
| `JWT_SECRET` | yes | – | JWT signing key (at least 32 random characters) |
| `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` | compose only | – | MySQL container; must match `DB_*` |
| `GRAFANA_ADMIN_USER`, `GRAFANA_ADMIN_PASSWORD` | compose only | – | Grafana login |
| `IP_HASH_SECRET` | no | value of `JWT_SECRET` | Key used to hash visitor IPs |
| `OTLP_ENDPOINT` | no | `http://localhost:4318` | OpenTelemetry collector (OTLP/HTTP) |
| `TRACING_SAMPLING_PROBABILITY` | no | `0.1` (dev: `1.0`) | Share of requests traced |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | no | – | Seeded admin account |
| `MAIL_HOST`, `MAIL_PORT` | no | `localhost`, `1025` | SMTP (Mailpit in dev) |

Without `DB_*` or `JWT_SECRET` the application refuses to start. Never commit `.env`.

## Business configuration

`AffiliateBusinessProperties` (`affiliatelink.business.*`) is validated at startup; an invalid value stops the application with a clear message.

| Property | Variable | Default |
|---|---|---|
| `affiliatelink.business.attribution-window` | `AFFILIATE_ATTRIBUTION_WINDOW` | `30d` |
| `affiliatelink.business.billable-click-interval` | `AFFILIATE_BILLABLE_CLICK_INTERVAL` | `10m` |
| `affiliatelink.business.postbacks-per-minute` | `AFFILIATE_POSTBACKS_PER_MINUTE` | `5` |

## Endpoints

**Public**

- `GET /actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`, `GET /actuator/info`
- `POST /api/auth/register/advertiser`, `/api/auth/register/publisher`, `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`
- `GET /api/offres/**`, `GET /api/campaigns`, `GET /api/publishers/**`, `GET /api/advertisers/**`
- `GET /r/{affiliateCode}` (affiliate redirect, records a click)

**Protected (JWT `Authorization: Bearer …`)**

| Endpoint | Role |
|---|---|
| `/actuator/metrics/**` | ADMIN |
| `/api/admin/**` | ADMIN |
| `POST /api/offres`, `POST /api/affiliate/postbacks`, `PATCH /api/affiliate/commissions/**` | ADVERTISER |
| `POST /api/offres/{id}/campaigns`, `PUT /api/offres/{id}`, `PATCH /api/campaigns/{id}/status` | ADVERTISER or ADMIN |
| `POST /api/affiliate/participations/**` | PUBLISHER |
| everything else under `/api/**` | any authenticated user |

Without a token a protected endpoint answers 401; with the wrong role, 403.

## Observability

### Business metrics (Micrometer)

| Metric | Type | Tags |
|---|---|---|
| `affiliate.clics` | Counter | `facturable` = `true` / `false` |
| `affiliate.postbacks` | Timer | `resultat` = `accepte` / `doublon` / `refuse`, `raison` = `RaisonRefus` (`AUCUNE` when not refused) |
| `affiliate.postbacks.limites` | Counter | – |
| `affiliate.commissions` | Counter | `modele` = `CPC` / `CPL` / `CPA` |
| `affiliate.commissions.decisions` | Counter | `decision` = `validee` / `refusee` |
| `affiliate.campagnes.pauses` | Counter | `cause` = `budget_epuise` / `advertiser_suspendu` |

`RaisonRefus`: `CLIC_INCONNU`, `AUTRE_MARQUE`, `FENETRE_DEPASSEE`, `TYPE_INCOMPATIBLE`, `BUDGET_EPUISE`, `AUCUNE`. Tags only take these fixed values: no clickId, order number, user or campaign id is ever a tag. Check a metric with an ADMIN token: `GET /actuator/metrics/affiliate.postbacks?tag=resultat:refuse`.

### Traces and logs (OpenTelemetry)

Metrics, traces and logs are sent over OTLP/HTTP (`OTLP_ENDPOINT`, port 4318) to `grafana/otel-lgtm`. Each postback creates the span `affiliate.postback.traitement` (keys `resultat`, `raison`; the `clickId` is a span attribute only) with child spans for the campaign lookup and the budget reservation, under the HTTP span and above the database calls. Logs go through the Logback OpenTelemetry appender with their `traceId`, so they open from the trace in Tempo. Logs never contain emails, names, IPs, passwords or tokens.

### Grafana

`http://localhost:3000`, login with `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD`. The dashboard **AffiliateLink → AffiliateLink - Métriques métier** (`monitoring/grafana/dashboards/affiliatelink.json`) has one panel per metric plus the postback p95. Traces: Explore → Tempo. Logs: Explore → Loki.

## Demo (under 5 minutes): refused postback → metric → trace → logs

1. Log in as an advertiser and send a postback with an unknown `clickId` to `POST /api/affiliate/postbacks` → HTTP 404.
2. Metric: Grafana dashboard, panel *Postbacks / s* shows `refuse / CLIC_INCONNU` (or `GET /actuator/metrics/affiliate.postbacks?tag=raison:CLIC_INCONNU` as ADMIN).
3. Trace: Explore → Tempo → search `name = affiliate.postback.traitement` with `raison = CLIC_INCONNU`; the trace shows HTTP → service → database.
4. Logs: from the span, open *Logs for this span*: `Postback refused: raison=CLIC_INCONNU`.
