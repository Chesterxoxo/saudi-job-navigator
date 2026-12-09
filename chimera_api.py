#!/usr/bin/env python3
"""Minimal, fail-closed HTTP API for local Career Operations evaluation.

The API intentionally exposes no candidate/application listing endpoints. Run behind
an HTTPS-terminating reverse proxy before any remote use; this server itself is HTTP.
"""
from __future__ import annotations

import hmac
import json
import os
import sqlite3
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any, Optional
from urllib.parse import urlsplit

import career_ops_engine as career

MAX_REQUEST_BYTES = 64 * 1024
_ALLOWED_FIELDS = {
    "company_name", "role_title", "location", "job_description", "external_job_id",
    "ats_platform", "expected_salary", "published_salary_min", "published_salary_max",
    "required_years_exp", "job_url",
}
_REQUIRED_STRINGS = ("company_name", "role_title", "location")


class ChimeraAPIContext:
    def __init__(self, career_db_path: Path, api_token: Optional[str] = None):
        self.career_db_path = Path(career_db_path)
        self.api_token = api_token


def _valid_payload(payload: Any) -> tuple[bool, str]:
    if not isinstance(payload, dict):
        return False, "Request body must be a JSON object"
    if set(payload) - _ALLOWED_FIELDS:
        return False, "Request contains unsupported fields"
    for field in _REQUIRED_STRINGS:
        value = payload.get(field)
        if not isinstance(value, str) or not value.strip():
            return False, f"{field} must be a non-empty string"
    max_lengths = {
        "company_name": 160, "role_title": 160, "location": 200,
        "job_description": career.MAX_TEXT_LENGTH, "external_job_id": 256,
        "ats_platform": 120, "job_url": career.MAX_JOB_URL_LENGTH,
    }
    for field, max_length in max_lengths.items():
        if field in payload and payload[field] is not None:
            if not isinstance(payload[field], str) or len(payload[field]) > max_length:
                return False, f"{field} has an invalid type or length"
    for field in ("expected_salary", "published_salary_min", "published_salary_max"):
        value = payload.get(field)
        if value is not None and (isinstance(value, bool) or not isinstance(value, int)):
            return False, f"{field} must be an integer or null"
    years = payload.get("required_years_exp")
    if years is not None and (isinstance(years, bool) or not isinstance(years, (int, float))):
        return False, "required_years_exp must be numeric or null"
    return True, ""


def make_handler(ctx: ChimeraAPIContext):
    class ChimeraHandler(BaseHTTPRequestHandler):
        server_version = "CareerEvaluationAPI"
        sys_version = ""

        def _send_json(self, code: int, payload: dict[str, Any], request_id: str) -> None:
            body = json.dumps(payload, ensure_ascii=False, allow_nan=False).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.send_header("X-Content-Type-Options", "nosniff")
            self.send_header("X-Request-ID", request_id)
            self.end_headers()
            self.wfile.write(body)

        def log_message(self, format: str, *args: Any) -> None:
            # Avoid emitting request bodies, headers, or candidate/job details.
            return

        def do_GET(self) -> None:
            request_id = str(uuid.uuid4())
            path = urlsplit(self.path).path
            if path == "/health":
                self._send_json(200, {"status": "ok"}, request_id)
            else:
                self._send_json(404, {"error": "Endpoint not found", "request_id": request_id}, request_id)

        def do_POST(self) -> None:
            request_id = str(uuid.uuid4())
            path = urlsplit(self.path).path
            if path != "/career/evaluate":
                self._send_json(404, {"error": "Endpoint not found", "request_id": request_id}, request_id)
                return
            if not ctx.api_token:
                self._send_json(503, {"error": "Evaluation API is not configured", "request_id": request_id}, request_id)
                return
            supplied = self.headers.get("Authorization", "")
            expected = f"Bearer {ctx.api_token}"
            if not hmac.compare_digest(supplied.encode("utf-8"), expected.encode("utf-8")):
                self._send_json(401, {"error": "Unauthorized", "request_id": request_id}, request_id)
                return
            if self.headers.get_content_type() != "application/json":
                self._send_json(415, {"error": "Content-Type must be application/json", "request_id": request_id}, request_id)
                return
            try:
                content_length = int(self.headers.get("Content-Length", "-1"))
            except (TypeError, ValueError):
                content_length = -1
            if content_length < 0:
                self._send_json(411, {"error": "Content-Length is required", "request_id": request_id}, request_id)
                return
            if content_length > MAX_REQUEST_BYTES:
                self._send_json(413, {"error": "Request body too large", "request_id": request_id}, request_id)
                return
            try:
                raw = self.rfile.read(content_length)
                payload = json.loads(raw.decode("utf-8", errors="strict"))
            except (UnicodeDecodeError, json.JSONDecodeError):
                self._send_json(400, {"error": "Malformed JSON request", "request_id": request_id}, request_id)
                return
            valid, reason = _valid_payload(payload)
            if not valid:
                self._send_json(400, {"error": reason, "request_id": request_id}, request_id)
                return
            try:
                conn = career.init_db(ctx.career_db_path)
                try:
                    result = career.evaluate_job_and_application(
                        conn,
                        company_name=payload["company_name"],
                        role_title=payload["role_title"],
                        location=payload["location"],
                        job_description=payload.get("job_description", ""),
                        external_job_id=payload.get("external_job_id", ""),
                        ats_platform=payload.get("ats_platform", ""),
                        expected_salary=payload.get("expected_salary"),
                        published_salary_min=payload.get("published_salary_min"),
                        published_salary_max=payload.get("published_salary_max"),
                        required_years_exp=payload.get("required_years_exp"),
                        job_url=payload.get("job_url"),
                    )
                finally:
                    conn.close()
                self._send_json(200, {
                    "decision": result.decision,
                    "reasons": result.reasons,
                    "expected_salary_sar": result.expected_salary_sar,
                    "current_salary_sar": None,
                    "submission_authorized": False,
                    "request_id": request_id,
                }, request_id)
            except Exception:
                # Keep internal details and data out of the response.
                self._send_json(500, {"error": "Evaluation could not be completed", "request_id": request_id}, request_id)

    return ChimeraHandler


def create_server(
    host: str = "127.0.0.1",
    port: int = 0,
    base_dir: Optional[Path] = None,
    api_token: Optional[str] = None,
) -> ThreadingHTTPServer:
    root = base_dir or Path(__file__).resolve().parent
    token = api_token if api_token is not None else os.environ.get("CHIMERA_API_TOKEN")
    if token and len(token) < 32:
        raise ValueError("CHIMERA_API_TOKEN must contain at least 32 characters")
    context = ChimeraAPIContext(root / "career_ops.db", token)
    server = ThreadingHTTPServer((host, port), make_handler(context))
    server.daemon_threads = True
    return server


if __name__ == "__main__":
    server = create_server(host=os.environ.get("CHIMERA_API_HOST", "127.0.0.1"), port=8765)
    print("Career Evaluation API listening; remote deployment requires HTTPS termination")
    server.serve_forever()
