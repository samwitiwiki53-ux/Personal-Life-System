# Personal Life Management System

A desktop application that brings the everyday records of a person's life and small businesses into one place. After logging in, the user opens one of seven modules from a central Hub: tenants and rent, personal finances, students' school fees, family health, a shop, a farm and transport.

**Built with:** Java, JavaFX (FXML), MongoDB, Maven
**Team:** SAMWITIWIKI, Talib, Joshua

---

## Modules

| Module | What it does |
|---|---|
| **Tenant Management** | Properties, tenants, rent payments, payment history and printable receipts |
| **Wealth Management** | Income, expenses, investments and debts, with a live net-worth summary |
| **Student Management** | Parents/guardians and their children across different schools and levels (Nursery, Primary, Secondary, University), with fees expected, paid and outstanding |
| **Health Management** | Family members (blood group, allergies, conditions), hospital visits and costs, medications, and appointments |
| **Shop Management** | Products, sales (stock reduces automatically and cannot go below zero), suppliers, expenses, stock value and net profit |
| **Farm Management** | Farmers, produce listings, buyers' orders (the quantity on offer reduces automatically) and farm expenses |
| **Vehicle and Transport** | Transporters, vehicles, maintenance, and delivery jobs (Open, Assigned, In transit, Delivered) |

### Linked records
MongoDB has no foreign keys, so the application enforces the links itself:
- Records point to each other by ID (a child to a guardian, a sale to a product, a delivery job to a farm order).
- A record cannot be deleted while other records still refer to it.
- Closing a delivery job updates the linked order and the transporter's status.

### Security
- Passwords are stored as **salted PBKDF2 (SHA-256) hashes** in the `users` collection, never as plain text.
- Five wrong login attempts lock the login for 30 seconds.
- Users can change their password from the login screen.

---

## Requirements

1. **Java JDK 17 or newer**
2. **Apache Maven**
3. **MongoDB Community Server**, running on `localhost:27017`
4. *(Optional)* MongoDB Compass, to view the data
5. *(Optional)* VS Code with the Java extension pack

## How to run

```bash
git clone https://github.com/samwitiwiki53-ux/Personal-Life-System.git
cd Personal-Life-System
mvn clean javafx:run
```

Make sure MongoDB is running before you start the program. The database `PersonalLifeSystem` and its collections are created automatically the first time data is saved.

### First login
On the first run, a default administrator is created:

| Username | Password |
|---|---|
| `admin` | `admin123` |

Click **Change password** on the login screen and set your own straight away.

If you forget your password, delete the `users` collection in MongoDB Compass (database `PersonalLifeSystem`). The next login recreates `admin` / `admin123`.

---

## Project structure

```
src/main
├── java/com/lifesystem
│   ├── Main.java
│   ├── controllers/   screens and their logic (Login, Hub, one per module, CrudKit)
│   ├── database/      MongoDB access (MongoDBHelper, DAO classes, UserDAO, PasswordUtil)
│   └── models/        data classes
└── resources/fxml/    the screen layouts (login, hub, tenants, wealth, students, health, shop, farm, vehicles ...)
```

The Shop, Farm, Vehicle and Health screens are built from one reusable component, `CrudKit`, which creates the tabs, tables and forms from a list of fields.

## MongoDB collections

| Area | Collections |
|---|---|
| Login | `users` |
| Tenant | `tenants`, `properties`, `payments` |
| Wealth | `transactions` |
| Student | `guardians`, `students` |
| Health | `health_members`, `health_visits`, `health_medications`, `health_appointments` |
| Shop | `shop_products`, `shop_sales`, `shop_suppliers`, `shop_expenses` |
| Farm | `farm_farmers`, `farm_listings`, `farm_orders`, `farm_expenses` |
| Vehicle | `vehicle_drivers`, `vehicle_vehicles`, `vehicle_maintenance`, `vehicle_jobs` |

## Working with Git (team rules)

1. `git pull` before you start working.
2. Commit small and often: `git add .` then `git commit -m "what you did - YOUR NAME"`.
3. `git push` at the end of every work session.
4. Do not commit the `target/` folder.

## Known limitations

- Single-computer desktop application: the database is on the local machine.
- One login role (administrator); there is no user-management screen yet.
- The login lockout resets when the program is restarted.
- Fees, prices and costs are entered in Uganda shillings (UGX) only.

## Possible future work

- A web portal so buyers, farmers and transporters can find each other online.
- Multiple users with roles and a user-management screen.
- Reports and charts, and export to PDF or Excel.