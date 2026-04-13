# Storm API Documentation

**Base URL:** `http://localhost:8080/api`

**CORS:** Enabled for `http://localhost:3000`

---

## Authentication

No authentication required for now.

---

## Endpoints

### 1. Port Scan

Scan TCP ports on a target host.

**Endpoint:** `POST /scan/ports`

**Request Body:**
```json
{
  "host": "192.168.1.1",
  "startPort": 1,
  "endPort": 1024,
  "threads": 100,
  "timeoutMs": 200
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `host` | String | Yes | - | Target IP or hostname |
| `startPort` | Integer | Yes | - | Start port (1-65535) |
| `endPort` | Integer | Yes | - | End port (1-65535) |
| `threads` | Integer | No | 100 | Number of threads (1-500) |
| `timeoutMs` | Integer | No | 200 | Timeout in ms (50-10000) |

**Example:**
```bash
curl -X POST http://localhost:8080/api/scan/ports \
  -H "Content-Type: application/json" \
  -d '{"host":"scanme.nmap.org","startPort":1,"endPort":100,"threads":50}'
```

**Response:**
```json
{
  "id": 1,
  "target": "scanme.nmap.org",
  "type": "PORT_SCAN",
  "parameters": "{\"host\":\"scanme.nmap.org\",\"startPort\":1,\"endPort\":100,\"threads\":50,\"timeoutMs\":200}",
  "startedAt": "2026-04-13T18:00:00",
  "completedAt": "2026-04-13T18:00:03",
  "results": [
    {
      "id": 1,
      "host": "scanme.nmap.org",
      "port": 22,
      "service": "SSH",
      "banner": "SSH-2.0-OpenSSH_6.6.1p1",
      "risk": "UNKNOWN",
      "riskDetail": null,
      "metadata": null
    }
  ]
}
```

---

### 2. Host Discovery

Discover live hosts in a network range.

**Endpoint:** `POST /scan/discover`

**Request Body:**
```json
{
  "target": "192.168.1.0/24",
  "threads": 10,
  "timeoutMs": 200
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `target` | String | Yes | - | CIDR, IP range, or single IP |
| `threads` | Integer | No | 10 | Number of threads (1+) |
| `timeoutMs` | Integer | No | 200 | Timeout in ms (50+) |

**Supported Target Formats:**
| Format | Example |
|--------|---------|
| CIDR | `192.168.1.0/24` |
| IP Range | `192.168.1.1-192.168.1.254` |
| Single IP | `192.168.1.1` |

**Example:**
```bash
curl -X POST http://localhost:8080/api/scan/discover \
  -H "Content-Type: application/json" \
  -d '{"target":"192.168.1.0/24","threads":20}'
```

---

### 3. Service Fingerprint

Identify services and detect vulnerabilities on specific ports.

**Endpoint:** `POST /scan/fingerprint`

**Request Body:**
```json
{
  "host": "192.168.1.1",
  "ports": "22,80,443,3306",
  "timeoutMs": 500
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `host` | String | Yes | - | Target IP or hostname |
| `ports` | String | Yes | - | Comma-separated port list |
| `timeoutMs` | Integer | No | 500 | Timeout in ms (50+) |

**Supported Protocols:**
| Ports | Service | Risk Detection |
|-------|---------|----------------|
| 21 | FTP | vsFTPD backdoor |
| 22 | SSH | Deprecated algorithms |
| 23 | Telnet | **CRITICAL** - No encryption |
| 25, 587 | SMTP | Open relay |
| 53 | DNS | Open recursion |
| 80, 8080 | HTTP | Server version |
| 443, 8443 | HTTPS | Certificate/SSL issues |
| 445 | SMB | EternalBlue risk |
| 3306 | MySQL | Auth bypass, EOL versions |
| 3389 | RDP | BlueKeep risk |
| 5900 | VNC | No auth |

**Example:**
```bash
curl -X POST http://localhost:8080/api/scan/fingerprint \
  -H "Content-Type: application/json" \
  -d '{"host":"192.168.1.1","ports":"22,80,443,3306"}'
```

---

### 4. Directory Fuzz

Discover hidden paths and endpoints on a web server.

**Endpoint:** `POST /scan/fuzz`

**Request Body:**
```json
{
  "target": "http://example.com",
  "wordlist": "common.txt",
  "threads": 10
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `target` | String | Yes | - | Target URL (auto-adds http:// if missing) |
| `wordlist` | String | No | common.txt | Wordlist filename |
| `threads` | Integer | No | 10 | Number of threads (1+) |

**Available Wordlists:**
- `common.txt` - Common directories and files
- `subdomains.txt` - Subdomain enumeration

**Example:**
```bash
curl -X POST http://localhost:8080/api/scan/fuzz \
  -H "Content-Type: application/json" \
  -d '{"target":"http://example.com","threads":20}'
```

---

### 5. Full Recon

Run comprehensive reconnaissance combining multiple scan types.

**Endpoint:** `POST /scan/recon`

**Request Body:**
```json
{
  "webTarget": "example.com",
  "networkTarget": "192.168.1.0/24",
  "wordlist": "common.txt",
  "subdomainsWordlist": "subdomains.txt",
  "threads": 10,
  "timeoutMs": 200
}
```

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `webTarget` | String | No* | - | Domain for web scanning |
| `networkTarget` | String | No* | - | Network for host discovery |
| `wordlist` | String | No | common.txt | Wordlist for fuzzing |
| `subdomainsWordlist` | String | No | subdomains.txt | Wordlist for subdomains |
| `threads` | Integer | No | 10 | Number of threads |
| `timeoutMs` | Integer | No | 200 | Timeout in ms |

*At least one of `webTarget` or `networkTarget` is required.

**Example:**
```bash
curl -X POST http://localhost:8080/api/scan/recon \
  -H "Content-Type: application/json" \
  -d '{"webTarget":"example.com","threads":20}'
```

---

### 6. Get Scan History

Get all past scans ordered by most recent.

**Endpoint:** `GET /scan/history`

**Example:**
```bash
curl http://localhost:8080/api/scan/history
```

**Response:**
```json
[
  {
    "id": 5,
    "target": "example.com",
    "type": "RECON",
    "startedAt": "2026-04-13T18:20:00",
    "completedAt": "2026-04-13T18:21:00",
    "results": []
  }
]
```

---

### 7. Get Scan by ID

Get a specific scan with all its results.

**Endpoint:** `GET /scan/history/{id}`

**Example:**
```bash
curl http://localhost:8080/api/scan/history/5
```

---

### 8. Delete Scan

Delete a scan and all its results.

**Endpoint:** `DELETE /scan/history/{id}`

**Example:**
```bash
curl -X DELETE http://localhost:8080/api/scan/history/5
```

**Response:** `204 No Content`

---

## Error Responses

### 400 Bad Request
Validation errors or invalid input.
```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "host": "Host is required"
  }
}
```

### 404 Not Found
Scan not found.
```json
{
  "success": false,
  "message": "Scan not found with id: 999"
}
```

### 500 Internal Server Error
Scan execution failed.
```json
{
  "success": false,
  "message": "Port scan failed: Connection refused"
}
```

---

## Response Fields

### Scan Object
| Field | Type | Description |
|-------|------|-------------|
| `id` | Long | Unique scan ID |
| `target` | String | Target host/network |
| `type` | String | PORT_SCAN, HOST_DISCOVERY, FINGERPRINT, FUZZ, SUBDOMAIN_FUZZ, RECON |
| `parameters` | String | JSON of input parameters |
| `startedAt` | DateTime | When scan started |
| `completedAt` | DateTime | When scan finished (null if running) |
| `results` | Array | Array of ScanResult objects |

### ScanResult Object
| Field | Type | Description |
|-------|------|-------------|
| `id` | Long | Unique result ID |
| `host` | String | Target host |
| `port` | Integer | Port number (if applicable) |
| `service` | String | Service name (SSH, HTTP, etc.) |
| `software` | String | Detected software |
| `version` | String | Software version |
| `banner` | String | Raw banner/service response |
| `risk` | String | CRITICAL, HIGH, MEDIUM, LOW, OK, UNKNOWN |
| `riskDetail` | String | Details about the risk |
| `metadata` | String | Additional data (URLs for fuzz, port lists for hosts) |

---

## Risk Levels

| Level | Description |
|-------|-------------|
| CRITICAL | Immediate action required (Telnet, SMB, EOL MySQL) |
| HIGH | Serious vulnerability (deprecated SSH algorithms) |
| MEDIUM | Outdated version or insecure config |
| LOW | Minor concern |
| OK | No known issues |
| UNKNOWN | Could not determine |

---

## Complete Workflow Example

```bash
# 1. Start a port scan
curl -X POST http://localhost:8080/api/scan/ports \
  -H "Content-Type: application/json" \
  -d '{"host":"scanme.nmap.org","startPort":1,"endPort":100}'

# 2. View all scans
curl http://localhost:8080/api/scan/history

# 3. Get specific scan results
curl http://localhost:8080/api/scan/history/1

# 4. Run fingerprint on found ports
curl -X POST http://localhost:8080/api/scan/fingerprint \
  -H "Content-Type: application/json" \
  -d '{"host":"scanme.nmap.org","ports":"22,80"}'

# 5. Run full recon on a target
curl -X POST http://localhost:8080/api/scan/recon \
  -H "Content-Type: application/json" \
  -d '{"webTarget":"example.com","threads":20}'

# 6. Delete a scan
curl -X DELETE http://localhost:8080/api/scan/history/1
```

---

## Database Schema

The API stores data in PostgreSQL with the following tables:

### scans
| Column | Type | Description |
|--------|------|-------------|
| id | BIGSERIAL | Primary key |
| target | VARCHAR | Target host/network |
| type | VARCHAR | Scan type |
| parameters | TEXT | JSON parameters |
| started_at | TIMESTAMP | Start time |
| completed_at | TIMESTAMP | End time |

### scan_results
| Column | Type | Description |
|--------|------|-------------|
| id | BIGSERIAL | Primary key |
| scan_id | BIGINT | Foreign key to scans |
| host | VARCHAR | Target host |
| port | INTEGER | Port number |
| service | VARCHAR | Service name |
| software | VARCHAR | Detected software |
| version | VARCHAR | Software version |
| banner | TEXT | Raw banner |
| risk | VARCHAR | Risk level |
| risk_detail | TEXT | Risk details |
| metadata | TEXT | Additional data |
