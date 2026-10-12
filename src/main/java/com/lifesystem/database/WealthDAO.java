package com.lifesystem.database;

import com.lifesystem.models.WealthTransaction;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;

public class WealthDAO {

    private MongoCollection<Document> collection;

    public WealthDAO() {
        MongoDatabase db =
            MongoDBHelper.getDatabase();
        collection =
            db.getCollection("transactions");
    }

    // Save a transaction
    public void saveTransaction(
            WealthTransaction t) {
        Document doc = new Document()
            .append("type",        t.getType())
            .append("category",    t.getCategory())
            .append("amount",      t.getAmount())
            .append("date",        t.getDate())
            .append("description", t.getDescription())
            .append("status",      t.getStatus())
            .append("personName",  t.getPersonName());
        collection.insertOne(doc);
    }

    // Update a transaction
    public void updateTransaction(
            ObjectId id, WealthTransaction t) {
        Document update = new Document("$set",
            new Document()
                .append("type",       t.getType())
                .append("category",   t.getCategory())
                .append("amount",     t.getAmount())
                .append("date",       t.getDate())
                .append("description",t.getDescription())
                .append("status",     t.getStatus())
                .append("personName", t.getPersonName()));
        collection.updateOne(
            Filters.eq("_id", id), update);
    }

    // Delete a transaction
    public void deleteTransaction(ObjectId id) {
        collection.deleteOne(
            Filters.eq("_id", id));
    }

    // Get all transactions by type
    public List<WealthTransaction>
            getByType(String type) {
        List<WealthTransaction> list =
            new ArrayList<>();
        for (Document doc : collection.find(
                Filters.eq("type", type))) {
            list.add(docToTransaction(doc));
        }
        return list;
    }

    // Get all transactions
    public List<WealthTransaction>
            getAllTransactions() {
        List<WealthTransaction> list =
            new ArrayList<>();
        for (Document doc : collection.find()) {
            list.add(docToTransaction(doc));
        }
        return list;
    }

    // Get total by type
    public double getTotalByType(String type) {
        double total = 0;
        for (Document doc : collection.find(
                Filters.eq("type", type))) {
            total += doc.getDouble("amount");
        }
        return total;
    }

    // Convert Document to WealthTransaction
    private WealthTransaction docToTransaction(
            Document doc) {
        WealthTransaction t =
            new WealthTransaction();
        t.setId(doc.getObjectId("_id"));
        t.setType(doc.getString("type"));
        t.setCategory(doc.getString("category"));
        t.setAmount(doc.getDouble("amount"));
        t.setDate(doc.getString("date"));
        t.setDescription(
            doc.getString("description"));
        t.setStatus(doc.getString("status"));
        t.setPersonName(
            doc.getString("personName"));
        return t;
    }
}