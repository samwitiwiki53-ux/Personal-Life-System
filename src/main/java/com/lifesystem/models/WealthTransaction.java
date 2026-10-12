package com.lifesystem.models;

import org.bson.types.ObjectId;

public class WealthTransaction {

    private ObjectId id;
    private String type; // Income, Expense, Investment, Debt, Payment
    private String category;
    private double amount;
    private String date;
    private String description;
    private String status; // Completed, Pending
    private String personName; // For debts and payments

    public WealthTransaction() {}

    public WealthTransaction(String type,
            String category, double amount,
            String date, String description,
            String status, String personName) {
        this.type        = type;
        this.category    = category;
        this.amount      = amount;
        this.date        = date;
        this.description = description;
        this.status      = status;
        this.personName  = personName;
    }

    // Getters and Setters
    public ObjectId getId() { return id; }
    public void setId(ObjectId id) {
        this.id = id; }

    public String getType() { return type; }
    public void setType(String type) {
        this.type = type; }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = category; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) {
        this.amount = amount; }

    public String getDate() { return date; }
    public void setDate(String date) {
        this.date = date; }

    public String getDescription() {
        return description; }
    public void setDescription(String description) {
        this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = status; }

    public String getPersonName() {
        return personName; }
    public void setPersonName(String personName) {
        this.personName = personName; }
}