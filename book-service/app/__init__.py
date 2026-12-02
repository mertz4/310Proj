"""Book Service: Flask + MongoDB. Builds the app and wires the layers together."""
from flask import Flask
from pymongo import MongoClient

from . import config
from .errors import register_error_handlers
from .repository import BookRepository
from .routes import create_book_routes
from .service import BookService


def create_app() -> Flask:
    app = Flask(__name__)

    # data layer -> business layer -> presentation layer
    database = MongoClient(config.MONGO_URI).get_default_database()   # "bookstore_books", from the URI
    book_service = BookService(BookRepository(database))

    app.register_blueprint(create_book_routes(book_service))
    register_error_handlers(app)
    return app
