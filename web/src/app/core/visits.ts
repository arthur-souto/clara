export type VisitResult = 'DONE' | 'CUSTOMER_ABSENT' | 'SITE_NOT_READY' | 'WRONG_ADDRESS' | 'OTHER';

export const VISIT_RESULTS: { value: VisitResult; label: string }[] = [
  { value: 'DONE', label: 'Realizada' },
  { value: 'CUSTOMER_ABSENT', label: 'Perdida: cliente ausente' },
  { value: 'SITE_NOT_READY', label: 'Perdida: local sem condições' },
  { value: 'WRONG_ADDRESS', label: 'Perdida: endereço errado' },
  { value: 'OTHER', label: 'Perdida: outro motivo' },
];

export interface Savings {
  avoided: number;
  done: number;
  lost: number;
  results: Record<VisitResult, number>;
  /** Nulos enquanto falta o custo, ou enquanto nenhuma visita teve resultado. */
  lossRate: number | null;
  costPerVisit: number | null;
  avoidedCost: number | null;
  lostCost: number | null;
}
