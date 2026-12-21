# PlaceTrack — Student Placement Management System

A complete, full-stack **Student Placement Management System** built with **Java 17**, **Spring Boot**, **Spring Data JPA**, **Spring Security**, **MySQL**, and a responsive **HTML / CSS / JavaScript** frontend.

---

## Features

### Student Portal
1. **Registration & Authentication** — Secure student sign-up and login with BCrypt password hashing.
2. **Student Dashboard** — Profile completion meter, CGPA & backlog summary, placement offer banner, eligible open jobs, and recent applications.
3. **Profile Management** — Edit personal details, skills, career summary, LinkedIn/GitHub/Portfolio links.
4. **Academic Details** — Manage 10th/12th scores, degree, specialization, current semester, CGPA, and active/total backlogs.
5. **Resume Upload** — Drag-and-drop or browse PDF, DOC, and DOCX resumes (up to 5 MB) with download and delete support.
6. **Job Listings & Eligibility Matching** — Search and filter campus drives (`Full-Time`, `Internship`, `PPO`) and automatically see whether you meet CGPA, backlog, and department requirements.
7. **Job Applications & Status Tracking** — Apply with an optional cover note, track real-time status updates (`Applied`, `Under Review`, `Shortlisted`, `Interview Scheduled`, `Selected`, `Rejected`), view interview dates & coordinator remarks, or withdraw an active application.

### Admin Portal
1. **Admin Dashboard** — Real-time KPIs, application pipeline breakdown, and department-wise placement rates.
2. **Company Management** — Add, edit, search, and delete recruiting partner companies.
3. **Job Listings Management** — Post new drives, configure eligibility rules (Min CGPA, Max Backlogs, Eligible Departments), open/close drives, or delete listings.
4. **Application Review** — Filter applications by job, status, or student; download student resumes; update selection status, schedule interviews, and leave coordinator remarks.
5. **Students Directory** — Search all students, check academic records, download resumes, and view placement status.
6. **Placement Reports & Statistics** — Department-wise placement stats, company hiring metrics, salary package summary (Highest / Average / Lowest LPA), and **1-click CSV export**.

---

## Tech Stack

- **Backend:** Java 17, Spring Boot 4.2.0, Spring Web MVC, Spring Data JPA, Spring Security, Jakarta Validation
- **Database:** MySQL 8.0 (`H2` in-memory MySQL mode used for automated tests)
- **Build Tool:** Maven (via included `./mvnw` / `mvnw.cmd` Maven Wrapper)
- **Frontend:** Vanilla HTML5, CSS3, ES6 JavaScript (served statically from `src/main/resources/static`)

---

## Prerequisites

1. **Java 17 or newer** (e.g. Eclipse Temurin JDK 17 or 21)
2. **MySQL Server 8.0** running locally on port `3306`
3. **Maven** *(optional — the included `mvnw.cmd` / `./mvnw` wrapper downloads Apache Maven automatically on first run)*

---

## Step-by-Step Setup & Running (Beginner Friendly)

### 1. Start MySQL and Check Credentials
Make sure your MySQL Server is running on `localhost:3306`.

The application is pre-configured in `src/main/resources/application.properties` to auto-create the database `student_placement_db`:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/student_placement_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}
```

If your MySQL username or password is different from `root` / `root`, either:
- Edit `src/main/resources/application.properties`, **or**
- Set environment variables in PowerShell before running:
  ```powershell
  $env:DB_USERNAME="your_mysql_user"
  $env:DB_PASSWORD="your_mysql_password"
  ```

### 2. Run Automated Tests
Run the full test suite (uses an isolated in-memory H2 database in MySQL mode, so it runs even if MySQL is stopped):

```powershell
.\mvnw.cmd test
```

*(On macOS/Linux: `./mvnw test`)*

### 3. Run the Application
Start the Spring Boot server (make sure MySQL is running first):

```powershell
.\mvnw.cmd spring-boot:run
```

Once started, open your browser and go to:

**http://localhost:8080**

---

## Demo Accounts (Seeded Automatically)

On first startup (when the `users` table is empty), sample students, companies, job listings, and applications are seeded automatically:

| Role | Email | Password | Notes |
| --- | --- | --- | --- |
| **Admin** | `admin@placement.edu` | `Admin@123` | Full coordinator portal access |
| **Student** | `aarav@student.edu` | `Student@123` | CS, CGPA 8.75, 0 backlogs |
| **Student** | `priya@student.edu` | `Student@123` | IT, CGPA 9.15, Placed @ FinEdge |
| **Student** | `rohan@student.edu` | `Student@123` | ECE, CGPA 7.40, 1 active backlog |
| **Student** | `sneha@student.edu` | `Student@123` | CS, CGPA 8.35, Placed @ TechNova |
| **Student** | `vikram@student.edu` | `Student@123` | ME, CGPA 7.10, 0 backlogs |

*(You can also click **"Use Student"** or **"Use Admin"** on the login page to auto-fill demo credentials, or register a brand-new student account.)*

---

## Key REST API Endpoints

| Area | Endpoint | Access |
| --- | --- | --- |
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` | Public / Session |
| Student | `GET /api/student/dashboard`, `GET/PUT /api/student/profile`, `PUT /api/student/academics` | `STUDENT` |
| Resume | `POST /api/student/resume`, `GET /api/student/resume`, `DELETE /api/student/resume` | `STUDENT` |
| Jobs | `GET /api/jobs`, `GET /api/jobs/{id}` | Authenticated |
| Applications | `POST /api/applications`, `GET /api/applications/my`, `PUT /api/applications/{id}/withdraw` | `STUDENT` |
| Admin | `GET /api/admin/dashboard`, `GET/POST/PUT/DELETE /api/admin/companies/**`, `GET/POST/PUT/PATCH/DELETE /api/admin/jobs/**` | `ADMIN` |
| Admin Review & Reports | `GET /api/admin/applications`, `PUT /api/admin/applications/{id}/status`, `GET /api/admin/students`, `GET /api/admin/reports`, `GET /api/admin/reports/export.csv` | `ADMIN` |
