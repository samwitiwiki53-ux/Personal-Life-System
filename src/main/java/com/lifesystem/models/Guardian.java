package com.lifesystem.models;

import org.bson.types.ObjectId;

public class Guardian {
    private ObjectId id;
    private String fullName, type, phone, email, occupation, address;

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }
    public String getType() { return type; }
    public void setType(String v) { this.type = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String v) { this.occupation = v; }
    public String getAddress() { return address; }
    public void setAddress(String v) { this.address = v; }
}