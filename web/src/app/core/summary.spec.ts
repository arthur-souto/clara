import { Appointment } from './appointments';
import { summarize } from './summary';

const appointment = (date: string, outcome: Appointment['outcome']) => ({ date, outcome }) as Appointment;

describe('summarize', () => {
  it('counts the indicators', () => {
    const summary = summarize(
      [
        appointment('2026-01-01', 'CONFIRMED'),
        appointment('2027-01-02', 'CANCELLATION_REQUESTED'),
        appointment('2027-01-03', 'PENDING'),
        appointment('2027-01-04', 'NO_ANSWER'),
      ],
      '2027-01-02',
    );

    expect(summary.total).toBe(4);
    expect(summary.confirmedPercent).toBe(25);
    expect(summary.waiting).toBe(2);
    expect(summary.attention.length).toBe(1);
    expect(summary.upcoming.length).toBe(3);
  });

  it('does not divide by zero', () => {
    expect(summarize([], '2027-01-01').confirmedPercent).toBe(0);
  });
});
