import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { WebSocketServer, WebSocket } from 'ws';
import { GoogleGenAI } from '@google/genai';

interface PlayerArtistSnapshot {
  playerId: string;
  stageName: string;
  genre?: string;
  avatarUrl?: string;
  bio?: string;
  monthlyListeners?: number;
  fans?: number;
  totalStreams?: number;
  fame?: number;
  reputation?: number;
  concertsPlayed?: number;
  topSong?: unknown;
  songs?: unknown[];
  updatedAt?: number;
}

interface SocialComment {
  id: string;
  authorName: string;
  authorHandle?: string;
  text: string;
  createdAt?: number;
}

interface SocialPost {
  id: string;
  platform: string;
  playerId?: string;
  authorId?: string;
  authorName: string;
  authorHandle?: string;
  authorAvatar?: string;
  verified?: boolean;
  isPlayer?: boolean;
  isWorldPost?: boolean;
  title?: string;
  content: string;
  toneIdx?: number;
  attachedSongTitle?: string;
  videoDuration?: string;
  isShort?: boolean;
  likes: number;
  reposts: number;
  views?: number;
  comments: SocialComment[];
  createdAt: number;
}

interface ChatMessage {
  id: string;
  sender?: string;
  playerId?: string;
  senderName?: string;
  text: string;
  timeLabel?: string;
  ts: number;
}

interface WorldState {
  artists: Record<string, PlayerArtistSnapshot>;
  feed: SocialPost[];
  chatRooms: Record<string, ChatMessage[]>;
}

const PORT = Number(process.env.PORT || 3000);
const ROOT_DIR = process.cwd();
const DATA_DIR = path.join(ROOT_DIR, 'data');
const DATA_FILE = path.join(DATA_DIR, 'world-state.json');

const MIME_TYPES: Record<string, string> = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.txt': 'text/plain; charset=utf-8',
};

function loadWorldState(): WorldState {
  try {
    if (fs.existsSync(DATA_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
      if (parsed && typeof parsed === 'object') {
        return {
          artists: parsed.artists && typeof parsed.artists === 'object' ? parsed.artists : {},
          feed: Array.isArray(parsed.feed) ? parsed.feed : [],
          chatRooms: parsed.chatRooms && typeof parsed.chatRooms === 'object' ? parsed.chatRooms : {},
        };
      }
    }
  } catch (err) {
    console.error('[AllStarz Multiplayer] Error loading world-state.json:', err);
  }
  return {
    artists: {},
    feed: [],
    chatRooms: {
      room_global: [],
      room_collab: [],
    },
  };
}

let worldState: WorldState = loadWorldState();
let saveTimer: ReturnType<typeof setTimeout> | null = null;

let isPersisting = false;
let pendingPersist = false;

function schedulePersist(): void {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    if (isPersisting) {
      pendingPersist = true;
      return;
    }
    isPersisting = true;
    const tmpFile = DATA_FILE + '.tmp';
    const serialized = JSON.stringify(worldState);
    fs.promises.mkdir(DATA_DIR, { recursive: true })
      .then(() => fs.promises.writeFile(tmpFile, serialized, 'utf8'))
      .then(() => fs.promises.rename(tmpFile, DATA_FILE))
      .catch((err) => {
        console.error('[AllStarz Multiplayer] Persist failed:', err);
      })
      .finally(() => {
        isPersisting = false;
        if (pendingPersist) {
          pendingPersist = false;
          schedulePersist();
        }
      });
  }, 180);
}

function getWorldSnapshot(onlineCount: number) {
  return {
    artists: Object.values(worldState.artists).slice(0, 60),
    feed: worldState.feed.slice(0, 120),
    chatRooms: worldState.chatRooms,
    onlineCount,
  };
}

