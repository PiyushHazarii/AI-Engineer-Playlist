# 🚀 AI Engineering Mastery

A comprehensive, production-ready journey through modern **Applied Generative AI**, covering foundational LLM API mechanics, structured parsing, prompt orchestration, advanced RAG architectures, LangGraph stateful agents, and autonomous multi-agent systems.

---

## 📌 Repository Roadmap & Overview

This repository documents hands-on implementations organized day-by-day and week-by-week:

```text
├── Week 1: LLM Fundamentals & Structured Data
│   ├── Day 01: First LLM API Calls (Groq SDK, messages schema)
│   ├── Day 02: System Instructions & Temperature Tuning
│   ├── Day 03: Tokenization, Encodings & Context Mechanics
│   ├── Day 04: Structured JSON Extraction with Pydantic
│   └── Day 05: Resume Information Extraction & Scoring
├── Week 2: Agent Patterns & Retrieval Basics
│   ├── Day 06: ReAct Agent Architecture (Reasoning + Action)
│   ├── Day 07: Sequential Prompt Chaining Pipelines
│   ├── Day 08: Text Chunking & Preprocessing Strategies
│   └── Day 09: FastAPI Resume Analysis Microservice
├── Week 3: Embeddings, Vector DBs & Production RAG
│   ├── Day 10: Naive RAG Architecture (Retrieval + Generation)
│   ├── Day 11: Sentence Transformer Embeddings & Vector Math
│   ├── Day 12: Production RAG with Cosine Similarity Search
│   ├── Day 13: Cloud Vector DB with Qdrant
│   ├── Day 14: Qdrant Advanced Filtering, Payloads & Queries
│   └── ytscraper: End-to-End YouTube Transcript RAG System
├── Week 4: Evaluation, Workflows & LangGraph
│   ├── Day 15: RAG Evaluation & Ground Truth Validation
│   ├── Day 16: Stateful Graphs & Routing with LangGraph
│   └── Restaurant_AI_Agent: LangGraph Multi-Step Order Simulation
├── Week 5: Multi-Agent Systems
│   └── Mutli_Agent_System: Manager & Specialized Worker Agents
└── Week 6: MCP & Autonomous Coding Agents
    ├── MCP_Server: FastMCP Server with Custom Tool Implementations
    └── AI_Coding_Agent: Autonomous Bug-Fixing Agent with Groq LLM & Verification Loop
```

---

## 📅 Curriculum Breakdown

### **Week 1: Core LLM Engineering & Structured Outputs**
* **Day 01 – First LLM API Calls:** Calling modern LLMs via Groq Cloud API, configuring system and user roles, managing message arrays.
* **Day 02 – System Prompts & Temperature:** Controlling deterministic vs. creative outputs, system constraints, parameter tuning.
* **Day 03 – Tokens & Cost Optimization:** Tokenization mechanics, estimating token budgets, context window constraints.
* **Day 04 – Pydantic Schema Validation:** Enforcing strict schema outputs, JSON mode, and validating unstructured inputs into typed data models.
* **Day 05 – Resume Parser:** Automated resume parsing, candidate skill assessment, and scoring against job descriptions.

### **Week 2: Advanced Prompting & Agent Workflows**
* **Day 06 – ReAct Agent Pattern:** Building the Thought-Action-Observation loop from scratch without high-level abstractions.
* **Day 07 – Prompt Chaining:** Multi-stage sequential prompt workflows with state handoff.
* **Day 08 – Text Chunking Strategies:** Fixed-size chunking, recursive character splitting, sliding windows, and overlap analysis.
* **Day 09 – Resume Screening API:** Deploying an asynchronous FastAPI microservice to parse PDF resumes and evaluate fit.

### **Week 3: Embeddings, Vector Stores & RAG**
* **Day 10 – Basic RAG:** In-memory context retrieval and prompt augmentation.
* **Day 11 – Dense Embeddings:** Using `sentence-transformers/all-MiniLM-L6-v2` for generating semantic dense vectors.
* **Day 12 – Similarity Retrieval:** Vector similarity search with NumPy cosine distance and Top-K retrieval.
* **Day 13 – Qdrant Vector Database:** Cloud cluster setup, collection indexing, upserting point payloads.
* **Day 14 – Advanced Qdrant Operations:** Filtered queries, payload schemas, distance metrics, and vector management.
* **Project – YouTube Transcript RAG (`ytscraper`):**
  * Automated transcript extraction and semantic chunking.
  * Vector embedding store and FastAPI search endpoint.
  * Evaluation dataset generation with golden test sets.

