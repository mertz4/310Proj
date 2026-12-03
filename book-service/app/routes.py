from flask import Blueprint, jsonify, request

from .auth import require_auth, require_service_key
from .service import BookService


def create_book_routes(book_service: BookService) -> Blueprint:
    routes = Blueprint("books", __name__, url_prefix="/api/books")

    @routes.get("")
    @require_auth()   #customers and managers can both search
    def search_books():
        books = book_service.search(request.args.get("q"))
        return jsonify({"count": len(books), "books": books})

    @routes.post("")
    @require_auth("MANAGER")
    def add_book():
        return jsonify(book_service.add(_json_body())), 201

    @routes.patch("/<book_id>")
    @require_auth("MANAGER")
    def update_book(book_id):
        return jsonify(book_service.update(book_id, _json_body()))

    @routes.post("/reserve")
    @require_service_key
    def reserve_stock():
        return jsonify({"books": book_service.reserve(_json_body())})

    @routes.post("/release")
    @require_service_key
    def release_stock():
        book_service.release(_json_body())
        return "", 204

    return routes


def _json_body():
    #force: parse even without a json content type, silent: bad json gives None and the service sends a 400
    return request.get_json(force=True, silent=True)
