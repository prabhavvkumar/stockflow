import { useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import ErrorText from '../components/ErrorText.jsx';
import Field from '../components/Field.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Picker from '../components/Picker.jsx';
import { formatMoney } from '../components/format.js';

const EMPTY = { supplier: null, expectedDeliveryDate: null, items: [] };

export default function OrderFormPage() {
  const { id } = useParams();
  return id ? <EditOrder id={id} /> : <OrderForm initial={EMPTY} />;
}

function EditOrder({ id }) {
  const { data, loading, error } = useLoad(`/purchase-orders/${id}`);
  return data ? <OrderForm id={id} initial={data} /> : <LoadStatus loading={loading} error={error} />;
}

function OrderForm({ id, initial }) {
  const navigate = useNavigate();
  const { saving, error, save } = useSave();
  const [supplier, setSupplier] = useState(initial.supplier);
  const [expectedDate, setExpectedDate] = useState(initial.expectedDeliveryDate ?? '');
  const [items, setItems] = useState(initial.items);

  function addProduct(product) {
    setItems([...items, {
      productId: product.id, productName: product.name, quantity: 1, unitPrice: product.purchasePrice,
    }]);
  }

  function changeItem(productId, field, value) {
    setItems(items.map((item) => (item.productId === productId ? { ...item, [field]: value } : item)));
  }

  async function submit(event) {
    event.preventDefault();
    const body = {
      supplierId: supplier.id,
      expectedDeliveryDate: expectedDate || null,
      items: items.map(({ productId, quantity, unitPrice }) => ({ productId, quantity, unitPrice })),
    };
    const order = await save(() => (
      id ? api.put(`/purchase-orders/${id}`, body) : api.post('/purchase-orders', body)));
    if (order) {
      navigate(`/orders/${order.id}`);
    }
  }

  // Only a preview. The backend calculates the real total.
  const total = items.reduce((sum, item) => sum + item.quantity * item.unitPrice, 0);

  return (
    <form className="card" onSubmit={submit}>
      <h1>{id ? `Edit ${initial.orderNumber}` : 'New purchase order'}</h1>
      {supplier ? (
        <p>
          Supplier: <strong>{supplier.name}</strong>{' '}
          <button type="button" className="secondary" onClick={() => setSupplier(null)}>Change</button>
        </p>
      ) : (
        <Picker title="Choose a supplier" path="/suppliers" onPick={setSupplier} />
      )}
      <Field title="Expected delivery (optional)" error={error?.fields.expectedDeliveryDate}>
        <input type="date" value={expectedDate} onChange={(event) => setExpectedDate(event.target.value)} />
      </Field>

      <Picker title="Add products" path="/products" exclude={items.map((item) => item.productId)}
        onPick={addProduct} />
      {items.length > 0 && (
        <div className="table">
          <table>
            <thead><tr><th>Product</th><th>Quantity</th><th>Unit price</th><th>Subtotal</th><th /></tr></thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.productId}>
                  <td>{item.productName}</td>
                  <td>
                    <input type="number" min={1} max={100000} required aria-label={`Quantity of ${item.productName}`}
                      value={item.quantity}
                      onChange={(event) => changeItem(item.productId, 'quantity', event.target.value)} />
                  </td>
                  <td>
                    <input type="number" min={0} step="0.01" required aria-label={`Price of ${item.productName}`}
                      value={item.unitPrice}
                      onChange={(event) => changeItem(item.productId, 'unitPrice', event.target.value)} />
                  </td>
                  <td>{formatMoney(item.quantity * item.unitPrice)}</td>
                  <td>
                    <button type="button" className="secondary"
                      onClick={() => setItems(items.filter((other) => other !== item))}>Remove</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <p><strong>Total: {formatMoney(total)}</strong></p>
      <ErrorText error={error} />
      <button disabled={saving || !supplier || items.length === 0}>{saving ? 'Saving...' : 'Save draft'}</button>
    </form>
  );
}
