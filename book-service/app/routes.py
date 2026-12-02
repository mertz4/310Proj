"""Presentation layer: the book REST endpoints."""
from flask import Blueprint, jsonify, request

from .auth import require_auth
from .service import BookService


def create_book_routes(book_service: BookService) -> Blueprint:
    routes = Blueprint("books", __name__, url_prefix="/api/books")

    @routes.get("")
    @require_auth()   #customers and managers can both search (managers need it to find books to edit)
    def search_books():
        """GET /api/books?q=<keyword>"""
        books = book_service.search(request.args.get("q"))
        return jsonify({"count": len(books), "books": books})

    @routes.post("")
    @require_auth("MANAGER")
    def add_book():
        """FR14. POST /api/books  {title, author, price, stock, isbn?, genre?, year?}"""
        return jsonify(book_service.add(_json_body())), 201

    @routes.patch("/<book_id>")
    @require_auth("MANAGER")
    def update_book(book_id):
        """FR14. PATCH /api/books/<id>  {any of the fields above}"""
        return jsonify(book_service.update(book_id, _json_body()))

    return routes


def _json_body():
    # force: parse even if the client forgot the Content-Type header.
    # silent: bad JSON gives None, which the service rejects with a clear 400.
    return request.get_json(force=True, silent=True)
