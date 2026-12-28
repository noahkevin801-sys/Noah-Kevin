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
  var vizNodeCache = null;

  function refreshVizCache() {
    var hosts = document.querySelectorAll('.starz-audio-viz');
    var list = [];
    for (var i = 0; i < hosts.length; i++) {
      var h = hosts[i];
      list.push({
        host: h,
        bars: h.querySelectorAll('.starz-viz-bar'),
        forceActive: h.getAttribute('data-viz-force') === '1',
      });
    }
    vizNodeCache = list;
    return list;
  }

  function drawAllVisualizers(now) {
    vizRaf = 0;
    if (document.hidden) return;
    if (!vizNodeCache || vizNodeCache.length === 0 || !vizNodeCache[0].host.isConnected) {
      refreshVizCache();
    }
    if (!vizNodeCache || vizNodeCache.length === 0) return;

    var fpsInterval = currentPrefs.preset === 'performance' ? 80 : 33;
    if (now - vizLastFrame >= fpsInterval) {
      vizLastFrame = now;
      var spec = sampleAudioSpectrum(24, now);

      for (var i = 0; i < vizNodeCache.length; i++) {
        var entry = vizNodeCache[i];
        if (!entry.host.isConnected) continue;
        var isLive = spec.playing || entry.forceActive;
        entry.host.classList.toggle('is-playing', isLive);
        var bars = entry.bars;
        if (bars && bars.length > 0) {
          for (var b = 0; b < bars.length; b++) {
            var val = isLive ? spec.bars[b % spec.bars.length] : (0.14 + 0.08 * Math.sin(now * 0.002 + b * 0.7));
            var h = Math.round(clamp(val, 0.1, 1) * 100);
            bars[b].style.transform = 'scaleY(' + (h / 100).toFixed(2) + ')';
          }
        }
      }
    }

    if (currentPrefs.animations && !document.hidden && vizNodeCache.length > 0) {
      vizRaf = requestAnimationFrame(drawAllVisualizers);
    }
  }

  function ensureVisualizersRunning() {
    vizNodeCache = null;
    if (!currentPrefs.animations || document.hidden) return;
    if (vizRaf) return;
    if (refreshVizCache().length > 0) {
      vizRaf = requestAnimationFrame(drawAllVisualizers);
    }
  }

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      if (vizRaf) {
        cancelAnimationFrame(vizRaf);
        vizRaf = 0;
      }
    } else {
      ensureVisualizersRunning();
    }
  });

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
    var tiltRaf = 0;
    var lastX = 0;
    var lastY = 0;
    var pendingCard = null;

    function flushTilt() {
      tiltRaf = 0;
      if (activeCard && activeCard !== pendingCard) {
        activeCard.style.transform = '';
      }
      activeCard = pendingCard;
      if (!activeCard || !activeCard.isConnected) {
        activeCard = null;
        return;
      }
      var r = activeCard.getBoundingClientRect();
      if (!r || r.width < 20 || r.height < 20) return;
      var nx = ((lastX - r.left) / r.width - 0.5) * 2;
      var ny = ((lastY - r.top) / r.height - 0.5) * 2;
      var rx = clamp(-ny * 5.5, -6, 6).toFixed(2);
      var ry = clamp(nx * 5.5, -6, 6).toFixed(2);
      activeCard.style.transform = 'perspective(780px) rotateX(' + rx + 'deg) rotateY(' + ry + 'deg) translateZ(2px)';
    }

    document.addEventListener('pointermove', function (e) {
      if (!currentPrefs.depthEffects || !currentPrefs.animations) return;
      if (e.pointerType === 'touch') return;
      var raw = e.target && e.target.nodeType === 3 ? e.target.parentElement : e.target;
      pendingCard = raw && typeof raw.closest === 'function' ? raw.closest('.depth-tilt-card') : null;
      lastX = e.clientX;
      lastY = e.clientY;
      if (!tiltRaf) {
        tiltRaf = requestAnimationFrame(flushTilt);
      }
    }, { passive: true });

    document.addEventListener('pointerleave', function (e) {
      if (e && e.target && e.target !== document && e.target !== document.documentElement) return;
      pendingCard = null;
      if (tiltRaf) {
        cancelAnimationFrame(tiltRaf);
        tiltRaf = 0;
      }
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

  /* ------------------------------------------------------------------------
   * Motion Engine Integration (AnimatePresence-style transitions,
   * activeDockPill FLIP indicator, smooth counters & whileTap scale 0.94)
   * Uses official window.Motion.animate from local assets/vendor/motion/motion.js
   * ------------------------------------------------------------------------ */
  var VIEW_DURATION = 0.22;
  var VIEW_EASE = [0.22, 1, 0.36, 1];
  var PILL_DURATION = 0.28;
  var COUNTER_DURATION = 0.52;
  var TAP_SCALE = 0.94;

  var navToken = 0;
  var activeExitAnim = null;
  var activeEnterAnim = null;
  var activeEnterEl = null;
  var activePillAnim = null;
  var lastViewKey = '';
  var lastDockPillState = null;
  var counterMemory = {};
  var activeCounterAnims = {};
  var customFormatters = {
    currency: null,
    compact: null,
    full: null,
  };
  var tapBound = false;
  var activeTapTarget = null;
  var activeTapAnim = null;
  var slidingPillMemory = {};
  var slidingPillAnims = {};
  var panelAnimStore = typeof WeakMap === 'function' ? new WeakMap() : null;

  function prefersReducedMotion() {
    try {
      return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    } catch (_) {
      return false;
    }
  }

  function isMotionEnabled() {
    if (!currentPrefs.animations) return false;
    if (prefersReducedMotion()) return false;
    return true;
  }

  function getMotionApi() {
    if (typeof window !== 'undefined' && window.Motion && typeof window.Motion.animate === 'function') {
      return window.Motion;
    }
    return null;
  }

  function safeStopAnim(anim) {
    if (!anim) return;
    try {
      if (typeof anim.stop === 'function') anim.stop();
      else if (typeof anim.cancel === 'function') anim.cancel();
    } catch (_) {}
  }

  function runAnimate(target, keyframes, options) {
    var M = getMotionApi();
    if (M) {
      return M.animate(target, keyframes, options);
    }
    // Lightweight Web Animations API fallback if vendor script fails to load
    if (target && typeof target.animate === 'function' && !(typeof target === 'number')) {
      try {
        var waOpts = {
          duration: Math.round(((options && options.duration) || VIEW_DURATION) * 1000),
          delay: Math.round(((options && options.delay) || 0) * 1000),
          easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
          fill: 'forwards',
        };
        var toFrame = {};
        var fromFrame = {};
        var transformFrom = '';
        var transformTo = '';
        if (keyframes.opacity !== undefined) {
          if (Array.isArray(keyframes.opacity)) {
            fromFrame.opacity = keyframes.opacity[0];
            toFrame.opacity = keyframes.opacity[1];
          } else {
            toFrame.opacity = keyframes.opacity;
          }
        }
        var sc = keyframes.scale;
        var yy = keyframes.y;
        var xx = keyframes.x;
        var sx = keyframes.scaleX;
        if (Array.isArray(xx)) {
          transformFrom += ' translateX(' + xx[0] + 'px)';
          transformTo += ' translateX(' + xx[1] + 'px)';
        } else if (xx !== undefined) {
          transformTo += ' translateX(' + xx + 'px)';
        }
        if (Array.isArray(yy)) {
          transformFrom += ' translateY(' + yy[0] + 'px)';
          transformTo += ' translateY(' + yy[1] + 'px)';
        } else if (yy !== undefined) {
          transformTo += ' translateY(' + yy + 'px)';
        }
        if (Array.isArray(sc)) {
          transformFrom += ' scale(' + sc[0] + ')';
          transformTo += ' scale(' + sc[1] + ')';
        } else if (sc !== undefined) {
          transformTo += ' scale(' + sc + ')';
        }
        if (Array.isArray(sx)) {
          transformFrom += ' scaleX(' + sx[0] + ')';
          transformTo += ' scaleX(' + sx[1] + ')';
        } else if (sx !== undefined) {
          transformTo += ' scaleX(' + sx + ')';
        }
        if (transformFrom) fromFrame.transform = transformFrom.trim();
        if (transformTo) toFrame.transform = transformTo.trim();
        var frames = Object.keys(fromFrame).length > 0 ? [fromFrame, toFrame] : [toFrame];
        var anim = target.animate(frames, waOpts);
        return {
          finished: anim.finished || Promise.resolve(),
          stop: function () {
            try { anim.cancel(); } catch (_) {}
          },
        };
      } catch (_) {}
    }
    return null;
  }

  function clearInlineTransform(el) {
    if (!el || !el.style) return;
    el.style.transform = '';
    el.style.opacity = '';
    el.style.willChange = '';
  }

  function getActiveMainEl(shell) {
    var root = shell || document.getElementById('app-shell');
    if (!root) return null;
    return root.querySelector('main.app-container, main.immersive-app-main');
  }

  function captureActiveDockPill(shell) {
    try {
      var root = shell || document.getElementById('app-shell');
      if (!root) return;
      var bar = root.querySelector('.mobile-dock-5pill');
      if (!bar) return;
      var activeBtn = bar.querySelector('.dock-5-btn.active');
      if (!activeBtn) {
        lastDockPillState = { tab: null, left: 0, width: 0, height: 0, visible: false };
        return;
      }
      var barRect = bar.getBoundingClientRect();
      var btnRect = activeBtn.getBoundingClientRect();
      if (!barRect || !btnRect || btnRect.width <= 0) return;
      var size = Math.min(50, Math.max(36, Math.round(Math.min(btnRect.width - 4, barRect.height - 10))));
      var left = (btnRect.left - barRect.left) + (btnRect.width - size) * 0.5;
      var top = (barRect.height - size) * 0.5;
      lastDockPillState = {
        tab: activeBtn.getAttribute('data-tab') || '',
        left: left,
        top: top,
        width: size,
        height: size,
        visible: true,
      };
    } catch (_) {}
  }

  function transitionView(shell, nextKey, applyFn) {
    var root = shell || document.getElementById('app-shell');
    navToken += 1;
    captureActiveDockPill(root);
    safeStopAnim(activeExitAnim);
    activeExitAnim = null;
    safeStopAnim(activeEnterAnim);
    activeEnterAnim = null;
    if (activeEnterEl) {
      clearInlineTransform(activeEnterEl);
      activeEnterEl = null;
    }

    // Paint the target view immediately so Android WebView never shows a blank/fading screen gap.
    // Smooth Motion enter animation handles visual continuity on GPU-composited opacity + transform.
    if (typeof applyFn === 'function') applyFn();
  }

  function animateViewEnter(shell, viewKey, forceAnimate) {
    var root = shell || document.getElementById('app-shell');
    if (!root) return;
    var mainEl = getActiveMainEl(root);
    var nextKey = String(viewKey || (mainEl ? mainEl.getAttribute('data-view-key') : '') || '');
    var keyChanged = nextKey && nextKey !== lastViewKey;
    if (nextKey) lastViewKey = nextKey;

    if (!mainEl) return;
    if (!isMotionEnabled()) {
      clearInlineTransform(mainEl);
      return;
    }
    if (!forceAnimate && !keyChanged) return;

    mainEl.setAttribute('data-motion-managed', '1');
    mainEl.classList.remove('view-animate');
    safeStopAnim(activeEnterAnim);
    activeEnterAnim = null;
    if (activeEnterEl && activeEnterEl !== mainEl) {
      clearInlineTransform(activeEnterEl);
    }
    activeEnterEl = mainEl;
    mainEl.style.willChange = 'opacity, transform';

    var done = function () {
      if (activeEnterEl === mainEl) activeEnterEl = null;
      if (!mainEl || !mainEl.isConnected) return;
      // Clear transform so position:fixed children and WebGL hit-testing remain exact
      clearInlineTransform(mainEl);
    };

    try {
      var enterDur = currentPrefs.preset === 'performance' ? 0.14 : 0.18;
      var anim = runAnimate(
        mainEl,
        { opacity: [0.88, 1], scale: [0.985, 1], y: [8, 0] },
        { duration: enterDur, ease: VIEW_EASE }
      );
      activeEnterAnim = anim;
      if (anim && anim.finished && typeof anim.finished.then === 'function') {
        anim.finished.then(function () {
          if (activeEnterAnim === anim) activeEnterAnim = null;
          done();
        }, done);
      } else {
        setTimeout(done, Math.round(VIEW_DURATION * 1000) + 30);
      }
    } catch (_) {
      done();
    }
  }

  function syncDockPill(shell) {
    var root = shell || document.getElementById('app-shell');
    if (!root) return;
    var bar = root.querySelector('.mobile-dock-5pill');
    if (!bar) return;
    var pill = bar.querySelector('.dock-active-pill[data-layout-id="activeDockPill"]');
    if (!pill) {
      pill = document.createElement('span');
      pill.className = 'dock-active-pill';
      pill.setAttribute('data-layout-id', 'activeDockPill');
      pill.setAttribute('aria-hidden', 'true');
      bar.insertBefore(pill, bar.firstChild);
    }

    var activeBtn = bar.querySelector('.dock-5-btn.active');
    if (!activeBtn) {
      bar.classList.remove('has-motion-pill');
      safeStopAnim(activePillAnim);
      activePillAnim = null;
      pill.style.opacity = '0';
      pill.style.pointerEvents = 'none';
      lastDockPillState = { tab: null, left: 0, width: 0, height: 0, visible: false };
      return;
    }

    bar.classList.add('has-motion-pill');
    var barRect = bar.getBoundingClientRect();
    var btnRect = activeBtn.getBoundingClientRect();
    if (!barRect || !btnRect || btnRect.width <= 0) return;

    var size = Math.min(50, Math.max(36, Math.round(Math.min(btnRect.width - 4, barRect.height - 10))));
    var targetLeft = (btnRect.left - barRect.left) + (btnRect.width - size) * 0.5;
    var targetTop = (barRect.height - size) * 0.5;
    var activeTab = activeBtn.getAttribute('data-tab') || '';

    pill.style.left = targetLeft.toFixed(1) + 'px';
    pill.style.top = targetTop.toFixed(1) + 'px';
    pill.style.width = size + 'px';
    pill.style.height = size + 'px';
    pill.style.opacity = '1';

    var prev = lastDockPillState;
    lastDockPillState = {
      tab: activeTab,
      left: targetLeft,
      top: targetTop,
      width: size,
      height: size,
      visible: true,
    };

    if (!isMotionEnabled() || !prev) {
      pill.style.transform = '';
      return;
    }

    safeStopAnim(activePillAnim);
    activePillAnim = null;

    if (prev.visible && prev.tab && prev.tab !== activeTab) {
      var dx = prev.left - targetLeft;
      var sx = prev.width > 0 ? clamp(prev.width / size, 0.85, 1.35) : 1;
      pill.style.willChange = 'transform';
      try {
        activePillAnim = runAnimate(
          pill,
          { x: [dx, 0], scaleX: [sx, 1] },
          { duration: PILL_DURATION, ease: VIEW_EASE }
        );
        if (activePillAnim && activePillAnim.finished && typeof activePillAnim.finished.then === 'function') {
          activePillAnim.finished.then(function () {
            pill.style.transform = '';
            pill.style.willChange = '';
          }, function () {
            pill.style.transform = '';
            pill.style.willChange = '';
          });
        }
      } catch (_) {
        pill.style.transform = '';
      }
    } else if (!prev.visible) {
      try {
        activePillAnim = runAnimate(
          pill,
          { opacity: [0, 1], scale: [0.78, 1] },
          { duration: 0.2, ease: VIEW_EASE }
        );
      } catch (_) {}
    } else {
      pill.style.transform = '';
    }
  }

  function stopElementAnim(el) {
    if (!panelAnimStore || !el) return;
    var prev = panelAnimStore.get(el);
    if (prev) {
      safeStopAnim(prev);
      panelAnimStore.delete(el);
    }
  }

  function storeElementAnim(el, anim) {
    if (!panelAnimStore || !el || !anim) return;
    panelAnimStore.set(el, anim);
  }

  function animatePanelEnter(el, opts) {
    if (!el || !el.style) return;
    stopElementAnim(el);
    if (!isMotionEnabled()) {
      clearInlineTransform(el);
      return;
    }
    var o = opts || {};
    var dur = typeof o.duration === 'number' ? o.duration : VIEW_DURATION;
    var yFrom = typeof o.y === 'number' ? o.y : 8;
    var xFrom = typeof o.x === 'number' ? o.x : 0;
    var scaleFrom = typeof o.scale === 'number' ? o.scale : 0.985;
    var delaySec = typeof o.delay === 'number' ? o.delay : 0;
    var keyframes = { opacity: [0, 1] };
    if (yFrom !== 0) keyframes.y = [yFrom, 0];
    if (xFrom !== 0) keyframes.x = [xFrom, 0];
    if (scaleFrom !== 1) keyframes.scale = [scaleFrom, 1];

    el.style.willChange = 'opacity, transform';
    var cleaned = false;
    var done = function () {
      if (cleaned) return;
      cleaned = true;
      if (panelAnimStore) panelAnimStore.delete(el);
      if (el && el.isConnected) clearInlineTransform(el);
    };

    try {
      var anim = runAnimate(el, keyframes, {
        duration: dur,
        delay: delaySec,
        ease: VIEW_EASE,
      });
      storeElementAnim(el, anim);
      if (anim && anim.finished && typeof anim.finished.then === 'function') {
        anim.finished.then(done, done);
      }
      setTimeout(done, Math.round((dur + delaySec) * 1000) + 90);
    } catch (_) {
      done();
    }
  }

  function animateStaggerChildren(container, selector, opts) {
    if (!container || !selector || typeof container.querySelectorAll !== 'function') return;
    var nodes = container.querySelectorAll(selector);
    if (!nodes || nodes.length === 0) return;
    var o = opts || {};
    var maxItems = typeof o.max === 'number' ? o.max : 10;
    var count = Math.min(nodes.length, maxItems);
    if (!isMotionEnabled()) {
      for (var c = 0; c < count; c++) clearInlineTransform(nodes[c]);
      return;
    }
    var stagger = typeof o.stagger === 'number' ? o.stagger : 0.022;
    var dur = typeof o.duration === 'number' ? o.duration : 0.2;
    var yFrom = typeof o.y === 'number' ? o.y : 10;
    var scaleFrom = typeof o.scale === 'number' ? o.scale : 0.96;
    for (var i = 0; i < count; i++) {
      animatePanelEnter(nodes[i], {
        duration: dur,
        delay: i * stagger,
        y: yFrom,
        scale: scaleFrom,
      });
    }
  }

  function animateModalEnter(backdropEl, modalEl) {
    if (backdropEl && backdropEl.style) {
      stopElementAnim(backdropEl);
      if (isMotionEnabled()) {
        backdropEl.style.willChange = 'opacity';
        var bDone = function () {
          if (panelAnimStore) panelAnimStore.delete(backdropEl);
          if (backdropEl && backdropEl.isConnected) clearInlineTransform(backdropEl);
        };
        try {
          var bAnim = runAnimate(backdropEl, { opacity: [0, 1] }, { duration: 0.18, ease: VIEW_EASE });
          storeElementAnim(backdropEl, bAnim);
          if (bAnim && bAnim.finished && typeof bAnim.finished.then === 'function') {
            bAnim.finished.then(bDone, bDone);
          }
          setTimeout(bDone, 260);
        } catch (_) {
          bDone();
        }
      } else {
        clearInlineTransform(backdropEl);
      }
    }
    if (modalEl) {
      animatePanelEnter(modalEl, { duration: VIEW_DURATION, y: 12, scale: 0.94 });
    }
  }

  function getSlidingPillTabKey(btn) {
    if (!btn || typeof btn.getAttribute !== 'function') return '';
    return (
      btn.getAttribute('data-tab') ||
      btn.getAttribute('data-mode') ||
      btn.getAttribute('data-panel') ||
      btn.getAttribute('data-cat') ||
      btn.getAttribute('data-filter') ||
      btn.getAttribute('data-view') ||
      btn.getAttribute('data-env') ||
      String(btn.textContent || '').trim()
    );
  }

  function resetSlidingPill(key) {
    if (!key) return;
    if (slidingPillAnims[key]) {
      safeStopAnim(slidingPillAnims[key]);
      delete slidingPillAnims[key];
    }
    delete slidingPillMemory[key];
  }

  function syncSlidingPill(containerEl, activeSelector, key, pillCls) {
    if (!containerEl || !key || typeof containerEl.querySelector !== 'function') return;
    var clsName = pillCls || 'as-motion-pill';
    var pill = containerEl.querySelector('[data-as-pill-key="' + key + '"]');
    if (!pill) {
      pill = document.createElement('span');
      pill.className = clsName;
      pill.setAttribute('data-as-pill-key', key);
      pill.setAttribute('aria-hidden', 'true');
      containerEl.insertBefore(pill, containerEl.firstChild);
    } else if (pill.className.indexOf(clsName) === -1) {
      pill.className = clsName;
    }

    var activeBtn = containerEl.querySelector(activeSelector || '.active');
    if (!activeBtn) {
      containerEl.classList.remove('has-as-pill');
      if (slidingPillAnims[key]) {
        safeStopAnim(slidingPillAnims[key]);
        delete slidingPillAnims[key];
      }
      pill.style.opacity = '0';
      delete slidingPillMemory[key];
      return;
    }

    var w = activeBtn.offsetWidth;
    var h = activeBtn.offsetHeight;
    if (!w || !h) return;
    var targetLeft = activeBtn.offsetLeft;
    var targetTop = activeBtn.offsetTop;
    var tabKey = getSlidingPillTabKey(activeBtn);

    // Optional category tint propagation for All Stage subtabs
    pill.classList.remove('is-cat-structure', 'is-cat-screen', 'is-cat-equipment', 'is-cat-decor');
    if (activeBtn.classList.contains('is-cat-screen')) pill.classList.add('is-cat-screen');
    else if (activeBtn.classList.contains('is-cat-equipment')) pill.classList.add('is-cat-equipment');
    else if (activeBtn.classList.contains('is-cat-decor')) pill.classList.add('is-cat-decor');
    else if (activeBtn.classList.contains('has-selection')) pill.classList.add('is-cat-structure');

    containerEl.classList.add('has-as-pill');
    pill.style.left = targetLeft + 'px';
    pill.style.top = targetTop + 'px';
    pill.style.width = w + 'px';
    pill.style.height = h + 'px';
    pill.style.opacity = '1';

    var prev = slidingPillMemory[key];
    slidingPillMemory[key] = {
      tab: tabKey,
      left: targetLeft,
      top: targetTop,
      width: w,
      height: h,
      visible: true,
    };

    if (!isMotionEnabled() || !prev) {
      pill.style.transform = '';
      pill.style.willChange = '';
      return;
    }

    if (slidingPillAnims[key]) {
      safeStopAnim(slidingPillAnims[key]);
      delete slidingPillAnims[key];
    }

    if (prev.visible && prev.tab !== tabKey) {
      var dx = prev.left - targetLeft;
      var dy = prev.top - targetTop;
      var sx = prev.width > 0 ? clamp(prev.width / w, 0.55, 1.85) : 1;
      pill.style.willChange = 'transform';
      var pDone = function () {
        if (slidingPillAnims[key]) delete slidingPillAnims[key];
        if (pill && pill.isConnected) {
          pill.style.transform = '';
          pill.style.willChange = '';
        }
      };
      try {
        var pAnim = runAnimate(
          pill,
          { x: [dx, 0], y: [dy, 0], scaleX: [sx, 1] },
          { duration: 0.26, ease: VIEW_EASE }
        );
        slidingPillAnims[key] = pAnim;
        if (pAnim && pAnim.finished && typeof pAnim.finished.then === 'function') {
          pAnim.finished.then(pDone, pDone);
        }
        setTimeout(pDone, 340);
      } catch (_) {
        pDone();
      }
    } else {
      pill.style.transform = '';
      pill.style.willChange = '';
    }
  }

  function setFormatters(fmts) {
    if (!fmts || typeof fmts !== 'object') return;
    if (typeof fmts.currency === 'function') customFormatters.currency = fmts.currency;
    if (typeof fmts.compact === 'function') customFormatters.compact = fmts.compact;
    if (typeof fmts.full === 'function') customFormatters.full = fmts.full;
  }

  function formatCounterValue(val, fmt) {
    var num = Number(val);
    if (!Number.isFinite(num)) return '0';
    var rounded = Math.round(num);
    if (fmt === 'currency') {
      if (customFormatters.currency) return customFormatters.currency(rounded);
      return rounded.toLocaleString('fr-FR') + ' €';
    }
    if (fmt === 'signed-currency') {
      var prefix = rounded >= 0 ? '+' : '';
      if (customFormatters.currency) return prefix + customFormatters.currency(rounded);
      return prefix + rounded.toLocaleString('fr-FR') + ' €';
    }
    if (fmt === 'compact') {
      if (customFormatters.compact) return customFormatters.compact(rounded);
      return rounded.toLocaleString('fr-FR');
    }
    if (fmt === 'full') {
      if (customFormatters.full) return customFormatters.full(rounded);
      return rounded.toLocaleString('fr-FR');
    }
    return String(rounded);
  }

  function syncAnimatedCounters(rootEl) {
    var scope = rootEl || document;
    var nodes = scope.querySelectorAll('[data-counter-key][data-counter-value]');
    if (!nodes || nodes.length === 0) return;

    var motionOk = isMotionEnabled();
    var M = getMotionApi();

    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      var key = el.getAttribute('data-counter-key');
      var rawTarget = Number(el.getAttribute('data-counter-value'));
      var fmt = el.getAttribute('data-counter-format') || 'compact';
      var suffix = el.getAttribute('data-counter-suffix') || '';
      if (!key || !Number.isFinite(rawTarget)) continue;

      var hasPrev = Object.prototype.hasOwnProperty.call(counterMemory, key);
      var prev = hasPrev ? counterMemory[key] : rawTarget;
      counterMemory[key] = rawTarget;

      if (!motionOk || !hasPrev || prev === rawTarget || Math.abs(rawTarget - prev) < 0.5) {
        el.textContent = formatCounterValue(rawTarget, fmt) + suffix;
        continue;
      }

      if (activeCounterAnims[key]) {
        safeStopAnim(activeCounterAnims[key]);
        delete activeCounterAnims[key];
      }

      (function (targetEl, cKey, fromVal, toVal, cFmt, cSuffix) {
        targetEl.classList.add('is-counter-updating');
        var finish = function () {
          if (activeCounterAnims[cKey]) delete activeCounterAnims[cKey];
          if (targetEl && targetEl.isConnected) {
            targetEl.textContent = formatCounterValue(toVal, cFmt) + cSuffix;
            targetEl.classList.remove('is-counter-updating');
          }
        };

        if (M && typeof M.animate === 'function') {
          try {
            var anim = M.animate(fromVal, toVal, {
              duration: COUNTER_DURATION,
              ease: VIEW_EASE,
              onUpdate: function (latest) {
                if (!targetEl || !targetEl.isConnected) return;
                targetEl.textContent = formatCounterValue(latest, cFmt) + cSuffix;
              },
              onComplete: finish,
            });
            activeCounterAnims[cKey] = anim;
            if (anim && anim.finished && typeof anim.finished.then === 'function') {
              anim.finished.then(finish, finish);
            }
            return;
          } catch (_) {}
        }

        // Smooth rAF fallback if vendor script is unavailable
        var startTs = performance.now();
        var durMs = Math.round(COUNTER_DURATION * 1000);
        var rafId = 0;
        var cancelled = false;
        var step = function (now) {
          if (cancelled || !targetEl || !targetEl.isConnected) {
            finish();
            return;
          }
          var t = clamp((now - startTs) / durMs, 0, 1);
          // cubic-bezier(0.22, 1, 0.36, 1) approximation (quintic ease-out)
          var eased = 1 - Math.pow(1 - t, 3);
          var cur = fromVal + (toVal - fromVal) * eased;
          targetEl.textContent = formatCounterValue(cur, cFmt) + cSuffix;
          if (t < 1) {
            rafId = requestAnimationFrame(step);
          } else {
            finish();
          }
        };
        activeCounterAnims[cKey] = {
          stop: function () {
            cancelled = true;
            if (rafId) cancelAnimationFrame(rafId);
          },
        };
        rafId = requestAnimationFrame(step);
      })(el, key, prev, rawTarget, fmt, suffix);
    }
  }

  var TAP_SELECTOR = [
    '.apps-tile-btn',
    '.apps-circle-shortcut',
    '.dock-5-btn',
    '.dock-chat-circle',
    '.btn-primary',
    '.btn-emerald',
    '.btn-contrast',
    '.accueil-cash-card',
    '.accueil-kpi-card',
    '.day-week-btn',
    '.square-plus-btn',
    '.immersive-exit-btn',
    '.btn-interactive',
    '.allstage-btn',
    '.allstage-nav-tab',
    '.allstage-mode-tab',
    '.allstage-subtab',
    '.allstage-seg-btn',
    '.allstage-cam-btn',
    '.allstage-cat-add-btn',
    '.allstage-quick-tile',
    '.allstage-chip',
    '.allstage-collapse-btn',
    '.allstage-palette-btn',
    '.allstage-mini-toggle',
    '.allstage-mini-btn',
    '.allstage-show-ui-fab',
    '.allstage-scene-item-main',
    '.allstage-fav-btn',
    '.allstage-card-thumb',
    '.allstage-link-btn',
  ].join(', ');

  function releaseActiveTap() {
    if (!activeTapTarget) return;
    var el = activeTapTarget;
    activeTapTarget = null;
    safeStopAnim(activeTapAnim);
    activeTapAnim = null;
    if (!el.isConnected) return;
    if (!isMotionEnabled()) {
      el.style.transform = '';
      return;
    }
    try {
      var anim = runAnimate(
        el,
        { scale: 1 },
        { duration: 0.18, ease: VIEW_EASE }
      );
      if (anim && anim.finished && typeof anim.finished.then === 'function') {
        anim.finished.then(function () {
          if (el && el.isConnected && el !== activeTapTarget) {
            el.style.transform = '';
          }
        }, function () {});
      } else {
        setTimeout(function () {
          if (el && el.isConnected && el !== activeTapTarget) el.style.transform = '';
        }, 200);
      }
    } catch (_) {
      el.style.transform = '';
    }
  }

  function bindTapFeedbackDelegation() {
    if (tapBound) return;
    tapBound = true;

    document.addEventListener('pointerdown', function (e) {
      if (!isMotionEnabled()) return;
      if (e.button !== undefined && e.button !== 0) return;
      var raw = e.target && e.target.nodeType === 3 ? e.target.parentElement : e.target;
      if (!raw || typeof raw.closest !== 'function') return;
      var trigger = raw.closest(TAP_SELECTOR);
      if (!trigger) return;
      if (trigger.disabled || trigger.getAttribute('aria-disabled') === 'true') return;
      // Avoid scaling outer dock layout container — press the icon wrap smoothly instead
      var animEl = trigger.classList.contains('dock-5-btn')
        ? (trigger.querySelector('.dock-5-icon-wrap') || trigger)
        : trigger;
      if (activeTapTarget && activeTapTarget !== animEl) {
        releaseActiveTap();
      }
      activeTapTarget = animEl;
      safeStopAnim(activeTapAnim);
      try {
        activeTapAnim = runAnimate(
          animEl,
          { scale: TAP_SCALE },
          { duration: 0.09, ease: VIEW_EASE }
        );
      } catch (_) {}
    }, { passive: true });

    document.addEventListener('pointerup', releaseActiveTap, { passive: true });
    document.addEventListener('pointercancel', releaseActiveTap, { passive: true });
    document.addEventListener('pointerleave', releaseActiveTap, true);
    window.addEventListener('blur', releaseActiveTap, { passive: true });
  }

  function syncAfterRender(rootEl, opts) {
    var scope = rootEl || document;
    bindDepthTiltDelegation();
    bindTapFeedbackDelegation();
    applyStaggerReveals(scope);
    ensureVisualizersRunning();
    syncDockPill(scope);
    syncAnimatedCounters(scope);
    if (opts && (opts.didNavigate || opts.viewKey)) {
      animateViewEnter(scope, opts.viewKey, !!opts.didNavigate);
    }
  }

  // Re-align sliding dock & All Stage pills cleanly on window resize / orientation change
  window.addEventListener('resize', function () {
    var shell = document.getElementById('app-shell');
    if (shell) syncDockPill(shell);
    var asHomeNav = document.querySelector('.allstage-home-nav');
    if (asHomeNav) syncSlidingPill(asHomeNav, '.allstage-nav-tab.active', 'as-home-nav', 'as-motion-pill');
    var asModeTabs = document.querySelector('.allstage-mode-tabs');
    if (asModeTabs) syncSlidingPill(asModeTabs, '.allstage-mode-tab.active', 'as-mode-tabs', 'as-motion-pill');
    var asSubtabs = document.getElementById('allstage-build-subtabs');
    if (asSubtabs) syncSlidingPill(asSubtabs, '.allstage-subtab.active', 'as-build-subtabs', 'as-motion-pill as-pill-glass');
    var asCatTabs = document.querySelector('#allstage-dock-body .allstage-cat-tabs');
    if (asCatTabs) {
      var panelWrap = document.querySelector('#allstage-dock-body [data-build-panel]');
      var panelKey = panelWrap ? panelWrap.getAttribute('data-build-panel') : 'catalog';
      syncSlidingPill(asCatTabs, '.allstage-seg-btn.active', 'as-cat-tabs-' + panelKey, 'as-motion-pill as-pill-glass');
    }
  }, { passive: true });

  window.StarzAnimations = {
    updateAudioBridge: updateAudioBridge,
    sampleAudioSpectrum: sampleAudioSpectrum,
    getAudioState: function () { return audioState; },
    spawnLikeBurst: spawnLikeBurst,
    syncAfterRender: syncAfterRender,
    transitionView: transitionView,
    animateViewEnter: animateViewEnter,
    captureActiveDockPill: captureActiveDockPill,
    syncDockPill: syncDockPill,
    animatePanelEnter: animatePanelEnter,
    animateStaggerChildren: animateStaggerChildren,
    animateModalEnter: animateModalEnter,
    syncSlidingPill: syncSlidingPill,
    resetSlidingPill: resetSlidingPill,
    syncAnimatedCounters: syncAnimatedCounters,
    setFormatters: setFormatters,
    hasMotionLib: function () { return !!getMotionApi(); },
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
