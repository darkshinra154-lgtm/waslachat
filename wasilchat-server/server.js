'use strict';

const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

// Load optional .env file without external dependencies
const envPath = path.join(__dirname, '.env');
if (fs.existsSync(envPath)) {
  const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#')) continue;
    const eqIdx = trimmed.indexOf('=');
    if (eqIdx === -1) continue;
    const key = trimmed.slice(0, eqIdx).trim();
    const val = trimmed.slice(eqIdx + 1).trim();
    if (key && !(key in process.env)) {
      process.env[key] = val;
    }
  }
}

const PORT = Number(process.env.PORT || 3000);
const DATA_DIR = path.resolve(__dirname, 'data');
const DB_FILE = path.resolve(DATA_DIR, 'db.json');
const PUBLIC_DIR = path.resolve(__dirname, 'public');
const MAX_BODY_BYTES = 1024 * 1024; // 1 MB
const TOKEN_TTL_MS = 7 * 24 * 60 * 60 * 1000; // 7 days

// Session signing secret: reads from env or generates a strong ephemeral secret in memory
const TOKEN_SECRET = process.env.TOKEN_SECRET && process.env.TOKEN_SECRET.length >= 16
  ? process.env.TOKEN_SECRET
  : crypto.randomBytes(32).toString('hex');

const ENV_ADMIN_PASSCODE = (process.env.ADMIN_PASSCODE || '').trim();
const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || '')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);

// ---------------- Crypto helpers ----------------

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(String(password), salt, 64).toString('hex');
  return `${salt}:${derived}`;
}

function verifyPassword(password, storedHash) {
  if (typeof storedHash !== 'string' || !storedHash.includes(':')) return false;
  const [salt, keyHex] = storedHash.split(':');
  if (!salt || !keyHex) return false;
  const keyBuf = Buffer.from(keyHex, 'hex');
  const derivedBuf = crypto.scryptSync(String(password), salt, 64);
  if (keyBuf.length !== derivedBuf.length) return false;
  return crypto.timingSafeEqual(keyBuf, derivedBuf);
}

function signToken(payload) {
  const data = {
    uid: payload.uid,
    role: payload.role,
    exp: Date.now() + TOKEN_TTL_MS,
  };
  const encoded = Buffer.from(JSON.stringify(data), 'utf8').toString('base64url');
  const sig = crypto.createHmac('sha256', TOKEN_SECRET).update(encoded).digest('base64url');
  return `${encoded}.${sig}`;
}

function verifyToken(token) {
  if (typeof token !== 'string' || !token.includes('.')) return null;
  const parts = token.split('.');
  if (parts.length !== 2) return null;
  const [encoded, sig] = parts;
  const expectedSig = crypto.createHmac('sha256', TOKEN_SECRET).update(encoded).digest('base64url');
  const sigBuf = Buffer.from(sig);
  const expBuf = Buffer.from(expectedSig);
  if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) return null;
  try {
    const parsed = JSON.parse(Buffer.from(encoded, 'base64url').toString('utf8'));
    if (!parsed || typeof parsed.uid !== 'string' || typeof parsed.exp !== 'number') return null;
    if (Date.now() > parsed.exp) return null;
    return parsed;
  } catch {
    return null;
  }
}

function safeId(prefix = 'id') {
  return `${prefix}_${crypto.randomBytes(6).toString('hex')}`;
}

function cleanStr(value, maxLen = 200, fallback = '') {
  if (typeof value !== 'string') return fallback;
  return value.replace(/\u0000/g, '').trim().slice(0, maxLen) || fallback;
}

function cleanBool(value, fallback = false) {
  return typeof value === 'boolean' ? value : fallback;
}

function cleanNum(value, min = 0, max = 86400, fallback = 0) {
  const n = Number(value);
  if (!Number.isFinite(n)) return fallback;
  return Math.max(min, Math.min(max, Math.round(n)));
}

function timeLabelNow() {
  const d = new Date();
  return d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
}

// ---------------- JSON File Database ----------------

