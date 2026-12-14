import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';
import { I18nProvider } from '../i18n/I18nContext.jsx';
import { CLAVE_IDIOMA } from '../i18n/idiomaActual.js';
import Login from './Login';
import { login } from '../api/authApi';

vi.mock('../api/authApi', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  cambiarClave: vi.fn(),
}));

function renderizar(entradas = ['/login'], { conI18n = false } = {}) {
  const contenido = (
    <AuthProvider>
      <MemoryRouter initialEntries={entradas}>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/atletas" element={<div>Inicio</div>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );

  return render(conI18n ? <I18nProvider>{contenido}</I18nProvider> : contenido);
}

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
});

describe('Login', () => {
  it('muestra la marca Athelon', () => {
    renderizar();

    expect(screen.getByRole('img', { name: 'Athelon' })).toBeInTheDocument();
    expect(
      screen.getByText('Athelon', { selector: 'span.login__nombre' }),
    ).toBeInTheDocument();
    expect(screen.queryByText('SportApp')).not.toBeInTheDocument();
  });

  it('muestra y oculta la contraseña sin borrar el valor ni enviar el formulario', () => {
    renderizar();

    const clave = screen.getByLabelText('Contraseña');
    fireEvent.change(clave, { target: { value: 'secreto' } });

    expect(clave).toHaveAttribute('type', 'password');

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'text');
    expect(screen.getByLabelText('Contraseña')).toHaveValue('secreto');
    expect(login).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));

    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'password');
    expect(screen.getByLabelText('Contraseña')).toHaveValue('secreto');
    expect(login).not.toHaveBeenCalled();
  });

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

  it('entra siempre al listado de atletas e ignora el módulo anterior', async () => {
    login.mockResolvedValue({
      token: 'token-1',
      usuario: 'ana',
      correo: 'ana@example.com',
      rol: 'CONSULTOR',
    });

    renderizar([
      {
        pathname: '/login',
        state: { from: { pathname: '/usuarios', search: '' } },
      },
    ]);
    fireEvent.change(screen.getByLabelText('Usuario'), {
      target: { value: 'ana' },
    });
    fireEvent.change(screen.getByLabelText('Contraseña'), {
      target: { value: 'clave1234' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(await screen.findByText('Inicio')).toBeInTheDocument();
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

  it('traduce el login y conserva usuario y contraseña al cambiar idioma', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');
    renderizar(['/login'], { conI18n: true });

    fireEvent.change(screen.getByLabelText('Usuario'), {
      target: { value: 'ana' },
    });
    fireEvent.change(screen.getByLabelText('Contraseña'), {
      target: { value: 'clave1234' },
    });
    fireEvent.change(screen.getByRole('combobox', { name: 'Idioma' }), {
      target: { value: 'en' },
    });

    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByLabelText('Username')).toHaveValue('ana');
    expect(screen.getByLabelText('Password')).toHaveValue('clave1234');
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeInTheDocument();
  });

  it('conserva valores y errores al cambiar idioma', async () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');
    login.mockRejectedValue(new Error('Credenciales inválidas.'));
    renderizar(['/login'], { conI18n: true });

    fireEvent.change(screen.getByLabelText('Usuario'), {
      target: { value: 'ana' },
    });
    fireEvent.change(screen.getByLabelText('Contraseña'), {
      target: { value: 'mala' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Credenciales inválidas.',
    );

    fireEvent.change(screen.getByRole('combobox', { name: 'Idioma' }), {
      target: { value: 'en' },
    });

    expect(screen.getByLabelText('Username')).toHaveValue('ana');
    expect(screen.getByLabelText('Password')).toHaveValue('mala');
    expect(screen.getByRole('alert')).toHaveTextContent(
      'Invalid credentials.',
    );
  });

  it('traduce los errores de validación del login', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'en');
    renderizar(['/login'], { conI18n: true });

    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Username and password are required.',
    );
  });
});
