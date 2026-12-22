// SmartBank backend migrated from Firebase callable Cloud Functions to Cloudflare Workers.
// Firestore is the source of truth. All balance changes are committed atomically in Firestore.

let cachedAccessToken = null;
let cachedAccessTokenExpiry = 0;
let cachedFirebaseJwks = null;
let cachedFirebaseJwksExpiry = 0;

const response = (data, status = 200) => new Response(JSON.stringify(data), {
  status,
  headers: { 'content-type': 'application/json; charset=utf-8', 'access-control-allow-origin': '*',
    'access-control-allow-methods': 'GET, POST, OPTIONS', 'access-control-allow-headers': 'authorization, content-type' }
});
const cleanEmail = value => String(value || '').trim().toLowerCase();
const validAmount = value => Number.isSafeInteger(value) && value > 0 && value <= 100000000;
const enc = value => encodeURIComponent(value);
const docName = (project, path) => `projects/${project}/databases/(default)/documents/${path}`;
const api = (project, path) => `https://firestore.googleapis.com/v1/${docName(project, path)}`;

function b64urlBytes(bytes) {
  let binary = ''; for (const b of bytes) binary += String.fromCharCode(b);
  return btoa(binary).replace(/=/g, '').replace(/\+/g, '-').replace(/\//g, '_');
}
const b64urlText = text => b64urlBytes(new TextEncoder().encode(text));
function pemBytes(pem) {
  const raw = atob(pem.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, ''));
  return Uint8Array.from(raw, c => c.charCodeAt(0));
}