const server = http.createServer((req, res) => {
  const rawUrl = (req.url || '/').split('?')[0];

  // API endpoints for initial sync & HTTP fallback
  if (rawUrl === '/api/health') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' });
    res.end(JSON.stringify({ ok: true, onlineCount: wss.clients.size, allgptConfigured: isGeminiConfigured() }));
    return;
  }

  if (rawUrl === '/api/allgpt' && req.method === 'POST') {
    handleAllGptRequest(req, res);
    return;
  }

  if (rawUrl === '/api/world/state' && req.method === 'GET') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(JSON.stringify(getWorldSnapshot(wss.clients.size)));
    return;
  }

  if (rawUrl.startsWith('/api/world/') && req.method === 'POST') {
    let body = '';
    let aborted = false;
    req.on('data', (chunk) => {
      if (aborted) return;
      body += chunk;
      if (body.length > 512_000) {
        aborted = true;
        res.writeHead(413, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(JSON.stringify({ error: 'Payload too large' }));
        req.destroy();
      }
    });
    req.on('end', () => {
      if (aborted) return;
      try {
        const payload = body ? JSON.parse(body) : {};
        if (rawUrl === '/api/world/sync-artist') handleArtistSync(payload);
        else if (rawUrl === '/api/world/remove-artist') handleArtistRemove(payload);
        else if (rawUrl === '/api/world/posts') handlePostCreate(payload);
        else if (rawUrl === '/api/world/posts/react') handlePostReact(payload);
        else if (rawUrl === '/api/world/posts/comment') handlePostComment(payload);
        else if (rawUrl === '/api/world/chat') handleChatSend(payload);
        else {
          res.writeHead(404, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ error: 'Not found' }));
          return;
        }
        res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
        res.end(JSON.stringify({ ok: true, onlineCount: wss.clients.size }));
      } catch (_) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'Invalid JSON' }));
      }
    });
    return;
  }

  // Static files
  let safePath = '/';
  try {
    safePath = decodeURIComponent(rawUrl);
  } catch (_) {
    res.writeHead(400);
    res.end('Bad Request');
    return;
  }
  if (safePath === '/') safePath = '/index.html';
  const resolved = path.resolve(ROOT_DIR, '.' + safePath);
  if (resolved !== ROOT_DIR && !resolved.startsWith(ROOT_DIR + path.sep)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }

  let targetFile = resolved;
  const publicRoot = path.join(ROOT_DIR, 'public');
  if (!fs.existsSync(targetFile) || fs.statSync(targetFile).isDirectory()) {
    // Also check public/ fallback (e.g. /assets/aistudio/...)
    const publicFallback = path.resolve(publicRoot, '.' + safePath);
    if ((publicFallback === publicRoot || publicFallback.startsWith(publicRoot + path.sep)) && fs.existsSync(publicFallback) && !fs.statSync(publicFallback).isDirectory()) {
      targetFile = publicFallback;
    } else if (safePath !== '/index.html' && !path.extname(safePath)) {
      targetFile = path.join(ROOT_DIR, 'index.html');
    } else {
      res.writeHead(404);
      res.end('Not Found');
      return;
    }
  }

  const ext = path.extname(targetFile).toLowerCase();
  const mime = MIME_TYPES[ext] || 'application/octet-stream';
  const isStaticAsset = safePath.startsWith('/assets/') && ['.png', '.jpg', '.jpeg', '.webp', '.svg', '.ico', '.js', '.mjs'].includes(ext);
  res.writeHead(200, {
    'Content-Type': mime,
    'X-Content-Type-Options': 'nosniff',
    'Cache-Control': isStaticAsset ? 'public, max-age=604800, stale-while-revalidate=86400' : 'no-store, no-cache, must-revalidate',
  });
  fs.createReadStream(targetFile).pipe(res);
});

const wss = new WebSocketServer({ server, path: '/ws' });

function broadcastWs(type: string, payload: unknown, exclude?: WebSocket): void {
  const encoded = JSON.stringify({ type, payload, ts: Date.now() });
  wss.clients.forEach((client) => {
    if (client !== exclude && client.readyState === WebSocket.OPEN) {
      client.send(encoded);
    }
  });
}

