# CampusResolve – Smart Campus Complaint Management System (CSD207B)

CampusResolve is a React + TypeScript + Vite + Tailwind CSS web application backed by **Firebase Authentication** and **Cloud Firestore** (Spark free plan), deployed on **Vercel**.

*(The original Java Swing + Maven implementation is preserved on the `java-swing-backup` branch.)*

## Course Outcomes (CO1–CO4) & Programming Paradigms
- **CO1 – Object-Oriented Programming (`web/src/models/UserAccount.ts`)**: Abstract `UserAccount` base class with `StudentAccount` and `AdminAccount` subclasses demonstrating abstraction, encapsulation, inheritance, and polymorphism.
- **CO2 – Functional Programming (`web/src/services/businessLogic.ts`)**: Pure, side-effect-free functions (`classifyPriority`, `routeDepartment`, `findPotentialDuplicates`, `isOverdue48Hours`) using higher-order array operations (`map`, `filter`, `some`, `sort`).
- **CO3 – Event-Driven & Declarative Programming (`web/src/components/`)**: Declarative React JSX components with hooks (`useState`, `useEffect`, `useMemo`, `useCallback`) and asynchronous Firebase event handlers.
- **CO4 – Cloud Persistence & Security (`firestore.rules`, `firestore.indexes.json`)**: Role-based Firestore security rules (`STUDENT` / `ADMIN`), composite indexes, and client-side Base64 image compression (≤550 KB).

## Local Development
```bash
cd web
cp .env.example .env.local
# Fill in VITE_FIREBASE_API_KEY, VITE_FIREBASE_AUTH_DOMAIN, VITE_FIREBASE_PROJECT_ID, VITE_FIREBASE_APP_ID
npm install
npm run dev
```

## Vercel Deployment
1. Import `rohanmshet003-rora/CampusResolve` in Vercel with **Root Directory** set to `web`.
2. Framework Preset: **Vite** (`npm run build`, output `dist`).
3. Add the four `VITE_FIREBASE_*` environment variables in **Project Settings → Environment Variables**.
