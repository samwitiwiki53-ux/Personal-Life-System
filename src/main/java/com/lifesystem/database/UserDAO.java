package com.lifesystem.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import org.bson.Document;

public class UserDAO {

    private final MongoCollection<Document> users;

    public UserDAO() {
        users = MongoDBHelper.getDatabase().getCollection("users");
        users.createIndex(Indexes.ascending("username"), new IndexOptions().unique(true));
        // First run only: create the default administrator so you can log in
        if (users.countDocuments() == 0) {
            createUser("admin", "SAMWITIWIKI", "admin123", "Admin");
        }
    }

    public void createUser(String username, String fullName, String password, String role) {
        String salt = PasswordUtil.newSalt();
        users.insertOne(new Document()
            .append("username", username.toLowerCase())
            .append("fullName", fullName)
            .append("role", role)
            .append("salt", salt)
            .append("passwordHash", PasswordUtil.hash(password, salt)));
    }

    /** Returns the user document when the username and password are right, otherwise null. */
    public Document authenticate(String username, String password) {
        Document u = users.find(Filters.eq("username", username.toLowerCase())).first();
        if (u == null) return null;
        return PasswordUtil.matches(password, u.getString("salt"), u.getString("passwordHash")) ? u : null;
    }

    public boolean changePassword(String username, String oldPassword, String newPassword) {
        Document u = authenticate(username, oldPassword);
        if (u == null) return false;
        String salt = PasswordUtil.newSalt();
        users.updateOne(Filters.eq("_id", u.getObjectId("_id")),
            new Document("$set", new Document()
                .append("salt", salt)
                .append("passwordHash", PasswordUtil.hash(newPassword, salt))));
        return true;
    }

    /** Changes the name shown on the Hub (not the login name). */
    public void changeFullName(String username, String fullName) {
        users.updateOne(Filters.eq("username", username.toLowerCase()),
            Updates.set("fullName", fullName));
    }

    /**
     * Changes the login username. Needs the current password to confirm.
     * Returns null when it worked, otherwise a message explaining what is wrong.
     */
    public String changeUsername(String current, String password, String newUsername) {
        String nu = newUsername.trim().toLowerCase();
        if (!nu.matches("[a-z0-9._]{3,20}")) {
            return "Username must be 3-20 characters: letters, numbers, dot or underscore.";
        }
        if (nu.equals(current.toLowerCase())) return "That is already your username.";
        Document u = authenticate(current, password);
        if (u == null) return "Your current password is wrong.";
        if (users.countDocuments(Filters.eq("username", nu)) > 0) return "That username is already taken.";
        users.updateOne(Filters.eq("_id", u.getObjectId("_id")), Updates.set("username", nu));
        return null;
    }
}
