# Storm Frontend

Next.js 16.2.3 + shadcn/ui + TailwindCSS 4

## Commands

```bash
cd front
npm run dev    # Development server (port 3000)
npm run build  # Production build
npm run lint   # ESLint
```

## shadcn Components

All UI components are in `@/components/ui/` and installed via:

```bash
npx shadcn@latest add <component> --yes
```

Currently installed:
- button, card, input, textarea, tabs, table, badge, alert, dialog, progress, skeleton

## Design Rules

- **Only shadcn components** - No custom styled divs; use existing components
- **globals.css is untouched** - Do not modify; theme is pre-configured
- **Use semantic tokens** - bg-background, text-foreground, not raw colors
- **Spacing** - Use `gap-*`, not `space-x-*` / `space-y-*`
- **Icons** - Use `lucide-react` from `lucide-react` package

## API Integration

API base: `http://localhost:8080/api`

Frontend API client is in `lib/api.ts`. All scan types implemented:
- Port Scan, Host Discovery, Fingerprint, Directory Fuzz, Full Recon

## File Structure

```
front/
├── app/
│   ├── page.tsx       # Main dashboard
│   └── layout.tsx     # Root layout with fonts
├── components/
│   ├── dashboard.tsx # Dashboard layout
│   ├── scan-history.tsx
│   ├── scan-forms/   # Form components for each scan type
│   └── results/      # Result display components
└── lib/
    ├── api.ts         # API client
    └── utils.ts       # cn() utility
```

## Next.js 16.2.3

This version has breaking changes. Read `node_modules/next/dist/docs/` before writing code.
