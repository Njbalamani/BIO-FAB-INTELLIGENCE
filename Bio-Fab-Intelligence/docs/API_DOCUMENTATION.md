# API Documentation

Base URL: `http://<host>:8080/api/v1` (dev direct) or `http://<host>/api/v1` (proxied by Nginx).
Interactive Swagger UI: `/swagger-ui.html`; OpenAPI JSON: `/v3/api-docs`.

## Conventions

- **Auth**: send `Authorization: Bearer <accessToken>` on all protected endpoints.
- **Envelope** for single resources:
  ```json
  { "success": true, "message": "OK", "data": { }, "timestamp": "2026-01-01T00:00:00Z" }
  ```
- **Paged** payloads use `PageResponse<T>`:
  ```json
  { "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0, "last": true }
  ```
- **Paging** query params: `page` (0-based), `size`. Many list endpoints also accept filters
  (`status`, `facilityId`, etc.).
- **Errors**: `{ "success": false, "message": "..." }` with appropriate HTTP status
  (400 validation, 401 unauthorized, 403 forbidden, 404 not found, 429 rate limited, 500 server).
- **Roles** (for authorization): `ADMIN`, `MANAGER`, `OPERATOR`, `ANALYST`, `VIEWER`.

## Authentication — `/auth`

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/auth/register` | public | Register (self-registered ADMIN → MANAGER) |
| POST | `/auth/login` | public | Returns `AuthResponse` (tokens + user) |
| POST | `/auth/refresh` | public | Exchange refresh token for new tokens |
| GET | `/auth/health` | public | Auth subsystem health |

`AuthResponse` = `{ accessToken, refreshToken, tokenType, expiresIn, user }`;
`UserDto` = `{ id, username, email, fullName, department, phone, enabled, roles[] }`.

## Users — `/users`

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/users/me` | any | Current user profile |
| PUT | `/users/me` | any | Update own profile |
| GET | `/users` | admin/manager | List users (paged, optional `q`) |

## Admin — `/admin` (ADMIN only)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/admin/users` | List users |
| PATCH | `/admin/users/{id}/roles` | Set roles (`{ "roles": ["MANAGER", ...] }`) |
| PATCH | `/admin/users/{id}/enabled?enabled=` | Enable/disable account |
| GET | `/admin/roles` | List roles |
| POST | `/admin/roles` | Create role |
| GET | `/admin/audit-logs` | Audit trail |
| GET | `/admin/stats` | Platform statistics |

## Facilities — `/facilities`
`GET /` · `GET /{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}`

## Production lines — `/production-lines`
`GET /` (optional `facilityId`) · `GET /{id}` · `POST /` · `PUT /{id}` · `DELETE /{id}`

## Bioreactors — `/bioreactors`
`GET /` (optional `productionLineId`) · `GET /{id}` · `GET /{id}/performance` · `POST /` ·
`PUT /{id}` · `DELETE /{id}`

## Fermentation — `/fermentation`
| Method | Path | Description |
|--------|------|-------------|
| GET | `/fermentation?page&size&status` | List runs |
| GET | `/fermentation/{id}` | Run detail |
| GET | `/fermentation/{id}/readings` | Readings for run |
| POST | `/fermentation` | Create run |
| PUT | `/fermentation/{id}` | Update run |
| PATCH | `/fermentation/{id}/status?status=` | Change status |

## Batches — `/batches`
| Method | Path | Description |
|--------|------|-------------|
| GET | `/batches?page&size&status` | List batches |
| GET | `/batches/{id}` | Detail |
| GET | `/batches/{id}/traceability` | Run + materials + quality + deviations |
| POST | `/batches` | Create batch |
| PUT | `/batches/{id}` | Update |
| PATCH | `/batches/{id}/status?status=` | Change status |

## Materials — `/materials`
`GET /` · `GET /low-stock` · `GET /{id}` · `GET /{id}/usage` · `POST /` · `PUT /{id}` ·
`POST /usage` (record consumption against a batch)

## Process parameters — `/process-parameters`
| Method | Path | Description |
|--------|------|-------------|
| GET | `/process-parameters?fermentationRunId` | List setpoints |
| GET | `/process-parameters/analytics/{bioreactorId}?hours=` | Aggregated series |
| POST | `/process-parameters` | Create |
| PUT | `/process-parameters/{id}` | Update |
| DELETE | `/process-parameters/{id}` | Delete |

## Telemetry / readings — `/process-parameters/readings`
| Method | Path | Description |
|--------|------|-------------|
| GET | `/process-parameters/readings/{bioreactorId}?page&size` | Paged readings |
| POST | `/process-parameters/readings` | Single reading |
| POST | `/process-parameters/readings/batch` | Batch of readings (gateway) |

## Quality — `/quality`
`GET /?status&batchId` · `GET /trends` · `GET /summary` · `POST /`

## Deviations — `/deviations`
`GET /?page&size&status` · `GET /summary` · `GET /{id}` · `POST /` · `PUT /{id}` ·
`PATCH /{id}/resolve?correctiveAction=`

## Contamination — `/contamination`
`GET /?unacknowledged` · `POST /` · `PATCH /{id}/acknowledge`

## Equipment — `/equipment`
`GET /` · `GET /{id}` · `GET /{id}/health` · `POST /` · `PUT /{id}` · `DELETE /{id}`

## Maintenance — `/maintenance`
`GET /?status&equipmentId` · `GET /summary` · `GET /{id}` · `POST /` · `PUT /{id}` ·
`PATCH /{id}/complete`

## Sensors — `/sensors`
`GET /?bioreactorId` · `POST /` · `DELETE /{id}`

## Notifications — `/notifications`
`GET /?page&size&unread` · `GET /unread-count` · `PATCH /{id}/read` · `PATCH /read-all`

## Analytics — `/analytics`
`GET /overview` · `GET /kpis` · `GET /production-trend?days=` · `GET /ai-health` ·
`GET /predictions`

## AI proxy — `/ai`
| Method | Path |
|--------|------|
| POST | `/ai/bioprocess/analyze` |
| POST | `/ai/fermentation/predict` |
| POST | `/ai/yield/estimate` |
| POST | `/ai/deviations/detect` |
| POST | `/ai/equipment/predict` |
| POST | `/ai/quality/analyze` |

## Infrastructure — `/infrastructure`
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/infrastructure/system` | token | Live host/JVM snapshot |
| POST | `/infrastructure/ingest` | `X-Agent-Key` | Agent metric ingest |
| GET | `/infrastructure/nodes` | token | Registered nodes/latest metrics |
| GET | `/infrastructure/nodes/{nodeId}/history` | token | Node metric history |

See `ai-service` `/ai/v1/*` for the underlying ML service (health, models, predictions).
