FROM python:3.12-alpine
WORKDIR /app

COPY dhl_server.py bluedart_server.py ./

EXPOSE 9090 9091
CMD ["sh", "-c", "python3 bluedart_server.py & python3 dhl_server.py & wait"]
