// Previous and Next buttons for a page of results.
export default function Pager({ data, onChange }) {
  if (!data || data.totalPages <= 1) {
    return null;
  }
  return (
    <div className="row pages">
      <button className="secondary" disabled={data.page === 0}
        onClick={() => onChange(data.page - 1)}>Previous</button>
      <span>Page {data.page + 1} of {data.totalPages}</span>
      <button className="secondary" disabled={data.page + 1 >= data.totalPages}
        onClick={() => onChange(data.page + 1)}>Next</button>
    </div>
  );
}
