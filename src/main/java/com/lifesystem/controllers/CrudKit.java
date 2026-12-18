package com.lifesystem.controllers;

import com.lifesystem.database.HealthDAO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/** Reusable tabs of "table + form" screens used by the Shop, Vehicle and Farm modules. */
@SuppressWarnings({"unchecked", "rawtypes"})
public class CrudKit {

    // ---------- field description ----------
    public static class Field {
        final String key, label, type;   // type: text, number, date, combo, ref, auto
        final boolean required;
        List<String> options = new ArrayList<>();
        String ref, refKey = "name";

        public Field(String key, String label, String type, boolean required) {
            this.key = key; this.label = label; this.type = type; this.required = required;
        }
        public Field opts(String... o) { options = Arrays.asList(o); return this; }
        public Field ref(String collection, String displayKey) {
            ref = collection; refKey = displayKey; return this;
        }
    }

    public static String str(Object o) { return o == null ? "" : o.toString(); }
    public static double num(Object o) { return o instanceof Number ? ((Number) o).doubleValue() : 0; }
    static String fmt(double x) {
        return x == Math.rint(x) ? String.format("%,.0f", x) : String.format("%,.2f", x);
    }

    private final Map<String, List<Document>> refData = new HashMap<>();
    private final Map<String, Map<ObjectId, Document>> refIndex = new HashMap<>();
    private final Map<String, String> refKeys = new HashMap<>();
    private final List<Section> sections = new ArrayList<>();
    private final Runnable onRefresh;

    public CrudKit(Runnable onRefresh) { this.onRefresh = onRefresh; }

    public Section add(String collection, String title, List<Field> fields, String... columns) {
        Section s = new Section(collection, title, fields, columns);
        sections.add(s);
        for (Field f : fields) if (f.type.equals("ref")) refKeys.put(f.ref, f.refKey);
        return s;
    }

    public List<Tab> buildTabs() {
        List<Tab> tabs = new ArrayList<>();
        for (Section s : sections) tabs.add(s.buildTab());
        return tabs;
    }

    public void refreshAll() {
        for (Map.Entry<String, String> e : refKeys.entrySet()) {
            List<Document> list = new HealthDAO(e.getKey()).getAll();
            String key = e.getValue();
            list.sort(Comparator.comparing(d -> str(d.get(key))));
            refData.put(e.getKey(), list);
            Map<ObjectId, Document> idx = new HashMap<>();
            for (Document d : list) idx.put(d.getObjectId("_id"), d);
            refIndex.put(e.getKey(), idx);
        }
        for (Section s : sections) s.reload();
        if (onRefresh != null) onRefresh.run();
    }

    private String display(Document d, Field f) {
        Object v = d.get(f.key);
        if (v == null) return "";
        if (f.type.equals("ref")) {
            Map<ObjectId, Document> idx = refIndex.get(f.ref);
            Document r = idx == null ? null : idx.get(v);
            return r == null ? "-" : str(r.get(f.refKey));
        }
        if (f.type.equals("number") || (f.type.equals("auto") && v instanceof Number)) {
            return fmt(num(v));
        }
        return v.toString();
    }

    // ---------- one tab = table + form ----------
    public class Section {
        final String collection, title;
        final List<Field> fields;
        final String[] columns;
        final HealthDAO dao;
        final TableView<Document> table = new TableView<>();
        final Map<String, Control> inputs = new LinkedHashMap<>();
        final Label error = new Label();
        final List<String[]> protects = new ArrayList<>();
        public List<Document> docs = new ArrayList<>();
        String sortKey; boolean desc, noUpdate;
        Function<Document, String> beforeInsert;
        Consumer<Document> afterInsert, afterDelete;
        BiFunction<Document, Document, String> beforeUpdate;
        BiConsumer<Document, Document> afterUpdate;

        Section(String collection, String title, List<Field> fields, String... columns) {
            this.collection = collection; this.title = title;
            this.fields = fields; this.columns = columns;
            this.dao = new HealthDAO(collection);
        }

        public Section sortBy(String key, boolean descending) { sortKey = key; desc = descending; return this; }
        /** Block deleting a record while records in childCollection still point to it via childField. */
        public Section protect(String childCollection, String childField) {
            protects.add(new String[]{childCollection, childField}); return this;
        }
        public Section noUpdate() { noUpdate = true; return this; }
        public Section beforeInsert(Function<Document, String> f) { beforeInsert = f; return this; }
        public Section afterInsert(Consumer<Document> c) { afterInsert = c; return this; }
        public Section afterDelete(Consumer<Document> c) { afterDelete = c; return this; }
        public Section beforeUpdate(BiFunction<Document, Document, String> f) { beforeUpdate = f; return this; }
        public Section afterUpdate(BiConsumer<Document, Document> c) { afterUpdate = c; return this; }

