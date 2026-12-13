export type DataType = 'NUMBER' | 'BOOLEAN' | 'STRING' | 'ENUM';

export const DATA_TYPES: readonly DataType[] = [
  'NUMBER',
  'BOOLEAN',
  'STRING',
  'ENUM',
];

export const CATALOG_KEY_PATTERN = /^[a-z][a-z0-9_]{1,49}$/;

export interface DataPoint {
  id: number;
  key: string;
  name: string;
  description: string | null;
  dataType: DataType;
  createdAt: string;
  updatedAt: string;
}

export interface DataPointCreateRequest {
  key: string;
  name: string;
  description: string | null;
  dataType: DataType;
}

export interface DataPointUpdateRequest {
  name: string;
  description: string | null;
  dataType: DataType;
}
