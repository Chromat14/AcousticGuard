# AcousticGuard — Automated Music Similarity, Sampling & Plagiarism Detection System

> **Developer Profile:** Final-year CS/IT student & Java Backend Intern (Lalitpur, Nepal).  
> **Status:** Backend **100% Feature-Complete & Verified**. 100% Pure Java (`Spring Boot 4.1.3`) Package-by-Feature architecture + Modular React (Vite) Chordify-inspired studio frontend.

---

## 1. Complete Tech Stack & Environment
- **Backend:** Java 17+, Spring Boot `4.1.3` (`webmvc`, `validation`, `data-jpa`, `security`, `RestClient`), OpenAPI/Swagger (`springdoc-openapi-starter-webmvc-ui:2.8.5`)
- **Authentication:** Stateless Spring Security + JJWT `0.12.6` (`BCrypt` password hashing, 7-day Bearer JWT tokens, Chordify-style open public tools + member-protected Artist Vault)
- **Audio & DSP:**
  - **TarsosDSP `2.5`** (`be.tarsos.dsp:core` & `jvm` via `https://0110.be`) — YIN Pitch Detection, `PercussionOnsetDetector(45, 3)` debounced BPM, 13-band MFCC (`1..12` loudness-invariant), and 12-Bin FFT Chromagram (`65.41–1046.5 Hz`)
  - **JAVE2 `3.5.0`** (`ws.schild:jave-all-deps`) — Normalizes `.mp3`, `.wav`, `.m4a`, `.aac`, and `.mp4` videos to Mono 44.1kHz 16-bit PCM WAV
  - **YouTube Audio Extractor:** `tools/yt-dlp.exe` invoked via `ProcessBuilder` with strict 11-char ID regex sanitization (git-ignored)
- **PDF & AI:** OpenPDF `2.0.3` (`com.github.librepdf:openpdf`) + Gemini REST API (`gemini-2.5-flash`) with offline fallback
- **Database:** PostgreSQL (`acousticguard_db` on `localhost:5432`) with 4 auto-managed tables: `app_users`, `comparison_history`, `single_track_history`, `protected_tracks`
- **Profiles & Secrets:** `application.properties` uses `${DB_PASSWORD}` & `${GEMINI_API_KEY}`; real local credentials live in git-ignored `application-local.properties` (`-Dspring.profiles.active=local`).

---

## 2. Complete Production Folder Structure (Package-by-Feature)
```text
acousticguard/
├── pom.xml
├── PROJECT_CONTEXT.md
├── tools/yt-dlp.exe                          # Git-ignored
├── uploads/                                  # Git-ignored
├── frontend/
│   ├── FRONTEND_SPEC.md
│   └── src/                                  # Modular React + Vite + WaveSurfer.js UI
└── src/main/
    ├── resources/
    │   ├── application.properties            # Safe Git-committed defaults
    │   └── application-local.properties      # Git-ignored real DB password & Gemini API key
    └── java/com/project/acousticguard/
        ├── AcousticguardApplication.java
        ├── auth/
        │   ├── controller/AuthController.java # POST /register, POST /login
        │   ├── entity/AppUser.java            # Table `app_users`
        │   ├── repository/AppUserRepository.java
        │   └── security/
        │       ├── JwtAuthFilter.java
        │       ├── JwtService.java
        │       └── SecurityConfig.java        # Open public studio + JWT-protected Artist Vault
        ├── audio/
        │   ├── controller/UploadTestController.java # POST /upload, POST /analyze, GET /analyze/history
        │   ├── dto/
        │   │   ├── AudioFeatures.java
        │   │   └── SingleTrackAnalysisDto.java
        │   ├── entity/SingleTrackHistory.java # Table `single_track_history`
        │   ├── repository/SingleTrackHistoryRepository.java
        │   └── service/
        │       ├── AudioPreprocessingService.java
        │       ├── FeatureExtractionService.java
        │       ├── FileStorageService.java
        │       └── YoutubeAudioService.java
        ├── catalog/
        │   ├── controller/CatalogController.java # POST /register (JWT), GET /, POST /scan
        │   ├── dto/CatalogMatchDto.java
        │   ├── entity/ProtectedTrack.java     # Table `protected_tracks`
        │   ├── repository/ProtectedTrackRepository.java
        │   └── service/CatalogService.java
        ├── common/
        │   ├── exception/GlobalExceptionHandler.java
        │   └── util/NoteConverter.java        # Hybrid YIN + Chroma Pearson Krumhansl-Schmuckler key detection
        ├── comparison/
        │   ├── controller/AudioComparisonController.java # POST /compare, GET /history
        │   ├── dto/
        │   │   ├── ComparisonReport.java
        │   │   └── MatchedSegment.java
        │   ├── entity/ComparisonHistory.java  # Table `comparison_history`
        │   ├── repository/ComparisonHistoryRepository.java
        │   └── service/
        │       ├── AiExplanationService.java
        │       └── SimilarityEngineService.java # 60% YIN DTW + 40% Chroma; 24-dim MFCC[1..12] Mean+StdDev
        └── report/
            ├── controller/ReportExportController.java # GET /api/v1/audio/history/{id}/pdf
            └── service/PdfReportService.java  # 3-section OpenPDF Similarity Certificate
```

---

## 3. Complete REST API Endpoints (`http://localhost:8080/api/v1`)
- **Auth (`auth/`):**
  - `POST /auth/register` (`{ "email", "password", "name" }`) -> `{ "token", "email", "name" }`
  - `POST /auth/login` (`{ "email", "password" }`) -> `{ "token", "email", "name" }`
- **Single-Track Inspector (`audio/` — Open):**
  - `POST /audio/analyze` (`multipart/form-data`: `file` OR `url`) -> `SingleTrackAnalysisDto` (persists to `single_track_history`)
  - `GET /audio/analyze/history` -> `List<SingleTrackHistory>`
- **1-to-1 Comparator (`comparison/` — Open):**
  - `POST /audio/compare` (`multipart/form-data`: `original`/`suspect` files OR `originalUrl`/`suspectUrl`) -> `ComparisonReport` (persists to `comparison_history`)
  - `GET /audio/history` -> `List<ComparisonHistory>`
  - `GET /audio/history/{id}/pdf` -> Binary PDF download (`AcousticGuard_Report_{id}.pdf`)
- **Protected Reference Catalog (`catalog/`):**
  - `GET /catalog` (Open) -> `List<ProtectedTrack>`
  - `POST /catalog/scan` (Open, `multipart/form-data`: `suspect` file) -> Top 5 `List<CatalogMatchDto>`
  - `POST /catalog/register` (**Requires `Authorization: Bearer <token>`**, `multipart/form-data`: `title`, `artist`, `file`) -> Registers song & pre-computed fingerprint into `protected_tracks`

---

## 4. Remaining Deliverables
1. Wire the **Sign Up / Log In modal** & `Authorization: Bearer <token>` header in React (`frontend/`).
2. Compile **Final Year Defense Report / Thesis Documentation** (Architecture, UML/ER diagrams, Algorithm explanations, Screenshots) and **Viva Q&A Guide**.
