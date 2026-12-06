# AirportRent API reference

Base URL: `http://localhost:8080`

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/health` | Health check |
| `GET` | `/api/vehicles?airport=FRA` | Browse vehicles (FRA or BER); airport is optional |
| `POST` | `/api/quotes` | Price and availability quote; JSON request |
| `POST` | `/api/reservations` | Create an in-memory demo reservation |
| `GET` | `/api/reservations/RES-1001` | Read a demo reservation by ID |

## Required quote fields

- `vehicleId`: an ID returned by `/api/vehicles`
- `pickupAt`, `returnAt`: local ISO datetime, e.g. `2027-01-02T10:00:00` (demo uses local airport time without offset)

## Optional fields

- `driverAge` integer, default 30; minimum 21
- `passengers` integer, default 1; must fit vehicle
- `luggage` integer, default 0; must fit vehicle capacity
- `insurance`: `BASIC` (default) or `PREMIUM`
- `extras`: array of `GPS` / `CHILD_SEAT`, unique
- `flightNumber`, `flightScheduledArrival`, `flightEstimatedArrival`: strings. Flight arrivals are **manual inputs**, not fetched from a live service. If estimated time is provided, the effective pickup is the later of requested pickup and arrival + 45 minutes.

Reservations additionally require `customerName` and `customerEmail`. No actual booking or payment takes place. Reservation state is lost when the server restarts.

## Pricing rules (demonstration assumptions)

- Rental days: ceiling of actual rental duration divided by 24h (at least one)
- Vehicle daily rate: from fleet catalog
- Premium insurance: €19 per rental day; basic: €0
- Child seat: €8 per day; GPS: €6 per day
- Young driver (21–24): €18 per day
- Airport pickup: €25 per reservation
- After-hours pickup outside 07:00–21:59: €35 once
- Weekend pickup (Saturday/Sunday): 10% of rental base
- Demonstration VAT: 19% on subtotal
- Refundable security deposit: shown separately, not part of total and never charged

These are **fictional demo business rules**, not actual rental agency prices, airline tracking, tax advice, consumer-law interpretation, or operational booking guarantees.

## Status codes

`200` successful read/quote; `201` demo reservation; `400` invalid input; `404` not found; `405` unsupported method; `409` overlapping reservation; `500` unexpected server failure.
