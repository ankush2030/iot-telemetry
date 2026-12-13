import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { PageQuery, PageResponse } from '../../../core/models/page.model';
import {
  AssetType,
  AssetTypeCreateRequest,
  AssetTypeDataPoint,
  AssetTypeDataPointCreateRequest,
  AssetTypeDataPointUpdateRequest,
  AssetTypeUpdateRequest,
} from './asset-type.models';

@Injectable({ providedIn: 'root' })
export class AssetTypesApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/catalog/asset-types`;

  list(query: PageQuery = {}): Observable<PageResponse<AssetType>> {
    let params = new HttpParams();
    if (query.page !== undefined) {
      params = params.set('page', query.page);
    }
    if (query.size !== undefined) {
      params = params.set('size', query.size);
    }
    if (query.sort) {
      params = params.set('sort', query.sort);
    }
    return this.http.get<PageResponse<AssetType>>(this.baseUrl, { params });
  }

  get(id: number): Observable<AssetType> {
    return this.http.get<AssetType>(`${this.baseUrl}/${id}`);
  }

  create(body: AssetTypeCreateRequest): Observable<AssetType> {
    return this.http.post<AssetType>(this.baseUrl, body);
  }

  update(id: number, body: AssetTypeUpdateRequest): Observable<AssetType> {
    return this.http.put<AssetType>(`${this.baseUrl}/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  listDataPoints(assetTypeId: number): Observable<AssetTypeDataPoint[]> {
    return this.http.get<AssetTypeDataPoint[]>(
      `${this.baseUrl}/${assetTypeId}/data-points`,
    );
  }

  addDataPoint(
    assetTypeId: number,
    body: AssetTypeDataPointCreateRequest,
  ): Observable<AssetTypeDataPoint> {
    return this.http.post<AssetTypeDataPoint>(
      `${this.baseUrl}/${assetTypeId}/data-points`,
      body,
    );
  }

  updateDataPoint(
    assetTypeId: number,
    dataPointId: number,
    body: AssetTypeDataPointUpdateRequest,
  ): Observable<AssetTypeDataPoint> {
    return this.http.put<AssetTypeDataPoint>(
      `${this.baseUrl}/${assetTypeId}/data-points/${dataPointId}`,
      body,
    );
  }

  removeDataPoint(assetTypeId: number, dataPointId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl}/${assetTypeId}/data-points/${dataPointId}`,
    );
  }
}
