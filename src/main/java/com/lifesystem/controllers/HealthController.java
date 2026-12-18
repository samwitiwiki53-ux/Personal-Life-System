package com.lifesystem.controllers;

import com.lifesystem.controllers.CrudKit.Field;
import com.lifesystem.controllers.CrudKit.Section;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import org.bson.Document;

import java.time.LocalDate;
import java.util.Arrays;

public class HealthController {

    @FXML private TabPane tabs;
    @FXML private Label lblMembers, lblVisits, lblSpent, lblUpcoming, lblMeds, lblVaccDue, lblCabinet;

    private static final String MEMBERS = "health_members";
    private static final String VISITS = "health_visits";
    private static final String MEDS = "health_medications";
    private static final String APPTS = "health_appointments";
    private static final String VACC = "health_vaccinations";
    private static final String CABINET = "health_cabinet";
    private static final String GUARDIANS = "guardians";

    private static final String[] VACCINES = {
        "BCG", "Polio (OPV)", "Polio (IPV)", "Pentavalent (DPT-HepB-Hib)", "Pneumococcal (PCV)", "Rotavirus",
        "Measles / Rubella", "Yellow fever", "HPV", "Tetanus (TT)", "Typhoid", "Hepatitis B", "Meningitis",
        "Cholera", "Rabies", "COVID-19", "Flu (influenza)", "Other"
    };
    private static final String[] MEDICINES = {
        "Panadol / Paracetamol", "Ibuprofen", "Aspirin", "Coartem (malaria)", "Quinine", "Amoxicillin",
        "Septrin (Cotrimoxazole)", "Metronidazole (Flagyl)", "Ciprofloxacin", "ORS (oral rehydration)", "Zinc tablets",
        "Cough syrup", "Piriton (antihistamine)", "Vitamin C", "Multivitamins", "Iron / Folic acid",
        "Dettol / Antiseptic", "Plasters", "Bandage", "Cotton wool", "Gloves", "Thermometer", "Mosquito net",
        "Hand sanitizer", "Insulin", "BP tablets", "Other"
    };
    private static final String[] MED_UNITS = {
        "Tablets", "Capsules", "Strips", "Bottles", "Sachets", "Tubes", "Packets", "Pieces", "ml", "Boxes"
    };

    private CrudKit kit;
    private Section members, visits, meds, appts, vacc, cabinet;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        members = kit.add(MEMBERS, "Family Members", Arrays.asList(
            new Field("fullName", "Full name", "text", true),
            new Field("guardianId", "Linked guardian (optional)", "ref", false).ref(GUARDIANS, "fullName"),
            new Field("dob", "Date of birth", "date", false),
            new Field("sex", "Sex", "combo", false).opts("Male", "Female"),
            new Field("bloodGroup", "Blood group", "combo", false)
                .opts("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown"),
            new Field("allergies", "Allergies", "text", false),
            new Field("conditions", "Chronic conditions", "text", false),
            new Field("emergencyPhone", "Emergency phone", "text", false),
            new Field("insurance", "Insurance / scheme", "text", false)),
            "fullName", "dob", "sex", "bloodGroup", "allergies", "conditions")
            .sortBy("fullName", false)
            .protect(VISITS, "memberId")
            .protect(MEDS, "memberId")
            .protect(APPTS, "memberId")
            .protect(VACC, "memberId");

