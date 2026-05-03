import { Component, inject, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DashboardService, UserDashboard, DashboardWidget } from '../core/dashboard.service';
import { FormFieldComponent } from '../shared/form-field/form-field.component';
import { SortableListComponent } from '../shared/sortable-list/sortable-list.component';

@Component({
  selector: 'app-my-dashboards',
  standalone: true,
  imports: [CommonModule, FormsModule, FormFieldComponent, SortableListComponent],
  template: `
    <div class="space-y-6 animate-in fade-in duration-500 pb-24">

      <!-- Header -->
      <div class="flex flex-col sm:flex-row justify-between items-start sm:items-center
                  bg-white p-6 rounded-[32px] shadow-sm border border-gray-100 gap-4">
        <div>
          <h2 class="text-2xl font-bold text-gray-900">My Dashboards</h2>
          <p class="text-sm text-gray-500 mt-1">Create and manage your personal dashboards.</p>
        </div>
        <button (click)="openCreate()" class="bg-black text-white text-xs font-bold px-6 py-3
               rounded-xl hover:bg-gray-800 transition-all uppercase tracking-widest">
          + New Dashboard
        </button>
      </div>

      <!-- Loading -->
      <div *ngIf="loading" class="flex justify-center py-20">
        <div class="w-8 h-8 border-4 border-gray-200 border-t-black rounded-full animate-spin"></div>
      </div>

      <!-- Empty state -->
      <div *ngIf="!loading && dashboards.length === 0"
           class="bg-white rounded-[32px] p-16 text-center shadow-sm border border-gray-100">
        <p class="text-gray-400 text-sm font-bold uppercase tracking-widest">No dashboards yet</p>
        <p class="text-gray-300 text-xs mt-2">Click "New Dashboard" to get started.</p>
      </div>

      <!-- Sortable Dashboard List -->
      <app-sortable-list
        *ngIf="!loading && dashboards.length > 0"
        [items]="dashboards"
        [showHandles]="true"
        (orderChange)="onReorder($event)"
        [itemTemplate]="cardTemplate"
      ></app-sortable-list>

      <!-- Card template -->
      <ng-template #cardTemplate let-dash let-i="index">
        <div class="bg-white rounded-[24px] p-6 shadow-sm border border-gray-100 hover:shadow-md
                    transition-all pl-10 flex items-center justify-between gap-4">
          <div class="min-w-0">
            <h3 class="font-bold text-gray-900 truncate">{{ dash.name }}</h3>
            <p class="text-xs text-gray-400 mt-0.5 truncate">{{ dash.description || 'No description' }}</p>
            <p class="text-[10px] text-gray-300 font-mono mt-1">
              {{ parseWidgetCount(dash) }} widget(s) &middot; updated {{ dash.updatedAt | date:'short' }}
            </p>
          </div>
          <div class="flex items-center gap-2 shrink-0">
            <button (click)="openEdit(dash)"
              class="p-2 bg-gray-100 rounded-lg hover:bg-black hover:text-white transition-all text-gray-600">
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                  d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/>
              </svg>
            </button>
            <button (click)="confirmDelete(dash)"
              class="p-2 bg-red-50 rounded-lg text-red-400 hover:bg-red-500 hover:text-white transition-all">
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                  d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v2m3 3h4"/>
              </svg>
            </button>
          </div>
        </div>
      </ng-template>
    </div>

    <!-- Create / Edit Modal -->
    <div *ngIf="showModal" class="fixed inset-0 bg-black/50 backdrop-blur-sm z-50
                                  flex items-center justify-center p-4">
      <div class="bg-white rounded-[32px] w-full max-w-lg shadow-2xl animate-in zoom-in-95 duration-200">
        <div class="p-8 border-b border-gray-50 flex justify-between items-center bg-gray-50/50">
          <h3 class="text-xl font-bold">{{ editingDash ? 'Edit Dashboard' : 'New Dashboard' }}</h3>
          <button (click)="showModal = false" class="text-gray-400 hover:text-black transition-colors">
            <svg class="w-6 h-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/>
            </svg>
          </button>
        </div>
        <div class="p-8 space-y-5">
          <app-form-field label="Dashboard Name" type="text" name="dash-name"
            [(value)]="form.name" placeholder="e.g. Weekly Overview"
            [required]="true" [error]="formError"></app-form-field>

          <app-form-field label="Description" type="textarea" name="dash-desc"
            [(value)]="form.description" placeholder="Optional description"></app-form-field>
        </div>
        <div class="p-8 bg-gray-50/50 flex gap-4">
          <button (click)="showModal = false"
            class="flex-grow bg-white border border-gray-200 text-xs font-bold py-4 rounded-xl
                   hover:bg-gray-100 transition-all uppercase tracking-widest">Cancel</button>
          <button (click)="save()" [disabled]="saving"
            class="flex-grow bg-black text-white text-xs font-bold py-4 rounded-xl
                   hover:bg-gray-800 transition-all uppercase tracking-widest disabled:opacity-50">
            {{ saving ? 'Saving...' : 'Save' }}
          </button>
        </div>
      </div>
    </div>
  `
})
export class MyDashboardsComponent implements OnInit {
  private svc = inject(DashboardService);

  dashboards: UserDashboard[] = [];
  loading = true;
  showModal = false;
  editingDash: UserDashboard | null = null;
  saving = false;
  formError = '';

  form = { name: '', description: '' };

  ngOnInit() {
    this.svc.dashboards$.subscribe(ds => { this.dashboards = ds; this.loading = false; });
    this.svc.loadAll().subscribe({ error: () => { this.loading = false; } });
  }

  openCreate() {
    this.editingDash = null;
    this.form = { name: '', description: '' };
    this.formError = '';
    this.showModal = true;
  }

  openEdit(dash: UserDashboard) {
    this.editingDash = dash;
    this.form = { name: dash.name, description: dash.description };
    this.formError = '';
    this.showModal = true;
  }

  save() {
    if (!this.form.name.trim()) { this.formError = 'Name is required.'; return; }
    this.saving = true;
    this.formError = '';
    const obs = this.editingDash
      ? this.svc.update(this.editingDash.id, { name: this.form.name, description: this.form.description })
      : this.svc.create(this.form.name, this.form.description);

    obs.subscribe({
      next: () => { this.saving = false; this.showModal = false; },
      error: () => { this.saving = false; this.formError = 'Failed to save. Try again.'; }
    });
  }

  confirmDelete(dash: UserDashboard) {
    if (confirm(`Delete dashboard "${dash.name}"?`)) {
      this.svc.delete(dash.id).subscribe();
    }
  }

  onReorder(reordered: UserDashboard[]) {
    this.dashboards = reordered;
    this.svc.reorder(reordered.map(d => d.id)).subscribe();
  }

  parseWidgetCount(dash: UserDashboard): number {
    try { return JSON.parse(dash.widgetConfig || '[]').length; } catch { return 0; }
  }
}
