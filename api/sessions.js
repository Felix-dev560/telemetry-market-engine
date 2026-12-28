import { adminClient, currentUser, requireMethod } from '../lib/supabase.js';

const LOCATION_CHECKS = ['ok', 'mock', 'unchecked'];
const MAX_BATCH = 200;

function clean(text, max) {
  return String(text).trim().slice(0, max);
}

function toRow(s, userId) {
  const valid =
    typeof s?.id === 'string' &&
    typeof s.category === 'string' && s.category.trim() !== '' &&
    typeof s.state === 'string' && s.state.trim() !== '' &&
    typeof s.area === 'string' && s.area.trim() !== '' &&
    Number.isFinite(s.startedAt) && Number.isFinite(s.endsAt) && Number.isFinite(s.endedAt) &&
    s.endedAt >= s.startedAt && s.endedAt <= s.endsAt;
  if (!valid) return null;
  return {
    id: s.id,
    participant_id: userId,
    category: clean(s.category, 60),
    state: clean(s.state, 40),
    area: clean(s.area, 60),
    started_at: new Date(s.startedAt).toISOString(),
    ends_at: new Date(s.endsAt).toISOString(),
    ended_at: new Date(s.endedAt).toISOString(),
    location_check: LOCATION_CHECKS.includes(s.locationCheck) ? s.locationCheck : 'unchecked',
  };
}

export default async function handler(req, res) {
  if (!requireMethod(req, res, 'POST')) return;
  const user = await currentUser(req);
  if (!user) return res.status(401).json({ error: 'Please log in again.' });

  const admin = adminClient();
  const { data: participant } = await admin
    .from('participants')
    .select('collecting')
    .eq('id', user.id)
    .single();
  if (!participant) return res.status(404).json({ error: 'No participant record found.' });
  if (!participant.collecting) return res.status(403).json({ error: 'Collection is switched off.' });

  if (!Array.isArray(req.body) || req.body.length > MAX_BATCH) {
    return res.status(400).json({ error: 'Send a list of up to 200 sessions.' });
  }
  const rows = req.body.map((s) => toRow(s, user.id));
  if (rows.some((r) => r === null)) {
    return res.status(400).json({ error: 'One of the sessions is not valid.' });
  }
  if (rows.length === 0) return res.status(200).json({ saved: 0 });

  const { error } = await admin
    .from('sessions')
    .upsert(rows, { onConflict: 'id', ignoreDuplicates: true });
  if (error) return res.status(500).json({ error: 'Could not save the sessions. Try again.' });
  return res.status(200).json({ saved: rows.length });
}
