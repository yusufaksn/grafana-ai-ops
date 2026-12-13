import { ComponentFixture, TestBed } from '@angular/core/testing';
import { McpTools } from './mcp-tools';

describe('McpTools', () => {
  let component: McpTools;
  let fixture: ComponentFixture<McpTools>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [McpTools],
    }).compileComponents();

    fixture = TestBed.createComponent(McpTools);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
