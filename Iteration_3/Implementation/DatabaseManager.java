
import java.sql.*;
import java.time.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;

class DatabaseManager implements AutoCloseable {

    final Connection connection;

    DatabaseManager(String file) throws SQLException, IOException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);

        try (var s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys=ON");

            for (String sql : Files.readString(Path.of("schema.sql")).split(";")) {
                if (!sql.isBlank()) {
                    s.execute(sql);
                }
            }
        }
    }

    void insert(String table, Object... values) throws SQLException {
        String q = String.join(",", Collections.nCopies(values.length, "?"));

        try (var p = connection.prepareStatement(
                "INSERT INTO " + table + " VALUES (" + q + ")")) {

            for (int i = 0; i < values.length; i++) {
                p.setObject(i + 1, values[i] == null ? null : values[i].toString());
            }

            p.executeUpdate();
        }
    }

    void save(
            PatientService p,
            AvailabilityService s,
            AppointmentService b,
            WaitlistService w
    ) throws SQLException {

        connection.setAutoCommit(false);

        try {
            try (var stmt = connection.createStatement()) {
                for (String table : List.of(
                        "offers",
                        "waitlist",
                        "appointment_resources",
                        "appointments",
                        "referrals",
                        "resources",
                        "schedules",
                        "professionals",
                        "patients")) {

                    stmt.executeUpdate("DELETE FROM " + table);
                }
            }

            for (var x : p.patients.values()) {
                insert(
                        "patients",
                        x.patientId,
                        x.firstName,
                        x.lastName,
                        x.dateOfBirth,
                        x.phoneNumber
                );
            }

            for (var x : b.professionals.values()) {
                insert(
                        "professionals",
                        x.professionalId,
                        x.name,
                        x.professionalInformation,
                        x.specialty
                );
            }

            for (var x : s.schedules) {
                insert(
                        "schedules",
                        x.scheduleId,
                        x.professionalId,
                        x.startDatetime,
                        x.endDatetime,
                        x.booked ? 1 : 0,
                        x.pendingOfferId
                );
            }

            for (var x : b.resources.values()) {
                insert("resources", x.id, x.name, x.type);
            }

            for (var x : b.referrals.values()) {
                insert(
                        "referrals",
                        x.id,
                        x.patientId,
                        x.referringProfessionalId,
                        x.requestedProfessionalId,
                        x.requestedSpecialty,
                        x.type
                );
            }

            for (var x : b.appointments) {
                insert(
                        "appointments",
                        x.appointmentId,
                        x.patientId,
                        x.professionalId,
                        x.scheduleId,
                        x.startDatetime,
                        x.endDatetime,
                        x.status,
                        x.referralId,
                        x.additionalNotes
                );

                for (String id : x.resourceIds) {
                    insert("appointment_resources", x.appointmentId, id);
                }
            }

            for (var x : w.entries) {
                insert(
                        "waitlist",
                        x.entryId,
                        x.patientId,
                        x.preferredProfessionalId,
                        x.preferredSpecialty,
                        x.requestedStartDate,
                        x.requestedEndDate,
                        x.priority,
                        x.status
                );
            }

            for (var x : w.offers) {
                insert(
                        "offers",
                        x.offerId,
                        x.entryId,
                        x.scheduleId,
                        x.offeredDatetime,
                        x.outcome
                );
            }

            connection.commit();

        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;

        } finally {
            connection.setAutoCommit(true);
        }
    }

    interface Reader {
        void read(ResultSet r) throws SQLException;
    }

    void rows(String table, Reader f) throws SQLException {
        try (
                var s = connection.createStatement();
                var r = s.executeQuery("SELECT * FROM " + table + " ORDER BY rowid")
        ) {
            while (r.next()) {
                f.read(r);
            }
        }
    }

    static LocalDate date(String s) {
        return s == null ? null : LocalDate.parse(s);
    }

    static LocalDateTime dt(String s) {
        return LocalDateTime.parse(s);
    }

    void load(
            PatientService p,
            AvailabilityService s,
            AppointmentService b,
            WaitlistService w
    ) throws SQLException {

        rows("patients", r -> {
            p.registerPatient(new Patient(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    date(r.getString(4)),
                    r.getString(5)
            ));
        });

        rows("professionals", r -> {
            b.registerProfessional(new HealthcareProfessional(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    r.getString(4)
            ));
        });

        rows("schedules", r -> {
            var x = new ProfessionalSchedule(
                    r.getString(1),
                    r.getString(2),
                    dt(r.getString(3)),
                    dt(r.getString(4))
            );

            x.booked = r.getInt(5) != 0;
            x.pendingOfferId = r.getString(6);

            s.addSchedule(x);
        });

        rows("resources", r -> {
            b.registerResource(new Resource(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3)
            ));
        });

        rows("referrals", r -> {
            var x = new Referral(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    r.getString(4),
                    r.getString(5),
                    r.getString(6)
            );

            b.referrals.put(x.id, x);
        });

        rows("appointments", r -> {
            var x = new Appointment(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    dt(r.getString(5)),
                    dt(r.getString(6))
            );

            x.scheduleId = r.getString(4);
            x.status = r.getString(7);
            x.referralId = r.getString(8);
            x.additionalNotes = r.getString(9);

            b.appointments.add(x);
        });

        rows("appointment_resources", r -> {
            b.findAppointment(r.getString(1))
                    .resourceIds.add(r.getString(2));
        });

        rows("waitlist", r -> {
            var x = new WaitlistEntry(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    r.getString(4),
                    date(r.getString(5)),
                    date(r.getString(6)),
                    r.getInt(7)
            );

            x.status = r.getString(8);
            w.entries.add(x);

            w.nextId = Math.max(
                    w.nextId,
                    Integer.parseInt(x.entryId.substring(1)) + 1
            );
        });

        rows("offers", r -> {
            var x = new AppointmentOffer(
                    r.getString(1),
                    r.getString(2),
                    r.getString(3),
                    dt(r.getString(4))
            );

            x.outcome = r.getString(5);
            w.offers.add(x);

            w.nextOfferId = Math.max(
                    w.nextOfferId,
                    Integer.parseInt(x.offerId.substring(1)) + 1
            );
        });
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
