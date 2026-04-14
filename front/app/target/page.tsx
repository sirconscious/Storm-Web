"use client";

import { AppSidebar } from "@/components/dashboard";
import { TargetScan } from "@/components/target-scan";

export default function TargetPage() {
  return (
    <div className="flex min-h-screen">
      <AppSidebar activeValue="target-scan" setActiveValue={() => {}} />
      <main className="flex-1 min-h-screen">
        <header className="flex items-center justify-between w-full px-4 sm:px-6 py-4 border-b bg-card/50 backdrop-blur-sm">
          <div>
            <h1 className="text-lg sm:text-xl font-bold tracking-tight">Target Scan</h1>
            <p className="text-xs text-muted-foreground">Set a target and run individual scans</p>
          </div>
        </header>
        <div className="p-4 sm:p-6">
          <TargetScan />
        </div>
      </main>
    </div>
  );
}
