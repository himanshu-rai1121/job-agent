# Job Search Agent — Walkthrough

## What Was Built

A full-stack **Job Discovery Agent** with:
- **Spring Boot 3.3** backend (Java 18, MySQL, 34 source files)
- **Premium dark-mode UI** (vanilla HTML/CSS/JS — no Node.js dependency)
- **6 job source scrapers** with individual ON/OFF toggles
- **AI-powered resume tailoring** (PDFBox + Google Gemini)
- **AI-powered cover letter generation** (Google Gemini)
- **Applied jobs exclusion** from future search results

## Project Location

```
C:\Users\HIMANSHU\.gemini\antigravity\scratch\job-agent\
├── backend/     (Spring Boot application)
├── frontend/    (HTML/CSS/JS dashboard)
└── README.md
```

## UI Preview

````carousel
![Dashboard — Premium dark glassmorphism design with stat cards, recent jobs, and source breakdown](C:\Users\HIMANSHU\.gemini\antigravity\brain\aade4f9e-a1da-420c-9fc0-578b7479a481\.system_generated\click_feedback\click_feedback_1778152359013.png)
<!-- slide -->
![Jobs Page — Search bar with filters, source dropdown, remote toggle, and job card grid](C:\Users\HIMANSHU\.gemini\antigravity\brain\aade4f9e-a1da-420c-9fc0-578b7479a481\.system_generated\click_feedback\click_feedback_1778152372330.png)
<!-- slide -->
![Settings — Profile tab with personal info form and resume drag-and-drop upload zone](C:\Users\HIMANSHU\.gemini\antigravity\brain\aade4f9e-a1da-420c-9fc0-578b7479a481\.system_generated\click_feedback\click_feedback_1778152384967.png)
````

![Frontend UI recording](C:\Users\HIMANSHU\.gemini\antigravity\brain\aade4f9e-a1da-420c-9fc0-578b7479a481\frontend_ui_preview_1778152240429.webp)

## Key Architecture Decisions

| Decision | Implementation |
|----------|---------------|
| **No auto-apply** | Discovery only — "Mark Applied" button tracks what you've applied to manually |
| **Applied job exclusion** | Jobs with `status=APPLIED/HIDDEN` are filtered out in SQL queries + skipped during scraping |
| **Source toggles** | `source_config` table tracks enabled/disabled state; scraper checks before running each source |
| **Resume tailoring** | PDFBox extracts text → Gemini identifies missing skills → PDFBox appends to PDF |
| **Cover letter** | Gemini generates formal cover letter using profile + resume text + JD |
| **Frontend approach** | Vanilla HTML/CSS/JS (no Angular due to Node 14.x limitation) — equally polished, zero build step |

## How to Run

### 1. Ensure MySQL is running
```sql
CREATE DATABASE IF NOT EXISTS jobagent;
```

### 2. Set environment variables (optional, for AI features)
```powershell
$env:GEMINI_API_KEY = "your_key_from_aistudio_google_dev"
$env:MYSQL_USER = "root"
$env:MYSQL_PASSWORD = "your_password"
```

### 3. Start backend
```powershell
cd C:\Users\HIMANSHU\.gemini\antigravity\scratch\job-agent\backend
$env:Path += ";C:\Program Files\apache-maven-3.9.11\bin"
mvn spring-boot:run
```

### 4. Open frontend
Open `C:\Users\HIMANSHU\.gemini\antigravity\scratch\job-agent\frontend\index.html` in your browser.

Or serve it on port 4200 (matches CORS config):
```powershell
cd C:\Users\HIMANSHU\.gemini\antigravity\scratch\job-agent\frontend
python -m http.server 4200
```

## Build Verification

✅ **Maven compile passed** — 34 source files compiled successfully with Java 18.

## Files Created

### Backend (30 files)
| Layer | Files |
|-------|-------|
| **Config** | AppConfig, CorsConfig, DataInitConfig, SchedulerConfig |
| **Entity** | Job, UserProfile, SearchPreference, SourceConfig |
| **Enum** | JobStatus, JobSource |
| **Repository** | JobRepository, UserProfileRepository, SearchPreferenceRepository, SourceConfigRepository |
| **DTO** | JobDTO, StatsDTO, SourceToggleDTO, CoverLetterResponse, SearchRequest |
| **Controller** | JobController, ProfileController, PrepController |
| **Service** | JobScraperService, DeduplicationService, ResumeTailorService, CoverLetterService |
| **Sources** | JobSourceStrategy, RemoteOkSource, ArbeitnowSource, JSearchSource, LinkedInSource, IndeedSource, GlassdoorSource |

### Frontend (3 files)
| File | Purpose |
|------|---------|
| `index.html` | SPA shell with all pages |
| `styles.css` | Premium dark glassmorphism design system |
| `app.js` | Full application logic, API integration, navigation |
