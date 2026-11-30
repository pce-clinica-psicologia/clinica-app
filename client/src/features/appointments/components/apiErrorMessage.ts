import { isAxiosError } from 'axios';

/** The API answers business errors with { message } (GlobalExceptionHandler); show that text. */
export function apiErrorMessage(err: unknown): string {
  if (isAxiosError<{ message?: string }>(err) && err.response?.data?.message) {
    return err.response.data.message;
  }
  return 'Não foi possível concluir a operação. Tente novamente.';
}
