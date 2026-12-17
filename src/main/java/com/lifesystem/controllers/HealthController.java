package com.lifesystem.controllers;

import com.lifesystem.database.HealthDAO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.*;

public class HealthController {

    @FXML private TabPane tabs;
    @FXML private Label lblMembers, lblVisits, lblSpent, lblUpcoming, lblMeds;

    private static final String MEMBERS = "health_members";
    private static final String VISITS = "health_visits";
    private static final String MEDS = "health_medications";
    private static final String APPTS = "health_appointments";
    private static final String GUARDIANS = "guardians";

    private Section members, visits, meds, appts;
    private final List<Section> sections = new ArrayList<>();

    // data used by "ref" fields (collection name -> documents / index by _id)
    private final Map<String, List<Document>> refData = new HashMap<>();
    private final Map<String, Map<ObjectId, Document>> refIndex = new HashMap<>();

    // ---------- field description ----------
    private static class Field {
        final String key, label, type;
        final boolean required;
        List<String> options = new ArrayList<>();
        String ref;

        Field(String key, String label, String type, boolean required) {
            this.key = key; this.label = label; this.type = type; this.required = required;
        }
        Field opts(String... o) { options = Arrays.asList(o); return this; }
        Field ref(String r) { ref = r; return this; }
    }

    @FXML
    public void initialize() {
        members = new Section(MEMBERS, "Family Members", Arrays.asList(
            new Field("fullName", "Full name", "text", true),
            new Field("guardianId", "Linked guardian (optional)", "ref", false).ref(GUARDIANS),
            new Field("dob", "Date of birth", "date", false),
            new Field("sex", "Sex", "combo", false).opts("Male", "Female"),
            new Field("bloodGroup", "Blood group", "combo", false)
                .opts("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown"),
            new Field("allergies", "Allergies", "text", false),
            new Field("conditions", "Chronic conditions", "text", false),
            new Field("emergencyPhone", "Emergency phone", "text", false),
            new Field("insurance", "Insurance / scheme", "text", false)),
            "fullName", "dob", "sex", "bloodGroup", "allergies", "conditions");
        members.sortBy("fullName", false);

        visits = new Section(VISITS, "Visits", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS),
            new Field("date", "Visit date", "date", true),
            new Field("facility", "Hospital / clinic", "text", true),
            new Field("visitType", "Visit type", "combo", false).opts(
                "Checkup", "Illness", "Emergency", "Dental", "Eye",
                "Vaccination", "Maternity", "Other"),
            new Field("doctor", "Doctor", "text", false),
            new Field("diagnosis", "Diagnosis", "text", false),
            new Field("treatment", "Treatment", "text", false),
            new Field("cost", "Cost (UGX)", "number", false)),
            "memberId", "date", "facility", "visitType", "diagnosis", "cost");
        visits.sortBy("date", true);

        meds = new Section(MEDS, "Medications", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS),
            new Field("drug", "Medicine", "text", true),
            new Field("dosage", "Dosage", "text", false),
            new Field("frequency", "Frequency", "combo", false).opts(
                "Once daily", "Twice daily", "Three times daily", "Weekly", "As needed"),
            new Field("startDate", "Start date", "date", false),
            new Field("endDate", "End date", "date", false),
            new Field("purpose", "Purpose", "text", false),
            new Field("status", "Status", "combo", true).opts("Ongoing", "Completed", "Stopped")),
            "memberId", "drug", "dosage", "frequency", "endDate", "status");
        meds.sortBy("startDate", true);

        appts = new Section(APPTS, "Appointments", Arrays.asList(
            new Field("memberId", "Family member", "ref", true).ref(MEMBERS),
            new Field("date", "Date", "date", true),
            new Field("time", "Time (e.g. 10:00)", "text", false),
            new Field("facility", "Hospital / clinic", "text", true),
            new Field("reason", "Reason", "text", false),
            new Field("status", "Status", "combo", true).opts(
                "Scheduled", "Completed", "Cancelled", "Missed")),
            "memberId", "date", "time", "facility", "reason", "status");
        appts.sortBy("date", false);

        sections.addAll(Arrays.asList(members, visits, meds, appts));
        for (Section s : sections) tabs.getTabs().add(s.buildTab());

        refreshAll();
    }

    // ---------- loading ----------
    private void refreshAll() {
        for (String name : new String[]{MEMBERS, GUARDIANS}) {
            List<Document> list = new HealthDAO(name).getAll();
            list.sort(Comparator.comparing(d -> str(d.get("fullName"))));
            refData.put(name, list);
            Map<ObjectId, Document> idx = new HashMap<>();
            for (Document d : list) idx.put(d.getObjectId("_id"), d);
            refIndex.put(name, idx);
        }
        for (Section s : sections) s.reload();
        updateSummary();
    }

    private void updateSummary() {
        double spent = 0;
        for (Document d : visits.docs) spent += num(d.get("cost"));
        String today = LocalDate.now().toString();
        int upcoming = 0, ongoing = 0;
        for (Document d : appts.docs) {
            if ("Scheduled".equals(d.getString("status"))
                    && str(d.get("date")).compareTo(today) >= 0) upcoming++;
        }
        for (Document d : meds.docs) {
            if ("Ongoing".equals(d.getString("status"))) ongoing++;
        }
        lblMembers.setText("Family members: " + members.docs.size());
        lblVisits.setText("Visits: " + visits.docs.size());
        lblSpent.setText(String.format("Health spending: UGX %,.0f", spent));
        lblUpcoming.setText("Upcoming appointments: " + upcoming);
        lblMeds.setText("Ongoing medications: " + ongoing);
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }
    private static double num(Object o) { return o instanceof Number ? ((Number) o).doubleValue() : 0; }

    private String display(Document d, Field f) {
        Object v = d.get(f.key);
        if (v == null) return "";
        if (f.type.equals("ref")) {
            Map<ObjectId, Document> idx = refIndex.get(f.ref);
            Document r = idx == null ? null : idx.get(v);
            return r == null ? "-" : r.getString("fullName");
        }
        if (f.type.equals("number")) return String.format("%,.0f", num(v));
        return v.toString();
    }

    // ---------- one tab = table + form ----------
    private class Section {
        final String collection, title;
        final List<Field> fields;
        final String[] columns;
        final HealthDAO dao;
        final TableView<Document> table = new TableView<>();
        final Map<String, Control> inputs = new LinkedHashMap<>();
        final Label error = new Label();
        List<Document> docs = new ArrayList<>();
        String sortKey; boolean desc;

        Section(String collection, String title, List<Field> fields, String... columns) {
            this.collection = collection; this.title = title;
            this.fields = fields; this.columns = columns;
            this.dao = new HealthDAO(collection);
        }

        void sortBy(String key, boolean descending) { sortKey = key; desc = descending; }

        Field field(String key) {
            for (Field f : fields) if (f.key.equals(key)) return f;
            throw new IllegalArgumentException(key);
        }

        Tab buildTab() {
            for (String key : columns) {
                Field f = field(key);
                TableColumn<Document, String> col = new TableColumn<>(f.label);
                col.setCellValueFactory(c -> new SimpleStringProperty(display(c.getValue(), f)));
                col.setPrefWidth(115);
                table.getColumns().add(col);
            }
            table.getSelectionModel().selectedItemProperty().addListener((o, a, d) -> {
                if (d != null) fill(d);
            });

            VBox form = new VBox(6);
            form.setPadding(new Insets(15));
            form.setStyle("-fx-background-color: white;");
            Label head = new Label(title + " - details");
            head.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");
            form.getChildren().add(head);
            for (Field f : fields) {
                Control c = makeControl(f);
                inputs.put(f.key, c);
                Label l = new Label(f.label + (f.required ? " *" : ""));
                l.setStyle("-fx-font-size: 11; -fx-text-fill: #555;");
                form.getChildren().addAll(l, c);
            }
            error.setStyle("-fx-text-fill: #E74C3C; -fx-font-size: 12;");
            error.setWrapText(true);

            Button save = new Button("Save New");
            save.setStyle("-fx-background-color: #27AE60; -fx-text-fill: white;");
            save.setOnAction(e -> save());
            Button update = new Button("Update");
            update.setStyle("-fx-background-color: #2980B9; -fx-text-fill: white;");
            update.setOnAction(e -> update());
            Button delete = new Button("Delete");
            delete.setStyle("-fx-background-color: #C0392B; -fx-text-fill: white;");
            delete.setOnAction(e -> delete());
            Button clear = new Button("Clear");
            clear.setOnAction(e -> clear());
            form.getChildren().addAll(error, new HBox(8, save, update), new HBox(8, delete, clear));

            ScrollPane sp = new ScrollPane(form);
            sp.setFitToWidth(true);
            sp.setPrefWidth(320);

            BorderPane bp = new BorderPane();
            BorderPane.setMargin(table, new Insets(10, 5, 10, 15));
            bp.setCenter(table);
            bp.setRight(sp);
            return new Tab(title, bp);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        Control makeControl(Field f) {
            Control c;
            switch (f.type) {
                case "date":
                    c = new DatePicker();
                    break;
                case "combo":
                    ComboBox<String> cb = new ComboBox<>();
                    cb.getItems().addAll(f.options);
                    c = cb;
                    break;
                case "ref":
                    ComboBox<Document> rc = new ComboBox<>();
                    rc.setConverter(new StringConverter<Document>() {
                        public String toString(Document d) { return d == null ? "" : d.getString("fullName"); }
                        public Document fromString(String s) { return null; }
                    });
                    c = rc;
                    break;
                default:
                    c = new TextField();
            }
            c.setMaxWidth(Double.MAX_VALUE);
            return c;
        }

        @SuppressWarnings("unchecked")
        void reload() {
            docs = dao.getAll();
            if (sortKey != null) {
                Comparator<Document> cmp = Comparator.comparing(d -> str(d.get(sortKey)));
                docs.sort(desc ? cmp.reversed() : cmp);
            }
            table.setItems(FXCollections.observableArrayList(docs));
            table.refresh();
            for (Field f : fields) {
                if (f.type.equals("ref")) {
                    ComboBox<Document> cb = (ComboBox<Document>) inputs.get(f.key);
                    cb.getItems().setAll(refData.getOrDefault(f.ref, new ArrayList<>()));
                }
            }
        }

        @SuppressWarnings("unchecked")
        void fill(Document d) {
            error.setText("");
            for (Field f : fields) {
                Control c = inputs.get(f.key);
                Object v = d.get(f.key);
                switch (f.type) {
                    case "date":
                        String ds = str(v);
                        ((DatePicker) c).setValue(ds.isEmpty() ? null : LocalDate.parse(ds));
                        break;
                    case "combo":
                        ((ComboBox<String>) c).setValue(v == null || str(v).isEmpty() ? null : v.toString());
                        break;
                    case "ref":
                        ComboBox<Document> rc = (ComboBox<Document>) c;
                        rc.setValue(null);
                        for (Document item : rc.getItems()) {
                            if (item.getObjectId("_id").equals(v)) rc.setValue(item);
                        }
                        break;
                    case "number":
                        double x = num(v);
                        ((TextField) c).setText(x == Math.rint(x) ? String.valueOf((long) x) : String.valueOf(x));
                        break;
                    default:
                        ((TextField) c).setText(str(v));
                }
            }
        }

        @SuppressWarnings("unchecked")
        Document read() {
            error.setText("");
            Document doc = new Document();
            for (Field f : fields) {
                Control c = inputs.get(f.key);
                switch (f.type) {
                    case "date": {
                        LocalDate v = ((DatePicker) c).getValue();
                        if (v == null && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, v == null ? "" : v.toString());
                        break;
                    }
                    case "combo": {
                        String v = ((ComboBox<String>) c).getValue();
                        if (v == null && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, v == null ? "" : v);
                        break;
                    }
                    case "ref": {
                        Document v = ((ComboBox<Document>) c).getValue();
                        if (v == null && f.required) return fail("Please choose: " + f.label + ".");
                        doc.append(f.key, v == null ? null : v.getObjectId("_id"));
                        break;
                    }
                    case "number": {
                        String t = ((TextField) c).getText().trim();
                        double v = 0;
                        if (t.isEmpty() && f.required) return fail(f.label + " is required.");
                        if (!t.isEmpty()) {
                            try { v = Double.parseDouble(t); }
                            catch (NumberFormatException e) { return fail(f.label + " must be a number."); }
                            if (v < 0) return fail(f.label + " cannot be negative.");
                        }
                        doc.append(f.key, v);
                        break;
                    }
                    default: {
                        String t = ((TextField) c).getText().trim();
                        if (t.isEmpty() && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, t);
                    }
                }
            }
            return doc;
        }

        Document fail(String msg) { error.setText(msg); return null; }

        void save() {
            Document d = read();
            if (d == null) return;
            dao.insert(d);
            clear();
            refreshAll();
        }

        void update() {
            Document sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { error.setText("Select a row in the table first."); return; }
            Document d = read();
            if (d == null) return;
            dao.update(sel.getObjectId("_id"), d);
            clear();
            refreshAll();
        }

        void delete() {
            Document sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { error.setText("Select a row in the table first."); return; }
            ObjectId id = sel.getObjectId("_id");
            if (collection.equals(MEMBERS)) {
                long n = new HealthDAO(VISITS).countWhere("memberId", id)
                       + new HealthDAO(MEDS).countWhere("memberId", id)
                       + new HealthDAO(APPTS).countWhere("memberId", id);
                if (n > 0) {
                    error.setText("Cannot delete: this member still has " + n
                        + " visit/medication/appointment record(s). Delete those first.");
                    return;
                }
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this record?");
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(r -> {
                if (r == ButtonType.OK) { dao.delete(id); clear(); refreshAll(); }
            });
        }

        @SuppressWarnings("unchecked")
        void clear() {
            for (Control c : inputs.values()) {
                if (c instanceof TextField) ((TextField) c).clear();
                else if (c instanceof DatePicker) ((DatePicker) c).setValue(null);
                else if (c instanceof ComboBox) ((ComboBox<Object>) c).setValue(null);
            }
            error.setText("");
            table.getSelectionModel().clearSelection();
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