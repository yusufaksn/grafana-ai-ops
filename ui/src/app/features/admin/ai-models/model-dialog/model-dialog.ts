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

import {
  AiModel,
  CreateModelRequest
} from '../../../../core/models/ai-model';

import { AiProvider } from '../../../../core/models/ai-provider';
import { AiModelService } from '../../../../core/services/ai-model.service';

interface ModelDialogData {
  model: AiModel | null;
  providers: AiProvider[];
  selectedProviderId: string;
}

@Component({
  selector: 'app-model-dialog',
  imports: [
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule,
    MatCheckboxModule
  ],
  templateUrl: './model-dialog.html',
  styleUrl: './model-dialog.scss'
})
export class ModelDialog {

  private readonly modelService = inject(AiModelService);
  private readonly dialogRef =
    inject(MatDialogRef<ModelDialog, boolean>);

  readonly data = inject<ModelDialogData>(MAT_DIALOG_DATA);
  readonly isEdit = this.data.model !== null;

  loading = signal(false);
  error = signal('');

  request: CreateModelRequest = {
    providerId: this.data.model?.providerId
      ?? this.data.selectedProviderId,
    name: this.data.model?.name ?? '',
    displayName: this.data.model?.displayName ?? '',
    enabled: this.data.model?.enabled ?? true,
    isDefault: this.data.model?.isDefault ?? false
  };

  save(): void {
    if (this.loading()) return;

    const request: CreateModelRequest = {
      providerId: this.request.providerId,
      name: this.request.name.trim(),
      displayName: this.request.displayName.trim(),
      enabled: this.request.enabled,
      isDefault: this.request.isDefault
    };

    if (!request.providerId ||
      !request.name ||
      !request.displayName) {

      this.error.set(
        'Provider, model name and display name are required.'
      );

      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.dialogRef.disableClose = true;

    const operation = this.data.model
      ? this.modelService.update(this.data.model.id, request)
      : this.modelService.create(request);

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.dialogRef.close(true);
      },
      error: (err) => {
        this.error.set(
          err.error?.message ||
          (this.isEdit
            ? 'Failed to update AI model.'
            : 'Failed to create AI model.')
        );

        this.loading.set(false);
        this.dialogRef.disableClose = false;
      }
    });
  }
}
