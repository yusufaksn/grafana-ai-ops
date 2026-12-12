import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { UserService } from '../../../../core/services/user.service';
import { CreateUserRequest } from '../../../../core/models/create-user-request';
import { User } from '../../../../core/models/user';

@Component({
  selector: 'app-add-user-dialog',
  imports: [
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule,
    MatCheckboxModule
  ],
  templateUrl: './add-user-dialog.html',
  styleUrl: './add-user-dialog.scss'
})
export class AddUserDialog {

  private readonly userService = inject(UserService);
  private readonly dialogRef = inject(MatDialogRef<AddUserDialog, boolean>);

  readonly user = inject<User | null>(MAT_DIALOG_DATA);
  readonly isEdit = this.user !== null;

  loading = signal(false);
  error = signal('');

  request: CreateUserRequest = {
    username: this.user?.username ?? '',
    email: this.user?.email ?? '',
    password: '',
    firstName: this.user?.firstName ?? '',
    lastName: this.user?.lastName ?? '',
    role: this.user?.role ?? 'USER',
    enabled: this.user?.enabled ?? true
  };

  save(): void {
    if (this.loading()) return;

    this.loading.set(true);
    this.error.set('');
    this.dialogRef.disableClose = true;

    const { password, ...fields } = this.request;

    const operation = this.user
      ? this.userService.update(
          this.user.id,
          password ? { ...fields, password } : fields
        )
      : this.userService.create(this.request);

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.dialogRef.close(true);
      },
      error: () => {
        this.error.set(
          this.isEdit
            ? 'Failed to update user.'
            : 'Failed to create user.'
        );

        this.loading.set(false);
        this.dialogRef.disableClose = false;
      }
    });
  }
}