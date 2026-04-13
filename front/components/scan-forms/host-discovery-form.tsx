"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api, type HostDiscoveryRequest } from "@/lib/api";

export function HostDiscoveryForm({ onScanComplete }: { onScanComplete?: () => void }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<HostDiscoveryRequest>({
    target: "",
    threads: 10,
    timeoutMs: 200,
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await api.hostDiscovery(form);
      setForm({ target: "", threads: 10, timeoutMs: 200 });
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
        <CardTitle>Host Discovery</CardTitle>
        <CardDescription>Discover live hosts in a network range</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Input
              placeholder="Target (CIDR, IP range, or single IP)"
              value={form.target}
              onChange={(e) => setForm({ ...form, target: e.target.value })}
              required
            />
            <p className="text-xs text-muted-foreground">
              Examples: 192.168.1.0/24, 192.168.1.1-192.168.1.254, 192.168.1.1
            </p>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="Threads"
                value={form.threads}
                onChange={(e) => setForm({ ...form, threads: parseInt(e.target.value) || 10 })}
                min={1}
              />
            </div>
            <div className="space-y-2">
              <Input
                type="number"
                placeholder="Timeout (ms)"
                value={form.timeoutMs}
                onChange={(e) => setForm({ ...form, timeoutMs: parseInt(e.target.value) || 200 })}
                min={50}
              />
            </div>
          </div>
          {error && <p className="text-sm text-destructive">{error}</p>}
          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? "Discovering..." : "Start Discovery"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
