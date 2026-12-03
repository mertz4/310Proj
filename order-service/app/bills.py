import os
from html import escape

from . import config

TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Bill - Order #{order_id}</title>
<style>
  body {{ font-family: Arial, sans-serif; margin: 40px; color: #222; }}
  h1 {{ margin-bottom: 4px; }}
  .meta {{ color: #555; margin-bottom: 24px; }}
  table {{ width: 100%; border-collapse: collapse; }}
  th, td {{ padding: 8px; border-bottom: 1px solid #ccc; text-align: left; }}
  .num {{ text-align: right; }}
  tfoot td {{ font-weight: bold; border-bottom: none; }}
</style>
</head>
<body>
<h1>Online Bookstore</h1>
<div class="meta">
  Order ID: <strong>#{order_id}</strong><br>
  Customer: {customer}<br>
  Date: {date}
</div>
<table>
  <thead>
    <tr><th>Title</th><th>Author</th><th>Type</th><th>Due back</th>
        <th class="num">Unit price</th><th class="num">Qty</th><th class="num">Line total</th></tr>
  </thead>
  <tbody>
{rows}
  </tbody>
  <tfoot>
    <tr><td colspan="6" class="num">Total amount due</td><td class="num">${total}</td></tr>
  </tfoot>
</table>
</body>
</html>
"""

ROW = ("    <tr><td>{title}</td><td>{author}</td><td>{type}</td><td>{due}</td>"
       "<td class=\"num\">${price}</td><td class=\"num\">{quantity}</td><td class=\"num\">${line}</td></tr>")


def file_name(order_id: int) -> str:
    return f"order-{order_id}.html"


def render(order: dict) -> str:
    rows = "\n".join(ROW.format(
        title=escape(item["title"]),
        author=escape(item["author"]),
        type="Rent" if item["type"] == "RENT" else "Buy",
        due=item["due_date"].isoformat() if item["due_date"] else "-",
        price=item["unit_price"],
        quantity=item["quantity"],
        line=item["unit_price"] * item["quantity"],
    ) for item in order["items"])
    return TEMPLATE.format(
        order_id=order["id"],
        customer=escape(order["customer_username"]),
        date=order["created_at"].strftime("%Y-%m-%d %H:%M"),
        rows=rows,
        total=order["total_amount"],
    )


def save(order: dict) -> str:
    os.makedirs(config.BILLS_DIR, exist_ok=True)
    name = file_name(order["id"])
    with open(os.path.join(config.BILLS_DIR, name), "w", encoding="utf-8") as f:
        f.write(render(order))
    return name


def read(order: dict) -> str:
    """the saved file, or a fresh copy if it went missing"""
    path = os.path.join(config.BILLS_DIR, order["bill_file"] or file_name(order["id"]))
    if not os.path.exists(path):
        save(order)
    with open(path, encoding="utf-8") as f:
        return f.read()
