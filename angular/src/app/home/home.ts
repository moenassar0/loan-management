import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../auth/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './home.html',
})
export class Home {
  readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  signOut() {
    this.auth.clearToken();
    this.router.navigateByUrl('/login');
  }
}