function createSeedDatabase() {
  const now = Date.now();
  return {
    version: 2,
    users: [],
    communities: [
      {
        id: 'comm_wasil_hub',
        name: 'مجتمع WasilChat الرسمي',
        description: 'المجتمع الرئيسي لمستخدمي تطبيق WasilChat للتنسيق والأخبار والدعم الفني.',
        announcementChatId: 'chat_comm_announce',
        linkedGroupIds: ['chat_team_group'],
        memberCount: 142,
        createdBy: 'admin_system',
        createdAtMs: now - 86400000,
      },
    ],
    chats: [
      {
        id: 'chat_official_support',
        title: 'الدعم الرسمي WasilChat',
        chatType: 'DIRECT',
        memberUids: ['admin_system'],
        peerName: 'فريق الدعم • خادم Node.js',
        createdBy: 'admin_system',
        lastMessageText: 'مرحباً بك! هذه المحادثة مرتبطة مباشرة بلوحة تحكم الويب.',
        lastMessageSenderId: 'admin_system',
        pinned: true,
        muted: false,
        unreadCount: 1,
        createdAtMs: now - 3600000,
        updatedAtMs: now - 120000,
      },
      {
        id: 'chat_comm_announce',
        title: 'إعلانات مجتمع WasilChat',
        chatType: 'COMMUNITY',
        memberUids: ['admin_system'],
        peerName: 'قناة إعلانات المجتمع',
        createdBy: 'admin_system',
        lastMessageText: 'أهلاً بكم في مجتمع WasilChat! هنا تصل أهم الإعلانات والتحديثات.',
        lastMessageSenderId: 'admin_system',
        pinned: false,
        muted: false,
        unreadCount: 2,
        createdAtMs: now - 86400000,
        updatedAtMs: now - 300000,
      },
      {
        id: 'chat_team_group',
        title: 'مجموعة الإدارة الذكية',
        chatType: 'GROUP',
        memberUids: ['admin_system'],
        peerName: 'مجموعة الإدارة',
        createdBy: 'admin_system',
        lastMessageText: '[POLL]|هل تفضل التحكم عبر موقع الويب؟|نعم بالتأكيد|داخل التطبيق|الاثنين معاً',
        lastMessageSenderId: 'admin_system',
        pinned: false,
        muted: false,
        unreadCount: 0,
        createdAtMs: now - 7200000,
        updatedAtMs: now - 600000,
      },
    ],
    messages: {
      chat_official_support: [
        {
          id: 'msg_welcome_1',
          chatId: 'chat_official_support',
          authorUid: 'admin_system',
          senderName: 'إدارة WasilChat',
          senderRole: 'SYSTEM',
          text: 'أهلاً بك في خادم WasilChat الخاص بك! أي رسالة ترسلها من تطبيق الأندرويد تظهر فوراً في موقع لوحة التحكم، والعكس صحيح.',
          messageType: 'TEXT',
          mediaPreview: null,
          voiceDurationSec: 0,
          replyToText: null,
          reaction: '🚀',
          edited: false,
          deleted: false,
          forwarded: false,
          pollVotesByUser: {},
          status: 'READ',
          memberUids: ['admin_system'],
          createdAtMs: now - 120000,
          updatedAtMs: now - 120000,
        },
      ],
      chat_comm_announce: [
        {
          id: 'msg_comm_1',
          chatId: 'chat_comm_announce',
          authorUid: 'admin_system',
          senderName: 'إدارة المجتمع',
          senderRole: 'SYSTEM',
          text: 'أهلاً بكم في مجتمع WasilChat! هنا تصل أهم الإعلانات والتحديثات مباشرة لكل الأعضاء.',
          messageType: 'TEXT',
          mediaPreview: null,
          voiceDurationSec: 0,
          replyToText: null,
          reaction: '❤️',
          edited: false,
          deleted: false,
          forwarded: false,
          pollVotesByUser: {},
          status: 'READ',
          memberUids: ['admin_system'],
          createdAtMs: now - 300000,
          updatedAtMs: now - 300000,
        },
      ],
      chat_team_group: [
        {
          id: 'msg_poll_1',
          chatId: 'chat_team_group',
          authorUid: 'admin_system',
          senderName: 'مدير الخادم',
          senderRole: 'SYSTEM',
          text: '[POLL]|هل تفضل التحكم عبر موقع الويب؟|نعم بالتأكيد|داخل التطبيق|الاثنين معاً',
          messageType: 'POLL',
          mediaPreview: null,
          voiceDurationSec: 0,
          replyToText: null,
          reaction: null,
          edited: false,
          deleted: false,
          forwarded: false,
          pollVotesByUser: { admin_system: 0 },
          status: 'READ',
          memberUids: ['admin_system'],
          createdAtMs: now - 600000,
          updatedAtMs: now - 600000,
        },
      ],
    },
    statuses: [
      {
        id: 'st_welcome',
        userId: 'admin_system',
        authorName: 'خادم WasilChat',
        caption: '🚀 الخادم المحلي يعمل بنجاح مع قاعدة بيانات JSON ولوحة تحكم ويب!',
        bgColorHex: '#0B3E2F',
        active: true,
        viewCount: 12,
        createdAtMs: now - 1800000,
        updatedAtMs: now - 1800000,
      },
    ],
    broadcasts: [
      {
        id: 'bc_launch',
        authorUid: 'admin_system',
        channelName: 'قناة Wasil الرسمية',
        title: 'تم تشغيل خادم Node.js الخاص بنجاح',
        body: 'يمكنك الآن إدارة المستخدمين، البث المباشر، المجتمعات، الرسائل، البلاغات، والنسخ الاحتياطي لملف db.json من موقع التحكم مباشرة.',
        priority: 'INFO',
        published: true,
        followerUids: ['admin_system'],
        createdAtMs: now - 3600000,
        updatedAtMs: now - 3600000,
      },
    ],
    calls: [],
    reports: [
      {
        id: 'rep_sample',
        reporterUid: 'admin_system',
        targetChatId: 'chat_team_group',
        reason: 'بلاغ تجريبي للتأكد من ظهور التذاكر داخل لوحة التحكم على الويب',
        severity: 'LOW',
        status: 'OPEN',
        createdAtMs: now - 2400000,
        updatedAtMs: now - 2400000,
      },
    ],
    config: {
      nodeName: 'WasilChat Node-JSON Server',
      aiPersona: 'خادم تواصل مستقل يعمل بقاعدة بيانات JSON بدون اعتماد على خدمات خارجية.',
      smartRepliesEnabled: true,
      autoTranslateEnabled: false,
      targetLanguage: 'Arabic',
      moderationKeywords: 'spam,scam,phishing',
      maintenanceMode: false,
      webhookEndpoint: 'http://localhost:3000/api/webhook',
      updatedAtMs: now,
    },
    auditLogs: [
      {
        id: safeId('aud'),
        title: 'تشغيل الخادم',
        detail: 'تمت تهيئة قاعدة البيانات JSON (data/db.json) بنجاح.',
        timeLabel: timeLabelNow(),
      },
    ],
  };
}

function ensureDbDir() {
  if (!fs.existsSync(DATA_DIR)) {
    fs.mkdirSync(DATA_DIR, { recursive: true });
  }
}

function loadDatabase() {
  ensureDbDir();
  if (!fs.existsSync(DB_FILE)) {
    const seed = createSeedDatabase();
    saveDatabase(seed);
    return seed;
  }
  try {
    const raw = fs.readFileSync(DB_FILE, 'utf8');
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object') {
      throw new Error('Invalid DB structure');
    }
    return parsed;
  } catch (err) {
    console.error('Failed to read db.json, recreating backup and fresh store:', err.message);
    const backupFile = path.resolve(DATA_DIR, `db.corrupt.${Date.now()}.json`);
    try { fs.copyFileSync(DB_FILE, backupFile); } catch {}
    const seed = createSeedDatabase();
    saveDatabase(seed);
    return seed;
  }
}

function saveDatabase(data) {
  ensureDbDir();
  const tmpFile = path.resolve(DATA_DIR, `db.json.${process.pid}.${Date.now()}.tmp`);
  fs.writeFileSync(tmpFile, JSON.stringify(data, null, 2), 'utf8');
  fs.renameSync(tmpFile, DB_FILE);
}

let db = loadDatabase();
if (!Array.isArray(db.communities)) {
  db.communities = [];
}

