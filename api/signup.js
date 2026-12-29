import { adminClient, requireMethod } from '../lib/supabase.js';

export default async function handler(req, res) {
  if (!requireMethod(req, res, 'POST')) return;
  const email = String(req.body?.email || '').trim();
  const password = String(req.body?.password || '');
  if (!email.includes('@') || password.length < 8) {
    return res.status(400).json({ error: 'Enter an email and a password of at least 8 characters.' });
  }

  const admin = adminClient();
  const { data, error } = await admin.auth.admin.createUser({ email, password, email_confirm: true });
  if (error || !data?.user) {
    return res.status(400).json({ error: 'Could not create the account. The email may already be used.' });
  }

  const { error: rowError } = await admin.from('participants').insert({ id: data.user.id });
  if (rowError) {
    await admin.auth.admin.deleteUser(data.user.id);
    return res.status(500).json({ error: 'DEBUG: ' + (rowError.message || 'unknown') + ' | ' + (rowError.details || '') + ' | ' + (rowError.hint || '') });
  }
  return res.status(201).json({ ok: true });
}
