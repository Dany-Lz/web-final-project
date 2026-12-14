import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import Swal from 'sweetalert2';
import { eliminarMarca, obtenerMarcas } from '../api/marcaApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import ListadoMarcas from './ListadoMarcas';

vi.mock('../api/marcaApi', () => ({
  obtenerMarcas: vi.fn(),
  obtenerMarca: vi.fn(),
  guardarMarca: vi.fn(),
  eliminarMarca: vi.fn(),
}));

vi.mock('../api/tipoPruebaApi', () => ({
  obtenerTiposPrueba: vi.fn(),
}));

vi.mock('../components/ModalMarca', () => ({
  default: ({ isOpen, marcaEditar, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>
          {marcaEditar ? `Editando ${marcaEditar.idMarca}` : 'Nueva Marca'}
        </h2>
        <button type="button" onClick={onGuardado}>
          Simular guardado
        </button>
      </div>
    ) : null,
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const velocidad = { idTipoPrueba: 1, nombre: '100m planos', unidadMedida: 'segundos' };
const salto = { idTipoPrueba: 4, nombre: 'Salto alto', unidadMedida: 'metros' };

const marca = {
  idMarca: 'M010',
  idAtleta: '95051200123',
  nombreAtleta: 'Juan',
  apellidosAtleta: 'Pérez Rodríguez',
  ciAtleta: '95051200123',
  idComp: 'C004',
  nombreComp: 'Torneo Apertura',
  estadoComp: 'En curso',
  idTipoPrueba: 1,
  nombreTipoPrueba: '100m planos',
  unidadMedida: 'segundos',
  valorMarca: 12.5,
  puesto: 2,
  fechaRegMarca: '2026-10-05',
};

const marcaHeredada = {
  ...marca,
  idMarca: 'OLD1',
  idTipoPrueba: 4,
  nombreTipoPrueba: 'Salto alto',
  unidadMedida: 'metros',
  valorMarca: null,
  puesto: null,
  fechaRegMarca: null,
  estadoComp: 'Finalizada',
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const renderListado = () =>
  renderConSesion(
    <MemoryRouter>
      <ListadoMarcas />
    </MemoryRouter>,
  );

const buscador = () =>
  screen.getByPlaceholderText('Buscar por atleta, CI o competencia...');

beforeEach(() => {
  vi.resetAllMocks();
  obtenerMarcas.mockResolvedValue(pagina([], 0, 0, 0));
  obtenerTiposPrueba.mockResolvedValue([velocidad, salto]);
  eliminarMarca.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoMarcas — tabla, formatos, paginación y estados', () => {
  it('carga la página 0 con 10 registros y muestra la tabla completa', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marca], 0, 1, 1));

    renderListado();

    expect(
      await screen.findByText('Juan Pérez Rodríguez'),
    ).toBeInTheDocument();

    expect(
      screen.getByRole('heading', { name: 'Gestión de Marcas' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Atleta' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Competencia' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Tipo de prueba' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Valor' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Puesto' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Fecha de registro' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Acciones' }),
    ).toBeInTheDocument();

    expect(screen.getByText('95051200123')).toBeInTheDocument();
    expect(screen.getByText('Torneo Apertura')).toBeInTheDocument();
    expect(screen.getByText('En curso')).toBeInTheDocument();
    const tabla = screen.getByRole('table');
    expect(within(tabla).getByText('100m planos')).toBeInTheDocument();
    expect(screen.getByText('segundos')).toBeInTheDocument();
    expect(screen.getByText('12,50 segundos')).toBeInTheDocument();
    expect(screen.getByText('2')).toBeInTheDocument();
    expect(screen.getByText('05/10/2026')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();

    expect(obtenerMarcas).toHaveBeenCalledWith(
      expect.objectContaining({
        page: 0,
        size: 10,
        busqueda: '',
        idTipoPrueba: '',
      }),
    );
    expect(obtenerTiposPrueba).toHaveBeenCalled();
    expect(
      screen.getByRole('link', { name: 'Añadir marca desde Inscripciones' }),
    ).toHaveAttribute('href', '/inscripciones');
    expect(
      await screen.findByRole('option', { name: 'Todos' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: '100m planos' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Salto alto' })).toBeInTheDocument();
  });

  it('muestra los datos heredados nulos tal cual', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marcaHeredada], 0, 1, 1));

    renderListado();

    expect(
      await screen.findByRole('cell', { name: /Salto alto/ }),
    ).toBeInTheDocument();
    expect(screen.getByText('metros')).toBeInTheDocument();
    expect(screen.getAllByText('—')).toHaveLength(2);
    expect(screen.queryByText(/\d{2}\/\d{2}\/\d{4}/)).not.toBeInTheDocument();
  });

  it('muestra vacío cuando el total es cero', async () => {
    renderListado();

    expect(
      await screen.findByText('No se encontraron marcas'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del vacío', async () => {
    obtenerMarcas.mockRejectedValue(new Error('fallo de red'));

    renderListado();

    expect(
      await screen.findByText(
        'No se pudieron cargar las marcas. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('No se encontraron marcas')).not.toBeInTheDocument();
  });

  it('muestra carga y deshabilita la paginación', async () => {
    let resolver;
    obtenerMarcas.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderListado();

    expect(screen.getByText('Cargando marcas...')).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();

    await act(async () => {
      resolver(pagina([marca], 0, 1, 1));
    });

    expect(
      await screen.findByText('Juan Pérez Rodríguez'),
    ).toBeInTheDocument();
  });
});

describe('ListadoMarcas — búsqueda, filtros y paginación', () => {
  it('aplica debounce de 500 ms, reinicia a página 0 y aborta la consulta previa', async () => {
    obtenerMarcas.mockImplementation(({ page, busqueda }) =>
      Promise.resolve(pagina([marca], page, 30, 3, busqueda)),
    );

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    const primeraSenal = obtenerMarcas.mock.calls[0][0].signal;

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    const llamadas = obtenerMarcas.mock.calls.length;
    fireEvent.change(buscador(), { target: { value: 'Pérez' } });
    expect(obtenerMarcas).toHaveBeenCalledTimes(llamadas);

    await waitFor(
      () =>
        expect(obtenerMarcas).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'Pérez' }),
        ),
      { timeout: 2000 },
    );
    expect(primeraSenal.aborted).toBe(true);
  });

  it('envía el filtro por tipo y lo conserva al paginar', async () => {
    obtenerMarcas.mockImplementation(({ page, idTipoPrueba }) =>
      Promise.resolve(pagina([marca], page, 30, 3, '', idTipoPrueba)),
    );

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.change(screen.getByLabelText('Filtrar por tipo de prueba'), {
      target: { value: '4' },
    });
    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, idTipoPrueba: '4' }),
      ),
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 1, idTipoPrueba: '4' }),
      ),
    );
  });

  it('solicita la última página si recibe content vacío con total mayor que 0', async () => {
    obtenerMarcas
      .mockResolvedValueOnce(pagina([], 0, 30, 3))
      .mockResolvedValueOnce(pagina([marca], 2, 30, 3));

    renderListado();

    expect(await screen.findByText('Juan Pérez Rodríguez')).toBeInTheDocument();
    expect(obtenerMarcas).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 2 }),
    );
  });
});

