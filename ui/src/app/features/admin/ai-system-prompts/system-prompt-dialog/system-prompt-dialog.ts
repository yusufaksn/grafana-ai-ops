import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { finalize } from 'rxjs';
import { AiSystemPrompt } from '../../../../core/models/ai-system-prompt';
import { AiSystemPromptService } from '../../../../core/services/ai-system-prompt.service';

@Component({
  selector: 'app-system-prompt-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSlideToggleModule
  ],
  templateUrl: './system-prompt-dialog.html',
  styleUrl: './system-prompt-dialog.scss'
})
export class SystemPromptDialog {

  private readonly fb = inject(FormBuilder);
  private readonly service = inject(AiSystemPromptService);
  private readonly dialogRef = inject(MatDialogRef<SystemPromptDialog>);

  readonly data = inject<AiSystemPrompt | null>(MAT_DIALOG_DATA);
  readonly isEdit = !!this.data;

  loading = false;
  error = '';

  readonly form = this.fb.nonNullable.group({
    name: [
      this.data?.name ?? '',
      [Validators.required, Validators.maxLength(150)]
    ],
    description: [this.data?.description ?? ''],
    content: [
      this.data?.content ?? '',
      Validators.required
    ],
    enabled: [{
      value: this.data?.enabled ?? true,
      disabled: this.data?.isDefault ?? false
    }],
    isDefault: [{
      value: this.data?.isDefault ?? false,
      disabled: this.data?.isDefault ?? false
    }]
  });

  save(): void {
    if (this.form.invalid || this.loading) {
      return;
    }

    const request = this.form.getRawValue();

    if (!request.name.trim() || !request.content.trim()) {
      this.error = 'Name and content are required.';
      return;
    }

    if (request.isDefault && !request.enabled) {
      this.error = 'Default system prompt must be enabled.';
      return;
    }

    this.loading = true;
    this.error = '';
    this.dialogRef.disableClose = true;

    const operation = this.data
      ? this.service.update(this.data.id, request)
      : this.service.create(request);

    operation.pipe(
      finalize(() => {
        this.loading = false;
        this.dialogRef.disableClose = false;
      })
    ).subscribe({
      next: () => this.dialogRef.close(true),
      error: err => {
        this.error = err.error?.message ?? 'Unable to save system prompt.';
      }
    });
  }
}
