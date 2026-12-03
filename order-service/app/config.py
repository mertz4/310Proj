"""settings from environment variables, defaults are for running outside docker"""
import os

DB = {
    "host": os.getenv("DB_HOST", "localhost"),
    "port": int(os.getenv("DB_PORT", "3308")),
    "user": os.getenv("DB_USER", "order_svc"),
    "password": os.getenv("DB_PASSWORD", "order_svc_pass"),
    "database": "bookstore_orders",
}
USER_SERVICE_URL = os.getenv("USER_SERVICE_URL", "http://localhost:8081")
BOOK_SERVICE_URL = os.getenv("BOOK_SERVICE_URL", "http://localhost:8082")
SERVICE_KEY = os.getenv("SERVICE_KEY", "")
BILLS_DIR = os.getenv("BILLS_DIR", "bills")
