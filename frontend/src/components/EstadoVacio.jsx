import { Inbox } from 'lucide-react';
import { useI18n } from '../i18n/useI18n.js';

export default function EstadoVacio({
  icono: Icono = Inbox,
  mensaje,
  detalle,
  colSpan,
  className = '',
}) {
  const { t } = useI18n();
  const contenido = (
    <div className={`estado-vacio ${className}`.trim()}>
      {Icono && (
        <Icono className="estado-vacio__icono" size={32} aria-hidden="true" />
      )}
      <span className="estado-vacio__mensaje">{t(mensaje)}</span>
      {detalle && (
        <span className="estado-vacio__detalle">{t(detalle)}</span>
      )}
    </div>
  );

  if (colSpan) {
    return (
      <tr className="estado-vacio-fila">
        <td colSpan={colSpan}>{contenido}</td>
      </tr>
    );
  }

  return contenido;
}
