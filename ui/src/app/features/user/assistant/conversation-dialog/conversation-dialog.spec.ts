import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConversationDialog } from './conversation-dialog';

describe('ConversationDialog', () => {
  let component: ConversationDialog;
  let fixture: ComponentFixture<ConversationDialog>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConversationDialog],
    }).compileComponents();

    fixture = TestBed.createComponent(ConversationDialog);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
