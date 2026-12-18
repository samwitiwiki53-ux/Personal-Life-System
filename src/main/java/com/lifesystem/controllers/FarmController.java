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
    @FXML private Label lblAnimals, lblBirds, lblLivestockSales;

    static final String FARMERS = "farm_farmers";
    static final String LISTINGS = "farm_listings";
    static final String ORDERS = "farm_orders";
    static final String EXPENSES = "farm_expenses";
    static final String ANIMALS = "farm_animals";
    static final String EVENTS = "farm_animal_events";
    static final String PRODUCTION = "farm_production";
    static final String CROPS = "farm_crops";

    // suggestions only - anything else can be typed
    private static final String[] SPECIES = {
        "Cattle (dairy)", "Cattle (beef)", "Local cattle", "Goats", "Sheep", "Pigs", "Rabbits",
        "Chickens (layers)", "Chickens (broilers)", "Chickens (local)", "Ducks", "Turkeys", "Geese",
        "Guinea fowl", "Fish (tilapia)", "Fish (catfish)", "Bee hives", "Donkeys", "Dogs", "Cats"
    };
    private static final String[] PRODUCE = {
        "Matooke", "Maize", "Beans", "Tomatoes", "Irish potatoes", "Sweet potatoes", "Cassava", "Cabbage",
        "Onions", "Carrots", "Groundnuts", "Rice", "Millet", "Sorghum", "Coffee", "Bananas (sweet)",
        "Pineapples", "Passion fruits", "Avocado", "Mangoes", "Eggs", "Milk", "Honey", "Live chicken",
        "Goat", "Pig", "Cow", "Fish", "Other"
    };
    private static final String[] UNITS = {
        "kg", "bag", "sack (100kg)", "bunch", "crate", "tray (30 eggs)", "egg", "litre", "jerrycan (20L)",
        "basket", "bucket", "tin (kikopo)", "heap", "head", "dozen", "piece", "tonne"
    };
    private static final String[] CROP_NAMES = {
        "Matooke", "Maize", "Beans", "Cassava", "Sweet potatoes", "Irish potatoes", "Tomatoes", "Cabbage",
        "Onions", "Groundnuts", "Rice", "Coffee", "Bananas (sweet)", "Pineapples", "Passion fruits",
        "Sugarcane", "Sunflower", "Soya beans", "Vegetables", "Pasture / napier grass"
    };

    private CrudKit kit;
    private Section farmers, listings, orders, animals, events, production, crops, expenses;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        listings = kit.add(LISTINGS, "Produce Listings", Arrays.asList(
            new Field("farmerId", "Farmer", "ref", true).ref(FARMERS, "fullName"),
            new Field("product", "Product (pick or type)", "ecombo", true).opts(PRODUCE),
            new Field("qty", "Quantity available", "number", true),
            new Field("unit", "Sold in (unit)", "ecombo", true).opts(UNITS),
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

        animals = kit.add(ANIMALS, "Livestock & Birds", Arrays.asList(
            new Field("category", "Type", "combo", true).opts("Animal", "Bird", "Fish", "Other"),
            new Field("species", "Species (pick or type)", "ecombo", true).opts(SPECIES),
            new Field("group", "Name / group (e.g. Layers House 1, Cow Nakato)", "text", true),
            new Field("count", "Number now on the farm", "number", true),
            new Field("purpose", "Kept for", "combo", false).opts(
                "Milk", "Meat", "Eggs", "Breeding", "Draught / work", "Honey", "Pets / guard", "Mixed"),
            new Field("stage", "Age group", "combo", false).opts("Adults", "Young (calves, kids, chicks)", "Mixed"),
            new Field("pen", "Pen / house / location", "text", false),
            new Field("acquired", "Date acquired", "date", false),
            new Field("notes", "Notes", "text", false)),
            "group", "species", "category", "count", "purpose", "stage", "pen")
            .sortBy("group", false)
            .protect(EVENTS, "animalId")
            .protect(PRODUCTION, "animalId")
            .beforeInsert(d -> { d.append("label", animalLabel(d)); return null; })
            .afterUpdate((old, nw) -> new HealthDAO(ANIMALS).update(
                old.getObjectId("_id"), new Document("label", animalLabel(nw))));

        events = kit.add(EVENTS, "Livestock Events", Arrays.asList(
            new Field("animalId", "Animals / birds", "ref", true).ref(ANIMALS, "label"),
            new Field("date", "Date", "date", true),
            new Field("event", "What happened", "combo", true).opts(
                "Bought", "Born / hatched", "Sold", "Died", "Slaughtered", "Lost / stolen",
                "Vaccinated", "Treated (sick)", "Dewormed / sprayed", "Weighed", "Other"),
            new Field("count", "How many", "number", true),
            new Field("amount", "Money involved (UGX, optional)", "number", false),
            new Field("notes", "Notes (disease, drug, buyer...)", "text", false)),
            "animalId", "date", "event", "count:How many", "amount", "notes")
            .sortBy("date", true)
            .noUpdate()
            .beforeInsert(this::checkEvent)
            .afterInsert(e -> adjustAnimals(e, countChange(e)))
            .afterDelete(e -> adjustAnimals(e, -countChange(e)));

        production = kit.add(PRODUCTION, "Production", Arrays.asList(
            new Field("date", "Date", "date", true),
            new Field("animalId", "From (optional)", "ref", false).ref(ANIMALS, "label"),
            new Field("product", "Product (pick or type)", "ecombo", true).opts(
                "Eggs", "Milk", "Honey", "Meat", "Manure", "Wool / hides", "Fish", "Other"),
            new Field("qty", "Quantity", "number", true),
            new Field("unit", "Unit", "ecombo", true).opts(UNITS),
            new Field("notes", "Notes", "text", false)),
            "date", "animalId", "product", "qty", "unit", "notes")
            .sortBy("date", true);

        crops = kit.add(CROPS, "Crops & Gardens", Arrays.asList(
            new Field("crop", "Crop (pick or type)", "ecombo", true).opts(CROP_NAMES),
            new Field("plot", "Garden / plot name", "text", true),
            new Field("acres", "Size (acres)", "number", false),
            new Field("planted", "Planting date", "date", false),
            new Field("expectedHarvest", "Expected harvest", "date", false),
            new Field("status", "Status", "combo", true).opts("Planned", "Planted", "Growing", "Harvested", "Failed"),
            new Field("notes", "Notes", "text", false)),
            "crop", "plot", "acres", "planted", "expectedHarvest", "status")
            .sortBy("planted", true);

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
            new Field("category", "Category", "ecombo", true).opts(
                "Seeds", "Fertilizer", "Pesticides", "Animal feed", "Vet / drugs / vaccines", "Labour",
                "Transport", "Water", "Land rent", "Equipment / tools", "Other"),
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

    private String animalLabel(Document a) {
        return a.getString("species") + " - " + a.getString("group");
    }

    // ---------- livestock events ----------
    private static boolean adds(String e) { return "Bought".equals(e) || "Born / hatched".equals(e); }
    private static boolean removes(String e) {
        return "Sold".equals(e) || "Died".equals(e) || "Slaughtered".equals(e) || "Lost / stolen".equals(e);
    }

    private double countChange(Document ev) {
        String e = ev.getString("event");
        double n = CrudKit.num(ev.get("count"));
        return adds(e) ? n : removes(e) ? -n : 0;
    }

    private String checkEvent(Document ev) {
        Document a = new HealthDAO(ANIMALS).getById(ev.getObjectId("animalId"));
        if (a == null) return "Those animals no longer exist in the list.";
        double n = CrudKit.num(ev.get("count"));
        if (n <= 0) return "How many must be more than zero.";
        double have = CrudKit.num(a.get("count"));
        if (removes(ev.getString("event")) && n > have + 1e-9) {
            return "Only " + CrudKit.fmt(have) + " in " + a.getString("group") + " - you cannot remove " + CrudKit.fmt(n) + ".";
        }
        return null;
    }

    private void adjustAnimals(Document ev, double change) {
        ObjectId id = ev.getObjectId("animalId");
        if (id != null && change != 0) new HealthDAO(ANIMALS).increment(id, "count", change);
    }

    // ---------- orders ----------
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
        double stockValue = 0, sold = 0, spent = 0, livestockSales = 0;
        double animalCount = 0, birdCount = 0;
        int pending = 0;
        for (Document l : listings.docs) stockValue += CrudKit.num(l.get("qty")) * CrudKit.num(l.get("pricePerUnit"));
        for (Document o : orders.docs) {
            if ("Pending".equals(o.getString("status"))) pending++;
            if ("Delivered".equals(o.getString("status"))) sold += CrudKit.num(o.get("total"));
        }
        for (Document e : expenses.docs) spent += CrudKit.num(e.get("amount"));
        for (Document a : animals.docs) {
            if ("Animal".equals(a.getString("category"))) animalCount += CrudKit.num(a.get("count"));
            if ("Bird".equals(a.getString("category"))) birdCount += CrudKit.num(a.get("count"));
        }
        for (Document ev : events.docs) {
            if ("Sold".equals(ev.getString("event"))) livestockSales += CrudKit.num(ev.get("amount"));
        }
        lblFarmers.setText("Farmers: " + farmers.docs.size());
        lblListings.setText("Listings: " + listings.docs.size());
        lblPending.setText("Pending orders: " + pending);
        lblStockValue.setText(String.format("Produce in store: UGX %,.0f", stockValue));
        lblSold.setText(String.format("Delivered sales: UGX %,.0f", sold));
        lblExpenses.setText(String.format("Expenses: UGX %,.0f", spent));
        lblAnimals.setText("Animals: " + CrudKit.fmt(animalCount));
        lblBirds.setText("Birds: " + CrudKit.fmt(birdCount));
        lblLivestockSales.setText(String.format("Livestock sales: UGX %,.0f", livestockSales));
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
