import {
  Component,
  inject,
  OnInit,
  signal,
  TemplateRef
} from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { forkJoin, finalize } from 'rxjs';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';

import { UserService } from '../../../core/services/user.service';
import { AiProviderService } from '../../../core/services/ai-provider.service';
import { AiModelService } from '../../../core/services/ai-model.service';
import { AiUsageLimitService } from '../../../core/services/ai-usage-limit.service';

import { User } from '../../../core/models/user';
import { AiProvider } from '../../../core/models/ai-provider';
import { AiModel } from '../../../core/models/ai-model';
import { AiUsageLimit } from '../../../core/models/ai-usage-limit';

import { UsageLimitDialog } from './usage-limit-dialog/usage-limit-dialog';

@Component({
  selector: 'app-usage-limits',
  imports: [
    DecimalPipe,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatDialogModule
  ],
  templateUrl: './usage-limits.html',
  styleUrl: './usage-limits.scss'
})
export class UsageLimits implements OnInit {

  private readonly userService = inject(UserService);
  private readonly providerService = inject(AiProviderService);
  private readonly modelService = inject(AiModelService);
  private readonly limitService = inject(AiUsageLimitService);
  private readonly dialog = inject(MatDialog);

  users = signal<User[]>([]);
  providers = signal<AiProvider[]>([]);
  models = signal<AiModel[]>([]);
  limits = signal<AiUsageLimit[]>([]);

  loading = signal(false);
  deleting = signal(false);
  ready = signal(false);
  error = signal('');

  displayedColumns = [
    'user',
    'model',
    'period',
    'tokenLimit',
    'actions'
  ];

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    this.ready.set(false);
    this.error.set('');

    forkJoin({
      users: this.userService.getAll(),
      providers: this.providerService.getAll(),
      models: this.modelService.getAll(),
      limits: this.limitService.getAll()
    }).pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (response) => {
        this.users.set(response.users.data);
        this.providers.set(response.providers.data);
        this.models.set(response.models.data);
        this.limits.set(response.limits.data);
        this.ready.set(true);
      },
      error: () => {
        this.error.set('Failed to load usage limits.');
      }
    });
  }

  loadLimits(): void {
    this.loading.set(true);
    this.error.set('');

    this.limitService.getAll().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (response) => {
        this.limits.set(response.data);
      },
      error: () => {
        this.error.set('Failed to refresh usage limits.');
      }
    });
  }

  getUserName(userId: string): string {
    return this.users().find(user => user.id === userId)
      ?.username ?? userId;
  }

  getModelName(modelId: string): string {
    const model = this.models().find(item => item.id === modelId);

    if (!model) return modelId;

    const provider = this.providers().find(
      item => item.id === model.providerId
    );

    const name = model.displayName || model.name;

    return provider
      ? `${provider.name} — ${name}`
      : name;
  }

  openLimitDialog(limit: AiUsageLimit | null = null): void {
    const dialogRef = this.dialog.open(UsageLimitDialog, {
      width: '500px',
      maxWidth: '95vw',
      data: {
        limit,
        users: this.users(),
        providers: this.providers(),
        models: this.models()
      }
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.loadLimits();
      }
    });
  }

  openDeleteDialog(
    limit: AiUsageLimit,
    template: TemplateRef<unknown>
  ): void {

    if (this.deleting()) return;

    const dialogRef = this.dialog.open(template, {
      width: '420px',
      maxWidth: '95vw',
      data: limit
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.deleteLimit(limit.id);
      }
    });
  }

  private deleteLimit(id: string): void {
    if (this.deleting()) return;

    this.deleting.set(true);
    this.error.set('');

    this.limitService.delete(id).pipe(
      finalize(() => this.deleting.set(false))
    ).subscribe({
      next: () => {
        this.loadLimits();
      },
      error: () => {
        this.error.set('Failed to delete usage limit.');
      }
    });
  }
}
