"use client";

import { Badge } from "@/components/ui/badge";

const riskConfig: Record<string, { variant: "destructive" | "secondary" | "outline" | "default"; label: string }> = {
  CRITICAL: { variant: "destructive", label: "Critical" },
  HIGH: { variant: "destructive", label: "High" },
  MEDIUM: { variant: "secondary", label: "Medium" },
  LOW: { variant: "outline", label: "Low" },
  OK: { variant: "default", label: "OK" },
  UNKNOWN: { variant: "outline", label: "Unknown" },
};

export function RiskBadge({ risk }: { risk: string }) {
  const config = riskConfig[risk] || { variant: "outline", label: risk };
  return <Badge variant={config.variant}>{config.label}</Badge>;
}
