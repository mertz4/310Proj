FROM python:3.13-slim
WORKDIR /service

# Install dependencies first, in their own layer, so code-only changes rebuild fast.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app
EXPOSE 8082
# gunicorn: a production server (Flask's built-in one is for development only). 4 worker threads.
CMD ["gunicorn", "--bind", "0.0.0.0:8082", "--threads", "4", "app:create_app()"]
