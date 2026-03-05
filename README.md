# BuildSmart Backend

BuildSmart is a multi-tenant construction project management IAM backend built with Spring Boot, Java 21, and MySQL.

## Tech stack

- Java 21  
- Spring Boot 4.0.3  
- Spring Security, JWT  
- Spring Data JPA, MySQL  
- Lombok  
- Maven

## High-level features

- Company registration and approval workflow (Platform Admin vs CEO).  
- Employee import via CSV upload by approved companies.  
- Auto-generation of temporary passwords for imported employees.  
- JWT-based authentication with BCrypt password hashing.  
- First-login password change enforcement flag.  
- Role-based authorization: Platform Admin, CEO, and various employee roles.

## Running locally

1. Ensure MySQL is running and create a database (or let Hibernate create it):

```sql
CREATE DATABASE buildsmart;
```

2. Update `spring.datasource.username` and `spring.datasource.password` in `application.properties`.

3. Update `app.security.jwt.secret` with a strong secret key.

4. Build and run:

```bash
mvn spring-boot:run
```

5. A default Platform Admin user will be created on startup (see `SecurityConfig` / bootstrap configuration) if none exists.

## Architecture

- **Controller layer**: REST controllers under `controller` expose the HTTP API.
- **Service layer**: Business logic lives in `service` classes (auth, admin, company, user, audit).
- **Repository layer**: Spring Data JPA repositories under `repository`.
- **Domain entities**: `Company`, `User`, `AuditLog`, `Role`, `ApprovalStatus`.
- **Security**: JWT-based security configuration and filters under `security` and `config`.
- **DTOs**: All external payloads modeled under `dto` to avoid exposing entities.

## Authentication and roles

- `/auth/register-company` is public and allows a CEO to register a company (status `PENDING_APPROVAL`).  
- `/auth/login` is public and returns a JWT for valid users.  
- `/admin/**` endpoints are restricted to `PLATFORM_ADMIN`.  
- `/company/upload-users` is restricted to `CEO` of an approved company.  
- `/user/change-password` is available to any authenticated user.

Imported employees are created with:

- `firstLogin = true`  
- `active = true`  
- a random temporary password (stored hashed with BCrypt).

On first login, the UI should inspect the `firstLogin` flag in the login response and prompt the user to change their password via `/user/change-password`.

## CSV format

The CSV for employee upload must:

- Be a `.csv` file with UTF-8 encoding.  
- Contain a header row with `email,role`.  
- Contain at most 5000 data rows.

Example:

```csv
email,role
se1@company.com,SITE_ENGINEER
pm1@company.com,PROJECT_MANAGER
vendor1@company.com,VENDOR
```

On upload, BuildSmart:

- Validates file type, headers, email format, and role.  
- Skips duplicate emails (already existing users).  
- Returns a summary with `totalRows`, `createdUsers`, `skippedDuplicates`, `invalidRows`, and `errors`.

## API documentation

After starting the app, OpenAPI / Swagger UI is available at:

- `http://localhost:8080/swagger-ui.html`

The raw OpenAPI JSON is exposed at:

- `/v3/api-docs`

## Authentication flow

1. CEO calls `/auth/register-company` (company becomes `PENDING_APPROVAL`, CEO user is created).  
2. Platform admin logs in, lists `/admin/pending-companies`, and approves/rejects companies.  
3. After approval, the CEO logs in and calls `/company/upload-users/{companyId}` with a CSV of employees.  
4. Employees receive temporary passwords (out of band) and log in via `/auth/login`.  
5. On first login, the frontend inspects `firstLogin` from the login response and forces a call to `/user/change-password`.

## Default admin user

On startup, if no `PLATFORM_ADMIN` user exists, a default admin is created:

- **Email**: `admin@buildsmart.io`  
- **Password**: `Admin@123`

You should change these credentials immediately in any non-development environment.

