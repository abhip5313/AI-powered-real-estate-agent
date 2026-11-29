# 🏠 PuneHomes AI: AI-Powered Real Estate Agent

Search Pune properties in plain English. Ask *"Find a 2 BHK in Pune under 70 lakhs"*, refine with follow-ups
like *"only the ones with parking"*, and compare properties side by side. A Gemini-powered agent understands the
request, **queries a real MySQL database through tool calling**, and explains the results. It never invents listings.

![AI chat with property cards](docs/screenshots/chat-search.png)

## ✨ Features

- **Natural-language property search**: Gemini extracts filters (BHK, location, budget, parking, amenities) and calls a search tool.
- **Grounded answers**: property cards and comparison tables are built from database records, never from the AI's text. The system prompt forbids invented properties, prices or availability.
- **Follow-up questions**: conversation memory keeps earlier filters ("now 3 BHK", "show cheaper ones").
- **Property comparison**: cards are numbered (#1, #2...). Ask *"Compare #1 and #3"* to get a comparison table with the best values highlighted and an AI summary.
- **Classic search too**: filter sidebar, pagination, property details page.
- **Multilingual replies**: the assistant answers in the language you write (English, Hindi, Marathi).
- **Production-minded backend**: request validation, global exception handling, friendly errors when the AI is rate limited or unavailable, configurable CORS.
- **Tested**: 39 automated tests (unit, web layer, real MySQL integration) and a GitHub Actions CI pipeline.

## 📸 Screenshots

| Home | Search with filters |
|---|---|
| ![Home](docs/screenshots/home.png) | ![Search](docs/screenshots/search.png) |

| Property details | AI comparison |
|---|---|
| ![Details](docs/screenshots/details.png) | ![Comparison](docs/screenshots/chat-compare.png) |

| Mobile chat | Tests |
|---|---|
| ![Mobile chat](docs/screenshots/chat-mobile.png) | ![Tests](docs/screenshots/tests.png) |

## 🏗️ Architecture

```mermaid
flowchart LR
    subgraph Browser
        UI["React + Vite + Tailwind<br/>Home, Search, Details, AI Chat"]
    end

    subgraph Backend["Spring Boot 4 (Java 21)"]
        PC["PropertyController<br/>/api/properties"]
        CC["ChatController<br/>/api/chat"]
        AS["RealEstateAssistantService"]
        TOOLS["PropertySearchTool<br/>searchProperties and compareProperties"]
        MEM["Chat memory and<br/>conversation context"]
        PS["PropertyService<br/>JPA Specifications"]
    end

    DB[("MySQL<br/>real_estate_db")]
    GEM["Google Gemini API<br/>via Spring AI ChatClient"]

    UI -->|REST JSON| PC
    UI -->|REST JSON| CC
    PC --> PS
    CC --> AS
    AS <-->|prompt and tool calls| GEM
    AS --- MEM
    GEM -.->|calls| TOOLS
    TOOLS --> PS
    PS --> DB
```

### What happens when you ask a question

```mermaid
sequenceDiagram
    actor User
    participant UI as React chat
    participant API as Spring Boot /api/chat
    participant AI as Gemini (Spring AI)
    participant DB as MySQL

    User->>UI: Find a 2 BHK in Pune under 70 lakhs
    UI->>API: POST /api/chat (message, conversationId)
    API->>AI: system rules + chat memory + user message + tools
    AI-->>API: call searchProperties(city=Pune, bhk=2, maxPrice=7000000)
    API->>DB: query with JPA Specification
    DB-->>API: matching rows
    API-->>AI: tool result (compact summaries)
    AI-->>API: short explanation text
    API-->>UI: response, properties, comparison, conversationId
    UI-->>User: AI text and numbered property cards
```

### How the AI is kept honest

1. **System prompt** limits the assistant to two tools and forbids facts that did not come from a tool result.
2. **Tool calling**: Gemini only decides *which filters to use*. The database does the searching.
3. **Cards come from the database**: the API returns the real records found by the tool next to the AI's text.
4. **Numbers are computed in Java** (for example price per sq ft), so the model never does arithmetic.
5. **Safe failures**: if Gemini is rate limited or down, the API returns a clear `429` / `503` message instead of a stack trace.

## 🧰 Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Web, Spring Data JPA, Bean Validation, Maven |
| AI | Spring AI 2.1 with the Google GenAI starter, Gemini Developer API (free tier), tool calling, chat memory |
| Database | MySQL 8 (CSV import on first start) |
| Frontend | React 19, Vite, React Router, Tailwind CSS, Axios |
| Testing | JUnit 5, Mockito, Spring MockMvc, GitHub Actions |

## 📁 Project structure

```
ai-real-estate-agent/
├── backend/
│   ├── pom.xml
│   ├── postman/                      Postman collection for the property APIs
│   └── src/
│       ├── main/java/com/realestate/backend/
│       │   ├── ai/                   ChatClient config, system prompt, tools, AI error translation
│       │   ├── config/               CORS
│       │   ├── controller/           PropertyController, ChatController
│       │   ├── dto/                  Request and response objects
│       │   ├── entity/               Property entity
│       │   ├── exception/            Custom exceptions and global handler
│       │   ├── importer/             CSV import on first start
│       │   ├── repository/           Spring Data JPA repository
│       │   └── service/              Search logic (JPA Specifications)
│       ├── main/resources/           application.properties, data/Pune_House_Data.csv
│       └── test/java/...             Unit, web layer and database tests
├── frontend/
│   └── src/
│       ├── api/                      Axios client, property and chat API calls
│       ├── components/               Navbar, PropertyCard, FilterSidebar, chat/ ...
│       ├── pages/                    Home, Search, Details, Chat
│       └── utils/                    Formatting and error helpers
├── docs/screenshots/
└── .github/workflows/ci.yml
```

## 🔌 API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/properties?page=0&size=10` | Paginated list (size 1 to 50) |
| GET | `/api/properties/{id}` | Property details (404 if not found) |
| POST | `/api/properties/search` | Search by city, location, price range, BHK, bedrooms, bathrooms, parking, type, amenities |
| POST | `/api/chat` | Talk to the AI assistant |

**Chat request**

```json
{
  "message": "Find a 2 BHK in Pune under 70 lakhs",
  "conversationId": "demo-session-1"
}
```

**Chat response**

```json
{
  "response": "I found 5 matching properties...",
  "properties": [ { "id": 12, "title": "...", "price": 6500000, "bhk": 2 } ],
  "comparison": [],
  "conversationId": "demo-session-1"
}
```

Errors always have the same shape (`status`, `error`, `message`, `path`, `timestamp`, and `validationErrors` for
validation problems). Examples: `400` invalid input, `404` unknown property, `429` AI free limit reached, `503` AI unavailable.

## 🚀 Getting started

### Prerequisites

- Java JDK 21
- Node.js (current LTS) and npm
- MySQL Server 8
- A free Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey)

