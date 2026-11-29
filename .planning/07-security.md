# Security plan

| # | Area | Today | Plan |
|---|---|---|---|
| S1 | Password storage | Plain text | BCrypt through `PasswordEncoder` (strength 10). The `password_hash` column holds 60 characters. |
| S2 | Password rules | None | At least 8 characters, and must match the confirm field (`RegisterForm`). |
| S3 | Authentication | Session attributes set by hand | Spring Security form login with `AppUserDetailsService`, which looks users up by email for both roles (D-16) |
| S4 | Authorisation | `if(!student(s))` in every method | Path rules in `SecurityConfig` (see [05-routes-and-roles.md](05-routes-and-roles.md)), plus ownership checks in services (R6) |
| S5 | CSRF | None | Spring Security's default CSRF protection. Thymeleaf adds `_csrf` to forms automatically. |
| S6 | Session fixation | The same session ID is kept after login | Spring Security's default: a new session ID at login |
| S7 | Logout | GET link | A POST with CSRF, from a navbar button |
| S8 | Secrets | `root/root` and `admin/admin123` in source files | Environment variables (see [02-tech-stack.md](02-tech-stack.md)). The admin is created by a dev-only seeder (D-11). |
| S9 | Database user | `root` with access to every database | A dedicated `labslot` user, limited to the `labslot` database |
| S10 | Error leakage | Whitelabel pages with exception details | Custom error pages. `server.error.include-stacktrace=never` |
| S11 | Mass assignment | n/a | Forms bind to DTOs only, never to entities (architecture rule 5) |
| S12 | Login errors | "Invalid email or password." | Keep the same generic message, so it doesn't reveal which emails exist |

## Creating the MySQL user (run once)

```sql
CREATE DATABASE IF NOT EXISTS labslot;
CREATE USER IF NOT EXISTS 'labslot'@'localhost' IDENTIFIED BY '<choose a password>';
GRANT ALL PRIVILEGES ON labslot.* TO 'labslot'@'localhost';
FLUSH PRIVILEGES;
```

## Out of scope (D-02)

HTTPS setup, rate limiting, account lockout, email verification and password reset. List these as "future work" in the README.
