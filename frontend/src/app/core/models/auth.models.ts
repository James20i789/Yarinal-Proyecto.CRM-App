export interface LoginRequest {
  readonly username: string;
  readonly password: string;
}

export interface RefreshTokenRequest {
  readonly refreshToken?: string;
}

export interface UsuarioActual {
  readonly id: number;
  readonly username: string;
  readonly email: string;
  readonly nombreCompleto: string;
  readonly roles: readonly string[];
  readonly permisos: readonly string[];
}

export interface TokenResponse {
  readonly accessToken: string;
  readonly tokenType: string;
  readonly expiresIn: number;
  readonly expiresAt: string;
  readonly refreshToken: string;
  readonly usuario: UsuarioActual;
}

export interface MotivoAccesoDenegado {
  readonly ruta: string;
  readonly detalle: string;
  readonly timestampIso: string;
}
