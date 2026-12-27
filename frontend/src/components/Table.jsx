// A card with a table, or a short message when there are no rows.
export default function Table({ headings, rows, emptyText, children }) {
  if (rows.length === 0) {
    return <p className="card muted">{emptyText}</p>;
  }
  return (
    <div className="card table">
      <table>
        <thead><tr>{headings.map((heading) => <th key={heading}>{heading}</th>)}</tr></thead>
        <tbody>{rows.map(children)}</tbody>
      </table>
    </div>
  );
}
