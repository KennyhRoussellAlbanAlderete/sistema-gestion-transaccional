import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, mensajeError } from '../core/api.service';
import { HallazgoConciliacion } from '../core/models';
import { EtiquetaPipe } from '../shared/badges';
import { hoyIso } from '../shared/fechas';

@Component({
  selector: 'app-conciliacion',
  imports: [FormsModule, CurrencyPipe, EtiquetaPipe],
  template: `
    <div class="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
      <div>
        <h1 class="h3 mb-0">Conciliación diaria</h1>
        <small class="text-muted">Operaciones inconsistentes detectadas por los procedimientos de conciliación</small>
      </div>
      <form class="d-flex gap-2 align-items-end" (ngSubmit)="cargar()">
        <input type="date" class="form-control form-control-sm" name="fecha" [(ngModel)]="fecha" aria-label="Fecha" />
        <button class="btn btn-sm btn-primary" type="submit">Ejecutar</button>
      </form>
    </div>

    @if (error()) {
      <div class="alert alert-danger">{{ error() }}</div>
    }

    <div class="d-flex flex-wrap gap-2 mb-3">
      @for (g of resumen(); track g.tipo) {
        <span class="badge text-bg-warning fs-6 fw-normal">{{ g.tipo | etiqueta }}: {{ g.cantidad }}</span>
      } @empty {
        @if (cargado()) {
          <span class="badge text-bg-success fs-6 fw-normal"><i class="bi bi-check2-circle me-1"></i>Sin hallazgos</span>
        }
      }
    </div>

    <div class="card">
      <div class="table-responsive">
        <table class="table table-sm table-hover mb-0">
          <thead class="table-light">
            <tr><th>Hallazgo</th><th>Referencia</th><th>Comercio</th><th class="text-end">Monto</th><th>Detalle</th></tr>
          </thead>
          <tbody>
            @for (h of hallazgos(); track h.tipoHallazgo + h.transaccionId) {
              <tr>
                <td>{{ h.tipoHallazgo | etiqueta }}</td>
                <td class="font-monospace-sm">{{ h.referencia }}</td>
                <td>{{ h.comercio }}</td>
                <td class="text-end">{{ h.monto | currency: 'PEN' : 'S/ ' }}</td>
                <td class="small">{{ h.detalle }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class ConciliacionComponent implements OnInit {
  private readonly api = inject(ApiService);

  fecha = hoyIso();
  readonly hallazgos = signal<HallazgoConciliacion[]>([]);
  readonly cargado = signal(false);
  readonly error = signal<string | null>(null);

  readonly resumen = computed(() => {
    const conteo = new Map<string, number>();
    for (const h of this.hallazgos()) conteo.set(h.tipoHallazgo, (conteo.get(h.tipoHallazgo) ?? 0) + 1);
    return [...conteo].map(([tipo, cantidad]) => ({ tipo, cantidad }));
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.error.set(null);
    this.api.conciliacion(this.fecha).subscribe({
      next: (h) => {
        this.hallazgos.set(h);
        this.cargado.set(true);
      },
      error: (e) => this.error.set(mensajeError(e)),
    });
  }
}
