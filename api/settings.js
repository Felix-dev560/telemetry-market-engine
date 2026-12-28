import { adminClient, currentUser, requireMethod } from '../lib/supabase.js';

export default async function handler(req, res) {
  if (!requireMethod(req, res, 'POST')) return;
  const user = await currentUser(req);
  if (!user) return res.status(401).json({ error: 'Please log in again.' });
  if (typeof req.body?.collecting !== 'boolean') {
    return res.status(400).json({ error: 'Setting must be true or false.' });
  }

  const collecting = req.body.collecting;
  const { error } = await adminClient().from('participants').update({ collecting }).eq('id', user.id);
  if (error) return res.status(500).json({ error: 'Could not save your setting.' });
  return res.status(200).json({ collecting });
}
