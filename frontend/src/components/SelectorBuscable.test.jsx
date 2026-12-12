import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import SelectorBuscable from './SelectorBuscable';

const juan = {
  numId: '95051200123',
  nombre: 'Juan',
  apellidos: 'Pérez Rodríguez',
};

const ana = {
  numId: '96051200456',
  nombre: 'Ana',
  apellidos: 'Martínez',
};

const cargar = vi.fn();

const etiqueta = (item) => `${item.nombre} ${item.apellidos} — ${item.numId}`;

const renderSelector = (props = {}) =>
  render(
    <SelectorBuscable
      id="buscador"
      ariaLabel="Buscar atleta"
      placeholder="Buscar atleta..."
      buscar={cargar}
      obtenerClave={(item) => item.numId}
      obtenerEtiqueta={etiqueta}
      mensajeCargando="Cargando atletas..."
      mensajeError="No se pudieron cargar los atletas."
      mensajeVacio="No hay atletas disponibles."
      mensajeSinResultados="No se encontraron atletas."
      {...props}
    />,
  );

beforeEach(() => {
  cargar.mockReset();
  cargar.mockResolvedValue({ content: [juan, ana] });
});

afterEach(() => {
  vi.useRealTimers();
});

describe('SelectorBuscable', () => {
  it('carga opciones iniciales y las muestra al enfocar', async () => {
    renderSelector();

    const input = screen.getByRole('combobox', { name: 'Buscar atleta' });
    fireEvent.focus(input);

    expect(
      await screen.findByRole('option', { name: /Juan Pérez Rodríguez/ }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: /Ana Martínez/ }),
    ).toBeInTheDocument();
    expect(cargar).toHaveBeenCalledWith(
      expect.objectContaining({ busqueda: '' }),
    );
  });

  it('aplica debounce, consulta al servidor y cancela la petición anterior', async () => {
    vi.useFakeTimers();
    renderSelector();

    await act(async () => {
      await vi.runAllTimersAsync();
    });

    cargar.mockClear();
    const input = screen.getByRole('combobox', { name: 'Buscar atleta' });

    fireEvent.change(input, { target: { value: 'juan' } });
    await act(async () => {
      await vi.advanceTimersByTimeAsync(299);
    });
    expect(cargar).not.toHaveBeenCalled();

    await act(async () => {
      await vi.advanceTimersByTimeAsync(1);
    });
    expect(cargar).toHaveBeenCalledWith(
      expect.objectContaining({ busqueda: 'juan' }),
    );

    const primeraSenal = cargar.mock.calls[0][0].signal;
    fireEvent.change(input, { target: { value: 'ana' } });
    await act(async () => {
      await vi.advanceTimersByTimeAsync(300);
    });

    expect(primeraSenal.aborted).toBe(true);
    expect(cargar).toHaveBeenLastCalledWith(
      expect.objectContaining({ busqueda: 'ana' }),
    );
  });

  it('selecciona con teclado y permite limpiar la selección', async () => {
    const onSeleccion = vi.fn();
    renderSelector({ onSeleccion });

    const input = screen.getByRole('combobox', { name: 'Buscar atleta' });
    fireEvent.focus(input);
    await screen.findByRole('option', { name: /Juan Pérez Rodríguez/ });

    fireEvent.keyDown(input, { key: 'ArrowDown' });
    fireEvent.keyDown(input, { key: 'Enter' });

    expect(onSeleccion).toHaveBeenCalledWith(juan);
    expect(screen.getByText(/Juan Pérez Rodríguez/)).toBeInTheDocument();

    fireEvent.click(
      screen.getByRole('button', { name: 'Quitar selección' }),
    );

    expect(onSeleccion).toHaveBeenLastCalledWith(null);
    expect(
      screen.queryByRole('button', { name: 'Quitar selección' }),
    ).not.toBeInTheDocument();
  });

  it('muestra error y permite reintentar', async () => {
    cargar
      .mockRejectedValueOnce(new Error('fallo'))
      .mockResolvedValueOnce({ content: [juan] });

    renderSelector();

    fireEvent.focus(screen.getByRole('combobox', { name: 'Buscar atleta' }));

    expect(
      await screen.findByText('No se pudieron cargar los atletas.'),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('option', { name: /Juan Pérez Rodríguez/ }),
    ).toBeInTheDocument();
  });

  it('distingue catálogo vacío de búsqueda sin coincidencias', async () => {
    cargar.mockResolvedValue({ content: [] });
    renderSelector({ debounceMs: 0 });

    fireEvent.focus(screen.getByRole('combobox', { name: 'Buscar atleta' }));

    expect(
      await screen.findByText('No hay atletas disponibles.'),
    ).toBeInTheDocument();

    fireEvent.change(
      screen.getByRole('combobox', { name: 'Buscar atleta' }),
      { target: { value: 'zzz' } },
    );

    expect(
      await screen.findByText('No se encontraron atletas.'),
    ).toBeInTheDocument();
  });
});
