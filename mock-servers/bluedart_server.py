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

PORT = int(os.environ.get("BLUEDART_MOCK_PORT", "9090"))
PASSDISPATCH_BASE_URL = os.environ.get("PASSDISPATCH_BASE_URL", "http://localhost:8080").rstrip("/")
WEBHOOK_URL = f"{PASSDISPATCH_BASE_URL}/webhooks/bluedart"
WEBHOOK_SECRET = os.environ.get("BLUEDART_WEBHOOK_SECRET", "bluedart-mock-webhook-secret")
WEBHOOK_STEP_DELAY_SECONDS = float(os.environ.get("WEBHOOK_STEP_DELAY_SECONDS", "5"))
FAILURE_RATE = float(os.environ.get("BLUEDART_FAILURE_RATE", "0.20"))

DATA_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "bluedart_orders.json")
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


def build_bluedart_webhook_payload(order, state, remarks, scan_code, hub_name, delivered_to=None):
    now = datetime.now(timezone.utc)
    return {
        "webhook_type": "WAYBILL_STATUS_CHANGE",
        "transmission_id": f"BD-TX-{uuid.uuid4().hex[:12].upper()}",
        "generated_epoch": int(now.timestamp()),
        "waybill": {
            "awb_no": order["awbNumber"],
            "client_ref_no": order.get("referenceNo"),
            "product_code": order.get("serviceMode"),
            "current_state": state,
            "remarks": remarks,
            "delivered_to": delivered_to,
            "scans": [
                {
                    "scan_code": scan_code,
                    "scan_type": state,
                    "hub_name": hub_name,
                    "scan_time": now.isoformat(),
                }
            ],
        },
    }


def send_webhook_with_retry(payload):
    raw_body = json.dumps(payload, separators=(",", ":")).encode("utf-8")
    signature = hmac.new(WEBHOOK_SECRET.encode("utf-8"), raw_body, hashlib.sha256).hexdigest()
    transmission_id = payload["transmission_id"]
    epoch_str = str(payload["generated_epoch"])

    for attempt in range(1, 4):
        req = urllib.request.Request(
            WEBHOOK_URL,
            data=raw_body,
            method="POST",
            headers={
                "Content-Type": "application/json",
                "User-Agent": "BlueDart-Webhook-Agent/2.1",
                "X-Event-Id": transmission_id,
                "X-Webhook-Timestamp": epoch_str,
                "X-BlueDart-Signature": signature,
            },
        )
        try:
            with urllib.request.urlopen(req, timeout=5) as resp:
                print(
                    f"[BlueDart] Webhook delivered ({resp.status}) -> {WEBHOOK_URL} "
                    f"awb={payload['waybill']['awb_no']} "
                    f"state={payload['waybill']['current_state']}"
                )
                return
        except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError) as exc:
            print(
                f"[BlueDart] Webhook attempt {attempt}/3 failed for "
                f"{payload['waybill']['awb_no']}: {exc}"
            )
            if attempt < 3:
                time.sleep(2 ** (attempt - 1))


def schedule_status_webhooks(awb):
    transitions = [
        ("IN_TRANSIT", "Linehaul departed from Bengaluru Apex Hub", "LH_DEP", "BLR_APEX_HUB", None),
        ("DELIVERED", "Shipment delivered to consignee", "DLV_POD", "MUM_SOUTH_DC", "Recipient"),
    ]

    def _worker():
        for state, remarks, scan_code, hub_name, delivered_to in transitions:
            time.sleep(WEBHOOK_STEP_DELAY_SECONDS)
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(awb)
                if not order or order.get("shipmentState") == "CANCELLED":
                    return
                order["shipmentState"] = state
                order["updatedAt"] = datetime.now(timezone.utc).isoformat()
                save_orders(orders)
                payload = build_bluedart_webhook_payload(
                    order, state, remarks, scan_code, hub_name, delivered_to
                )
            send_webhook_with_retry(payload)

    threading.Thread(target=_worker, daemon=True).start()


class BlueDartHandler(BaseHTTPRequestHandler):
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

        if path == "/api/v1/waybills":
            data = self._read_json()
            if random.random() < FAILURE_RATE:
                print(f"[BlueDart] Simulated transient failure for ref={data.get('referenceNo')}")
                self._send_json(503, {"error": "BlueDart temporary service unavailable"})
                return

            awb = "BD-" + uuid.uuid4().hex[:8].upper()
            now_iso = datetime.now(timezone.utc).isoformat()
            order_record = {
                "awbNumber": awb,
                "referenceNo": data.get("referenceNo"),
                "serviceMode": data.get("serviceMode"),
                "consignee": data.get("consignee"),
                "parcelType": data.get("parcelType"),
                "shipmentState": "BOOKED",
                "createdAt": now_iso,
                "updatedAt": now_iso,
            }
            with FILE_LOCK:
                orders = load_orders()
                orders[awb] = order_record
                save_orders(orders)

            print(f"[BlueDart] Created waybill {awb} for ref={data.get('referenceNo')}")
            self._send_json(201, {
                "awbNumber": awb,
                "shipmentState": "BOOKED",
                "remarks": "Waybill booked at BlueDart Express",
            })
            schedule_status_webhooks(awb)
            return

        if path.startswith("/api/v1/waybills/") and path.endswith("/cancel"):
            awb = path.split("/")[4]
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(awb)
                if not order:
                    self._send_json(404, {"error": f"Waybill {awb} not found"})
                    return
                order["shipmentState"] = "CANCELLED"
                order["updatedAt"] = datetime.now(timezone.utc).isoformat()
                save_orders(orders)
                payload = build_bluedart_webhook_payload(
                    order, "CANCELLED", "Waybill cancelled at BlueDart Express", "CNCL", "ORIGIN_HUB"
                )

            print(f"[BlueDart] Cancelled waybill {awb}")
            threading.Thread(target=send_webhook_with_retry, args=(payload,), daemon=True).start()
            self._send_json(200, {
                "awbNumber": awb,
                "cancelled": True,
                "remarks": "Waybill cancelled at BlueDart Express",
            })
            return

        self._send_json(404, {"error": "Endpoint not found"})

    def do_GET(self):
        path = urlparse(self.path).path
        if path.startswith("/api/v1/waybills/"):
            awb = path.split("/")[4]
            with FILE_LOCK:
                orders = load_orders()
                order = orders.get(awb)
            if not order:
                self._send_json(404, {"error": f"Waybill {awb} not found"})
                return

            state = order["shipmentState"]
            print(f"[BlueDart] Tracked {awb} -> {state}")
            self._send_json(200, {
                "awbNumber": awb,
                "shipmentState": state,
                "remarks": f"BlueDart status: {state}",
            })
            return

        self._send_json(404, {"error": "Endpoint not found"})


if __name__ == "__main__":
    server = ThreadingHTTPServer(("0.0.0.0", PORT), BlueDartHandler)
    print(f"BlueDart Mock Server running on http://localhost:{PORT} -> webhooks to {WEBHOOK_URL}")
    server.serve_forever()
