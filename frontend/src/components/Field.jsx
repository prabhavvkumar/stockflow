export default function Field({ title, error, children }) {
  return (
    <label className="field">
      {title}
      {children}
      {error && <span className="field-error">{error}</span>}
    </label>
  );
}
