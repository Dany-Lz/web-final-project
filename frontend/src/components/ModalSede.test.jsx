import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { obtenerTodasLasCiudades } from '../api/ciudadApi';
import {
  consultarExistenciaSede,
  consultarUnicidadSede,
  guardarSede,
} from '../api/sedeApi';
import ModalSede from './ModalSede';

vi.mock('../api/sedeApi', () => ({
  guardarSede: vi.fn(),
  consultarExistenciaSede: vi.fn(),
  consultarUnicidadSede: vi.fn(),
}));

vi.mock('../api/ciudadApi', () => ({
  obtenerTodasLasCiudades: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const bogota = {
  id: 'BOG',
  nombre: 'Bogotá',
  idPais: 'COL',
  nombrePais: 'Colombia',
};

const medellin = {
  id: 'MED',
  nombre: 'Medellín',
  idPais: 'COL',
  nombrePais: 'Colombia',
};

const MENSAJE_ID_EXISTENTE = 'Ya existe una sede con este ID.';
const MENSAJE_NOMBRE_DUPLICADO =
  'Ya existe una sede con ese nombre en la ciudad seleccionada.';

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const renderModal = (props = {}) =>
  render(
    <ModalSede
      isOpen
      onClose={vi.fn()}
      sedeEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const abrirModal = async (props = {}) => {
  const utils = renderModal(props);
  await screen.findByRole('option', { name: 'Bogotá (Colombia)' });
  return utils;
};

const elegirCiudad = (container, idCiudad = 'BOG') => {
  fireEvent.change(campo(container, 'idCiudad'), {
    target: { name: 'idCiudad', value: idCiudad },
  });
};

const llenar = (container, datos = {}) => {
  const valores = { id: 'EST', nombre: 'Estadio', ...datos };
  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

beforeEach(() => {
  vi.resetAllMocks();
  obtenerTodasLasCiudades.mockResolvedValue([bogota, medellin]);
  consultarExistenciaSede.mockResolvedValue(false);
  consultarUnicidadSede.mockResolvedValue({ existe: false });
  guardarSede.mockResolvedValue({
    id: 'EST',
    nombre: 'Estadio',
    idCiudad: 'BOG',
    nombreCiudad: 'Bogotá',
    nombrePais: 'Colombia',
  });
  Swal.fire.mockResolvedValue({});
});

describe('ModalSede — estructura y precarga', () => {
  it('muestra ID, Nombre y un desplegable simple con todas las ciudades', async () => {
    const { container } = await abrirModal();
    const selector = campo(container, 'idCiudad');

    expect(
      screen.getByRole('heading', { name: 'Nueva Sede' }),
    ).toBeInTheDocument();
    expect(screen.getByText('ID de la Sede *')).toBeInTheDocument();
    expect(screen.getByText('Nombre de la Sede *')).toBeInTheDocument();
    expect(screen.getByText('Ciudad *')).toBeInTheDocument();
    expect(selector.tagName).toBe('SELECT');
    expect(selector.value).toBe('');
    expect(
      screen.getByRole('option', { name: 'Seleccione una ciudad' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Bogotá (Colombia)' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Medellín (Colombia)' }),
    ).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('muestra la carga y deshabilita el desplegable', () => {
    obtenerTodasLasCiudades.mockImplementation(() => new Promise(() => {}));
    const { container } = renderModal();

    expect(screen.getByText('Cargando ciudades...')).toBeInTheDocument();
    expect(campo(container, 'idCiudad')).toBeDisabled();
  });

  it('muestra el error de carga y permite reintentar', async () => {
    obtenerTodasLasCiudades
      .mockRejectedValueOnce(new Error('fallo de red'))
      .mockResolvedValueOnce([bogota]);
    const { container } = renderModal();

    expect(
      await screen.findByText('No se pudieron cargar las ciudades.'),
    ).toBeInTheDocument();
    expect(campo(container, 'idCiudad')).toBeDisabled();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('option', { name: 'Bogotá (Colombia)' }),
    ).toBeInTheDocument();
    expect(obtenerTodasLasCiudades).toHaveBeenCalledTimes(2);
    expect(campo(container, 'idCiudad')).not.toBeDisabled();
  });

  it('muestra el estado vacío y bloquea el guardado', async () => {
    obtenerTodasLasCiudades.mockResolvedValue([]);
    const { container } = renderModal();

    expect(
      await screen.findByText('No hay ciudades disponibles.'),
    ).toBeInTheDocument();
    expect(campo(container, 'idCiudad')).toBeDisabled();
    expect(botonGuardar()).toBeDisabled();
  });

  it('en edición precarga los valores y deshabilita el ID', async () => {
    const { container } = await abrirModal({
      sedeEditar: {
        id: 'EST',
        nombre: 'Estadio',
        idCiudad: 'BOG',
        nombreCiudad: 'Bogotá',
        nombrePais: 'Colombia',
      },
    });

    expect(
      screen.getByRole('heading', { name: 'Editar Sede' }),
    ).toBeInTheDocument();
    const entradaId = campo(container, 'id');
    expect(entradaId).toBeDisabled();
    expect(entradaId.value).toBe('EST');
    expect(campo(container, 'nombre').value).toBe('Estadio');
    expect(campo(container, 'idCiudad').value).toBe('BOG');
  });
});

describe('ModalSede — validaciones y pre-chequeos', () => {
  it('muestra el error del ID tras interactuar y no consulta si es inválido', async () => {
    const { container } = await abrirModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: 'ES' },
    });
    fireEvent.blur(campo(container, 'id'));

    expect(
      screen.getByText('El ID de la sede debe tener entre 3 y 5 letras (A-Z).'),
    ).toBeInTheDocument();
    expect(campo(container, 'id')).toHaveClass('input-with-error');
    expect(consultarExistenciaSede).not.toHaveBeenCalled();
    expect(botonGuardar()).toBeDisabled();
  });

  it('normaliza y marca el ID existente, bloqueando el guardado', async () => {
    consultarExistenciaSede.mockResolvedValue(true);
    const { container } = await abrirModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: ' est ' },
    });
    fireEvent.blur(campo(container, 'id'));

    expect(await screen.findByText(MENSAJE_ID_EXISTENTE)).toBeInTheDocument();
    expect(consultarExistenciaSede).toHaveBeenCalledWith('EST');
    expect(botonGuardar()).toBeDisabled();
  });

  it('un fallo de red en el ID no bloquea el guardado', async () => {
    consultarExistenciaSede.mockRejectedValue(new TypeError('Failed to fetch'));
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container);
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() => expect(consultarExistenciaSede).toHaveBeenCalled());
    expect(screen.queryByText(MENSAJE_ID_EXISTENTE)).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('en edición no consulta la existencia del ID', async () => {
    const { container } = await abrirModal({
      sedeEditar: {
        id: 'EST',
        nombre: 'Estadio',
        idCiudad: 'BOG',
        nombreCiudad: 'Bogotá',
        nombrePais: 'Colombia',
      },
    });

    fireEvent.blur(campo(container, 'id'));

    expect(consultarExistenciaSede).not.toHaveBeenCalled();
  });

  it('marca el nombre duplicado al salir del campo', async () => {
    consultarUnicidadSede.mockResolvedValue({ existe: true });
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container);
    fireEvent.blur(campo(container, 'nombre'));

    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
    expect(consultarUnicidadSede).toHaveBeenCalledWith({
      nombre: 'Estadio',
      idCiudad: 'BOG',
    });
    expect(botonGuardar()).toBeDisabled();
  });

  it('consulta la unicidad al seleccionar otra ciudad', async () => {
    consultarUnicidadSede.mockResolvedValue({ existe: true });
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container, 'MED');

    await waitFor(() =>
      expect(consultarUnicidadSede).toHaveBeenCalledWith({
        nombre: 'Estadio',
        idCiudad: 'MED',
      }),
    );
    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
  });

  it('en edición excluye la propia sede al consultar la unicidad', async () => {
    const { container } = await abrirModal({
      sedeEditar: {
        id: 'EST',
        nombre: 'Estadio',
        idCiudad: 'BOG',
        nombreCiudad: 'Bogotá',
        nombrePais: 'Colombia',
      },
    });

    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() =>
      expect(consultarUnicidadSede).toHaveBeenCalledWith({
        nombre: 'Estadio',
        idCiudad: 'BOG',
        idExcluir: 'EST',
      }),
    );
  });

  it('un fallo de red en la unicidad no bloquea el guardado', async () => {
    consultarUnicidadSede.mockRejectedValue(new TypeError('Failed to fetch'));
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container);
    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() => expect(consultarUnicidadSede).toHaveBeenCalled());
    expect(screen.queryByText(MENSAJE_NOMBRE_DUPLICADO)).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('deshabilita Guardar mientras el pre-chequeo está pendiente', async () => {
    let resolver;
    consultarUnicidadSede.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container);

    expect(await screen.findByText('Verificando nombre...')).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();

    await act(async () => {
      resolver({ existe: false });
    });

    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('ignora una respuesta obsoleta del pre-chequeo de nombre', async () => {
    let resolverVieja;
    let resolverNueva;
    consultarUnicidadSede
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            resolverVieja = resolve;
          }),
      )
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            resolverNueva = resolve;
          }),
      );
    const { container } = await abrirModal();

    llenar(container);
    elegirCiudad(container);
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Estadio Nuevo' },
    });
    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() => expect(consultarUnicidadSede).toHaveBeenCalledTimes(2));

    await act(async () => {
      resolverNueva({ existe: false });
    });
    await act(async () => {
      resolverVieja({ existe: true });
    });

    expect(screen.queryByText(MENSAJE_NOMBRE_DUPLICADO)).not.toBeInTheDocument();
  });
});

