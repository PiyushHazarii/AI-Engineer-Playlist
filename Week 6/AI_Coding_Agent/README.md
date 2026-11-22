# Mini Coding Agent

A lightweight coding agent that finds and fixes small bugs using Groq LLM and file manipulation tools without LangGraph.

## Structure

```text
Week 6/AI_Coding_Agent/
├── main.py              # Main agent loop (LLM + tools + compiler verification)
├── tools.py             # Groq function calling tools (search_files, search_in_file, replace_line)
├── Practice.java        # Java version of practice code with intentional bugs to fix
└── cpp_project/
    └── main.cpp         # Original C++ version of practice code
```

## How It Works

1. **User input**: You describe the bug in simple English.
2. **Tool calling**: The LLM queries `search_files` to find candidate files, reads code with `search_in_file`, and modifies problematic lines with `replace_line`.
3. **Verification**: The agent compiles and runs the updated code, presenting output for confirmation.
4. **Retry Loop**: Up to 3 attempts with automatic compiler feedback if compilation fails.

## Running

Ensure `GROQ_API_KEY` is present in your root `.env` file, then run:

```bash
# Run against C++ project:
uv run main.py

# Run against Java or custom folder:
uv run main.py .
```
