/* ==========================================================================
 * ALL STARZ — ALL STAGE Catalog, Templates, Materials & Cost/Venue Metrics
 * Strict ES2019 (no optional chaining / nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function round1(v) {
    return Math.round(v * 10) / 10;
  }

  function num(v, fallback) {
    var n = Number(v);
    return Number.isFinite(n) ? n : (fallback || 0);
  }

  var CATEGORY_META = {
    structure: { id: 'structure', label: 'Structures', color: '#94a3b8' },
    screen: { id: 'screen', label: 'Écrans LED', color: '#38bdf8' },
    equipment: { id: 'equipment', label: 'Équipements', color: '#f59e0b' },
    decor: { id: 'decor', label: 'Décoration', color: '#c084fc' },
  };

  var LED_RESOLUTIONS = [
    { id: 'hd', label: 'HD 1080p', pitch: '4.8mm' },
    { id: 'qhd', label: '2K QHD', pitch: '3.9mm' },
    { id: 'uhd4k', label: '4K UHD', pitch: '2.9mm' },
    { id: 'tour8k', label: '8K Tour Pro', pitch: '1.9mm' },
  ];

  var MOTION_TYPES = [
    { id: 'rotate_y', label: 'Rotation Y (360°)' },
    { id: 'oscillate_y', label: 'Élévation verticale' },
    { id: 'slide_x', label: 'Glissement latéral X' },
    { id: 'slide_z', label: 'Avancée scène Z' },
    { id: 'tilt_x', label: 'Bascule / inclinaison' },
    { id: 'pulse_light', label: 'Pulsation lumineuse' },
    { id: 'led_wave', label: 'Scintillement LED' },
  ];

  var EASING_TYPES = [
    { id: 'easeInOut', label: 'Fluide (Ease)' },
    { id: 'linear', label: 'Linéaire' },
    { id: 'easeOut', label: 'Décélération' },
    { id: 'bounce', label: 'Rebond doux' },
  ];

  var SHOWROOM_ENVIRONMENTS = [
    { id: 'theater', label: 'Salle', bg: '#0c1020', fog: '#0c1020', fogDensity: 0.017, floor: '#111624' },
    { id: 'arena', label: 'Arène', bg: '#060913', fog: '#060913', fogDensity: 0.016, floor: '#0a0f1c' },
    { id: 'stadium', label: 'Stade', bg: '#081124', fog: '#0a1428', fogDensity: 0.011, floor: '#10201a' },
    { id: 'festival', label: 'Festival', bg: '#10142a', fog: '#141936', fogDensity: 0.012, floor: '#15191f' },
    { id: 'indoor', label: 'Intérieur', bg: '#111118', fog: '#111118', fogDensity: 0.02, floor: '#18141a' },
  ];

  var DEFAULT_LAYERS = [
    { id: 'architecture', label: 'Architecture' },
    { id: 'screens', label: 'Écrans LED' },
    { id: 'lighting', label: 'Lumières & FX' },
    { id: 'decor', label: 'Décoration' },
  ];

  var MATERIALS = [
    { id: 'matte_dark', label: 'Noir mat', roughness: 0.88, metalness: 0.08, opacity: 1.0, emissive: 0.0 },
    { id: 'metal_brushed', label: 'Métal brossé', roughness: 0.34, metalness: 0.86, opacity: 1.0, emissive: 0.0 },
    { id: 'chrome_mirror', label: 'Chrome miroir', roughness: 0.14, metalness: 0.96, opacity: 1.0, emissive: 0.0 },
    { id: 'glass_acrylic', label: 'Verre fumé', roughness: 0.12, metalness: 0.25, opacity: 0.45, emissive: 0.0 },
    { id: 'velvet_stage', label: 'Velours scène', roughness: 0.94, metalness: 0.02, opacity: 1.0, emissive: 0.0 },
    { id: 'wood_warm', label: 'Bois chaleureux', roughness: 0.68, metalness: 0.06, opacity: 1.0, emissive: 0.0 },
    { id: 'led_panel', label: 'Dalle LED', roughness: 0.26, metalness: 0.2, opacity: 1.0, emissive: 0.85 },
    { id: 'neon_emissive', label: 'Néon émissif', roughness: 0.22, metalness: 0.15, opacity: 1.0, emissive: 1.25 },
    { id: 'concrete_raw', label: 'Béton brut', roughness: 0.9, metalness: 0.04, opacity: 1.0, emissive: 0.0 },
    { id: 'gold_luxe', label: 'Or scénique', roughness: 0.24, metalness: 0.92, opacity: 1.0, emissive: 0.08 },
  ];

  var PALETTES = [
    { id: 'midnight_cyan', label: 'Nocturne Cyan', primary: '#111827', secondary: '#1e293b', accent: '#38bdf8', light: '#38bdf8' },
    { id: 'obsidian_gold', label: 'Obsidienne Or', primary: '#0f0e11', secondary: '#272017', accent: '#eab308', light: '#facc15' },
    { id: 'crimson_arena', label: 'Arène Carmin', primary: '#120d14', secondary: '#2b1322', accent: '#f43f5e', light: '#fb7185' },
    { id: 'emerald_pulse', label: 'Émeraude Pulse', primary: '#0b1416', secondary: '#142a2e', accent: '#10b981', light: '#34d399' },
    { id: 'ultra_violet', label: 'Ultra Violet', primary: '#110d1d', secondary: '#251a40', accent: '#a855f7', light: '#c084fc' },
    { id: 'arctic_white', label: 'Monolithe Blanc', primary: '#1e293b', secondary: '#cbd5e1', accent: '#f8fafc', light: '#e2e8f0' },
  ];

  var LED_CONTENT_PRESETS = [
    { id: 'aurora_pulse', label: 'Aurore Pulse', a: '#0ea5e9', b: '#8b5cf6', c: '#22d3ee' },
    { id: 'neon_grid', label: 'Grille Néon', a: '#38bdf8', b: '#ec4899', c: '#0f172a' },
    { id: 'gold_monolith', label: 'Monolithe Or', a: '#facc15', b: '#b45309', c: '#11100e' },
    { id: 'crimson_beat', label: 'Onde Carmin', a: '#f43f5e', b: '#7c2d12', c: '#0f0a10' },
    { id: 'starfield', label: 'Champ d’étoiles', a: '#f8fafc', b: '#38bdf8', c: '#060812' },
    { id: 'eq_waves', label: 'Égaliseur Live', a: '#10b981', b: '#38bdf8', c: '#090d14' },
    { id: 'solar_eclipse', label: 'Éclipse Solaire', a: '#f97316', b: '#fbbf24', c: '#09070a' },
    { id: 'clean_title', label: 'Logo Tournée', a: '#f8fafc', b: '#38bdf8', c: '#0b1120' },
  ];

  var DEFAULT_LIGHTING_PRESETS = [
    {
      id: 'arena_electric',
      name: 'Arène Électrique',
      ambientColor: '#1e293b',
      ambientIntensity: 0.48,
      keyColor: '#dbeafe',
      keyIntensity: 1.55,
      accentColor: '#38bdf8',
      secondaryColor: '#a855f7',
      fogDensity: 0.018,
      fogColor: '#060913',
      exposure: 1.08,
    },
    {
      id: 'golden_hour',
      name: 'Or Impérial',
      ambientColor: '#292018',
      ambientIntensity: 0.52,
      keyColor: '#fef3c7',
      keyIntensity: 1.65,
      accentColor: '#f59e0b',
      secondaryColor: '#fb7185',
      fogDensity: 0.016,
      fogColor: '#0d0907',
      exposure: 1.12,
    },
    {
      id: 'crimson_drama',
      name: 'Drame Carmin',
      ambientColor: '#24121c',
      ambientIntensity: 0.42,
      keyColor: '#fecdd3',
      keyIntensity: 1.45,
      accentColor: '#f43f5e',
      secondaryColor: '#38bdf8',
      fogDensity: 0.022,
      fogColor: '#0b060a',
      exposure: 1.05,
    },
    {
      id: 'emerald_dome',
      name: 'Dôme Émeraude',
      ambientColor: '#102420',
      ambientIntensity: 0.46,
      keyColor: '#d1fae5',
      keyIntensity: 1.48,
      accentColor: '#10b981',
      secondaryColor: '#06b6d4',
      fogDensity: 0.02,
      fogColor: '#050c0d',
      exposure: 1.06,
    },
    {
      id: 'intimate_warm',
      name: 'Club Intime',
      ambientColor: '#231a15',
      ambientIntensity: 0.55,
      keyColor: '#fed7aa',
      keyIntensity: 1.35,
      accentColor: '#f97316',
      secondaryColor: '#facc15',
      fogDensity: 0.014,
      fogColor: '#0b0807',
      exposure: 1.02,
    },
    {
      id: 'festival_night',
      name: 'Festival Nuit',
      ambientColor: '#181e30',
      ambientIntensity: 0.5,
      keyColor: '#e0f2fe',
      keyIntensity: 1.7,
      accentColor: '#22d3ee',
      secondaryColor: '#e879f9',
      fogDensity: 0.02,
      fogColor: '#050712',
      exposure: 1.15,
    },
  ];

  // 19 Structures + 12 LED Screens + 14 Equipment/Lighting + 9 Decoration = 54 modular elements
  var ELEMENT_CATALOG = [
    // Structures (19)
    { type: 'platform_main', category: 'structure', label: 'Plateforme principale', w: 16, h: 1.2, d: 9, color: '#181e29', material: 'matte_dark', shape: 'box', buildCost: 14000, transportCost: 3200, installCost: 2600, crew: 8, complexity: 6, isFloor: true },
    { type: 'platform_extension', category: 'structure', label: 'Extension latérale', w: 6, h: 1.1, d: 6, color: '#1e293b', material: 'matte_dark', shape: 'box', buildCost: 5200, transportCost: 1100, installCost: 900, crew: 3, complexity: 3, isFloor: true },
    { type: 'runway', category: 'structure', label: 'Passerelle centrale', w: 3.4, h: 1.1, d: 10, color: '#1e293b', material: 'chrome_mirror', shape: 'box', buildCost: 6800, transportCost: 1600, installCost: 1400, crew: 4, complexity: 5, isFloor: true },
    { type: 'runway_t', category: 'structure', label: 'Passerelle en T', w: 11, h: 1.1, d: 11, color: '#1e293b', material: 'chrome_mirror', shape: 'runway_t', buildCost: 9400, transportCost: 2200, installCost: 1900, crew: 5, complexity: 6, isFloor: true },
    { type: 'runway_cross', category: 'structure', label: 'Passerelle en croix', w: 13, h: 1.1, d: 13, color: '#1f2937', material: 'chrome_mirror', shape: 'runway_cross', buildCost: 12200, transportCost: 2800, installCost: 2400, crew: 6, complexity: 7, isFloor: true },
    { type: 'platform_secondary', category: 'structure', label: 'Plateforme B-Stage', w: 5.5, h: 1.0, d: 5.5, color: '#1e293b', material: 'matte_dark', shape: 'box', buildCost: 4800, transportCost: 1200, installCost: 1000, crew: 3, complexity: 4, isFloor: true },
    { type: 'platform_circular', category: 'structure', label: 'Plateforme circulaire', w: 8, h: 1.15, d: 8, color: '#181e29', material: 'chrome_mirror', shape: 'cylinder', buildCost: 9200, transportCost: 2300, installCost: 1950, crew: 5, complexity: 7, isFloor: true },
    { type: 'platform_polygon', category: 'structure', label: 'Plateforme polygonale', w: 8.5, h: 1.15, d: 8.5, color: '#1e293b', material: 'metal_brushed', shape: 'polygon', buildCost: 9800, transportCost: 2400, installCost: 2100, crew: 5, complexity: 7, isFloor: true },
    { type: 'platform_multilevel', category: 'structure', label: 'Plateforme multi-niveaux', w: 14, h: 2.8, d: 7.5, color: '#181e29', material: 'matte_dark', shape: 'multilevel', buildCost: 16500, transportCost: 3600, installCost: 3100, crew: 7, complexity: 8, isFloor: true },
    { type: 'stage_360_ring', category: 'structure', label: 'Structure circulaire 360°', w: 14, h: 1.25, d: 14, color: '#1e293b', material: 'chrome_mirror', shape: 'ring_stage', buildCost: 18400, transportCost: 4100, installCost: 3500, crew: 8, complexity: 9, isFloor: true },
    { type: 'platform_moving', category: 'structure', label: 'Plateforme mobile / rotative', w: 5.5, h: 1.0, d: 5.5, color: '#273549', material: 'gold_luxe', shape: 'moving_platform', buildCost: 11200, transportCost: 2400, installCost: 2200, crew: 4, complexity: 8, isFloor: true, defaultMotion: { type: 'rotate_y', speed: 0.5, amount: 360, duration: 10, delay: 0, easing: 'linear', enabled: true } },
    { type: 'platform_elevated', category: 'structure', label: 'Praticable surélevé', w: 6, h: 1.6, d: 3.5, color: '#27303f', material: 'velvet_stage', shape: 'box', buildCost: 3400, transportCost: 800, installCost: 700, crew: 2, complexity: 3, isFloor: true },
    { type: 'stairs', category: 'structure', label: 'Escalier droit', w: 3.2, h: 1.2, d: 2.2, color: '#334155', material: 'metal_brushed', shape: 'stairs', buildCost: 1600, transportCost: 420, installCost: 380, crew: 2, complexity: 2 },
    { type: 'stairs_curved', category: 'structure', label: 'Escalier courbé', w: 5.4, h: 2.0, d: 4.0, color: '#334155', material: 'chrome_mirror', shape: 'stairs_curved', buildCost: 3900, transportCost: 920, installCost: 880, crew: 3, complexity: 5 },
    { type: 'ramp', category: 'structure', label: 'Rampe inclinée', w: 2.6, h: 1.2, d: 4.5, color: '#334155', material: 'metal_brushed', shape: 'ramp', buildCost: 2100, transportCost: 520, installCost: 450, crew: 2, complexity: 2 },
    { type: 'truss_frame', category: 'structure', label: 'Portique Truss', w: 18, h: 9.5, d: 1.1, color: '#94a3b8', material: 'metal_brushed', shape: 'truss', buildCost: 8400, transportCost: 2400, installCost: 2200, crew: 6, complexity: 7 },
    { type: 'rig_suspended', category: 'structure', label: 'Structure suspendue', w: 12, h: 0.7, d: 4.2, color: '#cbd5e1', material: 'metal_brushed', shape: 'rig', buildCost: 6200, transportCost: 1500, installCost: 1900, crew: 5, complexity: 7 },
    { type: 'tower_lateral', category: 'structure', label: 'Tour latérale', w: 1.8, h: 10, d: 1.8, color: '#64748b', material: 'metal_brushed', shape: 'tower', buildCost: 4100, transportCost: 1050, installCost: 1100, crew: 3, complexity: 4 },
    { type: 'arch_monumental', category: 'structure', label: 'Structure monumentale', w: 20, h: 11, d: 3.2, color: '#475569', material: 'metal_brushed', shape: 'monumental_frame', buildCost: 19500, transportCost: 4800, installCost: 4200, crew: 8, complexity: 9 },

    // LED Screens (12)
    { type: 'led_rect', category: 'screen', label: 'Écran LED rectangulaire', w: 8, h: 4.5, d: 0.35, color: '#38bdf8', material: 'led_panel', shape: 'screen', ledPreset: 'aurora_pulse', buildCost: 7500, transportCost: 1400, installCost: 1100, crew: 3, complexity: 5 },
    { type: 'led_panoramic', category: 'screen', label: 'Écran panoramique', w: 15, h: 4.8, d: 0.4, color: '#38bdf8', material: 'led_panel', shape: 'screen', ledPreset: 'neon_grid', buildCost: 14500, transportCost: 2900, installCost: 2200, crew: 5, complexity: 8 },
    { type: 'led_vertical', category: 'screen', label: 'Colonne LED verticale', w: 1.6, h: 6.5, d: 0.35, color: '#a855f7', material: 'led_panel', shape: 'screen', ledPreset: 'eq_waves', buildCost: 3800, transportCost: 680, installCost: 520, crew: 2, complexity: 3 },
    { type: 'led_curved', category: 'screen', label: 'Écran LED incurvé', w: 13, h: 5.0, d: 1.8, color: '#22d3ee', material: 'led_panel', shape: 'screen_curved', ledPreset: 'aurora_pulse', buildCost: 16800, transportCost: 3400, installCost: 2600, crew: 6, complexity: 9 },
    { type: 'led_circular', category: 'screen', label: 'Écran LED circulaire', w: 5.2, h: 5.2, d: 0.4, color: '#facc15', material: 'led_panel', shape: 'screen_circle', ledPreset: 'solar_eclipse', buildCost: 9800, transportCost: 1900, installCost: 1550, crew: 4, complexity: 7 },
    { type: 'led_suspended', category: 'screen', label: 'Anneau LED suspendu', w: 7.5, h: 1.4, d: 7.5, color: '#38bdf8', material: 'led_panel', shape: 'screen_ring', ledPreset: 'starfield', buildCost: 11200, transportCost: 2400, installCost: 2100, crew: 5, complexity: 8 },
    { type: 'led_side', category: 'screen', label: 'Écran latéral (I-MAG)', w: 4.5, h: 6.2, d: 0.35, color: '#10b981', material: 'led_panel', shape: 'screen', ledPreset: 'clean_title', buildCost: 6400, transportCost: 1200, installCost: 950, crew: 3, complexity: 4 },
    { type: 'led_giant_back', category: 'screen', label: 'Écran géant fond de scène', w: 18, h: 8.2, d: 0.45, color: '#38bdf8', material: 'led_panel', shape: 'screen', ledPreset: 'gold_monolith', buildCost: 22000, transportCost: 4200, installCost: 3100, crew: 7, complexity: 10 },
    { type: 'led_floor', category: 'screen', label: 'Dalle LED de sol', w: 6, h: 0.25, d: 4.5, color: '#38bdf8', material: 'led_panel', shape: 'screen_floor', ledPreset: 'neon_grid', buildCost: 8400, transportCost: 1500, installCost: 1350, crew: 3, complexity: 6 },
    { type: 'led_transparent', category: 'screen', label: 'Écran LED transparent', w: 9, h: 4.8, d: 0.25, color: '#67e8f9', material: 'glass_acrylic', shape: 'screen_transparent', ledPreset: 'starfield', opacity: 0.62, buildCost: 13400, transportCost: 2100, installCost: 1950, crew: 4, complexity: 7 },
    { type: 'led_modular_panel', category: 'screen', label: 'Panneau LED modulaire', w: 2.2, h: 2.2, d: 0.25, color: '#38bdf8', material: 'led_panel', shape: 'screen', ledPreset: 'eq_waves', buildCost: 2100, transportCost: 380, installCost: 320, crew: 1, complexity: 2 },
    { type: 'led_monumental', category: 'screen', label: 'Mur LED monumental', w: 24, h: 9.5, d: 1.8, color: '#38bdf8', material: 'led_panel', shape: 'screen_monumental', ledPreset: 'aurora_pulse', buildCost: 34000, transportCost: 6800, installCost: 5400, crew: 10, complexity: 12 },

    // Equipment & Lighting (14)
    { type: 'spotlight', category: 'equipment', label: 'Projecteur mobile', w: 0.75, h: 0.9, d: 0.75, color: '#f8fafc', material: 'metal_brushed', shape: 'spotlight', isLight: true, lightIntensity: 1.8, lightRange: 10, lightAngle: 28, lightEnabled: true, buildCost: 950, transportCost: 160, installCost: 140, crew: 1, complexity: 2 },
    { type: 'spot_fixed', category: 'equipment', label: 'Projecteur fixe PAR', w: 0.65, h: 0.65, d: 0.65, color: '#fef08a', material: 'metal_brushed', shape: 'spotlight', isLight: true, lightIntensity: 1.4, lightRange: 8, lightAngle: 35, lightEnabled: true, buildCost: 620, transportCost: 120, installCost: 100, crew: 1, complexity: 1 },
    { type: 'followspot', category: 'equipment', label: 'Projecteur de poursuite', w: 1.0, h: 1.4, d: 1.4, color: '#ffffff', material: 'metal_brushed', shape: 'followspot', isLight: true, lightIntensity: 2.3, lightRange: 16, lightAngle: 14, lightEnabled: true, buildCost: 2400, transportCost: 420, installCost: 360, crew: 2, complexity: 3 },
    { type: 'light_bar', category: 'equipment', label: 'Barre lumineuse LED', w: 4.2, h: 0.32, d: 0.35, color: '#38bdf8', material: 'neon_emissive', shape: 'light_bar', isLight: true, lightIntensity: 1.2, lightRange: 6, lightAngle: 45, lightEnabled: true, buildCost: 1350, transportCost: 240, installCost: 190, crew: 1, complexity: 2 },
    { type: 'light_tower', category: 'equipment', label: 'Tour lumineuse', w: 1.1, h: 6.5, d: 1.1, color: '#38bdf8', material: 'neon_emissive', shape: 'light_tower', isLight: true, lightIntensity: 1.8, lightRange: 12, lightAngle: 40, lightEnabled: true, buildCost: 3200, transportCost: 640, installCost: 540, crew: 2, complexity: 4 },
    { type: 'rig_mount', category: 'equipment', label: 'Structure de fixation', w: 2.2, h: 0.55, d: 1.2, color: '#64748b', material: 'metal_brushed', shape: 'box', buildCost: 750, transportCost: 180, installCost: 160, crew: 1, complexity: 1 },
    { type: 'light_front', category: 'equipment', label: 'Rampe face frontale', w: 5.0, h: 0.45, d: 0.55, color: '#fef08a', material: 'neon_emissive', shape: 'light_bar', isLight: true, lightIntensity: 1.3, lightRange: 8, lightAngle: 42, lightEnabled: true, buildCost: 1600, transportCost: 260, installCost: 220, crew: 1, complexity: 2 },
    { type: 'light_side', category: 'equipment', label: 'Totem lumière latéral', w: 0.85, h: 4.2, d: 0.85, color: '#a855f7', material: 'neon_emissive', shape: 'tower', isLight: true, lightIntensity: 1.4, lightRange: 9, lightAngle: 36, lightEnabled: true, buildCost: 2100, transportCost: 390, installCost: 320, crew: 1, complexity: 3 },
    { type: 'light_back', category: 'equipment', label: 'Contre-jour arrière', w: 6.0, h: 0.48, d: 0.45, color: '#f43f5e', material: 'neon_emissive', shape: 'light_bar', isLight: true, lightIntensity: 1.5, lightRange: 10, lightAngle: 45, lightEnabled: true, buildCost: 1900, transportCost: 320, installCost: 260, crew: 1, complexity: 3 },
    { type: 'fx_beam', category: 'equipment', label: 'Faisceau laser / effet', w: 0.7, h: 0.7, d: 0.7, color: '#22d3ee', material: 'neon_emissive', shape: 'fx_beam', isLight: true, lightIntensity: 2.0, lightRange: 14, lightAngle: 8, lightEnabled: true, buildCost: 2600, transportCost: 420, installCost: 380, crew: 2, complexity: 5 },
    { type: 'fx_volumetric', category: 'equipment', label: 'Effet volumétrique', w: 1.2, h: 1.0, d: 1.2, color: '#a855f7', material: 'neon_emissive', shape: 'volumetric', isLight: true, lightIntensity: 2.1, lightRange: 15, lightAngle: 32, lightEnabled: true, buildCost: 3100, transportCost: 520, installCost: 480, crew: 2, complexity: 5 },
    { type: 'fog_machine', category: 'equipment', label: 'Machine à brouillard', w: 1.1, h: 0.75, d: 1.1, color: '#cbd5e1', material: 'metal_brushed', shape: 'fog', buildCost: 1450, transportCost: 260, installCost: 210, crew: 1, complexity: 3 },
    { type: 'decor_arch', category: 'equipment', label: 'Arche lumineuse', w: 9.0, h: 6.4, d: 1.2, color: '#eab308', material: 'gold_luxe', shape: 'arch', buildCost: 7200, transportCost: 1850, installCost: 1550, crew: 4, complexity: 6 },
    { type: 'av_speaker_line', category: 'equipment', label: 'Line-Array audio', w: 1.2, h: 3.6, d: 1.1, color: '#111827', material: 'matte_dark', shape: 'speaker', buildCost: 5400, transportCost: 1300, installCost: 1050, crew: 3, complexity: 4 },

    // Decoration Studio (9)
    { type: 'decor_monolith', category: 'decor', label: 'Monolithe monumental', w: 2.4, h: 7.5, d: 1.4, color: '#eab308', material: 'gold_luxe', shape: 'monolith', buildCost: 4600, transportCost: 1100, installCost: 900, crew: 3, complexity: 4 },
    { type: 'decor_cube', category: 'decor', label: 'Cube géométrique', w: 2.4, h: 2.4, d: 2.4, color: '#a855f7', material: 'neon_emissive', shape: 'geo_cube', buildCost: 2200, transportCost: 460, installCost: 340, crew: 1, complexity: 2 },
    { type: 'decor_prism', category: 'decor', label: 'Prisme / cristal scène', w: 2.8, h: 4.8, d: 2.8, color: '#67e8f9', material: 'glass_acrylic', shape: 'prism', opacity: 0.72, buildCost: 3800, transportCost: 820, installCost: 680, crew: 2, complexity: 4 },
    { type: 'decor_ring_art', category: 'decor', label: 'Sculpture anneau art', w: 5.5, h: 5.5, d: 0.7, color: '#f43f5e', material: 'chrome_mirror', shape: 'sculpture_ring', buildCost: 5200, transportCost: 1200, installCost: 1050, crew: 3, complexity: 5 },
    { type: 'decor_sculpture', category: 'decor', label: 'Sculpture torsadée', w: 2.6, h: 5.8, d: 2.6, color: '#facc15', material: 'gold_luxe', shape: 'sculpture_knot', buildCost: 6400, transportCost: 1450, installCost: 1250, crew: 3, complexity: 6 },
    { type: 'decor_panel_custom', category: 'decor', label: 'Panneau décoratif', w: 5.5, h: 4.0, d: 0.35, color: '#1e293b', material: 'velvet_stage', shape: 'panel_custom', buildCost: 2400, transportCost: 520, installCost: 420, crew: 2, complexity: 2 },
    { type: 'decor_backdrop', category: 'decor', label: 'Arrière-plan scénique', w: 16, h: 7.2, d: 0.35, color: '#1e1b4b', material: 'velvet_stage', shape: 'backdrop', buildCost: 5800, transportCost: 1300, installCost: 1100, crew: 3, complexity: 3 },
    { type: 'decor_drape_hang', category: 'decor', label: 'Voilage suspendu', w: 6.5, h: 5.8, d: 0.3, color: '#c084fc', material: 'glass_acrylic', shape: 'drape', opacity: 0.65, buildCost: 2900, transportCost: 540, installCost: 480, crew: 2, complexity: 3 },
    { type: 'decor_trim_kit', category: 'decor', label: 'Habillage néon bordure', w: 10, h: 0.35, d: 0.35, color: '#38bdf8', material: 'neon_emissive', shape: 'trim_bar', buildCost: 1600, transportCost: 240, installCost: 220, crew: 1, complexity: 2 },
  ];

  var CATALOG_BY_TYPE = {};
  ELEMENT_CATALOG.forEach(function (item) {
    CATALOG_BY_TYPE[item.type] = item;
  });

  function getCatalogItem(type) {
    return CATALOG_BY_TYPE[type] || ELEMENT_CATALOG[0];
  }

  function defaultLayerForCategory(cat, spec) {
    if (cat === 'screen') return 'screens';
    if (cat === 'decor') return 'decor';
    if (cat === 'equipment' || (spec && spec.isLight)) return 'lighting';
    return 'architecture';
  }

  function makeElement(type, opts) {
    var spec = getCatalogItem(type);
    var o = opts || {};
    var id = o.id || ('el_' + type + '_' + Math.random().toString(36).slice(2, 8));
    var motion = o.motion && typeof o.motion === 'object'
      ? {
          enabled: o.motion.enabled !== false,
          type: o.motion.type || 'rotate_y',
          amount: clamp(num(o.motion.amount, 2), -360, 360),
          duration: clamp(num(o.motion.duration, 6), 1, 30),
          delay: clamp(num(o.motion.delay, 0), 0, 15),
          easing: o.motion.easing || 'easeInOut',
        }
      : (spec.defaultMotion ? Object.assign({}, spec.defaultMotion) : null);
    return {
      id: id,
      type: spec.type,
      category: spec.category,
      name: o.name || spec.label,
      x: round1(num(o.x, 0)),
      y: round1(num(o.y, spec.isFloor ? spec.h * 0.5 : (spec.category === 'screen' ? 3.5 : spec.category === 'decor' ? spec.h * 0.5 : 1.2))),
      z: round1(num(o.z, 0)),
      rx: Math.round(num(o.rx, 0)),
      ry: Math.round(num(o.ry, 0)),
      rz: Math.round(num(o.rz, 0)),
      w: round1(clamp(num(o.w, spec.w), 0.25, 42)),
      h: round1(clamp(num(o.h, spec.h), 0.2, 24)),
      d: round1(clamp(num(o.d, spec.d), 0.2, 34)),
      color: o.color || spec.color,
      material: o.material || spec.material,
      opacity: clamp(num(o.opacity !== undefined ? o.opacity : spec.opacity, 1), 0.2, 1),
      ledPreset: o.ledPreset || spec.ledPreset || 'aurora_pulse',
      ledResolution: o.ledResolution || 'uhd4k',
      ledBrightness: clamp(num(o.ledBrightness, 1.0), 0.2, 2.0),
      ledCustomText: String(o.ledCustomText || '').slice(0, 28),
      ledColorA: o.ledColorA || '',
      ledColorB: o.ledColorB || '',
      lightEnabled: o.lightEnabled !== undefined ? !!o.lightEnabled : (spec.category === 'screen' ? true : !!spec.isLight),
      lightIntensity: clamp(num(o.lightIntensity, spec.lightIntensity || 1.2), 0.2, 3.0),
      lightRange: clamp(num(o.lightRange, spec.lightRange || 10), 2, 26),
      lightAngle: clamp(num(o.lightAngle, spec.lightAngle || 28), 6, 75),
      locked: !!o.locked,
      hidden: !!o.hidden,
      groupId: o.groupId ? String(o.groupId) : '',
      layer: o.layer || defaultLayerForCategory(spec.category, spec),
      motion: motion,
    };
  }

  var STARTER_TEMPLATES = [
    {
      id: 'blank',
      name: 'Scène vierge',
      tag: 'Libre',
      recommendedFor: 'salle',
      desc: 'Une base propre avec une plateforme principale prête à être sculptée librement.',
      paletteId: 'midnight_cyan',
      lightingPresetId: 'arena_electric',
      elements: function () {
        return [
          makeElement('platform_main', { id: 'tpl_b_main', name: 'Plateforme principale', x: 0, y: 0.6, z: 0, w: 14, h: 1.2, d: 8, color: '#141a26', material: 'matte_dark' }),
        ];
      },
    },
    {
      id: 'arena_mainstream',
      name: 'Arène Mainstream',
      tag: 'Arène',
      recommendedFor: 'salle',
      desc: 'Écran géant incurvé, passerelle centrale, portique Truss, line-arrays et éclairage complet.',
      paletteId: 'midnight_cyan',
      lightingPresetId: 'arena_electric',
      elements: function () {
        return [
          makeElement('platform_main', { name: 'Scène principale', x: 0, y: 0.6, z: -2.2, w: 18, h: 1.2, d: 9.5, color: '#111827', material: 'matte_dark' }),
          makeElement('runway', { name: 'Passerelle centrale', x: 0, y: 0.55, z: 6.2, w: 3.4, h: 1.1, d: 9, color: '#1e293b', material: 'chrome_mirror' }),
          makeElement('platform_secondary', { name: 'B-Stage avancée', x: 0, y: 0.55, z: 11.4, w: 5.2, h: 1.1, d: 4.4, color: '#111827', material: 'chrome_mirror' }),
          makeElement('platform_elevated', { name: 'Praticable live', x: 0, y: 1.65, z: -4.2, w: 7, h: 1.0, d: 3.2, color: '#1f2937', material: 'velvet_stage' }),
          makeElement('stairs', { name: 'Escaliers gauche', x: -5.2, y: 0.6, z: 3.0, w: 2.6, h: 1.2, d: 1.8, color: '#334155' }),
          makeElement('stairs', { name: 'Escaliers droite', x: 5.2, y: 0.6, z: 3.0, w: 2.6, h: 1.2, d: 1.8, color: '#334155' }),
          makeElement('led_curved', { name: 'Écran incurvé central', x: 0, y: 4.7, z: -6.4, w: 14, h: 5.6, d: 1.8, color: '#38bdf8', ledPreset: 'aurora_pulse' }),
          makeElement('led_side', { name: 'Écran I-MAG gauche', x: -10.8, y: 4.8, z: -4.0, ry: 18, w: 4.0, h: 5.8, color: '#38bdf8', ledPreset: 'clean_title' }),
          makeElement('led_side', { name: 'Écran I-MAG droite', x: 10.8, y: 4.8, z: -4.0, ry: -18, w: 4.0, h: 5.8, color: '#38bdf8', ledPreset: 'clean_title' }),
          makeElement('truss_frame', { name: 'Portique principal', x: 0, y: 4.8, z: -2.0, w: 20, h: 9.6, d: 1.1, color: '#94a3b8' }),
          makeElement('rig_suspended', { name: 'Rig lumières avant', x: 0, y: 8.6, z: 2.2, w: 14, h: 0.7, d: 3.0, color: '#cbd5e1' }),
          makeElement('av_speaker_line', { name: 'Line-Array gauche', x: -9.8, y: 5.5, z: 0.8, w: 1.2, h: 3.8, d: 1.2 }),
          makeElement('av_speaker_line', { name: 'Line-Array droite', x: 9.8, y: 5.5, z: 0.8, w: 1.2, h: 3.8, d: 1.2 }),
          makeElement('light_bar', { name: 'Barre LED frontale', x: 0, y: 1.35, z: 2.3, w: 10, h: 0.3, d: 0.35, color: '#38bdf8', lightIntensity: 1.5 }),
          makeElement('spotlight', { name: 'Spot gauche', x: -6.5, y: 8.1, z: 2.2, color: '#38bdf8', lightIntensity: 2.0 }),
          makeElement('spotlight', { name: 'Spot droite', x: 6.5, y: 8.1, z: 2.2, color: '#a855f7', lightIntensity: 2.0 }),
          makeElement('fx_beam', { name: 'Laser gauche', x: -7.5, y: 1.5, z: -1.8, color: '#22d3ee', lightIntensity: 2.2 }),
          makeElement('fx_beam', { name: 'Laser droite', x: 7.5, y: 1.5, z: -1.8, color: '#a855f7', lightIntensity: 2.2 }),
          makeElement('fog_machine', { name: 'Brouillard gauche', x: -7.2, y: 1.4, z: 1.4 }),
          makeElement('fog_machine', { name: 'Brouillard droite', x: 7.2, y: 1.4, z: 1.4 }),
        ];
      },
    },
    {
      id: 'dome_360',
      name: 'Scène Centrale 360°',
      tag: '360°',
      recommendedFor: 'stade',
      desc: 'Expérience immersive circulaire au centre de l’arène avec anneau LED suspendu et 4 passerelles.',
      paletteId: 'obsidian_gold',
      lightingPresetId: 'golden_hour',
      elements: function () {
        return [
          makeElement('platform_circular', { name: 'Arène centrale', x: 0, y: 0.65, z: 0, w: 10.5, h: 1.3, d: 10.5, color: '#141210', material: 'chrome_mirror' }),
          makeElement('led_floor', { name: 'Dalle centrale LED', x: 0, y: 1.32, z: 0, w: 5.5, h: 0.18, d: 5.5, color: '#facc15', ledPreset: 'gold_monolith' }),
          makeElement('runway', { name: 'Passerelle Nord', x: 0, y: 0.55, z: -8.5, w: 2.8, h: 1.1, d: 7.5, color: '#1f1b16', material: 'gold_luxe' }),
          makeElement('runway', { name: 'Passerelle Sud', x: 0, y: 0.55, z: 8.5, w: 2.8, h: 1.1, d: 7.5, color: '#1f1b16', material: 'gold_luxe' }),
          makeElement('runway', { name: 'Passerelle Ouest', x: -8.5, y: 0.55, z: 0, ry: 90, w: 2.8, h: 1.1, d: 7.5, color: '#1f1b16', material: 'gold_luxe' }),
          makeElement('runway', { name: 'Passerelle Est', x: 8.5, y: 0.55, z: 0, ry: 90, w: 2.8, h: 1.1, d: 7.5, color: '#1f1b16', material: 'gold_luxe' }),
          makeElement('led_suspended', { name: 'Anneau LED principal', x: 0, y: 7.4, z: 0, w: 9.8, h: 1.6, d: 9.8, color: '#facc15', ledPreset: 'solar_eclipse' }),
          makeElement('led_suspended', { name: 'Couronne LED haute', x: 0, y: 9.6, z: 0, w: 6.2, h: 1.1, d: 6.2, color: '#fb7185', ledPreset: 'starfield' }),
          makeElement('spotlight', { name: 'Spot Nord', x: 0, y: 6.6, z: -4.4, color: '#facc15', lightIntensity: 2.0 }),
          makeElement('spotlight', { name: 'Spot Sud', x: 0, y: 6.6, z: 4.4, color: '#facc15', lightIntensity: 2.0 }),
          makeElement('spotlight', { name: 'Spot Ouest', x: -4.4, y: 6.6, z: 0, color: '#fb7185', lightIntensity: 2.0 }),
          makeElement('spotlight', { name: 'Spot Est', x: 4.4, y: 6.6, z: 0, color: '#fb7185', lightIntensity: 2.0 }),
          makeElement('fog_machine', { name: 'Brume centrale', x: -3.2, y: 1.5, z: 3.2 }),
          makeElement('fog_machine', { name: 'Brume opposée', x: 3.2, y: 1.5, z: -3.2 }),
        ];
      },
    },
    {
      id: 'festival_mega',
      name: 'Festival Géant',
      tag: 'Festival',
      recommendedFor: 'festival',
      desc: 'Largeur panoramique monumentale, arche décorative, écrans latéraux géants et rig haute puissance.',
      paletteId: 'ultra_violet',
      lightingPresetId: 'festival_night',
      elements: function () {
        return [
          makeElement('platform_main', { name: 'Plateau Festival', x: 0, y: 0.75, z: -1.5, w: 24, h: 1.5, d: 11, color: '#0f172a', material: 'matte_dark' }),
          makeElement('platform_extension', { name: 'Aile gauche', x: -14.5, y: 0.65, z: -1.5, w: 5.5, h: 1.3, d: 8.5, color: '#1e293b' }),
          makeElement('platform_extension', { name: 'Aile droite', x: 14.5, y: 0.65, z: -1.5, w: 5.5, h: 1.3, d: 8.5, color: '#1e293b' }),
          makeElement('led_giant_back', { name: 'Écran géant arrière', x: 0, y: 6.2, z: -6.8, w: 20, h: 9.2, color: '#a855f7', ledPreset: 'neon_grid' }),
          makeElement('led_side', { name: 'Écran Festival G', x: -14.6, y: 5.6, z: -2.5, ry: 12, w: 5.4, h: 7.4, color: '#22d3ee', ledPreset: 'eq_waves' }),
          makeElement('led_side', { name: 'Écran Festival D', x: 14.6, y: 5.6, z: -2.5, ry: -12, w: 5.4, h: 7.4, color: '#22d3ee', ledPreset: 'eq_waves' }),
          makeElement('decor_arch', { name: 'Arche monumentale', x: 0, y: 5.2, z: 0.2, w: 14, h: 9.0, d: 1.4, color: '#e879f9', material: 'neon_emissive' }),
          makeElement('tower_lateral', { name: 'Tour G', x: -11.8, y: 5.8, z: 2.5, w: 1.9, h: 11.6, d: 1.9, color: '#64748b' }),
          makeElement('tower_lateral', { name: 'Tour D', x: 11.8, y: 5.8, z: 2.5, w: 1.9, h: 11.6, d: 1.9, color: '#64748b' }),
          makeElement('av_speaker_line', { name: 'Array G', x: -11.8, y: 7.2, z: 3.6, w: 1.6, h: 4.8, d: 1.4 }),
          makeElement('av_speaker_line', { name: 'Array D', x: 11.8, y: 7.2, z: 3.6, w: 1.6, h: 4.8, d: 1.4 }),
          makeElement('light_back', { name: 'Contre-jour Festival', x: 0, y: 1.9, z: -5.8, w: 16, h: 0.5, d: 0.45, color: '#22d3ee', lightIntensity: 1.9 }),
          makeElement('fx_beam', { name: 'Laser F1', x: -9, y: 1.9, z: -2, color: '#e879f9', lightIntensity: 2.5 }),
          makeElement('fx_beam', { name: 'Laser F2', x: 9, y: 1.9, z: -2, color: '#22d3ee', lightIntensity: 2.5 }),
          makeElement('fog_machine', { name: 'Brouillard G', x: -6, y: 1.8, z: 2.8 }),
          makeElement('fog_machine', { name: 'Brouillard D', x: 6, y: 1.8, z: 2.8 }),
        ];
      },
    },
    {
      id: 'intimate_club',
      name: 'Salle / Club Intime',
      tag: 'Intime',
      recommendedFor: 'salle',
      desc: 'Plateau chaleureux en bois et velours avec colonnes LED verticales pour une ambiance acoustique élégante.',
      paletteId: 'crimson_arena',
      lightingPresetId: 'intimate_warm',
      elements: function () {
        return [
          makeElement('platform_main', { name: 'Scène Club', x: 0, y: 0.45, z: 0, w: 10, h: 0.9, d: 6.2, color: '#3b2418', material: 'wood_warm' }),
          makeElement('platform_elevated', { name: 'Estrade duo', x: 0, y: 1.15, z: -1.8, w: 4.5, h: 0.5, d: 2.4, color: '#27131d', material: 'velvet_stage' }),
          makeElement('led_vertical', { name: 'Colonne LED 1', x: -3.8, y: 3.4, z: -2.6, w: 1.2, h: 5.2, color: '#f97316', ledPreset: 'solar_eclipse' }),
          makeElement('led_vertical', { name: 'Colonne LED 2', x: 0, y: 3.8, z: -2.8, w: 2.2, h: 5.4, color: '#f43f5e', ledPreset: 'crimson_beat' }),
          makeElement('led_vertical', { name: 'Colonne LED 3', x: 3.8, y: 3.4, z: -2.6, w: 1.2, h: 5.2, color: '#f97316', ledPreset: 'solar_eclipse' }),
          makeElement('light_front', { name: 'Rampe chaude', x: 0, y: 1.05, z: 2.8, w: 6.8, h: 0.32, d: 0.4, color: '#fed7aa', lightIntensity: 1.4 }),
          makeElement('light_side', { name: 'Totem gauche', x: -4.7, y: 2.6, z: 1.2, w: 0.65, h: 3.5, d: 0.65, color: '#f97316', lightIntensity: 1.3 }),
          makeElement('light_side', { name: 'Totem droite', x: 4.7, y: 2.6, z: 1.2, w: 0.65, h: 3.5, d: 0.65, color: '#f43f5e', lightIntensity: 1.3 }),
          makeElement('av_speaker_line', { name: 'Enceinte G', x: -5.4, y: 2.5, z: 1.8, w: 0.9, h: 2.4, d: 0.9 }),
          makeElement('av_speaker_line', { name: 'Enceinte D', x: 5.4, y: 2.5, z: 1.8, w: 0.9, h: 2.4, d: 0.9 }),
        ];
      },
    },
    {
      id: 'monumental_stadium',
      name: 'Stade Monumental',
      tag: 'Stade',
      recommendedFor: 'stade',
      desc: 'Mur LED monumental, passerelle en T, plateforme rotative, écrans transparents, sculptures et poursuites.',
      paletteId: 'midnight_cyan',
      lightingPresetId: 'arena_electric',
      elements: function () {
        return [
          makeElement('platform_multilevel', { name: 'Plateau multi-niveaux', x: 0, y: 1.2, z: -3.2, w: 22, h: 2.4, d: 10, color: '#0f172a', material: 'matte_dark' }),
          makeElement('runway_t', { name: 'Passerelle T avancée', x: 0, y: 0.55, z: 7.4, w: 12, h: 1.1, d: 11, color: '#1e293b', material: 'chrome_mirror' }),
          makeElement('platform_moving', { name: 'Plateau rotatif central', x: 0, y: 1.2, z: 11.4, w: 5.2, h: 0.9, d: 5.2, color: '#eab308', material: 'gold_luxe' }),
          makeElement('stairs_curved', { name: 'Escalier courbé G', x: -7.5, y: 1.0, z: 2.6, w: 4.5, h: 2.0, d: 3.4 }),
          makeElement('stairs_curved', { name: 'Escalier courbé D', x: 7.5, y: 1.0, z: 2.6, w: 4.5, h: 2.0, d: 3.4 }),
          makeElement('arch_monumental', { name: 'Arche monumentale', x: 0, y: 5.5, z: -2.6, w: 24, h: 11.2, d: 2.6, color: '#64748b' }),
          makeElement('led_monumental', { name: 'Mur LED principal', x: 0, y: 6.2, z: -8.0, w: 24, h: 9.2, color: '#38bdf8', ledPreset: 'aurora_pulse', ledResolution: 'tour8k' }),
          makeElement('led_transparent', { name: 'Voile LED G', x: -10.5, y: 5.4, z: -1.8, ry: 20, w: 6.5, h: 5.2, color: '#67e8f9', ledPreset: 'starfield' }),
          makeElement('led_transparent', { name: 'Voile LED D', x: 10.5, y: 5.4, z: -1.8, ry: -20, w: 6.5, h: 5.2, color: '#67e8f9', ledPreset: 'starfield' }),
          makeElement('decor_monolith', { name: 'Monolithe Or G', x: -12.6, y: 4.4, z: 1.2, color: '#eab308' }),
          makeElement('decor_monolith', { name: 'Monolithe Or D', x: 12.6, y: 4.4, z: 1.2, color: '#eab308' }),
          makeElement('decor_ring_art', { name: 'Anneau sculpture', x: 0, y: 8.6, z: 1.0, w: 6.4, h: 6.4, color: '#38bdf8', motion: { enabled: true, type: 'rotate_y', amount: 360, duration: 12, delay: 0, easing: 'linear' } }),
          makeElement('light_tower', { name: 'Tour lumière G', x: -14.2, y: 3.4, z: 5.8, color: '#22d3ee' }),
          makeElement('light_tower', { name: 'Tour lumière D', x: 14.2, y: 3.4, z: 5.8, color: '#a855f7' }),
          makeElement('followspot', { name: 'Poursuite centrale', x: 0, y: 10.8, z: 3.0, color: '#ffffff', lightRange: 18, lightAngle: 14 }),
          makeElement('fx_volumetric', { name: 'Volumétrique G', x: -5.5, y: 1.6, z: -1.5, color: '#38bdf8' }),
          makeElement('fx_volumetric', { name: 'Volumétrique D', x: 5.5, y: 1.6, z: -1.5, color: '#a855f7' }),
        ];
      },
    },
  ];

  function computeStageMetrics(scene) {
    var els = scene && Array.isArray(scene.elements) ? scene.elements : [];
    if (els.length === 0) {
      return {
        elementCount: 0,
        structuresCount: 0,
        screensCount: 0,
        equipmentCount: 0,
        decorCount: 0,
        lightsCount: 0,
        hiddenCount: 0,
        groupsCount: 0,
        motionCount: 0,
        width: 0,
        depth: 0,
        height: 0,
        surfaceArea: 0,
        complexityScore: 0,
        complexityLabel: 'Vide',
        structureNeeds: 'Aucune',
        installHours: 0,
        estimatedWeightTons: 0,
        constructionCost: 0,
        transportCost: 0,
        installCost: 0,
        teardownCost: 0,
        totalCost: 0,
        costPerShow: 0,
        crewRequired: 0,
        qualityBonus: 0,
        layerCounts: { architecture: 0, screens: 0, lighting: 0, decor: 0 },
      };
    }

    var minX = Infinity, maxX = -Infinity;
    var minZ = Infinity, maxZ = -Infinity;
    var maxY = 0;
    var floorArea = 0;
    var structuresCount = 0;
    var screensCount = 0;
    var equipmentCount = 0;
    var decorCount = 0;
    var lightsCount = 0;
    var hiddenCount = 0;
    var motionCount = 0;
    var groupsMap = {};
    var layerCounts = { architecture: 0, screens: 0, lighting: 0, decor: 0 };
    var buildCost = 0;
    var transportCost = 0;
    var installCost = 0;
    var crewTotal = 0;
    var complexityRaw = 0;
    var weightKg = 0;

    for (var i = 0; i < els.length; i++) {
      var el = els[i];
      var spec = getCatalogItem(el.type);
      var w = clamp(num(el.w, spec.w), 0.2, 42);
      var h = clamp(num(el.h, spec.h), 0.2, 24);
      var d = clamp(num(el.d, spec.d), 0.2, 34);
      var x = num(el.x, 0);
      var y = num(el.y, 0);
      var z = num(el.z, 0);
      var rotRad = (num(el.ry, 0) * Math.PI) / 180;
      var effW = Math.abs(w * Math.cos(rotRad)) + Math.abs(d * Math.sin(rotRad));
      var effD = Math.abs(w * Math.sin(rotRad)) + Math.abs(d * Math.cos(rotRad));

      if (x - effW * 0.5 < minX) minX = x - effW * 0.5;
      if (x + effW * 0.5 > maxX) maxX = x + effW * 0.5;
      if (z - effD * 0.5 < minZ) minZ = z - effD * 0.5;
      if (z + effD * 0.5 > maxZ) maxZ = z + effD * 0.5;
      if (y + h * 0.5 > maxY) maxY = y + h * 0.5;

      var sizeFactor = clamp((w * d * (spec.category === 'screen' ? 0.5 : 1) + h * 1.4) / Math.max(1, spec.w * spec.d + spec.h * 1.4), 0.65, 2.4);
      buildCost += Math.round(spec.buildCost * sizeFactor);
      transportCost += Math.round(spec.transportCost * sizeFactor);
      installCost += Math.round(spec.installCost * sizeFactor);
      crewTotal += spec.crew;
      complexityRaw += spec.complexity;
      weightKg += Math.round((spec.category === 'structure' ? 850 : spec.category === 'screen' ? 620 : spec.category === 'decor' ? 420 : 190) * sizeFactor);

      if (spec.isFloor) floorArea += (spec.shape === 'cylinder' ? Math.PI * (w * 0.5) * (d * 0.5) : w * d);
      if (spec.category === 'structure') structuresCount++;
      else if (spec.category === 'screen') screensCount++;
      else if (spec.category === 'decor') decorCount++;
      else equipmentCount++;
      if (spec.isLight && el.lightEnabled !== false) lightsCount++;
      if (el.hidden) hiddenCount++;
      if (el.groupId) groupsMap[el.groupId] = true;
      if (el.motion && el.motion.enabled !== false) motionCount++;
      var lyr = el.layer || defaultLayerForCategory(spec.category, spec);
      layerCounts[lyr] = (layerCounts[lyr] || 0) + 1;
    }

    var width = round1(Math.max(0, maxX - minX));
    var depth = round1(Math.max(0, maxZ - minZ));
    var height = round1(Math.max(0, maxY));
    var surfaceArea = Math.round(floorArea > 0 ? floorArea : width * depth * 0.65);
    var teardownCost = Math.round(installCost * 0.68);
    var totalCost = buildCost + transportCost + installCost + teardownCost;
    var costPerShow = Math.round((transportCost + installCost + teardownCost) * 0.35 + buildCost * 0.015);
    var crewRequired = Math.max(4, Math.min(95, Math.round(crewTotal * 0.6)));
    var complexityScore = clamp(Math.round(complexityRaw * 1.1), 5, 100);
    var complexityLabel = complexityScore >= 78 ? 'Méga-production'
      : complexityScore >= 52 ? 'Avancée'
        : complexityScore >= 26 ? 'Intermédiaire'
          : 'Légère';
    var structureNeeds = height >= 10 || weightKg >= 16000 ? 'Rigging lourd / double portique'
      : height >= 6.5 || weightKg >= 8000 ? 'Pont Truss renforcé'
        : 'Structure légère standard';
    var installHours = round1(clamp(1.5 + complexityRaw * 0.22 + motionCount * 0.6, 1.5, 48));
    var qualityBonus = clamp(Math.round(screensCount * 1.8 + lightsCount * 1.1 + structuresCount * 0.9 + decorCount * 0.7 + motionCount * 0.8 + (surfaceArea > 120 ? 3 : 0)), 0, 22);

    return {
      elementCount: els.length,
      structuresCount: structuresCount,
      screensCount: screensCount,
      equipmentCount: equipmentCount,
      decorCount: decorCount,
      lightsCount: lightsCount,
      hiddenCount: hiddenCount,
      groupsCount: Object.keys(groupsMap).length,
      motionCount: motionCount,
      width: width,
      depth: depth,
      height: height,
      surfaceArea: surfaceArea,
      complexityScore: complexityScore,
      complexityLabel: complexityLabel,
      structureNeeds: structureNeeds,
      installHours: installHours,
      estimatedWeightTons: round1(weightKg / 1000),
      constructionCost: buildCost,
      transportCost: transportCost,
      installCost: installCost,
      teardownCost: teardownCost,
      totalCost: totalCost,
      costPerShow: costPerShow,
      crewRequired: crewRequired,
      qualityBonus: qualityBonus,
      layerCounts: layerCounts,
    };
  }

  function getVenueLimits(venueOrCap) {
    var cap = 0;
    var vName = '';
    var vType = '';
    if (typeof venueOrCap === 'number') {
      cap = venueOrCap;
    } else if (venueOrCap && typeof venueOrCap === 'object') {
      cap = num(venueOrCap.capacity, 0);
      vName = String(venueOrCap.venueName || venueOrCap.name || '');
      vType = String(venueOrCap.venueType || venueOrCap.category || '');
    } else if (typeof venueOrCap === 'string') {
      vType = venueOrCap;
    }
    var low = (vName + ' ' + vType).toLowerCase();
    var isFestival = /festival|open air|parc|field|coachella|lollapalooza|glastonbury|tomorrowland/.test(low);
    var isStadium = /stade|stadium|dome|arena|velodrome|wembley|sofi|metlife/.test(low) || cap >= 22000;

    if (isFestival) {
      return { kind: 'festival', label: 'Festival plein air', maxWidth: 36, maxDepth: 22, maxHeight: 16, maxCost: 450000, maxCrew: 90 };
    }
    if (isStadium) {
      return { kind: 'stade', label: 'Stade / Méga-Arène', maxWidth: 32, maxDepth: 24, maxHeight: 15, maxCost: 400000, maxCrew: 85 };
    }
    if (cap >= 8000) {
      return { kind: 'salle', label: 'Grande salle / Zénith', maxWidth: 22, maxDepth: 16, maxHeight: 11.5, maxCost: 240000, maxCrew: 55 };
    }
    if (cap >= 2000) {
      return { kind: 'salle', label: 'Salle moyenne', maxWidth: 16, maxDepth: 11, maxHeight: 8.5, maxCost: 140000, maxCrew: 36 };
    }
    return { kind: 'salle', label: 'Club / Petite salle', maxWidth: 12.5, maxDepth: 8.5, maxHeight: 6.5, maxCost: 85000, maxCrew: 22 };
  }

  function checkVenueCompatibility(metrics, venueOrCap) {
    var m = metrics || computeStageMetrics(null);
    var limits = getVenueLimits(venueOrCap);
    var issues = [];
    var suggestions = [];

    if (m.elementCount === 0) {
      return {
        ok: false,
        level: 'warning',
        venueLabel: limits.label,
        venueKind: limits.kind,
        limits: limits,
        issues: ['La scène ne contient encore aucun élément.'],
        suggestions: ['Ajoute au moins une plateforme principale ou utilise un modèle de départ.'],
      };
    }

    if (m.width > limits.maxWidth) {
      issues.push('Largeur excessive : ' + m.width + ' m (max ' + limits.maxWidth + ' m pour ' + limits.label + ').');
      suggestions.push('Réduis les ailes ou écrans latéraux, ou crée une version dédiée « Salle ».');
    }
    if (m.depth > limits.maxDepth) {
      issues.push('Profondeur excessive : ' + m.depth + ' m (max ' + limits.maxDepth + ' m).');
      suggestions.push('Raccourcis la passerelle ou rapproche la B-Stage.');
    }
    if (m.height > limits.maxHeight) {
      issues.push('Hauteur de rig dépassée : ' + m.height + ' m (plafond ' + limits.maxHeight + ' m).');
      suggestions.push('Abaisse les tours, le portique Truss ou l’anneau LED.');
    }
    if (m.crewRequired > limits.maxCrew) {
      issues.push('Équipe requise importante : ' + m.crewRequired + ' tech. (capacité backstage ' + limits.maxCrew + ').');
      suggestions.push('Simplifie le nombre d’écrans ou de projecteurs pour alléger la logistique.');
    }

    var level = issues.length === 0 ? 'ok' : (issues.length >= 2 || m.width > limits.maxWidth * 1.2 ? 'error' : 'warning');
    return {
      ok: issues.length === 0,
      level: level,
      venueLabel: limits.label,
      venueKind: limits.kind,
      limits: limits,
      issues: issues,
      suggestions: suggestions,
    };
  }

  function findPalette(id) {
    for (var i = 0; i < PALETTES.length; i++) {
      if (PALETTES[i].id === id) return PALETTES[i];
    }
    return PALETTES[0];
  }

  function findLightingPreset(id) {
    for (var i = 0; i < DEFAULT_LIGHTING_PRESETS.length; i++) {
      if (DEFAULT_LIGHTING_PRESETS[i].id === id) return DEFAULT_LIGHTING_PRESETS[i];
    }
    return DEFAULT_LIGHTING_PRESETS[0];
  }

  function findMaterial(id) {
    for (var i = 0; i < MATERIALS.length; i++) {
      if (MATERIALS[i].id === id) return MATERIALS[i];
    }
    return MATERIALS[0];
  }

  function findLedPreset(id) {
    for (var i = 0; i < LED_CONTENT_PRESETS.length; i++) {
      if (LED_CONTENT_PRESETS[i].id === id) return LED_CONTENT_PRESETS[i];
    }
    return LED_CONTENT_PRESETS[0];
  }

  function findTemplate(id) {
    for (var i = 0; i < STARTER_TEMPLATES.length; i++) {
      if (STARTER_TEMPLATES[i].id === id) return STARTER_TEMPLATES[i];
    }
    return STARTER_TEMPLATES[0];
  }

  function findShowroomEnv(id) {
    for (var i = 0; i < SHOWROOM_ENVIRONMENTS.length; i++) {
      if (SHOWROOM_ENVIRONMENTS[i].id === id) return SHOWROOM_ENVIRONMENTS[i];
    }
    return SHOWROOM_ENVIRONMENTS[1];
  }

  global.StarzStageData = {
    CATEGORY_META: CATEGORY_META,
    MATERIALS: MATERIALS,
    PALETTES: PALETTES,
    LED_CONTENT_PRESETS: LED_CONTENT_PRESETS,
    LED_RESOLUTIONS: LED_RESOLUTIONS,
    DEFAULT_LIGHTING_PRESETS: DEFAULT_LIGHTING_PRESETS,
    MOTION_TYPES: MOTION_TYPES,
    EASING_TYPES: EASING_TYPES,
    SHOWROOM_ENVIRONMENTS: SHOWROOM_ENVIRONMENTS,
    DEFAULT_LAYERS: DEFAULT_LAYERS,
    ELEMENT_CATALOG: ELEMENT_CATALOG,
    STARTER_TEMPLATES: STARTER_TEMPLATES,
    getCatalogItem: getCatalogItem,
    defaultLayerForCategory: defaultLayerForCategory,
    makeElement: makeElement,
    computeStageMetrics: computeStageMetrics,
    getVenueLimits: getVenueLimits,
    checkVenueCompatibility: checkVenueCompatibility,
    findPalette: findPalette,
    findLightingPreset: findLightingPreset,
    findMaterial: findMaterial,
    findLedPreset: findLedPreset,
    findTemplate: findTemplate,
    findShowroomEnv: findShowroomEnv,
  };
})(typeof window !== 'undefined' ? window : globalThis);