function formatMessageForClient(msg, viewerUid) {
  const votesMap = msg.pollVotesByUser && typeof msg.pollVotesByUser === 'object'
    ? msg.pollVotesByUser
    : {};
  const counts = {};
  for (const idx of Object.values(votesMap)) {
    const key = String(idx);
    counts[key] = (counts[key] || 0) + 1;
  }
  const myVote = viewerUid && Object.prototype.hasOwnProperty.call(votesMap, viewerUid)
    ? votesMap[viewerUid]
    : null;
  const { pollVotesByUser, ...safeMsg } = msg;
  return {
    ...safeMsg,
    edited: Boolean(msg.edited),
    deleted: Boolean(msg.deleted),
    forwarded: Boolean(msg.forwarded),
    pollVotes: counts,
    myVote,
  };
}

function pushAudit(title, detail) {
  db.auditLogs = [
    {
      id: safeId('aud'),
      title: cleanStr(title, 80, 'عملية'),
      detail: cleanStr(detail, 240, ''),
      timeLabel: timeLabelNow(),
    },
    ...(Array.isArray(db.auditLogs) ? db.auditLogs : []),
  ].slice(0, 60);
}

function publicUserView(u) {
  return {
    id: u.userId,
    userId: u.userId,
    displayName: u.displayName,
    about: u.about || 'متاح على خادم WasilChat',
    email: u.email,
    role: u.role || 'USER',
    online: Boolean(u.online),
    verified: Boolean(u.verified),
    banned: Boolean(u.banned),
    lastSeenMs: u.lastSeenMs || u.updatedAtMs || Date.now(),
    createdAtMs: u.createdAtMs || Date.now(),
    updatedAtMs: u.updatedAtMs || Date.now(),
  };
}

function hasAdminAccount() {
  return Array.isArray(db.users) && db.users.some((u) => u.role === 'ADMIN');
}

// ---------------- HTTP helpers ----------------

function setSecurityHeaders(req, res) {
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
  res.setHeader('Cache-Control', 'no-store');
  const origin = req.headers.origin;
  if (origin) {
    const host = req.headers['x-forwarded-host'] || req.headers.host;
    let sameOrigin = false;
    try {
      const originHost = new URL(origin).host;
      sameOrigin = Boolean(host && originHost === host);
    } catch {}
    if (sameOrigin || ALLOWED_ORIGINS.includes(origin)) {
      res.setHeader('Access-Control-Allow-Origin', origin);
      res.setHeader('Vary', 'Origin');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
      res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PATCH, PUT, DELETE, OPTIONS');
    }
  }
}

function sendJson(req, res, statusCode, payload) {
  setSecurityHeaders(req, res);
  res.writeHead(statusCode, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(payload));
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let total = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_BODY_BYTES) {
        reject(new Error('PAYLOAD_TOO_LARGE'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) return resolve({});
      try {
        const parsed = JSON.parse(Buffer.concat(chunks).toString('utf8'));
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          return reject(new Error('INVALID_JSON'));
        }
        resolve(parsed);
      } catch {
        reject(new Error('INVALID_JSON'));
      }
    });
    req.on('error', () => reject(new Error('READ_ERROR')));
  });
}

function requireAuth(req, res) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    sendJson(req, res, 401, { error: 'يجب تسجيل الدخول أولاً.' });
    return null;
  }
  const token = authHeader.slice('Bearer '.length).trim();
  const payload = verifyToken(token);
  if (!payload) {
    sendJson(req, res, 401, { error: 'انتهت صلاحية الجلسة أو الرمز غير صالح.' });
    return null;
  }
  const user = db.users.find((u) => u.userId === payload.uid);
  if (!user) {
    sendJson(req, res, 401, { error: 'الحساب غير موجود.' });
    return null;
  }
  if (user.banned) {
    sendJson(req, res, 403, { error: 'تم حظر هذا الحساب من قِبل الإدارة.' });
    return null;
  }
  user.online = true;
  user.lastSeenMs = Date.now();
  return user;
}

function requireAdmin(req, res) {
  const user = requireAuth(req, res);
  if (!user) return null;
  if (user.role !== 'ADMIN') {
    sendJson(req, res, 403, { error: 'هذا الإجراء متاح للمسؤول العام فقط.' });
    return null;
  }
  return user;
}

// ---------------- Static file server ----------------

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
};

function serveStatic(req, res, pathname) {
  const relPath = pathname === '/' ? 'index.html' : pathname.replace(/^\/+/, '');
  const resolved = path.resolve(PUBLIC_DIR, relPath);
  if (!resolved.startsWith(PUBLIC_DIR + path.sep) && resolved !== path.join(PUBLIC_DIR, 'index.html')) {
    sendJson(req, res, 403, { error: 'Forbidden' });
    return;
  }
  if (!fs.existsSync(resolved) || fs.statSync(resolved).isDirectory()) {
    sendJson(req, res, 404, { error: 'Not found' });
    return;
  }
  setSecurityHeaders(req, res);
  const ext = path.extname(resolved).toLowerCase();
  res.writeHead(200, { 'Content-Type': MIME_TYPES[ext] || 'application/octet-stream' });
  fs.createReadStream(resolved).pipe(res);
}

