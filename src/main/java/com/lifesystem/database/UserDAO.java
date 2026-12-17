package com.lifesystem.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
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
}
