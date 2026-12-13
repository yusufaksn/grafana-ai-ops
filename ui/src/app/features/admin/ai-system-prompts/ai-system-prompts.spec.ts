import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AiSystemPrompts } from './ai-system-prompts';

describe('AiSystemPrompts', () => {
  let component: AiSystemPrompts;
  let fixture: ComponentFixture<AiSystemPrompts>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AiSystemPrompts],
    }).compileComponents();

    fixture = TestBed.createComponent(AiSystemPrompts);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
