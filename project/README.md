# Event Management System

A full MVC Java project with a pure Java HTTP backend and HTML/CSS/JS frontend.

## Stack
- **Backend**: Pure Java 17 (`com.sun.net.httpserver`) — no framework
- **Database**: MySQL
- **Frontend**: HTML + CSS + JavaScript (no framework)
- **Build**: Maven

---

## Setup Instructions

### 1. Database
1. Start MySQL and run the schema:
```bash
mysql -u root -p < src/main/resources/schema.sql
```
2. Edit `src/main/java/com/com.app/database/DatabaseConnection.java` and set your MySQL credentials:
```java
private static final String USER     = "root";
private static final String PASSWORD = "your_password_here";
```

### 2. Build
Open the project in IntelliJ IDEA:
- **File → Open** → select the `project/` folder
- IntelliJ will auto-detect the Maven `pom.xml`
- Wait for dependencies to download

Or build from the terminal:
```bash
mvn clean package
```

### 3. Run
In IntelliJ: Run `com.app.EventManagementApplication`

Or from terminal:
```bash
mvn exec:java -Dexec.mainClass="com.app.EventManagementApplication"
```

The server starts at **http://localhost:8080**

---

## Project Structure
```
project/
├── pom.xml
├── frontend/
│   ├── index.html
│   ├── css/
│   │   └── style.css
│   └── js/
│       ├── api.js        ← central fetch helper
│       ├── auth.js       ← login / register
│       ├── events.js     ← events page
│       ├── groups.js     ← groups page
│       ├── tasks.js      ← tasks page
│       ├── admin.js      ← admin dashboard
│       └── com.app.js        ← router & boot
└── src/main/java/com/com.app/
    ├── Main.java                    ← HTTP server entry point
    ├── database/
    │   └── DatabaseConnection.java
    ├── models/
    │   ├── User.java
    │   ├── Event.java
    │   ├── Group.java
    │   ├── Task.java
    │   ├── Review.java
    │   └── Registracion.java
    ├── controllers/
    │   ├── AuthController.java      ← POST /api/auth/login|logout|register
    │   ├── UserController.java      ← CRUD /api/users
    │   ├── EventController.java     ← CRUD /api/events
    │   ├── GroupController.java     ← CRUD /api/groups
    │   ├── TaskController.java      ← CRUD /api/tasks
    │   ├── ReviewController.java    ← CRUD /api/reviews
    │   ├── OrganizerController.java ← GET  /api/organizers
    │   ├── OverseerController.java  ← GET  /api/overseers
    │   ├── ParticipantController.java ← GET /api/participants
    │   └── AdminController.java     ← GET  /api/admin/*
    └── util/
        ├── HttpUtil.java            ← JSON send/parse helpers
        └── SessionManager.java      ← token-based sessions
```

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | /api/auth/register | Register new user |
| POST | /api/auth/login | Login |
| POST | /api/auth/logout | Logout |
| GET | /api/auth/me | Current user info |
| GET/POST | /api/events | List / Create events |
| GET/PUT/DELETE | /api/events/{id} | Get / Update / Delete event |
| GET/POST | /api/groups | List / Create groups |
| GET/DELETE | /api/groups/{id} | Get / Delete group |
| GET | /api/groups/{id}/members | Group members |
| GET/POST | /api/tasks | List / Create tasks |
| GET/PUT/DELETE | /api/tasks/{id} | Get / Update / Delete task |
| GET/POST | /api/reviews | List / Create reviews |
| GET | /api/reviews/event/{id} | Reviews for an event |
| GET | /api/users | All users |
| GET/PUT/DELETE | /api/users/{id} | User CRUD |
| GET | /api/admin/stats | Dashboard stats (admin only) |
| GET | /api/admin/users | All users (admin only) |
