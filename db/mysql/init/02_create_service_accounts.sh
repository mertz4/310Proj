#!/bin/bash
#creates one least-privilege MySQL account per service, using credentials from .env.
#each account can only touch its own database.
set -euo pipefail

mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS '${USER_DB_USER}'@'%' IDENTIFIED BY '${USER_DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON bookstore_users.* TO '${USER_DB_USER}'@'%';

CREATE USER IF NOT EXISTS '${ORDER_DB_USER}'@'%' IDENTIFIED BY '${ORDER_DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON bookstore_orders.* TO '${ORDER_DB_USER}'@'%';

FLUSH PRIVILEGES;
SQL
