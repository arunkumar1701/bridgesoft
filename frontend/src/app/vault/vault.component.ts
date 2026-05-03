import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

import { DataTableComponent, TableColumn, TableAction } from '../shared/data-table/data-table.component';

@Component({
  selector: 'app-vault',
  standalone: true,
  imports: [CommonModule, DataTableComponent],
  templateUrl: './vault.component.html',
  styleUrl: './vault.component.css'
})
export class VaultComponent implements OnInit {
  private http = inject(HttpClient);
  
  vaultData: any = null;
  isLoading = true;
  revealed: Record<string, boolean> = {};

  columns: TableColumn[] = [
    { key: 'id', label: 'ID' },
    { key: 'name', label: 'Property' },
    { key: 'value', label: 'Data Value' }
  ];

  cellRenderers: Record<string, (value: any, row: any) => string> = {
    id: (v: string) => `<span class="text-[10px] font-mono tracking-widest uppercase text-gray-500">${v}</span>`,
    name: (v: string) => `<span class="text-sm font-bold uppercase tracking-wider">${v}</span>`,
    value: (v: string, row: any) => {
      const isRevealed = this.revealed[row.id];
      const displayValue = isRevealed ? v : this.maskValue(v);
      return `<div class="font-mono text-sm p-2 rounded break-all bg-gray-50 text-gray-700">${displayValue}</div>`;
    }
  };

  actions: TableAction[] = [
    {
      label: 'Copy',
      icon: 'M8 16H6a2 2 0 01-2-2V6a2 2 0 012-2h8a2 2 0 012 2v2m-6 12h8a2 2 0 002-2v-8a2 2 0 00-2-2h-8a2 2 0 00-2 2v8a2 2 0 002 2z',
      classes: 'p-2 bg-gray-100 rounded-lg text-black hover:bg-gray-200 transition-all',
      action: (row: any) => this.copyToClipboard(row.value)
    },
    {
      label: 'Reveal/Hide',
      icon: 'M15 12a3 3 0 11-6 0 3 3 0 016 0z M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z',
      classes: 'p-2 bg-blue-50 text-blue-600 rounded-lg hover:bg-blue-100 transition-all',
      action: (row: any) => this.toggleReveal(row.id)
    }
  ];

  toggleReveal(id: string) {
    this.revealed[id] = !this.revealed[id];
    // We create a new reference for the rows array to trigger change detection in the table
    if (this.vaultData && this.vaultData.data) {
      this.vaultData.data = [...this.vaultData.data];
    }
  }

  ngOnInit() {
    this.http.get<any>(`${environment.apiUrl}/user/vault`).subscribe({
      next: (data) => {
        this.vaultData = data;
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Failed to fetch vault data', err);
        this.isLoading = false;
      }
    });
  }
  
  maskValue(val: string): string {
    if (!val) return '';
    return '*'.repeat(Math.min(val.length, 12)) + ' (Encrypted)';
  }
  
  copyToClipboard(val: string) {
    navigator.clipboard.writeText(val);
    alert('Copied to clipboard!');
  }
}
