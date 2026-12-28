/* ==========================================================================
 * ALL STARZ — Optimized Three.js Viewport Manager, Touch Controls & 2D Fallback
 * Manages GPU context budget, IntersectionObserver pause, raycast taps & cleanup
 * ========================================================================== */
(function () {
  'use strict';

  var activeMounts = []; // Array of mount records
  var mountCounter = 0;
  var intersectionObs = null;
  var webglChecked = false;
  var webglInfo = { supported: false, isSoftwareGl: false, rendererName: '' };
  var syncScheduled = false;

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function detectWebGLCapabilities() {
    if (webglChecked) return webglInfo;
    webglChecked = true;
    try {
      var testCanvas = document.createElement('canvas');
      var gl = testCanvas.getContext('webgl2') || testCanvas.getContext('webgl') || testCanvas.getContext('experimental-webgl');
      if (!gl) {
        webglInfo = { supported: false, isSoftwareGl: false, rendererName: '' };
        return webglInfo;
      }
      var dbg = gl.getExtension('WEBGL_debug_renderer_info');
      var renName = dbg ? String(gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) || '') : '';
      var isSw = /SwiftShader|llvmpipe|WARP|Softpipe|Microsoft Basic/i.test(renName);
      var extLose = gl.getExtension('WEBGL_lose_context');
      if (extLose) {
        try { extLose.loseContext(); } catch (_) {}
      }
      webglInfo = { supported: true, isSoftwareGl: isSw, rendererName: renName };
    } catch (_) {
      webglInfo = { supported: false, isSoftwareGl: false, rendererName: '' };
    }
    return webglInfo;
  }

  function parseConfig(el) {
    try {
      var raw = el.getAttribute('data-three-config');
      if (raw) return JSON.parse(raw);
    } catch (_) {}
    return {};
  }

  function buildMountSignature(el) {
    return [
      el.getAttribute('data-three-type') || '',
      el.getAttribute('data-three-kind') || '',
      el.getAttribute('data-stage-id') || '',
      el.getAttribute('data-three-config') || '',
    ].join('|');
  }

  function buildStageBlueprintSvg(cfg, accent) {
    var st = cfg && cfg.stageScene;
    var els = st && Array.isArray(st.elements) ? st.elements : [];
    var W = 200;
    var H = 112;
    if (!st || cfg.explicitEmpty || els.length === 0) {
      var emptyMsg = cfg && cfg.missingLocal ? 'Scène supprimée' : 'Aucune scène';
      return (
        '<svg viewBox="0 0 ' + W + ' ' + H + '" width="100%" height="100%" preserveAspectRatio="xMidYMid meet" fill="none">' +
          '<rect x="14" y="14" width="' + (W - 28) + '" height="' + (H - 28) + '" rx="8" stroke="rgba(148,163,184,0.35)" stroke-width="1.2" stroke-dasharray="4 4"/>' +
          '<line x1="100" y1="22" x2="100" y2="90" stroke="rgba(148,163,184,0.16)" stroke-width="1"/>' +
          '<line x1="28" y1="56" x2="172" y2="56" stroke="rgba(148,163,184,0.16)" stroke-width="1"/>' +
          '<text x="100" y="59" text-anchor="middle" fill="rgba(203,213,225,0.72)" font-size="10" font-family="system-ui,sans-serif">' + escapeBasic(emptyMsg) + '</text>' +
        '</svg>'
      );
    }

    var minX = Infinity;
    var maxX = -Infinity;
    var minZ = Infinity;
    var maxZ = -Infinity;
    var i;
    for (i = 0; i < els.length; i++) {
      var e = els[i];
      if (!e) continue;
      var halfW = Math.max(0.25, (Number(e.w) || 1) * 0.5);
      var halfD = Math.max(0.25, (Number(e.d) || 1) * 0.5);
      var ex = Number(e.x) || 0;
      var ez = Number(e.z) || 0;
      var ry = ((Number(e.ry) || 0) * Math.PI) / 180;
      var cr = Math.abs(Math.cos(ry));
      var sr = Math.abs(Math.sin(ry));
      var extX = halfW * cr + halfD * sr;
      var extZ = halfW * sr + halfD * cr;
      if (ex - extX < minX) minX = ex - extX;
      if (ex + extX > maxX) maxX = ex + extX;
      if (ez - extZ < minZ) minZ = ez - extZ;
      if (ez + extZ > maxZ) maxZ = ez + extZ;
    }
    if (!Number.isFinite(minX)) {
      minX = -8;
      maxX = 8;
      minZ = -5;
      maxZ = 5;
    }
    var spanX = Math.max(4, maxX - minX);
    var spanZ = Math.max(4, maxZ - minZ);
    var cx = (minX + maxX) * 0.5;
    var cz = (minZ + maxZ) * 0.5;
    var padX = 16;
    var padY = 14;
    var scale = Math.min((W - padX * 2) / spanX, (H - padY * 2) / spanZ);

    function px(wx) { return Math.round((W * 0.5 + (wx - cx) * scale) * 10) / 10; }
    function py(wz) { return Math.round((H * 0.5 + (wz - cz) * scale) * 10) / 10; }

    var ordered = els.slice().sort(function (a, b) {
      var ay = (a.isFloor ? -10 : 0) + (Number(a.y) || 0);
      var by = (b.isFloor ? -10 : 0) + (Number(b.y) || 0);
      return ay - by;
    });

    var parts = [];
    parts.push('<rect x="8" y="8" width="' + (W - 16) + '" height="' + (H - 16) + '" rx="6" fill="rgba(15,23,42,0.52)" stroke="rgba(148,163,184,0.22)" stroke-width="1"/>');
    for (i = 0; i < ordered.length; i++) {
      var item = ordered[i];
      if (!item) continue;
      var ix = px(Number(item.x) || 0);
      var iy = py(Number(item.z) || 0);
      var iw = Math.max(2.4, Math.round((Number(item.w) || 1) * scale * 10) / 10);
      var id = Math.max(2.4, Math.round((Number(item.d) || 1) * scale * 10) / 10);
      var rot = Math.round(Number(item.ry) || 0);
      var shape = String(item.shape || 'box');
      var col = String(item.ledColorA || item.color || accent || '#38bdf8');
      var op = Number.isFinite(Number(item.opacity)) ? clamp(Number(item.opacity), 0.25, 1) : 1;
      var tr = rot ? ' transform="rotate(' + rot + ' ' + ix + ' ' + iy + ')"' : '';

      if (shape === 'cylinder' || shape === 'screen_circle') {
        var r = Math.max(2.2, Math.min(iw, id) * 0.5);
        parts.push('<circle cx="' + ix + '" cy="' + iy + '" r="' + r + '" fill="' + escapeBasic(col) + '" fill-opacity="' + (0.28 * op).toFixed(2) + '" stroke="' + escapeBasic(col) + '" stroke-width="1.4"' + tr + '/>');
      } else if (shape === 'ring_stage' || shape === 'screen_ring') {
        var rr = Math.max(4, Math.min(iw, id) * 0.44);
        parts.push('<circle cx="' + ix + '" cy="' + iy + '" r="' + rr + '" fill="none" stroke="' + escapeBasic(col) + '" stroke-width="' + Math.max(2.5, rr * 0.22).toFixed(1) + '" stroke-opacity="' + (0.75 * op).toFixed(2) + '"' + tr + '/>');
      } else if (shape === 'polygon') {
        var pr = Math.max(3, Math.min(iw, id) * 0.5);
        var pts = [];
        for (var p = 0; p < 6; p++) {
          var ang = (Math.PI / 3) * p - Math.PI / 2;
          pts.push((ix + Math.cos(ang) * pr).toFixed(1) + ',' + (iy + Math.sin(ang) * pr).toFixed(1));
        }
        parts.push('<polygon points="' + pts.join(' ') + '" fill="' + escapeBasic(col) + '" fill-opacity="' + (0.28 * op).toFixed(2) + '" stroke="' + escapeBasic(col) + '" stroke-width="1.3"' + tr + '/>');
      } else if (shape === 'runway_t') {
        var barH = Math.max(2.8, id * 0.28);
        var stemW = Math.max(2.6, iw * 0.32);
        parts.push(
          '<g' + tr + '>' +
            '<rect x="' + (ix - stemW * 0.5).toFixed(1) + '" y="' + (iy - id * 0.5).toFixed(1) + '" width="' + stemW.toFixed(1) + '" height="' + id.toFixed(1) + '" fill="' + escapeBasic(col) + '" fill-opacity="0.3" stroke="' + escapeBasic(col) + '" stroke-width="1.2"/>' +
            '<rect x="' + (ix - iw * 0.5).toFixed(1) + '" y="' + (iy + id * 0.5 - barH).toFixed(1) + '" width="' + iw.toFixed(1) + '" height="' + barH.toFixed(1) + '" fill="' + escapeBasic(col) + '" fill-opacity="0.38" stroke="' + escapeBasic(col) + '" stroke-width="1.2"/>' +
          '</g>'
        );
      } else if (shape === 'runway_cross') {
        var armW = Math.max(2.6, iw * 0.28);
        var armD = Math.max(2.6, id * 0.28);
        parts.push(
          '<g' + tr + '>' +
            '<rect x="' + (ix - armW * 0.5).toFixed(1) + '" y="' + (iy - id * 0.5).toFixed(1) + '" width="' + armW.toFixed(1) + '" height="' + id.toFixed(1) + '" fill="' + escapeBasic(col) + '" fill-opacity="0.3" stroke="' + escapeBasic(col) + '" stroke-width="1.2"/>' +
            '<rect x="' + (ix - iw * 0.5).toFixed(1) + '" y="' + (iy - armD * 0.5).toFixed(1) + '" width="' + iw.toFixed(1) + '" height="' + armD.toFixed(1) + '" fill="' + escapeBasic(col) + '" fill-opacity="0.3" stroke="' + escapeBasic(col) + '" stroke-width="1.2"/>' +
          '</g>'
        );
      } else if (item.isLight || shape === 'spotlight' || shape === 'followspot' || shape === 'fx_beam' || shape === 'volumetric' || shape === 'fog') {
        parts.push('<circle cx="' + ix + '" cy="' + iy + '" r="2.2" fill="' + escapeBasic(col) + '" fill-opacity="' + (item.lightEnabled !== false ? '0.92' : '0.32') + '"/>');
      } else if (shape.indexOf('screen') === 0) {
        parts.push('<rect x="' + (ix - iw * 0.5).toFixed(1) + '" y="' + (iy - id * 0.5).toFixed(1) + '" width="' + iw.toFixed(1) + '" height="' + Math.max(2.6, id).toFixed(1) + '" rx="1.2" fill="' + escapeBasic(col) + '" fill-opacity="0.72" stroke="#f8fafc" stroke-opacity="0.55" stroke-width="0.9"' + tr + '/>');
      } else if (shape === 'truss' || shape === 'rig' || shape === 'monumental_frame' || shape === 'tower' || shape === 'light_tower') {
        parts.push('<rect x="' + (ix - iw * 0.5).toFixed(1) + '" y="' + (iy - id * 0.5).toFixed(1) + '" width="' + iw.toFixed(1) + '" height="' + id.toFixed(1) + '" fill="none" stroke="' + escapeBasic(col) + '" stroke-width="1.1" stroke-dasharray="2.4 1.8"' + tr + '/>');
      } else {
        var fillOp = item.isFloor ? (0.34 * op).toFixed(2) : (0.5 * op).toFixed(2);
        parts.push('<rect x="' + (ix - iw * 0.5).toFixed(1) + '" y="' + (iy - id * 0.5).toFixed(1) + '" width="' + iw.toFixed(1) + '" height="' + id.toFixed(1) + '" rx="1.2" fill="' + escapeBasic(col) + '" fill-opacity="' + fillOp + '" stroke="' + escapeBasic(col) + '" stroke-width="1.15"' + tr + '/>');
      }
    }
    return '<svg viewBox="0 0 ' + W + ' ' + H + '" width="100%" height="100%" preserveAspectRatio="xMidYMid meet" fill="none">' + parts.join('') + '</svg>';
  }

  function render2DFallback(el, type, kind, cfg, reasonText) {
    var title = (cfg && cfg.stageName) || (cfg && cfg.title) || (cfg && cfg.profile && (cfg.profile.name || cfg.profile.stageName)) || 'All Starz';
    var accent = (cfg && cfg.accentColor) || '#8b5cf6';
    var isCustomStageBp = kind === 'concert_stage' && cfg && (cfg.stageScene || cfg.explicitEmpty);
    var iconSvg = '';
    var subText = reasonText || 'Aperçu 2D actif';
    if (isCustomStageBp) {
      iconSvg = buildStageBlueprintSvg(cfg, accent);
      var stm = cfg.stageScene && cfg.stageScene.metrics;
      if (stm && (stm.width || stm.depth)) {
        subText = stm.width + '×' + stm.depth + '×' + (stm.height || 0) + 'm · ' + (cfg.stageScene.elements ? cfg.stageScene.elements.length : 0) + ' obj';
      } else if (cfg.explicitEmpty) {
        subText = 'Aucune scène sélectionnée';
      }
    } else if (type === 'avatar') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><circle cx="32" cy="22" r="11" stroke="' + accent + '" stroke-width="2.6"/><path d="M14 54c2-11 9-17 18-17s16 6 18 17" stroke="#f8fafc" stroke-width="2.6" stroke-linecap="round"/><circle cx="32" cy="32" r="28" stroke="rgba(255,255,255,0.14)" stroke-width="1.5"/></svg>';
    } else if (kind === 'trophy') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><path d="M20 14h24v13c0 7-5 13-12 13s-12-6-12-13V14Z" stroke="#facc15" stroke-width="2.6"/><path d="M20 19h-6c0 7 3 11 6 12M44 19h6c0 7-3 11-6 12M32 40v10M22 52h20" stroke="#facc15" stroke-width="2.6" stroke-linecap="round"/></svg>';
    } else if (kind === 'vinyl_album') {
      iconSvg = '<svg viewBox="0 0 64 64" width="48" height="48" fill="none"><rect x="10" y="14" width="32" height="36" rx="4" fill="rgba(255,255,255,0.08)" stroke="' + accent + '" stroke-width="2.2"/><circle cx="42" cy="32" r="15" fill="#0b0c12" stroke="rgba(255,255,255,0.45)" stroke-width="2"/><circle cx="42" cy="32" r="5" fill="' + accent + '"/></svg>';
    } else if (kind === 'headphones') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><path d="M14 35v-4a18 18 0 0 1 36 0v4" stroke="#e2e8f0" stroke-width="2.8" stroke-linecap="round"/><rect x="10" y="33" width="10" height="17" rx="5" fill="' + accent + '"/><rect x="44" y="33" width="10" height="17" rx="5" fill="' + accent + '"/></svg>';
    } else if (kind === 'microphone') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><rect x="24" y="12" width="16" height="26" rx="8" stroke="#f59e0b" stroke-width="2.6"/><path d="M16 32c0 9 7 15 16 15s16-6 16-15M32 47v8M23 55h18" stroke="#f8fafc" stroke-width="2.6" stroke-linecap="round"/></svg>';
    } else if (kind === 'speaker') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><rect x="18" y="10" width="28" height="44" rx="5" stroke="#38bdf8" stroke-width="2.4"/><circle cx="32" cy="22" r="4" stroke="#f8fafc" stroke-width="2"/><circle cx="32" cy="39" r="9" stroke="#f59e0b" stroke-width="2.4"/></svg>';
    } else if (kind === 'concert_stage') {
      iconSvg = '<svg viewBox="0 0 64 64" width="48" height="48" fill="none"><path d="M10 18h44M14 18v28M50 18v28" stroke="#cbd5e1" stroke-width="2.4" stroke-linecap="round"/><rect x="18" y="23" width="28" height="16" rx="2.5" stroke="' + accent + '" stroke-width="2.2"/><path d="M8 46h48l-3 6H11l-3-6Z" fill="rgba(255,255,255,0.12)" stroke="#f8fafc" stroke-width="2"/><path d="M22 18l10 12 10-12" stroke="' + accent + '" stroke-width="1.8" stroke-opacity="0.75"/></svg>';
    } else if (kind === 'vip_pass') {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><rect x="18" y="16" width="28" height="38" rx="4" stroke="' + accent + '" stroke-width="2.4"/><path d="M25 8l7 8 7-8" stroke="#e2e8f0" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/><path d="M24 27h16M24 34h10M24 44h16" stroke="#f8fafc" stroke-width="2.2" stroke-linecap="round"/></svg>';
    } else {
      iconSvg = '<svg viewBox="0 0 64 64" width="46" height="46" fill="none"><rect x="10" y="18" width="44" height="28" rx="5" stroke="' + accent + '" stroke-width="2.4"/><path d="M18 38h28M20 26h6M30 26h6M40 26h6" stroke="#f8fafc" stroke-width="2.4" stroke-linecap="round"/></svg>';
    }

    var stageAttr = isCustomStageBp ? ' data-blueprint-stage-id="' + escapeBasic((cfg && cfg.selectedStageId) || '') + '"' : '';
    el.innerHTML =
      '<div class="three-fallback-card btn-interactive' + (isCustomStageBp ? ' is-stage-blueprint' : '') + '" role="button" tabindex="0"' + stageAttr + '>' +
        '<div class="three-fallback-glow" style="--fb-accent:' + accent + '"></div>' +
        '<div class="three-fallback-icon"' + (isCustomStageBp ? ' style="width:100%;height:76%;max-width:240px"' : '') + '>' + iconSvg + '</div>' +
        '<div class="three-fallback-meta">' +
          '<span class="three-fallback-title">' + escapeBasic(title) + '</span>' +
          '<span class="three-fallback-sub">' + escapeBasic(subText) + '</span>' +
        '</div>' +
      '</div>';

    var card = el.firstElementChild;
    if (card) {
      card.addEventListener('click', function () {
        card.classList.remove('is-pop');
        void card.offsetWidth;
        card.classList.add('is-pop');
      });
    }
  }

  function escapeBasic(str) {
    return String(str || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function disposeRecord(rec) {
    if (!rec || rec.disposed) return;
    rec.disposed = true;
    if (rec.rafId) {
      cancelAnimationFrame(rec.rafId);
      rec.rafId = 0;
    }
    if (intersectionObs && rec.el) {
      try { intersectionObs.unobserve(rec.el); } catch (_) {}
    }
    if (rec.scene) {
      rec.scene.traverse(function (obj) {
        if (obj.isMesh) {
          if (obj.geometry && typeof obj.geometry.dispose === 'function') {
            try { obj.geometry.dispose(); } catch (_) {}
          }
          var mats = Array.isArray(obj.material) ? obj.material : [obj.material];
          for (var i = 0; i < mats.length; i++) {
            var mat = mats[i];
            if (!mat) continue;
            ['map', 'roughnessMap', 'metalnessMap', 'normalMap', 'bumpMap', 'emissiveMap', 'alphaMap', 'aoMap'].forEach(function (texKey) {
              if (mat[texKey] && typeof mat[texKey].dispose === 'function') {
                try { mat[texKey].dispose(); } catch (_) {}
              }
            });
            if (typeof mat.dispose === 'function') {
              try { mat.dispose(); } catch (_) {}
            }
          }
        }
      });
    }
    if (rec.envRT && typeof rec.envRT.dispose === 'function') {
      try { rec.envRT.dispose(); } catch (_) {}
    }
    if (rec.renderer) {
      try { rec.renderer.dispose(); } catch (_) {}
      if (rec.canvas && rec.canvas.parentNode) {
        try { rec.canvas.parentNode.removeChild(rec.canvas); } catch (_) {}
      }
    }
    rec.renderer = null;
    rec.scene = null;
    rec.camera = null;
    rec.subject = null;
  }

  function createWebGLMount(el, type, kind, cfg, priority) {
    var THREE = window.THREE;
    var prefs = window.StarzGraphicsPrefs ? window.StarzGraphicsPrefs.get() : { preset: 'balanced', animations: true, shadows: true };
    var caps = detectWebGLCapabilities();

    if (!THREE || !caps.supported || !prefs.enable3D) {
      render2DFallback(el, type, kind, cfg, !prefs.enable3D ? 'Mode 3D désactivé' : 'Rendu 2D optimisé');
      return null;
    }

    var w = Math.max(120, el.clientWidth || 240);
    var h = Math.max(120, el.clientHeight || 200);
    var maxDpr = window.StarzGraphicsPrefs ? window.StarzGraphicsPrefs.getMaxDpr() : 1.5;
    if (caps.isSoftwareGl) maxDpr = 1;

    var renderer;
    try {
      renderer = new THREE.WebGLRenderer({
        antialias: prefs.preset !== 'performance' && !caps.isSoftwareGl,
        alpha: true,
        powerPreference: prefs.preset === 'ultra' ? 'high-performance' : 'default',
      });
    } catch (_) {
      render2DFallback(el, type, kind, cfg, 'WebGL indisponible');
      return null;
    }

    renderer.setPixelRatio(maxDpr);
    renderer.setSize(w, h, false);
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
    var allowShadows = !!prefs.shadows && !caps.isSoftwareGl && prefs.preset !== 'performance';
    renderer.shadowMap.enabled = allowShadows;
    if (allowShadows) renderer.shadowMap.type = THREE.PCFSoftShadowMap;

    var canvas = renderer.domElement;
    canvas.className = 'three-canvas';
    canvas.style.touchAction = 'pan-y';

    el.innerHTML = '';
    el.appendChild(canvas);

    var hint = el.getAttribute('data-three-hint');
    if (hint) {
      var pill = document.createElement('div');
      pill.className = 'three-hint-badge';
      pill.textContent = hint;
      el.appendChild(pill);
    }

    var scene = new THREE.Scene();

    // Procedural Studio IBL Environment
    var envRT = null;
    if (window.StarzRoomEnvironment && THREE.PMREMGenerator) {
      try {
        var pmrem = new THREE.PMREMGenerator(renderer);
        var roomEnv = new window.StarzRoomEnvironment();
        envRT = pmrem.fromScene(roomEnv, 0.04);
        scene.environment = envRT.texture;
        roomEnv.dispose();
        pmrem.dispose();
      } catch (_) {}
    }

    // 3-point Studio Lighting
    var hemi = new THREE.HemisphereLight(0xf5f3ff, 0x1e1b4b, 0.85);
    scene.add(hemi);

    var keyLight = new THREE.DirectionalLight(0xffffff, 1.55);
    keyLight.position.set(2.8, 4.4, 3.6);
    if (allowShadows) {
      keyLight.castShadow = true;
      keyLight.shadow.mapSize.width = 512;
      keyLight.shadow.mapSize.height = 512;
      keyLight.shadow.camera.near = 0.5;
      keyLight.shadow.camera.far = 14;
      keyLight.shadow.bias = -0.001;
    }
    scene.add(keyLight);

    var accentHex = (cfg && cfg.accentColor) || (type === 'trophy' ? '#f59e0b' : '#8b5cf6');
    var rimLight = new THREE.PointLight(accentHex, 2.2, 8);
    rimLight.position.set(-2.4, 2.2, -2.0);
    scene.add(rimLight);

    // Build subject (3D Object or Avatar)
    var subject = null;
    if (type === 'avatar' && window.StarzThreeAvatars) {
      subject = window.StarzThreeAvatars.buildArtistAvatar3D(cfg.profile || {}, cfg.animState || 'idle');
    } else if (window.StarzThreeAssets) {
      subject = window.StarzThreeAssets.buildObject3D(kind, cfg);
    }

    if (!subject) {
      if (envRT && typeof envRT.dispose === 'function') {
        try { envRT.dispose(); } catch (_) {}
      }
      renderer.dispose();
      render2DFallback(el, type, kind, cfg, 'Objet 3D en chargement');
      return null;
    }

    // Soft grounded contact shadow plane
    if (allowShadows) {
      var shadowPlane = new THREE.Mesh(
        new THREE.CircleGeometry(1.4, 24),
        new THREE.ShadowMaterial({ opacity: 0.28 })
      );
      shadowPlane.rotation.x = -Math.PI / 2;
      shadowPlane.position.y = 0.002;
      shadowPlane.receiveShadow = true;
      scene.add(shadowPlane);
    }

    scene.add(subject);

    // Framing camera based on bounding box
    var camera = new THREE.PerspectiveCamera(36, w / h, 0.1, 40);
    var box = new THREE.Box3().setFromObject(subject);
    var center = new THREE.Vector3();
    var size = new THREE.Vector3();
    box.getCenter(center);
    box.getSize(size);
    var isCustomStage = !!(subject.userData && subject.userData.isCustomStage);
    var maxDim = Math.max(size.x, size.y, size.z, 1.0);
    var dist = (maxDim * 0.72) / Math.tan((36 * Math.PI) / 360);
    if (isCustomStage) {
      camera.position.set(0, center.y + maxDim * 0.42, clamp(dist * 1.24, 2.6, 6.8));
    } else {
      camera.position.set(0, center.y + maxDim * 0.14, clamp(dist * 1.18, 2.4, 5.2));
    }
    camera.lookAt(center.x, center.y, center.z);

    var rec = {
      id: ++mountCounter,
      el: el,
      type: type,
      kind: kind,
      cfg: cfg,
      selectedStageId: (subject.userData && subject.userData.selectedStageId) || el.getAttribute('data-stage-id') || '',
      sig: buildMountSignature(el),
      priority: priority,
      renderer: renderer,
      canvas: canvas,
      scene: scene,
      camera: camera,
      envRT: envRT,
      subject: subject,
      rimLight: rimLight,
      lookCenter: center,
      isVisible: true,
      contextLost: false,
      disposed: false,
      rafId: 0,
      lastTime: performance.now(),
      elapsed: 0,
      yaw: cfg.initialYaw !== undefined ? Number(cfg.initialYaw) : -0.22,
      targetYaw: cfg.initialYaw !== undefined ? Number(cfg.initialYaw) : -0.22,
      pitch: isCustomStage ? 0.14 : 0.06,
      targetPitch: isCustomStage ? 0.14 : 0.06,
      dragging: false,
      tapSpring: 0,
      slowFrames: 0,
      lastCreatedAt: Date.now(),
      w: w,
      h: h,
    };

    // Touch & Pointer Drag + Tap Raycast
    var downX = 0;
    var downY = 0;
    var movedDist = 0;
    var raycaster = new THREE.Raycaster();
    var ndc = new THREE.Vector2();

    canvas.addEventListener('pointerdown', function (e) {
      rec.dragging = true;
      downX = e.clientX;
      downY = e.clientY;
      movedDist = 0;
      rec.lastCreatedAt = Date.now();
    }, { passive: true });

    canvas.addEventListener('pointermove', function (e) {
      if (!rec.dragging) return;
      var dx = e.clientX - downX;
      var dy = e.clientY - downY;
      downX = e.clientX;
      downY = e.clientY;
      movedDist += Math.abs(dx) + Math.abs(dy);
      rec.targetYaw += dx * 0.012;
      rec.targetPitch = clamp(rec.targetPitch + dy * 0.006, -0.28, 0.36);
    }, { passive: true });

    function endPointer(e) {
      if (!rec.dragging) return;
      rec.dragging = false;
      if (movedDist < 10) {
        // Raycast tap interaction!
        var rect = canvas.getBoundingClientRect();
        if (rect.width > 0 && rect.height > 0) {
          ndc.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
          ndc.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
          raycaster.setFromCamera(ndc, rec.camera);
          var hits = raycaster.intersectObject(rec.subject, true);
          if (hits && hits.length > 0) {
            rec.tapSpring = 1.0;
            rec.targetYaw += 0.55;
            if (rec.type === 'avatar' && rec.subject.userData && rec.subject.userData.rig) {
              var curAnim = rec.subject.userData.rig.animState;
              rec.subject.userData.rig.animState = curAnim === 'celebration' ? 'idle' : 'celebration';
            }
            if (window.StarzAnimations && typeof window.StarzAnimations.spawnLikeBurst === 'function') {
              window.StarzAnimations.spawnLikeBurst(canvas, accentHex);
            }
          }
        }
      }
    }

    canvas.addEventListener('pointerup', endPointer, { passive: true });
    canvas.addEventListener('pointercancel', function () { rec.dragging = false; }, { passive: true });

    // WebGL Context Loss / Restore
    canvas.addEventListener('webglcontextlost', function (e) {
      e.preventDefault();
      rec.contextLost = true;
      if (rec.rafId) {
        cancelAnimationFrame(rec.rafId);
        rec.rafId = 0;
      }
      render2DFallback(el, type, kind, cfg, 'Contexte 3D mis en veille');
    }, false);

    canvas.addEventListener('webglcontextrestored', function () {
      rec.contextLost = false;
      scheduleSync();
    }, false);

    if (intersectionObs) {
      try { intersectionObs.observe(el); } catch (_) {}
    }

    function frame(now) {
      if (rec.disposed || rec.contextLost) return;
      rec.rafId = requestAnimationFrame(frame);

      if (!rec.isVisible || document.hidden) {
        rec.lastTime = now;
        return;
      }

      var curPrefs = cachedGfxPrefs;
      // Throttle WebGL to ~30fps on performance preset to save mobile battery/GPU
      if (curPrefs.preset === 'performance' && !rec.dragging && now - rec.lastTime < 32) {
        return;
      }

      // Dynamic resize if container shifted
      var cw = el.clientWidth;
      var ch = el.clientHeight;
      var didResize = false;
      if (cw > 20 && ch > 20 && (Math.abs(cw - rec.w) > 2 || Math.abs(ch - rec.h) > 2)) {
        rec.w = cw;
        rec.h = ch;
        rec.camera.aspect = cw / ch;
        rec.camera.updateProjectionMatrix();
        rec.renderer.setSize(cw, ch, false);
        didResize = true;
      }

      var rawDt = (now - rec.lastTime) * 0.001;
      rec.lastTime = now;
      var dt = Math.min(rawDt > 0 ? rawDt : 0.016, 0.05);
      rec.elapsed += dt;

      // Mobile FPS Guard: auto step-down if sustained heavy lag
      if (rawDt > 0.068 && rawDt < 0.5) {
        rec.slowFrames++;
        if (rec.slowFrames > 45 && window.StarzGraphicsPrefs) {
          rec.slowFrames = 0;
          if (curPrefs.preset === 'ultra' || curPrefs.shadows) {
            window.StarzGraphicsPrefs.update({
              preset: 'performance',
              shadows: false,
              autoDowngraded: true,
            });
          }
        }
      } else {
        rec.slowFrames = Math.max(0, rec.slowFrames - 1);
      }

      var isMoving = rec.dragging || rec.tapSpring > 0.001 || Math.abs(rec.targetYaw - rec.yaw) > 0.001 || Math.abs(rec.targetPitch - rec.pitch) > 0.001;
      if (!curPrefs.animations && !isMoving && !didResize && rec.hasRenderedOnce) {
        return;
      }
      rec.hasRenderedOnce = true;

      var audioInfo = window.StarzAnimations ? window.StarzAnimations.sampleAudioSpectrum(12, now) : { playing: false, beatPulse: 0 };

      // Smooth damped drag rotation + gentle auto-showcase
      if (!rec.dragging && cfg.autoRotate !== false && curPrefs.animations) {
        rec.targetYaw += dt * (audioInfo.playing && kind === 'vinyl_album' ? 0.14 : 0.34);
      }
      rec.yaw += (rec.targetYaw - rec.yaw) * Math.min(1, dt * 8);
      rec.pitch += (rec.targetPitch - rec.pitch) * Math.min(1, dt * 8);

      rec.subject.rotation.y = rec.yaw;
      rec.subject.rotation.x = rec.pitch;

      if (rec.tapSpring > 0) {
        rec.tapSpring = Math.max(0, rec.tapSpring - dt * 2.6);
      }
      if (rec.rimLight) {
        rec.rimLight.intensity = 2.0 + rec.tapSpring * 2.4 + (audioInfo.playing ? audioInfo.beatPulse * 1.4 : 0);
      }

      if (rec.type === 'avatar' && window.StarzThreeAvatars) {
        window.StarzThreeAvatars.updateAvatarAnimation(rec.subject, dt, rec.elapsed, {
          animState: cfg.animState || 'idle',
          tapSpring: rec.tapSpring,
          playing: audioInfo.playing,
          beatPulse: audioInfo.beatPulse,
        });
      } else if (window.StarzThreeAssets) {
        window.StarzThreeAssets.updateObjectAnimation(rec.subject, dt, rec.elapsed, {
          playing: audioInfo.playing,
          beatPulse: audioInfo.beatPulse,
          tapSpring: rec.tapSpring,
        });
      }

      rec.renderer.render(rec.scene, rec.camera);
    }

    rec.rafId = requestAnimationFrame(frame);
    return rec;
  }

  function ensureIntersectionObserver() {
    if (intersectionObs || typeof IntersectionObserver === 'undefined') return;
    intersectionObs = new IntersectionObserver(function (entries) {
      for (var i = 0; i < entries.length; i++) {
        var en = entries[i];
        for (var j = 0; j < activeMounts.length; j++) {
          if (activeMounts[j].el === en.target) {
            activeMounts[j].isVisible = !!en.isIntersecting;
          }
        }
      }
    }, { threshold: 0.05 });
  }

  function syncMountsNow() {
    syncScheduled = false;
    ensureIntersectionObserver();

    var mountEls = document.querySelectorAll('[data-three-mount]');
    var domList = [];
    for (var i = 0; i < mountEls.length; i++) domList.push(mountEls[i]);

    // 1. Dispose any active mount no longer in DOM or whose config signature changed
    var kept = [];
    for (var k = 0; k < activeMounts.length; k++) {
      var rec = activeMounts[k];
      var inDom = document.body.contains(rec.el);
      var sameSig = inDom && buildMountSignature(rec.el) === rec.sig;
      if (!inDom || !sameSig) {
        disposeRecord(rec);
      } else {
        kept.push(rec);
      }
    }
    activeMounts = kept;

    // 2. Determine budget & sort DOM mounts by priority (highest first)
    var maxActive = window.StarzGraphicsPrefs ? window.StarzGraphicsPrefs.getMaxActive3D() : 2;
    var sortedDom = domList.slice().sort(function (a, b) {
      return Number(b.getAttribute('data-three-priority') || 1) - Number(a.getAttribute('data-three-priority') || 1);
    });

    // If over budget, evict lowest-priority active mounts
    if (sortedDom.length > maxActive) {
      var allowedSet = new Set(sortedDom.slice(0, maxActive));
      var nextKept = [];
      for (var m = 0; m < activeMounts.length; m++) {
        if (!allowedSet.has(activeMounts[m].el)) {
          disposeRecord(activeMounts[m]);
        } else {
          nextKept.push(activeMounts[m]);
        }
      }
      activeMounts = nextKept;
    }

    // 3. Mount active 3D up to budget, render 2D fallback for remaining
    for (var idx = 0; idx < sortedDom.length; idx++) {
      var el = sortedDom[idx];
      var alreadyActive = activeMounts.some(function (r) { return r.el === el; });
      if (alreadyActive) continue;

      var type = el.getAttribute('data-three-type') || 'object';
      var kind = el.getAttribute('data-three-kind') || 'vinyl_album';
      var cfg = parseConfig(el);
      var priority = Number(el.getAttribute('data-three-priority') || 1);

      if (activeMounts.length >= maxActive) {
        render2DFallback(el, type, kind, cfg, maxActive === 0 ? '3D désactivée' : 'Aperçu 2D léger');
        continue;
      }

      if (!window.THREE) {
        render2DFallback(el, type, kind, cfg, 'Chargement 3D...');
        continue;
      }

      var newRec = createWebGLMount(el, type, kind, cfg, priority);
      if (newRec) activeMounts.push(newRec);
    }
  }

  var syncTimer = 0;
  function scheduleSync() {
    if (syncScheduled) return;
    syncScheduled = true;
    // Yield one frame + short micro-delay so the 2D screen structure (e.g. Paramètres) paints instantaneously before WebGL shader compile.
    requestAnimationFrame(function () {
      if (syncTimer) clearTimeout(syncTimer);
      syncTimer = setTimeout(function () {
        syncTimer = 0;
        syncMountsNow();
      }, 32);
    });
  }

  function rebuildAllMounts() {
    for (var i = 0; i < activeMounts.length; i++) {
      disposeRecord(activeMounts[i]);
    }
    activeMounts = [];
    scheduleSync();
  }

  var cachedGfxPrefs = window.StarzGraphicsPrefs ? window.StarzGraphicsPrefs.get() : { preset: 'balanced', animations: true, shadows: true, enable3D: true, textureQuality: 'medium' };
  var last3dSig = '';
  if (window.StarzGraphicsPrefs) {
    last3dSig = [cachedGfxPrefs.preset, cachedGfxPrefs.enable3D, cachedGfxPrefs.shadows, cachedGfxPrefs.textureQuality].join('|');
    window.StarzGraphicsPrefs.subscribe(function (np) {
      cachedGfxPrefs = np;
      var nextSig = [np.preset, np.enable3D, np.shadows, np.textureQuality].join('|');
      if (nextSig === last3dSig) return;
      last3dSig = nextSig;
      rebuildAllMounts();
    });
  }

  window.addEventListener('allstarz:three-ready', function () {
    rebuildAllMounts();
  });

  window.Starz3DStage = {
    syncMounts: scheduleSync,
    rebuildAll: rebuildAllMounts,
    getCapabilities: detectWebGLCapabilities,
    getActiveCount: function () { return activeMounts.length; },
    getActiveMountInfo: function () {
      return activeMounts.map(function (r) {
        return { kind: r.kind, selectedStageId: r.selectedStageId || '', sig: r.sig };
      });
    },
    buildStageBlueprintSvg: buildStageBlueprintSvg,
    buildMountSignature: buildMountSignature,
  };
})();