describe('ListadoMarcas — edición y borrado', () => {
  it('abre la edición y recarga conservando filtros tras guardar', async () => {
    obtenerMarcas.mockImplementation(({ page, idTipoPrueba }) =>
      Promise.resolve(pagina([marca], page, 1, 1, '', idTipoPrueba)),
    );

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.change(screen.getByLabelText('Filtrar por tipo de prueba'), {
      target: { value: '1' },
    });
    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ idTipoPrueba: '1' }),
      ),
    );

    fireEvent.click(screen.getByTitle('Editar'));
    expect(
      screen.getByRole('heading', { name: 'Editando M010' }),
    ).toBeInTheDocument();

    const llamadas = obtenerMarcas.mock.calls.length;
    fireEvent.click(screen.getByRole('button', { name: 'Simular guardado' }));

    await waitFor(() =>
      expect(obtenerMarcas.mock.calls.length).toBeGreaterThan(llamadas),
    );
    expect(obtenerMarcas).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 0, idTipoPrueba: '1' }),
    );
  });

  it('advierte con el detalle y elimina tras confirmar', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marca], 0, 1, 1));

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        expect.objectContaining({
          title: '¿Eliminar marca?',
          text: expect.stringContaining(
            'Atleta: Juan Pérez Rodríguez (95051200123)',
          ),
        }),
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining(
          'Tipo de prueba: 100m planos (segundos)',
        ),
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('Valor: 12,50 segundos'),
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('Puesto: 2'),
      }),
    );
    expect(eliminarMarca).toHaveBeenCalledWith('M010');
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Eliminada!',
      'La marca fue eliminada correctamente.',
      'success',
    );
  });

  it('cancela el borrado sin eliminar', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marca], 0, 1, 1));
    Swal.fire.mockResolvedValue({ isConfirmed: false });

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        expect.objectContaining({ title: '¿Eliminar marca?' }),
      ),
    );
    expect(eliminarMarca).not.toHaveBeenCalled();
  });

  it('informa y recarga cuando la marca ya no existe', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marca], 0, 1, 1));
    const mensaje = 'No existe una marca con el ID M010.';
    eliminarMarca.mockRejectedValue(
      Object.assign(new Error(mensaje), { status: 404 }),
    );

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');
    const llamadas = obtenerMarcas.mock.calls.length;

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith('Información', mensaje, 'info'),
    );
    await waitFor(() =>
      expect(obtenerMarcas.mock.calls.length).toBeGreaterThan(llamadas),
    );
  });

  it('muestra un mensaje genérico y conserva la fila ante red o 500', async () => {
    obtenerMarcas.mockResolvedValue(pagina([marca], 0, 1, 1));
    eliminarMarca.mockRejectedValue(new TypeError('Failed to fetch'));

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');
    const llamadas = obtenerMarcas.mock.calls.length;

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error',
        'No se pudo completar la operación. Intente nuevamente.',
        'error',
      ),
    );
    expect(screen.getByText('Juan Pérez Rodríguez')).toBeInTheDocument();
    expect(obtenerMarcas.mock.calls.length).toBe(llamadas);
  });

  it('retrocede a la página anterior si la actual queda vacía tras eliminar', async () => {
    let consultasPaginaDos = 0;

    obtenerMarcas.mockImplementation(({ page }) => {
      if (page === 2) {
        consultasPaginaDos += 1;
        return Promise.resolve(
          consultasPaginaDos === 1
            ? pagina([marca], 2, 21, 3)
            : pagina([], 2, 20, 2),
        );
      }
      if (page === 1) {
        return Promise.resolve(pagina([marca], 1, 20, 2));
      }
      return Promise.resolve(pagina([marca], page, 21, 3));
    });
    eliminarMarca.mockResolvedValue(true);

    renderListado();
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(obtenerMarcas).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 1 }),
      ),
    );
    expect(screen.getByText('Juan Pérez Rodríguez')).toBeInTheDocument();
  });
});
