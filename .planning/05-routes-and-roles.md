# Routes and roles

Every POST needs a valid CSRF token, which Thymeleaf adds automatically to `th:action` forms.

## Public (anyone)

| Method | URL | Purpose | Replaces |
|---|---|---|---|
| GET | `/` | Landing page | `/` |
| GET | `/login` | Login form, shared by students and admins | `/login`, `/admin/login` |
| POST | `/login` | Handled by Spring Security | both login POSTs |
| GET | `/register` | Registration form | same |
| POST | `/register` | Create a student account | same |
| GET | `/css/**`, `/webjars/**`, `/error` | Static files and error pages | |

## Signed in (any role)

| Method | URL | Purpose | Replaces |
|---|---|---|---|
| POST | `/logout` | Log out (handled by Spring Security) | `GET /logout` |

## STUDENT

| Method | URL | Purpose | Replaces |
|---|---|---|---|
| GET | `/student` | Home: next session and counts | `/student` |
| GET | `/colleges` | Colleges other than the student's own | `/colleges` |
| GET | `/colleges/{collegeId}/labs` | Labs at one college | `/college/{id}` |
| GET | `/labs/{labId}/slots` | Upcoming slots for one lab | `/lab/{id}` |
| POST | `/slots/{slotId}/book` | Request a seat | `/book/{id}` |
| GET | `/bookings` | My bookings (`?view=upcoming` or `past`) | `/bookings` |
| POST | `/bookings/{bookingId}/cancel` | Cancel my booking | `/cancel/{id}` |

## ADMIN

| Method | URL | Purpose | Replaces |
|---|---|---|---|
| GET | `/admin` | Redirects to `/admin/bookings?status=PENDING` | `/admin` |
| GET | `/admin/bookings` | Requests, filtered with `?status=` | `/admin/bookings` |
| POST | `/admin/bookings/{id}/approve` | Approve | `/admin/booking/{id}/approve` |
| POST | `/admin/bookings/{id}/reject` | Reject | `/admin/booking/{id}/reject` |
| GET | `/admin/colleges` | List colleges | new |
| POST | `/admin/colleges` | Add a college | new |
| GET | `/admin/labs` | List labs, grouped by college | new |
| GET | `/admin/labs/new` | Add-lab form | part of `/admin` |
| POST | `/admin/labs` | Create a lab | `/admin/lab` |
| GET | `/admin/slots/new?labId=` | Add-slot form | part of `/admin` |
| POST | `/admin/slots` | Create a slot | `/admin/slot` |

## COLLEGE (added in Phase 9, D-23)

| Method | URL | Purpose |
|---|---|---|
| GET | `/register/college` | "Register your college" form (public) |
| POST | `/register/college` | Create a PENDING college and its account (public) |
| GET | `/college` | College dashboard. Shows a "not active" page if the college was suspended mid-session. |
| GET | `/admin/colleges?status=` | Main admin: colleges filtered by status. Opens on Pending when any are waiting. |
| POST | `/admin/colleges/{id}/approve` · `reject` · `suspend` · `reactivate` | Main admin: change a college's status |

Phase 10 adds `/college/labs`, `/college/slots` and `/college/bookings`.

## Access rules in `SecurityConfig`

```
/, /login, /register, /register/college,
/css/**, /webjars/**, /error                         → permitAll
/admin/**                                            → hasRole("ADMIN")
/college/**                                          → hasRole("COLLEGE")
everything else                                      → hasRole("STUDENT")
```

An admin who opens a student URL, or a student who opens `/admin/**`, gets the friendly 403 page.
