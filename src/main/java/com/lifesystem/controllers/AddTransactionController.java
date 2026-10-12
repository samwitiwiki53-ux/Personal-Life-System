package com.lifesystem.controllers;

import com.lifesystem.database.WealthDAO;
import com.lifesystem.models.WealthTransaction;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class AddTransactionController {

    @FXML private Label lblTitle;
    @FXML private ComboBox<String> cboType;
    @FXML private ComboBox<String> cboCategory;
    @FXML private TextField txtAmount;
    @FXML private DatePicker dpDate;
    @FXML private TextField txtDescription;
    @FXML private TextField txtPersonName;
    @FXML private ComboBox<String> cboStatus;

    private WealthDAO dao = new WealthDAO();
    private WealthController wealthController;
    private WealthTransaction editingTransaction;

    @FXML
    public void initialize() {
        cboType.getItems().addAll(
            "Income", "Expense",
            "Investment", "Debt",
            "Payment Due");
        cboType.getSelectionModel().selectFirst();

        cboStatus.getItems().addAll(
            "Completed", "Pending");
        cboStatus.getSelectionModel().selectFirst();

        dpDate.setValue(
            java.time.LocalDate.now());

        // Update categories when type changes
        cboType.setOnAction(e -> updateCategories());
        updateCategories();
    }

    private void updateCategories() {
        cboCategory.getItems().clear();
        String type = cboType.getValue();
        if (type == null) return;

        switch (type) {
            case "Income":
                cboCategory.getItems().addAll(
                    "Salary", "Rent Income",
                    "Business", "Freelance",
                    "Gift", "Other Income");
                break;
            case "Expense":
                cboCategory.getItems().addAll(
                    "Food", "Transport",
                    "Utilities", "Medical",
                    "Education", "Entertainment",
                    "Clothing", "Other Expense");
                break;
            case "Investment":
                cboCategory.getItems().addAll(
                    "Land", "Property",
                    "Stocks", "Business",
                    "Savings", "Other Investment");
                break;
            case "Debt":
                cboCategory.getItems().addAll(
                    "Personal Loan",
                    "Business Loan",
                    "Money Borrowed",
                    "Other Debt");
                break;
            case "Payment Due":
                cboCategory.getItems().addAll(
                    "Rent Payment",
                    "Loan Repayment",
                    "Utility Bill",
                    "School Fees",
                    "Other Payment");
                break;
        }
        cboCategory.getSelectionModel()
            .selectFirst();
    }

    public void setWealthController(
            WealthController wc) {
        this.wealthController = wc;
    }

    public void loadForEdit(
            WealthTransaction t) {
        this.editingTransaction = t;
        lblTitle.setText("✏️  Edit Transaction");
        cboType.setValue(t.getType());
        updateCategories();
        cboCategory.setValue(t.getCategory());
        txtAmount.setText(
            String.valueOf(t.getAmount()));
        dpDate.setValue(
            java.time.LocalDate.parse(t.getDate()));
        txtDescription.setText(t.getDescription());
        txtPersonName.setText(t.getPersonName());
        cboStatus.setValue(t.getStatus());
    }

    @FXML
    private void handleSave() {
        if (txtAmount.getText().trim().isEmpty()) {
            showAlert("Please enter an amount.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(
                txtAmount.getText().trim());
        } catch (NumberFormatException e) {
            showAlert(
                "Please enter a valid amount.");
            return;
        }

        WealthTransaction t =
            new WealthTransaction(
                cboType.getValue(),
                cboCategory.getValue(),
                amount,
                dpDate.getValue().toString(),
                txtDescription.getText().trim(),
                cboStatus.getValue(),
                txtPersonName.getText().trim()
            );

        if (editingTransaction == null) {
            dao.saveTransaction(t);
            showInfo(
                "Transaction saved successfully!");
        } else {
            dao.updateTransaction(
                editingTransaction.getId(), t);
            showInfo(
                "Transaction updated successfully!");
        }

        if (wealthController != null) {
            wealthController.loadAllTransactions();
            wealthController.updateSummaryCards();
        }
        closeWindow();
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) txtAmount
            .getScene().getWindow();
        stage.close();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(
            Alert.AlertType.WARNING);
        alert.setTitle("Notice");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(
            Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}