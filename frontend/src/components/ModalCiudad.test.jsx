import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  consultarExistenciaCiudad,
  consultarUnicidadCiudad,
  guardarCiudad,
} from '../api/ciudadApi';
import { obtenerPaises } from '../api/paisApi';
import ModalCiudad from './ModalCiudad';

vi.mock('../api/ciudadApi', () => ({
  guardarCiudad: vi.fn(),
  consultarExistenciaCiudad: vi.fn(),
  consultarUnicidadCiudad: vi.fn(),
}));

vi.mock('../api/paisApi', () => ({
  obtenerPaises: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const paises = [
  { id: 'COL', nombre: 'Colombia' },
  { id: 'MEX', nombre: 'México' },
];

const MENSAJE_ID_EXISTENTE = 'Ya existe una ciudad con este ID.';
const MENSAJE_NOMBRE_DUPLICADO =
  'Ya existe una ciudad con ese nombre en el país seleccionado.';

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const renderModal = (props = {}) =>
  render(
    <ModalCiudad
      isOpen
      onClose={vi.fn()}
      ciudadEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const abrirModal = async (props = {}) => {
  const utils = renderModal(props);
  await screen.findByRole('option', { name: 'Colombia' });
  return utils;
};

const llenar = (container, datos = {}) => {
  const valores = { id: 'BOG', nombre: 'Bogotá', idPais: 'COL', ...datos };
  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

beforeEach(() => {
  vi.resetAllMocks();
  obtenerPaises.mockResolvedValue(paises);
  consultarExistenciaCiudad.mockResolvedValue(false);
  consultarUnicidadCiudad.mockResolvedValue({ existe: false });
  guardarCiudad.mockResolvedValue({
    id: 'BOG',
    nombre: 'Bogotá',
    idPais: 'COL',
    nombrePais: 'Colombia',
  });
  Swal.fire.mockResolvedValue({});
});

describe('ModalCiudad — catálogo de países', () => {
  it('muestra el estado de carga mientras llegan los países', async () => {
    let resolver;
    obtenerPaises.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderModal();

    expect(screen.getByText('Cargando países...')).toBeInTheDocument();

    await act(async () => {
      resolver(paises);
    });

    expect(await screen.findByRole('option', { name: 'Colombia' })).toBeInTheDocument();
  });

  it('muestra un error con reintento y vuelve a cargar el catálogo', async () => {
    obtenerPaises
      .mockRejectedValueOnce(new Error('fallo de red'))
      .mockResolvedValueOnce(paises);

    renderModal();

    expect(
      await screen.findByText('No se pudieron cargar los países.'),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('option', { name: 'Colombia' })).toBeInTheDocument();
    expect(obtenerPaises).toHaveBeenCalledTimes(2);
  });

  it('sin países muestra un aviso y deshabilita Guardar', async () => {
    obtenerPaises.mockResolvedValue([]);

    renderModal();

    expect(await screen.findByText('No hay países disponibles.')).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });
});

describe('ModalCiudad — validación y pre-chequeo', () => {
  it('muestra el error del ID tras interactuar y no consulta si es inválido', async () => {
    const { container } = await abrirModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: 'BO' },
    });
    fireEvent.blur(campo(container, 'id'));

    expect(
      screen.getByText('El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).'),
    ).toBeInTheDocument();
    expect(campo(container, 'id')).toHaveClass('input-with-error');
    expect(consultarExistenciaCiudad).not.toHaveBeenCalled();
    expect(botonGuardar()).toBeDisabled();
  });

  it('normaliza y marca el ID existente, bloqueando el guardado', async () => {
    consultarExistenciaCiudad.mockResolvedValue(true);
    const { container } = await abrirModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: ' bog ' },
    });
    fireEvent.blur(campo(container, 'id'));

    expect(await screen.findByText(MENSAJE_ID_EXISTENTE)).toBeInTheDocument();
    expect(consultarExistenciaCiudad).toHaveBeenCalledWith('BOG');
    expect(botonGuardar()).toBeDisabled();
  });

  it('limpia el error del ID al modificarlo y permite guardar si está libre', async () => {
    consultarExistenciaCiudad.mockResolvedValueOnce(true);
    const { container } = await abrirModal();

    llenar(container);
    fireEvent.blur(campo(container, 'id'));
    await screen.findByText(MENSAJE_ID_EXISTENTE);

    consultarExistenciaCiudad.mockResolvedValueOnce(false);
    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: 'MED' },
    });
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() =>
      expect(screen.queryByText(MENSAJE_ID_EXISTENTE)).not.toBeInTheDocument(),
    );
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('un fallo de red en el ID no bloquea el guardado', async () => {
    consultarExistenciaCiudad.mockRejectedValue(new TypeError('Failed to fetch'));
    const { container } = await abrirModal();

    llenar(container);
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() => expect(consultarExistenciaCiudad).toHaveBeenCalled());
    expect(screen.queryByText(MENSAJE_ID_EXISTENTE)).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('en edición deshabilita el ID y no consulta su existencia', async () => {
    const { container } = await abrirModal({
      ciudadEditar: { id: 'BOG', nombre: 'Bogotá', idPais: 'COL' },
    });

    const entradaId = campo(container, 'id');
    expect(entradaId).toBeDisabled();
    expect(entradaId.value).toBe('BOG');

    fireEvent.blur(entradaId);

    expect(consultarExistenciaCiudad).not.toHaveBeenCalled();
    expect(screen.queryByText(MENSAJE_ID_EXISTENTE)).not.toBeInTheDocument();
  });

  it('marca el nombre duplicado al salir del campo', async () => {
    consultarUnicidadCiudad.mockResolvedValue({ existe: true });
    const { container } = await abrirModal();

    llenar(container);
    fireEvent.blur(campo(container, 'nombre'));

    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
    expect(consultarUnicidadCiudad).toHaveBeenCalledWith({
      nombre: 'Bogotá',
      idPais: 'COL',
    });
    expect(botonGuardar()).toBeDisabled();
  });

  it('consulta la unicidad al cambiar el país y usa los datos normalizados', async () => {
    consultarUnicidadCiudad.mockResolvedValue({ existe: true });
    const { container } = await abrirModal();

    llenar(container, { idPais: 'COL' });
    fireEvent.change(campo(container, 'idPais'), {
      target: { name: 'idPais', value: 'MEX' },
    });

    await waitFor(() =>
      expect(consultarUnicidadCiudad).toHaveBeenCalledWith({
        nombre: 'Bogotá',
        idPais: 'MEX',
      }),
    );
    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('en edición excluye la propia ciudad al consultar la unicidad', async () => {
    const { container } = await abrirModal({
      ciudadEditar: { id: 'BOG', nombre: 'Bogotá', idPais: 'COL' },
    });

    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() =>
      expect(consultarUnicidadCiudad).toHaveBeenCalledWith({
        nombre: 'Bogotá',
        idPais: 'COL',
        idExcluir: 'BOG',
      }),
    );
  });

  it('un fallo de red en la unicidad no bloquea el guardado', async () => {
    consultarUnicidadCiudad.mockRejectedValue(new TypeError('Failed to fetch'));
    const { container } = await abrirModal();

    llenar(container);
    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() => expect(consultarUnicidadCiudad).toHaveBeenCalled());
    expect(screen.queryByText(MENSAJE_NOMBRE_DUPLICADO)).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('deshabilita Guardar mientras el pre-chequeo está pendiente', async () => {
    let resolver;
    consultarUnicidadCiudad.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );
    const { container } = await abrirModal();

    llenar(container);
    fireEvent.blur(campo(container, 'nombre'));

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
    consultarUnicidadCiudad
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

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: 'BOG' },
    });
    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Bogotá' },
    });
    fireEvent.change(campo(container, 'idPais'), {
      target: { name: 'idPais', value: 'COL' },
    });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Medellín' },
    });
    fireEvent.blur(campo(container, 'nombre'));

    await waitFor(() => expect(consultarUnicidadCiudad).toHaveBeenCalledTimes(2));

    await act(async () => {
      resolverNueva({ existe: false });
    });
    await act(async () => {
      resolverVieja({ existe: true });
    });

    expect(screen.queryByText(MENSAJE_NOMBRE_DUPLICADO)).not.toBeInTheDocument();
  });
});

