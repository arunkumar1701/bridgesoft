import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap, map } from 'rxjs';
import { environment } from '../../environments/environment';
import { UserDTO } from './auth.service';

export interface AuthSession {
  token: string;
  user: UserDTO;
  provider: 'jwt' | 'oauth' | 'bypass';
}

/**
 * Unified Auth Provider abstraction.
 *
 * Exposes a single interface for:
 *   - JWT login (email/password)
 *   - OAuth social login (Google, Apple)
 *   - Dev-mode bypass login
 *   - getCurrentUser() and requireAuth() for guards and components
 *
 * Adding a new provider (e.g., SAML) only requires a new method here
 * without touching any other component.
 */
@Injectable({ providedIn: 'root' })
export class AuthProviderService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiUrl;

  private sessionSubject = new BehaviorSubject<AuthSession | null>(null);
  session$ = this.sessionSubject.asObservable();

  constructor() {
    this.restoreSession();
  }

  private restoreSession() {
    const token = localStorage.getItem('jwt');
    const userStr = localStorage.getItem('user');
    const provider = (localStorage.getItem('auth_provider') as AuthSession['provider']) ?? 'jwt';
    if (token && userStr) {
      try {
        this.sessionSubject.next({ token, user: JSON.parse(userStr), provider });
      } catch {
        this.clearSession();
      }
    }
  }

  /** JWT provider — email + password */
  authenticate(credentials: { email: string; password: string }): Observable<AuthSession> {
    return this.http.post<{ token: string; user: UserDTO }>(`${this.baseUrl}/auth/login`, credentials).pipe(
      tap(res => this.persistSession(res.token, res.user, 'jwt')),
      map(res => ({ token: res.token, user: res.user, provider: 'jwt' as const }))
    );
  }

  /** OAuth provider — maps social login result into the internal session model */
  authenticateWithOAuth(email: string): Observable<AuthSession> {
    return this.http.post<{ token: string; user: UserDTO }>(`${this.baseUrl}/auth/social-login`, { email }).pipe(
      tap(res => this.persistSession(res.token, res.user, 'oauth')),
      map(res => ({ token: res.token, user: res.user, provider: 'oauth' as const }))
    );
  }

  /** Dev-mode bypass — only works when backend has AUTH_BYPASS=true (non-prod) */
  authenticateWithBypass(email: string): Observable<AuthSession> {
    const devKey = (environment as any).devBypassKey ?? '';
    return this.http.post<{ token: string; user: UserDTO }>(
      `${this.baseUrl}/auth/dev-bypass`,
      { email },
      { headers: { 'X-Dev-Bypass-Key': devKey } }
    ).pipe(
      tap(res => this.persistSession(res.token, res.user, 'bypass')),
      map(res => ({ token: res.token, user: res.user, provider: 'bypass' as const }))
    );
  }

  register(userData: any): Observable<AuthSession> {
    return this.http.post<{ token: string; user: UserDTO }>(`${this.baseUrl}/auth/register`, userData).pipe(
      tap(res => this.persistSession(res.token, res.user, 'jwt')),
      map(res => ({ token: res.token, user: res.user, provider: 'jwt' as const }))
    );
  }

  /** Universal: get the current authenticated user regardless of provider */
  getCurrentUser(): UserDTO | null {
    return this.sessionSubject.value?.user ?? null;
  }

  getToken(): string | null {
    return this.sessionSubject.value?.token ?? null;
  }

  /** requireAuth — returns true if there is a valid session */
  requireAuth(): boolean {
    return !!this.getToken();
  }

  getProvider(): AuthSession['provider'] | null {
    return this.sessionSubject.value?.provider ?? null;
  }

  logout() {
    this.clearSession();
  }

  private persistSession(token: string, user: UserDTO, provider: AuthSession['provider']) {
    localStorage.setItem('jwt', token);
    localStorage.setItem('user', JSON.stringify(user));
    localStorage.setItem('auth_provider', provider);
    this.sessionSubject.next({ token, user, provider });
  }

  private clearSession() {
    localStorage.removeItem('jwt');
    localStorage.removeItem('user');
    localStorage.removeItem('auth_provider');
    this.sessionSubject.next(null);
  }
}
