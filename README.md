# SupplySync – Inventory & Order Management System

SupplySync is a full-stack Inventory and Order Management System built to simplify inventory tracking, product management, supplier operations, sales processing, and purchase order management.

## Technology Stack

- **Programming Language:** Java 17
- **Backend Framework:** Spring Boot 3
- **Security:** Spring Security, JWT Authentication, Role-Based Access Control
- **Database:** H2 / MySQL
- **ORM:** Spring Data JPA
- **Frontend:** React 18
- **Containerization:** Docker
- **Architecture:** Microservices

## Features

### User Management
- Role-Based Access Control (Admin, Manager, Staff)
- User Management
- Secure Authentication and Authorization

### Inventory Management
- Interactive Dashboard
- Low-Stock Alerts
- Add, Edit, and Remove Products
- Product Search and Pagination
- Product Category Management
- Supplier Management
- Stock Adjustment
- Stock Movement History
- CSV Inventory Export

### Order Management
- Sales Order Management
- Shopping Cart Functionality
- Order Shipping and Delivery Management
- Order Cancellation with Automatic Stock Restoration
- Invoice Printing

### Purchase Management
- Purchase Order Creation
- Purchase Order Receiving
- Automatic Stock Updates After Receiving Purchase Orders

### User Interface
- Responsive User Interface
- Dark Mode Support

## Demo Credentials

The following demo accounts are available for testing the application.

| Role | Email | Password |
|---|---|---|
| Administrator | admin@supplysync.com | Admin@123 |
| Manager | manager@supplysync.com | Manager@123 |
| Staff | staff@supplysync.com | Staff@123 |

**Note:** These credentials are intended for demonstration purposes only.

## Installation and Setup

### Prerequisites

Make sure the following software is installed:

- Java JDK 17 or later
- Apache Maven
- Node.js 18 or later (for frontend development)
- Docker (optional)
- MySQL (optional)

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/SupplySync-Inventory-Order-Management.git
cd SupplySync-Inventory-Order-Management
```

### 2. Run the Backend

Navigate to the backend directory:

```bash
cd backend
mvn spring-boot:run
```

Open the application in your browser:

http://localhost:8081

The application uses an H2 file-based database by default. No separate database installation is required.

The frontend is already built and included in the backend application.

### 3. Run with MySQL

Configure the following environment variables:

- `DB_USER`
- `DB_PASSWORD`

Run the backend using the MySQL profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

### 4. Run the Full Microservices Environment

From the project root directory, execute:

```bash
docker compose up --build
```

Access the application through:

http://localhost:8000

### 5. Run the Frontend Separately

For frontend development, make sure Node.js 18 or later is installed.

```bash
cd frontend
npm install
npm run dev
```

Open:

http://localhost:5173

To generate a production build:

```bash
npm run build
```

### 6. Run Tests

Execute the following commands:

```bash
cd backend
mvn test
```

## Advanced Features

- JWT Access Tokens with 15-Minute Expiration
- Rotating Refresh Tokens
- OTP-Based Password Reset
- Login Rate Limiting
- Audit Logging
- Swagger API Documentation
- Application Health Monitoring
- Automated GitHub Actions CI Workflow

## API Documentation and Monitoring

**Swagger UI:**

http://localhost:8081/swagger-ui.html

**Health Check:**

http://localhost:8081/actuator/health

## Email Configuration

For password reset functionality, configure the following environment variables:

```properties
SPRING_MAIL_HOST=
SPRING_MAIL_PORT=
SPRING_MAIL_USERNAME=
SPRING_MAIL_PASSWORD=
```

If email is not configured, the password reset OTP is displayed in the backend console.

For production deployment, set:

```properties
OTP_LOG=false
```

## System Architecture

SupplySync follows a microservices-based architecture.

```text
                       Browser
                          |
                    API Gateway
                      (Port 8000)
                          |
                     Core Service
               (Inventory, Orders, Auth)
                          |
                    MySQL / Redis
                          |
                Notification Service
                          |
                        Kafka
```

**Standalone Backend Mode:**

Running `mvn spring-boot:run` from the backend directory starts only the core service on port 8081.

Kafka-based notification functionality is not available in this standalone mode.

Notification alerts are stored in memory and are reset when the service restarts.

## Production Deployment and Security

Before deploying the application:

1. Replace the default JWT secret with a strong, secure secret.
2. Set `app.seed=false` to disable demo data initialization.
3. Configure production database credentials.
4. Disable demo accounts and default passwords.
5. Never expose passwords, JWT secrets, or sensitive configuration in GitHub.
6. Configure production email settings.
7. Set `OTP_LOG=false` in production.

## Continuous Integration

This project includes a GitHub Actions workflow for Continuous Integration (CI), helping automate project build and testing processes.

## Project Structure

```text
SupplySync/
├── .github/
│   └── workflows/
├── gateway/
├── backend/
│   ├── src/
│   └── pom.xml
├── frontend/
│   ├── src/
│   └── package.json
├── Dockerfile
└── docker-compose.yml
```

## Author

**Ushir Krushna**

## License

This project is developed for educational, learning, and portfolio purposes.
