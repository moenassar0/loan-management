import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { Home } from './home/home';
import { Login } from './login/login';
import { LoanComponent } from './loans/loan/loan.component';
import { CreateLoanComponent } from './loans/create-loan/create-loan.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'home' },
  { path: 'login', component: Login, canActivate: [authGuard] },
  {
    path: '',
    component: Home,
    canActivateChild: [authGuard],
    children: [
      { path: 'home', component: LoanComponent },
      { path: 'loans', component: LoanComponent },
      { path: 'loans/new', component: CreateLoanComponent },
    ],
  },
  { path: '**', redirectTo: 'home' },
];
