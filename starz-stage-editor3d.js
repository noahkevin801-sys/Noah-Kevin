/* ==========================================================================
 * ALL STARZ — ALL STAGE Interactive Three.js 3D Builder Viewport
 * Reuses existing window.THREE + window.StarzRoomEnvironment (zero extra engine)
 * Strict ES2019 (no optional chaining / nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  function D() { return global.StarzStageData; }

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function detectWebGL() {
    try {
      var c = document.createElement('canvas');
      var gl = c.getContext('webgl2') || c.getContext('webgl') || c.getContext('experimental-webgl');
      if (!gl) return { ok: false, isSoftware: false };
      var dbg = gl.getExtension('WEBGL_debug_renderer_info');
      var name = dbg ? String(gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) || '') : '';
      var isSw = /SwiftShader|llvmpipe|WARP|Softpipe|Microsoft Basic/i.test(name);
      var ext = gl.getExtension('WEBGL_lose_context');
      if (ext) { try { ext.loseContext(); } catch (_) {} }
      return { ok: true, isSoftware: isSw };
    } catch (_) {
      return { ok: false, isSoftware: false };
    }
  }

  function buildLedCanvas(presetId, artistLabel, opts) {
    var o = opts || {};
    var preset = D() ? D().findLedPreset(presetId) : { id: 'aurora_pulse', a: '#0ea5e9', b: '#8b5cf6', c: '#22d3ee' };
    var colA = o.ledColorA || preset.a || '#38bdf8';
    var colB = o.ledColorB || preset.b || '#1e293b';
    var colC = preset.c || '#070b14';
    var res = o.ledResolution || 'uhd4k';
    var scaleW = res === 'hd' ? 256 : (res === 'qhd' ? 384 : (res === 'tour8k' && !o.isSoft ? 768 : 512));
    var scaleH = Math.round(scaleW * 0.5);
    var canvas = document.createElement('canvas');
    canvas.width = scaleW;
    canvas.height = scaleH;
    var ctx = canvas.getContext('2d');
    if (!ctx) return canvas;

    var sxRatio = scaleW / 512;
    ctx.save();
    ctx.scale(sxRatio, sxRatio);

    var g = ctx.createLinearGradient(0, 0, 512, 256);
    g.addColorStop(0, o.ledColorB ? colB : colC);
    g.addColorStop(0.5, colB);
    g.addColorStop(1, colA);
    ctx.fillStyle = g;
    ctx.fillRect(0, 0, 512, 256);

    if (preset.id === 'neon_grid') {
      ctx.strokeStyle = 'rgba(255,255,255,0.28)';
      ctx.lineWidth = 2;
      for (var gx = 0; gx <= 512; gx += 32) {
        ctx.beginPath(); ctx.moveTo(gx, 0); ctx.lineTo(gx, 256); ctx.stroke();
      }
      for (var gy = 0; gy <= 256; gy += 32) {
        ctx.beginPath(); ctx.moveTo(0, gy); ctx.lineTo(512, gy); ctx.stroke();
      }
      var rg = ctx.createRadialGradient(256, 128, 12, 256, 128, 140);
      rg.addColorStop(0, 'rgba(255,255,255,0.75)');
      rg.addColorStop(0.4, colA + '88');
      rg.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = rg;
      ctx.fillRect(0, 0, 512, 256);
    } else if (preset.id === 'eq_waves') {
      ctx.fillStyle = 'rgba(255,255,255,0.82)';
      for (var bx = 0; bx < 32; bx++) {
        var h = 28 + Math.abs(Math.sin(bx * 0.55) * Math.cos(bx * 0.22)) * 165;
        ctx.fillRect(bx * 16 + 3, 220 - h, 10, h);
      }
    } else if (preset.id === 'starfield') {
      ctx.fillStyle = '#050814';
      ctx.fillRect(0, 0, 512, 256);
      for (var si = 0; si < 110; si++) {
        var sx = (si * 73) % 512;
        var sy = (si * 47 + (si % 5) * 19) % 256;
        var sr = (si % 7 === 0) ? 2.6 : 1.3;
        ctx.fillStyle = si % 4 === 0 ? colA : '#f8fafc';
        ctx.beginPath(); ctx.arc(sx, sy, sr, 0, Math.PI * 2); ctx.fill();
      }
    } else if (preset.id === 'solar_eclipse') {
      ctx.fillStyle = '#09070c';
      ctx.fillRect(0, 0, 512, 256);
      var eg = ctx.createRadialGradient(256, 128, 36, 256, 128, 126);
      eg.addColorStop(0, '#fef08a');
      eg.addColorStop(0.42, o.ledColorA || '#f97316');
      eg.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = eg;
      ctx.beginPath(); ctx.arc(256, 128, 126, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#09070c';
      ctx.beginPath(); ctx.arc(256, 128, 52, 0, Math.PI * 2); ctx.fill();
    } else if (preset.id === 'gold_monolith') {
      ctx.strokeStyle = o.ledColorA ? colA : 'rgba(250,204,21,0.8)';
      ctx.lineWidth = 4;
      ctx.strokeRect(24, 24, 464, 208);
      ctx.beginPath();
      ctx.moveTo(256, 42); ctx.lineTo(340, 128); ctx.lineTo(256, 214); ctx.lineTo(172, 128);
      ctx.closePath(); ctx.stroke();
    } else if (preset.id === 'crimson_beat') {
      ctx.strokeStyle = 'rgba(255,255,255,0.65)';
      ctx.lineWidth = 4;
      ctx.beginPath();
      for (var wx = 0; wx <= 512; wx += 8) {
        var wy = 128 + Math.sin(wx * 0.045) * 58 * Math.sin((wx / 512) * Math.PI);
        if (wx === 0) ctx.moveTo(wx, wy); else ctx.lineTo(wx, wy);
      }
      ctx.stroke();
    } else if (preset.id === 'aurora_pulse') {
      var ag = ctx.createRadialGradient(170, 120, 10, 260, 130, 260);
      ag.addColorStop(0, 'rgba(255,255,255,0.55)');
      ag.addColorStop(0.5, (o.ledColorA || colC) + 'aa');
      ag.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = ag;
      ctx.fillRect(0, 0, 512, 256);
    }

    // LED pixel scanline sheen proportional to resolution
    var scanStep = res === 'hd' ? 8 : (res === 'qhd' ? 6 : 4);
    ctx.fillStyle = res === 'hd' ? 'rgba(0,0,0,0.18)' : 'rgba(0,0,0,0.09)';
    for (var sy2 = 0; sy2 < 256; sy2 += scanStep) {
      ctx.fillRect(0, sy2, 512, 1);
    }

    var customTxt = o.ledCustomText ? String(o.ledCustomText).trim().slice(0, 28) : '';
    if (customTxt || preset.id === 'clean_title' || preset.id === 'gold_monolith') {
      var label = String(customTxt || artistLabel || 'ALL STARZ').toUpperCase().slice(0, 22);
      ctx.fillStyle = 'rgba(255,255,255,0.94)';
      ctx.shadowColor = 'rgba(0,0,0,0.65)';
      ctx.shadowBlur = 10;
      ctx.font = label.length > 14 ? '800 28px system-ui, -apple-system, sans-serif' : '800 40px system-ui, -apple-system, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(label, 256, 128);
    }
    ctx.restore();
    return canvas;
  }

  function evalEasing(t, easing) {
    if (easing === 'linear') return t;
    if (easing === 'easeOut') return 1 - Math.pow(1 - t, 3);
    if (easing === 'bounce') {
      var s = Math.sin(t * Math.PI);
      return Math.pow(s, 0.8) * (1 - 0.15 * Math.cos(t * Math.PI * 3));
    }
    // easeInOut
    return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;
  }

  function render2DFallback(container, scene, onSelect) {
    var els = scene && Array.isArray(scene.elements) ? scene.elements : [];
    var rects = els.map(function (el) {
      var cx = 180 + (Number(el.x) || 0) * 8;
      var cy = 115 + (Number(el.z) || 0) * 5.2 - (Number(el.y) || 0) * 4.5;
      var rw = Math.max(8, (Number(el.w) || 2) * 7);
      var rh = Math.max(6, (Number(el.h) || 1) * 5);
      var col = el.color || '#38bdf8';
      return '<rect x="' + (cx - rw * 0.5).toFixed(1) + '" y="' + (cy - rh * 0.5).toFixed(1) + '" width="' + rw.toFixed(1) + '" height="' + rh.toFixed(1) + '" rx="2" fill="' + col + '" fill-opacity="0.72" stroke="#f8fafc" stroke-opacity="0.45" stroke-width="0.9" data-el-id="' + el.id + '" style="cursor:pointer"/>';
    }).join('');
    container.innerHTML =
      '<div class="allstage-fallback-2d">' +
        '<svg viewBox="0 0 360 220" width="100%" height="100%" role="img" aria-label="Aperçu scène 2D">' +
          '<defs><linearGradient id="as2dbg" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#0a0e1a"/><stop offset="100%" stop-color="#141a2b"/></linearGradient></defs>' +
          '<rect width="360" height="220" fill="url(#as2dbg)"/>' +
          '<ellipse cx="180" cy="145" rx="145" ry="42" fill="#1e293b" fill-opacity="0.35" stroke="rgba(148,163,184,0.2)"/>' +
          rects +
          '<text x="14" y="20" fill="#94a3b8" font-size="10" font-family="sans-serif">Mode schéma 2D (WebGL indisponible)</text>' +
        '</svg>' +
      '</div>';
    if (onSelect) {
      var svg = container.querySelector('svg');
      if (svg) {
        svg.addEventListener('click', function (ev) {
          var id = ev.target && ev.target.getAttribute ? ev.target.getAttribute('data-el-id') : null;
          onSelect(id || null);
        });
      }
    }
  }

  function createEditor(container, options) {
    if (!container) return null;
    var opts = options || {};
    var THREE = global.THREE;
    var glCap = detectWebGL();
    var currentScene = opts.scene || null;
    var selectedIds = Array.isArray(opts.selectedIds) ? opts.selectedIds.slice() : (opts.selectedId ? [opts.selectedId] : []);
    var showGrid = opts.showGrid !== false;
    var showAxes = !!opts.showAxes;
    var previewMode = !!opts.previewMode;
    var showroomEnv = opts.showroomEnv || (currentScene && currentScene.showroomEnv) || 'arena';
    var manipMode = opts.manipMode || 'camera';
    var snapGrid = opts.snapGrid !== false;
    var gridSize = Number(opts.gridSize) || 0.5;
    var artistLabel = opts.artistLabel || 'ALL STARZ';
    var onSelect = typeof opts.onSelect === 'function' ? opts.onSelect : null;
    var onTransformChange = typeof opts.onTransformChange === 'function' ? opts.onTransformChange : null;
    var onMotionTick = typeof opts.onMotionTick === 'function' ? opts.onMotionTick : null;
    var motionState = {
      playing: !!(opts.motionPlaying),
      time: Number(opts.motionTime) || 0,
      duration: 20,
    };

    if (!THREE || !glCap.ok) {
      render2DFallback(container, currentScene, onSelect);
      return {
        isWebGL: false,
        updateScene: function (sc, selId) { currentScene = sc; selectedIds = Array.isArray(selId) ? selId.slice() : (selId ? [selId] : []); render2DFallback(container, sc, onSelect); },
        setSelected: function (selId) { selectedIds = selId ? [selId] : []; },
        setSelection: function (ids) { selectedIds = Array.isArray(ids) ? ids.slice() : []; },
        setOptions: function () {},
        setManipMode: function (m) { manipMode = m || 'camera'; },
        setShowroomEnv: function (env) { showroomEnv = env || 'arena'; },
        setMotionState: function (st) { if (st) Object.assign(motionState, st); },
        getMotionTime: function () { return motionState.time; },
        setCameraPreset: function () {},
        focusSelected: function () {},
        captureThumbnail: function () { return ''; },
        resize: function () {},
        dispose: function () { container.innerHTML = ''; },
      };
    }

    var isSoft = !!glCap.isSoftware || !!opts.lowPower;
    var renderer = new THREE.WebGLRenderer({
      antialias: !isSoft,
      alpha: false,
      powerPreference: isSoft ? 'low-power' : 'high-performance',
      preserveDrawingBuffer: true,
    });
    renderer.setPixelRatio(Math.min(global.devicePixelRatio || 1, isSoft ? 1 : 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
    renderer.shadowMap.enabled = !isSoft;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;

    var w = Math.max(240, container.clientWidth || 360);
    var h = Math.max(200, container.clientHeight || 300);
    renderer.setSize(w, h, false);
    renderer.domElement.className = 'allstage-canvas';
    renderer.domElement.style.width = '100%';
    renderer.domElement.style.height = '100%';
    renderer.domElement.style.display = 'block';
    renderer.domElement.style.touchAction = 'none';
    container.innerHTML = '';
    container.appendChild(renderer.domElement);

    var scene = new THREE.Scene();
    scene.background = new THREE.Color('#060913');
    scene.fog = new THREE.FogExp2('#060913', 0.018);

    var envRT = null;
    if (global.StarzRoomEnvironment && THREE.PMREMGenerator) {
      try {
        var pmrem = new THREE.PMREMGenerator(renderer);
        var roomEnv = new global.StarzRoomEnvironment();
        envRT = pmrem.fromScene(roomEnv, 0.04);
        scene.environment = envRT.texture;
        if (roomEnv.dispose) roomEnv.dispose();
        pmrem.dispose();
      } catch (_) {}
    }

    var camera = new THREE.PerspectiveCamera(44, w / h, 0.25, 160);
    var camState = {
      theta: 0.42,
      phi: 1.08,
      radius: 28,
      tx: 0,
      ty: 2.8,
      tz: 0,
    };
    var camTarget = {
      theta: 0.42,
      phi: 1.08,
      radius: 28,
      tx: 0,
      ty: 2.8,
      tz: 0,
    };

    function applyCamera() {
      var sp = Math.sin(camState.phi);
      camera.position.set(
        camState.tx + camState.radius * sp * Math.sin(camState.theta),
        camState.ty + camState.radius * Math.cos(camState.phi),
        camState.tz + camState.radius * sp * Math.cos(camState.theta)
      );
      camera.lookAt(camState.tx, camState.ty, camState.tz);
    }
    applyCamera();

    // Arena Base Lighting Rig
    var hemiLight = new THREE.HemisphereLight('#c7d2fe', '#0b101f', 0.55);
    scene.add(hemiLight);

    var keyLight = new THREE.DirectionalLight('#f8fafc', 1.55);
    keyLight.position.set(16, 26, 20);
    keyLight.castShadow = !isSoft;
    if (!isSoft) {
      keyLight.shadow.mapSize.width = 1024;
      keyLight.shadow.mapSize.height = 1024;
      keyLight.shadow.camera.near = 4;
      keyLight.shadow.camera.far = 75;
      keyLight.shadow.camera.left = -22;
      keyLight.shadow.camera.right = 22;
      keyLight.shadow.camera.top = 22;
      keyLight.shadow.camera.bottom = -22;
      keyLight.shadow.bias = -0.0005;
    }
    scene.add(keyLight);

    var rimLightA = new THREE.DirectionalLight('#38bdf8', 0.85);
    rimLightA.position.set(-20, 12, -16);
    scene.add(rimLightA);

    var rimLightB = new THREE.DirectionalLight('#a855f7', 0.65);
    rimLightB.position.set(20, 10, -14);
    scene.add(rimLightB);

    // Arena Ground Floor
    var floorGeo = new THREE.CircleGeometry(48, 48);
    var floorMat = new THREE.MeshStandardMaterial({ color: '#0a0f1c', roughness: 0.78, metalness: 0.18 });
    var floorMesh = new THREE.Mesh(floorGeo, floorMat);
    floorMesh.rotation.x = -Math.PI / 2;
    floorMesh.position.y = -0.02;
    floorMesh.receiveShadow = !isSoft;
    scene.add(floorMesh);

    var gridHelper = new THREE.GridHelper(44, 44, '#38bdf8', '#1e293b');
    gridHelper.position.y = 0.01;
    gridHelper.visible = showGrid && !previewMode;
    scene.add(gridHelper);

    var axesHelper = new THREE.AxesHelper(6);
    axesHelper.position.y = 0.04;
    axesHelper.visible = showAxes && !previewMode;
    scene.add(axesHelper);

    // Stage dynamic group, showroom frame & caches
    var showroomGroup = new THREE.Group();
    scene.add(showroomGroup);
    var showroomResources = [];
    var stageGroup = new THREE.Group();
    scene.add(stageGroup);
    var lightGroup = new THREE.Group();
    scene.add(lightGroup);
    var objectMap = {};
    var elementDataMap = {};
    var textureCache = {};
    var textureOrder = [];
    var disposedResources = [];
    var selectionBoxPool = [];
    var dummyBoxMesh = new THREE.Mesh(new THREE.BoxGeometry(1, 1, 1));
    function ensureBoxHelper(index) {
      while (selectionBoxPool.length <= index) {
        var bh = new THREE.BoxHelper(dummyBoxMesh, 0x38bdf8);
        bh.visible = false;
        scene.add(bh);
        selectionBoxPool.push(bh);
      }
      return selectionBoxPool[index];
    }

    var maxAniso = 1;
    try { maxAniso = Math.min(8, renderer.capabilities.getMaxAnisotropy() || 1); } catch (_) {}

    function getLedTexture(presetId, el) {
      var opt = el || {};
      var key = [presetId || 'aurora_pulse', artistLabel, opt.ledColorA || '', opt.ledColorB || '', opt.ledCustomText || '', opt.ledResolution || 'uhd4k'].join('|');
      if (textureCache[key]) return textureCache[key];
      if (textureOrder.length >= 24) {
        var oldest = textureOrder.shift();
        if (textureCache[oldest]) {
          try { textureCache[oldest].dispose(); } catch (_) {}
          delete textureCache[oldest];
        }
      }
      var c = buildLedCanvas(presetId, artistLabel, {
        ledColorA: opt.ledColorA,
        ledColorB: opt.ledColorB,
        ledCustomText: opt.ledCustomText,
        ledResolution: opt.ledResolution,
        isSoft: isSoft,
      });
      var tex = new THREE.CanvasTexture(c);
      tex.colorSpace = THREE.SRGBColorSpace;
      tex.anisotropy = maxAniso;
      textureCache[key] = tex;
      textureOrder.push(key);
      return tex;
    }

    function clearShowroom() {
      while (showroomGroup.children.length > 0) showroomGroup.remove(showroomGroup.children[0]);
      for (var i = 0; i < showroomResources.length; i++) {
        try { showroomResources[i].dispose(); } catch (_) {}
      }
      showroomResources = [];
    }

    function buildShowroomFrame(envId) {
      clearShowroom();
      var env = D() && D().findShowroomEnv ? D().findShowroomEnv(envId) : { id: 'arena', bg: '#060913', fog: '#060913', fogDensity: 0.016, floor: '#0a0f1c' };
      floorMat.color.set(env.floor || '#0a0f1c');
      var wallMat = new THREE.MeshStandardMaterial({ color: '#111827', roughness: 0.9, metalness: 0.12, side: THREE.DoubleSide });
      var lineMat = new THREE.MeshBasicMaterial({ color: '#38bdf8', transparent: true, opacity: 0.22 });
      showroomResources.push(wallMat, lineMat);
      var track = function (geo, mat, x, y, z, rx, ry, rz) {
        showroomResources.push(geo);
        var m = new THREE.Mesh(geo, mat);
        m.position.set(x || 0, y || 0, z || 0);
        if (rx) m.rotation.x = rx;
        if (ry) m.rotation.y = ry;
        if (rz) m.rotation.z = rz;
        showroomGroup.add(m);
        return m;
      };
      if (env.id === 'theater' || env.id === 'indoor') {
        var tw = env.id === 'indoor' ? 28 : 34;
        var td = env.id === 'indoor' ? 22 : 28;
        track(new THREE.PlaneGeometry(tw, 15), wallMat, 0, 7.5, -13.5, 0, 0, 0);
        track(new THREE.PlaneGeometry(td, 15), wallMat, -tw * 0.5, 7.5, 0, 0, Math.PI * 0.5, 0);
        track(new THREE.PlaneGeometry(td, 15), wallMat, tw * 0.5, 7.5, 0, 0, -Math.PI * 0.5, 0);
        track(new THREE.BoxGeometry(tw, 0.35, 0.35), lineMat, 0, 14.5, -13.2);
      } else if (env.id === 'arena') {
        var ringGeo = new THREE.CylinderGeometry(31, 33, 6.5, 40, 1, true);
        showroomResources.push(ringGeo);
        var ringMat = new THREE.MeshStandardMaterial({ color: '#0d1526', roughness: 0.85, metalness: 0.2, side: THREE.BackSide });
        showroomResources.push(ringMat);
        var bowl = new THREE.Mesh(ringGeo, ringMat);
        bowl.position.y = 3.2;
        showroomGroup.add(bowl);
        track(new THREE.TorusGeometry(30.8, 0.14, 6, 48), lineMat, 0, 6.2, 0, Math.PI * 0.5, 0, 0);
      } else if (env.id === 'stadium') {
        var pitchLine = new THREE.MeshBasicMaterial({ color: '#22c55e', transparent: true, opacity: 0.2 });
        showroomResources.push(pitchLine);
        track(new THREE.RingGeometry(24, 24.3, 48), pitchLine, 0, 0.02, 0, -Math.PI * 0.5, 0, 0);
        var stGeo = new THREE.CylinderGeometry(41, 44, 12, 48, 1, true);
        showroomResources.push(stGeo);
        var stMat = new THREE.MeshStandardMaterial({ color: '#0e172a', roughness: 0.9, side: THREE.BackSide });
        showroomResources.push(stMat);
        var tier = new THREE.Mesh(stGeo, stMat);
        tier.position.y = 6.0;
        showroomGroup.add(tier);
      } else if (env.id === 'festival') {
        var horizon = new THREE.MeshBasicMaterial({ color: '#6366f1', transparent: true, opacity: 0.14, side: THREE.DoubleSide });
        showroomResources.push(horizon);
        track(new THREE.TorusGeometry(28, 0.25, 8, 40, Math.PI), horizon, 0, 0, -14);
        track(new THREE.RingGeometry(18, 18.25, 48), lineMat, 0, 0.02, 0, -Math.PI * 0.5, 0, 0);
      }
    }

    function makeMaterial(el, forceColor) {
      var spec = D() ? D().findMaterial(el.material) : { roughness: 0.65, metalness: 0.25, opacity: 1, emissive: 0 };
      var col = new THREE.Color(forceColor || el.color || '#38bdf8');
      var op = clamp(Number(el.opacity !== undefined ? el.opacity : spec.opacity), 0.2, 1);
      var mat = new THREE.MeshStandardMaterial({
        color: col,
        roughness: spec.roughness,
        metalness: spec.metalness,
        transparent: op < 0.99,
        opacity: op,
      });
      if (spec.emissive > 0 && el.lightEnabled !== false) {
        mat.emissive = col.clone();
        mat.emissiveIntensity = spec.emissive * clamp(Number(el.lightIntensity || 1), 0.2, 2.5);
      }
      disposedResources.push(mat);
      return mat;
    }

    function addMesh(parent, geo, mat, x, y, z, rx, ry, rz) {
      disposedResources.push(geo);
      var mesh = new THREE.Mesh(geo, mat);
      mesh.position.set(x || 0, y || 0, z || 0);
      if (rx) mesh.rotation.x = rx;
      if (ry) mesh.rotation.y = ry;
      if (rz) mesh.rotation.z = rz;
      mesh.castShadow = !isSoft;
      mesh.receiveShadow = !isSoft;
      parent.add(mesh);
      return mesh;
    }

    function buildElementMesh(el) {
      var spec = D() ? D().getCatalogItem(el.type) : { shape: 'box' };
      var grp = new THREE.Group();
      grp.userData.elementId = el.id;
      var w = clamp(Number(el.w) || 2, 0.25, 42);
      var h = clamp(Number(el.h) || 1, 0.2, 24);
      var d = clamp(Number(el.d) || 1, 0.2, 34);
      var mat = makeMaterial(el);
      var metalMat = new THREE.MeshStandardMaterial({ color: '#64748b', roughness: 0.36, metalness: 0.85 });
      disposedResources.push(metalMat);

      if (spec.shape === 'cylinder') {
        addMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.52, h, 36), mat, 0, 0, 0);
        var ringMat = new THREE.MeshStandardMaterial({ color: '#38bdf8', emissive: '#38bdf8', emissiveIntensity: 0.9, roughness: 0.25 });
        disposedResources.push(ringMat);
        addMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.055, 8, 40), ringMat, 0, h * 0.45, 0, Math.PI / 2, 0, 0);
      } else if (spec.shape === 'polygon') {
        addMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.52, h, 8), mat, 0, 0, 0, 0, Math.PI / 8, 0);
        var polyRing = new THREE.MeshStandardMaterial({ color: '#38bdf8', emissive: '#38bdf8', emissiveIntensity: 0.75, roughness: 0.25 });
        disposedResources.push(polyRing);
        addMesh(grp, new THREE.TorusGeometry(w * 0.49, 0.055, 6, 8), polyRing, 0, h * 0.46, 0, Math.PI / 2, 0, Math.PI / 8);
      } else if (spec.shape === 'runway_t') {
        addMesh(grp, new THREE.BoxGeometry(Math.min(w * 0.34, 4), h, d * 0.76), mat, 0, 0, -d * 0.12);
        addMesh(grp, new THREE.BoxGeometry(w, h, Math.min(d * 0.32, 3.8)), mat, 0, 0, d * 0.34);
        var tTrim = new THREE.MeshStandardMaterial({ color: '#38bdf8', emissive: '#38bdf8', emissiveIntensity: 0.65 });
        disposedResources.push(tTrim);
        addMesh(grp, new THREE.BoxGeometry(w, 0.08, 0.08), tTrim, 0, h * 0.46, d * 0.5);
      } else if (spec.shape === 'runway_cross') {
        addMesh(grp, new THREE.BoxGeometry(Math.min(w * 0.28, 3.6), h, d), mat, 0, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(w, h, Math.min(d * 0.28, 3.6)), mat, 0, 0, 0);
      } else if (spec.shape === 'multilevel') {
        addMesh(grp, new THREE.BoxGeometry(w, h * 0.46, d), mat, 0, -h * 0.27, 0);
        addMesh(grp, new THREE.BoxGeometry(w * 0.76, h * 0.54, d * 0.58), mat, 0, h * 0.23, -d * 0.2);
        var mlTrim = new THREE.MeshStandardMaterial({ color: '#38bdf8', emissive: '#38bdf8', emissiveIntensity: 0.75 });
        disposedResources.push(mlTrim);
        addMesh(grp, new THREE.BoxGeometry(w, 0.08, 0.08), mlTrim, 0, -h * 0.04, d * 0.5);
        addMesh(grp, new THREE.BoxGeometry(w * 0.76, 0.08, 0.08), mlTrim, 0, h * 0.48, d * 0.09);
      } else if (spec.shape === 'ring_stage') {
        var rsGeo = new THREE.TorusGeometry(w * 0.38, Math.max(1.2, w * 0.13), 8, 40);
        addMesh(grp, rsGeo, mat, 0, 0, 0, Math.PI / 2, 0, 0);
        var rsTrim = new THREE.MeshStandardMaterial({ color: '#38bdf8', emissive: '#38bdf8', emissiveIntensity: 0.85 });
        disposedResources.push(rsTrim);
        addMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.06, 8, 40), rsTrim, 0, h * 0.44, 0, Math.PI / 2, 0, 0);
        addMesh(grp, new THREE.TorusGeometry(w * 0.25, 0.06, 8, 32), rsTrim, 0, h * 0.44, 0, Math.PI / 2, 0, 0);
      } else if (spec.shape === 'moving_platform') {
        addMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.5, h, 32), mat, 0, 0, 0);
        var mpRing = new THREE.MeshStandardMaterial({ color: '#facc15', emissive: '#facc15', emissiveIntensity: 1.0, roughness: 0.2 });
        disposedResources.push(mpRing);
        addMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.07, 8, 32), mpRing, 0, h * 0.42, 0, Math.PI / 2, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(w * 0.88, 0.06, 0.16), mpRing, 0, h * 0.51, 0);
      } else if (spec.shape === 'stairs') {
        var steps = 5;
        for (var st = 0; st < steps; st++) {
          var sh = h * ((st + 1) / steps);
          var sz = -d * 0.5 + (d / steps) * (st + 0.5);
          addMesh(grp, new THREE.BoxGeometry(w, sh, d / steps), mat, 0, -h * 0.5 + sh * 0.5, sz);
        }
      } else if (spec.shape === 'stairs_curved') {
        var cSteps = 6;
        for (var cs = 0; cs < cSteps; cs++) {
          var csh = h * ((cs + 1) / cSteps);
          var ang = ((cs / (cSteps - 1)) - 0.5) * 0.9;
          addMesh(grp, new THREE.BoxGeometry(w * 0.65, csh, d * 0.26), mat, Math.sin(ang) * w * 0.24, -h * 0.5 + csh * 0.5, Math.cos(ang) * d * 0.35 - d * 0.2, 0, -ang * 0.7, 0);
        }
      } else if (spec.shape === 'ramp') {
        var rampMesh = addMesh(grp, new THREE.BoxGeometry(w, Math.max(0.18, h * 0.22), Math.sqrt(d * d + h * h)), mat, 0, 0, 0);
        rampMesh.rotation.x = Math.atan2(h, d);
      } else if (spec.shape === 'truss') {
        addMesh(grp, new THREE.BoxGeometry(0.65, h, d), metalMat, -w * 0.5 + 0.32, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(0.65, h, d), metalMat, w * 0.5 - 0.32, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(w, 0.65, d), mat, 0, h * 0.5 - 0.32, 0);
        var barCount = Math.max(3, Math.floor(w / 2.2));
        for (var tb = 0; tb < barCount; tb++) {
          var bx = -w * 0.45 + (w * 0.9 * tb) / Math.max(1, barCount - 1);
          addMesh(grp, new THREE.BoxGeometry(0.14, 0.85, 0.14), metalMat, bx, h * 0.5 - 0.32, d * 0.42, 0, 0, tb % 2 === 0 ? 0.55 : -0.55);
        }
      } else if (spec.shape === 'monumental_frame') {
        addMesh(grp, new THREE.BoxGeometry(1.4, h, d), metalMat, -w * 0.48, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(1.4, h, d), metalMat, w * 0.48, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(w, 1.3, d), mat, 0, h * 0.46, 0);
        addMesh(grp, new THREE.TorusGeometry(w * 0.46, 0.55, 10, 40, Math.PI), mat, 0, -h * 0.15, 0);
      } else if (spec.shape === 'rig') {
        addMesh(grp, new THREE.BoxGeometry(w, 0.36, 0.36), mat, 0, 0, -d * 0.5);
        addMesh(grp, new THREE.BoxGeometry(w, 0.36, 0.36), mat, 0, 0, d * 0.5);
        addMesh(grp, new THREE.BoxGeometry(0.36, 0.36, d), metalMat, -w * 0.5, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(0.36, 0.36, d), metalMat, w * 0.5, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(0.28, 0.28, d), metalMat, 0, 0, 0);
      } else if (spec.shape === 'tower') {
        var isLight = !!spec.isLight && el.lightEnabled !== false;
        addMesh(grp, new THREE.BoxGeometry(w * 0.42, h, d * 0.42), isLight ? mat : metalMat, -w * 0.28, 0, -d * 0.28);
        addMesh(grp, new THREE.BoxGeometry(w * 0.42, h, d * 0.42), metalMat, w * 0.28, 0, d * 0.28);
        addMesh(grp, new THREE.BoxGeometry(w, 0.28, d), metalMat, 0, h * 0.5 - 0.14, 0);
        addMesh(grp, new THREE.BoxGeometry(w, 0.28, d), metalMat, 0, -h * 0.5 + 0.14, 0);
      } else if (spec.shape === 'light_tower') {
        addMesh(grp, new THREE.BoxGeometry(w * 0.65, h, d * 0.65), metalMat, 0, 0, 0);
        var ltGlow = new THREE.MeshStandardMaterial({
          color: el.color || '#38bdf8',
          emissive: el.color || '#38bdf8',
          emissiveIntensity: el.lightEnabled === false ? 0.08 : clamp(Number(el.lightIntensity || 1.6), 0.3, 2.5),
        });
        disposedResources.push(ltGlow);
        addMesh(grp, new THREE.BoxGeometry(w * 0.18, h * 0.9, d * 0.85), ltGlow, -w * 0.22, 0, 0);
        addMesh(grp, new THREE.BoxGeometry(w * 0.18, h * 0.9, d * 0.85), ltGlow, w * 0.22, 0, 0);
      } else if (spec.shape === 'screen' || spec.shape === 'screen_floor') {
        var tex = getLedTexture(el.ledPreset || 'aurora_pulse', el);
        var ledBr = clamp(Number(el.ledBrightness !== undefined ? el.ledBrightness : 1.0), 0.2, 2.0);
        var ledMat = new THREE.MeshStandardMaterial({
          map: tex,
          emissive: new THREE.Color('#ffffff'),
          emissiveMap: tex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : (0.95 * ledBr),
          roughness: 0.24,
          metalness: 0.15,
        });
        disposedResources.push(ledMat);
        var backMat = new THREE.MeshStandardMaterial({ color: '#0c1018', roughness: 0.72, metalness: 0.55 });
        disposedResources.push(backMat);
        if (spec.shape === 'screen_floor') {
          addMesh(grp, new THREE.BoxGeometry(w, h, d), backMat, 0, -0.02, 0);
          var flMesh = addMesh(grp, new THREE.PlaneGeometry(w * 0.96, d * 0.96), ledMat, 0, h * 0.5 + 0.02, 0, -Math.PI / 2, 0, 0);
          flMesh.castShadow = false;
        } else {
          addMesh(grp, new THREE.BoxGeometry(w, h, d), backMat, 0, 0, 0);
          var scrMesh = addMesh(grp, new THREE.PlaneGeometry(w * 0.94, h * 0.92), ledMat, 0, 0, d * 0.5 + 0.03);
          scrMesh.castShadow = false;
        }
      } else if (spec.shape === 'screen_transparent') {
        var trTex = getLedTexture(el.ledPreset || 'starfield', el);
        var trOp = clamp(Number(el.opacity !== undefined ? el.opacity : 0.62), 0.25, 0.92);
        var trMat = new THREE.MeshStandardMaterial({
          map: trTex,
          emissive: new THREE.Color(el.color || '#67e8f9'),
          emissiveMap: trTex,
          emissiveIntensity: el.lightEnabled === false ? 0.06 : 0.9 * clamp(Number(el.ledBrightness || 1), 0.2, 2.0),
          transparent: true,
          opacity: trOp,
          side: THREE.DoubleSide,
          roughness: 0.15,
        });
        disposedResources.push(trMat);
        var trScr = addMesh(grp, new THREE.PlaneGeometry(w, h), trMat, 0, 0, 0);
        trScr.castShadow = false;
        addMesh(grp, new THREE.BoxGeometry(w, 0.12, 0.2), metalMat, 0, h * 0.5, 0);
        addMesh(grp, new THREE.BoxGeometry(w, 0.12, 0.2), metalMat, 0, -h * 0.5, 0);
      } else if (spec.shape === 'screen_monumental') {
        var mTex = getLedTexture(el.ledPreset || 'aurora_pulse', el);
        var mBr = clamp(Number(el.ledBrightness !== undefined ? el.ledBrightness : 1.0), 0.2, 2.0);
        var mMat = new THREE.MeshStandardMaterial({
          map: mTex,
          emissive: new THREE.Color('#ffffff'),
          emissiveMap: mTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : (1.0 * mBr),
          roughness: 0.2,
          side: THREE.DoubleSide,
        });
        var mBack = new THREE.MeshStandardMaterial({ color: '#090d16', roughness: 0.78, metalness: 0.5 });
        disposedResources.push(mMat, mBack);
        addMesh(grp, new THREE.BoxGeometry(w * 0.56, h, 0.4), mBack, 0, 0, -0.2);
        addMesh(grp, new THREE.PlaneGeometry(w * 0.54, h * 0.95), mMat, 0, 0, 0.05);
        addMesh(grp, new THREE.BoxGeometry(w * 0.26, h * 0.92, 0.36), mBack, -w * 0.38, -h * 0.03, 1.0, 0, 0.35, 0);
        addMesh(grp, new THREE.PlaneGeometry(w * 0.25, h * 0.88), mMat, -w * 0.37, -h * 0.03, 1.22, 0, 0.35, 0);
        addMesh(grp, new THREE.BoxGeometry(w * 0.26, h * 0.92, 0.36), mBack, w * 0.38, -h * 0.03, 1.0, 0, -0.35, 0);
        addMesh(grp, new THREE.PlaneGeometry(w * 0.25, h * 0.88), mMat, w * 0.37, -h * 0.03, 1.22, 0, -0.35, 0);
      } else if (spec.shape === 'screen_curved') {
        var cTex = getLedTexture(el.ledPreset || 'aurora_pulse', el);
        var cBr = clamp(Number(el.ledBrightness !== undefined ? el.ledBrightness : 1.0), 0.2, 2.0);
        var cMat = new THREE.MeshStandardMaterial({
          map: cTex,
          emissive: new THREE.Color('#ffffff'),
          emissiveMap: cTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : (0.95 * cBr),
          roughness: 0.22,
          side: THREE.DoubleSide,
        });
        disposedResources.push(cMat);
        var radius = Math.max(4, w * 0.72);
        var thetaLen = clamp(w / radius, 0.7, 1.9);
        var curveGeo = new THREE.CylinderGeometry(radius, radius, h, 36, 1, true, Math.PI - thetaLen * 0.5, thetaLen);
        disposedResources.push(curveGeo);
        var curveMesh = new THREE.Mesh(curveGeo, cMat);
        curveMesh.position.z = radius - d * 0.65;
        grp.add(curveMesh);
      } else if (spec.shape === 'screen_circle') {
        var cirTex = getLedTexture(el.ledPreset || 'solar_eclipse', el);
        var cirBr = clamp(Number(el.ledBrightness !== undefined ? el.ledBrightness : 1.0), 0.2, 2.0);
        var cirMat = new THREE.MeshStandardMaterial({
          map: cirTex,
          emissive: new THREE.Color('#ffffff'),
          emissiveMap: cirTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : (0.92 * cirBr),
          roughness: 0.25,
        });
        disposedResources.push(cirMat);
        addMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.22, 12, 42), metalMat, 0, 0, 0);
        addMesh(grp, new THREE.CircleGeometry(w * 0.48, 36), cirMat, 0, 0, 0.14);
      } else if (spec.shape === 'screen_ring') {
        var rTex = getLedTexture(el.ledPreset || 'starfield', el);
        var rBr = clamp(Number(el.ledBrightness !== undefined ? el.ledBrightness : 1.0), 0.2, 2.0);
        var rMat = new THREE.MeshStandardMaterial({
          map: rTex,
          emissive: new THREE.Color('#ffffff'),
          emissiveMap: rTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : (0.95 * rBr),
          roughness: 0.2,
          side: THREE.DoubleSide,
        });
        disposedResources.push(rMat);
        var ringGeo = new THREE.CylinderGeometry(w * 0.5, w * 0.5, h, 42, 1, true);
        addMesh(grp, ringGeo, rMat, 0, 0, 0);
      } else if (spec.shape === 'spotlight' || spec.shape === 'followspot') {
        var isFollow = spec.shape === 'followspot';
        addMesh(grp, new THREE.BoxGeometry(w * 0.65, h * 0.28, d * 0.65), metalMat, 0, h * 0.28, 0);
        addMesh(grp, new THREE.CylinderGeometry(w * (isFollow ? 0.22 : 0.26), w * (isFollow ? 0.3 : 0.36), h * (isFollow ? 0.92 : 0.52), 16), metalMat, 0, -h * 0.08, 0);
        if (el.lightEnabled !== false) {
          var lRange = clamp(Number(el.lightRange || (isFollow ? 16 : 9)), 2, 26);
          var lAng = clamp(Number(el.lightAngle || (isFollow ? 14 : 28)), 6, 75);
          var coneRad = Math.tan((lAng * 0.5 * Math.PI) / 180) * lRange;
          var coneMat = new THREE.MeshBasicMaterial({
            color: new THREE.Color(el.color || '#38bdf8'),
            transparent: true,
            opacity: clamp((isFollow ? 0.14 : 0.08) + (el.lightIntensity || 1.2) * 0.06, 0.06, 0.32),
            depthWrite: false,
            blending: THREE.AdditiveBlending,
            side: THREE.DoubleSide,
          });
          disposedResources.push(coneMat);
          var cone = addMesh(grp, new THREE.ConeGeometry(Math.max(0.45, Math.min(7.5, coneRad)), lRange, 18, 1, true), coneMat, 0, -lRange * 0.5 - 0.15, 0);
          cone.userData.isLightCone = true;
          cone.castShadow = false;
          cone.receiveShadow = false;
        }
      } else if (spec.shape === 'light_bar') {
        addMesh(grp, new THREE.BoxGeometry(w, h, d), metalMat, 0, 0, 0);
        var stripMat = new THREE.MeshStandardMaterial({
          color: el.color || '#38bdf8',
          emissive: el.color || '#38bdf8',
          emissiveIntensity: el.lightEnabled === false ? 0.06 : clamp(Number(el.lightIntensity || 1.3), 0.3, 2.5),
          roughness: 0.2,
        });
        disposedResources.push(stripMat);
        addMesh(grp, new THREE.BoxGeometry(w * 0.94, h * 0.65, d * 0.55), stripMat, 0, 0, d * 0.32);
      } else if (spec.shape === 'fx_beam') {
        addMesh(grp, new THREE.BoxGeometry(w, h * 0.7, d), metalMat, 0, -h * 0.15, 0);
        if (el.lightEnabled !== false) {
          var bRange = clamp(Number(el.lightRange || 13), 4, 26);
          var beamMat = new THREE.MeshBasicMaterial({
            color: new THREE.Color(el.color || '#22d3ee'),
            transparent: true,
            opacity: clamp(0.11 + (el.lightIntensity || 1.5) * 0.06, 0.09, 0.34),
            depthWrite: false,
            blending: THREE.AdditiveBlending,
            side: THREE.DoubleSide,
          });
          disposedResources.push(beamMat);
          var beam = addMesh(grp, new THREE.ConeGeometry(Math.max(0.12, (Number(el.lightAngle) || 8) * 0.025), bRange, 12, 1, true), beamMat, 0, bRange * 0.5, 0);
          beam.rotation.z = Math.PI;
          beam.userData.isLightCone = true;
          beam.castShadow = false;
          beam.receiveShadow = false;
        }
      } else if (spec.shape === 'volumetric') {
        addMesh(grp, new THREE.BoxGeometry(w, h * 0.55, d), metalMat, 0, -h * 0.2, 0);
        if (el.lightEnabled !== false) {
          var vRange = clamp(Number(el.lightRange || 14), 4, 26);
          var vAng = clamp(Number(el.lightAngle || 32), 10, 68);
          var vRad = Math.min(6.5, Math.tan((vAng * 0.5 * Math.PI) / 180) * vRange);
          var vMatA = new THREE.MeshBasicMaterial({
            color: new THREE.Color(el.color || '#a855f7'),
            transparent: true,
            opacity: clamp(0.08 + (el.lightIntensity || 1.8) * 0.045, 0.06, 0.24),
            depthWrite: false,
            blending: THREE.AdditiveBlending,
            side: THREE.DoubleSide,
          });
          disposedResources.push(vMatA);
          var vCone = addMesh(grp, new THREE.ConeGeometry(vRad, vRange, 20, 1, true), vMatA, 0, vRange * 0.5, 0);
          vCone.rotation.z = Math.PI;
          vCone.userData.isLightCone = true;
          vCone.castShadow = false;
          var vInner = addMesh(grp, new THREE.ConeGeometry(vRad * 0.5, vRange * 0.88, 16, 1, true), vMatA, 0, vRange * 0.44, 0);
          vInner.rotation.z = Math.PI;
          vInner.userData.isLightCone = true;
          vInner.castShadow = false;
        }
      } else if (spec.shape === 'fog') {
        addMesh(grp, new THREE.BoxGeometry(w, h * 0.6, d), metalMat, 0, -h * 0.1, 0);
        var fogMat = new THREE.MeshBasicMaterial({ color: '#e2e8f0', transparent: true, opacity: 0.18, depthWrite: false });
        disposedResources.push(fogMat);
        addMesh(grp, new THREE.SphereGeometry(w * 0.75, 12, 10), fogMat, 0, h * 0.55, d * 0.45);
        addMesh(grp, new THREE.SphereGeometry(w * 1.1, 12, 10), fogMat, 0.35, h * 0.78, d * 0.9);
      } else if (spec.shape === 'arch') {
        var archGeo = new THREE.TorusGeometry(w * 0.46, Math.max(0.28, d * 0.38), 14, 48, Math.PI);
        addMesh(grp, archGeo, mat, 0, -h * 0.48, 0);
      } else if (spec.shape === 'speaker') {
        var cabs = 5;
        for (var ci = 0; ci < cabs; ci++) {
          var cy = -h * 0.4 + (h * 0.8 * ci) / (cabs - 1);
          addMesh(grp, new THREE.BoxGeometry(w, (h / cabs) * 0.86, d), mat, 0, cy, -ci * 0.04, ci * 0.05, 0, 0);
        }
      } else if (spec.shape === 'monolith') {
        addMesh(grp, new THREE.CylinderGeometry(w * 0.34, w * 0.5, h, 4), mat, 0, 0, 0, 0, Math.PI / 4, 0);
        var monoGlow = new THREE.MeshStandardMaterial({ color: el.color || '#eab308', emissive: el.color || '#eab308', emissiveIntensity: 0.8 });
        disposedResources.push(monoGlow);
        addMesh(grp, new THREE.BoxGeometry(0.12, h * 0.85, d * 0.52), monoGlow, 0, 0, 0);
      } else if (spec.shape === 'geo_cube') {
        var cGeo = new THREE.BoxGeometry(w, h, d);
        addMesh(grp, cGeo, mat, 0, 0, 0, 0.35, 0.5, 0);
        var wireGeo = new THREE.EdgesGeometry(cGeo);
        var wireMat = new THREE.LineBasicMaterial({ color: '#ffffff', transparent: true, opacity: 0.55 });
        disposedResources.push(wireGeo, wireMat);
        var wl = new THREE.LineSegments(wireGeo, wireMat);
        wl.rotation.set(0.35, 0.5, 0);
        grp.add(wl);
      } else if (spec.shape === 'prism') {
        addMesh(grp, new THREE.OctahedronGeometry(Math.max(w, d) * 0.5, 0), mat, 0, 0, 0);
      } else if (spec.shape === 'sculpture_ring') {
        addMesh(grp, new THREE.TorusGeometry(w * 0.44, Math.max(0.22, d * 0.32), 14, 42), mat, 0, 0, 0);
        addMesh(grp, new THREE.TorusGeometry(w * 0.3, Math.max(0.15, d * 0.22), 12, 32), metalMat, 0, 0, 0, 0.65, 0.85, 0);
      } else if (spec.shape === 'sculpture_knot') {
        addMesh(grp, new THREE.TorusKnotGeometry(Math.max(w, d) * 0.34, Math.max(0.18, w * 0.085), 64, 10), mat, 0, 0, 0);
      } else if (spec.shape === 'panel_custom') {
        addMesh(grp, new THREE.BoxGeometry(w + 0.16, h + 0.16, d * 0.6), metalMat, 0, 0, -0.05);
        addMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0.05);
      } else if (spec.shape === 'backdrop') {
        var pleats = 6;
        for (var pl = 0; pl < pleats; pl++) {
          var px = -w * 0.5 + (w / pleats) * (pl + 0.5);
          addMesh(grp, new THREE.BoxGeometry((w / pleats) * 0.94, h, d + (pl % 2 === 0 ? 0.18 : 0)), mat, px, 0, pl % 2 === 0 ? 0.08 : -0.06);
        }
      } else if (spec.shape === 'drape') {
        var dStrips = 5;
        for (var ds = 0; ds < dStrips; ds++) {
          var dx = -w * 0.5 + (w / dStrips) * (ds + 0.5);
          var dh = h * (ds % 2 === 0 ? 1.0 : 0.86);
          addMesh(grp, new THREE.BoxGeometry((w / dStrips) * 0.84, dh, d), mat, dx, (h - dh) * 0.5, Math.sin(ds) * 0.15);
        }
      } else if (spec.shape === 'trim_bar') {
        addMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0);
      } else {
        // Default platform / box with crisp LED edge trim
        addMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0);
        if (spec.isFloor) {
          var trimMat = new THREE.MeshStandardMaterial({
            color: '#38bdf8',
            emissive: '#38bdf8',
            emissiveIntensity: 0.65,
            roughness: 0.3,
          });
          disposedResources.push(trimMat);
          addMesh(grp, new THREE.BoxGeometry(w + 0.05, 0.08, 0.08), trimMat, 0, h * 0.46, d * 0.5);
        }
      }

      grp.position.set(Number(el.x) || 0, Number(el.y) || 0, Number(el.z) || 0);
      grp.rotation.set(
        ((Number(el.rx) || 0) * Math.PI) / 180,
        ((Number(el.ry) || 0) * Math.PI) / 180,
        ((Number(el.rz) || 0) * Math.PI) / 180
      );
      grp.userData.basePos = { x: Number(el.x) || 0, y: Number(el.y) || 0, z: Number(el.z) || 0 };
      grp.userData.baseRot = { x: grp.rotation.x, y: grp.rotation.y, z: grp.rotation.z };
      grp.userData.baseScale = { x: 1, y: 1, z: 1 };
      grp.userData.motion = el.motion || null;
      return grp;
    }

    function clearStageGroup() {
      while (stageGroup.children.length > 0) stageGroup.remove(stageGroup.children[0]);
      while (lightGroup.children.length > 0) lightGroup.remove(lightGroup.children[0]);
      objectMap = {};
      elementDataMap = {};
      for (var i = 0; i < disposedResources.length; i++) {
        try { disposedResources[i].dispose(); } catch (_) {}
      }
      disposedResources = [];
    }

    function applyLightingConfig(sc) {
      var lit = (sc && sc.lighting) || {};
      var env = D() && D().findShowroomEnv ? D().findShowroomEnv(showroomEnv) : null;
      var fogCol = lit.fogColor || (env && env.fog) || '#060913';
      var fogDens = lit.fogDensity !== undefined ? Number(lit.fogDensity) : ((env && env.fogDensity) || 0.018);
      scene.background = new THREE.Color(env && env.id === 'stadium' ? '#081124' : fogCol);
      scene.fog = new THREE.FogExp2(fogCol, clamp(fogDens, 0.002, 0.055));
      hemiLight.color = new THREE.Color(lit.ambientColor || '#c7d2fe');
      hemiLight.intensity = clamp(Number(lit.ambientIntensity !== undefined ? lit.ambientIntensity : 0.52), 0.15, 1.4);
      keyLight.color = new THREE.Color(lit.keyColor || '#f8fafc');
      keyLight.intensity = clamp(Number(lit.keyIntensity !== undefined ? lit.keyIntensity : 1.55), 0.25, 2.8);
      rimLightA.color = new THREE.Color(lit.accentColor || '#38bdf8');
      rimLightB.color = new THREE.Color(lit.secondaryColor || '#a855f7');
      renderer.toneMappingExposure = clamp(Number(lit.exposure || 1.08), 0.65, 1.55);
    }

    function getSelectionColor(elId) {
      var el = elementDataMap[elId];
      if (!el || !D()) return 0x38bdf8;
      var cat = D().getCatalogItem(el.type).category;
      if (cat === 'screen') return 0x22d3ee;
      if (cat === 'equipment') return 0xfbbf24;
      if (cat === 'decor') return 0xc084fc;
      return 0x60a5fa;
    }

    function rebuildSelectionBox() {
      for (var k = 0; k < selectionBoxPool.length; k++) {
        selectionBoxPool[k].visible = false;
      }
      if (previewMode || !selectedIds || selectedIds.length === 0) return;
      var used = 0;
      for (var i = 0; i < selectedIds.length; i++) {
        var sid = selectedIds[i];
        var targetObj = objectMap[sid];
        if (!targetObj || !targetObj.visible) continue;
        var bh = ensureBoxHelper(used++);
        if (targetObj.updateMatrixWorld) targetObj.updateMatrixWorld(true);
        if (bh.material && bh.material.color && bh.material.color.setHex) {
          bh.material.color.setHex(getSelectionColor(sid));
        }
        bh.setFromObject(targetObj);
        if (bh.update) bh.update();
        bh.visible = true;
      }
    }

    function isElementVisible(el, sc) {
      if (!el || el.hidden) return false;
      if (sc && sc.layerVisibility && el.layer && sc.layerVisibility[el.layer] === false) return false;
      return true;
    }

    function applyMotionAtTime(tSec) {
      var keys = Object.keys(objectMap);
      for (var i = 0; i < keys.length; i++) {
        var grp = objectMap[keys[i]];
        var mot = grp && grp.userData ? grp.userData.motion : null;
        var bp = grp.userData.basePos;
        var br = grp.userData.baseRot;
        if (!mot || mot.enabled === false) {
          grp.position.set(bp.x, bp.y, bp.z);
          grp.rotation.set(br.x, br.y, br.z);
          continue;
        }
        var dur = Math.max(1, Number(mot.duration) || 6);
        var delay = Math.max(0, Number(mot.delay) || 0);
        var localT = Math.max(0, tSec - delay);
        var cycle = (localT % dur) / dur;
        var wave = mot.easing === 'linear' ? cycle : Math.sin(cycle * Math.PI * 2) * 0.5 + 0.5;
        var eased = evalEasing(wave, mot.easing || 'easeInOut');
        var amt = Number(mot.amount) || 0;
        grp.position.set(bp.x, bp.y, bp.z);
        grp.rotation.set(br.x, br.y, br.z);
        if (mot.type === 'rotate_y') {
          grp.rotation.y = br.y + (cycle * amt * Math.PI) / 180;
        } else if (mot.type === 'oscillate_y') {
          grp.position.y = bp.y + (eased - 0.5) * amt;
        } else if (mot.type === 'slide_x') {
          grp.position.x = bp.x + (eased - 0.5) * amt;
        } else if (mot.type === 'slide_z') {
          grp.position.z = bp.z + (eased - 0.5) * amt;
        } else if (mot.type === 'tilt_x') {
          grp.rotation.x = br.x + ((eased - 0.5) * amt * Math.PI) / 180;
        } else if (mot.type === 'pulse_light' || mot.type === 'led_wave') {
          var mult = 0.55 + eased * 0.9;
          grp.traverse(function (ch) {
            if (ch.material && ch.material.emissiveIntensity !== undefined && !ch.userData.baseEmissive) {
              ch.userData.baseEmissive = ch.material.emissiveIntensity;
            }
            if (ch.material && ch.userData.baseEmissive !== undefined) {
              ch.material.emissiveIntensity = ch.userData.baseEmissive * mult;
            }
          });
        }
      }
      if (!previewMode && selectedIds.length > 0) rebuildSelectionBox();
    }

    function buildSceneGraph(sc) {
      clearStageGroup();
      currentScene = sc;
      if (!sc) {
        rebuildSelectionBox();
        requestRender();
        return;
      }
      if (sc.showroomEnv && !opts.lockShowroom) showroomEnv = sc.showroomEnv;
      buildShowroomFrame(showroomEnv);
      applyLightingConfig(sc);
      var els = Array.isArray(sc.elements) ? sc.elements : [];
      var pointLightsAdded = 0;
      for (var i = 0; i < els.length; i++) {
        var el = els[i];
        elementDataMap[el.id] = el;
        var meshGrp = buildElementMesh(el);
        meshGrp.visible = isElementVisible(el, sc);
        stageGroup.add(meshGrp);
        objectMap[el.id] = meshGrp;
        // Cap real dynamic point lights for smooth Android performance
        if (!isSoft && meshGrp.visible && pointLightsAdded < 4 && (el.type === 'spotlight' || el.type === 'followspot' || el.type === 'fx_beam' || el.type === 'light_front') && el.lightEnabled !== false) {
          var pl = new THREE.PointLight(el.color || '#38bdf8', clamp(Number(el.lightIntensity || 1.2) * 18, 4, 48), clamp(Number(el.lightRange || 22), 8, 36), 2);
          pl.position.set(Number(el.x) || 0, (Number(el.y) || 2) + 0.5, Number(el.z) || 0);
          lightGroup.add(pl);
          pointLightsAdded++;
        }
      }
      if (motionState.time > 0 || motionState.playing) {
        applyMotionAtTime(motionState.time);
      }
      rebuildSelectionBox();
      requestRender();
    }

    // On-demand render scheduler (supports motion playback smoothly)
    var rafId = 0;
    var needsRender = true;
    var disposed = false;
    var lastFrameTs = 0;
    var lastMotionEmitTs = 0;

    function tick(ts) {
      rafId = 0;
      if (disposed) return;
      var now = ts || Date.now();
      if (typeof document !== 'undefined' && document.hidden) {
        lastFrameTs = now;
        if (motionState.playing) {
          rafId = requestAnimationFrame(tick);
        }
        return;
      }
      var dt = lastFrameTs ? Math.min(0.1, (now - lastFrameTs) / 1000) : 0.016;
      lastFrameTs = now;

      if (motionState.playing) {
        motionState.time = (motionState.time + dt) % Math.max(2, motionState.duration || 20);
        applyMotionAtTime(motionState.time);
        needsRender = true;
        if (onMotionTick && now - lastMotionEmitTs > 140) {
          lastMotionEmitTs = now;
          onMotionTick(motionState.time);
        }
      }

      var damping = 0.16;
      var delta =
        Math.abs(camTarget.theta - camState.theta) +
        Math.abs(camTarget.phi - camState.phi) +
        Math.abs(camTarget.radius - camState.radius) +
        Math.abs(camTarget.tx - camState.tx) +
        Math.abs(camTarget.ty - camState.ty) +
        Math.abs(camTarget.tz - camState.tz);

      if (delta > 0.002) {
        camState.theta += (camTarget.theta - camState.theta) * damping;
        camState.phi += (camTarget.phi - camState.phi) * damping;
        camState.radius += (camTarget.radius - camState.radius) * damping;
        camState.tx += (camTarget.tx - camState.tx) * damping;
        camState.ty += (camTarget.ty - camState.ty) * damping;
        camState.tz += (camTarget.tz - camState.tz) * damping;
        applyCamera();
        needsRender = true;
      }
      if (needsRender) {
        needsRender = false;
        renderer.render(scene, camera);
      }
      if (delta > 0.002 || motionState.playing) {
        rafId = requestAnimationFrame(tick);
      }
    }

    function requestRender() {
      if (disposed) return;
      needsRender = true;
      if (!rafId) rafId = requestAnimationFrame(tick);
    }

    // Pointer + Multi-Touch controls (orbit, pan, pinch-zoom, tap-to-select, direct touch move/rotate/scale)
    var pointers = {};
    var lastTap = { x: 0, y: 0, moved: false };
    var lastPinchDist = 0;
    var lastMid = { x: 0, y: 0 };
    var raycaster = new THREE.Raycaster();
    var ndc = new THREE.Vector2();
    var dragPlane = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
    var dragHitPt = new THREE.Vector3();
    var dragState = null;

    function getPointerIds() { return Object.keys(pointers); }

    function snapNum(v) {
      if (!snapGrid || gridSize <= 0) return Math.round(v * 10) / 10;
      return Math.round(v / gridSize) * gridSize;
    }

    function pickElementId(clientX, clientY) {
      var rect = renderer.domElement.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return null;
      ndc.x = ((clientX - rect.left) / rect.width) * 2 - 1;
      ndc.y = -((clientY - rect.top) / rect.height) * 2 + 1;
      raycaster.setFromCamera(ndc, camera);
      var visibleChildren = stageGroup.children.filter(function (ch) { return ch.visible; });
      var hits = raycaster.intersectObjects(visibleChildren, true);
      for (var i = 0; i < hits.length; i++) {
        var cur = hits[i].object;
        while (cur && cur !== stageGroup) {
          if (cur.userData && cur.userData.elementId) {
            return cur.userData.elementId;
          }
          cur = cur.parent;
        }
      }
      return null;
    }

    function onPointerDown(ev) {
      if (!renderer.domElement.setPointerCapture) return;
      try { renderer.domElement.setPointerCapture(ev.pointerId); } catch (_) {}
      pointers[ev.pointerId] = { x: ev.clientX, y: ev.clientY, button: ev.button };
      var ids = getPointerIds();
      dragState = null;
      if (ids.length === 1) {
        lastTap = { x: ev.clientX, y: ev.clientY, moved: false };
        if (!previewMode && manipMode !== 'camera') {
          var hitId = pickElementId(ev.clientX, ev.clientY);
          if (hitId) {
            var activeIds = selectedIds.indexOf(hitId) >= 0 ? selectedIds.slice() : [hitId];
            var items = [];
            for (var k = 0; k < activeIds.length; k++) {
              var ed = elementDataMap[activeIds[k]];
              var og = objectMap[activeIds[k]];
              if (ed && og && !ed.locked && og.visible) {
                items.push({ id: ed.id, x: Number(ed.x) || 0, y: Number(ed.y) || 0, z: Number(ed.z) || 0, ry: Number(ed.ry) || 0, w: Number(ed.w) || 2, h: Number(ed.h) || 1, d: Number(ed.d) || 1 });
              }
            }
            if (items.length > 0) {
              var rect = renderer.domElement.getBoundingClientRect();
              ndc.x = ((ev.clientX - rect.left) / rect.width) * 2 - 1;
              ndc.y = -((ev.clientY - rect.top) / rect.height) * 2 + 1;
              raycaster.setFromCamera(ndc, camera);
              dragPlane.set(new THREE.Vector3(0, 1, 0), -items[0].y);
              var startPt = new THREE.Vector3();
              raycaster.ray.intersectPlane(dragPlane, startPt);
              dragState = { mode: manipMode, startX: ev.clientX, startY: ev.clientY, startPt: startPt, items: items, changed: false };
              if (selectedIds.indexOf(hitId) < 0 && onSelect) onSelect(hitId);
            }
          }
        }
      } else if (ids.length === 2) {
        lastTap.moved = true;
        var a = pointers[ids[0]];
        var b = pointers[ids[1]];
        lastPinchDist = Math.hypot(a.x - b.x, a.y - b.y);
        lastMid = { x: (a.x + b.x) * 0.5, y: (a.y + b.y) * 0.5 };
      }
    }

    function onPointerMove(ev) {
      var prev = pointers[ev.pointerId];
      if (!prev) return;
      var dx = ev.clientX - prev.x;
      var dy = ev.clientY - prev.y;
      pointers[ev.pointerId] = { x: ev.clientX, y: ev.clientY, button: prev.button };
      var ids = getPointerIds();

      if (ids.length === 1 && dragState) {
        if (Math.hypot(ev.clientX - lastTap.x, ev.clientY - lastTap.y) > 4) {
          lastTap.moved = true;
          dragState.changed = true;
        }
        if (dragState.mode === 'move') {
          var rect = renderer.domElement.getBoundingClientRect();
          ndc.x = ((ev.clientX - rect.left) / rect.width) * 2 - 1;
          ndc.y = -((ev.clientY - rect.top) / rect.height) * 2 + 1;
          raycaster.setFromCamera(ndc, camera);
          if (raycaster.ray.intersectPlane(dragPlane, dragHitPt)) {
            var dpx = dragHitPt.x - dragState.startPt.x;
            var dpz = dragHitPt.z - dragState.startPt.z;
            for (var mi = 0; mi < dragState.items.length; mi++) {
              var it = dragState.items[mi];
              var nx = clamp(snapNum(it.x + dpx), -36, 36);
              var nz = clamp(snapNum(it.z + dpz), -36, 36);
              it.nextX = nx;
              it.nextZ = nz;
              var grp = objectMap[it.id];
              if (grp) { grp.position.x = nx; grp.position.z = nz; }
            }
          }
        } else if (dragState.mode === 'rotate') {
          var dRot = (ev.clientX - dragState.startX) * 0.65;
          for (var ri = 0; ri < dragState.items.length; ri++) {
            var rit = dragState.items[ri];
            var nry = Math.round((rit.ry + dRot) / (snapGrid ? 5 : 1)) * (snapGrid ? 5 : 1);
            rit.nextRy = nry;
            var rgrp = objectMap[rit.id];
            if (rgrp) rgrp.rotation.y = (nry * Math.PI) / 180;
          }
        } else if (dragState.mode === 'scale') {
          var factorX = clamp(1 + (ev.clientX - dragState.startX) * 0.008, 0.35, 3.0);
          var factorY = clamp(1 - (ev.clientY - dragState.startY) * 0.008, 0.35, 3.0);
          for (var si = 0; si < dragState.items.length; si++) {
            var sit = dragState.items[si];
            sit.nextW = Math.round(clamp(sit.w * factorX, 0.25, 42) * 10) / 10;
            sit.nextH = Math.round(clamp(sit.h * factorY, 0.2, 24) * 10) / 10;
            var sgrp = objectMap[sit.id];
            if (sgrp) sgrp.scale.set(sit.nextW / sit.w, sit.nextH / sit.h, 1);
          }
        }
        rebuildSelectionBox();
        requestRender();
        return;
      }

      if (ids.length === 1) {
        if (Math.hypot(ev.clientX - lastTap.x, ev.clientY - lastTap.y) > 6) lastTap.moved = true;
        if (prev.button === 2 || ev.shiftKey) {
          var panScale = camTarget.radius * 0.0018;
          camTarget.tx -= dx * panScale * Math.cos(camTarget.theta);
          camTarget.tz += dx * panScale * Math.sin(camTarget.theta);
          camTarget.ty = clamp(camTarget.ty + dy * panScale, 0, 12);
        } else {
          camTarget.theta -= dx * 0.0075;
          camTarget.phi = clamp(camTarget.phi - dy * 0.0065, 0.14, 1.48);
        }
        requestRender();
      } else if (ids.length >= 2) {
        var a = pointers[ids[0]];
        var b = pointers[ids[1]];
        var dist = Math.hypot(a.x - b.x, a.y - b.y);
        var midX = (a.x + b.x) * 0.5;
        var midY = (a.y + b.y) * 0.5;
        if (lastPinchDist > 8) {
          var scale = lastPinchDist / Math.max(8, dist);
          camTarget.radius = clamp(camTarget.radius * scale, 6, 72);
        }
        var pScale = camTarget.radius * 0.0015;
        camTarget.tx -= (midX - lastMid.x) * pScale;
        camTarget.ty = clamp(camTarget.ty + (midY - lastMid.y) * pScale, 0, 12);
        lastPinchDist = dist;
        lastMid = { x: midX, y: midY };
        requestRender();
      }
    }

    function onPointerUp(ev) {
      var wasSingle = getPointerIds().length === 1 && !lastTap.moved;
      var activeDrag = dragState;
      dragState = null;
      delete pointers[ev.pointerId];
      if (activeDrag && activeDrag.changed && onTransformChange) {
        var updates = activeDrag.items.map(function (it) {
          if (activeDrag.mode === 'move') return { id: it.id, x: it.nextX !== undefined ? it.nextX : it.x, z: it.nextZ !== undefined ? it.nextZ : it.z };
          if (activeDrag.mode === 'rotate') return { id: it.id, ry: it.nextRy !== undefined ? it.nextRy : it.ry };
          return { id: it.id, w: it.nextW !== undefined ? it.nextW : it.w, h: it.nextH !== undefined ? it.nextH : it.h };
        });
        onTransformChange(updates);
        return;
      }
      if (wasSingle && !previewMode && onSelect) {
        var hitId = pickElementId(ev.clientX, ev.clientY);
        onSelect(hitId);
      }
    }

    function onWheel(ev) {
      ev.preventDefault();
      camTarget.radius = clamp(camTarget.radius * (ev.deltaY > 0 ? 1.1 : 0.91), 6, 72);
      requestRender();
    }

    function onContextMenu(ev) { ev.preventDefault(); }

    renderer.domElement.addEventListener('pointerdown', onPointerDown);
    renderer.domElement.addEventListener('pointermove', onPointerMove);
    renderer.domElement.addEventListener('pointerup', onPointerUp);
    renderer.domElement.addEventListener('pointercancel', onPointerUp);
    renderer.domElement.addEventListener('wheel', onWheel, { passive: false });
    renderer.domElement.addEventListener('contextmenu', onContextMenu);

    function resize() {
      if (disposed) return;
      var nw = Math.max(200, container.clientWidth || 360);
      var nh = Math.max(180, container.clientHeight || 300);
      camera.aspect = nw / nh;
      camera.updateProjectionMatrix();
      renderer.setSize(nw, nh, false);
      requestRender();
    }

    var resizeObs = null;
    if (typeof ResizeObserver === 'function') {
      resizeObs = new ResizeObserver(function () { resize(); });
      resizeObs.observe(container);
    }

    function setCameraPreset(preset) {
      if (preset === 'front') { camTarget.theta = 0; camTarget.phi = 1.24; camTarget.radius = 27; camTarget.tx = 0; camTarget.ty = 3.2; camTarget.tz = 0; }
      else if (preset === 'back') { camTarget.theta = Math.PI; camTarget.phi = 1.2; camTarget.radius = 27; camTarget.tx = 0; camTarget.ty = 3.2; camTarget.tz = 0; }
      else if (preset === 'side') { camTarget.theta = Math.PI * 0.5; camTarget.phi = 1.2; camTarget.radius = 29; camTarget.tx = 0; camTarget.ty = 3.2; camTarget.tz = 0; }
      else if (preset === 'top') { camTarget.theta = 0; camTarget.phi = 0.22; camTarget.radius = 34; camTarget.tx = 0; camTarget.ty = 0; camTarget.tz = 0; }
      else if (preset === 'immersive') { camTarget.theta = 0.16; camTarget.phi = 1.38; camTarget.radius = 16; camTarget.tx = 0; camTarget.ty = 3.0; camTarget.tz = 2.0; }
      else if (preset === 'audience') { camTarget.theta = 0; camTarget.phi = 1.44; camTarget.radius = 30; camTarget.tx = 0; camTarget.ty = 3.5; camTarget.tz = 2.5; }
      else if (preset === 'stage') { camTarget.theta = Math.PI; camTarget.phi = 1.36; camTarget.radius = 15; camTarget.tx = 0; camTarget.ty = 2.6; camTarget.tz = -2.0; }
      else { camTarget.theta = 0.42; camTarget.phi = 1.08; camTarget.radius = 28; camTarget.tx = 0; camTarget.ty = 2.8; camTarget.tz = 0; }
      requestRender();
    }

    function focusSelected() {
      var sid = selectedIds[0];
      if (!sid || !objectMap[sid]) {
        setCameraPreset('perspective');
        return;
      }
      var obj = objectMap[sid];
      camTarget.tx = obj.position.x;
      camTarget.ty = Math.max(1, obj.position.y);
      camTarget.tz = obj.position.z;
      camTarget.radius = clamp(camTarget.radius, 9, 17);
      requestRender();
    }

    function captureThumbnail() {
      if (disposed) return '';
      var prevVis = selectionBoxPool.map(function (b) { return b.visible; });
      var prevGrid = gridHelper.visible;
      for (var k = 0; k < selectionBoxPool.length; k++) selectionBoxPool[k].visible = false;
      gridHelper.visible = false;
      renderer.render(scene, camera);
      var url = '';
      try {
        url = renderer.domElement.toDataURL('image/jpeg', 0.62);
      } catch (_) {}
      for (var m = 0; m < selectionBoxPool.length; m++) selectionBoxPool[m].visible = prevVis[m];
      gridHelper.visible = prevGrid;
      renderer.render(scene, camera);
      return url;
    }

    // Build initial scene
    buildSceneGraph(currentScene);

    return {
      isWebGL: true,
      updateScene: function (sc, selIds, nextArtist) {
        if (nextArtist) artistLabel = nextArtist;
        if (selIds !== undefined) {
          selectedIds = Array.isArray(selIds) ? selIds.slice() : (selIds ? [selIds] : []);
        }
        buildSceneGraph(sc);
      },
      setSelected: function (selId) {
        selectedIds = selId ? [selId] : [];
        rebuildSelectionBox();
        requestRender();
      },
      setSelection: function (ids) {
        selectedIds = Array.isArray(ids) ? ids.slice() : [];
        rebuildSelectionBox();
        requestRender();
      },
      setManipMode: function (mode) {
        manipMode = mode || 'camera';
        renderer.domElement.style.cursor = manipMode === 'camera' ? 'grab' : (manipMode === 'move' ? 'move' : (manipMode === 'rotate' ? 'ew-resize' : 'nwse-resize'));
      },
      setShowroomEnv: function (envId) {
        showroomEnv = envId || 'arena';
        buildShowroomFrame(showroomEnv);
        applyLightingConfig(currentScene);
        requestRender();
      },
      setMotionState: function (st) {
        if (!st) return;
        if (st.playing !== undefined) motionState.playing = !!st.playing;
        if (st.duration !== undefined) motionState.duration = Math.max(2, Number(st.duration) || 20);
        if (st.time !== undefined) {
          motionState.time = Math.max(0, Number(st.time) || 0);
          applyMotionAtTime(motionState.time);
        }
        lastFrameTs = 0;
        requestRender();
      },
      getMotionTime: function () { return motionState.time; },
      setOptions: function (nextOpts) {
        if (!nextOpts) return;
        if (nextOpts.showGrid !== undefined) { showGrid = !!nextOpts.showGrid; gridHelper.visible = showGrid && !previewMode; }
        if (nextOpts.showAxes !== undefined) { showAxes = !!nextOpts.showAxes; axesHelper.visible = showAxes && !previewMode; }
        if (nextOpts.snapGrid !== undefined) { snapGrid = !!nextOpts.snapGrid; }
        if (nextOpts.gridSize !== undefined) { gridSize = Number(nextOpts.gridSize) || 0.5; }
        if (nextOpts.previewMode !== undefined) {
          previewMode = !!nextOpts.previewMode;
          gridHelper.visible = showGrid && !previewMode;
          axesHelper.visible = showAxes && !previewMode;
          rebuildSelectionBox();
        }
        requestRender();
      },
      setCameraPreset: setCameraPreset,
      focusSelected: focusSelected,
      captureThumbnail: captureThumbnail,
      resize: resize,
      dispose: function () {
        disposed = true;
        if (rafId) cancelAnimationFrame(rafId);
        if (resizeObs) { try { resizeObs.disconnect(); } catch (_) {} }
        renderer.domElement.removeEventListener('pointerdown', onPointerDown);
        renderer.domElement.removeEventListener('pointermove', onPointerMove);
        renderer.domElement.removeEventListener('pointerup', onPointerUp);
        renderer.domElement.removeEventListener('pointercancel', onPointerUp);
        renderer.domElement.removeEventListener('wheel', onWheel);
        renderer.domElement.removeEventListener('contextmenu', onContextMenu);
        clearStageGroup();
        clearShowroom();
        Object.keys(textureCache).forEach(function (k) {
          try { textureCache[k].dispose(); } catch (_) {}
        });
        textureCache = {};
        textureOrder = [];
        if (envRT) { try { envRT.dispose(); } catch (_) {} }
        floorGeo.dispose();
        floorMat.dispose();
        for (var bi = 0; bi < selectionBoxPool.length; bi++) {
          if (selectionBoxPool[bi].geometry) selectionBoxPool[bi].geometry.dispose();
          if (selectionBoxPool[bi].material) selectionBoxPool[bi].material.dispose();
        }
        if (dummyBoxMesh.geometry) dummyBoxMesh.geometry.dispose();
        if (dummyBoxMesh.material) dummyBoxMesh.material.dispose();
        renderer.dispose();
        if (renderer.domElement.parentNode === container) container.removeChild(renderer.domElement);
      },
    };
  }

  // Lightweight static SVG thumbnail fallback for cards without a captured WebGL screenshot
  function renderStaticThumbSvg(scene, esc) {
    var els = scene && Array.isArray(scene.elements) ? scene.elements : [];
    var accent = (scene && scene.lighting && scene.lighting.accentColor) || '#38bdf8';
    var rects = els.filter(function (el) { return !el.hidden; }).slice(0, 32).map(function (el) {
      var x = 90 + (Number(el.x) || 0) * 3.8;
      var y = 60 + (Number(el.z) || 0) * 2.2 - (Number(el.y) || 0) * 2.6;
      var w = Math.max(4, (Number(el.w) || 2) * 3.4);
      var h = Math.max(3, (Number(el.h) || 1) * 2.4);
      var c = el.color || accent;
      return '<rect x="' + (x - w * 0.5).toFixed(1) + '" y="' + (y - h * 0.5).toFixed(1) + '" width="' + w.toFixed(1) + '" height="' + h.toFixed(1) + '" rx="1.2" fill="' + esc(c) + '" fill-opacity="0.82"/>';
    }).join('');
    return '<svg viewBox="0 0 180 104" width="100%" height="100%" aria-hidden="true">' +
      '<defs><linearGradient id="asth" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#0a0e1a"/><stop offset="100%" stop-color="#141a2b"/></linearGradient></defs>' +
      '<rect width="180" height="104" fill="url(#asth)"/>' +
      '<ellipse cx="90" cy="70" rx="68" ry="18" fill="' + esc(accent) + '" fill-opacity="0.09"/>' +
      rects +
    '</svg>';
  }

  global.StarzStageEditor3D = {
    createEditor: createEditor,
    renderStaticThumbSvg: renderStaticThumbSvg,
    detectWebGL: detectWebGL,
    evalEasing: evalEasing,
  };
})(typeof window !== 'undefined' ? window : globalThis);
