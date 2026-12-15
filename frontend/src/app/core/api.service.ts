import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Marca, MarcaRequest, OrdenReparacion, ResultadoCarga, OrdenReparacionRequest, Usuario, UsuarioRequest } from './modelos';

const API = '/api/v1';

@Injectable({ providedIn: 'root' })
export class MarcaService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Marca[]> {
    return this.http.get<Marca[]>(`${API}/marcas`);
  }

  crear(datos: MarcaRequest): Observable<Marca> {
    return this.http.post<Marca>(`${API}/marcas`, datos);
  }
}

@Injectable({ providedIn: 'root' })
export class OrdenReparacionService {
  private readonly http = inject(HttpClient);

  listar(q = '', estado = ''): Observable<OrdenReparacion[]> {
    let params = new HttpParams();
    if (q.trim()) params = params.set('q', q.trim());
    if (estado) params = params.set('estado', estado);
    return this.http.get<OrdenReparacion[]>(`${API}/ordenes-reparacion`, { params });
  }

  buscarPorId(id: number): Observable<OrdenReparacion> {
    return this.http.get<OrdenReparacion>(`${API}/ordenes-reparacion/${id}`);
  }

  crear(datos: OrdenReparacionRequest): Observable<OrdenReparacion> {
    return this.http.post<OrdenReparacion>(`${API}/ordenes-reparacion`, datos);
  }

  actualizar(id: number, datos: OrdenReparacionRequest): Observable<OrdenReparacion> {
    return this.http.put<OrdenReparacion>(`${API}/ordenes-reparacion/${id}`, datos);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/ordenes-reparacion/${id}`);
  }
}

/** Solo para administradores: el backend responde 403 a los demás. */
@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${API}/usuarios`);
  }

  registrar(datos: UsuarioRequest): Observable<Usuario> {
    return this.http.post<Usuario>(`${API}/usuarios`, datos);
  }

  cambiarActivo(id: number, activo: boolean): Observable<Usuario> {
    return this.http.patch<Usuario>(`${API}/usuarios/${id}/activo`, { activo });
  }
}

@Injectable({ providedIn: 'root' })
export class CargaService {
  private readonly http = inject(HttpClient);

  enviar(tipo: 'ordenes' | 'marcas', filas: object[]): Observable<ResultadoCarga> {
    return this.http.post<ResultadoCarga>(`${API}/carga/${tipo}`, filas);
  }
}
