"""
Tools module for Mini Coding Agent
Provides:
    TOOLS: List of function calling schemas for Groq / OpenAI LLM
    code_files: Function to list all source code files in the workspace
    make_tools: Factory function to generate executable tool functions for a workspace
"""

from pathlib import Path


# ============================================================
# TOOL SCHEMAS FOR GROQ
# ============================================================

TOOLS = [
    {
        "type": "function",
        "function": {
            "name": "search_files",
            "description": "Find which files are related to the bug by searching file names and file contents.",
            "parameters": {
                "type": "object",
                "properties": {
                    "keyword": {
                        "type": "string",
                        "description": "The keyword to search for in filenames and file contents",
                    }
                },
                "required": ["keyword"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "search_in_file",
            "description": "See matching lines with their line numbers in a file. An empty keyword shows the whole file.",
            "parameters": {
                "type": "object",
                "properties": {
                    "path": {
                        "type": "string",
                        "description": "Path to the file (relative to workspace or just filename)",
                    },
                    "keyword": {
                        "type": "string",
                        "description": "Keyword to filter lines. Empty string shows the entire file.",
                        "default": "",
                    },
                },
                "required": ["path"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "replace_line",
            "description": "Replace one whole line in a file at the specified line number (1-based).",
            "parameters": {
                "type": "object",
                "properties": {
                    "path": {
                        "type": "string",
                        "description": "Path to the file to modify",
                    },
                    "line_number": {
                        "type": "integer",
                        "description": "1-based line number to replace",
                    },
                    "new_line": {
                        "type": "string",
                        "description": "The new replacement line content",
                    },
                },
                "required": ["path", "line_number", "new_line"],
            },
        },
    },
]


# ============================================================
# HELPER FUNCTIONS
# ============================================================


def code_files(workspace: Path) -> list[Path]:
    """Workspace ke andar saari source code files return karta hai."""
    extensions = {".cpp", ".hpp", ".h", ".c", ".cc", ".cxx", ".java", ".py"}
    return [p for p in workspace.rglob("*") if p.is_file() and p.suffix.lower() in extensions]


def make_tools(workspace: Path) -> dict:
    """Workspace ke hisaab se callable tools dictionary banata hai."""

    def _resolve_file(path_str: str) -> Path | None:
        p = Path(path_str)
        if not p.is_absolute():
            p = workspace / p
        if p.exists() and p.is_file():
            return p
        # agar relative path match na ho, to filename search karo
        matches = [f for f in code_files(workspace) if f.name.lower() == Path(path_str).name.lower()]
        return matches[0] if matches else None

    def search_files(keyword: str) -> str:
        files = code_files(workspace)
        if not files:
            return "No code files found in workspace."

        keyword_lower = keyword.strip().lower()
        matched = []
        for f in files:
            rel = str(f.relative_to(workspace))
            if keyword_lower in f.name.lower():
                matched.append(f"{rel} (matched filename)")
                continue
            try:
                content = f.read_text(encoding="utf-8", errors="replace")
                if keyword_lower in content.lower():
                    matched.append(f"{rel} (matched file contents)")
            except Exception:
                pass

        if not matched:
            all_files = ", ".join(str(f.relative_to(workspace)) for f in files)
            return f"No files matched keyword '{keyword}'. Available files: {all_files}"

        return "Matching files:\n" + "\n".join(matched)

    def search_in_file(path: str, keyword: str = "") -> str:
        f = _resolve_file(path)
        if not f:
            return f"Error: File '{path}' not found in workspace."

        try:
            lines = f.read_text(encoding="utf-8", errors="replace").splitlines()
        except Exception as e:
            return f"Error reading file '{path}': {e}"

        keyword_lower = (keyword or "").strip().lower()
        output = []
        for i, line in enumerate(lines, start=1):
            if not keyword_lower or keyword_lower in line.lower():
                output.append(f"{i:4d} | {line}")

        if not output:
            return f"No lines matched keyword '{keyword}' in {f.name}."
        return "\n".join(output)

    def replace_line(path: str, line_number: int, new_line: str) -> str:
        f = _resolve_file(path)
        if not f:
            return f"Error: File '{path}' not found in workspace."

        try:
            lines = f.read_text(encoding="utf-8", errors="replace").splitlines()
        except Exception as e:
            return f"Error reading file '{path}': {e}"

        if line_number < 1 or line_number > len(lines):
            return f"Error: line_number {line_number} is out of range. File has {len(lines)} lines."

        old_line = lines[line_number - 1]
        lines[line_number - 1] = new_line

        try:
            f.write_text("\n".join(lines) + "\n", encoding="utf-8")
        except Exception as e:
            return f"Error writing file '{path}': {e}"

        return f"Line {line_number} in {f.name} updated successfully.\nOld: {old_line}\nNew: {new_line}"

    return {
        "search_files": search_files,
        "search_in_file": search_in_file,
        "replace_line": replace_line,
    }
