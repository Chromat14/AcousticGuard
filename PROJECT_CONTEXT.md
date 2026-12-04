# AcousticGuard — Automated Music Similarity, Sampling & Plagiarism Detection System

> **Developer Profile:** Final-year CS/IT student & Java Backend Intern (Lalitpur, Nepal).  
> **Architecture Rule:** 100% Pure Java (`Spring Boot 4.1.3`) Package-by-Feature backend + Modular React (Vite) frontend. Do **NOT** add Python microservices or Docker unless explicitly requested.

---

## 1. Tech Stack & Environment
- **Backend:** Java 17+, Spring Boot `4.1.3` (`webmvc`, `validation`, `data-jpa`, `RestClient`), OpenAPI/Swagger (`springdoc-openapi-starter-webmvc-ui:2.8.5`)
- **Audio & DSP:**
    - **TarsosDSP `2.5`** (`be.tarsos.dsp:core` & `jvm` via `https://0110.be`) — YIN Pitch, PercussionOnsetDetector (debounced BPM), 13-band MFCC, and 12-Bin FFT Chromagram
    - **JAVE2 `3.5.0`** (`ws.schild:jave-all-deps`) — Normalizes `.mp3`, `.wav`, `.m4a`, `.aac`, `.mp4` to Mono 44.1kHz 16-bit PCM WAV
    - **YouTube Audio Extractor:** `tools/yt-dlp.exe` invoked via `ProcessBuilder` with strict 11-char ID regex sanitization (git-ignored)
- **PDF & AI:** OpenPDF `2.0.3` (`com.github.librepdf:openpdf`) + Gemini REST API (`gemini-2.5-flash`) with offline fallback
- **Database:** PostgreSQL (`acousticguard_db` on `localhost:5432`)
- **Profiles & Secrets:** `application.properties` activates/uses `${DB_PASSWORD}` & `${GEMINI_API_KEY}`; real local credentials live in git-ignored `application-local.properties` (`-Dspring.profiles.active=local`).
- **Frontend:** React + Vite (`http://localhost:5173`), `wavesurfer.js` (`RegionsPlugin`), dark studio theme (`#0f110c` / `#161813`, `#c8f542` lime accent, `#ef4444` coral red).

---

## 2. Current Production Folder Structure (Package-by-Feature)
```text
acousticguard/
├── pom.xml
├── PROJECT_CONTEXT.md
├── tools/yt-dlp.exe                          # Git-ignored
├── uploads/                                  # Git-ignored
├── frontend/src/                             # Managed by frontend teammates/assistants
│   ├── components/
│   ├── hooks/
│   ├── services/
│   └── App.jsx
└── src/main/
    ├── resources/
    │   ├── application.properties            # Safe Git-committed defaults
    │   └── application-local.properties      # Git-ignored real DB password & Gemini API key
    └── java/com/project/acousticguard/
        ├── AcousticguardApplication.java
        ├── audio/
        │   ├── controller/UploadTestController.java
        │   ├── dto/AudioFeatures.java        # record(midiNotes, noteNamesPreview, detectedKey, bpm, mfccFrames, avgChromaVector)
        │   └── service/
        │       ├── AudioPreprocessingService.java
        │       ├── FeatureExtractionService.java # YIN + Debounced BPM + MFCC + 12-Bin FFT Chromagram (65.41–1046.5 Hz)
        │       ├── FileStorageService.java
        │       └── YoutubeAudioService.java
        ├── catalog/
        │   ├── controller/CatalogController.java # POST /register, GET /, POST /scan
        │   ├── dto/CatalogMatchDto.java
        │   ├── entity/ProtectedTrack.java    # Table `protected_tracks` (stores serialized MIDI notes & avg MFCC)
        │   ├── repository/ProtectedTrackRepository.java
        │   └── service/CatalogService.java
        ├── common/
        │   ├── exception/GlobalExceptionHandler.java
        │   └── util/NoteConverter.java       # Hz->MIDI, note names, hybrid key detection via Pearson Krumhansl-Schmuckler
        ├── comparison/
        │   ├── controller/AudioComparisonController.java # POST /compare (files or YouTube URLs), GET /history
        │   ├── dto/
        │   │   ├── ComparisonReport.java
        │   │   └── MatchedSegment.java
        │   ├── entity/ComparisonHistory.java # Table `comparison_history` (includes `aiSummary` TEXT column)
        │   ├── repository/ComparisonHistoryRepository.java
        │   └── service/
        │       ├── AiExplanationService.java
        │       └── SimilarityEngineService.java # 60% YIN Interval DTW + 40% Chroma; 24-dim MFCC[1..12] Mean+StdDev
        └── report/
            ├── controller/ReportExportController.java # GET /api/v1/audio/history/{id}/pdf
            └── service/PdfReportService.java # OpenPDF 3-section certificate generator
```

---

## 3. Active REST API Contracts

### A. 1-to-1 Track Comparison
- `POST http://localhost:8080/api/v1/audio/compare` (`multipart/form-data`)
- Accepts `original` & `suspect` (`MultipartFile`) **OR** `originalUrl` & `suspectUrl` (`String` YouTube URLs).
- **Response (`200 OK`):**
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

### B. History & PDF Certificate
- `GET http://localhost:8080/api/v1/audio/history` -> List of `ComparisonHistory` records.
- `GET http://localhost:8080/api/v1/audio/history/{id}/pdf` -> Binary PDF download (`AcousticGuard_Report_{id}.pdf`).

### C. 1-to-Many Protected Reference Catalog
- `POST http://localhost:8080/api/v1/catalog/register` (`multipart/form-data`: `title`, `artist`, `file`) -> Registers song & pre-computed fingerprint into `protected_tracks`.
- `GET http://localhost:8080/api/v1/catalog` -> Lists all registered protected tracks.
- `POST http://localhost:8080/api/v1/catalog/scan` (`multipart/form-data`: `suspect`) -> Scans 1 track against entire catalog and returns Top 5 `CatalogMatchDto` rankings.

---

## 4. Exact Next Step for New Thread
We just pushed the `catalog/` and Chromagram/Key-detection checkpoint to GitHub.
**Immediate Next Task:** Implement the **Chordify-style `auth/` module (Spring Security + JJWT `0.12.6`)**:
- Keep `/compare`, `/history/**`, `GET /catalog`, `/catalog/scan`, and `/swagger-ui/**` **open to guests** (Chordify-style open access).
- Protect `POST /api/v1/catalog/register` and `DELETE /api/v1/catalog/**` behind JWT authentication (`AppUser` entity, `JwtService`, `JwtAuthFilter`, `SecurityConfig`, `AuthController` with `/register` & `/login`).
- Update `PROJECT_CONTEXT.md` afterward so frontend assistants can add an optional **"Sign In to Register Protected Tracks"** modal.
