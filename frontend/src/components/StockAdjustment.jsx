import { useState } from 'react';
import { api } from '../api/client.js';
import { useSave } from '../api/useSave.js';
import ErrorText from './ErrorText.jsx';
import Field from './Field.jsx';
import Select from './Select.jsx';

const EMPTY = { type: 'STOCK_OUT', quantity: '', remarks: '' };

export default function StockAdjustment({ productId, onSaved }) {
  const [form, setForm] = useState(EMPTY);
  const { saving, error, save } = useSave();

  function change(event) {
    setForm({ ...form, [event.target.name]: event.target.value });
  }

  async function submit(event) {
    event.preventDefault();
    const body = { ...form, quantity: Number(form.quantity) };
    if (await save(() => api.post(`/inventory/${productId}/adjustments`, body))) {
      setForm(EMPTY);
      onSaved();
    }
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2>Adjust stock</h2>
      <Field title="Type">
        <Select name="type" options={['STOCK_IN', 'STOCK_OUT']} value={form.type} onChange={change} />
      </Field>
      <Field title="Quantity" error={error?.fields.quantity}>
        <input name="quantity" type="number" min={1} max={100000} required value={form.quantity} onChange={change} />
      </Field>
      <Field title="Reason" error={error?.fields.remarks}>
        <input name="remarks" required maxLength={300} placeholder="Such as: 2 damaged in storage"
          value={form.remarks} onChange={change} />
      </Field>
      <ErrorText error={error} />
      <button disabled={saving}>{saving ? 'Saving...' : 'Save'}</button>
    </form>
  );
}
