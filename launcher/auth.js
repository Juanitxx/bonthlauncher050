// Inicio de sesion oficial de Microsoft: se abre la pagina de login de Microsoft
// dentro del launcher (sin pedir ningun Client ID al usuario).
const CLIENT_ID = '00000000402b5328'; // el mismo identificador publico que usa el launcher oficial de Minecraft
const REDIRECT = 'https://login.live.com/oauth20_desktop.srf';
const SCOPE = 'service::user.auth.xboxlive.com::MBI_SSL';

const loginUrl = () => 'https://login.live.com/oauth20_authorize.srf?' + new URLSearchParams({
  client_id: CLIENT_ID, response_type: 'code', redirect_uri: REDIRECT, scope: SCOPE, prompt: 'select_account'
});

async function post(url, body, form) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json', Accept: 'application/json' },
    body: form ? new URLSearchParams(body) : JSON.stringify(body)
  });
  return { ok: res.ok, status: res.status, data: await res.json().catch(() => ({})) };
}

async function must(url, body, step) {
  const r = await post(url, body);
  if (!r.ok) throw new Error(`${step} fallo (${r.status}) ${r.data.XErr || r.data.errorMessage || ''}`);
  return r.data;
}

async function xbox(msToken) {
  // Segun el tipo de token, Xbox Live lo quiere con o sin el prefijo "d=".
  let last;
  for (const ticket of [msToken, `d=${msToken}`]) {
    try {
      return await must('https://user.auth.xboxlive.com/user/authenticate', {
        Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: ticket },
        RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT'
      }, 'Xbox Live');
    } catch (e) { last = e; }
  }
  throw last;
}

async function minecraft(msToken) {
  const xbl = await xbox(msToken);
  const xsts = await must('https://xsts.auth.xboxlive.com/xsts/authorize', {
    Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.Token] },
    RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT'
  }, 'XSTS (la cuenta puede no tener Xbox o ser de menor de edad)');
  const mc = await must('https://api.minecraftservices.com/authentication/login_with_xbox', {
    identityToken: `XBL3.0 x=${xsts.DisplayClaims.xui[0].uhs};${xsts.Token}`
  }, 'Servicios de Minecraft');
  const res = await fetch('https://api.minecraftservices.com/minecraft/profile', { headers: { Authorization: `Bearer ${mc.access_token}` } });
  if (!res.ok) throw new Error('Esta cuenta no tiene Minecraft Java');
  const p = await res.json();
  return { access_token: mc.access_token, client_token: p.id, uuid: p.id, name: p.name, user_properties: '{}', meta: { type: 'msa', demo: false } };
}

async function token(params) {
  const t = await post('https://login.live.com/oauth20_token.srf', { client_id: CLIENT_ID, redirect_uri: REDIRECT, scope: SCOPE, ...params }, true);
  if (!t.ok) throw new Error(t.data.error_description || 'Microsoft rechazo el inicio de sesion');
  return { refresh: t.data.refresh_token, auth: await minecraft(t.data.access_token) };
}

const exchange = code => token({ grant_type: 'authorization_code', code });
const refresh = refreshToken => token({ grant_type: 'refresh_token', refresh_token: refreshToken })
  .catch(e => { throw new Error(`La sesion expiro, vuelve a iniciar sesion (${e.message})`); });

module.exports = { REDIRECT, loginUrl, exchange, refresh };
