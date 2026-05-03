import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap, of, catchError } from 'rxjs';
import { environment } from '../../environments/environment';
import { WidgetPlacement, WidgetRegistryService, WidgetSize } from '../shared/widget-registry/widget-registry.service';
import { AuthService } from './auth.service';

export interface DashboardLayout {
  id?: string;
  widgets: WidgetPlacement[];
  updatedAt?: string;
}

export interface DashboardWidget {
  id: string;
  type: string;
  title: string;
  config?: Record<string, any>;
}

export interface UserDashboard {
  id: string;
  name: string;
  description: string;
  widgetConfig: string;
  sortOrder: number;
  createdAt: string;
  updatedAt: string;
}

const LAYOUT_KEY = 'dashboard_layout';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  private registry = inject(WidgetRegistryService);
  private apiUrl = `${environment.apiUrl}/user/dashboards`;

  private layoutSubject = new BehaviorSubject<DashboardLayout>({ widgets: [] });
  layout$ = this.layoutSubject.asObservable();

  private dashboardsSubject = new BehaviorSubject<UserDashboard[]>([]);
  dashboards$ = this.dashboardsSubject.asObservable();

  /** Initialize dashboard — load from local storage first for instant UX, then sync backend */
  init(): void {
    const cached = localStorage.getItem(LAYOUT_KEY);
    if (cached) {
      try { this.layoutSubject.next(JSON.parse(cached)); } catch {}
    } else {
      this.resetToDefault();
    }
    this.loadAll().subscribe();
  }

  loadAll(): Observable<UserDashboard[]> {
    return this.http.get<UserDashboard[]>(this.apiUrl).pipe(
      tap(ds => {
        this.dashboardsSubject.next(ds);
        // Use first dashboard as the active layout if no local version
        if (ds.length > 0 && !localStorage.getItem(LAYOUT_KEY)) {
          try {
            const layout: DashboardLayout = {
              id: ds[0].id,
              widgets: JSON.parse(ds[0].widgetConfig || '[]'),
              updatedAt: ds[0].updatedAt,
            };
            this.layoutSubject.next(layout);
            localStorage.setItem(LAYOUT_KEY, JSON.stringify(layout));
          } catch {}
        }
      }),
      catchError(() => of([]))
    );
  }

  get(id: string): Observable<UserDashboard> {
    return this.http.get<UserDashboard>(`${this.apiUrl}/${id}`);
  }

  saveLayout(widgets: WidgetPlacement[]): void {
    const current = this.layoutSubject.value;
    const newLayout: DashboardLayout = { ...current, widgets };
    // Optimistic update
    this.layoutSubject.next(newLayout);
    localStorage.setItem(LAYOUT_KEY, JSON.stringify(newLayout));

    // Persist to backend
    if (current.id) {
      this.http.put(`${this.apiUrl}/${current.id}`, {
        widgetConfig: JSON.stringify(widgets)
      }).subscribe({
        error: (err) => console.error('Failed to save layout', err)
      });
    } else {
      this.http.post<UserDashboard>(this.apiUrl, {
        name: 'My Dashboard',
        description: 'Default customizable dashboard',
        widgetConfig: JSON.stringify(widgets)
      }).subscribe({
        next: (created) => {
          const saved = { ...newLayout, id: created.id };
          this.layoutSubject.next(saved);
          localStorage.setItem(LAYOUT_KEY, JSON.stringify(saved));
          this.loadAll().subscribe();
        },
        error: (err) => console.error('Failed to create layout', err)
      });
    }
  }

  resetToDefault(): void {
    const role = this.authService.getRole() ?? 'USER';
    const widgets = this.registry.getDefaultLayout(role);
    const layout: DashboardLayout = { widgets };
    this.layoutSubject.next(layout);
    localStorage.removeItem(LAYOUT_KEY);
    // Also save to backend
    this.saveLayout(widgets);
  }

  updateWidgetSize(widgetId: string, size: WidgetSize): void {
    const current = [...this.layoutSubject.value.widgets];
    const idx = current.findIndex(w => w.widgetId === widgetId);
    if (idx !== -1) {
      current[idx] = { ...current[idx], size };
      this.saveLayout(current);
    }
  }

  toggleWidgetVisibility(widgetId: string): void {
    const current = [...this.layoutSubject.value.widgets];
    const idx = current.findIndex(w => w.widgetId === widgetId);
    if (idx !== -1) {
      current[idx] = { ...current[idx], visible: !current[idx].visible };
      this.saveLayout(current);
    }
  }

  addWidget(widgetId: string): void {
    const current = [...this.layoutSubject.value.widgets];
    if (current.find(w => w.widgetId === widgetId)) {
      // If hidden, make visible
      const idx = current.findIndex(w => w.widgetId === widgetId);
      current[idx] = { ...current[idx], visible: true };
    } else {
      const def = this.registry.getWidget(widgetId);
      current.push({
        widgetId,
        size: def?.defaultSize ?? 'medium',
        order: current.length,
        visible: true,
      });
    }
    this.saveLayout(current);
  }

  removeWidget(widgetId: string): void {
    const current = this.layoutSubject.value.widgets.filter(w => w.widgetId !== widgetId);
    this.saveLayout(current);
  }

  reorderWidgets(widgets: WidgetPlacement[]): void {
    const reindexed = widgets.map((w, i) => ({ ...w, order: i }));
    this.saveLayout(reindexed);
  }

  // ---- UserDashboard CRUD ----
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
    try { return JSON.parse(dashboard.widgetConfig || '[]'); } catch { return []; }
  }
}
