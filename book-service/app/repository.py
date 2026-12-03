import re

from bson import ObjectId
from pymongo import ReturnDocument
from pymongo.database import Database
from pymongo.errors import DuplicateKeyError

from .errors import Conflict

DUPLICATE_ISBN = "A book with this ISBN already exists"


class BookRepository:

    def __init__(self, database: Database):
        self._books = database["books"]

    def search(self, keyword: str) -> list[dict]:
        query = {}
        if keyword:
            #escape it so a "." or "(" in the search isn't treated as regex
            pattern = {"$regex": re.escape(keyword), "$options": "i"}
            query = {"$or": [{"title": pattern}, {"author": pattern}]}
        return list(self._books.find(query).sort("title", 1))

    def insert(self, book: dict) -> dict:
        try:
            result = self._books.insert_one(book)
        except DuplicateKeyError:
            raise Conflict(DUPLICATE_ISBN)
        return {**book, "_id": result.inserted_id}

    def update(self, book_id: str, changes: dict) -> dict | None:
        if not ObjectId.is_valid(book_id):   #not even a well-formed id, so it can't exist
            return None
        try:
            return self._books.find_one_and_update(
                {"_id": ObjectId(book_id)},
                {"$set": changes},
                return_document=ReturnDocument.AFTER)
        except DuplicateKeyError:
            raise Conflict(DUPLICATE_ISBN)

    def find(self, book_id: str) -> dict | None:
        if not ObjectId.is_valid(book_id):
            return None
        return self._books.find_one({"_id": ObjectId(book_id)})

    def take_stock(self, book_id: str, quantity: int) -> dict | None:
        """None if the book is missing or has fewer than quantity copies"""
        if not ObjectId.is_valid(book_id):
            return None
        #check and decrement in one atomic update so two orders can't oversell
        return self._books.find_one_and_update(
            {"_id": ObjectId(book_id), "stock": {"$gte": quantity}},
            {"$inc": {"stock": -quantity}},
            return_document=ReturnDocument.AFTER)

    def return_stock(self, book_id: str, quantity: int) -> None:
        if ObjectId.is_valid(book_id):
            self._books.update_one({"_id": ObjectId(book_id)}, {"$inc": {"stock": quantity}})
