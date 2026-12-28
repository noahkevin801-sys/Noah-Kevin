/* ==========================================================================
 * ALL STARZ — Procedural Textures & Multi-Part 3D Musical Object Builders
 * Zero-404 CanvasTexture factory + PBR Three.js Groups (ES2019 safe)
 * ========================================================================== */
(function () {
  'use strict';

  var texCache = {};
  var texOrder = [];
  var MAX_TEX_CACHE = 30;

  var TONE_PALETTES = [
    ['#6d28d9', '#38bdf8', '#f5f3ff'],
    ['#be185d', '#f97316', '#fff1f2'],
    ['#047857', '#2dd4bf', '#ecfdf5'],
    ['#1d4ed8', '#818cf8', '#eff6ff'],
    ['#b45309', '#facc15', '#fefce8'],
    ['#334155', '#94a3b8', '#f8fafc'],
  ];

  function getTexRes() {
    if (window.StarzGraphicsPrefs && typeof window.StarzGraphicsPrefs.getTextureSize === 'function') {
      return window.StarzGraphicsPrefs.getTextureSize();
    }
    return 512;
  }

  function getDetailScale() {
    if (window.StarzGraphicsPrefs && typeof window.StarzGraphicsPrefs.getMeshDetail === 'function') {
      return window.StarzGraphicsPrefs.getMeshDetail();
    }
    return 1;
  }

  function seg(base, minVal) {
    return Math.max(minVal || 8, Math.round(base * getDetailScale()));
  }

  function putCache(key, tex) {
    if (texCache[key]) return texCache[key];
    texCache[key] = tex;
    texOrder.push(key);
    while (texOrder.length > MAX_TEX_CACHE) {
      var oldest = texOrder.shift();
      if (oldest && texCache[oldest]) {
        try { texCache[oldest].dispose(); } catch (_) {}
        delete texCache[oldest];
      }
    }
    return tex;
  }

  function hashStr(s) {
    var h = 2166136261;
    var str = String(s || 'starz');
    for (var i = 0; i < str.length; i++) {
      h ^= str.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return h >>> 0;
  }

  function makeCanvas(w, h) {
    var c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    return c;
  }

  function getBrushedMetalTexture(isColor) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var sz = Math.min(512, getTexRes());
    var key = 'metal_' + (isColor ? 'c_' : 'r_') + sz;
    if (texCache[key]) return texCache[key];
    var c = makeCanvas(sz, sz);
    var ctx = c.getContext('2d');
    ctx.fillStyle = isColor ? '#b8c1d1' : '#808080';
    ctx.fillRect(0, 0, sz, sz);
    for (var y = 0; y < sz; y += 2) {
      var v = 115 + Math.floor((Math.sin(y * 0.7) * 0.5 + 0.5) * 42);
      ctx.fillStyle = isColor ? 'rgba(' + v + ',' + (v + 6) + ',' + (v + 16) + ',0.28)' : 'rgb(' + v + ',' + v + ',' + v + ')';
      ctx.fillRect(0, y, sz, 1);
    }
    var tex = new THREE.CanvasTexture(c);
    tex.wrapS = THREE.RepeatWrapping;
    tex.wrapT = THREE.RepeatWrapping;
    tex.colorSpace = isColor ? THREE.SRGBColorSpace : THREE.NoColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  function getSpeakerMeshTexture() {
    var THREE = window.THREE;
    if (!THREE) return null;
    var sz = Math.min(256, getTexRes());
    var key = 'mesh_' + sz;
    if (texCache[key]) return texCache[key];
    var c = makeCanvas(sz, sz);
    var ctx = c.getContext('2d');
    ctx.fillStyle = '#181b22';
    ctx.fillRect(0, 0, sz, sz);
    var step = Math.max(8, Math.round(sz / 16));
    ctx.fillStyle = '#07090d';
    for (var y = step / 2; y < sz; y += step) {
      for (var x = step / 2; x < sz; x += step) {
        ctx.beginPath();
        ctx.arc(x, y, step * 0.28, 0, Math.PI * 2);
        ctx.fill();
      }
    }
    var tex = new THREE.CanvasTexture(c);
    tex.wrapS = THREE.RepeatWrapping;
    tex.wrapT = THREE.RepeatWrapping;
    tex.repeat.set(3, 3);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  function getVinylGroovesTexture(accentHex, labelTitle, labelArtist) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var sz = getTexRes();
    var key = 'vinyl_' + sz + '_' + String(accentHex || '') + '_' + String(labelTitle || '').slice(0, 14);
    if (texCache[key]) return texCache[key];
    var c = makeCanvas(sz, sz);
    var ctx = c.getContext('2d');
    var cx = sz / 2;
    var cy = sz / 2;
    var r = sz * 0.49;

    ctx.fillStyle = '#0b0c10';
    ctx.fillRect(0, 0, sz, sz);

    var rad = ctx.createRadialGradient(cx, cy, r * 0.25, cx, cy, r);
    rad.addColorStop(0, '#1e2028');
    rad.addColorStop(0.55, '#0b0c10');
    rad.addColorStop(1, '#181a22');
    ctx.fillStyle = rad;
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.fill();

    // Specular diagonal sheen
    var sheen = ctx.createLinearGradient(0, 0, sz, sz);
    sheen.addColorStop(0, 'rgba(255,255,255,0)');
    sheen.addColorStop(0.45, 'rgba(255,255,255,0.09)');
    sheen.addColorStop(0.55, 'rgba(255,255,255,0.16)');
    sheen.addColorStop(1, 'rgba(255,255,255,0)');
    ctx.fillStyle = sheen;
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.fill();

    // Micro grooves
    var grooveCount = Math.round(sz / 9);
    for (var i = 0; i < grooveCount; i++) {
      var gr = r * (0.36 + (i / grooveCount) * 0.61);
      ctx.strokeStyle = i % 7 === 0 ? 'rgba(255,255,255,0.12)' : 'rgba(255,255,255,0.04)';
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.arc(cx, cy, gr, 0, Math.PI * 2);
      ctx.stroke();
    }

    // Center label
    ctx.fillStyle = accentHex || '#7c3aed';
    ctx.beginPath();
    ctx.arc(cx, cy, r * 0.33, 0, Math.PI * 2);
    ctx.fill();

    ctx.strokeStyle = 'rgba(255,255,255,0.55)';
    ctx.lineWidth = Math.max(2, sz * 0.006);
    ctx.beginPath();
    ctx.arc(cx, cy, r * 0.29, 0, Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#ffffff';
    ctx.textAlign = 'center';
    ctx.font = 'bold ' + Math.round(sz * 0.042) + 'px system-ui, sans-serif';
    ctx.fillText(String(labelTitle || 'ALL STARZ').toUpperCase().slice(0, 14), cx, cy - r * 0.1);
    ctx.font = Math.round(sz * 0.032) + 'px system-ui, sans-serif';
    ctx.fillStyle = 'rgba(255,255,255,0.82)';
    ctx.fillText(String(labelArtist || 'STEREO LP').slice(0, 16), cx, cy + r * 0.15);

    // Center spindle hole
    ctx.fillStyle = '#050508';
    ctx.beginPath();
    ctx.arc(cx, cy, r * 0.045, 0, Math.PI * 2);
    ctx.fill();

    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  function getAlbumCoverTexture(meta) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var title = String((meta && meta.title) || 'ALL STARZ');
    var artist = String((meta && meta.artist) || 'EDITION STUDIO');
    var toneIdx = Number(meta && meta.toneIdx || 0) % TONE_PALETTES.length;
    var pal = TONE_PALETTES[toneIdx];
    var sz = getTexRes();
    var coverUrl = meta && meta.coverUrl ? String(meta.coverUrl) : '';
    var key = 'cover_' + sz + '_' + toneIdx + '_' + title.slice(0, 16) + '_' + artist.slice(0, 12) + (coverUrl ? '_' + hashStr(coverUrl) : '');
    if (texCache[key]) return texCache[key];

    var c = makeCanvas(sz, sz);
    var ctx = c.getContext('2d');

    function drawProcedural() {
      var grad = ctx.createLinearGradient(0, 0, sz, sz);
      grad.addColorStop(0, '#090b12');
      grad.addColorStop(0.45, pal[0]);
      grad.addColorStop(1, pal[1]);
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, sz, sz);

      // Luminous orbs
      ctx.globalAlpha = 0.38;
      var rg = ctx.createRadialGradient(sz * 0.72, sz * 0.28, sz * 0.04, sz * 0.72, sz * 0.28, sz * 0.48);
      rg.addColorStop(0, pal[2]);
      rg.addColorStop(1, 'transparent');
      ctx.fillStyle = rg;
      ctx.fillRect(0, 0, sz, sz);

      // Subtle diagonal vinyl ring wear
      ctx.globalAlpha = 0.16;
      ctx.strokeStyle = '#ffffff';
      ctx.lineWidth = Math.max(2, sz * 0.014);
      ctx.beginPath();
      ctx.arc(sz * 0.5, sz * 0.5, sz * 0.42, 0, Math.PI * 2);
      ctx.stroke();

      // Monogram star emblem
      ctx.globalAlpha = 0.22;
      ctx.fillStyle = '#ffffff';
      ctx.font = '900 ' + Math.round(sz * 0.42) + 'px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(title.slice(0, 2).toUpperCase(), sz * 0.5, sz * 0.46);

      // Bottom scrim + typography
      ctx.globalAlpha = 1;
      var scrim = ctx.createLinearGradient(0, sz * 0.55, 0, sz);
      scrim.addColorStop(0, 'rgba(5,5,10,0)');
      scrim.addColorStop(1, 'rgba(5,5,10,0.88)');
      ctx.fillStyle = scrim;
      ctx.fillRect(0, sz * 0.55, sz, sz * 0.45);

      ctx.textAlign = 'left';
      ctx.textBaseline = 'alphabetic';
      ctx.fillStyle = '#ffffff';
      ctx.font = '800 ' + Math.round(sz * 0.088) + 'px system-ui, sans-serif';
      ctx.fillText(title.slice(0, 18), sz * 0.08, sz * 0.82);

      ctx.fillStyle = 'rgba(255,255,255,0.78)';
      ctx.font = '600 ' + Math.round(sz * 0.052) + 'px system-ui, sans-serif';
      ctx.fillText(artist.toUpperCase().slice(0, 22), sz * 0.08, sz * 0.90);

      // Explicit / Starz corner seal
      ctx.fillStyle = 'rgba(255,255,255,0.18)';
      ctx.fillRect(sz * 0.08, sz * 0.08, sz * 0.24, sz * 0.065);
      ctx.fillStyle = '#ffffff';
      ctx.font = '800 ' + Math.round(sz * 0.033) + 'px system-ui, sans-serif';
      ctx.fillText('ALL STARZ', sz * 0.1, sz * 0.125);
    }

    drawProcedural();
    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;

    if (coverUrl && (coverUrl.indexOf('data:') === 0 || coverUrl.indexOf('assets/') === 0 || coverUrl.indexOf('/') === 0 || coverUrl.indexOf('http') === 0)) {
      var img = new Image();
      img.crossOrigin = 'anonymous';
      img.onload = function () {
        try {
          ctx.drawImage(img, 0, 0, sz, sz);
          var overlay = ctx.createLinearGradient(0, sz * 0.72, 0, sz);
          overlay.addColorStop(0, 'rgba(0,0,0,0)');
          overlay.addColorStop(1, 'rgba(0,0,0,0.45)');
          ctx.fillStyle = overlay;
          ctx.fillRect(0, sz * 0.72, sz, sz * 0.28);
          tex.needsUpdate = true;
        } catch (_) {}
      };
      img.src = coverUrl;
    }

    return putCache(key, tex);
  }

  function getPlaqueTexture(title, sub, metalHex) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var w = 512;
    var h = 160;
    var key = 'plaque_' + String(title || '').slice(0, 14) + '_' + String(sub || '').slice(0, 12) + '_' + String(metalHex || '');
    if (texCache[key]) return texCache[key];
    var c = makeCanvas(w, h);
    var ctx = c.getContext('2d');
    ctx.fillStyle = '#11141c';
    ctx.fillRect(0, 0, w, h);
    ctx.strokeStyle = metalHex || '#facc15';
    ctx.lineWidth = 8;
    ctx.strokeRect(10, 10, w - 20, h - 20);
    ctx.fillStyle = metalHex || '#fef08a';
    ctx.textAlign = 'center';
    ctx.font = '800 34px system-ui, sans-serif';
    ctx.fillText(String(title || 'ALL STARZ AWARD').toUpperCase().slice(0, 22), w / 2, 74);
    ctx.fillStyle = 'rgba(255,255,255,0.78)';
    ctx.font = '600 22px system-ui, sans-serif';
    ctx.fillText(String(sub || 'CERTIFICATION').slice(0, 28), w / 2, 118);
    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  function getPhoneScreenTexture(meta) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var w = 256;
    var h = 512;
    var artist = String((meta && meta.artist) || 'ALL STARZ');
    var key = 'phone_' + artist.slice(0, 12);
    if (texCache[key]) return texCache[key];
    var c = makeCanvas(w, h);
    var ctx = c.getContext('2d');
    var g = ctx.createLinearGradient(0, 0, w, h);
    g.addColorStop(0, '#090a14');
    g.addColorStop(0.5, '#1b1438');
    g.addColorStop(1, '#081b2e');
    ctx.fillStyle = g;
    ctx.fillRect(0, 0, w, h);

    ctx.fillStyle = 'rgba(255,255,255,0.12)';
    ctx.fillRect(18, 42, w - 36, 92);
    ctx.fillStyle = '#a78bfa';
    ctx.font = '800 18px system-ui, sans-serif';
    ctx.fillText('ALL STARZ STUDIO', 30, 74);
    ctx.fillStyle = '#ffffff';
    ctx.font = '700 15px system-ui, sans-serif';
    ctx.fillText(artist.slice(0, 18), 30, 102);

    var colors = ['#1DB954', '#fe2c55', '#38bdf8', '#f59e0b', '#8b5cf6', '#ec4899'];
    for (var i = 0; i < 6; i++) {
      var bx = 22 + (i % 3) * 74;
      var by = 160 + Math.floor(i / 3) * 86;
      ctx.fillStyle = colors[i];
      ctx.fillRect(bx, by, 60, 60);
    }

    // Audio waveform preview at bottom
    ctx.fillStyle = 'rgba(255,255,255,0.12)';
    ctx.fillRect(18, 360, w - 36, 90);
    ctx.fillStyle = '#38bdf8';
    for (var b = 0; b < 14; b++) {
      var bh = 16 + Math.abs(Math.sin(b * 0.9)) * 42;
      ctx.fillRect(30 + b * 14, 428 - bh, 8, bh);
    }

    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  /* ------------------------------------------------------------------------
   * Procedural 3D Object Builders (All grounded so min Y = 0)
   * ------------------------------------------------------------------------ */
  function createHeadphones3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accent = new THREE.Color((opts && opts.accentColor) || '#8b5cf6');
    var metalMap = getBrushedMetalTexture(true);

    var darkMat = new THREE.MeshStandardMaterial({ color: 0x161922, roughness: 0.42, metalness: 0.28 });
    var leatherMat = new THREE.MeshStandardMaterial({ color: 0x111217, roughness: 0.82, metalness: 0.05 });
    var metalMat = new THREE.MeshStandardMaterial({ color: 0xd0d7e3, map: metalMap, roughness: 0.24, metalness: 0.88 });
    var accentMat = new THREE.MeshStandardMaterial({ color: accent, roughness: 0.28, metalness: 0.65, emissive: accent, emissiveIntensity: 0.22 });
    var grilleMat = new THREE.MeshStandardMaterial({ map: getSpeakerMeshTexture(), roughness: 0.72, metalness: 0.2 });

    // Stand base
    var base = new THREE.Mesh(new THREE.CylinderGeometry(0.68, 0.75, 0.08, seg(32, 16)), darkMat);
    base.position.y = 0.04;
    base.castShadow = true;
    base.receiveShadow = true;
    root.add(base);

    var baseRing = new THREE.Mesh(new THREE.TorusGeometry(0.69, 0.018, 10, seg(32, 16)), accentMat);
    baseRing.rotation.x = Math.PI / 2;
    baseRing.position.y = 0.075;
    root.add(baseRing);

    var pole = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.055, 1.52, seg(16, 8)), metalMat);
    pole.position.set(0, 0.84, -0.05);
    pole.castShadow = true;
    root.add(pole);

    var cradle = new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.16, 0.08, seg(20, 10)), darkMat);
    cradle.position.set(0, 1.58, -0.02);
    cradle.rotation.x = Math.PI / 2;
    root.add(cradle);

    // Headphones assembly (interactive target!)
    var hpGroup = new THREE.Group();
    hpGroup.position.set(0, 1.1, 0);

    // Padded headband arc
    var band = new THREE.Mesh(new THREE.TorusGeometry(0.62, 0.078, seg(14, 8), seg(36, 16), Math.PI * 1.12), leatherMat);
    band.rotation.z = -Math.PI * 0.06;
    band.position.y = 0.06;
    band.castShadow = true;
    hpGroup.add(band);

    var bandRim = new THREE.Mesh(new THREE.TorusGeometry(0.66, 0.018, 8, seg(32, 14), Math.PI * 1.02), metalMat);
    bandRim.rotation.z = -Math.PI * 0.01;
    bandRim.position.y = 0.08;
    hpGroup.add(bandRim);

    [-1, 1].forEach(function (side) {
      var arm = new THREE.Mesh(new THREE.BoxGeometry(0.055, 0.26, 0.09), metalMat);
      arm.position.set(side * 0.62, -0.1, 0);
      arm.rotation.z = side * 0.08;
      hpGroup.add(arm);

      var cupGroup = new THREE.Group();
      cupGroup.position.set(side * 0.56, -0.35, 0);
      cupGroup.rotation.z = side * -0.14;

      var cupShell = new THREE.Mesh(new THREE.CylinderGeometry(0.28, 0.24, 0.16, seg(28, 14)), darkMat);
      cupShell.rotation.z = Math.PI / 2;
      cupShell.castShadow = true;
      cupGroup.add(cupShell);

      var cupCap = new THREE.Mesh(new THREE.CylinderGeometry(0.21, 0.22, 0.04, seg(24, 12)), grilleMat);
      cupCap.rotation.z = Math.PI / 2;
      cupCap.position.x = side * 0.09;
      cupGroup.add(cupCap);

      var trim = new THREE.Mesh(new THREE.TorusGeometry(0.23, 0.02, 10, seg(28, 14)), accentMat);
      trim.rotation.y = Math.PI / 2;
      trim.position.x = side * 0.085;
      cupGroup.add(trim);

      var pad = new THREE.Mesh(new THREE.TorusGeometry(0.24, 0.08, seg(12, 8), seg(28, 14)), leatherMat);
      pad.rotation.y = Math.PI / 2;
      pad.position.x = -side * 0.08;
      cupGroup.add(pad);

      hpGroup.add(cupGroup);
    });

    root.add(hpGroup);
    root.userData.interactiveGroup = hpGroup;
    root.userData.baseY = 1.1;
    root.userData.accentMat = accentMat;
    return root;
  }

  function createMicrophone3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accent = new THREE.Color((opts && opts.accentColor) || '#f59e0b');
    var metalMap = getBrushedMetalTexture(true);

    var castMat = new THREE.MeshStandardMaterial({ color: 0x15171e, roughness: 0.65, metalness: 0.45 });
    var chromeMat = new THREE.MeshStandardMaterial({ color: 0xdbe2ef, map: metalMap, roughness: 0.16, metalness: 0.94 });
    var bodyMat = new THREE.MeshStandardMaterial({ color: 0x1f2430, roughness: 0.35, metalness: 0.68 });
    var goldMat = new THREE.MeshStandardMaterial({ color: accent, roughness: 0.22, metalness: 0.9 });
    var grilleMat = new THREE.MeshStandardMaterial({ color: 0xcbd5e1, map: getSpeakerMeshTexture(), roughness: 0.32, metalness: 0.85 });

    // Weighted round desk base
    var base = new THREE.Mesh(new THREE.CylinderGeometry(0.56, 0.62, 0.11, seg(32, 14)), castMat);
    base.position.y = 0.055;
    base.castShadow = true;
    base.receiveShadow = true;
    root.add(base);

    var collar = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.16, 0.12, seg(20, 10)), chromeMat);
    collar.position.y = 0.15;
    root.add(collar);

    var shaft = new THREE.Mesh(new THREE.CylinderGeometry(0.042, 0.046, 0.72, seg(16, 8)), chromeMat);
    shaft.position.y = 0.54;
    shaft.castShadow = true;
    root.add(shaft);

    // Tilted condenser capsule group
    var micHead = new THREE.Group();
    micHead.position.set(0, 1.15, 0);
    micHead.rotation.x = -0.14;

    var shockRing = new THREE.Mesh(new THREE.TorusGeometry(0.32, 0.024, 10, seg(28, 12)), chromeMat);
    shockRing.rotation.x = Math.PI / 2;
    shockRing.position.y = -0.14;
    micHead.add(shockRing);

    var micBody = new THREE.Mesh(new THREE.CylinderGeometry(0.17, 0.14, 0.52, seg(24, 12)), bodyMat);
    micBody.position.y = -0.02;
    micBody.castShadow = true;
    micHead.add(micBody);

    var accentBand = new THREE.Mesh(new THREE.CylinderGeometry(0.178, 0.178, 0.055, seg(24, 12)), goldMat);
    accentBand.position.y = 0.22;
    micHead.add(accentBand);

    var dome = new THREE.Mesh(new THREE.SphereGeometry(0.175, seg(24, 12), seg(18, 10)), grilleMat);
    dome.scale.set(1, 1.35, 1);
    dome.position.y = 0.36;
    dome.castShadow = true;
    micHead.add(dome);

    var domeCapRing = new THREE.Mesh(new THREE.TorusGeometry(0.176, 0.015, 8, seg(24, 12)), goldMat);
    domeCapRing.rotation.x = Math.PI / 2;
    domeCapRing.position.y = 0.36;
    micHead.add(domeCapRing);

    // Pop filter shield on flexible arm
    var popArm = new THREE.Mesh(new THREE.CylinderGeometry(0.016, 0.016, 0.42, 8), castMat);
    popArm.position.set(0.24, -0.04, 0.22);
    popArm.rotation.z = 0.55;
    popArm.rotation.x = 0.35;
    micHead.add(popArm);

    var popFrame = new THREE.Mesh(new THREE.TorusGeometry(0.24, 0.02, 8, seg(28, 12)), castMat);
    popFrame.position.set(0.05, 0.3, 0.38);
    micHead.add(popFrame);

    var popMesh = new THREE.Mesh(
      new THREE.CylinderGeometry(0.23, 0.23, 0.01, seg(24, 12)),
      new THREE.MeshStandardMaterial({ color: 0x111319, roughness: 0.9, transparent: true, opacity: 0.58 })
    );
    popMesh.rotation.x = Math.PI / 2;
    popMesh.position.set(0.05, 0.3, 0.38);
    micHead.add(popMesh);

    root.add(micHead);
    root.userData.interactiveGroup = micHead;
    root.userData.baseY = 1.15;
    root.userData.accentMat = goldMat;
    return root;
  }

  function createSpeaker3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accent = new THREE.Color((opts && opts.accentColor) || '#38bdf8');

    var cabMat = new THREE.MeshStandardMaterial({ color: 0x191d27, roughness: 0.58, metalness: 0.14 });
    var baffleMat = new THREE.MeshStandardMaterial({ color: 0x0f1219, roughness: 0.26, metalness: 0.3 });
    var coneMat = new THREE.MeshStandardMaterial({ color: 0xd97706, roughness: 0.38, metalness: 0.45 });
    var rubberMat = new THREE.MeshStandardMaterial({ color: 0x090a0d, roughness: 0.85, metalness: 0.05 });
    var ledMat = new THREE.MeshStandardMaterial({ color: accent, emissive: accent, emissiveIntensity: 1.4, roughness: 0.2 });

    var body = new THREE.Group();

    // Isolation feet
    [[-0.36, -0.32], [0.36, -0.32], [-0.36, 0.32], [0.36, 0.32]].forEach(function (pt) {
      var foot = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.075, 0.06, 12), rubberMat);
      foot.position.set(pt[0], 0.03, pt[1]);
      body.add(foot);
    });

    // Cabinet
    var cabinet = new THREE.Mesh(new THREE.BoxGeometry(0.96, 1.48, 0.88), cabMat);
    cabinet.position.y = 0.8;
    cabinet.castShadow = true;
    cabinet.receiveShadow = true;
    body.add(cabinet);

    var baffle = new THREE.Mesh(new THREE.BoxGeometry(0.88, 1.4, 0.06), baffleMat);
    baffle.position.set(0, 0.8, 0.44);
    body.add(baffle);

    // Woofer
    var surround = new THREE.Mesh(new THREE.TorusGeometry(0.3, 0.042, 12, seg(32, 14)), rubberMat);
    surround.position.set(0, 0.62, 0.475);
    body.add(surround);

    var cone = new THREE.Mesh(new THREE.ConeGeometry(0.28, 0.12, seg(32, 14), 1, true), coneMat);
    cone.rotation.x = -Math.PI / 2;
    cone.position.set(0, 0.62, 0.43);
    body.add(cone);

    var dustcap = new THREE.Mesh(new THREE.SphereGeometry(0.095, 16, 12), rubberMat);
    dustcap.scale.set(1, 1, 0.45);
    dustcap.position.set(0, 0.62, 0.44);
    body.add(dustcap);

    // Tweeter waveguide
    var waveguide = new THREE.Mesh(new THREE.CylinderGeometry(0.16, 0.11, 0.04, seg(24, 12)), rubberMat);
    waveguide.rotation.x = Math.PI / 2;
    waveguide.position.set(0, 1.18, 0.475);
    body.add(waveguide);

    var tweeter = new THREE.Mesh(new THREE.SphereGeometry(0.065, 16, 12), coneMat);
    tweeter.scale.set(1, 1, 0.5);
    tweeter.position.set(0, 1.18, 0.485);
    body.add(tweeter);

    // Bass reflex slot & LED
    var port = new THREE.Mesh(new THREE.BoxGeometry(0.56, 0.06, 0.03), rubberMat);
    port.position.set(0, 0.2, 0.465);
    body.add(port);

    var led = new THREE.Mesh(new THREE.SphereGeometry(0.024, 10, 8), ledMat);
    led.position.set(0.32, 1.38, 0.478);
    body.add(led);

    root.add(body);
    root.userData.interactiveGroup = body;
    root.userData.baseY = 0;
    root.userData.wooferCone = cone;
    root.userData.ledMat = ledMat;
    return root;
  }

  function createStudioConsole3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accent = new THREE.Color((opts && opts.accentColor) || '#a78bfa');
    var metalMap = getBrushedMetalTexture(true);

    var chassisMat = new THREE.MeshStandardMaterial({ color: 0x1e222d, map: metalMap, roughness: 0.34, metalness: 0.72 });
    var woodMat = new THREE.MeshStandardMaterial({ color: 0x452719, roughness: 0.68, metalness: 0.06 });
    var keyWhiteMat = new THREE.MeshStandardMaterial({ color: 0xf1f5f9, roughness: 0.22, metalness: 0.05 });
    var keyBlackMat = new THREE.MeshStandardMaterial({ color: 0x0f172a, roughness: 0.3, metalness: 0.1 });
    var knobMat = new THREE.MeshStandardMaterial({ color: 0xcbd5e1, roughness: 0.25, metalness: 0.85 });

    var consoleGroup = new THREE.Group();
    consoleGroup.position.set(0, 0.25, 0);
    consoleGroup.rotation.x = 0.22;

    var baseBox = new THREE.Mesh(new THREE.BoxGeometry(1.72, 0.14, 1.02), chassisMat);
    baseBox.castShadow = true;
    baseBox.receiveShadow = true;
    consoleGroup.add(baseBox);

    [-0.89, 0.89].forEach(function (x) {
      var cheek = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.18, 1.06), woodMat);
      cheek.position.set(x, 0.01, 0);
      consoleGroup.add(cheek);
    });

    // 12 backlit MPC pads
    var padColors = ['#8b5cf6', '#38bdf8', '#ec4899', '#1DB954'];
    var padMats = [];
    for (var r = 0; r < 3; r++) {
      for (var c = 0; c < 4; c++) {
        var pc = new THREE.Color(padColors[(r + c) % padColors.length]);
        var pm = new THREE.MeshStandardMaterial({
          color: pc,
          emissive: pc,
          emissiveIntensity: 0.45,
          roughness: 0.4,
          metalness: 0.1,
        });
        padMats.push(pm);
        var pad = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.035, 0.12), pm);
        pad.position.set(-0.68 + c * 0.17, 0.08, -0.26 + r * 0.15);
        consoleGroup.add(pad);
      }
    }

    // OLED Spectrum Screen
    var screenMat = new THREE.MeshStandardMaterial({
      map: getPhoneScreenTexture({ artist: (opts && opts.artist) || 'PRODUCER' }),
      emissive: accent,
      emissiveIntensity: 0.28,
      roughness: 0.18,
    });
    var screen = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.02, 0.22), screenMat);
    screen.position.set(0.24, 0.08, -0.28);
    consoleGroup.add(screen);

    // 6 rotary knobs
    for (var k = 0; k < 6; k++) {
      var knob = new THREE.Mesh(new THREE.CylinderGeometry(0.036, 0.04, 0.055, 14), knobMat);
      knob.position.set(0.08 + k * 0.13, 0.095, -0.06);
      consoleGroup.add(knob);
    }

    // 10 piano keys
    for (var w = 0; w < 10; w++) {
      var wk = new THREE.Mesh(new THREE.BoxGeometry(0.135, 0.04, 0.34), keyWhiteMat);
      wk.position.set(-0.69 + w * 0.152, 0.085, 0.29);
      consoleGroup.add(wk);
      if (w < 9 && w !== 2 && w !== 6) {
        var bk = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.055, 0.21), keyBlackMat);
        bk.position.set(-0.615 + w * 0.152, 0.11, 0.22);
        consoleGroup.add(bk);
      }
    }

    root.add(consoleGroup);
    root.userData.interactiveGroup = consoleGroup;
    root.userData.baseY = 0.25;
    root.userData.padMats = padMats;
    return root;
  }

  function createTrophy3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var level = String((opts && opts.level) || 'gold').toLowerCase();
    var title = String((opts && opts.title) || 'ALL STARZ AWARD');
    var sub = String((opts && opts.subtitle) || 'CERTIFICATION OFFICIELLE');

    var metalPalette = {
      bronze: { color: 0xcd7f32, hex: '#f59e0b', rough: 0.24, metal: 0.9 },
      silver: { color: 0xe2e8f0, hex: '#e2e8f0', rough: 0.16, metal: 0.95 },
      gold: { color: 0xfacc15, hex: '#facc15', rough: 0.15, metal: 0.96 },
      platinum: { color: 0xf8fafc, hex: '#bae6fd', rough: 0.1, metal: 0.98 },
      multi_platinum: { color: 0xf8fafc, hex: '#bae6fd', rough: 0.1, metal: 0.98 },
      diamond: { color: 0x38bdf8, hex: '#38bdf8', rough: 0.06, metal: 0.25, crystal: true },
      award: { color: 0xfbbf24, hex: '#fbbf24', rough: 0.14, metal: 0.96 },
    };
    var cfg = metalPalette[level] || metalPalette.gold;

    var marbleMat = new THREE.MeshStandardMaterial({ color: 0x11131b, roughness: 0.22, metalness: 0.15 });
    var metalMat = cfg.crystal
      ? new THREE.MeshPhysicalMaterial({ color: 0x7dd3fc, roughness: 0.06, metalness: 0.15, clearcoat: 1.0, clearcoatRoughness: 0.05 })
      : new THREE.MeshStandardMaterial({ color: cfg.color, roughness: cfg.rough, metalness: cfg.metal });
    var trimMat = new THREE.MeshStandardMaterial({ color: 0xfef08a, roughness: 0.16, metalness: 0.92 });
    var plaqueMat = new THREE.MeshStandardMaterial({ map: getPlaqueTexture(title, sub, cfg.hex), roughness: 0.3, metalness: 0.4 });

    // Tiered onyx plinth
    var plinth1 = new THREE.Mesh(new THREE.CylinderGeometry(0.54, 0.6, 0.16, seg(28, 12)), marbleMat);
    plinth1.position.y = 0.08;
    plinth1.castShadow = true;
    plinth1.receiveShadow = true;
    root.add(plinth1);

    var plinth2 = new THREE.Mesh(new THREE.BoxGeometry(0.76, 0.28, 0.56), marbleMat);
    plinth2.position.y = 0.3;
    plinth2.castShadow = true;
    root.add(plinth2);

    var plaque = new THREE.Mesh(new THREE.PlaneGeometry(0.64, 0.2), plaqueMat);
    plaque.position.set(0, 0.3, 0.285);
    root.add(plaque);

    var trophyUpper = new THREE.Group();
    trophyUpper.position.y = 0.45;

    // Fluted stem
    var stem = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.2, 0.28, seg(20, 10)), metalMat);
    stem.position.y = 0.14;
    trophyUpper.add(stem);

    var collar = new THREE.Mesh(new THREE.TorusGeometry(0.15, 0.028, 10, seg(24, 12)), trimMat);
    collar.rotation.x = Math.PI / 2;
    collar.position.y = 0.27;
    trophyUpper.add(collar);

    // Sculpted award ring + central star/diamond or vinyl disc
    var outerRing = new THREE.Mesh(new THREE.TorusGeometry(0.42, 0.048, seg(12, 8), seg(36, 16)), metalMat);
    outerRing.position.y = 0.72;
    outerRing.castShadow = true;
    trophyUpper.add(outerRing);

    if (cfg.crystal) {
      var crystal = new THREE.Mesh(new THREE.OctahedronGeometry(0.28, 0), metalMat);
      crystal.scale.set(0.95, 1.25, 0.75);
      crystal.position.y = 0.72;
      crystal.castShadow = true;
      trophyUpper.add(crystal);
      trophyUpper.userData.spinBadge = crystal;
    } else {
      var disc = new THREE.Mesh(
        new THREE.CylinderGeometry(0.35, 0.35, 0.036, seg(36, 16)),
        new THREE.MeshStandardMaterial({ map: getVinylGroovesTexture(cfg.hex, title, sub), roughness: 0.22, metalness: 0.88 })
      );
      disc.rotation.x = Math.PI / 2;
      disc.position.y = 0.72;
      disc.castShadow = true;
      trophyUpper.add(disc);
      trophyUpper.userData.spinBadge = disc;
    }

    // Twin sculpted handles
    [-1, 1].forEach(function (side) {
      var handle = new THREE.Mesh(new THREE.TorusGeometry(0.2, 0.028, 8, seg(20, 10), Math.PI * 1.1), trimMat);
      handle.position.set(side * 0.44, 0.72, 0);
      handle.rotation.z = side > 0 ? -Math.PI * 0.55 : Math.PI * 0.45;
      trophyUpper.add(handle);
    });

    // Top star finial
    var finial = new THREE.Mesh(new THREE.OctahedronGeometry(0.095, 0), trimMat);
    finial.position.y = 1.23;
    trophyUpper.add(finial);

    root.add(trophyUpper);
    root.userData.interactiveGroup = trophyUpper;
    root.userData.baseY = 0.45;
    return root;
  }

  function createSmartphone3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accent = new THREE.Color((opts && opts.accentColor) || '#38bdf8');
    var frameMat = new THREE.MeshStandardMaterial({ color: 0x94a3b8, map: getBrushedMetalTexture(true), roughness: 0.22, metalness: 0.92 });
    var glassBackMat = new THREE.MeshStandardMaterial({ color: 0x111827, roughness: 0.14, metalness: 0.45 });
    var screenMat = new THREE.MeshStandardMaterial({
      map: getPhoneScreenTexture(opts),
      emissive: 0xffffff,
      emissiveMap: getPhoneScreenTexture(opts),
      emissiveIntensity: 0.42,
      roughness: 0.12,
      metalness: 0.08,
    });
    var lensMat = new THREE.MeshStandardMaterial({ color: 0x05070e, roughness: 0.08, metalness: 0.8 });
    var ringMat = new THREE.MeshStandardMaterial({ color: accent, roughness: 0.22, metalness: 0.88 });

    var phone = new THREE.Group();
    phone.position.y = 0.88;

    var frame = new THREE.Mesh(new THREE.BoxGeometry(0.76, 1.56, 0.075), frameMat);
    frame.castShadow = true;
    phone.add(frame);

    var oled = new THREE.Mesh(new THREE.PlaneGeometry(0.7, 1.48), screenMat);
    oled.position.z = 0.039;
    phone.add(oled);

    var back = new THREE.Mesh(new THREE.PlaneGeometry(0.72, 1.5), glassBackMat);
    back.rotation.y = Math.PI;
    back.position.z = -0.039;
    phone.add(back);

    var camIsland = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.3, 0.025), frameMat);
    camIsland.position.set(0.18, 0.54, -0.048);
    phone.add(camIsland);

    [[0.11, 0.61], [0.24, 0.61], [0.18, 0.48]].forEach(function (p) {
      var ring = new THREE.Mesh(new THREE.CylinderGeometry(0.048, 0.048, 0.02, 16), ringMat);
      ring.rotation.x = Math.PI / 2;
      ring.position.set(p[0], p[1], -0.06);
      phone.add(ring);

      var lens = new THREE.Mesh(new THREE.CylinderGeometry(0.034, 0.034, 0.024, 14), lensMat);
      lens.rotation.x = Math.PI / 2;
      lens.position.set(p[0], p[1], -0.062);
      phone.add(lens);
    });

    root.add(phone);
    root.userData.interactiveGroup = phone;
    root.userData.baseY = 0.88;
    return root;
  }

  function createVinylAlbum3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var toneIdx = Number(opts && opts.toneIdx || 0) % TONE_PALETTES.length;
    var accentHex = TONE_PALETTES[toneIdx][1];
    var coverTex = getAlbumCoverTexture(opts);
    var vinylTex = getVinylGroovesTexture(accentHex, opts && opts.title, opts && opts.artist);

    var spineMat = new THREE.MeshStandardMaterial({ color: 0x11131b, roughness: 0.45, metalness: 0.15 });
    var coverMat = new THREE.MeshStandardMaterial({ map: coverTex, roughness: 0.28, metalness: 0.08 });
    var backMat = new THREE.MeshStandardMaterial({ color: 0x161924, roughness: 0.52, metalness: 0.06 });
    var vinylMat = new THREE.MeshStandardMaterial({ map: vinylTex, roughness: 0.22, metalness: 0.55 });
    var metalMat = new THREE.MeshStandardMaterial({ color: 0xdbe2ef, roughness: 0.18, metalness: 0.92 });

    var albumUnit = new THREE.Group();
    albumUnit.position.y = 0.85;

    // 3D relief sleeve with thick multi-material box
    var sleeve = new THREE.Mesh(
      new THREE.BoxGeometry(1.32, 1.32, 0.07),
      [spineMat, spineMat, spineMat, spineMat, coverMat, backMat]
    );
    sleeve.position.set(-0.18, 0, 0.04);
    sleeve.castShadow = true;
    sleeve.receiveShadow = true;
    albumUnit.add(sleeve);

    // Grooved spinning vinyl LP emerging from right side of sleeve
    var discGroup = new THREE.Group();
    discGroup.position.set(0.34, 0, -0.04);

    var disc = new THREE.Mesh(new THREE.CylinderGeometry(0.61, 0.61, 0.022, seg(44, 20)), vinylMat);
    disc.rotation.x = Math.PI / 2;
    disc.castShadow = true;
    discGroup.add(disc);

    var rimRing = new THREE.Mesh(new THREE.TorusGeometry(0.61, 0.008, 8, seg(44, 20)), metalMat);
    discGroup.add(rimRing);

    albumUnit.add(discGroup);

    // Small display stand at base
    var standMat = new THREE.MeshStandardMaterial({ color: 0x181b25, roughness: 0.4, metalness: 0.4 });
    var baseBar = new THREE.Mesh(new THREE.BoxGeometry(1.24, 0.06, 0.34), standMat);
    baseBar.position.set(0, 0.03, 0);
    baseBar.receiveShadow = true;
    root.add(baseBar);

    root.add(albumUnit);
    root.userData.interactiveGroup = albumUnit;
    root.userData.discGroup = discGroup;
    root.userData.sleeveGroup = sleeve;
    root.userData.baseY = 0.85;
    return root;
  }

  function getVipPassTexture(opts) {
    var THREE = window.THREE;
    if (!THREE) return null;
    var w = 384;
    var h = 512;
    var title = String((opts && opts.title) || 'ALL STARZ TOUR');
    var sub = String((opts && opts.subtitle) || 'VIP BACKSTAGE PASS');
    var price = String((opts && opts.priceLabel) || 'ACCES OFFICIEL');
    var accent = String((opts && opts.accentColor) || '#38bdf8');
    var key = 'vippass_' + title.slice(0, 14) + '_' + sub.slice(0, 12) + '_' + price.slice(0, 10) + '_' + accent;
    if (texCache[key]) return texCache[key];

    var c = makeCanvas(w, h);
    var ctx = c.getContext('2d');

    var grad = ctx.createLinearGradient(0, 0, w, h);
    grad.addColorStop(0, '#090b12');
    grad.addColorStop(0.5, '#131826');
    grad.addColorStop(1, '#07080d');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, h);

    // Subtle diagonal accent foil
    var foil = ctx.createLinearGradient(0, 70, w, 250);
    foil.addColorStop(0, 'rgba(255,255,255,0)');
    foil.addColorStop(0.45, accent);
    foil.addColorStop(1, 'rgba(255,255,255,0)');
    ctx.globalAlpha = 0.24;
    ctx.fillStyle = foil;
    ctx.fillRect(0, 70, w, 190);
    ctx.globalAlpha = 1;

    // Top bar
    ctx.fillStyle = accent;
    ctx.fillRect(28, 36, 76, 6);

    ctx.fillStyle = 'rgba(255,255,255,0.68)';
    ctx.font = '700 18px system-ui, sans-serif';
    ctx.fillText('ALL TICKET LIVE', 28, 72);

    ctx.fillStyle = '#ffffff';
    ctx.font = '800 32px system-ui, sans-serif';
    ctx.fillText(title.toUpperCase().slice(0, 16), 28, 152);

    ctx.fillStyle = accent;
    ctx.font = '700 20px system-ui, sans-serif';
    ctx.fillText(sub.slice(0, 24), 28, 190);

    // Price & Tier Pill
    ctx.fillStyle = 'rgba(255,255,255,0.08)';
    ctx.fillRect(28, 232, w - 56, 62);
    ctx.strokeStyle = 'rgba(255,255,255,0.18)';
    ctx.lineWidth = 2;
    ctx.strokeRect(28, 232, w - 56, 62);
    ctx.fillStyle = '#f8fafc';
    ctx.font = '800 24px monospace';
    ctx.fillText(price.slice(0, 22), 46, 272);

    // Minimal geometric QR pattern at bottom right
    var qx = w - 118;
    var qy = h - 134;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(qx - 8, qy - 8, 96, 96);
    ctx.fillStyle = '#090b12';
    var hSeed = hashStr(title + price);
    for (var gy = 0; gy < 7; gy++) {
      for (var gx = 0; gx < 7; gx++) {
        var corner = (gx < 2 && gy < 2) || (gx > 4 && gy < 2) || (gx < 2 && gy > 4);
        if (corner || ((hSeed >> ((gx + gy * 7) % 24)) & 1)) {
          ctx.fillRect(qx + gx * 11, qy + gy * 11, 9, 9);
        }
      }
    }

    ctx.fillStyle = 'rgba(255,255,255,0.52)';
    ctx.font = '600 15px monospace';
    ctx.fillText('PASS AUTHENTIQUE', 28, h - 78);
    ctx.fillStyle = '#ffffff';
    ctx.font = '700 17px monospace';
    ctx.fillText('AT-' + String(hSeed % 999999), 28, h - 50);

    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = 4;
    return putCache(key, tex);
  }

  function makeMiniLedTexture(el, fallbackTitle, accentHex) {
    var THREE = window.THREE;
    var c = document.createElement('canvas');
    c.width = 256;
    c.height = 128;
    var ctx = c.getContext('2d');
    if (ctx) {
      var colA = el.ledColorA || el.color || accentHex || '#38bdf8';
      var colB = el.ledColorB || '#0f172a';
      var preset = el.ledPreset || 'aurora_pulse';
      var g = ctx.createLinearGradient(0, 0, 256, 128);
      g.addColorStop(0, colB);
      g.addColorStop(0.55, el.color || colA);
      g.addColorStop(1, colA);
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, 256, 128);

      if (preset === 'neon_grid') {
        ctx.strokeStyle = 'rgba(255,255,255,0.34)';
        ctx.lineWidth = 1.5;
        for (var gx = 0; gx <= 256; gx += 24) {
          ctx.beginPath(); ctx.moveTo(gx, 0); ctx.lineTo(gx, 128); ctx.stroke();
        }
        for (var gy = 0; gy <= 128; gy += 24) {
          ctx.beginPath(); ctx.moveTo(0, gy); ctx.lineTo(256, gy); ctx.stroke();
        }
      } else if (preset === 'eq_waves') {
        ctx.fillStyle = 'rgba(255,255,255,0.85)';
        for (var bx = 0; bx < 16; bx++) {
          var bh = 14 + Math.abs(Math.sin(bx * 0.65) * Math.cos(bx * 0.3)) * 84;
          ctx.fillRect(bx * 16 + 2, 112 - bh, 10, bh);
        }
      } else if (preset === 'starfield') {
        ctx.fillStyle = '#050814';
        ctx.fillRect(0, 0, 256, 128);
        for (var si = 0; si < 42; si++) {
          ctx.fillStyle = si % 3 === 0 ? colA : '#f8fafc';
          ctx.beginPath();
          ctx.arc((si * 59) % 256, (si * 37 + (si % 5) * 11) % 128, si % 6 === 0 ? 2 : 1.1, 0, Math.PI * 2);
          ctx.fill();
        }
      } else if (preset === 'solar_eclipse') {
        ctx.fillStyle = '#09070c';
        ctx.fillRect(0, 0, 256, 128);
        var eg = ctx.createRadialGradient(128, 64, 18, 128, 64, 62);
        eg.addColorStop(0, '#fef08a');
        eg.addColorStop(0.45, colA);
        eg.addColorStop(1, 'rgba(0,0,0,0)');
        ctx.fillStyle = eg;
        ctx.beginPath(); ctx.arc(128, 64, 62, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#09070c';
        ctx.beginPath(); ctx.arc(128, 64, 26, 0, Math.PI * 2); ctx.fill();
      } else if (preset === 'gold_monolith') {
        ctx.strokeStyle = colA || '#facc15';
        ctx.lineWidth = 3;
        ctx.strokeRect(14, 14, 228, 100);
        ctx.beginPath();
        ctx.moveTo(128, 22); ctx.lineTo(170, 64); ctx.lineTo(128, 106); ctx.lineTo(86, 64);
        ctx.closePath(); ctx.stroke();
      } else if (preset === 'crimson_beat') {
        ctx.strokeStyle = 'rgba(255,255,255,0.75)';
        ctx.lineWidth = 2.5;
        ctx.beginPath();
        for (var wx = 0; wx <= 256; wx += 8) {
          var wy = 64 + Math.sin(wx * 0.08) * 30 * Math.sin((wx / 256) * Math.PI);
          if (wx === 0) ctx.moveTo(wx, wy); else ctx.lineTo(wx, wy);
        }
        ctx.stroke();
      }

      var label = String(el.ledCustomText || fallbackTitle || '').trim().toUpperCase().slice(0, 18);
      if (label && (el.ledCustomText || preset === 'clean_title' || preset === 'gold_monolith')) {
        ctx.fillStyle = 'rgba(255,255,255,0.94)';
        ctx.shadowColor = 'rgba(0,0,0,0.65)';
        ctx.shadowBlur = 6;
        ctx.font = '800 18px system-ui, -apple-system, sans-serif';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(label, 128, 64);
      }
    }
    var tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
  }

  function makeMiniMaterial(el, accentHex) {
    var THREE = window.THREE;
    var matId = el.material || 'matte_dark';
    var rough = 0.7;
    var metal = 0.16;
    var emissiveInt = 0;
    var opacity = Number.isFinite(Number(el.opacity)) ? Math.max(0.2, Math.min(1, Number(el.opacity))) : 1;
    if (matId === 'metal_brushed') { rough = 0.34; metal = 0.86; }
    else if (matId === 'chrome_mirror') { rough = 0.16; metal = 0.94; }
    else if (matId === 'glass_acrylic') { rough = 0.14; metal = 0.25; if (opacity >= 1) opacity = 0.52; }
    else if (matId === 'velvet_stage') { rough = 0.94; metal = 0.02; }
    else if (matId === 'wood_warm') { rough = 0.68; metal = 0.06; }
    else if (matId === 'led_panel') { rough = 0.26; metal = 0.2; emissiveInt = el.lightEnabled === false ? 0.08 : 0.75; }
    else if (matId === 'neon_emissive') { rough = 0.2; metal = 0.15; emissiveInt = el.lightEnabled === false ? 0.08 : 1.05; }
    else if (matId === 'gold_luxe') { rough = 0.24; metal = 0.92; emissiveInt = 0.08; }
    var col = new THREE.Color(el.color || accentHex || '#38bdf8');
    return new THREE.MeshStandardMaterial({
      color: col,
      emissive: emissiveInt > 0 ? col : new THREE.Color(0x000000),
      emissiveIntensity: emissiveInt,
      roughness: rough,
      metalness: metal,
      transparent: opacity < 0.99,
      opacity: opacity,
    });
  }

  function addMiniMesh(grp, geo, mat, x, y, z, rx, ry, rz) {
    var m = new window.THREE.Mesh(geo, mat);
    m.position.set(x || 0, y || 0, z || 0);
    if (rx || ry || rz) m.rotation.set(rx || 0, ry || 0, rz || 0);
    m.castShadow = true;
    m.receiveShadow = true;
    grp.add(m);
    return m;
  }

  function createCustomStageScene3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var sc = opts.stageScene || null;
    var accentHex = (sc && sc.lighting && sc.lighting.accentColor) || opts.accentColor || '#38bdf8';
    var stageGroup = new THREE.Group();
    var inner = new THREE.Group();
    var spotBeams = [];
    var laserBeams = [];
    var pyroJets = [];

    var els = sc && Array.isArray(sc.elements) ? sc.elements : [];

    // Explicit empty state when no stage is selected or the selected stage has zero elements
    if (!sc || els.length === 0) {
      var gridMat = new THREE.MeshStandardMaterial({
        color: 0x1e293b,
        emissive: new THREE.Color(accentHex),
        emissiveIntensity: 0.14,
        roughness: 0.65,
        metalness: 0.35,
      });
      var baseFloor = new THREE.Mesh(new THREE.BoxGeometry(1.9, 0.06, 1.3), gridMat);
      baseFloor.position.set(0, 0.03, 0);
      inner.add(baseFloor);

      var borderMat = new THREE.MeshBasicMaterial({
        color: new THREE.Color(accentHex),
        transparent: true,
        opacity: 0.45,
      });
      var edgeGeo = new THREE.EdgesGeometry(new THREE.BoxGeometry(1.92, 0.08, 1.32));
      var edgeLine = new THREE.LineSegments(edgeGeo, borderMat);
      edgeLine.position.set(0, 0.04, 0);
      inner.add(edgeLine);

      var gridHelper = new THREE.GridHelper(1.9, 8, new THREE.Color(accentHex), 0x334155);
      gridHelper.position.set(0, 0.065, 0);
      inner.add(gridHelper);

      stageGroup.add(inner);
      root.add(stageGroup);
      root.userData.interactiveGroup = stageGroup;
      root.userData.baseY = 0;
      root.userData.selectedStageId = opts.selectedStageId || '';
      root.userData.isCustomStage = true;
      root.userData.isEmptyStage = true;
      root.userData.spotBeams = spotBeams;
      root.userData.laserBeams = laserBeams;
      root.userData.pyroJets = pyroJets;
      return root;
    }

    var metalMat = new THREE.MeshStandardMaterial({ color: 0x64748b, roughness: 0.36, metalness: 0.85 });
    var trimAccentMat = new THREE.MeshStandardMaterial({
      color: new THREE.Color(accentHex),
      emissive: new THREE.Color(accentHex),
      emissiveIntensity: 0.68,
      roughness: 0.25,
    });
    var backMat = new THREE.MeshStandardMaterial({ color: 0x0c1018, roughness: 0.72, metalness: 0.55 });

    for (var i = 0; i < els.length; i++) {
      var el = els[i];
      if (!el || el.hidden) continue;
      var grp = new THREE.Group();
      var w = Math.max(0.25, Math.min(42, Number(el.w) || 2));
      var h = Math.max(0.2, Math.min(24, Number(el.h) || 1));
      var d = Math.max(0.2, Math.min(34, Number(el.d) || 1));
      var shape = el.shape || 'box';
      var mat = makeMiniMaterial(el, accentHex);

      if (shape === 'cylinder') {
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.52, h, 28), mat, 0, 0, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.06, 6, 32), trimAccentMat, 0, h * 0.45, 0, Math.PI / 2, 0, 0);
      } else if (shape === 'polygon') {
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.52, h, 8), mat, 0, 0, 0, 0, Math.PI / 8, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.49, 0.06, 6, 8), trimAccentMat, 0, h * 0.46, 0, Math.PI / 2, 0, Math.PI / 8);
      } else if (shape === 'runway_t') {
        addMiniMesh(grp, new THREE.BoxGeometry(Math.min(w * 0.34, 4), h, d * 0.76), mat, 0, 0, -d * 0.12);
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, Math.min(d * 0.32, 3.8)), mat, 0, 0, d * 0.34);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.09, 0.09), trimAccentMat, 0, h * 0.46, d * 0.5);
      } else if (shape === 'runway_cross') {
        addMiniMesh(grp, new THREE.BoxGeometry(Math.min(w * 0.28, 3.6), h, d), mat, 0, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, Math.min(d * 0.28, 3.6)), mat, 0, 0, 0);
      } else if (shape === 'multilevel') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h * 0.46, d), mat, 0, -h * 0.27, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.76, h * 0.54, d * 0.58), mat, 0, h * 0.23, -d * 0.2);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.09, 0.09), trimAccentMat, 0, -h * 0.04, d * 0.5);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.76, 0.09, 0.09), trimAccentMat, 0, h * 0.48, d * 0.09);
      } else if (shape === 'ring_stage') {
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.38, Math.max(1.0, w * 0.13), 8, 32), mat, 0, 0, 0, Math.PI / 2, 0, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.07, 6, 32), trimAccentMat, 0, h * 0.44, 0, Math.PI / 2, 0, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.25, 0.07, 6, 26), trimAccentMat, 0, h * 0.44, 0, Math.PI / 2, 0, 0);
      } else if (shape === 'moving_platform') {
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.5, h, 24), mat, 0, 0, 0);
        var mpMat = new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xfacc15, emissiveIntensity: 0.9, roughness: 0.2 });
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.08, 6, 24), mpMat, 0, h * 0.44, 0, Math.PI / 2, 0, 0);
      } else if (shape === 'stairs') {
        for (var st = 0; st < 5; st++) {
          var sh = h * ((st + 1) / 5);
          var sz = -d * 0.5 + (d / 5) * (st + 0.5);
          addMiniMesh(grp, new THREE.BoxGeometry(w, sh, d / 5), mat, 0, -h * 0.5 + sh * 0.5, sz);
        }
      } else if (shape === 'stairs_curved') {
        for (var cs = 0; cs < 6; cs++) {
          var csh = h * ((cs + 1) / 6);
          var ang = ((cs / 5) - 0.5) * 0.9;
          addMiniMesh(grp, new THREE.BoxGeometry(w * 0.65, csh, d * 0.26), mat, Math.sin(ang) * w * 0.24, -h * 0.5 + csh * 0.5, Math.cos(ang) * d * 0.35 - d * 0.2, 0, -ang * 0.7, 0);
        }
      } else if (shape === 'ramp') {
        var rMesh = addMiniMesh(grp, new THREE.BoxGeometry(w, Math.max(0.18, h * 0.22), Math.sqrt(d * d + h * h)), mat, 0, 0, 0);
        rMesh.rotation.x = Math.atan2(h, d);
      } else if (shape === 'truss') {
        addMiniMesh(grp, new THREE.BoxGeometry(0.65, h, d), metalMat, -w * 0.5 + 0.32, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(0.65, h, d), metalMat, w * 0.5 - 0.32, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.65, d), mat, 0, h * 0.5 - 0.32, 0);
      } else if (shape === 'monumental_frame') {
        addMiniMesh(grp, new THREE.BoxGeometry(1.4, h, d), metalMat, -w * 0.48, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(1.4, h, d), metalMat, w * 0.48, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 1.3, d), mat, 0, h * 0.46, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.46, 0.55, 8, 30, Math.PI), mat, 0, -h * 0.15, 0);
      } else if (shape === 'rig') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.36, 0.36), mat, 0, 0, -d * 0.5);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.36, 0.36), mat, 0, 0, d * 0.5);
        addMiniMesh(grp, new THREE.BoxGeometry(0.36, 0.36, d), metalMat, -w * 0.5, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(0.36, 0.36, d), metalMat, w * 0.5, 0, 0);
      } else if (shape === 'tower') {
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.42, h, d * 0.42), el.isLight && el.lightEnabled !== false ? mat : metalMat, -w * 0.28, 0, -d * 0.28);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.42, h, d * 0.42), metalMat, w * 0.28, 0, d * 0.28);
        addMiniMesh(grp, new THREE.BoxGeometry(w, 0.28, d), metalMat, 0, h * 0.5 - 0.14, 0);
      } else if (shape === 'light_tower') {
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.65, h, d * 0.65), metalMat, 0, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.24, h * 0.9, d * 0.85), mat, 0, 0, 0);
      } else if (shape === 'screen' || shape === 'screen_floor' || shape === 'screen_transparent') {
        var scrTex = makeMiniLedTexture(el, sc.name, accentHex);
        var scrMat = new THREE.MeshStandardMaterial({
          map: scrTex,
          emissive: new THREE.Color(el.lightEnabled === false ? 0x000000 : 0xffffff),
          emissiveMap: scrTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : 0.82,
          roughness: 0.22,
          transparent: shape === 'screen_transparent',
          opacity: shape === 'screen_transparent' ? Math.max(0.32, Number(el.opacity) || 0.62) : 1,
          side: THREE.DoubleSide,
        });
        if (shape === 'screen_floor') {
          addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), backMat, 0, -0.02, 0);
          var flM = addMiniMesh(grp, new THREE.PlaneGeometry(w * 0.96, d * 0.96), scrMat, 0, h * 0.5 + 0.03, 0, -Math.PI / 2, 0, 0);
          flM.castShadow = false;
        } else if (shape === 'screen_transparent') {
          var trM = addMiniMesh(grp, new THREE.PlaneGeometry(w, h), scrMat, 0, 0, 0);
          trM.castShadow = false;
          addMiniMesh(grp, new THREE.BoxGeometry(w, 0.14, 0.22), metalMat, 0, h * 0.5, 0);
          addMiniMesh(grp, new THREE.BoxGeometry(w, 0.14, 0.22), metalMat, 0, -h * 0.5, 0);
        } else {
          addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), backMat, 0, 0, 0);
          var sm = addMiniMesh(grp, new THREE.PlaneGeometry(w * 0.94, h * 0.92), scrMat, 0, 0, d * 0.5 + 0.05);
          sm.castShadow = false;
        }
      } else if (shape === 'screen_monumental') {
        var mTex = makeMiniLedTexture(el, sc.name, accentHex);
        var mMat = new THREE.MeshStandardMaterial({
          map: mTex,
          emissive: new THREE.Color(el.lightEnabled === false ? 0x000000 : 0xffffff),
          emissiveMap: mTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : 0.88,
          roughness: 0.2,
          side: THREE.DoubleSide,
        });
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.56, h, 0.4), backMat, 0, 0, -0.2);
        addMiniMesh(grp, new THREE.PlaneGeometry(w * 0.54, h * 0.95), mMat, 0, 0, 0.06);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.26, h * 0.92, 0.36), backMat, -w * 0.38, -h * 0.03, 1.0, 0, 0.35, 0);
        addMiniMesh(grp, new THREE.PlaneGeometry(w * 0.25, h * 0.88), mMat, -w * 0.37, -h * 0.03, 1.24, 0, 0.35, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.26, h * 0.92, 0.36), backMat, w * 0.38, -h * 0.03, 1.0, 0, -0.35, 0);
        addMiniMesh(grp, new THREE.PlaneGeometry(w * 0.25, h * 0.88), mMat, w * 0.37, -h * 0.03, 1.24, 0, -0.35, 0);
      } else if (shape === 'screen_curved') {
        var cTex = makeMiniLedTexture(el, sc.name, accentHex);
        var cMat = new THREE.MeshStandardMaterial({
          map: cTex,
          emissive: new THREE.Color(el.lightEnabled === false ? 0x000000 : 0xffffff),
          emissiveMap: cTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : 0.85,
          roughness: 0.22,
          side: THREE.DoubleSide,
        });
        var radius = Math.max(4, w * 0.72);
        var thetaLen = Math.max(0.7, Math.min(1.9, w / radius));
        var curveMesh = new THREE.Mesh(new THREE.CylinderGeometry(radius, radius, h, 26, 1, true, Math.PI - thetaLen * 0.5, thetaLen), cMat);
        curveMesh.position.z = radius - d * 0.65;
        grp.add(curveMesh);
      } else if (shape === 'screen_circle') {
        var cirTex = makeMiniLedTexture(el, sc.name, accentHex);
        var cirMat = new THREE.MeshStandardMaterial({
          map: cirTex,
          emissive: new THREE.Color(el.lightEnabled === false ? 0x000000 : 0xffffff),
          emissiveMap: cirTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : 0.82,
          side: THREE.DoubleSide,
        });
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.5, 0.22, 10, 30), metalMat, 0, 0, 0);
        addMiniMesh(grp, new THREE.CircleGeometry(w * 0.48, 26), cirMat, 0, 0, 0.14);
      } else if (shape === 'screen_ring') {
        var rTex = makeMiniLedTexture(el, sc.name, accentHex);
        var rMat = new THREE.MeshStandardMaterial({
          map: rTex,
          emissive: new THREE.Color(el.lightEnabled === false ? 0x000000 : 0xffffff),
          emissiveMap: rTex,
          emissiveIntensity: el.lightEnabled === false ? 0.08 : 0.84,
          side: THREE.DoubleSide,
        });
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.5, w * 0.5, h, 30, 1, true), rMat, 0, 0, 0);
      } else if (shape === 'spotlight' || shape === 'followspot') {
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.7, h * 0.3, d * 0.7), metalMat, 0, h * 0.25, 0);
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.26, w * 0.36, h * 0.65, 12), metalMat, 0, -h * 0.08, 0);
        if (el.lightEnabled !== false) {
          var lRange = Math.max(2, Math.min(18, Number(el.lightRange) || 9));
          var lAng = Math.max(8, Math.min(55, Number(el.lightAngle) || 26));
          var coneRad = Math.min(4.8, Math.tan((lAng * 0.5 * Math.PI) / 180) * lRange);
          var coneMat = new THREE.MeshBasicMaterial({
            color: new THREE.Color(el.color || accentHex),
            transparent: true,
            opacity: 0.16,
            depthWrite: false,
            blending: THREE.AdditiveBlending,
            side: THREE.DoubleSide,
          });
          var cone = new THREE.Mesh(new THREE.ConeGeometry(Math.max(0.4, coneRad), lRange, 12, 1, true), coneMat);
          cone.position.set(0, -lRange * 0.5 - 0.15, 0);
          grp.add(cone);
          spotBeams.push(cone);
        }
      } else if (shape === 'light_bar') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), metalMat, 0, 0, 0);
        addMiniMesh(grp, new THREE.BoxGeometry(w * 0.94, h * 0.65, d * 0.55), mat, 0, 0, d * 0.32);
      } else if (shape === 'fx_beam' || shape === 'volumetric') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h * 0.65, d), metalMat, 0, -h * 0.15, 0);
        if (el.lightEnabled !== false) {
          var bRange = Math.max(4, Math.min(16, Number(el.lightRange) || 12));
          var bRad = shape === 'volumetric' ? Math.min(3.4, Math.tan(((Number(el.lightAngle) || 28) * 0.5 * Math.PI) / 180) * bRange) : 0.22;
          var bmMat = new THREE.MeshBasicMaterial({
            color: new THREE.Color(el.color || accentHex),
            transparent: true,
            opacity: shape === 'volumetric' ? 0.14 : 0.42,
            depthWrite: false,
            blending: THREE.AdditiveBlending,
            side: THREE.DoubleSide,
          });
          var bm = new THREE.Mesh(new THREE.ConeGeometry(bRad, bRange, 10, 1, true), bmMat);
          bm.position.set(0, bRange * 0.5, 0);
          bm.rotation.z = Math.PI;
          grp.add(bm);
          laserBeams.push(bm);
        }
      } else if (shape === 'fog') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h * 0.6, d), metalMat, 0, -h * 0.1, 0);
        var fMat = new THREE.MeshBasicMaterial({ color: 0xe2e8f0, transparent: true, opacity: 0.18, depthWrite: false });
        var fOrb = new THREE.Mesh(new THREE.SphereGeometry(w * 0.8, 10, 8), fMat);
        fOrb.position.set(0, h * 0.6, d * 0.35);
        grp.add(fOrb);
      } else if (shape === 'arch') {
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.46, Math.max(0.28, d * 0.38), 10, 32, Math.PI), mat, 0, -h * 0.48, 0);
      } else if (shape === 'speaker') {
        for (var ci = 0; ci < 5; ci++) {
          var cy = -h * 0.4 + (h * 0.8 * ci) / 4;
          addMiniMesh(grp, new THREE.BoxGeometry(w, (h / 5) * 0.86, d), mat, 0, cy, -ci * 0.04, ci * 0.05, 0, 0);
        }
      } else if (shape === 'monolith') {
        addMiniMesh(grp, new THREE.CylinderGeometry(w * 0.34, w * 0.5, h, 4), mat, 0, 0, 0, 0, Math.PI / 4, 0);
      } else if (shape === 'geo_cube') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0, 0.35, 0.5, 0);
      } else if (shape === 'prism') {
        addMiniMesh(grp, new THREE.OctahedronGeometry(Math.max(w, d) * 0.5, 0), mat, 0, 0, 0);
      } else if (shape === 'sculpture_ring') {
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.44, Math.max(0.22, d * 0.32), 10, 28), mat, 0, 0, 0);
        addMiniMesh(grp, new THREE.TorusGeometry(w * 0.3, Math.max(0.15, d * 0.22), 8, 22), metalMat, 0, 0, 0, 0.65, 0.85, 0);
      } else if (shape === 'sculpture_knot') {
        addMiniMesh(grp, new THREE.TorusKnotGeometry(Math.max(w, d) * 0.34, Math.max(0.18, w * 0.085), 40, 8), mat, 0, 0, 0);
      } else if (shape === 'panel_custom' || shape === 'backdrop' || shape === 'drape' || shape === 'trim_bar') {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0);
      } else {
        addMiniMesh(grp, new THREE.BoxGeometry(w, h, d), mat, 0, 0, 0);
        if (el.isFloor) {
          addMiniMesh(grp, new THREE.BoxGeometry(w + 0.06, 0.09, 0.09), trimAccentMat, 0, h * 0.46, d * 0.5);
        }
      }

      grp.position.set(Number(el.x) || 0, Number(el.y) || 0, Number(el.z) || 0);
      grp.rotation.set(
        ((Number(el.rx) || 0) * Math.PI) / 180,
        ((Number(el.ry) || 0) * Math.PI) / 180,
        ((Number(el.rz) || 0) * Math.PI) / 180
      );
      inner.add(grp);
    }

    // Preserve exact real-world proportions while fitting the preview viewport cleanly
    inner.updateMatrixWorld(true);
    var rawBox = new THREE.Box3().setFromObject(inner);
    var rawSize = new THREE.Vector3();
    var rawCenter = new THREE.Vector3();
    rawBox.getSize(rawSize);
    rawBox.getCenter(rawCenter);
    var maxSpan = Math.max(rawSize.x, rawSize.y, rawSize.z, 6);
    var normScale = 2.6 / maxSpan;
    inner.scale.setScalar(normScale);
    inner.position.set(-rawCenter.x * normScale, -rawBox.min.y * normScale, -rawCenter.z * normScale);

    // Subtle ground reference grid scaled proportionally so size differences stay legible
    var floorSize = Math.max(2.2, Math.min(3.4, maxSpan * normScale * 1.12));
    var refGrid = new THREE.GridHelper(floorSize, 10, new THREE.Color(accentHex), 0x1e293b);
    refGrid.position.y = 0.004;
    stageGroup.add(refGrid);

    // Optional live tour FX hint overlay (never alters the real stage structure/geometry)
    var fxCfg = opts.stageCfg || {};
    if (fxCfg.pyro) {
      var pMat = new THREE.MeshBasicMaterial({ color: 0xf97316, transparent: true, opacity: 0.65, depthWrite: false });
      [-0.75, 0.75].forEach(function (px) {
        var jet = new THREE.Mesh(new THREE.ConeGeometry(0.08, 0.42, 8), pMat);
        jet.position.set(px, 0.32, 0.55);
        stageGroup.add(jet);
        pyroJets.push(jet);
      });
    }

    stageGroup.add(inner);
    root.add(stageGroup);
    root.userData.interactiveGroup = stageGroup;
    root.userData.baseY = 0;
    root.userData.selectedStageId = opts.selectedStageId || sc.id || '';
    root.userData.isCustomStage = true;
    root.userData.spotBeams = spotBeams;
    root.userData.laserBeams = laserBeams;
    root.userData.pyroJets = pyroJets;
    return root;
  }

  function createConcertStage3D(opts) {
    if (opts && (opts.stageScene || opts.explicitEmpty)) {
      return createCustomStageScene3D(opts);
    }
    var THREE = window.THREE;
    var root = new THREE.Group();
    var cfg = (opts && opts.stageCfg) || {};
    var accentHex = (opts && opts.accentColor) || '#38bdf8';
    var accent = new THREE.Color(accentHex);
    var metalMap = getBrushedMetalTexture(true);

    var deckMat = new THREE.MeshStandardMaterial({ color: 0x11141c, roughness: 0.24, metalness: 0.55 });
    var trimMat = new THREE.MeshStandardMaterial({ color: accent, emissive: accent, emissiveIntensity: 0.55, roughness: 0.25 });
    var trussMat = new THREE.MeshStandardMaterial({ color: 0xcbd5e1, map: metalMap, roughness: 0.22, metalness: 0.92 });
    var cabMat = new THREE.MeshStandardMaterial({ color: 0x181b24, roughness: 0.5, metalness: 0.25 });
    var grilleMat = new THREE.MeshStandardMaterial({ map: getSpeakerMeshTexture(), roughness: 0.65, metalness: 0.25 });

    var stageGroup = new THREE.Group();

    // Main stage deck + front thrust catwalk (min Y = 0)
    var mainDeck = new THREE.Mesh(new THREE.BoxGeometry(2.05, 0.22, 1.24), deckMat);
    mainDeck.position.set(0, 0.11, -0.05);
    mainDeck.castShadow = true;
    mainDeck.receiveShadow = true;
    stageGroup.add(mainDeck);

    var catwalk = new THREE.Mesh(new THREE.BoxGeometry(0.56, 0.18, 0.62), deckMat);
    catwalk.position.set(0, 0.09, 0.72);
    catwalk.castShadow = true;
    catwalk.receiveShadow = true;
    stageGroup.add(catwalk);

    // Subtle LED edge trim along stage front
    var frontTrim = new THREE.Mesh(new THREE.BoxGeometry(2.06, 0.028, 0.03), trimMat);
    frontTrim.position.set(0, 0.21, 0.57);
    stageGroup.add(frontTrim);

    // Side Line-Array PA Columns + Subwoofers
    [-1.12, 1.12].forEach(function (sx) {
      var sub = new THREE.Mesh(new THREE.BoxGeometry(0.32, 0.36, 0.42), cabMat);
      sub.position.set(sx, 0.18, 0.24);
      sub.castShadow = true;
      stageGroup.add(sub);

      var tower = new THREE.Mesh(new THREE.CylinderGeometry(0.032, 0.038, 1.38, 10), trussMat);
      tower.position.set(sx * 0.9, 0.88, -0.52);
      stageGroup.add(tower);

      // Hanging line array speakers (3 stacked elements)
      for (var la = 0; la < 3; la++) {
        var box = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.13, 0.22), grilleMat);
        box.position.set(sx * 0.86, 1.06 - la * 0.15, 0.15);
        box.rotation.x = 0.12 * la;
        stageGroup.add(box);
      }
    });

    // Overhead Truss Arch
    var topTruss = new THREE.Mesh(new THREE.BoxGeometry(2.14, 0.085, 0.12), trussMat);
    topTruss.position.set(0, 1.54, -0.45);
    topTruss.castShadow = true;
    stageGroup.add(topTruss);

    var frontTruss = new THREE.Mesh(new THREE.BoxGeometry(2.02, 0.065, 0.08), trussMat);
    frontTruss.position.set(0, 1.48, 0.22);
    stageGroup.add(frontTruss);

    [-0.95, 0.95].forEach(function (bx) {
      var sideBeam = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.06, 0.72), trussMat);
      sideBeam.position.set(bx, 1.51, -0.12);
      stageGroup.add(sideBeam);
    });

    // Rear LED Backdrop Screen (reflects poster or tour title)
    var ledActive = cfg.ledWalls !== false;
    var screenTex = getAlbumCoverTexture({
      title: (opts && opts.title) || 'ALL STARZ TOUR',
      artist: (opts && opts.artist) || 'LIVE CONCERT',
      coverUrl: (opts && opts.posterUrl) || '',
      toneIdx: (opts && opts.toneIdx) || 3,
    });
    var screenMat = new THREE.MeshStandardMaterial({
      map: screenTex,
      emissive: ledActive ? new THREE.Color(0xffffff) : new THREE.Color(0x000000),
      emissiveMap: screenTex,
      emissiveIntensity: ledActive ? 0.58 : 0.06,
      roughness: 0.2,
      metalness: 0.12,
    });
    var ledScreen = new THREE.Mesh(new THREE.BoxGeometry(1.52, 0.88, 0.05), screenMat);
    ledScreen.position.set(0, 0.84, -0.58);
    stageGroup.add(ledScreen);

    // Overhead Spotlights + Volumetric Light Cones (if lightingPro)
    var spotBeams = [];
    var hasProLight = !!cfg.lightingPro;
    var beamMat = new THREE.MeshBasicMaterial({
      color: accent,
      transparent: true,
      opacity: hasProLight ? 0.18 : 0.09,
      depthWrite: false,
      side: THREE.DoubleSide,
    });
    [-0.64, -0.22, 0.22, 0.64].forEach(function (lx, idx) {
      var can = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.055, 0.12, 10), cabMat);
      can.position.set(lx, 1.44, 0.18);
      can.rotation.x = 0.42;
      stageGroup.add(can);

      var beam = new THREE.Mesh(new THREE.ConeGeometry(0.28, 1.28, 14, 1, true), beamMat);
      beam.position.set(lx, 0.84, 0.04);
      beam.rotation.z = (idx - 1.5) * 0.12;
      beam.rotation.x = -0.18;
      stageGroup.add(beam);
      spotBeams.push(beam);
    });

    // Optional Lasers
    var laserBeams = [];
    if (cfg.lasers) {
      var laserMat = new THREE.MeshBasicMaterial({ color: 0x34d399, transparent: true, opacity: 0.45, depthWrite: false });
      for (var l = -2; l <= 2; l++) {
        var lz = new THREE.Mesh(new THREE.CylinderGeometry(0.009, 0.009, 1.55, 6), laserMat);
        lz.position.set(l * 0.26, 0.92, -0.12);
        lz.rotation.z = l * 0.24;
        lz.rotation.x = 0.55;
        stageGroup.add(lz);
        laserBeams.push(lz);
      }
    }

    // Optional Pyro Jets
    var pyroJets = [];
    if (cfg.pyro) {
      var pyroMat = new THREE.MeshBasicMaterial({ color: 0xf97316, transparent: true, opacity: 0.72, depthWrite: false });
      [-0.72, 0.72].forEach(function (px) {
        var jet = new THREE.Mesh(new THREE.ConeGeometry(0.09, 0.48, 10), pyroMat);
        jet.position.set(px, 0.46, 0.48);
        stageGroup.add(jet);
        pyroJets.push(jet);
      });
    }

    // Center mic stand silhouette on stage
    var micStand = new THREE.Mesh(new THREE.CylinderGeometry(0.014, 0.016, 0.44, 8), trussMat);
    micStand.position.set(0, 0.42, 0.76);
    stageGroup.add(micStand);
    var micCap = new THREE.Mesh(new THREE.SphereGeometry(0.032, 10, 8), trimMat);
    micCap.position.set(0, 0.65, 0.76);
    stageGroup.add(micCap);

    root.add(stageGroup);
    root.userData.interactiveGroup = stageGroup;
    root.userData.baseY = 0;
    root.userData.spotBeams = spotBeams;
    root.userData.laserBeams = laserBeams;
    root.userData.pyroJets = pyroJets;
    root.userData.screenMat = screenMat;
    root.userData.trimMat = trimMat;
    return root;
  }

  function createVipPass3D(opts) {
    var THREE = window.THREE;
    var root = new THREE.Group();
    var accentHex = (opts && opts.accentColor) || '#38bdf8';
    var accent = new THREE.Color(accentHex);
    var metalMap = getBrushedMetalTexture(true);

    var frameMat = new THREE.MeshStandardMaterial({ color: 0xd0d7e3, map: metalMap, roughness: 0.2, metalness: 0.9 });
    var faceMat = new THREE.MeshStandardMaterial({ map: getVipPassTexture(opts), roughness: 0.22, metalness: 0.14 });
    var backMat = new THREE.MeshStandardMaterial({ color: 0x0f1219, roughness: 0.35, metalness: 0.3 });
    var strapMat = new THREE.MeshStandardMaterial({ color: accent, roughness: 0.5, metalness: 0.15 });

    var passUnit = new THREE.Group();
    passUnit.position.y = 0.88;

    // Metallic laminated VIP card
    var card = new THREE.Mesh(
      new THREE.BoxGeometry(0.92, 1.24, 0.045),
      [frameMat, frameMat, frameMat, frameMat, faceMat, backMat]
    );
    card.castShadow = true;
    passUnit.add(card);

    // Top clip ring & lanyard strap
    var ring = new THREE.Mesh(new THREE.TorusGeometry(0.08, 0.016, 8, 20), frameMat);
    ring.position.set(0, 0.67, 0);
    passUnit.add(ring);

    var clip = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.08, 0.06), frameMat);
    clip.position.set(0, 0.62, 0);
    passUnit.add(clip);

    [-1, 1].forEach(function (side) {
      var ribbon = new THREE.Mesh(new THREE.BoxGeometry(0.09, 0.52, 0.012), strapMat);
      ribbon.position.set(side * 0.14, 0.94, 0);
      ribbon.rotation.z = side * -0.42;
      passUnit.add(ribbon);
    });

    root.add(passUnit);
    root.userData.interactiveGroup = passUnit;
    root.userData.baseY = 0.88;
    return root;
  }

  function buildObject3D(kind, opts) {
    if (!window.THREE) return null;
    if (kind === 'headphones') return createHeadphones3D(opts);
    if (kind === 'microphone') return createMicrophone3D(opts);
    if (kind === 'speaker') return createSpeaker3D(opts);
    if (kind === 'studio_console') return createStudioConsole3D(opts);
    if (kind === 'trophy') return createTrophy3D(opts);
    if (kind === 'smartphone') return createSmartphone3D(opts);
    if (kind === 'concert_stage') return createConcertStage3D(opts);
    if (kind === 'vip_pass') return createVipPass3D(opts);
    if (kind === 'vinyl_album') return createVinylAlbum3D(opts);
    return createVinylAlbum3D(opts);
  }

  function updateObjectAnimation(obj, dt, elapsed, state) {
    if (!obj || !obj.userData) return;
    var animOn = !window.StarzGraphicsPrefs || window.StarzGraphicsPrefs.get().animations;
    var playing = !!(state && state.playing);
    var beatPulse = (state && state.beatPulse) || 0;
    var tapSpring = (state && state.tapSpring) || 0;

    if (obj.userData.discGroup) {
      var spinSpeed = playing ? (1.9 + beatPulse * 0.6) : (animOn ? 0.38 : 0);
      spinSpeed += tapSpring * 5.0;
      obj.userData.discGroup.rotation.z -= dt * spinSpeed;
    }
    if (obj.userData.spinBadge && animOn) {
      obj.userData.spinBadge.rotation.y += dt * (0.7 + tapSpring * 6.0);
    }
    if (obj.userData.wooferCone) {
      var sc = 1 + (playing ? beatPulse * 0.08 : Math.sin(elapsed * 2) * 0.01) + tapSpring * 0.12;
      obj.userData.wooferCone.scale.set(sc, sc, 1);
    }
    if (obj.userData.spotBeams && obj.userData.spotBeams.length > 0 && animOn) {
      for (var sb = 0; sb < obj.userData.spotBeams.length; sb++) {
        var sway = Math.sin(elapsed * (playing ? 3.2 : 1.4) + sb * 1.1) * 0.18;
        obj.userData.spotBeams[sb].rotation.z = ((sb - 1.5) * 0.12) + sway;
      }
    }
    if (obj.userData.laserBeams && obj.userData.laserBeams.length > 0 && animOn) {
      for (var lb = 0; lb < obj.userData.laserBeams.length; lb++) {
        obj.userData.laserBeams[lb].rotation.z = (lb - 2) * 0.24 + Math.cos(elapsed * 2.5 + lb) * 0.08;
      }
    }
    if (obj.userData.pyroJets && obj.userData.pyroJets.length > 0 && animOn) {
      var pyroScale = 0.85 + Math.abs(Math.sin(elapsed * 6.5)) * 0.35 + tapSpring * 0.45;
      for (var pj = 0; pj < obj.userData.pyroJets.length; pj++) {
        obj.userData.pyroJets[pj].scale.set(1, pyroScale, 1);
      }
    }
    if (obj.userData.trimMat && animOn) {
      obj.userData.trimMat.emissiveIntensity = 0.45 + (playing ? beatPulse * 0.8 : Math.sin(elapsed * 2) * 0.15) + tapSpring * 0.9;
    }
    if (obj.userData.padMats && obj.userData.padMats.length > 0 && animOn) {
      var idx = Math.floor(elapsed * (playing ? 6 : 2)) % obj.userData.padMats.length;
      for (var i = 0; i < obj.userData.padMats.length; i++) {
        obj.userData.padMats[i].emissiveIntensity = i === idx ? (playing ? 1.55 : 0.95) : 0.32;
      }
    }
    if (obj.userData.interactiveGroup && animOn) {
      var baseY = Number(obj.userData.baseY || 0);
      var floatAmp = obj.userData.spotBeams ? 0.008 : (playing ? 0.032 : 0.022);
      var bob = Math.sin(elapsed * 2.1) * floatAmp + tapSpring * (obj.userData.spotBeams ? 0.06 : 0.16);
      obj.userData.interactiveGroup.position.y = baseY + bob;
      if (tapSpring > 0.001) {
        var popScale = 1 + tapSpring * 0.08;
        obj.userData.interactiveGroup.scale.set(popScale, popScale, popScale);
      } else {
        obj.userData.interactiveGroup.scale.set(1, 1, 1);
      }
    }
  }

  window.StarzThreeAssets = {
    TONE_PALETTES: TONE_PALETTES,
    buildObject3D: buildObject3D,
    updateObjectAnimation: updateObjectAnimation,
    getAlbumCoverTexture: getAlbumCoverTexture,
    getVinylGroovesTexture: getVinylGroovesTexture,
  };
})();
