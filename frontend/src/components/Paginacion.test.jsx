import { render, screen, fireEvent } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import Paginacion from './Paginacion';

describe('Paginacion', () => {
  it('muestra el rango visible y el total', () => {
    render(
      <Paginacion page={1} size={10} totalElements={35} totalPages={4} onPageChange={() => {}} />,
    );

    expect(screen.getByText('Mostrando 11–20 de 35')).toBeInTheDocument();
  });

  it('renderiza un botón por página y marca la activa', () => {
    render(
      <Paginacion page={1} size={10} totalElements={35} totalPages={4} onPageChange={() => {}} />,
    );

    expect(screen.getByRole('button', { name: '1' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '4' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '2' })).toHaveAttribute('aria-current', 'page');
  });

  it('deshabilita anterior en la primera página', () => {
    render(
      <Paginacion page={0} size={10} totalElements={35} totalPages={4} onPageChange={() => {}} />,
    );

    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeEnabled();
  });

  it('deshabilita siguiente en la última página', () => {
    render(
      <Paginacion page={3} size={10} totalElements={35} totalPages={4} onPageChange={() => {}} />,
    );

    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();
  });

  it('notifica el cambio de página con índice base 0', () => {
    const onPageChange = vi.fn();
    render(
      <Paginacion page={1} size={10} totalElements={35} totalPages={4} onPageChange={onPageChange} />,
    );

    fireEvent.click(screen.getByRole('button', { name: '3' }));

    expect(onPageChange).toHaveBeenCalledWith(2);
  });

  it('muestra 0–0 y deshabilita controles sin resultados', () => {
    render(
      <Paginacion page={0} size={10} totalElements={0} totalPages={0} onPageChange={() => {}} />,
    );

    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();
    expect(screen.queryByRole('button', { name: '1' })).not.toBeInTheDocument();
  });

  it('deshabilita todos los controles cuando disabled es verdadero', () => {
    render(
      <Paginacion
        page={1}
        size={10}
        totalElements={35}
        totalPages={4}
        onPageChange={() => {}}
        disabled
      />,
    );

    expect(screen.getByRole('button', { name: '1' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();
  });
});