// ---------------- Router ----------------

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') {
    setSecurityHeaders(req, res);
    res.writeHead(204);
    res.end();
    return;
  }

  let parsedUrl;
  try {
    parsedUrl = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  } catch {
    sendJson(req, res, 400, { error: 'Invalid URL' });
    return;
  }

  const pathname = parsedUrl.pathname;
  const method = req.method || 'GET';

  try {
    // Public status / health
    if (pathname === '/api/health' && method === 'GET') {
      return sendJson(req, res, 200, {
        ok: true,
        server: db.config?.nodeName || 'WasilChat Node Server',
        database: 'JSON (data/db.json)',
        needsAdminSetup: !ENV_ADMIN_PASSCODE && !hasAdminAccount(),
        usersCount: db.users.length,
        chatsCount: db.chats.length,
        maintenanceMode: Boolean(db.config?.maintenanceMode),
        timestamp: Date.now(),
      });
    }

    if (pathname === '/api/auth/status' && method === 'GET') {
      return sendJson(req, res, 200, {
        needsAdminSetup: !ENV_ADMIN_PASSCODE && !hasAdminAccount(),
        envAdminEnabled: Boolean(ENV_ADMIN_PASSCODE),
      });
    }

    // One-time Admin Setup (locks permanently after first admin is claimed)
    if (pathname === '/api/auth/setup-admin' && method === 'POST') {
      if (ENV_ADMIN_PASSCODE) {
        return sendJson(req, res, 403, { error: 'تم ضبط كلمة مرور المسؤول عبر متغير البيئة ADMIN_PASSCODE.' });
      }
      if (hasAdminAccount()) {
        return sendJson(req, res, 409, { error: 'تم إعداد حساب المسؤول مسبقاً.' });
      }
      const body = await readJsonBody(req);
      const displayName = cleanStr(body.displayName, 60, 'مدير النظام');
      const email = cleanStr(body.email, 120).toLowerCase();
      const password = typeof body.password === 'string' ? body.password : '';
      if (!email || !email.includes('@')) {
        return sendJson(req, res, 400, { error: 'أدخل بريداً إلكترونياً صالحاً.' });
      }
      if (password.length < 6) {
        return sendJson(req, res, 400, { error: 'كلمة المرور يجب أن تكون 6 أحرف على الأقل.' });
      }
      const now = Date.now();
      const user = {
        userId: safeId('adm'),
        displayName,
        email,
        about: 'المسؤول العام لمنصة WasilChat',
        role: 'ADMIN',
        passwordHash: hashPassword(password),
        online: true,
        verified: true,
        banned: false,
        lastSeenMs: now,
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.users.push(user);
      // Add admin to seeded chats
      for (const chat of db.chats) {
        if (!chat.memberUids.includes(user.userId)) chat.memberUids.push(user.userId);
      }
      pushAudit('إعداد المسؤول', `تم إنشاء حساب المسؤول العام (${email})`);
      saveDatabase(db);
      const token = signToken({ uid: user.userId, role: user.role });
      return sendJson(req, res, 201, { token, user: publicUserView(user) });
    }

    // Register normal user (phone or email + password)
    if (pathname === '/api/auth/register' && method === 'POST') {
      const body = await readJsonBody(req);
      const displayName = cleanStr(body.displayName, 60);
      const identifier = cleanStr(body.identifier || body.email, 120).toLowerCase();
      const password = typeof body.password === 'string' ? body.password : '';
      if (!displayName) return sendJson(req, res, 400, { error: 'الاسم الظاهر مطلوب.' });
      if (!identifier || identifier.length < 4) return sendJson(req, res, 400, { error: 'البريد أو رقم الهاتف مطلوب.' });
      if (password.length < 6) return sendJson(req, res, 400, { error: 'كلمة المرور يجب أن تكون 6 أحرف على الأقل.' });

      if (db.users.some((u) => u.email === identifier)) {
        return sendJson(req, res, 409, { error: 'هذا الحساب مسجل بالفعل، استخدم تسجيل الدخول.' });
      }
      const now = Date.now();
      const user = {
        userId: safeId('usr'),
        displayName,
        email: identifier,
        about: 'متاح على خادم WasilChat',
        role: 'USER',
        passwordHash: hashPassword(password),
        online: true,
        verified: false,
        banned: false,
        lastSeenMs: now,
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.users.push(user);

      // Attach official support, community announcements, and team chats
      for (const cid of ['chat_official_support', 'chat_comm_announce', 'chat_team_group']) {
        const c = db.chats.find((item) => item.id === cid);
        if (c && !c.memberUids.includes(user.userId)) {
          c.memberUids.push(user.userId);
        }
      }
      pushAudit('مستخدم جديد', `انضم ${displayName} (${identifier})`);
      saveDatabase(db);
      const token = signToken({ uid: user.userId, role: user.role });
      return sendJson(req, res, 201, { token, user: publicUserView(user) });
    }

    // Login (supports registered email/phone OR env ADMIN_PASSCODE)
    if (pathname === '/api/auth/login' && method === 'POST') {
      const body = await readJsonBody(req);
      const identifier = cleanStr(body.identifier || body.email, 120).toLowerCase();
      const password = typeof body.password === 'string' ? body.password : '';
      if (!password) return sendJson(req, res, 400, { error: 'كلمة المرور مطلوبة.' });

      // Environment admin passcode override
      if (ENV_ADMIN_PASSCODE && (identifier === 'admin' || identifier === 'admin@wasilchat.local' || !identifier)) {
        const expected = Buffer.from(ENV_ADMIN_PASSCODE);
        const provided = Buffer.from(password);
        if (expected.length === provided.length && crypto.timingSafeEqual(expected, provided)) {
          let envAdmin = db.users.find((u) => u.userId === 'env_admin');
          if (!envAdmin) {
            const now = Date.now();
            envAdmin = {
              userId: 'env_admin',
              displayName: 'مدير الخادم (ENV)',
              email: 'admin@wasilchat.local',
              about: 'مسؤول عام عبر متغير البيئة',
              role: 'ADMIN',
              passwordHash: '',
              online: true,
              verified: true,
              banned: false,
              lastSeenMs: now,
              createdAtMs: now,
              updatedAtMs: now,
            };
            db.users.push(envAdmin);
            saveDatabase(db);
          }
          const token = signToken({ uid: envAdmin.userId, role: 'ADMIN' });
          return sendJson(req, res, 200, { token, user: publicUserView(envAdmin) });
        }
      }

      const user = db.users.find((u) => u.email === identifier);
      if (!user || !verifyPassword(password, user.passwordHash)) {
        return sendJson(req, res, 401, { error: 'بيانات الدخول غير صحيحة.' });
      }
      if (user.banned) {
        return sendJson(req, res, 403, { error: 'تم حظر هذا الحساب.' });
      }
      user.online = true;
      user.lastSeenMs = Date.now();
      saveDatabase(db);
      const token = signToken({ uid: user.userId, role: user.role });
      return sendJson(req, res, 200, { token, user: publicUserView(user) });
    }

    // Bootstrap state sync (used by both Android app & Web Control Panel)
    if (pathname === '/api/bootstrap' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const isAdmin = user.role === 'ADMIN';
      const visibleChats = isAdmin
        ? db.chats
        : db.chats.filter((c) => c.memberUids.includes(user.userId));
      const messagesByChat = {};
      for (const c of visibleChats) {
        const list = Array.isArray(db.messages[c.id]) ? db.messages[c.id] : [];
        messagesByChat[c.id] = list.map((m) => formatMessageForClient(m, user.userId));
      }
      const broadcastsView = db.broadcasts
        .filter((b) => b.published !== false)
        .map((b) => {
          const followers = Array.isArray(b.followerUids) ? b.followerUids : [];
          return {
            ...b,
            followerCount: followers.length,
            isFollowing: followers.includes(user.userId),
          };
        });
      return sendJson(req, res, 200, {
        me: publicUserView(user),
        users: isAdmin
          ? db.users.map(publicUserView)
          : db.users.filter((u) => !u.banned).map(publicUserView),
        communities: Array.isArray(db.communities) ? db.communities : [],
        chats: visibleChats,
        messages: messagesByChat,
        statuses: db.statuses.filter((s) => s.active !== false),
        broadcasts: broadcastsView,
        calls: db.calls.filter((c) => isAdmin || c.userId === user.userId),
        reports: db.reports.filter((r) => isAdmin || r.reporterUid === user.userId),
        config: db.config,
        auditLogs: isAdmin ? db.auditLogs : db.auditLogs.slice(0, 10),
        serverTime: Date.now(),
      });
    }

    // Create community
    if (pathname === '/api/communities' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanStr(body.name, 80);
      if (!name) return sendJson(req, res, 400, { error: 'اسم المجتمع مطلوب.' });
      const description = cleanStr(body.description, 240, 'مجتمع منظم للتواصل والإعلانات.');
      const now = Date.now();
      const announceChatId = safeId('chat');
      const announceChat = {
        id: announceChatId,
        title: `إعلانات ${name}`,
        chatType: 'COMMUNITY',
        memberUids: [user.userId],
        peerName: name,
        createdBy: user.userId,
        lastMessageText: `تم إنشاء مجتمع "${name}"`,
        lastMessageSenderId: user.userId,
        pinned: false,
        muted: false,
        unreadCount: 0,
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.chats.unshift(announceChat);
      db.messages[announceChatId] = [
        {
          id: safeId('msg'),
          chatId: announceChatId,
          authorUid: user.userId,
          senderName: user.displayName,
          senderRole: 'SYSTEM',
          text: `أهلاً بكم في مجتمع "${name}"! ${description}`,
          messageType: 'SYSTEM',
          mediaPreview: null,
          voiceDurationSec: 0,
          replyToText: null,
          reaction: null,
          edited: false,
          deleted: false,
          forwarded: false,
          pollVotesByUser: {},
          status: 'READ',
          memberUids: [user.userId],
          createdAtMs: now,
          updatedAtMs: now,
        },
      ];
      const comm = {
        id: safeId('comm'),
        name,
        description,
        announcementChatId: announceChatId,
        linkedGroupIds: Array.isArray(body.linkedGroupIds)
          ? body.linkedGroupIds.filter((x) => typeof x === 'string').slice(0, 10)
          : [],
        memberCount: 1,
        createdBy: user.userId,
        createdAtMs: now,
      };
      db.communities.unshift(comm);
      pushAudit('مجتمع جديد', `${user.displayName} أنشأ مجتمع: ${name}`);
      saveDatabase(db);
      return sendJson(req, res, 201, { community: comm, chat: announceChat });
    }

    // Create chat
    if (pathname === '/api/chats' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const title = cleanStr(body.title, 80, 'محادثة جديدة');
      const allowedTypes = ['DIRECT', 'GROUP', 'COMMUNITY', 'CHANNEL', 'NOTES'];
      const chatType = allowedTypes.includes(body.chatType) ? body.chatType : 'DIRECT';
      const peerName = cleanStr(body.peerName, 80, title);
      const extraMembers = Array.isArray(body.memberUids)
        ? body.memberUids.filter((m) => typeof m === 'string').slice(0, 19)
        : [];
      const memberUids = Array.from(new Set([user.userId, ...extraMembers]));
      const now = Date.now();
      const chat = {
        id: safeId('chat'),
        title,
        chatType,
        memberUids,
        peerName,
        createdBy: user.userId,
        lastMessageText: 'تم إنشاء المحادثة',
        lastMessageSenderId: user.userId,
        pinned: false,
        muted: false,
        unreadCount: 0,
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.chats.unshift(chat);
      db.messages[chat.id] = [];
      pushAudit('محادثة جديدة', `${user.displayName} أنشأ: ${title}`);
      saveDatabase(db);
      return sendJson(req, res, 201, { chat });
    }

    // Send message in chat
    const chatMsgMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)\/messages$/);
    if (chatMsgMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = chatMsgMatch[1];
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat) return sendJson(req, res, 404, { error: 'المحادثة غير موجودة.' });
      if (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId)) {
        return sendJson(req, res, 403, { error: 'ليست لديك صلاحية الإرسال في هذه المحادثة.' });
      }
      const body = await readJsonBody(req);
      const text = cleanStr(body.text, 4000);
      if (!text) return sendJson(req, res, 400, { error: 'نص الرسالة فارغ.' });
      const allowedMsgTypes = ['TEXT', 'IMAGE', 'VOICE', 'POLL', 'LOCATION', 'CONTACT', 'SYSTEM'];
      const messageType = allowedMsgTypes.includes(body.messageType) ? body.messageType : 'TEXT';

      // Auto-moderation keyword check (applies to non-admin text messages)
      if (user.role !== 'ADMIN' && messageType === 'TEXT') {
        const keywords = (db.config?.moderationKeywords || '')
          .split(',')
          .map((w) => w.trim().toLowerCase())
          .filter(Boolean);
        if (keywords.some((kw) => text.toLowerCase().includes(kw))) {
          pushAudit('حظر تلقائي', `تم منع رسالة من ${user.displayName} تحتوي كلمة محظورة.`);
          saveDatabase(db);
          return sendJson(req, res, 400, { error: 'تم حظر الرسالة بواسطة فلتر الرقابة على الخادم.' });
        }
      }

      const now = Date.now();
      const msg = {
        id: safeId('msg'),
        chatId,
        authorUid: user.userId,
        senderName: user.displayName,
        senderRole: user.role === 'ADMIN' && body.asSystem ? 'SYSTEM' : 'USER',
        text,
        messageType,
        mediaPreview: body.mediaPreview ? cleanStr(body.mediaPreview, 500) : null,
        voiceDurationSec: cleanNum(body.voiceDurationSec, 0, 600, 0),
        replyToText: body.replyToText ? cleanStr(body.replyToText, 200) : null,
        reaction: null,
        edited: false,
        deleted: false,
        forwarded: Boolean(body.forwarded),
        pollVotesByUser: {},
        status: 'DELIVERED',
        memberUids: chat.memberUids,
        createdAtMs: now,
        updatedAtMs: now,
      };
      if (!Array.isArray(db.messages[chatId])) db.messages[chatId] = [];
      db.messages[chatId].push(msg);

      chat.lastMessageText = messageType === 'POLL'
        ? 'استطلاع رأي جديد'
        : messageType === 'VOICE'
          ? `رسالة صوتية (${msg.voiceDurationSec}ث)`
          : messageType === 'IMAGE'
            ? 'صورة مرفقة'
            : messageType === 'LOCATION'
              ? 'موقع جغرافي'
              : messageType === 'CONTACT'
                ? 'جهة اتصال'
                : text.slice(0, 120);
      chat.lastMessageSenderId = user.userId;
      chat.updatedAtMs = now;
      saveDatabase(db);
      return sendJson(req, res, 201, { message: formatMessageForClient(msg, user.userId) });
    }

    // Clear all messages in a chat
    if (chatMsgMatch && method === 'DELETE') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = chatMsgMatch[1];
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat) return sendJson(req, res, 404, { error: 'المحادثة غير موجودة.' });
      if (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId)) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      db.messages[chatId] = [];
      chat.lastMessageText = 'تم مسح الرسائل';
      chat.updatedAtMs = Date.now();
      saveDatabase(db);
      return sendJson(req, res, 200, { ok: true });
    }

    // Delete chat
    const chatDelMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)$/);
    if (chatDelMatch && method === 'DELETE') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = chatDelMatch[1];
      const idx = db.chats.findIndex((c) => c.id === chatId);
      if (idx === -1) return sendJson(req, res, 404, { error: 'المحادثة غير موجودة.' });
      const chat = db.chats[idx];
      if (user.role !== 'ADMIN' && chat.createdBy !== user.userId) {
        return sendJson(req, res, 403, { error: 'يمكن لمنشئ المحادثة أو المسؤول فقط حذفها.' });
      }
      db.chats.splice(idx, 1);
      delete db.messages[chatId];
      pushAudit('حذف محادثة', `${user.displayName} حذف: ${chat.title}`);
      saveDatabase(db);
      return sendJson(req, res, 200, { ok: true });
    }

    // Toggle chat pin/mute
    const chatFlagMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)\/flags$/);
    if (chatFlagMatch && method === 'PATCH') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chat = db.chats.find((c) => c.id === chatFlagMatch[1]);
      if (!chat) return sendJson(req, res, 404, { error: 'المحادثة غير موجودة.' });
      if (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId)) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      const body = await readJsonBody(req);
      if (typeof body.pinned === 'boolean') chat.pinned = body.pinned;
      if (typeof body.muted === 'boolean') chat.muted = body.muted;
      chat.updatedAtMs = Date.now();
      saveDatabase(db);
      return sendJson(req, res, 200, { chat });
    }

    // Edit message (author or admin)
    const msgItemMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)\/messages\/([a-zA-Z0-9_-]+)$/);
    if (msgItemMatch && method === 'PATCH') {
      const user = requireAuth(req, res);
      if (!user) return;
      const [, chatId, msgId] = msgItemMatch;
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat || (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId))) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      const msg = (db.messages[chatId] || []).find((m) => m.id === msgId);
      if (!msg) return sendJson(req, res, 404, { error: 'الرسالة غير موجودة.' });
      if (user.role !== 'ADMIN' && msg.authorUid !== user.userId) {
        return sendJson(req, res, 403, { error: 'يمكنك تعديل رسائلك فقط.' });
      }
      if (msg.deleted) return sendJson(req, res, 400, { error: 'لا يمكن تعديل رسالة محذوفة.' });
      const body = await readJsonBody(req);
      const newText = cleanStr(body.text, 4000);
      if (!newText) return sendJson(req, res, 400, { error: 'نص الرسالة فارغ.' });
      msg.text = newText;
      msg.edited = true;
      msg.updatedAtMs = Date.now();
      const arr = db.messages[chatId] || [];
      if (arr.length > 0 && arr[arr.length - 1].id === msg.id) {
        chat.lastMessageText = newText.slice(0, 120);
        chat.updatedAtMs = msg.updatedAtMs;
      }
      saveDatabase(db);
      return sendJson(req, res, 200, { message: formatMessageForClient(msg, user.userId) });
    }

    // Delete message (soft delete matching WhatsApp behavior)
    if (msgItemMatch && method === 'DELETE') {
      const user = requireAuth(req, res);
      if (!user) return;
      const [, chatId, msgId] = msgItemMatch;
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat || (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId))) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      const msg = (db.messages[chatId] || []).find((m) => m.id === msgId);
      if (!msg) return sendJson(req, res, 404, { error: 'الرسالة غير موجودة.' });
      if (user.role !== 'ADMIN' && msg.authorUid !== user.userId) {
        return sendJson(req, res, 403, { error: 'يمكنك حذف رسائلك فقط.' });
      }
      msg.deleted = true;
      msg.text = 'تم حذف هذه الرسالة';
      msg.reaction = null;
      msg.mediaPreview = null;
      msg.updatedAtMs = Date.now();
      const arr = db.messages[chatId] || [];
      if (arr.length > 0 && arr[arr.length - 1].id === msg.id) {
        chat.lastMessageText = 'تم حذف هذه الرسالة';
        chat.updatedAtMs = msg.updatedAtMs;
      }
      saveDatabase(db);
      return sendJson(req, res, 200, { message: formatMessageForClient(msg, user.userId) });
    }

    // Vote on poll message
    const voteMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)\/messages\/([a-zA-Z0-9_-]+)\/vote$/);
    if (voteMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const [, chatId, msgId] = voteMatch;
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat || (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId))) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      const msg = (db.messages[chatId] || []).find((m) => m.id === msgId);
      if (!msg || msg.messageType !== 'POLL') {
        return sendJson(req, res, 404, { error: 'الاستطلاع غير موجود.' });
      }
      const body = await readJsonBody(req);
      const optionIndex = cleanNum(body.optionIndex, 0, 10, -1);
      if (optionIndex < 0) return sendJson(req, res, 400, { error: 'خيار غير صالح.' });
      if (!msg.pollVotesByUser || typeof msg.pollVotesByUser !== 'object') {
        msg.pollVotesByUser = {};
      }
      msg.pollVotesByUser[user.userId] = optionIndex;
      msg.updatedAtMs = Date.now();
      saveDatabase(db);
      return sendJson(req, res, 200, { message: formatMessageForClient(msg, user.userId) });
    }

    // React to message
    const reactMatch = pathname.match(/^\/api\/chats\/([a-zA-Z0-9_-]+)\/messages\/([a-zA-Z0-9_-]+)\/react$/);
    if (reactMatch && method === 'PATCH') {
      const user = requireAuth(req, res);
      if (!user) return;
      const [, chatId, msgId] = reactMatch;
      const chat = db.chats.find((c) => c.id === chatId);
      if (!chat || (user.role !== 'ADMIN' && !chat.memberUids.includes(user.userId))) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      const msg = (db.messages[chatId] || []).find((m) => m.id === msgId);
      if (!msg) return sendJson(req, res, 404, { error: 'الرسالة غير موجودة.' });
      const body = await readJsonBody(req);
      msg.reaction = cleanStr(body.reaction, 16, null);
      msg.updatedAtMs = Date.now();
      saveDatabase(db);
      return sendJson(req, res, 200, { message: formatMessageForClient(msg, user.userId) });
    }

    // Status stories
    if (pathname === '/api/statuses' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const caption = cleanStr(body.caption, 300);
      if (!caption) return sendJson(req, res, 400, { error: 'نص الحالة مطلوب.' });
      const bgColorHex = /^#[0-9a-fA-F]{6}$/.test(body.bgColorHex || '') ? body.bgColorHex : '#0B3E2F';
      const now = Date.now();
      const story = {
        id: safeId('st'),
        userId: user.userId,
        authorName: user.displayName,
        caption,
        bgColorHex,
        active: true,
        viewCount: 0,
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.statuses.unshift(story);
      pushAudit('نشر حالة', `${user.displayName} نشر حالة جديدة.`);
      saveDatabase(db);
      return sendJson(req, res, 201, { status: story });
    }

    const statusViewMatch = pathname.match(/^\/api\/statuses\/([a-zA-Z0-9_-]+)\/view$/);
    if (statusViewMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const story = db.statuses.find((s) => s.id === statusViewMatch[1]);
      if (!story) return sendJson(req, res, 404, { error: 'الحالة غير موجودة.' });
      story.viewCount = (story.viewCount || 0) + 1;
      saveDatabase(db);
      return sendJson(req, res, 200, { status: story });
    }

    const statusDelMatch = pathname.match(/^\/api\/statuses\/([a-zA-Z0-9_-]+)$/);
    if (statusDelMatch && method === 'DELETE') {
      const user = requireAuth(req, res);
      if (!user) return;
      const idx = db.statuses.findIndex((s) => s.id === statusDelMatch[1]);
      if (idx === -1) return sendJson(req, res, 404, { error: 'الحالة غير موجودة.' });
      if (user.role !== 'ADMIN' && db.statuses[idx].userId !== user.userId) {
        return sendJson(req, res, 403, { error: 'غير مصرح.' });
      }
      db.statuses.splice(idx, 1);
      saveDatabase(db);
      return sendJson(req, res, 200, { ok: true });
    }

    // Broadcasts (Admin only for create/delete)
    if (pathname === '/api/broadcasts' && method === 'POST') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const body = await readJsonBody(req);
      const title = cleanStr(body.title, 100);
      const textBody = cleanStr(body.body, 1000);
      if (!title || !textBody) return sendJson(req, res, 400, { error: 'العنوان ونص البث مطلوبان.' });
      const allowedPriorities = ['INFO', 'UPDATE', 'ALERT'];
      const priority = allowedPriorities.includes(body.priority) ? body.priority : 'INFO';
      const now = Date.now();
      const bc = {
        id: safeId('bc'),
        authorUid: admin.userId,
        channelName: cleanStr(body.channelName, 60, 'قناة Wasil الرسمية'),
        title,
        body: textBody,
        priority,
        published: true,
        followerUids: [admin.userId],
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.broadcasts.unshift(bc);
      pushAudit('بث رسمي', `[${priority}] ${title}`);
      saveDatabase(db);
      return sendJson(req, res, 201, { broadcast: { ...bc, followerCount: 1, isFollowing: true } });
    }

    // Toggle channel follow
    const bcFollowMatch = pathname.match(/^\/api\/broadcasts\/([a-zA-Z0-9_-]+)\/follow$/);
    if (bcFollowMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const bc = db.broadcasts.find((b) => b.id === bcFollowMatch[1]);
      if (!bc) return sendJson(req, res, 404, { error: 'القناة غير موجودة.' });
      if (!Array.isArray(bc.followerUids)) bc.followerUids = [];
      const exists = bc.followerUids.includes(user.userId);
      if (exists) {
        bc.followerUids = bc.followerUids.filter((id) => id !== user.userId);
      } else {
        bc.followerUids.push(user.userId);
      }
      saveDatabase(db);
      return sendJson(req, res, 200, {
        isFollowing: !exists,
        followerCount: bc.followerUids.length,
      });
    }

    const bcDelMatch = pathname.match(/^\/api\/broadcasts\/([a-zA-Z0-9_-]+)$/);
    if (bcDelMatch && method === 'DELETE') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const idx = db.broadcasts.findIndex((b) => b.id === bcDelMatch[1]);
      if (idx === -1) return sendJson(req, res, 404, { error: 'الإعلان غير موجود.' });
      db.broadcasts.splice(idx, 1);
      pushAudit('حذف بث', `تم حذف إعلان بواسطة ${admin.displayName}`);
      saveDatabase(db);
      return sendJson(req, res, 200, { ok: true });
    }

    // Call log
    if (pathname === '/api/calls' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const rec = {
        id: safeId('call'),
        userId: user.userId,
        peerId: cleanStr(body.peerId, 80, 'peer'),
        peerName: cleanStr(body.peerName, 60, 'جهة اتصال'),
        callType: body.callType === 'VIDEO' ? 'VIDEO' : 'VOICE',
        direction: ['OUTGOING', 'INCOMING', 'MISSED'].includes(body.direction) ? body.direction : 'OUTGOING',
        durationSeconds: cleanNum(body.durationSeconds, 0, 86400, 1),
        createdAtMs: Date.now(),
      };
      db.calls.unshift(rec);
      saveDatabase(db);
      return sendJson(req, res, 201, { call: rec });
    }

    // Moderation reports
    if (pathname === '/api/reports' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const now = Date.now();
      const rep = {
        id: safeId('rep'),
        reporterUid: user.userId,
        targetChatId: cleanStr(body.targetChatId, 80, 'general'),
        reason: cleanStr(body.reason, 300, 'بلاغ محتوى'),
        severity: ['LOW', 'MEDIUM', 'HIGH'].includes(body.severity) ? body.severity : 'MEDIUM',
        status: 'OPEN',
        createdAtMs: now,
        updatedAtMs: now,
      };
      db.reports.unshift(rep);
      pushAudit('بلاغ جديد', `(${rep.severity}) ${rep.reason}`);
      saveDatabase(db);
      return sendJson(req, res, 201, { report: rep });
    }

    const repMatch = pathname.match(/^\/api\/reports\/([a-zA-Z0-9_-]+)$/);
    if (repMatch && method === 'PATCH') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const rep = db.reports.find((r) => r.id === repMatch[1]);
      if (!rep) return sendJson(req, res, 404, { error: 'البلاغ غير موجود.' });
      const body = await readJsonBody(req);
      if (!['OPEN', 'RESOLVED', 'DISMISSED'].includes(body.status)) {
        return sendJson(req, res, 400, { error: 'حالة غير صالحة.' });
      }
      rep.status = body.status;
      rep.updatedAtMs = Date.now();
      pushAudit('تحديث بلاغ', `تم تغيير حالة البلاغ إلى ${body.status}`);
      saveDatabase(db);
      return sendJson(req, res, 200, { report: rep });
    }

    // Profile update
    if (pathname === '/api/profile' && method === 'PATCH') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      if (body.displayName) user.displayName = cleanStr(body.displayName, 60, user.displayName);
      if (typeof body.about === 'string') user.about = cleanStr(body.about, 140, user.about);
      user.updatedAtMs = Date.now();
      saveDatabase(db);
      return sendJson(req, res, 200, { user: publicUserView(user) });
    }

    // Admin: toggle user flags
    const userFlagMatch = pathname.match(/^\/api\/users\/([a-zA-Z0-9_-]+)\/flags$/);
    if (userFlagMatch && method === 'PATCH') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const target = db.users.find((u) => u.userId === userFlagMatch[1]);
      if (!target) return sendJson(req, res, 404, { error: 'المستخدم غير موجود.' });
      const body = await readJsonBody(req);
      if (typeof body.verified === 'boolean') target.verified = body.verified;
      if (typeof body.banned === 'boolean' && target.userId !== admin.userId) target.banned = body.banned;
      target.updatedAtMs = Date.now();
      pushAudit('تعديل مستخدم', `${target.displayName} (موثق: ${target.verified}، محظور: ${target.banned})`);
      saveDatabase(db);
      return sendJson(req, res, 200, { user: publicUserView(target) });
    }

    // Admin: update server config
    if (pathname === '/api/config' && method === 'PATCH') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const body = await readJsonBody(req);
      db.config = {
        nodeName: cleanStr(body.nodeName, 60, db.config.nodeName),
        aiPersona: cleanStr(body.aiPersona, 500, db.config.aiPersona),
        smartRepliesEnabled: cleanBool(body.smartRepliesEnabled, db.config.smartRepliesEnabled),
        autoTranslateEnabled: cleanBool(body.autoTranslateEnabled, db.config.autoTranslateEnabled),
        targetLanguage: cleanStr(body.targetLanguage, 20, db.config.targetLanguage),
        moderationKeywords: typeof body.moderationKeywords === 'string'
          ? body.moderationKeywords.slice(0, 300)
          : db.config.moderationKeywords,
        maintenanceMode: cleanBool(body.maintenanceMode, db.config.maintenanceMode),
        webhookEndpoint: cleanStr(body.webhookEndpoint, 200, db.config.webhookEndpoint),
        updatedAtMs: Date.now(),
      };
      pushAudit('تحديث الخادم', `تم تحديث إعدادات (${db.config.nodeName})`);
      saveDatabase(db);
      return sendJson(req, res, 200, { config: db.config });
    }

    // Admin: export sanitized JSON backup (never includes passwordHash)
    if (pathname === '/api/admin/export' && method === 'GET') {
      const admin = requireAdmin(req, res);
      if (!admin) return;
      const exportData = {
        ...db,
        users: db.users.map(publicUserView),
        exportedAt: new Date().toISOString(),
      };
      setSecurityHeaders(req, res);
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Content-Disposition': 'attachment; filename="wasilchat-backup.json"',
      });
      res.end(JSON.stringify(exportData, null, 2));
      return;
    }

    // Static web dashboard
    if (!pathname.startsWith('/api/')) {
      return serveStatic(req, res, pathname);
    }

    return sendJson(req, res, 404, { error: 'المسار غير موجود.' });
  } catch (err) {
    if (err && err.message === 'PAYLOAD_TOO_LARGE') {
      return sendJson(req, res, 413, { error: 'حجم البيانات كبير جداً.' });
    }
    if (err && err.message === 'INVALID_JSON') {
      return sendJson(req, res, 400, { error: 'صيغة JSON غير صالحة.' });
    }
    console.error('Server error:', err);
    return sendJson(req, res, 500, { error: 'حدث خطأ داخلي في الخادم.' });
  }
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`WasilChat Node.js JSON Server running on http://localhost:${PORT}`);
  console.log(`Web Control Panel: http://localhost:${PORT}`);
  console.log(`JSON Database file: ${DB_FILE}`);
});
