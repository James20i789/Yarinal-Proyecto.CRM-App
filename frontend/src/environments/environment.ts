export interface AppEnvironment {
  readonly production: boolean;
  readonly nombreComercial: string;
  readonly version: string;
  readonly apiBaseUrl: string;
  readonly swaggerUrl: string;
}

export const environment: AppEnvironment = {
  production: true,
  nombreComercial: 'Yarinal CRM App',
  version: '0.3.0',
  apiBaseUrl: '/api/v1',
  swaggerUrl: '/swagger-ui/index.html',
};
