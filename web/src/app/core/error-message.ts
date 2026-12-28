import { HttpErrorResponse } from '@angular/common/http';

interface Problem {
  detail?: string;
  errors?: { field: string; message: string }[];
}

/** Lê o `application/problem+json` da API, inclusive quando a resposta veio como Blob. */
export async function errorMessage(error: HttpErrorResponse): Promise<string> {
  if (error.status === 0 || error.status >= 502) {
    return 'Não foi possível falar com a API. Confira se ela está rodando.';
  }

  const problem = await readProblem(error.error);
  if (problem?.errors?.length) {
    return problem.errors.map(({ field, message }) => `${field}: ${message}`).join('; ');
  }
  return problem?.detail ?? `A API respondeu com o erro ${error.status}.`;
}

async function readProblem(body: unknown): Promise<Problem | null> {
  if (!(body instanceof Blob)) {
    return typeof body === 'object' ? (body as Problem | null) : null;
  }
  try {
    return JSON.parse(await body.text()) as Problem;
  } catch {
    return null;
  }
}
