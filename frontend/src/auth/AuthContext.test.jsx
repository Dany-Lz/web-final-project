import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthProvider } from './AuthContext';
import { useAuth } from './useAuth';
import { CLAVE_SESION } from './sesion';

function Consumidor() {
  const { usuario, rol, token, estaAutenticado, login, logout, actualizarToken } = useAuth();
  return (
    <div>
      <span data-testid="estado">{estaAutenticado ? 'autenticado' : 'anonimo'}</span>
      <span data-testid="usuario">{usuario ?? ''}</span>
      <span data-testid="rol">{rol ?? ''}</span>
      <span data-testid="token">{token ?? ''}</span>
      <button
        onClick={() => login({
          token: 'token-1',
          usuario: 'ana',
          correo: 'ana@example.com',
          rol: 'CONSULTOR',
        })}
      >
        login
      </button>
      <button onClick={logout}>logout</button>
      <button onClick={() => actualizarToken('token-2')}>renovar</button>
    </div>
  );
}

function renderizar() {
  return render(
    <AuthProvider>
      <Consumidor />
    </AuthProvider>,
  );
}

beforeEach(() => {
  localStorage.clear();
});

describe('AuthProvider', () => {
  it('restaura la sesión guardada en localStorage', () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({
      token: 'guardado',
      usuario: 'bruno',
      correo: 'bruno@example.com',
      rol: 'ORGANIZADOR',
    }));

    renderizar();

    expect(screen.getByTestId('estado')).toHaveTextContent('autenticado');
    expect(screen.getByTestId('usuario')).toHaveTextContent('bruno');
    expect(screen.getByTestId('rol')).toHaveTextContent('ORGANIZADOR');
    expect(screen.getByTestId('token')).toHaveTextContent('guardado');
  });

  it('login guarda la sesión y actualiza el estado', () => {
    renderizar();

    fireEvent.click(screen.getByRole('button', { name: 'login' }));

    expect(screen.getByTestId('estado')).toHaveTextContent('autenticado');
    expect(screen.getByTestId('usuario')).toHaveTextContent('ana');
    expect(JSON.parse(localStorage.getItem(CLAVE_SESION))).toMatchObject({
      token: 'token-1',
      usuario: 'ana',
      rol: 'CONSULTOR',
    });
  });

  it('logout limpia la sesión y el estado', () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'guardado', usuario: 'ana' }));

    renderizar();
    fireEvent.click(screen.getByRole('button', { name: 'logout' }));

    expect(screen.getByTestId('estado')).toHaveTextContent('anonimo');
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
  });

  it('actualizarToken renueva el token guardado', () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'viejo', usuario: 'ana' }));

    renderizar();
    fireEvent.click(screen.getByRole('button', { name: 'renovar' }));

    expect(screen.getByTestId('token')).toHaveTextContent('token-2');
    expect(JSON.parse(localStorage.getItem(CLAVE_SESION)).token).toBe('token-2');
  });
});
