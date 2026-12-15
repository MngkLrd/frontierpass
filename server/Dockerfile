FROM python:3.12-slim
WORKDIR /app
COPY gateway.py /app/gateway.py
ENV HOST=0.0.0.0 PORT=8080 CATALOG_PATH=/config/catalog.json
USER 65534:65534
EXPOSE 8080
CMD ["python", "/app/gateway.py"]
