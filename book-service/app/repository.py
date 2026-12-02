"""Data layer: all MongoDB queries for the books collection."""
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
        """Books whose title OR author contains the keyword (case-insensitive). Empty keyword = all books."""
        query = {}
        if keyword:
            #re.escape so characters like "." or "(" are matched literally, not as regex syntax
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
        """Sets only the given fields and returns the updated book, or None if there is no such book."""
        if not ObjectId.is_valid(book_id):   # not even a well-formed id, so it can't exist
            return None
        try:
            return self._books.find_one_and_update(
                {"_id": ObjectId(book_id)},
                {"$set": changes},
                return_document=ReturnDocument.AFTER)
        except DuplicateKeyError:
            raise Conflict(DUPLICATE_ISBN)
