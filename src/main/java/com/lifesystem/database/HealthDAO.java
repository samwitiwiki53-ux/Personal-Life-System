package com.lifesystem.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;

public class HealthDAO {

    private final MongoCollection<Document> collection;

    public HealthDAO(String collectionName) {
        collection = MongoDBHelper.getDatabase().getCollection(collectionName);
    }

    public List<Document> getAll() {
        return collection.find().into(new ArrayList<>());
    }

    public Document getById(ObjectId id) {
        return collection.find(Filters.eq("_id", id)).first();
    }

    public void insert(Document doc) {
        collection.insertOne(doc);
    }

    public void update(ObjectId id, Document doc) {
        collection.updateOne(Filters.eq("_id", id), new Document("$set", doc));
    }

    public void increment(ObjectId id, String field, double amount) {
        collection.updateOne(Filters.eq("_id", id), Updates.inc(field, amount));
    }

    public void delete(ObjectId id) {
        collection.deleteOne(Filters.eq("_id", id));
    }

    public long countWhere(String field, Object value) {
        return collection.countDocuments(Filters.eq(field, value));
    }
}