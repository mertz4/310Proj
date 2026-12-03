# Online Bookstore

Bookstore with three REST services and two desktop apps.

- user-service: Java HttpServer + MySQL (login, sessions, accounts)
- book-service: Python Flask + MongoDB (catalog, search, stock)
- order-service: Python Flask + MySQL (orders, rentals, bills, sales report)
- customer-app and manager-app: JavaFX

The services and databases run in Docker. The two apps run on your machine.

## Requirements

- Docker Desktop
- JDK 21 or newer, for the desktop apps (Maven comes with the wrapper, nothing else to install)

## Setup

Copy the example env file once:

```
cp .env.example .env
```

On PowerShell it's `Copy-Item .env.example .env`. Change `TZ` to your time zone and set `SERVICE_KEY` to any long random string.

## Running

Start the backend (the first run builds the images and seeds the databases):

```
docker compose up -d --build --wait
```

Then start either app from its folder:

```
cd customer-app
./mvnw javafx:run
```

Use `.\mvnw javafx:run` on Windows. The manager app is the same from `manager-app`.

Log in with `alice` / `alice123` (customer) or `manager` / `manager123`. Customers can also register in the app.

Bills are saved to `bills/` as `order-<id>.html`.

To stop: `docker compose down`. Adding `-v` also wipes the data, and the next start seeds it again.

## Ports

| Service | Port |
|---|---|
| user-service | 8081 |
| book-service | 8082 |
| order-service | 8083 |
| MySQL | 3308 |
| MongoDB | 27017 |
