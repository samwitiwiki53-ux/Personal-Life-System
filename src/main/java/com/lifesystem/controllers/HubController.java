package com.lifesystem.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalTime;

public class HubController {

    @FXML private Label lblWelcome;
    @FXML private Label lblGreeting;

    @FXML
    public void initialize() {
        refreshUser();
    }

    private void refreshUser() {
        int h = LocalTime.now().getHour();
        String part = h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening";
        String name = Session.getFullName();
        if (lblGreeting != null) lblGreeting.setText(name.isEmpty() ? "Welcome back" : part + ", " + name);
        lblWelcome.setText(name);
    }

    @FXML
    private void openAccount() {
        AccountDialog.show(this::refreshUser);
    }

    @FXML private void openTenants(ActionEvent event)  { openModule("/fxml/tenants.fxml",  "Tenant Management",  event); }
    @FXML private void openWealth(ActionEvent event)   { openModule("/fxml/wealth.fxml",   "Wealth Management",  event); }
    @FXML private void openShop(ActionEvent event)     { openModule("/fxml/shop.fxml",     "Shop Management",    event); }
    @FXML private void openVehicles(ActionEvent event) { openModule("/fxml/vehicles.fxml", "Vehicle Management", event); }
    @FXML private void openFarm(ActionEvent event)     { openModule("/fxml/farm.fxml",     "Farm Management",    event); }
    @FXML private void openStudents(ActionEvent event) { openModule("/fxml/students.fxml", "Student Management", event); }
    @FXML private void openHealth(ActionEvent event)   { openModule("/fxml/health.fxml",   "Health Management",  event); }

    @FXML
    private void handleLogout(ActionEvent event) {
        try {
            Session.clear();
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 640));
            stage.setTitle("Personal Life Management System");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openModule(String fxmlPath, String title, ActionEvent event) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Coming Soon");
                alert.setHeaderText(null);
                alert.setContentText(title + " module is not built yet. Coming soon!");
                alert.showAndWait();
                return;
            }
            Parent root = FXMLLoader.load(url);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 680));
            stage.setTitle(title);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("Error loading " + title + ":\n" + e.getMessage());
            alert.showAndWait();
        }
    }
}
