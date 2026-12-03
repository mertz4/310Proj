"""the user service owns sessions, so we ask it who a token belongs to"""
import hmac
from functools import wraps

import requests
from flask import g, request

from . import config
from .errors import error_response

_http = requests.Session()


def require_auth(*roles: str):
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


def require_service_key(view):
    """only the other services call these, never the client apps"""
    @wraps(view)
    def wrapper(*args, **kwargs):
        sent = request.headers.get("X-Service-Key", "").encode()
        #constant time compare so the key can't be guessed from response times
        if not config.SERVICE_KEY or not hmac.compare_digest(sent, config.SERVICE_KEY.encode()):
            return error_response(403, "Service key required")
        return view(*args, **kwargs)
    return wrapper
