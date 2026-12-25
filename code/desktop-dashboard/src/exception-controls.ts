/**
 * Aturan kontrol pengecualian dashboard untuk paket yang diblokir total (spec 031).
 * Daftar blokir total berasal dari `get_blocked_apps` (blocked_packages).
 */
export const TOTAL_BLOCK_REASON =
  "Aplikasi ini diblokir total dan tidak dapat dikecualikan.";

export function isTotallyBlocked(
  packageName: string,
  blockedPackages: readonly string[],
): boolean {
  return blockedPackages.includes(packageName);
}

export function canGrantException(
  packageName: string,
  blockedPackages: readonly string[],
): boolean {
  return !isTotallyBlocked(packageName, blockedPackages);
}

export function canApproveExceptionRequest(
  request: { package: string; reason: string },
  blockedPackages: readonly string[],
): boolean {
  return !isTotallyBlocked(request.package, blockedPackages);
}
