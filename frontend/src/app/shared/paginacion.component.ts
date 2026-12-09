import { DecimalPipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { Page } from '../core/models';

@Component({
  selector: 'app-paginacion',
  imports: [DecimalPipe],
  host: { class: 'd-flex justify-content-between align-items-center small' },
  template: `
    <span class="text-muted">
      {{ pagina().totalElements | number }} registros · página {{ pagina().page + 1 }} de {{ pagina().totalPages || 1 }}
    </span>
    <div class="btn-group btn-group-sm">
      <button class="btn btn-outline-secondary" [disabled]="pagina().page === 0" (click)="cambio.emit(pagina().page - 1)"
              aria-label="Página anterior">
        <i class="bi bi-chevron-left"></i>
      </button>
      <button class="btn btn-outline-secondary" [disabled]="pagina().page + 1 >= pagina().totalPages"
              (click)="cambio.emit(pagina().page + 1)" aria-label="Página siguiente">
        <i class="bi bi-chevron-right"></i>
      </button>
    </div>
  `,
})
export class PaginacionComponent {
  readonly pagina = input.required<Page<unknown>>();
  readonly cambio = output<number>();
}
