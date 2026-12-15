import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ErrorCampoComponent } from '../compartido/error-campo.component';
import { Notificaciones } from '../compartido/notificaciones';
import { MarcaService } from '../core/api.service';
import { aplicarErroresServidor, mensajeError } from '../core/errores';
import { Marca } from '../core/modelos';

@Component({
  selector: 'app-marcas',
  imports: [ReactiveFormsModule, ErrorCampoComponent],
  template: `
    <header class="cabecera-pagina">
      <div>
        <h1>Marcas de Celulares</h1>
        <p>Catálogo de marcas disponibles para registrar órdenes de reparación.</p>
      </div>
      <button class="btn" type="button" (click)="abrirNuevo()">+ Nueva marca</button>
    </header>

    <section class="tarjeta tabla-envoltura">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Marca</th>
            <th>Garantía (días)</th>
          </tr>
        </thead>
        <tbody>
          @for (m of marcas(); track m.id) {
            <tr>
              <td class="mono">{{ m.id }}</td>
              <td><strong>{{ m.nombre }}</strong></td>
              <td>{{ m.garantiaDias }} días</td>
            </tr>
          } @empty {
            <tr><td colspan="3" class="vacio">No hay marcas registradas.</td></tr>
          }
        </tbody>
      </table>
    </section>

    @if (dialogo()) {
      <div class="velo" (click)="dialogo.set(false)">
        <form class="dialogo dialogo-chico" [formGroup]="form" (ngSubmit)="guardar()" (click)="$event.stopPropagation()" novalidate>
          <div class="dialogo-cabecera">
            <h2>Nueva marca</h2>
            <button class="cerrar" type="button" (click)="dialogo.set(false)" aria-label="Cerrar">×</button>
          </div>
          <div class="dialogo-cuerpo">
            @if (errorGeneral()) { <div class="aviso aviso-error" role="alert">{{ errorGeneral() }}</div> }
            <div class="campo">
              <label for="nombre">Nombre *</label>
              <input id="nombre" formControlName="nombre" placeholder="Ej. Realme" [class.invalido]="invalido('nombre')">
              <app-error-campo [control]="form.controls.nombre" nombre="El nombre" />
            </div>
            <div class="campo">
              <label for="garantiaDias">Días de garantía (0 a 365) *</label>
              <input id="garantiaDias" type="number" min="0" max="365" formControlName="garantiaDias" [class.invalido]="invalido('garantiaDias')">
              <app-error-campo [control]="form.controls.garantiaDias" nombre="La garantía" />
            </div>
          </div>
          <div class="dialogo-pie">
            <button class="btn btn-linea" type="button" (click)="dialogo.set(false)">Cancelar</button>
            <button class="btn" type="submit" [disabled]="form.invalid || guardando()">Guardar</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: `
    .tabla-envoltura { overflow-x: auto; padding: 0; }
    table { width: 100%; border-collapse: collapse; }
    th, td { padding: .85rem 1rem; text-align: left; border-bottom: 1px solid var(--borde); font-size: .92rem; }
    th { color: var(--texto-2); font-weight: 600; font-size: .8rem; text-transform: uppercase; letter-spacing: .04em; }
    .vacio { text-align: center; padding: 2rem 1rem; color: var(--texto-2); }
    .dialogo-chico { max-width: 440px; }
  `,
})
export class MarcasComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly marcaService = inject(MarcaService);
  private readonly toast = inject(Notificaciones);

  readonly marcas = signal<Marca[]>([]);
  readonly dialogo = signal(false);
  readonly guardando = signal(false);
  readonly errorGeneral = signal<string | null>(null);

  readonly form = this.fb.group({
    nombre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(80)]],
    garantiaDias: [180, [Validators.required, Validators.min(0), Validators.max(365)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.marcaService.listar().subscribe({
      next: lista => this.marcas.set(lista),
      error: (err: HttpErrorResponse) => this.toast.error(mensajeError(err)),
    });
  }

  abrirNuevo(): void {
    this.errorGeneral.set(null);
    this.form.reset({ nombre: '', garantiaDias: 180 });
    this.dialogo.set(true);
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
    this.marcaService.crear({ nombre: (v.nombre ?? '').trim(), garantiaDias: Number(v.garantiaDias) }).subscribe({
      next: () => {
        this.guardando.set(false);
        this.dialogo.set(false);
        this.toast.ok('Marca creada correctamente.');
        this.cargar();
      },
      error: (err: HttpErrorResponse) => {
        this.guardando.set(false);
        this.errorGeneral.set(aplicarErroresServidor(this.form, err));
      },
    });
  }
}
