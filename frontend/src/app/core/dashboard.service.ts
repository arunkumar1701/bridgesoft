import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface DashboardWidget {
  id: string;
  type: string;       // e.g. 'stat', 'chart', 'activity'
  title: string;
  config?: Record<string, any>;
}

export interface UserDashboard {
  id: string;
  name: string;
  description: string;
  widgetConfig: string; // JSON string of DashboardWidget[]
  sortOrder: number;
  createdAt: string;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private http = inject(HttpClient);
  private apiUrl = `${environment.apiUrl}/user/dashboards`;

  private dashboardsSubject = new BehaviorSubject<UserDashboard[]>([]);
  dashboards$ = this.dashboardsSubject.asObservable();

  loadAll(): Observable<UserDashboard[]> {
    return this.http.get<UserDashboard[]>(this.apiUrl).pipe(
      tap(ds => this.dashboardsSubject.next(ds))
    );
  }

  get(id: string): Observable<UserDashboard> {
    return this.http.get<UserDashboard>(`${this.apiUrl}/${id}`);
  }

  create(name: string, description = '', widgetConfig: DashboardWidget[] = []): Observable<UserDashboard> {
    return this.http.post<UserDashboard>(this.apiUrl, {
      name, description, widgetConfig: JSON.stringify(widgetConfig)
    }).pipe(tap(() => this.loadAll().subscribe()));
  }

  update(id: string, patch: Partial<{ name: string; description: string; widgetConfig: DashboardWidget[] }>): Observable<UserDashboard> {
    const body: any = { ...patch };
    if (patch.widgetConfig) body.widgetConfig = JSON.stringify(patch.widgetConfig);
    return this.http.put<UserDashboard>(`${this.apiUrl}/${id}`, body)
      .pipe(tap(() => this.loadAll().subscribe()));
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`)
      .pipe(tap(() => this.loadAll().subscribe()));
  }

  reorder(orderedIds: string[]): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/reorder`, { order: orderedIds })
      .pipe(tap(() => this.loadAll().subscribe()));
  }

  parseWidgets(dashboard: UserDashboard): DashboardWidget[] {
    try {
      return JSON.parse(dashboard.widgetConfig || '[]');
    } catch {
      return [];
    }
  }
}
