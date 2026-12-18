package com.lifesystem.controllers;

import com.lifesystem.database.GuardianDAO;
import com.lifesystem.database.StudentDAO;
import com.lifesystem.models.Guardian;
import com.lifesystem.models.Student;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import javafx.geometry.Insets;
import javafx.scene.layout.*;
import com.lifesystem.database.HealthDAO;
import org.bson.Document;
import java.time.LocalDate;
import java.util.*;

public class StudentController {

    @FXML private TabPane tabs;
    private static final String PAYMENTS = "student_payments";
    private final HealthDAO pdao = new HealthDAO(PAYMENTS);
    private final TableView<Document> tblPayments = new TableView<>();
    private final ComboBox<Student> cboPayStudent = new ComboBox<>();
    private final ComboBox<String> cboPayTerm = new ComboBox<>();
    private final DatePicker dpPayDate = new DatePicker();
    private final TextField txtPayAmount = new TextField();
    private final ComboBox<String> cboPayMethod = new ComboBox<>();
    private final TextField txtPayReceipt = new TextField();
    private final TextField txtPayNote = new TextField();
    private final Label lblPayBalance = new Label("Pick a student to see the balance.");
    private final Label lblPayError = new Label();

    // header summary
    @FXML private Label lblCount, lblExpected, lblCollected, lblOutstanding;

    // guardians tab
    @FXML private TableView<Guardian> tblGuardians;
    @FXML private TableColumn<Guardian, String> colGName, colGType, colGPhone,
                                                colGEmail, colGJob, colGChildren;
    @FXML private TableView<Student> tblChildren;
    @FXML private TableColumn<Student, String> colCName, colCSchool, colCLevel,
                                               colCClass, colCBalance;
    @FXML private Label lblFamilySummary, lblGError;
    @FXML private TextField txtGName, txtGPhone, txtGEmail, txtGJob, txtGAddress;
    @FXML private ComboBox<String> cboGType;

    // students tab
    @FXML private TextField txtSearch, txtName, txtSchool, txtRegNo, txtFeesTotal, txtFeesPaid;
    @FXML private ComboBox<Guardian> cboGuardian;
    @FXML private ComboBox<String> cboRelation, cboLevel, cboClass, cboStatus;
    @FXML private TableView<Student> tblStudents;
    @FXML private TableColumn<Student, String> colName, colGuardian, colSchool,
                                               colLevel, colClass, colBalance, colStatus;
    @FXML private Label lblError;

    private final GuardianDAO gdao = new GuardianDAO();
    private final StudentDAO sdao = new StudentDAO();

    private List<Guardian> guardians = new ArrayList<>();
    private List<Student> allStudents = new ArrayList<>();
    private final Map<org.bson.types.ObjectId, Guardian> guardianMap = new HashMap<>();

    @FXML
    public void initialize() {
        cboGType.getItems().addAll("Father", "Mother", "Guardian", "Grandparent",
                                   "Uncle", "Aunt", "Sibling", "Other");
        cboRelation.getItems().addAll("Son", "Daughter", "Ward", "Nephew",
                                      "Niece", "Grandchild", "Sibling", "Other");
        cboLevel.getItems().addAll("Nursery", "Primary", "Secondary", "University");
        cboStatus.getItems().addAll("Active", "Completed", "Dropped out");
        cboStatus.setValue("Active");

        cboGuardian.setConverter(new StringConverter<Guardian>() {
            public String toString(Guardian g) {
                return g == null ? "" : g.getFullName() + " (" + g.getType() + ")";
            }
            public Guardian fromString(String s) { return null; }
        });

        // class/year options follow the level
        cboLevel.valueProperty().addListener((obs, o, level) -> {
            cboClass.getItems().setAll(classesFor(level));
            cboClass.setValue(null);
        });

        setupGuardianColumns();
        setupStudentColumns();

        tblGuardians.getSelectionModel().selectedItemProperty().addListener((obs, o, g) -> {
            if (g != null) { fillGuardianForm(g); showChildren(g); }
        });
        tblStudents.getSelectionModel().selectedItemProperty().addListener((obs, o, s) -> {
            if (s != null) fillStudentForm(s);
        });

        buildPaymentsTab();
        refreshAll();
    }

