import { useState } from 'react';
import { readError } from './client.js';

// Runs a request that changes data, and tracks saving and errors.
// The button is disabled while saving, so a double click does not send it twice.
export function useSave() {
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  // Returns the saved data, or null if it failed.
  async function save(request) {
    setSaving(true);
    setError(null);
    try {
      const response = await request();
      return response.data;
    } catch (failure) {
      setError(readError(failure));
      return null;
    } finally {
      setSaving(false);
    }
  }

  return { saving, error, save };
}
