# IUers-PacMan-2.0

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