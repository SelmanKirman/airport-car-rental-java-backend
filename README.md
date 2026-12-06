<img width="1920" height="1080" alt="Screenshot" src="https://github.com/user-attachments/assets/b1333b3c-0427-4eaa-a01f-44cb7b869ea9" />
<img width="955" height="571" alt="Screenshotrecord" src="https://github.com/user-attachments/assets/69dc4e1e-2c4d-48e9-ac62-a30298e63a97" />

# AirportRent – Java Airport Car Rental Backend

**Java 21 · REST API · Flight-aware pickup · Dynamic pricing · Reservation conflict checks · Browser demo**

AirportRent is a self-contained Java portfolio application demonstrating backend development for an airport car rental service. It includes a working browser UI, REST API, validation, cost breakdown, and in-memory demo reservations.

> **Portfolio/demo only:** All cars, prices and bookings are fictional. Flight arrivals are entered by the user, **not automatically retrieved from airlines**. No real inventory, payments, production database or real reservations are involved.

## Key features

- Browse an example vehicle fleet for Frankfurt (FRA) and Berlin (BER)
- Quote airport rentals with transparent daily pricing and 19% demonstration VAT
- Flight-aware pickup: estimated landing time + 45 minutes for arrival/baggage processing
- Young driver (21–24), weekend pickup and after-hours pickup fees
- Insurance and add-ons (GPS, child seat)
- Check passenger and suitcase capacity
- Validate rental dates, ages, extras and JSON input
- Create in-memory demo reservations, and prevent overlapping rentals of the same vehicle
- Responsive browser demo at `http://localhost:8080`
- Standalone backend tests without external dependencies

## Quick start (Windows / VS Code)

**Prerequisite:** Java **JDK 21**. In the VS Code terminal run `java -version` and `javac -version`. **Conda is not needed** for a Java project.

1. Open this folder in VS Code.
2. In **PowerShell** run:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\run.ps1
```

3. Open **http://localhost:8080** in your browser.
4. Stop the server with `Ctrl+C`.

To run tests in a second terminal:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\test.ps1
```

**Linux / macOS (JDK 21):**

```bash
mkdir -p build/classes
javac -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java')
java -cp build/classes com.airportrent.App
```

## REST API

```text
GET  /api/health
GET  /api/vehicles?airport=FRA
POST /api/quotes
POST /api/reservations
GET  /api/reservations/RES-1001
```

Example quote using PowerShell (from the project root):

```powershell
$body = Get-Content .\docs\example-quote.json -Raw
Invoke-RestMethod -Uri 'http://localhost:8080/api/quotes' -Method Post -ContentType 'application/json' -Body $body | ConvertTo-Json -Depth 10
```

Sample flight ET706 is used only as a **manual demonstration input**. It is not a real-time or verified flight schedule.

See [API reference](docs/API.md), [example quote](docs/example-quote.json), and [sample reservation](docs/example-reservation.json).

## Architecture

```text
web/index.html + web/app.js     Browser interface
          |
          v
src/main/java/.../App.java      Java built-in HTTP REST server
          |
          v
RentalService.java             Validation, flight buffer, quotes, overlap checking
          |
          +--> Vehicle.java     Fictional fleet
          +--> Money.java       Cent-based calculations
          +--> Json.java        Small dependency-free JSON codec
          +--> Memory           Demo reservations, cleared on restart
```

### Why no Spring Boot?

This version intentionally runs on the **Java 21 JDK alone**, with **no Maven, Gradle, or external dependencies**. This makes it straightforward to inspect and run in VS Code. For a production-oriented extension, you could migrate the REST layer to Spring Boot and add PostgreSQL, JPA, migrations, authentication, deployment and integration tests.

## Business rules

All rules are fictional and documented in [docs/API.md](docs/API.md). Pickup is shifted to arrival + 45 min **only when a manual estimated flight arrival is supplied**, and only if this time is later than the requested pickup. A changed pickup can affect after-hours fee, rental duration and availability.

## Limitations and future improvements

- No live flight data; add a licensed flight-status API for real use
- No persistent DB; reservations disappear on restart
- Server bound to `127.0.0.1` for local demonstration
- No payment, email, login, cancellation or admin capabilities
- Simplified date/time rules: ISO local airport timestamps without time-zone conversions or daylight-saving safeguards
- In a production environment, implement robust authentication, transactional DB locking, security controls, audit logs, tax and commercial policy configuration, and monitoring

## Portfolio integrity

This is a **personal, AI-assisted demonstration project**, not commissioned customer work. Review and test the code yourself before presenting it as part of your expertise. The included tests show a reproducible baseline, not a production security audit.
