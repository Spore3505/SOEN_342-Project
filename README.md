# SOEN 342 — Appointment Tracking System

**Concordia University | Fall 2026**

## Team Members

- Muhammad Mobin Syed (40299024)
- Jotnivaas Gill (40260752)
- Elias Salgar-Moshonas (40292962)

## Project Overview

The Appointment Tracking System is a Java command-line application for healthcare clinics. It supports patient registration, professional availability, appointment scheduling, waiting lists, referrals, resource allocation and consultation notes. The final implementation uses SQLite for persistent storage and supports CSV schedule exchange and iCalendar appointment export.

The project was developed in three iterations using UML for requirements analysis and object-oriented design.

## Iteration I — Requirements Analysis

- UML Use Case Diagram and Domain Model
- System Sequence Diagrams (SSDs)
- Fully dressed success and failure scenarios for UC1 (Book Appointment), UC2 (Conduct Consultation) and UC3 (Issue Referral)
- System operations and operation contracts

[Iteration I deliverables](Iteration_1/) | [Final report](Iteration_1/SOEN342_Iteration1_Final.pdf) | [Use cases and operation contracts](Iteration_1/part4and5.md)

## Iteration II — System Design and Proof of Concept

Iteration II extends the requirements with waiting-list and resource management concepts, updated UML models and a Java proof of concept. The prototype supports scheduling, patient registration, CSV exchange, cancellation, waiting-list priorities and phone offers using in-memory storage.

- [Iteration II deliverables](iteration%20II/)
- [Use Case Diagram](iteration%20II/UML%20Use%20case%20Diagram/)
- [Domain Model](iteration%20II/UML%20Domain%20Model/)
- [System Sequence Diagrams](iteration%20II/Updated%20SSDs/)
- [Interaction Diagrams](iteration%20II/UML%20interaction%20diagrams/)
- [Class Diagram](iteration%20II/UML%20Class%20Diagram/)
- [Java proof of concept and instructions](iteration%20II/PoC/README.md)

## Iteration III — Final Implementation and Deployment

Iteration III extends the Java prototype with SQLite persistence, referrals, resource allocation, consultation finalization, iCalendar export and enforcement of appointment and referral constraints.

### Deliverables

| Artifact | Location |
|---|---|
| Final Java application | [Implementation](Iteration_3/Implementation/) |
| Installation and usage instructions | [Implementation README](Iteration_3/Implementation/README.md) |
| Updated UML Use Case Diagram | [Use Case Diagram](Iteration_3/UML%20Use%20Case%20Diagram/) |
| Updated UML Domain Model | [Domain Model](Iteration_3/UML%20Domain%20Model/) |
| Updated UML Class Diagram | [Class Diagram](Iteration_3/UML%20Class%20Diagram/) |
| UML System Data Model | [System Data Model](Iteration_3/System%20Data%20Model/) |
| iCalendar Export Sequence Diagram | [Sequence Diagram](Iteration_3/UML%20Sequence%20Diagram/UC7_ExportAppointmentsToICal.png) |
| OCL Constraints | [OCL document](Iteration_3/OCL%20Constraints/OCL_constraints.pdf) |
| Updated Interaction Diagrams | [Interaction Diagrams](Iteration_3/Updated%20Interaction%20Diagram/) |
| Updated System Sequence Diagrams | [SSDs](Iteration_3/Updated%20SSD%27s/) |

### Final Application Features

- Register patients, healthcare professionals and resources.
- Generate weekly or monthly availability and search available slots.
- Import and export availability using CSV files.
- Book and cancel appointments.
- Manage waiting lists, priorities and phone offers.
- Issue referrals and associate them with appointments.
- Allocate resources and prevent conflicting bookings.
- Record consultation notes and finalize appointments.
- Export appointments to iCalendar (.ics) by professional, patient or referral type.
- Save and restore records using SQLite.

### Implementation Structure

```text
Iteration_3/Implementation/
├── Main.java
├── Models.java
├── Services.java
├── CSVService.java
├── DatabaseManager.java
├── CalendarGateway.java
├── SmokeTest.java
├── schema.sql
├── pom.xml
├── availability.csv
├── exported_availability.csv
├── .gitignore
└── README.md
```

## How to Run the Final Application

### Requirements

- JDK 11 or newer
- Apache Maven (or IntelliJ IDEA with Maven support)

Clone the repository and navigate to the final implementation:

```bash
git clone https://github.com/Spore3505/SOEN_342-Project.git
cd SOEN_342-Project/Iteration_3/Implementation
mvn compile exec:java -Dexec.mainClass=Main
```

Maven downloads the SQLite JDBC dependency automatically. The application creates `clinic.db` using `schema.sql` and restores saved records on startup.

Alternatively, open the Implementation folder as a Maven project in IntelliJ IDEA, load the Maven dependencies, and run Main.java. Set the working directory to the Implementation folder.

### Example Workflow

1. Register a professional (option 10) and patient (option 8).
2. Create availability (option 3).
3. Register resources (option 11) and issue a referral if needed (option 13).
4. Book an appointment (option 1).
5. Record consultation notes or finalize an appointment (option 15).
6. Export appointments to iCalendar (option 16).
7. View records (option 17), exit (option 9), and restart to verify persistence.

Use synthetic patient information for demonstrations.

## Business Rules and OCL

The system implements the following six rules:

1. Appointment start time must precede end time.
2. A referral must identify a referring healthcare professional.
3. A referral must specify a requested specialty, a requested professional, or both.
4. A booked appointment must fall within the professional's schedule.
5. Distinct non-cancelled appointments for the same professional must not overlap.
6. Resources must not be double-booked for overlapping non-cancelled appointments.

The Java services enforce scheduling and resource rules, with additional integrity checks in the SQLite schema. Formal OCL expressions are provided separately in the OCL constraints document.

## Testing

Run the included smoke test suite from the Implementation folder:

```bash
mvn compile exec:java -Dexec.mainClass=SmokeTest -Dexec.args=--database
```

During local manual testing, all 13 planned checks passed: registration of professionals and patients, availability creation, appointment booking, duplicate slot rejection, resource registration and allocation, resource conflict rejection, referral creation and referral-based booking, consultation finalization, iCalendar export and record persistence after restart.

These manual checks do not constitute exhaustive testing of every constraint, export filter or edge case. See the implementation README for additional testing instructions.

## Architecture and Data Storage

- **Presentation:** Main.java provides the command-line interface.
- **Domain:** Models.java and Services.java represent business concepts and operations.
- **Persistence:** DatabaseManager.java manages transactional SQLite save/load operations using nine relational tables.
- **Interchange:** CSVService.java handles schedule exchange.
- **Calendar export:** CalendarGateway.java isolates the iCalendar writer behind a Gateway interface. Export excludes cancelled appointments and sensitive patient information.

## Scope and Limitations

The application is a single-user academic CLI, not a production medical system. It does not implement authentication, encrypted medical-record storage, concurrent access or automated phone calls. Consultation notes are stored on appointments. Payments, billing, prescription tracking and electronic medical data transfers are outside Iteration III scope.

## Technologies Used

- Java
- Maven
- SQLite and SQLite JDBC
- iCalendar
- UML, PlantUML and OCL
- Git and GitHub

## Repository Organization

- [Iteration I](Iteration_1/) — Requirements analysis
- [Iteration II](iteration%20II/) — Object-oriented design and Java proof of concept
- [Iteration III](Iteration_3/) — Final implementation, updated diagrams, persistence and OCL
