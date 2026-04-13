"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from "@/components/ui/dialog";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Badge } from "@/components/ui/badge";
import { Sidebar, SidebarContent, SidebarFooter, SidebarGroup, SidebarGroupContent, SidebarGroupLabel, SidebarHeader, SidebarMenu, SidebarMenuButton, SidebarMenuItem, SidebarRail, useSidebar } from "@/components/ui/sidebar";
import { ThemeToggle } from "@/components/theme-toggle";
import { api, type Scan } from "@/lib/api";
import { ScanResults } from "@/components/results/scan-results";
import { Trash2, Eye, RefreshCw, Activity, Network, Fingerprint, Search, Rocket, History as HistoryIcon, PanelLeftClose, PanelLeft } from "lucide-react";

const scanNavItems = [
  { title: "Port Scan", value: "port-scan", icon: Network },
  { title: "Host Discovery", value: "host-discovery", icon: Activity },
  { title: "Fingerprint", value: "fingerprint", icon: Fingerprint },
  { title: "Directory Fuzz", value: "fuzz", icon: Search },
  { title: "Full Recon", value: "recon", icon: Rocket },
];

function AppSidebar() {
  const { state, toggleSidebar } = useSidebar();
  const isCollapsed = state === "collapsed";

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <div className={`flex items-center gap-2 px-2 ${isCollapsed ? "justify-center" : ""}`}>
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary text-primary-foreground shrink-0">
            <Activity className="h-4 w-4" />
          </div>
          {!isCollapsed && <span className="font-bold text-lg">Storm</span>}
        </div>
      </SidebarHeader>
      <SidebarContent>
        <SidebarGroup>
          {!isCollapsed && <SidebarGroupLabel>Scan Tools</SidebarGroupLabel>}
          <SidebarGroupContent>
            <SidebarMenu>
              {scanNavItems.map((item) => (
                <SidebarMenuItem key={item.value}>
                  <SidebarMenuButton asChild>
                    <Link href="/" className="w-full flex items-center gap-2">
                      <item.icon className="h-4 w-4 shrink-0" />
                      {!isCollapsed && <span>{item.title}</span>}
                    </Link>
                  </SidebarMenuButton>
                </SidebarMenuItem>
              ))}
            </SidebarMenu>
          </SidebarGroupContent>
        </SidebarGroup>
        <SidebarGroup>
          {!isCollapsed && <SidebarGroupLabel>History</SidebarGroupLabel>}
          <SidebarGroupContent>
            <SidebarMenu>
              <SidebarMenuItem>
                <SidebarMenuButton asChild>
                  <Link href="/history" className="w-full flex items-center gap-2">
                    <HistoryIcon className="h-4 w-4 shrink-0" />
                    {!isCollapsed && <span>All Scans</span>}
                  </Link>
                </SidebarMenuButton>
              </SidebarMenuItem>
            </SidebarMenu>
          </SidebarGroupContent>
        </SidebarGroup>
      </SidebarContent>
      <SidebarFooter className="flex flex-col gap-2">
        <div className="flex items-center justify-between w-full">
          <Button 
            variant="ghost" 
            size="icon" 
            onClick={toggleSidebar}
            className={isCollapsed ? "w-full" : ""}
          >
            {isCollapsed ? <PanelLeft className="h-4 w-4" /> : <PanelLeftClose className="h-4 w-4" />}
          </Button>
          {!isCollapsed && <ThemeToggle />}
        </div>
        {isCollapsed && <ThemeToggle />}
        <SidebarRail />
      </SidebarFooter>
    </Sidebar>
  );
}

export function HistoryPage() {
  const [scans, setScans] = useState<Scan[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedScan, setSelectedScan] = useState<Scan | null>(null);

  useEffect(() => {
    loadHistory();
  }, []);

  const loadHistory = async () => {
    setLoading(true);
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

  return (
    <div className="flex min-h-screen">
      <AppSidebar />
      <main className="flex-1 min-h-screen">
        <header className="flex items-center justify-between px-6 py-4 border-b bg-card/50 backdrop-blur-sm">
          <div className="flex items-center gap-4">
            <Link href="/">
              <Button variant="ghost" size="icon">
                <RefreshCw className="h-4 w-4" />
              </Button>
            </Link>
            <div>
              <h1 className="text-xl font-bold tracking-tight">Scan History</h1>
              <p className="text-xs text-muted-foreground">View all your past scans</p>
            </div>
          </div>
          <Button variant="outline" size="icon" onClick={loadHistory}>
            <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
          </Button>
        </header>
        <div className="p-6">
          <Card>
            <CardHeader>
              <CardTitle>All Scans</CardTitle>
            </CardHeader>
            <CardContent>
              {loading ? (
                <p className="text-muted-foreground">Loading...</p>
              ) : scans.length === 0 ? (
                <p className="text-muted-foreground">No scans yet. Go back to the dashboard to start scanning.</p>
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Target</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Started</TableHead>
                      <TableHead>Completed</TableHead>
                      <TableHead>Results</TableHead>
                      <TableHead className="text-right">Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scans.map((scan) => (
                      <TableRow key={scan.id}>
                        <TableCell className="font-medium">{scan.target}</TableCell>
                        <TableCell>
                          <Badge variant="secondary">{getScanTypeLabel(scan.type)}</Badge>
                        </TableCell>
                        <TableCell>{formatDate(scan.startedAt)}</TableCell>
                        <TableCell>{scan.completedAt ? formatDate(scan.completedAt) : "-"}</TableCell>
                        <TableCell>{scan.results.length}</TableCell>
                        <TableCell className="text-right">
                          <div className="flex justify-end gap-2">
                            <Dialog>
                              <DialogTrigger asChild>
                                <Button variant="outline" size="icon" onClick={() => handleView(scan.id)}>
                                  <Eye className="h-4 w-4" />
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
                            <Button variant="outline" size="icon" onClick={() => handleDelete(scan.id)}>
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </CardContent>
          </Card>
        </div>
      </main>
    </div>
  );
}
