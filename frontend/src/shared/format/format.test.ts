import { cents, money, percent, shares, signedMoney, signedPercent, greeting } from './format';

describe('money', () => {
  it('has a real minus sign and two decimals', () => {
    expect(money(-1234.5)).toBe('\u2212$1,234.50');
    expect(money(0)).toBe('$0.00');
  });

  it('shows the sign of a change, and none for zero', () => {
    expect(signedMoney(12)).toBe('+$12.00');
    expect(signedMoney(-0.5)).toBe('\u2212$0.50');
    expect(signedMoney(0)).toBe('$0.00');
    expect(signedMoney(-0.001)).toBe('$0.00');
  });

  it('rounds half a cent up, also where binary fractions fall short', () => {
    expect(cents(1.005)).toBe(1.01);
    expect(cents(0.1 + 0.2)).toBe(0.3);
  });
});

it('writes percentages with one decimal', () => {
  expect(percent(0.1234)).toBe('12.3%');
  expect(signedPercent(-0.05)).toBe('\u22125.0%');
  expect(signedPercent(0.0001)).toBe('0.0%');
});

it('knows the singular', () => {
  expect(shares(1)).toBe('1 share');
  expect(shares(1200)).toBe('1,200 shares');
});

describe('greeting', () => {
  it('follows the clock of the reader', () => {
    const at = (hour: number) => greeting(new Date(2026, 0, 1, hour));
    expect([at(7), at(12), at(18), at(23)]).toEqual(['Good morning', 'Good afternoon', 'Good evening', 'Good evening']);
  });
});
