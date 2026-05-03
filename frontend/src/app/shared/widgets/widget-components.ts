import { Component, inject, Input, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-widget-welcome',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="bg-black rounded-[24px] p-6 md:p-8 text-white relative overflow-hidden group h-full min-h-[140px]">
      <div class="relative z-10">
        <p class="text-gray-400 text-xs font-bold uppercase tracking-widest mb-1">Dashboard Overview</p>
        <h2 class="text-2xl md:text-3xl font-bold">Hello {{ name }} 👋</h2>
        <p class="text-gray-400 text-sm mt-2">Welcome back. Your workspace is ready.</p>
      </div>
      <div class="absolute -right-16 -top-16 w-64 h-64 bg-blue-600/20 rounded-full blur-[80px] group-hover:bg-blue-500/30 transition-all duration-1000"></div>
      <div class="absolute -left-8 -bottom-8 w-48 h-48 bg-purple-600/10 rounded-full blur-[60px]"></div>
    </div>
  `
})
export class WelcomeWidgetComponent implements OnInit {
  private auth = inject(AuthService);
  name = '';
  ngOnInit() {
    this.auth.user$.subscribe(u => this.name = u?.email?.split('@')[0] ?? 'there');
  }
}

@Component({
  selector: 'app-widget-quick-actions',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="p-6 h-full">
      <p class="text-xs font-bold uppercase tracking-widest text-gray-400 mb-4">Quick Actions</p>
      <div class="grid grid-cols-2 gap-2">
        <a *ngFor="let a of actions" [href]="a.link"
          class="flex flex-col items-center gap-2 p-3 bg-gray-50 rounded-xl hover:bg-black hover:text-white transition-all group cursor-pointer text-gray-600">
          <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" [attr.d]="a.icon"/>
          </svg>
          <span class="text-[10px] font-bold uppercase tracking-wider text-center">{{ a.label }}</span>
        </a>
      </div>
    </div>
  `
})
export class QuickActionsWidgetComponent {
  actions = [
    { label: 'Profile', link: '/profile', icon: 'M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z' },
    { label: 'Vault', link: '/vault', icon: 'M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z' },
    { label: 'Dashboards', link: '/my-dashboards', icon: 'M9 17V7m0 10a2 2 0 01-2 2H5a2 2 0 01-2-2V7a2 2 0 012-2h2a2 2 0 012 2m0 10a2 2 0 002 2h2a2 2 0 002-2M9 7a2 2 0 012-2h2a2 2 0 012 2m0 10V7' },
    { label: 'Users', link: '/users', icon: 'M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197' },
  ];
}

@Component({
  selector: 'app-widget-notifications',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="p-6 h-full">
      <p class="text-xs font-bold uppercase tracking-widest text-gray-400 mb-4">Notifications</p>
      <div class="space-y-3">
        <div *ngFor="let n of notifications"
          class="flex items-start gap-3 p-3 bg-gray-50 rounded-xl hover:bg-gray-100 transition-all">
          <div class="w-8 h-8 rounded-lg bg-white border border-gray-200 flex items-center justify-center shrink-0">
            <svg class="w-4 h-4" [class]="n.color" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" [attr.d]="n.icon"/>
            </svg>
          </div>
          <div class="min-w-0">
            <p class="text-xs font-bold text-gray-900 truncate">{{ n.title }}</p>
            <p class="text-[10px] text-gray-400 truncate">{{ n.desc }}</p>
            <p class="text-[9px] text-gray-300 uppercase mt-0.5">{{ n.time }}</p>
          </div>
        </div>
        <p *ngIf="notifications.length === 0" class="text-[10px] text-gray-400 text-center py-4">No new notifications</p>
      </div>
    </div>
  `
})
export class NotificationsWidgetComponent {
  notifications = [
    { title: 'Security Check', desc: 'Your account is secure', time: '2m ago', icon: 'M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z', color: 'text-green-500' },
    { title: 'System Ready', desc: 'All services operational', time: '5m ago', icon: 'M13 10V3L4 14h7v7l9-11h-7z', color: 'text-blue-500' },
  ];
}

@Component({
  selector: 'app-widget-system-health',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="p-6 h-full flex flex-col gap-3">
      <p class="text-xs font-bold uppercase tracking-widest text-gray-400">System Health</p>
      <div *ngFor="let s of services" class="flex items-center gap-3">
        <div [class]="'w-2 h-2 rounded-full ' + s.color + ' animate-pulse'"></div>
        <span class="text-xs text-gray-700 flex-1">{{ s.name }}</span>
        <span [class]="'text-[9px] font-bold uppercase ' + s.textColor">{{ s.status }}</span>
      </div>
    </div>
  `
})
export class SystemHealthWidgetComponent {
  services = [
    { name: 'API Gateway', status: 'Online', color: 'bg-green-500', textColor: 'text-green-600' },
    { name: 'Database', status: 'Online', color: 'bg-green-500', textColor: 'text-green-600' },
    { name: 'Auth Service', status: 'Online', color: 'bg-green-500', textColor: 'text-green-600' },
    { name: 'Storage', status: 'Optimal', color: 'bg-blue-500', textColor: 'text-blue-600' },
  ];
}
