package com.lifesystem.controllers;

import com.lifesystem.database.UserDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import org.bson.Document;

public class LoginController {

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 30000;
    private static int failed = 0;
    private static long lockedUntil = 0;

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            lblError.setText("Please enter both username and password.");
            return;
        }

        long now = System.currentTimeMillis();
        if (now < lockedUntil) {
            long secs = (lockedUntil - now + 999) / 1000;
            lblError.setText("Too many wrong attempts. Try again in " + secs + " seconds.");
            return;
        }

        Document user;
        try {
            user = new UserDAO().authenticate(username, password);
        } catch (Exception e) {
            e.printStackTrace();
            lblError.setText("Cannot reach the database. Is MongoDB running?");
            return;
        }

        if (user == null) {
            failed++;
            txtPassword.clear();
            if (failed >= MAX_ATTEMPTS) {
                failed = 0;
                lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
                lblError.setText("Too many wrong attempts. Locked for 30 seconds.");
            } else {
                lblError.setText("Incorrect username or password. ("
                    + (MAX_ATTEMPTS - failed) + " attempts left)");
            }
            return;
        }

        failed = 0;
        Session.start(user.getString("username"), user.getString("fullName"));
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/hub.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 680));
            stage.setTitle("Personal Life Management System");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            lblError.setText("Error loading hub screen.");
        }
    }

    @FXML
    private void handleChangePassword() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.setHeaderText("Enter your username and passwords");

        TextField user = new TextField(txtUsername.getText().trim());
        PasswordField oldPw = new PasswordField();
        PasswordField newPw = new PasswordField();
        PasswordField confirm = new PasswordField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Username:"), user);
        grid.addRow(1, new Label("Current password:"), oldPw);
        grid.addRow(2, new Label("New password:"), newPw);
        grid.addRow(3, new Label("Confirm new password:"), confirm);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) return;
            String u = user.getText().trim();
            if (u.isEmpty() || oldPw.getText().isEmpty() || newPw.getText().isEmpty()) {
                alert(Alert.AlertType.ERROR, "Please fill in every field.");
            } else if (!newPw.getText().equals(confirm.getText())) {
                alert(Alert.AlertType.ERROR, "The new passwords do not match.");
            } else if (newPw.getText().length() < 6) {
                alert(Alert.AlertType.ERROR, "The new password must be at least 6 characters.");
            } else if (newPw.getText().equals(oldPw.getText())) {
                alert(Alert.AlertType.ERROR, "The new password must be different from the current one.");
            } else {
                try {
                    if (new UserDAO().changePassword(u, oldPw.getText(), newPw.getText())) {
                        alert(Alert.AlertType.INFORMATION, "Password changed. You can log in with it now.");
                    } else {
                        alert(Alert.AlertType.ERROR, "Wrong username or current password.");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    alert(Alert.AlertType.ERROR, "Cannot reach the database. Is MongoDB running?");
                }
            }
        });
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
