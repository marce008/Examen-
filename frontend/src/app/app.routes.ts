import { Routes } from '@angular/router';
import { adminGuard, authGuard, invitadoGuard } from './core/auth.guard';
import { LoginComponent } from './paginas/login.component';
import { MarcoComponent } from './paginas/marco.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [invitadoGuard], title: 'Ingresar · Servicio Técnico' },
  { path: 'registro', canActivate: [invitadoGuard], loadComponent: () => import('./paginas/registro.component').then(m => m.RegistroComponent), title: 'Crear cuenta · Servicio Técnico' },
  {
    path: '',
    component: MarcoComponent,
    canActivate: [authGuard],
    children: [
      { path: 'ordenes-reparacion', loadComponent: () => import('./paginas/ordenes-reparacion.component').then(m => m.OrdenesReparacionComponent), title: 'Órdenes · Servicio Técnico' },
      { path: 'carga', loadComponent: () => import('./paginas/carga.component').then(m => m.CargaComponent), title: 'Carga CSV · Servicio Técnico' },
      { path: 'marcas', loadComponent: () => import('./paginas/marcas.component').then(m => m.MarcasComponent), title: 'Marcas · Servicio Técnico' },
      { path: 'usuarios', canActivate: [adminGuard], loadComponent: () => import('./paginas/usuarios.component').then(m => m.UsuariosComponent), title: 'Usuarios · Servicio Técnico' },
      { path: '', pathMatch: 'full', redirectTo: 'ordenes-reparacion' },
    ],
  },
  { path: '**', redirectTo: '' },
];