function handleArtistSync(payload: { artist?: PlayerArtistSnapshot } | PlayerArtistSnapshot, sender?: WebSocket): void {
  const artist = (payload && 'artist' in payload && payload.artist ? payload.artist : payload) as PlayerArtistSnapshot;
  if (!artist || typeof artist.playerId !== 'string' || !artist.playerId) return;
  worldState.artists[artist.playerId] = {
    playerId: artist.playerId,
    stageName: String(artist.stageName || 'Artiste').slice(0, 40),
    genre: artist.genre,
    avatarUrl: artist.avatarUrl,
    bio: artist.bio,
    monthlyListeners: Number(artist.monthlyListeners || 0),
    fans: Number(artist.fans || 0),
    totalStreams: Number(artist.totalStreams || 0),
    fame: Number(artist.fame || 0),
    reputation: Number(artist.reputation || 50),
    concertsPlayed: Number(artist.concertsPlayed || 0),
    topSong: artist.topSong || null,
    songs: Array.isArray(artist.songs) ? artist.songs.slice(0, 5) : [],
    updatedAt: Date.now(),
  };
  schedulePersist();
  broadcastWs('artist:synced', { artist: worldState.artists[artist.playerId], onlineCount: wss.clients.size }, sender);
}

function handleArtistRemove(payload: { playerId?: string }, sender?: WebSocket): void {
  const playerId = payload && payload.playerId;
  if (!playerId || !worldState.artists[playerId]) return;
  delete worldState.artists[playerId];
  schedulePersist();
  broadcastWs('artist:removed', { playerId, onlineCount: wss.clients.size }, sender);
}

function handlePostCreate(payload: { post?: SocialPost } | SocialPost, sender?: WebSocket): void {
  const post = (payload && 'post' in payload && payload.post ? payload.post : payload) as SocialPost;
  if (!post || typeof post.id !== 'string' || typeof post.platform !== 'string') return;
  if (worldState.feed.some((x) => x.id === post.id)) return;
  const normalized: SocialPost = Object.assign({}, post, {
    isWorldPost: true,
    likes: Number(post.likes || 0),
    reposts: Number(post.reposts || 0),
    views: Number(post.views || 0),
    comments: Array.isArray(post.comments) ? post.comments : [],
    createdAt: Number(post.createdAt || Date.now()),
  });
  worldState.feed.unshift(normalized);
  worldState.feed = worldState.feed.slice(0, 140);
  schedulePersist();
  broadcastWs('post:created', { post: normalized }, sender);
}

function handlePostReact(payload: { postId?: string; field?: string; delta?: number }, sender?: WebSocket): void {
  if (!payload || !payload.postId || !payload.field) return;
  const post = worldState.feed.find((x) => x.id === payload.postId);
  if (!post) return;
  if (payload.field === 'likes' || payload.field === 'reposts' || payload.field === 'views') {
    post[payload.field] = Math.max(0, Number(post[payload.field] || 0) + Number(payload.delta || 0));
    schedulePersist();
    broadcastWs('post:updated', { postId: post.id, field: payload.field, value: post[payload.field] }, sender);
  }
}

function handlePostComment(payload: { postId?: string; comment?: SocialComment }, sender?: WebSocket): void {
  if (!payload || !payload.postId || !payload.comment || !payload.comment.id) return;
  const post = worldState.feed.find((x) => x.id === payload.postId);
  if (!post) return;
  if (!Array.isArray(post.comments)) post.comments = [];
  if (!post.comments.some((c) => c.id === payload.comment!.id)) {
    post.comments.push(payload.comment);
    schedulePersist();
    broadcastWs('post:commented', { postId: post.id, comment: payload.comment }, sender);
  }
}

