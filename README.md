<div align="center">

# 💊 Automated Pharmacy Dispenser, GST Billing & AI Analytics System

**A full-stack pure-Java pharmacy management, MySQL billing, and machine learning web application built with zero external web frameworks.**

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![MySQL](https://img.shields.io/badge/MySQL-9.3%20JDBC-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://dev.mysql.com/)
[![Machine Learning](https://img.shields.io/badge/ML-Pure%20Java%20(javaml.*)-6E40C9?style=for-the-badge)](javaml/)
[![Frontend](https://img.shields.io/badge/UI-HTML5%20%7C%20CSS3%20%7C%20JS-1572B6?style=for-the-badge&logo=html5&logoColor=white)](webapp/)

[Features](#-key-features) • [Screenshots](#-interface-tour) • [Architecture](#-system-architecture) • [Quick Start](#-quick-start) • [AI Analytics](#-ai-analytics-lab) • [API Reference](#-servlet-api-reference) • [Full Technical Report](Project_Report.md)

</div>

---

## ✨ Key Features

| Module | What It Does | Core Files |
| :--- | :--- | :--- |
| **OOP Domain Engine** | `Dispenseable` interface, abstract `MedicalItem` with `synchronized restock()`, and polymorphic `TabletMedication` & `LiquidMedication` pricing/storage rules | [`Dispenseable.java`](hospital/pharmacy/Dispenseable.java), [`MedicalItem.java`](hospital/pharmacy/MedicalItem.java), [`TabletMedication.java`](hospital/pharmacy/TabletMedication.java), [`LiquidMedication.java`](hospital/pharmacy/LiquidMedication.java) |
| **Secure Auth & Sessions** | Pharmacist Sign In & Account Registration with **SHA-256** password hashing, `ConcurrentHashMap` session store, and `HttpOnly` `JSESSIONID` cookies | [`PharmacyWebServer.java`](hospital/pharmacy/PharmacyWebServer.java), [`login.html`](webapp/login.html) |
| **MySQL 9.3 Persistence** | Pure **MySQL Connector/J JDBC** with `PreparedStatement` queries across `users`, `medications`, and `invoices` tables | [`PharmacyDatabase.java`](hospital/pharmacy/PharmacyDatabase.java), [`mysql_schema.sql`](sql/mysql_schema.sql) |
| **12% GST Billing & Receipts** | Automated invoice numbering (`INV-yyyyMMdd-HHmmss`), 12% GST calculation, persistent billing ledger, and print-ready tax receipts | [`Invoice.java`](hospital/pharmacy/Invoice.java), [`index.html`](webapp/index.html) |
| **Pure-Java AI Analytics Lab** | Real-time **Prescription Safety Classifier**, **Demand & Restock Forecaster**, and **Inventory Clustering** powered by `javaml.*` | [`PharmacyAI.java`](hospital/pharmacy/PharmacyAI.java), [`javaml/`](javaml/) |
| **Dual Interface (Web + CLI)** | Embedded 8-thread HTTP server (`http://localhost:8080`) with automatic port fallback (`8080–8089`) plus a 9-option interactive terminal menu | [`DispenserApp.java`](hospital/pharmacy/DispenserApp.java) |

---

## 📸 Interface Tour

### Main Medicines Inventory Dashboard
Real-time stock KPIs, live search, AI weekly demand indicators, and one-click **Dispense & Bill**, **Restock**, and **Delete** controls.

![Medicines Inventory Dashboard](screenshots/ss_02_dashboard.png)

### Authentication & AI Analytics Highlights

| Pharmacist Portal (`/login.html`) | Interactive AI Analytics Lab |
| :---: | :---: |
| ![Login Screen](screenshots/ss_01_login.png) | ![AI Analytics Lab](screenshots/ss_06_jlearn_ai.png) |

<details>
<summary><b>🔎 Click to expand more screenshots: Quick Restock, Printable 12% GST Invoice & Billing History</b></summary>

#### 1. Quick Restock Modal (`+10`, `+25`, `+50`, `+100` Presets)
![Quick Restock Modal](screenshots/ss_03_restock_modal.png)

#### 2. Printable Hospital Pharmacy GST Tax Invoice (12% GST)
![Printable GST Invoice](screenshots/ss_04_gst_invoice.png)

#### 3. Persistent MySQL Billing History & Revenue Ledger
![Billing History](screenshots/ss_05_billing_history.png)

</details>

---

## 🏗️ System Architecture

```mermaid
flowchart LR
    subgraph Client["Presentation Layer"]
        UI["🌐 Web Dashboard\nlogin.html · index.html · styles.css"]
        CLI["💻 Console CLI\nDispenserApp.java"]
    end

    subgraph Server["Web & Application Layer (8-Thread Pool)"]
        HTTP["⚡ PharmacyWebServer\n/auth-servlet · /pharmacy-servlet"]
        OOP["💊 OOP Inventory & Billing\nMedicalItem · Tablet · Liquid · Invoice"]
        ML["🧠 AI Analytics Engine\nPharmacyAI + javaml.*"]
    end

    subgraph Data["Data Layer (JDBC)"]
        DB[("🗄️ MySQL 9.3\npharmacy_db\nusers · medications · invoices")]
    end

    UI -- "HTTP + JSESSIONID Cookie" --> HTTP
    CLI -- "Direct Java Calls" --> OOP
    HTTP --> OOP
    HTTP --> ML
    OOP -- "PreparedStatement CRUD" --> DB
    HTTP -- "SHA-256 Auth" --> DB
```

<details>
<summary><b>📐 Click to view Architecture, UML Class & Database ER Diagrams</b></summary>

#### Three-Tier System Architecture
![System Architecture](diagrams/fig_3_1_architecture.png)

#### Object-Oriented Class Hierarchy (UML)
![UML Class Diagram](diagrams/fig_3_3_uml_class.png)

#### MySQL Entity-Relationship Schema (`pharmacy_db`)
![Database ER Diagram](diagrams/fig_3_4_er_diagram.png)

</details>

---

## 🚀 Quick Start

> [!IMPORTANT]
> Make sure **JDK 17+** and **MySQL Server 8.0 / 9.x** are installed and running before launching the app.

### 1. Clone the Repository
```bash
git clone <your-repository-url>
cd pharmacy-dispenser
```

### 2. Configure MySQL Credentials
Copy the template configuration file and enter your local MySQL credentials:
```bash
cp db.properties.example db.properties
```

Edit `db.properties` *(gitignored so your credentials stay local)*:
```properties
db.url=jdbc:mysql://localhost:3306/pharmacy_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
db.user=root
db.password=your_mysql_password
```

<details>
<summary><b>💡 Alternative: Configure via Environment Variables (No File Editing Required)</b></summary>

```bash
export MYSQL_URL="jdbc:mysql://localhost:3306/pharmacy_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
export MYSQL_USER="root"
export MYSQL_PASSWORD="your_mysql_password"
```

</details>

### 3. Compile and Run
Using the helper script:
```bash
./run.sh
```

Or compile and launch manually:
```bash
javac -cp ".:lib/*" hospital/pharmacy/*.java javaml/*/*.java
java -cp ".:lib/*" hospital.pharmacy.DispenserApp
```

> [!TIP]
> Pass `--web-only` to run headless without the interactive terminal menu:
> `java -cp ".:lib/*" hospital.pharmacy.DispenserApp --web-only`

### 4. Open in Browser
Visit **`http://localhost:8080`**

- **Default Demo Account** *(auto-seeded on first startup)*: `admin@pharmacy.com` / `Admin@123`
- You can also register any new pharmacist account directly on the **Create Account** tab.

---

## 🧠 AI Analytics Lab

The built-in **AI Analytics** tab runs pure-Java machine learning models from [`javaml/`](javaml/) with live sliders and instant model switching — no Python runtime required.

| Capability | Available Models | Preprocessing & Metrics |
| :--- | :--- | :--- |
| **1. Prescription Safety Predictor** | `LogisticRegression`, `RandomForestClassifier`, `DecisionTreeClassifier`, `GaussianNaiveBayes`, `KNNClassifier`, `SVM` | `StandardScaler` • Accuracy & F1 Score |
| **2. Demand & Restock Forecaster** | `LinearRegression`, `RidgeRegression`, `RandomForestRegressor`, `KNNRegressor` | 7–60 Day Horizon • RMSE & R² Score |
| **3. Smart Inventory Grouping** | `KMeansPlusPlus`, `KMeans`, `KMedoids`, `DBSCAN` | `MinMaxScaler` • Silhouette Score |

---

## 🔌 Servlet API Reference

<details>
<summary><b>📡 Click to expand HTTP Endpoints (<code>/auth-servlet</code> &amp; <code>/pharmacy-servlet</code>)</b></summary>

| Endpoint | Method | Action / Params | Description |
| :--- | :---: | :--- | :--- |
| `/auth-servlet` | `POST` | `action=login`, `email`, `password` | Authenticates SHA-256 hash and sets `HttpOnly` `JSESSIONID` cookie |
| `/auth-servlet` | `POST` | `action=register`, `fullName`, `email`, `password` | Creates a new pharmacist account in MySQL `users` and signs in |
| `/auth-servlet` | `POST` | `action=logout` | Invalidates server session and clears cookie |
| `/pharmacy-servlet` | `GET` | *(Authenticated)* | Returns full inventory JSON, KPIs, and saved MySQL invoices |
| `/pharmacy-servlet` | `POST` | `action=add` | Adds a new Tablet or Liquid medication to inventory & MySQL |
| `/pharmacy-servlet` | `POST` | `action=restock`, `id`, `qty` | Thread-safe `synchronized restock()` persisted to MySQL |
| `/pharmacy-servlet` | `POST` | `action=verify`, `id`, `dosage` | Validates prescribed dosage against standard strength |
| `/pharmacy-servlet` | `POST` | `action=dispense`, `id`, `qty`, `dosage`, `patientName` | Deducts stock, computes 12% GST invoice, saves to MySQL & returns receipt JSON |
| `/pharmacy-servlet` | `POST` | `action=delete` / `delete_invoice` | Removes a medication or invoice record from MySQL |
| `/pharmacy-servlet` | `POST` | `action=ai_safety` / `ai_forecast` / `ai_cluster` | Runs selected JLearn ML model and returns live metrics & predictions |

</details>

---

## 🗄️ Database Schema & Project Structure

<details>
<summary><b>🗃️ Click to view MySQL Schema (<code>sql/mysql_schema.sql</code>)</b></summary>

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

<details>
<summary><b>📂 Click to view Project Directory Tree</b></summary>

```text
pharmacy-dispenser/
├── hospital/pharmacy/           # Core Java backend (OOP, JDBC, HTTP server, Billing, AI)
│   ├── Dispenseable.java
│   ├── MedicalItem.java
│   ├── TabletMedication.java
│   ├── LiquidMedication.java
│   ├── Invoice.java
│   ├── PharmacyDatabase.java
│   ├── PharmacyInventory.java
│   ├── PharmacyAI.java
│   ├── PharmacyWebServer.java
│   └── DispenserApp.java
├── javaml/                      # Pure-Java Machine Learning library (classification, regression, clustering)
├── webapp/                      # Clean HTML5 / CSS3 / Vanilla JS frontend
│   ├── login.html
│   ├── index.html
│   ├── styles.css
│   └── WEB-INF/web.xml
├── sql/mysql_schema.sql         # Relational MySQL DDL schema
├── data/pharmacy_ai_training.csv
├── lib/mysql-connector-j-9.3.0.jar
├── diagrams/                    # Draw.io source files & PNG architecture/UML/ER diagrams
├── screenshots/                 # Application UI screenshots
├── db.properties.example        # Safe MySQL config template (db.properties is gitignored)
├── run.sh                       # One-command compile & launch script
├── Project_Report.md            # Detailed technical report
└── README.md
```

</details>

<details>
<summary><b>⌨️ Click to view Console CLI Menu Options (1–9)</b></summary>

1. View Full Inventory
2. Dispense Medication (Single Unit or Bulk Tablet Dispatch)
3. Verify Prescription Dosage
4. Check Low-Stock Alerts
5. Estimate Total Restock Cost
6. Add New Medication
7. Restock Medication
8. Delete Medication
9. Exit System

</details>

---

## 📖 Documentation

For the complete architecture breakdown, algorithms, source code walkthrough, diagrams, and test results, see **[`Project_Report.md`](Project_Report.md)**.
