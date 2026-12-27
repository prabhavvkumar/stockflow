import { useState } from 'react';
import { api } from '../api/client.js';
import { useSave } from '../api/useSave.js';
import ErrorText from './ErrorText.jsx';
import Field from './Field.jsx';

export default function GoodsReceipt({ order, onSaved }) {
  const outstanding = order.items.filter((item) => item.receivedQuantity < item.quantity);
  // Item id -> quantity that arrived.
  const [arrived, setArrived] = useState({});
  const { saving, error, save } = useSave();
  const lines = outstanding
    .map((item) => ({ itemId: item.id, quantity: Number(arrived[item.id] ?? 0) }))
    .filter((line) => line.quantity > 0);

  async function submit(event) {
    event.preventDefault();
    // The version tells the backend which state of the order we were looking at.
    const body = { version: order.version, items: lines };
    if (await save(() => api.post(`/purchase-orders/${order.id}/receipts`, body))) {
      onSaved();
    }
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2>Receive goods</h2>
      {outstanding.map((item) => {
        const left = item.quantity - item.receivedQuantity;
        return (
          <Field key={item.id} title={`${item.productName} (${left} outstanding)`}>
            <input type="number" min={0} max={left} placeholder="0" value={arrived[item.id] ?? ''}
              onChange={(event) => setArrived({ ...arrived, [item.id]: event.target.value })} />
          </Field>
        );
      })}
      <ErrorText error={error} />
      <button disabled={saving || lines.length === 0}>{saving ? 'Saving...' : 'Receive goods'}</button>
    </form>
  );
}
