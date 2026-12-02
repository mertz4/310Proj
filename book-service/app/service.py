"""Business layer, rules for searching and managing books """
import math

from .errors import InvalidInput, NotFound
from .repository import BookRepository

MAX_KEYWORD_LENGTH = 100
MAX_TEXT_LENGTH = 255
MAX_STOCK = 1_000_000


class BookService:

    def __init__(self, repository: BookRepository):
        self._repository = repository

    def search(self, keyword: str | None) -> list[dict]:
        keyword = (keyword or "").strip()
        if len(keyword) > MAX_KEYWORD_LENGTH:
            raise InvalidInput(f"Search keyword must be at most {MAX_KEYWORD_LENGTH} characters")
        return [to_json(book) for book in self._repository.search(keyword)]

    def add(self, data) -> dict:
        """FR14: a new book. title, author, price and stock are required."""
        book = _clean(data, partial=False)
        return to_json(self._repository.insert(book))

    def update(self, book_id: str, data) -> dict:
        """FR14: change some of a book's fields"""
        changes = _clean(data, partial=True)
        book = self._repository.update(book_id, changes)
        if book is None:
            raise NotFound("Book not found")
        return to_json(book)


def to_json(book: dict) -> dict:
    """MongoDB document -> API shape. The ObjectId becomes a plain string 'id'."""
    return {
        "id": str(book["_id"]),
        "title": book["title"],
        "author": book["author"],
        "price": book["price"],
        "stock": book["stock"],
        "isbn": book.get("isbn"),
        "genre": book.get("genre"),
        "year": book.get("year"),
    }


# ----Validation: each field has a function that checks the value and returns the cleaned version ----

def _text(name, value):
    if not isinstance(value, str) or not value.strip():
        raise InvalidInput(f"{name} must be a non-empty string")
    if len(value.strip()) > MAX_TEXT_LENGTH:
        raise InvalidInput(f"{name} must be at most {MAX_TEXT_LENGTH} characters")
    return value.strip()


def _price(name, value):
    #bool is excluded on purpose: in Python, True is also an int
    if isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) or value < 0:
        raise InvalidInput(f"{name} must be a number, 0 or more")
    return round(float(value), 2)   # always stored as a double, as the Mongo validator requires


def _whole_number(minimum, maximum):
    def check(name, value):
        if isinstance(value, bool) or not isinstance(value, int) or not minimum <= value <= maximum:
            raise InvalidInput(f"{name} must be a whole number from {minimum} to {maximum}")
        return value
    return check


FIELDS = {
    "title": _text,
    "author": _text,
    "price": _price,
    "stock": _whole_number(0, MAX_STOCK),
    "isbn": _text,
    "genre": _text,
    "year": _whole_number(1, 2100),
}
REQUIRED_FIELDS = ("title", "author", "price", "stock")


def _clean(data, partial: bool) -> dict:
    """Validates a request body. partial=True (updates) means no field is required, but at least one is sent."""
    if not isinstance(data, dict):
        raise InvalidInput("Request body must be a JSON object")

    unknown = sorted(set(data) - FIELDS.keys())
    if unknown:   # catches typos like "stok" instead of silently ignoring them
        raise InvalidInput("Unknown field(s): " + ", ".join(unknown))

    if partial and not data:
        raise InvalidInput("Send at least one field to update")
    if not partial:
        missing = [f for f in REQUIRED_FIELDS if f not in data]
        if missing:
            raise InvalidInput("Missing required field(s): " + ", ".join(missing))

    return {name: FIELDS[name](name, value) for name, value in data.items()}
