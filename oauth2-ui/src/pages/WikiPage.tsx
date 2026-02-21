import { useState } from 'react';
import { Card, Table, Button, Alert } from 'react-bootstrap';
import { usePublicUrl } from '../hooks/useEnvironment';

interface Endpoint {
  name: string;
  path: string;
}

const ENDPOINTS: Endpoint[] = [
  { name: 'OpenID Discovery', path: '/.well-known/openid-configuration' },
  { name: 'JWKS', path: '/.well-known/jwks.json' },
  { name: 'Token Endpoint', path: '/oauth/token' },
];

function CopyButton({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    await navigator.clipboard.writeText(text);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <Button variant="outline-secondary" size="sm" className="wiki-copy-btn" onClick={handleCopy}>
      {copied ? 'Copied!' : 'Copy'}
    </Button>
  );
}

export function WikiPage() {
  const publicUrl = usePublicUrl();

  if (!publicUrl) {
    return (
      <>
        <h2 className="page-title mb-4">Wiki</h2>
        <Alert variant="secondary">
          Public URL not configured &mdash; set <code>backend.public-url</code> in application.yml.
        </Alert>
      </>
    );
  }

  const baseUrl = publicUrl.replace(/\/+$/, '');

  const curlExample = `curl --cert client.crt --key client.key \\
  -X POST ${baseUrl}/oauth/token \\
  -H "Content-Type: application/x-www-form-urlencoded" \\
  -d "grant_type=client_credentials&client_id=YOUR_CLIENT_ID&scope=YOUR_SCOPES"`;

  return (
    <>
      <h2 className="page-title mb-4">Wiki</h2>

      <Card className="mb-4">
        <Card.Header as="h5">Public Endpoints</Card.Header>
        <Card.Body className="p-0">
          <Table className="table-styled mb-0">
            <thead>
              <tr>
                <th>Endpoint</th>
                <th>URL</th>
                <th style={{ width: 80 }} />
              </tr>
            </thead>
            <tbody>
              {ENDPOINTS.map((ep) => {
                const url = `${baseUrl}${ep.path}`;
                return (
                  <tr key={ep.path}>
                    <td>{ep.name}</td>
                    <td>
                      <a href={url} target="_blank" rel="noopener noreferrer" className="wiki-link">
                        {url}
                      </a>
                    </td>
                    <td>
                      <CopyButton text={url} />
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </Table>
        </Card.Body>
      </Card>

      <Card>
        <Card.Header as="h5" className="d-flex align-items-center justify-content-between">
          <span>curl Example &mdash; Client Credentials Grant</span>
          <CopyButton text={curlExample} />
        </Card.Header>
        <Card.Body className="p-0">
          <pre className="wiki-code-block">{curlExample}</pre>
        </Card.Body>
      </Card>
    </>
  );
}
