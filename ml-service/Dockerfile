# ml-service: FastAPI + scikit-learn (RF02). A mesma imagem roda o worker do RF05.
FROM python:3.11-slim
WORKDIR /srv
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 MODEL_PATH=/models/competencia.joblib
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app ./app
EXPOSE 8000
CMD ["uvicorn", "app.api:criar_app", "--factory", "--host", "0.0.0.0", "--port", "8000"]
