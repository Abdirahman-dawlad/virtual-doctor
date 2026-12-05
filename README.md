# Virtual Doctor

Online doctor consultation platform: patients find doctors, book 30-minute slots with a simulated
payment, and receive documented consultations with prescriptions. Doctors manage availability and
consultations, admins manage specialties, doctors and see statistics.

**Stack:** Java 17 · Spring Boot 4.1.1 · Spring Security (session login, CSRF) · Spring Data JPA/Hibernate ·
MySQL 8.4 · Flyway · Thymeleaf · Bootstrap 5 (webjar) · vanilla JavaScript · springdoc OpenAPI

## Run locally
1. `docker compose up -d`  – starts MySQL 8.4 (port 3306; set `DB_PORT` if 3306 is taken, see `.env.example`)
2. Run `VirtualDoctorApplication` in IntelliJ, or `./mvnw spring-boot:run`
3. Open http://localhost:8080  (API docs: http://localhost:8080/swagger-ui.html)

Flyway creates the schema on first start, the `DataSeeder` adds demo data (only if the database is empty).

## Demo accounts (local development only, never use in production)
| Role    | Email                               | Password       |
|---------|-------------------------------------|----------------|
| Admin   | admin@virtualdoctor.local           | Admin#12345    |
| Patient | patient@virtualdoctor.local         | Patient#12345  |
| Doctor  | anna.mueller@virtualdoctor.local    | Doctor#12345   |

Nine more doctors use the same password: jonas.weber, lena.fischer, markus.schneider, sofia.wagner,
david.becker, emma.hoffmann, lukas.schulz, mia.koch, paul.richter (all `@virtualdoctor.local`).

## Try it
1. Log in as patient → *Find a doctor* → pick a doctor → choose a date → slot → *Pay (demo) and book*.
2. Log in as that doctor → *Confirm* → *Start consultation* → write notes, add prescriptions → *Complete*.
3. Back as patient: open the appointment, view diagnosis and prescription, print it.
4. As admin: dashboard statistics, approve newly registered doctors, manage specialties.

## Domain model
User 1–1 PatientProfile · User 1–1 Doctor · Specialty 1–N Doctor · Doctor 1–N AvailabilitySlot ·
Doctor 1–N Appointment · User(patient) 1–N Appointment · Appointment 1–1 Payment ·
Appointment 1–1 Consultation · Consultation 1–N Prescription · Prescription 1–N PrescriptionItem

Appointment status: REQUESTED → CONFIRMED → IN_PROGRESS → COMPLETED (or CANCELLED / REJECTED).
Double booking is blocked twice: by a free-slot check in the service and by a unique index on
`(doctor_id, active_start)`; `active_start` is set to NULL when an appointment is cancelled or rejected.

## REST API (`/api`, JSON, problem-details errors)
| Method & path                         | Who       | Purpose                               |
|---------------------------------------|-----------|---------------------------------------|
| GET  /api/doctors?q=&specialtyId=&page= | public  | search doctors (paged)                |
| GET  /api/doctors/{id}/slots?date=    | public    | free slots on a date                  |
| POST /api/appointments                | patient   | book + simulated payment              |
| POST /api/appointments/{id}/cancel    | patient/doctor | cancel (patient: 24 h rule)      |
| POST /api/consultations/{appointmentId} | doctor  | complete consultation + prescriptions |
| GET  /api/me/export                   | logged in | GDPR data export (JSON file)          |
| GET  /api/admin/stats                 | admin     | dashboard statistics                  |

## Security and privacy notes
BCrypt passwords · CSRF on (forms + `X-CSRF-TOKEN` for fetch) · role checks on URLs and with `@PreAuthorize` ·
ownership checks in services · no CDN (assets served locally) · no medical data in logs ·
GDPR consent at registration, data export, account deletion (anonymisation; completed consultations are
retained for the documentation period).

## Tests
`./mvnw test` – unit tests (status rules, booking and cancellation rules) and a Testcontainers context test (needs Docker).

## Configuration
Everything is in `application.properties` (`-dev` / `-prod` profiles). DB settings come from the environment
(`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`). Set `spring.jpa.hibernate.ddl-auto=validate`
if you want Hibernate to verify the schema at startup.
