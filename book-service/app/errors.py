from flask import Flask, jsonify
from werkzeug.exceptions import HTTPException


class InvalidInput(Exception):
    pass


class NotFound(Exception):
    pass


class Conflict(Exception):
    pass


STATUS_BY_ERROR = {InvalidInput: 400, NotFound: 404, Conflict: 409}


def error_response(status: int, message: str):
    return jsonify({"error": message}), status


def register_error_handlers(app: Flask) -> None:

    for error_type, status in STATUS_BY_ERROR.items():
        app.register_error_handler(error_type, lambda e, status=status: error_response(status, str(e)))

    @app.errorhandler(HTTPException)
    def http_error(e):
        #flask's own 404/405 pages are html, keep every error json
        return error_response(e.code, e.name)

    @app.errorhandler(Exception)
    def unexpected(e):
        app.logger.exception(e)
        return error_response(500, "Internal server error")
