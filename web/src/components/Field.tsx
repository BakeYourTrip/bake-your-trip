import { useId, type ReactNode } from 'react';
import Icon from '../art/Icon';
import ui from '../styles/ui.module.css';

interface ControlProps {
  id: string;
  'aria-describedby'?: string;
  'aria-invalid'?: boolean;
}

interface FieldProps {
  label: string;
  error?: string;
  hint?: string;
  children: (props: ControlProps) => ReactNode;
}

/** A labelled control with optional hint and error text tied to it by aria-describedby. */
export default function Field({ label, error, hint, children }: FieldProps) {
  const id = useId();
  const hintId = `${id}-hint`;
  const errorId = `${id}-error`;
  const describedBy = [hint ? hintId : null, error ? errorId : null].filter(Boolean).join(' ') || undefined;

  return (
    <div className={ui.field}>
      <label className={ui.label} htmlFor={id}>
        {label}
      </label>
      {children({ id, 'aria-describedby': describedBy, 'aria-invalid': error ? true : undefined })}
      {hint && (
        <span id={hintId} className={ui.hint}>
          {hint}
        </span>
      )}
      {error && (
        <span id={errorId} className={ui.error}>
          <Icon name="alert" size={16} style={{ flex: 'none', marginTop: 2 }} />
          <span>{error}</span>
        </span>
      )}
    </div>
  );
}
