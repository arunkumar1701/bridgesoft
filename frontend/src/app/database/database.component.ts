import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { DataTableComponent, TableColumn } from '../shared/data-table/data-table.component';

@Component({
  selector: 'app-database',
  standalone: true,
  imports: [CommonModule, DataTableComponent],
  templateUrl: './database.component.html',
  styleUrl: './database.component.css'
})
export class DatabaseComponent implements OnInit {
  private http = inject(HttpClient);
  
  availableTables = ['users', 'roles', 'audit_logs'];
  activeTable = 'users';
  columns: TableColumn[] = [];
  rows: any[] = [];
  isLoading = false;

  currentPage = 0;
  pageSize = 15;
  totalPages = 0;
  totalElements = 0;

  isObject(val: any): boolean {
    return val !== null && typeof val === 'object';
  }

  cellRenderers: Record<string, (value: any, row: any) => string> = {};

  ngOnInit() {
    this.loadTable(this.activeTable);
  }

  changePage(page: number) {
    this.currentPage = page;
    this.loadTable(this.activeTable);
  }

  loadTable(table: string) {
    if (this.activeTable !== table) {
      this.activeTable = table;
      this.currentPage = 0;
    }
    this.isLoading = true;
    this.http.get<any>(`${environment.apiUrl}/admin/database/${table}?page=${this.currentPage}&size=${this.pageSize}`).subscribe({
      next: (res) => {
        this.rows = res.content;
        this.totalPages = res.totalPages;
        this.totalElements = res.totalElements;
        if (this.rows.length > 0) {
          const firstRow = this.rows[0];
          this.columns = Object.keys(firstRow).map(key => ({
            key,
            label: key.replace(/([A-Z])/g, ' $1').toUpperCase(),
            align: 'left'
          }));

          // Set renderers for objects
          this.cellRenderers = {};
          this.columns.forEach(col => {
            if (this.isObject(firstRow[col.key])) {
              this.cellRenderers[col.key] = (value: any) => {
                const str = JSON.stringify(value);
                return `<span class="text-blue-600 truncate max-w-[200px] block font-mono text-[10px]" title='${str}'>${str}</span>`;
              };
            }
          });
        } else {
          this.columns = [];
        }
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Failed to load table', err);
        this.isLoading = false;
        this.rows = [];
      }
    });
  }
}
