import java.time.*;
import java.nio.file.*;
import java.util.*;

public class SmokeTest {
    static void check(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
    static void rejects(Runnable f) { try { f.run(); } catch(IllegalArgumentException expected) { return; } throw new AssertionError("Expected validation error"); }
    public static void main(String[] args) throws Exception {
        var p=new PatientService(); var s=new AvailabilityService(); var b=new AppointmentService(s); var w=new WaitlistService(); b.patients=p;
        p.registerPatient(new Patient("P1","Secret","Patient",LocalDate.of(2000,1,1),"555"));
        b.registerProfessional(new HealthcareProfessional("D1","Doctor 1","","Cardiology"));
        b.registerProfessional(new HealthcareProfessional("D2","Doctor 2","","Cardiology"));
        b.registerResource(new Resource("ROOM","Room one","Room"));
        var t=LocalDateTime.of(2027,1,4,9,0); var end=t.plusMinutes(30);
        s.addSchedule(new ProfessionalSchedule("S001","D1",t,end));
        s.addSchedule(new ProfessionalSchedule("S002","D2",t,end));
        s.addSchedule(new ProfessionalSchedule("S003","D1",end,end.plusMinutes(30)));
        rejects(()->new Appointment("bad","P1","D1",end,t));
        rejects(()->s.addSchedule(new ProfessionalSchedule("S004","D1",t.plusMinutes(5),end)));
        rejects(()->b.issueReferral("P1","",null,"Cardiology","Internal"));
        rejects(()->b.issueReferral("P1","D1",null,null,"Internal"));
        var r=b.issueReferral("P1","D1",null,"Cardiology","Internal");
        var first=b.bookAppointment("P1","S001",null,r.id,List.of("ROOM"));
        check(first!=null && first.startDatetime.equals(t) && first.endDatetime.equals(end),"within availability");
        check(b.bookAppointment("P1","S001")==null,"duplicate booking");
        rejects(()->b.bookAppointment("P1","S002",null,null,List.of("ROOM")));
        // Simulate an overlapping slot entering through an external source: booking still rejects it.
        s.schedules.add(new ProfessionalSchedule("S004","D1",t.plusMinutes(5),end));
        check(b.bookAppointment("P1","S004")==null,"professional overlap"); s.schedules.remove(3);
        var adjacent=b.bookAppointment("P1","S003",null,null,List.of("ROOM"));
        check(adjacent!=null,"adjacent resource and professional booking");
        b.conductConsultation(first.appointmentId,"Secret medical note",true);
        var temp=Files.createTempFile("calendar-test-",".ics");
        try {
            var cal=new CalendarExportService(b,new ICalGateway());
            check(cal.export(CalendarExportService.Filter.REFERRAL_TYPE,"Internal",t.toLocalDate(),temp)==1,"referral filter");
            check(cal.export(CalendarExportService.Filter.PROFESSIONAL,"D1",t.toLocalDate(),temp)==2,"professional filter");
            String ics=Files.readString(temp); check(ics.contains("BEGIN:VEVENT")&&ics.contains("DTSTART:20270104T140000Z")&&!ics.contains("Secret")&&!ics.contains("P1"),"calendar privacy and timezone");
            check(b.cancelAppointment(adjacent.appointmentId)!=null,"cancel");
            check(cal.export(CalendarExportService.Filter.PATIENT,"P1",t.toLocalDate(),temp)==1,"cancelled excluded");
            check(cal.export(CalendarExportService.Filter.PATIENT,"P1",t.toLocalDate().plusDays(1),temp)==0,"start filter");
        } finally { Files.deleteIfExists(temp); }
        var entry=w.addToWaitlist("P1","D1","Cardiology",null,null,1);
        var offer=w.createPhoneOffer(entry.entryId,s.findSchedule("S003"),"Cardiology");
        check(offer!=null && b.bookAppointment("P1","S003")==null,"pending reservation");
        check(w.recordOfferOutcome(offer.offerId,true,b,false) instanceof Appointment,"accept offer");
        check(s.makeRecurringAvailability("D1",t.toLocalDate().plusDays(7),t.toLocalDate().plusDays(7),List.of(0),LocalTime.of(9,0),LocalTime.of(10,0),30).size()==2,"weekly schedule");
        check(s.makeMonthlyAvailability("D2",LocalDate.of(2027,2,1),LocalDate.of(2027,2,28),1,LocalTime.of(9,0),LocalTime.of(10,0),30).size()==2,"monthly schedule");
        var csv=new CSVService(s); var file=Files.createTempFile("csv-test-",".csv");
        try { check(csv.exportAvailability(file.toString())==s.schedules.size(),"CSV export"); check(new CSVService(new AvailabilityService()).importAvailability(file.toString())==s.schedules.size(),"CSV import"); } finally { Files.deleteIfExists(file); }
        System.out.println("Domain, waiting list, CSV and calendar tests passed.");
        if(args.length>0 && args[0].equals("--database")) {
            var dbFile=Files.createTempFile("sqlite-test-",".db");
            try {
                try(var db=new DatabaseManager(dbFile.toString())) { db.save(p,s,b,w); }
                var p2=new PatientService(); var s2=new AvailabilityService(); var b2=new AppointmentService(s2); var w2=new WaitlistService(); b2.patients=p2;
                try(var db=new DatabaseManager(dbFile.toString())) { db.load(p2,s2,b2,w2); }
                check(p2.patients.size()==p.patients.size() && b2.appointments.size()==b.appointments.size() && w2.offers.size()==w.offers.size() && b2.findAppointment(first.appointmentId).resourceIds.contains("ROOM") && b2.findAppointment(first.appointmentId).additionalNotes.equals("Secret medical note") && b2.referrals.containsKey(r.id),"database round trip");
                System.out.println("SQLite restart test passed.");
            } finally { Files.deleteIfExists(dbFile); }
        }
    }
}
