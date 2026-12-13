# PulseGrid Web UI

Angular + Angular Material (Material 3) frontend for the IoT Telemetry Platform.

## Running Locally

1. Start the Spring Boot backend (`platform/`) on `http://localhost:8080`.
2. Install dependencies and start the Angular dev server (PowerShell):

```powershell
Set-Location D:\iot-telemetry\web
npm install
npm start
```

3. Open `http://localhost:4200`. API requests to `/api/*` are proxied to `http://localhost:8080` via `proxy.conf.json` (`environment.apiBaseUrl = '/api/v1'`).

### Other Scripts

- `npm run build` — production build into `dist/web/`
- `npm test -- --watch=false` — run Vitest unit tests

## Folder Overview

```text
src/
  styles/
    _primitives.scss   Global classes (headings, texts, cards, accordions, forms, buttons, tables)
  styles.scss          Material 3 theme, light/dark overrides, semantic tokens
  app/
    core/
      auth/            AuthService (signals + JWT expiry timer), TokenStorage, JWT helpers, models
      http/            authInterceptor, errorInterceptor, RFC 7807 ProblemDetail + applyServerErrors
      guards/          authGuard, guestGuard, userTypeGuard, permissionGuard, passwordChangeGuard
      theme/           ThemeService (light | dark | system via documentElement.style.colorScheme)
      models/          PageResponse & PageQuery
    shared/
      components/
        brand/           Logo mark + product name + scope badge
        navbar/          Top toolbar with menu toggle, brand, theme toggle, user account menu
        data-table/      Reusable paged/sortable MatTable with loading, error, empty state, and row actions
        page-header/     Consistent title, muted description, and right-aligned actions
        confirm-dialog/  Confirmation modal for destructive/status actions
        empty-state/     Empty list / placeholder panel
        error-banner/    Inline RFC 7807 alert banner with optional retry
        theme-toggle/    Light / Dark / System switcher
        key-chip/        Monospace key badge
        status-chip/     Semantic status pill
      directives/      *appHasPermission
      pipes/           relativeTime
    layout/
      auth-layout/     Centered auth card + navbar
      shell-frame/     Shared responsive sidenav + navbar frame
      platform-shell/  Navigation for PLATFORM users
      org-shell/       Permission-filtered navigation for ORG users
    features/
      auth/            login, change-password
      platform/        organizations (list, onboard stepper, detail, feature picker), data-points, asset-types
      org/             home overview + lazy-loaded module skeletons (dashboard, telemetry, assets, alerts, users, roles)
      not-found/       404 fallback page
```

## UI & Architecture Conventions (Keep in Future Sessions)

- **Separate files per component**: Every `@Component` MUST use separate `.component.ts`, `.component.html`, and `.component.scss` files (`templateUrl` / `styleUrl`). Never put inline `template:` or `styles:` inside `.ts` files.
- **Reuse shared components**:
  - Use `<app-data-table>` for all tabular views instead of writing custom `mat-table` / `mat-paginator` / `mat-sort` markup per feature.
  - Use `<app-navbar>`, `<app-brand>`, `<app-page-header>`, `<app-empty-state>`, `<app-error-banner>`, `<app-confirm-dialog>`, `<app-key-chip>`, and `<app-status-chip>`.
- **Global primitive classes** (`src/styles/_primitives.scss`):
  - **Headings**: `.app-h1`, `.app-h2`, `.app-h3`
  - **Texts**: `.app-text-body`, `.app-text-muted`, `.app-text-caption`, `.app-text-error`, `.mono` / `.app-text-mono`, `.tabular-nums`
  - **Cards & Layout**: `.app-page`, `.app-card`, `.app-card-padded`, `.app-card-sub`, `.app-breadcrumb`, `.app-section-gap`
  - **Accordions**: `.app-accordion` on `mat-accordion`
  - **Forms & Inputs**: `.app-form-stack`, `.app-form-grid-2`, `.app-form-grid-3`, `.app-field-full`, `.app-form-actions`, `.app-form-actions--bordered`
  - **Buttons**: `.app-btn-submit`, `.app-btn-back`, `.app-btn-danger`, `.app-btn-danger-filled`
  - **Tables & Badges**: `.app-table-card`, `.app-table-scroll`, `.app-table`, `.app-type-badge`, `.app-chip-tag`
- **Theme tokens**: All colors live in `src/styles.scss` (`mat.theme` + `mat.theme-overrides` using `light-dark(...)` slate/blue palettes for both light and dark modes). Component SCSS must use `--mat-sys-*` or `--app-*` CSS variables only—zero hard-coded hex/rgb colors.
- **Default route & in-place updates**: `/` redirects to `/login`. After creating, editing, or deleting items in dialogs/detail pages, refresh data in place via the API rather than triggering jarring full-page redirects or reloads.
- **Multi-select pickers**: Provide a `Select all` checkbox with indeterminate state (see `FeatureEntitlementsPickerComponent`).
- **Responsive layout**: Verify views at `375px`, `768px`, and `1440px` (`BreakpointObserver` sidenav at `960px`, horizontal scroll inside `.app-table-card`, full-screen dialogs on `< 600px`).
