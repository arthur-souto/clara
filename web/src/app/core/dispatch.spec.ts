import { OUTCOMES } from './appointments';
import { GROUPS, outcomesFor } from './dispatch';

describe('dispatch', () => {
  it('puts every outcome in a group, and only the confirmed in two', () => {
    const grouped = GROUPS.flatMap((group) => group.outcomes);

    expect([...grouped].sort()).toEqual([...OUTCOMES.map((outcome) => outcome.value), 'CONFIRMED'].sort());
  });

  it('asks a group only for what the filter leaves of it', () => {
    const [go, call] = GROUPS;

    expect(outcomesFor(call.outcomes, new Set())).toEqual(call.outcomes);
    expect(outcomesFor(call.outcomes, new Set(['NO_ANSWER']))).toEqual(['NO_ANSWER']);
    expect(outcomesFor(go.outcomes, new Set(['NO_ANSWER']))).toEqual([]);
  });
});
