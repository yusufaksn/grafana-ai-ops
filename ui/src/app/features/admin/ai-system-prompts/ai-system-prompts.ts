import { Component, inject, OnInit, TemplateRef, signal } from '@angular/core';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { finalize } from 'rxjs';
import { AiSystemPrompt } from '../../../core/models/ai-system-prompt';
import { AiSystemPromptService } from '../../../core/services/ai-system-prompt.service';
import { SystemPromptDialog } from './system-prompt-dialog/system-prompt-dialog';

@Component({
  selector: 'app-ai-system-prompts',
  imports: [
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatDialogModule,
    MatTooltipModule,
    MatProgressBarModule
  ],
  templateUrl: './ai-system-prompts.html',
  styleUrl: './ai-system-prompts.scss'
})
export class AiSystemPrompts implements OnInit {

  private readonly service = inject(AiSystemPromptService);
  private readonly dialog = inject(MatDialog);

  readonly prompts = signal<AiSystemPrompt[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal('');

  readonly displayedColumns = [
    'name',
    'description',
    'enabled',
    'default',
    'actions'
  ];

  ngOnInit(): void {
    this.loadPrompts();
  }

  loadPrompts(): void {
    this.loading.set(true);
    this.error.set('');

    this.service.findAll().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: response => {
        this.prompts.set(response.data ?? []);
      },
      error: err => {
        this.error.set(
          err.error?.message ?? 'Unable to load system prompts.'
        );
      }
    });
  }

  openDialog(prompt: AiSystemPrompt | null = null): void {
    this.dialog.open(SystemPromptDialog, {
      width: '900px',
      maxWidth: '95vw',
      maxHeight: '90vh',
      data: prompt
    }).afterClosed().subscribe(result => {
      if (result) {
        this.loadPrompts();
      }
    });
  }

  setDefault(prompt: AiSystemPrompt): void {
    if (prompt.isDefault || !prompt.enabled || this.saving()) {
      return;
    }

    this.saving.set(true);
    this.error.set('');

    this.service.setDefault(prompt.id).pipe(
      finalize(() => this.saving.set(false))
    ).subscribe({
      next: () => this.loadPrompts(),
      error: err => {
        this.error.set(
          err.error?.message ?? 'Unable to set default prompt.'
        );
      }
    });
  }

  deletePrompt(
    prompt: AiSystemPrompt,
    template: TemplateRef<unknown>
  ): void {
    if (prompt.isDefault || this.saving()) {
      return;
    }

    this.dialog.open(template, {
      width: '420px',
      data: prompt
    }).afterClosed().subscribe(confirmed => {
      if (!confirmed) {
        return;
      }

      this.saving.set(true);
      this.error.set('');

      this.service.delete(prompt.id).pipe(
        finalize(() => this.saving.set(false))
      ).subscribe({
        next: () => this.loadPrompts(),
        error: err => {
          this.error.set(
            err.error?.message ?? 'Unable to delete system prompt.'
          );
        }
      });
    });
  }
}
