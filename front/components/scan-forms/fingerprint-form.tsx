"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api, type FingerprintRequest } from "@/lib/api";

export function FingerprintForm({ onScanComplete }: { onScanComplete?: () => void }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<FingerprintRequest>({
    host: "",
    ports: "",
    timeoutMs: 500,
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await api.fingerprint(form);
      setForm({ host: "", ports: "", timeoutMs: 500 });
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
        <CardTitle>Service Fingerprint</CardTitle>
        <CardDescription>Identify services and detect vulnerabilities</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Input
              placeholder="Target host"
              value={form.host}
              onChange={(e) => setForm({ ...form, host: e.target.value })}
              required
            />
          </div>
          <div className="space-y-2">
            <Input
              placeholder="Ports (e.g., 22,80,443,3306)"
              value={form.ports}
              onChange={(e) => setForm({ ...form, ports: e.target.value })}
              required
            />
            <p className="text-xs text-muted-foreground">
              Comma-separated port list
            </p>
          </div>
          <div className="space-y-2">
            <Input
              type="number"
              placeholder="Timeout (ms)"
              value={form.timeoutMs}
              onChange={(e) => setForm({ ...form, timeoutMs: parseInt(e.target.value) || 500 })}
              min={50}
            />
          </div>
          {error && <p className="text-sm text-destructive">{error}</p>}
          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? "Fingerprinting..." : "Start Fingerprint"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
