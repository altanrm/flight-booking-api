# Flight Booking API

[![CI](https://github.com/altanrm/flight-booking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/altanrm/flight-booking-api/actions/workflows/ci.yml)

A REST API for searching flights, looking at seat maps, booking a seat and cancelling a booking, written in Java 21 with Spring Boot 3.

The interesting part is a problem every reservation system has: two passengers must never get the same seat, even if their requests arrive at the same millisecond. Besides that, the API applies time rules (booking and cancellation deadlines), returns errors in one consistent format, and comes with API docs, a health check and a Docker image.

## What it does

- Search flights by route and date, and see a seat map with availability and the price of each seat
- Book a seat and get a six-character reference (PNR) like `H4678L`; cancelling frees the seat again
- No double booking: the seat's database row is locked during the booking transaction. A test sends 12 requests for the same seat at the same moment to prove it.
- Booking closes 60 minutes before departure and cancellation 24 hours before. Both values are in the configuration, not in the code.
- Invalid requests get back a list of every wrong field, in the standard RFC 9457 "problem details" format
- Swagger UI, a Spring Boot Actuator health endpoint, a Dockerfile and GitHub Actions CI
- 27 tests (unit, service, web and concurrency)

## Running it

You need JDK 21. Maven is not needed, the Maven Wrapper downloads it.

```bash
git clone https://github.com/altanrm/flight-booking-api.git
cd flight-booking-api
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Then open:

| URL | What's there |
|---|---|
| http://localhost:8080/swagger-ui.html | interactive API docs |
| http://localhost:8080/actuator/health | health check |
| http://localhost:8080/h2-console | in-memory database (JDBC URL `jdbc:h2:mem:flightbooking`, user `sa`) |

On startup the app creates a week of made-up flights (carrier code `XX`) starting from tomorrow. There are ready-made requests in [`http/requests.http`](http/requests.http) that you can run from IntelliJ IDEA.

Tests:

```bash
./mvnw test                     # Windows: mvnw.cmd test
```

Docker:

```bash
./mvnw package
docker build -t flight-booking-api .
docker run -p 8080:8080 flight-booking-api
```

## Endpoints

| Method | Path | What it does | Success | Errors |
|---|---|---|---|---|
| GET | `/api/flights?origin=IST&destination=LHR&date=2027-01-10` | flights on a route for one UTC day | 200 | 400 |
| GET | `/api/flights/{id}` | one flight with seat count and fares | 200 | 404 |
| GET | `/api/flights/{id}/seats` | seat map: every seat, cabin, availability, price | 200 | 404 |
| POST | `/api/bookings` | book a seat | 201 + `Location` | 400, 404, 409 |
| GET | `/api/bookings/{reference}` | get a booking | 200 | 404 |
| POST | `/api/bookings/{reference}/cancel` | cancel a booking and free the seat | 200 | 404, 409 |

Booking a seat:

```http
POST /api/bookings
Content-Type: application/json

{"flightId": 1, "seatNumber": "12A",
 "passenger": {"firstName": "Ayse", "lastName": "Yilmaz", "email": "ayse.yilmaz@example.com"}}
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/bookings/H4678L

{"reference": "H4678L", "status": "CONFIRMED", "flightNumber": "XX101", "origin": "IST", "destination": "LHR",
 "departureTime": "2026-12-17T06:45:00Z", "seatNumber": "12A", "cabinClass": "ECONOMY",
 "passenger": {"firstName": "Ayse", "lastName": "Yilmaz", "email": "ayse.yilmaz@example.com"},
 "price": 189.00, "currency": "EUR", "createdAt": "2026-12-16T18:08:58Z", "cancelledAt": null}
```

Trying to book the same seat again:

```json
{"type": "https://flight-booking.example/problems/seat-unavailable", "title": "Seat unavailable", "status": 409,
 "detail": "Seat 12A on flight XX101 is no longer available", "instance": "/api/bookings"}
```

An invalid request lists all of its problems at once:

```json
{"type": "https://flight-booking.example/problems/validation", "title": "Invalid request", "status": 400,
 "detail": "One or more fields are invalid", "instance": "/api/bookings",
 "errors": {"passenger.email": "must be a well-formed email address",
            "passenger.firstName": "must not be blank",
            "seatNumber": "must look like 12A (row number + seat letter)"}}
```

## How double booking is prevented

Checking "is the seat free?" and then saving the booking isn't enough, because two requests can both pass the check before either of them saves. So the booking transaction loads the seat with a database row lock (`SELECT ... FOR UPDATE`, using Spring Data's `@Lock(PESSIMISTIC_WRITE)`):

```mermaid
sequenceDiagram
    participant A as Request A
    participant B as Request B
    participant DB as Database
    A->>DB: SELECT seat 12A FOR UPDATE
    DB-->>A: seat (available), row locked
    B->>DB: SELECT seat 12A FOR UPDATE
    Note over B,DB: B waits for A's lock
    A->>DB: mark seat taken, insert booking, COMMIT
    DB-->>B: seat (taken)
    B-->>B: 409 Seat unavailable
```

Only that one seat row is locked, so different seats on the same flight can still be booked at the same time. `BookingServiceTest` checks both cases with 12 threads that start together. Without the lock the test fails: in that run, 10 of the 12 requests "booked" the same seat.

I went with a pessimistic lock instead of optimistic locking (`@Version`) because a popular seat is exactly where conflicts are expected. Waiting a few milliseconds for the lock gives a clear answer, while with optimistic locking the losing requests would fail and have to retry.

## Other decisions

- The code is split into layers: `web` (controllers, DTOs) -> `service` (transactions, business rules) -> `repository` (Spring Data JPA) -> `domain` (entities). Controllers never return entities, so the JSON doesn't change when the database model changes.
- All times are UTC `Instant`s, like in airline systems. Showing local time is the client's job.
- The current time comes from an injected `Clock`, so tests can move time around and check the deadlines exactly (booking 61 minutes before departure works, at 60 minutes it is refused).
- The booking rules live in `application.yml` and are bound to a typed `@ConfigurationProperties` record.
- The price is saved on the booking, so a later fare change doesn't change tickets that were already sold. Money is `BigDecimal`, never `double`.
- Cancelled bookings are kept with the status `CANCELLED` and a timestamp instead of being deleted.
- Booking references skip characters that are easy to mix up when read aloud (0/O, 1/I) and come from `SecureRandom`, so one reference can't be guessed from another.
- `open-in-view` is turned off, so the database is only used inside service transactions and there are no hidden queries while the JSON is being written.

## Project layout

```text
src/main/java/com/altanarmagan/flightbooking/
├── config/       clock, booking rules, OpenAPI info, demo data
├── domain/       Flight, Seat, Booking, Passenger, CabinClass, BookingStatus
├── repository/   Spring Data JPA repositories (the seat row lock is here)
├── service/      FlightService, BookingService, BookingReferenceGenerator
├── exception/    domain exceptions and the global error handler
└── web/          REST controllers and request/response records
src/test/java/...   27 tests: domain, service rules, concurrency, MockMvc API tests
http/requests.http  sample requests for IntelliJ IDEA
```

## Things I'd like to add

- PostgreSQL with Flyway migrations instead of the in-memory H2 database
- Sign-in with Spring Security and JWT, so passengers only see their own bookings
- Seat holds that expire after a few minutes while the passenger pays
- Paging and caching for flight search

## How this was made

This is a personal project. I chose the problem it solves and decided what it should do, based on the areas I want to work in. I built it with help from Claude (Anthropic's AI assistant): we talked through the design and exchanged ideas as the project moved forward, and I got Claude's help with the code and tests wherever I needed it, which in practice was a large part of them. Every change is built and tested automatically on GitHub Actions. If something looks wrong or you have a question, feel free to open an issue.

## License

MIT, see [LICENSE](LICENSE).
