/** Fecha local de hoy en formato ISO (yyyy-MM-dd), sin desfase por zona horaria. */
export function hoyIso(): string {
  const d = new Date();
  return aIso(d);
}

export function restarDias(iso: string, dias: number): string {
  const [y, m, d] = iso.split('-').map(Number);
  return aIso(new Date(y, m - 1, d - dias));
}

function aIso(d: Date): string {
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${dd}`;
}
