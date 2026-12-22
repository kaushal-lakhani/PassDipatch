import hashlib
import hmac
import json
import os
import random
import threading
import time
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

PORT = int(os.environ.get("DHL_MOCK_PORT", "9091"))
PASSDISPATCH_BASE_URL = os.environ.get("PASSDISPATCH_BASE_URL", "http://localhost:8080").rstrip("/")
WEBHOOK_URL = f"{PASSDISPATCH_BASE_URL}/webhooks/dhl"
WEBHOOK_SECRET = os.environ.get("DHL_WEBHOOK_SECRET", "dhl-mock-webhook-secret")
WEBHOOK_STEP_DELAY_SECONDS = float(os.environ.get("WEBHOOK_STEP_DELAY_SECONDS", "5"))
FAILURE_RATE = float(os.environ.get("DHL_FAILURE_RATE", "0.20"))

DATA_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "dhl_orders.json")
FILE_LOCK = threading.Lock()


def load_orders():
    if not os.path.exists(DATA_FILE):
        return {}
    with open(DATA_FILE, "r", encoding="utf-8") as f:
        try:
            return json.load(f)
        except json.JSONDecodeError:
            return {}


def save_orders(orders):
    with open(DATA_FILE, "w", encoding="utf-8") as f:
        json.dump(orders, f, indent=2)


def build_dhl_webhook_payload(order, status_code, description, facility_code, city):
    now_iso = datetime.now(timezone.utc).isoformat()
    return {
        "eventId": f"evt_{uuid.uuid4().hex}",
        "eventType": "shipment.tracking.updated",
        "apiVersion": "2026-01",
        "occurredAt": now_iso,
        "shipment": {
            "shipmentTrackingId": order["shipmentTrackingId"],
            "orderReference": order.get("orderId"),
            "serviceCode": order.get("productCode"),
            "status": {
                "statusCode": status_code,
                "description": description,
                "timestamp": now_iso,
                "location": {
                    "facilityCode": facility_code,
                    "city": city,
                    "countryCode": "IN",
                },
            },
        },
    }


def send_webhook_with_retry(payload):
    raw_body = json.dumps(payload, separators=(",", ":")).encode("utf-8")
    signature = hmac.new(WEBHOOK_SECRET.encode("utf-8"), raw_body, hashlib.sha256).hexdigest()
    event_id = payload["eventId"]
    timestamp = payload["occurredAt"]

    for attempt in range(1, 4):
        req = urllib.request.Request(
            WEBHOOK_URL,
            data=raw_body,
            method="POST",
            headers={
                "Content-Type": "application/json",
                "User-Agent": "DHL-Webhook-Dispatcher/1.0",
                "X-Webhook-Id": event_id,
                "X-Webhook-Timestamp": timestamp,
                "X-DHL-Signature": f"sha256={signature}",
            },
        )
        try:
            with urllib.request.urlopen(req, timeout=5) as resp:
                print(
                    f"[DHL] Webhook delivered ({resp.status}) -> {WEBHOOK_URL} "
                    f"trackingId={payload['shipment']['shipmentTrackingId']} "
                    f"statusCode={payload['shipment']['status']['statusCode']}"
                )
                return
        except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError) as exc:
            print(
                f"[DHL] Webhook attempt {attempt}/3 failed for "
                f"{payload['shipment']['shipmentTrackingId']}: {exc}"
            )
            if attempt < 3:
                time.sleep(2 ** (attempt - 1))


def schedule_status_webhooks(tracking_id):
    transitions = [
        ("TRANSIT", "Processed at DHL Hub Mumbai", "BOM-HUB-01", "Mumbai"),
        ("DELIVERED", "Delivered and signed by recipient", "DEL-HUB-04", "New Delhi"),
    ]

    def _worker():
        for status_code, description, facility_code, city in transitions:
            time.sleep(WEBHOOK_STEP_DELAY_SECONDS)
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(tracking_id)
                if not order or order.get("statusCode") == "CANCELLED":
                    return
                order["statusCode"] = status_code
                order["updatedAt"] = datetime.now(timezone.utc).isoformat()
                save_orders(orders)
                payload = build_dhl_webhook_payload(order, status_code, description, facility_code, city)
            send_webhook_with_retry(payload)

    threading.Thread(target=_worker, daemon=True).start()


