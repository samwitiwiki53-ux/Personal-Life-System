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

import java.time.LocalDate;
import java.util.Arrays;

public class VehicleController {

    @FXML private TabPane tabs;
    @FXML private Label lblOpen, lblAvailable, lblVehicles, lblDelivered, lblEarned, lblMaint, lblFuel, lblAlerts;

    static final String DRIVERS = "vehicle_drivers";
    static final String VEHICLES = "vehicle_vehicles";
    static final String MAINT = "vehicle_maintenance";
    static final String JOBS = "vehicle_jobs";
    static final String FUEL = "vehicle_fuel";

    private static final String[] VEHICLE_TYPES = {
        "Boda boda", "Tuk-tuk", "Taxi (saloon)", "Minibus (taxi)", "Pickup", "Canter", "Truck (Fuso)",
        "Lorry / trailer", "Van", "Tractor", "Bicycle", "Wheelbarrow / push cart"
    };
    private static final String[] CARGO = {
        "Matooke (bunches)", "Maize (bags)", "Beans (sacks)", "Tomatoes (crates)", "Eggs (trays)",
        "Milk (jerrycans)", "Live goats", "Live cattle", "Chickens (crates)", "Fruits", "Vegetables",
        "Charcoal (bags)", "Firewood", "Building materials", "Furniture", "Shop goods", "Passengers", "Other"
    };
    private static final String[] LOAD_UNITS = {
        "Bags", "Sacks", "Bunches", "Crates", "Trays", "Jerrycans", "Pieces", "Heads (animals)", "Kg", "Tonnes", "Passengers"
    };
    private static final String[] MAINT_TYPES = {
        "Service", "Oil change", "Repair", "Tyres", "Battery", "Brake pads", "Wash", "Insurance",
        "Permit / licence", "Parking", "Fine", "Other"
    };

    private CrudKit kit;
    private Section jobs, drivers, vehicles, maint, fuel;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        jobs = kit.add(JOBS, "Delivery Jobs", Arrays.asList(
            new Field("date", "Job date", "date", true),
            new Field("orderId", "Linked order (optional)", "ref", false).ref(FarmController.ORDERS, "label"),
            new Field("cargo", "Cargo (pick or type)", "ecombo", true).opts(CARGO),
            new Field("loadQty", "How many (bags, crates...)", "number", false),
            new Field("loadUnit", "Counted in", "ecombo", false).opts(LOAD_UNITS),
            new Field("weightKg", "Weight (kg, optional)", "number", false),
            new Field("pickup", "Pickup (e.g. farm / garden)", "text", true),
            new Field("dropoff", "Drop-off (e.g. restaurant in town)", "text", true),
            new Field("fee", "Fee offered (UGX)", "number", true),
            new Field("tripCost", "Trip costs - fuel, parking (UGX)", "number", false),
            new Field("driverId", "Transporter", "ref", false).ref(DRIVERS, "fullName"),
            new Field("status", "Status", "combo", true).opts(
                "Open", "Assigned", "In transit", "Delivered", "Cancelled")),
            "date", "cargo", "loadQty:How many", "loadUnit", "pickup", "dropoff", "fee", "driverId", "status")
            .sortBy("date", true)
            .beforeInsert(j -> checkJob(null, j))
            .afterInsert(this::syncJob)
            .beforeUpdate(this::checkJob)
            .afterUpdate((old, nw) -> {
                ObjectId oldDriver = old.getObjectId("driverId");
                if (oldDriver != null && !oldDriver.equals(nw.getObjectId("driverId"))) {
                    setDriverStatus(oldDriver, "Available");
                }
                syncJob(nw);
            })
            .afterDelete(j -> {
                String st = j.getString("status");
                if (j.getObjectId("driverId") != null && ("Assigned".equals(st) || "In transit".equals(st))) {
                    setDriverStatus(j.getObjectId("driverId"), "Available");
                }
            });

