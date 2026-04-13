"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api, type FuzzRequest } from "@/lib/api";

const WORDLISTS = [
  { value: "common.txt", label: "common.txt - Common directories and files" },
  { value: "subdomains.txt", label: "subdomains.txt - Subdomain enumeration" },
];

export function FuzzForm({ onScanComplete }: { onScanComplete?: () => void }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<FuzzRequest>({
    target: "",
    wordlist: "common.txt",
    threads: 10,
  });

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await api.fuzz(form);
      setForm({ target: "", wordlist: "common.txt", threads: 10 });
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
        <CardTitle>Directory Fuzz</CardTitle>
        <CardDescription>Discover hidden paths and endpoints</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Input
              placeholder="Target URL (e.g., http://example.com)"
              value={form.target}
              onChange={(e) => setForm({ ...form, target: e.target.value })}
              required
            />
          </div>
          <div className="space-y-2">
            <select
              className="flex h-10 w-full items-center justify-between rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              value={form.wordlist}
              onChange={(e) => setForm({ ...form, wordlist: e.target.value })}
            >
              {WORDLISTS.map((wl) => (
                <option key={wl.value} value={wl.value}>
                  {wl.label}
                </option>
              ))}
            </select>
          </div>
          <div className="space-y-2">
            <Input
              type="number"
              placeholder="Threads"
              value={form.threads}
              onChange={(e) => setForm({ ...form, threads: parseInt(e.target.value) || 10 })}
              min={1}
            />
          </div>
          {error && <p className="text-sm text-destructive">{error}</p>}
          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? "Fuzzing..." : "Start Fuzz"}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
