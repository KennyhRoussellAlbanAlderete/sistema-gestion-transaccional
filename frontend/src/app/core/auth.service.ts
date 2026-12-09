import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse } from './models';

const STORAGE_KEY = 'sgt.session';

interface Sesion extends LoginResponse {
  expiraEn: number; // epoch ms
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  // sessionStorage: la sesión se pierde al cerrar la pestaña (reduce la exposición del token).
  private readonly sesion = signal<Sesion | null>(this.leerSesion());

  readonly usuario = computed(() => this.sesion());
  readonly esAdmin = computed(() => this.sesion()?.rol === 'ADMIN');

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/auth/login`, { username, password }).pipe(
      tap((r) => {
        const s: Sesion = { ...r, expiraEn: Date.now() + r.expiraEnSegundos * 1000 };
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(s));
        this.sesion.set(s);
      }),
    );
  }

  logout(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.sesion.set(null);
    this.router.navigate(['/login']);
  }

  token(): string | null {
    const s = this.sesion();
    if (!s) return null;
    if (Date.now() >= s.expiraEn) {
      this.logout();
      return null;
    }
    return s.token;
  }

  estaAutenticado(): boolean {
    return this.token() !== null;
  }

  private leerSesion(): Sesion | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      const s = raw ? (JSON.parse(raw) as Sesion) : null;
      return s && Date.now() < s.expiraEn ? s : null;
    } catch {
      return null;
    }
  }
}
