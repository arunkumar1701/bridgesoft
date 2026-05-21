import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ChatBotComponent } from '../shared/chat-bot/chat-bot.component';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [CommonModule, RouterModule, ChatBotComponent],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.css'
})
export class LayoutComponent {
  private authService = inject(AuthService);
  private router = inject(Router);
  user: any = null;
  today = '';
  isProfileMenuOpen = false;
  isNotificationOpen = false;
  isSidebarOpen = false;
  
  notificationTimeout: any;
  profileTimeout: any;

  adminNotifications = [
    { title: 'Security Alert', desc: 'New login from Mumbai, IN', time: '2m ago', icon: 'M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z', color: 'text-amber-500' },
    { title: 'System Update', desc: 'PostgreSQL optimization complete', time: '45m ago', icon: 'M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z', color: 'text-green-500' },
    { title: 'User Registered', desc: 'A new user joined the platform', time: '1h ago', icon: 'M18 9v3m0 0v3m0-3h3m-3 0h-3m-2-5a4 4 0 11-8 0 4 4 0 018 0zM3 20a6 6 0 0112 0v1H3v-1z', color: 'text-blue-500' }
  ];

  userNotifications = [
    { title: 'Welcome', desc: 'Welcome to your personalized dashboard!', time: '10m ago', icon: 'M21 13.255A23.931 23.931 0 0112 15c-3.183 0-6.22-.62-9-1.745M16 6V4a2 2 0 00-2-2h-4a2 2 0 00-2 2v2m4 6h.01M5 20h14a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z', color: 'text-blue-500' },
    { title: 'Security Checked', desc: 'Your account is fully verified.', time: '1h ago', icon: 'M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z', color: 'text-green-500' }
  ];

  get notifications() {
     return this.user?.role === 'ADMIN' ? this.adminNotifications : this.userNotifications;
  }
  
  set notifications(val: any[]) {
     if (this.user?.role === 'ADMIN') this.adminNotifications = val;
     else this.userNotifications = val;
  }

  constructor() {
    this.authService.user$.subscribe(u => this.user = u);
    this.updateClock();
    setInterval(() => this.updateClock(), 30000); // Update every 30s
  }

  updateClock() {
    const now = new Date();
    const ist = now.toLocaleString('en-IN', { hour: 'numeric', minute: 'numeric', hour12: true, timeZone: 'Asia/Kolkata' });
    const gmt = now.toLocaleString('en-GB', { hour: 'numeric', minute: 'numeric', hour12: false, timeZone: 'GMT' });
    this.today = `${ist} IST / ${gmt} GMT`;
  }

  handleMenuEnter(menu: 'notification' | 'profile') {
    if (menu === 'notification') clearTimeout(this.notificationTimeout);
    if (menu === 'profile') clearTimeout(this.profileTimeout);
  }

  handleMenuLeave(menu: 'notification' | 'profile') {
    if (menu === 'notification') {
      this.notificationTimeout = setTimeout(() => this.isNotificationOpen = false, 3500);
    }
    if (menu === 'profile') {
      this.profileTimeout = setTimeout(() => this.isProfileMenuOpen = false, 3500);
    }
  }

  markAllRead() {
    this.notifications = [];
  }

  logout() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
