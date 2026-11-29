# Architecture

## Layers

```
Browser
  │
  ▼
Spring Security filter chain      Who are you? Are you allowed here? Is the CSRF token valid?
  │
  ▼
Controller   (controller/)        Reads the request, validates the form, calls a service, picks a page
  │
  ▼
Service      (service/)           Business rules, transactions (@Transactional), locking
  │
  ▼
Repository   (repository/)        Reads and saves entities (Spring Data JPA)
  │
  ▼
MySQL                             Tables created by Flyway (db/migration/)
```

### Rules

1. **A layer only calls the layer directly below it.** Controllers never use repositories, and templates never call services.
2. **Controllers contain no business rules.** If a rule can say "no", it belongs in a service or entity.
3. **Every method that changes data is `@Transactional`** and lives in a service.
4. **Entities protect their own state.** For example, `Slot.takeSeat()` refuses when no seats are left, and `Booking.cancelByStudent()` refuses unless the status allows it.
5. **Forms are DTOs, not entities.** Controllers bind `RegisterForm`, `SlotForm` and `LabForm`, never `@Entity` classes. This stops users from setting fields they shouldn't, such as `role`.
6. **Rule violations are exceptions.** A service throws `BookingRuleException` with a message the user can read. `GlobalExceptionHandler` turns it into a flash message or an error page.

## Package layout

```
src/main/java/com/labslot/
├── LabSlotBookingApplication.java
├── config/
│   ├── SecurityConfig.java
│   └── DevDataSeeder.java            (@Profile("dev"))
├── security/
│   ├── AppUserDetails.java
│   ├── AppUserDetailsService.java
│   └── RoleBasedSuccessHandler.java  (sends students to /student and admins to /admin)
├── controller/
│   ├── HomeController.java           (/ and /login)
│   ├── RegistrationController.java
│   ├── StudentController.java        (/student, /colleges, /labs/{id}/slots)
│   ├── BookingController.java        (book, my bookings, cancel)
│   └── admin/
│       ├── AdminBookingController.java
│       ├── AdminLabController.java
│       ├── AdminSlotController.java
│       └── AdminCollegeController.java
├── service/
│   ├── RegistrationService.java
│   ├── CatalogService.java           (colleges, labs, slots: read-only browsing)
│   ├── BookingService.java           (book, cancel, approve, reject)
│   └── AdminCatalogService.java      (create colleges, labs, slots)
├── repository/
│   ├── AppUserRepository.java
│   ├── CollegeRepository.java
│   ├── LabRepository.java
│   ├── SlotRepository.java
│   └── BookingRepository.java
├── domain/
│   ├── BaseEntity.java               (equals/hashCode by id)
│   ├── AppUser.java, Role.java
│   ├── College.java, Lab.java, Slot.java
│   └── Booking.java, BookingStatus.java
├── dto/
│   ├── RegisterForm.java
│   ├── LabForm.java
│   ├── SlotForm.java
│   └── validation/EndAfterStart.java (+ its validator)
└── exception/
    ├── BookingRuleException.java
    ├── NotFoundException.java
    └── GlobalExceptionHandler.java

src/main/resources/
├── application.yml
├── application-dev.yml
├── db/migration/
│   ├── V1__create_tables.sql
│   └── V2__seed_colleges.sql
├── static/css/app.css                (small additions on top of Bootstrap)
└── templates/
    ├── layout.html                   (navbar, flash messages, Bootstrap includes)
    ├── fragments/                    (status badge, pagination, form field)
    ├── public/   index, login, register
    ├── student/  home, colleges, labs, slots, bookings
    ├── admin/    bookings, labs, lab-form, slot-form, colleges
    └── error/    403, 404, 500

src/test/java/com/labslot/            (see 08-testing.md)
src/test/resources/application-test.yml
```

## A request, end to end: a student books a slot

1. `POST /slots/42/book` arrives with the session cookie and a `_csrf` token.
2. **Security** checks that the session is valid, the role is STUDENT and the CSRF token matches. If any check fails, it returns 403 or redirects to the login page.
3. **`BookingController.book`** takes the current user from `@AuthenticationPrincipal` and calls `bookingService.book(userId, 42)`.
4. **`BookingService.book`**, which is `@Transactional`:
   1. Loads the slot with `findByIdForUpdate`, which takes a row lock (D-08).
   2. Checks the slot is at another college, hasn't started, and that the student has no active booking for it (D-09).
   3. Saves `Booking.pending(student, slot, now)`, which takes the seat and creates the booking in one step (D-17).
5. The transaction commits. Either both changes are saved, or neither is.
6. The controller adds a flash message and redirects to `/bookings`. If a `BookingRuleException` was thrown, it redirects back to the slots page with the error message.
