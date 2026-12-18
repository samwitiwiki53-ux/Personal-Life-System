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

public class ShopController {

    @FXML private TabPane tabs;
    @FXML private Label lblProducts, lblLow, lblStockValue, lblSales, lblProfit;

    private static final String SUPPLIERS = "shop_suppliers";
    private static final String PRODUCTS = "shop_products";
    private static final String UNITS = "shop_units";
    private static final String SALES = "shop_sales";
    private static final String EXPENSES = "shop_expenses";

    // suggestions only - the shopkeeper can still type anything else
    private static final String[] ITEMS = {
        "Sugar", "Salt", "Posho (maize flour)", "Rice", "Beans", "Cooking oil", "Blue Band / Margarine",
        "Wheat flour", "Tea leaves", "Coffee", "Milk (packet)", "Bread", "Eggs", "Spaghetti", "Macaroni",
        "Tomato paste", "Royco / Cubes", "Groundnuts", "Cassava flour", "Millet flour", "Pancakes mix",
        "Soda (Coca-Cola)", "Soda (Pepsi)", "Soda (Mirinda/Fanta)", "Drinking water", "Juice", "Energy drink",
        "Soap (bar)", "Soap (Geisha)", "Washing powder (Omo)", "Detergent (Magic)", "Jik / Bleach",
        "Toilet paper", "Tissue", "Toothpaste", "Toothbrush", "Body lotion", "Vaseline", "Sanitary pads",
        "Razor blades", "Matchbox", "Candles", "Charcoal", "Paraffin", "Cooking gas refill",
        "Sweets", "Biscuits", "Chewing gum", "Chips / Crisps", "Cigarettes", "Airtime (cards)",
        "Exercise book", "Pen", "Pencil", "Mathematical set", "Batteries", "Torch", "Phone charger",
        "Plastic basin", "Jerrycan", "Mosquito coil", "Insecticide spray", "Panadol / Painkillers"
    };

    private static final String[] STOCK_UNITS = {
        "Kg", "Piece", "Packet", "Bottle", "Crate", "Carton", "Tray", "Bar", "Sachet",
        "Roll", "Litre", "Dozen", "Sack / Bag", "Jerrycan", "Tin", "Box", "Pair"
    };

    private static final String[] SALE_UNITS = {
        "Kg", "Half kg", "Quarter kg", "100g", "Cup (kikombe)", "Tin (kikopo)", "Sack / Bag",
        "Piece", "Packet", "Full packet", "Sachet", "Bottle", "300ml bottle", "500ml bottle",
        "1 litre bottle", "1.5 litre bottle", "Crate", "Carton", "Tray", "Half tray", "Egg",
        "Bar (full)", "Piece of bar", "Roll", "Dozen", "Litre", "Half litre", "Jerrycan",
        "Sweet (1)", "Sweets (packet)", "Small pack (500)", "Big pack (1000)", "Pair", "Box", "Tin"
    };

    private CrudKit kit;
    private Section suppliers, products, units, sales, expenses;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        products = kit.add(PRODUCTS, "Products", Arrays.asList(
            new Field("name", "Product name (pick or type)", "ecombo", true).opts(ITEMS),
            new Field("category", "Category", "combo", false).opts(
                "Groceries", "Drinks", "Household", "Personal care", "Electronics",
                "Clothing", "Stationery", "Other"),
            new Field("stockUnit", "Stock is counted in (e.g. Kg, Crate, Piece)", "ecombo", true).opts(STOCK_UNITS),
            new Field("supplierId", "Supplier (optional)", "ref", false).ref(SUPPLIERS, "name"),
            new Field("buyPrice", "Buying price per stock unit (UGX)", "number", true),
            new Field("sellPrice", "Selling price per stock unit (UGX)", "number", false),
            new Field("stock", "Stock in hand", "number", true),
            new Field("reorderLevel", "Reorder level", "number", false)),
            "name", "category", "stockUnit", "buyPrice", "sellPrice", "stock", "reorderLevel")
            .sortBy("name", false)
            .protect(SALES, "productId")
            .protect(UNITS, "productId")
            .afterInsert(this::createDefaultUnit);

