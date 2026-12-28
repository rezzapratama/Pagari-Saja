export type StepState = "done" | "active" | "todo";

/** Batasi indeks langkah ke 0..total-1. Total kosong menghasilkan 0. */
export function clampStep(index: number, total: number): number {
  if (total <= 0) return 0;
  return Math.max(0, Math.min(total - 1, index));
}

/** Status satu titik langkah terhadap langkah aktif. */
export function stepState(index: number, current: number): StepState {
  if (index < current) return "done";
  if (index === current) return "active";
  return "todo";
}
