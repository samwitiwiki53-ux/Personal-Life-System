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

public class HubController {

    @FXML private Label lblWelcome;

    @FXML
    public void initialize() {
        lblWelcome.setText("Welcome, " + Session.getFullName());
    }

    @FXML
    private void openTenants(ActionEvent event) {
        openModule("/fxml/tenants.fxml",
                   "Tenant Management", event);
    }

    @FXML
    private void openWealth(ActionEvent event) {
        openModule("/fxml/wealth.fxml",
                   "Wealth Management", event);
    }

    @FXML
    private void openShop(ActionEvent event) {
        openModule("/fxml/shop.fxml",
                   "Shop Management", event);
    }

    @FXML
    private void openVehicles(ActionEvent event) {
        openModule("/fxml/vehicles.fxml",
                   "Vehicle Management", event);
    }

    @FXML
    private void openFarm(ActionEvent event) {
        openModule("/fxml/farm.fxml",
                   "Farm Management", event);
    }

    @FXML
    private void openStudents(ActionEvent event) {
        openModule("/fxml/students.fxml",
                   "Student Management", event);
    }

    @FXML
    private void openHealth(ActionEvent event) {
        openModule("/fxml/health.fxml",
                   "Health Management", event);
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(
                getClass().getResource(
                    "/fxml/login.fxml"));
            Stage stage = (Stage)((Node) event
                .getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 900, 600));
            stage.setTitle(
                "Personal Life Management System");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openModule(String fxmlPath,
                            String title,
                            ActionEvent event) {
        try {
            System.out.println(
                "Opening module: " + fxmlPath);

            java.net.URL url = getClass()
                .getResource(fxmlPath);

            if (url == null) {
                System.out.println(
                    "ERROR: " + fxmlPath +
                    " not found!");
                Alert alert = new Alert(
                    Alert.AlertType.INFORMATION);
                alert.setTitle("Coming Soon");
                alert.setHeaderText(null);
                alert.setContentText(
                    title + " module is not " +
                    "built yet. Coming soon!");
                alert.showAndWait();
                return;
            }

            Parent root = FXMLLoader.load(url);
            Stage stage = (Stage)((Node) event
                .getSource()).getScene().getWindow();
            stage.setScene(
                new Scene(root, 1100, 680));
            stage.setTitle(title);
            stage.show();

        } catch (Exception e) {
            System.out.println(
                "Error: " + e.getMessage());
            e.printStackTrace();
            Alert alert = new Alert(
                Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(
                "Error loading " + title +
                ":\n" + e.getMessage());
            alert.showAndWait();
        }
    }
}