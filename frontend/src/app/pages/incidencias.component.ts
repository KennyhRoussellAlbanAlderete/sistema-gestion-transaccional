import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, mensajeError } from '../core/api.service';
import {
  Comercio, ESTADOS_INCIDENCIA, EstadoIncidencia, Incidencia, PRIORIDADES, Page, PrioridadIncidencia,
  TIPOS_INCIDENCIA, TRANSICIONES, TipoIncidencia,
} from '../core/models';
import { BadgePipe, EtiquetaPipe } from '../shared/badges';
import { PaginacionComponent } from '../shared/paginacion.component';

@Component({
  selector: 'app-incidencias',
  imports: [FormsModule, ReactiveFormsModule, DatePipe, BadgePipe, EtiquetaPipe, PaginacionComponent],
  template: `
    <div class="d-flex justify-content-between align-items-center mb-3">
      <h1 class="h3 mb-0">Incidencias</h1>
      <button class="btn btn-primary btn-sm" (click)="abrirForm()">
        <i class="bi bi-plus-lg me-1"></i>Registrar incidencia
      </button>
    </div>

    @if (mostrarForm()) {
      <form class="card p-3 mb-3" [formGroup]="form" (ngSubmit)="registrar()">
        <div class="row g-2">
          <div class="col-md-4">
            <label class="form-label small mb-0" for="com">Comercio</label>
            <select id="com" class="form-select form-select-sm" formControlName="comercioId">
              <option [ngValue]="null" disabled>Seleccione…</option>
              @for (c of comercios(); track c.id) { <option [ngValue]="c.id">{{ c.nombreComercial }}</option> }
            </select>
          </div>
          <div class="col-md-3">
            <label class="form-label small mb-0" for="tipo">Tipo</label>
            <select id="tipo" class="form-select form-select-sm" formControlName="tipo">
              @for (t of tipos; track t) { <option [value]="t">{{ t | etiqueta }}</option> }
            </select>
          </div>
          <div class="col-md-2">
            <label class="form-label small mb-0" for="prio">Prioridad</label>
            <select id="prio" class="form-select form-select-sm" formControlName="prioridad">
              @for (p of prioridades; track p) { <option [value]="p">{{ p | etiqueta }}</option> }
            </select>
          </div>
          <div class="col-md-3">
            <label class="form-label small mb-0" for="trx">ID transacción (opcional)</label>
            <input id="trx" type="number" class="form-control form-control-sm" formControlName="transaccionId" />
          </div>
          <div class="col-12">
            <label class="form-label small mb-0" for="titulo">Título</label>
            <input id="titulo" class="form-control form-control-sm" formControlName="titulo" maxlength="120" />
          </div>
          <div class="col-12">
            <label class="form-label small mb-0" for="desc">Descripción</label>
            <textarea id="desc" class="form-control form-control-sm" rows="3" formControlName="descripcion"
                      maxlength="1000"></textarea>
          </div>
        </div>
        @if (errorForm()) {
          <div class="alert alert-danger py-2 small mt-2 mb-0">{{ errorForm() }}</div>
        }
        <div class="mt-2 d-flex gap-2">
          <button class="btn btn-sm btn-primary" type="submit" [disabled]="form.invalid">Registrar</button>
          <button class="btn btn-sm btn-outline-secondary" type="button" (click)="mostrarForm.set(false)">Cancelar</button>
        </div>
      </form>
    }

    <div class="card p-3 mb-3">
      <div class="row g-2">
        <div class="col-6 col-md-3">
          <select class="form-select form-select-sm" [(ngModel)]="estado" (change)="buscar(0)" aria-label="Estado">
            <option value="">Todos los estados</option>
            @for (e of estados; track e) { <option [value]="e">{{ e | etiqueta }}</option> }
          </select>
        </div>
        <div class="col-6 col-md-3">
          <select class="form-select form-select-sm" [(ngModel)]="prioridad" (change)="buscar(0)" aria-label="Prioridad">
            <option value="">Todas las prioridades</option>
            @for (p of prioridades; track p) { <option [value]="p">{{ p | etiqueta }}</option> }
          </select>
        </div>
      </div>
    </div>

    @if (mensaje()) {
      <div class="alert alert-danger">{{ mensaje() }}</div>
    }

    <div class="card">
      <div class="table-responsive">
        <table class="table table-hover mb-0">
          <thead class="table-light">
            <tr><th>Código</th><th>Título</th><th>Comercio</th><th>Prioridad</th><th>Estado</th><th>Creada</th><th></th></tr>
          </thead>
          <tbody>
            @for (i of pagina()?.content ?? []; track i.id) {
              <tr>
                <td class="font-monospace-sm">{{ i.codigo }}</td>
                <td>
                  {{ i.titulo }}
                  <div class="small text-muted">{{ i.tipo | etiqueta }}
                    @if (i.referenciaTransaccion) { · Trx {{ i.referenciaTransaccion }} }
                  </div>
                  @if (i.solucion) { <div class="small text-success"><i class="bi bi-check2"></i> {{ i.solucion }}</div> }
                </td>
                <td>{{ i.comercio }}</td>
                <td><span [class]="i.prioridad | badge">{{ i.prioridad | etiqueta }}</span></td>
                <td><span [class]="i.estado | badge">{{ i.estado | etiqueta }}</span></td>
                <td class="small text-nowrap">{{ i.fechaCreacion | date: 'dd/MM HH:mm' }}<div class="text-muted">{{ i.creadoPor }}</div></td>
                <td class="text-end">
                  @if (transiciones[i.estado].length) {
                    <div class="dropdown">
                      <button class="btn btn-sm btn-outline-secondary dropdown-toggle" type="button"
                              (click)="menuAbierto.set(menuAbierto() === i.id ? null : i.id)">Cambiar</button>
                      <ul class="dropdown-menu dropdown-menu-end" [class.show]="menuAbierto() === i.id">
                        @for (dest of transiciones[i.estado]; track dest) {
                          <li><button class="dropdown-item" (click)="cambiar(i, dest)">{{ dest | etiqueta }}</button></li>
                        }
                      </ul>
                    </div>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="7" class="text-center text-muted py-4">No hay incidencias</td></tr>
            }
          </tbody>
        </table>
      </div>
      @if (pagina(); as p) {
        <app-paginacion class="card-footer bg-white" [pagina]="p" (cambio)="buscar($event)" />
      }
    </div>
  `,
})
export class IncidenciasComponent implements OnInit {
  private readonly api = inject(ApiService);

