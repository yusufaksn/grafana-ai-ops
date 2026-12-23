import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { McpTools } from './mcp-tools';

describe('McpTools', () => {
  let component: McpTools;
  let fixture: ComponentFixture<McpTools>;

  let http: HttpTestingController;

  afterEach(() => http.verify());

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
      imports: [McpTools],
    }).compileComponents();

    fixture = TestBed.createComponent(McpTools);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  it('filters duplicate names and updates only the selected tool', () => {
    const tools = ['grafana', 'logs'].map(serverName => ({
      id: serverName, serverName, name: 'search', enabled: false, available: true
    }));
    http.expectOne('/api/admin/mcp/tools').flush({ data: tools });
    component.server.set('logs');
    fixture.detectChanges();
    expect(component.totalCount()).toBe(1);
    expect(component.filteredTools()[0].serverName).toBe('logs');
    component.updateStatus(component.filteredTools()[0], true);
    http.expectOne('/api/admin/mcp/tools/logs/status').flush({ data: { ...tools[1], enabled: true } });
    expect(component.enabledCount()).toBe(1);
    component.server.set('grafana');
    expect(component.enabledCount()).toBe(0);
  });
});
