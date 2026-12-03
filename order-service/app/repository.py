from contextlib import contextmanager
from datetime import datetime
from typing import Callable

import pymysql
from pymysql.cursors import DictCursor


class OrderRepository:

    def __init__(self, settings: dict):
        self._settings = settings

    @contextmanager
    def _transaction(self):
        #one connection per call, commit if the block finishes, rollback if it raises
        connection = pymysql.connect(**self._settings, cursorclass=DictCursor, autocommit=False)
        try:
            with connection.cursor() as cursor:
                yield cursor
            connection.commit()
        except Exception:
            connection.rollback()
            raise
        finally:
            connection.close()

    def create(self, user: dict, total, items: list[dict], write_bill: Callable[[dict], str]) -> dict:
        """saves the order and its items, then write_bill(order) gives the bill's file name.
        if anything fails nothing is saved"""
        with self._transaction() as cursor:
            cursor.execute(
                "INSERT INTO orders (user_id, customer_username, total_amount) VALUES (%s, %s, %s)",
                (user["id"], user["username"], total))
            order_id = cursor.lastrowid
            cursor.executemany(
                "INSERT INTO order_items (order_id, book_id, title, author, type, unit_price, quantity, due_date)"
                " VALUES (%s, %s, %s, %s, %s, %s, %s, %s)",
                [(order_id, i["book_id"], i["title"], i["author"], i["type"], i["unit_price"], i["quantity"],
                  i["due_date"]) for i in items])

            order = self._find(cursor, order_id)
            bill_file = write_bill(order)
            cursor.execute("UPDATE orders SET bill_file = %s WHERE id = %s", (bill_file, order_id))
            order["bill_file"] = bill_file
            return order

    def find(self, order_id: int) -> dict | None:
        with self._transaction() as cursor:
            return self._find(cursor, order_id)

    def find_all(self, user_id: int | None = None, status: str | None = None,
             start: datetime | None = None, end: datetime | None = None) -> list[dict]:
        conditions, params = [], []
        if user_id is not None:
            conditions.append("user_id = %s")
            params.append(user_id)
        if status is not None:
            conditions.append("payment_status = %s")
            params.append(status)
        if start is not None:
            conditions.append("created_at >= %s")
            params.append(start)
        if end is not None:
            conditions.append("created_at < %s")
            params.append(end)
        where = " WHERE " + " AND ".join(conditions) if conditions else ""

        with self._transaction() as cursor:
            cursor.execute(f"SELECT * FROM orders{where} ORDER BY created_at DESC, id DESC", params)
            orders = cursor.fetchall()
            self._attach_items(cursor, orders)
            return orders

    def set_status(self, order_id: int, status: str) -> bool:
        with self._transaction() as cursor:
            cursor.execute("UPDATE orders SET payment_status = %s WHERE id = %s", (status, order_id))
            #rowcount is 0 when the status didn't change, so check existence separately
            cursor.execute("SELECT 1 FROM orders WHERE id = %s", (order_id,))
            return cursor.fetchone() is not None

    def mark_returned(self, item_id: int, restock: Callable[[], None]) -> bool:
        """false if it was already returned. restock runs before the commit so a failure undoes the mark"""
        with self._transaction() as cursor:
            cursor.execute("UPDATE order_items SET returned_at = NOW() WHERE id = %s AND returned_at IS NULL",
                           (item_id,))
            if cursor.rowcount == 0:
                return False
            restock()
            return True

    def best_sellers(self, start: datetime | None, end: datetime | None, limit: int) -> list[dict]:
        conditions, params = [], []
        if start is not None:
            conditions.append("o.created_at >= %s")
            params.append(start)
        if end is not None:
            conditions.append("o.created_at < %s")
            params.append(end)
        where = " WHERE " + " AND ".join(conditions) if conditions else ""

        with self._transaction() as cursor:
            cursor.execute(
                "SELECT i.book_id, MAX(i.title) AS title, MAX(i.author) AS author,"
                " SUM(IF(i.type = 'BUY', i.quantity, 0)) AS bought,"
                " SUM(IF(i.type = 'RENT', i.quantity, 0)) AS rented"
                " FROM order_items i JOIN orders o ON o.id = i.order_id"
                f"{where} GROUP BY i.book_id ORDER BY bought + rented DESC, title LIMIT %s",
                params + [limit])
            return cursor.fetchall()

    def _find(self, cursor, order_id: int) -> dict | None:
        cursor.execute("SELECT * FROM orders WHERE id = %s", (order_id,))
        order = cursor.fetchone()
        if order is not None:
            self._attach_items(cursor, [order])
        return order

    @staticmethod
    def _attach_items(cursor, orders: list[dict]) -> None:
        #one query for every order's items, not one per order
        if not orders:
            return
        by_id = {order["id"]: order for order in orders}
        for order in orders:
            order["items"] = []
        placeholders = ", ".join(["%s"] * len(by_id))
        cursor.execute(f"SELECT * FROM order_items WHERE order_id IN ({placeholders}) ORDER BY id",
                       list(by_id))
        for item in cursor.fetchall():
            by_id[item["order_id"]]["items"].append(item)
