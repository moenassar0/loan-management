import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../auth/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.pattern(/\S/)]],
  });
  readonly fields = [
    {
      name: 'email',
      label: 'Email address',
      placeholder: 'you@example.com',
      autocomplete: 'username',
    },
    {
      name: 'password',
      label: 'Password',
      placeholder: 'Enter your password',
      autocomplete: 'current-password',
    },
  ] as const;

  readonly showPassword = signal(false);
  readonly submitting = signal(false);
  readonly error = signal('');

  submit() {
    if (this.submitting()) return;
    this.error.set('');
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.auth
      .login(this.form.getRawValue())
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => this.router.navigateByUrl('/home'),
        error: (err) =>
          this.error.set(
            err.status === 401
              ? 'Incorrect email or password.'
              : 'Unable to sign in. Please try again.',
          ),
      });
  }
}
