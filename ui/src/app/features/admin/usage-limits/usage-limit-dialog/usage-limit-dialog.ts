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

import { User } from '../../../../core/models/user';
import { AiProvider } from '../../../../core/models/ai-provider';
import { AiModel } from '../../../../core/models/ai-model';
import {
  AiUsageLimit,
  PeriodType
} from '../../../../core/models/ai-usage-limit';

import { AiUsageLimitService } from '../../../../core/services/ai-usage-limit.service';

interface UsageLimitDialogData {
  limit: AiUsageLimit | null;
  users: User[];
  providers: AiProvider[];
  models: AiModel[];
}

@Component({
  selector: 'app-usage-limit-dialog',
  imports: [
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatSelectModule
  ],
  templateUrl: './usage-limit-dialog.html',
  styleUrl: './usage-limit-dialog.scss'
})
export class UsageLimitDialog {

  private readonly limitService = inject(AiUsageLimitService);
  private readonly dialogRef =
    inject(MatDialogRef<UsageLimitDialog, boolean>);

  readonly data = inject<UsageLimitDialogData>(MAT_DIALOG_DATA);
  readonly isEdit = this.data.limit !== null;

  loading = signal(false);
  error = signal('');

  request = {
    userId: this.data.limit?.userId ?? '',
    modelId: this.data.limit?.modelId ?? '',
    periodType: this.data.limit?.periodType ?? 'DAILY' as PeriodType,
    tokenLimit: this.data.limit?.tokenLimit ?? null as number | null
  };

  readonly modelGroups = this.groupModels();

  private groupModels() {
    const groups = this.data.providers.map(provider => ({
      id: provider.id,
      name: provider.name + (provider.enabled ? '' : ' (Inactive)'),
      models: this.data.models.filter(
        model => model.providerId === provider.id
      )
    }));

    const otherModels = this.data.models.filter(
      model => !this.data.providers.some(
        provider => provider.id === model.providerId
      )
    );

    if (otherModels.length > 0) {
      groups.push({
        id: 'other',
        name: 'Other Models',
        models: otherModels
      });
    }

    return groups.filter(group => group.models.length > 0);
  }

  getUserName(): string {
    return this.data.users.find(
      user => user.id === this.request.userId
    )?.username ?? this.request.userId;
  }

  getModelName(): string {
    const model = this.data.models.find(
      item => item.id === this.request.modelId
    );

    if (!model) return this.request.modelId;

    const provider = this.data.providers.find(
      item => item.id === model.providerId
    );

    const name = model.displayName || model.name;

    return provider
      ? `${provider.name} — ${name}`
      : name;
  }

  validTokenLimit(): boolean {
    const value = this.request.tokenLimit;

    return value !== null
      && Number.isSafeInteger(value)
      && value >= 0;
  }

  save(): void {
    const tokenLimit = this.request.tokenLimit;

    if (this.loading()
      || tokenLimit === null
      || !this.validTokenLimit()) {
      return;
    }

    if (!this.isEdit &&
      (!this.request.userId || !this.request.modelId)) {
      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.dialogRef.disableClose = true;

    const operation = this.data.limit
      ? this.limitService.update(this.data.limit.id, {
        tokenLimit
      })
      : this.limitService.create({
        userId: this.request.userId,
        modelId: this.request.modelId,
        periodType: this.request.periodType,
        tokenLimit
      });

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.dialogRef.close(true);
      },
      error: (err) => {
        const message = err.error?.message;

        this.error.set(
          typeof message === 'string' && message
            ? message
            : this.isEdit
              ? 'Failed to update usage limit.'
              : 'Failed to create usage limit.'
        );

        this.loading.set(false);
        this.dialogRef.disableClose = false;
      }
    });
  }
}
