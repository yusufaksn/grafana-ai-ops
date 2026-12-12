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
import { MatCheckboxModule } from '@angular/material/checkbox';

import {
  AiProvider,
  CreateProviderRequest
} from '../../../../core/models/ai-provider';

import { AiProviderService } from '../../../../core/services/ai-provider.service';

@Component({
  selector: 'app-provider-dialog',
  imports: [
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatCheckboxModule
  ],
  templateUrl: './provider-dialog.html',
  styleUrl: './provider-dialog.scss'
})
export class ProviderDialog {

  private readonly providerService = inject(AiProviderService);
  private readonly dialogRef =
    inject(MatDialogRef<ProviderDialog, boolean>);

  readonly provider = inject<AiProvider | null>(MAT_DIALOG_DATA);
  readonly isEdit = this.provider !== null;

  loading = signal(false);
  error = signal('');

  request: CreateProviderRequest = {
    name: this.provider?.name ?? '',
    code: this.provider?.code ?? '',
    enabled: this.provider?.enabled ?? true,
    apiKeyRef: this.provider?.apiKeyRef ?? '',
    baseUrlRef: this.provider?.baseUrlRef ?? ''
  };

  save(): void {
    if (this.loading()) return;

    const request: CreateProviderRequest = {
      name: this.request.name.trim(),
      code: this.request.code.trim(),
      enabled: this.request.enabled,
      apiKeyRef: this.request.apiKeyRef?.trim() || null,
      baseUrlRef: this.request.baseUrlRef?.trim() || null
    };

    if (!request.name || !request.code) {
      this.error.set('Provider name and code are required.');
      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.dialogRef.disableClose = true;

    const operation = this.provider
      ? this.providerService.update(this.provider.id, request)
      : this.providerService.create(request);

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.dialogRef.close(true);
      },
      error: (err) => {
        this.error.set(
          err.error?.message ||
          (this.isEdit
            ? 'Failed to update provider.'
            : 'Failed to create provider.')
        );

        this.loading.set(false);
        this.dialogRef.disableClose = false;
      }
    });
  }
}
