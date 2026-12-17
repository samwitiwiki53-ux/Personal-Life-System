package com.lifesystem.controllers;

import com.lifesystem.controllers.CrudKit.Field;
import com.lifesystem.controllers.CrudKit.Section;
import com.lifesystem.database.HealthDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.Arrays;

public class FarmController {

    @FXML private TabPane tabs;
    @FXML private Label lblFarmers, lblListings, lblPending, lblStockValue, lblSold, lblExpenses;

    static final String FARMERS = "farm_farmers";
    static final String LISTINGS = "farm_listings";
    static final String ORDERS = "farm_orders";
    static final String EXPENSES = "farm_expenses";

    private CrudKit kit;
    private Section farmers, listings, orders, expenses;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        listings = kit.add(LISTINGS, "Produce Listings", Arrays.asList(
            new Field("farmerId", "Farmer", "ref", true).ref(FARMERS, "fullName"),
            new Field("product", "Product", "combo", true).opts(
                "Matooke", "Maize", "Beans", "Tomatoes", "Irish potatoes", "Cassava",
                "Cabbage", "Onions", "Eggs", "Milk", "Fruits", "Other"),
            new Field("qty", "Quantity available", "number", true),
            new Field("unit", "Unit", "combo", true).opts("kg", "bags", "bunches", "crates", "litres", "trays"),
            new Field("pricePerUnit", "Price per unit (UGX)", "number", true),
            new Field("harvestDate", "Harvest date", "date", false),
            new Field("location", "Pickup location (farm / store)", "text", true)),
            "farmerId", "product", "qty", "unit", "pricePerUnit", "harvestDate", "location")
            .sortBy("harvestDate", true)
            .protect(ORDERS, "listingId")
            .beforeInsert(d -> { d.append("label", listingLabel(d)); return null; })
            .afterUpdate((old, nw) -> new HealthDAO(LISTINGS).update(
                old.getObjectId("_id"), new Document("label", listingLabel(nw))));

        orders = kit.add(ORDERS, "Orders", Arrays.asList(
            new Field("date", "Order date", "date", true),
            new Field("buyerName", "Buyer / restaurant", "text", true),
            new Field("buyerPhone", "Buyer phone", "text", true),
            new Field("buyerAddress", "Delivery address", "text", true),
            new Field("listingId", "Produce", "ref", true).ref(LISTINGS, "label"),
            new Field("qty", "Quantity ordered", "number", true),
            new Field("status", "Status", "combo", true).opts(
                "Pending", "Confirmed", "Dispatched", "Delivered", "Cancelled"),
            new Field("notes", "Notes", "text", false)),
            "date", "buyerName", "buyerPhone", "listingId", "qty", "total:Total", "status")
            .sortBy("date", true)
            .beforeInsert(this::prepareOrder)
            .afterInsert(o -> adjustListing(o, -CrudKit.num(o.get("qty"))))
            .beforeUpdate(this::checkOrderUpdate)
            .afterUpdate((old, nw) -> {
                if (!"Cancelled".equals(old.getString("status")) && "Cancelled".equals(nw.getString("status"))) {
                    adjustListing(old, CrudKit.num(old.get("qty")));
                }
            })
            .afterDelete(o -> {
                if (!"Cancelled".equals(o.getString("status"))) adjustListing(o, CrudKit.num(o.get("qty")));
            });

        farmers = kit.add(FARMERS, "Farmers", Arrays.asList(
            new Field("fullName", "Farmer name", "text", true),
            new Field("phone", "Phone", "text", true),
            new Field("village", "Village / location", "text", true),
            new Field("district", "District", "text", false),
            new Field("farmSize", "Farm size (acres)", "number", false),
            new Field("mainProduce", "Main produce", "text", false)),
            "fullName", "phone", "village", "district", "farmSize", "mainProduce")
            .sortBy("fullName", false)
            .protect(LISTINGS, "farmerId");

        expenses = kit.add(EXPENSES, "Farm Expenses", Arrays.asList(
            new Field("date", "Date", "date", true),
            new Field("category", "Category", "combo", true).opts(
                "Seeds", "Fertilizer", "Pesticides", "Labour", "Transport", "Vet / animal health", "Other"),
            new Field("amount", "Amount (UGX)", "number", true),
            new Field("description", "Description", "text", false)),
            "date", "category", "amount", "description")
            .sortBy("date", true);

        tabs.getTabs().addAll(kit.buildTabs());
        kit.refreshAll();
    }

    private String listingLabel(Document l) {
        Document f = new HealthDAO(FARMERS).getById(l.getObjectId("farmerId"));
        return l.getString("product") + " (" + (f == null ? "?" : f.getString("fullName")) + ")";
    }

    // Checks the stock, fills in the total and a readable label, before the order is saved
    private String prepareOrder(Document o) {
        Document l = new HealthDAO(LISTINGS).getById(o.getObjectId("listingId"));
        if (l == null) return "That produce listing no longer exists.";
        double qty = CrudKit.num(o.get("qty"));
        if (qty <= 0) return "Quantity must be more than zero.";
        double avail = CrudKit.num(l.get("qty"));
        if (qty > avail) return "Only " + CrudKit.fmt(avail) + " " + l.getString("unit") + " available.";
        o.append("total", qty * CrudKit.num(l.get("pricePerUnit")));
        o.append("label", o.getString("buyerName") + " - " + l.getString("product"));
        o.append("source", "Desktop");
        return null;
    }

    private String checkOrderUpdate(Document old, Document nw) {
        if (!old.getObjectId("listingId").equals(nw.getObjectId("listingId"))
                || CrudKit.num(old.get("qty")) != CrudKit.num(nw.get("qty"))) {
            return "Produce and quantity cannot be changed. Cancel this order and create a new one.";
        }
        if ("Cancelled".equals(old.getString("status")) && !"Cancelled".equals(nw.getString("status"))) {
            return "A cancelled order cannot be reopened. Create a new order.";
        }
        return null;
    }

    private void adjustListing(Document order, double change) {
        ObjectId id = order.getObjectId("listingId");
        if (id != null) new HealthDAO(LISTINGS).increment(id, "qty", change);
    }

    private void updateSummary() {
        double stockValue = 0, sold = 0, spent = 0;
        int pending = 0;
        for (Document l : listings.docs) stockValue += CrudKit.num(l.get("qty")) * CrudKit.num(l.get("pricePerUnit"));
        for (Document o : orders.docs) {
            if ("Pending".equals(o.getString("status"))) pending++;
            if ("Delivered".equals(o.getString("status"))) sold += CrudKit.num(o.get("total"));
        }
        for (Document e : expenses.docs) spent += CrudKit.num(e.get("amount"));
        lblFarmers.setText("Farmers: " + farmers.docs.size());
        lblListings.setText("Listings: " + listings.docs.size());
        lblPending.setText("Pending orders: " + pending);
        lblStockValue.setText(String.format("Produce in store: UGX %,.0f", stockValue));
        lblSold.setText(String.format("Delivered sales: UGX %,.0f", sold));
        lblExpenses.setText(String.format("Expenses: UGX %,.0f", spent));
    }

    @FXML
    private void goBackToHub(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/hub.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 680));
            stage.setTitle("Personal Life Management System");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
