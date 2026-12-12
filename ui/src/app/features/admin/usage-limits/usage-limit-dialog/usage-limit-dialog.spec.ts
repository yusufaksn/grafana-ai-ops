import { ComponentFixture, TestBed } from '@angular/core/testing';
import { UsageLimitDialog } from './usage-limit-dialog';

describe('UsageLimitDialog', () => {
  let component: UsageLimitDialog;
  let fixture: ComponentFixture<UsageLimitDialog>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [UsageLimitDialog],
    }).compileComponents();

    fixture = TestBed.createComponent(UsageLimitDialog);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
