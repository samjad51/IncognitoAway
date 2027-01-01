---
name: sync-bruno-with-api
description: Sync the Bruno API collection (tests/api-collections/Api.KeepItBlocked) with the .NET API's controllers and DTOs. Use when endpoints are added, removed or changed, or when asked to update/sync the Bruno collections.
---

# Sync Bruno Collection with the API

The collection lives in `tests/api-collections/Api.KeepItBlocked`. The source of truth is
`src/Api/Controllers/*.cs` (routes, auth policies), `src/Dtos/**` (request bodies) and
`src/Api/Configuration/HostingExtensions.cs` (health checks).

## Workflow

1. **Audit route coverage.** Save the audit script below to the scratchpad and run it with the repo
   root as its argument. It lists API routes with no Bruno request and Bruno `{{host}}` requests
   that match no API route.
2. **Check bodies, not just routes.** For every request touched by the change, and any listed by the
   audit, read the controller action and its request DTO, and compare them against the `.bru` body.
   Common drift: renamed fields, removed fields, enum values, GET requests carrying leftover JSON
   bodies, and tests asserting the wrong status code or response field.
3. **Generate the files.** Save the generator below to the scratchpad. Keep the helpers and replace
   the definitions section with only the requests you are adding or rewriting. The script overwrites
   each file it defines, so leave out requests that need no change: they may hold hand edits.
   The definitions shown are the collection as last synced. Use them as a reference for conventions.
   Run it with the collection directory as its argument.
4. **Delete stale requests** with `git rm` (after checking that nothing else references them).
5. **Update environments.** Any `{{var}}` a request uses or a test sets must be declared in
   `environments/Local.bru`. Secrets go in `vars:secret [ ... ]`, comma-separated, in all three
   environments (`Local`, `AWS Dev`, `AWS Prod`).
6. **Re-run the audit**. Both lists must be empty.
7. Report what was fixed, removed and added. Do not commit unless asked.

## Conventions

- Serialization is camelCase for properties **and enum values** (`JsonStringEnumConverter(JsonNamingPolicy.CamelCase)`),
  e.g. `"answer": "confirmed"`. List the allowed enum values in the request's `docs` block.
- Requests set `auth: bearer` explicitly. Device endpoints use `{{deviceToken}}` and partner endpoints use
  `{{linkToken}}`. Public endpoints use `auth: none`.
- Create requests get a test asserting the status (201 for `CreatedAtAction`) that stores the new id
  with `bru.setEnvVar("<resource>Id", response.id)`, so later requests can use `{{<resource>Id}}`.
- Optional query params are written disabled with a `~` prefix. Cursor-paginated endpoints take
  `limit`/`~cursor`, page-paginated ones take `page`/`pageSize`.
- `.bru` docs blocks follow the CLAUDE.md comment rules: describe behaviour only, keep them short.

## Audit script

