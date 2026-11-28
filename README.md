# FIT
### File Integrity & Tracking

**A Java-based, Git-inspired Version Control System.**

FIT is a web-based version control system built from scratch to implement core concepts of repository management, file tracking, staging, commits, branching, and checkout.

Unlike Git wrappers, FIT uses its own Java-based version control engine with SHA-256 hashing, filesystem object storage, and PostgreSQL.

## Features

- **Repository Management:** Create and manage repositories.
- **File Management:** Upload files, track metadata, and store content using SHA-256 hashes.
- **Object Storage:** Content-addressed storage with deduplication.
- **File Tracking:** Detect ADDED, MODIFIED, and UNCHANGED files.
- **Staging:** Stage and unstage files before committing.
- **Commits:** Create commits, maintain history, and inspect changed files.
- **Branching:** Create branches and maintain independent HEAD references.
- **Checkout:** Switch branches and restore committed file versions.
- **Staged Changes:** Switch branches while preserving supported staged changes.
- **Web Dashboard:** Manage repositories and version control operations through a React interface.

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Tailwind CSS |
| Build Tool | Vite |
| Backend | Java 21, Spring Boot |
| Database | PostgreSQL |
| Persistence | Spring Data JPA, Hibernate |
| Object Storage | Java NIO Filesystem |
| Hashing | SHA-256 |
| Testing | JUnit 5, Mockito |
| API Testing | Postman |

## Architecture

FIT follows a layered architecture:

```text
React + TypeScript Frontend
          |
        REST API
          |
    Spring Boot Backend
          |
   Service Layer
          |
    Custom FIT Engine
          |
  +-------+--------+
  |       |        |
Hashing  Storage  Version Control
  |       |        |
SHA-256  Objects  Staging
                  Commits
                  Branches
                  Checkout
          |
      PostgreSQL
```

### Object Storage

FIT generates SHA-256 hashes for file contents and uses them as object identifiers.

Objects are stored using a two-character hash prefix, enabling content-addressed storage and deduplication.

### Commit Management

Commits store metadata, parent relationships, and changed-file records. Branches maintain their own HEAD references, while workspace snapshots are reconstructed from commit history.

## Project Structure

```text
FIT/
├── fit-backend/
│   └── src/main/java/com/fit/
│       ├── config/
│       ├── controller/
│       ├── dto/
│       ├── entity/
│       ├── repository/
│       ├── service/
│       └── engine/
│           ├── hashing/
│           ├── object/
│           ├── file/
│           ├── staging/
│           ├── commit/
│           ├── model/
│           └── branch/
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── services/
│   │   └── types/
│   └── package.json
│
└── README.md
```

## Getting Started

### Prerequisites

- Java 21
- Node.js and npm
- PostgreSQL
- Maven (or Maven Wrapper)

### 1. Clone the repository

```bash
git clone <YOUR_REPOSITORY_URL>
cd FIT
```

### 2. Configure PostgreSQL

Create the database and user:

```sql
CREATE DATABASE fit_db;
CREATE USER fit_user WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE fit_db TO fit_user;
```

### 3. Configure the backend

Set your PostgreSQL credentials and storage location in `application.properties`.

```properties
server.port=8082
spring.datasource.url=jdbc:postgresql://localhost:5432/fit_db
spring.datasource.username=fit_user
spring.datasource.password=your_password
fit.storage.root=./fit-storage
```

### 4. Start the backend

```bash
cd fit-backend
./mvnw spring-boot:run
```

Backend: `http://localhost:8082`

### 5. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:5173`

Configure `VITE_API_BASE_URL` in the frontend `.env` file:

```env
VITE_API_BASE_URL=http://localhost:8082/api
```

## Implementation Status

| Component | Status |
|---|---|
| Repository management | Implemented |
| SHA-256 hashing | Implemented |
| Object storage | Implemented |
| File upload and tracking | Implemented |
| Staging and unstaging | Implemented |
| Commit management | Implemented |
| Branch management | Implemented |
| Workspace checkout | Implemented |
| Frontend integration | Implemented |
| Diff and merge | Planned |
| Conflict resolution | Planned |
| Authentication | Planned |

## Current Limitations

- File diff and comparison are not implemented.
- Branch merging and conflict resolution are not supported.
- File deletion tracking is not implemented.
- Checkout restores repository metadata and object references, not files in a conventional local working directory.
- Authentication and access control are not implemented.
- Snapshot reconstruction currently supports linear, single-parent history.

## Future Scope

- File diff visualization.
- File deletion tracking.
- Branch merging.
- Merge conflict detection and resolution.
- User authentication and repository permissions.
- Improved commit history visualization.

## License

Add your chosen license here.

---

**FIT | File Integrity & Tracking**

*Built with Java, Spring Boot, PostgreSQL, React, and TypeScript.*
