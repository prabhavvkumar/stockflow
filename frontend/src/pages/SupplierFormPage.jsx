import { useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import ErrorText from '../components/ErrorText.jsx';
import Field from '../components/Field.jsx';
import LoadStatus from '../components/LoadStatus.jsx';

export default function SupplierFormPage() {
  const { id } = useParams();
  return id ? <EditSupplier id={id} /> : <SupplierForm initial={{ name: '' }} />;
}

function EditSupplier({ id }) {
  const { data, loading, error } = useLoad(`/suppliers/${id}`);
  return data ? <SupplierForm id={id} initial={data} /> : <LoadStatus loading={loading} error={error} />;
}

function SupplierForm({ id, initial }) {
  const navigate = useNavigate();
  const { saving, error, save } = useSave();
  const [form, setForm] = useState({
    name: initial.name,
    email: initial.email ?? '',
    phone: initial.phone ?? '',
    address: initial.address ?? '',
  });

  async function submit(event) {
    event.preventDefault();
    if (await save(() => (id ? api.put(`/suppliers/${id}`, form) : api.post('/suppliers', form)))) {
      navigate('/suppliers');
    }
  }

  const input = (name) => ({
    name,
    value: form[name],
    onChange: (event) => setForm({ ...form, [name]: event.target.value }),
  });
  const fields = error?.fields ?? {};

  return (
    <form className="card medium" onSubmit={submit}>
      <h1>{id ? 'Edit supplier' : 'New supplier'}</h1>
      <Field title="Name" error={fields.name}><input {...input('name')} required maxLength={150} /></Field>
      <Field title="Email (optional)" error={fields.email}>
        <input {...input('email')} type="email" maxLength={255} />
      </Field>
      <Field title="Phone (optional)" error={fields.phone}>
        <input {...input('phone')} type="tel" maxLength={20} />
      </Field>
      <Field title="Address (optional)" error={fields.address}>
        <textarea {...input('address')} maxLength={500} rows={2} />
      </Field>
      <ErrorText error={error} />
      <button disabled={saving}>{saving ? 'Saving...' : 'Save supplier'}</button>
    </form>
  );
}
