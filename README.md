# BloodLink Network

**A Java Swing + MySQL platform that connects hospitals and blood banks so that the right blood unit reaches the right patient, on time.**

![Login](docs/screenshots/app/0-login.png)

---

## 1. Problem statement

When a patient needs a transfusion, the hospital usually orders blood from an external blood bank by phone, fax or e-mail. Doctors can't see where their request is, blood banks get orders without context, and the laboratory step (screening and crossmatching) happens on paper. That leads to:

* **Delays in emergencies.** Nobody knows whether an order was received, tested or shipped.
* **Waste.** Short-life products such as platelets (5 days) expire on the shelf because stock isn't visible.
* **Safety risk.** ABO/Rh compatibility is checked by hand and nothing records which unit went to which order.

**BloodLink** turns that chain into tracked **work requests** between the organizations of two enterprises. Every step has an owner, a status and a time stamp, and compatibility rules are enforced by the software.

### Why each enterprise is essential

| Enterprise | Organizations | Value it contributes |
|---|---|---|
| **Hospital** (Boston General Hospital) | Clinical Department (Doctors), Hospital Administration | Creates the *clinical demand*: diagnoses patients, raises and approves blood requests, confirms safe receipt. Without it there is no validated need. |
| **Blood Bank** (New England Regional Blood Center) | Blood Bank Operations, Testing Laboratory | Owns the *supply*: donors, inventory, infectious-disease screening, crossmatching and dispatch. Without it the hospital has nothing to transfuse. |

Neither enterprise can deliver a safe transfusion alone. The platform's value comes from linking the two.

---

## 2. Players and roles (2 enterprises, 4 roles + system admin)

| Role | Type | Enterprise / Organization | Main responsibilities |
|---|---|---|---|
| System Administrator | Admin (ecosystem) | — | CRUD for networks, enterprises and all user accounts; ecosystem dashboard |
| Hospital Administrator | **Admin** | Hospital / Hospital Administration | Approves or rejects doctors' requests, orders from a blood bank, confirms deliveries, manages hospital staff |
| Doctor | **Normal** | Hospital / Clinical Department | CRUD for patients; submits, tracks and cancels blood requests |
| Blood Bank Administrator | **Admin** | Blood Bank / Blood Bank Operations | Accepts or rejects hospital orders, sends them to the lab, dispatches units, CRUD for inventory and donors, manages lab staff |
| Lab Technician | **Normal** | Blood Bank / Testing Laboratory | Screens quarantined units; crossmatches and reserves compatible units |

### Demo accounts (seeded automatically on first run)

| Username | Password | Role |
|---|---|---|
| `sysadmin` | `admin123` | System Administrator |
| `hadmin` | `hadmin123` | Hospital Administrator |
| `drsmith` / `drlee` | `doctor123` | Doctor |
| `bbadmin` | `bbadmin123` | Blood Bank Administrator |
| `labtech` | `lab123` | Lab Technician |

---

## 3. Work requests (4 types, 2 cross-enterprise)

```
Doctor ──WR1 PatientBloodRequest──▶ Hospital Admin ══WR2 BloodSupplyRequest══▶ Blood Bank Admin
                                                                                    │
                                                    WR3 CrossmatchTestRequest ──────┘──▶ Lab Technician
                                                                                          (reserves units)
Hospital Admin ◀══WR4 BloodDeliveryRequest══ Blood Bank Admin   ⇒ doctor's request becomes FULFILLED
```
`══` = inter-enterprise request, `──` = intra-enterprise request

| # | Work request | From → To | Scope | Status life-cycle |
|---|---|---|---|---|
| WR1 | `PatientBloodRequest` | Doctor → Hospital Administration | intra-enterprise | Pending → Approved → Fulfilled (or Rejected / Cancelled / Failed) |
| WR2 | `BloodSupplyRequest` | Hospital Administration → Blood Bank Operations | **inter-enterprise** | Pending → Accepted → Ready → Dispatched → Completed (or Rejected) |
| WR3 | `CrossmatchTestRequest` | Blood Bank Operations → Testing Laboratory | intra-enterprise | Pending → In Progress → Completed (or Failed) |
| WR4 | `BloodDeliveryRequest` | Blood Bank Operations → Hospital Administration | **inter-enterprise** | In Transit → Received |

Requests are linked through `parent_id`, so each delivery can be traced back to the patient it was for. All workflow actions run in a single **database transaction** and re-check the request's current status, which prevents double approvals and stale screens. Each subclass enforces its own legal statuses (`transitionTo`).

**Business rules enforced by the software**
* ABO/Rh compatibility for red cells, whole blood and platelets; reverse ABO rule for plasma (AB plasma is universal).
* Only *available*, *non-expired* units of the requested component can be crossmatched. Units are offered same-type first, then **first-expiry-first-out**.
* New donations enter **quarantine** and need lab screening before they can be used.
* Donors must be 17–75 years old and wait 56 days between donations.
* Enterprise admins can only manage staff inside their own enterprise. At least one system admin must always remain.