function handleChatSend(payload: { roomId?: string; message?: ChatMessage }, sender?: WebSocket): void {
  const roomId = payload && typeof payload.roomId === 'string' ? payload.roomId.trim() : '';
  const msg = payload && payload.message;
  if (!roomId || !msg || !msg.id || typeof msg.text !== 'string' || !msg.text.trim()) return;
  if (!Array.isArray(worldState.chatRooms[roomId])) {
    worldState.chatRooms[roomId] = [];
  }
  const room = worldState.chatRooms[roomId];
  if (room.some((m) => m.id === msg.id)) return;
  const cleanMsg: ChatMessage = {
    id: msg.id,
    sender: msg.sender || 'player',
    playerId: msg.playerId,
    senderName: String(msg.senderName || 'Artiste').slice(0, 40),
    text: String(msg.text).trim().slice(0, 400),
    timeLabel: msg.timeLabel || '',
    ts: Number(msg.ts || Date.now()),
  };
  room.push(cleanMsg);
  worldState.chatRooms[roomId] = room.slice(-100);
  schedulePersist();
  broadcastWs('chat:message', { roomId, message: cleanMsg }, sender);
}

wss.on('connection', (ws: WebSocket) => {
  ws.send(JSON.stringify({ type: 'world:init', payload: getWorldSnapshot(wss.clients.size), ts: Date.now() }));
  broadcastWs('presence:update', { onlineCount: wss.clients.size }, ws);

  ws.on('message', (rawData) => {
    try {
      const msg = JSON.parse(String(rawData || '{}'));
      if (!msg || !msg.type) return;
      if (msg.type === 'artist:sync') handleArtistSync(msg.payload, ws);
      else if (msg.type === 'artist:remove') handleArtistRemove(msg.payload, ws);
      else if (msg.type === 'post:create') handlePostCreate(msg.payload, ws);
      else if (msg.type === 'post:react') handlePostReact(msg.payload, ws);
      else if (msg.type === 'post:comment') handlePostComment(msg.payload, ws);
      else if (msg.type === 'chat:send') handleChatSend(msg.payload, ws);
      else if (msg.type === 'ping') ws.send(JSON.stringify({ type: 'pong', ts: Date.now() }));
    } catch (_) {}
  });

  ws.on('close', () => {
    broadcastWs('presence:update', { onlineCount: wss.clients.size });
  });
});

const ALLGPT_RATE_WINDOW_MS = 60_000;
const ALLGPT_RATE_MAX = 18;
const allGptHits = new Map<string, number[]>();

function isGeminiConfigured(): boolean {
  const key = (process.env.GEMINI_API_KEY || '').trim();
  return key.length >= 12 && key !== 'MY_GEMINI_API_KEY';
}

function checkAllGptRateLimit(ip: string): boolean {
  const now = Date.now();
  const prev = allGptHits.get(ip) || [];
  const fresh = prev.filter((ts) => now - ts < ALLGPT_RATE_WINDOW_MS);
  if (fresh.length >= ALLGPT_RATE_MAX) {
    allGptHits.set(ip, fresh);
    return false;
  }
  fresh.push(now);
  allGptHits.set(ip, fresh);
  if (allGptHits.size > 500) {
    for (const [k, list] of allGptHits.entries()) {
      const alive = list.filter((ts) => now - ts < ALLGPT_RATE_WINDOW_MS);
      if (alive.length === 0) allGptHits.delete(k);
      else allGptHits.set(k, alive);
    }
  }
  return true;
}

function sendJson(res: http.ServerResponse, status: number, payload: unknown): void {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(JSON.stringify(payload));
}

function sanitizeAllGptContext(raw: unknown): Record<string, string | number | boolean> {
  if (!raw || typeof raw !== 'object') return {};
  const src = raw as Record<string, unknown>;
  const out: Record<string, string | number | boolean> = {};
  const strKeys = [
    'stageName', 'genre', 'labelName', 'dnaSignature', 'activeTour', 'lastTour',
    'topSong', 'lastSingle', 'topAlbum', 'phase', 'topTerritory', 'marketTrend',
    'reputationTop', 'recentEvent', 'awardsSummary', 'dealsSummary', 'radioSummary', 'chartSummary',
  ];
  const numKeys = [
    'cash', 'fans', 'monthlyListeners', 'totalStreams', 'fame', 'reputation',
    'catalogCount', 'releasedCount', 'vaultCount', 'weeksActive', 'profitNet',
    'totalRevenue', 'totalExpenses', 'catalogValue', 'netWorth', 'brandValue',
    'legacyScore', 'activeDeals', 'awardsCount', 'airplayScore', 'bestChartRank',
  ];
  for (const k of strKeys) {
    if (typeof src[k] === 'string') out[k] = src[k].trim().slice(0, 220);
  }
  for (const k of numKeys) {
    const n = Number(src[k]);
    if (Number.isFinite(n)) out[k] = Math.round(n);
  }
  return out;
}

