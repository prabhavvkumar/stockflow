import { useState } from 'react';
import { Navigate } from 'react-router';
import { readError } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Field from '../components/Field.jsx';

export default function LoginPage() {
  const { user, login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  if (user) {
    return <Navigate to="/" replace />;
  }

  async function submit(event) {
    // Stops the browser from reloading the page.
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await login(email, password);
    } catch (failure) {
      setError(readError(failure).message);
      setSaving(false);
    }
  }

  return (
    <form className="card narrow" onSubmit={submit}>
      <h1>Log in to StockFlow</h1>
      <Field title="Email">
        <input type="email" autoComplete="username" required value={email}
          onChange={(event) => setEmail(event.target.value)} />
      </Field>
      <Field title="Password">
        <input type="password" autoComplete="current-password" required value={password}
          onChange={(event) => setPassword(event.target.value)} />
      </Field>
      {error && <p className="error" role="alert">{error}</p>}
      <button disabled={saving}>{saving ? 'Logging in...' : 'Log in'}</button>
    </form>
  );
}
