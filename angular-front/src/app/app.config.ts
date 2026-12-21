import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideMarkdown } from 'ngx-markdown';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { loadingInterceptorInterceptor } from './interceptors/loading-interceptor-interceptor';
import { authInterceptor } from './interceptors/auth-interceptor';
import { Auth } from './services/auth';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideMarkdown(),
    provideAppInitializer(() => inject(Auth).init()),
    provideHttpClient(withInterceptors([loadingInterceptorInterceptor, authInterceptor])),
  ],
};
