import { useI18n } from './useI18n.js';
import './SelectorIdioma.css';

export default function SelectorIdioma({ className = '' }) {
  const { idioma, cambiarIdioma, t } = useI18n();

  return (
    <select
      className={`selector-idioma ${className}`.trim()}
      value={idioma}
      onChange={(evento) => cambiarIdioma(evento.target.value)}
      aria-label={t('Idioma')}
      title={t('Idioma')}
    >
      <option value="es">Español</option>
      <option value="en">English</option>
    </select>
  );
}
