import {
  Component,
  inject,
  OnInit,
  signal,
  TemplateRef
} from '@angular/core';
import { finalize } from 'rxjs';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';

import { AiProvider } from '../../../core/models/ai-provider';
import { AiProviderService } from '../../../core/services/ai-provider.service';
import { ProviderDialog } from './provider-dialog/provider-dialog';

@Component({
  selector: 'app-ai-providers',
  imports: [
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatDialogModule
  ],
  templateUrl: './ai-providers.html',
  styleUrl: './ai-providers.scss'
})
export class AiProviders implements OnInit {

  private readonly providerService = inject(AiProviderService);
  private readonly dialog = inject(MatDialog);

  providers = signal<AiProvider[]>([]);
  loading = signal(false);
  deleting = signal(false);
  error = signal('');

  displayedColumns = [
    'name',
    'code',
    'apiKeyRef',
    'baseUrlRef',
    'status',
    'actions'
  ];

  ngOnInit(): void {
    this.loadProviders();
  }

  loadProviders(): void {
    this.loading.set(true);
    this.error.set('');

    this.providerService.getAll().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: (response) => {
        this.providers.set(response.data);
      },
      error: (err) => {
        this.error.set(
          err.error?.message || 'Failed to load providers.'
        );
      }
    });
  }

  openProviderDialog(provider: AiProvider | null = null): void {
    const dialogRef = this.dialog.open(ProviderDialog, {
      width: '500px',
      maxWidth: '95vw',
      data: provider
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.loadProviders();
      }
    });
  }

  openDeleteDialog(
    provider: AiProvider,
    template: TemplateRef<unknown>
  ): void {

    if (this.deleting()) return;

    const dialogRef = this.dialog.open(template, {
      width: '420px',
      maxWidth: '95vw',
      data: provider
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.deleteProvider(provider.id);
      }
    });
  }

  private deleteProvider(id: string): void {
    if (this.deleting()) return;

    this.deleting.set(true);
    this.error.set('');

    this.providerService.delete(id).pipe(
      finalize(() => this.deleting.set(false))
    ).subscribe({
      next: () => {
        this.loadProviders();
      },
      error: (err) => {
        this.error.set(
          err.error?.message || 'Failed to delete provider.'
        );
      }
    });
  }
}
