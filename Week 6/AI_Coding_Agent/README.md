# 🛠️ Mini Coding Agent (LLM + Autonomous Tool Calling)

A lightweight, autonomous coding agent built from scratch using Groq LLM and function calling (without LangGraph or heavy orchestration frameworks). It navigates a codebase, locates bugs described in natural English, edits code line-by-line, verifies fixes via compiler execution, and automatically rolls back if it fails to fix the bug.

---

## 🏗️ Architecture & Project Structure

```text
Week 6/AI_Coding_Agent/
├── main.py                                      # Main autonomous agent loop & execution controller
├── tools.py                                     # Groq function calling tools & workspace handlers
├── Java_test/
│   └── Practice.java                            # Java practice suite with deliberate test cases/bugs
├── cpp_project/
│   └── main.cpp                                 # C++ practice suite with deliberate test cases/bugs
├── Mini Coding Agent Architecture Infographic.png # High-level architecture visualization
└── README.md                                    # Documentation and guide
```

---

## ⚡ Core Concept & Workflow

1. **Bug Report (Natural Language):** You describe the issue in plain English (e.g. *"isPrime is failing on negative numbers"* or *"sum_array is giving incorrect result"*).
2. **Snapshot Creation:** Before touching any code, the agent creates a byte snapshot of all workspace files to ensure zero data loss.
3. **Autonomous Tool Loop (Max 10 steps per attempt):**
   - `search_files(keyword)`: Discovers which files are relevant to the reported bug.
   - `search_in_file(path, keyword)`: Inspects code with 1-based line numbers.
   - `replace_line(path, line_number, new_line)`: Makes precise, atomic single-line code modifications.
4. **Automated Verification:**
   - Compiles and runs the code (`g++` for C++ or `javac`/`java` for Java).
   - If compile fails: Compiler error logs are fed back into the LLM context to self-correct in the next step.
   - If compile succeeds: Displays actual output vs expected output and asks for user confirmation.
5. **Safety Rollback:** If the agent fails to resolve the bug within 3 attempts, all files are automatically restored to their initial snapshot state.

---

## 🚀 How to Run

Ensure `GROQ_API_KEY` is configured in your root `.env` file.

### 1. Run on C++ Project (Default)
```bash
# From Week 6/AI_Coding_Agent directory
uv run main.py

# Or specifying explicit path
python main.py cpp_project
```

### 2. Run on Java Project
```bash
python main.py Java_test
```

### 3. Dependencies
- Python 3.10+
- `groq` SDK
- `python-dotenv`
