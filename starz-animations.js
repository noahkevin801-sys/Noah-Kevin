/* ==========================================================================
 * ALL STARZ — Graphics Preferences, Audio Reactive Visualizer & Animations Lib
 * ES2019-compatible vanilla JS for Desktop & Android Capacitor WebView
 * ========================================================================== */
(function () {
  'use strict';

  var GFX_KEY = 'all_starz_graphics_v1';
  var DEFAULT_PREFS = {
    preset: 'balanced', // 'performance' | 'balanced' | 'ultra'
    animations: true,
    depthEffects: true,
    shadows: true,
    textureQuality: 'medium', // 'low' | 'medium' | 'high'
    enable3D: true,
    autoDowngraded: false,
  };

  function detectWeakGpuOrCpu() {
    try {
      var mem = Number(navigator.deviceMemory || 0);
      var cores = Number(navigator.hardwareConcurrency || 0);
      var ua = String(navigator.userAgent || '');
      var isAndroid = /Android/i.test(ua);
      if (mem > 0 && mem <= 3) return true;
      if (cores > 0 && cores <= 4 && isAndroid) return true;
    } catch (_) {}
    return false;
  }

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function loadPrefs() {
    var base = Object.assign({}, DEFAULT_PREFS);
    if (detectWeakGpuOrCpu()) {
      base.preset = 'performance';
      base.shadows = false;
      base.textureQuality = 'low';
      base.depthEffects = false;
    }
    try {
      var raw = localStorage.getItem(GFX_KEY);
      if (raw) {
        var parsed = JSON.parse(raw);
        if (parsed && typeof parsed === 'object') {
          if (parsed.preset === 'performance' || parsed.preset === 'balanced' || parsed.preset === 'ultra') {
            base.preset = parsed.preset;
          }
          if (typeof parsed.animations === 'boolean') base.animations = parsed.animations;
          if (typeof parsed.depthEffects === 'boolean') base.depthEffects = parsed.depthEffects;
          if (typeof parsed.shadows === 'boolean') base.shadows = parsed.shadows;
          if (parsed.textureQuality === 'low' || parsed.textureQuality === 'medium' || parsed.textureQuality === 'high') {
            base.textureQuality = parsed.textureQuality;
          }
          if (typeof parsed.enable3D === 'boolean') base.enable3D = parsed.enable3D;
          if (typeof parsed.autoDowngraded === 'boolean') base.autoDowngraded = parsed.autoDowngraded;
        }
      }
    } catch (_) {}
    return base;
  }

  var currentPrefs = loadPrefs();
  var prefListeners = [];

  function savePrefs() {
    try {
      localStorage.setItem(GFX_KEY, JSON.stringify(currentPrefs));
    } catch (_) {}
  }

  function applyPrefsToDom() {
    try {
      var root = document.documentElement;
      if (!root) return;
      root.classList.remove('gfx-preset-performance', 'gfx-preset-balanced', 'gfx-preset-ultra');
      root.classList.add('gfx-preset-' + currentPrefs.preset);
      root.classList.toggle('gfx-no-anim', !currentPrefs.animations);
      root.classList.toggle('gfx-no-depth', !currentPrefs.depthEffects);
      root.classList.toggle('gfx-no-3d', !currentPrefs.enable3D);
    } catch (_) {}
  }

  function notifyPrefsChange() {
    applyPrefsToDom();
    for (var i = 0; i < prefListeners.length; i++) {
      try {
        prefListeners[i](getPrefs());
      } catch (_) {}
    }
  }

  function getPrefs() {
    return Object.assign({}, currentPrefs);
  }

  function applyPreset(presetId) {
    if (presetId === 'performance') {
      currentPrefs.preset = 'performance';
      currentPrefs.animations = true;
      currentPrefs.depthEffects = false;
      currentPrefs.shadows = false;
      currentPrefs.textureQuality = 'low';
      currentPrefs.enable3D = true;
    } else if (presetId === 'ultra') {
      currentPrefs.preset = 'ultra';
      currentPrefs.animations = true;
      currentPrefs.depthEffects = true;
      currentPrefs.shadows = true;
      currentPrefs.textureQuality = 'high';
      currentPrefs.enable3D = true;
    } else {
      currentPrefs.preset = 'balanced';
      currentPrefs.animations = true;
      currentPrefs.depthEffects = true;
      currentPrefs.shadows = true;
      currentPrefs.textureQuality = 'medium';
      currentPrefs.enable3D = true;
    }
    currentPrefs.autoDowngraded = false;
    savePrefs();
    notifyPrefsChange();
    return getPrefs();
  }

  function updatePref(patch) {
    if (!patch || typeof patch !== 'object') return getPrefs();
    Object.keys(patch).forEach(function (k) {
      if (k in currentPrefs) currentPrefs[k] = patch[k];
    });
    savePrefs();
    notifyPrefsChange();
    return getPrefs();
  }

  function subscribePrefs(fn) {
    if (typeof fn === 'function') prefListeners.push(fn);
    return function () {
      prefListeners = prefListeners.filter(function (f) { return f !== fn; });
    };
  }

  applyPrefsToDom();

  window.StarzGraphicsPrefs = {
    get: getPrefs,
    applyPreset: applyPreset,
    update: updatePref,
    subscribe: subscribePrefs,
    getTextureSize: function () {
      if (currentPrefs.textureQuality === 'low') return 256;
      if (currentPrefs.textureQuality === 'high') return 1024;
      return 512;
    },
    getMaxDpr: function () {
      var dev = Math.max(1, Number(window.devicePixelRatio || 1));
      if (currentPrefs.preset === 'performance') return 1;
      if (currentPrefs.preset === 'balanced') return Math.min(dev, 1.5);
      return Math.min(dev, 2);
    },
    getMeshDetail: function () {
      if (currentPrefs.preset === 'performance') return 0.65;
      if (currentPrefs.preset === 'ultra') return 1.25;
      return 1;
    },
    getMaxActive3D: function () {
      if (!currentPrefs.enable3D) return 0;
      if (currentPrefs.preset === 'performance') return 1;
      if (currentPrefs.preset === 'ultra') return 2;
      return 2;
    },
  };

  /* ------------------------------------------------------------------------
   * Audio State Bridge & Spectrum Visualizer
   * ------------------------------------------------------------------------ */
  var audioState = {
    playing: false,
    mode: 'idle',
    genre: 'pop',
    tempoBpm: 112,
    seed: 0,
    startedAt: 0,
    elapsedSec: 0,
    energy: 0.4,
  };

  var genreBpmMap = {
    urban: 132,
    hiphop: 96,
    trap: 140,
    pop: 118,
    rnb: 88,
    electro: 126,
    afro: 110,
    rock: 124,
  };

  function updateAudioBridge(info) {
    if (!info || typeof info !== 'object') return;
    if (typeof info.playing === 'boolean') audioState.playing = info.playing;
    if (typeof info.mode === 'string') audioState.mode = info.mode;
    if (typeof info.genre === 'string') {
      audioState.genre = info.genre;
      audioState.tempoBpm = genreBpmMap[info.genre] || 114;
    }
    if (typeof info.seed === 'number') audioState.seed = info.seed;
    if (typeof info.elapsedSec === 'number') audioState.elapsedSec = info.elapsedSec;
    audioState.startedAt = performance.now();
  }

  function sampleAudioSpectrum(barCount, timeMs) {
    var count = barCount || 20;
    var out = new Array(count);
    var t = (timeMs || performance.now()) * 0.001;
    var bps = (audioState.tempoBpm || 112) / 60;
    var beatPhase = (t * bps) % 1;
    var kick = Math.pow(Math.max(0, 1 - beatPhase * 2.4), 2.2);
    var activeAmp = audioState.playing ? 1.0 : 0.16;

    for (var i = 0; i < count; i++) {
      var norm = i / Math.max(1, count - 1);
      var bassWeight = Math.max(0.15, 1 - norm * 0.85);
      var midWave = 0.5 + 0.5 * Math.sin(t * (3.2 + (i % 5) * 0.7) + i * 0.68 + audioState.seed);
      var hiWave = 0.5 + 0.5 * Math.cos(t * (6.1 + i * 0.25) - i * 0.9);
      var val = (kick * 0.58 * bassWeight + midWave * 0.34 + hiWave * 0.22) * activeAmp;
      if (!audioState.playing) {
        val = 0.12 + 0.08 * Math.sin(t * 1.4 + i * 0.5);
      }
      out[i] = clamp(val, 0.08, 1.0);
    }
    return { bars: out, beatPulse: audioState.playing ? kick : 0.05, playing: audioState.playing };
  }

  var vizRaf = 0;
  var vizLastFrame = 0;

  function drawAllVisualizers(now) {
    vizRaf = 0;
    var nodes = document.querySelectorAll('.starz-audio-viz');
    if (!nodes || nodes.length === 0) return;

    var fpsInterval = currentPrefs.preset === 'performance' ? 66 : 33; // ~15fps perf / ~30fps balanced
    if (now - vizLastFrame >= fpsInterval) {
      vizLastFrame = now;
      var spec = sampleAudioSpectrum(24, now);

      for (var i = 0; i < nodes.length; i++) {
        var host = nodes[i];
        var bars = host.querySelectorAll('.starz-viz-bar');
        var forceActive = host.getAttribute('data-viz-force') === '1';
        var isLive = spec.playing || forceActive;
        host.classList.toggle('is-playing', isLive);
        if (bars && bars.length > 0) {
          for (var b = 0; b < bars.length; b++) {
            var val = isLive ? spec.bars[b % spec.bars.length] : (0.14 + 0.08 * Math.sin(now * 0.002 + b * 0.7));
            var h = Math.round(clamp(val, 0.1, 1) * 100);
            bars[b].style.transform = 'scaleY(' + (h / 100).toFixed(2) + ')';
          }
        }
      }
    }

    if (currentPrefs.animations && document.querySelector('.starz-audio-viz')) {
      vizRaf = requestAnimationFrame(drawAllVisualizers);
    }
  }

  function ensureVisualizersRunning() {
    if (!currentPrefs.animations) return;
    if (vizRaf) return;
    if (document.querySelector('.starz-audio-viz')) {
      vizRaf = requestAnimationFrame(drawAllVisualizers);
    }
  }

  /* ------------------------------------------------------------------------
   * Micro-Interactions: Like Burst Particles, Card Depth Tilt & Stagger Reveal
   * ------------------------------------------------------------------------ */
  function spawnLikeBurst(anchorEl, customColor) {
    if (!currentPrefs.animations || !anchorEl || typeof anchorEl.getBoundingClientRect !== 'function') return;
    try {
      var rect = anchorEl.getBoundingClientRect();
      if (!rect || rect.width === 0) return;
      var cx = rect.left + rect.width * 0.5;
      var cy = rect.top + rect.height * 0.5;
      var layer = document.createElement('div');
      layer.className = 'starz-burst-layer';
      layer.style.left = Math.round(cx) + 'px';
      layer.style.top = Math.round(cy) + 'px';
      var palette = customColor
        ? [customColor, '#ffffff', '#f472b6']
        : ['#fe2c55', '#38bdf8', '#a78bfa', '#f59e0b'];
      var count = currentPrefs.preset === 'performance' ? 5 : 8;
      for (var i = 0; i < count; i++) {
        var dot = document.createElement('span');
        dot.className = 'starz-burst-dot';
        var ang = (Math.PI * 2 * i) / count + (Math.random() * 0.35 - 0.17);
        var dist = 24 + Math.random() * 24;
        dot.style.setProperty('--bx', Math.round(Math.cos(ang) * dist) + 'px');
        dot.style.setProperty('--by', Math.round(Math.sin(ang) * dist - 10) + 'px');
        dot.style.background = palette[i % palette.length];
        layer.appendChild(dot);
      }
      document.body.appendChild(layer);
      setTimeout(function () {
        if (layer && layer.parentNode) layer.parentNode.removeChild(layer);
      }, 620);
    } catch (_) {}
  }

  var tiltBound = false;
  function bindDepthTiltDelegation() {
    if (tiltBound) return;
    tiltBound = true;
    var activeCard = null;

    document.addEventListener('pointermove', function (e) {
      if (!currentPrefs.depthEffects || !currentPrefs.animations) return;
      if (e.pointerType === 'touch') return;
      var raw = e.target && e.target.nodeType === 3 ? e.target.parentElement : e.target;
      var card = raw && typeof raw.closest === 'function' ? raw.closest('.depth-tilt-card') : null;
      if (activeCard && activeCard !== card) {
        activeCard.style.transform = '';
      }
      activeCard = card;
      if (!card) return;
      var r = card.getBoundingClientRect();
      if (!r || r.width < 20 || r.height < 20) return;
      var nx = ((e.clientX - r.left) / r.width - 0.5) * 2;
      var ny = ((e.clientY - r.top) / r.height - 0.5) * 2;
      var rx = clamp(-ny * 5.5, -6, 6).toFixed(2);
      var ry = clamp(nx * 5.5, -6, 6).toFixed(2);
      card.style.transform = 'perspective(780px) rotateX(' + rx + 'deg) rotateY(' + ry + 'deg) translateZ(2px)';
    }, { passive: true });

    document.addEventListener('pointerleave', function () {
      if (activeCard) {
        activeCard.style.transform = '';
        activeCard = null;
      }
    }, true);
  }

  function applyStaggerReveals(rootEl) {
    if (!rootEl) return;
    var items = rootEl.querySelectorAll('.anim-reveal');
    if (!items || items.length === 0) return;
    if (!currentPrefs.animations) {
      for (var j = 0; j < items.length; j++) items[j].classList.add('is-revealed');
      return;
    }
    for (var i = 0; i < items.length; i++) {
      var el = items[i];
      if (!el.classList.contains('is-revealed')) {
        el.style.setProperty('--reveal-delay', Math.min(i, 8) * 38 + 'ms');
        el.classList.add('is-revealed');
      }
    }
  }

  function syncAfterRender(rootEl) {
    bindDepthTiltDelegation();
    applyStaggerReveals(rootEl || document);
    ensureVisualizersRunning();
  }

  window.StarzAnimations = {
    updateAudioBridge: updateAudioBridge,
    sampleAudioSpectrum: sampleAudioSpectrum,
    getAudioState: function () { return audioState; },
    spawnLikeBurst: spawnLikeBurst,
    syncAfterRender: syncAfterRender,
    renderAudioVisualizerHtml: function (opts) {
      var barsCount = (opts && opts.bars) || 18;
      var cls = (opts && opts.className) || '';
      var accent = (opts && opts.accent) || '';
      var force = opts && opts.force ? '1' : '0';
      var html = '<div class="starz-audio-viz ' + cls + '" data-viz-force="' + force + '"' + (accent ? ' style="--viz-accent:' + accent + '"' : '') + ' aria-hidden="true">';
      for (var i = 0; i < barsCount; i++) {
        html += '<span class="starz-viz-bar"></span>';
      }
      html += '</div>';
      return html;
    },
  };
})();
