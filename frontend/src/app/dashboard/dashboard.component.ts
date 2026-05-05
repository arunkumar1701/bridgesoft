import {
  Component, inject, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Subscription } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth.service';
import { DashboardService } from '../core/dashboard.service';
import { WidgetRegistryService, WidgetPlacement, WidgetConfig, SIZE_COL_SPAN } from '../shared/widget-registry/widget-registry.service';
import { WidgetShellComponent } from '../shared/widget-shell/widget-shell.component';
import { WidgetLibraryComponent } from '../shared/widget-library/widget-library.component';
import { DataTableComponent, TableColumn } from '../shared/data-table/data-table.component';

// Concrete widgets
import {
  WelcomeWidgetComponent,
  QuickActionsWidgetComponent,
  NotificationsWidgetComponent,
  SystemHealthWidgetComponent,
} from '../shared/widgets/widget-components';

interface Stats {
  totalUsers: number;
  activeUsers: number;
  newUsersLast7Days: number;
  newUsersLast30Days: number;
  roleDistribution: Record<string, number>;
  systemHealth: string;
  apiUsage: Record<string, number>;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule, DataTableComponent, WidgetShellComponent,
    WidgetLibraryComponent, WelcomeWidgetComponent,
    QuickActionsWidgetComponent, NotificationsWidgetComponent,
    SystemHealthWidgetComponent,
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit, OnDestroy {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  private dashboardSvc = inject(DashboardService);
  private registry = inject(WidgetRegistryService);
  private cdr = inject(ChangeDetectorRef);

  stats: Stats | null = null;
  user: any = null;
  isAdmin = false;

  displayActivity: any[] = [];
  roles: any[] = [];

  // --- Dashboard builder state ---
  editMode = false;
  showLibrary = false;
  pendingWidgets: WidgetPlacement[] = [];   // staging area while in edit mode
  savedWidgets: WidgetPlacement[] = [];     // last saved state for cancel
  availableWidgets: WidgetConfig[] = [];

  draggingIndex: number | null = null;
  dragOverIndex: number | null = null;

  saving = false;
  saved = false;

  private subs = new Subscription();

  activityColumns: TableColumn[] = [
    { key: 'detail', label: 'Action' },
    { key: 'type',   label: 'User / Source' },
    { key: 'date',   label: 'Time (IST)' },
    { key: 'status', label: 'Status' }
  ];

  activityRenderers: Record<string, (val: any) => string> = {
    date: (v: string) => `<span class="text-gray-500 text-xs">${new Date(v).toLocaleString('en-IN', { timeStyle: 'short', dateStyle: 'short' })}</span>`,
    type: (v: string) => `<span class="px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider bg-gray-100">${v}</span>`,
    status: (v: string) => `<span class="px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider ${v === 'SUCCESS' ? 'bg-green-50 text-green-600' : 'bg-blue-50 text-blue-600'}">${v}</span>`
  };

  defaultRoles = [
    { name: 'Admins', desc: 'Full System Access', count: 0, color: 'bg-black', iconColor: 'white', textColor: 'text-black', icon: 'M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z' },
    { name: 'Moderators', desc: 'Content Review', count: 0, color: 'bg-blue-50', iconColor: '#2563eb', textColor: 'text-blue-600', icon: 'M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z' },
    { name: 'Standard Users', desc: 'Public Access', count: 0, color: 'bg-purple-50', iconColor: '#7c3aed', textColor: 'text-purple-600', icon: 'M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z' },
  ];

  ngOnInit() {
    this.roles = [...this.defaultRoles];

    this.subs.add(
      this.authService.user$.subscribe(u => {
        this.user = u;
        this.isAdmin = u?.role === 'ADMIN';
        this.availableWidgets = this.registry.getAvailableWidgets(u?.role ?? 'USER');
        if (this.isAdmin) this.fetchAdminStats();
        else this.fetchUserStats();
        this.cdr.markForCheck();
      })
    );

    this.subs.add(
      this.dashboardSvc.layout$.subscribe(layout => {
        if (!this.editMode) {
          this.pendingWidgets = [...layout.widgets].sort((a, b) => a.order - b.order);
        }
        this.cdr.markForCheck();
      })
    );

    this.dashboardSvc.init();
  }

  ngOnDestroy() { this.subs.unsubscribe(); }

  // ---- Visible widgets for the grid ----
  get visibleWidgets(): WidgetPlacement[] {
    return (this.editMode ? this.pendingWidgets : this.pendingWidgets)
      .filter(w => this.editMode || w.visible);
  }

  get activeWidgetIds(): string[] {
    return this.visibleWidgets.map(w => w.widgetId);
  }

  getColSpan(w: WidgetPlacement): string {
    return SIZE_COL_SPAN[w.size] ?? 'col-span-2';
  }

  getWidgetMeta(widgetId: string): WidgetConfig | undefined {
    return this.registry.getWidget(widgetId);
  }

  // ---- Edit mode ----
  toggleEditMode() {
    if (!this.editMode) {
      this.savedWidgets = JSON.parse(JSON.stringify(this.pendingWidgets));
      this.editMode = true;
    }
  }

  cancelEdit() {
    this.pendingWidgets = JSON.parse(JSON.stringify(this.savedWidgets));
    this.editMode = false;
    this.showLibrary = false;
  }

  saveLayout() {
    this.saving = true;
    this.dashboardSvc.saveLayout(this.pendingWidgets);
    setTimeout(() => {
      this.saving = false;
      this.saved = true;
      this.editMode = false;
      this.showLibrary = false;
      setTimeout(() => { this.saved = false; this.cdr.markForCheck(); }, 2000);
      this.cdr.markForCheck();
    }, 600);
  }

  resetToDefault() {
    if (confirm('Reset dashboard to default layout? This cannot be undone.')) {
      this.dashboardSvc.resetToDefault();
      this.editMode = false;
      this.showLibrary = false;
    }
  }

  // ---- Widget management ----
  addWidget(widgetId: string) {
    const existing = this.pendingWidgets.find(w => w.widgetId === widgetId);
    if (existing) {
      existing.visible = true;
    } else {
      const def = this.registry.getWidget(widgetId);
      this.pendingWidgets.push({
        widgetId,
        size: def?.defaultSize ?? 'medium',
        order: this.pendingWidgets.length,
        visible: true,
      });
    }
    this.showLibrary = false;
    this.cdr.markForCheck();
  }

  removeWidget(widgetId: string) {
    this.pendingWidgets = this.pendingWidgets.filter(w => w.widgetId !== widgetId);
    this.cdr.markForCheck();
  }

  changeSize(widgetId: string, size: any) {
    const w = this.pendingWidgets.find(p => p.widgetId === widgetId);
    if (w) { w.size = size; this.cdr.markForCheck(); }
  }

  // ---- Drag & Drop (CSS Grid) ----
  onDragStart(event: DragEvent, index: number) {
    if (!this.editMode) return;
    this.draggingIndex = index;
    event.dataTransfer!.effectAllowed = 'move';
    event.dataTransfer!.setData('text/plain', String(index));
    this.cdr.markForCheck();
  }

  onDragEnter(event: DragEvent, index: number) {
    event.preventDefault();
    this.dragOverIndex = index;
    this.cdr.markForCheck();
  }

  onDragOver(event: DragEvent) {
    event.preventDefault();
    event.dataTransfer!.dropEffect = 'move';
  }

  onDrop(event: DragEvent, toIndex: number) {
    event.preventDefault();
    const fromIndex = this.draggingIndex;
    if (fromIndex === null || fromIndex === toIndex) { this.resetDrag(); return; }
    const arr = [...this.pendingWidgets];
    const [moved] = arr.splice(fromIndex, 1);
    arr.splice(toIndex, 0, moved);
    this.pendingWidgets = arr.map((w, i) => ({ ...w, order: i }));
    this.resetDrag();
  }

  onDragEnd() { this.resetDrag(); }

  private resetDrag() {
    this.draggingIndex = null;
    this.dragOverIndex = null;
    this.cdr.markForCheck();
  }

  trackByWidgetId(_: number, w: WidgetPlacement) { return w.widgetId; }

  // ---- Data fetching ----
  fetchAdminStats() {
    this.http.get<Stats>(`${environment.apiUrl}/admin/stats`).subscribe({
      next: (res) => { this.stats = res; this.updateRoles(res); this.cdr.markForCheck(); },
      error: () => {}
    });
    this.http.get<any[]>(`${environment.apiUrl}/admin/audit-logs`).subscribe({
      next: (logs) => {
        this.displayActivity = logs.slice(0, 5).map(log => ({
          detail: (log.action || 'ACTION') + ' on ' + (log.resourceType || 'SYSTEM'),
          date: log.createdAt || log.timestamp,
          type: log.userEmail ? log.userEmail : 'SYSTEM LOG',
          status: (log.status || 'UNKNOWN').toUpperCase()
        }));
        this.cdr.markForCheck();
      },
      error: () => {}
    });
  }

  fetchUserStats() {
    this.http.get<Stats>(`${environment.apiUrl}/user/stats`).subscribe({
      next: (res) => { this.stats = res; this.updateRoles(res); this.cdr.markForCheck(); },
      error: () => {}
    });
    this.http.get<any[]>(`${environment.apiUrl}/user/activity`).subscribe({
      next: (activity) => { this.displayActivity = activity; this.cdr.markForCheck(); },
      error: () => {}
    });
  }

  updateRoles(res: Stats) {
    if (res.roleDistribution) {
      this.roles[0].count = Number(res.roleDistribution['ADMIN'] || 0);
      this.roles[1].count = Number(res.roleDistribution['MODERATOR'] || 0);
      this.roles[2].count = Number(res.roleDistribution['USER'] || 0);
    }
  }

  getTotalApiRequests(): number {
    if (!this.stats?.apiUsage) return 0;
    return Object.values(this.stats.apiUsage).reduce((a, b) => a + b, 0);
  }

  getApiLoadPercentage(): number {
    const total = this.getTotalApiRequests();
    if (total === 0) return 0;
    return Math.min(Math.round((total / 2500) * 100), 100) || 0;
  }
}
