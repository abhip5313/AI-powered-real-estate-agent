# PuneHomes AI: Frontend

React frontend for the AI-Powered Real Estate Agent project.

## Tech stack

- React 19 + Vite
- React Router
- Tailwind CSS
- Axios

## Pages

| Route | Page |
|---|---|
| `/` | Home: hero search and featured properties |
| `/search` | Property search with filters and pagination |
| `/property/:id` | Property details |
| `/chat` | AI assistant chat |

## Run locally

1. Start the Spring Boot backend on `http://localhost:8080`.
2. In this folder run:

```bash
npm install
npm run dev
```

3. Open `http://localhost:5173`.

Vite proxies `/api` requests to the backend, so no CORS setup is needed in development.

## Chat mock mode

`.env` controls the chat:

```
VITE_USE_MOCK_CHAT=true
```

- `true`: the chat uses a temporary built-in mock that searches the real database.
- `false`: the chat calls the real `POST /api/chat` endpoint (Gemini AI, Module 3).

Restart `npm run dev` after changing `.env`.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Start the development server |
| `npm run build` | Create a production build in `dist/` |
| `npm run lint` | Run Oxlint |
| `npm run preview` | Preview the production build |