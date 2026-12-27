import { useState } from 'react';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import { useAuth } from '../auth/AuthContext.jsx';
import ErrorText from '../components/ErrorText.jsx';
import Field from '../components/Field.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Select from '../components/Select.jsx';
import Table from '../components/Table.jsx';
import { ROLES } from '../components/format.js';

const EMPTY = { fullName: '', email: '', password: '', role: 'STAFF' };

function NewUser({ onSaved }) {
  const [form, setForm] = useState(EMPTY);
  const { saving, error, save } = useSave();
  const fields = error?.fields ?? {};

  async function submit(event) {
    event.preventDefault();
    if (await save(() => api.post('/users', form))) {
      setForm(EMPTY);
      onSaved();
    }
  }

  const input = (name) => ({
    name,
    required: true,
    value: form[name],
    onChange: (event) => setForm({ ...form, [name]: event.target.value }),
  });

  return (
    <form className="card" onSubmit={submit}>
      <h2>New user</h2>
      <div className="row top">
        <Field title="Full name" error={fields.fullName}><input {...input('fullName')} maxLength={100} /></Field>
        <Field title="Email" error={fields.email}><input {...input('email')} type="email" /></Field>
        <Field title="Password" error={fields.password}>
          <input {...input('password')} type="password" minLength={8} maxLength={72} autoComplete="new-password" />
        </Field>
        <Field title="Role"><Select {...input('role')} options={ROLES} /></Field>
      </div>
      <ErrorText error={error} />
      <button disabled={saving}>{saving ? 'Saving...' : 'Create user'}</button>
    </form>
  );
}

export default function UsersPage() {
  const { user: me } = useAuth();
  const { data, loading, error, reload } = useLoad('/users');
  const { saving, error: saveError, save } = useSave();

  async function change(path, body) {
    if (await save(() => api.patch(path, body))) {
      reload();
    }
  }

  return (
    <>
      <h1>Users</h1>
      <NewUser onSaved={reload} />
      <p className="muted">A role change takes effect at the person's next login.</p>
      <LoadStatus loading={loading} error={error} />
      <ErrorText error={saveError} />
      {data && (
        <Table headings={['Name', 'Email', 'Role', 'Account']} rows={data}>
          {(user) => (
            <tr key={user.id}>
              <td>{user.fullName}</td>
              <td>{user.email}</td>
              <td>
                <Select aria-label={`Role of ${user.fullName}`} options={ROLES} value={user.role}
                  disabled={saving || user.id === me.id}
                  onChange={(event) => change(`/users/${user.id}/role`, { role: event.target.value })} />
              </td>
              <td>
                <button className="secondary" disabled={saving || user.id === me.id}
                  onClick={() => change(`/users/${user.id}/active`, { active: !user.active })}>
                  {user.active ? 'Disable' : 'Enable'}
                </button>
              </td>
            </tr>
          )}
        </Table>
      )}
    </>
  );
}
