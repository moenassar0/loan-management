import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  get<T>(path: string) {
    return this.http.get<T>(`/api/${path}`);
  }

  post<T>(path: string, body: unknown) {
    return this.http.post<T>(`/api/${path}`, body);
  }
}
