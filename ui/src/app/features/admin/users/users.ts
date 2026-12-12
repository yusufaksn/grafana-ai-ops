import {
  Component,
  inject,
  OnInit,
  signal,
  TemplateRef
} from '@angular/core';
import { UserService } from '../../../core/services/user.service';
import { User } from '../../../core/models/user';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { AddUserDialog } from './add-user-dialog/add-user-dialog';

@Component({
  selector: 'app-users',
  imports: [
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatDialogModule
  ],
  templateUrl: './users.html',
  styleUrl: './users.scss'
})
export class Users implements OnInit {

  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);

  users = signal<User[]>([]);
  loading = signal(false);
  deleting = signal(false);
  error = signal('');

  displayedColumns = [
    'username',
    'email',
    'fullName',
    'role',
    'status',
    'actions'
  ];

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading.set(true);
    this.error.set('');

    this.userService.getAll().subscribe({
      next: (response) => {
        this.users.set(response.data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load users.');
        this.loading.set(false);
      }
    });
  }

  openUserDialog(user: User | null = null): void {
    const dialogRef = this.dialog.open(AddUserDialog, {
      width: '540px',
      maxWidth: '95vw',
      panelClass: 'user-dialog',
      data: user
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.loadUsers();
      }
    });
  }

  openDeleteDialog(
    user: User,
    template: TemplateRef<unknown>
  ): void {

    if (this.deleting()) return;

    const dialogRef = this.dialog.open(template, {
      width: '420px',
      maxWidth: '95vw',
      data: user
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.deleteUser(user.id);
      }
    });
  }

  private deleteUser(id: string): void {
    if (this.deleting()) return;

    this.deleting.set(true);
    this.error.set('');

    this.userService.delete(id).subscribe({
      next: () => {
        this.deleting.set(false);
        this.loadUsers();
      },
      error: () => {
        this.error.set('Failed to delete user.');
        this.deleting.set(false);
      }
    });
  }
}