### 1. Clone

```bash
git clone https://github.com/<your-username>/ai-real-estate-agent.git
cd ai-real-estate-agent
```

### 2. Create the database

In MySQL Workbench (or the `mysql` shell):

```sql
CREATE DATABASE real_estate_db;
```

Tables are created automatically. On the first start the CSV in `backend/src/main/resources/data` is imported
when the `properties` table is empty.

### 3. Set environment variables

Secrets are never stored in the code. Set these in the terminal that starts the backend (or in your IDE run configuration).

| Variable | Required | Description |
|---|---|---|
| `DB_PASSWORD` | yes | MySQL password |
| `GEMINI_API_KEY` | yes | Gemini API key from Google AI Studio |
| `DB_USERNAME` | no | MySQL user, default `root` |
| `GEMINI_MODEL` | no | Gemini model name, default `gemini-3.5-flash-lite` |
| `CORS_ALLOWED_ORIGINS` | no | Comma separated frontend URLs, default `http://localhost:5173` |

Windows PowerShell:

```powershell
$env:DB_PASSWORD="your-mysql-password"
$env:GEMINI_API_KEY="your-gemini-api-key"
```

macOS / Linux:

```bash
export DB_PASSWORD="your-mysql-password"
export GEMINI_API_KEY="your-gemini-api-key"
```

### 4. Run the backend

```bash
cd backend
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

The API is now on `http://localhost:8080`.

### 5. Run the frontend

```bash
cd frontend
cp .env.example .env          # Windows: copy .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173`. In development Vite proxies `/api` to the backend.

Frontend settings (`frontend/.env`):

| Variable | Description |
|---|---|
| `VITE_USE_MOCK_CHAT` | `false` uses the real AI. `true` uses a built-in mock for UI work without a backend AI |
| `VITE_API_BASE_URL` | Leave empty in development. Set to the backend URL when the frontend is deployed |

## ✅ Testing

```bash
cd backend
./mvnw test
```

- **Unit tests**: AI tools (filter mapping, card numbering, comparison rules) and Gemini error translation.
- **Web layer tests** (MockMvc): validation, status codes, error format, CORS.
- **Database integration tests**: run against the real MySQL database when `DB_PASSWORD` is set, otherwise they are skipped.

GitHub Actions runs the backend tests (without the database tests) and the frontend lint and build on every push.

## ⚠️ Limitations

- Chat memory and the "#1, #2" context live in server memory, so they reset when the backend restarts.
- Gemini's free tier has rate limits. When they are hit, the app shows a friendly message and the user can retry.
- The listings come from a sample CSV dataset, not live availability.
- Comparison works on the properties from the latest search (2 or 3 at a time).

## 🔭 Future improvements

- Persist chat memory in MySQL (Spring AI session memory) so it survives restarts
- Save favourite properties and user accounts
- Map view of results
- Stream the AI answer token by token
- Rate limiting on `/api/chat`

## 👤 Author

Built by **Abhishek Pawar** as a full-stack AI portfolio project.