        visits = kit.add(VISITS, "Visits", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS, "fullName"),
            new Field("date", "Visit date", "date", true),
            new Field("facility", "Hospital / clinic", "text", true),
            new Field("visitType", "Visit type", "ecombo", false).opts(
                "Checkup", "Illness", "Malaria", "Emergency", "Dental", "Eye", "Vaccination",
                "Antenatal / Maternity", "Surgery", "Lab test / scan", "Other"),
            new Field("doctor", "Doctor", "text", false),
            new Field("diagnosis", "Diagnosis", "text", false),
            new Field("treatment", "Treatment", "text", false),
            new Field("cost", "Cost (UGX)", "number", false),
            new Field("paidBy", "Paid by", "combo", false).opts("Cash", "Mobile Money", "Insurance", "Free / government"),
            new Field("followUp", "Follow-up date", "date", false)),
            "memberId", "date", "facility", "visitType", "diagnosis", "cost", "paidBy")
            .sortBy("date", true);

        meds = kit.add(MEDS, "Medications", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS, "fullName"),
            new Field("drug", "Medicine (pick or type)", "ecombo", true).opts(MEDICINES),
            new Field("dosage", "Dosage (e.g. 2 tablets)", "text", false),
            new Field("frequency", "Frequency", "combo", false).opts(
                "Once daily", "Twice daily", "Three times daily", "Every 8 hours", "Weekly", "As needed"),
            new Field("startDate", "Start date", "date", false),
            new Field("endDate", "End date", "date", false),
            new Field("purpose", "Purpose", "text", false),
            new Field("status", "Status", "combo", true).opts("Ongoing", "Completed", "Stopped")),
            "memberId", "drug", "dosage", "frequency", "endDate", "status")
            .sortBy("startDate", true);

        appts = kit.add(APPTS, "Appointments", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS, "fullName"),
            new Field("date", "Date", "date", true),
            new Field("time", "Time (e.g. 10:00)", "text", false),
            new Field("facility", "Hospital / clinic", "text", true),
            new Field("reason", "Reason", "text", false),
            new Field("status", "Status", "combo", true).opts("Scheduled", "Completed", "Cancelled", "Missed")),
            "memberId", "date", "time", "facility", "reason", "status")
            .sortBy("date", false);

        vacc = kit.add(VACC, "Vaccinations", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS, "fullName"),
            new Field("vaccine", "Vaccine (pick or type)", "ecombo", true).opts(VACCINES),
            new Field("dose", "Dose", "combo", false).opts("Dose 1", "Dose 2", "Dose 3", "Booster", "Single dose"),
            new Field("date", "Date given", "date", true),
            new Field("nextDue", "Next dose due", "date", false),
            new Field("facility", "Where given", "text", false),
            new Field("notes", "Notes (batch no, reaction...)", "text", false)),
            "memberId", "vaccine", "dose", "date", "nextDue", "facility")
            .sortBy("date", true);

        cabinet = kit.add(CABINET, "Medicine Cabinet", Arrays.asList(
            new Field("medicine", "Medicine / item (pick or type)", "ecombo", true).opts(MEDICINES),
            new Field("qty", "Quantity in stock", "number", true),
            new Field("unit", "Counted in", "ecombo", true).opts(MED_UNITS),
            new Field("reorderLevel", "Buy more when below", "number", false),
            new Field("expiry", "Expiry date", "date", false),
            new Field("location", "Where kept", "text", false),
            new Field("notes", "Notes", "text", false)),
            "medicine", "qty", "unit", "reorderLevel", "expiry", "location")
            .sortBy("medicine", false);

        tabs.getTabs().addAll(kit.buildTabs());
        kit.refreshAll();
    }

    private void updateSummary() {
        double spent = 0;
        for (Document d : visits.docs) spent += CrudKit.num(d.get("cost"));
        LocalDate today = LocalDate.now();
        String todayStr = today.toString();
        int upcoming = 0, ongoing = 0, vaccDue = 0, cabinetAlerts = 0;
        for (Document d : appts.docs) {
            if ("Scheduled".equals(d.getString("status"))
                    && CrudKit.str(d.get("date")).compareTo(todayStr) >= 0) upcoming++;
        }
        for (Document d : meds.docs) if ("Ongoing".equals(d.getString("status"))) ongoing++;
        for (Document d : vacc.docs) if (within(d.getString("nextDue"), today, 30)) vaccDue++;
        for (Document d : cabinet.docs) {
            boolean low = CrudKit.num(d.get("qty")) <= CrudKit.num(d.get("reorderLevel"));
            if (low || within(d.getString("expiry"), today, 30)) cabinetAlerts++;
        }
        lblMembers.setText("Family members: " + members.docs.size());
        lblVisits.setText("Visits: " + visits.docs.size());
        lblSpent.setText(String.format("Health spending: UGX %,.0f", spent));
        lblUpcoming.setText("Upcoming appointments: " + upcoming);
        lblMeds.setText("Ongoing medications: " + ongoing);
        lblVaccDue.setText("Vaccines due soon: " + vaccDue);
        lblCabinet.setText("Cabinet: low or expiring: " + cabinetAlerts);
    }

    // true when the date is already past or within the next 'days' days
    private static boolean within(String date, LocalDate today, int days) {
        if (date == null || date.isEmpty()) return false;
        try {
            return !LocalDate.parse(date).isAfter(today.plusDays(days));
        } catch (Exception e) {
            return false;
        }
    }

    @FXML
    private void goBackToHub(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/hub.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 680));
            stage.setTitle("Personal Life Management System");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
