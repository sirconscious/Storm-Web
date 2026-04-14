"use client";

import * as React from "react";
import { useState } from "react";
import Link from "next/link";
import { Sidebar, SidebarContent, SidebarFooter, SidebarGroup, SidebarGroupContent, SidebarGroupLabel, SidebarHeader, SidebarMenu, SidebarMenuButton, SidebarMenuItem, SidebarRail, useSidebar } from "@/components/ui/sidebar";
import { Button } from "@/components/ui/button";
import { ThemeToggle } from "@/components/theme-toggle";
import { PortScanForm } from "@/components/scan-forms/port-scan-form";
import { HostDiscoveryForm } from "@/components/scan-forms/host-discovery-form";
import { FingerprintForm } from "@/components/scan-forms/fingerprint-form";
import { FuzzForm } from "@/components/scan-forms/fuzz-form";
import { ReconForm } from "@/components/scan-forms/recon-form";
import { ScanHistory } from "@/components/scan-history";
import { Activity, Network, Fingerprint, Search, Rocket, History, PanelLeftClose, PanelLeft, Target } from "lucide-react";

const scanNavItems = [
  { title: "Port Scan", value: "port-scan", icon: Network, component: PortScanForm },
  { title: "Host Discovery", value: "host-discovery", icon: Activity, component: HostDiscoveryForm },
  { title: "Fingerprint", value: "fingerprint", icon: Fingerprint, component: FingerprintForm },
  { title: "Directory Fuzz", value: "fuzz", icon: Search, component: FuzzForm },
  { title: "Full Recon", value: "recon", icon: Rocket, component: ReconForm },
];

export function AppSidebar({ activeValue, setActiveValue }: { activeValue: string; setActiveValue: (v: string) => void }) {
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
          <SidebarGroupContent>
            <SidebarMenu>
              <SidebarMenuItem>
                <SidebarMenuButton asChild>
                  <Link href="/target" className="w-full flex items-center gap-2">
                    <Target className="h-4 w-4 shrink-0" />
                    {!isCollapsed && <span>Target Scan</span>}
                  </Link>
                </SidebarMenuButton>
              </SidebarMenuItem>
            </SidebarMenu>
          </SidebarGroupContent>
        </SidebarGroup>
        <SidebarGroup>
          {!isCollapsed && <SidebarGroupLabel>Scan Tools</SidebarGroupLabel>}
          <SidebarGroupContent>
            <SidebarMenu>
              {scanNavItems.map((item) => (
                <SidebarMenuItem key={item.value}>
                  <SidebarMenuButton asChild isActive={activeValue === item.value}>
                    <button className="w-full flex items-center gap-2" onClick={() => setActiveValue(item.value)}>
                      <item.icon className="h-4 w-4 shrink-0" />
                      {!isCollapsed && <span>{item.title}</span>}
                    </button>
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
                    <History className="h-4 w-4 shrink-0" />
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

export function Dashboard() {
  const [activeValue, setActiveValue] = useState(scanNavItems[0].value);
  const [refreshTrigger, setRefreshTrigger] = useState(0);

  const handleScanComplete = () => {
    setRefreshTrigger((prev) => prev + 1);
  };

  const ActiveComponent = scanNavItems.find((item) => item.value === activeValue)?.component || PortScanForm;

  return (
    <div className="flex min-h-screen">
      <AppSidebar activeValue={activeValue} setActiveValue={setActiveValue} />
      <main className="flex-1 min-h-screen">
        <header className="flex items-center justify-between w-full px-6 py-4 border-b bg-card/50 backdrop-blur-sm">
          <div className="flex items-center gap-4">
            <div>
              <h1 className="text-xl font-bold tracking-tight">Network Reconnaissance</h1>
              <p className="text-xs text-muted-foreground">Select a scan tool to begin</p>
            </div>
          </div>
        </header>
        <div className="p-6">
          <div className="grid gap-6 lg:grid-cols-2">
            <div>
              <div className="space-y-1 mb-4">
                <h2 className="text-2xl font-semibold tracking-tight">{scanNavItems.find((item) => item.value === activeValue)?.title}</h2>
                <p className="text-sm text-muted-foreground">Configure and launch your scan</p>
              </div>
              <ActiveComponent onScanComplete={handleScanComplete} />
            </div>
            <div>
              <div className="space-y-1 mb-4">
                <h2 className="text-2xl font-semibold tracking-tight">Recent Scans</h2>
                <p className="text-sm text-muted-foreground">View and manage past scans</p>
              </div>
              <ScanHistory refreshTrigger={refreshTrigger} />
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
