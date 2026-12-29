# SupplySync - Inventory & Order Management
Java 17, Spring Boot 3, Spring Security (JWT, roles), Spring Data JPA, H2/MySQL, React 18, Docker

## Features
Roles (Admin/Manager/Staff), dashboard, low-stock alerts, product add/edit/remove/search/pagination, CSV export,
categories, suppliers, stock adjustment + history, sales orders (cart, ship, deliver, cancel with restock),
invoice print, purchase orders (receive adds stock), user management, dark mode.

## Demo logins
admin@supplysync.com / Admin@123
manager@supplysync.com / Manager@123
staff@supplysync.com / Staff@123

## Kase run karaycha
Lagel: JDK 17+ ani Maven (kiwa IntelliJ IDEA madhe `backend` folder open kara).

    cd backend
    mvn spring-boot:run

Browser madhe http://localhost:8081 ughda. Database: H2 file (kahi install nako). Frontend aadhich build kelela aahe.

MySQL sathi: `mvn spring-boot:run -Dspring-boot.run.profiles=mysql` (DB_USER, DB_PASSWORD set kara)
Full microservice setup: `docker compose up --build` mag http://localhost:8000
Frontend badlaycha asel (Node 18+): `cd frontend && npm install && npm run dev` (http://localhost:5173), mag `npm run build`
Tests: `cd backend && mvn test`

GitHub / live deploy karnya aadhi: JWT_SECRET badla ani `app.seed=false` kara (demo passwords band).

## Advanced features
Access token (15 min) + rotating refresh token, OTP password reset, login rate limit, audit log,
Swagger UI (/swagger-ui.html), health check (/actuator/health), GitHub Actions CI.

Password reset OTP: mail configure nasel tar OTP backend console madhe disto.
Real email sathi SPRING_MAIL_HOST, SPRING_MAIL_PORT, SPRING_MAIL_USERNAME, SPRING_MAIL_PASSWORD set kara.
Live deploy madhe OTP_LOG=false theva.

## Architecture
    Browser -> API Gateway (8000) -> core service (inventory, orders, auth) -> MySQL, Redis
                                  -> notification service <- Kafka <- core service
`mvn spring-boot:run` (backend folder) fakta core service chalavto (8081); Kafka alerts tya mode madhe nahit.
Notification alerts memory madhe rahatat (restart nantar reset).
