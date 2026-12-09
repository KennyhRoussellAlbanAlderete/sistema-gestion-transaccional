import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Comercio, Page, Terminal } from '../core/models';
import { BadgePipe, EtiquetaPipe } from '../shared/badges';
import { PaginacionComponent } from '../shared/paginacion.component';

@Component({
  selector: 'app-comercios',
  imports: [FormsModule, ReactiveFormsModule, DatePipe, RouterLink, BadgePipe, EtiquetaPipe, PaginacionComponent],
  template: `
    <div class="d-flex justify-content-between align-items-center mb-3">
      <h1 class="h3 mb-0">Comercios</h1>
      @if (auth.esAdmin()) {
        <button class="btn btn-primary btn-sm" (click)="mostrarForm.set(!mostrarForm())">
          <i class="bi bi-plus-lg me-1"></i>Nuevo comercio
        </button>
      }
    </div>

    @if (mostrarForm()) {
      <form class="card p-3 mb-3" [formGroup]="form" (ngSubmit)="crear()">
        <div class="row g-2">
          <div class="col-md-2">
            <label class="form-label small mb-0" for="ruc">RUC</label>
            <input id="ruc" class="form-control form-control-sm" formControlName="ruc" maxlength="11" inputmode="numeric" />
          </div>
          <div class="col-md-4">
            <label class="form-label small mb-0" for="rs">Razón social</label>
            <input id="rs" class="form-control form-control-sm" formControlName="razonSocial" maxlength="150" />
          </div>
          <div class="col-md-3">
            <label class="form-label small mb-0" for="nc">Nombre comercial</label>
            <input id="nc" class="form-control form-control-sm" formControlName="nombreComercial" maxlength="100" />
          </div>
          <div class="col-md-1">
            <label class="form-label small mb-0" for="mcc">MCC</label>
            <input id="mcc" class="form-control form-control-sm" formControlName="mcc" maxlength="4" />
          </div>
          <div class="col-md-2">
            <label class="form-label small mb-0" for="dist">Distrito</label>
            <input id="dist" class="form-control form-control-sm" formControlName="distrito" maxlength="60" />
          </div>
        </div>
        @if (errorForm()) {
          <div class="alert alert-danger py-2 small mt-2 mb-0">{{ errorForm() }}</div>
        }
        <div class="mt-2">
          <button class="btn btn-sm btn-primary" type="submit" [disabled]="form.invalid">Guardar</button>
        </div>
      </form>
    }

    <div class="row g-3">
      <div class="col-lg-7">
        <div class="card">
          <div class="card-body pb-0">
            <form class="input-group input-group-sm mb-3" (ngSubmit)="buscar(0)">
              <input class="form-control" name="q" [(ngModel)]="q" placeholder="Buscar por nombre, razón social o RUC" />
              <button class="btn btn-outline-primary" type="submit"><i class="bi bi-search"></i></button>
            </form>
          </div>
          <div class="table-responsive">
            <table class="table table-hover mb-0">
              <thead class="table-light">
                <tr><th>Comercio</th><th>RUC</th><th>MCC</th><th>Estado</th></tr>
              </thead>
              <tbody>
                @for (c of pagina()?.content ?? []; track c.id) {
                  <tr class="cursor-pointer" (click)="seleccionar(c)" [class.table-active]="seleccionado()?.id === c.id">
                    <td>{{ c.nombreComercial }}<div class="small text-muted">{{ c.razonSocial }}</div></td>
                    <td class="font-monospace-sm">{{ c.ruc }}</td>
                    <td>{{ c.mcc }}</td>
                    <td><span [class]="c.estado | badge">{{ c.estado | etiqueta }}</span></td>
                  </tr>
                } @empty {
                  <tr><td colspan="4" class="text-center text-muted py-4">Sin resultados</td></tr>
                }
              </tbody>
            </table>
          </div>
          @if (pagina(); as p) {
            <app-paginacion class="card-footer bg-white" [pagina]="p" (cambio)="buscar($event)" />
          }
        </div>
      </div>

      <div class="col-lg-5">
        @if (seleccionado(); as c) {
          <div class="card">
            <div class="card-header bg-white">
              <div class="fw-semibold">{{ c.nombreComercial }}</div>
              <small class="text-muted">{{ c.razonSocial }} · Afiliado desde {{ c.fechaAfiliacion | date: 'MM/yyyy' }}</small>
            </div>
            <div class="card-body">
              <h2 class="h6">Terminales POS</h2>
              <ul class="list-group list-group-flush mb-3">
                @for (t of terminales(); track t.id) {
                  <li class="list-group-item d-flex justify-content-between px-0">
                    <span><span class="font-monospace-sm">{{ t.codigo }}</span> · {{ t.modelo }}</span>
                    <span [class]="t.estado | badge">{{ t.estado | etiqueta }}</span>
                  </li>
                }
              </ul>
              <div class="d-flex gap-2">
                <a class="btn btn-sm btn-outline-primary" [routerLink]="['/transacciones']" [queryParams]="{ comercioId: c.id }">
                  Ver transacciones
                </a>
                <a class="btn btn-sm btn-outline-secondary" [routerLink]="['/incidencias']" [queryParams]="{ comercioId: c.id }">
                  Ver incidencias
                </a>
              </div>
            </div>
          </div>
        } @else {
          <div class="card card-body text-muted text-center">Seleccione un comercio para ver el detalle</div>
        }
      </div>
    </div>
  `,
})
export class ComerciosComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);

  q = '';
  readonly pagina = signal<Page<Comercio> | null>(null);
  readonly seleccionado = signal<Comercio | null>(null);
  readonly terminales = signal<Terminal[]>([]);
  readonly mostrarForm = signal(false);
  readonly errorForm = signal<string | null>(null);

  readonly form = inject(FormBuilder).nonNullable.group({
    ruc: ['', [Validators.required, Validators.pattern(/^(10|20)\d{9}$/)]],
    razonSocial: ['', [Validators.required, Validators.maxLength(150)]],
    nombreComercial: ['', [Validators.required, Validators.maxLength(100)]],
    mcc: ['', [Validators.required, Validators.pattern(/^\d{4}$/)]],
    distrito: [''],
  });

  ngOnInit(): void {
    this.buscar(0);
  }

  buscar(page: number): void {
    this.api.comercios({ q: this.q, page, size: 10 }).subscribe((p) => this.pagina.set(p));
  }

  seleccionar(c: Comercio): void {
    this.seleccionado.set(c);
    this.api.terminales(c.id).subscribe((t) => this.terminales.set(t));
  }

  crear(): void {
    this.errorForm.set(null);
    this.api.crearComercio(this.form.getRawValue()).subscribe({
      next: (c) => {
        this.form.reset();
        this.mostrarForm.set(false);
        this.buscar(0);
        this.seleccionar(c);
      },
      error: (e) => this.errorForm.set(mensajeError(e)),
    });
  }
}
