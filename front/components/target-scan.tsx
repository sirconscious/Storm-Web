"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Badge } from "@/components/ui/badge";
import { api, type Scan, type ScanResult } from "@/lib/api";
import { ScanResults } from "@/components/results/scan-results";
import { Network, Activity, Fingerprint, Search, Rocket, Loader2, CheckCircle2, XCircle } from "lucide-react";

interface ScanState {
  status: "idle" | "running" | "success" | "error";
  result: Scan | null;
  error: string | null;
}

const scanTabs = [
  { id: "port-scan", label: "Port Scan", icon: Network },
  { id: "host-discovery", label: "Host Discovery", icon: Activity },
  { id: "fingerprint", label: "Fingerprint", icon: Fingerprint },
  { id: "fuzz", label: "Directory Fuzz", icon: Search },
  { id: "recon", label: "Full Recon", icon: Rocket },
];

export function TargetScan() {
  const [target, setTarget] = useState("");
  const [validTarget, setValidTarget] = useState("");
  const [isValidating] = useState(false);
  const [activeTab, setActiveTab] = useState("port-scan");

  const [scans, setScans] = useState<Record<string, ScanState>>({
    "port-scan": { status: "idle", result: null, error: null },
    "host-discovery": { status: "idle", result: null, error: null },
    "fingerprint": { status: "idle", result: null, error: null },
    "fuzz": { status: "idle", result: null, error: null },
    "recon": { status: "idle", result: null, error: null },
  });

  const isValidHostname = (value: string) => {
    const ipRegex = /^(\d{1,3}\.){3}\d{1,3}$/;
    const hostnameRegex = /^[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$/;
    return ipRegex.test(value) || hostnameRegex.test(value);
  };

  const handleValidate = () => {
    if (isValidHostname(target)) {
      setValidTarget(target);
    } else {
      alert("Please enter a valid IP address or hostname");
    }
  };

  const canRunScan = validTarget !== "";

  const runScan = async (scanId: string) => {
    if (!canRunScan) return;

    setScans((prev) => ({
      ...prev,
      [scanId]: { status: "running", result: null, error: null },
    }));

    try {
      let result: Scan;

      switch (scanId) {
        case "port-scan":
          result = await api.portScan({
            host: validTarget,
            startPort: 1,
            endPort: 1024,
            threads: 100,
            timeoutMs: 200,
          });
          break;
        case "host-discovery":
          result = await api.hostDiscovery({
            target: validTarget,
            threads: 50,
            timeoutMs: 500,
          });
          break;
        case "fingerprint":
          result = await api.fingerprint({
            host: validTarget,
            ports: "21,22,23,25,80,443,3306,5432,8080",
            timeoutMs: 1000,
          });
          break;
        case "fuzz":
          result = await api.fuzz({
            target: validTarget,
            threads: 20,
          });
          break;
        case "recon":
          result = await api.recon({
            networkTarget: validTarget,
            wordlist: "common.txt",
            subdomainsWordlist: "subdomains.txt",
            threads: 50,
            timeoutMs: 500,
          });
          break;
        default:
          throw new Error("Unknown scan type");
      }

      setScans((prev) => ({
        ...prev,
        [scanId]: { status: "success", result, error: null },
      }));
    } catch (err) {
      setScans((prev) => ({
        ...prev,
        [scanId]: {
          status: "error",
          result: null,
          error: err instanceof Error ? err.message : "Scan failed",
        },
      }));
    }
  };

  const getStatusBadge = (status: ScanState["status"]) => {
    switch (status) {
      case "running":
        return <Badge variant="default" className="gap-1"><Loader2 className="h-3 w-3 animate-spin" /> Running</Badge>;
      case "success":
        return <Badge variant="default" className="bg-green-600 gap-1"><CheckCircle2 className="h-3 w-3" /> Complete</Badge>;
      case "error":
        return <Badge variant="destructive" className="gap-1"><XCircle className="h-3 w-3" /> Failed</Badge>;
      default:
        return <Badge variant="secondary">Not run</Badge>;
    }
  };

  const getResultCount = (results: ScanResult[] | null) => {
    if (!results) return 0;
    return results.length;
  };

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>Target Configuration</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex flex-col sm:flex-row gap-3">
            <Input
              placeholder="Enter target IP or hostname (e.g., 192.168.1.1 or example.com)"
              value={target}
              onChange={(e) => setTarget(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && handleValidate()}
              className="flex-1"
              disabled={isValidating}
            />
            <Button onClick={handleValidate} disabled={!target || isValidating} className="sm:w-auto">
              {isValidating ? (
                <>
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                  Validating...
                </>
              ) : (
                "Set Target"
              )}
            </Button>
          </div>
          {validTarget && (
            <p className="text-sm text-muted-foreground mt-2">
              Target set to: <span className="font-medium text-foreground">{validTarget}</span>
            </p>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>Scan Tools</span>
            {!canRunScan && (
              <Badge variant="outline" className="text-xs">Set a target to run scans</Badge>
            )}
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-2 sm:gap-4">
            {scanTabs.map((scan) => {
              const scanState = scans[scan.id];
              const Icon = scan.icon;
              return (
                <Button
                  key={scan.id}
                  variant="outline"
                  className="h-auto py-4 flex flex-col gap-2"
                  onClick={() => runScan(scan.id)}
                  disabled={!canRunScan || scanState.status === "running"}
                >
                  <Icon className="h-5 w-5 sm:h-6 sm:w-6" />
                  <span className="text-sm font-medium">{scan.label}</span>
                  {getStatusBadge(scanState.status)}
                </Button>
              );
            })}
          </div>
        </CardContent>
      </Card>

      <Card className="h-[600px] flex flex-col">
        <CardContent className="flex-1 overflow-hidden pt-4">
          <Tabs value={activeTab} onValueChange={setActiveTab} className="h-full flex flex-col">
            <TabsList className="w-full flex-wrap h-auto gap-1 bg-muted/50 overflow-x-auto">
              {scanTabs.map((scan) => {
                const scanState = scans[scan.id];
                const count = getResultCount(scanState.result?.results || null);
                return (
                  <TabsTrigger
                    key={scan.id}
                    value={scan.id}
                    className="flex items-center gap-2 data-[state=active]:bg-background"
                    disabled={scanState.status === "idle"}
                  >
                    <scan.icon className="h-4 w-4" />
                    {scan.label}
                    {count > 0 && (
                      <Badge variant="secondary" className="ml-1 text-xs">
                        {count}
                      </Badge>
                    )}
                  </TabsTrigger>
                );
              })}
            </TabsList>

            {scanTabs.map((scan) => {
              const scanState = scans[scan.id];
              return (
                <TabsContent key={scan.id} value={scan.id} className="mt-4 h-full overflow-auto">
                  {scanState.status === "idle" ? (
                    <div className="text-center py-8 text-muted-foreground">
                      <scan.icon className="h-12 w-12 mx-auto mb-4 opacity-50" />
                      <p>Run {scan.label} to see results</p>
                    </div>
                  ) : scanState.status === "running" ? (
                    <div className="flex items-center justify-center py-8 gap-3">
                      <Loader2 className="h-6 w-6 animate-spin" />
                      <p className="text-muted-foreground">Scanning...</p>
                    </div>
                  ) : scanState.status === "error" ? (
                    <div className="text-center py-8">
                      <XCircle className="h-12 w-12 mx-auto mb-4 text-destructive" />
                      <p className="text-destructive font-medium">Scan Failed</p>
                      <p className="text-sm text-muted-foreground">{scanState.error}</p>
                    </div>
                  ) : scanState.result ? (
                    <div className="flex flex-col h-full">
                      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2 pb-4 shrink-0">
                        <p className="text-sm text-muted-foreground">
                          {scanState.result.results.length} result{scanState.result.results.length !== 1 ? "s" : ""} found
                        </p>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => runScan(scan.id)}
                        >
                          Run Again
                        </Button>
                      </div>
                      <div className="overflow-auto flex-1 min-h-0">
                        <ScanResults results={scanState.result.results} />
                      </div>
                    </div>
                  ) : null}
                </TabsContent>
              );
            })}
          </Tabs>
        </CardContent>
      </Card>
    </div>
  );
}
