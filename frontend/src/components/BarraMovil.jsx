import { Menu } from 'lucide-react';
import { useI18n } from '../i18n/useI18n.js';
import SelectorIdioma from '../i18n/SelectorIdioma.jsx';
import LogoAthelon from './LogoAthelon';
import './BarraMovil.css';

export default function BarraMovil({ menuAbierto, onAbrir }) {
  const { t } = useI18n();

  return (
    <header className="barra-movil">
      <button
        type="button"
        className="barra-movil__menu"
        onClick={onAbrir}
        aria-label={t('Abrir menú')}
        aria-expanded={menuAbierto}
        aria-controls="menu-principal"
      >
        <Menu size={24} />
      </button>

      <div className="barra-movil__marca">
        <LogoAthelon size={26} title="Athelon" />
        <span className="barra-movil__titulo">Athelon</span>
      </div>

      <SelectorIdioma className="selector-idioma--barra" />
    </header>
  );
}
