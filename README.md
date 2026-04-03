# Librario

Baseline implementation for Milestone 1 and Milestone 2 of the Library Management project.

## Stack

- Backend: Spring Boot 3, Spring Security, Spring Data JPA, MySQL
- Frontend: React + Vite + Axios + React Router

## Implemented

- JWT-based registration and login
- Password reset token flow and password change
- Role-based access for admin, librarian, and member
- Book catalog CRUD with category filters and availability tracking
- Membership plan CRUD
- Member CRUD with plan assignment and expiry calculation
- Book issue/return APIs with penalty calculation and borrowing history
- React UI for the milestone pages

## Run Backend

Use MySQL:

```bash
cd /Users/biyyani/Librario/backend
cp .env.example .env
# edit .env with your real values
```

Then run:

```bash
chmod +x run-local.sh
./run-local.sh
```

The runner uses a project-local Maven cache at `backend/.m2`, so it does not depend on `~/.m2`.

Default admin login:

- Email: `admin@librario.com`
- Password: `Admin@123`

Secrets are no longer stored in [application.yml](/Users/biyyani/Librario/backend/src/main/resources/application.yml). Put your local values in [backend/.env](/Users/biyyani/Librario/backend/.env) by copying [backend/.env.example](/Users/biyyani/Librario/backend/.env.example). `.env` is ignored by git.

## Password Reset Email

Set these in `backend/.env` before starting the backend:

```bash
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-gmail-address
MAIL_PASSWORD=your-gmail-app-password
RESET_PASSWORD_URL=http://localhost:5173/password-reset
```

Notes:

- For Gmail, use an App Password rather than your normal account password.
- The reset email now contains a clickable frontend URL plus the raw token.
- The frontend reset page reads `?token=...` automatically.

## Run Frontend

```bash
cd /Users/biyyani/Librario/frontend
npm install
npm run dev
```

## What To Customize

- `backend/src/main/resources/application.yml`
  - Replace the JWT secret
  - Set the real fine-per-day and default borrow days
- `backend/src/main/resources/application-mysql.yml`
  - Adjust MySQL host, database, and credentials if defaults do not match
- `backend/src/main/java/com/librario/backend/config/DataInitializer.java`
  - Change seed admin credentials and starter membership plans
- `frontend/src/services/api.js`
  - Update the API base URL if backend host/port changes
- `frontend/src/styles/app.css`
  - Adjust branding, colors, and layout as needed

## Milestone Notes

- Milestone 1 password reset now sends a real SMTP email using the configured Gmail SMTP settings.
- Milestone 2 penalties are configurable from `app.library.fine-per-day`.
- Milestone 3 and 4 items are intentionally not implemented yet.
