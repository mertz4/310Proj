import requests

from . import config
from .errors import Conflict, InvalidInput, Unavailable

_http = requests.Session()


def reserve(items: list[dict]) -> dict[str, dict]:
    """returns {bookId: book} with the current title, author and price"""
    reply = _post("/api/books/reserve", items)
    if reply.status_code == 200:
        return {book["id"]: book for book in reply.json()["books"]}
    if reply.status_code == 409:
        raise Conflict(_message(reply))
    if reply.status_code in (400, 404):
        raise InvalidInput(_message(reply))
    raise Unavailable("Book service error")


def release(items: list[dict]) -> None:
    if _post("/api/books/release", items).status_code != 204:
        raise Unavailable("Book service error")


def _post(path: str, items: list[dict]):
    try:
        return _http.post(config.BOOK_SERVICE_URL + path, json={"items": items},
                          headers={"X-Service-Key": config.SERVICE_KEY}, timeout=5)
    except requests.RequestException:
        raise Unavailable("Book service unavailable")


def _message(reply) -> str:
    try:
        return reply.json()["error"]
    except (ValueError, KeyError):
        return "Book service error"
