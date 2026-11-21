import os
from pathlib import Path
from dotenv import load_dotenv
from groq import Groq
import numpy as np
from sentence_transformers import SentenceTransformer


# Cosine similarity is a measure of similarity between two non-zero vectors of an inner product space that
# measures the cosine of the angle between them. It is often used to measure document similarity in text analysis.

# The Formula for cosine similarity is:
# cos(θ) = (A . B) / (||A|| * ||B||)
# where A and B are vectors, ||A|| and ||B|| are the magnitudes of the vectors, and A . B is the dot product of the vectors.
# Dot product example: A = [1, 2, 3], B = [4, 5, 6]
# A . B = 1*4 + 2*5 + 3*6
def cosine_similarity(a, b):
    return np.dot(a, b) / (
        np.linalg.norm(a) * np.linalg.norm(b)
    )


# SentenceTransformer is a library that provides pre-trained models for generating sentence embeddings. 
# These embeddings can be used for various comparison tasks .

model = SentenceTransformer("all-MiniLM-L6-v2") #384
text = "Machine learning is fun."

# This will give you the embedding of the text. You can use this embedding to find the similarity between two texts.
embedding=model.encode(text)
print(embedding.shape)
print(embedding[:10])

# t1="There are 24 paid leaves"
# t2="cat is a wild animal"

# v1=model.encode(t1)
# v2=model.encode(t2)
# print(cosine_similarity(v1, v2))