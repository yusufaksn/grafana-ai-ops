import {
  Component,
  computed,
  inject,
  OnInit,
  signal,
  TemplateRef
} from '@angular/core';
import { forkJoin, finalize } from 'rxjs';

import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';

import { AiModel } from '../../../core/models/ai-model';
import { AiProvider } from '../../../core/models/ai-provider';
import { AiModelService } from '../../../core/services/ai-model.service';
import { AiProviderService } from '../../../core/services/ai-provider.service';

import { ModelDialog } from './model-dialog/model-dialog';

@Component({
  selector: 'app-ai-models',
  imports: [
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatDialogModule,
    MatFormFieldModule,
    MatSelectModule
  ],
  templateUrl: './ai-models.html',
  styleUrl: './ai-models.scss'
})
export class AiModels implements OnInit {

  private readonly modelService = inject(AiModelService);
  private readonly providerService = inject(AiProviderService);
  private readonly dialog = inject(MatDialog);

  models = signal<AiModel[]>([]);
  providers = signal<AiProvider[]>([]);

  loading = signal(false);
  deleting = signal(false);
  ready = signal(false);
  error = signal('');

  selectedProviderId = signal('');

  filteredModels = computed(() => {
    const providerId = this.selectedProviderId();

    return providerId
      ? this.models().filter(model => model.providerId === providerId)
      : this.models();
  });

  displayedColumns = [
    'provider',
    'name',
    'displayName',
    'default',
    'status',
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
      providers: this.providerService.getAll(),
      models: this.modelService.getAll()
    }).pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (response) => {
        this.providers.set(response.providers.data);
        this.models.set(response.models.data);
        this.ready.set(true);
      },
      error: (err) => {
        this.error.set(
          err.error?.message || 'Failed to load AI models.'
        );
      }
    });
  }

  loadModels(): void {
    this.loading.set(true);
    this.error.set('');

    this.modelService.getAll().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (response) => {
        this.models.set(response.data);
      },
      error: (err) => {
        this.error.set(
          err.error?.message || 'Failed to refresh AI models.'
        );
      }
    });
  }

  getProviderName(providerId: string): string {
    return this.providers().find(
      provider => provider.id === providerId
    )?.name ?? providerId;
  }

  openModelDialog(model: AiModel | null = null): void {
    const dialogRef = this.dialog.open(ModelDialog, {
      width: '500px',
      maxWidth: '95vw',
      data: {
        model,
        providers: this.providers(),
        selectedProviderId: this.selectedProviderId()
      }
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.loadModels();
      }
    });
  }

  openDeleteDialog(
    model: AiModel,
    template: TemplateRef<unknown>
  ): void {

    if (this.deleting()) return;

    const dialogRef = this.dialog.open(template, {
      width: '420px',
      maxWidth: '95vw',
      data: model
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.deleteModel(model.id);
      }
    });
  }

  private deleteModel(id: string): void {
    if (this.deleting()) return;

    this.deleting.set(true);
    this.error.set('');

    this.modelService.delete(id).pipe(
      finalize(() => this.deleting.set(false))
    ).subscribe({
      next: () => {
        this.loadModels();
      },
      error: (err) => {
        this.error.set(
          err.error?.message || 'Failed to delete AI model.'
        );
      }
    });
  }
}
