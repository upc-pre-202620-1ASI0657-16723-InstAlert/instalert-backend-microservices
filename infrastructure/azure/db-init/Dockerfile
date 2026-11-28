FROM python:3.12-slim-bookworm
WORKDIR /app
COPY infrastructure/azure/db-init/requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt
COPY infrastructure/azure/db-init/initialize.py ./
USER 10001:10001
ENTRYPOINT ["python", "initialize.py"]
