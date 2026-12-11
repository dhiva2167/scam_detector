# Scam Detector

An event-driven phishing, fraud, and suspicious-message analysis platform built with **Spring Boot**, **Apache Kafka**, **MongoDB**, **Spring AI (Gemini)**, and a **React + TypeScript** console.

Unlike a simple "paste text into an LLM" wrapper, this system combines deterministic threat intelligence, SHA-256 deduplication caching, non-blocking Kafka retries with a replayable Dead Letter Queue, Server-Sent Events (SSE) live status streaming, and human-in-the-loop accuracy tracking.

---

## Architecture

```mermaid
flowchart LR
    UI["React + TypeScript UI"] -->|"POST /api/analyze"| RL["RateLimitFilter (20 req/min/IP)"]
    RL --> ING["IngestionService"]
    ING -->|"SHA-256 cache hit (200 OK)"| DB[("MongoDB")]
    ING -->|"Cache miss -> PENDING (202 Accepted)"| K["Kafka: suspicious-messages"]
    K -->|"Consume + @RetryableTopic (3 attempts)"| AI["AiAnalysisService"]
    AI --> TI["ThreatIntelService (URL regex, blocklist, heuristics)"]
    TI --> LLM["Gemini via Spring AI (prompt-injection guard)"]
    LLM -->|"Save verdict & increment metrics"| DB
    AI -->|"Live SSE updates"| SSE["GET /api/dashboard/stream/{messageId}"]
    SSE --> UI
    AI -->|"Exhausted retries -> @DltHandler"| DLT["DeadLetterEvent (MongoDB) + /api/ops/dlq/replay"]
```

---

## Key Engineering Features

- **SHA-256 Deduplication Cache (`200` vs `202`):** `HashUtil.sha256Normalized` hashes incoming content before hitting Kafka. Previously analyzed messages increment `reportCount` ("viral scams") and return `200 OK` immediately without redundant LLM calls; new messages return `202 Accepted` with a tracking ID.
- **Resilient Kafka Consumer & Replayable DLQ:** `IngestionService` waits for broker acknowledgement (`.get(10, TimeUnit.SECONDS)`). Consumers use `@RetryableTopic` (`3` attempts, `2000ms` initial delay with `2.0x` backoff) and a `@DltHandler` that marks failures, notifies SSE subscribers, and persists `DeadLetterEvent` records inspectable and replayable via `/api/ops/dlq`.
- **Consumer Idempotency:** Duplicate Kafka deliveries are skipped using message status checks, `verdictRepository.existsByMessageId`, a unique MongoDB index on `messageId`, and `DuplicateKeyException` handling.
- **Deterministic Threat Intel + Prompt-Injection Guard:** `ThreatIntelService` extracts URLs, resolves subdomains against a MongoDB blocklist (`ThreatDomain`), flags URL shorteners (`bit.ly`, `tinyurl.com`, `t.co`, `cutt.ly`, `rb.gy`, `is.gd`, `ow.ly`), raw IPv4 hosts, and risky TLDs (`.xyz`, `.top`, `.click`, `.tk`, `.online`). User content is isolated inside `<untrusted_message>` tags, and any `threatDbMatch` deterministically enforces `scam = true` and `riskScore >= 85`.
- **Real-Time SSE Streaming:** `AnalysisStreamService` pushes named `"status"` SSE events (`PENDING` -> `ANALYZING` -> `RETRYING` -> `COMPLETED` / `FAILED`) to the React UI instead of client polling.
- **API Protection & Feedback Loop:** IP-based sliding-window `RateLimitFilter` (`429 Too Many Requests` with `X-RateLimit-*` headers) protects `/api/analyze*`, `@RestControllerAdvice` standardizes validation errors, and `/api/feedback` computes live false-positive/false-negative accuracy metrics.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Backend** | Java 17, Spring Boot 4.1.1, Spring MVC, Bean Validation, Lombok |
| **Messaging** | Apache Kafka (`spring-boot-starter-kafka`, `@RetryableTopic`, DLT; Aiven SSL or local Docker) |
| **Database** | MongoDB / MongoDB Atlas (`spring-boot-starter-data-mongodb`, `MongoTemplate` aggregations) |
| **AI Integration** | Spring AI 2.0.1 (`spring-ai-starter-model-openai`) -> Gemini OpenAI-compatible API (`gemini-3.5-flash-lite`) |
| **Frontend** | React 19, TypeScript, Vite 8, Tailwind CSS v4 (`@tailwindcss/vite`), Lucide icons |

---

## Project Structure