        Field find(String key) {
            for (Field f : fields) if (f.key.equals(key)) return f;
            return null;
        }

        Tab buildTab() {
            for (String spec : columns) {
                String key = spec.contains(":") ? spec.split(":")[0] : spec;
                Field found = find(key);
                final Field f = found != null ? found
                    : new Field(key, spec.contains(":") ? spec.split(":")[1] : key, "auto", false);
                TableColumn<Document, String> col = new TableColumn<>(f.label);
                col.setCellValueFactory(c -> new SimpleStringProperty(display(c.getValue(), f)));
                col.setPrefWidth(Math.max(110, f.label.length() * 9 + 34));
                table.getColumns().add(col);
            }
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            table.getSelectionModel().selectedItemProperty().addListener((o, a, d) -> {
                if (d != null) fill(d);
            });

            VBox form = new VBox(6);
            form.setPadding(new Insets(15, 15, 8, 15));
            form.setStyle("-fx-background-color: white;");
            Label head = new Label(title + " - details");
            head.getStyleClass().add("form-heading");
            form.getChildren().add(head);
            for (Field f : fields) {
                Control c = makeControl(f);
                inputs.put(f.key, c);
                Label l = new Label(f.label + (f.required ? " *" : ""));
                l.getStyleClass().add("form-label");
                form.getChildren().addAll(l, c);
            }
            error.getStyleClass().add("form-error");
            error.setWrapText(true);

            Button save = new Button("Save New");
            save.getStyleClass().add("btn-solid");
            save.setOnAction(e -> save());
            Button delete = new Button("Delete");
            delete.getStyleClass().add("btn-danger");
            delete.setOnAction(e -> delete());
            Button clear = new Button("Clear");
            clear.setOnAction(e -> clear());
            FlowPane buttons = new FlowPane(8, 8);
            buttons.getChildren().add(save);
            if (!noUpdate) {
                Button update = new Button("Update");
                update.setOnAction(e -> update());
                buttons.getChildren().add(update);
            }
            buttons.getChildren().addAll(delete, clear);

            ScrollPane sp = new ScrollPane(form);
            sp.setFitToWidth(true);
            sp.setStyle("-fx-background-color: white;");
            VBox.setVgrow(sp, Priority.ALWAYS);

            VBox footer = new VBox(6, error, buttons);
            footer.getStyleClass().add("form-footer");

            VBox right = new VBox(sp, footer);
            right.setPrefWidth(330);
            right.setMinWidth(330);

            BorderPane bp = new BorderPane();
            BorderPane.setMargin(table, new Insets(10, 5, 10, 15));
            bp.setCenter(table);
            bp.setRight(right);
            return new Tab(title, bp);
        }

        Control makeControl(Field f) {
            Control c;
            switch (f.type) {
                case "date":
                    c = new DatePicker();
                    break;
                case "combo":
                case "ecombo":
                    ComboBox<String> cb = new ComboBox<>();
                    cb.getItems().addAll(f.options);
                    if (f.type.equals("ecombo")) cb.setEditable(true);
                    c = cb;
                    break;
                case "ref":
                    ComboBox<Document> rc = new ComboBox<>();
                    rc.setConverter(new StringConverter<Document>() {
                        public String toString(Document d) { return d == null ? "" : str(d.get(f.refKey)); }
                        public Document fromString(String s) { return null; }
                    });
                    c = rc;
                    break;
                default:
                    c = new TextField();
            }
            c.setMaxWidth(Double.MAX_VALUE);
            return c;
        }

        void reload() {
            docs = dao.getAll();
            if (sortKey != null) {
                Comparator<Document> cmp = Comparator.comparing(d -> str(d.get(sortKey)));
                docs.sort(desc ? cmp.reversed() : cmp);
            }
            table.setItems(FXCollections.observableArrayList(docs));
            table.refresh();
            for (Field f : fields) {
                if (f.type.equals("ref")) {
                    ComboBox<Document> cb = (ComboBox<Document>) inputs.get(f.key);
                    cb.getItems().setAll(refData.getOrDefault(f.ref, new ArrayList<>()));
                }
            }
        }

