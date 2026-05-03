import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule, NgClass } from '@angular/common';
import { WidgetSize } from '../widget-registry/widget-registry.service';

export type SizeOption = { label: string; value: WidgetSize; icon: string };

@Component({
  selector: 'app-widget-shell',
  standalone: true,
  imports: [CommonModule, NgClass],
  template: `
    <div [ngClass]="shellClass">
      <!-- Edit Mode overlay -->
      <div *ngIf="editMode"
        class="absolute inset-0 rounded-[24px] z-20 pointer-events-none
               bg-black/5 border-2 border-dashed border-black/20 transition-all">
        <!-- Controls -->
        <div class="absolute top-2 right-2 flex gap-1.5 pointer-events-auto">
          <!-- Size picker -->
          <div class="relative group/size">
            <button class="p-1.5 bg-white rounded-lg shadow-sm border border-gray-200 hover:bg-gray-50 transition-all">
              <svg class="w-3.5 h-3.5 text-gray-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                  d="M4 8V4m0 0h4M4 4l5 5m11-1V4m0 0h-4m4 0l-5 5M4 16v4m0 0h4m-4 0l5-5m11 5l-5-5m5 5v-4m0 4h-4"/>
              </svg>
            </button>
            <div class="hidden group-hover/size:flex absolute top-8 right-0 bg-white rounded-xl shadow-xl border border-gray-100 p-1 z-30 flex-col gap-0.5 min-w-[100px]">
              <button *ngFor="let s of sizeOptions"
                (click)="onSizeChange(s.value)"
                [class.bg-black]="currentSize === s.value"
                [class.text-white]="currentSize === s.value"
                class="px-3 py-1.5 text-xs font-bold rounded-lg hover:bg-gray-100 text-left transition-all w-full">
                {{ s.label }}
              </button>
            </div>
          </div>
          <!-- Remove -->
          <button (click)="remove.emit()"
            class="p-1.5 bg-white rounded-lg shadow-sm border border-gray-200 hover:bg-red-50 hover:border-red-200 transition-all">
            <svg class="w-3.5 h-3.5 text-red-500" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/>
            </svg>
          </button>
        </div>
        <!-- Drag handle -->
        <div class="absolute top-1/2 left-3 -translate-y-1/2 pointer-events-auto cursor-grab">
          <svg class="w-4 h-4 text-gray-400" fill="currentColor" viewBox="0 0 24 24">
            <circle cx="9" cy="6" r="1.5"></circle>
            <circle cx="9" cy="12" r="1.5"></circle>
            <circle cx="9" cy="18" r="1.5"></circle>
            <circle cx="15" cy="6" r="1.5"></circle>
            <circle cx="15" cy="12" r="1.5"></circle>
            <circle cx="15" cy="18" r="1.5"></circle>
          </svg>
        </div>
      </div>
      <!-- Label -->
      <div *ngIf="editMode" class="absolute bottom-2 left-3 pointer-events-none z-30">
        <span class="text-[9px] font-bold uppercase tracking-widest text-black/30 bg-white/80 px-2 py-0.5 rounded-full">{{ title }}</span>
      </div>
      <!-- Content -->
      <ng-content></ng-content>
    </div>
  `
})
export class WidgetShellComponent {
  @Input() title = '';
  @Input() editMode = false;
  @Input() currentSize: WidgetSize = 'medium';
  @Input() dragging = false;
  @Input() dragOver = false;

  @Output() remove = new EventEmitter<void>();
  @Output() sizeChange = new EventEmitter<WidgetSize>();

  sizeOptions: SizeOption[] = [
    { label: 'Small',  value: 'small',  icon: '' },
    { label: 'Medium', value: 'medium', icon: '' },
    { label: 'Large',  value: 'large',  icon: '' },
    { label: 'Wide',   value: 'wide',   icon: '' },
  ];

  get shellClass(): Record<string, boolean> {
    return {
      'relative rounded-[24px] bg-white shadow-sm border border-gray-100 overflow-hidden transition-all duration-300': true,
      'opacity-40 scale-95 shadow-2xl': this.dragging,
      'ring-2 ring-blue-400 ring-offset-2 scale-[1.01]': this.dragOver,
      'ring-2 ring-black/10 cursor-grab': this.editMode,
    };
  }

  onSizeChange(size: WidgetSize) {
    this.sizeChange.emit(size);
  }
}
