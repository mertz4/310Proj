from flask import Flask

from . import config
from .errors import register_error_handlers
from .repository import OrderRepository
from .routes import create_order_routes
from .service import OrderService


def create_app() -> Flask:
    app = Flask(__name__)
    order_service = OrderService(OrderRepository(config.DB))
    for blueprint in create_order_routes(order_service):
        app.register_blueprint(blueprint)
    register_error_handlers(app)
    return app
