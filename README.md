# Event Management System

A full-stack event management web application built with a pure Java HTTP backend, MySQL database, and a plain HTML/CSS/JS frontend — no frameworks.

> ⚠️ **Work in progress** — some features may be incomplete or subject to change.

---

## Tech Stack

| Layer      | Technology                                      |
|------------|-------------------------------------------------|
| Backend    | Java 17, `com.sun.net.httpserver` (no framework)|
| Database   | MySQL 8                                         |
| Frontend   | HTML + CSS + Vanilla JavaScript                 |
| Build tool | Maven 3.9+                                      |
| Container  | Docker + Docker Compose                         |

---

## Getting Started

### Option 1 — Docker (recommended)

This is the easiest way to run the full stack (com.app + database) with a single command.

**Prerequisites:** [Docker](https://docs.docker.com/get-docker/) and [Docker Compose](https://docs.docker.com/compose/install/) installed.

```bash
# Clone the repo and enter the project directory
git clone <your-repo-url>
cd project

# Build and start both the com.app and the database
docker compose up --build

# Run in detached (background) mode
docker compose up --build -d
```

The com.app will be available at **http://localhost:8080**

The database will be exposed at `localhost:3316` (mapped from container port 3306).

> On first start, Docker will automatically apply `src/main/resources/schema.sql` to initialize the database schema.

**Useful Docker commands:**

```bash
# View logs
docker compose logs -f

# View logs for a specific service
docker compose logs -f com.app
docker compose logs -f db

# Stop all containers
docker compose down

# Stop and remove volumes (resets the database)
docker compose down -v

# Rebuild the com.app image after code changes
docker compose up --build com.app
```

---

### Option 2 — Local Development (without Docker)

**Prerequisites:** Java 17+, Maven 3.9+, and a running MySQL 8 instance.

**1. Set up the database**

```bash
mysql -u root -p < src/main/resources/schema.sql
```

**2. Configure the database connection**

Update `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/eventdb
spring.datasource.username=root
spring.datasource.password=your_password_here
```

Or edit the credentials directly in `src/main/java/com/com.app/database/DatabaseConnection.java`.

**3. Build the project**

```bash
mvn clean package
```

**4. Run the application**

```bash
# Using Maven
mvn exec:java -Dexec.mainClass="com.app.EventManagementApplication"

# Or run the built JAR directly
java -jar target/event-management-1.0-SNAPSHOT.jar
```

**5. Open in IntelliJ IDEA**

- **File → Open** → select the `project/` folder
- IntelliJ will auto-detect the `pom.xml`
- Wait for Maven dependencies to download
- Run `com.app.EventManagementApplication`

The server starts at **http://localhost:8080**

---

## Project Structure

```
project/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── frontend/
│   ├── index.html
│   ├── css/
│   │   └── groups.css
│   ├── js/
│   │   ├── api.js          ← central fetch helper
│   │   ├── auth.js         ← login / register
│   │   ├── events.js       ← events page
│   │   ├── groups.js       ← groups page
│   │   ├── tasks.js        ← tasks page
│   │   ├── admin.js        ← admin dashboard
│   │   └── com.app.js          ← router & boot
│   └── views/
│       ├── GroupCreatePage.html
│       ├── GroupEditPage.html
│       ├── GroupMemberList.html
│       ├── GroupPage.html
│       └── ReviewPage.html
└── src/main/java/com/com.app/
    ├── EventManagementApplication.java   ← entry point
    ├── database/
    │   └── DatabaseConnection.java
    ├── models/
    │   ├── User.java
    │   ├── Event.java
    │   ├── Group.java
    │   ├── GroupMember.java
    │   ├── Task.java
    │   ├── Review.java
    │   ├── Participant.java
    │   ├── Organizer.java
    │   ├── Registration.java
    │   └── FreeDay.java
    ├── controllers/
    │   ├── AuthController.java           ← /api/auth/*
    │   ├── UserController.java           ← /api/users
    │   ├── EventController.java          ← /api/events
    │   ├── GroupController.java          ← /api/groups
    │   ├── TaskController.java           ← /api/tasks
    │   ├── ReviewController.java         ← /api/reviews
    │   ├── OrganizerController.java      ← /api/organizers
    │   ├── OverseerController.java       ← /api/overseers
    │   ├── ParticipantController.java    ← /api/participants
    │   └── AdminController.java          ← /api/admin/*
    ├── services/
    │   ├── GroupService.java
    │   └── ReviewService.java
    ├── dto/
    │   ├── GroupDTO.java
    │   ├── GroupMemberDTO.java
    │   └── ReviewDTO.java
    ├── repositories/
    │   ├── EventRepository.java
    │   ├── GroupRepository.java
    │   ├── GroupMemberRepository.java
    │   ├── ParticipantRepository.java
    │   ├── RegistrationRepository.java
    │   └── ReviewRepository.java
    └── util/
        ├── HttpUtil.java                 ← JSON helpers
        └── SessionManager.java           ← token-based sessions
```

---

## User Roles

The system supports five user types with different access levels:

| Role          | Description                              |
|---------------|------------------------------------------|
| `user`        | Default — basic access                   |
| `participant` | Can register for events, leave reviews   |
| `organizer`   | Can create and manage events and tasks   |
| `supervisor`  | Oversees events and participants         |
| `administrator` | Full access including admin dashboard  |

---

## API Endpoints

### Auth

| Method | Path               | Description          |
|--------|--------------------|----------------------|
| POST   | `/api/auth/register` | Register a new user |
| POST   | `/api/auth/login`    | Log in               |
| POST   | `/api/auth/logout`   | Log out              |
| GET    | `/api/auth/me`       | Current user info    |

### Users

| Method          | Path             | Description            |
|-----------------|------------------|------------------------|
| GET             | `/api/users`     | List all users         |
| GET/PUT/DELETE  | `/api/users/{id}` | Get / Update / Delete user |

### Events

| Method         | Path               | Description                   |
|----------------|--------------------|-------------------------------|
| GET/POST       | `/api/events`      | List / Create events          |
| GET/PUT/DELETE | `/api/events/{id}` | Get / Update / Delete event   |

### Groups

| Method      | Path                      | Description           |
|-------------|---------------------------|-----------------------|
| GET/POST    | `/api/groups`             | List / Create groups  |
| GET/DELETE  | `/api/groups/{id}`        | Get / Delete group    |
| GET         | `/api/groups/{id}/members` | List group members   |

### Tasks

| Method         | Path             | Description                  |
|----------------|------------------|------------------------------|
| GET/POST       | `/api/tasks`     | List / Create tasks          |
| GET/PUT/DELETE | `/api/tasks/{id}` | Get / Update / Delete task  |

### Reviews

| Method   | Path                       | Description              |
|----------|----------------------------|--------------------------|
| GET/POST | `/api/reviews`             | List / Create reviews    |
| GET      | `/api/reviews/event/{id}`  | Reviews for a specific event |

### Admin (admin role required)

| Method | Path               | Description              |
|--------|--------------------|--------------------------|
| GET    | `/api/admin/stats` | Dashboard statistics     |
| GET    | `/api/admin/users` | All users                |

---

## Database

The schema is defined in `src/main/resources/schema.sql` and is auto-applied on first Docker run. Key tables:

- `users` — base user table with a `user_type` enum
- `administrators`, `supervisors`, `participants`, `organizers` — role-specific extension tables
- `events` — event records
- `groups` / `group_members` — group management
- `tasks` — tasks linked to events
- `reviews` — participant reviews of events
- `registrations` — event registrations
- `free_days` — free/unavailable days

---

## Dependencies

| Dependency           | Version   | Purpose                  |
|----------------------|-----------|--------------------------|
| Spring Boot Web      | 3.2.4     | HTTP server              |
| Spring Data JPA      | 3.2.4     | Data access              |
| MySQL Connector/J    | (managed) | MySQL driver             |
| Gson                 | 2.10.1    | JSON serialization       |
| jBCrypt              | 0.4       | Password hashing         |
| Lombok               | (managed) | Boilerplate reduction    |
| H2 Database          | (managed) | In-memory DB for testing |