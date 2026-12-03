import math

from .errors import Conflict, InvalidInput, NotFound
from .repository import BookRepository

MAX_KEYWORD_LENGTH = 100
MAX_TEXT_LENGTH = 255
MAX_STOCK = 1_000_000
MAX_QUANTITY = 1000


class BookService:

    def __init__(self, repository: BookRepository):
        self._repository = repository

    def search(self, keyword: str | None) -> list[dict]:
        keyword = (keyword or "").strip()
        if len(keyword) > MAX_KEYWORD_LENGTH:
            raise InvalidInput(f"Search keyword must be at most {MAX_KEYWORD_LENGTH} characters")
        return [to_json(book) for book in self._repository.search(keyword)]

    def add(self, data) -> dict:
        book = _clean(data, partial=False)
        return to_json(self._repository.insert(book))

    def update(self, book_id: str, data) -> dict:
        changes = _clean(data, partial=True)
        book = self._repository.update(book_id, changes)
        if book is None:
            raise NotFound("Book not found")
        return to_json(book)

    def reserve(self, data) -> list[dict]:
        """all or nothing"""
        quantities = _stock_request(data)
        taken = {}
        try:
            for book_id, quantity in quantities.items():
                book = self._repository.take_stock(book_id, quantity)
                if book is None:
                    self._why_not_taken(book_id, quantity)
                taken[book_id] = book
        except Exception:
            #put back what was already taken
            for book_id in taken:
                self._repository.return_stock(book_id, quantities[book_id])
            raise
        return [to_json(book) for book in taken.values()]

    def release(self, data) -> None:
        for book_id, quantity in _stock_request(data).items():
            self._repository.return_stock(book_id, quantity)

    def _why_not_taken(self, book_id: str, quantity: int):
        book = self._repository.find(book_id)
        if book is None:
            raise NotFound(f"Book not found: {book_id}")
        raise Conflict(f"Not enough copies of '{book['title']}': {book['stock']} left, {quantity} wanted")


def to_json(book: dict) -> dict:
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



def _text(name, value):
    if not isinstance(value, str) or not value.strip():
        raise InvalidInput(f"{name} must be a non-empty string")
    if len(value.strip()) > MAX_TEXT_LENGTH:
        raise InvalidInput(f"{name} must be at most {MAX_TEXT_LENGTH} characters")
    return value.strip()


def _price(name, value):
    #bool is an int in python, so rule it out first
    if isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) or value < 0:
        raise InvalidInput(f"{name} must be a number, 0 or more")
    return round(float(value), 2)   #the mongo validator wants a double, not an int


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
    """partial=True is for updates: nothing is required but at least one field is"""
    if not isinstance(data, dict):
        raise InvalidInput("Request body must be a JSON object")

    unknown = sorted(set(data) - FIELDS.keys())
    if unknown:   #reject typos like "stok" instead of ignoring them
        raise InvalidInput("Unknown field(s): " + ", ".join(unknown))

    if partial and not data:
        raise InvalidInput("Send at least one field to update")
    if not partial:
        missing = [f for f in REQUIRED_FIELDS if f not in data]
        if missing:
            raise InvalidInput("Missing required field(s): " + ", ".join(missing))

    return {name: FIELDS[name](name, value) for name, value in data.items()}


def _stock_request(data) -> dict[str, int]:
    """{items: [{bookId, quantity}]} -> {bookId: total quantity}"""
    items = data.get("items") if isinstance(data, dict) else None
    if not isinstance(items, list) or not items:
        raise InvalidInput("items must be a non-empty list")

    totals = {}
    for item in items:
        if not isinstance(item, dict) or not isinstance(item.get("bookId"), str):
            raise InvalidInput("Each item needs a bookId")
        quantity = _whole_number(1, MAX_QUANTITY)("quantity", item.get("quantity"))
        #same book can come twice, bought and rented in one order
        totals[item["bookId"]] = totals.get(item["bookId"], 0) + quantity
    return totals