---

## 4. Design

### Use case diagram
![Use case diagram](docs/diagrams/use-case-diagram.png)

### Class diagram
![Class diagram](docs/diagrams/class-diagram.png)

### Architecture (layers)

```
ui (Swing)        LoginFrame · MainFrame · role work areas · reusable components (CrudPanel, RequestQueuePanel, charts)
   │
role              Role (abstract) → SystemAdminRole, HospitalAdminRole, DoctorRole, BloodBankAdminRole, LabTechnicianRole
   │
service           AuthService · AdminService · InventoryService · WorkflowService (business rules, transactions)
   │
dao               CrudDao<T> (interface) → BaseDao<T> (template) → NetworkDao, EnterpriseDao, … WorkRequestDao
   │
db                Database (JDBC, MySQL driver, thread-bound transactions) · SchemaInitializer · DataSeeder
   │
MySQL 8 (Docker)
```

### OOP concepts used
| Concept | Where |
|---|---|
| Abstraction / abstract classes | `Entity`, `Person`, `Enterprise`, `WorkRequest`, `Role`, `BaseDao`, `CrudPanel`, `RequestQueuePanel`, `WorkAreaPanel` |
| Inheritance | `Patient`/`Donor`/`Employee` extend `Person`; 4 work request subclasses; 5 role subclasses; every DAO extends `BaseDao` |
| Polymorphism | `Role.workAreas()` builds a different menu for each role; `WorkRequest.allowedStatuses()` / `getRoute()`; `Enterprise.getMission()` |
| Interfaces & generics | `CrudDao<T extends Entity>`, `RowMapper<R>`, `Refreshable`, `ListTableModel<T>`, `DataTable<T>` |
| Encapsulation | Private fields with validation in services; passwords stored only as salted SHA-256 hashes |
| Design patterns | Factory (`Enterprise.create`, `RoleFactory`, `RequestType.newInstance`), Template Method (`BaseDao`, `CrudPanel`, `RequestQueuePanel`), single-table inheritance for `work_request` |

### Data model (MySQL)

| Table | Purpose |
|---|---|
| `network` | Regional network (e.g. Greater Boston) |
| `enterprise` | Hospital or blood bank, belongs to a network |
| `organization` | Department inside an enterprise; work is routed between organizations |
| `employee`, `user_account` | Staff and their login, role and organization |
| `patient` | Hospital patients (blood type, ward, diagnosis) |
| `donor` | Blood bank donors (blood type, last donation) |
| `blood_unit` | Inventory: type, component, expiry, status, reserved request |
| `work_request` | All four work request types (discriminator column `request_type`) |

The schema is in [`src/main/resources/schema.sql`](src/main/resources/schema.sql). It is created automatically at start-up, and demo data is loaded the first time the app runs against an empty database.

### Data visualization
* **Ecosystem dashboard:** KPIs, donut of work requests by status, bars by request type and by role, and a live table of recent requests.
* **Hospital dashboard:** approvals waiting, open orders, deliveries in transit, and **available stock at partner blood banks by blood type**.
* **Blood bank dashboard:** available units by blood type and by component, inventory by status, and units expiring within 7 days.

---

## 5. Setup and run

