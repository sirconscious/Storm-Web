"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api, type PortScanRequest } from "@/lib/api";

export function PortScanForm({ onScanComplete }: { onScanComplete?: () => void }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<PortScanRequest>({
    host: "",
    startPort: 1,
    endPort: 1024,
    threads: 100,
    timeoutMs: 200,
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await api.portScan(form);
      setForm({ host: "", startPort: 1, endPort: 1024, threads: 100, timeoutMs: 200 });
      onScanComplete?.();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Scan failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>Port Scan</CardTitle>
        <CardDescription>Scan TCP ports on a target host</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Input
              placeholder="Target host (e.g., scanme.nmap.org)"
              value={form.host}
              onChange={(e) => setForm({ ...form, host: e.target.value })}
              required
            />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="Start port"
                value={form.startPort}
                onChange={(e) => setForm({ ...form, startPort: parseInt(e.target.value) || 1 })}
                min={1}
                max={65535}
                required
              />
            </div>
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="End port"
                value={form.endPort}
                onChange={(e) => setForm({ ...form, endPort: parseInt(e.target.value) || 1024 })}
                min={1}
                max={65535}
                required
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="Threads"
                value={form.threads}
                onChange={(e) => setForm({ ...form, threads: parseInt(e.target.value) || 100 })}
                min={1}
                max={500}
              />
            </div>
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="Timeout (ms)"
                value={form.timeoutMs}
                onChange={(e) => setForm({ ...form, timeoutMs: parseInt(e.target.value) || 200 })}
                min={50}
                max={10000}
              />
            </div>
          </div>
          {error && <p className="text-sm text-destructive">{error}</p>}
          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? "Scanning..." : "Start Scan"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
