# Online Bookstore

Client/server bookstore: three REST services (Java `HttpServer` + two Python Flask apps)
backed by MySQL and MongoDB, with two JavaFX desktop clients (customer and manager).

## Status

| Area | Requirements | State |
|---|---|---|
| User service | FR1-FR3 (login, session, register) | done |
| Book service | FR4-FR5 (search), FR14 (add/update books) | done |
| Order service | FR6-FR9, FR12-FR13, extra credit | not started |
| JavaFX clients | customer app, manager app | not started |

## Project layout

```
docker-compose.yml        runs everything: databases + services
.env                      local dev credentials used by docker-compose
db/mysql/init/            MySQL schemas, service accounts, seed users (run on first start)
db/mongo/init/            MongoDB books collection, service account, seed catalog
user-service/             Java HttpServer (Maven): accounts and sessions
book-service/             Python Flask: book search and management
```

Each service is layered the same way: **routes/controller** (HTTP + JSON) -> **service** (business rules)
-> **repository** (database queries).

## Running

Requires Docker Desktop (running). Nothing else needs to be installed.

```
docker compose up -d --build --wait     # build and start everything; first run creates and seeds the databases
docker compose ps                       # check status
docker compose up -d --build <service>  # rebuild one service after changing its code
docker compose down                     # stop, keep data
docker compose down -v                  # stop and wipe data; next start re-seeds from scratch
```

| Container | Tech | Host port |
|---|---|---|
| user-service | Java 21 `HttpServer` | 8081 |
| book-service | Python 3.13 Flask (gunicorn) | 8082 |
| mysql | MySQL 8.4 (`bookstore_users`, `bookstore_orders`) | 3308 |
| mongo | MongoDB 7 (`bookstore_books`) | 27017 |

Each service has its own database account (`user_svc`, `order_svc`, `book_svc`) that can only access its own database.

## Seed accounts

| Username | Password | Role |
|---|---|---|
| manager | manager123 | MANAGER |
| alice | alice123 | CUSTOMER |

The book catalog is seeded with 27 books.

## API

All errors are returned as `{"error": "<message>"}`.
Protected endpoints need the header `Authorization: Bearer <token>`, where the token comes from login.

### User service (port 8081)

| Method | URL | Auth | Body | Success |
|---|---|---|---|---|
| POST | `/api/auth/register` | - | `{username, email, password}` | 201 `{id, username, email, role}` |
| POST | `/api/auth/login` | - | `{username, password}` | 200 `{token, user: {id, username, email, role}}` |
| POST | `/api/auth/logout` | token | - | 204 |
| GET | `/api/auth/me` | token | - | 200 `{id, username, email, role}` |

Registration always creates a CUSTOMER. Sessions last until logout.

### Book service (port 8082)

| Method | URL | Auth | Body | Success |
|---|---|---|---|---|
| GET | `/api/books?q=<keyword>` | any user | - | 200 `{count, books: [book]}` |
| POST | `/api/books` | MANAGER | `{title, author, price, stock, isbn?, genre?, year?}` | 201 book |
| PATCH | `/api/books/<id>` | MANAGER | any of the fields above | 200 book |

`book` = `{id, title, author, price, stock, isbn, genre, year}`.
Search matches the keyword against title or author, case-insensitive; an empty keyword returns the whole catalog.
The book service checks every token by calling the user service's `/api/auth/me`.
