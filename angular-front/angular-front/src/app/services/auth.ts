import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { KEYCLOAK } from '../config';

export type Role = 'CLIENT' | 'ADVISOR';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak = new Keycloak(KEYCLOAK);

  private _username = signal('');
  private _roles = signal<string[]>([]);

  readonly username = this._username.asReadonly();
  readonly isClient = computed(() => this._roles().includes('CLIENT'));
  readonly isAdvisor = computed(() => this._roles().includes('ADVISOR'));
  readonly roleLabel = computed(() =>
    this.isAdvisor() ? 'Conseiller' : this.isClient() ? 'Client' : ''
  );

  /** Appelé au démarrage (provideAppInitializer) : redirige vers Keycloak si pas connecté. */
  async init(): Promise<void> {
    const authenticated = await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    if (authenticated) {
      const token = this.keycloak.tokenParsed;
      this._username.set(token?.['preferred_username'] ?? '');
      this._roles.set(token?.realm_access?.roles ?? []);
    }
  }

  hasRole(role: Role): boolean {
    return role === 'CLIENT' ? this.isClient() : this.isAdvisor();
  }

  /** Token toujours valide (renouvelé s'il expire dans moins de 30 s). */
  async getToken(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token;
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
