import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { finalize } from 'rxjs';
import { McpTool } from '../../../core/models/mcp-tool';
import { McpToolService } from '../../../core/services/mcp-tool.service';

type StatusFilter = 'all' | 'enabled' | 'disabled';

@Component({
  selector: 'app-mcp-tools',
  imports: [
    DatePipe,
    MatCheckboxModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonToggleModule,
    MatProgressBarModule,
    MatTooltipModule
  ],
  templateUrl: './mcp-tools.html',
  styleUrl: './mcp-tools.scss'
})
export class McpTools implements OnInit {

  private readonly service = inject(McpToolService);

  readonly tools = signal<McpTool[]>([]);
  readonly loading = signal(false);
  readonly syncing = signal(false);
  readonly updatingId = signal<string | null>(null);

  readonly error = signal('');
  readonly syncWarning = signal('');
  readonly server = signal('');
  readonly servers = computed(() => [...new Set(this.tools().map(tool => tool.serverName))].sort());
  readonly serverTools = computed(() =>
    this.tools().filter(tool => !this.server() || tool.serverName === this.server())
  );
  readonly search = signal('');
  readonly statusFilter = signal<StatusFilter>('all');

  readonly busy = computed(() =>
    this.loading() || this.syncing() || this.updatingId() !== null
  );

  readonly totalCount = computed(() =>
    this.serverTools().length
  );

  readonly enabledCount = computed(() =>
    this.serverTools().filter(tool => tool.enabled).length
  );

  readonly disabledCount = computed(() =>
    this.serverTools().filter(tool => !tool.enabled).length
  );

  readonly filteredTools = computed(() => {
    const search = this.search().trim().toLowerCase();
    const status = this.statusFilter();

    return this.serverTools().filter(tool => {
      const matchesSearch =
        tool.name.toLowerCase().includes(search) ||
        (tool.description ?? '').toLowerCase().includes(search);

      const matchesStatus =
        status === 'all' ||
        (status === 'enabled' && tool.enabled) ||
        (status === 'disabled' && !tool.enabled);

      return matchesSearch && matchesStatus;
    });
  });

  ngOnInit(): void {
    this.loadTools();
  }

  loadTools(): void {
    this.loading.set(true);
    this.error.set('');

    this.service.findAll().pipe(
      finalize(() => this.loading.set(false))
    ).subscribe({
      next: response => {
        this.tools.set(response.data ?? []);
      },
      error: err => {
        this.error.set(
          err.error?.message ?? 'Unable to load MCP tools.'
        );
      }
    });
  }

  updateStatus(tool: McpTool, enabled: boolean): void {
    if (this.busy() || (enabled && !tool.available)) {
      return;
    }

    this.updatingId.set(tool.id);
    this.error.set('');

    this.tools.update(tools =>
      tools.map(item =>
        item.id === tool.id ? { ...item, enabled } : item
      )
    );

    this.service.updateStatus(tool.id, { enabled }).pipe(
      finalize(() => this.updatingId.set(null))
    ).subscribe({
      next: response => {
        this.tools.update(tools =>
          tools.map(item =>
            item.id === tool.id ? response.data : item
          )
        );
      },
      error: err => {
        this.tools.update(tools =>
          tools.map(item =>
            item.id === tool.id ? tool : item
          )
        );

        this.error.set(
          err.error?.message ?? 'Unable to update tool status.'
        );
      }
    });
  }

  syncTools(): void {
    if (this.busy()) {
      return;
    }

    this.syncWarning.set('');
    this.syncing.set(true);
    this.error.set('');

    this.service.sync().pipe(
      finalize(() => this.syncing.set(false))
    ).subscribe({
      next: response => {
        if (response.data?.length) {
          this.syncWarning.set('Unable to sync MCP servers: ' + response.data.join(', '));
        }
        this.loadTools();
      },
      error: err => {
        this.error.set(
          err.error?.message ?? 'MCP synchronization failed.'
        );
      }
    });
  }
}
