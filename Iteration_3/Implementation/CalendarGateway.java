import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

interface CalendarGateway {
    void export(Path file, List<CalendarEvent> events) throws IOException;
}
class CalendarEvent {
    final String uid, summary;
    final LocalDateTime start, end;
    CalendarEvent(String uid, String summary, LocalDateTime start, LocalDateTime end) {
        this.uid=uid; this.summary=summary; this.start=start; this.end=end;
    }
}
// Gateway isolates the domain from the basic iCalendar writer.
class ICalGateway implements CalendarGateway {
    public void export(Path file, List<CalendarEvent> events) throws IOException {
        ICalendarWriter.write(file, events);
    }
}
class ICalendarWriter {
    static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    static final ZoneId CLINIC_ZONE = ZoneId.of("America/Toronto");
    static String escape(String s) { return s.replace("\\", "\\\\").replace("\r\n", "\\n").replace("\r", "\\n").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,"); }
    static void line(Writer out, String s) throws IOException {
        int bytes=0;
        for (int i=0;i<s.length();) {
            int cp=s.codePointAt(i); String part=new String(Character.toChars(cp));
            int size=part.getBytes(StandardCharsets.UTF_8).length;
            if (bytes+size>75) { out.write("\r\n "); bytes=1; }
            out.write(part); bytes+=size; i+=Character.charCount(cp);
        }
        out.write("\r\n");
    }
    static void write(Path file, List<CalendarEvent> events) throws IOException {
        if (!file.toString().toLowerCase(Locale.ROOT).endsWith(".ics")) throw new IllegalArgumentException("Use an .ics filename.");
        try (var out=Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            line(out,"BEGIN:VCALENDAR"); line(out,"VERSION:2.0"); line(out,"PRODID:-//SOEN342//Appointment Tracking//EN"); line(out,"CALSCALE:GREGORIAN");
            for (var e:events) {
                line(out,"BEGIN:VEVENT"); line(out,"UID:"+escape(e.uid)); line(out,"DTSTAMP:"+UTC.format(Instant.now()));
                line(out,"DTSTART:"+UTC.format(e.start.atZone(CLINIC_ZONE).toInstant())); line(out,"DTEND:"+UTC.format(e.end.atZone(CLINIC_ZONE).toInstant()));
                line(out,"SUMMARY:"+escape(e.summary)); line(out,"END:VEVENT");
            }
            line(out,"END:VCALENDAR");
        }
    }
}
class CalendarExportService {
    enum Filter { PROFESSIONAL, PATIENT, REFERRAL_TYPE }
    final AppointmentService appointments;
    final CalendarGateway gateway;
    CalendarExportService(AppointmentService appointments, CalendarGateway gateway) { this.appointments=appointments; this.gateway=gateway; }
    int export(Filter filter, String value, LocalDate start, Path path) throws IOException {
        Models.require(value); if (start==null) start=LocalDate.now(ICalendarWriter.CLINIC_ZONE);
        var events=new ArrayList<CalendarEvent>();
        for (var a:appointments.appointments) {
            if (a.status.equals("Cancelled") || a.startDatetime.toLocalDate().isBefore(start)) continue;
            var r=appointments.referrals.get(a.referralId);
            boolean matches;
            switch(filter) {
                case PROFESSIONAL: matches=a.professionalId.equalsIgnoreCase(value); break;
                case PATIENT: matches=a.patientId.equalsIgnoreCase(value); break;
                default: matches=r!=null && r.type.equalsIgnoreCase(value); break;
            }
            if (!matches) continue;
            // Deliberately whitelist only a generic title and appointment times; no clinical identifiers or notes.
            String uid=UUID.nameUUIDFromBytes(("soen342:"+a.appointmentId+":"+a.startDatetime+":"+a.professionalId).getBytes(StandardCharsets.UTF_8)).toString()+"@soen342.local";
            events.add(new CalendarEvent(uid,"Healthcare appointment",a.startDatetime,a.endDatetime));
        }
        events.sort(Comparator.comparing(e->e.start)); gateway.export(path,events); return events.size();
    }
}
