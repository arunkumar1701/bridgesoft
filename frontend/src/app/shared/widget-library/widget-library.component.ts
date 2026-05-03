import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';
import { WidgetConfig } from '../widget-registry/widget-registry.service';

@Component({
  selector: 'app-widget-library',
  standalone: true,
  imports: [CommonModule],
  template: `
    <!-- Backdrop -->
    <div class="fixed inset-0 bg-black/40 backdrop-blur-sm z-40 animate-in fade-in duration-200"
      (click)="close.emit()">
    </div>

    <!-- Panel — slides up from bottom like Samsung quick panel -->
    <div class="fixed bottom-0 left-0 right-0 z-50 bg-white rounded-t-[32px] shadow-2xl
                animate-in slide-in-from-bottom-8 duration-300 max-h-[75vh] flex flex-col">

      <!-- Handle -->
      <div class="flex justify-center pt-4 pb-2">
        <div class="w-10 h-1 bg-gray-300 rounded-full"></div>
      </div>

      <div class="px-6 pb-3 flex items-center justify-between">
        <div>
          <h3 class="text-lg font-bold">Widget Library</h3>
          <p class="text-xs text-gray-400">Tap a widget to add it to your dashboard</p>
        </div>
        <button (click)="close.emit()"
          class="w-9 h-9 rounded-xl bg-gray-100 hover:bg-gray-200 flex items-center justify-center transition-all">
          <svg class="w-5 h-5 text-gray-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/>
          </svg>
        </button>
      </div>

      <!-- Category filter -->
      <div class="px-6 pb-3 flex gap-2 overflow-x-auto scrollbar-hide">
        <button *ngFor="let cat of categories"
          (click)="selectedCategory = cat.value"
          [class.bg-black]="selectedCategory === cat.value"
          [class.text-white]="selectedCategory === cat.value"
          class="shrink-0 px-3 py-1.5 text-xs font-bold uppercase tracking-wider rounded-full border border-gray-200
                 hover:border-black transition-all">
          {{ cat.label }}
        </button>
      </div>

      <!-- Widget grid -->
      <div class="px-6 pb-8 overflow-y-auto flex-1">
        <div class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3 pt-2">
          <button *ngFor="let widget of filteredWidgets"
            (click)="addWidget.emit(widget.id)"
            class="relative group flex flex-col items-center gap-3 p-4 bg-gray-50 rounded-2xl
                   border-2 hover:border-black hover:bg-gray-100 transition-all text-center"
            [class.border-green-400]="isActive(widget.id)"
            [class.bg-green-50]="isActive(widget.id)"
            [class.border-transparent]="!isActive(widget.id)">

            <!-- Active badge -->
            <div *ngIf="isActive(widget.id)"
              class="absolute top-2 right-2 w-4 h-4 bg-green-500 rounded-full flex items-center justify-center">
              <svg class="w-2.5 h-2.5 text-white" fill="currentColor" viewBox="0 0 20 20">
                <path fill-rule="evenodd" d="M16.707 5.293a1 1 0 010 1.414l-8 8a1 1 0 01-1.414 0l-4-4a1 1 0 011.414-1.414L8 12.586l7.293-7.293a1 1 0 011.414 0z" clip-rule="evenodd"/>
              </svg>
            </div>

            <div class="w-12 h-12 rounded-xl bg-white shadow-sm border border-gray-200 flex items-center justify-center group-hover:scale-110 transition-transform">
              <svg class="w-6 h-6 text-gray-700" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" [attr.d]="widget.icon"/>
              </svg>
            </div>

            <div>
              <p class="text-xs font-bold text-gray-900">{{ widget.title }}</p>
              <p class="text-[9px] text-gray-400 mt-0.5 leading-relaxed">{{ widget.description }}</p>
            </div>

            <!-- Category pill -->
            <span class="text-[8px] font-bold uppercase tracking-wider px-2 py-0.5 bg-gray-200 rounded-full text-gray-500">
              {{ widget.category }}
            </span>
          </button>
        </div>
      </div>
    </div>
  `
})
export class WidgetLibraryComponent {
  @Input() availableWidgets: WidgetConfig[] = [];
  @Input() activeWidgetIds: string[] = [];

  @Output() addWidget = new EventEmitter<string>();
  @Output() close = new EventEmitter<void>();

  selectedCategory = 'all';

  categories = [
    { label: 'All', value: 'all' },
    { label: 'Stats', value: 'stats' },
    { label: 'Charts', value: 'charts' },
    { label: 'Activity', value: 'activity' },
    { label: 'Tools', value: 'tools' },
  ];

  get filteredWidgets(): WidgetConfig[] {
    if (this.selectedCategory === 'all') return this.availableWidgets;
    return this.availableWidgets.filter(w => w.category === this.selectedCategory);
  }

  isActive(id: string): boolean {
    return this.activeWidgetIds.includes(id);
  }
}
