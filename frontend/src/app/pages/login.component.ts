import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { mensajeError } from '../core/api.service';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  template: `
    <div class="min-vh-100 d-flex align-items-center justify-content-center bg-primary-subtle-dark">
      <div class="card p-4" style="width: 100%; max-width: 380px">
        <div class="text-center mb-4">
          <i class="bi bi-credit-card-2-front fs-1 text-primary"></i>
          <h1 class="h4 mt-2 mb-0">Sistema de Gestión Transaccional</h1>
          <small class="text-muted">Ingrese sus credenciales</small>
        </div>

        <form [formGroup]="form" (ngSubmit)="ingresar()" novalidate>
          <div class="mb-3">
            <label class="form-label" for="username">Usuario</label>
            <input id="username" class="form-control" formControlName="username" autocomplete="username"
                   [class.is-invalid]="form.controls.username.touched && form.controls.username.invalid" />
          </div>
          <div class="mb-3">
            <label class="form-label" for="password">Contraseña</label>
            <input id="password" type="password" class="form-control" formControlName="password"
                   autocomplete="current-password"
                   [class.is-invalid]="form.controls.password.touched && form.controls.password.invalid" />
          </div>

          @if (error()) {
            <div class="alert alert-danger py-2 small" role="alert">{{ error() }}</div>
          }

          <button class="btn btn-primary w-100" type="submit" [disabled]="cargando()">
            @if (cargando()) {
              <span class="spinner-border spinner-border-sm me-2"></span>
            }
            Ingresar
          </button>
        </form>

        <p class="text-muted small mt-3 mb-0 text-center">
          Demo: <code>admin / Admin123!</code> · <code>analista / Analista123!</code>
        </p>
      </div>
    </div>
  `,
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ingresar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    this.auth.login(username, password).subscribe({
      next: () => this.router.navigate(['/dashboard']),
      error: (e) => {
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }
}
