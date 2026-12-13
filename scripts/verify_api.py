#!/usr/bin/env python3
"""Check the packaged API against a lab database, including a real process restart.

Requires Java, Python 3.10+, a built application jar, and two existing skill IDs.
The script uses DB_* / SPRING_DATASOURCE_* from the environment. It creates sample
profiles and projects in that database; use a local lab database.
"""

import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid


class ApiCheck:
    def __init__(self, args):
        self.args = args
        self.base = f"http://127.0.0.1:{args.port}"
        self.opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        self.process = None
        self.log = None
        self.requests = []
        self.assertions = 0

    def require(self, condition, description):
        self.assertions += 1
        if not condition:
            raise AssertionError(description)

    def request(self, method, path, body=None, expected=200):
        payload = json.dumps(body).encode() if body is not None else None
        request = urllib.request.Request(self.base + path, data=payload, method=method)
        if payload is not None:
            request.add_header("Content-Type", "application/json")
        try:
            response = self.opener.open(request, timeout=10)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            status = response.status
            text = response.read().decode()
            headers = response.headers
        try:
            result = json.loads(text)
        except json.JSONDecodeError:
            result = text
        self.requests.append({"method": method, "path": path, "status": status,
                              "expected": expected, "passed": status == expected})
        self.require(status == expected, f"{method} {path}: expected {expected}, got {status}: {result}")
        if expected == 201:
            id_field = "developerId" if path.endswith("developers") else "projectId"
            self.require(headers.get("Location") == f"{path}/{result[id_field]}", "Creation Location header")
        return result

    def start(self):
        self.log = tempfile.NamedTemporaryFile(prefix="devconnect-api-", suffix=".log", delete=False)
        self.process = subprocess.Popen([
            "java", "-jar", str(self.args.jar.resolve()),
            "--server.address=127.0.0.1", f"--server.port={self.args.port}"
        ], stdout=self.log, stderr=subprocess.STDOUT)
        deadline = time.monotonic() + 60
        while time.monotonic() < deadline:
            if self.process.poll() is not None:
                raise RuntimeError(f"Application exited; inspect {self.log.name}")
            try:
                with self.opener.open(self.base + "/health", timeout=1) as response:
                    if response.status == 200:
                        return
            except (urllib.error.URLError, TimeoutError):
                time.sleep(0.25)
        raise TimeoutError(f"Application did not become healthy; inspect {self.log.name}")

    def stop(self):
        if self.process is not None:
            self.process.terminate()
            try:
                self.process.wait(timeout=15)
            except subprocess.TimeoutExpired:
                self.process.kill()
                self.process.wait(timeout=5)
            self.process = None
        if self.log is not None:
            self.log.close()
            self.log = None

    def run(self):
        self.start()
        suffix = uuid.uuid4().hex[:10]
        ids = self.args.skill_id

        def developer(label, skill_ids):
            return {"name": f"Lab {label} {suffix}", "email": f"{label}-{suffix}@example.com",
                    "phoneNumber": f"{label}-{suffix}", "bio": "DevConnect lab API check",
                    "city": "Delhi", "yearsOfExperience": 1.5, "skillIds": skill_ids}

        self.request("GET", "/health")
        self.require(self.request("GET", "/api/v1/status")["Status"] == "Running", "Service status")
        owner_body = developer("owner", ids)
        owner = self.request("POST", "/api/v1/developers", owner_body, 201)
        member = self.request("POST", "/api/v1/developers", developer("member", [ids[0]]), 201)
        outsider = self.request("POST", "/api/v1/developers", developer("outsider", []), 201)
        did, mid, oid = owner["developerId"], member["developerId"], outsider["developerId"]
        dp = f"/api/v1/developers/{did}"
        self.require(self.request("GET", dp) == owner, "Developer create/read round trip")
        listed = self.request("GET", "/api/v1/developers")
        self.require(any(item["developerId"] == did for item in listed), "Developer appears in list")
        self.require("ownedProjects" not in owner and "enrolledProjects" not in owner, "Developer DTO excludes entity graphs")
        self.require(all(set(skill) == {"skillId", "name", "category"} for skill in owner["skills"]), "Bounded skill summaries")
        skill_names = {skill["skillId"]: skill["name"] for skill in owner["skills"]}
        skill_name = urllib.parse.quote(skill_names[ids[0]].swapcase())
        results = self.request("GET", f"/api/v1/developers/search?skill={skill_name}")
        self.require(sum(item["developerId"] == did for item in results) == 1, "Case-insensitive developer skill search")
        self.require(self.request("GET", f"/api/v1/developers/search?skill=missing-{suffix}") == [], "Unmatched skill gives []")
        self.request("POST", "/api/v1/developers", owner_body, 409)
        duplicate_phone = developer("duplicate", [])
        duplicate_phone["phoneNumber"] = owner_body["phoneNumber"]
        self.request("POST", "/api/v1/developers", duplicate_phone, 409)
        self.request("GET", "/api/v1/developers/9223372036854775807", expected=404)
        self.request("PATCH", dp, {"skillIds": [9223372036854775807]}, 404)
        self.request("PATCH", dp, {"name": None}, 400)
        self.request("PATCH", dp, {"skillIds": None}, 400)
        self.request("PATCH", dp, {"skillIds": [ids[0], ids[0]]}, 400)
        self.request("PATCH", dp, {"developerId": 123}, 400)
        self.request("PATCH", dp, {"createdAt": "2000-01-01T00:00:00"}, 400)
        self.request("PUT", dp, {"name": "Incomplete"}, 400)
        self.require(self.request("GET", dp) == owner, "Failed updates leave developer unchanged")

        replacement = developer("owner", [ids[1]])
        replacement["name"] = f"Updated owner {suffix}"
        replacement.pop("city")
        replacement.pop("yearsOfExperience")
        updated = self.request("PUT", dp, replacement)
        self.require(updated["developerId"] == did and updated["createdAt"] == owner["createdAt"], "PUT preserves generated fields")
        self.require(updated["city"] is None and updated["yearsOfExperience"] is None, "PUT clears omitted optional fields")
        self.require([skill["skillId"] for skill in updated["skills"]] == [ids[1]], "PUT replaces skills")
        updated = self.request("PATCH", dp, {"city": "Pune", "skillIds": [ids[0]]})
        patched = self.request("PATCH", dp, {"city": None})
        self.require(patched["city"] is None, "PATCH explicit optional null clears the field")
        self.require(all(patched[field] == updated[field] for field in ["name", "email", "phoneNumber", "skills", "createdAt"]),
                     "PATCH preserves omitted developer fields")
        owner = self.request("GET", dp)

        project_body = {"title": f"DevConnect lab {suffix}", "description": "An end-to-end class project",
                        "status": "OPEN", "ownerId": did,
                        "members": [{"developerId": did, "memberRole": "OWNER"}, {"developerId": mid}]}
        project = self.request("POST", "/api/v1/projects", project_body, 201)
        pid = project["projectId"]
        pp = f"/api/v1/projects/{pid}"
        self.require(self.request("GET", pp) == project, "Project create/read round trip")
        self.require(set(project["owner"]) == {"developerId", "name"}, "Bounded owner summary")
        self.require(all(set(entry) == {"developerId", "name", "memberRole", "joinedAt"} for entry in project["members"]),
                     "Bounded member summaries")
        listed = self.request("GET", "/api/v1/projects")
        self.require(any(item["projectId"] == pid for item in listed), "Project appears in list")
        for developer_id in [did, mid]:
            matches = self.request("GET", f"/api/v1/projects/developer/{developer_id}")
            self.require(sum(item["projectId"] == pid for item in matches) == 1, "Owned/enrolled project lookup has no duplicates")
        self.require(self.request("GET", f"/api/v1/projects/developer/{oid}") == [], "Known developer with no projects gives []")
        matches = self.request("GET", f"/api/v1/projects/search?skill={skill_name}")
        self.require(sum(item["projectId"] == pid for item in matches) == 1, "Owner/member skill join has no duplicates")
        self.require(self.request("GET", f"/api/v1/projects/search?skill=missing-{suffix}") == [], "Unmatched project skill gives []")
        self.request("GET", "/api/v1/projects/9223372036854775807", expected=404)
        self.request("GET", "/api/v1/projects/developer/9223372036854775807", expected=404)
        self.request("POST", "/api/v1/projects", project_body, 409)
        self.request("PATCH", pp, {"members": [{"developerId": mid}, {"developerId": mid}]}, 409)
        self.request("PATCH", pp, {"ownerId": 9223372036854775807}, 404)
        self.request("PATCH", pp, {"members": [{"developerId": 9223372036854775807}]}, 404)
        for field in ["title", "description", "status", "ownerId", "members"]:
            self.request("PATCH", pp, {field: None}, 400)
        self.request("PATCH", pp, {"projectId": 123}, 400)
        self.request("PATCH", pp, {"status": "INVALID"}, 400)
        self.request("PUT", pp, {"title": "Incomplete"}, 400)
        self.require(self.request("GET", pp) == project, "Failed updates leave project unchanged")

        replacement = dict(project_body, title=f"Updated project {suffix}", status="IN_PROGRESS",
                           members=[{"developerId": mid, "memberRole": "CONTRIBUTOR"}])
        updated = self.request("PUT", pp, replacement)
        self.require(updated["projectId"] == pid and updated["createdAt"] == project["createdAt"], "Project PUT preserves generated fields")
        self.require(len(updated["members"]) == 1, "PUT replaces membership list")
        patched = self.request("PATCH", pp, {"status": "COMPLETED"})
        self.require(all(patched[field] == updated[field] for field in ["title", "description", "owner", "members", "createdAt"]),
                     "PATCH preserves omitted project fields")
        changed_role = self.request("PATCH", pp, {"members": [{"developerId": mid, "memberRole": "MENTOR"}]})
        self.require(changed_role["members"][0]["joinedAt"] == patched["members"][0]["joinedAt"], "Role update preserves original join time")
        self.require(changed_role["members"][0]["memberRole"] == "MENTOR", "Member role is updated")
        cleared = self.request("PATCH", pp, {"members": []})
        self.require(cleared["members"] == [], "PATCH [] removes memberships")
        self.require(not any(item["projectId"] == pid for item in self.request("GET", f"/api/v1/projects/developer/{mid}")),
                     "Removed member no longer has the project")
        project = self.request("PATCH", pp, {"members": [{"developerId": mid, "memberRole": "CONTRIBUTOR"}]})

        print("HTTP CRUD, DTO, search, relationship and failure checks passed. Restarting the application...")
        self.stop()
        self.start()
        self.require(self.request("GET", dp) == owner, "Developer survives full application restart")
        self.require(self.request("GET", f"/api/v1/developers/{mid}") == member, "Member profile survives restart")
        self.require(self.request("GET", pp) == project, "Project and membership changes survive restart")
        matches = self.request("GET", f"/api/v1/projects/search?skill={skill_name}")
        self.require(sum(item["projectId"] == pid for item in matches) == 1, "Relationship search still works after restart")
        return {"developerId": did, "projectId": pid, "restartVerified": True}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, default=Path("target/DevConnect-0.0.1-SNAPSHOT.jar"))
    parser.add_argument("--port", type=int, default=18081)
    parser.add_argument("--skill-id", type=int, action="append", required=True)
    parser.add_argument("--output", type=Path, default=Path(tempfile.gettempdir()) / "devconnect-api-report.json")
    args = parser.parse_args()
    if not args.jar.is_file() or not 1024 <= args.port <= 65535:
        parser.error("Build the jar first and use an unprivileged port between 1024 and 65535")
    if (len(set(args.skill_id)) < 2 or len(set(args.skill_id)) != len(args.skill_id)
            or any(value <= 0 for value in args.skill_id)):
        parser.error("Provide at least two different existing positive --skill-id values")
    with socket.socket() as probe:
        try:
            probe.bind(("127.0.0.1", args.port))
        except OSError:
            parser.error("The requested port is already in use")
    check = ApiCheck(args)
    report = {"checkedAt": datetime.now(timezone.utc).isoformat(), "passed": False}
    try:
        report.update(check.run())
        report["passed"] = True
    except Exception as error:
        report["error"] = str(error)
        raise
    finally:
        check.stop()
        report.update(httpRequests=len(check.requests), assertions=check.assertions, requests=check.requests)
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(report, indent=2) + "\n")
        print(f"Report: {args.output}")
    print(f"PASS: {len(check.requests)} HTTP requests, {check.assertions} assertions, application restart verified.")


if __name__ == "__main__":
    main()
