import os
from pathlib import Path
from dotenv import load_dotenv
from groq import Groq

project_root = Path(__file__).resolve().parents[2]
load_dotenv(project_root / ".env")
api_key = os.getenv("GROQ_API_KEY")

if not api_key:
    raise ValueError(
        f"GROQ_API_KEY was not found. Add it to {project_root / '.env'}"
    )

client = Groq(api_key=api_key) 

model = "openai/gpt-oss-20b"
questions = [
    "What is Padho with Pratyush?",
    "What subjects does it teach?",
    "Who is it for?",
]

prompt = "Answer each question separately:\n" + "\n".join(
    f"{number}. {question}"
    for number, question in enumerate(questions, start=1)
)
messages = [{"role": "user", "content": prompt}]

response = client.chat.completions.create(model=model, messages=messages)

answer = response.choices[0].message.content

print(answer or "The model returned an empty response.")