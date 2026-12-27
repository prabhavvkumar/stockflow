import { useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import ErrorText from '../components/ErrorText.jsx';
import Field from '../components/Field.jsx';
import LoadStatus from '../components/LoadStatus.jsx';

const EMPTY = {
  sku: '', name: '', description: '', category: '', purchasePrice: '', sellingPrice: '', reorderLevel: 0,
};

// One form for new products and for editing.
export default function ProductFormPage() {
  const { id } = useParams();
  return id ? <EditProduct id={id} /> : <ProductForm initial={EMPTY} />;
}

function EditProduct({ id }) {
  const { data, loading, error } = useLoad(`/products/${id}`);
  return data ? <ProductForm id={id} initial={data} /> : <LoadStatus loading={loading} error={error} />;
}

function ProductForm({ id, initial }) {
  const navigate = useNavigate();
  const { saving, error, save } = useSave();
  const [form, setForm] = useState({
    sku: initial.sku,
    name: initial.name,
    description: initial.description ?? '',
    category: initial.category,
    purchasePrice: initial.purchasePrice,
    sellingPrice: initial.sellingPrice,
    reorderLevel: initial.reorderLevel,
  });

  async function submit(event) {
    event.preventDefault();
    const product = await save(() => (id ? api.put(`/products/${id}`, form) : api.post('/products', form)));
    if (product) {
      navigate(`/products/${product.id}`);
    }
  }

  // The settings every input below needs.
  const input = (name) => ({
    name,
    value: form[name],
    onChange: (event) => setForm({ ...form, [name]: event.target.value }),
  });
  const fields = error?.fields ?? {};

  return (
    <form className="card medium" onSubmit={submit}>
      <h1>{id ? 'Edit product' : 'New product'}</h1>
      <Field title="SKU (your code for the product)" error={fields.sku}>
        <input {...input('sku')} required maxLength={50} />
      </Field>
      <Field title="Name" error={fields.name}><input {...input('name')} required maxLength={150} /></Field>
      <Field title="Category" error={fields.category}>
        <input {...input('category')} required maxLength={50} />
      </Field>
      <Field title="Description (optional)" error={fields.description}>
        <textarea {...input('description')} maxLength={1000} rows={3} />
      </Field>
      <div className="row">
        <Field title="Purchase price" error={fields.purchasePrice}>
          <input {...input('purchasePrice')} type="number" min={0} step="0.01" required />
        </Field>
        <Field title="Selling price" error={fields.sellingPrice}>
          <input {...input('sellingPrice')} type="number" min={0} step="0.01" required />
        </Field>
      </div>
      <Field title="Reorder level (at or below this counts as low stock)" error={fields.reorderLevel}>
        <input {...input('reorderLevel')} type="number" min={0} required />
      </Field>
      {!id && <p className="muted">A new product has no stock. Add it on the product page.</p>}
      <ErrorText error={error} />
      <button disabled={saving}>{saving ? 'Saving...' : 'Save product'}</button>
    </form>
  );
}
