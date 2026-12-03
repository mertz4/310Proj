"""settings from environment variables, defaults are for running outside docker"""
import os

PORT = int(os.getenv("PORT", "8082"))
MONGO_URI = os.getenv(
    "MONGO_URI",
    "mongodb://book_svc:book_svc_pass@localhost:27017/bookstore_books?authSource=bookstore_books",
)
USER_SERVICE_URL = os.getenv("USER_SERVICE_URL", "http://localhost:8081")
SERVICE_KEY = os.getenv("SERVICE_KEY", "")
