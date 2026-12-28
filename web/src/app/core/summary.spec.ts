import { summarize, today } from './summary';

const counts = {
  CONFIRMED: 2,
  PENDING: 1,
  NO_ANSWER: 1,
  IN_SERVICE: 1,
  RESCHEDULE_REQUESTED: 2,
  CANCELLATION_REQUESTED: 1,
};

describe('summarize', () => {
  it('counts the indicators', () => {
    const summary = summarize(counts);

    expect(summary.total).toBe(8);
    expect(summary.confirmedPercent).toBe(25);
    expect(summary.waiting).toBe(2);
    expect(summary.attention).toBe(4);
  });

  it('does not divide by zero', () => {
    const none = Object.fromEntries(Object.keys(counts).map((key) => [key, 0])) as typeof counts;

    expect(summarize(none).confirmedPercent).toBe(0);
  });

  it('writes today in the local time zone', () => {
    expect(today(new Date(2027, 0, 5, 23, 30))).toBe('2027-01-05');
  });
});
