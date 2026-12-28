import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { APP_BRANDING } from '../../core/config/app-branding.config';
import { HealthStatus } from '../../core/models/api.models';
import { HealthApiService } from '../../core/services/health-api.service';
import { MENU_NAVEGACION } from '../../layout/menu.config';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../shared/components/kpi-card/kpi-card.component';

type EstadoCargaSalud = 'cargando' | 'conectado' | 'sin_conexion';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, BadgeEstadoComponent, KpiCardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="dashboard-vista" aria-labelledby="titulo-panel">
      <header class="encabezado-vista">
        <div>
          <p class="migas">Inicio / Infraestructura</p>
          <h1 id="titulo-panel" class="titulo-vista">Panel Operativo del Sistema</h1>
          <p class="subtitulo-vista">
            Verificación en vivo de la arquitectura base de {{ branding.nombreComercial }} (CRM + Inventario + Ventas + Cobranza).
          </p>
        </div>

        <div class="acciones-vista">
          <button
            type="button"
            class="btn btn-primario"
            [disabled]="estadoCarga() === 'cargando'"
            (click)="verificarEstadoBackend()"
          >
            {{ estadoCarga() === 'cargando' ? 'Verificando...' : 'Verificar conexión' }}
          </button>
        </div>
      </header>

      <div class="grilla-kpis">
        <app-kpi-card
          etiqueta="Estado API Backend"
          [valor]="etiquetaEstadoApi()"
          [detalle]="detalleApi()"
        />
        <app-kpi-card
          etiqueta="Motor de Base de Datos"
          [valor]="salud()?.baseDatos?.motor ?? 'MySQL 8.4 LTS'"
          [detalle]="detalleBaseDatos()"
        />
        <app-kpi-card
          etiqueta="Moneda y Zona Horaria"
          [valor]="branding.monedaDefecto + ' · ' + branding.zonaHorariaDefecto"
          detalle="Persistencia UTC DATETIME(6) · DECIMAL(15,2)"
        />
        <app-kpi-card
          etiqueta="Módulos Operativos"
          valor="13 Módulos (M1–M13)"
          detalle="Suite completa CRM + Inventario + Ventas · v1.0.0"
        />
      </div>

      <section class="panel-diagnostico panel-superficie" aria-labelledby="titulo-diagnostico">
        <div class="diagnostico-cabecera">
          <h2 id="titulo-diagnostico" class="seccion-titulo">Diagnóstico de Conectividad (<code>/api/v1/health</code>)</h2>
          @switch (estadoCarga()) {
            @case ('conectado') {
              <app-badge-estado
                [texto]="salud()?.estado === 'UP' ? 'Operativo (UP)' : 'Degradado (DOWN)'"
                [variante]="salud()?.estado === 'UP' ? 'exito' : 'error'"
              />
            }
            @case ('cargando') {
              <app-badge-estado texto="Consultando..." variante="alerta" />
            }
            @default {
              <app-badge-estado texto="Backend sin conexión" variante="error" />
            }
          }
        </div>

        @if (salud(); as datos) {
          <dl class="lista-atributos">
            <div>
              <dt>Nombre comercial activo</dt>
              <dd>{{ datos.nombreComercial || branding.nombreComercial }}</dd>
            </div>
            <div>
              <dt>Perfil Spring Boot</dt>
              <dd><code>{{ datos.perfilActivo || 'estándar' }}</code></dd>
            </div>
            <div>
              <dt>Latencia consulta SQL (<code>SELECT 1</code>)</dt>
              <dd><code>{{ datos.baseDatos.latenciaMs }} ms</code></dd>
            </div>
            <div>
              <dt>Marca temporal servidor (UTC)</dt>
              <dd>{{ datos.timestampUtc | date:'yyyy-MM-dd HH:mm:ss' : 'UTC' }} UTC</dd>
            </div>
          </dl>
        } @else if (mensajeError()) {
          <p class="aviso-desconectado" role="status">
            {{ mensajeError() }}
          </p>
        }
      </section>

      <section class="panel-modulos panel-superficie" aria-labelledby="titulo-modulos">
        <h2 id="titulo-modulos" class="seccion-titulo">Mapa de Módulos del Sistema</h2>
        <div class="grilla-modulos">
          @for (item of modulos; track item.ruta) {
            <article class="tarjeta-modulo">
              <div class="modulo-cabecera">
                <span class="modulo-sigla">{{ item.sigla }}</span>
                <app-badge-estado
                  [texto]="item.habilitadoEnFaseActual ? 'Operativo' : 'Próxima fase'"
                  [variante]="item.habilitadoEnFaseActual ? 'exito' : 'neutro'"
                />
              </div>
              <h3 class="modulo-titulo">{{ item.etiqueta }}</h3>
              <p class="modulo-area">{{ item.modulo }}</p>
            </article>
          }
        </div>
      </section>
    </section>
  `,
  styles: `
    .dashboard-vista {
      display: flex;
      flex-direction: column;
      gap: var(--esp-6);
      max-inline-size: 1280px;
      margin-inline: auto;
    }

    .encabezado-vista {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-4);
    }

    .migas {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-xs);
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-primario);
    }

    .titulo-vista {
      margin: 0;
      font-size: var(--fs-2xl);
      line-height: 1.2;
    }

    .subtitulo-vista {
      margin: var(--esp-1) 0 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .grilla-kpis {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: var(--esp-4);
    }

    .panel-diagnostico,
    .panel-modulos {
      padding: var(--esp-5);
    }

    .diagnostico-cabecera {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-3);
      margin-block-end: var(--esp-4);
    }

    .seccion-titulo {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .lista-atributos {
      margin: 0;
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--esp-4);
    }

    .lista-atributos dt {
      font-size: var(--fs-xs);
      font-weight: 600;
      color: var(--color-texto-3);
      margin-block-end: var(--esp-1);
    }

    .lista-atributos dd {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 600;
      color: var(--color-texto);
    }

    .aviso-desconectado {
      margin: 0;
      padding: var(--esp-3) var(--esp-4);
      border-radius: var(--radio-md);
      background-color: var(--color-alerta-suave);
      color: #92400E;
      font-size: var(--fs-sm);
    }

    .grilla-modulos {
      margin-block-start: var(--esp-4);
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
      gap: var(--esp-3);
    }

    .tarjeta-modulo {
      padding: var(--esp-4);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .modulo-cabecera {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .modulo-sigla {
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      font-weight: 700;
      color: var(--color-primario-700);
      background-color: var(--color-primario-suave);
      padding: 0.15rem 0.5rem;
      border-radius: var(--radio-sm);
    }

    .modulo-titulo {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 700;
    }

    .modulo-area {
      margin: 0;
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }
  `,
})
export class DashboardComponent implements OnInit {
  private readonly healthApi = inject(HealthApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly branding = inject(APP_BRANDING);
  readonly modulos = MENU_NAVEGACION;

  readonly estadoCarga = signal<EstadoCargaSalud>('cargando');
  readonly salud = signal<HealthStatus | null>(null);
  readonly mensajeError = signal<string>('');

  ngOnInit(): void {
    this.verificarEstadoBackend();
  }

  verificarEstadoBackend(): void {
    this.estadoCarga.set('cargando');
    this.mensajeError.set('');

    this.healthApi
      .consultarSalud()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (respuesta) => {
          this.salud.set(respuesta);
          this.estadoCarga.set('conectado');
        },
        error: () => {
          this.salud.set(null);
          this.estadoCarga.set('sin_conexion');
          this.mensajeError.set(
            'No se pudo contactar con /api/v1/health. Asegúrese de que el backend Spring Boot y MySQL 8.4 estén en ejecución.'
          );
        },
      });
  }

  etiquetaEstadoApi(): string {
    const estado = this.estadoCarga();
    if (estado === 'cargando') {
      return 'Verificando...';
    }
    if (estado === 'conectado') {
      return this.salud()?.estado === 'UP' ? 'Activa (200 OK)' : 'Degradada (503)';
    }
    return 'Sin conexión';
  }

  detalleApi(): string {
    const datos = this.salud();
    if (datos) {
      const version = datos.version || this.branding.version;
      const perfil = datos.perfilActivo || 'estándar';
      return `Versión v${version} · perfil ${perfil}`;
    }
    return 'Spring Boot 3.5 · Java 21 LTS';
  }

  detalleBaseDatos(): string {
    const datos = this.salud();
    if (datos) {
      return `Estado ${datos.baseDatos.estado} · latencia ${datos.baseDatos.latenciaMs} ms`;
    }
    return 'Flyway V1–V9 · Hibernate ddl-auto=validate';
  }
}
