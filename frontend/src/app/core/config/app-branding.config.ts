import { InjectionToken } from '@angular/core';
import { environment } from '../../../environments/environment';

export interface AppBrandingConfig {
  readonly nombreComercial: string;
  readonly version: string;
  readonly monedaDefecto: string;
  readonly zonaHorariaDefecto: string;
}

export const APP_BRANDING_DEFAULT: AppBrandingConfig = {
  nombreComercial: environment.nombreComercial,
  version: environment.version,
  monedaDefecto: 'PEN',
  zonaHorariaDefecto: 'America/Lima',
};

export const APP_BRANDING = new InjectionToken<AppBrandingConfig>('APP_BRANDING', {
  providedIn: 'root',
  factory: () => APP_BRANDING_DEFAULT,
});
