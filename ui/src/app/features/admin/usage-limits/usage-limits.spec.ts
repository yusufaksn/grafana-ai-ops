import { ComponentFixture, TestBed } from '@angular/core/testing';
import { UsageLimits } from './usage-limits';

describe('UsageLimits', () => {
  let component: UsageLimits;
  let fixture: ComponentFixture<UsageLimits>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [UsageLimits],
    }).compileComponents();

    fixture = TestBed.createComponent(UsageLimits);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
