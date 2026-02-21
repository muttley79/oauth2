/**
 * PEM certificate → SHA-256 fingerprint using browser Web Crypto API.
 */

/** Format a hex fingerprint with colons for display (e.g. "aa:bb:cc:..."). */
export function formatFingerprint(hex: string): string {
  const clean = hex.replace(/[: ]/g, '').toLowerCase();
  return clean.match(/.{1,2}/g)?.join(':') ?? clean;
}

/** Strip PEM headers/footers and decode base64 to raw DER bytes. */
function parsePemCertificate(pem: string): Uint8Array {
  const lines = pem
    .trim()
    .split(/\r?\n/)
    .filter((l) => !l.startsWith('-----'));
  const base64 = lines.join('');
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

/** Compute colon-separated SHA-256 fingerprint of a PEM certificate. */
export async function computeFingerprint(pem: string): Promise<string> {
  const der = parsePemCertificate(pem);
  const hash = await crypto.subtle.digest('SHA-256', der);
  const bytes = new Uint8Array(hash);
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, '0').toUpperCase())
    .join(':');
}
