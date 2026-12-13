import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PageQuery, PageResponse } from '../../../core/models/page.model';
import { environment } from '../../../../environments/environment';
import {
  DataPoint,
  DataPointCreateRequest,
  DataPointUpdateRequest,
} from './data-point.models';

@Injectable({ providedIn: 'root' })
export class DataPointsApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/catalog/data-points`;

  list(query: PageQuery = {}): Observable<PageResponse<DataPoint>> {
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
    return this.http.get<PageResponse<DataPoint>>(this.baseUrl, { params });
  }

  get(id: number): Observable<DataPoint> {
    return this.http.get<DataPoint>(`${this.baseUrl}/${id}`);
  }

  create(body: DataPointCreateRequest): Observable<DataPoint> {
    return this.http.post<DataPoint>(this.baseUrl, body);
  }

  update(id: number, body: DataPointUpdateRequest): Observable<DataPoint> {
    return this.http.put<DataPoint>(`${this.baseUrl}/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
