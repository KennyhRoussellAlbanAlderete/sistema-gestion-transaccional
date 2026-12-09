import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Comercio, EstadoIncidencia, HallazgoConciliacion, Incidencia, NuevaIncidencia, Page,
  ResumenComercio, ResumenDashboard, ResumenMarca, Terminal, Transaccion,
} from './models';

type Filtros = Record<string, string | number | null | undefined>;

/** Construye HttpParams omitiendo valores vacíos; Angular codifica cada valor. */
function params(filtros: Filtros): HttpParams {
  let p = new HttpParams();
  for (const [k, v] of Object.entries(filtros)) {
    if (v !== null && v !== undefined && v !== '') p = p.set(k, String(v));
  }
  return p;
}

/** Extrae un mensaje legible de un error de la API. */
export function mensajeError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) return 'No se pudo conectar con el servidor.';
    const body = err.error as { mensaje?: string; detalles?: string[] } | null;
    if (body?.detalles?.length) return `${body.mensaje}: ${body.detalles.join(', ')}`;
    if (body?.mensaje) return body.mensaje;
  }
  return 'Ocurrió un error inesperado.';
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly url = environment.apiUrl;

  // Comercios
  comercios(f: Filtros): Observable<Page<Comercio>> {
    return this.http.get<Page<Comercio>>(`${this.url}/comercios`, { params: params(f) });
  }
  comercio(id: number): Observable<Comercio> {
    return this.http.get<Comercio>(`${this.url}/comercios/${id}`);
  }
  crearComercio(body: Omit<Comercio, 'id' | 'estado' | 'fechaAfiliacion'>): Observable<Comercio> {
    return this.http.post<Comercio>(`${this.url}/comercios`, body);
  }
  terminales(id: number): Observable<Terminal[]> {
    return this.http.get<Terminal[]>(`${this.url}/comercios/${id}/terminales`);
  }

  // Transacciones
  transacciones(f: Filtros): Observable<Page<Transaccion>> {
    return this.http.get<Page<Transaccion>>(`${this.url}/transacciones`, { params: params(f) });
  }
  anular(id: number, motivo: string): Observable<Transaccion> {
    return this.http.post<Transaccion>(`${this.url}/transacciones/${id}/anulacion`, { motivo });
  }

  // Incidencias
  incidencias(f: Filtros): Observable<Page<Incidencia>> {
    return this.http.get<Page<Incidencia>>(`${this.url}/incidencias`, { params: params(f) });
  }
  registrarIncidencia(body: NuevaIncidencia): Observable<Incidencia> {
    return this.http.post<Incidencia>(`${this.url}/incidencias`, body);
  }
  cambiarEstado(id: number, estado: EstadoIncidencia, solucion?: string): Observable<Incidencia> {
    return this.http.patch<Incidencia>(`${this.url}/incidencias/${id}/estado`, { estado, solucion });
  }

  // Reportes
  dashboard(f: Filtros = {}): Observable<ResumenDashboard> {
    return this.http.get<ResumenDashboard>(`${this.url}/reportes/dashboard`, { params: params(f) });
  }
  porComercio(f: Filtros = {}): Observable<ResumenComercio[]> {
    return this.http.get<ResumenComercio[]>(`${this.url}/reportes/por-comercio`, { params: params(f) });
  }
  porMarca(f: Filtros = {}): Observable<ResumenMarca[]> {
    return this.http.get<ResumenMarca[]>(`${this.url}/reportes/por-marca`, { params: params(f) });
  }
  conciliacion(fecha?: string): Observable<HallazgoConciliacion[]> {
    return this.http.get<HallazgoConciliacion[]>(`${this.url}/reportes/conciliacion`, { params: params({ fecha }) });
  }
}