  readonly comercioId = input<string | undefined>();

  readonly estados = ESTADOS_INCIDENCIA;
  readonly prioridades = PRIORIDADES;
  readonly tipos = TIPOS_INCIDENCIA;
  readonly transiciones = TRANSICIONES;

  estado = '';
  prioridad = '';

  readonly pagina = signal<Page<Incidencia> | null>(null);
  readonly comercios = signal<Comercio[]>([]);
  readonly mostrarForm = signal(false);
  readonly menuAbierto = signal<number | null>(null);
  readonly errorForm = signal<string | null>(null);
  readonly mensaje = signal<string | null>(null);

  readonly form = inject(FormBuilder).group({
    comercioId: [null as number | null, Validators.required],
    transaccionId: [null as number | null],
    tipo: ['TRANSACCION_DENEGADA' as TipoIncidencia, Validators.required],
    prioridad: ['MEDIA' as PrioridadIncidencia, Validators.required],
    titulo: ['', [Validators.required, Validators.maxLength(120)]],
    descripcion: ['', [Validators.required, Validators.maxLength(1000)]],
  });

  ngOnInit(): void {
    this.buscar(0);
  }

  buscar(page: number): void {
    this.api
      .incidencias({ estado: this.estado, prioridad: this.prioridad, comercioId: this.comercioId(), page, size: 15 })
      .subscribe((p) => this.pagina.set(p));
  }

  abrirForm(): void {
    this.mostrarForm.set(true);
    if (!this.comercios().length) {
      this.api.comercios({ size: 100 }).subscribe((p) => this.comercios.set(p.content));
    }
  }

  registrar(): void {
    const v = this.form.getRawValue();
    this.errorForm.set(null);
    this.api
      .registrarIncidencia({
        comercioId: v.comercioId!,
        transaccionId: v.transaccionId,
        tipo: v.tipo!,
        prioridad: v.prioridad!,
        titulo: v.titulo!,
        descripcion: v.descripcion!,
      })
      .subscribe({
        next: () => {
          this.form.reset({ tipo: 'TRANSACCION_DENEGADA', prioridad: 'MEDIA' });
          this.mostrarForm.set(false);
          this.buscar(0);
        },
        error: (e) => this.errorForm.set(mensajeError(e)),
      });
  }

  cambiar(i: Incidencia, destino: EstadoIncidencia): void {
    this.menuAbierto.set(null);
    let solucion: string | undefined;
    if (destino === 'RESUELTA') {
      solucion = prompt('Describa la solución aplicada:')?.trim();
      if (!solucion) return;
    }
    this.mensaje.set(null);
    this.api.cambiarEstado(i.id, destino, solucion).subscribe({
      next: () => this.buscar(this.pagina()?.page ?? 0),
      error: (e) => this.mensaje.set(mensajeError(e)),
    });
  }
}
