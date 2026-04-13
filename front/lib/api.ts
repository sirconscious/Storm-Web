const API_BASE = "http://localhost:8080/api";

export interface ScanResult {
  id: number;
  host: string;
  port?: number;
  service?: string;
  software?: string;
  version?: string;
  banner?: string;
  risk: string;
  riskDetail?: string;
  metadata?: string;
}

export interface Scan {
  id: number;
  target: string;
  type: string;
  parameters: string;
  startedAt: string;
  completedAt?: string;
  results: ScanResult[];
}

export interface PortScanRequest {
  host: string;
  startPort: number;
  endPort: number;
  threads?: number;
  timeoutMs?: number;
}

export interface HostDiscoveryRequest {
  target: string;
  threads?: number;
  timeoutMs?: number;
}

export interface FingerprintRequest {
  host: string;
  ports: string;
  timeoutMs?: number;
}

export interface FuzzRequest {
  target: string;
  wordlist?: string;
  threads?: number;
}

export interface ReconRequest {
  webTarget?: string;
  networkTarget?: string;
  wordlist?: string;
  subdomainsWordlist?: string;
  threads?: number;
  timeoutMs?: number;
}

async function fetchJson<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...options?.headers,
    },
  });
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    throw new Error(error.message || `HTTP ${response.status}`);
  }
  return response.json();
}

export const api = {
  portScan: (data: PortScanRequest) =>
    fetchJson<Scan>(`${API_BASE}/scan/ports`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  hostDiscovery: (data: HostDiscoveryRequest) =>
    fetchJson<Scan>(`${API_BASE}/scan/discover`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  fingerprint: (data: FingerprintRequest) =>
    fetchJson<Scan>(`${API_BASE}/scan/fingerprint`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  fuzz: (data: FuzzRequest) =>
    fetchJson<Scan>(`${API_BASE}/scan/fuzz`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  recon: (data: ReconRequest) =>
    fetchJson<Scan>(`${API_BASE}/scan/recon`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  getHistory: () => fetchJson<Scan[]>(`${API_BASE}/scan/history`),

  getScan: (id: number) => fetchJson<Scan>(`${API_BASE}/scan/history/${id}`),

  deleteScan: (id: number) =>
    fetchJson<void>(`${API_BASE}/scan/history/${id}`, {
      method: "DELETE",
    }),
};
