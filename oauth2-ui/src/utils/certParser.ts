import { X509Certificate } from '@peculiar/x509';

export interface CertificateInfo {
  commonName: string | null;
  subject: string;
  issuerCN: string | null;
  issuer: string;
  serialNumber: string;
  notBefore: Date;
  notAfter: Date;
  isExpired: boolean;
  isSelfSigned: boolean;
}

function extractCN(rfc4514: string): string | null {
  const match = rfc4514.match(/CN=([^,]+)/);
  return match ? match[1]!.trim() : null;
}

export function parseCertificate(pem: string): CertificateInfo {
  const cert = new X509Certificate(pem);
  const subject = cert.subject;
  const issuer = cert.issuer;
  const now = new Date();

  return {
    commonName: extractCN(subject),
    subject,
    issuerCN: extractCN(issuer),
    issuer,
    serialNumber: cert.serialNumber,
    notBefore: cert.notBefore,
    notAfter: cert.notAfter,
    isExpired: now > cert.notAfter,
    isSelfSigned: subject === issuer,
  };
}