async function googleAccessToken(env) {
  const now = Math.floor(Date.now() / 1000);
  if (cachedAccessToken && cachedAccessTokenExpiry > now + 60) return cachedAccessToken;
  const sa = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON || '{}');
  if (!sa.client_email || !sa.private_key || !sa.project_id) throw new Error('Invalid FIREBASE_SERVICE_ACCOUNT_JSON secret.');
  const header = b64urlText(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const claims = b64urlText(JSON.stringify({ iss: sa.client_email,
    scope: 'https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3600 }));
  const unsigned = `${header}.${claims}`;
  const key = await crypto.subtle.importKey('pkcs8', pemBytes(sa.private_key),
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign']);
  const signature = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', key, new TextEncoder().encode(unsigned));
  const assertion = `${unsigned}.${b64urlBytes(new Uint8Array(signature))}`;
  const tokenResponse = await fetch('https://oauth2.googleapis.com/token', { method: 'POST',
    headers: { 'content-type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion }) });
  const tokenData = await tokenResponse.json();
  if (!tokenResponse.ok || !tokenData.access_token) throw new Error(`Google OAuth failed: ${JSON.stringify(tokenData)}`);
  cachedAccessToken = tokenData.access_token; cachedAccessTokenExpiry = now + Number(tokenData.expires_in || 3600);
  return cachedAccessToken;
}

function decodeBase64Url(value) {
  const padded = value.replace(/-/g, '+').replace(/_/g, '/') + '='.repeat((4 - value.length % 4) % 4);
  const binary = atob(padded);
  return Uint8Array.from(binary, c => c.charCodeAt(0));
}
async function authenticate(request, project) {
  const bearer = (request.headers.get('authorization') || '').match(/^Bearer\s+(.+)$/i);
  if (!bearer) throw new Error('UNAUTHENTICATED: Sign in and try again.');
  const parts = bearer[1].split('.');
  if (parts.length !== 3) throw new Error('UNAUTHENTICATED: Invalid Firebase ID token.');
  const header = JSON.parse(new TextDecoder().decode(decodeBase64Url(parts[0])));
  const claims = JSON.parse(new TextDecoder().decode(decodeBase64Url(parts[1])));
  const now = Math.floor(Date.now() / 1000);
  if (header.alg !== 'RS256' || !header.kid || claims.aud !== project ||
      claims.iss !== `https://securetoken.google.com/${project}` ||
      !claims.sub || claims.sub.length > 128 || Number(claims.exp) <= now || Number(claims.iat) > now + 60) {
    throw new Error('UNAUTHENTICATED: Firebase ID token is invalid or expired.');
  }
  if (!cachedFirebaseJwks || cachedFirebaseJwksExpiry < now) {
    const keyResponse = await fetch('https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com');
    if (!keyResponse.ok) throw new Error('Could not load Firebase token verification keys.');
    cachedFirebaseJwks = await keyResponse.json();
    cachedFirebaseJwksExpiry = now + 3600;
  }
  const jwk = cachedFirebaseJwks.keys?.find(key => key.kid === header.kid);
  if (!jwk) throw new Error('UNAUTHENTICATED: Firebase signing key was not recognized.');
  const publicKey = await crypto.subtle.importKey('jwk', jwk,
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['verify']);
  const valid = await crypto.subtle.verify('RSASSA-PKCS1-v1_5', publicKey,
    decodeBase64Url(parts[2]), new TextEncoder().encode(`${parts[0]}.${parts[1]}`));
  if (!valid) throw new Error('UNAUTHENTICATED: Firebase ID token signature is invalid.');
  return { uid: claims.sub, email: cleanEmail(claims.email) };
}

async function fsRequest(url, accessToken, options = {}) {
  const res = await fetch(url, { ...options, headers: { authorization: `Bearer ${accessToken}`,
    ...(options.body ? { 'content-type': 'application/json' } : {}), ...(options.headers || {}) } });
  const data = res.status === 204 ? {} : await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(`Firestore ${res.status}: ${data.error?.message || JSON.stringify(data)}`);
  return data;
}
function str(doc, field, fallback = '') { return doc?.fields?.[field]?.stringValue ?? fallback; }
function int(doc, field, fallback = 0) { return Number(doc?.fields?.[field]?.integerValue ?? doc?.fields?.[field]?.doubleValue ?? fallback); }
function valString(value) { return { stringValue: String(value ?? '') }; }
function valInt(value) { return { integerValue: String(value) }; }
function valTime(value = Date.now()) { return { timestampValue: new Date(value).toISOString() }; }
function userFields({ uid, email, name, phone, balance, ledgerVersion = 1, now = Date.now() }) {
  return { uid: valString(uid), email: valString(email), name: valString(name), phone: valString(phone),
    balance: valInt(balance), ledgerVersion: valInt(ledgerVersion), updatedAt: valTime(now) };
}

async function beginTransaction(project, token) {
  const data = await fsRequest(`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents:beginTransaction`, token,
    { method: 'POST', body: JSON.stringify({ options: { readWrite: {} } }) });
  if (!data.transaction) throw new Error('Could not start Firestore transaction.');
  return data.transaction;
}
async function readInTransaction(project, path, token, transaction) {
  const url = `${api(project, path)}?transaction=${enc(transaction)}`;
  return fsRequest(url, token);
}
async function commitTransaction(project, token, transaction, writes) {
  return fsRequest(`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents:commit`, token,
    { method: 'POST', body: JSON.stringify({ transaction, writes }) });
}
function updateWrite(project, path, fields, fieldPaths, exists = true) {
  return { update: { name: docName(project, path), fields }, updateMask: { fieldPaths }, currentDocument: { exists } };
}
function createWrite(project, path, fields) {
  return { update: { name: docName(project, path), fields }, currentDocument: { exists: false } };
}

async function findUserByEmail(project, token, email) {
  const url = `https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents:runQuery`;
  const rows = await fsRequest(url, token, { method: 'POST', body: JSON.stringify({ structuredQuery: {
    from: [{ collectionId: 'users' }], where: { fieldFilter: { field: { fieldPath: 'email' }, op: 'EQUAL', value: valString(email) } }, limit: 1
  } }) });
  const doc = rows.find(row => row.document)?.document;
  return doc ? { uid: doc.name.split('/').pop(), email: str(doc, 'email'), name: str(doc, 'name', 'Smart Bank Customer'), phone: str(doc, 'phone') } : null;
}

function maskedDocumentUrl(project, path, fieldPaths) {
  const url = new URL(api(project, path));
  for (const fieldPath of fieldPaths) url.searchParams.append('updateMask.fieldPaths', fieldPath);
  return url.toString();
}

async function ensureRecipientLedger(project, token, recipient) {
  const path = `users/${enc(recipient.uid)}`;
  const doc = await fsRequest(api(project, path), token);
  if (int(doc, 'ledgerVersion', 0) !== 1) {
    // Legacy profiles are initialized at zero; never mint welcome funds for an existing account.
    await fsRequest(maskedDocumentUrl(project, path, ['balance', 'ledgerVersion', 'updatedAt']), token, {
      method: 'PATCH', body: JSON.stringify({
        fields: { balance: valInt(0), ledgerVersion: valInt(1), updatedAt: valTime() }
      })
    });
  }
}

async function sendUserPush(project, token, uid, title, body, reference) {
  try {
    const listUrl = `${api(project, `users/${enc(uid)}/devices`)}?pageSize=100`;
    const list = await fsRequest(listUrl, token);
    const tokens = (list.documents || []).map(doc => str(doc, 'token')).filter(Boolean);
    let sent = 0;
    for (const deviceToken of tokens) {
      const result = await fetch(`https://fcm.googleapis.com/v1/projects/${project}/messages:send`, {
        method: 'POST', headers: { authorization: `Bearer ${token}`, 'content-type': 'application/json' },
        body: JSON.stringify({ message: { token: deviceToken, notification: { title, body },
          data: { title, body, reference: String(reference) }, android: { priority: 'HIGH', notification: { channel_id: 'smartbank_transfers' } } } })
      });
      if (result.ok) sent++;
    }
    return sent;
  } catch (e) { console.error('FCM notification error', e); return 0; }
}

async function ensureProfile(user, body, project, token) {
  const path = `users/${enc(user.uid)}`;
  let existing;
  try { existing = await fsRequest(api(project, path), token); }
  catch (e) { if (!String(e.message).includes('404')) throw e; }

  const now = Date.now();
  const name = String(body.name || user.email.split('@')[0]).trim().slice(0, 80);
  const phone = String(body.phone || str(existing, 'phone')).trim().slice(0, 24);

  if (!existing) {
    // New accounts receive one clearly-labelled classroom/demo welcome credit: EGP 100,000.
    // Money is stored in piasters, so 10,000,000 = EGP 100,000. This is not real money.
    const welcomePiasters = 10_000_000;
    const reference = `WELCOME-${user.uid}`;
    const writes = [
      createWrite(project, path, userFields({ uid: user.uid, email: user.email, name, phone,
        balance: welcomePiasters, ledgerVersion: 1, now })),
      createWrite(project, `${path}/transactions/${reference}`, {
        type: valString('DEPOSIT'), amount: valInt(welcomePiasters),
        counterparty: valString('SmartBank demo welcome credit'),
        note: valString('رصيد تجريبي ترحيبي - 100,000 جنيه مصري، ليس أموالاً حقيقية'),
        time: valInt(now), reference: valString(reference)
      })
    ];
    try {
      await fsRequest(`https://firestore.googleapis.com/v1/projects/${project}/databases/(default)/documents:commit`, token,
        { method: 'POST', body: JSON.stringify({ writes }) });
    } catch (e) {
      // A concurrent login may have created the profile first. Re-read and continue safely.
      if (!String(e.message).includes('ALREADY_EXISTS') && !String(e.message).includes('already exists')) throw e;
      existing = await fsRequest(api(project, path), token);
    }
  }

  if (existing) {
    const fields = {
      email: valString(user.email),
      name: valString(str(existing, 'name', name)),
      phone: valString(phone),
      updatedAt: valTime(now)
    };
    const paths = ['email', 'name', 'phone', 'updatedAt'];
    if (int(existing, 'ledgerVersion', 0) !== 1) {
      // Existing accounts are NOT given the welcome credit retroactively.
      fields.balance = valInt(0);
      fields.ledgerVersion = valInt(1);
      paths.push('balance', 'ledgerVersion');
    }
    await fsRequest(maskedDocumentUrl(project, path, paths), token, {
      method: 'PATCH', body: JSON.stringify({ fields })
    });
  }
  return { uid: user.uid, email: user.email, welcomeCredit: !existing, welcomeCreditPiasters: !existing ? 10000000 : 0 };
}

async function transfer(user, body, env, project, token) {
  const receiverUid = String(body.receiverUid || ''); const amount = body.amount; const note = String(body.note || '').trim().slice(0, 160);
  if (!receiverUid || receiverUid === user.uid) throw new Error('INVALID_ARGUMENT: Invalid recipient.');
  if (!validAmount(amount)) throw new Error('INVALID_ARGUMENT: Invalid transfer amount.');
  const reference = crypto.randomUUID(); const now = Date.now(); const transaction = await beginTransaction(project, token);
  const senderPath = `users/${enc(user.uid)}`; const receiverPath = `users/${enc(receiverUid)}`;
  const [senderDoc, receiverDoc] = await Promise.all([
    readInTransaction(project, senderPath, token, transaction), readInTransaction(project, receiverPath, token, transaction)
  ]);
  const senderBalance = int(senderDoc, 'balance'); const receiverBalance = int(receiverDoc, 'balance');
  if (!senderDoc.name || !receiverDoc.name) throw new Error('NOT_FOUND: Sender or recipient account was not found.');
  if (!Number.isSafeInteger(senderBalance) || senderBalance < amount) throw new Error('FAILED_PRECONDITION: Insufficient balance.');
  if (!Number.isSafeInteger(receiverBalance + amount)) throw new Error('OUT_OF_RANGE: Balance limit exceeded.');
  const sender = { email: str(senderDoc, 'email', user.email), name: str(senderDoc, 'name', user.email) };
  const receiver = { email: str(receiverDoc, 'email'), name: str(receiverDoc, 'name', 'Smart Bank Customer') };
  const writes = [
    updateWrite(project, senderPath, { balance: valInt(senderBalance - amount), updatedAt: valTime(now) }, ['balance', 'updatedAt']),
    updateWrite(project, receiverPath, { balance: valInt(receiverBalance + amount), updatedAt: valTime(now) }, ['balance', 'updatedAt']),
    createWrite(project, `transfers/${reference}`, { senderUid: valString(user.uid), receiverUid: valString(receiverUid),
      senderEmail: valString(sender.email), receiverEmail: valString(receiver.email), amount: valInt(amount), note: valString(note),
      createdAt: valTime(now), reference: valString(reference) }),
    createWrite(project, `users/${enc(user.uid)}/transactions/${reference}`, { type: valString('TRANSFER_OUT'), amount: valInt(amount),
      counterparty: valString(receiver.name || receiver.email), note: valString(note), time: valInt(now), reference: valString(reference) }),
    createWrite(project, `users/${enc(receiverUid)}/transactions/${reference}`, { type: valString('TRANSFER_IN'), amount: valInt(amount),
      counterparty: valString(sender.name || sender.email), note: valString(note), time: valInt(now), reference: valString(reference) })
  ];
  await commitTransaction(project, token, transaction, writes);
  const amountText = `${(amount / 100).toFixed(2)} EGP`;
  await Promise.all([
    sendUserPush(project, token, user.uid, 'Transfer successful', `Your transfer of ${amountText} to ${receiver.name || receiver.email} was completed.`, reference),
    sendUserPush(project, token, receiverUid, 'Money received', `You received ${amountText} from ${sender.name || sender.email}.`, reference)
  ]);
  return { reference, time: now, receiverName: receiver.name || receiver.email };
}

async function demoDeposit(user, amount, project, token) {
  if (!validAmount(amount)) throw new Error('INVALID_ARGUMENT: Invalid amount.');
  const path = `users/${enc(user.uid)}`; const ref = crypto.randomUUID(); const now = Date.now();
  const transaction = await beginTransaction(project, token); const doc = await readInTransaction(project, path, token, transaction);
  if (!doc.name) throw new Error('FAILED_PRECONDITION: Bank profile is not initialized.');
  const balance = int(doc, 'balance');
  if (!Number.isSafeInteger(balance + amount)) throw new Error('OUT_OF_RANGE: Balance limit exceeded.');
  await commitTransaction(project, token, transaction, [
    updateWrite(project, path, { balance: valInt(balance + amount), updatedAt: valTime(now) }, ['balance', 'updatedAt']),
    createWrite(project, `${path}/transactions/${ref}`, { type: valString('DEPOSIT'), amount: valInt(amount), counterparty: valString('Demo deposit'),
      note: valString('Demo funds only'), time: valInt(now), reference: valString(ref) })
  ]);
  return { time: now, reference: ref };
}

async function myBankData(user, project, token) {
  const userDoc = await fsRequest(api(project, `users/${enc(user.uid)}`), token);
  const txUrl = `${api(project, `users/${enc(user.uid)}/transactions`)}?pageSize=200&orderBy=time%20desc`;
  const txDoc = await fsRequest(txUrl, token);
  const transactions = (txDoc.documents || []).map(doc => ({ id: doc.name.split('/').pop(),
    type: str(doc, 'type'), amount: int(doc, 'amount'), counterparty: str(doc, 'counterparty'), note: str(doc, 'note'),
    time: int(doc, 'time'), reference: str(doc, 'reference') }));
  return { balance: int(userDoc, 'balance'), transactions };
}

export default {
  async fetch(request, env) {
    if (request.method === 'OPTIONS') return response({ ok: true });
    const url = new URL(request.url);
    if (request.method === 'GET' && url.pathname === '/health') return response({ ok: true, service: 'smartbank-cloud-backend' });
    const routes = ['/ensure-profile', '/lookup-recipient', '/transfer', '/demo-deposit', '/my-bank-data'];
    if (!routes.includes(url.pathname) || !['GET', 'POST'].includes(request.method)) return response({ error: 'Not found' }, 404);
    try {
      if (!env.FIREBASE_SERVICE_ACCOUNT_JSON) return response({ error: 'FIREBASE_SERVICE_ACCOUNT_JSON secret is not configured.' }, 500);
      const sa = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON); const project = sa.project_id;
      const user = await authenticate(request, project);
      const token = await googleAccessToken(env);
      const body = request.method === 'POST' ? await request.json() : {};
      if (url.pathname === '/ensure-profile') return response(await ensureProfile(user, body, project, token));
      if (url.pathname === '/lookup-recipient') {
        const email = cleanEmail(body.email);
        if (!email.includes('@')) return response({ error: 'Enter a valid recipient email.' }, 400);
        const recipient = await findUserByEmail(project, token, email);
        if (!recipient) return response({ error: 'No Smart Bank account was found for this email.' }, 404);
        if (recipient.uid === user.uid) return response({ error: 'You cannot transfer money to yourself.' }, 400);
        await ensureRecipientLedger(project, token, recipient);
        return response(recipient);
      }
      if (url.pathname === '/transfer') return response(await transfer(user, body, env, project, token));
      if (url.pathname === '/demo-deposit') return response(await demoDeposit(user, body.amount, project, token));
      if (url.pathname === '/my-bank-data') return response(await myBankData(user, project, token));
      return response({ error: 'Not found' }, 404);
    } catch (error) {
      const message = String(error?.message || 'Unexpected server error.');
      const code = message.split(':')[0];
      const status = code === 'UNAUTHENTICATED' ? 401 : code === 'NOT_FOUND' ? 404 : code === 'INVALID_ARGUMENT' ? 400 : code === 'FAILED_PRECONDITION' ? 409 : 500;
      return response({ error: message.includes(': ') ? message.slice(message.indexOf(': ') + 2) : message }, status);
    }
  }
};
