import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav class="navbar navbar-expand-lg navbar-dark bg-primary-subtle-dark shadow-sm">
      <div class="container-fluid">
        <a class="navbar-brand fw-semibold" routerLink="/dashboard">
          <i class="bi bi-credit-card-2-front me-2"></i>SGT
        </a>
        <button class="navbar-toggler" type="button" (click)="menuAbierto = !menuAbierto"
                aria-label="Mostrar menú">
          <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" [class.show]="menuAbierto">
          <ul class="navbar-nav me-auto">
            @for (item of menu; track item.ruta) {
              <li class="nav-item">
                <a class="nav-link" [routerLink]="item.ruta" routerLinkActive="active" (click)="menuAbierto = false">
                  <i class="bi {{ item.icono }} me-1"></i>{{ item.texto }}
                </a>
              </li>
            }
          </ul>
          @if (auth.usuario(); as u) {
            <span class="navbar-text me-3 small">
              {{ u.nombreCompleto }} <span class="badge text-bg-light ms-1">{{ u.rol }}</span>
            </span>
          }
          <button class="btn btn-outline-light btn-sm" (click)="auth.logout()">
            <i class="bi bi-box-arrow-right me-1"></i>Salir
          </button>
        </div>
      </div>
    </nav>
    <main class="container-fluid py-4 px-lg-4">
      <router-outlet />
    </main>
  `,
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  menuAbierto = false;
  readonly menu = [
    { ruta: '/dashboard', texto: 'Dashboard', icono: 'bi-speedometer2' },
    { ruta: '/transacciones', texto: 'Transacciones', icono: 'bi-arrow-left-right' },
    { ruta: '/comercios', texto: 'Comercios', icono: 'bi-shop' },
    { ruta: '/incidencias', texto: 'Incidencias', icono: 'bi-exclamation-triangle' },
    { ruta: '/conciliacion', texto: 'Conciliación', icono: 'bi-clipboard-check' },
  ];
}
