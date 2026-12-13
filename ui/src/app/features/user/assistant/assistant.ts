import {
  Component,
  computed,
  inject,
  signal,
  OnInit,
  ElementRef,
  viewChild,
  afterNextRender,
  Injector
} from '@angular/core';

import { FormsModule } from '@angular/forms';
import { firstValueFrom, forkJoin } from 'rxjs';
import { marked } from 'marked';

import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatMenuModule } from '@angular/material/menu';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { ConversationDialog } from './conversation-dialog/conversation-dialog';

import { AiChatService } from '../../../core/services/ai-chat.service';
import { AiProviderService } from '../../../core/services/ai-provider.service';
import { AiModelService } from '../../../core/services/ai-model.service';

import { AiProvider } from '../../../core/models/ai-provider';
import { AiModel } from '../../../core/models/ai-model';

import {
  Conversation,
  ChatMessage
} from '../../../core/models/ai-chat';

@Component({
  selector: 'app-assistant',
  imports: [
    FormsModule,
    MatButtonModule,
    MatIconModule,
    MatInputModule,
    MatFormFieldModule,
    MatSelectModule,
    MatMenuModule,
    MatDialogModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './assistant.html',
  styleUrl: './assistant.scss'
})
export class Assistant implements OnInit {

  private readonly chatService = inject(AiChatService);
  private readonly providerService = inject(AiProviderService);
  private readonly modelService = inject(AiModelService);

  private readonly dialog = inject(MatDialog);
  private readonly injector = inject(Injector);

  private readonly messageList =
    viewChild<ElementRef<HTMLElement>>('messageList');

  conversations = signal<Conversation[]>([]);
  providers = signal<AiProvider[]>([]);
  models = signal<AiModel[]>([]);

  activeId = signal<string | null>(null);

  selectedProviderId = signal('');
  selectedModelId = signal('');

  messagesByConversation =
    signal<Record<string, ChatMessage[]>>({});

  createdHere = signal<string[]>([]);

  loadingModels = signal(false);
  loadingConversations = signal(false);
  sending = signal(false);
  mutating = signal(false);

  error = signal('');
  modelError = signal('');
  conversationError = signal('');

  draft = '';

  suggestions = [
    'Analyze slow database queries',
    'Check infrastructure health',
    'Investigate recent application errors',
    'Analyze CPU and memory usage'
  ];

  busy = computed(() =>
    this.sending() || this.mutating()
  );

  filteredModels = computed(() =>
    this.models().filter(model =>
      model.providerId === this.selectedProviderId()
      && model.enabled
    )
  );

  messages = computed(() => {
    const id = this.activeId();

    return id
      ? this.messagesByConversation()[id] ?? []
      : [];
  });

  activeConversation = computed(() =>
    this.conversations().find(
      item => item.id === this.activeId()
    )
  );

  historyUnavailable = computed(() => {
    const id = this.activeId();

    return !!id && !this.createdHere().includes(id);
  });

  ngOnInit(): void {
    this.loadModels();
    this.loadConversations();
  }

  async loadModels(): Promise<void> {

    if (this.loadingModels()) return;

    this.loadingModels.set(true);
    this.modelError.set('');

    try {

      const response = await firstValueFrom(
        forkJoin({
          providers: this.providerService.getAll(),
          models: this.modelService.getAll()
        })
      );

      const providers = response.providers.data.filter(
        provider => provider.enabled
      );

      const providerIds = new Set(
        providers.map(provider => provider.id)
      );

      const models = response.models.data.filter(
        model => model.enabled
          && providerIds.has(model.providerId)
      );

      this.providers.set(providers);
      this.models.set(models);

      if (!providerIds.has(this.selectedProviderId())) {
        this.selectedProviderId.set('');
        this.selectedModelId.set('');
      }

      const selectedModelExists = this.filteredModels().some(
        model => model.id === this.selectedModelId()
      );

      if (!selectedModelExists) {
        this.selectedModelId.set('');
      }

    } catch (err) {

      this.providers.set([]);
      this.models.set([]);

      this.selectedProviderId.set('');
      this.selectedModelId.set('');

      this.modelError.set(
        this.getErrorMessage(
          err,
          'Failed to load AI providers and models.'
        )
      );

    } finally {
      this.loadingModels.set(false);
    }
  }

  onProviderChange(providerId: string): void {
    this.selectedProviderId.set(providerId);
    this.selectedModelId.set('');
  }

  async loadConversations(): Promise<void> {

    this.loadingConversations.set(true);
    this.conversationError.set('');

    try {

      const response = await firstValueFrom(
        this.chatService.getConversations()
      );

      this.conversations.set(response.data);

    } catch (err) {

      this.conversationError.set(
        this.getErrorMessage(
          err,
          'Failed to load conversations.'
        )
      );

    } finally {
      this.loadingConversations.set(false);
    }
  }

  newChat(): void {
    if (this.busy()) return;

    this.activeId.set(null);
    this.draft = '';
    this.error.set('');
  }

  selectConversation(conversation: Conversation): void {
    if (this.busy()) return;

    this.activeId.set(conversation.id);
    this.draft = '';
    this.error.set('');

    this.scrollToBottom();
  }

  selectSuggestion(message: string): void {
    this.draft = message;
  }

  onEnter(event: Event): void {

    const keyboardEvent = event as KeyboardEvent;

    if (keyboardEvent.shiftKey || keyboardEvent.isComposing) {
      return;
    }

    keyboardEvent.preventDefault();
    this.sendMessage();
  }

  async sendMessage(): Promise<void> {

    const message = this.draft.trim();
    const modelId = this.selectedModelId();

    const selectedModelExists = this.filteredModels().some(
      model => model.id === modelId
    );

    if (
      !message ||
      !modelId ||
      !selectedModelExists ||
      this.busy() ||
      this.loadingModels()
    ) {
      return;
    }

    this.sending.set(true);
    this.error.set('');
    this.draft = '';

    let conversationId = this.activeId();
    let previousMessages: ChatMessage[] | null = null;

    try {

      if (!conversationId) {

        const response = await firstValueFrom(
          this.chatService.createConversation(message)
        );

        const conversation = response.data;

        conversationId = conversation.id;

        this.conversations.update(items => [
          conversation,
          ...items
        ]);

        this.createdHere.update(ids => [
          ...ids,
          conversation.id
        ]);

        this.activeId.set(conversationId);
      }

      previousMessages =
        this.messagesByConversation()[conversationId] ?? [];

      this.setMessages(conversationId, [
        ...previousMessages,
        {
          role: 'USER',
          content: message
        }
      ]);

      this.scrollToBottom();

      const response = await firstValueFrom(
        this.chatService.chat({
          modelId,
          message,
          conversationId
        })
      );

      const content = response.data.response;

      let html: string | undefined;

      try {
        html = marked.parse(content, { async: false });
      } catch {
        html = undefined;
      }

      this.setMessages(conversationId, [
        ...previousMessages,
        {
          role: 'USER',
          content: message
        },
        {
          role: 'ASSISTANT',
          content,
          html
        }
      ]);

    } catch (err) {

      if (conversationId && previousMessages !== null) {
        this.setMessages(conversationId, previousMessages);
      }

      this.draft = message;

      this.error.set(
        this.getErrorMessage(
          err,
          'Failed to send message.'
        )
      );

    } finally {

      this.sending.set(false);
      this.scrollToBottom();
    }
  }

  async openRenameDialog(conversation: Conversation): Promise<void> {

    if (this.busy()) return;

    const ref = this.dialog.open(ConversationDialog, {
      width: '440px',
      maxWidth: '95vw',
      data: {
        mode: 'rename',
        title: conversation.title
      }
    });

    const title = await firstValueFrom(
      ref.afterClosed()
    );

    if (typeof title !== 'string' || !title.trim()) {
      return;
    }

    this.mutating.set(true);
    this.error.set('');

    try {

      const response = await firstValueFrom(
        this.chatService.updateConversation(
          conversation.id,
          title.trim()
        )
      );

      this.conversations.update(items =>
        items.map(item =>
          item.id === conversation.id
            ? response.data
            : item
        )
      );

    } catch (err) {

      this.error.set(
        this.getErrorMessage(
          err,
          'Failed to rename conversation.'
        )
      );

    } finally {
      this.mutating.set(false);
    }
  }

  async openDeleteDialog(conversation: Conversation): Promise<void> {

    if (this.busy()) return;

    const ref = this.dialog.open(ConversationDialog, {
      width: '440px',
      maxWidth: '95vw',
      data: {
        mode: 'delete',
        title: conversation.title
      }
    });

    const confirmed = await firstValueFrom(
      ref.afterClosed()
    );

    if (confirmed !== true) return;

    this.mutating.set(true);
    this.error.set('');

    try {

      await firstValueFrom(
        this.chatService.deleteConversation(conversation.id)
      );

      this.conversations.update(items =>
        items.filter(item => item.id !== conversation.id)
      );

      this.messagesByConversation.update(items => {
        const result = { ...items };
        delete result[conversation.id];
        return result;
      });

      this.createdHere.update(ids =>
        ids.filter(id => id !== conversation.id)
      );

      if (this.activeId() === conversation.id) {
        this.activeId.set(null);
        this.draft = '';
      }

    } catch (err) {

      this.error.set(
        this.getErrorMessage(
          err,
          'Failed to delete conversation.'
        )
      );

    } finally {
      this.mutating.set(false);
    }
  }

  private setMessages(
    id: string,
    messages: ChatMessage[]
  ): void {

    this.messagesByConversation.update(items => ({
      ...items,
      [id]: messages
    }));
  }

  private scrollToBottom(): void {

    afterNextRender(() => {

      const element = this.messageList()?.nativeElement;

      if (element) {
        element.scrollTop = element.scrollHeight;
      }

    }, { injector: this.injector });
  }

  private getErrorMessage(
    err: unknown,
    fallback: string
  ): string {

    const error = err as {
      error?: { message?: unknown }
    } | null;

    const message = error?.error?.message;

    return typeof message === 'string'
      ? message
      : fallback;
  }
}
