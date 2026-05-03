import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth.service';
import { DataTableComponent, TableColumn } from '../shared/data-table/data-table.component';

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
  imports: [CommonModule, DataTableComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  
  stats: Stats | null = null;
  user: any = null;
  isAdmin = false;
  
  displayActivity: any[] = [];

  activityColumns: TableColumn[] = [
    { key: 'detail', label: 'Action Detail' },
    { key: 'date', label: 'Date/Time' },
    { key: 'type', label: 'Type' },
    { key: 'status', label: 'Status' }
  ];

  activityRenderers: Record<string, (val: any) => string> = {
    date: (v: string) => `<span class="text-gray-500 text-xs">${new Date(v).toLocaleString('en-IN', { timeStyle: 'short', dateStyle: 'short' })}</span>`,
    type: (v: string) => `<span class="px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider bg-gray-100">${v}</span>`,
    status: (v: string) => `<span class="px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider ${v === 'SUCCESS' ? 'bg-green-50 text-green-600' : 'bg-blue-50 text-blue-600'}">${v}</span>`
  };

  roles = [
    { name: 'Admins', desc: 'Full System Access', count: 0, color: 'bg-black', iconColor: 'white', textColor: 'text-black', icon: 'M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z' },
    { name: 'Moderators', desc: 'Content Review', count: 0, color: 'bg-blue-50', iconColor: '#2563eb', textColor: 'text-blue-600', icon: 'M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z' },
    { name: 'Standard Users', desc: 'Public Access', count: 0, color: 'bg-purple-50', iconColor: '#7c3aed', textColor: 'text-purple-600', icon: 'M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z' },
  ];

  ngOnInit() {
    this.authService.user$.subscribe(u => {
      this.user = u;
      this.isAdmin = u?.role === 'ADMIN';
      
      if (this.isAdmin) {
        this.fetchAdminStats();
      } else {
        this.fetchUserStats();
      }
    });
  }

  fetchAdminStats() {
    this.http.get<Stats>(`${environment.apiUrl}/admin/stats`).subscribe({
      next: (res) => {
        this.stats = res;
        this.updateRoles(res);
      },
      error: (err) => console.error('Failed to fetch admin stats', err)
    });

    this.http.get<any[]>(`${environment.apiUrl}/admin/audit-logs`).subscribe({
      next: (logs) => {
        // Map real audit logs to display format (take top 4)
        this.displayActivity = logs.slice(0, 4).map(log => ({
          detail: log.action + ' on ' + log.resourceType,
          date: log.timestamp || log.createdAt,
          type: 'SYSTEM LOG',
          status: log.status.toUpperCase()
        }));
      }
    });
  }

  fetchUserStats() {
    this.http.get<Stats>(`${environment.apiUrl}/user/stats`).subscribe({
      next: (res) => {
        this.stats = res;
        this.updateRoles(res);
      },
      error: (err) => console.error('Failed to fetch user stats', err)
    });

    this.http.get<any[]>(`${environment.apiUrl}/user/activity`).subscribe({
      next: (activity) => {
        this.displayActivity = activity;
      },
      error: (err) => console.error('Failed to fetch user activity', err)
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
    // Mock capacity calculation: say max capacity is 2500 per day.
    const pct = Math.min(Math.round((total / 2500) * 100), 100);
    return pct || 0;
  }
}

