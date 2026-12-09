import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { DashboardComponent } from './dashboard.component';

describe('DashboardComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('debe consultar /api/v1/health y mostrar el estado operativo del motor MySQL', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    const peticion = httpMock.expectOne('/api/v1/health');
    expect(peticion.request.method).toBe('GET');

    peticion.flush({
      estado: 'UP',
      nombreComercial: 'Yarinal CRM App',
      version: '0.1.0',
      perfilActivo: 'demo',
      timestampUtc: '2026-12-09T20:00:00Z',
      baseDatos: {
        estado: 'UP',
        motor: 'MySQL 8.4.3',
        latenciaMs: 3,
      },
    });

    fixture.detectChanges();
    const contenido = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(contenido).toContain('MySQL 8.4.3');
    expect(contenido).toContain('Activa (200 OK)');
  });
});
