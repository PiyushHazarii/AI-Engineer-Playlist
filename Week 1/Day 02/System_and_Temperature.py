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
prompt = "Suggest me good food name for my restaurant which is in the city of Mumbai and is a all rounder veg nog veg restaurant."
message = {
    "role": "user", 
    "content": prompt
}


# this is the system message which will be sent to the model along with the user message.
# message_system = {
#     "role": "system",
#     "content": "You are my strict office collegue."
# }


message_system = {
    "role": "system",
    "content": "You are a food expert and you have to suggest me good food name for my restaurant which is in the city of Mumbai and is a all rounder veg nog veg restaurant and suggest only five name."
}

# groq ko har prompt mein multiple messages chaiye hota hai issi liye 
# hum ek array of messages send krte hai 
messages = [message_system, message]

# now temperature is a parameter which will control the randomness of the model's output.
# temperature can be set between 0 to 2.
response = client.chat.completions.create(model=model, messages=messages, temperature=2)

# resonspe mein multiple choises of answer aayega usse humko first wala chaiye hoga
# kyuki first wale mein hi iska answer hai 
answer = response.choices[0].message.content

print(answer or "The model returned an empty response.")