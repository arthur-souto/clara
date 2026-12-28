import { Appointment, OUTCOMES } from './appointments';

export const NEEDS_ATTENTION = ['RESCHEDULE_REQUESTED', 'CANCELLATION_REQUESTED', 'IN_SERVICE'];
export const WAITING = ['PENDING', 'NO_ANSWER'];

/** Indicadores do dashboard. As datas são `AAAA-MM-DD`, comparáveis como texto. */
export function summarize(appointments: Appointment[], today: string) {
  const total = appointments.length;
  const count = (...outcomes: string[]) => appointments.filter((a) => outcomes.includes(a.outcome)).length;
  const percent = (part: number) => (total ? Math.round((part / total) * 100) : 0);
  const upcoming = appointments.filter((a) => a.date >= today);

  return {
    total,
    confirmed: count('CONFIRMED'),
    confirmedPercent: percent(count('CONFIRMED')),
    waiting: count(...WAITING),
    upcoming,
    attention: appointments.filter((a) => NEEDS_ATTENTION.includes(a.outcome)),
    byOutcome: OUTCOMES.map(({ value, label }) => ({ value, label, count: count(value), percent: percent(count(value)) })),
  };
}

export function today(now = new Date()): string {
  const two = (value: number) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${two(now.getMonth() + 1)}-${two(now.getDate())}`;
}
