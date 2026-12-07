# AcousticGuard — Updated Frontend Integration Spec

> **Design System & Stack:** React + Vite (`http://localhost:5173`), `wavesurfer.js` (`RegionsPlugin`), Dark Studio UI (`#0f110c` background, `#161813` cards, `#c8f542` neon lime primary accent, `#ef4444` coral red match highlights).  
> **Architecture:** Modular React structure inside `frontend/src/` (`components/`, `hooks/`, `services/`, `App.jsx`). Keep existing styling consistent and do not introduce heavy UI libraries.

---

## 1. Backend Base URL & Complete REST API Contracts

**Base URL:** `http://localhost:8080/api/v1`

### A. Single-Track Musicology Inspector (NEW — Chordify-Style Analysis)
- **Endpoint:** `POST /api/v1/audio/analyze`
- **Content-Type:** `multipart/form-data`
- **Form Fields (provide either `file` OR `url`):**
    - `file` (File: `.mp3`, `.wav`, `.m4a`, `.aac`, `.mp4`)
    - `url` (String: YouTube link)
- **JSON Response (`200 OK`):**
```json
{
  "fileName": "Besabriyaan.mp3",
  "detectedKey": "G Major",
  "bpm": 72.0,
  "totalDetectedNotes": 152,
  "noteNamesPreview": ["D2", "G3", "F#3", "D3", "C#3", "C#4"],
  "pitchClassDistribution": {
    "C": 35.3, "C#": 15.3, "D": 29.8, "D#": 6.9,
    "E": 20.8, "F": 36.1, "F#": 21.0, "G": 28.7,
    "G#": 20.9, "A": 50.1, "A#": 28.6, "B": 28.6
  }
}
```

### B. 1-to-1 Audio Track Comparison (File Upload OR YouTube URL)
- **Endpoint:** `POST /api/v1/audio/compare`
- **Content-Type:** `multipart/form-data`
- **Form Fields (provide either file OR URL per track):**
    - `original` (File: `.mp3`, `.wav`, `.m4a`, `.aac`, `.mp4`)
    - `suspect` (File: `.mp3`, `.wav`, `.m4a`, `.aac`, `.mp4`)
    - `originalUrl` (String: YouTube link)
    - `suspectUrl` (String: YouTube link)
- **JSON Response (`200 OK`):**
```json
{
  "reportId": 9,
  "melodySimilarityPercent": 40.0,
  "timbreSimilarityPercent": 97.76,
  "originalBpm": 140.0,
  "suspectBpm": 86.0,
  "originalKey": "F Major",
  "suspectKey": "A Minor",
  "originalNotesPreview": ["C#8", "F#6", "F2", "E2", "F2"],
  "suspectNotesPreview": ["C3", "E3", "G2", "E2", "E3"],
  "verdict": "AUDIO_SAMPLED",
  "aiSummary": "Acoustic analysis classified this pair as AUDIO SAMPLED with 40.0% melodic alignment and 97.8% timbral similarity (140 BPM vs 86 BPM).",
  "matchedSegments": [
    {
      "origStartSec": 11.98,
      "origEndSec": 16.98,
      "suspectStartSec": 0.0,
      "suspectEndSec": 5.0,
      "confidenceScore": 98.83
    }
  ]
}
```

### C. Comparison History & PDF Certificate Export
- **Fetch History:** `GET /api/v1/audio/history`
    - Returns array of objects with: `id`, `originalFileName`, `suspectFileName`, `melodySimilarityPercent`, `timbreSimilarityPercent`, `originalBpm`, `suspectBpm`, `verdict`, `matchedSegmentsCount`, `aiSummary`, `comparedAt`.
- **Download PDF Certificate:** `GET /api/v1/audio/history/{id}/pdf`
    - Downloads binary PDF (`AcousticGuard_Report_{id}.pdf`).

### D. 1-to-Many Protected Reference Catalog
- **Register Copyrighted Track:** `POST /api/v1/catalog/register` (`multipart/form-data`: `title` String, `artist` String, `file` File)
    - Returns `{ "message": "...", "trackId": 1, "title": "...", "artist": "...", "bpm": 72.0 }`
- **List Registered Catalog Tracks:** `GET /api/v1/catalog`
    - Returns array of `{ "id": 1, "title": "...", "artistName": "...", "originalFileName": "...", "bpm": 72.0, "registeredAt": "..." }`
- **Scan 1 Suspect Track Against Entire Catalog:** `POST /api/v1/catalog/scan` (`multipart/form-data`: `suspect` File)
    - Returns Top 5 ranked matches:
```json
[
  {
    "trackId": 1,
    "title": "Chromatic_abb",
    "artistName": "Chromat",
    "melodySimilarityPercent": 100.0,
    "timbreSimilarityPercent": 100.0,
    "overallRiskScore": 100.0,
    "verdict": "DIRECT_COPY"
  }
]
```

---

## 2. Frontend Tasks to Implement

### Task 1: Support 3 Workspace Modes / Tabs
Organize the dashboard cleanly into three user workflows:
1. **1-to-1 Track Compare** (`/audio/compare`)
2. **Single-Track Inspector** (`/audio/analyze`) — Upload 1 song or paste a YouTube URL to inspect its `detectedKey`, `bpm`, `noteNamesPreview` chips, and a 12-bar visual chart for `pitchClassDistribution` (`C` through `B`).
3. **Protected Catalog Scanner** (`/catalog/register` & `/catalog/scan`) — Register copyrighted reference songs and scan 1 suspect track against the full catalog with ranked risk score bars.

### Task 2: Upgrade Input Sources (`01 / INPUT SOURCES`)
- Update `<input type="file" accept="audio/*,video/mp4" />` so `.mp4` videos can also be selected.
- Add a clean toggle per input card: **[ Upload File ]** vs **[ Paste YouTube URL ]** (sending `originalUrl` / `suspectUrl` in `FormData` when URL mode is active).

### Task 3: Upgrade Analysis Output (`02 / ANALYSIS OUTPUT`)
- **Detected Musical Keys:** Display `report.originalKey` vs `report.suspectKey` (e.g., `F Major vs A Minor`) alongside Tempo (`BPM`).
- **Extracted Note Sequence Strip:** Render `report.originalNotesPreview` and `report.suspectNotesPreview` as horizontal note chips/badges (`F2`, `E2`, `C3`...).
- **Forensic Musicology Assessment (AI):** Render `report.aiSummary` inside a neon-lime left-bordered callout box.
- **PDF Download Button:** Add `↓ Download PDF Certificate` button using `report.reportId` (`window.open(\`http://localhost:8080/api/v1/audio/history/${report.reportId}/pdf\`, '_blank')`).

### Task 4: Polish Database Records (`03 / DATABASE RECORDS`)
- Map camelCase keys to readable headers: `Original Track`, `Suspect Track`, `Melody %`, `Timbre %`, `Verdict`, `Date`, `Certificate`.
- Strip UUID prefixes from filenames (`uuid_song.mp3` -> `song.mp3`).
- Add a small **`↓ PDF`** button on each row using `row.id`.
- Show live sync status feedback (`Showing X saved records` / `Syncing...`).