```python
import os
import re
import sys

repo = sys.argv[1]
controllers_dir = os.path.join(repo, "src/Api/Controllers")
collection_dir = os.path.join(repo, "tests/api-collections/Api.KeepItBlocked")


def normalise(path):
    path = path.split("?")[0].strip().rstrip("/").lower()
    path = re.sub(r"\{\{[^}]+\}\}", "{}", path)
    path = re.sub(r"\{[^}]+\}", "{}", path)
    return path or "/"


api = {}
for name in sorted(os.listdir(controllers_dir)):
    if not name.endswith("Controller.cs"):
        continue
    src = open(os.path.join(controllers_dir, name)).read()
    m = re.search(r'\[Route\("([^"]*)"\)\]\s*(?:\[[^\]]*\]\s*)*public\s+class', src)
    if not m:
        continue
    base = m.group(1).replace("[controller]", name[: -len("Controller.cs")])
    for verb, tmpl in re.findall(r'\[Http(Get|Post|Put|Patch|Delete)(?:\("([^"]*)"\))?\]', src):
        route = "/" + "/".join(p for p in [base.strip("/"), tmpl.strip("/")] if p)
        api[(verb.upper(), normalise(route))] = f"{name}: {verb.upper()} {route}"

hosting = open(os.path.join(repo, "src/Api/Configuration/HostingExtensions.cs")).read()
for route in re.findall(r'Map(?:HealthChecks|Get)\("([^"]+)"', hosting):
    api[("GET", normalise(route))] = f"HostingExtensions.cs: GET {route}"

bruno = {}
for dirpath, _, files in os.walk(collection_dir):
    if "environments" in dirpath:
        continue
    for f in files:
        if not f.endswith(".bru") or f in ("folder.bru", "collection.bru"):
            continue
        rel = os.path.relpath(os.path.join(dirpath, f), collection_dir)
        src = open(os.path.join(dirpath, f)).read()
        m = re.search(r"^(get|post|put|patch|delete) \{\s*\n\s*url: (\S+)", src, re.M)
        if not m:
            print(f"UNPARSEABLE  {rel}")
            continue
        url = m.group(2)
        if not url.startswith("{{host}}"):
            continue
        bruno.setdefault((m.group(1).upper(), normalise(url[len("{{host}}"):])), []).append(rel)

missing = sorted(set(api) - set(bruno), key=lambda k: api[k])
stale = sorted(set(bruno) - set(api))
print(f"API routes: {len(api)}  Bruno {{{{host}}}} requests: {sum(map(len, bruno.values()))}\n")
print("== API routes with no Bruno request")
for k in missing:
    print("  " + api[k])
print("\n== Bruno requests matching no API route")
for k in stale:
    for rel in bruno[k]:
        print(f"  {k[0]} {k[1]}  <- {rel}")
```

Run: `python3 <scratchpad>/audit_bruno.py <repo root>`

## Generator script

