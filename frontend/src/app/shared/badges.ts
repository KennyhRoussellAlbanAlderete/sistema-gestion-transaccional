import { Pipe, PipeTransform } from '@angular/core';

const CLASES: Record<string, string> = {
  APROBADA: 'text-bg-success',
  DENEGADA: 'text-bg-danger',
  PENDIENTE: 'text-bg-warning',
  REVERSADA: 'text-bg-secondary',
  ACTIVO: 'text-bg-success',
  SUSPENDIDO: 'text-bg-warning',
  BAJA: 'text-bg-secondary',
  ABIERTA: 'text-bg-danger',
  EN_PROCESO: 'text-bg-primary',
  ESCALADA: 'text-bg-warning',
  RESUELTA: 'text-bg-success',
  CERRADA: 'text-bg-secondary',
  CRITICA: 'text-bg-danger',
  ALTA: 'text-bg-warning',
  MEDIA: 'text-bg-info',
};

/** Textos que requieren tilde u otro ajuste respecto del valor del enum. */
const ETIQUETAS: Record<string, string> = {
  ANULACION: 'Anulación',
  DEVOLUCION: 'Devolución',
  CRITICA: 'Crítica',
  CONCILIACION: 'Conciliación',
  TERMINAL_SIN_CONEXION: 'Terminal sin conexión',
  TRANSACCION_DENEGADA: 'Transacción denegada',
  APROBADA_SIN_AUTORIZACION: 'Aprobada sin autorización',
  CODIGO_INCONSISTENTE: 'Código inconsistente',
  REVERSO_SIN_ORIGEN: 'Reverso sin venta original',
  MONTO_EXCEDE_ORIGEN: 'Monto excede la venta original',
};

/** Devuelve la clase de badge de Bootstrap según el estado o prioridad. */
@Pipe({ name: 'badge' })
export class BadgePipe implements PipeTransform {
  transform(valor: string | null | undefined): string {
    return 'badge ' + (CLASES[valor ?? ''] ?? 'text-bg-light');
  }
}

/** Convierte valores tipo EN_PROCESO a "En proceso". */
@Pipe({ name: 'etiqueta' })
export class EtiquetaPipe implements PipeTransform {
  transform(valor: string | null | undefined): string {
    if (!valor) return '';
    if (ETIQUETAS[valor]) return ETIQUETAS[valor];
    const texto = valor.replace(/_/g, ' ').toLowerCase();
    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }
}
