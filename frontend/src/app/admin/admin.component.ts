import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';
import { DataTableComponent, TableColumn, TableAction } from '../shared/data-table/data-table.component';

interface User {
  id: string;
  email: string;
  role: string;
  phoneNumber: string;
  isActive: boolean;
  emailVerified: boolean;
  createdAt: string;
  lastLogin: string;
}

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule, DataTableComponent],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private http = inject(HttpClient);

  users: User[] = [];
  searchQuery = '';

  currentPage = 0;
  pageSize = 10;
  totalPages = 0;
  totalElements = 0;

  showModal = false;
  editingUser = false;
  modalUser: any = { email: '', role: 'USER', phoneNumber: '', isActive: true };
  isLoading = false;

  /** Column definitions for the reusable table */
  columns: TableColumn[] = [
    { key: 'email',       label: 'User / Email' },
    { key: 'role',        label: 'Role' },
    { key: 'createdAt',   label: 'Joined' },
    { key: 'isActive',    label: 'Status' },
    { key: 'lastLogin',   label: 'Last Session' },
  ];

  /** Cell renderers that return safe HTML strings */
  cellRenderers: Record<string, (value: any, row: any) => string> = {
    email: (_v: any, row: any) => `
      <div class="flex items-center gap-3">
        <div class="w-8 h-8 rounded-full bg-gray-200 flex items-center justify-center text-xs font-bold text-gray-600 shrink-0">
          ${(row.email?.[0] ?? '?').toUpperCase()}
        </div>
        <div>
          <div class="font-bold text-gray-900 text-xs">${row.email}</div>
          <div class="text-[10px] text-gray-500 font-medium">${this.formatPhone(row.phoneNumber)}</div>
          <div class="text-[9px] text-gray-400 font-mono">UID: ${row.id}</div>
        </div>
      </div>`,
    role: (v: string) => `<span class="${this.getRoleBadgeClass(v)}">${v}</span>`,
    createdAt: (v: string) => v ? `<span class="text-xs text-gray-500">${new Date(v).toLocaleDateString('en-IN', { day:'2-digit', month:'short', year:'numeric', timeZone:'Asia/Kolkata' })} IST</span>` : '—',
    isActive: (v: any) => {
      const active = v === true || v === 'true';
      return `
      <span class="flex items-center gap-2">
        <span class="w-2 h-2 rounded-full ${active ? 'bg-green-500 animate-pulse' : 'bg-red-400'}"></span>
        <span class="text-[10px] font-bold uppercase tracking-widest ${active ? 'text-green-600' : 'text-red-500'}">${active ? 'Active' : 'Locked'}</span>
      </span>`;
    },
    lastLogin: (v: string) => {
      if (!v || v === 'null' || v === 'undefined' || v === 'Never') return '<span class="text-[10px] text-gray-400">Not logged in yet</span>';
      return `<span class="text-[10px] text-gray-500">${new Date(v).toLocaleString('en-IN', { day:'2-digit', month:'short', hour:'2-digit', minute:'2-digit', timeZone:'Asia/Kolkata', hour12:false })} IST</span>`;
    }
  };

  /** Row actions: edit + delete + toggle */
  actions: TableAction[] = [
    {
      label: 'Toggle Status',
      icon: 'M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15',
      classes: 'p-2 bg-gray-100 rounded-lg hover:bg-blue-500 hover:text-white transition-all',
      action: (row: User) => this.toggleUserStatus(row)
    },
    {
      label: 'Edit User',
      icon: 'M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z',
      classes: 'p-2 bg-gray-100 rounded-lg hover:bg-black hover:text-white transition-all',
      action: (row: User) => this.openEditModal(row)
    },
    {
      label: 'Delete User',
      icon: 'M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v2m3 3h4',
      classes: 'p-2 bg-red-50 rounded-lg text-red-500 hover:bg-red-500 hover:text-white transition-all',
      action: (row: User) => this.deleteUser(row)
    }
  ];

  ngOnInit() {
    this.fetchUsers();
  }

  fetchUsers() {
    this.isLoading = true;
    const url = `${environment.apiUrl}/admin/users?page=${this.currentPage}&size=${this.pageSize}${this.searchQuery ? '&query=' + this.searchQuery : ''}`;
    this.http.get<any>(url).subscribe({
      next: (res) => {
        this.users = res.content;
        this.totalPages = res.totalPages;
        this.totalElements = res.totalElements;
        this.isLoading = false;
      },
      error: (err) => { console.error('Failed to fetch users', err); this.isLoading = false; }
    });
  }

  onPageChange(page: number) {
    this.currentPage = page;
    this.fetchUsers();
  }

  onSearchChange(query: string) {
    this.searchQuery = query;
    this.currentPage = 0;
    this.fetchUsers();
  }

  getRoleBadgeClass(role: string): string {
    const base = 'px-2.5 py-1 rounded-lg text-[10px] font-bold uppercase tracking-wider ';
    switch (role) {
      case 'ADMIN':     return base + 'bg-black text-white';
      case 'MODERATOR': return base + 'bg-blue-50 text-blue-600';
      default:          return base + 'bg-gray-100 text-gray-600';
    }
  }

  openCreateModal() {
    this.editingUser = false;
    this.modalUser = { email: '', role: 'USER', phoneNumber: '', isActive: true };
    this.showModal = true;
  }

  openEditModal(user: User) {
    this.editingUser = true;
    this.modalUser = { ...user };
    this.showModal = true;
  }

  saveUser() {
    if (this.editingUser) {
      this.http.put(`${environment.apiUrl}/admin/users/${this.modalUser.id}`, this.modalUser).subscribe(() => {
        this.fetchUsers();
        this.showModal = false;
      });
    } else {
      this.http.post(`${environment.apiUrl}/admin/users`, this.modalUser).subscribe(() => {
        this.fetchUsers();
        this.showModal = false;
      });
    }
  }

  deleteUser(user: User) {
    if (confirm(`Are you sure you want to delete ${user.email}? This cannot be undone.`)) {
      this.http.delete(`${environment.apiUrl}/admin/users/${user.id}`).subscribe(() => this.fetchUsers());
    }
  }

  toggleUserStatus(user: User) {
    this.http.patch(`${environment.apiUrl}/admin/users/${user.id}/toggle-status`, {}).subscribe(() => this.fetchUsers());
  }

  formatPhone(phone: string): string {
    if (!phone) return 'No phone';
    const cleaned = ('' + phone).replace(/\D/g, '');
    if (cleaned.length === 12 && cleaned.startsWith('91')) {
      return `+91 ${cleaned.slice(2, 5)} ${cleaned.slice(5, 8)} ${cleaned.slice(8)}`;
    } else if (cleaned.length === 10) {
      return `+91 ${cleaned.slice(0, 3)} ${cleaned.slice(3, 6)} ${cleaned.slice(6)}`;
    }
    return phone;
  }
}
