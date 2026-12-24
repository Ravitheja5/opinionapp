# Honest Mirror 2027

Honest Mirror is a mobile-first New Year reflection application built with Next.js, Spring Boot 3, Java 21, PostgreSQL 16, and Flyway.

## Local development

1. Start PostgreSQL: `docker compose up postgres`
2. Backend: copy `backend/.env.example`, set environment variables, then `cd backend && mvn spring-boot:run`
3. Frontend: `cd frontend && cp .env.example .env.local && npm install && npm run dev`

Maven is required for the backend. The included migration creates the schema and campaign settings.

## Campaign

Campaign is LIVE only between 2026-12-31 00:00 and 2027-01-03 00:00 Asia/Kolkata (end exclusive). The backend computes the boundary in Asia/Kolkata and rejects mirror, response and order creation outside the window. Existing unlocks are preserved.

## Razorpay

Set `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET`. The backend creates orders, validates checkout signatures, verifies webhook signatures, de-duplicates webhook events, and grants unlocks transactionally. No live payment can be tested until valid credentials and a Razorpay account are supplied. Never place secrets in source control.

## Deployment

- Frontend: import `frontend` in Vercel; set `NEXT_PUBLIC_API_URL` to the Render API URL.
- Backend: deploy `backend` to Render using `Dockerfile`; configure PostgreSQL and environment variables.
- PostgreSQL: managed PostgreSQL 16+; enable automated backups and test restores. Use Flyway for migrations.
- Configure DNS for honestmirror.in and restrict CORS using `APP_FRONTEND_ORIGIN`.

## Validation

Run `npm run lint`, `npm run build`, `mvn test`, and `mvn package` from their respective directories.
