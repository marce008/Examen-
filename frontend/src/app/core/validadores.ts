import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Cédula ecuatoriana: provincia 01–24, tercer dígito < 6 y dígito verificador por módulo 10. */
export const cedula: ValidatorFn = (c: AbstractControl): ValidationErrors | null => {
  const v = (c.value ?? '').trim();
  if (!v) return null;
  if (!/^\d{10}$/.test(v)) return { cedula: 'La cédula tiene 10 dígitos.' };
  const provincia = Number(v.slice(0, 2));
  if (provincia < 1 || provincia > 24) return { cedula: 'Los dos primeros dígitos (provincia) deben ir de 01 a 24.' };
  if (Number(v[2]) >= 6) return { cedula: 'El tercer dígito debe ser menor que 6.' };
  let suma = 0;
  for (let i = 0; i < 9; i++) {
    let d = Number(v[i]) * (i % 2 === 0 ? 2 : 1);
    if (d > 9) d -= 9;
    suma += d;
  }
  const verificador = (10 - (suma % 10)) % 10;
  return verificador === Number(v[9]) ? null : { cedula: 'La cédula no es válida (dígito verificador incorrecto).' };
};

const PROVINCIAS = ['Azuay', 'Bolívar', 'Cañar', 'Carchi', 'Cotopaxi', 'Chimborazo', 'El Oro', 'Esmeraldas',
  'Guayas', 'Imbabura', 'Loja', 'Los Ríos', 'Manabí', 'Morona Santiago', 'Napo', 'Pastaza', 'Pichincha',
  'Tungurahua', 'Zamora Chinchipe', 'Galápagos', 'Sucumbíos', 'Orellana', 'Santo Domingo de los Tsáchilas',
  'Santa Elena'];

export function provinciaDeCedula(valor: string): string {
  return PROVINCIAS[Number((valor ?? '').slice(0, 2)) - 1] ?? '';
}

/** Contraseña: al menos una letra y un número (igual que el backend). */
export const claveSegura: ValidatorFn = (c: AbstractControl): ValidationErrors | null => {
  const v: string = c.value ?? '';
  if (!v) return null;
  return /[A-Za-z]/.test(v) && /\d/.test(v) ? null : { clave: 'La contraseña debe tener al menos una letra y un número.' };
};

/** En un FormGroup: la confirmación debe coincidir con la contraseña. */
export const clavesIguales: ValidatorFn = (g: AbstractControl): ValidationErrors | null => {
  const clave = g.get('password')?.value;
  const conf = g.get('confirmacion')?.value;
  return !conf || clave === conf ? null : { distinta: 'Las contraseñas no coinciden.' };
};
