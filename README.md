# WebIntentOS

### Intent-Based Web Navigation and Intelligent Workflow Execution

**SpectoV SNH'26 Hackathon | Web Development | SNH-WD-05**

WebIntentOS is a full-stack intelligent workflow platform that converts
natural-language business instructions into structured, validated and
auditable workflows.

The platform demonstrates intent-driven workflow execution through
a real-world payment intelligence and financial operations use case.

---

## Problem Statement

Traditional business applications require users to manually navigate
multiple screens, apply filters, analyze records and coordinate
approvals before completing an operation.

WebIntentOS provides an intent-first interface where users describe
their desired outcome instead of manually performing every step.

The system interprets the instruction, generates a workflow, validates
permissions, requests independent approval when necessary, executes
supported operations and records the outcome.

## Key Features

- Natural-language intent interpretation
- Automatic structured workflow generation
- Rule-based intelligent planning engine
- Payment intelligence and failure analysis
- Financial follow-up identification
- Automated payment report generation
- Risk-based policy validation
- JWT-based authentication
- Employee, Manager and Administrator roles
- Independent human approval for sensitive operations
- Scoped payment assignment to the Finance Team
- Duplicate execution prevention
- Stale payment scope validation
- Persistent workflow and execution history
- Security audit logging
- Role-based dashboard statistics
- Persistent recent activity
- Responsive React user interface

## Example Instructions

- Find all failed payments today and group them by failure reason.
- Generate a report of all failed payments today.
- Identify failed payments that need finance follow-up.
- Assign unresolved failed payments to the Finance Team.

Unsupported or prohibited operations, such as deleting payment records,
are blocked by the policy engine.

## System Architecture

```mermaid
flowchart TD
    U[User] --> F[React TypeScript Workspace]
    F --> A[Spring Boot REST API]
    A --> J[JWT Authentication and Authorization]
    J --> I[Intent Interpretation Engine]
    I --> P[Workflow Planning Engine]
    P --> V[Risk and Policy Validation]
    V -->|Low risk| E[Controlled Execution]
    V -->|High risk| H[Independent Human Approval]
    V -->|Prohibited| B[Blocked Operation]
    H -->|Approved and scope valid| E
    H -->|Rejected| R[Execution Denied]
    E --> D[(MySQL Database)]
    E --> W[Result Verification]
    W --> L[Execution History and Audit]
    B --> L
    R --> L
    L --> F
```

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Vite |
| Styling | CSS |
| Backend | Java 17, Spring Boot |
| REST API | Spring Web MVC |
| Security | Spring Security, JWT, BCrypt |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL |
| Build tools | Gradle, npm |
| Version control | Git, GitHub |
| Intelligence | Rule-based intent and workflow engine |

## User Roles

| Capability | Employee | Manager | Administrator |
|---|---|---|---|
| Generate workflows | Yes | Yes | Yes |
| Execute supported read-only workflows | Yes | Yes | Yes |
| Request sensitive workflow approval | Yes | Yes | Yes |
| Review independent approval requests | No | Yes | Yes |
| Approve own request | No | No | No |
| Execute own approved scoped request | Yes | Yes | Yes |
| Global workflow and execution history | No | No | Yes |
| Global approval monitoring | No | Yes | Yes |
| Global security audit history | No | No | Yes |

Sensitive execution requires independent approval, an unchanged
payment scope and authorization of the original requester.

## Workflow Lifecycle

1. User submits a business instruction.
2. The intent engine identifies the supported operation.
3. The planning engine generates structured workflow steps.
4. The policy engine evaluates risk and permissions.
5. Low-risk operations can execute directly.
6. Sensitive operations require independent human approval.
7. Approved operations are revalidated before execution.
8. Results are verified and stored.
9. Workflow history and security audit events remain available.

Original workflow plans are preserved. Current lifecycle states are
derived from persisted approval and execution records.

## Project Structure

