import { inject, Injectable } from '@angular/core';
import { tap } from 'rxjs';
import { ApiService } from '../api.service';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly tokenKey = 'cms.token';

  get token() {
    return sessionStorage.getItem(this.tokenKey);
  }

  login(credentials: { email: string; password: string }) {
    return this.api.post<{ token: string }>('cms/login', credentials).pipe(
      tap(({ token }) => {
        if (!token) throw new Error('Missing login token');
        sessionStorage.setItem(this.tokenKey, token);
      }),
    );
  }

  clearToken() {
    sessionStorage.removeItem(this.tokenKey);
  }
}
