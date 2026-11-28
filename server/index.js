/*
 * TorchX relay — one tiny Node process, outbound-only for both sides.
 *
 *  device  -> wss://host/ws?role=device&code=4821&name=&model=&android=
 *  panel   -> wss://host/ws?role=panel&code=4821
 *
 * Frames from the panel are forwarded to the paired device untouched; JSON replies,
 * notification events and chunked file uploads come back the other way.
 * Binaries are framed as: [4 byte big-endian header length][JSON header][raw bytes].
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { WebSocketServer } = require('ws');

const PORT = process.env.PORT || 8080;
const TTL_MIN = Number(process.env.PAIR_TTL_MIN || 240); // a pair code dies after this
const MAX_UPLOAD = 300 * 1024 * 1024;

const pairs = new Map();   // code -> record
const devices = new Map(); // code -> ws
const panels = new Map();  // code -> Set<ws>
const liveUploads = new Map(); // uploadId -> { panels:[], file, stream, bytes, name, code }

const webRoot = path.join(__dirname, '..', 'web_panel');
const linkRoot = path.join(__dirname, 'links');

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'application/javascript', '.css': 'text/css',
  '.png': 'image/png', '.jpg': 'image/jpeg', '.webp': 'image/webp', '.gif': 'image/gif',
  '.mp4': 'video/mp4', '.m4a': 'audio/mp4', '.mkv': 'video/x-matroska', '.nfo': 'text/plain'
};

function json(res, code, obj) {
  res.writeHead(code, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' });
  res.end(JSON.stringify(obj));
}

function code6() {
  let c = '';
  do { c = String(crypto.randomInt(100000, 1000000)); } while (pairs.has(c));
  return c;
}

function record(code) {
  let r = pairs.get(code);
  if (!r) {
    r = { code, created: Date.now(), name: '', model: '', android: '', peerIp: '' };
    pairs.set(code, r);
  }
  return r;
}

function alive(code) {
  const r = pairs.get(code);
  return !!r && Date.now() - r.created < TTL_MIN * 60000;
}

function sweep() {
  for (const [code, r] of pairs) {
    const expired = Date.now() - r.created > TTL_MIN * 60000;
    if (expired && !devices.has(code)) {
      panels.get(code)?.forEach(ws => ws.close());
      panels.delete(code);
      pairs.delete(code);
    }
    if (!expired && !devices.has(code)) {
      panels.get(code)?.forEach(ws => ws.readyState === 1 && ws.send(
        JSON.stringify({ t: 'state', online: false })
      ));
    }
  }
}
setInterval(sweep, 20000).unref();

function fanPanels(code, text) {
  panels.get(code)?.forEach(ws => ws.readyState === 1 && ws.send(text));
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://x');

  if (req.method === 'POST' && url.pathname === '/newcode') {
    const code = code6();
    record(code);
    return json(res, 200, { code, ttl: TTL_MIN });
  }

  if (url.pathname.startsWith('/link/')) {
    const name = path.basename(url.pathname);
    const full = path.join(linkRoot, name);
    if (!fs.existsSync(full)) return json(res, 404, { error: 'gone' });
    res.writeHead(200, {
      'content-type': MIME[path.extname(full).toLowerCase()] || 'application/octet-stream',
      'cache-control': 'no-store',
      'content-disposition': `inline; filename="${name}"`
    });
    return fs.createReadStream(full).pipe(res);
  }

  if (url.pathname === '/health') return json(res, 200, { ok: true, pairs: pairs.size });

  let file = url.pathname === '/' ? '/dashboard.html' : url.pathname;
  const full = path.join(webRoot, path.normalize(file).replace(/^(\.\.[/\\])+/, ''));
  if (!full.startsWith(webRoot) || !fs.existsSync(full) || fs.statSync(full).isDirectory())
    return json(res, 404, { error: 'not found' });

  res.writeHead(200, { 'content-type': MIME[path.extname(full).toLowerCase()] || 'text/plain', 'cache-control': 'no-store' });
  fs.createReadStream(full).pipe(res);
});

const wss = new WebSocketServer({ server, path: '/ws', maxPayload: 96 * 1024 * 1024 });

wss.on('connection', (ws, req) => {
  const url = new URL(req.url, 'http://x');
  const role = url.searchParams.get('role');
  const code = (url.searchParams.get('code') || '').trim();
  const ip = (req.headers['x-forwarded-for'] || '').split(',')[0].trim() || req.socket.remoteAddress;
  ws.code = code;
  ws.role = role;
  ws.hash = crypto.randomBytes(4).toString('hex');

  if (role === 'device') {
    if (!alive(code)) {
      ws.send(JSON.stringify({ t: 'cmd', c: 'unpair', id: 'x' }));
      return ws.close();
    }
    const r = record(code);
    r.peerIp = ip;
    r.name = url.searchParams.get('name') || r.name;
    r.model = url.searchParams.get('model') || r.model;
    r.android = url.searchParams.get('android') || r.android;
    devices.get(code)?.close();
    devices.set(code, ws);
    fanPanels(code, JSON.stringify({
      t: 'state', online: true, name: r.name, model: r.model, android: r.android, ip
    }));
    ws.on('message', (data, bin) => {
      const buf = Buffer.isBuffer(data) ? data : Buffer.from(data);
      if (bin) {
        // binary: forward verbatim, and copy into the live upload file
        const hlen = buf.readUInt32BE(0);
        let head = {};
        try { head = JSON.parse(buf.subarray(4, 4 + hlen).toString()); } catch (e) { }
        const body = buf.subarray(4 + hlen);
        const up = liveUploads.get(head.id);
        if (up && head.t === 'up_chunk') up.stream.write(body);
        if (up) head.size = body.length;
        fanPanels(code, buf);
        return;
      }
      const text = buf.toString();
      let msg = {};
      try { msg = JSON.parse(text); } catch (e) { return }
      if (msg.t === 'up_start') startUpload(code, msg);
      if (msg.t === 'up_end') finishUpload(msg.id);
      if (msg.t === 'notif') fanPanels(code, text);
      fanPanels(code, text);
    });
    ws.on('close', () => {
      if (devices.get(code) === ws) devices.delete(code);
      fanPanels(code, JSON.stringify({ t: 'state', online: false }));
    });
    return;
  }

  if (role === 'panel') {
    if (!alive(code)) return json(res, 200, {}) && ws.close(4001, 'expired');
    record(code);
    const set = panels.get(code) || new Set();
    set.add(ws);
    panels.set(code, set);
    const r = pairs.get(code);
    const dev = devices.get(code);
    ws.send(JSON.stringify({
      t: 'hello', online: !!dev, name: r.name, model: r.model, android: r.android
    }));
    ws.on('message', (data) => {
      const d = devices.get(code);
      if (d && d.readyState === 1) d.send(data.toString());
      else ws.send(JSON.stringify({ t: 'res', id: 'x', ok: false, error: 'phone offline' }));
    });
    ws.on('close', () => {
      set.delete(ws);
      if (!set.size) panels.delete(code);
    });
  }
});

function startUpload(code, head) {
  fs.mkdirSync(linkRoot, { recursive: true });
  const ext = path.extname(head.name || '') || '.bin';
  const id = (head.id || crypto.randomBytes(6).toString('hex')).replace(/[^\w-]/g, '');
  const file = path.join(linkRoot, id + ext);
  if (fs.existsSync(file) && fs.statSync(file).size > MAX_UPLOAD) fs.unlinkSync(file);
  const stream = fs.createWriteStream(file);
  liveUploads.set(id, { file, stream, bytes: 0, name: head.name, code });
  stream.on('finish', () => liveUploads.delete(id));
}

function finishUpload(id) {
  const up = liveUploads.get(id);
  if (!up) return;
  up.stream.end();
  liveUploads.delete(id);
  fanPanels(up.code, JSON.stringify({
    t: 'link', id, name: up.name, url: '/link/' + path.basename(up.file)
  }));
}

server.listen(PORT, () => console.log('torchx relay on :' + PORT));
