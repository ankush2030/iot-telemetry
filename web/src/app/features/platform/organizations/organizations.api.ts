import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { PageQuery, PageResponse } from '../../../core/models/page.model';
import {
  OnboardOrganizationRequest,
  OnboardOrganizationResponse,
  OrgStatus,
  Organization,
  OrganizationStatusUpdateRequest,
  OrganizationUpdateRequest,
} from './organization.models';

@Injectable({ providedIn: 'root' })
export class OrganizationsApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/platform/organizations`;

  list(query: PageQuery = {}): Observable<PageResponse<Organization>> {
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
    return this.http.get<PageResponse<Organization>>(this.baseUrl, { params });
  }

  get(id: number): Observable<Organization> {
    return this.http.get<Organization>(`${this.baseUrl}/${id}`);
  }

  onboard(body: OnboardOrganizationRequest): Observable<OnboardOrganizationResponse> {
    return this.http.post<OnboardOrganizationResponse>(this.baseUrl, body);
  }

  update(id: number, body: OrganizationUpdateRequest): Observable<Organization> {
    return this.http.put<Organization>(`${this.baseUrl}/${id}`, body);
  }

  updateStatus(id: number, status: OrgStatus): Observable<Organization> {
    const body: OrganizationStatusUpdateRequest = { status };
    return this.http.patch<Organization>(`${this.baseUrl}/${id}/status`, body);
  }
}
