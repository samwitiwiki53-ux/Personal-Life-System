package com.lifesystem.database;

import com.lifesystem.models.Guardian;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;

public class GuardianDAO {

    private final MongoCollection<Document> collection;

    public GuardianDAO() {
        collection = MongoDBHelper.getDatabase().getCollection("guardians");
    }

    private Document toDoc(Guardian g) {
        return new Document()
            .append("fullName",   g.getFullName())
            .append("type",       g.getType())
            .append("phone",      g.getPhone())
            .append("email",      g.getEmail())
            .append("occupation", g.getOccupation())
            .append("address",    g.getAddress());
    }

    private Guardian toGuardian(Document d) {
        Guardian g = new Guardian();
        g.setId(d.getObjectId("_id"));
        g.setFullName(d.getString("fullName"));
        g.setType(d.getString("type"));
        g.setPhone(d.getString("phone"));
        g.setEmail(d.getString("email"));
        g.setOccupation(d.getString("occupation"));
        g.setAddress(d.getString("address"));
        return g;
    }

    public void save(Guardian g) { collection.insertOne(toDoc(g)); }

    public void update(ObjectId id, Guardian g) {
        collection.updateOne(Filters.eq("_id", id), new Document("$set", toDoc(g)));
    }

    public void delete(ObjectId id) { collection.deleteOne(Filters.eq("_id", id)); }

    public List<Guardian> getAll() {
        List<Guardian> list = new ArrayList<>();
        for (Document d : collection.find()) list.add(toGuardian(d));
        return list;
    }
}