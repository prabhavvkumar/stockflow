import { useCallback, useEffect, useState } from 'react';
import { api, readError } from './client.js';

// Loads data from a URL and tracks loading and errors, so pages do not repeat this code.
export function useLoad(url) {
  const [result, setResult] = useState({ url: null, data: null, error: null });
  const [reloadCount, setReloadCount] = useState(0);
  const reload = useCallback(() => setReloadCount((count) => count + 1), []);

  useEffect(() => {
    const controller = new AbortController();
    api
      .get(url, { signal: controller.signal })
      .then((response) => setResult({ url, data: response.data, error: null }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult({ url, data: null, error: readError(error).message });
        }
      });
    // Cancels the old request if the URL changes or the page closes.
    return () => controller.abort();
  }, [url, reloadCount]);

  const isCurrent = result.url === url;
  return {
    data: isCurrent ? result.data : null,
    error: isCurrent ? result.error : null,
    loading: !isCurrent,
    reload,
  };
}
