FROM python:3.11-slim

WORKDIR /app
COPY requirements.txt .
# Installs only the lightweight deps by default (fastapi/uvicorn/requests/etc).
# Uncomment the heavy ML deps in requirements.txt to enable the real offline pipeline.
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

EXPOSE 8000
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
