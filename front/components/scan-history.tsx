"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from "@/components/ui/dialog";
import { api, type Scan } from "@/lib/api";
import { ScanResults } from "@/components/results/scan-results";
import { Badge } from "@/components/ui/badge";
import { Trash2, Eye, ArrowRight } from "lucide-react";

export function ScanHistory({ refreshTrigger, limit = 5 }: { refreshTrigger?: number; limit?: number }) {
  const [scans, setScans] = useState<Scan[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedScan, setSelectedScan] = useState<Scan | null>(null);

  useEffect(() => {
    loadHistory();
  }, [refreshTrigger]);

  const loadHistory = async () => {
    try {
      const data = await api.getHistory();
      setScans(data);
    } catch (err) {
      console.error("Failed to load history:", err);
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!confirm("Delete this scan?")) return;
    try {
      await api.deleteScan(id);
      setScans(scans.filter((s) => s.id !== id));
    } catch (err) {
      console.error("Failed to delete scan:", err);
    }
  };

  const handleView = async (id: number) => {
    try {
      const scan = await api.getScan(id);
      setSelectedScan(scan);
    } catch (err) {
      console.error("Failed to load scan:", err);
    }
  };

  const formatDate = (dateStr: string) => {
    return new Date(dateStr).toLocaleString();
  };

  const getScanTypeLabel = (type: string) => {
    const labels: Record<string, string> = {
      PORT_SCAN: "Port Scan",
      HOST_DISCOVERY: "Host Discovery",
      FINGERPRINT: "Fingerprint",
      FUZZ: "Directory Fuzz",
      SUBDOMAIN_FUZZ: "Subdomain Fuzz",
      RECON: "Full Recon",
    };
    return labels[type] || type;
  };

  const displayedScans = scans.slice(0, limit);
  const hasMore = scans.length > limit;

  if (loading) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>Recent Scans</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-sm text-muted-foreground">Loading...</p>
        </CardContent>
      </Card>
    );
  }

  return (
    <Card>
      <CardHeader className="pb-3">
        <div className="flex items-center justify-between">
          <CardTitle className="text-lg">Recent Scans</CardTitle>
          {scans.length > 0 && (
            <span className="text-xs text-muted-foreground">
              {scans.length} total
            </span>
          )}
        </div>
      </CardHeader>
      <CardContent>
        {scans.length === 0 ? (
          <p className="text-sm text-muted-foreground">No scans yet</p>
        ) : (
          <>
            <div className="space-y-2">
              {displayedScans.map((scan) => (
                <div
                  key={scan.id}
                  className="flex items-center justify-between p-2 rounded-lg border hover:bg-muted/50 transition-colors"
                >
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-medium truncate">{scan.target}</span>
                      <Badge variant="secondary" className="shrink-0 text-xs">
                        {getScanTypeLabel(scan.type)}
                      </Badge>
                    </div>
                    <p className="text-xs text-muted-foreground truncate">
                      {formatDate(scan.startedAt)}
                    </p>
                  </div>
                  <div className="flex items-center gap-1 ml-2">
                    <Dialog>
                      <DialogTrigger asChild>
                        <Button variant="ghost" size="icon" className="h-8 w-8" onClick={() => handleView(scan.id)}>
                          <Eye className="h-3 w-3" />
                        </Button>
                      </DialogTrigger>
                      <DialogContent className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[90vw] !max-w-none max-h-[90vh] overflow-auto rounded-lg">
                        <DialogHeader>
                          <DialogTitle>
                            {scan.target} - {getScanTypeLabel(scan.type)}
                          </DialogTitle>
                        </DialogHeader>
                        {selectedScan?.id === scan.id && (
                          <ScanResults results={selectedScan.results} />
                        )}
                      </DialogContent>
                    </Dialog>
                    <Button variant="ghost" size="icon" className="h-8 w-8" onClick={() => handleDelete(scan.id)}>
                      <Trash2 className="h-3 w-3" />
                    </Button>
                  </div>
                </div>
              ))}
            </div>
            {hasMore && (
              <Link href="/history" className="block mt-3">
                <Button variant="outline" className="w-full text-sm">
                  View All Scans
                  <ArrowRight className="ml-2 h-3 w-3" />
                </Button>
              </Link>
            )}
          </>
        )}
      </CardContent>
    </Card>
  );
}
