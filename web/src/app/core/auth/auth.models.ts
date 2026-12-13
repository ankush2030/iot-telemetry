export type UserType = 'PLATFORM' | 'ORG';

export type UserStatus = 'ACTIVE' | 'DISABLED';

export type PermissionCode =
  | 'PLATFORM_ADMIN'
  | 'USERS_READ'
  | 'USERS_MANAGE'
  | 'ROLES_READ'
  | 'ROLES_MANAGE'
  | 'ASSETS_READ'
  | 'ASSETS_WRITE'
  | 'DEVICE_CREDENTIALS_MANAGE'
  | 'TELEMETRY_READ'
  | 'DASHBOARD_VIEW'
  | 'ALERT_RULES_READ'
  | 'ALERT_RULES_WRITE'
  | 'ALERTS_ACK';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  mustChangePassword: boolean;
}

export interface CurrentUser {
  id: number;
  email: string;
  fullName: string;
  userType: UserType;
  orgId: number | null;
  status: UserStatus;
  mustChangePassword: boolean;
  lastLoginAt: string | null;
  authorities: string[];
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface JwtClaims {
  sub?: string;
  exp?: number;
  email?: string;
  user_type?: UserType;
  org_id?: number;
  authorities?: string[];
}
