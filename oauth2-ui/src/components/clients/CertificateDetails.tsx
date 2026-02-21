import type { CertificateInfo } from '../../utils/certParser';

function formatDate(date: Date): string {
  return date.toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export function CertificateDetails({ info }: { info: CertificateInfo }) {
  return (
    <div className="cert-details mt-2">
      <table>
        <tbody>
          <tr>
            <td className="cert-label">Subject</td>
            <td>{info.commonName ?? info.subject}</td>
          </tr>
          <tr>
            <td className="cert-label">Issuer</td>
            <td>
              {info.issuerCN ?? info.issuer}
              {info.isSelfSigned && (
                <span className="badge bg-secondary ms-2">Self-signed</span>
              )}
            </td>
          </tr>
          <tr>
            <td className="cert-label">Serial</td>
            <td><code>{info.serialNumber}</code></td>
          </tr>
          <tr>
            <td className="cert-label">Valid From</td>
            <td>{formatDate(info.notBefore)}</td>
          </tr>
          <tr>
            <td className="cert-label">Valid Until</td>
            <td>
              {formatDate(info.notAfter)}
              {info.isExpired ? (
                <span className="badge bg-danger ms-2">Expired</span>
              ) : (
                <span className="badge bg-success ms-2">Valid</span>
              )}
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  );
}
