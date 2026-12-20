(function (global) {
  'use strict';

  function AD() { return global.StarzAppsData; }
  function E() { return global.StarzEmpireEngine; }
  function num(v, f) { var n = Number(v); return isFinite(n) ? n : (f || 0); }
  function uid(p) { return p + '_' + Date.now() + '_' + Math.floor(Math.random() * 9999); }

  var liveStream = null;
  var mediaRecorder = null;
  var recChunks = [];
  var recTimer = null;
  var recSeconds = 0;

  var editorState = {
    active: false,
    mediaType: 'image', // image | video
    mediaUrl: '',
    filter: 'none',
    caption: '',
    captionColor: '#ffffff',
    captionSize: 22,
    stickers: [],
    duration: 5,
    drawMode: false,
    isPublic: true,
  };

  function ensureSnapState(state) {
    var emp = E().ensureEmpireState(state);
    if (!emp.snap || typeof emp.snap !== 'object') emp.snap = {};
    if (!Array.isArray(emp.snap.stories)) emp.snap.stories = [];
    if (!Array.isArray(emp.snap.messages)) emp.snap.messages = [];
    if (!Array.isArray(emp.snap.friends)) emp.snap.friends = ['Kaelen', 'Naya', 'Solana', 'Devon Brooks'];
    // Prune expired 24h stories cleanly
    var now = Date.now();
    emp.snap.stories = emp.snap.stories.filter(function (s) {
      if (!s) return false;
      if (s.expiresAt && s.expiresAt < now) return false;
      return true;
    });
    return emp.snap;
  }

  function stopCamera() {
    if (recTimer) { clearInterval(recTimer); recTimer = null; }
    if (mediaRecorder && mediaRecorder.state === 'recording') {
      try { mediaRecorder.stop(); } catch (e) {}
    }
    mediaRecorder = null;
    if (liveStream && typeof liveStream.getTracks === 'function') {
      liveStream.getTracks().forEach(function (t) { try { t.stop(); } catch (e) {} });
    }
    liveStream = null;
  }

  function startCamera(facing, ui, bridge, withAudio) {
    stopCamera();
    if (typeof navigator === 'undefined' || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      ui.snapCamError = 'Caméra indisponible sur cet appareil / navigateur. Utilise l’import depuis la galerie.';
      bridge.renderApp();
      return;
    }
    ui.snapCamLoading = true;
    ui.snapCamError = '';
    bridge.renderApp();

    var constraints = {
      video: { facingMode: facing === 'environment' ? { ideal: 'environment' } : 'user', width: { ideal: 1080 }, height: { ideal: 1920 } },
      audio: !!withAudio,
    };
    navigator.mediaDevices.getUserMedia(constraints).then(function (stream) {
      liveStream = stream;
      ui.snapCamLoading = false;
      ui.snapCamActive = true;
      ui.snapCamError = '';
      ui.snapFacing = facing;
      // Attach to video element if mounted
      var attach = function () {
        var vid = typeof document !== 'undefined' ? document.getElementById('snap-live-video') : null;
        if (vid) {
          vid.srcObject = stream;
          if (typeof vid.play === 'function') vid.play().catch(function () {});
        }
      };
      bridge.renderApp();
      setTimeout(attach, 40);
    }).catch(function (err) {
      ui.snapCamLoading = false;
      ui.snapCamActive = false;
      var msg = (err && err.name === 'NotAllowedError')
        ? 'Permission caméra refusée. Autorise l’accès dans les réglages Android ou importe depuis la galerie.'
        : 'Impossible d’ouvrir la caméra (' + ((err && err.message) || 'erreur matérielle') + ').';
      ui.snapCamError = msg;
      bridge.renderApp();
    });
  }

  function capturePhoto(ui, bridge) {
    var vid = typeof document !== 'undefined' ? document.getElementById('snap-live-video') : null;
    if (!vid || !liveStream || !vid.videoWidth) {
      bridge.showToast('Active d’abord la caméra ou importe une photo.', 'warn');
      return;
    }
    var canvas = document.createElement('canvas');
    var w = Math.min(720, vid.videoWidth);
    var h = Math.round(w * (vid.videoHeight / vid.videoWidth));
    canvas.width = w;
    canvas.height = h;
    var ctx = canvas.getContext('2d');
    if (ui.snapFacing === 'user') {
      ctx.translate(w, 0);
      ctx.scale(-1, 1);
    }
    ctx.drawImage(vid, 0, 0, w, h);
    editorState.active = true;
    editorState.mediaType = 'image';
    editorState.mediaUrl = canvas.toDataURL('image/jpeg', 0.86);
    editorState.filter = 'none';
    editorState.caption = '';
    editorState.stickers = [];
    editorState.drawMode = false;
    stopCamera();
    ui.snapCamActive = false;
    bridge.renderApp();
  }

  function toggleVideoRecord(ui, bridge) {
    if (!liveStream) {
      bridge.showToast('Active d’abord la caméra.', 'warn');
      return;
    }
    if (mediaRecorder && mediaRecorder.state === 'recording') {
      mediaRecorder.stop();
      return;
    }
    if (typeof MediaRecorder === 'undefined') {
      bridge.showToast('Enregistrement vidéo non supporté sur cette WebView.', 'warn');
      return;
    }
    recChunks = [];
    recSeconds = 0;
    try {
      mediaRecorder = new MediaRecorder(liveStream);
    } catch (e) {
      bridge.showToast('Impossible de démarrer la capture vidéo.', 'warn');
      return;
    }
    mediaRecorder.ondataavailable = function (ev) { if (ev.data && ev.data.size > 0) recChunks.push(ev.data); };
    mediaRecorder.onstop = function () {
      if (recTimer) { clearInterval(recTimer); recTimer = null; }
      ui.snapRecording = false;
      var blob = new Blob(recChunks, { type: 'video/webm' });
      var url = URL.createObjectURL(blob);
      editorState.active = true;
      editorState.mediaType = 'video';
      editorState.mediaUrl = url;
      editorState.filter = 'none';
      editorState.caption = '';
      editorState.stickers = [];
      stopCamera();
      ui.snapCamActive = false;
      bridge.renderApp();
    };
    mediaRecorder.start();
    ui.snapRecording = true;
    recTimer = setInterval(function () {
      recSeconds += 1;
      var badge = typeof document !== 'undefined' ? document.getElementById('snap-rec-time') : null;
      if (badge) badge.textContent = '● ' + recSeconds + 's';
      if (recSeconds >= 15 && mediaRecorder && mediaRecorder.state === 'recording') mediaRecorder.stop();
    }, 1000);
    bridge.renderApp();
  }

  function toggleTorch(bridge) {
    if (!liveStream) return;
    var track = liveStream.getVideoTracks()[0];
    if (!track || typeof track.getCapabilities !== 'function') {
      bridge.showToast('Flash non disponible sur ce capteur.', 'warn');
      return;
    }
    var caps = track.getCapabilities();
    if (!caps || !caps.torch) {
      bridge.showToast('Flash non supporté sur cette caméra.', 'warn');
      return;
    }
    var settings = track.getSettings ? track.getSettings() : {};
    track.applyConstraints({ advanced: [{ torch: !settings.torch }] }).catch(function () {
      bridge.showToast('Impossible d’activer le flash.', 'warn');
    });
  }

  function bindDrawCanvas() {
    var canvas = typeof document !== 'undefined' ? document.getElementById('snap-draw-canvas') : null;
    if (!canvas || canvas.dataset.bound) return;
    canvas.dataset.bound = '1';
    var ctx = canvas.getContext('2d');
    var drawing = false;
    var pos = function (e) {
      var r = canvas.getBoundingClientRect();
      var pt = e.touches && e.touches[0] ? e.touches[0] : e;
      return { x: (pt.clientX - r.left) * (canvas.width / r.width), y: (pt.clientY - r.top) * (canvas.height / r.height) };
    };
    var start = function (e) { if (!editorState.drawMode) return; drawing = true; var p = pos(e); ctx.beginPath(); ctx.moveTo(p.x, p.y); e.preventDefault(); };
    var move = function (e) { if (!drawing || !editorState.drawMode) return; var p = pos(e); ctx.strokeStyle = '#fffc00'; ctx.lineWidth = 6; ctx.lineCap = 'round'; ctx.lineTo(p.x, p.y); ctx.stroke(); e.preventDefault(); };
    var end = function () { drawing = false; };
    canvas.addEventListener('pointerdown', start);
    canvas.addEventListener('pointermove', move);
    canvas.addEventListener('pointerup', end);
    canvas.addEventListener('pointercancel', end);
  }

  function renderEditor(bridge, state) {
    var esc = bridge.escapeHtml;
    var flt = AD().SNAP_FILTERS.find(function (f) { return f.id === editorState.filter; }) || AD().SNAP_FILTERS[0];
    setTimeout(bindDrawCanvas, 30);
    return [
      '<div class="app-snapstarz is-editor">',
      '  <div class="snap-ed-stage">',
      (editorState.mediaType === 'video'
        ? '<video src="' + esc(editorState.mediaUrl) + '" class="snap-ed-media" style="filter:' + flt.css + '" autoplay loop muted playsinline></video>'
        : '<img src="' + esc(editorState.mediaUrl) + '" alt="Snap" class="snap-ed-media" style="filter:' + flt.css + '" />'),
      '    <canvas id="snap-draw-canvas" width="540" height="960" class="snap-draw-layer ' + (editorState.drawMode ? 'active' : '') + '"></canvas>',
      (editorState.caption ? '<div class="snap-ed-caption" style="color:' + esc(editorState.captionColor) + ';font-size:' + editorState.captionSize + 'px">' + esc(editorState.caption) + '</div>' : ''),
      (editorState.stickers.length ? '<div class="snap-ed-stickers">' + editorState.stickers.map(function (st) { return '<span>' + esc(st) + '</span>'; }).join('') + '</div>' : ''),
      '    <button type="button" class="snap-ed-close" data-action="snap-ed-cancel" aria-label="Annuler">✕</button>',
      '    <div class="snap-ed-tools">',
      '      <button type="button" class="' + (editorState.drawMode ? 'active' : '') + '" data-action="snap-ed-draw" title="Dessiner">✎</button>',
      '      <button type="button" data-action="snap-ed-clear-draw" title="Effacer dessin">⌫</button>',
      '    </div>',
      '  </div>',
      '  <div class="snap-ed-controls">',
      '    <div class="snap-flt-row">' + AD().SNAP_FILTERS.map(function (f) {
        return '<button type="button" class="' + (editorState.filter === f.id ? 'active' : '') + '" data-action="snap-ed-flt" data-f="' + f.id + '">' + f.label + '</button>';
      }).join('') + '</div>',
      '    <div class="snap-stk-row">' + AD().SNAP_STICKERS.map(function (s) {
        return '<button type="button" data-action="snap-ed-stk" data-s="' + s + '">' + s + '</button>';
      }).join('') + '</div>',
      '    <form id="snap-ed-publish-form" class="snap-ed-form">',
      '      <input name="caption" class="snap-inp" placeholder="Ajouter une légende…" value="' + esc(editorState.caption) + '" />',
      '      <div class="snap-ed-meta-row">',
      '        <select name="duration" class="snap-dur"><option value="3" ' + (editorState.duration === 3 ? 'selected' : '') + '>3s</option><option value="5" ' + (editorState.duration === 5 ? 'selected' : '') + '>5s</option><option value="10" ' + (editorState.duration === 10 ? 'selected' : '') + '>10s</option><option value="0">∞</option></select>',
      '        <label class="snap-pub-chk"><input type="checkbox" name="isPublic" ' + (editorState.isPublic ? 'checked' : '') + ' /> Story publique 24h</label>',
      '      </div>',
      '      <div class="snap-ed-send-row">',
      '        <button type="submit" class="snap-btn-story" data-dest="story">Publier Story 24h</button>',
      '        <button type="button" class="snap-btn-send" data-action="snap-ed-send-dm">Envoyer aux amis →</button>',
      '      </div>',
      '    </form>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderStoryViewer(bridge, snap, storyId) {
    var esc = bridge.escapeHtml;
    var idx = snap.stories.findIndex(function (s) { return s.id === storyId; });
    if (idx === -1) return '';
    var st = snap.stories[idx];
    return [
      '<div class="snap-viewer">',
      '  <div class="snap-viewer-bars">' + snap.stories.slice(0, 6).map(function (s, i) {
        return '<div class="snap-v-bar"><span style="width:' + (i <= idx ? '100%' : '0%') + '"></span></div>';
      }).join('') + '</div>',
      '  <header class="snap-viewer-head"><div><strong>' + esc(st.author) + '</strong><span>' + (st.isPublic ? 'Story publique' : 'Ami') + ' · ' + bridge.formatCompactNumber(st.views || 1) + ' vues</span></div><div>' + (st.isPlayer ? '<button type="button" data-action="snap-del-story" data-id="' + esc(st.id) + '">🗑</button>' : '') + '<button type="button" data-action="snap-close-viewer">✕</button></div></header>',
      '  <div class="snap-viewer-body">',
      (st.mediaUrl && st.mediaType === 'video' ? '<video src="' + esc(st.mediaUrl) + '" autoplay loop muted playsinline class="snap-v-media"></video>' : (st.mediaUrl ? '<img src="' + esc(st.mediaUrl) + '" alt="Story" class="snap-v-media" />' : '<div class="snap-v-card"><strong>' + esc(st.mood || 'SNAP') + '</strong><p>' + esc(st.caption || '') + '</p></div>')),
      (st.mediaUrl && st.caption ? '<div class="snap-v-cap">' + esc(st.caption) + '</div>' : ''),
      '    <button type="button" class="snap-tap prev" data-action="snap-view-step" data-idx="' + Math.max(0, idx - 1) + '" aria-label="Précédent"></button>',
      '    <button type="button" class="snap-tap next" data-action="snap-view-step" data-idx="' + Math.min(snap.stories.length - 1, idx + 1) + '" aria-label="Suivant"></button>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderSnapStarz(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var snap = ensureSnapState(state);
    var tab = ui.snapTab || 'camera'; // DEFAULT: CAMERA-FIRST!

    if (editorState.active) return renderEditor(bridge, state);
    if (ui.snapViewingId) return renderStoryViewer(bridge, snap, ui.snapViewingId);

    var body = '';
    if (tab === 'chat') {
      body = [
        '<div class="snap-pane">',
        '  <h2 class="snap-h2">Discussions éphémères</h2>',
        '  <form id="snap-msg-form" class="snap-compose"><input name="text" class="snap-inp" placeholder="Envoyer un message à Kaelen…" required /><select name="mode" class="snap-mode-sel"><option value="once">Vue unique</option><option value="saved">Conservé</option></select><button type="submit" class="snap-shutter-sm">Envoyer</button></form>',
        '  <div class="snap-list">' + snap.messages.map(function (m) {
          return '<div class="snap-msg"><div class="snap-msg-top"><strong>' + esc(m.from) + '</strong><span>' + esc(m.mode === 'once' ? 'Vue unique' : 'Conservé') + '</span></div><p>' + esc(m.text) + '</p></div>';
        }).join('') + '</div>',
        '</div>',
      ].join('');
    } else if (tab === 'stories') {
      body = [
        '<div class="snap-pane">',
        '  <h2 class="snap-h2">Stories 24h</h2>',
        '  <div class="snap-story-strip">' + snap.stories.map(function (s) {
          return '<button type="button" class="snap-story-card ' + (s.isPlayer ? 'is-me' : '') + '" data-action="snap-open-viewer" data-id="' + esc(s.id) + '"><div class="snap-ring">' + esc((s.author || 'A').slice(0, 2).toUpperCase()) + '</div><strong>' + esc(s.author) + '</strong><small>' + bridge.formatCompactNumber(s.views || 0) + ' vues</small></button>';
        }).join('') + '</div>',
        '  <h2 class="snap-h2">Découvrir</h2>',
        '  <div class="snap-discover-grid">' + AD().SNAP_DISCOVER.map(function (d) {
          return '<article class="snap-disc-card" style="background:linear-gradient(160deg,' + d.color + ',#09090b)"><span>' + esc(d.tag) + '</span><h3>' + esc(d.title) + '</h3><small>' + esc(d.channel) + ' · ' + d.views + ' vues</small></article>';
        }).join('') + '</div>',
        '</div>',
      ].join('');
    } else if (tab === 'profile') {
      var myStories = snap.stories.filter(function (s) { return s.isPlayer; });
      body = [
        '<div class="snap-pane">',
        '  <div class="snap-profile-hero"><div class="snap-prof-av">' + esc((state.artist.stageName || 'A').slice(0, 2).toUpperCase()) + '</div><h2>' + esc(state.artist.stageName || 'Artiste') + ' ✓</h2><p>@' + esc((state.artist.stageName || 'artiste').toLowerCase().replace(/[^a-z0-9]/g, '')) + ' · Espace Artiste</p></div>',
        '  <div class="snap-prof-stats"><div><strong class="mono">' + bridge.formatCompactNumber(state.artist.fans || 0) + '</strong><span>Abonnés</span></div><div><strong class="mono">' + snap.friends.length + '</strong><span>Amis</span></div><div><strong class="mono">' + myStories.length + '</strong><span>Stories 24h</span></div></div>',
        '  <div class="snap-note">Confidentialité : la caméra et le micro ne sont activés que lorsque tu appuies sur « Activer caméra ». Aucune image n’est envoyée sans ton clic de publication.</div>',
        '</div>',
      ].join('');
    } else {
      // REAL CAMERA-FIRST SCREEN
      var active = !!ui.snapCamActive && !!liveStream;
      body = [
        '<div class="snap-cam-screen">',
        (active ? '<video id="snap-live-video" class="snap-live-video ' + (ui.snapFacing === 'user' ? 'mirror' : '') + '" autoplay muted playsinline></video>' : '<div class="snap-cam-idle"><div class="snap-cam-glyph">◎</div><h2>Caméra Snap Starz</h2><p>Appuie ci-dessous pour activer la vraie caméra Android (avant / arrière, photo & vidéo) ou importe depuis ta galerie.</p><button type="button" class="snap-activate-btn" data-action="snap-cam-start" data-facing="' + esc(ui.snapFacing || 'user') + '">' + (ui.snapCamLoading ? 'Activation…' : 'Activer la caméra') + '</button></div>'),
        (ui.snapCamError ? '<div class="snap-cam-err">' + esc(ui.snapCamError) + '</div>' : ''),
        (active ? '<div class="snap-privacy-pill">● CAMÉRA ACTIVE</div>' : ''),
        (ui.snapRecording ? '<div class="snap-rec-pill" id="snap-rec-time">● 0s</div>' : ''),
        '  <div class="snap-cam-top-bar">',
        '    <button type="button" class="snap-round" data-action="snap-tab" data-tab="profile" aria-label="Profil">👤</button>',
        '    <div class="snap-cam-top-right">',
        '      <button type="button" class="snap-round" data-action="snap-cam-flip" aria-label="Changer caméra">↺</button>',
        '      <button type="button" class="snap-round" data-action="snap-cam-torch" aria-label="Flash">⚡</button>',
        '    </div>',
        '  </div>',
        '  <div class="snap-cam-bottom-bar">',
        '    <label class="snap-gallery-btn" aria-label="Galerie">▦<input type="file" id="snap-gallery-inp" accept="image/*,video/*" hidden /></label>',
        '    <button type="button" class="snap-shutter-ring ' + (ui.snapRecording ? 'rec' : '') + '" data-action="snap-capture-photo" aria-label="Prendre photo"></button>',
        '    <button type="button" class="snap-vid-btn ' + (ui.snapRecording ? 'rec' : '') + '" data-action="snap-capture-video" aria-label="Vidéo">' + (ui.snapRecording ? '■' : '●') + '</button>',
        '  </div>',
        '</div>',
      ].join('');
    }

    return [
      '<div class="app-snapstarz">',
      '  <main class="snap-main">' + body + '</main>',
      '  <nav class="snap-nav">',
      '    <button type="button" class="' + (tab === 'chat' ? 'active' : '') + '" data-action="snap-tab" data-tab="chat">Chat</button>',
      '    <button type="button" class="' + (tab === 'camera' ? 'active' : '') + '" data-action="snap-tab" data-tab="camera">Caméra</button>',
      '    <button type="button" class="' + (tab === 'stories' ? 'active' : '') + '" data-action="snap-tab" data-tab="stories">Stories</button>',
      '    <button type="button" class="' + (tab === 'profile' ? 'active' : '') + '" data-action="snap-tab" data-tab="profile">Profil</button>',
      '  </nav>',
      '</div>',
    ].join('');
  }

  function publishStory(caption, isPublic, state, bridge, ui) {
    var snap = ensureSnapState(state);
    var story = {
      id: uid('sn'),
      author: state.artist.stageName || 'Moi',
      caption: String(caption || '').trim().slice(0, 140),
      mood: 'Live',
      mediaType: editorState.mediaType,
      mediaUrl: editorState.mediaUrl.length < 300000 ? editorState.mediaUrl : '',
      isPublic: !!isPublic,
      views: Math.round(90 + num(state.artist.fans, 0) * 0.25),
      expiresAt: Date.now() + 24 * 3600 * 1000,
      isPlayer: true,
    };
    snap.stories.unshift(story);
    editorState.active = false;
    editorState.mediaUrl = '';
    ui.snapTab = 'stories';
    E().adjustReputation6(state, { mediatique: 1 });
    bridge.showToast(isPublic ? 'Story publique publiée (24h) !' : 'Story publiée pour tes amis.', 'ok');
    bridge.commit(false);
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action || action.indexOf('snap-') !== 0) return false;
    var snap = ensureSnapState(state);

    if (action === 'snap-tab') {
      var nt = target.getAttribute('data-tab') || 'camera';
      if (nt !== 'camera') { stopCamera(); ui.snapCamActive = false; }
      ui.snapTab = nt;
      ui.snapViewingId = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'snap-cam-start') { startCamera(target.getAttribute('data-facing') || ui.snapFacing || 'user', ui, bridge, false); return true; }
    if (action === 'snap-cam-flip') {
      var next = (ui.snapFacing === 'environment') ? 'user' : 'environment';
      ui.snapFacing = next;
      if (liveStream) startCamera(next, ui, bridge, false);
      else bridge.renderApp();
      return true;
    }
    if (action === 'snap-cam-torch') { toggleTorch(bridge); return true; }
    if (action === 'snap-capture-photo') { capturePhoto(ui, bridge); return true; }
    if (action === 'snap-capture-video') { toggleVideoRecord(ui, bridge); return true; }
    if (action === 'snap-ed-cancel') { editorState.active = false; editorState.mediaUrl = ''; bridge.renderApp(); return true; }
    if (action === 'snap-ed-flt') { editorState.filter = target.getAttribute('data-f') || 'none'; bridge.renderApp(); return true; }
    if (action === 'snap-ed-stk') { editorState.stickers.push(target.getAttribute('data-s') || '✨'); bridge.renderApp(); return true; }
    if (action === 'snap-ed-draw') { editorState.drawMode = !editorState.drawMode; bridge.renderApp(); return true; }
    if (action === 'snap-ed-clear-draw') {
      var cv = typeof document !== 'undefined' ? document.getElementById('snap-draw-canvas') : null;
      if (cv) cv.getContext('2d').clearRect(0, 0, cv.width, cv.height);
      return true;
    }
    if (action === 'snap-ed-send-dm') {
      snap.messages.unshift({ id: uid('sm'), from: state.artist.stageName || 'Moi', text: '📸 Snap envoyé' + (editorState.caption ? ' — ' + editorState.caption : ''), mode: 'once' });
      editorState.active = false;
      editorState.mediaUrl = '';
      ui.snapTab = 'chat';
      bridge.showToast('Snap envoyé en vue unique !', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'snap-open-viewer') {
      ui.snapViewingId = target.getAttribute('data-id');
      var st = snap.stories.find(function (s) { return s.id === ui.snapViewingId; });
      if (st) st.views = num(st.views, 0) + 1;
      bridge.renderApp();
      return true;
    }
    if (action === 'snap-close-viewer') { ui.snapViewingId = null; bridge.renderApp(); return true; }
    if (action === 'snap-view-step') {
      var s = snap.stories[num(target.getAttribute('data-idx'), 0)];
      if (s) ui.snapViewingId = s.id;
      bridge.renderApp();
      return true;
    }
    if (action === 'snap-del-story') {
      var id = target.getAttribute('data-id');
      snap.stories = snap.stories.filter(function (x) { return x.id !== id; });
      ui.snapViewingId = null;
      bridge.showToast('Story supprimée.', 'ok');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    if (!form || !form.id) return false;
    var fd = new FormData(form);
    if (form.id === 'snap-ed-publish-form') {
      editorState.caption = String(fd.get('caption') || '');
      editorState.duration = num(fd.get('duration'), 5);
      editorState.isPublic = !!fd.get('isPublic');
      publishStory(editorState.caption, editorState.isPublic, state, bridge, ui);
      return true;
    }
    if (form.id === 'snap-msg-form') {
      var snap = ensureSnapState(state);
      var txt = String(fd.get('text') || '').trim().slice(0, 220);
      if (txt) {
        snap.messages.unshift({ id: uid('sm'), from: state.artist.stageName || 'Moi', text: txt, mode: String(fd.get('mode') || 'once') });
        bridge.commit(false);
      }
      return true;
    }
    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (el && el.id === 'snap-gallery-inp' && el.files && el.files[0]) {
      var file = el.files[0];
      var isVid = (file.type || '').indexOf('video') === 0;
      if (typeof FileReader !== 'undefined') {
        var r = new FileReader();
        r.onload = function (ev) {
          editorState.active = true;
          editorState.mediaType = isVid ? 'video' : 'image';
          editorState.mediaUrl = String((ev.target && ev.target.result) || '');
          editorState.filter = 'none';
          editorState.stickers = [];
          editorState.caption = '';
          stopCamera();
          ui.snapCamActive = false;
          bridge.renderApp();
        };
        r.readAsDataURL(file);
      }
      return true;
    }
    return false;
  }

  global.StarzAppsSnap = {
    IDS: ['snapstarz'],
    render: function (id, b, s, u) { return id === 'snapstarz' ? renderSnapStarz(b, s, u) : null; },
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
    stopCamera: stopCamera,
  };
})(typeof window !== 'undefined' ? window : globalThis);
