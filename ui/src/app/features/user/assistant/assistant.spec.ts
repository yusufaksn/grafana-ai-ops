import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Assistant } from './assistant';

describe('Assistant', () => {
  let component: Assistant;
  let fixture: ComponentFixture<Assistant>;

  let http: HttpTestingController;

  afterEach(() => http.verify());

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
      imports: [Assistant],
    }).compileComponents();

    fixture = TestBed.createComponent(Assistant);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/ai/mcp/servers').flush({ data: [
      { id: 'logs', name: 'Logs', available: true },
      { id: 'metrics', name: 'Metrics', available: true }
    ] });
    http.expectOne('/api/ai/conversations').flush({ data: [] });
    http.expectOne('/api/admin/ai/providers').flush({ data: [{ id: 'p', enabled: true }] });
    http.expectOne('/api/admin/ai/models').flush({ data: [{ id: 'm', providerId: 'p', enabled: true }] });
    await fixture.whenStable();
  });

  it('requires a selection and sends it with the conversation and message', async () => {
    component.selectedProviderId.set('p');
    component.selectedModelId.set('m');
    component.draft = 'hello';
    await component.sendMessage();
    http.expectNone('/api/ai/chat');
    component.selectedServerId.set('logs');
    const pending = component.sendMessage();
    const create = http.expectOne('/api/ai/conversations');
    expect(create.request.body).toEqual({ message: 'hello', mcpServerId: 'logs' });
    create.flush({ data: { id: 'c', title: 'hello', mcpServerId: 'logs' } });
    await Promise.resolve();
    const request = http.expectOne('/api/ai/chat');
    expect(request.request.body).toEqual({ modelId: 'm', conversationId: 'c', message: 'hello', mcpServerId: 'logs' });
    request.flush({ data: { response: 'ok', conversationId: 'c' } });
    await pending;
    expect(component.messages()[1].mcpServerId).toBe('logs');
  });

  it('restores the saved server while preserving earlier message sources', async () => {
    const pending = component.selectConversation({
      id: 'c', title: 'saved', createdAt: '', updatedAt: null, mcpServerId: 'metrics'
    });
    http.expectOne('/api/ai/conversations/c/messages').flush({ data: [
      { role: 'ASSISTANT', content: 'previous', mcpServerId: 'logs' }
    ] });
    await pending;
    expect(component.selectedServerId()).toBe('metrics');
    expect(component.messages()[0].mcpServerId).toBe('logs');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Metrics');
    expect(fixture.nativeElement.textContent).toContain('AI Assistant · Logs');
  });

  it('blocks a stale server without silently using a different one', async () => {
    const pending = component.selectConversation({
      id: 'c', title: 'saved', createdAt: '', updatedAt: null, mcpServerId: 'removed'
    });
    http.expectOne('/api/ai/conversations/c/messages').flush({ data: [] });
    await pending;
    expect(component.serverReady()).toBe(false);
    component.selectedServerId.set('');
    expect(component.serverReady()).toBe(true);
  });
});
