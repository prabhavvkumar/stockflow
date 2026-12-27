import axios from 'axios';
import { getSession } from '../auth/session.js';

// Every request goes to the Spring Boot backend.
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8090/api',
  timeout: 10000,
});

// Runs before every request: adds the token if we have one.
api.interceptors.request.use((config) => {
  const session = getSession();
  if (session) {
    config.headers.Authorization = `Bearer ${session.token}`;
  }
  return config;
});

// Runs after every reply: a 401 while logged in means the token has expired.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && getSession()) {
      window.dispatchEvent(new Event('session-expired'));
    }
    return Promise.reject(error);
  },
);

// Turns any failure into { message, fields } for the screen.
export function readError(error) {
  const body = error.response?.data;
  if (!error.response) {
    return { message: 'Cannot reach StockFlow. Check that the backend is running.', fields: {} };
  }
  return {
    message: body?.message ?? 'Something went wrong. Please try again.',
    fields: body?.fieldErrors ?? {},
  };
}