### What you need
* **Java 17 or newer (JDK)**, for example [Eclipse Temurin](https://adoptium.net/)
* **Docker Desktop**: [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop/)

You do **not** need to install Maven or MySQL. The Maven Wrapper (`mvnw`) downloads Maven, and Docker runs MySQL for you.

### Option A: one click (recommended)
1. Download the repo (**Code → Download ZIP**, then unzip) or `git clone` it.
2. Start it:
   * **Windows:** double-click **`run.bat`**
   * **macOS / Linux:** open a terminal in the folder and run `sh run.sh`
3. The script starts Docker, starts MySQL, waits until the database is ready, then builds and opens the app. The first run downloads MySQL and Maven, which takes a few minutes. Later runs take seconds.
4. Log in with **`sysadmin` / `admin123`** (other accounts are listed above).

### Option B: run from NetBeans / IntelliJ
1. Start only the database: **Windows** double-click **`start-database.bat`**, **macOS / Linux** run `sh run.sh --db-only`.
2. Open the folder as a **Maven project** (NetBeans: *File → Open Project*; IntelliJ: *Open* and pick `pom.xml`).
3. Run `com.bloodlink.Main` (NetBeans: green ▶ Run button).

### Option C: command line
```bash
docker compose up -d                 # MySQL 8 on port 3306
./mvnw -q compile exec:java          # Windows: mvnw.cmd -q compile exec:java
./mvnw package                       # builds target/bloodlink-network-1.0.0.jar (runnable, includes the MySQL driver)
```
On macOS/Linux, `sh mvnw ...` works if `./mvnw` says "permission denied".

### Notes
* On first start the app creates the tables and loads the demo data automatically.
* Connection settings are in `src/main/resources/db.properties`: `jdbc:mysql://localhost:3306/bloodlink`, user `bloodlink`, password `bloodlink`. You can override them with the `BLOODLINK_DB_URL`, `BLOODLINK_DB_USER` and `BLOODLINK_DB_PASSWORD` environment variables.
* If MySQL isn't running, the app shows a **Retry / Exit** message instead of crashing. Start the database, then press Retry.
* **MySQL Workbench:** host `127.0.0.1`, port `3306`, user `bloodlink`, password `bloodlink`, schema `bloodlink`.
* **Reset all data:** `docker compose down -v` then `docker compose up -d`.

### Troubleshooting
| Problem | Fix |
|---|---|
| "port 3306 is already allocated" | Another MySQL server is running on your computer. Stop it (Windows: *Services → MySQL80 → Stop*) and start again. |
| Docker asks to update WSL (Windows) | Run `wsl --update` in a terminal, restart Docker Desktop, and try again. |
| "Java was not found" | Install JDK 17+ and reopen the terminal or run the script again. |
| Windows says "Windows protected your PC" | Click **More info → Run anyway** (shown for any downloaded script). |

## 6. Demo script (10–15 min)

1. **sysadmin:** dashboard, then Networks / Enterprises / User Accounts CRUD (create a doctor account).
2. **drsmith:** Patients CRUD, then submit a request: *James Wilson, 2 × Packed Red Cells, Emergency* (**WR1**).
3. **hadmin:** Request Approvals → *Approve & Order*, choosing the blood bank (**WR2**, cross-enterprise).
4. **bbadmin:** Hospital Orders → *Accept & Send to Lab* (**WR3**). Show the dashboard and the Inventory CRUD.
5. **labtech:** Crossmatch Queue → *Start Testing* → *Select Units & Complete*. Only compatible units are offered. Unit Screening → pass a quarantined unit.
6. **bbadmin:** *Dispatch to Hospital* (**WR4**, cross-enterprise).
7. **hadmin:** Orders & Deliveries → *Confirm Delivery Received*.
8. **drsmith:** the request is now **Fulfilled**.
9. **MySQL Workbench:** show `work_request` and `blood_unit` rows changing.

---

## 7. Screenshots

All screens are in [`docs/screenshots`](docs/screenshots):

| Folder | Contents |
|---|---|
| [`app/`](docs/screenshots/app) | Every screen of every role (login, dashboards, CRUD screens, queues, profile) |
| [`workflow/`](docs/screenshots/workflow) | Step-by-step run of the cross-enterprise workflow, including dialogs |
| [`database/`](docs/screenshots/database) | CRUD in the database: patient create / read / update / delete, work requests, blood units, user hierarchy |

| Hospital dashboard | Blood bank dashboard |
|---|---|
| ![](docs/screenshots/app/3-hospital-admin-dashboard.png) | ![](docs/screenshots/app/4-bloodbank-admin-dashboard.png) |
| **Crossmatch: compatible-unit selection** | **Deliveries received** |
| ![](docs/screenshots/workflow/6-flow-04-unit-selection-dialog.png) | ![](docs/screenshots/workflow/6-flow-09-deliveries-received.png) |

---

## 8. Project structure
```
run.bat / run.sh              one-click start (database + app)
start-database.bat            database only (for running from an IDE)
mvnw / mvnw.cmd               Maven Wrapper (no Maven install needed)
docker-compose.yml            MySQL 8 container
src/main/java/com/bloodlink
├── Main.java                 entry point (DB bootstrap + login)
├── db/                       Database, SchemaInitializer, DataSeeder
├── model/                    Entity hierarchy, enums (BloodType rules, Component, UnitStatus…)
│   └── workqueue/            WorkRequest + 4 subclasses, RequestType, RequestStatus
├── dao/                      CrudDao, BaseDao and one DAO per table
├── service/                  Auth, Admin, Inventory, Workflow services, Session
├── role/                     Role hierarchy, RoleType, RoleFactory, NavItem
├── ui/                       LoginFrame, MainFrame
│   ├── components/           theme, CrudPanel, RequestQueuePanel, DataTable, charts…
│   ├── sysadmin/ hospital/ doctor/ bloodbank/ lab/ common/
└── util/                     PasswordUtil, Validation
```

## 9. Git workflow
The history is built from small, focused commits that follow the layers of the application: project setup, database and schema, domain model, data access, services, user-interface foundation, then the screens for each role. The project builds and runs at every stage of the history.
