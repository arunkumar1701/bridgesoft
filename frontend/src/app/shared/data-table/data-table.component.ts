import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

export interface TableColumn {
  key: string;
  label: string;
  align?: 'left' | 'right' | 'center';
}

export interface TableAction {
  icon: string;
  label: string;
  classes: string;
  action: (row: any) => void;
}

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './data-table.component.html',
  styleUrl: './data-table.component.css'
})
export class DataTableComponent {
  /** Table title shown above the table */
  @Input() title = '';

  /** Column definitions */
  @Input() columns: TableColumn[] = [];

  /** Row data */
  @Input() rows: any[] = [];

  /** Whether to show the search bar */
  @Input() showSearch = true;

  /** Placeholder for the search input */
  @Input() searchPlaceholder = 'Search...';

  /** Current search query (two-way bindable via output) */
  @Input() searchQuery = '';
  @Output() searchQueryChange = new EventEmitter<string>();
  @Output() searchChange = new EventEmitter<string>();

  /** Pagination */
  @Input() currentPage = 0;
  @Input() totalPages = 1;
  @Input() totalElements = 0;
  @Input() showPagination = true;
  @Output() pageChange = new EventEmitter<number>();

  /** Optional row actions column */
  @Input() actions: TableAction[] = [];

  /** Custom cell templates: pass a render function per column key */
  @Input() cellRenderers: Record<string, (value: any, row: any) => string> = {};

  /** Empty state message */
  @Input() emptyMessage = 'No records found.';

  /** Whether data is loading */
  @Input() isLoading = false;

  onSearch() {
    this.searchQueryChange.emit(this.searchQuery);
    this.searchChange.emit(this.searchQuery);
  }

  onPrev() {
    if (this.currentPage > 0) this.pageChange.emit(this.currentPage - 1);
  }

  onNext() {
    if (this.currentPage + 1 < this.totalPages) this.pageChange.emit(this.currentPage + 1);
  }

  getCellValue(row: any, key: string): any {
    return key.split('.').reduce((obj, k) => obj?.[k], row);
  }

  hasRenderer(key: string): boolean {
    return !!this.cellRenderers[key];
  }

  renderCell(key: string, row: any): string {
    return this.cellRenderers[key]?.(this.getCellValue(row, key), row) ?? '';
  }
}
