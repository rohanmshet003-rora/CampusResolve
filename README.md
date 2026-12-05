<div align="center">
  <img src="https://raw.githubusercontent.com/rohanmshet003-rora/CampusResolve/5a9d2da/docs/assets/banner.svg" alt="CampusResolve Banner" width="100%" />

  <br />
  <br />

  **A cloud-backed campus grievance redressal platform with automated priority classification, smart department routing, duplicate detection, and before/after photo evidence.**

  <br />

  [![React](https://img.shields.io/badge/React-18-61DAFB?style=flat-square&logo=react&logoColor=black)](https://react.dev/)
  [![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?style=flat-square&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
  [![Vite](https://img.shields.io/badge/Vite-6-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vitejs.dev/)
  [![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-4-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white)](https://tailwindcss.com/)
  [![Firebase](https://img.shields.io/badge/Firebase-Auth_%26_Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com/)
  [![Vercel](https://img.shields.io/badge/Vercel-Deployed-000000?style=flat-square&logo=vercel&logoColor=white)](https://vercel.com/)

</div>

---

## Overview & Problem Statement

Traditional campus complaint systems rely on manual paper forms or fragmented emails, leading to lost tickets, slow triage, and zero visibility for students. **CampusResolve** solves this with a structured, role-based web application powered by **Firebase Authentication** and **Cloud Firestore** (Spark free plan).

---

## Key Features

- **Role-Based Authentication**: Firebase Email/Password authentication with strict Firestore `users/{uid}` role verification (`STUDENT` / `ADMIN`).
- **Automated Priority Classification**: Keyword-based classification (`HIGH`, `MEDIUM`, `LOW`) on complaint title, description, and category.
- **Smart Department Routing**: Automatically maps complaint categories to campus departments (Maintenance, IT Support, Hostel Management, Housekeeping, Campus Security, Academic Affairs).
- **Duplicate Detection**: Jaccard-similarity text matching alerts students to existing open complaints before submission.
- **Before & After Photo Evidence**: Client-side canvas compression (≤550 KB Base64 JPEG) stored directly in Firestore `complaints/{id}/images`.
- **48-Hour Escalation & Timeline**: Automatic overdue flagging (>48 hours) and a timestamped `complaints/{id}/timeline` audit log.

---

## Student & Admin Portals

### Student Dashboard
- **Overview**: KPI stat cards, category bar chart, status distribution donut, and location hotspot heatmap.
- **New Complaint**: Live priority/department prediction, duplicate detection warnings, and before-photo upload.
- **My Complaints & Campus Feed**: Track personal tickets, upvote campus-wide issues (once per student), and submit 5-star feedback on resolved complaints.

### Admin Dashboard
- **Overview**: Campus-wide metrics including escalated (>48h) tickets and location hotspots.
- **Manage Complaints**: Filter by status (`PENDING`, `IN_PROGRESS`, `RESOLVED`), update priority/escalation, add remarks, and upload after-resolution photo evidence.

---

## System Architecture

```mermaid
flowchart LR
    UI["React + Tailwind UI<br/>(Login, Student, Admin)"] --> Logic["Business Logic<br/>(Priority, Routing, Jaccard)"]
    UI --> Auth["Firebase Auth<br/>(Email / Password)"]
    UI --> Store["Cloud Firestore<br/>(users, complaints, timeline, images)"]
    Store --> Rules["Firestore Security Rules<br/>& Composite Indexes"]
```

---

## Programming Paradigms & Course Outcomes (CSD207B)

| Course Outcome | Paradigm | Implementation |
| :--- | :--- | :--- |
| **CO1** | Object-Oriented Programming | `web/src/models/UserAccount.ts` — Abstract `UserAccount` base class with `StudentAccount` and `AdminAccount` subclasses |
| **CO2** | Functional Programming | `web/src/services/businessLogic.ts` — Pure functions (`classifyPriority`, `routeDepartment`, `findPotentialDuplicates`) |
| **CO3** | Event-Driven & Declarative | `web/src/components/` — Declarative React JSX with hooks (`useState`, `useEffect`, `useMemo`, `useCallback`) |
| **CO4** | Cloud Persistence & Security | `firestore.rules`, `firestore.indexes.json` — Role-locked rules, subcollections, and compressed image storage |

---

## Project Structure

```text
CampusResolve/
├── docs/assets/banner.svg        # Repository banner
├── firestore.rules               # Role-based Firestore security rules
├── firestore.indexes.json        # Composite indexes for Firestore queries
└── web/                          # React + Vite + TypeScript + Tailwind app
    ├── .env.example              # Required VITE_FIREBASE_* variables
    ├── vercel.json               # Vercel SPA rewrite configuration
    └── src/
        ├── models/               # OOP UserAccount hierarchy
        ├── services/             # Firebase Auth, Firestore, and pure business logic
        └── components/           # LoginPage, StudentDashboard, AdminDashboard, AnalyticsCharts
```

---

## Local Setup & Environment Variables

1. **Clone & install**:
   ```bash
   git clone https://github.com/rohanmshet003-rora/CampusResolve.git
   cd CampusResolve/web
   npm install
   ```

2. **Configure Firebase environment variables** (`web/.env.local`):
   ```bash
   cp .env.example .env.local
   ```
   ```env
   VITE_FIREBASE_API_KEY=your-firebase-web-api-key
   VITE_FIREBASE_AUTH_DOMAIN=your-firebase-project-id.firebaseapp.com
   VITE_FIREBASE_PROJECT_ID=your-firebase-project-id
   VITE_FIREBASE_APP_ID=your-firebase-web-app-id
   ```

3. **Run locally & build**:
   ```bash
   npm run dev
   npm run build
   ```

---

## Deployment (Vercel)

1. Import `rohanmshet003-rora/CampusResolve` in **Vercel**.
2. Set **Root Directory** to `web` and **Framework Preset** to `Vite`.
3. Add the four `VITE_FIREBASE_*` variables in **Project Settings → Environment Variables**.
4. Deploy (`web/vercel.json` handles client-side routing).

---

## Author

**Rohan M Shet** — CSD207B Programming Paradigm Assignment  
GitHub: [@rohanmshet003-rora](https://github.com/rohanmshet003-rora)
