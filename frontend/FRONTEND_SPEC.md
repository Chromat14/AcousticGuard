# AcousticGuard — Complete Frontend Integration Spec (With JWT Artist Vault)

> **Backend Verification Status:** Every endpoint, PostgreSQL table, and security rule below is **100% live and verified** on `http://localhost:8080` with `@CrossOrigin(origins = "http://localhost:5173")` enabled. Proceed directly with implementation using these exact contracts.

> **Design System & Tech Stack:**
> - **Framework:** React + Vite (`http://localhost:5173`)
> - **Audio Visualization:** `wavesurfer.js` (`RegionsPlugin`) + YouTube IFrame embed fallback for URL mode
> - **Theme:** Chordify-inspired full-width dark studio layout (`#0f110c` background, `#161813` cards, `#c8f542` neon lime primary accent, `#ef4444` coral red match accent).
> - **Code Structure:** Modular React structure inside `frontend/src/` (`components/`, `hooks/`, `services/`, `App.jsx`).

---

## 1. Verified REST API Contracts (`http://localhost:8080/api/v1`)

### A. Artist Vault Authentication (Chordify-Style Optional Login)
- **Register:** `POST /api/v1/auth/register` (`Content-Type: application/json`)
  - Body: `{ "email": "artist@acousticguard.com", "password": "password123", "name": "Chromat" }`
  - Response (`200 OK`): `{ "token": "eyJhbG...", "email": "artist@acousticguard.com", "name": "Chromat" }`
- **Login:** `POST /api/v1/auth/login` (`Content-Type: application/json`)
  - Body: `{ "email": "artist@acousticguard.com", "password": "password123" }`
  - Response (`200 OK`): `{ "token": "eyJhbG...", "email": "artist@acousticguard.com", "name": "Chromat" }`
- **Access Rules:**
  - **Public (No token needed):** `/audio/compare`, `/audio/analyze`, `/audio/history/**`, `GET /catalog`, `POST /catalog/scan`.
  - **Protected (Requires `Authorization: Bearer <token>`):** `POST /catalog/register` (returns `403 Forbidden` if guest is not logged in).

### B. Single-Track Musicology Inspector (Open)
- **Analyze Single Track:** `POST /api/v1/audio/analyze` (`multipart/form-data`: `file` File OR `url` String)
  - Response (`200 OK`):
```json
{
  "fileName": "Besabriyaan.mp3",
  "detectedKey": "G Major",
  "bpm": 72.0,
  "totalDetectedNotes": 152,
  "noteNamesPreview": ["D2", "G3", "F#3", "D3"],
  "pitchClassDistribution": {
    "C": 35.3, "C#": 15.3, "D": 29.8, "D#": 6.9,
    "E": 20.8, "F": 36.1, "F#": 21.0, "G": 28.7,
    "G#": 20.9, "A": 50.1, "A#": 28.6, "B": 28.6
  }
}
```
- **Fetch Single-Track History:** `GET /api/v1/audio/analyze/history`
  - Response (`200 OK`): Array of `{ "id", "fileName", "detectedKey", "bpm", "totalDetectedNotes", "notesPreviewCsv", "analyzedAt" }`.

### C. 1-to-1 Track Comparison & PDF Export (Open)
- **Compare Two Tracks:** `POST /api/v1/audio/compare` (`multipart/form-data`: `original`/`suspect` files OR `originalUrl`/`suspectUrl`)
  - Response (`200 OK`):
```json
{
  "reportId": 9,
  "melodySimilarityPercent": 40.0,
  "timbreSimilarityPercent": 97.76,
  "originalBpm": 140.0,
  "suspectBpm": 86.0,
  "originalKey": "F Major",
  "suspectKey": "A Minor",
  "originalNotesPreview": ["C#8", "F#6", "F2", "E2"],
  "suspectNotesPreview": ["C3", "E3", "G2", "E2"],
  "verdict": "AUDIO_SAMPLED",
  "aiSummary": "Acoustic analysis classified this pair as AUDIO SAMPLED...",
  "matchedSegments": [
    { "origStartSec": 11.98, "origEndSec": 16.98, "suspectStartSec": 0.0, "suspectEndSec": 5.0, "confidenceScore": 98.83 }
  ]
}
```
- **Fetch Comparison History:** `GET /api/v1/audio/history` -> Array of `{ "id", "originalFileName", "suspectFileName", "melodySimilarityPercent", "timbreSimilarityPercent", "originalBpm", "suspectBpm", "verdict", "matchedSegmentsCount", "aiSummary", "comparedAt" }`.
- **Download PDF Certificate:** `GET /api/v1/audio/history/{id}/pdf` -> Binary PDF (`AcousticGuard_Report_{id}.pdf`).

### D. 1-to-Many Protected Reference Catalog
- **Register Copyrighted Track (Member-Only — Send `Authorization: Bearer <token>`):**
  - `POST /api/v1/catalog/register` (`multipart/form-data`: `title`, `artist`, `file`)
- **List Catalog Tracks (Open):** `GET /api/v1/catalog` -> Array of `{ "id", "title", "artistName", "originalFileName", "bpm", "registeredAt" }`.
- **Scan Suspect Track Against Catalog (Open):** `POST /api/v1/catalog/scan` (`multipart/form-data`: `suspect` file) -> Top 5 `[{ "trackId", "title", "artistName", "melodySimilarityPercent", "timbreSimilarityPercent", "overallRiskScore", "verdict" }]`.

---

## 2. Final Frontend Wiring Checklist
1. **Sign Up / Log In Modal & Navbar State:**
  - Clicking **`Sign up | Log in`** in the top-right navbar opens a clean dark modal with **Log In** and **Create Artist Account** tabs calling `/api/v1/auth/login` and `/api/v1/auth/register`.
  - Persist `token`, `name`, and `email` in `localStorage`. When logged in, display the artist's name + **`Log out`** button in the navbar.
2. **Artist Vault Gating (`Catalog Registration` Card):**
  - Anyone can use **`Scan a suspect track`** (`POST /api/v1/catalog/scan`) and browse registered songs (`GET /api/v1/catalog`).
  - On the **`Register an original track`** card (`POST /api/v1/catalog/register`), if the user is a guest, display a clean **"Sign in as Artist to Protect Your Original Tracks"** prompt button that opens the login modal; if logged in, send `headers: { Authorization: \`Bearer ${token}\` }` with the `FormData` upload.
3. **Ensure All File Inputs Accept `.mp4`:** Use `accept="audio/*,video/mp4"`.
