import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { finalize } from 'rxjs';
import { AiTokenUsageReport } from '../../../core/models/ai-token-usage';
import { AiTokenUsageService } from '../../../core/services/ai-token-usage.service';

@Component({
  selector: 'app-token-usage',
  imports: [
    DecimalPipe,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule
  ],
  templateUrl: './token-usage.html',
  styleUrl: './token-usage.scss'
})
export class TokenUsage implements OnInit {

  private readonly service = inject(AiTokenUsageService);

  readonly reports = signal<AiTokenUsageReport[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly search = signal('');

  private readonly today = new Date(Date.now() + 3 * 3600000)
    .toISOString()
    .slice(0, 10);

  readonly startDate = signal(`${this.today.slice(0, 7)}-01`);
  readonly endDate = signal(this.today);

  readonly displayedColumns = [
    'usageDate',
    'username',
    'providerName',
    'modelName',
    'inputTokens',
    'outputTokens',
    'totalTokens'
  ];

  readonly filteredReports = computed(() => {
    const search = this.search().trim().toLowerCase();

    return this.reports().filter(report =>
      report.username.toLowerCase().includes(search) ||
      report.providerName.toLowerCase().includes(search) ||
      report.modelName.toLowerCase().includes(search)
    );
  });

  readonly totalInputTokens = computed(() =>
    this.filteredReports().reduce(
      (total, report) => total + report.inputTokens, 0
    )
  );

  readonly totalOutputTokens = computed(() =>
    this.filteredReports().reduce(
      (total, report) => total + report.outputTokens, 0
    )
  );

  readonly totalTokens = computed(() =>
    this.filteredReports().reduce(
      (total, report) => total + report.totalTokens, 0
    )
  );

  ngOnInit(): void {
    this.loadReports();
  }

  loadReports(): void {
    if (this.loading()) {
      return;
    }

    if (
      !this.startDate() ||
      !this.endDate() ||
      this.startDate() > this.endDate()
    ) {
      this.error.set('Invalid date range.');
      return;
    }

    this.loading.set(true);
    this.error.set('');
    this.reports.set([]);

    const start = new Date(
      `${this.startDate()}T00:00:00+03:00`
    );

    const end = new Date(
      `${this.endDate()}T00:00:00+03:00`
    );

    end.setTime(end.getTime() + 86400000);

    this.service.findUsageReport(
      start.toISOString(),
      end.toISOString()
    ).pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: response => {
        this.reports.set(response.data ?? []);
      },
      error: err => {
        this.error.set(
          err.error?.message ?? 'Unable to load token usage report.'
        );
      }
    });
  }
}