        drivers = kit.add(DRIVERS, "Transporters", Arrays.asList(
            new Field("fullName", "Transporter / driver name", "text", true),
            new Field("phone", "Phone", "text", true),
            new Field("stage", "Base (taxi park / stage)", "text", true),
            new Field("licenseNo", "Driving permit no.", "text", false),
            new Field("status", "Status", "combo", true).opts("Available", "On a job", "Off duty")),
            "fullName", "phone", "stage", "licenseNo", "status")
            .sortBy("fullName", false)
            .protect(JOBS, "driverId")
            .protect(VEHICLES, "driverId");

        vehicles = kit.add(VEHICLES, "Vehicles", Arrays.asList(
            new Field("plate", "Number plate", "text", true),
            new Field("type", "Type (pick or type)", "ecombo", true).opts(VEHICLE_TYPES),
            new Field("capacityKg", "Capacity (kg)", "number", false),
            new Field("fuelType", "Fuel", "combo", false).opts("Petrol", "Diesel", "Electric", "None"),
            new Field("odometer", "Odometer now (km)", "number", false),
            new Field("driverId", "Usual driver", "ref", false).ref(DRIVERS, "fullName"),
            new Field("condition", "Condition", "combo", true).opts("Good", "Needs service", "In garage"),
            new Field("insuranceExpiry", "Insurance expires", "date", false)),
            "plate", "type", "fuelType", "odometer", "driverId", "condition", "insuranceExpiry")
            .sortBy("plate", false)
            .protect(MAINT, "vehicleId")
            .protect(FUEL, "vehicleId");

        maint = kit.add(MAINT, "Maintenance", Arrays.asList(
            new Field("vehicleId", "Vehicle", "ref", true).ref(VEHICLES, "plate"),
            new Field("date", "Date", "date", true),
            new Field("type", "Type (pick or type)", "ecombo", true).opts(MAINT_TYPES),
            new Field("cost", "Cost (UGX)", "number", true),
            new Field("description", "Description", "text", false),
            new Field("nextService", "Next service due", "date", false)),
            "vehicleId", "date", "type", "cost", "description", "nextService")
            .sortBy("date", true);

        fuel = kit.add(FUEL, "Fuel Log", Arrays.asList(
            new Field("vehicleId", "Vehicle", "ref", true).ref(VEHICLES, "plate"),
            new Field("date", "Date", "date", true),
            new Field("litres", "Litres", "number", true),
            new Field("pricePerLitre", "Price per litre (UGX)", "number", true),
            new Field("odometer", "Odometer reading (km, optional)", "number", false),
            new Field("station", "Station", "text", false)),
            "vehicleId", "date", "litres", "pricePerLitre", "total:Total", "odometer", "station")
            .sortBy("date", true)
            .noUpdate()
            .beforeInsert(f -> {
                double l = CrudKit.num(f.get("litres"));
                if (l <= 0) return "Litres must be more than zero.";
                f.append("total", l * CrudKit.num(f.get("pricePerLitre")));
                return null;
            })
            .afterInsert(f -> {
                double odo = CrudKit.num(f.get("odometer"));
                ObjectId vid = f.getObjectId("vehicleId");
                Document v = vid == null ? null : new HealthDAO(VEHICLES).getById(vid);
                if (v != null && odo > CrudKit.num(v.get("odometer"))) {
                    new HealthDAO(VEHICLES).update(vid, new Document("odometer", odo));
                }
            });

