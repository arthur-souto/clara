import { AppointmentOutcome } from './clara-api';
import { OUTCOMES } from './appointments';

export const NEEDS_ATTENTION: AppointmentOutcome[] = ['RESCHEDULE_REQUESTED', 'CANCELLATION_REQUESTED', 'IN_SERVICE'];
export const WAITING: AppointmentOutcome[] = ['PENDING', 'NO_ANSWER'];

export type Counts = Record<AppointmentOutcome, number>;

/** Indicadores do dashboard, a partir das contagens feitas no servidor. */
export function summarize(counts: Counts) {
  const sum = (outcomes: AppointmentOutcome[]) => outcomes.reduce((total, outcome) => total + counts[outcome], 0);
  const total = sum(OUTCOMES.map(({ value }) => value));
  const percent = (part: number) => (total ? Math.round((part / total) * 100) : 0);

  return {
    total,
    confirmed: counts.CONFIRMED,
    confirmedPercent: percent(counts.CONFIRMED),
    waiting: sum(WAITING),
    attention: sum(NEEDS_ATTENTION),
    byOutcome: OUTCOMES.map(({ value, label }) => ({ value, label, count: counts[value], percent: percent(counts[value]) })),
  };
}

export function today(now = new Date()): string {
  const two = (value: number) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${two(now.getMonth() + 1)}-${two(now.getDate())}`;
}
