/* ==========================================================================
 * ALL STARZ — ALL STAGE Persistence, Undo/Redo, CRUD & All Ticket Bridge
 * Stores full 3D scenes locally in localStorage (NOT wholesale in Firebase RTDB)
 * Strict ES2019 (no optional chaining / nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  var STORAGE_SCENES_KEY = 'all_starz_stages_v1';
  var STORAGE_DRAFT_KEY = 'all_starz_stage_draft_v1';
  var STORAGE_PREFS_KEY = 'all_starz_stage_prefs_v1';
  var STORAGE_LIGHTS_KEY = 'all_starz_stage_lights_v1';
  var STORAGE_MODULES_KEY = 'all_starz_stage_modules_v1';
  var STORAGE_LEDS_KEY = 'all_starz_stage_leds_v1';
  var STORAGE_COLLECTIONS_KEY = 'all_starz_stage_collections_v1';
  var MAX_UNDO = 25;

  function D() { return global.StarzStageData; }

  function clone(obj) {
    try {
      return JSON.parse(JSON.stringify(obj));
    } catch (_) {
      return obj;
    }
  }

  function safeRead(key, fallback) {
    try {
      if (typeof localStorage === 'undefined' || !localStorage) return fallback;
      var raw = localStorage.getItem(key);
      if (!raw) return fallback;
      return JSON.parse(raw);
    } catch (_) {
      return fallback;
    }
  }

  function safeWrite(key, value) {
    try {
      if (typeof localStorage === 'undefined' || !localStorage) return false;
      localStorage.setItem(key, JSON.stringify(value));
      return true;
    } catch (_) {
      return false;
    }
  }

  function safeRemove(key) {
    try {
      if (typeof localStorage !== 'undefined' && localStorage) {
        localStorage.removeItem(key);
      }
    } catch (_) {}
  }

  function uid(prefix) {
    return (prefix || 'stg') + '_' + Date.now().toString(36) + '_' + Math.random().toString(36).slice(2, 7);
  }

  function defaultPrefs() {
    return {
      autoSave: true,
      snapGrid: true,
      gridSize: 0.5,
      showGrid: true,
      showAxes: false,
      lowPower3D: false,
      defaultPaletteId: 'midnight_cyan',
    };
  }

  function loadPrefs() {
    var stored = safeRead(STORAGE_PREFS_KEY, null);
    var base = defaultPrefs();
    if (!stored || typeof stored !== 'object') return base;
    return Object.assign(base, stored);
  }

  function savePrefs(prefs) {
    var merged = Object.assign(defaultPrefs(), prefs || {});
    safeWrite(STORAGE_PREFS_KEY, merged);
    return merged;
  }

  function normalizeScene(raw) {
    if (!raw || typeof raw !== 'object') return null;
    var data = D();
    var els = Array.isArray(raw.elements) ? raw.elements.map(function (el) {
      return data ? data.makeElement(el.type, el) : clone(el);
    }) : [];
    var now = Date.now();
    var lighting = raw.lighting && typeof raw.lighting === 'object'
      ? clone(raw.lighting)
      : (data ? clone(data.findLightingPreset(raw.lightingPresetId || 'arena_electric')) : {});
    var rawVis = raw.layerVisibility && typeof raw.layerVisibility === 'object' ? raw.layerVisibility : {};
    var layerVisibility = {
      architecture: rawVis.architecture !== false,
      screens: rawVis.screens !== false,
      lighting: rawVis.lighting !== false,
      decor: rawVis.decor !== false,
    };
    var scene = {
      id: raw.id || uid('stg'),
      name: String(raw.name || 'Nouvelle scène').trim().slice(0, 64) || 'Nouvelle scène',
      templateId: raw.templateId || 'blank',
      collection: String(raw.collection || '').trim().slice(0, 32),
      showroomEnv: raw.showroomEnv || 'arena',
      layerVisibility: layerVisibility,
      favorite: !!raw.favorite,
      version: Math.max(1, Number(raw.version) || 1),
      createdAt: Number(raw.createdAt) || now,
      updatedAt: Number(raw.updatedAt) || now,
      paletteId: raw.paletteId || 'midnight_cyan',
      lightingPresetId: raw.lightingPresetId || (lighting && lighting.id) || 'arena_electric',
      lighting: lighting,
      notes: String(raw.notes || '').slice(0, 320),
      thumbnail: typeof raw.thumbnail === 'string' && raw.thumbnail.indexOf('data:image/') === 0 ? raw.thumbnail : '',
      elements: els,
      history: Array.isArray(raw.history) ? raw.history.slice(-6) : [],
    };
    scene.metrics = data ? data.computeStageMetrics(scene) : {};
    return scene;
  }

  function seedDefaultScenesIfEmpty() {
    var existing = safeRead(STORAGE_SCENES_KEY, null);
    if (Array.isArray(existing) && existing.length > 0) return existing;
    var data = D();
    if (!data) return [];
    var arena = createSceneFromTemplateObj('arena_mainstream', 'Arène Signature');
    var club = createSceneFromTemplateObj('intimate_club', 'Club Acoustique');
    var seeded = [arena, club];
    safeWrite(STORAGE_SCENES_KEY, seeded);
    return seeded;
  }

  function listScenes() {
    var rawList = safeRead(STORAGE_SCENES_KEY, null);
    if (!Array.isArray(rawList)) {
      rawList = seedDefaultScenesIfEmpty();
    }
    return rawList.map(normalizeScene).filter(Boolean).sort(function (a, b) {
      return (b.updatedAt || 0) - (a.updatedAt || 0);
    });
  }

  function persistScenes(list) {
    var compact = list.map(function (s) {
      var c = clone(s);
      c.updatedAt = Number(c.updatedAt) || Date.now();
      return c;
    });
    return safeWrite(STORAGE_SCENES_KEY, compact);
  }

  function getScene(id) {
    if (!id) return null;
    var all = listScenes();
    for (var i = 0; i < all.length; i++) {
      if (all[i].id === id) return all[i];
    }
    return null;
  }

  function createSceneFromTemplateObj(templateId, customName) {
    var data = D();
    var tpl = data.findTemplate(templateId || 'blank');
    var now = Date.now();
    var lighting = clone(data.findLightingPreset(tpl.lightingPresetId));
    var scene = {
      id: uid('stg'),
      name: (customName && String(customName).trim()) || tpl.name,
      templateId: tpl.id,
      collection: '',
      showroomEnv: tpl.recommendedFor === 'stade' ? 'stadium' : (tpl.recommendedFor === 'festival' ? 'festival' : 'arena'),
      layerVisibility: { architecture: true, screens: true, lighting: true, decor: true },
      favorite: false,
      version: 1,
      createdAt: now,
      updatedAt: now,
      paletteId: tpl.paletteId || 'midnight_cyan',
      lightingPresetId: tpl.lightingPresetId || 'arena_electric',
      lighting: lighting,
      notes: '',
      thumbnail: '',
      elements: tpl.elements(),
      history: [{ version: 1, at: now, label: 'Création depuis « ' + tpl.name + ' »' }],
    };
    scene.metrics = data.computeStageMetrics(scene);
    return scene;
  }

  function createBlank(customName) {
    return createFromTemplate('blank', customName || 'Nouvelle scène vierge');
  }

  function createFromTemplate(templateId, customName) {
    var all = listScenes();
    var scene = createSceneFromTemplateObj(templateId, customName);
    all.unshift(scene);
    persistScenes(all);
    return scene;
  }

  function saveScene(scene, opts) {
    if (!scene) return null;
    var o = opts || {};
    var norm = normalizeScene(scene);
    var all = listScenes();
    var idx = -1;
    for (var i = 0; i < all.length; i++) {
      if (all[i].id === norm.id) { idx = i; break; }
    }
    norm.updatedAt = Date.now();
    if (o.bumpVersion) {
      norm.version = (idx >= 0 ? all[idx].version : norm.version) + 1;
      norm.history = (idx >= 0 && Array.isArray(all[idx].history) ? all[idx].history.slice(-5) : []);
      norm.history.push({ version: norm.version, at: norm.updatedAt, label: o.note || 'Sauvegarde manuelle' });
    }
    if (o.thumbnail && typeof o.thumbnail === 'string') {
      norm.thumbnail = o.thumbnail;
    } else if (idx >= 0 && !norm.thumbnail && all[idx].thumbnail) {
      norm.thumbnail = all[idx].thumbnail;
    }
    if (idx >= 0) all[idx] = norm;
    else all.unshift(norm);
    persistScenes(all);
    clearDraftIfMatches(norm.id);
    return norm;
  }

  function duplicateScene(id, newName) {
    var orig = getScene(id);
    if (!orig) return null;
    var copy = clone(orig);
    var now = Date.now();
    copy.id = uid('stg');
    copy.name = (newName && String(newName).trim()) || (orig.name + ' (copie)');
    copy.version = 1;
    copy.createdAt = now;
    copy.updatedAt = now;
    copy.favorite = false;
    copy.elements = (copy.elements || []).map(function (el) {
      el.id = uid('el');
      return el;
    });
    copy.history = [{ version: 1, at: now, label: 'Dupliquée depuis « ' + orig.name + ' »' }];
    var all = listScenes();
    all.unshift(normalizeScene(copy));
    persistScenes(all);
    return all[0];
  }

  function renameScene(id, newName) {
    var clean = String(newName || '').trim().slice(0, 64);
    if (!clean) return null;
    var all = listScenes();
    for (var i = 0; i < all.length; i++) {
      if (all[i].id === id) {
        all[i].name = clean;
        all[i].updatedAt = Date.now();
        persistScenes(all);
        return all[i];
      }
    }
    return null;
  }

  function toggleFavorite(id) {
    var all = listScenes();
    for (var i = 0; i < all.length; i++) {
      if (all[i].id === id) {
        all[i].favorite = !all[i].favorite;
        all[i].updatedAt = Date.now();
        persistScenes(all);
        return all[i];
      }
    }
    return null;
  }

  var EXPLICIT_NO_STAGE = '__none__';

  function getTourStageConfig(tour) {
    if (!tour) {
      return { mode: 'single', defaultStageId: '', byCategory: { stade: '', salle: '', festival: '' }, byDate: {}, meta: {} };
    }
    var cfg = tour.stageConfig;
    if (!cfg || typeof cfg !== 'object') {
      cfg = { mode: 'single', defaultStageId: '', byCategory: { stade: '', salle: '', festival: '' }, byDate: {}, meta: {} };
    }
    if (!cfg.byCategory || typeof cfg.byCategory !== 'object') {
      cfg.byCategory = { stade: '', salle: '', festival: '' };
    }
    if (!cfg.byDate || typeof cfg.byDate !== 'object') {
      cfg.byDate = {};
    }
    if (!cfg.meta || typeof cfg.meta !== 'object') {
      cfg.meta = {};
    }
    if (cfg.mode !== 'category') cfg.mode = 'single';
    // Keep per-date override map synced with date.selectedStageId if already present on tour dates
    if (Array.isArray(tour.dates)) {
      for (var di = 0; di < tour.dates.length; di++) {
        var dt = tour.dates[di];
        if (!dt || !dt.id) continue;
        if (dt.selectedStageId && typeof dt.selectedStageId === 'string') {
          cfg.byDate[dt.id] = dt.selectedStageId;
        } else if (cfg.byDate[dt.id] && dt.selectedStageId === undefined) {
          dt.selectedStageId = cfg.byDate[dt.id];
        }
      }
    }
    return cfg;
  }

  function findDateObj(tour, venueOrDate) {
    if (!tour || !Array.isArray(tour.dates)) return null;
    if (venueOrDate && typeof venueOrDate === 'object' && venueOrDate.id) {
      for (var i = 0; i < tour.dates.length; i++) {
        if (tour.dates[i] && tour.dates[i].id === venueOrDate.id) return tour.dates[i];
      }
      return venueOrDate;
    }
    if (typeof venueOrDate === 'string' && venueOrDate && venueOrDate !== 'salle' && venueOrDate !== 'stade' && venueOrDate !== 'festival') {
      for (var j = 0; j < tour.dates.length; j++) {
        if (tour.dates[j] && tour.dates[j].id === venueOrDate) return tour.dates[j];
      }
    }
    return null;
  }

  function getTourLinksForStage(state, stageId) {
    var links = [];
    if (!state || !stageId) return links;
    var checkTour = function (tour, isArchived) {
      if (!tour) return;
      var cfg = getTourStageConfig(tour);
      var slots = [];
      if (cfg.defaultStageId === stageId) slots.push('Principale');
      if (cfg.byCategory.stade === stageId) slots.push('Stades');
      if (cfg.byCategory.salle === stageId) slots.push('Salles');
      if (cfg.byCategory.festival === stageId) slots.push('Festivals');
      var dateHits = 0;
      if (cfg.byDate) {
        Object.keys(cfg.byDate).forEach(function (did) {
          if (cfg.byDate[did] === stageId) dateHits++;
        });
      }
      if (dateHits > 0) slots.push(dateHits + ' date(s)');
      if (slots.length > 0) {
        links.push({ tourId: tour.id || 'active', tourName: tour.name || 'Tournée', archived: !!isArchived, slots: slots });
      }
    };
    if (state.activeTour) checkTour(state.activeTour, false);
    if (Array.isArray(state.tourHistory)) {
      for (var i = 0; i < state.tourHistory.length; i++) {
        checkTour(state.tourHistory[i], true);
      }
    }
    return links;
  }

  function deleteScene(id, state, force) {
    var links = getTourLinksForStage(state, id);
    if (links.length > 0 && !force) {
      return { ok: false, needsConfirm: true, links: links, msg: 'Cette scène est associée à ' + links.length + ' tournée(s).' };
    }
    var all = listScenes().filter(function (s) { return s.id !== id; });
    persistScenes(all);
    // Preserve historical meta snapshot on linked tours; clear active reference ID only if missing
    if (state && state.activeTour && state.activeTour.stageConfig) {
      var cfg = state.activeTour.stageConfig;
      if (cfg.defaultStageId === id) {
        cfg.deletedSnapshot = cfg.meta && cfg.meta[id] ? cfg.meta[id] : null;
        cfg.defaultStageId = '';
      }
      if (cfg.byCategory) {
        ['stade', 'salle', 'festival'].forEach(function (k) {
          if (cfg.byCategory[k] === id) cfg.byCategory[k] = '';
        });
      }
      if (cfg.byDate) {
        Object.keys(cfg.byDate).forEach(function (did) {
          if (cfg.byDate[did] === id) delete cfg.byDate[did];
        });
      }
      if (Array.isArray(state.activeTour.dates)) {
        for (var di = 0; di < state.activeTour.dates.length; di++) {
          if (state.activeTour.dates[di] && state.activeTour.dates[di].selectedStageId === id) {
            state.activeTour.dates[di].selectedStageId = '';
          }
        }
      }
    }
    clearDraftIfMatches(id);
    return { ok: true, deletedId: id, preservedHistory: links.length > 0 };
  }

  function buildMetaSnapshot(scene) {
    var m = scene.metrics || (D() ? D().computeStageMetrics(scene) : {});
    return {
      stageId: scene.id,
      stageName: scene.name,
      stageVersion: scene.version || 1,
      width: m.width || 0,
      depth: m.depth || 0,
      height: m.height || 0,
      surfaceArea: m.surfaceArea || 0,
      elementCount: m.elementCount || 0,
      totalCost: m.totalCost || 0,
      costPerShow: m.costPerShow || 0,
      crewRequired: m.crewRequired || 0,
      complexityLabel: m.complexityLabel || 'Légère',
      qualityBonus: m.qualityBonus || 0,
    };
  }

  function assignStageToTour(state, tour, slot, stageId) {
    if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
    var cfg = getTourStageConfig(tour);
    var slotKey = slot || 'default';
    if (!stageId) {
      if (slotKey === 'default') cfg.defaultStageId = '';
      else if (slotKey === 'stade' || slotKey === 'salle' || slotKey === 'festival') cfg.byCategory[slotKey] = '';
      tour.stageConfig = cfg;
      return { ok: true, msg: 'Scène dissociée.', stageConfig: cfg };
    }
    var scene = getScene(stageId);
    if (!scene) return { ok: false, msg: 'Scène introuvable.' };
    if (slotKey === 'default') {
      cfg.defaultStageId = stageId;
    } else if (slotKey === 'stade' || slotKey === 'salle' || slotKey === 'festival') {
      cfg.byCategory[slotKey] = stageId;
      cfg.mode = 'category';
    }
    // Lightweight metadata only (zero 3D geometry stored in Firebase RTDB tour record)
    cfg.meta[stageId] = buildMetaSnapshot(scene);
    tour.stageConfig = cfg;
    if (state && state.activeTour) state.activeTour.stageConfig = cfg;
    // Sync production visual hint if tour has productionConfig
    if (tour.productionConfig) {
      var m = scene.metrics || {};
      if (m.screensCount > 0) tour.productionConfig.ledWalls = true;
      if (m.lightsCount >= 3) tour.productionConfig.lightingPro = true;
    }
    return { ok: true, msg: 'Scène « ' + scene.name + ' » associée.', stageConfig: cfg, scene: scene };
  }

  function assignStageToDate(state, tour, dateId, stageId) {
    if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
    var dateObj = findDateObj(tour, dateId);
    if (!dateObj) return { ok: false, msg: 'Date de concert introuvable.' };
    var cfg = getTourStageConfig(tour);

    // '' clears the date override so it inherits tour/category default again
    if (!stageId) {
      delete dateObj.selectedStageId;
      delete cfg.byDate[dateObj.id];
      tour.stageConfig = cfg;
      if (state && state.activeTour) state.activeTour.stageConfig = cfg;
      return { ok: true, msg: 'Scène de la date rétablie sur le modèle tournée.', stageConfig: cfg, dateId: dateObj.id, selectedStageId: '' };
    }

    // '__none__' explicitly assigns no stage to this specific date
    if (stageId === EXPLICIT_NO_STAGE) {
      dateObj.selectedStageId = EXPLICIT_NO_STAGE;
      cfg.byDate[dateObj.id] = EXPLICIT_NO_STAGE;
      tour.stageConfig = cfg;
      if (state && state.activeTour) state.activeTour.stageConfig = cfg;
      return { ok: true, msg: 'Aucune scène attribuée à cette date.', stageConfig: cfg, dateId: dateObj.id, selectedStageId: EXPLICIT_NO_STAGE };
    }

    var scene = getScene(stageId);
    if (!scene) return { ok: false, msg: 'Scène introuvable.' };
    dateObj.selectedStageId = stageId;
    cfg.byDate[dateObj.id] = stageId;
    cfg.meta[stageId] = buildMetaSnapshot(scene);
    tour.stageConfig = cfg;
    if (state && state.activeTour) state.activeTour.stageConfig = cfg;
    return { ok: true, msg: 'Scène « ' + scene.name + ' » assignée à ' + (dateObj.city || 'cette date') + '.', stageConfig: cfg, dateId: dateObj.id, selectedStageId: stageId, scene: scene };
  }

  function setTourStageMode(tour, mode) {
    if (!tour) return null;
    var cfg = getTourStageConfig(tour);
    cfg.mode = mode === 'category' ? 'category' : 'single';
    tour.stageConfig = cfg;
    return cfg;
  }

  function classifyVenueCategory(venueOrDate) {
    if (!D()) return 'salle';
    var lim = D().getVenueLimits(venueOrDate);
    return lim.kind || 'salle';
  }

  function getSelectedStageIdForDate(tour, venueOrDate) {
    var cfg = getTourStageConfig(tour);
    var dateObj = findDateObj(tour, venueOrDate);
    if (dateObj && dateObj.id) {
      var perDate = (typeof dateObj.selectedStageId === 'string' && dateObj.selectedStageId)
        ? dateObj.selectedStageId
        : (cfg.byDate && cfg.byDate[dateObj.id] ? cfg.byDate[dateObj.id] : '');
      if (perDate === EXPLICIT_NO_STAGE) return EXPLICIT_NO_STAGE;
      if (perDate) return perDate;
    }
    var catInput = dateObj || venueOrDate;
    var cat = (catInput === 'salle' || catInput === 'stade' || catInput === 'festival')
      ? catInput
      : classifyVenueCategory(catInput);
    var targetId = '';
    if (cfg.mode === 'category' && cfg.byCategory && cfg.byCategory[cat]) {
      targetId = cfg.byCategory[cat];
    }
    if (!targetId) targetId = cfg.defaultStageId;
    if (!targetId && cfg.byCategory) {
      targetId = cfg.byCategory.salle || cfg.byCategory.stade || cfg.byCategory.festival || '';
    }
    return targetId || '';
  }

  function resolveStageForDate(tour, venueOrDate) {
    var cfg = getTourStageConfig(tour);
    var targetId = getSelectedStageIdForDate(tour, venueOrDate);
    if (!targetId || targetId === EXPLICIT_NO_STAGE) return null;
    var scene = getScene(targetId);
    if (scene) return scene;
    // Fallback metadata if scene was removed from local library
    if (cfg.meta && cfg.meta[targetId]) {
      return { id: targetId, name: cfg.meta[targetId].stageName, missingLocal: true, metrics: cfg.meta[targetId], elements: [] };
    }
    return null;
  }

  function buildScenePreviewConfig(scene, opts) {
    var o = opts || {};
    var data = D();
    if (!scene || !scene.id) {
      return {
        selectedStageId: '',
        stageName: '',
        stageVersion: 0,
        stageUpdatedAt: 0,
        title: o.title || 'Aucune scène',
        artist: o.artist || 'All Starz',
        accentColor: o.accentColor || '#38bdf8',
        posterUrl: o.posterUrl || '',
        toneIdx: o.toneIdx || 3,
        explicitEmpty: true,
        stageCfg: o.stageCfg || {},
        stageScene: null,
      };
    }
    var vis = scene.layerVisibility && typeof scene.layerVisibility === 'object'
      ? {
          architecture: scene.layerVisibility.architecture !== false,
          screens: scene.layerVisibility.screens !== false,
          lighting: scene.layerVisibility.lighting !== false,
          decor: scene.layerVisibility.decor !== false,
        }
      : { architecture: true, screens: true, lighting: true, decor: true };

    var rawEls = Array.isArray(scene.elements) ? scene.elements : [];
    var compactEls = [];
    for (var i = 0; i < rawEls.length && compactEls.length < 96; i++) {
      var el = rawEls[i];
      if (!el || el.hidden) continue;
      if (el.layer && vis[el.layer] === false) continue;
      var spec = data ? data.getCatalogItem(el.type) : { shape: 'box', category: 'structure' };
      compactEls.push({
        id: String(el.id || ('el_' + i)),
        type: String(el.type || 'platform_main'),
        category: String(el.category || spec.category || 'structure'),
        shape: String(spec.shape || 'box'),
        isFloor: !!spec.isFloor,
        isLight: !!spec.isLight,
        x: Math.round((Number(el.x) || 0) * 100) / 100,
        y: Math.round((Number(el.y) || 0) * 100) / 100,
        z: Math.round((Number(el.z) || 0) * 100) / 100,
        rx: Math.round(Number(el.rx) || 0),
        ry: Math.round(Number(el.ry) || 0),
        rz: Math.round(Number(el.rz) || 0),
        w: Math.round((Number(el.w) || Number(spec.w) || 2) * 100) / 100,
        h: Math.round((Number(el.h) || Number(spec.h) || 1) * 100) / 100,
        d: Math.round((Number(el.d) || Number(spec.d) || 1) * 100) / 100,
        color: String(el.color || spec.color || '#38bdf8'),
        material: String(el.material || spec.material || 'matte_dark'),
        opacity: Number.isFinite(Number(el.opacity)) ? Math.round(Number(el.opacity) * 100) / 100 : 1,
        ledPreset: String(el.ledPreset || spec.ledPreset || 'aurora_pulse'),
        ledColorA: el.ledColorA ? String(el.ledColorA) : '',
        ledColorB: el.ledColorB ? String(el.ledColorB) : '',
        ledCustomText: el.ledCustomText ? String(el.ledCustomText).slice(0, 22) : '',
        lightEnabled: el.lightEnabled !== false,
        lightIntensity: Number.isFinite(Number(el.lightIntensity)) ? Math.round(Number(el.lightIntensity) * 100) / 100 : 1.2,
        lightRange: Number.isFinite(Number(el.lightRange)) ? Math.round(Number(el.lightRange) * 10) / 10 : 10,
        lightAngle: Number.isFinite(Number(el.lightAngle)) ? Math.round(Number(el.lightAngle)) : 28,
        layer: String(el.layer || 'architecture'),
      });
    }

    var lit = scene.lighting && typeof scene.lighting === 'object' ? scene.lighting : {};
    var metrics = scene.metrics || (data ? data.computeStageMetrics(scene) : {});
    return {
      selectedStageId: scene.id,
      stageName: scene.name || 'Scène',
      stageVersion: Number(scene.version) || 1,
      stageUpdatedAt: Number(scene.updatedAt) || 0,
      missingLocal: !!scene.missingLocal,
      title: scene.name || o.title || 'All Stage',
      artist: o.artist || 'All Starz',
      accentColor: lit.accentColor || o.accentColor || '#38bdf8',
      posterUrl: o.posterUrl || '',
      toneIdx: o.toneIdx || 3,
      autoRotate: o.autoRotate !== false,
      stageCfg: o.stageCfg || {},
      stageScene: {
        id: scene.id,
        name: scene.name || 'Scène',
        version: Number(scene.version) || 1,
        updatedAt: Number(scene.updatedAt) || 0,
        showroomEnv: scene.showroomEnv || 'arena',
        paletteId: scene.paletteId || 'midnight_cyan',
        lighting: {
          ambientColor: lit.ambientColor || '#c7d2fe',
          keyColor: lit.keyColor || '#f8fafc',
          accentColor: lit.accentColor || '#38bdf8',
          secondaryColor: lit.secondaryColor || '#a855f7',
          fogColor: lit.fogColor || '#060913',
          exposure: Number(lit.exposure) || 1.08,
        },
        metrics: {
          width: Number(metrics.width) || 0,
          depth: Number(metrics.depth) || 0,
          height: Number(metrics.height) || 0,
          surfaceArea: Number(metrics.surfaceArea) || 0,
          elementCount: Number(metrics.elementCount) || compactEls.length,
        },
        elements: compactEls,
      },
    };
  }

  function hasAnyStageAssigned(tour) {
    if (!tour) return false;
    var cfg = getTourStageConfig(tour);
    if (cfg.defaultStageId || cfg.byCategory.stade || cfg.byCategory.salle || cfg.byCategory.festival) return true;
    if (cfg.byDate) {
      var dKeys = Object.keys(cfg.byDate);
      for (var i = 0; i < dKeys.length; i++) {
        if (cfg.byDate[dKeys[i]] && cfg.byDate[dKeys[i]] !== EXPLICIT_NO_STAGE) return true;
      }
    }
    return false;
  }

  function getStats(state) {
    var all = listScenes();
    var favs = 0;
    var usedMap = {};
    for (var i = 0; i < all.length; i++) {
      if (all[i].favorite) favs++;
      var links = getTourLinksForStage(state, all[i].id);
      if (links.length > 0) usedMap[all[i].id] = true;
    }
    return {
      created: all.length,
      saved: all.length,
      usedInTours: Object.keys(usedMap).length,
      favorites: favs,
    };
  }

  // Draft recovery for interrupted sessions
  function saveDraft(scene) {
    if (!scene) return;
    var payload = clone(scene);
    payload.draftSavedAt = Date.now();
    safeWrite(STORAGE_DRAFT_KEY, payload);
  }

  function loadDraft() {
    var raw = safeRead(STORAGE_DRAFT_KEY, null);
    if (!raw || !raw.id) return null;
    return normalizeScene(raw);
  }

  function clearDraft() {
    safeRemove(STORAGE_DRAFT_KEY);
  }

  function clearDraftIfMatches(sceneId) {
    var d = safeRead(STORAGE_DRAFT_KEY, null);
    if (d && d.id === sceneId) safeRemove(STORAGE_DRAFT_KEY);
  }

  // Custom saved lighting presets
  function listLightingPresets() {
    var defaults = D() ? D().DEFAULT_LIGHTING_PRESETS.slice() : [];
    var custom = safeRead(STORAGE_LIGHTS_KEY, []);
    if (!Array.isArray(custom)) custom = [];
    return defaults.concat(custom);
  }

  function saveCustomLightingPreset(name, lighting) {
    var clean = String(name || '').trim().slice(0, 36);
    if (!clean || !lighting) return null;
    var custom = safeRead(STORAGE_LIGHTS_KEY, []);
    if (!Array.isArray(custom)) custom = [];
    var preset = Object.assign(clone(lighting), { id: uid('lit'), name: clean, custom: true });
    custom.unshift(preset);
    if (custom.length > 16) custom = custom.slice(0, 16);
    safeWrite(STORAGE_LIGHTS_KEY, custom);
    return preset;
  }

  function deleteCustomLightingPreset(id) {
    if (!id) return false;
    var custom = safeRead(STORAGE_LIGHTS_KEY, []);
    if (!Array.isArray(custom)) return false;
    var next = custom.filter(function (p) { return p && p.id !== id; });
    if (next.length === custom.length) return false;
    safeWrite(STORAGE_LIGHTS_KEY, next);
    return true;
  }

  // Reusable Production Modules Library
  function listModules() {
    var mods = safeRead(STORAGE_MODULES_KEY, []);
    return Array.isArray(mods) ? mods : [];
  }

  function saveModule(name, elements, category) {
    var clean = String(name || '').trim().slice(0, 48);
    if (!clean || !Array.isArray(elements) || elements.length === 0) return null;
    var data = D();
    var sumX = 0, sumZ = 0;
    for (var i = 0; i < elements.length; i++) {
      sumX += Number(elements[i].x) || 0;
      sumZ += Number(elements[i].z) || 0;
    }
    var cx = sumX / elements.length;
    var cz = sumZ / elements.length;
    var normalized = elements.map(function (el) {
      var c = clone(el);
      c.x = Math.round(((Number(c.x) || 0) - cx) * 10) / 10;
      c.z = Math.round(((Number(c.z) || 0) - cz) * 10) / 10;
      c.locked = false;
      return data ? data.makeElement(c.type, c) : c;
    });
    var mods = listModules();
    var mod = {
      id: uid('mod'),
      name: clean,
      category: category || (normalized[0] && normalized[0].category) || 'structure',
      count: normalized.length,
      createdAt: Date.now(),
      elements: normalized,
    };
    mods.unshift(mod);
    if (mods.length > 40) mods = mods.slice(0, 40);
    safeWrite(STORAGE_MODULES_KEY, mods);
    return mod;
  }

  function deleteModule(id) {
    if (!id) return false;
    var mods = listModules();
    var next = mods.filter(function (m) { return m && m.id !== id; });
    if (next.length === mods.length) return false;
    safeWrite(STORAGE_MODULES_KEY, next);
    return true;
  }

  function renameModule(id, name) {
    var clean = String(name || '').trim().slice(0, 48);
    if (!id || !clean) return null;
    var mods = listModules();
    for (var i = 0; i < mods.length; i++) {
      if (mods[i] && mods[i].id === id) {
        mods[i].name = clean;
        safeWrite(STORAGE_MODULES_KEY, mods);
        return mods[i];
      }
    }
    return null;
  }

  function cloneElementsWithFreshIds(elements, offset) {
    if (!Array.isArray(elements) || elements.length === 0) return [];
    var data = D();
    var ox = (offset && Number(offset.x)) || 0;
    var oy = (offset && Number(offset.y)) || 0;
    var oz = (offset && Number(offset.z)) || 0;
    var groupRemap = {};
    var sharedGroup = elements.length > 1 && offset && offset.forceGroup ? uid('grp') : '';
    return elements.map(function (el) {
      var c = clone(el);
      c.id = uid('el');
      c.x = Math.round(((Number(c.x) || 0) + ox) * 10) / 10;
      c.y = Math.round(((Number(c.y) || 0) + oy) * 10) / 10;
      c.z = Math.round(((Number(c.z) || 0) + oz) * 10) / 10;
      c.locked = false;
      if (sharedGroup) {
        c.groupId = sharedGroup;
      } else if (c.groupId) {
        if (!groupRemap[c.groupId]) groupRemap[c.groupId] = uid('grp');
        c.groupId = groupRemap[c.groupId];
      }
      return data ? data.makeElement(c.type, c) : c;
    });
  }

  function instantiateModule(moduleId, offset) {
    var mods = listModules();
    var found = null;
    for (var i = 0; i < mods.length; i++) {
      if (mods[i] && mods[i].id === moduleId) { found = mods[i]; break; }
    }
    if (!found || !Array.isArray(found.elements)) return [];
    return cloneElementsWithFreshIds(found.elements, Object.assign({ forceGroup: found.elements.length > 1 }, offset || {}));
  }

  // Saved LED Compositions
  function listLedCompositions() {
    var list = safeRead(STORAGE_LEDS_KEY, []);
    return Array.isArray(list) ? list : [];
  }

  function saveLedComposition(name, comp) {
    var clean = String(name || '').trim().slice(0, 36);
    if (!clean || !comp) return null;
    var list = listLedCompositions();
    var item = {
      id: uid('ledc'),
      name: clean,
      ledPreset: comp.ledPreset || 'aurora_pulse',
      ledColorA: comp.ledColorA || '',
      ledColorB: comp.ledColorB || '',
      ledCustomText: String(comp.ledCustomText || '').slice(0, 28),
      ledBrightness: Math.max(0.2, Math.min(2.0, Number(comp.ledBrightness) || 1.0)),
      ledResolution: comp.ledResolution || 'uhd4k',
      createdAt: Date.now(),
    };
    list.unshift(item);
    if (list.length > 24) list = list.slice(0, 24);
    safeWrite(STORAGE_LEDS_KEY, list);
    return item;
  }

  function deleteLedComposition(id) {
    if (!id) return false;
    var list = listLedCompositions();
    var next = list.filter(function (c) { return c && c.id !== id; });
    if (next.length === list.length) return false;
    safeWrite(STORAGE_LEDS_KEY, next);
    return true;
  }

  // Personal Scene Collections
  function listCollections() {
    var list = safeRead(STORAGE_COLLECTIONS_KEY, []);
    return Array.isArray(list) ? list : [];
  }

  function addCollection(name) {
    var clean = String(name || '').trim().slice(0, 32);
    if (!clean) return listCollections();
    var list = listCollections();
    var exists = list.some(function (c) { return String(c).toLowerCase() === clean.toLowerCase(); });
    if (!exists) {
      list.push(clean);
      safeWrite(STORAGE_COLLECTIONS_KEY, list);
    }
    return list;
  }

  function setSceneCollection(sceneId, colName) {
    var clean = String(colName || '').trim().slice(0, 32);
    if (clean) addCollection(clean);
    var all = listScenes();
    for (var i = 0; i < all.length; i++) {
      if (all[i].id === sceneId) {
        all[i].collection = clean;
        all[i].updatedAt = Date.now();
        persistScenes(all);
        return all[i];
      }
    }
    return null;
  }

  // Manipulation Helpers (pure mutations on scene.elements)
  function snapValue(v, gridSize) {
    var g = Number(gridSize) || 0.5;
    if (g <= 0) return Math.round(v * 10) / 10;
    return Math.round(v / g) * g;
  }

  function makeIdLookup(ids) {
    var map = {};
    if (Array.isArray(ids)) {
      for (var i = 0; i < ids.length; i++) {
        if (ids[i]) map[ids[i]] = true;
      }
    }
    return map;
  }

  function groupElements(els, ids) {
    if (!Array.isArray(els) || !Array.isArray(ids) || ids.length < 2) return null;
    var map = makeIdLookup(ids);
    var gid = uid('grp');
    var count = 0;
    for (var i = 0; i < els.length; i++) {
      if (map[els[i].id]) {
        els[i].groupId = gid;
        count++;
      }
    }
    return count >= 2 ? gid : null;
  }

  function ungroupElements(els, ids) {
    if (!Array.isArray(els) || !Array.isArray(ids) || ids.length === 0) return 0;
    var map = makeIdLookup(ids);
    var count = 0;
    for (var i = 0; i < els.length; i++) {
      if (map[els[i].id] && els[i].groupId) {
        els[i].groupId = '';
        count++;
      }
    }
    return count;
  }

  function alignElements(els, ids, axis, mode) {
    if (!Array.isArray(els) || !Array.isArray(ids) || ids.length < 2) return 0;
    var ax = (axis === 'y' || axis === 'z') ? axis : 'x';
    var md = (mode === 'min' || mode === 'max') ? mode : 'center';
    var map = makeIdLookup(ids);
    var targets = els.filter(function (el) { return map[el.id] && !el.locked; });
    if (targets.length < 2) return 0;
    var minV = Infinity, maxV = -Infinity, sumV = 0;
    for (var i = 0; i < targets.length; i++) {
      var val = Number(targets[i][ax]) || 0;
      if (val < minV) minV = val;
      if (val > maxV) maxV = val;
      sumV += val;
    }
    var ref = md === 'min' ? minV : (md === 'max' ? maxV : (sumV / targets.length));
    ref = Math.round(ref * 10) / 10;
    for (var j = 0; j < targets.length; j++) {
      targets[j][ax] = ref;
    }
    return targets.length;
  }

  function distributeElements(els, ids, axis) {
    if (!Array.isArray(els) || !Array.isArray(ids) || ids.length < 3) return 0;
    var ax = axis === 'z' ? 'z' : 'x';
    var map = makeIdLookup(ids);
    var targets = els.filter(function (el) { return map[el.id] && !el.locked; });
    if (targets.length < 3) return 0;
    targets.sort(function (a, b) { return (Number(a[ax]) || 0) - (Number(b[ax]) || 0); });
    var start = Number(targets[0][ax]) || 0;
    var end = Number(targets[targets.length - 1][ax]) || 0;
    var step = (end - start) / (targets.length - 1);
    for (var i = 1; i < targets.length - 1; i++) {
      targets[i][ax] = Math.round((start + step * i) * 10) / 10;
    }
    return targets.length;
  }

  function duplicateElementsMultiple(els, ids, count, dx, dz) {
    if (!Array.isArray(els) || !Array.isArray(ids) || ids.length === 0) return [];
    var n = Math.max(1, Math.min(8, Math.round(Number(count) || 1)));
    var stepX = dx !== undefined ? Number(dx) : 2.0;
    var stepZ = dz !== undefined ? Number(dz) : 0;
    var map = makeIdLookup(ids);
    var source = els.filter(function (el) { return map[el.id]; });
    var added = [];
    for (var k = 1; k <= n; k++) {
      var clones = cloneElementsWithFreshIds(source, { x: stepX * k, y: 0, z: stepZ * k });
      for (var j = 0; j < clones.length; j++) {
        els.push(clones[j]);
        added.push(clones[j]);
      }
    }
    return added;
  }

  function setElementsLayer(els, ids, layerId) {
    if (!Array.isArray(els) || !Array.isArray(ids) || !layerId) return 0;
    var map = makeIdLookup(ids);
    var c = 0;
    for (var i = 0; i < els.length; i++) {
      if (map[els[i].id]) {
        els[i].layer = layerId;
        c++;
      }
    }
    return c;
  }

  function toggleElementsHidden(els, ids, forceVal) {
    if (!Array.isArray(els) || !Array.isArray(ids)) return 0;
    var map = makeIdLookup(ids);
    var c = 0;
    for (var i = 0; i < els.length; i++) {
      if (map[els[i].id]) {
        els[i].hidden = forceVal !== undefined ? !!forceVal : !els[i].hidden;
        c++;
      }
    }
    return c;
  }

  // Undo / Redo History controller
  function createHistoryStack(initialScene) {
    var stack = initialScene ? [clone(initialScene)] : [];
    var cursor = initialScene ? 0 : -1;
    return {
      push: function (scene) {
        if (!scene) return;
        if (cursor < stack.length - 1) {
          stack = stack.slice(0, cursor + 1);
        }
        var snap = clone(scene);
        delete snap.thumbnail;
        stack.push(snap);
        if (stack.length > MAX_UNDO) {
          stack.shift();
        }
        cursor = stack.length - 1;
      },
      undo: function () {
        if (cursor <= 0) return null;
        cursor--;
        return clone(stack[cursor]);
      },
      redo: function () {
        if (cursor >= stack.length - 1) return null;
        cursor++;
        return clone(stack[cursor]);
      },
      canUndo: function () { return cursor > 0; },
      canRedo: function () { return cursor < stack.length - 1; },
      reset: function (scene) {
        stack = scene ? [clone(scene)] : [];
        cursor = scene ? 0 : -1;
      },
    };
  }

  global.StarzStageEngine = {
    STORAGE_SCENES_KEY: STORAGE_SCENES_KEY,
    STORAGE_DRAFT_KEY: STORAGE_DRAFT_KEY,
    STORAGE_MODULES_KEY: STORAGE_MODULES_KEY,
    STORAGE_LEDS_KEY: STORAGE_LEDS_KEY,
    STORAGE_COLLECTIONS_KEY: STORAGE_COLLECTIONS_KEY,
    listScenes: listScenes,
    getScene: getScene,
    createBlank: createBlank,
    createFromTemplate: createFromTemplate,
    saveScene: saveScene,
    duplicateScene: duplicateScene,
    renameScene: renameScene,
    deleteScene: deleteScene,
    toggleFavorite: toggleFavorite,
    getStats: getStats,
    loadPrefs: loadPrefs,
    savePrefs: savePrefs,
    saveDraft: saveDraft,
    loadDraft: loadDraft,
    clearDraft: clearDraft,
    listLightingPresets: listLightingPresets,
    saveCustomLightingPreset: saveCustomLightingPreset,
    deleteCustomLightingPreset: deleteCustomLightingPreset,
    listModules: listModules,
    saveModule: saveModule,
    deleteModule: deleteModule,
    renameModule: renameModule,
    instantiateModule: instantiateModule,
    cloneElementsWithFreshIds: cloneElementsWithFreshIds,
    listLedCompositions: listLedCompositions,
    saveLedComposition: saveLedComposition,
    deleteLedComposition: deleteLedComposition,
    listCollections: listCollections,
    addCollection: addCollection,
    setSceneCollection: setSceneCollection,
    snapValue: snapValue,
    groupElements: groupElements,
    ungroupElements: ungroupElements,
    alignElements: alignElements,
    distributeElements: distributeElements,
    duplicateElementsMultiple: duplicateElementsMultiple,
    setElementsLayer: setElementsLayer,
    toggleElementsHidden: toggleElementsHidden,
    createHistoryStack: createHistoryStack,
    EXPLICIT_NO_STAGE: EXPLICIT_NO_STAGE,
    getTourStageConfig: getTourStageConfig,
    getTourLinksForStage: getTourLinksForStage,
    assignStageToTour: assignStageToTour,
    assignStageToDate: assignStageToDate,
    setTourStageMode: setTourStageMode,
    classifyVenueCategory: classifyVenueCategory,
    getSelectedStageIdForDate: getSelectedStageIdForDate,
    resolveStageForDate: resolveStageForDate,
    buildScenePreviewConfig: buildScenePreviewConfig,
    hasAnyStageAssigned: hasAnyStageAssigned,
    buildMetaSnapshot: buildMetaSnapshot,
  };
})(typeof window !== 'undefined' ? window : globalThis);
