import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { WebSocketServer, WebSocket } from 'ws';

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

function schedulePersist(): void {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    try {
      fs.mkdirSync(DATA_DIR, { recursive: true });
      fs.writeFileSync(DATA_FILE, JSON.stringify(worldState), 'utf8');
    } catch (err) {
      console.error('[AllStarz Multiplayer] Persist failed:', err);
    }
  }, 150);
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
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(JSON.stringify({ ok: true, onlineCount: wss.clients.size }));
    return;
  }

  if (rawUrl === '/api/world/state' && req.method === 'GET') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(JSON.stringify(getWorldSnapshot(wss.clients.size)));
    return;
  }

  if (rawUrl.startsWith('/api/world/') && req.method === 'POST') {
    let body = '';
    req.on('data', (chunk) => {
      body += chunk;
      if (body.length > 512_000) req.destroy();
    });
    req.on('end', () => {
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
  let safePath = decodeURIComponent(rawUrl);
  if (safePath === '/') safePath = '/index.html';
  const resolved = path.resolve(ROOT_DIR, '.' + safePath);
  if (!resolved.startsWith(ROOT_DIR)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }

  let targetFile = resolved;
  if (!fs.existsSync(targetFile) || fs.statSync(targetFile).isDirectory()) {
    // Also check public/ fallback (e.g. /assets/aistudio/...)
    const publicFallback = path.resolve(ROOT_DIR, 'public', '.' + safePath);
    if (publicFallback.startsWith(path.join(ROOT_DIR, 'public')) && fs.existsSync(publicFallback) && !fs.statSync(publicFallback).isDirectory()) {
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
  res.writeHead(200, {
    'Content-Type': mime,
    'Cache-Control': 'no-store, no-cache, must-revalidate',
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

server.listen(PORT, '0.0.0.0', () => {
  console.log(`ALL STARZ Multiplayer HTTP + WebSocket server listening on http://0.0.0.0:${PORT}`);
});
