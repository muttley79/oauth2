import { useState, useRef, useMemo, KeyboardEvent } from 'react';
import { Form } from 'react-bootstrap';
import { useScopes } from '../../hooks/useScopes';

interface ScopeInputProps {
  value: string;
  onChange: (scopes: string) => void;
}

export function ScopeInput({ value, onChange }: ScopeInputProps) {
  const { data: definedScopes } = useScopes();
  const [scopeInput, setScopeInput] = useState('');
  const [showDropdown, setShowDropdown] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);

  const scopeList = useMemo(
    () => (value ? value.split(/\s+/).filter(Boolean) : []),
    [value]
  );

  const definedScopeNames = useMemo(
    () => (definedScopes ?? []).map((s) => s.name),
    [definedScopes]
  );

  const availableScopes = useMemo(
    () =>
      definedScopeNames
        .filter((name) => !scopeList.includes(name))
        .filter((name) =>
          !scopeInput || name.toLowerCase().includes(scopeInput.toLowerCase())
        ),
    [definedScopeNames, scopeList, scopeInput]
  );

  const addScope = (name: string) => {
    const trimmed = name.trim();
    if (!trimmed || scopeList.includes(trimmed)) return;
    if (!definedScopeNames.includes(trimmed)) return;
    onChange([...scopeList, trimmed].join(' '));
  };

  const removeScope = (scope: string) => {
    onChange(scopeList.filter((s) => s !== scope).join(' '));
  };

  const handleKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' || e.key === ' ' || e.key === ',') {
      e.preventDefault();
      if (availableScopes.length === 1) {
        addScope(availableScopes[0]!);
      } else {
        addScope(scopeInput);
      }
      setScopeInput('');
      setShowDropdown(false);
    } else if (e.key === 'Backspace' && !scopeInput && scopeList.length > 0) {
      removeScope(scopeList[scopeList.length - 1]!);
    } else if (e.key === 'Escape') {
      setShowDropdown(false);
    }
  };

  const handleBlur = () => {
    setTimeout(() => {
      setShowDropdown(false);
    }, 150);
  };

  const handleSelect = (name: string) => {
    addScope(name);
    setScopeInput('');
    inputRef.current?.focus();
  };

  return (
    <Form.Group className="mb-3">
      <Form.Label>Scopes</Form.Label>
      <div style={{ position: 'relative' }}>
        <div
          className="scope-input-wrapper"
          onClick={() => { inputRef.current?.focus(); setShowDropdown(true); }}
        >
          {scopeList.map((scope) => (
            <span key={scope} className="scope-chip">
              {scope}
              <button
                type="button"
                className="scope-chip-remove"
                onClick={(e) => { e.stopPropagation(); removeScope(scope); }}
                aria-label={`Remove ${scope}`}
              >
                &times;
              </button>
            </span>
          ))}
          <input
            ref={inputRef}
            type="text"
            className="scope-input-inline"
            value={scopeInput}
            onChange={(e) => { setScopeInput(e.target.value); setShowDropdown(true); }}
            onKeyDown={handleKeyDown}
            onFocus={() => setShowDropdown(true)}
            onBlur={handleBlur}
            placeholder={scopeList.length === 0 ? 'Select a scope...' : ''}
          />
        </div>
        {showDropdown && availableScopes.length > 0 && (
          <div className="scope-dropdown">
            {availableScopes.map((name) => (
              <div
                key={name}
                className="scope-dropdown-item"
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => handleSelect(name)}
              >
                {name}
              </div>
            ))}
          </div>
        )}
      </div>
      <Form.Text className="text-muted">
        Select from defined scopes
      </Form.Text>
    </Form.Group>
  );
}
