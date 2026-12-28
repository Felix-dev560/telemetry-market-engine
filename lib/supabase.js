import { createClient } from '@supabase/supabase-js';

const options = { auth: { autoRefreshToken: false, persistSession: false } };

/** Server-only client. Bypasses row-level security. Never sent to the app. */
export function adminClient() {
  return createClient(process.env.SUPABASE_URL, process.env.SUPABASE_SERVICE_ROLE_KEY, options);
}

/** Used only to sign people in. */
export function anonClient() {
  return createClient(process.env.SUPABASE_URL, process.env.SUPABASE_ANON_KEY, options);
}

/** Returns the logged-in user for this request, or null. */
export async function currentUser(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  const { data, error } = await adminClient().auth.getUser(header.slice(7));
  if (error || !data?.user) return null;
  return data.user;
}

/** Sends 405 and returns false when the request uses the wrong method. */
export function requireMethod(req, res, method) {
  if (req.method === method) return true;
  res.setHeader('Allow', method);
  res.status(405).json({ error: 'Method not allowed.' });
  return false;
}
