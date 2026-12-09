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

export interface ProblemDetailError {
  readonly type?: string;
  readonly title: string;
  readonly status: number;
  readonly detail: string;
  readonly instance?: string;
  readonly timestamp?: string;
}
