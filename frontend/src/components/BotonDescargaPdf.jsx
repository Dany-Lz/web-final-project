import { useState } from 'react';
import { Download } from 'lucide-react';
import Swal from 'sweetalert2';
import { useI18n } from '../i18n/useI18n.js';

export const MENSAJE_ERROR_PDF = 'No se pudo generar el PDF. Intente nuevamente.';

export default function BotonDescargaPdf({
  deshabilitado = false,
  alGenerar,
  etiqueta = 'Descargar PDF',
}) {
  const { t } = useI18n();
  const [generando, setGenerando] = useState(false);

  const descargar = async () => {
    if (deshabilitado || generando) return;

    setGenerando(true);
    try {
      await alGenerar?.();
    } catch {
      await Swal.fire(t('Error'), t(MENSAJE_ERROR_PDF), 'error');
    } finally {
      setGenerando(false);
    }
  };

  return (
    <button
      type="button"
      className="reportes-btn-pdf"
      onClick={descargar}
      disabled={deshabilitado || generando}
    >
      <Download size={18} />
      {t(etiqueta)}
    </button>
  );
}
