from flask import Blueprint, Response, g, jsonify, request

from .auth import require_auth
from .service import OrderService


def create_order_routes(order_service: OrderService) -> list[Blueprint]:
    orders = Blueprint("orders", __name__, url_prefix="/api/orders")
    reports = Blueprint("reports", __name__, url_prefix="/api/reports")

    @orders.post("")
    @require_auth("CUSTOMER")
    def place_order():
        return jsonify(order_service.place(g.user, _json_body())), 201

    @orders.get("/mine")
    @require_auth("CUSTOMER")
    def my_orders():
        return jsonify({"orders": order_service.history(g.user)})

    @orders.get("")
    @require_auth("MANAGER")
    def all_orders():
        return jsonify({"orders": order_service.all_orders(request.args.get("status"))})

    @orders.get("/<int:order_id>")
    @require_auth()
    def get_order(order_id):
        return jsonify(order_service.get(g.user, order_id))

    @orders.get("/<int:order_id>/bill")
    @require_auth()
    def get_bill(order_id):
        return Response(order_service.bill(g.user, order_id), mimetype="text/html")

    @orders.patch("/<int:order_id>")
    @require_auth("MANAGER")
    def update_payment_status(order_id):
        return jsonify(order_service.set_payment_status(order_id, _json_body()))

    @orders.post("/<int:order_id>/items/<int:item_id>/return")
    @require_auth("MANAGER")
    def return_rental(order_id, item_id):
        return jsonify(order_service.return_rental(order_id, item_id))

    @reports.get("/sales")
    @require_auth("MANAGER")
    def sales_report():
        return jsonify(order_service.sales_report(request.args.get("from"), request.args.get("to")))

    return [orders, reports]


def _json_body():
    return request.get_json(force=True, silent=True)
