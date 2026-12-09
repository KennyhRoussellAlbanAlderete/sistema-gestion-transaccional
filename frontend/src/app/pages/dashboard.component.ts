import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService, mensajeError } from '../core/api.service';
import { ResumenComercio, ResumenDashboard, ResumenMarca } from '../core/models';
import { hoyIso, restarDias } from '../shared/fechas';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule, CurrencyPipe, DecimalPipe, RouterLink],
  template: `
    <div class="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-4">
      <div>
        <h1 class="h3 mb-0">Dashboard</h1>
        <small class="text-muted">Montos en soles (PEN)</small>
      </div>
      <form class="d-flex gap-2 align-items-end" (ngSubmit)="cargar()">
        <div>
          <label class="form-label small mb-0" for="desde">Desde</label>
          <input id="desde" type="date" class="form-control form-control-sm" [(ngModel)]="desde" name="desde" />
        </div>
        <div>
          <label class="form-label small mb-0" for="hasta">Hasta</label>
          <input id="hasta" type="date" class="form-control form-control-sm" [(ngModel)]="hasta" name="hasta" />
        </div>
        <button class="btn btn-sm btn-primary" type="submit"><i class="bi bi-arrow-repeat"></i></button>
      </form>
    </div>

    @if (error()) {
      <div class="alert alert-danger">{{ error() }}</div>
    }

    @if (resumen(); as r) {
      <div class="row g-3 mb-4">
        <div class="col-6 col-xl-3">
          <div class="card p-3">
            <small class="text-muted">Transacciones</small>
            <span class="kpi-value">{{ r.totalTransacciones | number }}</span>
          </div>
        </div>
        <div class="col-6 col-xl-3">
          <div class="card p-3">
            <small class="text-muted">Monto aprobado</small>
            <span class="kpi-value">{{ r.montoAprobado | currency: 'PEN' : 'S/ ' }}</span>
          </div>
        </div>
        <div class="col-6 col-xl-3">
          <div class="card p-3">
            <small class="text-muted">Tasa de aprobación</small>
            <span class="kpi-value" [class.text-danger]="r.tasaAprobacion < 85">{{ r.tasaAprobacion | number: '1.2-2' }}%</span>
            <small class="text-muted">{{ r.aprobadas | number }} aprobadas · {{ r.denegadas | number }} denegadas</small>
          </div>
        </div>
        <div class="col-6 col-xl-3">
          <a class="card p-3 text-decoration-none" routerLink="/incidencias">
            <small class="text-muted">Incidencias abiertas</small>
            <span class="kpi-value" [class.text-danger]="r.incidenciasAbiertas > 0">{{ r.incidenciasAbiertas }}</span>
          </a>
        </div>
      </div>
    }

    <div class="row g-3">
      <div class="col-xl-8">
        <div class="card">
          <div class="card-header bg-white fw-semibold">Resumen por comercio</div>
          <div class="table-responsive">
            <table class="table table-hover mb-0">
              <thead class="table-light">
                <tr>
                  <th>Comercio</th>
                  <th class="text-end">Trx</th>
                  <th class="text-end">Denegadas</th>
                  <th class="text-end">Aprobación</th>
                  <th class="text-end">Monto neto</th>
                </tr>
              </thead>
              <tbody>
                @for (c of porComercio(); track c.comercioId) {
                  <tr>
                    <td>
                      <a [routerLink]="['/transacciones']" [queryParams]="{ comercioId: c.comercioId }">{{ c.comercio }}</a>
                      <div class="small text-muted">RUC {{ c.ruc }}</div>
                    </td>
                    <td class="text-end">{{ c.totalTransacciones }}</td>
                    <td class="text-end">{{ c.denegadas }}</td>
                    <td class="text-end" [class.text-danger]="c.tasaAprobacion < 85">{{ c.tasaAprobacion | number: '1.1-1' }}%</td>
                    <td class="text-end fw-semibold">{{ c.montoNeto | currency: 'PEN' : 'S/ ' }}</td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="text-center text-muted py-4">Sin transacciones en el rango</td></tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div class="col-xl-4">
        <div class="card h-100">
          <div class="card-header bg-white fw-semibold">Monto aprobado por marca</div>
          <div class="card-body">
            @for (m of porMarca(); track m.marca) {
              <div class="mb-3">
                <div class="d-flex justify-content-between small">
                  <span class="fw-semibold">{{ m.marca }}</span>
                  <span>{{ m.montoAprobado | currency: 'PEN' : 'S/ ' }}</span>
                </div>
                <div class="progress" role="progressbar" [attr.aria-label]="m.marca" style="height: 8px">
                  <div class="progress-bar" [style.width.%]="(m.montoAprobado / maxMarca()) * 100"></div>
                </div>
                <small class="text-muted">{{ m.totalTransacciones }} transacciones</small>
              </div>
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);

  desde = restarDias(hoyIso(), 6);
  hasta = hoyIso();

  readonly resumen = signal<ResumenDashboard | null>(null);
  readonly porComercio = signal<ResumenComercio[]>([]);
  readonly porMarca = signal<ResumenMarca[]>([]);
  readonly error = signal<string | null>(null);
  readonly maxMarca = computed(() => Math.max(1, ...this.porMarca().map((m) => m.montoAprobado)));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    const f = { desde: this.desde, hasta: this.hasta };
    this.error.set(null);
    forkJoin({
      resumen: this.api.dashboard(f),
      comercios: this.api.porComercio(f),
      marcas: this.api.porMarca(f),
    }).subscribe({
      next: ({ resumen, comercios, marcas }) => {
        this.resumen.set(resumen);
        this.porComercio.set(comercios);
        this.porMarca.set(marcas);
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }
}
