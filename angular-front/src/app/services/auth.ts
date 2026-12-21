import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class Auth {
  private keycloak = new Keycloak({
    url: 'http://localhost:8080',
    realm: 'ebank',
    clientId: 'angular-front',
  });

  readonly username = signal('');
  readonly roles = signal<string[]>([]);

  async init(): Promise<void> {
    const ok = await this.keycloak.init({
      onLoad: 'login-required',   // redirige vers Keycloak si non connecté
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    if (ok) {
      this.username.set(this.keycloak.tokenParsed?.['preferred_username'] ?? '');
      this.roles.set(this.keycloak.tokenParsed?.realm_access?.roles ?? []);
    }
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  async getToken(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.keycloak.login();
    }
    return this.keycloak.token;
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
