package com.lifesystem.controllers;

import com.lifesystem.database.UserDAO;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

/** "My Account" window: change display name, login username and password. */
public class AccountDialog {

    public static void show(Runnable onChanged) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("My Account");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setPrefWidth(430);
        tabs.getTabs().addAll(nameTab(onChanged), usernameTab(onChanged), passwordTab());
        dialog.getDialogPane().setContent(tabs);
        dialog.showAndWait();
    }

    // ---------- shared helpers ----------
    private static Label hint(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.getStyleClass().add("page-sub");
        return l;
    }

    private static Label small(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private static void say(Label msg, String text, boolean ok) {
        msg.getStyleClass().removeAll("account-msg-ok", "account-msg-err");
        msg.getStyleClass().add(ok ? "account-msg-ok" : "account-msg-err");
        msg.setText(text);
    }

    private static VBox box(javafx.scene.Node... nodes) {
        VBox v = new VBox(8, nodes);
        v.setPadding(new Insets(20));
        return v;
    }

    private static Tab tab(String title, VBox content) {
        Tab t = new Tab(title, content);
        t.setClosable(false);
        return t;
    }

    // ---------- 1. display name ----------
    private static Tab nameTab(Runnable onChanged) {
        TextField name = new TextField(Session.getFullName());
        Label msg = new Label();
        Button save = new Button("Save name");
        save.getStyleClass().add("btn-solid");
        save.setOnAction(e -> {
            String n = name.getText().trim();
            if (n.length() < 2) { say(msg, "Please enter at least 2 characters.", false); return; }
            try {
                new UserDAO().changeFullName(Session.getUsername(), n);
                Session.start(Session.getUsername(), n);
                if (onChanged != null) onChanged.run();
                say(msg, "Name updated.", true);
            } catch (Exception ex) {
                ex.printStackTrace();
                say(msg, "Cannot reach the database. Is MongoDB running?", false);
            }
        });
        return tab("Display name", box(
            hint("This is the name shown on the Hub, for example in the greeting."),
            small("Display name"), name, msg, save));
    }

    // ---------- 2. login username ----------
    private static Tab usernameTab(Runnable onChanged) {
        TextField current = new TextField(Session.getUsername());
        current.setEditable(false);
        TextField newName = new TextField();
        newName.setPromptText("New username");
        PasswordField pw = new PasswordField();
        pw.setPromptText("Your current password");
        Label msg = new Label();
        Button save = new Button("Change username");
        save.getStyleClass().add("btn-solid");
        save.setOnAction(e -> {
            if (newName.getText().trim().isEmpty() || pw.getText().isEmpty()) {
                say(msg, "Please fill in the new username and your password.", false);
                return;
            }
            try {
                String err = new UserDAO().changeUsername(
                    Session.getUsername(), pw.getText(), newName.getText());
                if (err != null) { say(msg, err, false); return; }
                String nu = newName.getText().trim().toLowerCase();
                Session.start(nu, Session.getFullName());
                current.setText(nu);
                newName.clear();
                pw.clear();
                if (onChanged != null) onChanged.run();
                say(msg, "Username changed. Use it the next time you log in.", true);
            } catch (Exception ex) {
                ex.printStackTrace();
                say(msg, "Cannot reach the database. Is MongoDB running?", false);
            }
        });
        return tab("Username", box(
            hint("The username you type on the login screen."),
            small("Current username"), current,
            small("New username"), newName,
            small("Current password (to confirm)"), pw, msg, save));
    }

    // ---------- 3. password ----------
    private static Tab passwordTab() {
        PasswordField oldPw = new PasswordField();
        PasswordField newPw = new PasswordField();
        PasswordField confirm = new PasswordField();
        Label msg = new Label();
        Button save = new Button("Change password");
        save.getStyleClass().add("btn-solid");
        save.setOnAction(e -> {
            if (oldPw.getText().isEmpty() || newPw.getText().isEmpty()) {
                say(msg, "Please fill in every field.", false);
            } else if (!newPw.getText().equals(confirm.getText())) {
                say(msg, "The new passwords do not match.", false);
            } else if (newPw.getText().length() < 6) {
                say(msg, "The new password must be at least 6 characters.", false);
            } else if (newPw.getText().equals(oldPw.getText())) {
                say(msg, "The new password must be different from the current one.", false);
            } else {
                try {
                    if (new UserDAO().changePassword(Session.getUsername(), oldPw.getText(), newPw.getText())) {
                        oldPw.clear(); newPw.clear(); confirm.clear();
                        say(msg, "Password changed.", true);
                    } else {
                        say(msg, "Your current password is wrong.", false);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    say(msg, "Cannot reach the database. Is MongoDB running?", false);
                }
            }
        });
        return tab("Password", box(
            hint("Use at least 6 characters."),
            small("Current password"), oldPw,
            small("New password"), newPw,
            small("Confirm new password"), confirm, msg, save));
    }
}