```text
Scam_detector/
├── Scam_detector/                  # Spring Boot backend
│   ├── docker-compose.yml          # Local MongoDB + Confluent Kafka containers
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/Scam_detector/
│       │   ├── analysis/           # Kafka consumer, @RetryableTopic, @DltHandler, AI prompt & guardrails
│       │   ├── config/             # CorsConfig, GlobalExceptionHandler, RateLimitFilter
│       │   ├── dashboard/          # Aggregations, search, status, SseEmitter streaming
│       │   ├── dto/                # Request/response records & structured AI output schema
│       │   ├── feedback/           # User verdict corrections & accuracy metrics
│       │   ├── ingestion/          # SHA-256 cache check, single/batch ingestion, Kafka producer
│       │   ├── model/              # MongoDB documents (SuspiciousMessage, ScamVerdict, ThreatDomain, etc.)
│       │   ├── ops/                # DLQ listing & replay service/controller
│       │   ├── repository/         # Spring Data MongoDB repositories
│       │   ├── threats/            # URL extractor, domain blocklist CRUD, heuristics
│       │   └── util/               # HashUtil (SHA-256 content normalizer)
│       ├── main/resources/
│       │   ├── application.properties      # Env-driven config (no secrets)
│       │   └── application-ssl.properties  # Optional Aiven Kafka mTLS profile
│       └── test/                   # Unit tests (HashUtilTest, ThreatIntelServiceTest)
├── scam-defender-ui/               # React + Vite + TypeScript UI
│   ├── .env.example
│   └── src/
│       ├── api/client.ts           # Typed fetch wrappers & EventSource SSE listener
│       ├── components/             # ScannerTab, BatchTab, ThreatIntelTab, OpsTab
│       └── types/scam.ts
├── .env.example                    # Backend environment variable template
└── .gitignore                      # Ignores .env*, certs/, *.pem/*.key/*.cert, build outputs
```

---

## REST API Endpoints

### Analysis & Ingestion
| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/analyze` | Submit a single message (`200` on SHA-256 cache hit, `202` when queued to Kafka) |
| `POST` | `/api/analyze/batch` | Submit up to 20 messages in one batch (`202 Accepted`) |

### Dashboard & Live Streaming
| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/dashboard/status/{messageId}` | Fetch current analysis status and verdict |
| `GET` | `/api/dashboard/stream/{messageId}` | SSE stream emitting named `"status"` updates |
| `GET` | `/api/dashboard/stats` | Aggregated totals, scam counts, average risk score, top scam types |
| `GET` | `/api/dashboard/recent` | Latest 20 analyzed verdicts |
| `GET` | `/api/dashboard/viral` | Top repeated scams ranked by `reportCount` |
| `GET` | `/api/dashboard/search?scam=&minRisk=&q=` | Filter verdict history by classification, min risk score, or keyword |

### Threat Intelligence, Feedback & Operations
| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/threats/domains` | List blocklisted domains |
| `POST` | `/api/threats/domains` | Add a malicious domain (`domain`, `category`) |
| `DELETE` | `/api/threats/domains/{id}` | Remove a domain from the blocklist |
| `POST` | `/api/feedback/{messageId}` | Log human feedback (`actualScam`, optional `comment`) |
| `GET` | `/api/feedback/accuracy` | View accuracy %, false positives, and false negatives |
| `GET` | `/api/feedback/{messageId}` | List feedback entries for a verdict |
| `GET` | `/api/ops/dlq` | Inspect failed messages in the Dead Letter Queue |
| `POST` | `/api/ops/dlq/{messageId}/replay` | Replay a failed DLQ message back into Kafka |

---

## Local Setup

### 1. Configure Environment Variables

Copy `.env.example` to `.env` at the repository root and fill in your credentials (`.env` is gitignored and loaded automatically by `application.properties`):

```powershell
Copy-Item .env.example .env
```

Choose how you want to run infrastructure:
- **Option A — Local Docker (`Scam_detector/docker-compose.yml`):**
  1. In `.env`, leave `SPRING_PROFILES_ACTIVE=` blank and set `MONGODB_URI=mongodb://localhost:27017/scam_detector` and `KAFKA_BOOTSTRAP_SERVERS=localhost:9092`.
  2. Start MongoDB and Kafka:
     ```powershell
     docker compose -f .\Scam_detector\docker-compose.yml up -d
     ```
- **Option B — Cloud (MongoDB Atlas + Aiven Kafka SSL):**
  1. Set `SPRING_PROFILES_ACTIVE=ssl` in `.env`.
  2. Set your Atlas `MONGODB_URI`, Aiven `KAFKA_BOOTSTRAP_SERVERS`, and `GEMINI_API_KEY`.
  3. Place `ca.pem`, `service.cert`, and `service.key` inside `Scam_detector/src/main/resources/certs/` (gitignored), or supply `KAFKA_SSL_KEYSTORE_CERT`, `KAFKA_SSL_KEYSTORE_KEY`, and `KAFKA_SSL_TRUSTSTORE_CERT` via environment variables.

*(Optional)* For a non-default backend URL in the UI, copy `scam-defender-ui/.env.example` to `scam-defender-ui/.env.local` and set `VITE_API_URL`.

### 2. Run the Backend (`localhost:8080`)

```powershell
.\Scam_detector\mvnw.cmd -f .\Scam_detector\pom.xml spring-boot:run
```

### 3. Run the Frontend (`localhost:5173`)

```powershell
npm --prefix .\scam-defender-ui install
npm --prefix .\scam-defender-ui run dev
```

---

## Tests & Verification

```powershell
# Backend unit tests
.\Scam_detector\mvnw.cmd -f .\Scam_detector\pom.xml test "-Dtest=HashUtilTest,ThreatIntelServiceTest"

# Frontend lint & production build
npm --prefix .\scam-defender-ui run lint
npm --prefix .\scam-defender-ui run build
```

---

## Security Notes

- Real secrets (`.env`, `.env.*` other than `.env.example`), SSL certificates/private keys (`certs/`, `*.pem`, `*.key`, `*.cert`), and build artifacts (`target/`, `dist/`, `node_modules/`) are excluded via `.gitignore`.
- Never commit database credentials, API keys, or Aiven certificates to version control.
