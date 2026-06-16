# Nayan Eye Care - Technical Specification (Root)

This document serves as the comprehensive technical reference for the Nayan Eye Care platform.

## 🚀 System Overview
Nayan Eye Care is a full-stack enterprise resource planning (ERP) and e-commerce platform specifically designed for eyewear retail. It manages inventory, sales, customer relationships, and supplier interactions.

### Versioning
- **Current Version**: 2.1.0
- **Release Status**: Stable / Active Development
- **Last Significant Update**: April 16, 2026

## 🛠️ Technical Stack

### Frontend Architecture
- **Framework**: React 18.3.1
- **Language**: TypeScript 5.5.3
- **Build System**: Vite 5.4.2
- **State Management**: React Hooks
- **Styling**: Tailwind CSS 3.4.1
- **Icons**: Lucide React
- **Reporting**: jsPDF, XLSX (SheetJS), Chart.js

### Backend Architecture
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17 (with compatibility support for Java 26 experimental features)
- **Security**: Spring Security 6.x with JWT (Stateless)
- **Database**: MySQL 8.0+
- **Persistence**: Spring Data JPA / Hibernate
- **Build Tool**: Maven 3.9.9

## 🗄️ Database Configuration

The application has transitioned from H2 to **MySQL** for production-grade reliability.

### Connection Details (`application.properties`)
- **JDBC URL**: `jdbc:mysql://localhost:3306/nayan-db`
- **Username**: `root`
- **Password**: `root`
- **Driver**: `com.mysql.cj.jdbc.Driver`
- **Dialect**: `org.hibernate.dialect.MySQLDialect`

### Table Schema Summary
- **Users**: Authentication and profile data (Role: CUSTOMER, SUPPLIER).
- **Purchases**: Records of stock acquisition from suppliers.
- **Bulk Purchases**: Grouped purchase events with multiple items.
- **Inventory**: Real-time stock levels, movement history, and categorization.
- **Billing**: Sales records with customer details and line items.

## 🏃 Development & Deployment

### Unified Startup
To launch the entire stack (MySQL start -> Spring Boot -> Vite):
```bash
npm run dev:full
```

### Script Reference
| Script             | Command                | Purpose                              |
|--------------------|------------------------|--------------------------------------|
| `dev`              | `vite`                 | Starts frontend only                 |
| `dev:full`         | `node start-dev.js`    | Starts everything automatically      |
| `start:mysql`      | `powershell ...`       | Starts MySQL service (Windows)       |
| `start:springboot` | `mvn spring-boot:run`  | Starts backend only                  |
| `seed:all`         | `node generate...`     | Populates database with sample data  |

## 📁 Repository Structure

```
.
├── src/                    # Frontend React code
├── src/main/java/          # Backend Java code
├── docs/                   # Detailed documentation (Ref: docs/README.md)
├── data/                   # SQL scripts and backup records
├── apache-maven-3.9.9/     # Embedded Maven build system
├── start-dev.js            # Unified orchestrator script
└── pom.xml                 # Maven configuration
```

## 🔐 Security Model
- **JWT**: Tokens expire in 24 hours (`86400000` ms).
- **OTP**: WhatsApp-based verification for mobile authentication.
- **CORS**: Restricted to `http://localhost:5173` for development safety.

## 🤝 Contribution Guidelines
1. **Branching**: Use `feature/` or `fix/` prefixes.
2. **Setup**: Follow the [Environment Setup Guide](DEV_ENVIRONMENT_SETUP.md).
3. **Docs**: Update [docs/README.md](docs/README.md) for any architectural changes.

---
*© 2026 Nayan Eye Care Systems*