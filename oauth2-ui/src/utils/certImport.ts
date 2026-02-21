import forge from 'node-forge';

/**
 * Read a certificate file (.pem, .crt, .cer, .pfx, .p12) and return PEM text.
 * PFX/P12 files require a password.
 */
export async function readCertificateFile(file: File, password?: string): Promise<string> {
  const ext = file.name.split('.').pop()?.toLowerCase() ?? '';

  if (ext === 'pfx' || ext === 'p12') {
    return readPkcs12(file, password ?? '');
  }

  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);

  // Detect PEM vs DER: PEM starts with "-----BEGIN"
  if (isPemText(bytes)) {
    return new TextDecoder().decode(bytes);
  }

  // Treat as DER binary
  return derToPem(buffer);
}

function isPemText(bytes: Uint8Array): boolean {
  // Check for "-----BEGIN" prefix (ASCII 45 45 45 45 45 66 69 71 73 78)
  if (bytes.length < 11) return false;
  const prefix = new TextDecoder().decode(bytes.slice(0, 11));
  return prefix.startsWith('-----BEGIN');
}

/** Convert raw DER bytes to PEM-wrapped certificate string. */
export function derToPem(der: ArrayBuffer): string {
  const bytes = new Uint8Array(der);
  const b64 = btoa(Array.from(bytes, (b) => String.fromCharCode(b)).join(''));
  const lines = b64.match(/.{1,64}/g) ?? [b64];
  return `-----BEGIN CERTIFICATE-----\n${lines.join('\n')}\n-----END CERTIFICATE-----`;
}

async function readPkcs12(file: File, password: string): Promise<string> {
  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  const binary = Array.from(bytes, (b) => String.fromCharCode(b)).join('');

  const asn1 = forge.asn1.fromDer(binary);
  const p12 = forge.pkcs12.pkcs12FromAsn1(asn1, false, password);

  // Extract certificate bags
  const bagType = forge.pki.oids.certBag!;
  const certBags = p12.getBags({ bagType });
  const bags = certBags[bagType];

  if (!bags || bags.length === 0) {
    throw new Error('No certificate found in the PFX/P12 file');
  }

  const cert = bags[0]?.cert;
  if (!cert) {
    throw new Error('No certificate found in the PFX/P12 file');
  }

  return forge.pki.certificateToPem(cert);
}
