export default function ErrorText({ error }) {
  return error ? <p className="error" role="alert">{error.message}</p> : null;
}
