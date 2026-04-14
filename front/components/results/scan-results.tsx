"use client";

import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { type ScanResult } from "@/lib/api";
import { RiskBadge } from "./risk-badge";

export function ScanResults({ results }: { results: ScanResult[] }) {
  if (results.length === 0) {
    return (
      <p className="text-sm text-muted-foreground py-4 text-center">
        No results yet
      </p>
    );
  }

  return (
    <div className="overflow-auto min-w-full">
      <Table>
        <TableHeader className="sticky top-0 bg-background z-10">
          <TableRow>
            <TableHead>Host</TableHead>
            <TableHead>Port</TableHead>
            <TableHead>Service</TableHead>
            <TableHead>Software</TableHead>
            <TableHead>Version</TableHead>
            <TableHead>Banner</TableHead>
            <TableHead>Path/Metadata</TableHead>
            <TableHead>Risk</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {results.map((result) => (
            <TableRow key={result.id}>
              <TableCell className="font-medium">{result.host}</TableCell>
              <TableCell className="w-20">{result.port || "-"}</TableCell>
              <TableCell className="w-28">{result.service || "-"}</TableCell>
              <TableCell className="w-28">{result.software || "-"}</TableCell>
              <TableCell className="w-24">{result.version || "-"}</TableCell>
              <TableCell className="w-20">{result.banner || "-"}</TableCell>
              <TableCell className="min-w-[200px] max-w-[400px] truncate" title={result.metadata || undefined}>
                {result.metadata || "-"}
              </TableCell>
              <TableCell>
                <RiskBadge risk={result.risk} />
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
