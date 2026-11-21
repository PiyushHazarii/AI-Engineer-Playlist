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
prompt = "Do you know Padho with Pratyush?"
message = {
    "role": "user", 
    "content": prompt
}

# groq ko har prompt mein multiple messages chaiye hota hai issi liye 
# hum ek array of messages send krte hai 
messages = [message]

response = client.chat.completions.create(model=model, messages=messages)

# resonspe mein multiple choises of answer aayega usse humko first wala chaiye hoga
# kyuki first wale mein hi iska answer hai 
answer = response.choices[0].message.content

print(answer or "The model returned an empty response.")