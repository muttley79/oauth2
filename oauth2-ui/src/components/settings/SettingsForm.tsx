import { useState, useEffect } from 'react';
import { Table, Form, Button, Alert } from 'react-bootstrap';
import { useSettings, useUpdateSetting } from '../../hooks/useSettings';
import { LoadingSpinner } from '../common/LoadingSpinner';
import { ErrorAlert } from '../common/ErrorAlert';
import { extractApiError } from '../../utils/apiError';

export function SettingsForm() {
  const { data: settings, isLoading, error } = useSettings();
  const updateSetting = useUpdateSetting();
  const [values, setValues] = useState<Record<string, string>>({});
  const [saved, setSaved] = useState(false);
  const [saveError, setSaveError] = useState('');

  useEffect(() => {
    if (settings) {
      const map: Record<string, string> = {};
      settings.forEach((s) => (map[s.key] = s.value));
      setValues(map);
    }
  }, [settings]);

  if (isLoading) return <LoadingSpinner />;
  if (error) return <ErrorAlert message="Failed to load settings" />;

  const handleSave = async (key: string) => {
    const value = values[key];
    if (value === undefined) return;
    setSaveError('');
    try {
      await updateSetting.mutateAsync({ key, data: { value } });
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    } catch (err: unknown) {
      setSaveError(extractApiError(err, 'Failed to save setting'));
    }
  };

  return (
    <>
      <h2 className="page-title mb-3">Server Settings</h2>
      {saved && <Alert variant="success">Setting saved</Alert>}
      {saveError && (
        <Alert variant="danger" dismissible onClose={() => setSaveError('')}>
          {saveError}
        </Alert>
      )}

      <Table striped hover responsive className="table-styled">
        <thead>
          <tr>
            <th>Key</th>
            <th>Value</th>
            <th>Description</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {settings?.map((setting) => (
            <tr key={setting.key}>
              <td><code>{setting.key}</code></td>
              <td>
                <Form.Control
                  type="text"
                  size="sm"
                  value={values[setting.key] ?? ''}
                  onChange={(e) =>
                    setValues((prev) => ({ ...prev, [setting.key]: e.target.value }))
                  }
                />
              </td>
              <td className="text-muted">{setting.description || '-'}</td>
              <td>
                <Button
                  size="sm"
                  variant="primary"
                  onClick={() => handleSave(setting.key)}
                  disabled={values[setting.key] === setting.value}
                >
                  Save
                </Button>
              </td>
            </tr>
          ))}
        </tbody>
      </Table>
    </>
  );
}
