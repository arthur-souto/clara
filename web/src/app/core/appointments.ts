import { VisitResult } from './visits';
import { AppointmentOutcome, Shift } from './clara-api';

export interface Appointment {
  number: number;
  customerName: string;
  phone: string;
  address: string;
  date: string;
  shift: Shift;
  outcome: AppointmentOutcome;
  newDate: string | null;
  newShift: Shift | null;
  reason: string | null;
  answeredAt: string | null;
  tracking?: { rescheduledFrom: number | null; rescheduledTo: number | null; visit: VisitResult | null;
    /** Onde o cliente disse estar; pode vir só uma das partes. */
    place: { latitude: number | null; longitude: number | null; landmark: string | null } | null;
  };
}

export interface Activity {
  number: number;
  customerName: string;
  movement: keyof typeof MOVEMENT_LABELS;
  at: string;
}

export const OUTCOME_LABELS: Record<AppointmentOutcome, string> = {
  CONFIRMED: 'Confirmado',
  RESCHEDULE_REQUESTED: 'Pediu reagendamento',
  CANCELLATION_REQUESTED: 'Pediu cancelamento',
  IN_SERVICE: 'Em atendimento',
  NO_ANSWER: 'Sem resposta',
  PENDING: 'Pendente',
};

export const OUTCOMES = Object.entries(OUTCOME_LABELS).map(([value, label]) => ({
  value: value as AppointmentOutcome,
  label,
}));

export const MOVEMENT_LABELS = {
  REGISTERED: 'Instalação cadastrada',
  CONVERSATION_STARTED: 'Conversa iniciada',
  LINK_REOPENED: 'Link reaberto',
  SELECTED: 'Agendamento escolhido',
  CONFIRMED: 'Confirmou',
  RESCHEDULE_REQUESTED: 'Pediu reagendamento',
  DAY_CHOSEN: 'Informou o novo dia',
  SHIFT_CHOSEN: 'Informou o novo turno',
  RESCHEDULED: 'Concluiu o reagendamento',
  REASON_REQUESTED: 'Motivo solicitado',
  REASON_REPEATED: 'Motivo pedido de novo',
  CANCELLED: 'Pediu cancelamento',
  NOT_UNDERSTOOD: 'Resposta não entendida',
  FORWARDED_TO_ATTENDANT: 'Encaminhado a um atendente',
  CONFIRMATION_SENT: 'Confirmação enviada',
  REMINDER_SENT: 'Lembrete enviado',
  NO_ANSWER_MARKED: 'Marcado sem resposta',
  LOCATION_RECEIVED: 'Enviou a localização',
  LANDMARK_RECEIVED: 'Informou um ponto de referência',
  LOCATION_SKIPPED: 'Não informou a localização',
};

export function formatDay(date: string, shift: Shift | null): string {
  const day = date.split('-').reverse().join('/');
  return shift ? `${day}, ${shift === 'MORNING' ? 'manhã' : 'tarde'}` : day;
}
