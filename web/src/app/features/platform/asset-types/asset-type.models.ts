import { DataType } from '../data-points/data-point.models';

export interface AssetType {
  id: number;
  key: string;
  name: string;
  description: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AssetTypeCreateRequest {
  key: string;
  name: string;
  description: string | null;
}

export interface AssetTypeUpdateRequest {
  name: string;
  description: string | null;
}

export interface AssetTypeDataPoint {
  id: number;
  assetTypeId: number;
  dataPointId: number;
  dataPointKey: string;
  dataPointName: string;
  dataType: DataType;
  unit: string | null;
  minValue: number | null;
  maxValue: number | null;
  allowedValues: string[] | null;
}

export interface AssetTypeDataPointCreateRequest {
  dataPointId: number;
  unit: string | null;
  minValue: number | null;
  maxValue: number | null;
  allowedValues: string[] | null;
}

export interface AssetTypeDataPointUpdateRequest {
  unit: string | null;
  minValue: number | null;
  maxValue: number | null;
  allowedValues: string[] | null;
}
