# Appointment Tracking System — Iteration III

SOEN 342 | Concordia University | Fall 2026

This implementation extends the Iteration II Java command-line prototype. It retains patient registration, availability search and generation, CSV import/export, appointment booking/cancellation, waiting-list priorities and phone offers. Iteration III adds referrals, resources, consultation finalization, SQLite and iCalendar export.

## Run

Install JDK 11 or newer and Apache Maven. Open a terminal in this **Implementation** folder (where `pom.xml` and `schema.sql` are located):

```sh
mvn compile exec:java -Dexec.mainClass=Main
```

Maven downloads the SQLite JDBC dependency on the first run. A `clinic.db` file is created in this folder. The database loads on startup and saves after menu actions. For an alternative database:

```sh
mvn compile exec:java -Dexec.mainClass=Main -Dexec.args=test-clinic.db
```

## Menu and sample workflow

1. Register a professional (option 10) and patient (8). Import the provided `availability.csv` (4), or generate new availability (3). The supplied CSV dates are November 2026; use new dates for a future-calendar demo. Imported professional IDs get placeholder records if not registered; option 10 can fill in names and specialties.
2. Register resources (11), e.g. `ROOM1` and `ECG1`.
3. Issue a referral (13), specifying patient, registered referring professional, requested specialty and/or professional, and referral type.
4. Book an appointment (1), choosing an existing schedule ID and optionally a referral and comma-separated resource IDs. Use option 17 to view records. Option 12 can change resources and option 14 can link a referral to an existing booked appointment. A phone-offer booking can receive resources/referral afterward through these same options.
5. Conduct or finalize consultation (15), using additional notes for any details not represented as dedicated fields. Completed appointments cannot be cancelled or finalized again.
6. Export appointments (16): choose professional, patient or referral type; enter the filter value, optional start date and an `.ics` filename. Blank start date means today in the clinic timezone (America/Toronto). Cancelled records are excluded. The export uses generic summaries, UTC timestamps and opaque UIDs; no patient names, medical notes, insurance or RAMQ data are included for any filter.
7. Exit (9), restart and check records (17).

## Code organization

| File | Purpose |
|---|---|
| Main.java | Existing CLI plus Iteration III operations |
| Models.java | Patient, HealthcareProfessional, ProfessionalSchedule, Appointment, WaitlistEntry, AppointmentOffer, Resource, Referral |
| Services.java | Existing domain services and new referral/resource/consultation operations |
| CSVService.java | Legacy schedule CSV import and export |
| DatabaseManager.java | JDBC relational persistence gateway; transactional save/load |
| schema.sql | Nine SQLite tables including appointment-resource join table |
| CalendarGateway.java | CalendarGateway interface, ICalGateway implementation, basic ICalendarWriter library, CalendarEvent and CalendarExportService |
| pom.xml | Maven Java 11 compiler and SQLite JDBC dependency |
| SmokeTest.java | Domain, calendar, CSV, waiting list and optional SQLite round-trip tests |

## Business rules

- Start time must be strictly earlier than end time.
- Referrals must identify a registered referring professional and a requested professional and/or specialty.
- Booking uses an existing professional schedule slot and takes its start/end times directly.
- Professional and resource overlaps are rejected for non-cancelled appointments. Adjacent appointments are permitted.
- Cancelled appointments release their schedule and no longer reserve resources.

Formal OCL expressions and UML artifacts are separate deliverables, not included in this code package.

## Test

```sh
mvn compile exec:java -Dexec.mainClass=SmokeTest -Dexec.args=--database
```

Without Maven, the non-database tests can run with the JDK alone:

```sh
javac -d build *.java
java -cp build SmokeTest
```

Verification at packaging: compiled with `javac --release 11`; domain/CSV/calendar smoke tests passed; SQL schema executed successfully with SQLite. JDBC round-trip test is included but not executed here because Maven and its JDBC jar were unavailable and dependency download failed. Run it locally before submission.

## Scope and design assumptions

- Single-user CLI, not a concurrent or production medical application. SQLite saves the full relational working state after each menu action in a transaction; multiple simultaneous processes are not supported. Consultation state and notes are stored on Appointment rather than in a separate table/class. Resources are optional and tracked by individual IDs; referrals use a text type. These are implementation choices to align with the supplied prototype, not additional assignment requirements.
- The basic internal iCalendar writer is behind the Gateway interface; iCal4j is optional in the assignment and is not used here. No live calendar integrations or automated phone calls are implemented.
- CSV is a schedule interchange format, not a full backup. Legacy CSV rows marked Booked block the slot but cannot reconstruct the original patient/appointment; an import with an invalid later row may retain earlier valid rows. Use SQLite for full persistence.
- Payments, prescription tracking, invoice generation and external medical data transfers are outside Iteration III scope. No authentication/role enforcement or encrypted medical-record storage is added; use synthetic demo data only.
- Original Iteration II assignment specification was not supplied in this turn; resource and consultation details beyond the Iteration III brief are not independently verified against it. Review against your earlier use cases and TA feedback.
