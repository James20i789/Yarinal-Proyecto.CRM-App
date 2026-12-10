import { HttpErrorResponse } from '@angular/common/http';

export interface DatabaseHealth {
  readonly estado: 'UP' | 'DOWN';
  readonly motor: string;
  readonly latenciaMs: number;
}

export interface HealthStatus {
  readonly estado: 'UP' | 'DOWN';
  readonly nombreComercial: string;
  readonly version: string;
  readonly perfilActivo: string;
  readonly timestampUtc: string;
  readonly baseDatos: DatabaseHealth;
}

export interface PageResponse<T> {
  readonly content: readonly T[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
  readonly first: boolean;
  readonly last: boolean;
}

export interface CampoValidacionError {
  readonly campo: string;
  readonly mensaje: string;
}

export interface ProblemDetailError {
  readonly type?: string;
  readonly title: string;
  readonly status: number;
  readonly detail: string;
  readonly instance?: string;
  readonly timestamp?: string;
  readonly bloqueadoHasta?: string;
  readonly errores?: readonly CampoValidacionError[];
}

export function extraerProblemDetail(error: unknown): ProblemDetailError | null {
  if (error instanceof HttpErrorResponse && error.error && typeof error.error === 'object') {
    const candidato = error.error as Partial<ProblemDetailError>;
    if (typeof candidato.detail === 'string' && typeof candidato.status === 'number') {
      return {
        type: candidato.type,
        title: candidato.title ?? 'Error',
        status: candidato.status,
        detail: candidato.detail,
        instance: candidato.instance,
        timestamp: candidato.timestamp,
        bloqueadoHasta: candidato.bloqueadoHasta,
        errores: Array.isArray(candidato.errores) ? candidato.errores : undefined,
      };
    }
  }
  return null;
}

export function extraerMensajeError(error: unknown, respaldo: string): string {
  const problem = extraerProblemDetail(error);
  if (problem) {
    if (problem.errores && problem.errores.length > 0) {
      const detalleCampos = problem.errores.map((e) => `${e.campo}: ${e.mensaje}`).join(' · ');
      return `${problem.detail} (${detalleCampos})`;
    }
    return problem.detail;
  }
  return respaldo;
}
