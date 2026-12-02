"""Token checking (N4, N5). The user service owns sessions, so we ask it who a token belongs to."""
from functools import wraps

import requests
from flask import g, request

from . import config
from .errors import error_response

_http = requests.Session()   #reuses connections to the user service between requests


def require_auth(*roles: str):
    """Decorator: the request needs a valid Bearer token, and (if roles are given) one of those roles.

    On success the logged-in user is available as g.user: {"id", "username", "email", "role"}.
        @require_auth()              any logged-in user
        @require_auth("MANAGER")     managers only
    """
    def decorator(view):
        @wraps(view)
        def wrapper(*args, **kwargs):
            header = request.headers.get("Authorization", "")
            if not header.startswith("Bearer "):
                return error_response(401, "Missing or invalid Authorization header")

            try:
                reply = _http.get(f"{config.USER_SERVICE_URL}/api/auth/me",
                                  headers={"Authorization": header}, timeout=3)
            except requests.RequestException:
                return error_response(503, "Authentication service unavailable")

            if reply.status_code != 200:
                return error_response(401, "Invalid or expired session")

            user = reply.json()
            if roles and user["role"] not in roles:
                return error_response(403, "Not allowed for role " + user["role"])

            g.user = user
            return view(*args, **kwargs)
        return wrapper
    return decorator
