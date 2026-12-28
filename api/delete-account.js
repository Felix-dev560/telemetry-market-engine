import { adminClient, currentUser, requireMethod } from '../lib/supabase.js';

export default async function handler(req, res) {
  if (!requireMethod(req, res, 'POST')) return;
  const user = await currentUser(req);
  if (!user) return res.status(401).json({ error: 'Please log in again.' });

  // Deleting the login also deletes the participant row and all their sessions (cascade).
  const { error } = await adminClient().auth.admin.deleteUser(user.id);
  if (error) return res.status(500).json({ error: 'Could not delete the account. Try again.' });
  return res.status(200).json({ ok: true });
}
