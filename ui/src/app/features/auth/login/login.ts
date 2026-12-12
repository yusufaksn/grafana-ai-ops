import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '../../../core/services/auth.service';
import { LoginRequest } from '../../../core/models/login-request';

@Component({
  selector: 'app-login',
  imports: [
    FormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule
  ],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {

  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  request: LoginRequest = {
    username: '',
    password: ''
  };

  loading = signal(false);
  error = signal('');
  success = signal('');

  login(): void {
    if (this.loading()) return;

    this.loading.set(true);
    this.error.set('');
    this.success.set('');

    this.authService.login(this.request).subscribe({
      next: (response) => {
        this.loading.set(false);

        const role = response.data.user.role;

        if (role === 'ADMIN') {
          this.router.navigate(['/admin'], { replaceUrl: true });
        } else if (role === 'USER') {
          this.router.navigate(['/app'], { replaceUrl: true });
        } else {
          this.authService.logout();
          this.error.set('Invalid user role.');
        }
      },
      error: () => {
        this.error.set('Login failed. Please try again.');
        this.loading.set(false);
      }
    });
  }
}