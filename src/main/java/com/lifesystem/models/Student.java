package com.lifesystem.models;

import org.bson.types.ObjectId;

public class Student {
    private ObjectId id;
    private ObjectId guardianId;
    private String fullName, regNo, relation, school, level, classYear, status;
    private double feesTotal, feesPaid;

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public ObjectId getGuardianId() { return guardianId; }
    public void setGuardianId(ObjectId v) { this.guardianId = v; }
    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }
    public String getRegNo() { return regNo; }
    public void setRegNo(String v) { this.regNo = v; }
    public String getRelation() { return relation; }
    public void setRelation(String v) { this.relation = v; }
    public String getSchool() { return school; }
    public void setSchool(String v) { this.school = v; }
    public String getLevel() { return level; }
    public void setLevel(String v) { this.level = v; }
    public String getClassYear() { return classYear; }
    public void setClassYear(String v) { this.classYear = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public double getFeesTotal() { return feesTotal; }
    public void setFeesTotal(double v) { this.feesTotal = v; }
    public double getFeesPaid() { return feesPaid; }
    public void setFeesPaid(double v) { this.feesPaid = v; }
    public double getBalance() { return feesTotal - feesPaid; }
}