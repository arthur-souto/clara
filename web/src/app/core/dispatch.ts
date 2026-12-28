import { AppointmentOutcome } from './clara-api';

export type Decision = 'go' | 'call' | 'stay';

/** O técnico só sai com confirmação; quem não vai receber não entra na rota. */
export const GROUPS: { decision: Decision; title: string; empty: string; outcomes: AppointmentOutcome[] }[] = [
  { decision: 'go', title: 'Pode ir', empty: 'Nenhuma visita confirmada.', outcomes: ['CONFIRMED'] },
  {
    decision: 'call',
    title: 'Ligar antes',
    empty: 'Ninguém para ligar.',
    // Uma visita confirmada vem para cá quando há um problema no local; o servidor decide.
    outcomes: ['PENDING', 'NO_ANSWER', 'IN_SERVICE', 'CONFIRMED'],
  },
  {
    decision: 'stay',
    title: 'Não vá',
    empty: 'Nenhum cancelamento ou reagendamento.',
    outcomes: ['RESCHEDULE_REQUESTED', 'CANCELLATION_REQUESTED'],
  },
];

/** O que pedir para um grupo com o filtro de situação. Vazio quando o filtro não deixa nada dele. */
export function outcomesFor(group: AppointmentOutcome[], selected: ReadonlySet<string>): AppointmentOutcome[] {
  return selected.size ? group.filter((outcome) => selected.has(outcome)) : group;
}
