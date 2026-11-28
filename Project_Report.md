# Automated Pharmacy Dispenser, Billing & Machine Learning Analysis System

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![MySQL](https://img.shields.io/badge/Database-MySQL%209.3%20JDBC-4479A1?style=flat-square&logo=mysql&logoColor=white)](sql/mysql_schema.sql)
[![Pure-Java ML](https://img.shields.io/badge/ML%20Engine-javaml.*-6E40C9?style=flat-square)](javaml/)
[![Status](https://img.shields.io/badge/Tests-8%2F8%20Passing-2EA043?style=flat-square)](#52-functional-test-cases-and-results)

> **Technical Project Documentation** — Full-stack Java pharmacy inventory, authentication, 12% GST billing, and pure-Java machine learning analytics platform.

---

## 📑 Table of Contents

- [Abstract](#abstract)
- [Chapter 1: Introduction](#chapter-1-introduction)
  - [1.1 Background and Overview](#11-background-and-overview)
  - [1.2 Problem Definition](#12-problem-definition)
  - [1.3 Objectives](#13-objectives)
  - [1.4 System Scope & Architecture Mapping](#14-system-scope--architecture-mapping)
- [Chapter 2: System Analysis & Requirements](#chapter-2-system-analysis--requirements)
- [Chapter 3: System Design](#chapter-3-system-design)
  - [3.1 Three-Tier Architecture](#31-three-tier-architecture)
  - [3.2 Data Flow Diagram (DFD Level 1)](#32-data-flow-diagram-dfd-level-1)
  - [3.3 Object-Oriented Class Design (UML)](#33-object-oriented-class-design-uml)
  - [3.4 Database Design & ER Diagram](#34-database-design--er-diagram)
  - [3.5 Workflow Flowchart & Core Algorithms](#35-workflow-flowchart--core-algorithms)
- [Chapter 4: Implementation Details](#chapter-4-implementation-details)
- [Chapter 5: Testing & Application Screenshots](#chapter-5-testing--application-screenshots)
- [Chapter 6: Conclusion & Future Enhancements](#chapter-6-conclusion--future-enhancements)
- [References](#references)
- [Appendix: Quick Setup & Run Guide](#appendix-quick-setup--run-guide)

---

## Abstract

Hospital and clinic pharmacies manage critical daily workflows including monitoring medicine inventory, verifying prescribed dosages, restocking low items, and issuing accurate tax receipts to patients. Basic console-only inventory scripts lose state on exit, lack authentication, cannot produce persistent GST invoices, and provide no clinical safety or demand intelligence.

This project delivers a complete, lightweight browser-based pharmacy application written purely in Java. It preserves a clean object-oriented domain hierarchy (`Dispenseable` interface, abstract `MedicalItem` class, and polymorphic `TabletMedication` and `LiquidMedication` subclasses) while persisting all data in a **MySQL relational database (`pharmacy_db`)** via **MySQL Connector/J JDBC** across three normalized tables: `users`, `medications`, and `invoices`.

Access is protected by pharmacist registration and login backed by **SHA-256** password hashing and server-side **`JSESSIONID`** `HttpOnly` session cookies. Once authenticated, staff operate a clean three-tab dashboard: **Medicines Inventory** (Dispense & Bill, quick Restock, live Search, Add, Delete), **Billing History** (automatic 12% GST invoices with one-click printing), and **AI Analytics** powered by the bundled pure-Java machine learning package (`javaml.*`) for prescription safety classification, demand forecasting, and inventory clustering.

---

## Chapter 1: Introduction

### 1.1 Background and Overview

Managing medication stock in a hospital pharmacy requires keeping an accurate count of every tablet bottle and liquid vial, preventing unsafe prescription dosages, and generating clear itemized bills after every transaction. Manual paper logs or volatile in-memory scripts quickly drift out of sync, delay reorders, and make retrieving past patient receipts slow and error-prone.

This system bridges core Java software engineering principles — object-oriented modeling, exception handling, thread synchronization, JDBC relational persistence, HTTP servlet-style routing, and pure-Java machine learning — into a cohesive, zero-framework web application that compiles cleanly with standard OpenJDK.

### 1.2 Problem Definition

A basic console-only pharmacy script suffers from five core limitations:

1. **No permanent storage:** Inventory held in an in-memory `ArrayList` disappears whenever the process terminates.
2. **No authentication:** Anyone with terminal access can modify stock levels or delete items without credentials.
3. **No GST billing or audit trail:** Dispensing reduces a counter in memory without computing tax, generating invoice numbers, or saving history.
4. **Error-prone text input:** Repeatedly typing menu numbers and medication IDs slows down counter operations.
5. **No clinical or restock intelligence:** Staff receive no early overdose warnings or projected stockout dates.

### 1.3 Objectives

- Maintain a clean OOP hierarchy using an interface (`Dispenseable`), abstract base class (`MedicalItem`), and concrete subclasses (`TabletMedication`, `LiquidMedication`).
- Persist users, medicines, and patient invoices permanently in **MySQL (`pharmacy_db`)** via **MySQL Connector/J JDBC** and `PreparedStatement` queries.
- Provide secure **Sign In** and **Create Account** flows with **SHA-256** password hashing and `HttpOnly` `JSESSIONID` cookies.
- Deliver a responsive hospital web dashboard with one-click **Dispense & Bill**, **Restock** (`+10/+25/+50/+100`), **Add Medicine**, **Live Search**, and **Delete** controls.
- Automatically calculate **12% GST** invoices, persist them in SQL, and render print-ready receipts.
- Integrate pure-Java machine learning (`javaml.*`) directly inside the backend for live prescription safety risk scoring, demand forecasting, and inventory clustering.

### 1.4 System Scope & Architecture Mapping

The application launches an embedded multi-threaded HTTP server on port `8080` (automatically falling back to `8081–8089` if occupied) alongside an optional interactive CLI menu (`DispenserApp.java`). Both interfaces share the same synchronized inventory objects and MySQL database tables.

| Core Domain | Engineering Concepts Applied | Project Files |
| :--- | :--- | :--- |
| **OOP Foundations** | Classes, constructors, method overloading, encapsulation | `MedicalItem.java`, `TabletMedication.java` |
| **Polymorphism & Contracts** | Interfaces, abstract classes, runtime polymorphism | `Dispenseable.java`, `LiquidMedication.java` |
| **Security & Integrity** | Exception handling (`try-catch`), input validation, SHA-256 hashing | `PharmacyDatabase.java`, `Invoice.java` |
| **Concurrency** | `synchronized restock()`, 8-thread `ExecutorService`, `ConcurrentHashMap` sessions | `MedicalItem.java`, `PharmacyWebServer.java` |
| **Collections & JDBC** | `ArrayList`, `HashMap`, `Properties`, MySQL 9.3 Connector/J & SQL CRUD | `PharmacyInventory.java`, `PharmacyDatabase.java`, `db.properties.example` |
| **Web & Session Layer** | Servlet-style `GET`/`POST` handlers, `JSESSIONID` cookies, HTML5/CSS3/JS | `PharmacyWebServer.java`, `login.html`, `index.html`, `styles.css` |
| **Pure-Java Machine Learning** | Classifiers, Regressors, Clustering, Feature Scalers & Metrics | `PharmacyAI.java`, `javaml/*` |

---

## Chapter 2: System Analysis & Requirements

### 2.1 Existing vs. Proposed System

| Aspect | Traditional Console Script | Proposed Web + MySQL + AI System |
| :--- | :--- | :--- |
| **Storage** | Volatile in-memory `ArrayList` | Persistent **MySQL 9.3** relational tables (`users`, `medications`, `invoices`) |
| **Security** | None | SHA-256 hashed credentials + `HttpOnly` `JSESSIONID` sessions |
| **Billing** | Manual external calculation | Automated **12% GST** invoices stored in SQL + print-ready receipts |
| **Restocking** | Manual CLI prompts | Thread-safe `synchronized` Restock modal with `+10 / +25 / +50 / +100` quick chips |
| **Analytics** | None | Live pure-Java ML Safety Predictor, Demand Forecaster & Inventory Clustering |

### 2.2 Software & Hardware Requirements Specification

| Component | Minimum Requirement | Verified Environment |
| :--- | :--- | :--- |
| **Operating System** | macOS, Linux, or Windows 10/11 | macOS (Apple Silicon) |
| **Java Development Kit** | JDK 17 or higher | OpenJDK 27 |
| **Database Engine** | MySQL 8.0+ with Connector/J JDBC | MySQL 9.3.0 + Connector/J 9.3.0 |
| **Web Browser** | Chrome, Firefox, Safari, or Edge | Google Chrome |
| **ML Engine** | Bundled pure-Java library (`javaml.*`) | Zero external Python/ML dependencies |
| **Hardware** | Dual-Core CPU, 4 GB RAM, 200 MB Disk | Apple Silicon, 16 GB RAM |

---

## Chapter 3: System Design

### 3.1 Three-Tier Architecture

The system follows a clean three-tier architecture:
1. **Presentation Layer:** Responsive HTML5/CSS3/Vanilla JS web dashboard (`login.html`, `index.html`) plus optional Console CLI (`DispenserApp.java`).
2. **Application & Web Server Layer:** Multi-threaded HTTP server (`PharmacyWebServer.java`), OOP inventory & GST billing domain classes, and the pure-Java ML engine (`PharmacyAI.java` + `javaml.*`).
3. **Data Layer:** `PharmacyDatabase.java` reads connection settings from `db.properties` (or `MYSQL_*` environment variables) and communicates with MySQL (`pharmacy_db`) using parameterized `PreparedStatement` queries.

![Figure 3.1: Three-Tier System Architecture Diagram](diagrams/fig_3_1_architecture.png)
*Figure 3.1: Three-Tier System Architecture Diagram*

### 3.2 Data Flow Diagram (DFD Level 1)

Figure 3.2 illustrates how requests and records move between the Pharmacist, Patient, four core processes, and the three SQL data stores (`D1: users`, `D2: medications`, `D3: invoices`).

![Figure 3.2: Level 1 Data Flow Diagram](diagrams/fig_3_2_dfd.png)
*Figure 3.2: Level 1 Data Flow Diagram (DFD)*

### 3.3 Object-Oriented Class Design (UML)

`TabletMedication` tracks pills per bottle, uses a **Room Temperature Shelf**, prices at **Rs. 15/unit**, and overloads `dispenseUnit()` for single and bulk dispensing. `LiquidMedication` tracks bottle volume (ml), uses a **Refrigerated Bay**, and prices at **Rs. 60/unit**. Both extend abstract `MedicalItem`, which implements `Dispenseable` and exposes a thread-safe `synchronized restock(int quantity)` method.

![Figure 3.3: UML Class Diagram](diagrams/fig_3_3_uml_class.png)
*Figure 3.3: UML Class Diagram Showing Inheritance, Interface, Inventory and Billing*

### 3.4 Database Design & ER Diagram

All persistent tables are automatically initialized on startup via `PharmacyDatabase.initDatabase()`.

![Figure 3.4: Entity-Relationship Diagram](diagrams/fig_3_4_er_diagram.png)
*Figure 3.4: Entity-Relationship (ER) Diagram for `users`, `medications`, and `invoices`*

| Table | Primary Key | Key Columns & Constraints | Purpose |
| :--- | :--- | :--- | :--- |
| **`users`** | `id` (`INT AUTO_INCREMENT`) | `full_name`, `email` (`UNIQUE`), `password_hash` (`CHAR(64)` SHA-256), `role`, `created_at` | Authenticated pharmacist accounts |
| **`medications`** | `id` (`VARCHAR(32)`) | `name`, `type` (`TABLET`/`LIQUID`), `stock`, `dosage`, `batch`, `extra` | Live pharmacy inventory catalog |
| **`invoices`** | `invoice_no` (`VARCHAR(40)`) | `patient_name`, `medication_id` (`FK`), `quantity`, `unit_price`, `subtotal`, `gst_amount`, `total_amount`, `created_at` | Permanent 12% GST billing ledger |

<details>
<summary><b>🗃️ Click to expand full MySQL DDL Schema (<code>sql/mysql_schema.sql</code>)</b></summary>

```sql
CREATE DATABASE IF NOT EXISTS pharmacy_db;
USE pharmacy_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,
    role VARCHAR(40) DEFAULT 'PHARMACIST',
    created_at VARCHAR(32)
);

CREATE TABLE IF NOT EXISTS medications (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(30) NOT NULL,
    stock INT NOT NULL,
    dosage DOUBLE NOT NULL,
    batch VARCHAR(64) NOT NULL,
    extra DOUBLE NOT NULL
);

CREATE TABLE IF NOT EXISTS invoices (
    invoice_no VARCHAR(40) PRIMARY KEY,
    patient_name VARCHAR(120) NOT NULL,
    medication_id VARCHAR(32) NOT NULL,
    medication_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    unit_price DOUBLE NOT NULL,
    subtotal DOUBLE NOT NULL,
    gst_amount DOUBLE NOT NULL,
    total_amount DOUBLE NOT NULL,
    created_at VARCHAR(32) NOT NULL,
    FOREIGN KEY (medication_id) REFERENCES medications(id) ON DELETE CASCADE
);
```

</details>

### 3.5 Workflow Flowchart & Core Algorithms

![Figure 3.5: System Workflow Flowchart](diagrams/fig_3_5_flowchart.png)
*Figure 3.5: Authentication, Restock, Dispensing and GST Billing Flowchart*

```mermaid
sequenceDiagram
    actor Pharmacist
    participant UI as Web Dashboard
    participant Server as PharmacyWebServer
    participant Domain as Inventory & Invoice
    participant DB as MySQL (pharmacy_db)

    Pharmacist->>UI: Enter email & password
    UI->>Server: POST /auth-servlet (action=login)
    Server->>DB: SELECT user WHERE email=? AND password_hash=SHA256(?)
    DB-->>Server: Valid UserRecord
    Server-->>UI: 200 OK + Set-Cookie: JSESSIONID (HttpOnly)

    Pharmacist->>UI: Click Dispense & Bill (Patient, Qty, Dose)
    UI->>Server: POST /pharmacy-servlet (action=dispense)
    Server->>Domain: verifyDosage() & dispenseUnit() & Invoice.create() (12% GST)
    Server->>DB: UPDATE medications SET stock=? & INSERT INTO invoices
    DB-->>Server: Committed
    Server-->>UI: 200 OK + Invoice JSON
    UI-->>Pharmacist: Open Printable GST Tax Receipt
```

<details>
<summary><b>⚙️ Click to expand Core Algorithms (Auth, GST Billing & AI Safety)</b></summary>

#### Algorithm 1 — Pharmacist Login & Session Creation
1. Parse `email` and `password` submitted via `POST /auth-servlet`.
2. Normalize email to lowercase and compute the SHA-256 hex digest using `MessageDigest`.
3. Query the MySQL `users` table with a parameterized `PreparedStatement`.
4. On match, generate a session token (`SESS-XXXXXXXX`), store `UserSession` in `ConcurrentHashMap`, issue an `HttpOnly` `JSESSIONID` cookie, and return `{success: true, sessionId}`.
5. On mismatch, return `HTTP 401` with a clear inline error message.

#### Algorithm 2 — Dispense Medicine & Generate 12% GST Invoice
1. Validate active `JSESSIONID` session and resolve `MedicalItem` by `medicationId`.
2. Confirm `stockQuantity >= requestedQty` and validate dosage via `verifyDosage(dosage)`.
3. Deduct stock via `dispenseUnit()` and update MySQL `medications`.
4. Compute unit rate (`Rs. 15` for Tablets, `Rs. 60` for Liquids), `subtotal = rate * qty`, `gst = round2(subtotal * 0.12)`, and `total = subtotal + gst`.
5. Persist the `Invoice` into MySQL `invoices` and return JSON to display the printable receipt modal.

#### Algorithm 3 — Real-Time Prescription Safety Classification
1. Capture patient parameters (`age`, `weight`, `requestedDose`, `standardDose`, `dosesPerDay`) and chosen classifier.
2. Normalize training and query features with `javaml.preprocessing.StandardScaler`.
3. Fit the selected classifier (`LogisticRegression`, `RandomForestClassifier`, `DecisionTreeClassifier`, `GaussianNaiveBayes`, `KNNClassifier`, or `SVM`) and compute accuracy and F1 via `ClassificationMetrics`.
4. Return predicted overdose risk percentage and verdict JSON to update the dashboard risk gauge live.

</details>

---

## Chapter 4: Implementation Details

### 4.1 Module Overview

| File | Responsibility |
| :--- | :--- |
| [`Dispenseable.java`](hospital/pharmacy/Dispenseable.java) & [`MedicalItem.java`](hospital/pharmacy/MedicalItem.java) | Core interface and abstract parent class with `synchronized restock(int quantity)` |
| [`TabletMedication.java`](hospital/pharmacy/TabletMedication.java) & [`LiquidMedication.java`](hospital/pharmacy/LiquidMedication.java) | Concrete storage rules, pricing, restock cost, and overloaded `dispenseUnit()` |
| [`Invoice.java`](hospital/pharmacy/Invoice.java) | Timestamped invoice IDs (`INV-yyyyMMdd-HHmmss`), 12% GST calculation, JSON serialization |
| [`PharmacyDatabase.java`](hospital/pharmacy/PharmacyDatabase.java) | Pure MySQL JDBC connection management, SHA-256 hashing, `PreparedStatement` CRUD |
| [`PharmacyInventory.java`](hospital/pharmacy/PharmacyInventory.java) | Thread-safe `ArrayList<MedicalItem>` operations & baseline weekly demand estimation |
| [`PharmacyAI.java`](hospital/pharmacy/PharmacyAI.java) | Connects dashboard sliders/selectors to `javaml.*` classifiers, regressors, clusterers & metrics |
| [`PharmacyWebServer.java`](hospital/pharmacy/PharmacyWebServer.java) | 8-thread HTTP server serving static assets, `/auth-servlet`, and `/pharmacy-servlet` |
| [`DispenserApp.java`](hospital/pharmacy/DispenserApp.java) | Application launcher with automatic port selection (`8080–8089`) and CLI options `1–9` |

### 4.2 Core Source Code Highlights

<details>
<summary><b>📄 Listing 4.1: Abstract <code>MedicalItem</code> with Thread-Safe <code>restock()</code></b></summary>

```java
package hospital.pharmacy;

public abstract class MedicalItem implements Dispenseable {
    protected String medicationId;
    protected String name;
    protected int stockQuantity;
    protected double dosageMg;
    protected String batchCode;

    public abstract String getStorageType();
    public abstract double calculateRestockCost();

    public synchronized void restock(int quantity) {
        if (quantity > 0) {
            this.stockQuantity += quantity;
        }
    }
}
```

</details>

<details>
<summary><b>📄 Listing 4.2: Automatic 12% GST Invoice Factory (<code>Invoice.java</code>)</b></summary>

```java
public static Invoice create(MedicalItem item, int quantity, String patientName) {
    LocalDateTime now = LocalDateTime.now();
    String invNo = "INV-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    String timestamp = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

    String cleanPatient = (patientName == null || patientName.isBlank())
            ? "Walk-in Patient" : patientName.trim();
    double unitPrice = (item instanceof TabletMedication) ? 15.0 : 60.0;
    double subtotal = round2(unitPrice * quantity);
    double gstAmount = round2(subtotal * 0.12); // 12% GST
    double totalAmount = round2(subtotal + gstAmount);

    return new Invoice(invNo, cleanPatient, item.getMedicationId(), item.getName(),
            quantity, unitPrice, subtotal, gstAmount, totalAmount, timestamp);
}
```

</details>

<details>
<summary><b>📄 Listing 4.3: SHA-256 Hashing & MySQL JDBC Initialization (<code>PharmacyDatabase.java</code>)</b></summary>

```java
public static synchronized void initDatabase() {
    if (initialized) return;
    loadDbConfig();
    try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection conn = getMysqlConnection()) {
            initMysqlSchema(conn);
            activeEngineLabel = "MySQL JDBC (" + mysqlUrl.split("\\?")[0] + ")";
            initialized = true;
        }
    } catch (Exception e) {
        throw new IllegalStateException("MySQL connection failed: " + e.getMessage(), e);
    }
    if (findUserByEmail("admin@pharmacy.com") == null) {
        registerUser("Chief Pharmacist", "admin@pharmacy.com", "Admin@123");
    }
}

public static String hashPassword(String password) {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
    StringBuilder hex = new StringBuilder();
    for (byte b : hash) hex.append(String.format("%02x", b));
    return hex.toString();
}
```

</details>

<details>
<summary><b>📄 Listing 4.4: Multi-Threaded Servlet Routing & Session Guard (<code>PharmacyWebServer.java</code>)</b></summary>

```java
server = HttpServer.create(new InetSocketAddress(port), 0);
server.setExecutor(Executors.newFixedThreadPool(8));
server.createContext("/", this::serveStaticFile);
server.createContext("/auth-servlet", this::handleAuthServlet);
server.createContext("/pharmacy-servlet", exchange -> {
    UserSession session = getAuthenticatedSession(exchange);
    if (session == null) {
        sendJson(exchange, 401, "{\"success\":false,\"authRequired\":true}");
        return;
    }
    if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
        doGet(exchange, session);
    } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
        doPost(exchange, session);
    }
});
```

</details>

<details>
<summary><b>📄 Listing 4.5: Pure-Java ML Classification Pipeline (<code>PharmacyAI.java</code>)</b></summary>

```java
StandardScaler scaler = new StandardScaler();
double[][] scaledX = scaler.fitTransform(SAFETY_X);

Classifier model = switch (alg) {
    case "RANDOM_FOREST" -> new RandomForestClassifier(12, 5);
    case "DECISION_TREE" -> new DecisionTreeClassifier(5);
    case "NAIVE_BAYES"   -> new GaussianNaiveBayes();
    case "KNN"           -> new KNNClassifier(3);
    case "SVM"           -> new SVM(0.01, 0.005, 1200);
    default              -> new LogisticRegression(0.05, 1500);
};
model.fit(scaledX, SAFETY_Y);
double accuracy = Math.round(ClassificationMetrics.accuracy(SAFETY_Y, model.predict(scaledX)) * 1000.0) / 10.0;
```

</details>

> [!NOTE]
> **Key Engineering Hardening:** Launching from different working directories is handled dynamically via `PharmacyDatabase.resolveProjectDir()`, and port collisions on `8080` are prevented via automatic port cleanup in `run.sh` plus port fallback (`8080–8089`) in `DispenserApp.java`.

---

## Chapter 5: Testing & Application Screenshots

### 5.1 Testing Methodology

Verification was performed at two levels: unit validation of Java OOP contracts and `javaml.*` models, followed by end-to-end HTTP integration testing against the running server on `http://localhost:8080` verifying JSON status codes, session cookies, and MySQL table persistence.

### 5.2 Functional Test Cases and Results

| TC # | Scenario / Endpoint | Action / Input | Expected Result | Status |
| :---: | :--- | :--- | :--- | :---: |
| **TC-01** | Unauthenticated Redirect (`GET /`) | Open `localhost:8080` without cookie | `HTTP 302` redirect to `/login.html` | ✅ PASS |
| **TC-02** | Account Registration | `POST /auth-servlet` (`action=register`) | `HTTP 200`; SHA-256 user stored in MySQL & session cookie issued | ✅ PASS |
| **TC-03** | Pharmacist Sign In | Sign in with `admin@pharmacy.com` | `HTTP 200`; opens Medicines Dashboard | ✅ PASS |
| **TC-04** | Load Inventory & Ledger | `GET /pharmacy-servlet` | `HTTP 200`; returns inventory JSON, KPIs & SQL bills | ✅ PASS |
| **TC-05** | Thread-Safe Restock | Restock `+25` units on Paracetamol | `HTTP 200`; stock updated and persisted in MySQL | ✅ PASS |
| **TC-06** | Dispense & GST Invoice | Dispense 2 Paracetamol for Alex Carter | Stock `-2`; `Rs. 33.60` (incl. 12% GST) saved to `invoices` | ✅ PASS |
| **TC-07** | AI Analytics Live Query | Execute Safety, Forecast & Clustering tabs | `HTTP 200`; returns Risk %, RMSE, R² & Silhouette scores | ✅ PASS |
| **TC-08** | Session Logout | Click Logout (`POST /auth-servlet`) | Session invalidated; subsequent API calls return `401` | ✅ PASS |

### 5.3 Application Output Screenshots

#### Figure 5.1 — Pharmacist Sign In & Account Registration (`/login.html`)
![Figure 5.1: Pharmacist Sign In Screen](screenshots/ss_01_login.png)

#### Figure 5.2 — Medicines Inventory Dashboard
![Figure 5.2: Medicines Inventory Dashboard](screenshots/ss_02_dashboard.png)

#### Figure 5.3 — Quick Restock Modal (`+10`, `+25`, `+50`, `+100`)
![Figure 5.3: Quick Restock Modal](screenshots/ss_03_restock_modal.png)

#### Figure 5.4 — Printable Hospital Pharmacy 12% GST Tax Invoice
![Figure 5.4: Printable GST Tax Invoice](screenshots/ss_04_gst_invoice.png)

#### Figure 5.5 — MySQL Billing History & Revenue Ledger
![Figure 5.5: MySQL Billing History](screenshots/ss_05_billing_history.png)

#### Figure 5.6 — Interactive AI Analytics Lab (Safety, Demand & Clustering)
![Figure 5.6: Interactive AI Analytics Lab](screenshots/ss_06_jlearn_ai.png)

---

## Chapter 6: Conclusion & Future Enhancements

### 6.1 Conclusion

The Automated Pharmacy Dispenser, Billing & Machine Learning Analysis System combines clean Java OOP architecture, pure MySQL 9.3 JDBC persistence, SHA-256 session authentication, automated 12% GST invoicing, and embedded pure-Java machine learning into a fast, self-contained hospital web application. Every stock change, pharmacist account, and patient receipt persists durably in MySQL while staying accessible through both a clean browser UI and an interactive CLI.

### 6.2 Current Limitations

- Invoices currently bill one medication per receipt rather than a multi-item patient cart.
- All registered accounts operate under the `PHARMACIST` role without granular Admin vs. Counter Staff permissions.
- The bundled prescription safety model trains on an embedded clinical sample dataset rather than live hospital EHR streams.

### 6.3 Planned Future Enhancements

- **Role-Based Access Control (RBAC):** Separate Admin permissions (catalog deletion & pricing) from Counter Staff dispensing.
- **Multi-Item Billing Cart:** Combine multiple prescribed medicines into one itemized GST tax receipt.
- **Batch Expiry Monitoring:** Store batch expiration dates in SQL and trigger 30-day expiry warnings on the dashboard.
- **Containerized Deployment:** Add Docker Compose orchestration bundling the Java app and MySQL for one-command cloud hosting.

---

## References

1. Herbert Schildt, *Java: The Complete Reference*, 12th Edition, McGraw-Hill Education, 2021.
2. Oracle Corporation, *The Java Tutorials — JDBC Database Access and Networking APIs*, https://docs.oracle.com/javase/tutorial/
3. MySQL Documentation, *MySQL Connector/J Developer Guide*, https://dev.mysql.com/doc/connector-j/
4. MySQL Documentation, *MySQL 9.3 Reference Manual*, https://dev.mysql.com/doc/refman/9.3/en/
5. Mozilla Developer Network (MDN), *HTML5 `<dialog>`, Fetch API & CSS Print Media Queries*, https://developer.mozilla.org/

---

## Appendix: Quick Setup & Run Guide

```bash
# 1. Configure local MySQL credentials (db.properties is gitignored)
cp db.properties.example db.properties
# Edit db.properties and set db.user and db.password

# 2. Compile and start the application
./run.sh

# 3. Open in your browser
#    http://localhost:8080
#    Demo Login: admin@pharmacy.com / Admin@123
```