const ALLGPT_MODULE_PROMPTS: Record<string, string> = {
  music: 'Tu es All GPT — Music Assistant expert dans le jeu de simulation musicale All Starz. Conseille le joueur sur les sorties musicales, la qualité, les albums/singles, Alltify, AllCharts et AllRadio. Utilise une mise en forme Markdown claire (titres ###, listes, tableau si utile). Appuie-toi uniquement sur les données fournies.',
  career: 'Tu es All GPT — Career Assistant senior dans All Starz. Analyse la progression globale, la réputation, la stratégie long terme, les nominations AllAwards et les opportunités de carrière. Structure en Markdown (Diagnostic, Risques, Plan d’action 3 points). Cite les vrais chiffres sans inventer.',
  business: 'Tu es All GPT — Business Assistant financier et contractuel dans All Starz. Analyse la trésorerie, les revenus, dépenses, fortune nette All Forbes, contrats AllDeals, droits musicaux et valeur commerciale Starz Brands. Utilise des tableaux ou listes chiffrées Markdown. Ne confonds jamais chiffre d’affaires, revenus et patrimoine.',
  marketing: 'Tu es All GPT — Marketing Assistant dans All Starz. Conçois des campagnes promotionnelles concrètes (AllTok, AllGram, AllX, Snap Starz, AllRadio, AllPress), du positionnement artistique et des stratégies de lancement avec un plan actionnable en Markdown.',
  industry: 'Tu es All GPT — Industry Assistant dans All Starz. Décrypte les labels, entreprises, collaborations, réseaux AllIndustry, tendances de genres, expansion internationale et relations professionnelles. Réponds avec un ton éditorial professionnel en Markdown.',
};

const ALLGPT_LANG_LABELS: Record<string, string> = {
  en: 'English',
  fr: 'French (Français)',
  es: 'Spanish (Español)',
  pt: 'European Portuguese (Português)',
  'pt-BR': 'Brazilian Portuguese (Português do Brasil)',
  de: 'German (Deutsch)',
  it: 'Italian (Italiano)',
  ja: 'Japanese (日本語)',
  ko: 'Korean (한국어)',
  'zh-CN': 'Simplified Chinese (简体中文)',
};