        units = kit.add(UNITS, "Selling Units", Arrays.asList(
            new Field("productId", "Product", "ref", true).ref(PRODUCTS, "name"),
            new Field("unitName", "Sold as (pick or type)", "ecombo", true).opts(SALE_UNITS),
            new Field("price", "Price for one (UGX)", "number", true),
            new Field("baseQty", "Stock used per one sold (e.g. 0.5 for half kg, 24 for a crate of 24)", "number", true)),
            "productName:Product", "unitName", "price", "baseQty:Stock used")
            .sortBy("productName", false)
            .protect(SALES, "unitId")
            .beforeInsert(this::prepareUnit)
            .beforeUpdate((old, d) -> prepareUnit(d));

        sales = kit.add(SALES, "Sales", Arrays.asList(
            new Field("unitId", "Product / sold as", "ref", true).ref(UNITS, "label"),
            new Field("date", "Sale date", "date", true),
            new Field("qty", "How many sold", "number", true),
            new Field("unitPrice", "Price each (leave empty to use the unit price)", "number", false),
            new Field("customer", "Customer", "text", false),
            new Field("payment", "Payment", "combo", false).opts("Cash", "Mobile Money", "Credit")),
            "productName:Product", "unitName:Sold as", "date", "qty", "unitPrice", "total:Total", "customer", "payment")
            .sortBy("date", true)
            .noUpdate()
            .beforeInsert(this::checkAndPrepareSale)
            .afterInsert(d -> adjustStock(d, -stockUsed(d)))
            .afterDelete(d -> adjustStock(d, stockUsed(d)));

        suppliers = kit.add(SUPPLIERS, "Suppliers", Arrays.asList(
            new Field("name", "Supplier name", "text", true),
            new Field("phone", "Phone", "text", false),
            new Field("address", "Address", "text", false),
            new Field("items", "Items supplied", "text", false)),
            "name", "phone", "address", "items")
            .sortBy("name", false)
            .protect(PRODUCTS, "supplierId");

        expenses = kit.add(EXPENSES, "Expenses", Arrays.asList(
            new Field("date", "Date", "date", true),
            new Field("category", "Category", "combo", true).opts(
                "Rent", "Salaries", "Electricity", "Transport",
                "Restocking", "Licenses", "Other"),
            new Field("amount", "Amount (UGX)", "number", true),
            new Field("description", "Description", "text", false)),
            "date", "category", "amount", "description")
            .sortBy("date", true);

