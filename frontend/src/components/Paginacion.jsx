import { ChevronLeft, ChevronRight } from "lucide-react";
import { useI18n } from '../i18n/useI18n.js';

export default function Paginacion({
  page,
  size,
  totalElements,
  totalPages,
  onPageChange,
  disabled = false,
}) {
  const { t } = useI18n();
  const inicio = totalElements === 0 ? 0 : page * size + 1;
  const fin = totalElements === 0 ? 0 : Math.min((page + 1) * size, totalElements);
  const paginas = Array.from({ length: totalPages }, (_, indice) => indice);
  const esPrimera = page <= 0;
  const esUltima = totalPages === 0 || page >= totalPages - 1;

  return (
    <div className="paginacion">
      <div>
        {t('Mostrando {inicio}–{fin} de {total}', {
          inicio,
          fin,
          total: totalElements,
        })}
      </div>
      <div className="paginacion-botones">
        <button
          type="button"
          className="btn-pagina"
          onClick={() => onPageChange(page - 1)}
          disabled={disabled || esPrimera}
          aria-label={t('Página anterior')}
        >
          <ChevronLeft size={16} />
        </button>

        {paginas.map((indice) => (
          <button
            key={indice}
            type="button"
            className={`btn-pagina${indice === page ? " btn-pagina--activo" : ""}`}
            onClick={() => onPageChange(indice)}
            disabled={disabled}
            aria-current={indice === page ? "page" : undefined}
          >
            {indice + 1}
          </button>
        ))}

        <button
          type="button"
          className="btn-pagina"
          onClick={() => onPageChange(page + 1)}
          disabled={disabled || esUltima}
          aria-label={t('Página siguiente')}
        >
          <ChevronRight size={16} />
        </button>
      </div>
    </div>
  );
}
