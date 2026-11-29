# Testing plan

Tests run on H2 in MySQL mode under the `test` profile (D-10). Flyway runs the same migrations as in dev. Run them with `./mvnw test`.

## Unit tests (no Spring context, fast)

| Test class | What it checks |
|---|---|
| `SlotTest` | `takeSeat()` refuses at 0. `returnSeat()` never goes above `totalSeats`. |
| `BookingTest` | Every allowed status change works. Every other change throws. A seat is returned exactly once. |
| `EndAfterStartValidatorTest` | End before, equal to and after the start time. |

## Service tests (`@SpringBootTest` with H2)

| Test class | Rules covered |
|---|---|
| `BookingServiceTest` | R1 (own college refused), R2 (past slot refused), R3 (second active booking refused), R9 (rebook after cancel allowed), R4 (last seat taken, next booking refused) |
| `BookingDecisionTest` | Approve or reject only from PENDING. Reject returns a seat. Cancelling a rejected booking is refused (bug B1). |
| `AdminCatalogServiceTest` | R7 (seats over capacity refused) |
| `RegistrationServiceTest` | Duplicate email refused. Password stored as a BCrypt hash, not plain text. |

## Web and security tests (`@SpringBootTest` with MockMvc)

| Test class | What it checks |
|---|---|
| `SecurityRulesTest` | Anonymous users are redirected to `/login`. A student gets 403 on `/admin/**`. An admin gets 403 on student pages. |
| `CsrfTest` | A POST without a CSRF token gets 403. |
| `BookingControllerTest` | Booking redirects to `/bookings` with a success message. A rule violation shows its error message. |
| `OwnershipTest` | Student A can't cancel student B's booking (R6). |

## Not covered

- MySQL-specific row-locking behaviour. H2 locks differently, so concurrency is checked by hand in dev, by double-clicking and using two browsers.
- Visual layout. Check it by hand against the screen previews.
