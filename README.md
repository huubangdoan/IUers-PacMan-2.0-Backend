# IUers-PacMan-2.0 Backend

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white)
![WebSocket](https://img.shields.io/badge/WebSocket-Realtime-010101?style=flat-square&logo=socketdotio&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?style=flat-square&logo=docker&logoColor=white)

Backend service for **IUers-PacMan-2.0**, built with **Java 25** and **Spring Boot 4.1.1** (`Pacman/`), backed by **PostgreSQL** and **Redis**.

## Architecture

```mermaid
flowchart LR
    Client["Web Client"] -->|"REST /api/** (JWT)"| API["Spring Boot Backend"]
    Client <-->|"WebSocket /ws/game"| API
    Monitor["cron-job.org / GitHub Keepalive"] -->|"GET / , /actuator/health"| API
    API -->|"JPA / Hibernate"| PG[("PostgreSQL")]
    API -->|"JWT Deny List"| RD[("Redis")]
    CI["GitHub Actions CI/CD"] -->|"Test & Docker Build"| Render["Render"]
```

## What the Backend Does

- **Authentication & Security (`/api/auth/**`):** User registration, login, and logout using stateless JWTs with a Redis-backed token deny list.
- **Real-time Gameplay (`/ws/game`):** Authenticated WebSocket session validating player movement, server-owned fruit spawns/pickups/effects, special-tile events, and run completion.
- **Maps, Results & Leaderboards (`/api/maps/**`, `/api/game/results/**`, `/api/leaderboard`, `/api/leaderboards/{mapId}`):** Map metadata/validation, match result persistence, and leaderboard queries.
- **Coins, Gacha & Skins (`/api/coins/**`, `/api/gacha/**`, `/api/cosmetics/catalog`, `/api/me/inventory`, `/api/me/skin`, `/api/skins/owned`):** Coin balance and transaction history, gacha rolls, and skin inventory/selection.
- **Health & Keepalive (`/`, `/actuator/health`):** Public endpoints for uptime monitoring and service health checks.

## Data Structures & Algorithms (DSA)

| Component | Structure / Algorithm | Purpose & Complexity |
|---|---|---|
| `TreeIndex<K, V>` (`UserIndexService`) | Thread-safe AVL Tree (`ReentrantReadWriteLock`) | In-memory `username -> User` lookup (`O(log n)`) |
| `MapValidator` | 2-pass BFS Flood Fill (`ArrayDeque`, `boolean[][]`) | Verifies map reachability and safe dot access (`O(R * C)`) |
| `SkinCatalog`, `MapRegistry`, `PlayerState` | `LinkedHashMap`, `HashMap`, `ConcurrentHashMap.newKeySet()` | Catalog lookup (`O(1)`), dot/effect tracking (`O(1)`) |
| `GachaEngine` | `HashSet` + weighted RNG + pity counter | Duplicate skin check & multi-roll (`O(k * S)`) |
| `LoginAttemptService` | Sliding Window (`ConcurrentHashMap` + `ArrayDeque`) | 15-minute failed-login rate limiting (`O(1)` amortized) |
| `MoveRateLimiter` | Token Bucket (`System.nanoTime()`) | Real-time movement speed throttling (`O(1)`) |

See [DSA_BENCHMARK.md](./DSA_BENCHMARK.md) for detailed explanations and JVM benchmark results.

## Game WebSocket API

Connect to `/ws/game` and send an `AUTH` message containing the JWT `token`, `mapId`, and `modeId`. The server responds with `READY`. Move messages use `MOVE` with `sequence`, `direction`, `row`, and `col`; the server responds with `STATE`.

`READY` and each movement `STATE` include server-selected `fruits`, active `effects`, and `serverTime`. A successful move onto a fruit removes it, awards its configured points, and returns it as `pickedFruit`. Fruit positions, pickups, score and effect expiry are server-owned; clients must not send fruit pickup requests.

Each run spawns one of each fruit on a distinct floor tile, away from player and Ghost spawns:

| Fruit | Points | Effect |
|---|---:|---|
| Apple | 200 | For 5 seconds, Pac-Man can eat Ghosts. |
| Chilli | 50 | For 5 seconds, movement speed is multiplied by 1.5. |
| Watermelon | 0 | Freezes Ghosts for 5 seconds. |
| Durian | 100 | Instantly knocks the nearest Ghost to a far floor tile. |
| Kiwi | 150 | For 5 seconds, disguises Pac-Man and stops Ghost pursuit. |
| Dragon Fruit | 200 | For 5 seconds, nearby Ghosts flee when within 3 tiles. |

The current Ghost simulation remains client-side. The server confirms fruit pickup and effect timers; the client applies the corresponding Ghost behavior.

The server also accepts these special-tile events, each with the next `sequence`:

```json
{ "type": "TELEPORT", "sequence": 2 }
{ "type": "LIFE_LOST", "sequence": 3, "cause": "trap" }
{ "type": "WALLHACK_ACTIVATED", "sequence": 4 }
```

`LIFE_LOST` accepts `trap` or `ghost`. Trap losses are accepted only while the player is on a death tile. Teleport destinations, lives, respawn position, and wall-hack duration are decided by the server. Event replies are `STATE` messages with an `event`, `accepted`, authoritative position, score, and lives. Send `FINISH` to save the run; the server replies with `FINISHED`.

The REST write endpoints `POST /api/game/state/session` and `POST /api/game/state/events` currently return `410 Gone`; game effects are handled through the authenticated WebSocket session instead.

## Health Check & Keepalive

- `GET /` — Public lightweight health endpoint returning `200 OK` (`{"status": "ok"}`) without querying PostgreSQL or Redis. Safe for external uptime/cron pings (e.g., `cron-job.org`).
- `GET /actuator/health` — Public Spring Boot Actuator health endpoint (includes database and Redis health checks).

## CI/CD

- **Backend tests & deploy (`.github/workflows/backend-tests.yml`):** Runs `mvnw test` against PostgreSQL 16 and Redis 7 on pushes/PRs to `Pacman/**` and on a daily schedule. On `main` pushes (or `workflow_dispatch`), after tests pass, the `deploy` job verifies the `Pacman/Dockerfile` build and triggers `secrets.RENDER_DEPLOY_HOOK_URL` if configured.
- **Keepalive (`.github/workflows/backend-keepalive.yml`):** Pings `secrets.BACKEND_HEALTH_URL` every 5 minutes.
