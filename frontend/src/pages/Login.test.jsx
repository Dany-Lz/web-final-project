import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';
import Login from './Login';
import { login } from '../api/authApi';

vi.mock('../api/authApi', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  cambiarClave: vi.fn(),
}));

function renderizar(entradas = ['/login']) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={entradas}>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/atletas" element={<div>Inicio</div>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
});

describe('Login', () => {
  it('inicia sesión, guarda el token y redirige al inicio', async () => {
    login.mockResolvedValue({
      token: 'token-1',
      usuario: 'ana',
      correo: 'ana@example.com',
      rol: 'CONSULTOR',
    });

    renderizar();
    fireEvent.change(screen.getByLabelText('Usuario'), { target: { value: 'ana' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'clave1234' } });
    fireEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(await screen.findByText('Inicio')).toBeInTheDocument();
    expect(login).toHaveBeenCalledWith({ usuario: 'ana', clave: 'clave1234' });
    expect(JSON.parse(localStorage.getItem(CLAVE_SESION)).token).toBe('token-1');
  });

  it('muestra el mensaje genérico cuando las credenciales son inválidas', async () => {
    login.mockRejectedValue(new Error('Credenciales inválidas.'));

    renderizar();
    fireEvent.change(screen.getByLabelText('Usuario'), { target: { value: 'ana' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'mala' } });
    fireEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Credenciales inválidas.');
  });

  it('valida que usuario y contraseña no estén vacíos', () => {
    renderizar();

    fireEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(screen.getByRole('alert')).toHaveTextContent(
      'El usuario y la contraseña son obligatorios.',
    );
    expect(login).not.toHaveBeenCalled();
  });

  it('informa cuando la sesión expiró', () => {
    renderizar(['/login?sesion=expirada']);

    expect(screen.getByRole('status')).toHaveTextContent(
      'Tu sesión expiró. Inicia sesión nuevamente.',
    );
  });
});
