/* ==========================================================================
 * ALL STARZ — Procedural Composite 3D Artist Avatars & Animation Rig
 * Distinct per-artist look + customizer (outfits, hairstyles, accessories)
 * ========================================================================== */
(function () {
  'use strict';

  var SKIN_TONES = [
    { id: 'ivory', label: 'Porcelaine', hex: '#f4c7a5' },
    { id: 'warm', label: 'Doré', hex: '#dba175' },
    { id: 'olive', label: 'Ambré', hex: '#c48358' },
    { id: 'caramel', label: 'Caramel', hex: '#9e623d' },
    { id: 'espresso', label: 'Ébène', hex: '#5f3723' },
    { id: 'deep', label: 'Obsidienne', hex: '#432517' },
  ];

  var HAIR_STYLES = [
    { id: 'fade', label: 'Dégradé Taper' },
    { id: 'afro', label: 'Afro Sculpté' },
    { id: 'dreads', label: 'Locks / Tresses' },
    { id: 'bob', label: 'Carré Studio' },
    { id: 'undercut', label: 'Crête Moderne' },
    { id: 'bun', label: 'Chignon Scène' },
  ];

  var OUTFIT_STYLES = [
    { id: 'streetwear', label: 'Streetwear Hoodie' },
    { id: 'luxury_suit', label: 'Costume Gala' },
    { id: 'stage_glam', label: 'Scène Metallic' },
    { id: 'cyber_tech', label: 'Cyber Nuit' },
    { id: 'retro_classic', label: 'Varsity Rétro' },
  ];

  var ACCESSORIES = [
    { id: 'none', label: 'Aucun' },
    { id: 'sunglasses', label: 'Lunettes Noires' },
    { id: 'gold_chain', label: 'Chaîne Or' },
    { id: 'headphones', label: 'Casque Studio' },
    { id: 'cap', label: 'Casquette' },
    { id: 'hand_mic', label: 'Micro Scène' },
  ];

  var ACCENT_COLORS = [
    { id: 'violet', label: 'Violet Starz', hex: '#8b5cf6' },
    { id: 'cyan', label: 'Bleu Nuit', hex: '#38bdf8' },
    { id: 'crimson', label: 'Rouge Scène', hex: '#f43f5e' },
    { id: 'gold', label: 'Or Royal', hex: '#f59e0b' },
    { id: 'emerald', label: 'Émeraude', hex: '#10b981' },
    { id: 'silver', label: 'Titane Pur', hex: '#e2e8f0' },
  ];

  var HAIR_COLORS = ['#111319', '#2b1b12', '#522e19', '#8a5a2b', '#cbd5e1', '#ec4899', '#38bdf8'];

  function hashSeed(input) {
    var s = String(input || 'starz');
    var h = 2166136261;
    for (var i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return h >>> 0;
  }

  function resolveArtistLook(profile) {
    var p = profile || {};
    var custom = p.avatar3d && typeof p.avatar3d === 'object' ? p.avatar3d : null;
    var seed = hashSeed((p.id || '') + '|' + (p.name || p.stageName || 'Artist') + '|' + (p.genre || 'pop'));

    var skinIdx = seed % SKIN_TONES.length;
    var hairIdx = (seed >>> 3) % HAIR_STYLES.length;
    var outfitIdx = (seed >>> 6) % OUTFIT_STYLES.length;
    var accIdx = (seed >>> 9) % ACCESSORIES.length;
    var accentIdx = (seed >>> 12) % ACCENT_COLORS.length;
    var hairColorIdx = (seed >>> 15) % HAIR_COLORS.length;

    // Genre-driven stylistic weighting for NPCs & first default
    if (!custom) {
      var g = String(p.genre || '').toLowerCase();
      if (g === 'urban' || g === 'hiphop' || g === 'trap') {
        outfitIdx = (seed % 2 === 0) ? 0 : 4;
        if (accIdx === 0) accIdx = 2;
      } else if (g === 'rnb' || g === 'pop') {
        outfitIdx = (seed % 2 === 0) ? 1 : 2;
      } else if (g === 'electro') {
        outfitIdx = 3;
        accentIdx = 1;
      }
    }

    var base = {
      skinTone: SKIN_TONES[skinIdx].id,
      hairStyle: HAIR_STYLES[hairIdx].id,
      outfitStyle: OUTFIT_STYLES[outfitIdx].id,
      accessory: ACCESSORIES[accIdx].id,
      accentColor: ACCENT_COLORS[accentIdx].id,
      hairColor: HAIR_COLORS[hairColorIdx],
    };

    if (custom) {
      if (custom.skinTone) base.skinTone = custom.skinTone;
      if (custom.hairStyle) base.hairStyle = custom.hairStyle;
      if (custom.outfitStyle) base.outfitStyle = custom.outfitStyle;
      if (custom.accessory) base.accessory = custom.accessory;
      if (custom.accentColor) base.accentColor = custom.accentColor;
      if (custom.hairColor) base.hairColor = custom.hairColor;
    }
    return base;
  }

  function findOptHex(list, id, fallbackHex) {
    for (var i = 0; i < list.length; i++) {
      if (list[i].id === id) return list[i].hex;
    }
    return fallbackHex;
  }

  function buildArtistAvatar3D(profile, initialAnimState) {
    var THREE = window.THREE;
    if (!THREE) return null;

    var look = resolveArtistLook(profile);
    var skinHex = findOptHex(SKIN_TONES, look.skinTone, '#c48358');
    var accentHex = findOptHex(ACCENT_COLORS, look.accentColor, '#8b5cf6');
    var accentColor = new THREE.Color(accentHex);

    var root = new THREE.Group();
    var rig = {
      root: root,
      animState: initialAnimState || 'idle',
      pelvis: new THREE.Group(),
      torso: new THREE.Group(),
      head: new THREE.Group(),
      leftArm: new THREE.Group(),
      rightArm: new THREE.Group(),
      leftLeg: new THREE.Group(),
      rightLeg: new THREE.Group(),
      pedestalRingMat: null,
    };

    // Pedestal stage disc (grounded at Y = 0)
    var pedMat = new THREE.MeshStandardMaterial({ color: 0x12151f, roughness: 0.42, metalness: 0.52 });
    var ped = new THREE.Mesh(new THREE.CylinderGeometry(0.62, 0.68, 0.08, 28), pedMat);
    ped.position.y = 0.04;
    ped.receiveShadow = true;
    root.add(ped);

    var ringMat = new THREE.MeshStandardMaterial({
      color: accentColor,
      emissive: accentColor,
      emissiveIntensity: 0.85,
      roughness: 0.25,
    });
    rig.pedestalRingMat = ringMat;
    var pedRing = new THREE.Mesh(new THREE.TorusGeometry(0.61, 0.02, 8, 32), ringMat);
    pedRing.rotation.x = Math.PI / 2;
    pedRing.position.y = 0.08;
    root.add(pedRing);

    // Materials by outfit
    var skinMat = new THREE.MeshStandardMaterial({ color: skinHex, roughness: 0.68, metalness: 0.04 });
    var hairMat = new THREE.MeshStandardMaterial({ color: look.hairColor || '#15171e', roughness: 0.78, metalness: 0.08 });
    var pantsHex = look.outfitStyle === 'luxury_suit' ? 0x141720
      : look.outfitStyle === 'stage_glam' ? 0x1b1429
      : look.outfitStyle === 'cyber_tech' ? 0x0f172a
      : 0x1e293b;
    var jacketHex = look.outfitStyle === 'luxury_suit' ? 0x161925
      : look.outfitStyle === 'stage_glam' ? 0x3b1764
      : look.outfitStyle === 'cyber_tech' ? 0x111827
      : look.outfitStyle === 'retro_classic' ? 0x7f1d1d
      : 0x1e2230;
    var jacketRough = look.outfitStyle === 'stage_glam' ? 0.28 : (look.outfitStyle === 'cyber_tech' ? 0.35 : 0.82);
    var jacketMetal = look.outfitStyle === 'stage_glam' ? 0.65 : (look.outfitStyle === 'cyber_tech' ? 0.45 : 0.08);

    var jacketMat = new THREE.MeshStandardMaterial({ color: jacketHex, roughness: jacketRough, metalness: jacketMetal });
    var pantsMat = new THREE.MeshStandardMaterial({ color: pantsHex, roughness: 0.84, metalness: 0.05 });
    var shoeMat = new THREE.MeshStandardMaterial({ color: 0xf8fafc, roughness: 0.36, metalness: 0.12 });
    var trimMat = new THREE.MeshStandardMaterial({ color: accentColor, roughness: 0.24, metalness: 0.75, emissive: accentColor, emissiveIntensity: 0.18 });
    var goldMat = new THREE.MeshStandardMaterial({ color: 0xfacc15, roughness: 0.18, metalness: 0.94 });
    var eyeMat = new THREE.MeshStandardMaterial({ color: 0x0f172a, roughness: 0.15, metalness: 0.2 });

    // Character rig placed above pedestal top (Y = 0.08)
    rig.pelvis.position.set(0, 0.82, 0);
    root.add(rig.pelvis);

    // Legs (hanging down from pelvis pivot to Y ~ 0.08)
    [-1, 1].forEach(function (side) {
      var legPivot = side < 0 ? rig.leftLeg : rig.rightLeg;
      legPivot.position.set(side * 0.14, 0, 0);

      var legMesh = new THREE.Mesh(new THREE.CapsuleGeometry(0.095, 0.42, 6, 12), pantsMat);
      legMesh.position.y = -0.34;
      legMesh.castShadow = true;
      legPivot.add(legMesh);

      var shoe = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.11, 0.28), shoeMat);
      shoe.position.set(0, -0.66, 0.05);
      shoe.castShadow = true;
      legPivot.add(shoe);

      var sole = new THREE.Mesh(new THREE.BoxGeometry(0.19, 0.035, 0.29), trimMat);
      sole.position.set(0, -0.71, 0.05);
      legPivot.add(sole);

      rig.pelvis.add(legPivot);
    });

    // Torso
    rig.torso.position.set(0, 0.04, 0);
    rig.pelvis.add(rig.torso);

    var chest = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.19, 0.54, 16), jacketMat);
    chest.position.y = 0.27;
    chest.castShadow = true;
    rig.torso.add(chest);

    // Outfit signature details
    if (look.outfitStyle === 'streetwear' || look.outfitStyle === 'retro_classic') {
      var stripe = new THREE.Mesh(new THREE.BoxGeometry(0.49, 0.09, 0.34), trimMat);
      stripe.position.set(0, 0.26, 0.01);
      rig.torso.add(stripe);
    } else if (look.outfitStyle === 'luxury_suit') {
      var shirt = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.42, 0.39), shoeMat);
      shirt.position.set(0, 0.3, 0.03);
      rig.torso.add(shirt);
    } else if (look.outfitStyle === 'cyber_tech') {
      var collarLight = new THREE.Mesh(new THREE.TorusGeometry(0.2, 0.025, 8, 20), trimMat);
      collarLight.rotation.x = Math.PI / 2;
      collarLight.position.y = 0.53;
      rig.torso.add(collarLight);
    }

    // Arms
    [-1, 1].forEach(function (side) {
      var armPivot = side < 0 ? rig.leftArm : rig.rightArm;
      armPivot.position.set(side * 0.28, 0.48, 0);

      var sleeve = new THREE.Mesh(new THREE.CapsuleGeometry(0.075, 0.36, 6, 10), jacketMat);
      sleeve.position.y = -0.22;
      sleeve.castShadow = true;
      armPivot.add(sleeve);

      var hand = new THREE.Mesh(new THREE.SphereGeometry(0.072, 12, 10), skinMat);
      hand.position.y = -0.45;
      armPivot.add(hand);

      // Optional hand microphone on right hand
      if (side > 0 && look.accessory === 'hand_mic') {
        var micStick = new THREE.Mesh(new THREE.CylinderGeometry(0.024, 0.018, 0.2, 10), eyeMat);
        micStick.rotation.x = Math.PI / 2.2;
        micStick.position.set(0, -0.45, 0.11);
        armPivot.add(micStick);

        var micBall = new THREE.Mesh(new THREE.SphereGeometry(0.048, 12, 10), goldMat);
        micBall.position.set(0, -0.42, 0.22);
        armPivot.add(micBall);
      }

      rig.torso.add(armPivot);
    });

    // Neck & Head
    var neck = new THREE.Mesh(new THREE.CylinderGeometry(0.085, 0.095, 0.14, 12), skinMat);
    neck.position.y = 0.56;
    rig.torso.add(neck);

    rig.head.position.set(0, 0.78, 0);
    rig.torso.add(rig.head);

    var cranium = new THREE.Mesh(new THREE.SphereGeometry(0.22, 20, 16), skinMat);
    cranium.scale.set(0.95, 1.06, 0.98);
    cranium.castShadow = true;
    rig.head.add(cranium);

    // Eyes / Sunglasses
    if (look.accessory === 'sunglasses') {
      var glassMat = new THREE.MeshStandardMaterial({ color: 0x090a10, roughness: 0.08, metalness: 0.85 });
      var frame = new THREE.Mesh(new THREE.BoxGeometry(0.34, 0.085, 0.06), glassMat);
      frame.position.set(0, 0.02, 0.2);
      rig.head.add(frame);
      var bridge = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.022, 0.14), trimMat);
      bridge.position.set(0, 0.04, 0.15);
      rig.head.add(bridge);
    } else {
      [-1, 1].forEach(function (side) {
        var eye = new THREE.Mesh(new THREE.SphereGeometry(0.026, 10, 8), eyeMat);
        eye.position.set(side * 0.075, 0.025, 0.2);
        rig.head.add(eye);
      });
    }

    // Hairstyles
    if (look.hairStyle === 'afro') {
      var afro = new THREE.Mesh(new THREE.SphereGeometry(0.275, 18, 14), hairMat);
      afro.position.set(0, 0.08, -0.03);
      rig.head.add(afro);
    } else if (look.hairStyle === 'dreads') {
      var capHair = new THREE.Mesh(new THREE.SphereGeometry(0.23, 16, 12, 0, Math.PI * 2, 0, Math.PI * 0.55), hairMat);
      capHair.position.y = 0.03;
      rig.head.add(capHair);
      for (var d = 0; d < 7; d++) {
        var ang = -1.2 + d * 0.4;
        var loc = new THREE.Mesh(new THREE.CapsuleGeometry(0.032, 0.2, 4, 8), hairMat);
        loc.position.set(Math.sin(ang) * 0.21, -0.05, Math.cos(ang) * -0.18);
        rig.head.add(loc);
      }
    } else if (look.hairStyle === 'bob') {
      var bob = new THREE.Mesh(new THREE.CylinderGeometry(0.25, 0.27, 0.3, 16), hairMat);
      bob.position.set(0, 0.02, -0.04);
      rig.head.add(bob);
    } else if (look.hairStyle === 'undercut') {
      var top = new THREE.Mesh(new THREE.BoxGeometry(0.16, 0.14, 0.34), hairMat);
      top.position.set(0, 0.22, 0.01);
      rig.head.add(top);
    } else if (look.hairStyle === 'bun') {
      var hairBase = new THREE.Mesh(new THREE.SphereGeometry(0.226, 16, 12, 0, Math.PI * 2, 0, Math.PI * 0.58), hairMat);
      hairBase.position.y = 0.02;
      rig.head.add(hairBase);
      var bun = new THREE.Mesh(new THREE.SphereGeometry(0.1, 12, 10), hairMat);
      bun.position.set(0, 0.25, -0.08);
      rig.head.add(bun);
    } else {
      // Fade
      var fade = new THREE.Mesh(new THREE.CylinderGeometry(0.205, 0.22, 0.12, 16), hairMat);
      fade.position.set(0, 0.15, -0.01);
      rig.head.add(fade);
    }

    // Accessories
    if (look.accessory === 'gold_chain') {
      var chain = new THREE.Mesh(new THREE.TorusGeometry(0.15, 0.02, 8, 20), goldMat);
      chain.rotation.x = Math.PI * 0.42;
      chain.position.set(0, 0.47, 0.11);
      rig.torso.add(chain);
      var medallion = new THREE.Mesh(new THREE.OctahedronGeometry(0.045, 0), goldMat);
      medallion.position.set(0, 0.34, 0.22);
      rig.torso.add(medallion);
    } else if (look.accessory === 'headphones') {
      var hb = new THREE.Mesh(new THREE.TorusGeometry(0.25, 0.026, 8, 22, Math.PI * 1.05), trimMat);
      hb.position.y = 0.05;
      rig.head.add(hb);
      [-1, 1].forEach(function (side) {
        var ear = new THREE.Mesh(new THREE.CylinderGeometry(0.085, 0.085, 0.055, 14), eyeMat);
        ear.rotation.z = Math.PI / 2;
        ear.position.set(side * 0.24, 0, 0);
        rig.head.add(ear);
      });
    } else if (look.accessory === 'cap') {
      var capCrown = new THREE.Mesh(new THREE.SphereGeometry(0.24, 16, 10, 0, Math.PI * 2, 0, Math.PI * 0.5), trimMat);
      capCrown.position.y = 0.08;
      rig.head.add(capCrown);
      var brim = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.24, 0.025, 16, 1, false, -0.8, 1.6), trimMat);
      brim.position.set(0, 0.1, 0.1);
      brim.rotation.x = 0.12;
      rig.head.add(brim);
    }

    root.userData.rig = rig;
    root.userData.look = look;
    root.userData.interactiveGroup = rig.torso;
    return root;
  }

  function updateAvatarAnimation(avatarRoot, dt, elapsed, opts) {
    if (!avatarRoot || !avatarRoot.userData || !avatarRoot.userData.rig) return;
    var rig = avatarRoot.userData.rig;
    var animOn = !window.StarzGraphicsPrefs || window.StarzGraphicsPrefs.get().animations;
    var state = (opts && opts.animState) || rig.animState || 'idle';
    var tapSpring = (opts && opts.tapSpring) || 0;
    var playing = !!(opts && opts.playing);
    var beatPulse = (opts && opts.beatPulse) || 0;

    if (!animOn) {
      rig.pelvis.position.y = 0.82;
      rig.torso.rotation.set(0, 0, 0);
      rig.head.rotation.set(0, 0, 0);
      rig.leftArm.rotation.set(0, 0, 0.12);
      rig.rightArm.rotation.set(0, 0, -0.12);
      return;
    }

    if (tapSpring > 0.05) state = 'reaction';
    else if (playing && state === 'idle') state = 'perform';

    if (state === 'celebration') {
      var jump = Math.abs(Math.sin(elapsed * 5.2)) * 0.12;
      rig.pelvis.position.y = 0.82 + jump;
      rig.torso.rotation.y = Math.sin(elapsed * 3.0) * 0.18;
      rig.torso.rotation.x = -0.04;
      rig.head.rotation.x = Math.sin(elapsed * 6.5) * 0.08;
      rig.rightArm.rotation.x = -2.35 + Math.sin(elapsed * 8.0) * 0.25;
      rig.rightArm.rotation.z = -0.3;
      rig.leftArm.rotation.x = -2.1 + Math.cos(elapsed * 8.0) * 0.25;
      rig.leftArm.rotation.z = 0.3;
    } else if (state === 'reaction') {
      var pop = Math.sin(tapSpring * Math.PI) * 0.16;
      rig.pelvis.position.y = 0.82 + pop;
      rig.torso.rotation.y = tapSpring * 0.55;
      rig.head.rotation.x = -tapSpring * 0.22;
      rig.rightArm.rotation.x = -tapSpring * 1.9;
      rig.leftArm.rotation.z = 0.18 + tapSpring * 0.35;
    } else if (state === 'perform') {
      var groove = Math.sin(elapsed * 5.5) * (0.04 + beatPulse * 0.05);
      rig.pelvis.position.y = 0.82 + Math.abs(groove) * 0.6;
      rig.torso.rotation.y = Math.sin(elapsed * 2.6) * 0.14;
      rig.torso.rotation.z = Math.cos(elapsed * 2.6) * 0.05;
      rig.head.rotation.x = Math.sin(elapsed * 6.0) * 0.12;
      rig.rightArm.rotation.x = -1.15 + Math.sin(elapsed * 4.5) * 0.15;
      rig.rightArm.rotation.z = -0.15;
      rig.leftArm.rotation.x = -0.35 + Math.cos(elapsed * 5.0) * 0.25;
      rig.leftArm.rotation.z = 0.22;
    } else {
      // Idle breathing & relaxed stage presence
      rig.pelvis.position.y = 0.82 + Math.sin(elapsed * 1.8) * 0.015;
      rig.torso.rotation.y = Math.sin(elapsed * 0.9) * 0.07;
      rig.torso.rotation.z = Math.cos(elapsed * 1.1) * 0.02;
      rig.torso.rotation.x = Math.sin(elapsed * 1.8) * 0.02;
      rig.head.rotation.y = Math.sin(elapsed * 0.7) * 0.12;
      rig.head.rotation.x = Math.sin(elapsed * 1.6) * 0.04;
      rig.leftArm.rotation.set(0.06, 0, 0.14 + Math.sin(elapsed * 1.4) * 0.03);
      rig.rightArm.rotation.set(-0.06, 0, -0.14 - Math.sin(elapsed * 1.4) * 0.03);
    }

    if (rig.pedestalRingMat) {
      rig.pedestalRingMat.emissiveIntensity = playing ? (0.85 + beatPulse * 1.1) : (0.6 + Math.sin(elapsed * 2) * 0.2);
    }
  }

  window.StarzThreeAvatars = {
    SKIN_TONES: SKIN_TONES,
    HAIR_STYLES: HAIR_STYLES,
    OUTFIT_STYLES: OUTFIT_STYLES,
    ACCESSORIES: ACCESSORIES,
    ACCENT_COLORS: ACCENT_COLORS,
    resolveArtistLook: resolveArtistLook,
    buildArtistAvatar3D: buildArtistAvatar3D,
    updateAvatarAnimation: updateAvatarAnimation,
  };
})();
