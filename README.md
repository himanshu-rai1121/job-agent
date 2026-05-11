# Job Search Agent

An intelligent job discovery agent with AI-powered resume tailoring and cover letter generation.

## Prerequisites

- **Java 21+** (JDK)
- **Maven 3.9+**
- **MySQL 8.0+**

## Quick Start

### 1. Database Setup

```sql
CREATE DATABASE IF NOT EXISTS jobagent;
```

### 2. Environment Variables (Optional)

```bash
# Set these for AI features
set GEMINI_API_KEY=your_google_ai_studio_key
set RAPIDAPI_KEY=your_rapidapi_key_for_jsearch

# MySQL credentials (defaults: root/root)
set MYSQL_USER=root
set MYSQL_PASSWORD=root
```

### 3. Start Backend

```bash
cd backend
mvn spring-boot:run
```

The API will start on `http://localhost:8080`

### 4. Start Frontend

Open `frontend/index.html` in your browser, or serve it:

```bash
cd frontend
# Option 1: Python
python -m http.server 4200

# Option 2: Just open index.html directly in browser
```

## Features

- 🔍 **6 Job Sources**: RemoteOK, Arbeitnow, JSearch, LinkedIn, Indeed, Glassdoor
- 🔄 **Source Toggles**: Enable/disable each source independently
- 📋 **Smart Deduplication**: No duplicate or previously-applied jobs
- 📄 **AI Resume Tailoring**: Adds JD-relevant skills to your PDF (Gemini)
- ✉️ **AI Cover Letters**: Formal, personalized cover letters (Gemini)
- ⚙️ **Configurable Preferences**: Keywords, location, remote, tech stack
- 🎨 **Premium Dark UI**: Glassmorphism design with animations

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/jobs/search` | Trigger job search |
| GET | `/api/jobs` | List active jobs |
| GET | `/api/jobs/{id}` | Job details |
| PUT | `/api/jobs/{id}/save` | Bookmark job |
| PUT | `/api/jobs/{id}/applied` | Mark as applied |
| PUT | `/api/jobs/{id}/hide` | Hide job |
| GET | `/api/jobs/applied` | Applied history |
| GET | `/api/jobs/stats` | Dashboard stats |
| GET/PUT | `/api/profile` | User profile |
| POST | `/api/profile/resume` | Upload resume |
| GET/PUT | `/api/profile/preferences` | Search prefs |
| GET | `/api/sources` | Source configs |
| PUT | `/api/sources/{name}/toggle` | Toggle source |
| POST | `/api/prep/{jobId}/resume` | Tailor resume |
| POST | `/api/prep/{jobId}/cover-letter` | Generate cover letter |