    private List<String> classesFor(String level) {
        if (level == null) return new ArrayList<>();
        switch (level) {
            case "Nursery":   return Arrays.asList("Baby class", "Middle class", "Top class");
            case "Primary":   return Arrays.asList("P1", "P2", "P3", "P4", "P5", "P6", "P7");
            case "Secondary": return Arrays.asList("S1", "S2", "S3", "S4", "S5", "S6");
            default:          return Arrays.asList("Year 1", "Year 2", "Year 3", "Year 4", "Year 5");
        }
    }

    // ---------- columns ----------
    private void setupGuardianColumns() {
        colGName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colGType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colGPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colGEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colGJob.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOccupation()));
        colGChildren.setCellValueFactory(c -> new SimpleStringProperty(
            String.valueOf(childrenOf(c.getValue()).size())));

        colCName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colCSchool.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSchool()));
        colCLevel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLevel()));
        colCClass.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClassYear()));
        colCBalance.setCellValueFactory(c -> new SimpleStringProperty(
            String.format("%,.0f", c.getValue().getBalance())));
    }

    private void setupStudentColumns() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colGuardian.setCellValueFactory(c -> {
            Guardian g = guardianMap.get(c.getValue().getGuardianId());
            return new SimpleStringProperty(g == null ? "-" : g.getFullName());
        });
        colSchool.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSchool()));
        colLevel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLevel()));
        colClass.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClassYear()));
        colBalance.setCellValueFactory(c -> new SimpleStringProperty(
            String.format("%,.0f", c.getValue().getBalance())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
    }

    // ---------- loading ----------
    private List<Student> childrenOf(Guardian g) {
        List<Student> list = new ArrayList<>();
        for (Student s : allStudents) {
            if (g.getId() != null && g.getId().equals(s.getGuardianId())) list.add(s);
        }
        return list;
    }

    private void refreshAll() {
        guardians = gdao.getAll();
        allStudents = sdao.getAll();
        guardianMap.clear();
        for (Guardian g : guardians) guardianMap.put(g.getId(), g);

        tblGuardians.setItems(FXCollections.observableArrayList(guardians));
        tblGuardians.refresh();
        cboGuardian.getItems().setAll(guardians);
        tblChildren.getItems().clear();
        lblFamilySummary.setText("Select a guardian to see their children.");

        showStudents(allStudents);
        reloadPayments();

        double expected = 0, collected = 0;
        for (Student s : allStudents) {
            expected += s.getFeesTotal();
            collected += s.getFeesPaid();
        }
        lblCount.setText("Guardians: " + guardians.size() + "   Students: " + allStudents.size());
        lblExpected.setText(String.format("Fees expected: UGX %,.0f", expected));
        lblCollected.setText(String.format("Collected: UGX %,.0f", collected));
        lblOutstanding.setText(String.format("Outstanding: UGX %,.0f", expected - collected));
    }

    private void showStudents(List<Student> list) {
        tblStudents.setItems(FXCollections.observableArrayList(list));
        tblStudents.refresh();
    }

    private void showChildren(Guardian g) {
        List<Student> kids = childrenOf(g);
        tblChildren.setItems(FXCollections.observableArrayList(kids));
        double total = 0, paid = 0;
        for (Student s : kids) { total += s.getFeesTotal(); paid += s.getFeesPaid(); }
        lblFamilySummary.setText(String.format(
            "%s: %d child(ren) | Fees UGX %,.0f | Paid UGX %,.0f | Balance UGX %,.0f",
            g.getFullName(), kids.size(), total, paid, total - paid));
    }

    @FXML public void loadAll() { txtSearch.clear(); showStudents(allStudents); }

    @FXML
    private void handleSearch() {
        String t = txtSearch.getText().trim();
        showStudents(t.isEmpty() ? allStudents : sdao.search(t));
    }

    // ---------- guardian actions ----------
    private Guardian readGuardianForm() {
        lblGError.setText("");
        if (txtGName.getText().trim().isEmpty() || txtGPhone.getText().trim().isEmpty()
                || cboGType.getValue() == null) {
            lblGError.setText("Name, type and phone are required.");
            return null;
        }
        Guardian g = new Guardian();
        g.setFullName(txtGName.getText().trim());
        g.setType(cboGType.getValue());
        g.setPhone(txtGPhone.getText().trim());
        g.setEmail(txtGEmail.getText().trim());
        g.setOccupation(txtGJob.getText().trim());
        g.setAddress(txtGAddress.getText().trim());
        return g;
    }

    private void fillGuardianForm(Guardian g) {
        txtGName.setText(g.getFullName());
        cboGType.setValue(g.getType());
        txtGPhone.setText(g.getPhone());
        txtGEmail.setText(g.getEmail());
        txtGJob.setText(g.getOccupation());
        txtGAddress.setText(g.getAddress());
        lblGError.setText("");
    }

    @FXML
    private void handleGSave() {
        Guardian g = readGuardianForm();
        if (g == null) return;
        gdao.save(g);
        clearGuardianForm();
        refreshAll();
    }

    @FXML
    private void handleGUpdate() {
        Guardian sel = tblGuardians.getSelectionModel().getSelectedItem();
        if (sel == null) { lblGError.setText("Select a guardian in the table first."); return; }
        Guardian g = readGuardianForm();
        if (g == null) return;
        gdao.update(sel.getId(), g);
        clearGuardianForm();
        refreshAll();
    }

    @FXML
    private void handleGDelete() {
        Guardian sel = tblGuardians.getSelectionModel().getSelectedItem();
        if (sel == null) { lblGError.setText("Select a guardian in the table first."); return; }
        long kids = sdao.countByGuardian(sel.getId());
        if (kids > 0) {
            lblGError.setText("Cannot delete: " + kids
                + " student(s) are linked to this guardian. Delete or reassign them first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + sel.getFullName() + "?");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) { gdao.delete(sel.getId()); clearGuardianForm(); refreshAll(); }
        });
    }

    @FXML
    private void clearGuardianForm() {
        txtGName.clear(); txtGPhone.clear(); txtGEmail.clear();
        txtGJob.clear(); txtGAddress.clear();
        cboGType.setValue(null);
        lblGError.setText("");
        tblGuardians.getSelectionModel().clearSelection();
    }

    // ---------- student actions ----------
    private Student readStudentForm() {
        lblError.setText("");
        if (txtName.getText().trim().isEmpty() || cboGuardian.getValue() == null
                || txtSchool.getText().trim().isEmpty()
                || cboLevel.getValue() == null || cboClass.getValue() == null) {
            lblError.setText("Name, guardian, school, level and class are required.");
            return null;
        }
        double total, paid;
        try {
            total = txtFeesTotal.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtFeesTotal.getText().trim());
            paid = txtFeesPaid.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtFeesPaid.getText().trim());
        } catch (NumberFormatException e) {
            lblError.setText("Fees must be numbers only.");
            return null;
        }
        if (total < 0 || paid < 0 || paid > total) {
            lblError.setText("Fees paid cannot be more than total fees.");
            return null;
        }
        Student s = new Student();
        s.setFullName(txtName.getText().trim());
        s.setGuardianId(cboGuardian.getValue().getId());
        s.setRelation(cboRelation.getValue() == null ? "" : cboRelation.getValue());
        s.setSchool(txtSchool.getText().trim());
        s.setLevel(cboLevel.getValue());
        s.setClassYear(cboClass.getValue());
        s.setRegNo(txtRegNo.getText().trim());
        s.setFeesTotal(total);
        s.setFeesPaid(paid);
        s.setStatus(cboStatus.getValue());
        return s;
    }

    private void fillStudentForm(Student s) {
        txtName.setText(s.getFullName());
        Guardian g = guardianMap.get(s.getGuardianId());
        cboGuardian.setValue(null);
        for (Guardian item : cboGuardian.getItems()) {
            if (g != null && item.getId().equals(g.getId())) cboGuardian.setValue(item);
        }
        cboRelation.setValue(s.getRelation());
        txtSchool.setText(s.getSchool());
        cboLevel.setValue(s.getLevel());       // this refills the class list
        cboClass.setValue(s.getClassYear());   // so set the class after the level
        txtRegNo.setText(s.getRegNo());
        txtFeesTotal.setText(String.valueOf(s.getFeesTotal()));
        txtFeesPaid.setText(String.valueOf(s.getFeesPaid()));
        cboStatus.setValue(s.getStatus());
        lblError.setText("");
    }

    @FXML
    private void handleSave() {
        Student s = readStudentForm();
        if (s == null) return;
        sdao.save(s);
        clearForm();
        refreshAll();
    }

    @FXML
    private void handleUpdate() {
        Student sel = tblStudents.getSelectionModel().getSelectedItem();
        if (sel == null) { lblError.setText("Select a student in the table first."); return; }
        Student s = readStudentForm();
        if (s == null) return;
        sdao.update(sel.getId(), s);
        clearForm();
        refreshAll();
    }

    @FXML
    private void handleDelete() {
        Student sel = tblStudents.getSelectionModel().getSelectedItem();
        if (sel == null) { lblError.setText("Select a student in the table first."); return; }
        long pays = pdao.countWhere("studentId", sel.getId());
        if (pays > 0) {
            lblError.setText("Cannot delete: " + pays + " fee payment(s) are recorded for this student. Delete those first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + sel.getFullName() + "?");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) { sdao.delete(sel.getId()); clearForm(); refreshAll(); }
        });
    }

    @FXML
    private void clearForm() {
        txtName.clear(); txtSchool.clear(); txtRegNo.clear();
        txtFeesTotal.clear(); txtFeesPaid.clear();
        cboGuardian.setValue(null);
        cboRelation.setValue(null);
        cboLevel.setValue(null);
        cboClass.setValue(null);
        cboStatus.setValue("Active");
        lblError.setText("");
        tblStudents.getSelectionModel().clearSelection();
    }

    // ================= FEE PAYMENTS TAB =================
    private Student studentById(org.bson.types.ObjectId id) {
        for (Student s : allStudents) if (s.getId() != null && s.getId().equals(id)) return s;
        return null;
    }

    private void buildPaymentsTab() {
        String[][] cols = {
            {"student", "Student"}, {"term", "Term / semester"}, {"date", "Date"},
            {"amount", "Amount (UGX)"}, {"method", "Method"}, {"receipt", "Receipt no."}, {"note", "Note"}};
        for (String[] c : cols) {
            TableColumn<Document, String> col = new TableColumn<>(c[1]);
            col.setCellValueFactory(x -> {
                Document d = x.getValue();
                String v;
                if (c[0].equals("student")) {
                    Student st = studentById(d.getObjectId("studentId"));
                    v = st == null ? "-" : st.getFullName();
                } else if (c[0].equals("amount")) {
                    Object a = d.get("amount");
                    v = String.format("%,.0f", a instanceof Number ? ((Number) a).doubleValue() : 0);
                } else {
                    v = d.get(c[0]) == null ? "" : d.get(c[0]).toString();
                }
                return new SimpleStringProperty(v);
            });
            col.setPrefWidth(110);
            tblPayments.getColumns().add(col);
        }
        tblPayments.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblPayments.setPlaceholder(new Label("No fee payments recorded yet."));

        cboPayStudent.setConverter(new StringConverter<Student>() {
            public String toString(Student s) {
                return s == null ? "" : s.getFullName() + " - " + s.getSchool();
            }
            public Student fromString(String s) { return null; }
        });
        cboPayStudent.valueProperty().addListener((o, a, s) -> showPayBalance(s));
        cboPayTerm.getItems().addAll("Term 1", "Term 2", "Term 3", "Semester 1", "Semester 2",
            "Full year", "Registration / admission", "Other");
        cboPayMethod.setEditable(true);
        cboPayMethod.getItems().addAll("Cash", "Mobile Money", "Bank deposit", "Cheque", "Bank slip");
        txtPayAmount.setPromptText("e.g. 300000");
        txtPayReceipt.setPromptText("Receipt / slip number");
        txtPayNote.setPromptText("Optional note");
        for (Control c : new Control[]{cboPayStudent, cboPayTerm, cboPayMethod, dpPayDate})
            ((Region) c).setMaxWidth(Double.MAX_VALUE);

        VBox form = new VBox(6);
        form.setPadding(new Insets(15, 15, 8, 15));
        form.setStyle("-fx-background-color: white;");
        Label head = new Label("Record fee payment");
        head.getStyleClass().add("form-heading");
        form.getChildren().add(head);
        String[] labels = {"Student *", "Term / semester *", "Date *", "Amount paid (UGX) *",
            "Method", "Receipt / slip no.", "Note"};
        Node[] nodes = {cboPayStudent, cboPayTerm, dpPayDate, txtPayAmount, cboPayMethod, txtPayReceipt, txtPayNote};
        for (int i = 0; i < labels.length; i++) {
            Label l = new Label(labels[i]);
            l.getStyleClass().add("form-label");
            form.getChildren().addAll(l, nodes[i]);
            if (i == 0) {
                lblPayBalance.getStyleClass().add("form-label");
                lblPayBalance.setWrapText(true);
                form.getChildren().add(lblPayBalance);
            }
        }
        ScrollPane sp = new ScrollPane(form);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color: white;");
        VBox.setVgrow(sp, Priority.ALWAYS);

        lblPayError.getStyleClass().add("form-error");
        lblPayError.setWrapText(true);
        Button save = new Button("Record Payment");
        save.getStyleClass().add("btn-solid");
        save.setOnAction(e -> handlePaySave());
        Button del = new Button("Delete");
        del.getStyleClass().add("btn-danger");
        del.setOnAction(e -> handlePayDelete());
        Button clr = new Button("Clear");
        clr.setOnAction(e -> clearPayForm());
        FlowPane buttons = new FlowPane(8, 8, save, del, clr);
        VBox footer = new VBox(6, lblPayError, buttons);
        footer.getStyleClass().add("form-footer");
        VBox right = new VBox(sp, footer);
        right.setPrefWidth(330);
        right.setMinWidth(330);

        BorderPane bp = new BorderPane();
        BorderPane.setMargin(tblPayments, new Insets(10, 5, 10, 15));
        bp.setCenter(tblPayments);
        bp.setRight(right);
        tabs.getTabs().add(new Tab("Fee Payments", bp));
    }

    private void showPayBalance(Student s) {
        if (s == null) { lblPayBalance.setText("Pick a student to see the balance."); return; }
        lblPayBalance.setText(String.format("Fees UGX %,.0f | Paid UGX %,.0f | Balance UGX %,.0f",
            s.getFeesTotal(), s.getFeesPaid(), s.getBalance()));
    }

    private void reloadPayments() {
        List<Document> list = pdao.getAll();
        list.sort(Comparator.comparing((Document d) -> d.get("date") == null ? "" : d.get("date").toString()).reversed());
        tblPayments.setItems(FXCollections.observableArrayList(list));
        tblPayments.refresh();
        Student keep = cboPayStudent.getValue();
        cboPayStudent.getItems().setAll(allStudents);
        if (keep != null) {
            Student fresh = studentById(keep.getId());
            cboPayStudent.setValue(fresh);
            showPayBalance(fresh);
        }
    }

    private void handlePaySave() {
        lblPayError.setText("");
        Student s = cboPayStudent.getValue();
        if (s == null) { lblPayError.setText("Please choose a student."); return; }
        if (cboPayTerm.getValue() == null) { lblPayError.setText("Please choose the term / semester."); return; }
        if (dpPayDate.getValue() == null) { lblPayError.setText("Please choose the payment date."); return; }
        double amount;
        try { amount = Double.parseDouble(txtPayAmount.getText().trim()); }
        catch (NumberFormatException e) { lblPayError.setText("Amount must be a number."); return; }
        if (amount <= 0) { lblPayError.setText("Amount must be more than zero."); return; }
        if (amount > s.getBalance() + 0.5) {
            lblPayError.setText(String.format("Amount is more than the balance (UGX %,.0f).", s.getBalance()));
            return;
        }
        Document d = new Document("studentId", s.getId())
            .append("term", cboPayTerm.getValue())
            .append("date", dpPayDate.getValue().toString())
            .append("amount", amount)
            .append("method", cboPayMethod.getEditor().getText().trim())
            .append("receipt", txtPayReceipt.getText().trim())
            .append("note", txtPayNote.getText().trim());
        pdao.insert(d);
        s.setFeesPaid(s.getFeesPaid() + amount);
        sdao.update(s.getId(), s);
        clearPayForm();
        refreshAll();
    }

    private void handlePayDelete() {
        Document sel = tblPayments.getSelectionModel().getSelectedItem();
        if (sel == null) { lblPayError.setText("Select a payment in the table first."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this payment? The student's balance will go back up.");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(r -> {
            if (r != ButtonType.OK) return;
            Student s = studentById(sel.getObjectId("studentId"));
            Object a = sel.get("amount");
            double amount = a instanceof Number ? ((Number) a).doubleValue() : 0;
            if (s != null) {
                s.setFeesPaid(Math.max(0, s.getFeesPaid() - amount));
                sdao.update(s.getId(), s);
            }
            pdao.delete(sel.getObjectId("_id"));
            clearPayForm();
            refreshAll();
        });
    }

    private void clearPayForm() {
        cboPayStudent.setValue(null);
        cboPayTerm.setValue(null);
        dpPayDate.setValue(null);
        txtPayAmount.clear();
        cboPayMethod.setValue(null);
        cboPayMethod.getEditor().clear();
        txtPayReceipt.clear();
        txtPayNote.clear();
        lblPayError.setText("");
        tblPayments.getSelectionModel().clearSelection();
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