import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TokenUsage } from './token-usage';

describe('TokenUsage', () => {
  let component: TokenUsage;
  let fixture: ComponentFixture<TokenUsage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TokenUsage],
    }).compileComponents();

    fixture = TestBed.createComponent(TokenUsage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
