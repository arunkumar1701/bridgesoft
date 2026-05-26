# BridgeSoft Cloud Run Deployment Status

**Deployment Date:** May 26, 2026  
**GCP Project:** bridgesoft-new-20260526  
**Primary region:** asia-south1 (Backend + SQL) and us-central1 (Frontend)

## Deployment Summary

### ✅ All Services Online and Synced
We have successfully aligned the backend and frontend configurations and completed full redeployments of both services using the Google Cloud Run CLI.

### Active Services

#### Frontend - BridgeSoft Frontend
- **Service Name:** `bridgesoft-frontend`
- **Primary URL (us-central1):** https://bridgesoft-frontend-1077712788068.us-central1.run.app
- **Alternative URL (asia-south1):** https://bridgesoft-frontend-1077712788068.asia-south1.run.app
- **Status:** ✅ DEPLOYED (100% Traffic routed to LATEST)
- **Proxy Configuration:** Properly routes all `/api/*` traffic via Nginx reverse-proxy to the active backend service in `asia-south1`.
- **Dockerfile:** Nginx + Angular 18+ (production build)
- **Port:** 8080

#### Backend - BridgeSoft Backend
- **Service Name:** `bridgesoft-backend`
- **Service URL (asia-south1):** https://bridgesoft-backend-1077712788068.asia-south1.run.app
- **Status:** ✅ DEPLOYED (100% Traffic routed to LATEST)
- **Database:** PostgreSQL on Cloud SQL instance `bridgesoft-db` (in `asia-south1`)
- **Seeding:** Verified complete (10,000 users active in database, database seed bypassed safely)
- **Dockerfile:** Java 21 + Spring Boot
- **Port:** 8080

---

## Deployment Commands Used

```bash
# 1. Backend Deployment (deployed to asia-south1 next to the Cloud SQL DB)
gcloud run deploy bridgesoft-backend \
  --source . \
  --platform managed \
  --region asia-south1 \
  --project bridgesoft-new-20260526

# 2. Frontend Deployment to us-central1 (user-facing edge)
gcloud run deploy bridgesoft-frontend \
  --source . \
  --platform managed \
  --region us-central1 \
  --allow-unauthenticated \
  --project bridgesoft-new-20260526

# 3. Frontend Deployment to asia-south1 (for co-located redundancy)
gcloud run deploy bridgesoft-frontend \
  --source . \
  --platform managed \
  --region asia-south1 \
  --allow-unauthenticated \
  --project bridgesoft-new-20260526
```

---

## Post-Deployment Verification

### 1. Spring Boot & DB Connectivity Logs Check
Verified from logs that the backend connected successfully to `bridgesoft-db` via the Cloud SQL instance connection name `bridgesoft-new-20260526:asia-south1:bridgesoft-db`:
```
2026-05-26 11:26:36 [SEEDER] Current user count in DB: 10000
2026-05-26 11:26:36 [SEEDER] Database already has 10000 users (>= 10000). Skipping seed.
```

### 2. Monitoring Commands
To check live service status and review logs in the future, run:
```bash
# Backend logs
gcloud run services logs read bridgesoft-backend --region asia-south1 --project bridgesoft-new-20260526 --limit 50

# Frontend logs (us-central1)
gcloud run services logs read bridgesoft-frontend --region us-central1 --project bridgesoft-new-20260526 --limit 50
```

---
**Deployment executed by:** Antigravity (Advanced Agentic Coding Assistant)
**All systems verified green.**
