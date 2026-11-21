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
prompts = [
    "Hii?",
    "What is Java?",
    "What is Spring Boot?",
    "What is Python?",
    "What is REST API?"
]

role = "user"


for prompt in prompts:
    message = {
        "role": role,
        "content": prompt
    }
    messages = [message]
    response = client.chat.completions.create(model=model,messages=messages, max_tokens=100)
    usage = response.usage
    answer = response.choices[0].message.content

    print(f"Prompt: {prompt} --> Your tokens: {usage.prompt_tokens} "
          f"Completion tokens: {usage.completion_tokens} "
          f"Total tokens: {usage.total_tokens} "
          f"Finish reason: {response.choices[0].finish_reason}")

    print(f"Answer: {answer}\n")

# Finish reason "stop" aayega agar wo max token ke andar stop word aa jaye ya fir wo max token ke andar hi complete ho jaye.
# Agar wo max token ke andar complete nahi hota hai to finish reason hamesha "length" aayega.