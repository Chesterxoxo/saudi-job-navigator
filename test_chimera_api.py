import json
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

from chimera_api import MAX_REQUEST_BYTES, create_server


class ChimeraAPITests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.token = "test-token-" + "x" * 32
        self.server = create_server("127.0.0.1", 0, self.root, self.token)
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()
        self.base_url = f"http://127.0.0.1:{self.server.server_port}"

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=2)
        self.temp.cleanup()

    def request(self, path, *, body=None, headers=None):
        req = urllib.request.Request(self.base_url + path, data=body, headers=headers or {}, method="POST" if body is not None else "GET")
        try:
            with urllib.request.urlopen(req, timeout=3) as response:
                return response.status, json.loads(response.read())
        except urllib.error.HTTPError as error:
            return error.code, json.loads(error.read())

    def test_health_is_lightweight_and_authentication_is_required_for_evaluation(self):
        status, payload = self.request("/health")
        self.assertEqual(status, 200)
        self.assertEqual(payload, {"status": "ok"})
        self.assertFalse((self.root / "career_ops.db").exists())
        status, payload = self.request(
            "/career/evaluate",
            body=b"{}",
            headers={"Content-Type": "application/json"},
        )
        self.assertEqual(status, 401)
        self.assertEqual(payload["error"], "Unauthorized")
        self.assertFalse((self.root / "career_ops.db").exists())

    def test_authed_evaluation_validates_payload_and_does_not_authorize_submission(self):
        headers = {
            "Content-Type": "application/json",
            "Authorization": f"Bearer {self.token}",
        }
        status, payload = self.request(
            "/career/evaluate",
            body=json.dumps({
                "company_name": "Example Employer",
                "role_title": "Account Manager",
                "location": "Jeddah, Saudi Arabia",
                "job_url": "https://jobs.example.com/1",
            }).encode(),
            headers=headers,
        )
        self.assertEqual(status, 200)
        self.assertEqual(payload["decision"], "PATH_B_REVIEW")
        self.assertFalse(payload["submission_authorized"])
        self.assertIsNone(payload["current_salary_sar"])
        self.assertIn("request_id", payload)

        status, _ = self.request(
            "/career/evaluate",
            body=json.dumps({"company_name": "x", "role_title": "x", "location": "Riyadh", "unexpected": "value"}).encode(),
            headers=headers,
        )
        self.assertEqual(status, 400)

    def test_request_body_limit_is_enforced(self):
        status, payload = self.request(
            "/career/evaluate",
            body=b"x" * (MAX_REQUEST_BYTES + 1),
            headers={
                "Content-Type": "application/json",
                "Authorization": f"Bearer {self.token}",
            },
        )
        self.assertEqual(status, 413)
        self.assertEqual(payload["error"], "Request body too large")


if __name__ == "__main__":
    unittest.main()
