import {
  Component, Input, Output, EventEmitter, ContentChildren, QueryList,
  AfterContentInit, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-sortable-list',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="space-y-2" (dragover)="onDragOver($event)" (drop)="onDrop($event)">
      <div
        *ngFor="let item of items; let i = index; trackBy: trackById"
        [attr.data-index]="i"
        draggable="true"
        (dragstart)="onDragStart($event, i)"
        (dragenter)="onDragEnter($event, i)"
        (dragleave)="onDragLeave($event)"
        (dragend)="onDragEnd()"
        [class]="'relative group transition-all duration-200 ' + (dragOverIndex === i ? 'scale-[1.02] ring-2 ring-black/20 rounded-xl' : '') + (draggingIndex === i ? 'opacity-40' : '')"
      >
        <!-- Drag Handle -->
        <div *ngIf="showHandles"
          class="absolute left-0 top-0 bottom-0 flex items-center px-2 cursor-grab active:cursor-grabbing opacity-0 group-hover:opacity-100 transition-opacity z-10">
          <svg class="w-4 h-4 text-gray-400" fill="currentColor" viewBox="0 0 24 24">
            <circle cx="9" cy="6" r="1.5"/><circle cx="9" cy="12" r="1.5"/><circle cx="9" cy="18" r="1.5"/>
            <circle cx="15" cy="6" r="1.5"/><circle cx="15" cy="12" r="1.5"/><circle cx="15" cy="18" r="1.5"/>
          </svg>
        </div>
        <!-- Projected Item Content -->
        <ng-container *ngTemplateOutlet="itemTemplate; context: { $implicit: item, index: i }"></ng-container>
      </div>
    </div>

    <!-- Fallback if no template provided -->
    <ng-template #itemTemplate let-item let-i="index">
      <div class="p-3 bg-white border border-gray-100 rounded-xl text-sm text-gray-700 pl-8">
        {{ getLabel(item) }}
      </div>
    </ng-template>
  `
})
export class SortableListComponent {
  @Input() items: any[] = [];
  @Input() showHandles = true;
  @Input() itemTemplate: any = null;

  @Output() orderChange = new EventEmitter<any[]>();

  draggingIndex: number | null = null;
  dragOverIndex: number | null = null;

  trackById(index: number, item: any) {
    return item?.id ?? index;
  }

  getLabel(item: any): string {
    return item?.label ?? item?.name ?? item?.title ?? JSON.stringify(item);
  }

  onDragStart(event: DragEvent, index: number) {
    this.draggingIndex = index;
    event.dataTransfer!.effectAllowed = 'move';
    event.dataTransfer!.setData('text/plain', String(index));
  }

  onDragEnter(event: DragEvent, index: number) {
    event.preventDefault();
    this.dragOverIndex = index;
  }

  onDragLeave(event: DragEvent) {
    // Only clear if we're leaving the sortable container entirely
    const el = event.relatedTarget as HTMLElement;
    if (!el || !el.closest('[data-index]')) {
      this.dragOverIndex = null;
    }
  }

  onDragOver(event: DragEvent) {
    event.preventDefault();
    event.dataTransfer!.dropEffect = 'move';
  }

  onDrop(event: DragEvent) {
    event.preventDefault();
    const fromIndex = this.draggingIndex;
    const toIndex = this.dragOverIndex;

    if (fromIndex === null || toIndex === null || fromIndex === toIndex) {
      this.resetDrag();
      return;
    }

    const reordered = [...this.items];
    const [moved] = reordered.splice(fromIndex, 1);
    reordered.splice(toIndex, 0, moved);
    this.items = reordered;
    this.orderChange.emit(this.items);
    this.resetDrag();
  }

  onDragEnd() {
    this.resetDrag();
  }

  private resetDrag() {
    this.draggingIndex = null;
    this.dragOverIndex = null;
  }
}
