import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  it('debe autenticar credenciales validas y navegar al panel operativo', () => {
    let urlNavegada = '';
    router.navigateByUrl = (async (url: string) => {
      urlNavegada = url.toString();
      return true;
    }) as typeof router.navigateByUrl;

    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();

    fixture.componentInstance.formulario.setValue({
      username: 'admin',
      password: 'YarinalDemo2026!',
    });
    fixture.componentInstance.enviar();

    const req = httpMock.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({
      accessToken: 'jwt-ok',
      tokenType: 'Bearer',
      expiresIn: 900,
      expiresAt: '2026-12-09T23:59:00Z',
      refreshToken: 'ref-ok',
      usuario: {
        id: 1,
        username: 'admin',
        email: 'admin@yarinal.pe',
        nombreCompleto: 'Carlos Mendoza',
        roles: ['ADMIN'],
        permisos: ['ADMIN:LEER'],
      },
    });

    expect(urlNavegada).toBe('/dashboard');
  });

  it('debe mostrar alerta de bloqueo temporal cuando el backend devuelve 403 bloqueadoHasta', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();

    fixture.componentInstance.formulario.setValue({
      username: 'vendedor',
      password: 'ClaveIncorrecta!',
    });
    fixture.componentInstance.enviar();

    const req = httpMock.expectOne('/api/v1/auth/login');
    req.flush(
      {
        title: 'Cuenta bloqueada temporalmente',
        status: 403,
        detail: 'La cuenta ha sido bloqueada temporalmente tras superar los intentos permitidos.',
        bloqueadoHasta: '2026-12-09T23:30:00Z',
      },
      { status: 403, statusText: 'Forbidden' }
    );

    fixture.detectChanges();
    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('Cuenta bloqueada temporalmente');
    expect(fixture.componentInstance.cuentaBloqueadaHasta()).toBe('2026-12-09T23:30:00Z');
  });
});