describe('ModalCiudad — alta y edición', () => {
  it('en alta no preselecciona país', async () => {
    const { container } = await abrirModal();

    expect(campo(container, 'idPais').value).toBe('');
    expect(botonGuardar()).toBeDisabled();
  });

  it('aplica trim, mayúsculas y colapso de espacios, guarda, avisa y cierra', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = await abrirModal({ onClose, onGuardado });

    llenar(container, {
      id: ' bog ',
      nombre: '  Bogotá   D.C.  ',
      idPais: 'COL',
    });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarCiudad).toHaveBeenCalledWith(
        { id: 'BOG', nombre: 'Bogotá D.C.', idPais: 'COL' },
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Ciudad creada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('en edición precarga los valores, mantiene el ID inmutable y envía PUT', async () => {
    const { container } = await abrirModal({
      ciudadEditar: {
        id: 'BOG',
        nombre: 'Bogotá',
        idPais: 'COL',
        nombrePais: 'Colombia',
      },
    });

    expect(screen.getByRole('heading', { name: 'Editar Ciudad' })).toBeInTheDocument();
    expect(campo(container, 'id')).toBeDisabled();
    expect(campo(container, 'idPais').value).toBe('COL');

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Santafé de Bogotá' },
    });
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarCiudad).toHaveBeenCalledWith(
        { id: 'BOG', nombre: 'Santafé de Bogotá', idPais: 'COL' },
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Ciudad actualizada correctamente.',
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
    expect(guardarCiudad).not.toHaveBeenCalled();
  });

  it('muestra inline el duplicado devuelto por el servidor sin cerrar', async () => {
    guardarCiudad.mockRejectedValue(new Error(MENSAJE_NOMBRE_DUPLICADO));
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(await screen.findByText(MENSAJE_NOMBRE_DUPLICADO)).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
    expect(Swal.fire).not.toHaveBeenCalledWith(
      '¡Éxito!',
      expect.any(String),
      'success',
    );
  });

  it('muestra el error genérico del servidor sin cerrar el modal', async () => {
    guardarCiudad.mockRejectedValue(new Error('Ocurrió un error inesperado.'));
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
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
    expect(guardarCiudad).not.toHaveBeenCalled();
  });
});
