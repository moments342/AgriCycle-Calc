# AgriCycle Frontend API Contract

This contract captures the backend surface that should be treated as stable before building the first frontend MVP.

## Runtime

- Base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Authentication: `Authorization: Bearer <accessToken>`
- Default dev frontend origins allowed by CORS:
  - `http://localhost:5173`
  - `http://127.0.0.1:5173`
  - `http://localhost:3000`
  - `http://127.0.0.1:3000`
- Override allowed origins with `APP_SECURITY_CORS_ALLOWED_ORIGINS`.

## Auth

### Register

`POST /api/auth/register`

```json
{
  "fullName": "Ana Souza",
  "email": "ana@example.com",
  "password": "AgriCycle123!"
}
```

Returns the authenticated user and access token.

### Login

`POST /api/auth/login`

```json
{
  "email": "ana@example.com",
  "password": "AgriCycle123!"
}
```

Returns the authenticated user and access token.

### Current User

`GET /api/auth/me`

Returns the authenticated user's id, email, and name.

## Core Setup Flow

The frontend should create and navigate records in this order:

1. `POST /api/farms`
2. `POST /api/plots`
3. `POST /api/crop-periods`
4. `POST /api/operational-records`
5. `GET /api/br-compiled-inputs/{recordId}`
6. `POST /api/br-calc/runs`
7. `GET /api/br-calc/runs/{id}/modules`
8. `GET /api/br-calc/runs/{id}/lci`
9. `GET /api/dashboard/summary`
10. `GET /api/dashboard/monthly`
11. `GET /api/dashboard/annual`
12. `GET /api/dashboard/plots-ranking`
13. `GET /api/dashboard/farms-comparison`

The backend enforces ownership through the bearer token. The frontend should not send user ids in create requests.

## Catalogs

Use catalogs to drive select fields and unit choices:

- `GET /api/catalogs/item-categories`
- `GET /api/catalogs/fertilizers`
- `GET /api/catalogs/pesticides`
- `GET /api/catalogs/operations`
- `GET /api/catalogs/manures`
- `GET /api/catalogs/environmental-propagation`
- `GET /api/catalogs/sugarcane-residues`
- `GET /api/catalogs/adjuvants`
- `GET /api/catalogs/packaging`
- `GET /api/catalogs/treated-water`
- `GET /api/catalogs/electricity-heat`
- `GET /api/catalogs/drying`
- `GET /api/catalogs/vehicle-fuels`
- `GET /api/catalogs/br-modules`

All operational item categories are now backed by planilha-derived catalogs and require `catalogCode`.
For catalog-backed inputs, the backend resolves the canonical `itemName`, default nutrient composition when available, source workbook, source sheet, and allowed unit set.

## Operational Record Item

`POST /api/operational-records`

```json
{
  "plotId": "uuid",
  "cropPeriodId": "uuid",
  "applicationDate": "2026-02-10",
  "notes": "optional notes",
  "items": [
    {
      "category": "CORRECTIVE_AND_FERTILIZER",
      "catalogCode": "urea",
      "quantity": 50,
      "unit": "kg/ha",
      "compositionNPercent": null,
      "compositionP2o5Percent": null,
      "compositionK2oPercent": null,
      "reliabilityScore": 1,
      "completenessScore": 2,
      "temporalDifferenceScore": 3,
      "geographicalDifferenceScore": 4,
      "technologicalDifferenceScore": 5,
      "notes": "optional item notes"
    }
  ]
}
```

Validation rules:

- `applicationDate` must be inside the crop period.
- `quantity`, `densityKgPerM3`, and `benefitTimeYears` must be greater than zero when provided.
- Percentage fields must be between `0` and `100`.
- Pedigree scores follow the BR-LCI matrix scale and must be between `1` and `5`.

The core operational resources now support editing:

- `PUT /api/farms/{id}`
- `PUT /api/plots/{id}`
- `PUT /api/crop-periods/{id}`
- `PUT /api/operational-records/{id}`

When an operational record is edited, existing BR-Calc runs for that record are retained for audit but marked `STALE`; dashboard projections for that record are removed until the user recalculates.

## BR Calculation

`POST /api/br-calc/runs`

```json
{
  "operationalRecordId": "uuid",
  "climateCondition": "WARM",
  "soilPh": 6.5,
  "modules": ["AMMONIA", "NO2", "N2O"]
}
```

If `modules` is omitted or empty, the backend attempts the full module list. Implemented modules return `COMPLETED`; planned modules return `PENDING`; a mixed run returns `PARTIAL`. Runs can also be marked `STALE` after the source operational record is edited.

Currently implemented modules:

- `AMMONIA`
- `NO2`

Planned technical placeholders from the BR-Calc workbook:

- `FARMYARD_MANURE`
- `VINASSE`
- `NITRATE_LEACHING`
- `N2O`
- `PHOSPHORUS`
- `FOSSIL_CO2`
- `BIOMASS_BURNING`
- `CARBON_UPTAKE`
- `HEAVY_METALS`
- `PEST_LCI`
- `LUC`
- `SOLID_WASTES`

Catalog module statuses are now product-facing:

- `IMPLEMENTED`: calculated by the backend today.
- `PLANNED`: workbook-backed and prioritized for implementation.
- `UNSUPPORTED`: visible for traceability but outside the current MVP calculation scope.

## LCI Result

`GET /api/br-calc/runs/{id}/lci`

Returns:

- `technosphereCategories`: projected from operational items into the BR-LCI workbook categories.
- `biosphereModules`: one entry per BR-Calc module.
- `summary.projectedBiosphereFlows`: counts calculated biosphere flows.

For completed `AMMONIA` and `NO2` runs, biosphere module entries include projected flows per `1 ha`.
Modules without a finished backend implementation remain `PLACEHOLDER`, matching the current workbook evidence.

## Dashboard

Dashboard endpoints read normalized `calculated_flows` generated immediately after each BR-Calc run. They do not parse module JSON at request time.

Supported optional filters:

- `from`: ISO date
- `to`: ISO date
- `year`: integer
- `farmId`: UUID
- `plotId`: UUID

Endpoints:

- `GET /api/dashboard/summary`
- `GET /api/dashboard/monthly`
- `GET /api/dashboard/annual`
- `GET /api/dashboard/plots-ranking`
- `GET /api/dashboard/farms-comparison`

The dashboard ignores `STALE` runs.

## Dev Scenario

`GET /api/dev/canonical-scenario`

This route is available for local development and smoke tests. When a dev seed token is configured, send:

`X-Dev-Seed-Token: <token>`

It returns ids and paths for a ready canonical flow. The canonical seed now also creates additional records across multiple months and a second farm so dashboard comparison endpoints have useful local demo data.
