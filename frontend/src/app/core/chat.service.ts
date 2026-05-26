import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ChatResponse {
  response: string;
  suggestedAction?: string;
  status?: string;
  executionResult?: any;
  approvalId?: string;
  riskLevel?: string;
  reasoning?: string;
  confidence?: number;
  errorCode?: string;
  errorDetails?: any;
}

@Injectable({ providedIn: 'root' })
export class ChatService {
  private http = inject(HttpClient);
  private apiUrl = `${environment.apiUrl}/ai/chat`;

  sendMessage(message: string, role: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(this.apiUrl, { message, role, context: {} });
  }

  approveAction(approvalId: string, approved: boolean) {
    return this.http.post<{ result: any }>(`${this.apiUrl}/approvals/${approvalId}/process`, { approved });
  }

  getAvailableCommands(): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/commands`);
  }
}
