# 🎓 Smart Placement Portal — AI-Powered

> A full-stack college placement portal built with **Java**, **MySQL**, **Groq AI**, and **JavaMail** — featuring an AI Resume Scorer, AI Chatbot, Email Notifications, and beautiful animated UI.

---

## 🌟 Live Features

| Feature | Description |
|---|---|
| 🔐 Role-Based Login | Student, Recruiter, Admin with BCrypt password hashing |
| 💼 Job Listings | Real jobs loaded from MySQL database |
| 📨 Apply Now | One-click apply with email confirmation |
| 🤖 AI Resume Scorer | Groq AI scores resume out of 100 with tips |
| 💬 AI Chatbot | PlacementBot — AI career assistant |
| 📄 PDF Resume Upload | Upload and manage multiple resumes |
| 👤 Student Profile | Edit CGPA, skills, LinkedIn, GitHub |
| 🔍 Search & Filter | Filter jobs by title, CGPA, location |
| 📊 Admin Dashboard | Analytics charts — placement rate, status breakdown |
| 📧 Email Notifications | Auto email on registration and job application |

---

## 🛠️ Tech Stack

```
Backend   →  Java (Built-in HttpServer, no framework)
Database  →  MySQL + JDBC (PreparedStatement)
Security  →  BCrypt Password Hashing (jBCrypt)
AI        →  Groq AI API (llama-3.1-8b-instant)
Email     →  JavaMail API + Gmail SMTP
Frontend  →  HTML, CSS, JavaScript (Vanilla)
```

---

## 📸 Screenshots

### Student Dashboard
- Beautiful animated welcome card
- Real-time job listings from MySQL
- Search and filter jobs instantly
- AI Chatbot floating button

### Admin Dashboard  
- Placement rate ring chart
- Application status breakdown
- Top companies bar chart
- Complete applications table

---

## 🚀 Getting Started

### Prerequisites
- Java JDK 11+
- MySQL 8.0+
- Groq API Key (free at console.groq.com)
- Gmail account with App Password

### Required JAR Files
Download and place in project root:
- `mysql-connector-j-8.3.0.jar`
- `bcrypt.jar` (jBCrypt 0.4)
- `mail.jar` (jakarta.mail-2.0.1)
- `activation.jar` (jakarta.activation-api-2.0.1)
- `activation-impl.jar` (jakarta.activation-2.0.1)

### Database Setup

```sql
CREATE DATABASE placement_portal;
USE placement_portal;

CREATE TABLE users (
  id       INT PRIMARY KEY AUTO_INCREMENT,
  name     VARCHAR(100) NOT NULL,
  email    VARCHAR(100) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,
  role     ENUM('student','recruiter','admin') DEFAULT 'student'
);

CREATE TABLE students (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  user_id     INT UNIQUE,
  roll_no     VARCHAR(50),
  branch      VARCHAR(100),
  cgpa        DECIMAL(4,2),
  phone       VARCHAR(15),
  skills      TEXT,
  linkedin_url VARCHAR(255),
  github_url   VARCHAR(255),
  FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE jobs (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  recruiter_id INT,
  company     VARCHAR(100),
  title       VARCHAR(100),
  location    VARCHAR(100),
  salary_lpa  DECIMAL(5,2),
  min_cgpa    DECIMAL(4,2),
  skills_req  TEXT,
  is_active   BOOLEAN DEFAULT TRUE,
  posted_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE applications (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  student_id   INT,
  student_name VARCHAR(100),
  roll_no      VARCHAR(50),
  job_title    VARCHAR(100),
  company      VARCHAR(100),
  location     VARCHAR(100),
  salary_lpa   VARCHAR(20),
  status       ENUM('Applied','Shortlisted','Selected','Rejected') DEFAULT 'Applied',
  applied_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE resumes (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  student_id   INT,
  student_name VARCHAR(100),
  file_name    VARCHAR(255),
  file_path    VARCHAR(255),
  file_size    VARCHAR(50),
  uploaded_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Configuration

Copy `config.example.properties` to `config.properties` and fill in your details:

```properties
db.url=jdbc:mysql://localhost:3306/placement_portal
db.user=root
db.password=YOUR_MYSQL_PASSWORD

groq.api.key=YOUR_GROQ_API_KEY

gmail.email=YOUR_GMAIL
gmail.password=YOUR_APP_PASSWORD
```

### Compile

```bash
javac -cp ".;mysql-connector-j-8.3.0.jar;bcrypt.jar;mail.jar;activation.jar;activation-impl.jar" Main.java UserDAO.java AIService.java PasswordUtil.java EmailService.java
```

### Run

```bash
java -cp ".;mysql-connector-j-8.3.0.jar;bcrypt.jar;mail.jar;activation.jar;activation-impl.jar" Main
```

Open browser: `http://localhost:8080`

---

## 👥 Default Test Accounts

| Role | Email | Password |
|---|---|---|
| Student | student@test.com | 123456 |
| Recruiter | recruiter@test.com | 123456 |
| Admin | admin@test.com | 123456 |

---

## 📁 Project Structure

```
PlacementPortal/
├── Main.java                  # Server + all route handlers
├── UserDAO.java               # Database operations
├── AIService.java             # Groq AI integration
├── EmailService.java          # JavaMail email sending
├── PasswordUtil.java          # BCrypt password hashing
├── index.html                 # Home / Login page
├── register.html              # Registration page
├── ai-score.html              # AI Resume Scorer page
├── upload-resume.html         # PDF upload page
├── profile.html               # Student profile edit page
├── config.properties          # ⚠️ Secret config (gitignored)
├── config.example.properties  # Safe config template
├── .gitignore                 # Git ignore rules
└── uploads/
    └── resumes/               # Uploaded PDF resumes
```

---

## 🔒 Security Features

- **BCrypt** password hashing with salt factor 12
- **JDBC PreparedStatement** — SQL injection prevention
- **Session-based** authentication with secure cookies
- **Config file** separation — no hardcoded credentials
- **Role-based access** control (Student / Recruiter / Admin)

---

## 🤖 AI Features

### AI Resume Scorer
- Paste resume text → Groq AI analyzes it
- Returns ATS score out of 100
- Level: Excellent / Good / Average / Poor
- 3 personalized improvement tips
- Skills found vs missing sections

### PlacementBot Chatbot
- Floating chat button on dashboard
- Powered by Groq AI (llama-3.1-8b-instant)
- Answers career advice, resume tips, interview questions
- Personalized responses with student's name

---

## 📧 Email Notifications

Automated emails sent for:
- ✅ Welcome email on registration
- ✅ Application confirmation when student applies
- ✅ Shortlist notification
- ✅ Selection congratulations

---

## 🎯 Interview Talking Points

> "I built an AI-Powered Smart Placement Portal using Java, MySQL and HTML CSS JavaScript. It has 3 user roles — Student, Recruiter and Admin. Key features include an AI Resume Scorer using Groq AI API that gives ATS score out of 100, automated email notifications using JavaMail when students apply for jobs, BCrypt password hashing for security, PDF resume upload, and an admin analytics dashboard with CSS charts. Everything runs on Java's built-in HTTP server with cookie-based session management and JDBC PreparedStatement for SQL injection prevention."

---

## 👨‍💻 Developer

**Rohan Pawar**
- GitHub: [@rohanpawar11](https://github.com/rohanpawar11)

---

## ⭐ Give it a Star!

If you found this project helpful, please give it a ⭐ on GitHub!
