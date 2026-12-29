import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { Home } from './home/home';
import { Login } from './login/login';
import { LoanComponent } from './loans/loan/loan.component';
import { TasksComponent } from './loans/tasks/tasks.component';
import { CreateLoanComponent } from './loans/create-loan/create-loan.component';
import { LoanDetailsComponent } from './loans/loan-details/loan-details.component';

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
      { path: 'loans/:id', component: LoanDetailsComponent },
      { path: 'tasks', component: TasksComponent },
    ],
  },
  { path: '**', redirectTo: 'home' },
];
