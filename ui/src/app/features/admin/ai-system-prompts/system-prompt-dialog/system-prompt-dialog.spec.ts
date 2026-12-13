import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SystemPromptDialog } from './system-prompt-dialog';

describe('SystemPromptDialog', () => {
  let component: SystemPromptDialog;
  let fixture: ComponentFixture<SystemPromptDialog>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SystemPromptDialog],
    }).compileComponents();

    fixture = TestBed.createComponent(SystemPromptDialog);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
