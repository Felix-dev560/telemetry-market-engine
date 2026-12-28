import { anonClient, requireMethod } from '../lib/supabase.js';

export default async function handler(req, res) {
  if (!requireMethod(req, res, 'POST')) return;
  const { data, error } = await anonClient().auth.refreshSession({
    refresh_token: String(req.body?.refresh_token || ''),
  });
  if (error || !data?.session) {
    return res.status(401).json({ error: 'Please log in again.' });
  }
  return res.status(200).json({
    access_token: data.session.access_token,
    refresh_token: data.session.refresh_token,
  });
}
