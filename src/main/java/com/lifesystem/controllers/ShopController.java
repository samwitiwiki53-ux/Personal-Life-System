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
    private static final String SALES = "shop_sales";
    private static final String EXPENSES = "shop_expenses";

    private CrudKit kit;
    private Section suppliers, products, sales, expenses;

    @FXML
    public void initialize() {
        kit = new CrudKit(this::updateSummary);

        products = kit.add(PRODUCTS, "Products", Arrays.asList(
            new Field("name", "Product name", "text", true),
            new Field("category", "Category", "combo", false).opts(
                "Groceries", "Drinks", "Household", "Electronics",
                "Clothing", "Stationery", "Other"),
            new Field("supplierId", "Supplier (optional)", "ref", false).ref(SUPPLIERS, "name"),
            new Field("buyPrice", "Buying price (UGX)", "number", true),
            new Field("sellPrice", "Selling price (UGX)", "number", true),
            new Field("stock", "Stock in hand", "number", true),
            new Field("reorderLevel", "Reorder level", "number", false)),
            "name", "category", "supplierId", "buyPrice", "sellPrice", "stock", "reorderLevel")
            .sortBy("name", false)
            .protect(SALES, "productId");

        sales = kit.add(SALES, "Sales", Arrays.asList(
            new Field("productId", "Product", "ref", true).ref(PRODUCTS, "name"),
            new Field("date", "Sale date", "date", true),
            new Field("qty", "Quantity", "number", true),
            new Field("unitPrice", "Selling price each (UGX)", "number", true),
            new Field("customer", "Customer", "text", false),
            new Field("payment", "Payment", "combo", false).opts("Cash", "Mobile Money", "Credit")),
            "productId", "date", "qty", "unitPrice", "total:Total", "customer", "payment")
            .sortBy("date", true)
            .noUpdate()
            .beforeInsert(this::checkAndPrepareSale)
            .afterInsert(d -> adjustStock(d, -CrudKit.num(d.get("qty"))))
            .afterDelete(d -> adjustStock(d, CrudKit.num(d.get("qty"))));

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

        tabs.getTabs().addAll(kit.buildTabs());
        kit.refreshAll();
    }

    // Runs before a sale is saved: checks stock, fills in the total and the cost price
    private String checkAndPrepareSale(Document sale) {
        ObjectId pid = sale.getObjectId("productId");
        Document p = new HealthDAO(PRODUCTS).getById(pid);
        if (p == null) return "That product no longer exists.";
        double qty = CrudKit.num(sale.get("qty"));
        if (qty <= 0) return "Quantity must be more than zero.";
        double stock = CrudKit.num(p.get("stock"));
        if (qty > stock) return "Only " + CrudKit.fmt(stock) + " in stock for " + p.getString("name") + ".";
        sale.append("total", qty * CrudKit.num(sale.get("unitPrice")));
        sale.append("costPrice", CrudKit.num(p.get("buyPrice")));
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
            gross += CrudKit.num(s.get("qty")) * (CrudKit.num(s.get("unitPrice")) - CrudKit.num(s.get("costPrice")));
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