        tabs.getTabs().addAll(kit.buildTabs());
        kit.refreshAll();
    }

    // Rules for a delivery job. 'old' is null when the job is new.
    private String checkJob(Document old, Document j) {
        String st = j.getString("status");
        ObjectId drv = j.getObjectId("driverId");
        boolean needsDriver = st.equals("Assigned") || st.equals("In transit") || st.equals("Delivered");
        if (needsDriver && drv == null) return "Choose a transporter for a job that is " + st + ".";
        if (st.equals("Open") && drv != null) return "An Open job has no transporter yet. Set the status to Assigned.";
        if (drv != null && (st.equals("Assigned") || st.equals("In transit"))) {
            boolean unchanged = old != null && drv.equals(old.getObjectId("driverId"));
            Document d = new HealthDAO(DRIVERS).getById(drv);
            if (!unchanged && d != null) {
                if ("On a job".equals(d.getString("status"))) return d.getString("fullName") + " is already on another job.";
                if ("Off duty".equals(d.getString("status"))) return d.getString("fullName") + " is off duty.";
            }
        }
        return null;
    }

    // Keeps the transporter's status and the linked order's status in step with the job
    private void syncJob(Document j) {
        String st = j.getString("status");
        ObjectId drv = j.getObjectId("driverId");
        ObjectId order = j.getObjectId("orderId");
        if (drv != null) {
            boolean active = st.equals("Assigned") || st.equals("In transit");
            setDriverStatus(drv, active ? "On a job" : "Available");
        }
        if (order != null) {
            String os = null;
            if (st.equals("Assigned") || st.equals("In transit")) os = "Dispatched";
            if (st.equals("Delivered")) os = "Delivered";
            if (os != null) new HealthDAO(FarmController.ORDERS).update(order, new Document("status", os));
        }
    }

    private void setDriverStatus(ObjectId id, String status) {
        new HealthDAO(DRIVERS).update(id, new Document("status", status));
    }

    private void updateSummary() {
        int open = 0, delivered = 0, available = 0, alerts = 0;
        double earned = 0, tripCosts = 0, maintCost = 0, fuelCost = 0;
        LocalDate today = LocalDate.now();
        for (Document j : jobs.docs) {
            if ("Open".equals(j.getString("status"))) open++;
            if ("Delivered".equals(j.getString("status"))) {
                delivered++;
                earned += CrudKit.num(j.get("fee"));
                tripCosts += CrudKit.num(j.get("tripCost"));
            }
        }
        for (Document d : drivers.docs) if ("Available".equals(d.getString("status"))) available++;
        for (Document m : maint.docs) {
            maintCost += CrudKit.num(m.get("cost"));
        }
        for (Document f : fuel.docs) fuelCost += CrudKit.num(f.get("total"));
        for (Document v : vehicles.docs) {
            if (soon(v.getString("insuranceExpiry"), today, 30)) alerts++;
        }
        // latest service date per vehicle decides whether a service is due
        java.util.Map<ObjectId, String> next = new java.util.HashMap<>();
        java.util.Map<ObjectId, String> latest = new java.util.HashMap<>();
        for (Document m : maint.docs) {
            ObjectId vid = m.getObjectId("vehicleId");
            String d = CrudKit.str(m.get("date"));
            if (vid != null && !CrudKit.str(m.get("nextService")).isEmpty()
                    && d.compareTo(latest.getOrDefault(vid, "")) >= 0) {
                latest.put(vid, d);
                next.put(vid, m.getString("nextService"));
            }
        }
        for (String due : next.values()) if (soon(due, today, 14)) alerts++;

        lblOpen.setText("Open jobs: " + open);
        lblAvailable.setText("Available transporters: " + available);
        lblVehicles.setText("Vehicles: " + vehicles.docs.size());
        lblDelivered.setText("Jobs delivered: " + delivered);
        lblEarned.setText(String.format("Net transport income: UGX %,.0f", earned - tripCosts));
        lblMaint.setText(String.format("Maintenance: UGX %,.0f", maintCost));
        lblFuel.setText(String.format("Fuel: UGX %,.0f", fuelCost));
        lblAlerts.setText("Due / expiring soon: " + alerts);
    }

    // true when the date is already past or falls within the next 'days' days
    private static boolean soon(String date, LocalDate today, int days) {
        if (date == null || date.isEmpty()) return false;
        try {
            return !LocalDate.parse(date).isAfter(today.plusDays(days));
        } catch (Exception e) {
            return false;
        }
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
