import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { Home } from './home/home';
import { Login } from './login/login';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'home' },
  { path: 'login', component: Login, canActivate: [authGuard] },
  { path: 'home', component: Home, canActivate: [authGuard] },
  { path: '**', redirectTo: 'home' },
];