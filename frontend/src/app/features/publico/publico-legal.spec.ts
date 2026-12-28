import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NavbarComponent } from '../../layout/navbar/navbar.component';
import { DashboardComponent } from '../dashboard/dashboard.component';
import { NoEncontradoComponent } from './no-encontrado.component';
import { PrivacidadComponent } from './privacidad.component';
import { TerminosComponent } from './terminos.component';

describe('Paginas legales, 404 personalizada y pulido UI de produccion', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      imports: [
        PrivacidadComponent,
        TerminosComponent,
        NoEncontradoComponent,
        NavbarComponent,
        DashboardComponent,
      ],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  it('PrivacidadComponent muestra Ley 29733, derechos ARCO y aviso de cookie tecnica HttpOnly', () => {
    const fixture = TestBed.createComponent(PrivacidadComponent);
    fixture.detectChanges();
    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('Ley N.º 29733');
    expect(texto).toContain('ARCO');
    expect(texto).toContain('yarinal_refresh_token');
  });

  it('TerminosComponent aclara modo single-tenant y comprobantes internos no SUNAT', () => {
    const fixture = TestBed.createComponent(TerminosComponent);
    fixture.detectChanges();
    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('single-tenant');
    expect(texto).toContain('SUNAT');
  });

  it('NoEncontradoComponent renderiza pagina 404 personalizada con enlace principal', () => {
    const fixture = TestBed.createComponent(NoEncontradoComponent);
    fixture.detectChanges();
    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('Error 404');
    expect(texto).toContain('Página no encontrada');
  });

  it('NavbarComponent oculta el enlace Swagger OpenAPI en produccion y lo muestra en desarrollo', () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    fixture.componentRef.setInput('esProduccion', true);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent ?? '').not.toContain('Swagger OpenAPI');

    fixture.componentRef.setInput('esProduccion', false);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent ?? '').toContain('Swagger OpenAPI');
  });

  it('DashboardComponent nunca muestra perfil undefined aunque el payload omita perfilActivo', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/health').flush({
      estado: 'UP',
      nombreComercial: '',
      version: '1.0.0',
      perfilActivo: '',
      timestampUtc: '2026-12-28T12:00:00Z',
      baseDatos: { estado: 'UP', motor: 'MySQL 8.4.8', latenciaMs: 2 },
    });
    fixture.detectChanges();

    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).not.toContain('undefined');
    expect(texto).toContain('estándar');
  });
});
