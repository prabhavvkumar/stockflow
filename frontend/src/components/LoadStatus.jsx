// Shows a message while data is loading or if it failed.
export default function LoadStatus({ loading, error }) {
  if (loading) {
    return <p className="muted">Loading...</p>;
  }
  return error ? <p className="error" role="alert">{error}</p> : null;
}
