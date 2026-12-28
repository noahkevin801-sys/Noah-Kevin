/* ==========================================================================
 * ALL STARZ — ALL STAGE 2.2.0 (Professional Production System) UI Controller
 * Independent dark-studio application with deep All Ticket integration
 * Strict ES2019 (no optional chaining / nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  var IDS = ['allstage'];

  var runtime = {
    view: 'home', // 'home' | 'editor'
    homeTab: 'overview', // 'overview' | 'library' | 'modules' | 'templates' | 'tours' | 'settings'
    editorMode: 'build', // 'build' | 'decor' | 'lighting' | 'motion' | 'blueprint' | 'preview' | 'tech'
    buildPanel: 'catalog', // 'catalog' | 'scene' | 'props'
    sceneFilter: 'all', // 'all' | 'structure' | 'screen' | 'equipment' | 'decor'
    catalogCat: 'structure', // 'structure' | 'screen' | 'equipment' | 'decor' | 'modules'
    dockCollapsed: false,
    fullscreen: false,
    scene: null,
    selectedId: null,
    selectedIds: [],
    multiSelectMode: false,
    clipboard: [],
    manipMode: 'camera', // 'camera' | 'move' | 'rotate' | 'scale'
    motionPlaying: false,
    motionTime: 0,
    blueprintView: 'top', // 'top' | 'side'
    showroomEnv: 'arena',
    previewHideUi: false,
    dirty: false,
    history: null,
    editorInstance: null,
    mountedEl: null,
    pendingDeleteId: null,
    pendingDeleteLinks: [],
    renamingId: null,
    renamingModuleId: null,
    savePresetOpen: false,
    saveModuleOpen: false,
    saveLedCompOpen: false,
    newColOpen: false,
    autoSaveTimer: 0,
    artistLabel: 'ALL STARZ',
    libSearch: '',
    libFavOnly: false,
    libCollection: 'all',
    _motionPrev: null,
  };

  function D() { return global.StarzStageData; }
  function E() { return global.StarzStageEngine; }
  function E3D() { return global.StarzStageEditor3D; }
  function A() { return global.StarzAnimations || null; }

  function clone(obj) {
    try { return JSON.parse(JSON.stringify(obj)); } catch (_) { return obj; }
  }

  function clamp(v, lo, hi) {
    return v < lo ? lo : v > hi ? hi : v;
  }

  function round1(v) {
    return Math.round(v * 10) / 10;
  }

  function fmtMoney(v, bridge) {
    if (bridge && typeof bridge.formatCurrency === 'function') return bridge.formatCurrency(Math.round(v || 0));
    return Math.round(v || 0).toLocaleString('fr-FR') + ' €';
  }

  function fmtDate(ts) {
    if (!ts) return '—';
    try {
      var d = new Date(ts);
      return d.toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' });
    } catch (_) {
      return '—';
    }
  }

  function destroyEditor() {
    if (runtime.autoSaveTimer) {
      clearTimeout(runtime.autoSaveTimer);
      runtime.autoSaveTimer = 0;
    }
    runtime.motionPlaying = false;
    if (runtime.editorInstance && typeof runtime.editorInstance.dispose === 'function') {
      try { runtime.editorInstance.dispose(); } catch (_) {}
    }
    runtime.editorInstance = null;
    runtime.mountedEl = null;
  }

  function scheduleDraftSave() {
    var prefs = E().loadPrefs();
    if (!prefs.autoSave || !runtime.scene) return;
    if (runtime.autoSaveTimer) clearTimeout(runtime.autoSaveTimer);
    runtime.autoSaveTimer = setTimeout(function () {
      runtime.autoSaveTimer = 0;
      if (runtime.scene) E().saveDraft(runtime.scene);
    }, 650);
  }

  function getActiveSelectionIds() {
    if (Array.isArray(runtime.selectedIds) && runtime.selectedIds.length > 0) {
      return runtime.selectedIds.filter(function (id) { return !!getElementById(id); });
    }
    if (runtime.selectedId && getElementById(runtime.selectedId)) return [runtime.selectedId];
    return [];
  }

  function syncEditorViewport(skipSceneRebuild) {
    if (!runtime.editorInstance || !runtime.scene) return;
    var prefs = E().loadPrefs();
    var selIds = getActiveSelectionIds();
    runtime.editorInstance.setOptions({
      showGrid: prefs.showGrid !== false,
      showAxes: !!prefs.showAxes,
      snapGrid: prefs.snapGrid !== false,
      gridSize: Number(prefs.gridSize) || 0.5,
      previewMode: runtime.editorMode === 'preview',
    });
    if (typeof runtime.editorInstance.setManipMode === 'function') {
      runtime.editorInstance.setManipMode(runtime.manipMode || 'camera');
    }
    if (typeof runtime.editorInstance.setShowroomEnv === 'function') {
      runtime.editorInstance.setShowroomEnv(runtime.showroomEnv || runtime.scene.showroomEnv || 'arena');
    }
    if (typeof runtime.editorInstance.setMotionState === 'function') {
      runtime.editorInstance.setMotionState({ playing: runtime.motionPlaying, time: runtime.motionTime });
    }
    if (skipSceneRebuild) {
      if (typeof runtime.editorInstance.setSelection === 'function') {
        runtime.editorInstance.setSelection(selIds);
      } else {
        runtime.editorInstance.setSelected(selIds[0] || null);
      }
    } else {
      runtime.editorInstance.updateScene(runtime.scene, selIds, runtime.artistLabel);
    }
  }

  function getCategoryMeta(cat) {
    if (cat === 'screen') return { id: 'screen', label: 'Écrans LED', badge: 'ÉCRAN LED' };
    if (cat === 'equipment') return { id: 'equipment', label: 'Équipements', badge: 'ÉQUIPEMENT' };
    if (cat === 'decor') return { id: 'decor', label: 'Décoration', badge: 'DÉCOR' };
    return { id: 'structure', label: 'Structures', badge: 'STRUCTURE' };
  }

  function getCategoryIconSvg(cat, color, shape) {
    var col = color || (cat === 'screen' ? '#38bdf8' : cat === 'equipment' ? '#fbbf24' : cat === 'decor' ? '#c084fc' : '#94a3b8');
    if (shape === 'screen_circle' || shape === 'screen_ring' || shape === 'sculpture_ring') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><circle cx="14" cy="14" r="9" fill="none" stroke="' + col + '" stroke-width="2.6"/><circle cx="14" cy="14" r="4.5" fill="' + col + '" fill-opacity="0.24"/></svg>';
    }
    if (cat === 'screen') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><rect x="3" y="6" width="22" height="14" rx="2.5" fill="' + col + '" fill-opacity="0.2" stroke="' + col + '" stroke-width="2"/><path d="M9 23h10M14 20v3" stroke="' + col + '" stroke-width="2" stroke-linecap="round"/></svg>';
    }
    if (shape === 'spotlight' || shape === 'followspot' || shape === 'fx_beam' || shape === 'volumetric') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M14 5l-5 10h10L14 5z" fill="' + col + '" fill-opacity="0.28" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/><path d="M10 15l-4 8M14 15v8M18 15l4 8" stroke="' + col + '" stroke-width="1.7" stroke-linecap="round" stroke-opacity="0.8"/></svg>';
    }
    if (shape === 'speaker') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><rect x="7" y="4" width="14" height="20" rx="2.5" fill="' + col + '" fill-opacity="0.22" stroke="' + col + '" stroke-width="1.8"/><circle cx="14" cy="10" r="2.2" fill="' + col + '"/><circle cx="14" cy="17.5" r="3.2" fill="none" stroke="' + col + '" stroke-width="1.8"/></svg>';
    }
    if (cat === 'decor') {
      if (shape === 'prism' || shape === 'monolith') {
        return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><polygon points="14,3 23,14 14,25 5,14" fill="' + col + '" fill-opacity="0.24" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/></svg>';
      }
      if (shape === 'drape' || shape === 'backdrop') {
        return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M5 5h18v18H5zM9 5v18M14 5v18M19 5v18" fill="' + col + '" fill-opacity="0.16" stroke="' + col + '" stroke-width="1.6"/></svg>';
      }
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M14 4l9 5v10l-9 5-9-5V9z" fill="' + col + '" fill-opacity="0.22" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/><path d="M14 4v20M5 9l9 5 9-5" fill="none" stroke="' + col + '" stroke-width="1.4" stroke-opacity="0.7"/></svg>';
    }
    if (cat === 'equipment') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><rect x="4" y="10" width="20" height="8" rx="2.5" fill="' + col + '" fill-opacity="0.22" stroke="' + col + '" stroke-width="1.9"/><circle cx="9" cy="14" r="1.8" fill="' + col + '"/><circle cx="14" cy="14" r="1.8" fill="' + col + '"/><circle cx="19" cy="14" r="1.8" fill="' + col + '"/></svg>';
    }
    if (shape === 'truss' || shape === 'rig' || shape === 'tower' || shape === 'light_tower' || shape === 'monumental_frame') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M5 7h18v14H5zM5 7l9 14M23 7l-9 14M14 7v14" fill="none" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/></svg>';
    }
    if (shape === 'stairs' || shape === 'stairs_curved' || shape === 'ramp') {
      return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M4 21h20v-4h-5v-4h-5V9H9v4H4v8z" fill="' + col + '" fill-opacity="0.24" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/></svg>';
    }
    return '<svg viewBox="0 0 28 28" width="22" height="22" aria-hidden="true"><path d="M14 4l11 5.5-11 5.5L3 9.5 14 4z" fill="' + col + '" fill-opacity="0.28" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/><path d="M3 9.5v6.5L14 21.5l11-5.5V9.5" fill="none" stroke="' + col + '" stroke-width="1.8" stroke-linejoin="round"/></svg>';
  }

  function getElementCategory(el) {
    if (!el || !D()) return 'structure';
    return D().getCatalogItem(el.type).category || 'structure';
  }

  function getElementById(elId) {
    if (!runtime.scene || !elId) return null;
    var els = runtime.scene.elements || [];
    for (var i = 0; i < els.length; i++) {
      if (els[i].id === elId) return els[i];
    }
    return null;
  }

  function setSelection(ids, syncCat) {
    var clean = [];
    var seen = {};
    if (Array.isArray(ids)) {
      for (var i = 0; i < ids.length; i++) {
        var id = ids[i];
        if (id && !seen[id] && getElementById(id)) {
          seen[id] = true;
          clean.push(id);
        }
      }
    }
    runtime.selectedIds = clean;
    runtime.selectedId = clean.length > 0 ? clean[clean.length - 1] : null;
    if (runtime.selectedId && syncCat) {
      var target = getElementById(runtime.selectedId);
      if (target) runtime.catalogCat = getElementCategory(target);
    }
    syncEditorViewport(true);
  }

  function setSelectedId(elId, syncCat) {
    if (!elId) {
      setSelection([], false);
      return;
    }
    if (runtime.multiSelectMode) {
      var cur = getActiveSelectionIds();
      var idx = cur.indexOf(elId);
      if (idx >= 0) cur.splice(idx, 1);
      else cur.push(elId);
      setSelection(cur, false);
      return;
    }
    var target = getElementById(elId);
    // If element belongs to a group, selecting it still keeps direct editing crisp; user can expand group via button
    setSelection(target ? [target.id] : [], syncCat);
  }

  function setCatalogCategory(cat) {
    var valid = ['structure', 'screen', 'equipment', 'decor', 'modules'];
    var nextCat = valid.indexOf(cat) >= 0 ? cat : 'structure';
    runtime.catalogCat = nextCat;
    if (nextCat !== 'modules') {
      var cur = getElementById(runtime.selectedId);
      if (cur && getElementCategory(cur) !== nextCat && !runtime.multiSelectMode) {
        setSelection([], false);
      }
    }
  }

  function ensureMountedEditor(bridge) {
    if (typeof document === 'undefined' || runtime.view !== 'editor' || !runtime.scene) return;
    var mount = document.getElementById('allstage-viewport-mount');
    if (!mount) return;
    if (runtime.editorInstance && runtime.mountedEl === mount) {
      syncEditorViewport(false);
      return;
    }
    destroyEditor();
    var prefs = E().loadPrefs();
    runtime.editorInstance = E3D().createEditor(mount, {
      scene: runtime.scene,
      selectedIds: getActiveSelectionIds(),
      showGrid: prefs.showGrid !== false,
      showAxes: !!prefs.showAxes,
      snapGrid: prefs.snapGrid !== false,
      gridSize: Number(prefs.gridSize) || 0.5,
      manipMode: runtime.manipMode || 'camera',
      showroomEnv: runtime.showroomEnv || runtime.scene.showroomEnv || 'arena',
      motionPlaying: runtime.motionPlaying,
      motionTime: runtime.motionTime,
      previewMode: runtime.editorMode === 'preview',
      lowPower: !!prefs.lowPower3D,
      artistLabel: runtime.artistLabel,
      onSelect: function (elId) {
        setSelectedId(elId || null, !runtime.multiSelectMode);
        if (elId && runtime.editorMode === 'build' && !runtime.multiSelectMode) {
          runtime.buildPanel = 'props';
        }
        if (bridge && typeof bridge.renderApp === 'function') bridge.renderApp();
      },
      onTransformChange: function (updates) {
        if (!runtime.scene || !Array.isArray(updates) || updates.length === 0) return;
        for (var i = 0; i < updates.length; i++) {
          var u = updates[i];
          var el = getElementById(u.id);
          if (!el || el.locked) continue;
          if (u.x !== undefined) el.x = round1(clamp(Number(u.x), -36, 36));
          if (u.y !== undefined) el.y = round1(clamp(Number(u.y), 0, 22));
          if (u.z !== undefined) el.z = round1(clamp(Number(u.z), -36, 36));
          if (u.ry !== undefined) el.ry = clamp(Math.round(Number(u.ry)), -180, 180);
          if (u.w !== undefined) el.w = round1(clamp(Number(u.w), 0.25, 42));
          if (u.h !== undefined) el.h = round1(clamp(Number(u.h), 0.2, 24));
        }
        commitSceneMutation(true);
        refreshDockOrRender(bridge);
      },
      onMotionTick: function (t) {
        runtime.motionTime = t;
        if (typeof document !== 'undefined') {
          var scrub = document.getElementById('as-motion-scrub');
          var lbl = document.getElementById('as-motion-time-lbl');
          if (scrub) scrub.value = t.toFixed(1);
          if (lbl) lbl.textContent = t.toFixed(1) + 's';
        }
      },
    });
    runtime.mountedEl = mount;
  }

  function openSceneInEditor(scene, state, opts) {
    if (!scene) return;
    var o = opts || {};
    runtime.artistLabel = (state && state.artist && state.artist.stageName) || 'ALL STARZ';
    runtime.scene = clone(scene);
    if (!runtime.scene.layerVisibility) {
      runtime.scene.layerVisibility = { architecture: true, screens: true, lighting: true, decor: true };
    }
    runtime.scene.metrics = D().computeStageMetrics(runtime.scene);
    runtime.showroomEnv = runtime.scene.showroomEnv || 'arena';
    runtime.catalogCat = 'structure';
    var firstStruct = null;
    var els = runtime.scene.elements || [];
    for (var i = 0; i < els.length; i++) {
      if (getElementCategory(els[i]) === 'structure') { firstStruct = els[i]; break; }
    }
    runtime.selectedId = firstStruct ? firstStruct.id : null;
    runtime.selectedIds = firstStruct ? [firstStruct.id] : [];
    runtime.multiSelectMode = false;
    runtime.manipMode = 'camera';
    runtime.motionPlaying = false;
    runtime.motionTime = 0;
    runtime.previewHideUi = false;
    runtime.dirty = !!o.isDraft;
    runtime.history = E().createHistoryStack(runtime.scene);
    runtime.view = 'editor';
    runtime.editorMode = o.mode || 'build';
    runtime.buildPanel = o.panel || 'catalog';
    runtime.sceneFilter = 'all';
    runtime.dockCollapsed = false;
    runtime.fullscreen = false;
    runtime.renamingId = null;
    runtime.saveModuleOpen = false;
    runtime.saveLedCompOpen = false;
  }

  function commitSceneMutation(pushHistory) {
    if (!runtime.scene) return;
    runtime.scene.metrics = D().computeStageMetrics(runtime.scene);
    runtime.dirty = true;
    if (pushHistory && runtime.history) runtime.history.push(runtime.scene);
    scheduleDraftSave();
    syncEditorViewport(false);
  }

  function getSelectedElement() {
    return getElementById(runtime.selectedId);
  }

  function countElementsByCat(sc) {
    var counts = { all: 0, structure: 0, screen: 0, equipment: 0, decor: 0 };
    var els = sc && Array.isArray(sc.elements) ? sc.elements : [];
    counts.all = els.length;
    for (var i = 0; i < els.length; i++) {
      var c = getElementCategory(els[i]);
      counts[c] = (counts[c] || 0) + 1;
    }
    return counts;
  }

  function renderBuildSubtabs(esc) {
    if (!runtime.scene || runtime.editorMode !== 'build' || runtime.dockCollapsed) return '';
    var counts = countElementsByCat(runtime.scene);
    var selIds = getActiveSelectionIds();
    var sel = getSelectedElement();
    var selCat = sel ? getElementCategory(sel) : '';
    var panel = runtime.buildPanel || 'catalog';
    return [
      '<button type="button" role="tab" aria-selected="' + (panel === 'catalog' ? 'true' : 'false') + '" class="allstage-subtab ' + (panel === 'catalog' ? 'active' : '') + '" data-action="as-build-panel" data-panel="catalog">',
      '  <span>Catalogue</span>',
      '</button>',
      '<button type="button" role="tab" aria-selected="' + (panel === 'scene' ? 'true' : 'false') + '" class="allstage-subtab ' + (panel === 'scene' ? 'active' : '') + '" data-action="as-build-panel" data-panel="scene">',
      '  <span>Sur scène</span>',
      '  <span class="allstage-tab-count">' + counts.all + '</span>',
      '</button>',
      '<button type="button" role="tab" aria-selected="' + (panel === 'props' ? 'true' : 'false') + '" class="allstage-subtab ' + (panel === 'props' ? 'active' : '') + (sel ? ' has-selection is-cat-' + esc(selCat) : '') + '" data-action="as-build-panel" data-panel="props">',
      (sel ? '  <span class="allstage-subtab-dot is-' + esc(selCat) + '" aria-hidden="true"></span>' : ''),
      '  <span>Propriétés' + (selIds.length > 1 ? ' (' + selIds.length + ')' : '') + '</span>',
      '</button>',
    ].join('');
  }

  function refreshDockOrRender(bridge, resetScroll) {
    if (typeof document !== 'undefined' && runtime.view === 'editor') {
      var dockEl = document.getElementById('allstage-dock-body');
      var subtabsEl = document.getElementById('allstage-build-subtabs');
      var topMeta = document.getElementById('allstage-editor-meta');
      var undoBtn = document.getElementById('allstage-ed-undo');
      var redoBtn = document.getElementById('allstage-ed-redo');
      if (dockEl && runtime.scene) {
        dockEl.innerHTML = renderDockBody(bridge, runtime._lastState, runtime._lastUi);
        if (resetScroll) dockEl.scrollTop = 0;
        if (subtabsEl && bridge && typeof bridge.escapeHtml === 'function') {
          subtabsEl.innerHTML = renderBuildSubtabs(bridge.escapeHtml);
        }
        if (topMeta) {
          var m = runtime.scene.metrics || D().computeStageMetrics(runtime.scene);
          topMeta.textContent = m.elementCount + ' obj · ' + m.width + '×' + m.depth + 'm' + (runtime.dirty ? ' · •' : '');
        }
        if (undoBtn) undoBtn.disabled = !(runtime.history && runtime.history.canUndo());
        if (redoBtn) redoBtn.disabled = !(runtime.history && runtime.history.canRedo());
        syncStageMotion({ fromDockRefresh: true });
        return;
      }
    }
    if (bridge && typeof bridge.renderApp === 'function') bridge.renderApp();
  }

  function syncStageMotion() {
    if (typeof document === 'undefined') return;
    var anim = A();
    if (!anim || typeof anim.animatePanelEnter !== 'function') return;

    var selIds = getActiveSelectionIds();
    var cur = {
      view: runtime.view,
      homeTab: runtime.homeTab,
      editorMode: runtime.editorMode,
      buildPanel: runtime.buildPanel || 'catalog',
      catalogCat: runtime.catalogCat || 'structure',
      sceneFilter: runtime.sceneFilter || 'all',
      selectedId: runtime.selectedId || '',
      selectedCount: selIds.length,
      blueprintView: runtime.blueprintView || 'top',
      dockCollapsed: !!runtime.dockCollapsed,
      fullscreen: !!runtime.fullscreen,
      previewHideUi: !!runtime.previewHideUi,
      modalOpen: !!runtime.pendingDeleteId,
      saveModOpen: !!runtime.saveModuleOpen,
      saveLedOpen: !!runtime.saveLedCompOpen,
      savePresetOpen: !!runtime.savePresetOpen,
      newColOpen: !!runtime.newColOpen,
    };

    var prev = runtime._motionPrev;
    runtime._motionPrev = cur;

    var firstPaint = !prev;
    var viewChanged = firstPaint || prev.view !== cur.view;
    if (viewChanged && typeof anim.resetSlidingPill === 'function') {
      anim.resetSlidingPill('as-home-nav');
      anim.resetSlidingPill('as-mode-tabs');
      anim.resetSlidingPill('as-build-subtabs');
      anim.resetSlidingPill('as-cat-tabs-catalog');
      anim.resetSlidingPill('as-cat-tabs-scene');
    }

    if (cur.view === 'home') {
      var homeRoot = document.querySelector('.allstage-shell');
      if (!homeRoot) return;
      var homeNav = homeRoot.querySelector('.allstage-home-nav');
      if (homeNav && typeof anim.syncSlidingPill === 'function') {
        anim.syncSlidingPill(homeNav, '.allstage-nav-tab.active', 'as-home-nav', 'as-motion-pill');
      }
      if (viewChanged) {
        var homeTop = homeRoot.querySelector('.allstage-topbar');
        if (homeTop) anim.animatePanelEnter(homeTop, { y: -8, scale: 1, duration: 0.2 });
        if (homeNav) anim.animatePanelEnter(homeNav, { y: -6, scale: 1, duration: 0.22 });
      }
      var homeTabChanged = viewChanged || prev.homeTab !== cur.homeTab;
      if (homeTabChanged) {
        var homeBody = homeRoot.querySelector('.allstage-home-body');
        if (homeBody) {
          anim.animatePanelEnter(homeBody, { y: 10, scale: 0.99, duration: 0.22 });
          if (typeof anim.animateStaggerChildren === 'function') {
            anim.animateStaggerChildren(homeBody, '.allstage-banner-draft, .allstage-kpi, .allstage-quick-tile, .allstage-card, .allstage-panel', {
              max: 10,
              stagger: 0.022,
              duration: 0.2,
              y: 10,
              scale: 0.96,
            });
          }
        }
      }
      if (cur.newColOpen && (firstPaint || !prev.newColOpen)) {
        var colForm = document.getElementById('as-new-col-form');
        if (colForm) anim.animatePanelEnter(colForm, { y: 8, scale: 0.97, duration: 0.2 });
      }
      if (cur.modalOpen && (firstPaint || !prev.modalOpen)) {
        var backdrop = homeRoot.querySelector('.allstage-modal-backdrop');
        var modal = homeRoot.querySelector('.allstage-modal');
        if (typeof anim.animateModalEnter === 'function') {
          anim.animateModalEnter(backdrop, modal);
        }
      }
      return;
    }

    var editorRoot = document.querySelector('.allstage-editor');
    if (!editorRoot) return;

    var modeTabs = editorRoot.querySelector('.allstage-mode-tabs');
    if (modeTabs && typeof anim.syncSlidingPill === 'function') {
      anim.syncSlidingPill(modeTabs, '.allstage-mode-tab.active', 'as-mode-tabs', 'as-motion-pill');
    }
    var subtabsEl = document.getElementById('allstage-build-subtabs');
    if (subtabsEl && typeof anim.syncSlidingPill === 'function') {
      anim.syncSlidingPill(subtabsEl, '.allstage-subtab.active', 'as-build-subtabs', 'as-motion-pill as-pill-glass');
    }
    var dockBody = document.getElementById('allstage-dock-body');
    if (dockBody && cur.editorMode === 'build' && typeof anim.syncSlidingPill === 'function') {
      var catTabs = dockBody.querySelector('.allstage-cat-tabs');
      if (catTabs) {
        anim.syncSlidingPill(catTabs, '.allstage-seg-btn.active', 'as-cat-tabs-' + cur.buildPanel, 'as-motion-pill as-pill-glass');
      }
    }

    var modeChanged = viewChanged || prev.editorMode !== cur.editorMode;
    var panelChanged = cur.editorMode === 'build' && (modeChanged || prev.buildPanel !== cur.buildPanel);
    var catChanged = cur.editorMode === 'build' && cur.buildPanel === 'catalog' && (panelChanged || prev.catalogCat !== cur.catalogCat);
    var filterChanged = cur.editorMode === 'build' && cur.buildPanel === 'scene' && (panelChanged || prev.sceneFilter !== cur.sceneFilter);
    var selChanged = viewChanged || prev.selectedId !== cur.selectedId;
    var bpChanged = cur.editorMode === 'blueprint' && (modeChanged || prev.blueprintView !== cur.blueprintView);
    var dockOpened = !cur.dockCollapsed && !cur.fullscreen && cur.editorMode !== 'preview' &&
      (viewChanged || prev.dockCollapsed || prev.fullscreen || prev.editorMode === 'preview');
    var fsExited = !cur.fullscreen && !firstPaint && prev.fullscreen;
    var previewUiChanged = cur.editorMode === 'preview' && (modeChanged || prev.previewHideUi !== cur.previewHideUi);
    var multiBarOpened = cur.selectedCount > 1 && (firstPaint || prev.selectedCount <= 1 || filterChanged || panelChanged);

    if (viewChanged) {
      var edTop = editorRoot.querySelector('.allstage-ed-topbar');
      var navBar = editorRoot.querySelector('.allstage-nav-bar');
      var camBar = editorRoot.querySelector('.allstage-cam-bar');
      if (edTop) anim.animatePanelEnter(edTop, { y: -8, scale: 1, duration: 0.2 });
      if (navBar) anim.animatePanelEnter(navBar, { y: 8, scale: 1, duration: 0.22 });
      if (camBar) anim.animatePanelEnter(camBar, { y: 8, scale: 1, duration: 0.22 });
    } else if (fsExited) {
      var edTop2 = editorRoot.querySelector('.allstage-ed-topbar');
      var navBar2 = editorRoot.querySelector('.allstage-nav-bar');
      var camBar2 = editorRoot.querySelector('.allstage-cam-bar');
      if (edTop2) anim.animatePanelEnter(edTop2, { y: -6, scale: 1, duration: 0.18 });
      if (navBar2) anim.animatePanelEnter(navBar2, { y: 8, scale: 1, duration: 0.2 });
      if (camBar2) anim.animatePanelEnter(camBar2, { y: 6, scale: 1, duration: 0.2 });
    }

    if (previewUiChanged) {
      if (cur.previewHideUi) {
        var fab = editorRoot.querySelector('.allstage-show-ui-fab');
        if (fab) anim.animatePanelEnter(fab, { y: 10, scale: 0.92, duration: 0.2 });
      } else {
        var showBar = editorRoot.querySelector('.allstage-showroom-bar');
        if (showBar) anim.animatePanelEnter(showBar, { y: 14, scale: 0.97, duration: 0.22 });
      }
    }

    if (dockOpened && !modeChanged) {
      var dockShell = editorRoot.querySelector('.allstage-dock');
      if (dockShell) anim.animatePanelEnter(dockShell, { y: 12, scale: 0.99, duration: 0.22 });
    }

    if (!dockBody || cur.dockCollapsed || cur.fullscreen || cur.editorMode === 'preview') return;

    var didReflowContent = modeChanged || panelChanged || catChanged || filterChanged || bpChanged;
    var hasStagger = typeof anim.animateStaggerChildren === 'function';

    if (didReflowContent) {
      if (modeChanged && cur.editorMode === 'build' && subtabsEl) {
        anim.animatePanelEnter(subtabsEl, { y: 6, scale: 1, duration: 0.18 });
      }
      if (modeChanged) {
        anim.animatePanelEnter(dockBody, { y: 8, scale: 0.992, duration: 0.22 });
      } else if (panelChanged) {
        var panelWrap = dockBody.querySelector('.allstage-panel-wrap');
        if (panelWrap) anim.animatePanelEnter(panelWrap, { y: 8, scale: 0.99, duration: 0.2 });
      }

      if (cur.editorMode === 'build') {
        if (cur.buildPanel === 'catalog') {
          var selBanner = dockBody.querySelector('.allstage-sel-banner');
          if (selBanner && (selChanged || panelChanged)) {
            anim.animatePanelEnter(selBanner, { y: 6, scale: 0.985, duration: 0.18 });
          }
          if (hasStagger) {
            anim.animateStaggerChildren(dockBody, '.allstage-cat-card', { max: 10, stagger: 0.02, duration: 0.2, y: 10, scale: 0.96 });
          }
        } else if (cur.buildPanel === 'scene') {
          if (multiBarOpened) {
            var mBar = dockBody.querySelector('.allstage-multi-bar');
            if (mBar) anim.animatePanelEnter(mBar, { y: 8, scale: 0.98, duration: 0.2 });
          }
          if (hasStagger) {
            anim.animateStaggerChildren(dockBody, '.allstage-scene-item', { max: 10, stagger: 0.018, duration: 0.19, y: 8, scale: 0.98 });
          }
        } else if (cur.buildPanel === 'props') {
          var insp = dockBody.querySelector('.allstage-inspector, .allstage-inspector-empty');
          if (insp) anim.animatePanelEnter(insp, { y: 8, scale: 0.985, duration: 0.22 });
          if (hasStagger) {
            anim.animateStaggerChildren(dockBody, '.allstage-prop-section', { max: 8, stagger: 0.024, duration: 0.19, y: 7, scale: 0.99 });
          }
        }
      } else if (cur.editorMode === 'decor') {
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-palette-btn, .allstage-decor-row, .allstage-inspector-empty', { max: 10, stagger: 0.02, duration: 0.2, y: 8, scale: 0.97 });
        }
      } else if (cur.editorMode === 'lighting') {
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-light-row', { max: 10, stagger: 0.018, duration: 0.19, y: 8, scale: 0.98 });
        }
      } else if (cur.editorMode === 'motion') {
        var timeline = dockBody.querySelector('.allstage-motion-timeline');
        var motInsp = dockBody.querySelector('.allstage-inspector, .allstage-inspector-empty');
        if (timeline) anim.animatePanelEnter(timeline, { y: 6, scale: 0.99, duration: 0.2 });
        if (motInsp) anim.animatePanelEnter(motInsp, { y: 8, scale: 0.985, duration: 0.22 });
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-light-row', { max: 8, stagger: 0.02, duration: 0.19, y: 8, scale: 0.98 });
        }
      } else if (cur.editorMode === 'blueprint') {
        var bpSvg = dockBody.querySelector('.allstage-blueprint-svg');
        if (bpSvg) anim.animatePanelEnter(bpSvg, { y: 8, scale: 0.97, duration: 0.22 });
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-tech-cell', { max: 6, stagger: 0.022, duration: 0.19, y: 8, scale: 0.96 });
          anim.animateStaggerChildren(dockBody, '.allstage-bp-row', { max: 8, stagger: 0.016, duration: 0.18, y: 6, scale: 0.99 });
        }
      } else if (cur.editorMode === 'tech') {
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-tech-cell', { max: 9, stagger: 0.02, duration: 0.2, y: 8, scale: 0.96 });
          anim.animateStaggerChildren(dockBody, '.allstage-compat-row', { max: 6, stagger: 0.024, duration: 0.19, y: 7, scale: 0.98 });
        }
      }
    } else if (selChanged) {
      if (cur.editorMode === 'build' && cur.buildPanel === 'props') {
        var sInsp = dockBody.querySelector('.allstage-inspector, .allstage-inspector-empty');
        if (sInsp) anim.animatePanelEnter(sInsp, { y: 8, scale: 0.985, duration: 0.22 });
        if (hasStagger) {
          anim.animateStaggerChildren(dockBody, '.allstage-prop-section', { max: 8, stagger: 0.022, duration: 0.18, y: 6, scale: 0.99 });
        }
      } else if (cur.editorMode === 'build' && cur.buildPanel === 'catalog') {
        var sBanner = dockBody.querySelector('.allstage-sel-banner');
        if (sBanner) anim.animatePanelEnter(sBanner, { y: 6, scale: 0.98, duration: 0.18 });
      } else if (cur.editorMode === 'build' && cur.buildPanel === 'scene') {
        var selRow = dockBody.querySelector('.allstage-scene-item.is-selected');
        if (selRow) anim.animatePanelEnter(selRow, { y: 0, scale: 0.982, duration: 0.16 });
      } else if (cur.editorMode === 'decor' || cur.editorMode === 'motion') {
        var dmTarget = dockBody.querySelector('.allstage-inspector, .allstage-inspector-empty, .allstage-decor-row');
        if (dmTarget) anim.animatePanelEnter(dmTarget, { y: 6, scale: 0.985, duration: 0.2 });
      }
    }

    if (multiBarOpened && !didReflowContent) {
      var mBar2 = dockBody.querySelector('.allstage-multi-bar');
      if (mBar2) anim.animatePanelEnter(mBar2, { y: 8, scale: 0.98, duration: 0.2 });
    }
    if (cur.saveModOpen && (firstPaint || !prev.saveModOpen)) {
      var modForm = document.getElementById('as-save-mod-form');
      if (modForm) anim.animatePanelEnter(modForm, { y: 8, scale: 0.97, duration: 0.2 });
    }
    if (cur.saveLedOpen && (firstPaint || !prev.saveLedOpen)) {
      var ledForm = document.getElementById('as-save-led-form');
      if (ledForm) anim.animatePanelEnter(ledForm, { y: 8, scale: 0.97, duration: 0.2 });
    }
    if (cur.savePresetOpen && (firstPaint || !prev.savePresetOpen)) {
      var litForm = document.getElementById('as-save-lit-form');
      if (litForm) anim.animatePanelEnter(litForm, { y: 8, scale: 0.97, duration: 0.2 });
    }
  }

  function renderThumb(scene, esc) {
    if (scene && scene.thumbnail && scene.thumbnail.indexOf('data:image/') === 0) {
      return '<img src="' + esc(scene.thumbnail) + '" alt="' + esc(scene.name) + '" class="allstage-thumb-img" loading="lazy"/>';
    }
    return E3D().renderStaticThumbSvg(scene, esc);
  }

  function renderSceneCard(scene, bridge, state, esc) {
    var m = scene.metrics || D().computeStageMetrics(scene);
    var links = E().getTourLinksForStage(state, scene.id);
    var isRenaming = runtime.renamingId === scene.id;
    var hasTour = !!(state && state.activeTour);
    var collections = E().listCollections();
    return [
      '<article class="allstage-card">',
      '  <div class="allstage-card-thumb" data-action="as-open-scene" data-id="' + esc(scene.id) + '" role="button" tabindex="0">',
      renderThumb(scene, esc),
      '    <span class="allstage-card-ver">v' + (scene.version || 1) + '</span>',
      (scene.collection ? '    <span class="allstage-card-col">' + esc(scene.collection) + '</span>' : ''),
      (links.length > 0 ? '    <span class="allstage-card-linked">En tournée</span>' : ''),
      '    <button type="button" class="allstage-fav-btn ' + (scene.favorite ? 'is-fav' : '') + '" data-action="as-toggle-fav" data-id="' + esc(scene.id) + '" aria-label="Favori">' + (scene.favorite ? '★' : '☆') + '</button>',
      '  </div>',
      '  <div class="allstage-card-body">',
      (isRenaming ? [
        '    <form id="as-rename-form" data-id="' + esc(scene.id) + '" class="allstage-rename-row">',
        '      <input id="as-rename-inp" class="allstage-input" type="text" maxlength="64" value="' + esc(scene.name) + '" required />',
        '      <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">OK</button>',
        '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-cancel-rename">×</button>',
        '    </form>',
      ].join('') : [
        '    <div class="allstage-card-title-row">',
        '      <h4 class="allstage-card-title">' + esc(scene.name) + '</h4>',
        '      <span class="allstage-dim-tag">' + m.width + '×' + m.depth + 'm</span>',
        '    </div>',
      ].join('')),
      '    <div class="allstage-card-meta">',
      '      <span>' + m.elementCount + ' éléments</span>',
      '      <span>·</span>',
      '      <span>' + esc(fmtMoney(m.totalCost, bridge)) + '</span>',
      '      <span>·</span>',
      '      <span>' + fmtDate(scene.updatedAt) + '</span>',
      '    </div>',
      (collections.length > 0 ? [
        '    <select class="allstage-select allstage-col-select" data-scene-col="' + esc(scene.id) + '" aria-label="Collection">',
        '      <option value="">Sans collection</option>',
        collections.map(function (c) {
          return '<option value="' + esc(c) + '" ' + (scene.collection === c ? 'selected' : '') + '>' + esc(c) + '</option>';
        }).join(''),
        '    </select>',
      ].join('') : ''),
      '    <div class="allstage-card-actions">',
      '      <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-open-scene" data-id="' + esc(scene.id) + '">Ouvrir</button>',
      '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-start-rename" data-id="' + esc(scene.id) + '">Renommer</button>',
      '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-dup-scene" data-id="' + esc(scene.id) + '">Dupliquer</button>',
      (hasTour ? '      <button type="button" class="allstage-btn as-btn-emerald as-btn-sm" data-action="as-assign-active-tour" data-id="' + esc(scene.id) + '">Associer</button>' : ''),
      '      <button type="button" class="allstage-btn as-btn-danger as-btn-sm" data-action="as-ask-del" data-id="' + esc(scene.id) + '">Supprimer</button>',
      '    </div>',
      '  </div>',
      '</article>',
    ].join('');
  }

  function renderHome(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var scenes = E().listScenes();
    var modules = E().listModules();
    var collections = E().listCollections();
    var stats = E().getStats(state);
    var draft = E().loadDraft();
    var templates = D().STARTER_TEMPLATES;
    var prefs = E().loadPrefs();
    var returnTour = !!(ui && ui.stageReturnTourId);
    var activeTour = state && state.activeTour ? state.activeTour : null;
    var tourCfg = E().getTourStageConfig(activeTour);
    var tab = runtime.homeTab || 'overview';

    var filteredScenes = scenes.filter(function (s) {
      if (runtime.libFavOnly && !s.favorite) return false;
      if (runtime.libCollection && runtime.libCollection !== 'all' && (s.collection || '') !== runtime.libCollection) return false;
      var q = (runtime.libSearch || '').trim().toLowerCase();
      if (q && s.name.toLowerCase().indexOf(q) === -1) return false;
      return true;
    });

    var bodyHtml = '';
    if (tab === 'overview') {
      bodyHtml = [
        (draft ? [
          '<div class="allstage-banner-draft">',
          '  <div>',
          '    <div class="allstage-eyebrow">Brouillon détecté</div>',
          '    <div class="allstage-banner-title">Reprendre « ' + esc(draft.name) + ' »</div>',
          '  </div>',
          '  <div class="allstage-row-gap">',
          '    <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-resume-draft">Reprendre</button>',
          '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-discard-draft">Ignorer</button>',
          '  </div>',
          '</div>',
        ].join('') : ''),
        '<section class="allstage-kpi-grid">',
        '  <div class="allstage-kpi"><span class="allstage-kpi-val">' + stats.created + '</span><span class="allstage-kpi-lbl">Créées</span></div>',
        '  <div class="allstage-kpi"><span class="allstage-kpi-val">' + modules.length + '</span><span class="allstage-kpi-lbl">Modules</span></div>',
        '  <div class="allstage-kpi"><span class="allstage-kpi-val">' + stats.usedInTours + '</span><span class="allstage-kpi-lbl">En tournée</span></div>',
        '  <div class="allstage-kpi"><span class="allstage-kpi-val">' + stats.favorites + '</span><span class="allstage-kpi-lbl">Favoris</span></div>',
        '</section>',
        '<section class="allstage-section">',
        '  <div class="allstage-sec-head"><h3>Nouveau projet</h3></div>',
        '  <div class="allstage-quick-actions">',
        '    <button type="button" class="allstage-quick-tile" data-action="as-new-blank">',
        '      <span class="allstage-qt-icon">＋</span><strong>Scène vierge</strong><small>Construction libre</small>',
        '    </button>',
        '    <button type="button" class="allstage-quick-tile" data-action="as-home-tab" data-tab="templates">',
        '      <span class="allstage-qt-icon">◈</span><strong>Modèle de départ</strong><small>' + templates.length + ' bases pro</small>',
        '    </button>',
        '    <button type="button" class="allstage-quick-tile" data-action="as-home-tab" data-tab="modules">',
        '      <span class="allstage-qt-icon">⧉</span><strong>Modules réutilisables</strong><small>' + modules.length + ' bloc(s) sauvés</small>',
        '    </button>',
        '  </div>',
        '</section>',
        '<section class="allstage-section">',
        '  <div class="allstage-sec-head">',
        '    <h3>Projets récents</h3>',
        '    <button type="button" class="allstage-link-btn" data-action="as-home-tab" data-tab="library">Tout voir →</button>',
        '  </div>',
        '  <div class="allstage-grid">' + scenes.slice(0, 4).map(function (s) { return renderSceneCard(s, bridge, state, esc); }).join('') + '</div>',
        '</section>',
      ].join('');
    } else if (tab === 'library') {
      bodyHtml = [
        '<section class="allstage-section">',
        '  <div class="allstage-filter-bar">',
        '    <input id="as-lib-search" class="allstage-input" type="search" placeholder="Rechercher une scène..." value="' + esc(runtime.libSearch) + '" />',
        '    <button type="button" class="allstage-btn as-btn-sm ' + (runtime.libFavOnly ? 'as-btn-accent' : '') + '" data-action="as-lib-fav-filter">★ Favoris</button>',
        '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-toggle-new-col">＋ Coll.</button>',
        '  </div>',
        (runtime.newColOpen ? [
          '  <form id="as-new-col-form" class="allstage-rename-row">',
          '    <input id="as-new-col-inp" class="allstage-input" type="text" maxlength="32" placeholder="Nom de collection (ex: Tournée 2026)" required />',
          '    <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">Créer</button>',
          '  </form>',
        ].join('') : ''),
        (collections.length > 0 ? [
          '  <div class="allstage-chip-strip">',
          '    <button type="button" class="allstage-chip ' + (runtime.libCollection === 'all' ? 'active' : '') + '" data-action="as-lib-col" data-col="all">Toutes</button>',
          collections.map(function (c) {
            return '<button type="button" class="allstage-chip ' + (runtime.libCollection === c ? 'active' : '') + '" data-action="as-lib-col" data-col="' + esc(c) + '">' + esc(c) + '</button>';
          }).join(''),
          '  </div>',
        ].join('') : ''),
        filteredScenes.length === 0
          ? '<div class="allstage-empty">Aucune scène ne correspond à ce filtre.</div>'
          : '<div class="allstage-grid">' + filteredScenes.map(function (s) { return renderSceneCard(s, bridge, state, esc); }).join('') + '</div>',
        '</section>',
      ].join('');
    } else if (tab === 'modules') {
      bodyHtml = [
        '<section class="allstage-section">',
        '  <div class="allstage-sec-head"><h3>Bibliothèque de modules réutilisables</h3></div>',
        modules.length === 0
          ? '<div class="allstage-empty">Aucun module enregistré. Dans l’éditeur, sélectionne un ou plusieurs objets dans « Sur scène » puis appuie sur « Sauver module » pour réutiliser ton assemblage partout.</div>'
          : '<div class="allstage-grid">' + modules.map(function (mod) {
              var isRen = runtime.renamingModuleId === mod.id;
              return [
                '<article class="allstage-card">',
                '  <div class="allstage-card-body">',
                (isRen ? [
                  '    <form id="as-rename-mod-form" data-id="' + esc(mod.id) + '" class="allstage-rename-row">',
                  '      <input id="as-rename-mod-inp" class="allstage-input" type="text" maxlength="48" value="' + esc(mod.name) + '" required />',
                  '      <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">OK</button>',
                  '    </form>',
                ].join('') : '<h4 class="allstage-card-title">' + esc(mod.name) + '</h4>'),
                '    <div class="allstage-card-meta"><span>' + mod.count + ' élément(s)</span><span>·</span><span>' + esc(getCategoryMeta(mod.category).label) + '</span><span>·</span><span>' + fmtDate(mod.createdAt) + '</span></div>',
                '    <div class="allstage-card-actions">',
                '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-start-rename-mod" data-id="' + esc(mod.id) + '">Renommer</button>',
                '      <button type="button" class="allstage-btn as-btn-danger as-btn-sm" data-action="as-del-mod" data-id="' + esc(mod.id) + '">Supprimer</button>',
                '    </div>',
                '  </div>',
                '</article>',
              ].join('');
            }).join('') + '</div>',
        '</section>',
      ].join('');
    } else if (tab === 'templates') {
      bodyHtml = [
        '<section class="allstage-section">',
        '  <div class="allstage-sec-head"><h3>Modèles de départ (' + templates.length + ')</h3></div>',
        '  <div class="allstage-grid">',
        templates.map(function (tpl) {
          var previewEls = tpl.elements();
          var previewObj = { elements: previewEls, lighting: D().findLightingPreset(tpl.lightingPresetId) };
          var m = D().computeStageMetrics(previewObj);
          return [
            '<article class="allstage-card">',
            '  <div class="allstage-card-thumb" data-action="as-new-template" data-template="' + esc(tpl.id) + '" role="button" tabindex="0">',
            E3D().renderStaticThumbSvg(previewObj, esc),
            '    <span class="allstage-card-ver">' + esc(tpl.tag) + '</span>',
            '  </div>',
            '  <div class="allstage-card-body">',
            '    <div class="allstage-card-title-row">',
            '      <h4 class="allstage-card-title">' + esc(tpl.name) + '</h4>',
            '      <span class="allstage-dim-tag">' + m.width + '×' + m.depth + 'm</span>',
            '    </div>',
            '    <p class="allstage-card-desc">' + esc(tpl.desc) + '</p>',
            '    <div class="allstage-card-meta"><span>' + m.elementCount + ' éléments</span><span>·</span><span>' + esc(fmtMoney(m.totalCost, bridge)) + '</span><span>·</span><span>' + m.crewRequired + ' tech.</span></div>',
            '    <div class="allstage-card-actions">',
            '      <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-new-template" data-template="' + esc(tpl.id) + '">Utiliser ce modèle</button>',
            '    </div>',
            '  </div>',
            '</article>',
          ].join('');
        }).join(''),
        '  </div>',
        '</section>',
      ].join('');
    } else if (tab === 'tours') {
      var optsHtml = function (selectedId) {
        return '<option value="">— Aucune scène —</option>' + scenes.map(function (s) {
          return '<option value="' + esc(s.id) + '" ' + (selectedId === s.id ? 'selected' : '') + '>' + esc(s.name) + ' (' + (s.metrics ? s.metrics.width + '×' + s.metrics.depth + 'm' : '') + ')</option>';
        }).join('');
      };
      bodyHtml = [
        '<section class="allstage-section">',
        activeTour ? [
          '<div class="allstage-panel">',
          '  <div class="allstage-sec-head">',
          '    <div><div class="allstage-eyebrow">Tournée active</div><h3>' + esc(activeTour.name) + '</h3></div>',
          '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-return-allticket">Ouvrir All Ticket</button>',
          '  </div>',
          '  <div class="allstage-mode-row">',
          '    <button type="button" class="allstage-seg-btn ' + (tourCfg.mode !== 'category' ? 'active' : '') + '" data-action="as-tour-mode" data-mode="single">Scène unique</button>',
          '    <button type="button" class="allstage-seg-btn ' + (tourCfg.mode === 'category' ? 'active' : '') + '" data-action="as-tour-mode" data-mode="category">Par type de lieu</button>',
          '  </div>',
          (tourCfg.mode !== 'category' ? [
            '<div class="allstage-field">',
            '  <label class="allstage-label" for="as-tour-slot-default">Scène principale de la tournée</label>',
            '  <select id="as-tour-slot-default" class="allstage-select" data-slot="default">' + optsHtml(tourCfg.defaultStageId) + '</select>',
            '</div>',
          ].join('') : [
            '<div class="allstage-field"><label class="allstage-label" for="as-tour-slot-salle">Salles / Zéniths</label><select id="as-tour-slot-salle" class="allstage-select" data-slot="salle">' + optsHtml(tourCfg.byCategory.salle) + '</select></div>',
            '<div class="allstage-field"><label class="allstage-label" for="as-tour-slot-stade">Stades / Méga-Arènes</label><select id="as-tour-slot-stade" class="allstage-select" data-slot="stade">' + optsHtml(tourCfg.byCategory.stade) + '</select></div>',
            '<div class="allstage-field"><label class="allstage-label" for="as-tour-slot-festival">Festivals plein air</label><select id="as-tour-slot-festival" class="allstage-select" data-slot="festival">' + optsHtml(tourCfg.byCategory.festival) + '</select></div>',
          ].join('')),
          '</div>',
        ].join('') : '<div class="allstage-empty">Aucune tournée active dans All Ticket. Crée une tournée pour y associer tes scènes.</div>',
        '</section>',
      ].join('');
    } else if (tab === 'settings') {
      bodyHtml = [
        '<section class="allstage-section">',
        '  <div class="allstage-panel">',
        '    <h3>Paramètres de conception</h3>',
        '    <label class="allstage-toggle-row"><span>Sauvegarde automatique du brouillon</span><input type="checkbox" id="as-pref-autosave" ' + (prefs.autoSave ? 'checked' : '') + '/></label>',
        '    <label class="allstage-toggle-row"><span>Magnétisme grille (0,5 m)</span><input type="checkbox" id="as-pref-snap" ' + (prefs.snapGrid ? 'checked' : '') + '/></label>',
        '    <label class="allstage-toggle-row"><span>Afficher la grille au sol</span><input type="checkbox" id="as-pref-grid" ' + (prefs.showGrid ? 'checked' : '') + '/></label>',
        '    <label class="allstage-toggle-row"><span>Afficher les axes X/Y/Z</span><input type="checkbox" id="as-pref-axes" ' + (prefs.showAxes ? 'checked' : '') + '/></label>',
        '    <label class="allstage-toggle-row"><span>Mode 3D éco (mobile / Android)</span><input type="checkbox" id="as-pref-lowpower" ' + (prefs.lowPower3D ? 'checked' : '') + '/></label>',
        '  </div>',
        '</section>',
      ].join('');
    }

    return [
      '<div class="allstage-shell">',
      '  <header class="allstage-topbar">',
      '    <div class="allstage-brand">',
      '      <span class="allstage-logo-mark" aria-hidden="true">◆</span>',
      '      <div>',
      '        <div class="allstage-brand-title">ALL STAGE</div>',
      '        <div class="allstage-brand-sub">Production Studio 3D · v2.2</div>',
      '      </div>',
      '    </div>',
      '    <div class="allstage-row-gap">',
      (returnTour ? '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-return-allticket">← All Ticket</button>' : ''),
      '      <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-new-blank">＋ Nouveau</button>',
      '    </div>',
      '  </header>',
      '  <nav class="allstage-home-nav" aria-label="Navigation All Stage">',
      ['overview:Accueil', 'library:Mes scènes', 'modules:Modules', 'templates:Modèles', 'tours:Tournées', 'settings:Réglages'].map(function (entry) {
        var parts = entry.split(':');
        return '<button type="button" class="allstage-nav-tab ' + (tab === parts[0] ? 'active' : '') + '" data-action="as-home-tab" data-tab="' + parts[0] + '">' + parts[1] + '</button>';
      }).join(''),
      '  </nav>',
      '  <div class="allstage-home-body">' + bodyHtml + '</div>',
      renderDeleteConfirmModal(esc),
      '</div>',
    ].join('');
  }

  function renderDeleteConfirmModal(esc) {
    if (!runtime.pendingDeleteId) return '';
    var sc = E().getScene(runtime.pendingDeleteId);
    var links = runtime.pendingDeleteLinks || [];
    return [
      '<div class="allstage-modal-backdrop" role="dialog" aria-modal="true">',
      '  <div class="allstage-modal">',
      '    <h3>Supprimer cette scène ?</h3>',
      '    <p>' + (links.length > 0
        ? '« ' + esc(sc ? sc.name : '') + ' » est liée à ' + links.length + ' tournée(s) (' + esc(links.map(function (l) { return l.tourName; }).join(', ')) + '). Les données historiques de tournée resteront préservées.'
        : '« ' + esc(sc ? sc.name : '') + ' » sera retirée de ta bibliothèque locale.') + '</p>',
      '    <div class="allstage-row-gap" style="justify-content:flex-end;margin-top:12px">',
      '      <button type="button" class="allstage-btn as-btn-sm" data-action="as-cancel-del">Annuler</button>',
      '      <button type="button" class="allstage-btn as-btn-danger as-btn-sm" data-action="as-confirm-del">Supprimer</button>',
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderBlueprintSvg(sc, view, esc) {
    var els = sc && Array.isArray(sc.elements) ? sc.elements.filter(function (el) { return !el.hidden; }) : [];
    var isTop = view !== 'side';
    var vw = 360, vh = 240, pad = 28;
    var minX = -16, maxX = 16, minY = isTop ? -12 : 0, maxY = isTop ? 14 : 13;
    for (var i = 0; i < els.length; i++) {
      var e = els[i];
      var ew = Number(e.w) || 2;
      var eh = isTop ? (Number(e.d) || 2) : (Number(e.h) || 1);
      var ex = Number(e.x) || 0;
      var ey = isTop ? (Number(e.z) || 0) : (Number(e.y) || 0);
      if (ex - ew * 0.5 < minX) minX = ex - ew * 0.5;
      if (ex + ew * 0.5 > maxX) maxX = ex + ew * 0.5;
      if (ey - eh * 0.5 < minY) minY = ey - eh * 0.5;
      if (ey + eh * 0.5 > maxY) maxY = ey + eh * 0.5;
    }
    var spanX = Math.max(8, maxX - minX + 4);
    var spanY = Math.max(6, maxY - minY + 3);
    var scale = Math.min((vw - pad * 2) / spanX, (vh - pad * 2) / spanY);
    var cx = (minX + maxX) * 0.5;
    var cy = (minY + maxY) * 0.5;
    var mapX = function (x) { return vw * 0.5 + (x - cx) * scale; };
    var mapY = function (y) { return isTop ? (vh * 0.5 + (y - cy) * scale) : (vh * 0.5 - (y - cy) * scale); };

    var gridLines = [];
    for (var gx = Math.floor(minX / 4) * 4; gx <= Math.ceil(maxX / 4) * 4; gx += 4) {
      var sx = mapX(gx);
      gridLines.push('<line x1="' + sx.toFixed(1) + '" y1="' + pad + '" x2="' + sx.toFixed(1) + '" y2="' + (vh - pad) + '" stroke="rgba(56,189,248,0.12)" stroke-width="0.7"/>');
    }
    for (var gy = Math.floor(minY / 4) * 4; gy <= Math.ceil(maxY / 4) * 4; gy += 4) {
      var sy = mapY(gy);
      gridLines.push('<line x1="' + pad + '" y1="' + sy.toFixed(1) + '" x2="' + (vw - pad) + '" y2="' + sy.toFixed(1) + '" stroke="rgba(56,189,248,0.12)" stroke-width="0.7"/>');
    }

    var shapes = els.map(function (el) {
      var cat = getElementCategory(el);
      var col = cat === 'screen' ? '#22d3ee' : (cat === 'equipment' ? '#fbbf24' : (cat === 'decor' ? '#c084fc' : '#60a5fa'));
      var rw = Math.max(4, (Number(el.w) || 2) * scale);
      var rh = Math.max(3, (isTop ? (Number(el.d) || 2) : (Number(el.h) || 1)) * scale);
      var rx = mapX(Number(el.x) || 0) - rw * 0.5;
      var ry = mapY(isTop ? (Number(el.z) || 0) : (Number(el.y) || 0)) - rh * 0.5;
      var lbl = rw > 34 ? '<text x="' + (rx + rw * 0.5).toFixed(1) + '" y="' + (ry + rh * 0.5 + 3).toFixed(1) + '" fill="#f8fafc" font-size="6.5" text-anchor="middle">' + esc(el.name.slice(0, 12)) + '</text>' : '';
      return '<rect x="' + rx.toFixed(1) + '" y="' + ry.toFixed(1) + '" width="' + rw.toFixed(1) + '" height="' + rh.toFixed(1) + '" rx="1.5" fill="' + col + '" fill-opacity="0.22" stroke="' + col + '" stroke-width="1"/>' + lbl;
    }).join('');

    var m = (sc && sc.metrics) || D().computeStageMetrics(sc);
    return '<svg class="allstage-blueprint-svg" viewBox="0 0 ' + vw + ' ' + vh + '" width="100%" role="img" aria-label="Plan technique ' + (isTop ? 'vue de dessus' : 'élévation latérale') + '">' +
      '<rect width="' + vw + '" height="' + vh + '" fill="#050b16" rx="8"/>' +
      gridLines.join('') +
      '<line x1="' + mapX(0).toFixed(1) + '" y1="' + pad + '" x2="' + mapX(0).toFixed(1) + '" y2="' + (vh - pad) + '" stroke="rgba(248,250,252,0.22)" stroke-dasharray="3 3" stroke-width="0.9"/>' +
      '<line x1="' + pad + '" y1="' + mapY(0).toFixed(1) + '" x2="' + (vw - pad) + '" y2="' + mapY(0).toFixed(1) + '" stroke="rgba(248,250,252,0.22)" stroke-dasharray="3 3" stroke-width="0.9"/>' +
      shapes +
      '<text x="' + (vw * 0.5) + '" y="16" fill="#38bdf8" font-size="9" font-weight="700" text-anchor="middle">' + (isTop ? 'VUE DE DESSUS (X / Z)' : 'ÉLÉVATION FACE (X / Y)') + ' — ' + m.width + 'm × ' + (isTop ? m.depth : m.height) + 'm</text>' +
      '<text x="' + (vw * 0.5) + '" y="' + (vh - 8) + '" fill="#94a3b8" font-size="8" text-anchor="middle">' + m.elementCount + ' éléments · ' + m.surfaceArea + ' m² · Grille 4m</text>' +
    '</svg>';
  }

  function renderMultiActionBar(esc) {
    var selIds = getActiveSelectionIds();
    var hasClip = Array.isArray(runtime.clipboard) && runtime.clipboard.length > 0;
    if (selIds.length === 0 && !hasClip) return '';
    return [
      '<div class="allstage-multi-bar">',
      '  <div class="allstage-multi-bar-head"><span>' + selIds.length + ' sélectionné(s)</span>',
      (selIds.length > 0 ? '    <button type="button" class="allstage-link-btn" data-action="as-deselect-el">Vider</button>' : ''),
      '  </div>',
      '  <div class="allstage-chip-strip">',
      (selIds.length >= 2 ? '    <button type="button" class="allstage-chip" data-action="as-group-sel">Grouper</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip" data-action="as-ungroup-sel">Dégrouper</button>' : ''),
      (selIds.length >= 2 ? '    <button type="button" class="allstage-chip" data-action="as-align-sel" data-axis="x">Aligner X</button>' : ''),
      (selIds.length >= 2 ? '    <button type="button" class="allstage-chip" data-action="as-align-sel" data-axis="z">Aligner Z</button>' : ''),
      (selIds.length >= 3 ? '    <button type="button" class="allstage-chip" data-action="as-dist-sel" data-axis="x">Distrib. X</button>' : ''),
      (selIds.length >= 3 ? '    <button type="button" class="allstage-chip" data-action="as-dist-sel" data-axis="z">Distrib. Z</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip" data-action="as-copy-sel">Copier</button>' : ''),
      (hasClip ? '    <button type="button" class="allstage-chip active" data-action="as-paste-sel">Coller (' + runtime.clipboard.length + ')</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip" data-action="as-dup-multi" data-count="2">×2</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip" data-action="as-dup-multi" data-count="3">×3</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip" data-action="as-hide-sel">Masquer/Aff.</button>' : ''),
      (selIds.length >= 1 ? '    <button type="button" class="allstage-chip as-chip-add" data-action="as-toggle-save-mod">＋ Module</button>' : ''),
      '  </div>',
      (runtime.saveModuleOpen && selIds.length >= 1 ? [
        '  <form id="as-save-mod-form" class="allstage-rename-row">',
        '    <input id="as-mod-name" class="allstage-input" type="text" maxlength="48" placeholder="Nom du module réutilisable" required />',
        '    <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">Sauver</button>',
        '  </form>',
      ].join('') : ''),
      '</div>',
    ].join('');
  }

  function renderInspector(el, esc, activeCat, bridge) {
    var prefs = E().loadPrefs();
    var manipBar = [
      '<div class="allstage-manip-bar">',
      ['camera:Caméra', 'move:Déplacer', 'rotate:Pivoter', 'scale:Taille'].map(function (entry) {
        var p = entry.split(':');
        return '<button type="button" class="allstage-chip ' + (runtime.manipMode === p[0] ? 'active' : '') + '" data-action="as-manip-mode" data-manip="' + p[0] + '">' + p[1] + '</button>';
      }).join(''),
      '  <button type="button" class="allstage-chip ' + (prefs.snapGrid ? 'active' : '') + '" data-action="as-toggle-snap">Grille</button>',
      '</div>',
    ].join('');

    if (!el) {
      return [
        manipBar,
        '<div class="allstage-inspector-empty" data-inspector-state="empty">',
        '  <strong>Aucun objet sélectionné</strong>',
        '  <span>Sélectionne un élément directement dans la scène 3D ou depuis l’onglet « Sur scène » pour afficher et régler ses propriétés.</span>',
        '  <div class="allstage-empty-actions">',
        '    <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-build-panel" data-panel="scene">Voir Sur scène</button>',
        '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-build-panel" data-panel="catalog">Ouvrir Catalogue</button>',
        '  </div>',
        '</div>',
      ].join('');
    }
    var spec = D().getCatalogItem(el.type);
    var cat = spec.category || 'structure';
    var meta = getCategoryMeta(cat);
    var tid = esc(el.id);
    var lockedAttr = el.locked ? 'disabled' : '';
    var numControl = function (label, field, val, step, min, max) {
      return [
        '<div class="allstage-nudge">',
        '  <span class="allstage-nudge-lbl">' + label + '</span>',
        '  <div class="allstage-nudge-row">',
        '    <button type="button" class="allstage-mini-btn" ' + lockedAttr + ' data-action="as-nudge" data-target-id="' + tid + '" data-field="' + field + '" data-delta="' + (-step) + '" aria-label="Diminuer ' + label + '">−</button>',
        '    <input type="number" class="allstage-num-inp" data-el-field="' + field + '" data-target-id="' + tid + '" step="' + step + '" min="' + min + '" max="' + max + '" value="' + val + '" ' + lockedAttr + ' aria-label="' + label + '" />',
        '    <button type="button" class="allstage-mini-btn" ' + lockedAttr + ' data-action="as-nudge" data-target-id="' + tid + '" data-field="' + field + '" data-delta="' + step + '" aria-label="Augmenter ' + label + '">+</button>',
        '  </div>',
        '</div>',
      ].join('');
    };

    var specialPropsHtml = '';
    if (cat === 'screen') {
      var onLed = el.lightEnabled !== false;
      var ledComps = E().listLedCompositions();
      specialPropsHtml = [
        '<div class="allstage-prop-section">',
        '  <div class="allstage-prop-section-title">Écran LED Pro</div>',
        '  <div class="allstage-prop-row">',
        '    <button type="button" class="allstage-mini-toggle ' + (onLed ? 'is-on' : '') + '" data-action="as-light-toggle" data-target-id="' + tid + '" data-id="' + tid + '">' + (onLed ? 'ALLUMÉ' : 'ÉTEINT') + '</button>',
        '    <select id="as-led-res" data-target-id="' + tid + '" class="allstage-select" style="flex:1" aria-label="Résolution LED">',
        D().LED_RESOLUTIONS.map(function (r) {
          return '<option value="' + esc(r.id) + '" ' + ((el.ledResolution || 'uhd4k') === r.id ? 'selected' : '') + '>' + esc(r.label) + ' (' + r.pitch + ')</option>';
        }).join(''),
        '    </select>',
        '  </div>',
        '  <label class="allstage-slider-row"><span>Luminosité (<b id="as-led-br-val">' + Math.round((el.ledBrightness || 1) * 100) + '%</b>)</span><input id="as-led-br" data-target-id="' + tid + '" type="range" min="0.2" max="2.0" step="0.1" value="' + (el.ledBrightness || 1) + '"/></label>',
        '  <div class="allstage-decor-row">',
        '    <input id="as-led-text" data-target-id="' + tid + '" type="text" maxlength="28" class="allstage-input" placeholder="Texte personnalisé LED" value="' + esc(el.ledCustomText || '') + '" />',
        '    <input id="as-led-col-a" data-target-id="' + tid + '" type="color" class="allstage-color-inp" title="Couleur A" value="' + esc(el.ledColorA || '#38bdf8') + '" />',
        '    <input id="as-led-col-b" data-target-id="' + tid + '" type="color" class="allstage-color-inp" title="Couleur B" value="' + esc(el.ledColorB || '#8b5cf6') + '" />',
        '  </div>',
        '  <div class="allstage-chip-strip">',
        D().LED_CONTENT_PRESETS.map(function (lp) {
          return '<button type="button" class="allstage-chip ' + (el.ledPreset === lp.id ? 'active' : '') + '" data-action="as-led-preset" data-target-id="' + tid + '" data-preset="' + esc(lp.id) + '">' + esc(lp.label) + '</button>';
        }).join(''),
        '    <button type="button" class="allstage-chip as-chip-add" data-action="as-toggle-save-led">＋ Sauver compo</button>',
        '  </div>',
        (runtime.saveLedCompOpen ? [
          '  <form id="as-save-led-form" data-target-id="' + tid + '" class="allstage-rename-row">',
          '    <input id="as-led-comp-name" class="allstage-input" type="text" maxlength="36" placeholder="Nom de la composition LED" required />',
          '    <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">OK</button>',
          '  </form>',
        ].join('') : ''),
        (ledComps.length > 0 ? [
          '  <div class="allstage-chip-strip">',
          ledComps.map(function (c) {
            return '<button type="button" class="allstage-chip" data-action="as-apply-led-comp" data-target-id="' + tid + '" data-id="' + esc(c.id) + '">' + esc(c.name) + '</button>' +
              '<button type="button" class="allstage-btn as-btn-xs as-btn-danger" data-action="as-del-led-comp" data-id="' + esc(c.id) + '" aria-label="Supprimer composition">×</button>';
          }).join(''),
          '  </div>',
        ].join('') : ''),
        '</div>',
      ].join('');
    } else if (spec.isLight) {
      var onLit = el.lightEnabled !== false;
      specialPropsHtml = [
        '<div class="allstage-prop-section">',
        '  <div class="allstage-prop-section-title">Éclairage Pro</div>',
        '  <div class="allstage-prop-row">',
        '    <button type="button" class="allstage-mini-toggle ' + (onLit ? 'is-on' : '') + '" data-action="as-light-toggle" data-target-id="' + tid + '" data-id="' + tid + '">' + (onLit ? 'ALLUMÉ' : 'ÉTEINT') + '</button>',
        '    <span class="allstage-prop-hint">État du projecteur / effet</span>',
        '  </div>',
        '  <label class="allstage-slider-row"><span>Intensité (' + Number(el.lightIntensity || 1.4).toFixed(1) + ')</span><input type="range" data-light-int="' + tid + '" min="0.2" max="2.6" step="0.1" value="' + (el.lightIntensity || 1.4) + '" ' + lockedAttr + '/></label>',
        '  <div class="allstage-nudge-grid">',
        '    <label class="allstage-slider-row"><span>Portée (' + Number(el.lightRange || 10) + 'm)</span><input type="range" data-light-range="' + tid + '" min="2" max="26" step="1" value="' + (el.lightRange || 10) + '" ' + lockedAttr + '/></label>',
        '    <label class="allstage-slider-row"><span>Angle (' + Number(el.lightAngle || 28) + '°)</span><input type="range" data-light-angle="' + tid + '" min="6" max="75" step="2" value="' + (el.lightAngle || 28) + '" ' + lockedAttr + '/></label>',
        '  </div>',
        '</div>',
      ].join('');
    }

    var layerOptions = D().DEFAULT_LAYERS.map(function (ly) {
      return '<option value="' + esc(ly.id) + '" ' + ((el.layer || D().defaultLayerForCategory(cat, spec)) === ly.id ? 'selected' : '') + '>' + esc(ly.label) + '</option>';
    }).join('');

    var appearanceHtml = [
      '<div class="allstage-prop-section">',
      '  <div class="allstage-prop-section-title">Matériau, calque & couleur</div>',
      '  <div class="allstage-decor-row">',
      '    <select id="as-el-mat" data-target-id="' + tid + '" class="allstage-select" aria-label="Matériau" ' + lockedAttr + '>' + D().MATERIALS.map(function (mt) {
        return '<option value="' + esc(mt.id) + '" ' + (el.material === mt.id ? 'selected' : '') + '>' + esc(mt.label) + '</option>';
      }).join('') + '</select>',
      '    <input id="as-el-color" data-target-id="' + tid + '" type="color" class="allstage-color-inp" value="' + esc(el.color || '#38bdf8') + '" aria-label="Couleur" ' + lockedAttr + '/>',
      '  </div>',
      '  <div class="allstage-decor-row">',
      '    <select id="as-el-layer" data-target-id="' + tid + '" class="allstage-select" aria-label="Calque">' + layerOptions + '</select>',
      (el.groupId ? '    <button type="button" class="allstage-btn as-btn-xs" data-action="as-select-group" data-group="' + esc(el.groupId) + '">Sélect. groupe</button>' : ''),
      '  </div>',
      '  <label class="allstage-slider-row"><span>Opacité (<b id="as-el-opacity-val">' + Math.round((el.opacity || 1) * 100) + '%</b>)</span><input id="as-el-opacity" data-target-id="' + tid + '" type="range" min="0.2" max="1" step="0.05" value="' + (el.opacity || 1) + '" ' + lockedAttr + '/></label>',
      '</div>',
    ].join('');

    return [
      manipBar,
      '<div class="allstage-inspector is-cat-' + esc(cat) + '" data-selected-id="' + tid + '" data-selected-cat="' + esc(cat) + '">',
      '  <div class="allstage-inspector-head">',
      '    <div class="allstage-insp-thumb is-' + esc(cat) + '">' + getCategoryIconSvg(cat, el.color, spec.shape) + '</div>',
      '    <div class="allstage-insp-title-block">',
      '      <span class="allstage-cat-badge is-' + esc(cat) + '">' + esc(meta.badge) + (el.groupId ? ' · GRP' : '') + '</span>',
      '      <strong class="allstage-insp-name">' + esc(el.name) + '</strong>',
      '    </div>',
      '    <button type="button" class="allstage-btn as-btn-xs" data-action="as-deselect-el" aria-label="Désélectionner">×</button>',
      '  </div>',
      '  <div class="allstage-insp-actions">',
      '    <button type="button" class="allstage-btn as-btn-sm ' + (el.locked ? 'as-btn-accent' : '') + '" data-action="as-el-lock" data-target-id="' + tid + '">' + (el.locked ? '🔒 Verrouillé' : '🔓 Verrouiller') + '</button>',
      '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-el-hide" data-target-id="' + tid + '">' + (el.hidden ? '👁 Afficher' : '🚫 Masquer') + '</button>',
      '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-el-dup" data-target-id="' + tid + '">Dupliquer</button>',
      '    <button type="button" class="allstage-btn as-btn-sm" data-action="as-copy-sel">Copier</button>',
      '    <button type="button" class="allstage-btn as-btn-sm" ' + lockedAttr + ' data-action="as-el-reset" data-target-id="' + tid + '">Réinitialiser</button>',
      '    <button type="button" class="allstage-btn as-btn-danger as-btn-sm" ' + lockedAttr + ' data-action="as-el-del" data-target-id="' + tid + '">Supprimer</button>',
      '  </div>',
      specialPropsHtml,
      appearanceHtml,
      '  <div class="allstage-prop-section">',
      '    <div class="allstage-prop-section-title">Position (m)</div>',
      '    <div class="allstage-nudge-grid">',
      numControl('Pos X', 'x', el.x, 0.5, -35, 35),
      numControl('Pos Y', 'y', el.y, 0.5, 0, 22),
      numControl('Pos Z', 'z', el.z, 0.5, -35, 35),
      '    </div>',
      '  </div>',
      '  <div class="allstage-prop-section">',
      '    <div class="allstage-prop-section-title">Rotation (degrés)</div>',
      '    <div class="allstage-nudge-grid">',
      numControl('Rot X°', 'rx', el.rx, 15, -180, 180),
      numControl('Rot Y°', 'ry', el.ry, 15, -180, 180),
      numControl('Rot Z°', 'rz', el.rz, 15, -180, 180),
      '    </div>',
      '  </div>',
      '  <div class="allstage-prop-section">',
      '    <div class="allstage-prop-section-title">Dimensions (m)</div>',
      '    <div class="allstage-nudge-grid">',
      numControl('Larg.', 'w', el.w, 0.5, 0.3, 42),
      numControl('Haut.', 'h', el.h, 0.5, 0.2, 24),
      numControl('Prof.', 'd', el.d, 0.5, 0.2, 34),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderDockBody(bridge, state, ui) {
    var sc = runtime.scene;
    if (!sc) return '';
    var esc = bridge.escapeHtml;
    var mode = runtime.editorMode;
    var sel = getSelectedElement();
    var m = sc.metrics || D().computeStageMetrics(sc);

    if (mode === 'build') {
      var panel = runtime.buildPanel || 'catalog';
      var cat = runtime.catalogCat || 'structure';
      var allEls = Array.isArray(sc.elements) ? sc.elements : [];
      var counts = countElementsByCat(sc);

      if (panel === 'catalog') {
        var mods = E().listModules();
        var catTabList = [
          ['structure', 'Structures', counts.structure || 0],
          ['screen', 'Écrans LED', counts.screen || 0],
          ['equipment', 'Équipements', counts.equipment || 0],
          ['decor', 'Décor', counts.decor || 0],
          ['modules', 'Modules', mods.length],
        ];
        var contentHtml = '';
        if (cat === 'modules') {
          contentHtml = mods.length === 0
            ? '<div class="allstage-inspector-empty"><strong>Aucun module enregistré</strong><span>Sélectionne un ou plusieurs objets dans « Sur scène » puis appuie sur « ＋ Module » pour sauvegarder un bloc réutilisable.</span></div>'
            : '<div class="allstage-catalog-grid">' + mods.map(function (mod) {
                return [
                  '<article class="allstage-cat-card is-cat-decor">',
                  '  <div class="allstage-cat-card-top">',
                  '    <div class="allstage-cat-card-icon is-decor">' + getCategoryIconSvg(mod.category, '#c084fc', 'box') + '</div>',
                  '    <div class="allstage-cat-card-meta"><span class="allstage-cat-card-dims">' + mod.count + ' obj.</span><span class="allstage-cat-card-cost">Module</span></div>',
                  '  </div>',
                  '  <div class="allstage-cat-card-name">' + esc(mod.name) + '</div>',
                  '  <button type="button" class="allstage-cat-add-btn" data-action="as-insert-mod" data-id="' + esc(mod.id) + '">＋ Insérer</button>',
                  '</article>',
                ].join('');
              }).join('') + '</div>';
        } else {
          var catalogItems = D().ELEMENT_CATALOG.filter(function (it) { return it.category === cat; });
          contentHtml = '<div class="allstage-catalog-grid" aria-label="Catalogue ' + esc(getCategoryMeta(cat).label) + '">' + catalogItems.map(function (it) {
            return [
              '<article class="allstage-cat-card is-cat-' + esc(it.category) + '">',
              '  <div class="allstage-cat-card-top">',
              '    <div class="allstage-cat-card-icon is-' + esc(it.category) + '">' + getCategoryIconSvg(it.category, it.color, it.shape) + '</div>',
              '    <div class="allstage-cat-card-meta">',
              '      <span class="allstage-cat-card-dims">' + it.w + '×' + it.h + '×' + it.d + 'm</span>',
              '      <span class="allstage-cat-card-cost">' + esc(fmtMoney(it.buildCost, bridge)) + '</span>',
              '    </div>',
              '  </div>',
              '  <div class="allstage-cat-card-name">' + esc(it.label) + '</div>',
              '  <button type="button" class="allstage-cat-add-btn" data-action="as-add-el" data-type="' + esc(it.type) + '">＋ Ajouter</button>',
              '</article>',
            ].join('');
          }).join('') + '</div>';
        }
        return [
          '<div class="allstage-panel-wrap" data-build-panel="catalog">',
          '  <div class="allstage-cat-tabs" role="tablist" aria-label="Catégories">',
          catTabList.map(function (entry) {
            return '<button type="button" role="tab" aria-selected="' + (cat === entry[0] ? 'true' : 'false') + '" class="allstage-seg-btn ' + (cat === entry[0] ? 'active' : '') + '" data-action="as-cat-tab" data-cat="' + entry[0] + '">' + entry[1] + ' <span class="allstage-tab-count">' + entry[2] + '</span></button>';
          }).join(''),
          '  </div>',
          (sel ? [
            '  <div class="allstage-sel-banner is-cat-' + esc(getElementCategory(sel)) + '">',
            '    <span class="allstage-sel-banner-txt">Sélectionné : <strong>' + esc(sel.name) + '</strong></span>',
            '    <button type="button" class="allstage-btn as-btn-xs as-btn-accent" data-action="as-open-props" data-id="' + esc(sel.id) + '">Propriétés →</button>',
            '  </div>',
          ].join('') : ''),
          contentHtml,
          '</div>',
        ].join('');
      }

      if (panel === 'scene') {
        var filter = runtime.sceneFilter || 'all';
        var selIds = getActiveSelectionIds();
        var shownEls = allEls.filter(function (el) {
          return filter === 'all' ? true : getElementCategory(el) === filter;
        });
        var lVis = sc.layerVisibility || { architecture: true, screens: true, lighting: true, decor: true };
        return [
          '<div class="allstage-panel-wrap" data-build-panel="scene">',
          '  <div class="allstage-sub-label">Calques visibles</div>',
          '  <div class="allstage-chip-strip">',
          D().DEFAULT_LAYERS.map(function (ly) {
            var vis = lVis[ly.id] !== false;
            return '<button type="button" class="allstage-chip ' + (vis ? 'active' : '') + '" data-action="as-toggle-layer" data-layer="' + esc(ly.id) + '">' + (vis ? '👁 ' : '🚫 ') + esc(ly.label) + ' (' + ((m.layerCounts && m.layerCounts[ly.id]) || 0) + ')</button>';
          }).join(''),
          '  </div>',
          '  <div class="allstage-cat-tabs" role="tablist" aria-label="Filtrer objets sur scène">',
          [['all', 'Tous'], ['structure', 'Structures'], ['screen', 'Écrans LED'], ['equipment', 'Équipements'], ['decor', 'Décor']].map(function (pair) {
            return '<button type="button" role="tab" aria-selected="' + (filter === pair[0] ? 'true' : 'false') + '" class="allstage-seg-btn ' + (filter === pair[0] ? 'active' : '') + '" data-action="as-scene-filter" data-filter="' + pair[0] + '">' + pair[1] + ' <span class="allstage-tab-count">' + (counts[pair[0]] || 0) + '</span></button>';
          }).join(''),
          '  </div>',
          '  <div class="allstage-sel-tools">',
          '    <button type="button" class="allstage-chip ' + (runtime.multiSelectMode ? 'active' : '') + '" data-action="as-toggle-multiselect">Multi-sél.</button>',
          '    <button type="button" class="allstage-chip" data-action="as-select-all">Tout (' + shownEls.length + ')</button>',
          '    <button type="button" class="allstage-chip" data-action="as-select-cat-shown">Catégorie</button>',
          '    <button type="button" class="allstage-chip" data-action="as-deselect-el">Aucun</button>',
          '  </div>',
          renderMultiActionBar(esc),
          shownEls.length === 0
            ? '<div class="allstage-inspector-empty"><strong>Aucun objet dans cette catégorie</strong><span>Ouvre le Catalogue pour ajouter des éléments à ta scène.</span><div class="allstage-empty-actions"><button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-build-panel" data-panel="catalog">Ouvrir Catalogue</button></div></div>'
            : '<div class="allstage-scene-list" aria-label="Objets installés sur scène">' + shownEls.map(function (el) {
                var eCat = getElementCategory(el);
                var eMeta = getCategoryMeta(eCat);
                var eSpec = D().getCatalogItem(el.type);
                var isSel = selIds.indexOf(el.id) >= 0;
                return [
                  '<div class="allstage-scene-item is-cat-' + esc(eCat) + (isSel ? ' is-selected' : '') + (el.hidden ? ' is-hidden-item' : '') + '" data-el-row="' + esc(el.id) + '">',
                  (runtime.multiSelectMode ? '  <input type="checkbox" class="allstage-sel-chk" data-action="as-select-el" data-id="' + esc(el.id) + '" ' + (isSel ? 'checked' : '') + ' aria-label="Sélectionner ' + esc(el.name) + '"/>' : ''),
                  '  <button type="button" class="allstage-scene-item-main" data-action="as-select-el" data-id="' + esc(el.id) + '" aria-pressed="' + (isSel ? 'true' : 'false') + '">',
                  '    <div class="allstage-scene-item-icon is-' + esc(eCat) + '">' + getCategoryIconSvg(eCat, el.color || eSpec.color, eSpec.shape) + '</div>',
                  '    <div class="allstage-scene-item-info">',
                  '      <div class="allstage-scene-item-name">' + esc(el.name) + (el.locked ? ' 🔒' : '') + (el.groupId ? ' <span class="allstage-grp-tag">GRP</span>' : '') + '</div>',
                  '      <div class="allstage-scene-item-sub">',
                  '        <span class="allstage-cat-badge is-' + esc(eCat) + '">' + esc(eMeta.badge) + '</span>',
                  '        <span>' + el.w + '×' + el.h + '×' + el.d + 'm · X' + el.x + ' Z' + el.z + '</span>',
                  '      </div>',
                  '    </div>',
                  '  </button>',
                  '  <button type="button" class="allstage-btn as-btn-xs" data-action="as-el-hide" data-target-id="' + esc(el.id) + '" aria-label="Visibilité">' + (el.hidden ? '🚫' : '👁') + '</button>',
                  '  <button type="button" class="allstage-btn as-btn-xs ' + (isSel ? 'as-btn-accent' : '') + ' allstage-scene-item-act" data-action="as-open-props" data-id="' + esc(el.id) + '" aria-label="Propriétés de ' + esc(el.name) + '">→</button>',
                  '</div>',
                ].join('');
              }).join('') + '</div>',
          '</div>',
        ].join('');
      }

      return [
        '<div class="allstage-panel-wrap" data-build-panel="props">',
        renderInspector(sel, esc, cat, bridge),
        '</div>',
      ].join('');
    }

    if (mode === 'decor') {
      var mats = D().MATERIALS;
      var palettes = D().PALETTES;
      var decorItems = D().ELEMENT_CATALOG.filter(function (it) { return it.category === 'decor'; });
      var selCat = sel ? getElementCategory(sel) : '';
      var selMeta = sel ? getCategoryMeta(selCat) : null;
      var tid = sel ? esc(sel.id) : '';
      return [
        '<div class="allstage-sub-label">Studio Décoration — Ajout rapide</div>',
        '<div class="allstage-chip-strip">',
        decorItems.map(function (it) {
          return '<button type="button" class="allstage-chip" data-action="as-add-el" data-type="' + esc(it.type) + '">＋ ' + esc(it.label) + '</button>';
        }).join(''),
        '</div>',
        '<div class="allstage-sub-label">Palettes globales</div>',
        '<div class="allstage-swatch-strip">',
        palettes.map(function (pal) {
          return '<button type="button" class="allstage-palette-btn ' + (sc.paletteId === pal.id ? 'active' : '') + '" data-action="as-apply-palette" data-id="' + pal.id + '">' +
            '<span style="background:' + pal.primary + '"></span><span style="background:' + pal.accent + '"></span>' +
            '<b>' + esc(pal.label) + '</b>' +
          '</button>';
        }).join(''),
        '</div>',
        sel ? [
          '<div class="allstage-sub-label"><span class="allstage-cat-badge is-' + esc(selCat) + '">' + esc(selMeta.badge) + '</span> ' + esc(sel.name) + '</div>',
          '<div class="allstage-decor-row">',
          '  <select id="as-el-mat" data-target-id="' + tid + '" class="allstage-select">' + mats.map(function (mt) { return '<option value="' + mt.id + '" ' + (sel.material === mt.id ? 'selected' : '') + '>' + esc(mt.label) + '</option>'; }).join('') + '</select>',
          '  <input id="as-el-color" data-target-id="' + tid + '" type="color" class="allstage-color-inp" value="' + esc(sel.color || '#38bdf8') + '" aria-label="Couleur élément"/>',
          '</div>',
          '<label class="allstage-slider-row"><span>Opacité (<b id="as-el-opacity-val">' + Math.round((sel.opacity || 1) * 100) + '%</b>)</span><input id="as-el-opacity" data-target-id="' + tid + '" type="range" min="0.2" max="1" step="0.05" value="' + (sel.opacity || 1) + '"/></label>',
        ].join('') : '<div class="allstage-inspector-empty"><strong>Aucun objet sélectionné</strong><span>Ajoute une sculpture / décor ci-dessus ou sélectionne un élément en 3D pour personnaliser son matériau et sa couleur.</span></div>',
      ].join('');
    }

    if (mode === 'lighting') {
      var presets = E().listLightingPresets();
      var lightCatalog = D().ELEMENT_CATALOG.filter(function (it) { return it.isLight || it.type === 'fog_machine'; });
      var lights = (sc.elements || []).filter(function (el) { return D().getCatalogItem(el.type).isLight; });
      var lit = sc.lighting || {};
      return [
        '<div class="allstage-sub-label">Ajouter un équipement lumière / FX</div>',
        '<div class="allstage-chip-strip">',
        lightCatalog.map(function (it) {
          return '<button type="button" class="allstage-chip" data-action="as-add-el" data-type="' + esc(it.type) + '">＋ ' + esc(it.label) + '</button>';
        }).join(''),
        '</div>',
        '<div class="allstage-sub-label">Ambiances lumineuses</div>',
        '<div class="allstage-chip-strip">',
        presets.map(function (p) {
          return '<button type="button" class="allstage-chip ' + (sc.lightingPresetId === p.id ? 'active' : '') + '" data-action="as-lit-preset" data-id="' + esc(p.id) + '">' + esc(p.name) + '</button>' +
            (p.custom ? '<button type="button" class="allstage-btn as-btn-xs as-btn-danger" data-action="as-del-lit-preset" data-id="' + esc(p.id) + '" aria-label="Supprimer preset">×</button>' : '');
        }).join(''),
        '  <button type="button" class="allstage-chip as-chip-add" data-action="as-toggle-save-lit">＋ Sauver</button>',
        '</div>',
        (runtime.savePresetOpen ? [
          '<form id="as-save-lit-form" class="allstage-rename-row">',
          '  <input id="as-lit-name" class="allstage-input" type="text" maxlength="32" placeholder="Nom du preset lumière" required />',
          '  <button type="submit" class="allstage-btn as-btn-accent as-btn-sm">Enregistrer</button>',
          '</form>',
        ].join('') : ''),
        '<div class="allstage-nudge-grid">',
        '  <label class="allstage-slider-row"><span>Exposition (' + Number(lit.exposure || 1.08).toFixed(2) + ')</span><input id="as-lit-exp" type="range" min="0.7" max="1.5" step="0.05" value="' + (lit.exposure || 1.08) + '"/></label>',
        '  <label class="allstage-slider-row"><span>Brouillard (' + Math.round((lit.fogDensity || 0.018) * 1000) + ')</span><input id="as-lit-fog" type="range" min="0.004" max="0.045" step="0.002" value="' + (lit.fogDensity || 0.018) + '"/></label>',
        '</div>',
        '<div class="allstage-sub-label">Projecteurs & faisceaux (' + lights.length + ')</div>',
        lights.length === 0
          ? '<div class="allstage-hint">Ajoute des projecteurs ou lasers ci-dessus.</div>'
          : '<div class="allstage-light-list">' + lights.slice(0, 18).map(function (l) {
            var on = l.lightEnabled !== false;
            return '<div class="allstage-light-row">' +
              '<button type="button" class="allstage-mini-toggle ' + (on ? 'is-on' : '') + '" data-action="as-light-toggle" data-id="' + esc(l.id) + '">' + (on ? 'ON' : 'OFF') + '</button>' +
              '<span class="allstage-light-name" data-action="as-select-el" data-id="' + esc(l.id) + '">' + esc(l.name) + ' <small>(' + (l.lightRange || 10) + 'm·' + (l.lightAngle || 28) + '°)</small></span>' +
              '<input type="color" class="allstage-color-mini" data-light-color="' + esc(l.id) + '" value="' + esc(l.color || '#38bdf8') + '" />' +
              '<input type="range" class="allstage-range-mini" data-light-int="' + esc(l.id) + '" min="0.3" max="2.6" step="0.1" value="' + (l.lightIntensity || 1.4) + '" />' +
            '</div>';
          }).join('') + '</div>',
      ].join('');
    }

    if (mode === 'motion') {
      var animatedEls = (sc.elements || []).filter(function (e) { return e.motion && e.motion.enabled !== false; });
      var mot = sel && sel.motion ? sel.motion : { enabled: false, type: 'rotate_y', amount: 180, duration: 8, delay: 0, easing: 'easeInOut' };
      return [
        '<div class="allstage-motion-timeline">',
        '  <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-motion-play">' + (runtime.motionPlaying ? '⏸ Pause' : '▶ Lire') + '</button>',
        '  <button type="button" class="allstage-btn as-btn-sm" data-action="as-motion-stop">■ Stop</button>',
        '  <input id="as-motion-scrub" type="range" min="0" max="20" step="0.1" value="' + runtime.motionTime.toFixed(1) + '" style="flex:1" aria-label="Curseur timeline"/>',
        '  <span id="as-motion-time-lbl" class="allstage-dim-tag">' + runtime.motionTime.toFixed(1) + 's</span>',
        '</div>',
        sel ? [
          '<div class="allstage-inspector">',
          '  <div class="allstage-sec-head">',
          '    <strong>Animation : ' + esc(sel.name) + '</strong>',
          '    <button type="button" class="allstage-mini-toggle ' + (mot.enabled ? 'is-on' : '') + '" data-action="as-motion-toggle" data-target-id="' + esc(sel.id) + '">' + (mot.enabled ? 'ACTIF' : 'INACTIF') + '</button>',
          '  </div>',
          '  <div class="allstage-decor-row">',
          '    <select id="as-mot-type" data-target-id="' + esc(sel.id) + '" class="allstage-select">',
          D().MOTION_TYPES.map(function (mt) {
            return '<option value="' + esc(mt.id) + '" ' + (mot.type === mt.id ? 'selected' : '') + '>' + esc(mt.label) + '</option>';
          }).join(''),
          '    </select>',
          '    <select id="as-mot-ease" data-target-id="' + esc(sel.id) + '" class="allstage-select">',
          D().EASING_TYPES.map(function (ea) {
            return '<option value="' + esc(ea.id) + '" ' + (mot.easing === ea.id ? 'selected' : '') + '>' + esc(ea.label) + '</option>';
          }).join(''),
          '    </select>',
          '  </div>',
          '  <div class="allstage-nudge-grid">',
          '    <label class="allstage-slider-row"><span>Amplitude (' + Number(mot.amount || 0) + ')</span><input id="as-mot-amount" data-target-id="' + esc(sel.id) + '" type="number" step="1" min="-360" max="360" class="allstage-num-inp" value="' + Number(mot.amount || 0) + '"/></label>',
          '    <label class="allstage-slider-row"><span>Durée s (' + Number(mot.duration || 6) + ')</span><input id="as-mot-dur" data-target-id="' + esc(sel.id) + '" type="number" step="1" min="1" max="30" class="allstage-num-inp" value="' + Number(mot.duration || 6) + '"/></label>',
          '    <label class="allstage-slider-row"><span>Délai s (' + Number(mot.delay || 0) + ')</span><input id="as-mot-delay" data-target-id="' + esc(sel.id) + '" type="number" step="0.5" min="0" max="15" class="allstage-num-inp" value="' + Number(mot.delay || 0) + '"/></label>',
          '  </div>',
          '</div>',
        ].join('') : '<div class="allstage-inspector-empty"><strong>Aucun objet sélectionné</strong><span>Sélectionne un élément en 3D ou dans « Sur scène » pour lui ajouter une animation scénique.</span></div>',
        '<div class="allstage-sub-label">Objets animés (' + animatedEls.length + ')</div>',
        animatedEls.length === 0
          ? '<div class="allstage-hint">Aucune animation active sur cette scène.</div>'
          : '<div class="allstage-light-list">' + animatedEls.map(function (ae) {
              return '<div class="allstage-light-row">' +
                '<span class="allstage-light-name" data-action="as-select-el" data-id="' + esc(ae.id) + '">' + esc(ae.name) + ' · <small>' + esc(ae.motion.type) + ' (' + ae.motion.duration + 's)</small></span>' +
                '<button type="button" class="allstage-mini-toggle is-on" data-action="as-motion-toggle" data-target-id="' + esc(ae.id) + '">ON</button>' +
              '</div>';
            }).join('') + '</div>',
      ].join('');
    }

    if (mode === 'blueprint') {
      var elsAll = Array.isArray(sc.elements) ? sc.elements : [];
      return [
        '<div class="allstage-mode-row">',
        '  <button type="button" class="allstage-seg-btn ' + (runtime.blueprintView !== 'side' ? 'active' : '') + '" data-action="as-bp-view" data-view="top">Vue de dessus (XZ)</button>',
        '  <button type="button" class="allstage-seg-btn ' + (runtime.blueprintView === 'side' ? 'active' : '') + '" data-action="as-bp-view" data-view="side">Élévation face (XY)</button>',
        '</div>',
        renderBlueprintSvg(sc, runtime.blueprintView, esc),
        '<div class="allstage-tech-grid">',
        '  <div class="allstage-tech-cell"><span>Emprise</span><strong>' + m.width + ' × ' + m.depth + 'm</strong></div>',
        '  <div class="allstage-tech-cell"><span>Hauteur max</span><strong>' + m.height + ' m</strong></div>',
        '  <div class="allstage-tech-cell"><span>Surface plateau</span><strong>' + m.surfaceArea + ' m²</strong></div>',
        '</div>',
        '<div class="allstage-sub-label">Nomenclature technique (' + elsAll.length + ')</div>',
        '<div class="allstage-bp-table">',
        elsAll.map(function (el) {
          return '<div class="allstage-bp-row"><span>' + esc(el.name) + (el.hidden ? ' (masqué)' : '') + '</span><span>' + el.w + '×' + el.h + '×' + el.d + 'm</span><span>X' + el.x + ' Y' + el.y + ' Z' + el.z + '</span></div>';
        }).join(''),
        '</div>',
      ].join('');
    }

    if (mode === 'tech') {
      var venueChecks = [
        { label: 'Club 1 500', cap: 1500 },
        { label: 'Salle 6 000', cap: 6000 },
        { label: 'Zénith 15 000', cap: 15000 },
        { label: 'Stade 55 000', venueName: 'Stade National', capacity: 55000 },
        { label: 'Festival', venueName: 'Mainstage Festival', capacity: 80000 },
      ];
      var activeTour = state && state.activeTour ? state.activeTour : null;
      return [
        '<div class="allstage-tech-grid">',
        '  <div class="allstage-tech-cell"><span>Dimensions</span><strong>' + m.width + ' × ' + m.depth + ' × ' + m.height + ' m</strong></div>',
        '  <div class="allstage-tech-cell"><span>Surface</span><strong>' + m.surfaceArea + ' m²</strong></div>',
        '  <div class="allstage-tech-cell"><span>Complexité</span><strong>' + m.complexityScore + '/100 · ' + esc(m.complexityLabel) + '</strong></div>',
        '  <div class="allstage-tech-cell"><span>Équipe / Montage</span><strong>' + m.crewRequired + ' tech. · ' + (m.installHours || 0) + 'h</strong></div>',
        '  <div class="allstage-tech-cell"><span>Poids estimé</span><strong>' + (m.estimatedWeightTons || 0) + ' t</strong></div>',
        '  <div class="allstage-tech-cell"><span>Bonus show</span><strong>+' + m.qualityBonus + ' qualité</strong></div>',
        '  <div class="allstage-tech-cell"><span>Struct / LED</span><strong>' + m.structuresCount + ' / ' + m.screensCount + '</strong></div>',
        '  <div class="allstage-tech-cell"><span>Équip. / Décor</span><strong>' + m.equipmentCount + ' / ' + (m.decorCount || 0) + '</strong></div>',
        '  <div class="allstage-tech-cell"><span>Anim. / Groupes</span><strong>' + (m.motionCount || 0) + ' / ' + (m.groupsCount || 0) + '</strong></div>',
        '</div>',
        '<div class="allstage-hint">Structure requise : <strong>' + esc(m.structureNeeds || 'Standard') + '</strong> · Coût / show : <strong>' + esc(fmtMoney(m.costPerShow, bridge)) + '</strong></div>',
        '<div class="allstage-cost-list">',
        '  <div><span>Fabrication</span><strong>' + esc(fmtMoney(m.constructionCost, bridge)) + '</strong></div>',
        '  <div><span>Transport</span><strong>' + esc(fmtMoney(m.transportCost, bridge)) + '</strong></div>',
        '  <div><span>Installation</span><strong>' + esc(fmtMoney(m.installCost, bridge)) + '</strong></div>',
        '  <div><span>Démontage</span><strong>' + esc(fmtMoney(m.teardownCost, bridge)) + '</strong></div>',
        '  <div class="is-total"><span>Total production</span><strong>' + esc(fmtMoney(m.totalCost, bridge)) + '</strong></div>',
        '</div>',
        '<div class="allstage-sub-label">Compatibilité par type de lieu</div>',
        '<div class="allstage-compat-list">',
        venueChecks.map(function (vc) {
          var res = D().checkVenueCompatibility(m, vc.venueName ? vc : vc.cap);
          return '<div class="allstage-compat-row is-' + res.level + '"><span>' + esc(vc.label) + '</span><strong>' + (res.ok ? 'Compatible ✓' : esc(res.issues[0])) + '</strong></div>';
        }).join(''),
        '</div>',
        (activeTour ? [
          '<div class="allstage-row-gap" style="margin-top:8px">',
          '  <button type="button" class="allstage-btn as-btn-emerald as-btn-sm" style="flex:1" data-action="as-save-and-assign">Associer à « ' + esc(activeTour.name) + ' »</button>',
          ((ui && ui.stageReturnTourId) ? '  <button type="button" class="allstage-btn as-btn-accent as-btn-sm" data-action="as-return-allticket">Retour All Ticket</button>' : ''),
          '</div>',
        ].join('') : ''),
      ].join('');
    }

    return '';
  }

  function renderEditor(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var sc = runtime.scene;
    if (!sc) {
      runtime.view = 'home';
      return renderHome(bridge, state, ui);
    }
    var m = sc.metrics || D().computeStageMetrics(sc);
    var isPreview = runtime.editorMode === 'preview';
    var canUndo = runtime.history && runtime.history.canUndo();
    var canRedo = runtime.history && runtime.history.canRedo();
    var returnTour = !!(ui && ui.stageReturnTourId);
    var camViews = [
      'perspective:Pano', 'front:Face', 'back:Arrière', 'side:Côté',
      'top:Dessus', 'immersive:Immersif', 'audience:Public', 'stage:Scène',
    ];

    return [
      '<div class="allstage-editor ' + (runtime.fullscreen ? 'is-fullscreen' : '') + ' ' + (isPreview ? 'is-preview' : '') + ' ' + (runtime.dockCollapsed ? 'is-dock-collapsed' : '') + '">',
      (!isPreview ? [
        '  <header class="allstage-ed-topbar" data-zone="topbar">',
        '    <button type="button" class="allstage-btn as-btn-xs allstage-ed-back" data-action="as-back-home" aria-label="Retour bibliothèque">←</button>',
        '    <div class="allstage-ed-title-wrap">',
        '      <input id="as-ed-name-inp" class="allstage-ed-name" type="text" maxlength="64" value="' + esc(sc.name) + '" aria-label="Nom de la scène"/>',
        '      <span id="allstage-editor-meta" class="allstage-ed-meta">' + m.elementCount + ' obj · ' + m.width + '×' + m.depth + 'm' + (runtime.dirty ? ' · •' : '') + '</span>',
        '    </div>',
        '    <div class="allstage-ed-actions">',
        '      <button type="button" id="allstage-ed-undo" class="allstage-btn as-btn-xs" ' + (canUndo ? '' : 'disabled') + ' data-action="as-undo" title="Annuler" aria-label="Annuler">↶</button>',
        '      <button type="button" id="allstage-ed-redo" class="allstage-btn as-btn-xs" ' + (canRedo ? '' : 'disabled') + ' data-action="as-redo" title="Rétablir" aria-label="Rétablir">↷</button>',
        '      <button type="button" class="allstage-btn as-btn-accent as-btn-xs" data-action="as-save-scene">Sauver</button>',
        (returnTour ? '      <button type="button" class="allstage-btn as-btn-emerald as-btn-xs" data-action="as-save-and-return">All Ticket</button>' : ''),
        '    </div>',
        '  </header>',
      ].join('') : ''),
      '  <div class="allstage-editor-stage" data-zone="viewport">',
      '    <div id="allstage-viewport-mount" class="allstage-viewport"></div>',
      (!isPreview ? [
        '    <div class="allstage-cam-bar" aria-label="Angles de caméra">',
        camViews.map(function (v) {
          var p = v.split(':');
          return '<button type="button" class="allstage-cam-btn" data-action="as-cam" data-cam="' + p[0] + '">' + p[1] + '</button>';
        }).join(''),
        '      <button type="button" class="allstage-cam-btn" data-action="as-cam-focus">Centrer</button>',
        '      <button type="button" class="allstage-cam-btn" data-action="as-toggle-fs">' + (runtime.fullscreen ? 'Réduire' : 'Plein écran') + '</button>',
        '    </div>',
      ].join('') : (runtime.previewHideUi ? [
        '    <button type="button" class="allstage-show-ui-fab" data-action="as-preview-toggle-ui">Afficher UI</button>',
      ].join('') : [
        '    <div class="allstage-showroom-bar">',
        '      <div class="allstage-chip-strip">',
        D().SHOWROOM_ENVIRONMENTS.map(function (env) {
          return '<button type="button" class="allstage-cam-btn ' + (runtime.showroomEnv === env.id ? 'is-active' : '') + '" data-action="as-showroom-env" data-env="' + esc(env.id) + '">' + esc(env.label) + '</button>';
        }).join(''),
        '      </div>',
        '      <div class="allstage-chip-strip">',
        camViews.map(function (v) {
          var p = v.split(':');
          return '<button type="button" class="allstage-cam-btn" data-action="as-cam" data-cam="' + p[0] + '">' + p[1] + '</button>';
        }).join(''),
        '      </div>',
        '      <div class="allstage-row-gap">',
        '        <button type="button" class="allstage-btn as-btn-accent as-btn-xs" data-action="as-motion-play">' + (runtime.motionPlaying ? '⏸ Pause' : '▶ Anim.') + '</button>',
        '        <button type="button" class="allstage-btn as-btn-xs" data-action="as-preview-toggle-ui">Masquer UI</button>',
        '        <button type="button" class="allstage-btn as-btn-xs" data-action="as-ed-mode" data-mode="build">Quitter</button>',
        '      </div>',
        '    </div>',
      ].join(''))),
      '  </div>',
      (!isPreview && !runtime.fullscreen ? [
        '  <nav class="allstage-nav-bar" data-zone="navigation" aria-label="Modes All Stage">',
        '    <div class="allstage-mode-tabs">',
        ['build:Construire', 'decor:Décor', 'lighting:Lumières', 'motion:Mouvement', 'blueprint:Plans', 'preview:Aperçu', 'tech:Technique'].map(function (md) {
          var p = md.split(':');
          return '<button type="button" class="allstage-mode-tab ' + (runtime.editorMode === p[0] ? 'active' : '') + '" data-action="as-ed-mode" data-mode="' + p[0] + '">' + p[1] + '</button>';
        }).join(''),
        '    </div>',
        '    <button type="button" class="allstage-collapse-btn" data-action="as-toggle-dock" aria-label="' + (runtime.dockCollapsed ? 'Afficher les panneaux' : 'Replier vers la vue 3D') + '">' + (runtime.dockCollapsed ? '▲' : '▼') + '</button>',
        '  </nav>',
        (!runtime.dockCollapsed ? [
          '  <section class="allstage-dock" data-zone="workspace">',
          (runtime.editorMode === 'build' ? '<div id="allstage-build-subtabs" class="allstage-subtabs" role="tablist" aria-label="Panneaux de construction">' + renderBuildSubtabs(esc) + '</div>' : ''),
          '    <div id="allstage-dock-body" class="allstage-dock-body">' + renderDockBody(bridge, state, ui) + '</div>',
          '  </section>',
        ].join('') : ''),
      ].join('') : ''),
      '</div>',
    ].join('');
  }

  function render(sub, bridge, state, ui) {
    runtime._lastState = state;
    runtime._lastUi = ui;
    runtime.artistLabel = (state && state.artist && state.artist.stageName) || 'ALL STARZ';

    if (ui && ui.stageOpenRequest) {
      var req = ui.stageOpenRequest;
      ui.stageOpenRequest = null;
      if (req.kind === 'new_for_tour') {
        var newSc = E().createBlank(req.suggestedName || 'Scène de tournée');
        openSceneInEditor(newSc, state, { mode: 'build' });
      } else if (req.kind === 'open_scene' && req.sceneId) {
        var found = E().getScene(req.sceneId);
        if (found) openSceneInEditor(found, state, { mode: 'build' });
      } else if (req.kind === 'pick_library') {
        runtime.view = 'home';
        runtime.homeTab = 'library';
      }
    }

    var html = runtime.view === 'editor' ? renderEditor(bridge, state, ui) : renderHome(bridge, state, ui);
    if (typeof requestAnimationFrame === 'function') {
      requestAnimationFrame(function () {
        if (runtime.view === 'editor') ensureMountedEditor(bridge);
        else destroyEditor();
        syncStageMotion();
      });
    } else if (runtime.view !== 'editor') {
      destroyEditor();
    }
    return html;
  }

  function saveCurrentScene(bridge, opts) {
    if (!runtime.scene) return null;
    runtime.scene.showroomEnv = runtime.showroomEnv || runtime.scene.showroomEnv || 'arena';
    var thumb = '';
    if (runtime.editorInstance && typeof runtime.editorInstance.captureThumbnail === 'function') {
      thumb = runtime.editorInstance.captureThumbnail();
    }
    var saved = E().saveScene(runtime.scene, {
      bumpVersion: true,
      thumbnail: thumb || runtime.scene.thumbnail,
      note: (opts && opts.note) || 'Sauvegarde All Stage',
    });
    if (saved) {
      runtime.scene = clone(saved);
      runtime.dirty = false;
      if (bridge && typeof bridge.showToast === 'function' && (!opts || !opts.silent)) {
        bridge.showToast('Scène « ' + saved.name + ' » enregistrée (v' + saved.version + ').', 'ok');
      }
    }
    return saved;
  }

  function returnToAllTicket(bridge, ui) {
    destroyEditor();
    ui.activeApp = 'tours';
    ui.allTicketAppMode = 'organizer';
    ui.at31ActiveTab = 'stage';
    ui.at31Step = 2;
    ui.stageReturnTourId = '';
    ui.justNavigated = true;
    bridge.renderApp();
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action || action.indexOf('as-') !== 0) return false;
    runtime._lastState = state;
    runtime._lastUi = ui;

    if (action === 'as-home-tab') { runtime.homeTab = target.getAttribute('data-tab') || 'overview'; bridge.renderApp(); return true; }
    if (action === 'as-new-blank') { openSceneInEditor(E().createBlank('Nouvelle scène'), state, { mode: 'build' }); bridge.renderApp(); return true; }
    if (action === 'as-new-template') {
      var fromTpl = E().createFromTemplate(target.getAttribute('data-template') || 'arena_mainstream');
      openSceneInEditor(fromTpl, state, { mode: 'build' });
      bridge.showToast('Modèle « ' + fromTpl.name + ' » créé.', 'ok');
      bridge.renderApp();
      return true;
    }
    if (action === 'as-open-scene') {
      var sc = E().getScene(target.getAttribute('data-id'));
      if (sc) { openSceneInEditor(sc, state, { mode: 'build' }); bridge.renderApp(); }
      return true;
    }
    if (action === 'as-resume-draft') {
      var dr = E().loadDraft();
      if (dr) { openSceneInEditor(dr, state, { isDraft: true, mode: 'build' }); bridge.showToast('Brouillon restauré.', 'ok'); bridge.renderApp(); }
      return true;
    }
    if (action === 'as-discard-draft') { E().clearDraft(); bridge.renderApp(); return true; }
    if (action === 'as-toggle-fav') { E().toggleFavorite(target.getAttribute('data-id')); bridge.renderApp(); return true; }
    if (action === 'as-dup-scene') {
      var dup = E().duplicateScene(target.getAttribute('data-id'));
      if (dup) bridge.showToast('Scène dupliquée : ' + dup.name, 'ok');
      bridge.renderApp();
      return true;
    }
    if (action === 'as-start-rename') { runtime.renamingId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'as-cancel-rename') { runtime.renamingId = null; bridge.renderApp(); return true; }
    if (action === 'as-start-rename-mod') { runtime.renamingModuleId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'as-del-mod') {
      if (E().deleteModule(target.getAttribute('data-id'))) bridge.showToast('Module supprimé.', 'ok');
      bridge.renderApp();
      return true;
    }
    if (action === 'as-toggle-new-col') { runtime.newColOpen = !runtime.newColOpen; bridge.renderApp(); return true; }
    if (action === 'as-lib-col') { runtime.libCollection = target.getAttribute('data-col') || 'all'; bridge.renderApp(); return true; }
    if (action === 'as-ask-del') {
      var delId = target.getAttribute('data-id');
      runtime.pendingDeleteId = delId;
      runtime.pendingDeleteLinks = E().getTourLinksForStage(state, delId);
      bridge.renderApp();
      return true;
    }
    if (action === 'as-cancel-del') { runtime.pendingDeleteId = null; runtime.pendingDeleteLinks = []; bridge.renderApp(); return true; }
    if (action === 'as-confirm-del') {
      if (runtime.pendingDeleteId) {
        var res = E().deleteScene(runtime.pendingDeleteId, state, true);
        runtime.pendingDeleteId = null; runtime.pendingDeleteLinks = [];
        bridge.showToast(res.preservedHistory ? 'Scène supprimée (historique de tournée conservé).' : 'Scène supprimée.', 'ok');
        if (typeof bridge.commit === 'function') bridge.commit(false); else bridge.renderApp();
      }
      return true;
    }
    if (action === 'as-assign-active-tour' && state && state.activeTour) {
      var aRes = E().assignStageToTour(state, state.activeTour, 'default', target.getAttribute('data-id'));
      bridge.showToast(aRes.msg, aRes.ok ? 'ok' : 'error');
      if (typeof bridge.commit === 'function') bridge.commit(false); else bridge.renderApp();
      return true;
    }
    if (action === 'as-tour-mode' && state && state.activeTour) {
      E().setTourStageMode(state.activeTour, target.getAttribute('data-mode'));
      if (typeof bridge.commit === 'function') bridge.commit(false); else bridge.renderApp();
      return true;
    }
    if (action === 'as-lib-fav-filter') { runtime.libFavOnly = !runtime.libFavOnly; bridge.renderApp(); return true; }
    if (action === 'as-return-allticket') { returnToAllTicket(bridge, ui); return true; }
    if (action === 'as-back-home') {
      if (runtime.dirty && runtime.scene) saveCurrentScene(bridge, { silent: true });
      destroyEditor();
      runtime.view = 'home';
      runtime.fullscreen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'as-ed-mode') {
      runtime.editorMode = target.getAttribute('data-mode') || 'build';
      runtime.dockCollapsed = false;
      runtime.previewHideUi = false;
      syncEditorViewport(true);
      bridge.renderApp();
      if (runtime.editorInstance) setTimeout(function () { runtime.editorInstance.resize(); }, 60);
      return true;
    }
    if (action === 'as-build-panel') {
      var nextPanel = target.getAttribute('data-panel') || 'catalog';
      runtime.buildPanel = (nextPanel === 'scene' || nextPanel === 'props') ? nextPanel : 'catalog';
      runtime.dockCollapsed = false;
      refreshDockOrRender(bridge, true);
      return true;
    }
    if (action === 'as-scene-filter') {
      var nf = target.getAttribute('data-filter') || 'all';
      runtime.sceneFilter = ['structure', 'screen', 'equipment', 'decor'].indexOf(nf) >= 0 ? nf : 'all';
      refreshDockOrRender(bridge, true);
      return true;
    }
    if (action === 'as-open-props') {
      var pidOpen = target.getAttribute('data-id');
      if (pidOpen) setSelection([pidOpen], true);
      runtime.editorMode = 'build';
      runtime.buildPanel = 'props';
      runtime.dockCollapsed = false;
      refreshDockOrRender(bridge, true);
      return true;
    }
    if (action === 'as-toggle-dock') {
      runtime.dockCollapsed = !runtime.dockCollapsed;
      bridge.renderApp();
      if (runtime.editorInstance) setTimeout(function () { runtime.editorInstance.resize(); }, 60);
      return true;
    }
    if (action === 'as-toggle-fs') {
      runtime.fullscreen = !runtime.fullscreen;
      bridge.renderApp();
      if (runtime.editorInstance) setTimeout(function () { runtime.editorInstance.resize(); }, 60);
      return true;
    }
    if (action === 'as-cat-tab') { setCatalogCategory(target.getAttribute('data-cat') || 'structure'); refreshDockOrRender(bridge, true); return true; }
    if (action === 'as-cam') { if (runtime.editorInstance) runtime.editorInstance.setCameraPreset(target.getAttribute('data-cam')); return true; }
    if (action === 'as-cam-focus') { if (runtime.editorInstance) runtime.editorInstance.focusSelected(); return true; }
    if (action === 'as-showroom-env') {
      runtime.showroomEnv = target.getAttribute('data-env') || 'arena';
      if (runtime.scene) runtime.scene.showroomEnv = runtime.showroomEnv;
      syncEditorViewport(true);
      bridge.renderApp();
      return true;
    }
    if (action === 'as-preview-toggle-ui') { runtime.previewHideUi = !runtime.previewHideUi; bridge.renderApp(); return true; }
    if (action === 'as-bp-view') { runtime.blueprintView = target.getAttribute('data-view') === 'side' ? 'side' : 'top'; refreshDockOrRender(bridge, true); return true; }
    if (action === 'as-manip-mode') {
      runtime.manipMode = target.getAttribute('data-manip') || 'camera';
      syncEditorViewport(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-toggle-snap') {
      var p = E().loadPrefs();
      p.snapGrid = !p.snapGrid;
      E().savePrefs(p);
      syncEditorViewport(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-toggle-layer' && runtime.scene) {
      var ly = target.getAttribute('data-layer');
      if (!runtime.scene.layerVisibility) runtime.scene.layerVisibility = { architecture: true, screens: true, lighting: true, decor: true };
      runtime.scene.layerVisibility[ly] = runtime.scene.layerVisibility[ly] === false;
      commitSceneMutation(false);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-toggle-multiselect') { runtime.multiSelectMode = !runtime.multiSelectMode; refreshDockOrRender(bridge); return true; }
    if (action === 'as-select-all' && runtime.scene) {
      setSelection((runtime.scene.elements || []).map(function (e) { return e.id; }), false);
      runtime.multiSelectMode = true;
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-select-cat-shown' && runtime.scene) {
      var cf = runtime.sceneFilter === 'all' ? runtime.catalogCat : runtime.sceneFilter;
      var matched = (runtime.scene.elements || []).filter(function (e) { return getElementCategory(e) === cf; }).map(function (e) { return e.id; });
      setSelection(matched, false);
      runtime.multiSelectMode = matched.length > 1;
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-select-group' && runtime.scene) {
      var gid = target.getAttribute('data-group');
      var gIds = (runtime.scene.elements || []).filter(function (e) { return e.groupId === gid; }).map(function (e) { return e.id; });
      setSelection(gIds, false);
      runtime.multiSelectMode = gIds.length > 1;
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-group-sel' && runtime.scene) {
      var newG = E().groupElements(runtime.scene.elements, getActiveSelectionIds());
      if (newG) { commitSceneMutation(true); bridge.showToast('Objets groupés.', 'ok'); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-ungroup-sel' && runtime.scene) {
      var cntU = E().ungroupElements(runtime.scene.elements, getActiveSelectionIds());
      if (cntU > 0) { commitSceneMutation(true); bridge.showToast('Objets dégroupés.', 'ok'); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-align-sel' && runtime.scene) {
      var ax = target.getAttribute('data-axis') || 'x';
      var cntA = E().alignElements(runtime.scene.elements, getActiveSelectionIds(), ax, 'center');
      if (cntA > 0) { commitSceneMutation(true); bridge.showToast('Alignés sur ' + ax.toUpperCase() + '.', 'ok'); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-dist-sel' && runtime.scene) {
      var dax = target.getAttribute('data-axis') || 'x';
      var cntD = E().distributeElements(runtime.scene.elements, getActiveSelectionIds(), dax);
      if (cntD > 0) { commitSceneMutation(true); bridge.showToast('Distribués sur ' + dax.toUpperCase() + '.', 'ok'); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-copy-sel' && runtime.scene) {
      var idsC = getActiveSelectionIds();
      runtime.clipboard = (runtime.scene.elements || []).filter(function (e) { return idsC.indexOf(e.id) >= 0; }).map(clone);
      bridge.showToast(runtime.clipboard.length + ' objet(s) copié(s).', 'ok');
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-paste-sel' && runtime.scene && runtime.clipboard.length > 0) {
      var pasted = E().cloneElementsWithFreshIds(runtime.clipboard, { x: 2, y: 0, z: 0 });
      for (var pi = 0; pi < pasted.length; pi++) runtime.scene.elements.push(pasted[pi]);
      setSelection(pasted.map(function (e) { return e.id; }), false);
      commitSceneMutation(true);
      bridge.showToast(pasted.length + ' objet(s) collé(s).', 'ok');
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-dup-multi' && runtime.scene) {
      var countM = Number(target.getAttribute('data-count')) || 2;
      var addedM = E().duplicateElementsMultiple(runtime.scene.elements, getActiveSelectionIds(), countM - 1, 2.2, 0);
      if (addedM.length > 0) {
        setSelection(addedM.map(function (e) { return e.id; }), false);
        commitSceneMutation(true);
        bridge.showToast('+' + addedM.length + ' copie(s) ajoutée(s).', 'ok');
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (action === 'as-hide-sel' && runtime.scene) {
      E().toggleElementsHidden(runtime.scene.elements, getActiveSelectionIds());
      commitSceneMutation(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-el-hide' && runtime.scene) {
      var hidId = target.getAttribute('data-target-id') || runtime.selectedId;
      E().toggleElementsHidden(runtime.scene.elements, [hidId]);
      commitSceneMutation(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-toggle-save-mod') { runtime.saveModuleOpen = !runtime.saveModuleOpen; refreshDockOrRender(bridge); return true; }
    if (action === 'as-insert-mod' && runtime.scene) {
      var inserted = E().instantiateModule(target.getAttribute('data-id'), { x: 0, y: 0, z: 0 });
      if (inserted.length > 0) {
        for (var ii = 0; ii < inserted.length; ii++) runtime.scene.elements.push(inserted[ii]);
        setSelection(inserted.map(function (e) { return e.id; }), false);
        commitSceneMutation(true);
        bridge.showToast('Module inséré (' + inserted.length + ' obj.).', 'ok');
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (action === 'as-toggle-save-led') { runtime.saveLedCompOpen = !runtime.saveLedCompOpen; refreshDockOrRender(bridge); return true; }
    if (action === 'as-apply-led-comp') {
      var compId = target.getAttribute('data-id');
      var tEl = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      var comps = E().listLedCompositions();
      for (var ci = 0; ci < comps.length; ci++) {
        if (comps[ci].id === compId && tEl) {
          tEl.ledPreset = comps[ci].ledPreset;
          tEl.ledColorA = comps[ci].ledColorA;
          tEl.ledColorB = comps[ci].ledColorB;
          tEl.ledCustomText = comps[ci].ledCustomText;
          tEl.ledBrightness = comps[ci].ledBrightness;
          tEl.ledResolution = comps[ci].ledResolution;
          commitSceneMutation(true);
          refreshDockOrRender(bridge);
          break;
        }
      }
      return true;
    }
    if (action === 'as-del-led-comp') {
      E().deleteLedComposition(target.getAttribute('data-id'));
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-del-lit-preset') {
      E().deleteCustomLightingPreset(target.getAttribute('data-id'));
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-motion-play') {
      runtime.motionPlaying = !runtime.motionPlaying;
      syncEditorViewport(true);
      if (runtime.editorMode === 'preview') bridge.renderApp(); else refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-motion-stop') {
      runtime.motionPlaying = false;
      runtime.motionTime = 0;
      syncEditorViewport(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-motion-toggle' && runtime.scene) {
      var mEl = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (mEl) {
        if (!mEl.motion) {
          mEl.motion = { enabled: true, type: 'rotate_y', amount: 180, duration: 8, delay: 0, easing: 'easeInOut' };
        } else {
          mEl.motion.enabled = mEl.motion.enabled === false;
        }
        commitSceneMutation(true);
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (action === 'as-save-scene') { saveCurrentScene(bridge); refreshDockOrRender(bridge); return true; }
    if (action === 'as-save-and-assign' && state && state.activeTour) {
      var sv = saveCurrentScene(bridge, { silent: true });
      if (sv) {
        var ar = E().assignStageToTour(state, state.activeTour, 'default', sv.id);
        bridge.showToast(ar.msg, ar.ok ? 'ok' : 'error');
        if (typeof bridge.commit === 'function') bridge.commit(false);
      }
      return true;
    }
    if (action === 'as-save-and-return') {
      var sv2 = saveCurrentScene(bridge, { silent: true });
      if (sv2 && state && state.activeTour) {
        E().assignStageToTour(state, state.activeTour, 'default', sv2.id);
        bridge.showToast('Scène « ' + sv2.name + ' » liée à ta tournée !', 'ok');
      }
      returnToAllTicket(bridge, ui);
      return true;
    }
    if (action === 'as-undo') {
      var prev = runtime.history && runtime.history.undo();
      if (prev) {
        runtime.scene = prev;
        setSelection(getActiveSelectionIds(), false);
        runtime.dirty = true;
        syncEditorViewport(false);
        bridge.renderApp();
      }
      return true;
    }
    if (action === 'as-redo') {
      var next = runtime.history && runtime.history.redo();
      if (next) {
        runtime.scene = next;
        setSelection(getActiveSelectionIds(), false);
        runtime.dirty = true;
        syncEditorViewport(false);
        bridge.renderApp();
      }
      return true;
    }
    if (action === 'as-add-el' && runtime.scene) {
      var elType = target.getAttribute('data-type');
      var offset = ((runtime.scene.elements || []).length % 5) * 0.6;
      var newEl = D().makeElement(elType, { x: round1(offset - 1.2), z: round1(offset - 0.6) });
      runtime.scene.elements.push(newEl);
      runtime.catalogCat = getElementCategory(newEl);
      setSelection([newEl.id], false);
      commitSceneMutation(true);
      bridge.showToast(newEl.name + ' ajouté.', 'ok');
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-select-el') { setSelectedId(target.getAttribute('data-id') || null, !runtime.multiSelectMode); refreshDockOrRender(bridge); return true; }
    if (action === 'as-deselect-el') { setSelection([], false); refreshDockOrRender(bridge); return true; }
    if (action === 'as-nudge') {
      var targetIdN = target.getAttribute('data-target-id') || runtime.selectedId;
      var el = getElementById(targetIdN);
      if (!el || el.locked) return true;
      var field = target.getAttribute('data-field');
      var delta = Number(target.getAttribute('data-delta')) || 0;
      if (field === 'rx' || field === 'ry' || field === 'rz') el[field] = clamp(Math.round((Number(el[field]) || 0) + delta), -180, 180);
      else if (field === 'w' || field === 'h' || field === 'd') el[field] = round1(clamp((Number(el[field]) || 1) + delta, 0.25, 42));
      else if (field === 'x' || field === 'y' || field === 'z') el[field] = round1(clamp((Number(el[field]) || 0) + delta, field === 'y' ? 0 : -35, field === 'y' ? 22 : 35));
      commitSceneMutation(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-el-lock') {
      var elL = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (elL) { elL.locked = !elL.locked; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-el-dup' && runtime.scene) {
      var elD = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (elD) {
        var clones = E().cloneElementsWithFreshIds([elD], { x: 1.5, y: 0, z: 0 });
        if (clones[0]) {
          runtime.scene.elements.push(clones[0]);
          setSelection([clones[0].id], true);
          commitSceneMutation(true);
          refreshDockOrRender(bridge);
        }
      }
      return true;
    }
    if (action === 'as-el-reset') {
      var elR = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (elR && !elR.locked) {
        var def = D().getCatalogItem(elR.type);
        elR.x = 0; elR.z = 0; elR.y = def.isFloor ? def.h * 0.5 : (def.category === 'screen' ? 3.5 : def.category === 'decor' ? def.h * 0.5 : 1.2);
        elR.rx = 0; elR.ry = 0; elR.rz = 0;
        elR.w = def.w; elR.h = def.h; elR.d = def.d;
        commitSceneMutation(true);
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (action === 'as-el-del' && runtime.scene) {
      var elDel = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (elDel && !elDel.locked) {
        runtime.scene.elements = runtime.scene.elements.filter(function (x) { return x.id !== elDel.id; });
        setSelection([], false);
        commitSceneMutation(true);
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (action === 'as-apply-palette' && runtime.scene) {
      var pal = D().findPalette(target.getAttribute('data-id'));
      runtime.scene.paletteId = pal.id;
      runtime.scene.elements.forEach(function (it) {
        var spec = D().getCatalogItem(it.type);
        if (spec.isFloor) it.color = pal.primary;
        else if (spec.category === 'structure') it.color = pal.secondary;
        else if (spec.isLight) it.color = pal.light;
        else it.color = pal.accent;
      });
      if (runtime.scene.lighting) runtime.scene.lighting.accentColor = pal.accent;
      commitSceneMutation(true);
      refreshDockOrRender(bridge);
      return true;
    }
    if (action === 'as-led-preset') {
      var elS = getElementById(target.getAttribute('data-target-id') || runtime.selectedId);
      if (elS) { elS.ledPreset = target.getAttribute('data-preset') || 'aurora_pulse'; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (action === 'as-lit-preset' && runtime.scene) {
      var pid = target.getAttribute('data-id');
      var allPresets = E().listLightingPresets();
      for (var i = 0; i < allPresets.length; i++) {
        if (allPresets[i].id === pid) {
          runtime.scene.lightingPresetId = allPresets[i].id;
          runtime.scene.lighting = clone(allPresets[i]);
          commitSceneMutation(true);
          refreshDockOrRender(bridge);
          break;
        }
      }
      return true;
    }
    if (action === 'as-toggle-save-lit') { runtime.savePresetOpen = !runtime.savePresetOpen; refreshDockOrRender(bridge); return true; }
    if (action === 'as-light-toggle' && runtime.scene) {
      var lid = target.getAttribute('data-target-id') || target.getAttribute('data-id');
      var targetLight = getElementById(lid);
      if (targetLight) { targetLight.lightEnabled = targetLight.lightEnabled === false; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    if (!form) return false;
    if (form.id === 'as-rename-form') {
      var rid = form.getAttribute('data-id');
      var inp = document.getElementById('as-rename-inp');
      if (rid && inp && inp.value.trim()) { E().renameScene(rid, inp.value.trim()); runtime.renamingId = null; bridge.showToast('Scène renommée.', 'ok'); bridge.renderApp(); }
      return true;
    }
    if (form.id === 'as-rename-mod-form') {
      var rmid = form.getAttribute('data-id');
      var minp = document.getElementById('as-rename-mod-inp');
      if (rmid && minp && minp.value.trim()) { E().renameModule(rmid, minp.value.trim()); runtime.renamingModuleId = null; bridge.showToast('Module renommé.', 'ok'); bridge.renderApp(); }
      return true;
    }
    if (form.id === 'as-new-col-form') {
      var cInp = document.getElementById('as-new-col-inp');
      if (cInp && cInp.value.trim()) { E().addCollection(cInp.value.trim()); runtime.newColOpen = false; bridge.showToast('Collection créée.', 'ok'); bridge.renderApp(); }
      return true;
    }
    if (form.id === 'as-save-mod-form' && runtime.scene) {
      var nmInp = document.getElementById('as-mod-name');
      var selIds = getActiveSelectionIds();
      var chosen = (runtime.scene.elements || []).filter(function (e) { return selIds.indexOf(e.id) >= 0; });
      if (nmInp && nmInp.value.trim() && chosen.length > 0) {
        var mod = E().saveModule(nmInp.value.trim(), chosen);
        if (mod) { runtime.saveModuleOpen = false; bridge.showToast('Module « ' + mod.name + ' » enregistré.', 'ok'); refreshDockOrRender(bridge); }
      }
      return true;
    }
    if (form.id === 'as-save-led-form' && runtime.scene) {
      var lcInp = document.getElementById('as-led-comp-name');
      var tEl = getElementById(form.getAttribute('data-target-id') || runtime.selectedId);
      if (lcInp && lcInp.value.trim() && tEl) {
        var savedC = E().saveLedComposition(lcInp.value.trim(), tEl);
        if (savedC) { runtime.saveLedCompOpen = false; bridge.showToast('Composition LED sauvée.', 'ok'); refreshDockOrRender(bridge); }
      }
      return true;
    }
    if (form.id === 'as-save-lit-form' && runtime.scene) {
      var lInp = document.getElementById('as-lit-name');
      if (lInp && lInp.value.trim()) {
        var preset = E().saveCustomLightingPreset(lInp.value.trim(), runtime.scene.lighting);
        if (preset) {
          runtime.scene.lightingPresetId = preset.id;
          runtime.savePresetOpen = false;
          bridge.showToast('Preset lumière « ' + preset.name + ' » enregistré.', 'ok');
          refreshDockOrRender(bridge);
        }
      }
      return true;
    }
    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (!el) return false;
    if (el.id === 'as-pref-autosave' || el.id === 'as-pref-snap' || el.id === 'as-pref-grid' || el.id === 'as-pref-axes' || el.id === 'as-pref-lowpower') {
      var prefs = E().loadPrefs();
      if (el.id === 'as-pref-autosave') prefs.autoSave = !!el.checked;
      if (el.id === 'as-pref-snap') prefs.snapGrid = !!el.checked;
      if (el.id === 'as-pref-grid') prefs.showGrid = !!el.checked;
      if (el.id === 'as-pref-axes') prefs.showAxes = !!el.checked;
      if (el.id === 'as-pref-lowpower') prefs.lowPower3D = !!el.checked;
      E().savePrefs(prefs);
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-scene-col')) {
      E().setSceneCollection(el.getAttribute('data-scene-col'), el.value || '');
      bridge.renderApp();
      return true;
    }
    if (el.id && el.id.indexOf('as-tour-slot-') === 0 && state && state.activeTour) {
      var slot = el.getAttribute('data-slot') || 'default';
      var aRes = E().assignStageToTour(state, state.activeTour, slot, el.value || '');
      bridge.showToast(aRes.msg, aRes.ok ? 'ok' : 'error');
      if (typeof bridge.commit === 'function') bridge.commit(false); else bridge.renderApp();
      return true;
    }
    if (el.id === 'as-el-mat') {
      var sel = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (sel && !sel.locked) { sel.material = el.value; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (el.id === 'as-el-layer') {
      var selLy = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selLy) { selLy.layer = el.value; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (el.id === 'as-el-color') {
      var selC = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selC && !selC.locked) { selC.color = el.value; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (el.id === 'as-led-res') {
      var selR = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selR) { selR.ledResolution = el.value; commitSceneMutation(true); refreshDockOrRender(bridge); }
      return true;
    }
    if (el.id === 'as-led-text') {
      var selT = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selT) { selT.ledCustomText = String(el.value || '').slice(0, 28); commitSceneMutation(true); }
      return true;
    }
    if (el.id === 'as-led-col-a' || el.id === 'as-led-col-b') {
      var selLC = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selLC) {
        if (el.id === 'as-led-col-a') selLC.ledColorA = el.value; else selLC.ledColorB = el.value;
        commitSceneMutation(true);
      }
      return true;
    }
    if (el.id === 'as-mot-type' || el.id === 'as-mot-ease' || el.id === 'as-mot-amount' || el.id === 'as-mot-dur' || el.id === 'as-mot-delay') {
      var selM = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selM) {
        if (!selM.motion) selM.motion = { enabled: true, type: 'rotate_y', amount: 180, duration: 8, delay: 0, easing: 'easeInOut' };
        if (el.id === 'as-mot-type') selM.motion.type = el.value;
        if (el.id === 'as-mot-ease') selM.motion.easing = el.value;
        if (el.id === 'as-mot-amount') selM.motion.amount = clamp(Number(el.value) || 0, -360, 360);
        if (el.id === 'as-mot-dur') selM.motion.duration = clamp(Number(el.value) || 6, 1, 30);
        if (el.id === 'as-mot-delay') selM.motion.delay = clamp(Number(el.value) || 0, 0, 15);
        commitSceneMutation(true);
        refreshDockOrRender(bridge);
      }
      return true;
    }
    if (el.id === 'as-ed-name-inp' && runtime.scene) {
      var clean = String(el.value || '').trim().slice(0, 64);
      if (clean) { runtime.scene.name = clean; runtime.dirty = true; scheduleDraftSave(); }
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-el-field')) {
      var selF = getElementById(el.getAttribute('data-target-id') || runtime.selectedId);
      if (selF && !selF.locked) {
        var f = el.getAttribute('data-el-field');
        var rawV = Number(el.value);
        if (Number.isFinite(rawV)) {
          if (f === 'rx' || f === 'ry' || f === 'rz') selF[f] = clamp(Math.round(rawV), -180, 180);
          else if (f === 'w' || f === 'h' || f === 'd') selF[f] = round1(clamp(rawV, 0.25, 42));
          else if (f === 'x' || f === 'y' || f === 'z') selF[f] = round1(clamp(rawV, f === 'y' ? 0 : -35, f === 'y' ? 22 : 35));
          commitSceneMutation(true);
          refreshDockOrRender(bridge);
        }
      }
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-light-color') && runtime.scene) {
      var lcTarget = getElementById(el.getAttribute('data-light-color'));
      if (lcTarget) { lcTarget.color = el.value; commitSceneMutation(false); }
      return true;
    }
    return false;
  }

  function handleInput(el, ui, renderApp) {
    if (!el) return false;
    if (el.id === 'as-lib-search') { runtime.libSearch = el.value || ''; renderApp(); return true; }
    if (el.id === 'as-motion-scrub') {
      runtime.motionTime = clamp(Number(el.value) || 0, 0, 20);
      if (typeof document !== 'undefined') {
        var mlbl = document.getElementById('as-motion-time-lbl');
        if (mlbl) mlbl.textContent = runtime.motionTime.toFixed(1) + 's';
      }
      if (runtime.editorInstance && typeof runtime.editorInstance.setMotionState === 'function') {
        runtime.editorInstance.setMotionState({ playing: false, time: runtime.motionTime });
      }
      runtime.motionPlaying = false;
      return true;
    }
    if (el.id === 'as-led-br') {
      var selB = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (selB) {
        selB.ledBrightness = clamp(Number(el.value) || 1, 0.2, 2.0);
        if (typeof document !== 'undefined') {
          var blbl = document.getElementById('as-led-br-val');
          if (blbl) blbl.textContent = Math.round(selB.ledBrightness * 100) + '%';
        }
        commitSceneMutation(false);
      }
      return true;
    }
    if (el.id === 'as-el-opacity') {
      var sel = getElementById((el.getAttribute && el.getAttribute('data-target-id')) || runtime.selectedId);
      if (sel) {
        sel.opacity = clamp(Number(el.value) || 1, 0.2, 1);
        if (typeof document !== 'undefined') {
          var opLbl = document.getElementById('as-el-opacity-val');
          if (opLbl) opLbl.textContent = Math.round(sel.opacity * 100) + '%';
        }
        commitSceneMutation(false);
      }
      return true;
    }
    if (el.id === 'as-lit-exp' && runtime.scene && runtime.scene.lighting) {
      runtime.scene.lighting.exposure = clamp(Number(el.value) || 1.08, 0.7, 1.5);
      commitSceneMutation(false);
      return true;
    }
    if (el.id === 'as-lit-fog' && runtime.scene && runtime.scene.lighting) {
      runtime.scene.lighting.fogDensity = clamp(Number(el.value) || 0.018, 0.004, 0.045);
      commitSceneMutation(false);
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-light-int') && runtime.scene) {
      var liTarget = getElementById(el.getAttribute('data-light-int'));
      if (liTarget) { liTarget.lightIntensity = clamp(Number(el.value) || 1.4, 0.2, 2.6); commitSceneMutation(false); }
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-light-range') && runtime.scene) {
      var lrTarget = getElementById(el.getAttribute('data-light-range'));
      if (lrTarget) { lrTarget.lightRange = clamp(Number(el.value) || 10, 2, 26); commitSceneMutation(false); }
      return true;
    }
    if (el.hasAttribute && el.hasAttribute('data-light-angle') && runtime.scene) {
      var laTarget = getElementById(el.getAttribute('data-light-angle'));
      if (laTarget) { laTarget.lightAngle = clamp(Number(el.value) || 28, 6, 75); commitSceneMutation(false); }
      return true;
    }
    return false;
  }

  function getEditorSnapshot() {
    var sel = getSelectedElement();
    return {
      view: runtime.view,
      editorMode: runtime.editorMode,
      buildPanel: runtime.buildPanel,
      sceneFilter: runtime.sceneFilter,
      catalogCat: runtime.catalogCat,
      dockCollapsed: runtime.dockCollapsed,
      fullscreen: runtime.fullscreen,
      manipMode: runtime.manipMode,
      showroomEnv: runtime.showroomEnv,
      blueprintView: runtime.blueprintView,
      motionPlaying: runtime.motionPlaying,
      motionTime: runtime.motionTime,
      selectedId: sel ? sel.id : null,
      selectedIds: getActiveSelectionIds(),
      selectedCategory: sel ? getElementCategory(sel) : null,
      selectedName: sel ? sel.name : null,
      elements: runtime.scene && Array.isArray(runtime.scene.elements) ? clone(runtime.scene.elements) : [],
    };
  }

  global.StarzStageUI = {
    IDS: IDS,
    render: render,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
    handleInput: handleInput,
    destroyEditor: destroyEditor,
    openSceneInEditor: openSceneInEditor,
    getEditorSnapshot: getEditorSnapshot,
  };
})(typeof window !== 'undefined' ? window : globalThis);