describe('ModalSede — guardado y errores', () => {
  it('aplica trim, mayúsculas y colapso de espacios, guarda, avisa y cierra', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = await abrirModal({ onClose, onGuardado });

    llenar(container, {
      id: ' est ',
      nombre: '  Estadio   Nacional  ',
    });
    elegirCiudad(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarSede).toHaveBeenCalledWith(
        { id: 'EST', nombre: 'Estadio Nacional', idCiudad: 'BOG' },
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Sede creada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('en edición envía PUT con el ID de la sede', async () => {
    const { container } = await abrirModal({
      sedeEditar: {
        id: 'EST',
        nombre: 'Estadio',
        idCiudad: 'BOG',
        nombreCiudad: 'Bogotá',
        nombrePais: 'Colombia',
      },
    });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Estadio Nuevo' },
    });
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarSede).toHaveBeenCalledWith(
        { id: 'EST', nombre: 'Estadio Nuevo', idCiudad: 'BOG' },
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Sede actualizada correctamente.',
      'success',
    );
  });

  it('no envía si el formulario tiene errores y avisa al usuario', async () => {
    const { container } = renderModal();

    fireEvent.submit(container.querySelector('form'));

    expect(Swal.fire).toHaveBeenCalledWith(
      'Atención',
      'Por favor, corrija los errores en rojo antes de guardar.',
      'warning',
    );
    expect(guardarSede).not.toHaveBeenCalled();
  });

  it('muestra inline el duplicado de nombre devuelto por el servidor sin cerrar', async () => {
    guardarSede.mockRejectedValue(new Error(MENSAJE_NOMBRE_DUPLICADO));
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    elegirCiudad(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('muestra inline el duplicado de ID devuelto por el servidor sin cerrar', async () => {
    guardarSede.mockRejectedValue(new Error('Ya existe una sede con el ID EST.'));
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    elegirCiudad(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(await screen.findByText(MENSAJE_ID_EXISTENTE)).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('muestra el error genérico del servidor sin cerrar el modal', async () => {
    guardarSede.mockRejectedValue(new Error('Ocurrió un error inesperado.'));
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    elegirCiudad(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'Ocurrió un error inesperado.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
  });

  it('cancela y cierra sin guardar', async () => {
    const onClose = vi.fn();
    await abrirModal({ onClose });

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(guardarSede).not.toHaveBeenCalled();
  });
});
