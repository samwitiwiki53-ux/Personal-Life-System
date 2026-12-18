package com.lifesystem.controllers;

import com.lifesystem.database.TenantDAO;
import com.lifesystem.models.Tenant;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.Node;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bson.Document;
import org.bson.types.ObjectId;

public class TenantController {

    @FXML private TableView<Tenant> tblTenants;
    @FXML private TableColumn<Tenant,String> colName;
    @FXML private TableColumn<Tenant,String> colUnit;
    @FXML private TableColumn<Tenant,String> colProperty;
    @FXML private TableColumn<Tenant,String> colPhone;
    @FXML private TableColumn<Tenant,String> colRent;
    @FXML private TableColumn<Tenant,String> colLease;
    @FXML private TableColumn<Tenant,String> colStatus;
    @FXML private Label lblTotalTenants;
    @FXML private Label lblTotalCollected;
    @FXML private TextField txtSearch;
    @FXML private TableColumn<Tenant,String> colLeaseEnd, colRentStatus, colArrears;
    @FXML private Label lblTotalOwed, lblEndingSoon;
    @FXML private ComboBox<String> cboFilter;

    // per tenant: {expected rent so far, paid so far}
    private final Map<ObjectId, double[]> money = new HashMap<>();

    private TenantDAO dao = new TenantDAO();
    private ObservableList<Tenant> tenantList =
        FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        cboFilter.getItems().addAll("All", "Active", "Owing rent",
            "Leases ending soon", "Inactive");
        cboFilter.setValue("All");
        setupTableColumns();
        loadTenants();
    }

    private void setupTableColumns() {
        colName.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getFullName()));
        colUnit.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getUnitNumber()));
        colProperty.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getPropertyType()));
        colPhone.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getPhoneNumber()));
        colRent.setCellValueFactory(c ->
            new SimpleStringProperty(
                String.format("UGX %,.0f",
                    c.getValue().getMonthlyRent())));
        colLease.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getLeaseStartDate()));
        colStatus.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getStatus()));
        colLeaseEnd.setCellValueFactory(c -> {
            String e = c.getValue().getLeaseEndDate();
            return new SimpleStringProperty(e == null || e.isEmpty() ? "-" : e);
        });
        colRentStatus.setCellValueFactory(c ->
            new SimpleStringProperty(rentStatus(c.getValue())));
        colArrears.setCellValueFactory(c -> {
            double a = arrears(c.getValue());
            return new SimpleStringProperty(a > 0 ? String.format("UGX %,.0f", a) : "-");
        });
        colRentStatus.setCellFactory(col -> new TableCell<Tenant, String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                String color = v.equals("Owing") ? "#DC2626"
                    : v.equals("Paid up") || v.equals("Advance") ? "#15803D" : "#64748B";
                setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
        colLeaseEnd.setCellFactory(col -> new TableCell<Tenant, String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                Tenant t = getTableRow() == null ? null : getTableRow().getItem();
                setStyle(t != null && endingSoon(t)
                    ? "-fx-text-fill: #D97706; -fx-font-weight: bold;" : "");
            }
        });
    }

    // ---------- rent calculations ----------
    private static LocalDate parse(String s) {
        try { return s == null || s.isEmpty() ? null : LocalDate.parse(s); }
        catch (Exception e) { return null; }
    }

    private boolean isActive(Tenant t) { return "Active".equals(t.getStatus()); }

    // months of rent that have fallen due, counting the start month and the current month
    private long monthsDue(Tenant t) {
        LocalDate start = parse(t.getLeaseStartDate());
        if (start == null) return 0;
        LocalDate today = LocalDate.now();
        LocalDate end = parse(t.getLeaseEndDate());
        LocalDate until = (end != null && end.isBefore(today)) ? end : today;
        if (until.isBefore(start)) return 0;
        return ChronoUnit.MONTHS.between(start.withDayOfMonth(1), until.withDayOfMonth(1)) + 1;
    }

    private double arrears(Tenant t) {
        if (!isActive(t) || t.getId() == null) return 0;
        double[] m = money.get(t.getId());
        if (m == null) return 0;
        return Math.max(0, m[0] - m[1]);
    }

    private String rentStatus(Tenant t) {
        if (!isActive(t)) return "-";
        LocalDate start = parse(t.getLeaseStartDate());
        if (start != null && start.isAfter(LocalDate.now())) return "Not started";
        double[] m = money.get(t.getId());
        if (m == null) return "-";
        if (m[0] - m[1] > 0.5) return "Owing";
        if (m[1] - m[0] > 0.5) return "Advance";
        return "Paid up";
    }

    private boolean endingSoon(Tenant t) {
        if (!isActive(t)) return false;
        LocalDate end = parse(t.getLeaseEndDate());
        return end != null && !end.isAfter(LocalDate.now().plusDays(30));
    }

    private void computeMoney(List<Tenant> all) {
        money.clear();
        for (Tenant t : all) {
            if (t.getId() == null) continue;
            double paid = 0;
            for (Document p : dao.getTenantPayments(t.getId())) {
                Object a = p.get("amountPaid");
                if (a instanceof Number) paid += ((Number) a).doubleValue();
            }
            money.put(t.getId(), new double[]{monthsDue(t) * t.getMonthlyRent(), paid});
        }
    }

    public void loadTenants() {
        tenantList.clear();
        List<Tenant> all = dao.getAllTenants();
        tenantList.addAll(all);
        computeMoney(all);
        lblTotalTenants.setText(
            String.valueOf(tenantList.size()));
        double total = dao.getTotalCollected();
        lblTotalCollected.setText(
            String.format("UGX %,.0f", total));
        double owed = 0;
        int ending = 0;
        for (Tenant t : all) {
            owed += arrears(t);
            if (endingSoon(t)) ending++;
        }
        lblTotalOwed.setText(String.format("UGX %,.0f", owed));
        lblEndingSoon.setText(String.valueOf(ending));
        applyFilter();
    }

    // search box and the "Show" filter work together
    @FXML
    private void applyFilter() {
        String term = txtSearch.getText().toLowerCase().trim();
        String mode = cboFilter.getValue() == null ? "All" : cboFilter.getValue();
        List<Tenant> filtered = tenantList.stream()
            .filter(t -> {
                switch (mode) {
                    case "Active":             return isActive(t);
                    case "Inactive":           return !isActive(t);
                    case "Owing rent":         return arrears(t) > 0;
                    case "Leases ending soon": return endingSoon(t);
                    default:                   return true;
                }
            })
            .filter(t -> term.isEmpty()
                || t.getFullName().toLowerCase().contains(term)
                || str(t.getUnitNumber()).toLowerCase().contains(term)
                || str(t.getPropertyType()).toLowerCase().contains(term))
            .collect(Collectors.toList());
        tblTenants.setItems(FXCollections.observableArrayList(filtered));
        tblTenants.refresh();
    }

    private static String str(String s) { return s == null ? "" : s; }

    @FXML
    private void openAddTenant() {
        openTenantForm(null);
    }

    @FXML
    private void openEditTenant() {
        Tenant selected =
            tblTenants.getSelectionModel()
                .getSelectedItem();
        if (selected == null) {
            showAlert("Please select a tenant to edit.");
            return;
        }
        openTenantForm(selected);
    }

    private void openTenantForm(Tenant tenant) {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                    "/fxml/addTenant.fxml"));
            Parent root = loader.load();
            AddTenantController ctrl =
                loader.getController();
            ctrl.setTenantController(this);
            if (tenant != null) {
                ctrl.loadTenantForEdit(tenant);
            }
            Stage stage = new Stage();
            stage.setTitle(tenant == null ?
                "Add New Tenant" : "Edit Tenant");
            stage.setScene(new Scene(root, 520, 620));
            stage.initModality(
                Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

 @FXML
private void openRecordPayment() {
    System.out.println("Record payment clicked");
    Tenant selected =
        tblTenants.getSelectionModel()
            .getSelectedItem();
    System.out.println("Selected tenant: " +
        (selected == null ? "NONE" :
            selected.getFullName()));

    if (selected == null) {
        showAlert(
            "Please select a tenant first.");
        return;
    }
    try {
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource(
                "/fxml/recordPayment.fxml"));
        Parent root = loader.load();
        RecordPaymentController ctrl =
            loader.getController();
        ctrl.setTenant(selected);
        ctrl.setTenantController(this);
        Stage stage = new Stage();
        stage.setTitle("Record Payment — " +
            selected.getFullName());
        stage.setScene(new Scene(root, 480, 500));
        stage.initModality(
            Modality.APPLICATION_MODAL);
        stage.showAndWait();
    } catch (Exception e) {
        e.printStackTrace();
        showAlert("Error opening payment form: "
            + e.getMessage());
    }
}

    @FXML
    private void openPaymentHistory() {
        Tenant selected =
            tblTenants.getSelectionModel()
                .getSelectedItem();
        if (selected == null) {
            showAlert(
                "Please select a tenant first.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                    "/fxml/paymentHistory.fxml"));
            Parent root = loader.load();
            PaymentHistoryController ctrl =
                loader.getController();
            ctrl.setTenant(selected);
            Stage stage = new Stage();
            stage.setTitle("Payment History — " +
                selected.getFullName());
            stage.setScene(new Scene(root, 750, 480));
            stage.initModality(
                Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void deactivateTenant() {
        Tenant selected =
            tblTenants.getSelectionModel()
                .getSelectedItem();
        if (selected == null) {
            showAlert(
                "Please select a tenant first.");
            return;
        }
        Alert confirm = new Alert(
            Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Deactivate Tenant");
        confirm.setHeaderText(
            "Deactivate " + selected.getFullName());
        confirm.setContentText(
            "Are you sure you want to deactivate " +
            "this tenant? They will be marked " +
            "as Inactive.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                dao.deactivateTenant(selected.getId());
                loadTenants();
            }
        });
    }

    @FXML
    private void goBackToHub(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(
                getClass().getResource(
                    "/fxml/hub.fxml"));
            Stage stage = (Stage)((Node) event
                .getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 650));
            stage.setTitle(
                "Personal Life Management System");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(
            Alert.AlertType.WARNING);
        alert.setTitle("Notice");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}