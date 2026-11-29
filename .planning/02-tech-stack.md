# Tech stack

| Concern | Choice | Why |
|---|---|---|
| Language | Java 21 | Already in use. The installed Java 22 builds it. |
| Framework | Spring Boot 3.5.x | Already in use. |
| Build | Maven, through the Maven Wrapper (`mvnw`) | Maven isn't installed. The wrapper downloads it. |
| Web | Spring MVC and Thymeleaf | D-01 |
| UI | Bootstrap 5, loaded through WebJars | Works offline, and no CDN is needed. |
| Security | Spring Security 6 with BCrypt | See [07-security.md](07-security.md). |
| Data access | Spring Data JPA (Hibernate) | D-04 |
| Database | MySQL 8 | Already installed (service `MySQL80`). |
| Migrations | Flyway (`flyway-core` and `flyway-mysql`) | D-05 |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) | Checks form input, with custom rules such as `@EndAfterStart`. |
| Boilerplate | Lombok | Optional. Use it only for getters, constructors and logging. |
| Tests | JUnit 5, Spring Boot Test, MockMvc, `spring-security-test`, H2 | D-10 |
| Config | `application.yml` plus `dev` and `test` profiles, with secrets in environment variables | Keeps passwords out of the code. |

## Dependencies to add to `pom.xml`

```
spring-boot-starter-security
spring-boot-starter-data-jpa        (replaces spring-boot-starter-jdbc)
spring-boot-starter-validation
org.flywaydb:flyway-core
org.flywaydb:flyway-mysql
org.thymeleaf.extras:thymeleaf-extras-springsecurity6
org.webjars:bootstrap
org.webjars:webjars-locator-lite
org.projectlombok:lombok                 (optional)
spring-boot-starter-test                 (test)
org.springframework.security:spring-security-test   (test)
com.h2database:h2                        (test)
```

## Environment variables

| Variable | Used for | Example for dev |
|---|---|---|
| `LABSLOT_DB_URL` | JDBC URL. Optional, with a localhost default. | `jdbc:mysql://localhost:3306/labslot` |
| `LABSLOT_DB_USERNAME` | Database user | `labslot` |
| `LABSLOT_DB_PASSWORD` | Database password | *(set locally, never committed)* |
| `LABSLOT_ADMIN_USERNAME` | Admin username created by the dev seeder | `admin` |
| `LABSLOT_ADMIN_PASSWORD` | Admin password created by the dev seeder | *(set locally, never committed)* |

## Left out on purpose

Docker, email notifications, hosting and CI. They're out of scope for a portfolio project (D-02).
