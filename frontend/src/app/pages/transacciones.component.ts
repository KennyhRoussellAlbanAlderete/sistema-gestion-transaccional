import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, mensajeError } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  ESTADOS_TRANSACCION, MARCAS, Page, TIPOS_TRANSACCION, Transaccion,
} from '../core/models';
import { BadgePipe, EtiquetaPipe } from '../shared/badges';
import { PaginacionComponent } from '../shared/paginacion.component';

interface Filtros {
  referencia: string;
  estado: string;
  marca: string;
  tipo: string;
  desde: string;
  hasta: string;
}

@Component({
  selector: 'app-transacciones',
  imports: [FormsModule, CurrencyPipe, DatePipe, BadgePipe, EtiquetaPipe, PaginacionComponent],
  template: `
    <h1 class="h3 mb-3">Transacciones</h1>

    <form class="card p-3 mb-3" (ngSubmit)="buscar(0)">
      <div class="row g-2 align-items-end">
        <div class="col-md-3 col-lg-2">
          <label class="form-label small mb-0" for="ref">Referencia</label>
          <input id="ref" class="form-control form-control-sm" name="referencia" [(ngModel)]="f.referencia"
                 maxlength="20" placeholder="Ej. 20261209" />
        </div>
        <div class="col-6 col-md-3 col-lg-2">
          <label class="form-label small mb-0" for="estado">Estado</label>
          <select id="estado" class="form-select form-select-sm" name="estado" [(ngModel)]="f.estado">
            <option value="">Todos</option>
            @for (e of estados; track e) { <option [value]="e">{{ e | etiqueta }}</option> }
          </select>
        </div>
        <div class="col-6 col-md-3 col-lg-2">
          <label class="form-label small mb-0" for="marca">Marca</label>
          <select id="marca" class="form-select form-select-sm" name="marca" [(ngModel)]="f.marca">
            <option value="">Todas</option>
            @for (m of marcas; track m) { <option [value]="m">{{ m }}</option> }
          </select>
        </div>
        <div class="col-6 col-md-3 col-lg-2">
          <label class="form-label small mb-0" for="tipo">Tipo</label>
          <select id="tipo" class="form-select form-select-sm" name="tipo" [(ngModel)]="f.tipo">
            <option value="">Todos</option>
            @for (t of tipos; track t) { <option [value]="t">{{ t | etiqueta }}</option> }
          </select>
        </div>
        <div class="col-6 col-md-3 col-lg-1">
          <label class="form-label small mb-0" for="desde">Desde</label>
          <input id="desde" type="date" class="form-control form-control-sm" name="desde" [(ngModel)]="f.desde" />
        </div>
        <div class="col-6 col-md-3 col-lg-1">
          <label class="form-label small mb-0" for="hasta">Hasta</label>
          <input id="hasta" type="date" class="form-control form-control-sm" name="hasta" [(ngModel)]="f.hasta" />
        </div>
        <div class="col-6 col-md-3 col-lg-2 d-flex gap-2">
          <button class="btn btn-sm btn-primary flex-fill" type="submit"><i class="bi bi-search me-1"></i>Buscar</button>
          <button class="btn btn-sm btn-outline-secondary" type="button" (click)="limpiar()" title="Limpiar filtros">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>
      </div>
      @if (comercioId()) {
        <div class="mt-2 small">
          Filtrando por comercio #{{ comercioId() }}
          <a href="" class="ms-2" (click)="$event.preventDefault(); quitarComercio()">quitar</a>
        </div>
      }
    </form>

    @if (mensaje()) {
      <div class="alert" [class.alert-danger]="mensaje()!.tipo === 'error'"
           [class.alert-success]="mensaje()!.tipo === 'ok'">{{ mensaje()!.texto }}</div>
    }

    <div class="card">
      <div class="table-responsive">
        <table class="table table-hover table-sm mb-0">
          <thead class="table-light">
            <tr>
              <th>Fecha y hora</th>
              <th>Referencia</th>
              <th>Comercio</th>
              <th>Tarjeta</th>
              <th>Tipo</th>
              <th class="text-end">Monto</th>
              <th>Estado</th>
              <th>Resp.</th>
            </tr>
          </thead>
          <tbody>
            @for (t of pagina()?.content ?? []; track t.id) {
              <tr class="cursor-pointer" (click)="seleccionada.set(t)" [class.table-active]="seleccionada()?.id === t.id">
                <td class="text-nowrap">{{ t.fechaHora | date: 'dd/MM/yyyy HH:mm:ss' }}</td>
                <td class="font-monospace-sm">{{ t.referencia }}</td>
                <td>{{ t.comercio }}<div class="small text-muted">{{ t.terminal }}</div></td>
                <td class="font-monospace-sm">{{ t.marca }}<div class="text-muted">{{ t.panEnmascarado }}</div></td>
                <td>{{ t.tipo | etiqueta }}</td>
                <td class="text-end text-nowrap">{{ t.monto | currency: t.moneda : 'symbol-narrow' }}</td>
                <td><span [class]="t.estado | badge">{{ t.estado | etiqueta }}</span></td>
                <td><span class="font-monospace-sm" [title]="t.descripcionRespuesta">{{ t.codigoRespuesta }}</span></td>
              </tr>
            } @empty {
              <tr><td colspan="8" class="text-center text-muted py-4">
                {{ cargando() ? 'Cargando…' : 'No se encontraron transacciones' }}
              </td></tr>
            }
          </tbody>
        </table>
      </div>
      @if (pagina(); as p) {
        <app-paginacion class="card-footer bg-white" [pagina]="p" (cambio)="buscar($event)" />
      }
    </div>

    @if (seleccionada(); as t) {
      <div class="offcanvas offcanvas-end show" tabindex="-1" style="visibility: visible" aria-labelledby="detalle">
        <div class="offcanvas-header border-bottom">
          <h2 class="offcanvas-title h5" id="detalle">Transacción {{ t.referencia }}</h2>
          <button type="button" class="btn-close" (click)="seleccionada.set(null)" aria-label="Cerrar"></button>
        </div>
        <div class="offcanvas-body">
          <dl class="row small">
            <dt class="col-5">Estado</dt><dd class="col-7"><span [class]="t.estado | badge">{{ t.estado | etiqueta }}</span></dd>
            <dt class="col-5">Tipo</dt><dd class="col-7">{{ t.tipo | etiqueta }}</dd>
            <dt class="col-5">Monto</dt><dd class="col-7">{{ t.monto | currency: t.moneda : 'symbol-narrow' }}</dd>
            <dt class="col-5">Comercio</dt><dd class="col-7">{{ t.comercio }}</dd>
            <dt class="col-5">Terminal</dt><dd class="col-7">{{ t.terminal }}</dd>
            <dt class="col-5">Tarjeta</dt><dd class="col-7">{{ t.marca }} {{ t.panEnmascarado }}</dd>
            <dt class="col-5">Cód. autorización</dt><dd class="col-7">{{ t.codigoAutorizacion ?? '—' }}</dd>
            <dt class="col-5">Respuesta</dt><dd class="col-7">{{ t.codigoRespuesta }} · {{ t.descripcionRespuesta }}</dd>
            <dt class="col-5">Fecha</dt><dd class="col-7">{{ t.fechaHora | date: 'dd/MM/yyyy HH:mm:ss' }}</dd>
            @if (t.referenciaOrigen) {
              <dt class="col-5">Venta original</dt><dd class="col-7">{{ t.referenciaOrigen }}</dd>
            }
          </dl>

          @if (auth.esAdmin() && t.tipo === 'VENTA' && t.estado === 'APROBADA') {
            <hr />
            <label class="form-label small" for="motivo">Motivo de anulación</label>
            <textarea id="motivo" class="form-control form-control-sm mb-2" rows="2" maxlength="200"
                      [(ngModel)]="motivo"></textarea>
            <button class="btn btn-outline-danger btn-sm w-100" [disabled]="!motivo.trim()" (click)="anular(t)">
              <i class="bi bi-x-circle me-1"></i>Anular venta
            </button>
          }
        </div>
      </div>
      <div class="offcanvas-backdrop fade show" (click)="seleccionada.set(null)"></div>
    }
  `,
})
export class TransaccionesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  /** Se recibe desde la URL (?comercioId=) gracias a withComponentInputBinding. */
  readonly comercioId = input<string | undefined>();

  readonly estados = ESTADOS_TRANSACCION;
  readonly marcas = MARCAS;
  readonly tipos = TIPOS_TRANSACCION;

  f: Filtros = this.filtrosVacios();
  motivo = '';

  readonly pagina = signal<Page<Transaccion> | null>(null);
  readonly seleccionada = signal<Transaccion | null>(null);
  readonly cargando = signal(false);
  readonly mensaje = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);

  ngOnInit(): void {
    this.buscar(0);
  }

  buscar(page: number): void {
    this.cargando.set(true);
    this.api.transacciones({ ...this.f, comercioId: this.comercioId(), page, size: 20 }).subscribe({
      next: (p) => {
        this.pagina.set(p);
        this.cargando.set(false);
      },
      error: (e) => {
        this.mensaje.set({ tipo: 'error', texto: mensajeError(e) });
        this.cargando.set(false);
      },
    });
  }

  limpiar(): void {
    this.f = this.filtrosVacios();
    this.buscar(0);
  }

  quitarComercio(): void {
    this.router.navigate(['/transacciones']).then(() => this.buscar(0));
  }

  anular(t: Transaccion): void {
    this.api.anular(t.id, this.motivo.trim()).subscribe({
      next: (a) => {
        this.mensaje.set({ tipo: 'ok', texto: `Venta ${t.referencia} anulada. Referencia de anulación: ${a.referencia}` });
        this.motivo = '';
        this.seleccionada.set(null);
        this.buscar(this.pagina()?.page ?? 0);
      },
      error: (e) => this.mensaje.set({ tipo: 'error', texto: mensajeError(e) }),
    });
  }

  private filtrosVacios(): Filtros {
    return { referencia: '', estado: '', marca: '', tipo: '', desde: '', hasta: '' };
  }
}