### **Week 4: Evaluation & LangGraph Stateful Workflows**
* **Day 15 – RAG Evaluation:** Assessing accuracy, context relevance, faithfulness, and ground truth scoring.
* **Day 16 – LangGraph Fundamentals:** Graph states, nodes, transitions, conditional branches, and compiled state machines.
* **Project – Restaurant AI Agent (`Restaurant_AI_Agent`):**
  * Interactive ordering workflow built with LangGraph.
  * Validates menu availability, manages kitchen cooking cycles, and executes serving steps.
  * Dynamic PDF visual workflow generator.

### **Week 5: Autonomous Multi-Agent Orchestration**
* **Project – Multi-Agent System (`Mutli_Agent_System`):**
  * Hierarchical Manager Agent delegating specialized subtasks.
  * Search Specialist Agent (Tavily search tool).
  * Calculation Specialist Agent (Math calculation tool).
  * Shared execution notes and token consumption tracking.

### **Week 6: MCP & Autonomous Coding Agents**
* **Project – FastMCP Server (`MCP_Server`):**
  * Building a Model Context Protocol (MCP) server using FastMCP.
  * Exposing custom callable tools to Claude Desktop / MCP-compatible clients.
* **Project – Mini Coding Agent (`AI_Coding_Agent`):**
  * Fully autonomous bug-fixing agent with Groq LLM and tool calling without LangGraph.
  * Custom tools: `search_files`, `search_in_file`, and atomic `replace_line`.
  * Multi-attempt execution loop with automated compilation/running (`g++`, `javac`/`java`).
  * Self-healing compiler error feedback loop and automatic file snapshot rollback safety.
  * Multi-language test environments (C++ and Java).

---

## 🛠️ Tech Stack

* **LLM Providers:** Groq (`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, Llama 3 models)
* **Agent Frameworks & Protocols:** LangGraph, Custom ReAct Loops, FastMCP (Model Context Protocol)
* **Vector Databases & Search:** Qdrant Cloud, NumPy Cosine Similarity
* **Embeddings:** HuggingFace `sentence-transformers` (`all-MiniLM-L6-v2`)
* **API & Backend:** FastAPI, Pydantic v2, Uvicorn
* **Tools & Compilers:** Tavily API, PyPDF, UV package manager, g++, JDK/javac

---

## ⚙️ Quickstart & Setup

### 1. Clone Repository
```bash
git clone <repository_url>
cd Piyush_AI_Engineer
```

### 2. Configure Environment Variables
Copy the template configuration file:
```bash
cp .env.example .env
```
Fill in your credentials in `.env`:
```ini
GROQ_API_KEY=your_groq_api_key_here
GOOGLE_API_KEY=your_google_api_key_here
OPENROUTER_API_KEY=your_openrouter_api_key_here
QDRANT_URL=your_qdrant_url_here
QDRANT_API_KEY=your_qdrant_api_key_here
TAVILY_API_KEY=your_tavily_api_key_here
```

### 3. Create & Activate Virtual Environment
```bash
python -m venv .venv

# Windows (PowerShell)
.venv\Scripts\Activate.ps1

# Linux / macOS
source .venv/bin/activate
```

### 4. Install Dependencies
```bash
pip install groq langgraph langchain-groq qdrant-client sentence-transformers fastapi uvicorn pydantic python-dotenv pypdf tavily-python numpy
```

---

## 🔒 Security Best Practices

* Sensitive API keys and `.env` files are strictly excluded from version control via `.gitignore`.
* Virtual environments (`.venv/`, `venv/`, `.vevn/`) and bytecaches (`__pycache__/`) are untracked.
* A clean template is provided in [`.env.example`](.env.example) for environment bootstrap.

---

## 👤 Author
* **Piyush** – AI Engineering & Generative AI Systems
