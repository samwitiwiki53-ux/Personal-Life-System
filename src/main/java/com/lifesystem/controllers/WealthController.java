package com.lifesystem.controllers;

import com.lifesystem.database.WealthDAO;
import com.lifesystem.models.WealthTransaction;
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

import java.util.List;

public class WealthController {

    @FXML private Label lblTotalIncome;
    @FXML private Label lblTotalExpenses;
    @FXML private Label lblTotalInvestments;
    @FXML private Label lblTotalDebts;
    @FXML private Label lblNetWorth;
    @FXML private TableView<WealthTransaction>
        tblTransactions;
    @FXML private TableColumn<WealthTransaction,
        String> colType;
    @FXML private TableColumn<WealthTransaction,
        String> colCategory;
    @FXML private TableColumn<WealthTransaction,
        String> colAmount;
    @FXML private TableColumn<WealthTransaction,
        String> colDate;
    @FXML private TableColumn<WealthTransaction,
        String> colDescription;
    @FXML private TableColumn<WealthTransaction,
        String> colPerson;
    @FXML private TableColumn<WealthTransaction,
        String> colStatus;
    @FXML private ComboBox<String> cboFilter;

    private WealthDAO dao = new WealthDAO();
    private ObservableList<WealthTransaction>
        transactionList =
        FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupColumns();
        setupFilter();
        loadAllTransactions();
        updateSummaryCards();
    }

    private void setupColumns() {
        colType.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getType()));
        colCategory.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getCategory()));
        colAmount.setCellValueFactory(c ->
            new SimpleStringProperty(
                String.format("UGX %,.0f",
                    c.getValue().getAmount())));
        colDate.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getDate()));
        colDescription.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getDescription()));
        colPerson.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getPersonName()));
        colStatus.setCellValueFactory(c ->
            new SimpleStringProperty(
                c.getValue().getStatus()));
    }

    private void setupFilter() {
        cboFilter.getItems().addAll(
            "All", "Income", "Expense",
            "Investment", "Debt",
            "Payment Due");
        cboFilter.setValue("All");
    }

    @FXML
    private void handleFilter() {
        String selected = cboFilter.getValue();
        if (selected.equals("All")) {
            loadAllTransactions();
        } else {
            List<WealthTransaction> filtered =
                dao.getByType(selected);
            transactionList.clear();
            transactionList.addAll(filtered);
            tblTransactions.setItems(
                transactionList);
        }
    }

    public void loadAllTransactions() {
        transactionList.clear();
        transactionList.addAll(
            dao.getAllTransactions());
        tblTransactions.setItems(transactionList);
    }

    public void updateSummaryCards() {
        double income =
            dao.getTotalByType("Income");
        double expenses =
            dao.getTotalByType("Expense");
        double investments =
            dao.getTotalByType("Investment");
        double debts =
            dao.getTotalByType("Debt");
        double netWorth =
            income - expenses + investments - debts;

        lblTotalIncome.setText(
            String.format("UGX %,.0f", income));
        lblTotalExpenses.setText(
            String.format("UGX %,.0f", expenses));
        lblTotalInvestments.setText(
            String.format("UGX %,.0f", investments));
        lblTotalDebts.setText(
            String.format("UGX %,.0f", debts));
        lblNetWorth.setText(
            String.format("UGX %,.0f", netWorth));

        // Colour net worth red or green
        if (netWorth >= 0) {
            lblNetWorth.setStyle(
                "-fx-font-size: 18;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #27AE60;");
        } else {
            lblNetWorth.setStyle(
                "-fx-font-size: 18;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #C0392B;");
        }
    }

    @FXML
    private void openAddTransaction() {
        openTransactionForm(null);
    }

    @FXML
    private void openEditTransaction() {
        WealthTransaction selected =
            tblTransactions.getSelectionModel()
                .getSelectedItem();
        if (selected == null) {
            showAlert(
                "Please select a transaction " +
                "to edit.");
            return;
        }
        openTransactionForm(selected);
    }

    @FXML
    private void deleteTransaction() {
        WealthTransaction selected =
            tblTransactions.getSelectionModel()
                .getSelectedItem();
        if (selected == null) {
            showAlert(
                "Please select a transaction " +
                "to delete.");
            return;
        }
        Alert confirm = new Alert(
            Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Transaction");
        confirm.setHeaderText(null);
        confirm.setContentText(
            "Are you sure you want to delete " +
            "this transaction?");
        confirm.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) {
                dao.deleteTransaction(
                    selected.getId());
                loadAllTransactions();
                updateSummaryCards();
            }
        });
    }

    private void openTransactionForm(
            WealthTransaction t) {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                    "/fxml/addTransaction.fxml"));
            Parent root = loader.load();
            AddTransactionController ctrl =
                loader.getController();
            ctrl.setWealthController(this);
            if (t != null) {
                ctrl.loadForEdit(t);
            }
            Stage stage = new Stage();
            stage.setTitle(t == null ?
                "Add Transaction" :
                "Edit Transaction");
            stage.setScene(
                new Scene(root, 480, 480));
            stage.initModality(
                Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error: " + e.getMessage());
        }
    }

    @FXML
    private void goBackToHub(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(
                getClass().getResource(
                    "/fxml/hub.fxml"));
            Stage stage = (Stage) ((Node) event
                .getSource()).getScene()
                .getWindow();
            stage.setScene(
                new Scene(root, 1000, 650));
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