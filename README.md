# Booking API

![CI](https://github.com/USERNAME/booking-api/actions/workflows/ci.yml/badge.svg)

A REST API for booking meeting rooms. Its core rule is that **a room can never be double-booked**, and that rule holds even when two requests arrive at the same moment.

**Stack:** Java 21 · Spring Boot 3 · Spring Data JPA · PostgreSQL · Flyway · Spring Security · Testcontainers · Docker · GitHub Actions

## Why this project is interesting
Checking "is the slot free?" and then inserting the booking is a classic race condition. If two users book the same slot at the same moment, both checks can pass. This API stops double-booking in two layers:

1. **Service layer:** an overlap query (`start < otherEnd AND otherStart < end`) rejects most conflicts with a clear `409` message.
2. **Database layer:** a PostgreSQL `EXCLUDE USING gist` constraint on `(room_id, tsrange(start, end))` makes overlapping confirmed bookings impossible. A request that loses the race also gets a `409` response.

Cancelled bookings free the slot, and back-to-back bookings (10:00–11:00, then 11:00–12:00) are allowed.

## Run it
```bash
docker compose up --build
```
Then open http://localhost:8080/swagger-ui.html. Demo users: `alice` / `password`, `bob` / `password`, `admin` / `admin`. Set real passwords with the `DEMO_USER_PASSWORD` and `DEMO_ADMIN_PASSWORD` environment variables.

```bash
# List rooms with at least 8 seats
curl -u alice:password "http://localhost:8080/api/rooms?minCapacity=8"

# Book a room
curl -u alice:password -H "Content-Type: application/json" \
  -d '{"roomId":2,"startTime":"2027-01-15T10:00:00","endTime":"2027-01-15T11:00:00"}' \
  http://localhost:8080/api/bookings

# Trying the same slot as bob returns 409 Conflict
```

## Endpoints
| Method | Path | Who | Purpose |
|---|---|---|---|
| GET | `/api/rooms?minCapacity=n` | any user | List rooms by capacity |
| POST | `/api/rooms` | admin | Create a room |
| POST | `/api/bookings` | any user | Book a room |
| GET | `/api/bookings/mine` | any user | My bookings |
| DELETE | `/api/bookings/{id}` | owner or admin | Cancel a booking |

Errors use the RFC 7807 `ProblemDetail` JSON format.

## Tests
```bash
mvn verify   # needs Docker for the integration tests
```
- **Unit tests** (`BookingServiceTest`) cover the business rules with Mockito: overlap, time order, the 8-hour limit, and ownership.
- **Integration tests** (`BookingApiIntegrationTest`) run the full HTTP → security → JPA path against a real PostgreSQL in Testcontainers, with the Flyway migrations applied.

## Design notes
- The schema is owned by Flyway. Hibernate runs with `ddl-auto: validate`, so drift fails fast.
- `open-in-view` is off. Entities are mapped to DTOs inside the transaction, so API responses never trigger lazy loading.
- An index on `(room_id, start_time, end_time)` keeps the overlap check fast.

## What I'd do next
- Replace HTTP Basic with OAuth2/OIDC (Keycloak or Entra ID)
- Add recurring bookings and time-zone handling for users across regions
- Paginate `/mine` and add an availability-search endpoint
