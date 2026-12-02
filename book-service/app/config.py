"""Settings read from environment variables.

The defaults are for running the service directly on your machine against the Docker
databases; docker-compose overrides them when the service runs in a container.
"""
import os

PORT = int(os.getenv("PORT", "8082"))
MONGO_URI = os.getenv(
    "MONGO_URI",
    "mongodb://book_svc:book_svc_pass@localhost:27017/bookstore_books?authSource=bookstore_books",
)
USER_SERVICE_URL = os.getenv("USER_SERVICE_URL", "http://localhost:8081")