        createMissingDefaultUnits();
        tabs.getTabs().addAll(kit.buildTabs());
        kit.refreshAll();
    }

    // ---------- selling units ----------
    private void createDefaultUnit(Document product) {
        // the product was just inserted: find it again to get its id
        for (Document p : new HealthDAO(PRODUCTS).getAll()) {
            if (product.getString("name").equals(p.getString("name"))
                    && new HealthDAO(UNITS).countWhere("productId", p.getObjectId("_id")) == 0) {
                makeDefaultUnit(p);
            }
        }
    }

    // products made before this upgrade get one starter unit so they can still be sold
    private void createMissingDefaultUnits() {
        HealthDAO unitDao = new HealthDAO(UNITS);
        for (Document p : new HealthDAO(PRODUCTS).getAll()) {
            if (unitDao.countWhere("productId", p.getObjectId("_id")) == 0) makeDefaultUnit(p);
        }
    }

    private void makeDefaultUnit(Document p) {
        String su = CrudKit.str(p.get("stockUnit"));
        String name = su.isEmpty() ? "Piece" : su;
        Document u = new Document("productId", p.getObjectId("_id"))
            .append("productName", p.getString("name"))
            .append("unitName", name)
            .append("price", CrudKit.num(p.get("sellPrice")))
            .append("baseQty", 1.0)
            .append("label", p.getString("name") + " - " + name);
        new HealthDAO(UNITS).insert(u);
    }

    private String prepareUnit(Document u) {
        Document p = new HealthDAO(PRODUCTS).getById(u.getObjectId("productId"));
        if (p == null) return "Please choose a product.";
        if (CrudKit.num(u.get("baseQty")) <= 0) return "Stock used must be more than zero.";
        String pn = p.getString("name");
        String un = u.getString("unitName");
        u.append("productName", pn);
        u.append("label", pn + " - " + un + " (UGX " + CrudKit.fmt(CrudKit.num(u.get("price"))) + ")");
        return null;
    }

    // ---------- sales ----------
    // stock removed by a sale (old sales saved before the upgrade used qty directly)
    private double stockUsed(Document sale) {
        return sale.containsKey("stockUsed") ? CrudKit.num(sale.get("stockUsed")) : CrudKit.num(sale.get("qty"));
    }

    private String checkAndPrepareSale(Document sale) {
        Document u = new HealthDAO(UNITS).getById(sale.getObjectId("unitId"));
        if (u == null) return "That selling unit no longer exists.";
        Document p = new HealthDAO(PRODUCTS).getById(u.getObjectId("productId"));
        if (p == null) return "That product no longer exists.";
        double qty = CrudKit.num(sale.get("qty"));
        if (qty <= 0) return "How many sold must be more than zero.";
        double base = CrudKit.num(u.get("baseQty"));
        double need = qty * base;
        double stock = CrudKit.num(p.get("stock"));
        if (need > stock + 1e-9) {
            String su = CrudKit.str(p.get("stockUnit"));
            return "Only " + CrudKit.fmt(stock) + " " + su + " in stock for " + p.getString("name") + ".";
        }
        double price = CrudKit.num(sale.get("unitPrice"));
        if (price <= 0) price = CrudKit.num(u.get("price"));
        if (price <= 0) return "Enter a price: this unit has no price set.";
        sale.put("unitPrice", price);
        sale.append("productId", p.getObjectId("_id"));
        sale.append("productName", p.getString("name"));
        sale.append("unitName", u.getString("unitName"));
        sale.append("stockUsed", need);
        sale.append("total", qty * price);
        sale.append("costTotal", need * CrudKit.num(p.get("buyPrice")));
        return null;
    }

    private void adjustStock(Document sale, double change) {
        ObjectId pid = sale.getObjectId("productId");
        if (pid != null) new HealthDAO(PRODUCTS).increment(pid, "stock", change);
    }

    private void updateSummary() {
        double stockValue = 0;
        int low = 0;
        for (Document p : products.docs) {
            double st = CrudKit.num(p.get("stock"));
            stockValue += st * CrudKit.num(p.get("buyPrice"));
            if (st <= CrudKit.num(p.get("reorderLevel"))) low++;
        }
        double revenue = 0, gross = 0, spent = 0;
        for (Document s : sales.docs) {
            revenue += CrudKit.num(s.get("total"));
            if (s.containsKey("costTotal")) {
                gross += CrudKit.num(s.get("total")) - CrudKit.num(s.get("costTotal"));
            } else {
                gross += CrudKit.num(s.get("qty")) * (CrudKit.num(s.get("unitPrice")) - CrudKit.num(s.get("costPrice")));
            }
        }
        for (Document e : expenses.docs) spent += CrudKit.num(e.get("amount"));

        lblProducts.setText("Products: " + products.docs.size());
        lblLow.setText("Low stock: " + low);
        lblStockValue.setText(String.format("Stock value: UGX %,.0f", stockValue));
        lblSales.setText(String.format("Sales: UGX %,.0f", revenue));
        lblProfit.setText(String.format("Net profit: UGX %,.0f", gross - spent));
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
