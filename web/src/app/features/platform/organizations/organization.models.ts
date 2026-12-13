export type OrgStatus = 'ACTIVE' | 'SUSPENDED';

export type OrgFeature = 'ASSETS' | 'TELEMETRY' | 'DASHBOARD' | 'ALERTING';

export const ORG_KEY_PATTERN = /^[a-z][a-z0-9_]{1,49}$/;

export interface OrgFeatureOption {
  value: OrgFeature;
  label: string;
  description: string;
}

export const ORG_FEATURE_OPTIONS: readonly OrgFeatureOption[] = [
  {
    value: 'ASSETS',
    label: 'Assets & devices',
    description: 'Manage assets, device metadata, and device credentials.',
  },
  {
    value: 'TELEMETRY',
    label: 'Telemetry ingestion',
    description: 'Ingest and query time-series telemetry from connected devices.',
  },
  {
    value: 'DASHBOARD',
    label: 'Dashboards',
    description: 'View operational dashboards and live device widgets.',
  },
  {
    value: 'ALERTING',
    label: 'Alerting & rules',
    description: 'Configure threshold alert rules and acknowledge triggered alerts.',
  },
];

export interface Organization {
  id: number;
  key: string;
  name: string;
  status: OrgStatus;
  deviceLimit: number;
  alertRuleLimit: number;
  entitlements: OrgFeature[];
  userCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface OnboardOrganizationRequest {
  key: string;
  name: string;
  deviceLimit: number;
  alertRuleLimit: number;
  entitlements: OrgFeature[];
  admin: {
    email: string;
    fullName: string;
    temporaryPassword: string;
  };
}

export interface OnboardOrganizationResponse {
  organization: Organization;
  admin: {
    id: number;
    email: string;
    fullName: string;
    mustChangePassword: boolean;
  };
}

export interface OrganizationUpdateRequest {
  name: string;
  deviceLimit: number;
  alertRuleLimit: number;
  entitlements: OrgFeature[];
}

export interface OrganizationStatusUpdateRequest {
  status: OrgStatus;
}