function handleAllGptRequest(req: http.IncomingMessage, res: http.ServerResponse): void {
  const clientIp = String((req.headers['x-forwarded-for'] || req.socket.remoteAddress || 'local')).split(',')[0].trim();
  if (!checkAllGptRateLimit(clientIp)) {
    sendJson(res, 429, { ok: false, code: 'RATE_LIMIT', error: 'Trop de requêtes All GPT. Patiente quelques secondes.' });
    return;
  }

  let body = '';
  let aborted = false;
  req.on('data', (chunk) => {
    body += chunk;
    if (body.length > 48_000) {
      aborted = true;
      sendJson(res, 413, { ok: false, code: 'PAYLOAD_TOO_LARGE', error: 'Requête trop volumineuse.' });
      req.destroy();
    }
  });
  req.on('end', async () => {
    if (aborted) return;
    let payload: Record<string, unknown>;
    try {
      payload = body ? JSON.parse(body) : {};
    } catch (_) {
      sendJson(res, 400, { ok: false, code: 'INVALID_JSON', error: 'Format JSON invalide.' });
      return;
    }

    const rawModule = typeof payload.module === 'string' ? payload.module : 'career';
    const moduleKey = ALLGPT_MODULE_PROMPTS[rawModule] ? rawModule : 'career';
    const question = typeof payload.question === 'string' ? payload.question.trim().slice(0, 1500) : '';
    if (!question) {
      sendJson(res, 400, { ok: false, code: 'EMPTY_QUESTION', error: 'Saisis une question pour All GPT.' });
      return;
    }

    if (!isGeminiConfigured()) {
      sendJson(res, 503, {
        ok: false,
        code: 'NO_API_KEY',
        error: 'L’API IA serveur n’est pas configurée (variable GEMINI_API_KEY manquante dans les secrets serveur). Aucune réponse simulée n’est présentée comme de l’IA.',
      });
      return;
    }

    const includeCtx = payload.useContext !== false;
    const ctx = includeCtx ? sanitizeAllGptContext(payload.context) : {};
    const rawHistory = Array.isArray(payload.history) ? payload.history.slice(-12) : [];
    const transcript = rawHistory
      .filter((t): t is { role?: unknown; text?: unknown } => !!t && typeof t === 'object')
      .map((t) => {
        const roleLabel = t.role === 'model' ? 'Assistant' : 'Utilisateur';
        const txt = typeof t.text === 'string' ? t.text.trim().slice(0, 900) : '';
        return txt ? `${roleLabel}: ${txt}` : '';
      })
      .filter(Boolean)
      .join('\n');

    const promptInput = [
      includeCtx ? 'Données réelles autorisées du joueur (JSON) :\n' + JSON.stringify(ctx) : 'Mode sans accès au contexte personnel du joueur.',
      transcript ? `\nHistorique récent :\n${transcript}` : '',
      `\nQuestion de l’utilisateur :\n${question}`,
    ].filter(Boolean).join('\n');

    const rawLang = typeof payload.lang === 'string' ? payload.lang.trim() : 'fr';
    const safeLang = Object.prototype.hasOwnProperty.call(ALLGPT_LANG_LABELS, rawLang) ? rawLang : 'en';
    const langInstruction = `\n\nIMPORTANT LANGUAGE REQUIREMENT: Always write your entire response in ${ALLGPT_LANG_LABELS[safeLang]} (${safeLang}). Keep proper app names (All Starz, Alltify, AllCharts, AllDeals, AllRadio, AllAwards, AllIndustry, Starz Brands, All Forbes, iGoogle, Snap Starz, All GPT) unchanged.`;

    try {
      const ai = new GoogleGenAI({
        apiKey: process.env.GEMINI_API_KEY,
        httpOptions: { headers: { 'User-Agent': 'aistudio-build' } },
      });
      const interaction = await Promise.race([
        ai.interactions.create({
          model: 'gemini-helium',
          system_instruction: ALLGPT_MODULE_PROMPTS[moduleKey] + langInstruction,
          input: promptInput,
          store: false,
        }),
        new Promise<never>((_, reject) => setTimeout(() => reject(new Error('TIMEOUT')), 22_000)),
      ]);
      const reply = (interaction && typeof interaction.output_text === 'string' ? interaction.output_text : '').trim();
      if (!reply) {
        sendJson(res, 502, { ok: false, code: 'EMPTY_REPLY', error: 'Réponse IA vide.' });
        return;
      }
      sendJson(res, 200, { ok: true, mode: 'gemini', model: 'gemini-helium', reply: reply.slice(0, 4000) });
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Erreur';
      if (msg === 'TIMEOUT') {
        sendJson(res, 504, { ok: false, code: 'TIMEOUT', error: 'Délai dépassé auprès du service IA.' });
        return;
      }
      console.error('[AllGPT] Upstream error:', msg);
      sendJson(res, 502, { ok: false, code: 'UPSTREAM_ERROR', error: 'Service IA momentanément indisponible.' });
    }
  });
}

server.listen(PORT, '0.0.0.0', () => {
  console.log(`ALL STARZ Multiplayer HTTP + WebSocket server listening on http://0.0.0.0:${PORT}`);
});
