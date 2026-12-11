#!/usr/bin/env bash
set -euo pipefail

python3 - <<'PY'
import json
import os
import urllib.error
import urllib.request
from pathlib import Path

base = os.environ.get("BASE_URL", "http://localhost:8080").rstrip("/")
env = {}
for line in Path(".env").read_text().splitlines():
    if "=" in line and not line.strip().startswith("#"):
        key, value = line.split("=", 1)
        env[key.strip()] = value.strip()

email = env.get("ADMIN_EMAIL", "").strip()
password = env.get("ADMIN_PASSWORD", "").strip()
if not email or not password:
    raise SystemExit("Faltan ADMIN_EMAIL / ADMIN_PASSWORD en .env")


def request(path, method="GET", token=None, body=None):
    data = None if body is None else json.dumps(body).encode()
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(f"{base}{path}", data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=10) as response:
        raw = response.read()
        return response.status, json.loads(raw) if raw else None


status, login = request("/api/auth/login", "POST", body={"email": email, "password": password})
assert status == 200 and login and login.get("token"), "No se pudo loguear el admin"
token = login["token"]

status, matches = request("/api/catalog/matches")
assert status == 200 and isinstance(matches, list) and len(matches) == 104, (
    f"Se esperaban 104 partidos y llegaron {len(matches) if isinstance(matches, list) else '?'}"
)

status, report = request("/api/sales/admin/reports/summary", token=token)
assert status == 200 and "completedOrders" in report, "Reporte admin inválido"

for port in (8080, 8081, 8082, 8083, 8085):
    with urllib.request.urlopen(f"http://localhost:{port}/actuator/prometheus", timeout=10) as response:
        assert response.status == 200, f"Prometheus no responde en {port}"

print(f"Smoke OK: {len(matches)} partidos, reporte admin y métricas de los 5 servicios.")
PY
