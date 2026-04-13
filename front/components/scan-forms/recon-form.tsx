"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api, type ReconRequest } from "@/lib/api";

export function ReconForm({ onScanComplete }: { onScanComplete?: () => void }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<ReconRequest>({
    webTarget: "",
    networkTarget: "",
    wordlist: "common.txt",
    subdomainsWordlist: "subdomains.txt",
    threads: 10,
    timeoutMs: 200,
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!form.webTarget && !form.networkTarget) {
      setError("At least one target is required");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      await api.recon(form);
      setForm({
        webTarget: "",
        networkTarget: "",
        wordlist: "common.txt",
        subdomainsWordlist: "subdomains.txt",
        threads: 10,
        timeoutMs: 200,
      });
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
        <CardTitle>Full Reconnaissance</CardTitle>
        <CardDescription>Comprehensive scan combining multiple techniques</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Input
              placeholder="Web target (e.g., example.com)"
              value={form.webTarget}
              onChange={(e) => setForm({ ...form, webTarget: e.target.value })}
            />
          </div>
          <div className="space-y-2">
            <Input
              placeholder="Network target (e.g., 192.168.1.0/24)"
              value={form.networkTarget}
              onChange={(e) => setForm({ ...form, networkTarget: e.target.value })}
            />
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
            {loading ? "Scanning..." : "Start Recon"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
