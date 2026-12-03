FROM python:3.13-slim
WORKDIR /service

#install dependencies first in their own layer so code-only changes rebuild fast
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app
EXPOSE 8082
#flask's own server is only for development
CMD ["gunicorn", "--bind", "0.0.0.0:8082", "--threads", "4", "app:create_app()"]
