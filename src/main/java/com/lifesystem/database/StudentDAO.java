package com.lifesystem.database;

import com.lifesystem.models.Student;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class StudentDAO {

    private final MongoCollection<Document> collection;

    public StudentDAO() {
        collection = MongoDBHelper.getDatabase().getCollection("students");
    }

    private Document toDoc(Student s) {
        return new Document()
            .append("guardianId", s.getGuardianId())
            .append("fullName",   s.getFullName())
            .append("regNo",      s.getRegNo())
            .append("relation",   s.getRelation())
            .append("school",     s.getSchool())
            .append("level",      s.getLevel())
            .append("classYear",  s.getClassYear())
            .append("feesTotal",  s.getFeesTotal())
            .append("feesPaid",   s.getFeesPaid())
            .append("status",     s.getStatus());
    }

    private double num(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0;
    }

    private Student toStudent(Document d) {
        Student s = new Student();
        s.setId(d.getObjectId("_id"));
        s.setGuardianId(d.getObjectId("guardianId"));
        s.setFullName(d.getString("fullName"));
        s.setRegNo(d.getString("regNo"));
        s.setRelation(d.getString("relation"));
        s.setSchool(d.getString("school"));
        s.setLevel(d.getString("level"));
        s.setClassYear(d.getString("classYear"));
        s.setFeesTotal(num(d.get("feesTotal")));
        s.setFeesPaid(num(d.get("feesPaid")));
        s.setStatus(d.getString("status"));
        return s;
    }

    public void save(Student s) { collection.insertOne(toDoc(s)); }

    public void update(ObjectId id, Student s) {
        collection.updateOne(Filters.eq("_id", id), new Document("$set", toDoc(s)));
    }

    public void delete(ObjectId id) { collection.deleteOne(Filters.eq("_id", id)); }

    public long countByGuardian(ObjectId guardianId) {
        return collection.countDocuments(Filters.eq("guardianId", guardianId));
    }

    public List<Student> getAll() {
        List<Student> list = new ArrayList<>();
        for (Document d : collection.find()) list.add(toStudent(d));
        return list;
    }

    public List<Student> search(String text) {
        Pattern p = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        List<Student> list = new ArrayList<>();
        for (Document d : collection.find(Filters.or(
                Filters.regex("fullName", p),
                Filters.regex("school", p),
                Filters.regex("regNo", p)))) {
            list.add(toStudent(d));
        }
        return list;
    }
}