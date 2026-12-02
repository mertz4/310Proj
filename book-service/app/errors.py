"""Error types raised by the business layer, and how each becomes a JSON response."""
from flask import Flask, jsonify
from werkzeug.exceptions import HTTPException


class InvalidInput(Exception):
    """The request is malformed or breaks a rule -> 400."""


class NotFound(Exception):
    """The requested book doesn't exist -> 404."""


class Conflict(Exception):
    """The request clashes with existing data, e.g. a duplicate ISBN -> 409."""


STATUS_BY_ERROR = {InvalidInput: 400, NotFound: 404, Conflict: 409}


def error_response(status: int, message: str):
    return jsonify({"error": message}), status


def register_error_handlers(app: Flask) -> None:

    for error_type, status in STATUS_BY_ERROR.items():
        app.register_error_handler(error_type, lambda e, status=status: error_response(status, str(e)))

    @app.errorhandler(HTTPException)
    def http_error(e):
        # Flask's own errors (404 unknown URL, 405 wrong method...) as JSON instead of HTML pages
        return error_response(e.code, e.name)

    @app.errorhandler(Exception)
    def unexpected(e):
        app.logger.exception(e)
        return error_response(500, "Internal server error")