```python
import json
import os
import sys

ROOT = sys.argv[1]

def indent(text, n=2):
    pad = " " * n
    return "\n".join(pad + line if line else line for line in text.splitlines())


def req(path, name, seq, method, url, *, body=None, auth="bearer", token="{{deviceToken}}",
        query=None, headers=None, tests=None, docs=None, script_pre=None, raw_body=None):
    parts = [f"meta {{\n  name: {name}\n  type: http\n  seq: {seq}\n}}"]
    body_mode = "json" if (body is not None or raw_body is not None) else "none"
    full_url = url
    if query:
        enabled = [f"{k}={v}" for k, v in query if not k.startswith("~")]
        if enabled:
            full_url += "?" + "&".join(enabled)
    parts.append(f"{method} {{\n  url: {full_url}\n  body: {body_mode}\n  auth: {auth}\n}}")
    if query:
        lines = "\n".join(f"  {k}: {v}" if v != "" else f"  {k}:" for k, v in query)
        parts.append(f"params:query {{\n{lines}\n}}")
    if headers:
        lines = "\n".join(f"  {k}: {v}" for k, v in headers)
        parts.append(f"headers {{\n{lines}\n}}")
    if auth == "bearer":
        parts.append(f"auth:bearer {{\n  token: {token}\n}}")
    if body is not None:
        parts.append("body:json {\n" + indent(json.dumps(body, indent=2, ensure_ascii=False)) + "\n}")
    elif raw_body is not None:
        parts.append("body:json {\n" + indent(raw_body) + "\n}")
    if script_pre:
        parts.append("script:pre-request {\n" + indent(script_pre) + "\n}")
    if tests:
        parts.append("tests {\n" + indent(tests) + "\n}")
    if docs:
        parts.append("docs {\n" + indent(docs) + "\n}")
    full = os.path.join(ROOT, path, f"{name}.bru")
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        f.write("\n\n".join(parts) + "\n")


def folder(path, name, seq):
    full = os.path.join(ROOT, path, "folder.bru")
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        f.write(f"meta {{\n  name: {name}\n  seq: {seq}\n}}\n\nauth {{\n  mode: inherit\n}}\n")


def status_test(label, code, var=None, field="id"):
    t = f'test("{label}", function () {{\n    expect(res.getStatus()).to.equal({code});'
    if var:
        t += f'\n\n    var response = res.getBody();\n    bru.setEnvVar("{var}", response.{field});'
    return t + "\n});"


# ---------- Partner Alerts ----------
folder("Partner Alerts", "Partner Alerts", 2)
req("Partner Alerts", "Get Invitation", 1, "get", "{{host}}/partner-alerts/invitation", token="{{linkToken}}",
    docs="`linkToken` is the token in the link of the partner's emails (http://localhost:8026).")
req("Partner Alerts", "Respond to Invitation", 2, "put", "{{host}}/partner-alerts/invitation", token="{{linkToken}}",
    body={"answer": "confirmed"}, docs="`answer`: confirmed, stopped.")
req("Partner Alerts", "Resend Partner Invitation", 3, "post", "{{host}}/partner-alerts/resend-partner-invitation", token="{{deviceToken}}",
    tests=status_test("Invitation sent", 200),
    docs="Sends nothing if the partner has answered. An address gets at most 3 invitations a day.")

# ---------- Devices ----------
folder("Devices", "Devices", 5)
req("Devices", "Register Device", 1, "post", "{{host}}/devices", auth="none",
    tests=status_test("Device registered", 200, var="deviceToken", field="token"),
    docs="Sets `deviceToken`, which the device's other requests use.")
req("Devices", "Sync Device", 2, "post", "{{host}}/devices/sync", token="{{deviceToken}}", body={
    "events": [{"id": "0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d", "category": "protectionReduced", "detail": "webFilter", "at": "2027-01-01T20:30:00+11:00"}],
}, tests=status_test("Device synced", 202),
    docs="`deviceToken` is set by Register Device.\n"
         "Categories and details are listed in SyncDeviceRequest.cs, and the pairs that go together in DeviceEventExtensions.cs.")
req("Devices", "Set Partner", 3, "put", "{{host}}/devices/partner", token="{{deviceToken}}",
    body={"partnerEmail": "partner@example.com", "name": "Alex"}, tests=status_test("Partner set", 200),
    docs="Emails a new partner an invitation, and tells the old one if they had accepted.")
req("Devices", "Remove Partner", 4, "delete", "{{host}}/devices/partner", token="{{deviceToken}}",
    tests=status_test("Partner removed", 204), docs="Emails the partner if they had accepted.")
req("Devices", "Get Partner", 6, "get", "{{host}}/devices/partner", token="{{deviceToken}}",
    docs="`status`: none, pending, confirmed, stopped.")

req("Devices", "Add Partner", 5, "post", "{{host}}/devices/partner", token="{{deviceToken}}",
    body={"partnerEmail": "partner@example.com", "name": "Alex"}, tests=status_test("Partner added", 200),
    docs="Does the same as Set Partner.")

# ---------- Unlock Codes ----------
folder("Unlock Codes", "Unlock Codes", 3)
req("Unlock Codes", "Create Unlock Code", 1, "post", "{{host}}/unlock-codes", auth="none",
    body={"partnerEmail": "partner@example.com"}, tests=status_test("Unlock code sent", 202),
    docs="Emails the code. Limited to 5 a day for each address.")

# ---------- Jwks ----------
folder("Jwks", "Jwks", 4)
req("Jwks", "Get Keys", 1, "get", "{{host}}/jwks", auth="none")

# ---------- Health ----------
req("", "Health Check", 1, "get", "{{host}}/health/live", auth="none")
```

Run: `python3 <scratchpad>/gen_bruno.py <repo root>/tests/api-collections/Api.KeepItBlocked`

`req()` parameters:

- `body`: a Python object serialised as JSON.
- `raw_body`: a pre-formatted string, used when the JSON must keep `{{vars}}` or exact formatting.
- `query`: a list of `(key, value)` pairs. A `~` key prefix disables the param and keeps it out of the URL.
- `auth`: `"bearer"` (the default) or `"none"`. `token` overrides the bearer token.
- `headers`, `tests`, `docs`, `script_pre`: emitted as their matching `.bru` blocks.

`folder()` writes a `folder.bru` with inherited auth. Call it once for each new folder.