```text
WebIntentOS/
  backend/
    src/main/java/com/webintentos/
    src/main/resources/
    src/test/
    gradle/
    build.gradle
    gradlew
    gradlew.bat
  frontend/
    public/
    src/
      components/
      services/
      types/
      App.tsx
      App.css
    package.json
    vite.config.ts
  .gitignore
  README.md
```

## Getting Started

### Prerequisites

- Java Development Kit 17
- Node.js compatible with the included Vite version
- npm
- MySQL 8
- Git
- Windows PowerShell for the following commands

### 1. Clone the repository

```powershell
git clone https://github.com/lakshmi784/WebIntentOS.git
cd WebIntentOS
```

### 2. Configure MySQL

Open the MySQL client as an administrator:

```powershell
mysql -u root -p
```

For a fresh local installation, create the database and application user:

```sql
CREATE DATABASE IF NOT EXISTS webintentos_db;

CREATE USER 'webintentos_app'@'127.0.0.1'
IDENTIFIED BY RANDOM PASSWORD;

GRANT ALL PRIVILEGES ON webintentos_db.*
TO 'webintentos_app'@'127.0.0.1';

FLUSH PRIVILEGES;
```

Save the generated database password privately.

If the application user already exists, use the existing account and
password instead of creating it again.

Exit the MySQL client before continuing.

### 3. Configure the backend

From the project root:

```powershell
cd backend

Copy-Item src/main/resources/application.example.properties `
          src/main/resources/application.properties
```

The example configuration uses MySQL on port 3306 and the backend
on port 8082.

The local application.properties file is excluded from Git.

### 4. Configure environment variables

Run these commands in the same PowerShell terminal that will start
the backend.

```powershell
function Set-PrivateEnvironmentVariable($name) {
    $password = Read-Host "Enter $name" -AsSecureString
    $value = [System.Net.NetworkCredential]::new("", $password).Password
    Set-Item -Path "Env:$name" -Value $value
}

Set-PrivateEnvironmentVariable "WEBINTENTOS_DB_PASSWORD"

Set-PrivateEnvironmentVariable "WEBINTENTOS_EMPLOYEE_PASSWORD"
Set-PrivateEnvironmentVariable "WEBINTENTOS_MANAGER_PASSWORD"
Set-PrivateEnvironmentVariable "WEBINTENTOS_ADMIN_PASSWORD"

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:WEBINTENTOS_JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Use unique private passwords for the three demo accounts.

The demo account password variables are used during account
initialization. Existing accounts retain their stored passwords.

Never commit real passwords, JWT secrets or database credentials.

### 5. Start the backend

```powershell
.\gradlew.bat bootRun --args="--server.port=8082 --server.address=127.0.0.1"
```

Hibernate creates or updates the required database tables for the
local demonstration environment.

Verify backend health:

```text
http://127.0.0.1:8082/api/health
```

### 6. Start the frontend

Open another PowerShell terminal in the cloned project directory:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open:

```text
http://localhost:5173/
```

The Vite development proxy forwards API requests to the Spring Boot
backend.

### 7. Demo accounts

| Role | Email |
|---|---|
| Employee | employee@webintentos.local |
| Manager | manager@webintentos.local |
| Administrator | admin@webintentos.local |

Use the corresponding passwords configured during account initialization.

### 8. Optional synthetic demonstration data

Use only a dedicated local demonstration database.

After the backend has created the database tables, connect to MySQL
and insert a synthetic payment:

```sql
INSERT INTO payments
(payment_reference, amount, currency, payment_status,
 failure_reason, created_at, assigned_team, is_resolved)
SELECT
 'DEMO-README-001',
 12500.00,
 'INR',
 'FAILED',
 'Payment gateway timeout',
 NOW(),
 NULL,
 FALSE
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM payments
    WHERE payment_reference = 'DEMO-README-001'
);
```

The sensitive assignment workflow captures eligible unresolved and
unassigned failed payments for independent approval.

Review the captured payment scope before approving or executing.

