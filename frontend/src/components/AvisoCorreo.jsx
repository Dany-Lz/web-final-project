import { useEffect } from 'react';
import Swal from 'sweetalert2';
import {
  AVISO_CORREO_NO_CONFIRMADO,
  EVENTO_AVISO_CORREO,
} from '../api/http';
import { useI18n } from '../i18n/useI18n.js';
import { COLOR_PRIMARIO } from '../utils/tema';

export const TEXTO_AVISO_CORREO =
  'La operación se guardó, pero el correo no se pudo confirmar.';

export default function AvisoCorreo() {
  const { t } = useI18n();

  useEffect(() => {
    if (typeof window === 'undefined') return undefined;

    const manejarAviso = (evento) => {
      if (evento?.detail?.tipo !== AVISO_CORREO_NO_CONFIRMADO) return;

      Swal.fire({
        title: t('Envío no confirmado'),
        text: t(TEXTO_AVISO_CORREO),
        icon: 'warning',
        confirmButtonText: t('Entendido'),
        confirmButtonColor: COLOR_PRIMARIO,
      });
    };

    window.addEventListener(EVENTO_AVISO_CORREO, manejarAviso);

    return () => {
      window.removeEventListener(EVENTO_AVISO_CORREO, manejarAviso);
    };
  }, [t]);

  return null;
}
