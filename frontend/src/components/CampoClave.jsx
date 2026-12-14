import { useId, useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';
import { useI18n } from '../i18n/useI18n.js';
import './CampoClave.css';

export default function CampoClave({
  id,
  name,
  label,
  value,
  onChange,
  autoComplete,
  maxLength,
  placeholder,
  className = '',
  inputClassName = '',
  error = '',
  disabled = false,
  ...inputProps
}) {
  const { t } = useI18n();
  const idGenerado = useId();
  const inputId = id || idGenerado;
  const errorId = error ? `${inputId}-error` : undefined;
  const [visible, setVisible] = useState(false);
  const clasesInput = ['campo-clave__input', inputClassName]
    .filter(Boolean)
    .join(' ');

  return (
    <div className={`campo-clave ${className}`.trim()}>
      <label className="campo-clave__etiqueta" htmlFor={inputId}>
        {t(label)}
      </label>
      <div className="campo-clave__control">
        <input
          {...inputProps}
          id={inputId}
          className={clasesInput}
          name={name}
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={onChange}
          autoComplete={autoComplete}
          maxLength={maxLength}
          placeholder={t(placeholder)}
          disabled={disabled}
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={errorId}
        />
        <button
          type="button"
          className="campo-clave__toggle"
          aria-label={t(visible ? 'Ocultar contraseña' : 'Mostrar contraseña')}
          aria-pressed={visible}
          aria-controls={inputId}
          onClick={() => setVisible((actual) => !actual)}
          disabled={disabled}
        >
          {visible ? <EyeOff size={18} /> : <Eye size={18} />}
        </button>
      </div>
      {error && (
        <span id={errorId} className="campo-clave__error" role="alert">
          {t(error)}
        </span>
      )}
    </div>
  );
}
