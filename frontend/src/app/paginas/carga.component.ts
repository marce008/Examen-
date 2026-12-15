import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { Notificaciones } from '../compartido/notificaciones';
import { CargaService } from '../core/api.service';
import { mensajeError } from '../core/errores';
import { ResultadoCarga } from '../core/modelos';

type TipoCarga = 'ordenes' | 'marcas';

interface FilaVista {
  fila: number;
  clave: string;
  duplicadoLocal: boolean;
  datos: Record<string, string | number>;
  resumen: string;
}

@Component({
  selector: 'app-carga',
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Carga Masiva por CSV</h1>
        <p>Importa lotes de órdenes de reparación o marcas desde un archivo CSV. No se permiten códigos ni nombres duplicados.</p>
      </div>
      <button class="btn btn-linea" type="button" (click)="descargarPlantilla()">Descargar plantilla CSV</button>
    </header>

    <section class="tarjeta panel-carga">
      <div class="controles-carga">
        <div class="campo">
          <label for="tipo">Tipo de carga</label>
          <select id="tipo" [value]="tipo()" (change)="cambiarTipo($any($event.target).value)">
            <option value="ordenes">Órdenes de reparación</option>
            <option value="marcas">Marcas de celulares</option>
          </select>
        </div>

        <div class="campo">
          <label for="archivo">Archivo CSV</label>
          <input id="archivo" type="file" accept=".csv,text/csv" (change)="leerArchivo($event)">
        </div>

        <button class="btn" type="button"
                [disabled]="filas().length === 0 || hayDuplicadosLocales() || enviando()"
                (click)="subir()">
          {{ enviando() ? 'Subiendo a PostgreSQL…' : 'Subir lote (' + filas().length + ')' }}
        </button>
      </div>

      <p class="secundario ayuda-csv">
        @if (tipo() === 'ordenes') {
          Columnas requeridas: <code>codigo,clienteNombre,imei,fechaIngreso,costo,estado,marcaNombre</code>
        } @else {
          Columnas requeridas: <code>nombre,garantiaDias</code>
        }
      </p>

      @if (hayDuplicadosLocales()) {
        <div class="aviso aviso-error" role="alert">
          Se detectaron {{ duplicadosCount() }} fila(s) con {{ tipo() === 'ordenes' ? 'código' : 'nombre' }} duplicado dentro del CSV. Corrige el archivo antes de subirlo.
        </div>
      }

      @if (errorCarga()) {
        <div class="aviso aviso-error" role="alert">{{ errorCarga() }}</div>
      }
    </section>

    @if (filas().length > 0 && !resultado()) {
      <section class="tarjeta tabla-envoltura espacio-arriba">
        <table>
          <thead>
            <tr>
              <th>Fila</th>
              <th>{{ tipo() === 'ordenes' ? 'Código' : 'Marca' }}</th>
              <th>Detalle</th>
              <th>Validación previa</th>
            </tr>
          </thead>
          <tbody>
            @for (f of filas(); track f.fila) {
              <tr [class.fila-dup]="f.duplicadoLocal">
                <td class="mono">{{ f.fila }}</td>
                <td class="mono"><strong>{{ f.clave }}</strong></td>
                <td>{{ f.resumen }}</td>
                <td>
                  @if (f.duplicadoLocal) {
                    <span class="etiqueta etq-rojo">Duplicado en CSV</span>
                  } @else {
                    <span class="etiqueta etq-azul">Listo</span>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </section>
    }

    @if (resultado()) {
      @if (resultado()!.errores > 0) {
        <div class="aviso aviso-error espacio-arriba" role="alert">
          Hubo {{ resultado()!.errores }} error(es) al subir los datos a la base de datos ({{ resultado()!.correctas }} de {{ resultado()!.recibidas }} guardados). Revisa el detalle de cada fila abajo.
        </div>
      } @else {
        <div class="aviso aviso-ok espacio-arriba" role="status">
          Carga completada sin errores: {{ resultado()!.correctas }} registro(s) guardados en la base de datos.
        </div>
      }

      <section class="cifras espacio-arriba">
        <div class="cifra" style="--c: var(--acento)"><strong>{{ resultado()!.recibidas }}</strong><span>recibidas</span></div>
        <div class="cifra" style="--c: var(--verde)"><strong>{{ resultado()!.correctas }}</strong><span>guardadas en BD</span></div>
        <div class="cifra" style="--c: var(--rojo)"><strong>{{ resultado()!.errores }}</strong><span>con error</span></div>
        <div class="cifra" style="--c: var(--azul)"><strong>{{ resultado()!.tiempoServidorMs.toFixed(2) }} ms</strong><span>tiempo BD (servidor)</span></div>
        <div class="cifra" style="--c: #f59e0b"><strong>{{ tiempoTotalMs().toFixed(0) }} ms</strong><span>tiempo total (red + BD)</span></div>
        <div class="cifra" style="--c: var(--indigo)"><strong>{{ tasaExito() }}%</strong><span>tasa de éxito</span></div>
      </section>

      <section class="tarjeta tabla-envoltura">
        <table>
          <thead>
            <tr>
              <th>Fila</th>
              <th>Estado</th>
              <th>ID</th>
              <th>Mensaje</th>
            </tr>
          </thead>
          <tbody>
            @for (r of resultado()!.resultados; track r.fila) {
              <tr [class.fila-dup]="!r.correcto">
                <td class="mono">{{ r.fila }}</td>
                <td>
                  <span class="etiqueta" [class.etq-verde]="r.correcto" [class.etq-rojo]="!r.correcto">
                    {{ r.correcto ? 'OK' : 'ERROR' }}
                  </span>
                </td>
                <td class="mono">{{ r.id ?? '—' }}</td>
                <td>{{ r.mensaje }}</td>
              </tr>
            }
          </tbody>
        </table>
      </section>
    }
  `,
  styles: `
    .panel-carga { padding: 1.25rem; }
    .controles-carga { display: flex; gap: 1rem; align-items: flex-end; flex-wrap: wrap; }
    .controles-carga .campo { min-width: 220px; margin-bottom: 0; }
    .ayuda-csv { margin-top: .8rem; font-size: .86rem; }
    .espacio-arriba { margin-top: 1.25rem; }
    .tabla-envoltura { overflow-x: auto; padding: 0; }
    table { width: 100%; border-collapse: collapse; }
    th, td { padding: .75rem 1rem; text-align: left; border-bottom: 1px solid var(--borde); font-size: .9rem; }
    th { color: var(--texto-2); font-weight: 600; font-size: .78rem; text-transform: uppercase; }
    .fila-dup { background: rgba(248, 113, 113, .08); }
    .aviso-ok { background: rgba(52, 211, 153, .12); border: 1px solid rgba(52, 211, 153, .35); color: var(--verde); padding: .85rem 1rem; border-radius: 10px; }
  `,
})
export class CargaComponent {
  private readonly cargaService = inject(CargaService);
  private readonly toast = inject(Notificaciones);

  readonly tipo = signal<TipoCarga>('ordenes');
  readonly filas = signal<FilaVista[]>([]);
  readonly enviando = signal(false);
  readonly resultado = signal<ResultadoCarga | null>(null);
  readonly errorCarga = signal<string | null>(null);
  readonly tiempoTotalMs = signal(0);

  readonly duplicadosCount = computed(() => this.filas().filter(f => f.duplicadoLocal).length);
  readonly hayDuplicadosLocales = computed(() => this.duplicadosCount() > 0);
  readonly tasaExito = computed(() => {
    const r = this.resultado();
    if (!r || r.recibidas === 0) return 0;
    return Math.round((r.correctas / r.recibidas) * 100);
  });

  cambiarTipo(nuevo: TipoCarga): void {
    this.tipo.set(nuevo);
    this.filas.set([]);
    this.resultado.set(null);
    this.errorCarga.set(null);
  }

  leerArchivo(ev: Event): void {
    const input = ev.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo) return;

    const lector = new FileReader();
    lector.onload = () => {
      const texto = String(lector.result ?? '').replace(/^\uFEFF/, '');
      this.parsearCsv(texto);
    };
    lector.readAsText(archivo, 'UTF-8');
  }

  private parsearCsv(texto: string): void {
    this.resultado.set(null);
    this.errorCarga.set(null);
    const lineas = texto.split(/\r?\n/).map(l => l.trim()).filter(Boolean);
    if (lineas.length < 2) {
      this.toast.error('El CSV debe tener cabecera y al menos una fila de datos.');
      this.filas.set([]);
      return;
    }

    const sep = lineas[0].includes(';') && !lineas[0].includes(',') ? ';' : ',';
    const cabeceras = lineas[0].split(sep).map(c => c.trim());
    const vistas = new Set<string>();
    const salida: FilaVista[] = [];

    for (let i = 1; i < lineas.length; i++) {
      const cols = lineas[i].split(sep).map(c => c.trim().replace(/^"|"$/g, ''));
      const mapa: Record<string, string> = {};
      cabeceras.forEach((h, idx) => { mapa[h] = cols[idx] ?? ''; });

      if (this.tipo() === 'ordenes') {
        const codigo = (mapa['codigo'] ?? '').toUpperCase();
        const dup = codigo !== '' && vistas.has(codigo);
        if (codigo) vistas.add(codigo);
        salida.push({
          fila: i,
          clave: codigo || '(vacío)',
          duplicadoLocal: dup,
          datos: {
            fila: i,
            codigo,
            clienteNombre: mapa['clienteNombre'] ?? '',
            imei: mapa['imei'] ?? '',
            fechaIngreso: mapa['fechaIngreso'] ?? '',
            costo: Number(mapa['costo'] ?? 0),
            estado: (mapa['estado'] ?? 'RECIBIDA').toUpperCase(),
            marcaNombre: mapa['marcaNombre'] ?? '',
          },
          resumen: `${mapa['clienteNombre'] ?? ''} · ${mapa['marcaNombre'] ?? ''} · $${mapa['costo'] ?? '0'} (${mapa['estado'] ?? ''})`,
        });
      } else {
        const nombre = mapa['nombre'] ?? '';
        const norm = nombre.toLowerCase();
        const dup = norm !== '' && vistas.has(norm);
        if (norm) vistas.add(norm);
        salida.push({
          fila: i,
          clave: nombre || '(vacío)',
          duplicadoLocal: dup,
          datos: {
            fila: i,
            nombre,
            garantiaDias: Number(mapa['garantiaDias'] ?? 0),
          },
          resumen: `Garantía: ${mapa['garantiaDias'] ?? '0'} días`,
        });
      }
    }
    this.filas.set(salida);
  }

  subir(): void {
    if (this.filas().length === 0 || this.hayDuplicadosLocales()) return;
    this.enviando.set(true);
    this.errorCarga.set(null);
    const inicioCliente = performance.now();
    const payload = this.filas().map(f => f.datos);

    this.cargaService.enviar(this.tipo(), payload).subscribe({
      next: res => {
        this.enviando.set(false);
        this.tiempoTotalMs.set(performance.now() - inicioCliente);
        this.resultado.set(res);
        if (res.errores === 0) {
          this.toast.ok(`Carga exitosa: ${res.correctas} registro(s) en ${res.tiempoServidorMs.toFixed(1)} ms.`);
        } else {
          const primerError = res.resultados.find(r => !r.correcto)?.mensaje ?? 'Revisa las filas marcadas.';
          this.toast.error(`Error en carga: ${res.errores} fila(s) fallaron. ${primerError}`);
        }
      },
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        const msg = mensajeError(err);
        this.errorCarga.set(`Error al subir datos a la base de datos: ${msg}`);
        this.toast.error(msg);
      },
    });
  }

  descargarPlantilla(): void {
    const contenido = this.tipo() === 'ordenes'
      ? [
          'codigo,clienteNombre,imei,fechaIngreso,costo,estado,marcaNombre',
          'REP-0030,Lucía Fernández,354455667788991,2026-12-15,48.50,RECIBIDA,Samsung',
          'REP-0031,Jorge Castro,354455667788992,2026-12-15,95.00,REPARADA,Apple',
        ].join('\n')
      : [
          'nombre,garantiaDias',
          'Oppo,180',
          'Honor,365',
        ].join('\n');

    const blob = new Blob([contenido], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = this.tipo() === 'ordenes' ? 'plantilla-ordenes.csv' : 'plantilla-marcas.csv';
    a.click();
    URL.revokeObjectURL(url);
  }
}
