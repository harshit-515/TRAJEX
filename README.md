<div align="center">

# TRAJEX

### Your AI-Powered Roadmap to Becoming Job-Ready.

Discover your skill gaps. Build your personalized roadmap. Prepare for your future career.

<br>

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?style=for-the-badge&logo=javascript&logoColor=black)

![HTML5](https://img.shields.io/badge/HTML5-E34F26?style=for-the-badge&logo=html5&logoColor=white)
![CSS3](https://img.shields.io/badge/CSS3-1572B6?style=for-the-badge&logo=css&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![Gemini](https://img.shields.io/badge/Google_Gemini-8E75B2?style=for-the-badge&logo=googlegemini&logoColor=white)

![Maven](https://img.shields.io/badge/Apache_Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit-25A162?style=for-the-badge&logo=junit5&logoColor=white)
![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)

<br>

[Overview](#overview) •
[Features](#features) •
[Architecture](#system-architecture) •
[Installation](#getting-started) •
[API](#api-documentation) •
[Testing](#testing) •
[Team](#team)

</div>

---

## Overview

TRAJEX is an AI-powered career preparation and job-readiness platform designed to help students understand their current skills and prepare for their target careers.

The platform combines role-specific assessments, skill gap analysis, personalized learning roadmaps, progress tracking and AI-assisted career guidance.

Students can identify the skills they need, measure their current proficiency and follow a structured learning path toward their career goals.

## Problem Statement

Students preparing for placements and internships frequently face challenges such as:

- Uncertainty about the skills required for a particular job role.
- Difficulty identifying their strengths and weaknesses.
- Lack of a structured learning roadmap.
- Difficulty finding relevant learning resources.
- Limited visibility into their career readiness.
- Lack of personalized career guidance.

TRAJEX addresses these challenges through a single platform that connects assessment results with actionable learning recommendations.

---

## Features

### User Authentication

- User registration and login.
- JWT-based authentication.
- Password hashing.
- Email-based password recovery.
- Expiring, single-use password reset tokens.
- JWT invalidation after password reset.
- Authentication rate limiting.
- Role-based access control.

### Career Selection

- Target job role selection.
- Role-specific skill requirements.
- Career profile management.
- Personalized preparation experience.

### Skill Assessment

- Role-based assessment questions.
- Multiple-choice questions.
- Question difficulty levels.
- Assessment draft restoration in supported browser sessions.
- Automatic assessment evaluation.
- Assessment history.

### Skill Gap Analysis

- Skill-wise performance evaluation.
- Comparison against target role requirements.
- Identification of weak skills.
- Personalized improvement recommendations.
- Career readiness evaluation.

### Personalized Learning Roadmap

- Automatically generated learning steps.
- Skill-based learning priorities.
- Recommended learning resources.
- Step completion tracking.
- Personalized next-step recommendations.

### Progress Dashboard

- Assessment performance.
- Job readiness score.
- Roadmap completion percentage.
- Skills requiring improvement.
- Learning progress monitoring.

### AI Career Coach

Powered by Google Gemini.

- Personalized career guidance.
- Skill improvement suggestions.
- Learning recommendations.
- Career-related question answering.
- Guidance based on the user's learning context.

---

## How It Works

| Step | User Activity | Platform Response |
|------|---------------|-------------------|
| 01 | Create an account | Creates a personal profile |
| 02 | Select a target career | Identifies required skills |
| 03 | Take an assessment | Evaluates current proficiency |
| 04 | View results | Calculates performance |
| 05 | Review skill gaps | Identifies improvement areas |
| 06 | Generate a roadmap | Creates a personalized learning path |
| 07 | Complete learning steps | Updates progress |
| 08 | Consult the AI Coach | Provides contextual guidance |
| 09 | Reassess skills | Measures improvement |

---

## Technology Stack

| Category | Technologies |
|----------|--------------|
| Frontend | HTML5, CSS3, JavaScript |
| Backend | Java 21, Spring Boot |
| Security | Spring Security, JWT |
| Database | PostgreSQL |
| Data Access | Spring Data JPA, Hibernate, JDBC |
| Artificial Intelligence | Google Gemini API |
| Email | Spring Mail, SMTP |
| Build Tool | Apache Maven |
| Backend Testing | JUnit, Mockito, MockMvc |
| API Testing | Postman |
| Version Control | Git, GitHub |
| Development Tools | VS Code, pgAdmin |

---

## System Architecture

TRAJEX follows a layered client-server architecture with REST APIs connecting the frontend and backend.

```mermaid
flowchart TD
    A[Student] --> B[Web Frontend]
    B --> C[REST APIs]
    C --> D[Spring Security and JWT]
    D --> E[Application Services]

    E --> F[Assessment Engine]
    E --> G[Skill Gap Analysis]
    E --> H[Learning Roadmap]
    E --> I[AI Career Coach]
    E --> J[Authentication Services]

    F --> K[(PostgreSQL)]
    G --> K
    H --> K
    J --> K

    I --> L[Google Gemini API]
    J --> M[SMTP Email Service]
```

### Application Layers

| Layer | Responsibility |
|-------|----------------|
| Presentation | User interface and browser interactions |
| Controller | HTTP request and response handling |
| Security | Authentication and authorization |
| Service | Business logic and application workflows |
| Repository | Database operations |
| Database | Persistent application data |
| External Services | AI assistance and email delivery |

---

## Project Structure

```text
TRAJEX/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/trajex/backend/
│   │   │   └── resources/
│   │   └── test/
│   │       └── java/com/trajex/backend/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── frontend/
│   ├── index.html
│   └── src/
│       ├── js/
│       │   ├── pages/
│       │   ├── services/
│       │   └── utils/
│       └── pages/
│
├── .gitignore
└── README.md
```

---

## Getting Started

### Prerequisites

Install the following tools before running the project locally.

| Requirement | Version |
|-------------|---------|
| Java Development Kit | 21 or compatible newer JDK |
| PostgreSQL | 18 used during development |
| Maven | Included through Maven Wrapper |
| Git | Required for cloning |
| Browser | Modern JavaScript-compatible browser |
| VS Code | Recommended |

External services require valid SMTP credentials and a Google Gemini API key.

### 1. Clone the Repository

Repository access is required.

```bash
git clone https://github.com/harshit-515/TRAJEX.git
cd TRAJEX
```

### 2. Configure PostgreSQL

Create a local PostgreSQL database.

```sql
CREATE DATABASE trajex_db;
```

Initialize the required database schema and seed data using the project's database setup scripts or prepared database migration.

Creating the database alone does not populate the assessment questions, job roles, skills or learning resources.

### 3. Configure Environment Variables

The following environment variable names were detected in the backend configuration.

- `PORT`
- `TRAJEX_DB_PASSWORD`
- `TRAJEX_GEMINI_API_KEY`
- `TRAJEX_JWT_SECRET`
- `TRAJEX_MAIL_PASSWORD`
- `TRAJEX_MAIL_USERNAME`
- `TRAJEX_PROD_DB_PASSWORD`
- `TRAJEX_PROD_DB_URL`
- `TRAJEX_PROD_DB_USERNAME`
- `TRAJEX_PROD_GEMINI_API_KEY`
- `TRAJEX_PROD_JWT_ISSUER`
- `TRAJEX_PROD_JWT_SECRET`
- `TRAJEX_PROD_MAIL_PASSWORD`
- `TRAJEX_PROD_MAIL_USERNAME`

Configure the required values locally or through your deployment provider's environment settings.

> [!IMPORTANT]
> Never commit database credentials, JWT secrets, email passwords or AI API keys to version control.

### 4. Start the Backend

From the project root, run the following commands in Windows PowerShell.

```powershell
Set-Location .\backend

.\mvnw.cmd spring-boot:run
```

Default local backend address:

```text
http://localhost:8080
```

### 5. Start the Frontend

1. Open the frontend folder in VS Code.
2. Install the Live Server extension.
3. Open `index.html`.
4. Select **Open with Live Server**.

Default local frontend address:

```text
http://127.0.0.1:5500
```

Ensure the backend CORS configuration permits the frontend origin.

---

## API Documentation

TRAJEX exposes REST APIs for authentication, user profiles, assessments and career preparation.

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register a new account |
| POST | `/api/auth/login` | Authenticate a user |
| POST | `/api/auth/forgot-password` | Request password recovery |
| POST | `/api/auth/reset-password` | Reset a password using a token |

### User Profile

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/users/me` | Retrieve the authenticated user's profile |
| PUT | `/api/users/me` | Update the authenticated user's profile |

### Additional API Modules

| Module | Functionality |
|--------|---------------|
| Job Roles | Available career roles |
| Skills | Technical skill requirements |
| Role Skills | Mapping skills to target roles |
| Assessments | Assessment creation and submission |
| Results | Assessment scores and history |
| Skill Gap | Personalized skill analysis |
| Roadmap | Learning roadmap generation |
| Progress | Learning step management |
| AI Coach | Personalized AI guidance |

### Authentication Header

Protected endpoints require a valid JWT access token.

```http
Authorization: Bearer <access-token>
```

### HTTP Response Codes

| Status | Meaning |
|--------|---------|
| 200 | Successful request |
| 201 | Resource created |
| 400 | Invalid request |
| 401 | Authentication required or invalid token |
| 403 | Access denied |
| 404 | Resource not found |
| 409 | Resource conflict |
| 429 | Request rate limit exceeded |
| 500 | Internal server error |

---

## Security

TRAJEX implements multiple application security controls.

| Security Control | Implementation |
|------------------|----------------|
| Authentication | JWT |
| Authorization | Role-based permissions |
| Password Storage | Password hashing |
| Password Recovery | Secure, expiring reset tokens |
| Reset Token Storage | SHA-256 token hashing |
| Session Invalidation | JWT token version validation |
| Rate Limiting | Authentication and recovery endpoints |
| Input Validation | Jakarta Bean Validation |
| Data Isolation | User ownership verification |
| Configuration | Environment-based credentials |

### User Data Isolation

Authorization checks are designed to restrict access to each user's personal resources, including:

- User profiles.
- Assessment attempts.
- Assessment results.
- Skill gap reports.
- Personalized learning roadmaps.
- Learning progress.
- AI career coaching context.
- Browser assessment drafts.

---

## Testing

The project includes automated backend tests and browser-based functional checks.

### Test Coverage Areas

| Test Category | Coverage |
|---------------|----------|
| Authentication | Login and registration behavior |
| Rate Limiting | Request limits and HTTP 429 responses |
| Password Recovery | Reset token validation and expiration |
| JWT Security | Token version validation and invalidation |
| Authorization | Protected resource access |
| Role-Based Access | Role permission enforcement |
| Assessment Ownership | Cross-account assessment isolation |
| Assessment Results | Score and result isolation |
| Skill Gap Analysis | User-specific analysis |
| Learning Roadmap | Roadmap ownership |
| Learning Progress | Progress update isolation |
| AI Career Coach | User context isolation |
| Browser Storage | Assessment draft isolation |

### Regression Testing

During development, a regression milestone of **150 passing checks** was recorded across the authorization and user data isolation testing phase.

This is a historical development result. Run the test suite to verify the current revision.

### Run Backend Tests

Use a dedicated test database with the required schema and reference data.

```powershell
Set-Location .\backend

.\mvnw.cmd clean test
```

### Build the Backend

```powershell
.\mvnw.cmd clean package
```

Maven test reports are generated in:

```text
backend/target/surefire-reports/
```

---

## Career Readiness Dashboard

The dashboard brings together the user's assessment results, skill gaps and learning progress.

| Metric | Description |
|--------|-------------|
| Assessment Score | Performance in the assessment |
| Job Readiness | Readiness for the selected job role |
| Roadmap Progress | Percentage of learning steps completed |
| Skills to Improve | Skills requiring additional preparation |

---

## Project Screenshots

Screenshots will be added as the production interface is finalized.

---

## Future Enhancements

- Resume analysis and improvement recommendations.
- AI-powered mock interviews.
- Coding practice integration.
- Personalized interview preparation.
- Learning streaks and achievements.
- Advanced career analytics.
- Additional career roles and assessments.
- Mobile application support.

---

## Team

TRAJEX is being developed as a collaborative academic project by a three-member team.

### Project Contributor

[Harshit Verma](https://github.com/harshit-515)

Additional team member details will be added with their GitHub profiles.

---

## Project Status

| Component | Status |
|-----------|--------|
| Frontend | Implemented |
| Backend | Implemented |
| Database Integration | Implemented |
| Authentication | Implemented |
| Skill Assessment | Implemented |
| Skill Gap Analysis | Implemented |
| Personalized Roadmap | Implemented |
| Progress Tracking | Implemented |
| AI Career Coach | Implemented |
| Automated Testing | Implemented |
| Cloud Deployment | In Progress |

---

## Acknowledgements

- Spring Boot
- PostgreSQL
- Google Gemini
- Spring Security
- Apache Maven
- GitHub

---

<div align="center">

### TRAJEX

**Your AI-Powered Roadmap to Becoming Job-Ready.**

Built with Java, Spring Boot, PostgreSQL and Google Gemini.

[Back to Top](#trajex)

</div>