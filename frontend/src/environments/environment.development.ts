export interface AppEnvironment {
  readonly production: boolean;
  readonly nombreComercial: string;
  readonly version: string;
  readonly apiBaseUrl: string;
  readonly swaggerUrl: string;
}

export const environment: AppEnvironment = {
  production: false,
  nombreComercial: 'Yarinal CRM App',
  version: '0.4.0',
  apiBaseUrl: '/api/v1',
  swaggerUrl: 'http://localhost:8080/swagger-ui.html',
};