class DhlHandler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def _send_json(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Connection", "close")
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        length = int(self.headers.get("Content-Length", 0))
        if length == 0:
            return {}
        return json.loads(self.rfile.read(length).decode("utf-8"))

    def do_POST(self):
        path = urlparse(self.path).path
        if path == "/shipments":
            data = self._read_json()
            if random.random() < FAILURE_RATE:
                print(f"[DHL] Simulated transient failure for orderId={data.get('orderId')}")
                self._send_json(503, {"error": "DHL temporary service unavailable"})
                return

            tracking_id = "DHL-" + uuid.uuid4().hex[:8].upper()
            now_iso = datetime.now(timezone.utc).isoformat()
            order_record = {
                "shipmentTrackingId": tracking_id,
                "orderId": data.get("orderId"),
                "productCode": data.get("productCode"),
                "receiverName": data.get("receiverName"),
                "receiverPhone": data.get("receiverPhone"),
                "destination": data.get("destination"),
                "contents": data.get("contents"),
                "statusCode": "MANIFESTED",
                "createdAt": now_iso,
                "updatedAt": now_iso,
            }
            with FILE_LOCK:
                orders = load_orders()
                orders[tracking_id] = order_record
                save_orders(orders)

            print(f"[DHL] Created shipment {tracking_id} for orderId={data.get('orderId')}")
            self._send_json(201, {
                "shipmentTrackingId": tracking_id,
                "statusCode": "MANIFESTED",
                "detail": "Shipment manifested at DHL",
            })
            schedule_status_webhooks(tracking_id)
            return

        self._send_json(404, {"error": "Endpoint not found"})

    def do_GET(self):
        path = urlparse(self.path).path
        if path.startswith("/shipments/") and path.endswith("/tracking"):
            tracking_id = path.split("/")[2]
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(tracking_id)
            if not order:
                self._send_json(404, {"error": f"Shipment {tracking_id} not found"})
                return

            status_code = order["statusCode"]
            print(f"[DHL] Tracked {tracking_id} -> {status_code}")
            self._send_json(200, {
                "shipmentTrackingId": tracking_id,
                "statusCode": status_code,
                "detail": f"DHL status: {status_code}",
            })
            return

        self._send_json(404, {"error": "Endpoint not found"})

    def do_DELETE(self):
        path = urlparse(self.path).path
        if path.startswith("/shipments/"):
            tracking_id = path.split("/")[2]
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(tracking_id)
                if not order:
                    self._send_json(404, {"error": f"Shipment {tracking_id} not found"})
                    return
                order["statusCode"] = "CANCELLED"
                order["updatedAt"] = datetime.now(timezone.utc).isoformat()
                save_orders(orders)
                payload = build_dhl_webhook_payload(
                    order, "CANCELLED", "Shipment voided at DHL", "SYS-VOID", "Origin"
                )

            print(f"[DHL] Voided shipment {tracking_id}")
            threading.Thread(target=send_webhook_with_retry, args=(payload,), daemon=True).start()
            self._send_json(200, {
                "shipmentTrackingId": tracking_id,
                "status": "CANCELLED",
                "detail": "Shipment voided at DHL",
            })
            return

        self._send_json(404, {"error": "Endpoint not found"})


if __name__ == "__main__":
    server = ThreadingHTTPServer(("0.0.0.0", PORT), DhlHandler)
    print(f"DHL Mock Server running on http://localhost:{PORT} -> webhooks to {WEBHOOK_URL}")
    server.serve_forever()