        void fill(Document d) {
            error.setText("");
            for (Field f : fields) {
                Control c = inputs.get(f.key);
                Object v = d.get(f.key);
                switch (f.type) {
                    case "date":
                        String ds = str(v);
                        ((DatePicker) c).setValue(ds.isEmpty() ? null : LocalDate.parse(ds));
                        break;
                    case "combo":
                        ((ComboBox<String>) c).setValue(str(v).isEmpty() ? null : v.toString());
                        break;
                    case "ecombo":
                        ((ComboBox<String>) c).setValue(str(v).isEmpty() ? null : v.toString());
                        ((ComboBox<String>) c).getEditor().setText(str(v));
                        break;
                    case "ref":
                        ComboBox<Document> rc = (ComboBox<Document>) c;
                        rc.setValue(null);
                        for (Document item : rc.getItems()) {
                            if (item.getObjectId("_id").equals(v)) rc.setValue(item);
                        }
                        break;
                    case "number":
                        double x = num(v);
                        ((TextField) c).setText(x == Math.rint(x) ? String.valueOf((long) x) : String.valueOf(x));
                        break;
                    default:
                        ((TextField) c).setText(str(v));
                }
            }
        }

        Document read() {
            error.setText("");
            Document doc = new Document();
            for (Field f : fields) {
                Control c = inputs.get(f.key);
                switch (f.type) {
                    case "date": {
                        LocalDate v = ((DatePicker) c).getValue();
                        if (v == null && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, v == null ? "" : v.toString());
                        break;
                    }
                    case "combo": {
                        String v = ((ComboBox<String>) c).getValue();
                        if (v == null && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, v == null ? "" : v);
                        break;
                    }
                    case "ecombo": {
                        String v = ((ComboBox<String>) c).getEditor().getText().trim();
                        if (v.isEmpty() && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, v);
                        break;
                    }
                    case "ref": {
                        Document v = ((ComboBox<Document>) c).getValue();
                        if (v == null && f.required) return fail("Please choose: " + f.label + ".");
                        doc.append(f.key, v == null ? null : v.getObjectId("_id"));
                        break;
                    }
                    case "number": {
                        String t = ((TextField) c).getText().trim();
                        double v = 0;
                        if (t.isEmpty() && f.required) return fail(f.label + " is required.");
                        if (!t.isEmpty()) {
                            try { v = Double.parseDouble(t); }
                            catch (NumberFormatException e) { return fail(f.label + " must be a number."); }
                            if (v < 0) return fail(f.label + " cannot be negative.");
                        }
                        doc.append(f.key, v);
                        break;
                    }
                    default: {
                        String t = ((TextField) c).getText().trim();
                        if (t.isEmpty() && f.required) return fail(f.label + " is required.");
                        doc.append(f.key, t);
                    }
                }
            }
            return doc;
        }

        Document fail(String msg) { error.setText(msg); return null; }

        void save() {
            Document d = read();
            if (d == null) return;
            if (beforeInsert != null) {
                String err = beforeInsert.apply(d);
                if (err != null) { error.setText(err); return; }
            }
            dao.insert(d);
            if (afterInsert != null) afterInsert.accept(d);
            clear();
            refreshAll();
        }

        void update() {
            Document sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { error.setText("Select a row in the table first."); return; }
            Document d = read();
            if (d == null) return;
            if (beforeUpdate != null) {
                String err = beforeUpdate.apply(sel, d);
                if (err != null) { error.setText(err); return; }
            }
            dao.update(sel.getObjectId("_id"), d);
            if (afterUpdate != null) afterUpdate.accept(sel, d);
            clear();
            refreshAll();
        }

        void delete() {
            Document sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { error.setText("Select a row in the table first."); return; }
            ObjectId id = sel.getObjectId("_id");
            long n = 0;
            for (String[] p : protects) n += new HealthDAO(p[0]).countWhere(p[1], id);
            if (n > 0) {
                error.setText("Cannot delete: " + n + " other record(s) still refer to this one. Delete those first.");
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this record?");
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(r -> {
                if (r == ButtonType.OK) {
                    dao.delete(id);
                    if (afterDelete != null) afterDelete.accept(sel);
                    clear();
                    refreshAll();
                }
            });
        }

        void clear() {
            for (Control c : inputs.values()) {
                if (c instanceof TextField) ((TextField) c).clear();
                else if (c instanceof DatePicker) ((DatePicker) c).setValue(null);
                else if (c instanceof ComboBox) {
                    ((ComboBox) c).setValue(null);
                    if (((ComboBox) c).isEditable()) ((ComboBox) c).getEditor().clear();
                }
            }
            error.setText("");
            table.getSelectionModel().clearSelection();
        }
    }
}
