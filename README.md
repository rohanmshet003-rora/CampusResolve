# CampusResolve – Smart Campus Complaint Management System

CampusResolve is a Java Swing desktop application backed by **Firebase Authentication** and **Cloud Firestore** (compatible with the free Firebase Spark plan). It enables students to submit, track, upvote, and review campus complaints while allowing administrators to triage, route, escalate, and resolve issues with before/after photo evidence.

## Features
- **Role-Based Authentication**: Firebase Email/Password authentication with Firestore `users/{uid}` role enforcement (`STUDENT` / `ADMIN`).
- **Smart Priority & Routing**: Automatic keyword-based priority classification (`HIGH`, `MEDIUM`, `LOW`) and department routing.
- **Duplicate Detection**: Jaccard-similarity detection to prevent duplicate complaints.
- **Complaint Lifecycle & Timeline**: Timestamped resolution timeline (`complaints/{id}/timeline`) and automatic escalation (>48 hours).
- **Photo Evidence**: Client-side image compression (`ImageCompressionService`) stored in Firestore (`complaints/{id}/images`) within the 550 KB Spark-plan document limit.
- **Interactive Dashboards**: Category charts, status donut, location heatmap, upvoting, and 5-star student feedback.

## Technology Stack
- **Language & UI**: Java 17+, Java Swing
- **Backend**: Firebase Authentication REST API & Cloud Firestore REST API
- **Build & Testing**: Apache Maven, JUnit 5, Gson
- **Offline Unit-Test Store**: SQLite JDBC (used only in isolated unit tests)

## Firebase Setup
1. Create a Firebase project on the **Spark (free) plan**.
2. Enable **Authentication → Sign-in method → Email/Password**.
3. Create a **Cloud Firestore** database and deploy `firestore.rules` and `firestore.indexes.json`.
4. Register a **Web App** in Project Settings and copy its public config values.
5. Create an admin user in **Authentication → Users** and add a corresponding `users/{uid}` document in Firestore with `role: "ADMIN"`, `uid`, `username`, `name`, and `email`.

## Environment Configuration
Copy `.env.example` to `.env` (or export the variables in your shell):
```bash
export FIREBASE_PROJECT_ID="your-firebase-project-id"
export FIREBASE_API_KEY="your-firebase-web-api-key"
export FIREBASE_AUTH_DOMAIN="your-firebase-project-id.firebaseapp.com"
export FIREBASE_APP_ID="1:xxx:web:xxx"
```

## Build & Run (Java Desktop / Maven)
```bash
# Run unit tests
mvn test

# Launch the desktop application
mvn exec:java
```

## Web Application & Vercel Deployment (`web/`)
The `web/` directory contains a React + Vite + TypeScript + Tailwind CSS web client connected to the same Firebase Authentication and Cloud Firestore database.

### Local Web Development
```bash
cd web
cp .env.example .env.local
# Fill in VITE_FIREBASE_API_KEY, VITE_FIREBASE_AUTH_DOMAIN, VITE_FIREBASE_PROJECT_ID, VITE_FIREBASE_APP_ID
npm install
npm run dev
```

### Deploy to Vercel
1. Import the GitHub repository in Vercel and set **Root Directory** to `web`.
2. Framework Preset: **Vite** (`npm run build`, output directory `dist`).
3. Add the four `VITE_FIREBASE_*` environment variables in **Project Settings → Environment Variables**.
4. Deploy! `web/vercel.json` handles SPA routing automatically.
