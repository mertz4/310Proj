FROM python:3.13-slim
WORKDIR /service

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app
EXPOSE 8083
CMD ["gunicorn", "--bind", "0.0.0.0:8083", "--threads", "4", "app:create_app()"]