## REST API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/health | Application and database health |
| POST | /api/auth/login | User authentication |
| GET | /api/auth/me | Current authenticated user |
| POST | /api/workflows/plan | Generate workflow plan |
| GET | /api/workflows/{workflowId} | Retrieve saved plan |
| POST | /api/workflows/{workflowId}/execute | Execute supported workflow |
| GET | /api/approvals | Retrieve approval requests |
| POST | /api/approvals/request/{workflowId} | Request independent approval |
| PUT | /api/approvals/{approvalId}/decision | Approve or reject request |
| POST | /api/approvals/{approvalId}/execute | Execute approved request |
| GET | /api/history/workflows | Persistent workflow history |
| GET | /api/history/executions | Persistent execution history |
| GET | /api/history/executions/{executionId} | Execution details |
| GET | /api/audit/events | Security audit events |
| GET | /api/dashboard/summary | Role-based dashboard statistics |

Protected endpoints require a valid Bearer JWT token.

## Security Design

- BCrypt password hashing
- Signed JWT authentication
- Server-side authorization
- Workflow ownership validation
- Independent reviewer enforcement
- Prevention of self-approval
- Sensitive action approval requirements
- Captured payment scope validation
- Transactional execution and persistence
- Database locking for approved execution
- Duplicate execution prevention
- Persistent security audit events

The audit system records application activity and security decisions.
It is not a cryptographically tamper-proof audit ledger.

## Testing and Validation

The following checks were successfully demonstrated in the local
development environment:

| Test | Result |
|---|---|
| Frontend production build | Passed |
| Backend Gradle build | Passed |
| Six unauthenticated API access checks | HTTP 401 |
| Unauthorized cross-user execution access | HTTP 403 |
| Manager self-approval | HTTP 403 |
| Employee approval review | HTTP 403 |
| Duplicate approved execution | HTTP 409 |
| Stale payment scope execution | HTTP 409 |
| Rejected approval execution | HTTP 409 |
| Dangerous instruction planning | Blocked |
| Independent approval and execution | Passed |
| Approval rejection audit logging | Passed |
| Persistent workflow lifecycle status | Passed |
| Database execution record consistency | Passed |

The concurrent-request scenario produced one stored execution record
and no second execution record for the competing scoped approval.
Original concurrent HTTP response evidence was not retained in the
final verification output.

These checks demonstrate the tested scenarios and do not constitute
an exhaustive production security audit.

## Demonstration Flow

1. Login as Employee.
2. Generate a payment analysis workflow.
3. Review the interpreted intent and generated steps.
4. Execute the read-only workflow and inspect its results.
5. Generate a Finance Team assignment workflow.
6. Submit the sensitive workflow for approval.
7. Login as Manager and review the captured payment scope.
8. Approve the request independently.
9. Login as Employee and execute the approved workflow.
10. Inspect execution verification, workflow history and audit events.
11. Demonstrate that prohibited instructions are blocked.
12. Login as Administrator to inspect global statistics and audit history.

## Build Commands

Frontend:

```powershell
npm.cmd run build
```

Backend:

```powershell
.\gradlew.bat build
```

Run these commands from their respective frontend and backend
directories, with the backend environment configured when required.

## Current Scope and Limitations

WebIntentOS is a functional hackathon prototype focused on payment
intelligence and controlled business workflow execution.

The current intent engine uses deterministic rules rather than an
external large language model.

The application does not perform unrestricted browser automation,
arbitrary website navigation or real banking transactions.

The database contains synthetic demonstration records. The local
configuration is intended for development, not production deployment.

Further work includes expanded domain support, richer natural-language
understanding, production deployment hardening, comprehensive
concurrency testing and additional device compatibility testing.

## Future Enhancements

- Multi-domain workflow execution
- External application integrations
- Extensible workflow connectors
- Optional LLM-based intent interpretation
- Advanced workflow recovery
- Enterprise identity integration
- Production monitoring and deployment
- Expanded automated test coverage

## Project Objective

Tell the system the outcome, not the navigation.

WebIntentOS demonstrates how intent-driven interfaces can simplify
business operations while retaining human oversight, authorization,
verification and accountability.

---

Developed for SpectoV SNH'26 - Web Development.
