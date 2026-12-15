import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { ErrorCampoComponent } from '../compartido/error-campo.component';
import { Notificaciones } from '../compartido/notificaciones';
import { MarcaService, OrdenReparacionService } from '../core/api.service';
import { aplicarErroresServidor, mensajeError } from '../core/errores';
import { ESTADOS_ORDEN, EstadoOrden, Marca, OrdenReparacion, OrdenReparacionRequest } from '../core/modelos';

@Component({
  selector: 'app-ordenes-reparacion',
  imports: [ReactiveFormsModule, ErrorCampoComponent, CurrencyPipe],
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Servicio Técnico de Celulares</h1>
        <p>Gestión de órdenes de reparación por marca. Las órdenes en estado <span class="etiqueta etq-verde">ENTREGADA</span> no se pueden editar ni eliminar.</p>
      </div>
      <div class="acciones-cabecera">
        <button class="btn btn-linea" type="button" (click)="abrirNuevaMarca()">+ Nueva marca</button>
        <button class="btn" type="button" (click)="abrirNuevo()">+ Nueva orden</button>
      </div>
    </header>

    <section class="cifras">
      <div class="cifra" style="--c: var(--acento)"><strong>{{ ordenes().length }}</strong><span>órdenes listadas</span></div>
      <div class="cifra" style="--c: var(--azul)"><strong>{{ recibidas() }}</strong><span>recibidas</span></div>
      <div class="cifra" style="--c: #f59e0b"><strong>{{ reparadas() }}</strong><span>reparadas</span></div>
      <div class="cifra" style="--c: var(--verde)"><strong>{{ entregadas() }}</strong><span>entregadas</span></div>
    </section>

    <div class="barra-filtros filtros">
      <input type="search" [formControl]="busqueda" placeholder="Buscar por código, cliente, IMEI o marca…" aria-label="Buscar">
      <select [formControl]="filtroEstado" aria-label="Filtrar por estado">
        <option value="">Todos los estados</option>
        @for (e of estados; track e.valor) { <option [value]="e.valor">{{ e.nombre }}</option> }
      </select>
    </div>

    <section class="tarjeta tabla-envoltura">
      <table>
        <thead>
          <tr>
            <th>Código</th>
            <th>Cliente</th>
            <th>Marca</th>
            <th>IMEI</th>
            <th>Ingreso</th>
            <th>Costo</th>
            <th>Estado</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          @for (o of ordenes(); track o.id) {
            <tr>
              <td class="mono"><strong>{{ o.codigo }}</strong></td>
              <td>{{ o.clienteNombre }}</td>
              <td>
                <span>{{ o.marcaNombre }}</span>
                <small class="secundario block">Garantía {{ o.marcaGarantiaDias }} días</small>
              </td>
              <td class="mono">{{ o.imei }}</td>
              <td>{{ o.fechaIngreso }}</td>
              <td>{{ o.costo | currency:'USD':'symbol':'1.2-2' }}</td>
              <td>
                <span class="etiqueta"
                      [class.etq-azul]="o.estado === 'RECIBIDA'"
                      [class.etq-violeta]="o.estado === 'REPARADA'"
                      [class.etq-verde]="o.estado === 'ENTREGADA'">
                  {{ o.estado }}
                </span>
              </td>
              <td>
                <div class="acciones">
                  <button class="btn btn-linea btn-chico" type="button" (click)="abrirEdicion(o)">Editar</button>
                  <button class="btn btn-peligro btn-chico" type="button" (click)="confirmarBorrado.set(o)">Eliminar</button>
                </div>
              </td>
            </tr>
          } @empty {
            <tr>
              <td colspan="8" class="vacio">
                {{ cargando() ? 'Cargando órdenes…' : 'No hay órdenes de reparación que coincidan.' }}
              </td>
            </tr>
          }
        </tbody>
      </table>
    </section>

    <!-- ============ Formulario crear / editar orden ============ -->
    @if (dialogo()) {
      <div class="velo" (click)="cerrar()">
        <form class="dialogo" [formGroup]="form" (ngSubmit)="guardar()" (click)="$event.stopPropagation()" novalidate>
          <div class="dialogo-cabecera">
            <div>
              <h2>{{ editando() ? 'Editar orden ' + editando()!.codigo : 'Nueva orden de reparación' }}</h2>
              <p class="secundario">Los campos con * son obligatorios.</p>
            </div>
            <button class="cerrar" type="button" (click)="cerrar()" aria-label="Cerrar">×</button>
          </div>

          <div class="dialogo-cuerpo">
            @if (errorGeneral()) { <div class="aviso aviso-error" role="alert">{{ errorGeneral() }}</div> }

            <div class="rejilla">
              <div class="campo">
                <label for="codigo">Código *</label>
                <input id="codigo" formControlName="codigo" placeholder="REP-0001" [class.invalido]="invalido('codigo')">
                <app-error-campo [control]="form.controls.codigo" nombre="El código" />
              </div>

              <div class="campo">
                <label for="marcaId">Marca *</label>
                <select id="marcaId" formControlName="marcaId" [class.invalido]="invalido('marcaId')">
                  <option [ngValue]="null" disabled>Elige una marca…</option>
                  @for (m of marcas(); track m.id) {
                    <option [ngValue]="m.id">{{ m.nombre }} ({{ m.garantiaDias }} días)</option>
                  }
                </select>
                <app-error-campo [control]="form.controls.marcaId" nombre="La marca" />
              </div>

              <div class="campo ancho">
                <label for="clienteNombre">Nombre del cliente *</label>
                <input id="clienteNombre" formControlName="clienteNombre" placeholder="Ej. Carlos Mendoza" [class.invalido]="invalido('clienteNombre')">
                <app-error-campo [control]="form.controls.clienteNombre" nombre="El nombre del cliente" />
              </div>

              <div class="campo">
                <label for="imei">IMEI (15 dígitos) *</label>
                <input id="imei" formControlName="imei" placeholder="356938035643809" maxlength="15" [class.invalido]="invalido('imei')">
                <app-error-campo [control]="form.controls.imei" nombre="El IMEI" />
              </div>

              <div class="campo">
                <label for="fechaIngreso">Fecha de ingreso *</label>
                <input id="fechaIngreso" type="date" formControlName="fechaIngreso" [class.invalido]="invalido('fechaIngreso')">
                <app-error-campo [control]="form.controls.fechaIngreso" nombre="La fecha de ingreso" />
              </div>

              <div class="campo">
                <label for="costo">Costo (USD) *</label>
                <input id="costo" type="number" step="0.01" min="0" formControlName="costo" [class.invalido]="invalido('costo')">
                <app-error-campo [control]="form.controls.costo" nombre="El costo" />
              </div>

              <div class="campo">
                <label for="estado">Estado *</label>
                <select id="estado" formControlName="estado" [class.invalido]="invalido('estado')">
                  @for (e of estados; track e.valor) { <option [value]="e.valor">{{ e.nombre }}</option> }
                </select>
                <app-error-campo [control]="form.controls.estado" nombre="El estado" />
              </div>
            </div>
          </div>

          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="cerrar()">Cancelar</button>
            <button class="btn" type="submit" [disabled]="form.invalid || guardando()">
              {{ guardando() ? 'Guardando…' : 'Guardar' }}
            </button>
          </div>
        </form>
      </div>
    }

    <!-- ============ Confirmación de eliminación ============ -->
    @if (confirmarBorrado()) {
      <div class="velo" (click)="confirmarBorrado.set(null)">
        <div class="dialogo dialogo-chico" (click)="$event.stopPropagation()">
          <div class="dialogo-cabecera">
            <h2>Eliminar orden</h2>
            <button class="cerrar" type="button" (click)="confirmarBorrado.set(null)" aria-label="Cerrar">×</button>
          </div>
          <div class="dialogo-cuerpo">
            <p>¿Seguro que deseas eliminar la orden <strong>{{ confirmarBorrado()!.codigo }}</strong> de <strong>{{ confirmarBorrado()!.clienteNombre }}</strong>?</p>
            <p class="secundario">Solo el rol Administrador puede eliminar órdenes, y las órdenes ENTREGADAS no se pueden eliminar.</p>
          </div>
          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="confirmarBorrado.set(null)">Cancelar</button>
            <button class="btn btn-peligro" type="button" [disabled]="eliminando()" (click)="eliminar()">
              {{ eliminando() ? 'Eliminando…' : 'Eliminar' }}
            </button>
          </div>
        </div>
      </div>
    }

    <!-- ============ Diálogo nueva marca ============ -->
    @if (dialogoMarca()) {
      <div class="velo" (click)="dialogoMarca.set(false)">
        <form class="dialogo dialogo-chico" [formGroup]="formMarca" (ngSubmit)="guardarMarca()" (click)="$event.stopPropagation()" novalidate>
          <div class="dialogo-cabecera">
            <h2>Nueva marca</h2>
            <button class="cerrar" type="button" (click)="dialogoMarca.set(false)" aria-label="Cerrar">×</button>
          </div>
          <div class="dialogo-cuerpo">
            @if (errorMarca()) { <div class="aviso aviso-error" role="alert">{{ errorMarca() }}</div> }
            <div class="campo">
              <label for="marcaNombre">Nombre *</label>
              <input id="marcaNombre" formControlName="nombre" placeholder="Ej. Realme" [class.invalido]="invalidoMarca('nombre')">
              <app-error-campo [control]="formMarca.controls.nombre" nombre="El nombre" />
            </div>
            <div class="campo">
              <label for="garantiaDias">Días de garantía (0 a 365) *</label>
              <input id="garantiaDias" type="number" min="0" max="365" formControlName="garantiaDias" [class.invalido]="invalidoMarca('garantiaDias')">
              <app-error-campo [control]="formMarca.controls.garantiaDias" nombre="La garantía" />
            </div>
          </div>
          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="dialogoMarca.set(false)">Cancelar</button>
            <button class="btn" type="submit" [disabled]="formMarca.invalid || guardandoMarca()">Guardar marca</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: `
    .acciones-cabecera { display: flex; gap: .6rem; flex-wrap: wrap; }
    .tabla-envoltura { overflow-x: auto; padding: 0; }
    table { width: 100%; border-collapse: collapse; }
    th, td { padding: .85rem 1rem; text-align: left; border-bottom: 1px solid var(--borde); font-size: .92rem; }
    th { color: var(--texto-2); font-weight: 600; font-size: .8rem; text-transform: uppercase; letter-spacing: .04em; }
    .block { display: block; font-size: .78rem; }
    .acciones { display: flex; gap: .4rem; }
    .vacio { text-align: center; padding: 2.5rem 1rem; color: var(--texto-2); }
    .dialogo-chico { max-width: 460px; }
  `,
})
export class OrdenesReparacionComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly ordenService = inject(OrdenReparacionService);
  private readonly marcaService = inject(MarcaService);
  private readonly toast = inject(Notificaciones);

  readonly estados = ESTADOS_ORDEN;
  readonly ordenes = signal<OrdenReparacion[]>([]);
  readonly marcas = signal<Marca[]>([]);
  readonly cargando = signal(true);

  readonly recibidas = computed(() => this.ordenes().filter(o => o.estado === 'RECIBIDA').length);
  readonly reparadas = computed(() => this.ordenes().filter(o => o.estado === 'REPARADA').length);
  readonly entregadas = computed(() => this.ordenes().filter(o => o.estado === 'ENTREGADA').length);

  readonly busqueda = new FormControl('', { nonNullable: true });
  readonly filtroEstado = new FormControl('', { nonNullable: true });

  readonly dialogo = signal(false);
  readonly editando = signal<OrdenReparacion | null>(null);
  readonly guardando = signal(false);
  readonly errorGeneral = signal<string | null>(null);

  readonly confirmarBorrado = signal<OrdenReparacion | null>(null);
  readonly eliminando = signal(false);

  readonly dialogoMarca = signal(false);
  readonly guardandoMarca = signal(false);
  readonly errorMarca = signal<string | null>(null);

  readonly form = this.fb.group({
    codigo: ['', [Validators.required, Validators.pattern(/^REP-[0-9]{4}$/)]],
    clienteNombre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    imei: ['', [Validators.required, Validators.pattern(/^[0-9]{15}$/)]],
    fechaIngreso: [new Date().toISOString().slice(0, 10), [Validators.required]],
    costo: [0, [Validators.required, Validators.min(0)]],
    estado: ['RECIBIDA' as EstadoOrden, [Validators.required]],
    marcaId: [null as number | null, [Validators.required]],
  });

  readonly formMarca = this.fb.group({
    nombre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(80)]],
    garantiaDias: [180, [Validators.required, Validators.min(0), Validators.max(365)]],
  });

  ngOnInit(): void {
    this.cargarMarcas();
    this.cargarOrdenes();

    this.busqueda.valueChanges.pipe(debounceTime(250), distinctUntilChanged()).subscribe(() => this.cargarOrdenes());
    this.filtroEstado.valueChanges.subscribe(() => this.cargarOrdenes());
  }

  cargarMarcas(): void {
    this.marcaService.listar().subscribe({
      next: lista => this.marcas.set(lista),
      error: (err: HttpErrorResponse) => this.toast.error(mensajeError(err)),
    });
  }

  cargarOrdenes(): void {
    this.cargando.set(true);
    this.ordenService.listar(this.busqueda.value, this.filtroEstado.value).subscribe({
      next: lista => {
        this.ordenes.set(lista);
        this.cargando.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.cargando.set(false);
        this.toast.error(mensajeError(err));
      },
    });
  }

  abrirNuevo(): void {
    this.editando.set(null);
    this.errorGeneral.set(null);
    this.form.reset({
      codigo: '',
      clienteNombre: '',
      imei: '',
      fechaIngreso: new Date().toISOString().slice(0, 10),
      costo: 0,
      estado: 'RECIBIDA',
      marcaId: this.marcas()[0]?.id ?? null,
    });
    this.dialogo.set(true);
  }

  abrirEdicion(orden: OrdenReparacion): void {
    this.editando.set(orden);
    this.errorGeneral.set(null);
    this.form.reset({
      codigo: orden.codigo,
      clienteNombre: orden.clienteNombre,
      imei: orden.imei,
      fechaIngreso: orden.fechaIngreso,
      costo: orden.costo,
      estado: orden.estado,
      marcaId: orden.marcaId,
    });
    this.dialogo.set(true);
  }

  cerrar(): void {
    this.dialogo.set(false);
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.errorGeneral.set(null);

    const v = this.form.getRawValue();
    const payload: OrdenReparacionRequest = {
      codigo: (v.codigo ?? '').trim().toUpperCase(),
      clienteNombre: (v.clienteNombre ?? '').trim(),
      imei: (v.imei ?? '').trim(),
      fechaIngreso: v.fechaIngreso ?? '',
      costo: Number(v.costo),
      estado: v.estado ?? 'RECIBIDA',
      marcaId: Number(v.marcaId),
    };

    const actual = this.editando();
    const peticion = actual
      ? this.ordenService.actualizar(actual.id, payload)
      : this.ordenService.crear(payload);

    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        this.dialogo.set(false);
        this.toast.ok(actual ? 'Orden actualizada correctamente.' : 'Orden registrada correctamente.');
        this.cargarOrdenes();
      },
      error: (err: HttpErrorResponse) => {
        this.guardando.set(false);
        this.errorGeneral.set(aplicarErroresServidor(this.form, err));
      },
    });
  }

  eliminar(): void {
    const objetivo = this.confirmarBorrado();
    if (!objetivo) return;
    this.eliminando.set(true);
    this.ordenService.eliminar(objetivo.id).subscribe({
      next: () => {
        this.eliminando.set(false);
        this.confirmarBorrado.set(null);
        this.toast.ok(`Orden ${objetivo.codigo} eliminada.`);
        this.cargarOrdenes();
      },
      error: (err: HttpErrorResponse) => {
        this.eliminando.set(false);
        this.confirmarBorrado.set(null);
        this.toast.error(mensajeError(err));
      },
    });
  }

  abrirNuevaMarca(): void {
    this.errorMarca.set(null);
    this.formMarca.reset({ nombre: '', garantiaDias: 180 });
    this.dialogoMarca.set(true);
  }

  invalidoMarca(campo: keyof typeof this.formMarca.controls): boolean {
    const c = this.formMarca.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  guardarMarca(): void {
    if (this.formMarca.invalid) {
      this.formMarca.markAllAsTouched();
      return;
    }
    this.guardandoMarca.set(true);
    this.errorMarca.set(null);
    const v = this.formMarca.getRawValue();
    this.marcaService.crear({ nombre: (v.nombre ?? '').trim(), garantiaDias: Number(v.garantiaDias) }).subscribe({
      next: () => {
        this.guardandoMarca.set(false);
        this.dialogoMarca.set(false);
        this.toast.ok('Marca creada correctamente.');
        this.cargarMarcas();
      },
      error: (err: HttpErrorResponse) => {
        this.guardandoMarca.set(false);
        this.errorMarca.set(aplicarErroresServidor(this.formMarca, err));
      },
    });
  }
}
