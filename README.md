# Lab Slot Booking System — VS Code edition

Requirements: JDK 21, MySQL 8, VS Code, Extension Pack for Java, Maven.

1. Extract this ZIP.
2. Open the extracted folder in VS Code (the folder containing `pom.xml`).
3. Edit `src/main/resources/application.properties` and replace `CHANGE_ME` with your MySQL root password.
4. Ensure MySQL is running.
5. Open VS Code Terminal and run: `mvn spring-boot:run`
6. Open http://localhost:8081

Maven downloads dependencies on the first run, so internet is needed initially.

Demo admin login: `admin` / `admin123`.

The database schema and two sample colleges are initialized automatically. Student registration activates the account immediately. Booking requests are PENDING until admin approves/rejects.

Learning/demo warning: passwords are plain text and the admin credentials are seeded for local demonstration only. Do not deploy publicly without password hashing, CSRF protection, stronger authorization and validation. Back up an existing `lab_management` database before running.
