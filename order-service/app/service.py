from datetime import date, datetime, timedelta
from decimal import ROUND_HALF_UP, Decimal

from . import bills, book_client
from .errors import Conflict, InvalidInput, NotFound
from .repository import OrderRepository

RENTAL_RATE = Decimal("0.30")
RENTAL_DAYS = 30
MAX_QUANTITY = 100
MAX_LINES = 50
STATUSES = ("PENDING", "PAID")
TYPES = ("BUY", "RENT")
BEST_SELLER_LIMIT = 10
CENT = Decimal("0.01")


class OrderService:

    def __init__(self, repository: OrderRepository):
        self._repository = repository

    def place(self, user: dict, data) -> dict:
        lines = _order_lines(data)
        books = book_client.reserve([{"bookId": b, "quantity": q} for (b, _), q in lines.items()])

        due = date.today() + timedelta(days=RENTAL_DAYS)
        items = []
        for (book_id, kind), quantity in lines.items():
            book = books[book_id]
            #prices always come from the book service, never from the client
            price = Decimal(str(book["price"]))
            if kind == "RENT":
                price = (price * RENTAL_RATE).quantize(CENT, ROUND_HALF_UP)
            items.append({
                "book_id": book_id, "title": book["title"], "author": book["author"], "type": kind,
                "unit_price": price, "quantity": quantity, "due_date": due if kind == "RENT" else None,
            })
        total = sum(item["unit_price"] * item["quantity"] for item in items)

        try:
            order = self._repository.create(user, total, items, bills.save)
        except Exception:
            book_client.release([{"bookId": b, "quantity": q} for (b, _), q in lines.items()])
            raise
        return to_json(order)

    def history(self, user: dict) -> list[dict]:
        return [to_json(o) for o in self._repository.find_all(user_id=user["id"])]

    def all_orders(self, status: str | None) -> list[dict]:
        if status is not None and status not in STATUSES:
            raise InvalidInput("status must be PENDING or PAID")
        return [to_json(o) for o in self._repository.find_all(status=status)]

    def get(self, user: dict, order_id: int) -> dict:
        return to_json(self._visible_order(user, order_id))

    def bill(self, user: dict, order_id: int) -> str:
        return bills.read(self._visible_order(user, order_id))

    def set_payment_status(self, order_id: int, data) -> dict:
        if not isinstance(data, dict) or set(data) != {"paymentStatus"}:
            raise InvalidInput("Send exactly one field: paymentStatus")
        if data["paymentStatus"] not in STATUSES:
            raise InvalidInput("paymentStatus must be PENDING or PAID")
        if not self._repository.set_status(order_id, data["paymentStatus"]):
            raise NotFound("Order not found")
        return to_json(self._repository.find(order_id))

    def return_rental(self, order_id: int, item_id: int) -> dict:
        order = self._repository.find(order_id)
        item = next((i for i in order["items"] if i["id"] == item_id), None) if order else None
        if item is None:
            raise NotFound("Order item not found")
        if item["type"] != "RENT":
            raise Conflict("Only rented items can be returned")

        restock = lambda: book_client.release([{"bookId": item["book_id"], "quantity": item["quantity"]}])
        if not self._repository.mark_returned(item_id, restock):
            raise Conflict("This item was already returned")
        return to_json(self._repository.find(order_id))

    def sales_report(self, start_text: str | None, end_text: str | None) -> dict:
        """both dates are included"""
        start = _parse_date("from", start_text)
        end = _parse_date("to", end_text)
        if start and end and start > end:
            raise InvalidInput("from must not be after to")
        end_exclusive = end + timedelta(days=1) if end else None

        orders = self._repository.find_all(start=start, end=end_exclusive)
        best = self._repository.best_sellers(start, end_exclusive, BEST_SELLER_LIMIT)
        return {
            "from": start_text,
            "to": end_text,
            "orderCount": len(orders),
            "revenue": float(sum((o["total_amount"] for o in orders), Decimal(0))),
            "orders": [to_json(o) for o in orders],
            "bestSellers": [{
                "bookId": b["book_id"], "title": b["title"], "author": b["author"],
                "copiesBought": int(b["bought"]), "copiesRented": int(b["rented"]),
            } for b in best],
        }

    def _visible_order(self, user: dict, order_id: int) -> dict:
        order = self._repository.find(order_id)
        #a customer gets the same 404 for someone else's order as for a missing one
        if order is None or (user["role"] != "MANAGER" and order["user_id"] != user["id"]):
            raise NotFound("Order not found")
        return order


def to_json(order: dict) -> dict:
    today = date.today()
    return {
        "id": order["id"],
        "customerUsername": order["customer_username"],
        "totalAmount": float(order["total_amount"]),
        "paymentStatus": order["payment_status"],
        "createdAt": order["created_at"].isoformat(),
        "items": [{
            "id": i["id"],
            "bookId": i["book_id"],
            "title": i["title"],
            "author": i["author"],
            "type": i["type"],
            "unitPrice": float(i["unit_price"]),
            "quantity": i["quantity"],
            "lineTotal": float(i["unit_price"] * i["quantity"]),
            "dueDate": i["due_date"].isoformat() if i["due_date"] else None,
            "returnedAt": i["returned_at"].isoformat() if i["returned_at"] else None,
            "overdue": i["type"] == "RENT" and i["returned_at"] is None and i["due_date"] < today,
        } for i in order["items"]],
    }


def _order_lines(data) -> dict[tuple[str, str], int]:
    """{items: [{bookId, quantity, type}]} -> {(bookId, type): quantity}, repeats added together"""
    items = data.get("items") if isinstance(data, dict) else None
    if not isinstance(items, list) or not items:
        raise InvalidInput("items must be a non-empty list")
    if len(items) > MAX_LINES:
        raise InvalidInput(f"An order can have at most {MAX_LINES} items")

    lines = {}
    for item in items:
        if not isinstance(item, dict):
            raise InvalidInput("Each item must be an object")
        book_id, quantity, kind = item.get("bookId"), item.get("quantity"), item.get("type")
        if not isinstance(book_id, str) or not book_id:
            raise InvalidInput("Each item needs a bookId")
        if isinstance(quantity, bool) or not isinstance(quantity, int) or not 1 <= quantity <= MAX_QUANTITY:
            raise InvalidInput(f"quantity must be a whole number from 1 to {MAX_QUANTITY}")
        if kind not in TYPES:
            raise InvalidInput("type must be BUY or RENT")
        lines[(book_id, kind)] = lines.get((book_id, kind), 0) + quantity
    return lines


def _parse_date(name: str, text: str | None) -> datetime | None:
    if not text:
        return None
    try:
        return datetime.strptime(text, "%Y-%m-%d")
    except ValueError:
        raise InvalidInput(f"{name} must be a date like 2026-12-31")
