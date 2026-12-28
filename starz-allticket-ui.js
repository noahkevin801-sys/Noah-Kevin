(function (global) {
  'use strict';

  function D() { return global.StarzTourData; }
  function E() { return global.StarzTourEngine; }
  function SD() { return global.StarzStageData; }
  function SE() { return global.StarzStageEngine; }

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!Number.isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  var BLACK_TABS = [
    { id: 'concept', step: 1, label: 'Concept' },
    { id: 'booking', step: 1, label: 'Booking' },
    { id: 'setlist', step: 2, label: 'Setlist' },
    { id: 'stage', step: 2, label: 'Scène' },
    { id: 'logistics', step: 2, label: 'Équipe' },
    { id: 'schedule', step: 3, label: 'Schedule' },
    { id: 'movie', step: 4, label: 'Movie' },
    { id: 'tickets', step: 5, label: 'Tickets' },
    { id: 'money', step: 5, label: 'Money' },
    { id: 'review', step: 6, label: 'Review' },
  ];

  var STEP_DEFAULT_TAB = {
    1: 'concept',
    2: 'setlist',
    3: 'schedule',
    4: 'movie',
    5: 'tickets',
    6: 'review',
  };

  function getUiState(ui) {
    if (!ui.at31ActiveTab) ui.at31ActiveTab = 'concept';
    var matchedTab = BLACK_TABS.find(function (t) { return t.id === ui.at31ActiveTab; });
    if (matchedTab) {
      ui.at31Step = matchedTab.step;
    } else {
      ui.at31Step = clamp(toInt(ui.at31Step, 1), 1, 6);
      ui.at31ActiveTab = STEP_DEFAULT_TAB[ui.at31Step] || 'concept';
    }
    if (!ui.at31BookingPage) ui.at31BookingPage = 1;
    if (!ui.at31BookingSearch) ui.at31BookingSearch = '';
    if (!ui.at31BookingFilter) ui.at31BookingFilter = 'all';
    if (!ui.at31ScheduleDateId) ui.at31ScheduleDateId = '';
    if (!ui.at31SetlistDateId) ui.at31SetlistDateId = '';
    if (!ui.at31SetlistSearch) ui.at31SetlistSearch = '';
    if (!ui.at31ReportsPage) ui.at31ReportsPage = 1;
    if (!ui.at31TicketPage) ui.at31TicketPage = 1;
    if (!ui.at31PendingEvent) ui.at31PendingEvent = null;
    if (!ui.at31EditingBlockId) ui.at31EditingBlockId = null;
    if (ui.at31ShowBlockForm === undefined) ui.at31ShowBlockForm = false;
    if (ui.at31ShowConceptEdit === undefined) ui.at31ShowConceptEdit = false;
    if (!ui.at31Hero3DView) ui.at31Hero3DView = 'stage';
    if (ui.at31StageDateId === undefined) ui.at31StageDateId = '';
    return ui;
  }

  function buildArtist3DProfile(state) {
    var a = (state && state.artist) || {};
    var av = a.avatar3d || {};
    return {
      stageName: a.stageName || 'Artiste',
      name: a.stageName || 'Artiste',
      primaryGenre: a.primaryGenre || 'Pop',
      reputation: toInt(a.reputation, 35),
      fame: toInt(a.fame, 20),
      avatar3d: {
        skin: av.skin || 'warm',
        hairStyle: av.hairStyle || 'fade',
        hairColor: av.hairColor || '#1e1b18',
        outfit: av.outfit || 'street',
        accent: av.accent || '#38bdf8',
        glasses: !!av.glasses,
        micHand: av.micHand !== false,
      },
    };
  }

  function resolveActiveStageContext(bridge, state, tour, prodCfg, at, dateOrId) {
    var stageEngine = SE();
    var targetDate = null;
    if (tour && Array.isArray(tour.dates) && dateOrId) {
      if (typeof dateOrId === 'object' && dateOrId.id) {
        targetDate = dateOrId;
      } else if (typeof dateOrId === 'string') {
        targetDate = tour.dates.find(function (d) { return d && d.id === dateOrId; }) || null;
      }
    }
    var stageQuery = targetDate || 'salle';
    var selectedStageId = stageEngine ? stageEngine.getSelectedStageIdForDate(tour, stageQuery) : '';
    var cfg = stageEngine ? stageEngine.getTourStageConfig(tour) : null;
    var rawOverride = '';
    if (targetDate && targetDate.id) {
      if (typeof targetDate.selectedStageId === 'string' && targetDate.selectedStageId) {
        rawOverride = targetDate.selectedStageId;
      } else if (cfg && cfg.byDate && cfg.byDate[targetDate.id]) {
        rawOverride = cfg.byDate[targetDate.id];
      }
    }
    var noStageToken = stageEngine && stageEngine.EXPLICIT_NO_STAGE ? stageEngine.EXPLICIT_NO_STAGE : '__none__';
    var isExplicitNone = rawOverride === noStageToken || selectedStageId === noStageToken;
    var scene = (stageEngine && selectedStageId && !isExplicitNone)
      ? stageEngine.resolveStageForDate(tour, stageQuery)
      : null;
    var stageCfg = prodCfg ? {
      ledWalls: !!prodCfg.ledWalls,
      lightingPro: !!prodCfg.lightingPro,
      pyro: !!prodCfg.pyro,
      lasers: !!prodCfg.lasers,
    } : {};
    var previewConfig = stageEngine && typeof stageEngine.buildScenePreviewConfig === 'function'
      ? stageEngine.buildScenePreviewConfig(scene, {
          title: scene ? scene.name : (isExplicitNone ? 'Aucune scène' : (tour ? tour.name : 'Aucune scène')),
          artist: (state && state.artist && state.artist.stageName) || 'All Starz',
          posterUrl: (at && at.concept && at.concept.posterUrl) || '',
          accentColor: prodCfg && prodCfg.lasers ? '#34d399' : '#38bdf8',
          toneIdx: 3,
          stageCfg: stageCfg,
        })
      : {
          selectedStageId: selectedStageId && !isExplicitNone ? selectedStageId : '',
          title: scene ? scene.name : 'Aucune scène',
          artist: (state && state.artist && state.artist.stageName) || 'All Starz',
          posterUrl: (at && at.concept && at.concept.posterUrl) || '',
          accentColor: prodCfg && prodCfg.lasers ? '#34d399' : '#38bdf8',
          toneIdx: 3,
          explicitEmpty: !scene,
          stageCfg: stageCfg,
          stageScene: null,
        };
    return {
      targetDate: targetDate,
      selectedStageId: isExplicitNone ? noStageToken : (selectedStageId || ''),
      rawOverride: rawOverride,
      isDateOverride: !!rawOverride,
      isExplicitNone: isExplicitNone,
      scene: scene,
      previewConfig: previewConfig,
    };
  }

  function formatStagePreviewCaption(ctx, esc) {
    if (!ctx || !ctx.scene) {
      var label = (ctx && ctx.isExplicitNone) ? 'Aucune scène pour cette date' : 'Aucune scène sélectionnée';
      return '<div class="text-xs text-muted mono" style="margin-top:6px;text-align:center">' + esc(label) + '</div>';
    }
    var m = ctx.scene.metrics || {};
    var count = m.elementCount !== undefined ? m.elementCount : (Array.isArray(ctx.scene.elements) ? ctx.scene.elements.length : 0);
    var dimTxt = (m.width || m.depth) ? (' · ' + (m.width || 0) + '×' + (m.depth || 0) + '×' + (m.height || 0) + 'm · ' + count + ' obj') : '';
    var badge = ctx.isDateOverride ? ' · <span class="text-sky">Dédiée</span>' : '';
    var miss = ctx.scene.missingLocal ? ' · <span class="text-amber">Locale absente</span>' : '';
    return '<div class="text-xs text-muted mono" style="margin-top:6px;text-align:center"><strong style="color:#f8fafc">' + esc(ctx.scene.name) + '</strong>' + dimTxt + badge + miss + '</div>';
  }

  function renderThreeViewport(opts) {
    var esc = opts.esc;
    var type = opts.type || 'object';
    var kind = opts.kind || 'concert_stage';
    var cfgJson = esc(JSON.stringify(opts.config || {}));
    var compactCls = opts.compact ? ' is-compact' : '';
    var prio = opts.priority || 2;
    var hint = opts.hint ? ' data-three-hint="' + esc(opts.hint) + '"' : '';
    var stageIdAttr = opts.stageId !== undefined ? ' data-stage-id="' + esc(opts.stageId || '') + '"' : '';
    return '<div class="at-stage-viewport' + compactCls + '" data-three-mount="1" data-three-type="' + esc(type) + '" data-three-kind="' + esc(kind) + '"' + stageIdAttr + ' data-three-config="' + cfgJson + '" data-three-priority="' + prio + '"' + hint + '></div>';
  }

  function centerActiveBlackPill() {
    if (typeof document === 'undefined' || typeof requestAnimationFrame !== 'function') return;
    requestAnimationFrame(function () {
      var active = document.querySelector('.allticket-black-nav .allticket-black-pill.active');
      if (active && typeof active.scrollIntoView === 'function') {
        try {
          active.scrollIntoView({ behavior: 'smooth', inline: 'center', block: 'nearest' });
        } catch (e) {
          active.scrollIntoView();
        }
      }
    });
  }

  function renderSvgPerfChart(series, esc) {
    if (!Array.isArray(series) || series.length === 0) {
      return '<div class="at31-empty-chart text-xs text-muted">Joue ou simule des concerts pour afficher la courbe de fréquentation et revenus.</div>';
    }
    var w = 520;
    var h = 150;
    var padX = 18;
    var padY = 18;
    var innerW = w - padX * 2;
    var innerH = h - padY * 2;

    var maxRev = Math.max(100, Math.max.apply(null, series.map(function (p) { return Math.max(0, p.revenue || 0); })));
    var revPoints = series.map(function (p, i) {
      var x = series.length === 1 ? (padX + innerW / 2) : (padX + (i / (series.length - 1)) * innerW);
      var y = padY + innerH - (clamp((p.revenue || 0) / maxRev, 0, 1) * innerH);
      return { x: Math.round(x), y: Math.round(y), p: p };
    });

    var attPoints = series.map(function (p, i) {
      var x = series.length === 1 ? (padX + innerW / 2) : (padX + (i / (series.length - 1)) * innerW);
      var fillRatio = clamp((p.attendance || 0) / Math.max(1, p.capacity || 1), 0, 1);
      var y = padY + innerH - (fillRatio * innerH);
      return { x: Math.round(x), y: Math.round(y) };
    });

    var revLine = revPoints.map(function (pt, idx) { return (idx === 0 ? 'M' : 'L') + pt.x + ' ' + pt.y; }).join(' ');
    var attLine = attPoints.map(function (pt, idx) { return (idx === 0 ? 'M' : 'L') + pt.x + ' ' + pt.y; }).join(' ');
    var areaPath = revLine + ' L' + revPoints[revPoints.length - 1].x + ' ' + (h - padY) + ' L' + revPoints[0].x + ' ' + (h - padY) + ' Z';

    return [
      '<div class="at31-chart-wrap">',
      '  <div class="flex-between text-xs" style="margin-bottom:6px">',
      '    <span class="font-bold">Courbe Revenus & Remplissage (' + series.length + ' derniers concerts)</span>',
      '    <span class="mono text-muted"><span style="color:#38bdf8">●</span> Revenus brut &nbsp; <span style="color:#10b981">●</span> Taux remplissage</span>',
      '  </div>',
      '  <svg viewBox="0 0 ' + w + ' ' + h + '" class="at31-perf-svg" role="img" aria-label="Performance concerts">',
      '    <defs>',
      '      <linearGradient id="at31RevArea" x1="0" y1="0" x2="0" y2="1">',
      '        <stop offset="0%" stop-color="#38bdf8" stop-opacity="0.34" />',
      '        <stop offset="100%" stop-color="#38bdf8" stop-opacity="0.02" />',
      '      </linearGradient>',
      '    </defs>',
      '    <line x1="' + padX + '" y1="' + (padY + innerH) + '" x2="' + (w - padX) + '" y2="' + (padY + innerH) + '" stroke="rgba(255,255,255,0.14)" stroke-width="1" />',
      '    <line x1="' + padX + '" y1="' + Math.round(padY + innerH * 0.5) + '" x2="' + (w - padX) + '" y2="' + Math.round(padY + innerH * 0.5) + '" stroke="rgba(255,255,255,0.08)" stroke-dasharray="3 3" stroke-width="1" />',
      (revPoints.length > 1 ? '    <path d="' + areaPath + '" fill="url(#at31RevArea)" />' : ''),
      '    <path d="' + revLine + '" fill="none" stroke="#38bdf8" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" />',
      '    <path d="' + attLine + '" fill="none" stroke="#10b981" stroke-width="2" stroke-dasharray="4 3" stroke-linecap="round" />',
      revPoints.map(function (pt) {
        return '<circle cx="' + pt.x + '" cy="' + pt.y + '" r="3.2" fill="#38bdf8"><title>' + esc(pt.p.city) + ' · ' + pt.p.revenue + ' €</title></circle>';
      }).join(''),
      '  </svg>',
      '</div>',
    ].join('');
  }

  function renderWorldRouteSvg(bridge, state, tour) {
    var esc = bridge.escapeHtml;
    var activeDates = tour && Array.isArray(tour.dates)
      ? tour.dates.filter(function (d) { return d.status !== 'cancelled'; }).slice(0, 60)
      : [];
    var cities = bridge.getAllCities ? bridge.getAllCities(state) : [];
    var byId = {};
    cities.forEach(function (c) { byId[c.id] = c; });

    var pts = activeDates.map(function (d) {
      var c = byId[d.cityId];
      if (!c) return null;
      var xy = bridge.toMapXY(c.lat, c.lng);
      return { x: Math.round(xy.x), y: Math.round(xy.y), city: d.city, played: d.status === 'played' };
    }).filter(Boolean);

    var polyPoints = pts.map(function (p) { return p.x + ',' + p.y; }).join(' ');

    return [
      '<div class="at31-map-box">',
      '  <svg viewBox="0 0 800 360" class="at31-world-svg" role="img" aria-label="Carte itinéraire tournée">',
      '    <rect x="0" y="0" width="800" height="360" rx="14" fill="rgba(15,23,42,0.55)" />',
      '    <g fill="rgba(148,163,184,0.16)" stroke="rgba(148,163,184,0.22)" stroke-width="1">',
      '      <path d="M85,78 L215,64 L255,126 L205,182 L152,188 L112,150 Z" />',
      '      <path d="M210,196 L278,196 L300,256 L262,332 L222,315 L202,248 Z" />',
      '      <path d="M366,68 L452,60 L472,118 L398,136 L360,110 Z" />',
      '      <path d="M372,146 L465,146 L494,218 L448,308 L396,294 L374,214 Z" />',
      '      <path d="M468,62 L688,68 L708,166 L615,204 L518,176 L468,128 Z" />',
      '      <path d="M624,234 L718,236 L734,302 L646,312 Z" />',
      '    </g>',
      (pts.length > 1 ? '    <polyline points="' + polyPoints + '" fill="none" stroke="#38bdf8" stroke-width="2" stroke-opacity="0.72" stroke-dasharray="5 3" />' : ''),
      pts.map(function (p, idx) {
        return '<circle cx="' + p.x + '" cy="' + p.y + '" r="' + (idx === 0 ? 5.5 : 3.8) + '" fill="' + (p.played ? '#10b981' : '#f59e0b') + '" stroke="#0f172a" stroke-width="1.2"><title>' + esc(p.city) + '</title></circle>';
      }).join(''),
      '  </svg>',
      '  <div class="at31-map-legend text-xs text-muted">',
      '    <span><span style="color:#10b981">●</span> Joué</span>',
      '    <span><span style="color:#f59e0b">●</span> Planifié</span>',
      '    <span class="mono">' + pts.length + ' étape(s) tracée(s)</span>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderNoTourCard(bridge, state) {
    var esc = bridge.escapeHtml;
    var a = state.artist;
    var tourTypes = D().TOUR_TYPES;
    var stagePreview = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'concert_stage',
      priority: 3,
      hint: 'Glisser · Toucher',
      config: {
        title: a.stageName + ' Tour',
        artist: a.stageName,
        accentColor: '#38bdf8',
        toneIdx: 3,
        stageCfg: { ledWalls: true, lightingPro: true },
      },
    });
    return [
      '<div class="allticket-card stack-md">',
      '  <div class="at-hybrid-hero">',
      '    <div class="stack-xs">',
      '      <div class="at-eyebrow">All Ticket · Nouveau projet live</div>',
      '      <h2 class="at-title-lg">Lance une tournée sur mesure</h2>',
      '      <p class="text-sm text-muted" style="line-height:1.5">Configure ton concept, génère 1 à 200+ dates par zone, orchestre le planning et façonne ta setlist jusqu’à 50 titres.</p>',
      '    </div>',
      '    <div class="at-stage-panel">' + stagePreview + '</div>',
      '  </div>',
      '  <form id="at31-create-tour-form" class="stack-sm">',
      '    <div class="grid-2">',
      '      <div>',
      '        <label class="field-label" for="at31-new-name">Nom de la tournée</label>',
      '        <input id="at31-new-name" class="input-field" type="text" maxlength="64" required value="' + esc(a.stageName + ' World Tour') + '" />',
      '      </div>',
      '      <div>',
      '        <label class="field-label" for="at31-new-type">Format de tournée</label>',
      '        <select id="at31-new-type" class="select-field">',
      tourTypes.map(function (t) {
        return '<option value="' + t.id + '">' + esc(t.label) + '</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '    </div>',
      '    <div class="grid-2">',
      '      <div>',
      '        <label class="field-label" for="at31-new-mode">Mode de gestion</label>',
      '        <select id="at31-new-mode" class="select-field">',
      D().MANAGEMENT_MODES.map(function (m) {
        return '<option value="' + m.id + '" ' + (m.id === 'assisted' ? 'selected' : '') + '>' + esc(m.label) + ' — ' + esc(m.desc.split(':')[0]) + '</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '      <div>',
      '        <label class="field-label" for="at31-new-autobates">Dates Auto-Booking initiales</label>',
      '        <select id="at31-new-autobates" class="select-field">',
      '          <option value="0">0 date (booking manuel ensuite)</option>',
      '          <option value="5">5 dates (Mini-run ciblé)</option>',
      '          <option value="12" selected>12 dates (Tournée structurée)</option>',
      '          <option value="30">30 dates (Grande tournée internationale)</option>',
      '          <option value="80">80 dates (World Tour étendu)</option>',
      '          <option value="200">200 dates (Mega World Tour)</option>',
      '        </select>',
      '      </div>',
      '    </div>',
      '    <div style="margin-top:4px">',
      '      <button type="submit" class="btn btn-primary btn-interactive w-full" style="min-height:44px">Créer & lancer la tournée</button>',
      '    </div>',
      '  </form>',
      '</div>',
    ].join('');
  }

  function renderDashboardTab(bridge, state, ui, tour, at) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;
    if (!tour) {
      var hist = Array.isArray(state.tourHistory) ? state.tourHistory : [];
      return [
        '<div class="stack-md">',
        renderNoTourCard(bridge, state),
        hist.length > 0 ? [
          '<div class="allticket-card stack-sm">',
          '  <div class="at-title-md">Tournées archivées (' + hist.length + ')</div>',
          '  <div class="at-row-list">',
          hist.slice(0, 8).map(function (h) {
            var net = h.stats ? h.stats.netProfit : (h.netProfit || 0);
            return [
              '<div class="at-row">',
              '  <div class="min-w-0">',
              '    <div class="text-sm font-bold truncate">' + esc(h.name) + '</div>',
              '    <div class="text-xs text-muted mono">' + (h.dates ? h.dates.filter(function (d) { return d.status === 'played'; }).length : 0) + ' concerts · ' + fmtN(h.stats ? h.stats.totalAttendance : 0) + ' spectateurs</div>',
              '  </div>',
              '  <div class="mono font-extrabold ' + (net >= 0 ? 'text-emerald' : 'text-rose') + '">' + (net >= 0 ? '+' : '') + fmtC(net) + '</div>',
              '</div>',
            ].join('');
          }).join(''),
          '  </div>',
          '</div>',
        ].join('') : '',
        '</div>',
      ].join('');
    }

    var analytics = E().TourAnalytics.computeSummary(bridge, state, tour, at);
    var ledger = analytics.ledger;
    var phases = D().TOUR_PHASES;
    var curPhase = E().TourPersistence.refreshPhase(tour);
    var nextStop = tour.dates.find(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });
    var vocal = tour.pro ? tour.pro.vocalHealth : 100;
    var tourTypeMeta = D().TOUR_TYPES.find(function (t) { return t.id === tour.tourType; }) || D().TOUR_TYPES[1];
    var setMetrics = D().SetlistEngine.computeMetrics(D().SetlistEngine.getEntriesForDate(tour, nextStop ? nextStop.id : null, state), state, tour.productionConfig);
    var prodCfg = D().ShowEngine.ensureShowConfig(tour, at);
    var heroView = ui.at31Hero3DView === 'artist' ? 'artist' : 'stage';
    var fameMap = (state.artist && state.artist.cityFame) || {};
    var cities = bridge.getAllCities ? bridge.getAllCities(state) : [];
    var topFameCities = Object.keys(fameMap).map(function (cid) {
      var cObj = cities.find(function (c) { return c.id === cid; });
      return { id: cid, name: cObj ? cObj.name : cid, country: cObj ? cObj.country : '', score: fameMap[cid] || 0 };
    }).sort(function (a, b) { return b.score - a.score; }).slice(0, 4);

    var heroStageCtx = resolveActiveStageContext(bridge, state, tour, prodCfg, at, nextStop || null);
    var stage3DHtml = heroView === 'artist'
      ? renderThreeViewport({
          esc: esc,
          type: 'avatar',
          kind: 'avatar',
          priority: 3,
          hint: 'Artiste 3D',
          config: {
            accentColor: '#38bdf8',
            animState: analytics.playedCount > 0 ? 'celebration' : 'idle',
            profile: buildArtist3DProfile(state),
          },
        })
      : renderThreeViewport({
          esc: esc,
          type: 'object',
          kind: 'concert_stage',
          stageId: heroStageCtx.selectedStageId,
          priority: 3,
          hint: heroStageCtx.scene ? 'Glisser · Toucher' : 'Aucune scène',
          config: heroStageCtx.previewConfig,
        });

    var nextFillPct = nextStop && nextStop.capacity > 0
      ? clamp(Math.round(((nextStop.ticketsSold || 0) / nextStop.capacity) * 100), 0, 100)
      : 0;

    return [
      '<div class="stack-md">',
      // 2D/3D Hybrid Tour Overview Card
      '  <div class="allticket-card stack-md">',
      '    <div class="at-hybrid-hero">',
      '      <div class="stack-sm">',
      '        <div>',
      '          <div class="at-eyebrow">' + esc(tourTypeMeta.label) + ' · Mode ' + esc(tour.managementMode === 'auto' ? 'Automatique' : (tour.managementMode === 'manual' ? 'Manuel' : 'Assisté')) + '</div>',
      '          <h2 class="at-title-lg" style="margin-top:4px">' + esc(tour.name) + '</h2>',
      '        </div>',
      '        <div class="at-phase-bar">',
      phases.map(function (ph) {
        var isCur = ph.id === curPhase;
        var isDone = phases.findIndex(function (x) { return x.id === curPhase; }) > phases.findIndex(function (x) { return x.id === ph.id; });
        return '<span class="at-phase-chip ' + (isCur ? 'is-current' : (isDone ? 'is-done' : '')) + '">' + ph.num + ' · ' + esc(ph.label) + '</span>';
      }).join(''),
      '        </div>',
      '        <div class="flex-row flex-wrap" style="gap:8px;padding-top:2px">',
      '          <select id="at31-mode-switch-sel" class="select-field" style="min-height:36px;padding:4px 10px;font-size:12px;width:auto" aria-label="Mode de gestion">',
      D().MANAGEMENT_MODES.map(function (m) {
        return '<option value="' + m.id + '" ' + (tour.managementMode === m.id ? 'selected' : '') + '>Mode ' + esc(m.label) + '</option>';
      }).join(''),
      '          </select>',
      '          <button type="button" class="btn btn-sm ' + (ui.at31ShowConceptEdit ? 'btn-primary' : 'btn-subtle') + ' btn-interactive" data-action="at31-toggle-concept-edit">' + (ui.at31ShowConceptEdit ? 'Masquer Concept' : 'Concept & Affiche') + '</button>',
      '        </div>',
      '      </div>',
      '      <div class="at-stage-panel">',
      stage3DHtml,
      (heroView === 'stage' ? formatStagePreviewCaption(heroStageCtx, esc) : ''),
      '        <div class="at-stage-toggle" role="group" aria-label="Vue 3D">',
      '          <button type="button" class="at-stage-toggle-btn ' + (heroView === 'stage' ? 'active' : '') + '" data-action="at31-hero-3d-view" data-view="stage">Scène 3D</button>',
      '          <button type="button" class="at-stage-toggle-btn ' + (heroView === 'artist' ? 'active' : '') + '" data-action="at31-hero-3d-view" data-view="artist">Artiste 3D</button>',
      '        </div>',
      '      </div>',
      '    </div>',
      '    <div class="at-kpi-strip">',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Concerts</span><span class="at-kpi-val">' + analytics.playedCount + ' / ' + analytics.totalDates + '</span><span class="at-kpi-sub">' + analytics.countriesCount + ' pays · ' + analytics.citiesCount + ' villes</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Spectateurs</span><span class="at-kpi-val text-sky" data-counter-key="allticket.attendance" data-counter-value="' + Math.round(Number(ledger.totalAttendancePlayed || 0)) + '" data-counter-format="compact">' + fmtN(ledger.totalAttendancePlayed) + '</span><span class="at-kpi-sub">Remplissage ' + analytics.avgFillPct + '%</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Bénéfice net</span><span class="at-kpi-val ' + (ledger.netProfit >= 0 ? 'text-emerald' : 'text-rose') + '" data-counter-key="allticket.profit" data-counter-value="' + Math.round(Number(ledger.netProfit || 0)) + '" data-counter-format="signed-currency">' + (ledger.netProfit >= 0 ? '+' : '') + fmtC(ledger.netProfit) + '</span><span class="at-kpi-sub">Budget ' + ledger.budgetUsedPct + '%</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Show & Voix</span><span class="at-kpi-val text-amber">' + analytics.avgQuality + '/100</span><span class="at-kpi-sub">Voix ' + vocal + '/100 · ' + setMetrics.count + ' titres</span></div>',
      '    </div>',
      '  </div>',

      // Next Date & Simulation Controls
      '  <div class="allticket-card stack-sm">',
      nextStop ? [
        '    <div class="flex-between flex-wrap" style="gap:10px">',
        '      <div>',
        '        <div class="at-eyebrow text-emerald">Prochain concert · ' + esc(bridge.formatShortDate(nextStop.dayOffset)) + '</div>',
        '        <div class="at-title-md" style="margin-top:2px">' + esc(nextStop.venueName) + ' — ' + esc(nextStop.city) + ', ' + esc(nextStop.country) + '</div>',
        '      </div>',
        '      <div class="flex-row" style="gap:6px">',
        '        <button type="button" class="btn btn-sm btn-emerald btn-interactive" style="min-height:40px" data-action="at31-sim-one" data-id="' + esc(nextStop.id) + '">Jouer le concert</button>',
        '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" style="min-height:40px" data-action="at31-open-stop-schedule" data-id="' + esc(nextStop.id) + '">Planning</button>',
        '      </div>',
        '    </div>',
        '    <div class="stack-xs">',
        '      <div class="flex-between text-xs mono text-muted"><span>Préventes <span data-counter-key="allticket.next.' + esc(nextStop.id) + '" data-counter-value="' + Math.round(Number(nextStop.ticketsSold || 0)) + '" data-counter-format="compact">' + fmtN(nextStop.ticketsSold || 0) + '</span> / ' + fmtN(nextStop.capacity) + ' (' + nextFillPct + '%)</span><span>Tarif ' + nextStop.ticketPrice + ' € · RoS ' + analytics.avgRunOfShow + '/100</span></div>',
        '      <div class="at-progress-track"><div class="at-progress-fill" style="width:' + nextFillPct + '%"></div></div>',
        '    </div>',
        '    <div class="flex-between flex-wrap" style="gap:6px;padding-top:8px;border-top:1px solid rgba(255,255,255,0.07)">',
        '      <span class="text-xs text-muted">Simulation rapide (' + analytics.scheduledCount + ' restante(s))</span>',
        '      <div class="flex-row flex-wrap" style="gap:6px">',
        '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sim-batch" data-count="5">Lot ×5</button>',
        (analytics.scheduledCount > 5 ? '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sim-batch" data-count="15">Lot ×15</button>' : ''),
        (analytics.scheduledCount > 20 ? '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sim-batch" data-count="35">Lot ×35</button>' : ''),
        '        <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-sim-batch" data-count="all">Tout simuler</button>',
        '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-trigger-event">Coulisses</button>',
        '      </div>',
        '    </div>',
      ].join('') : [
        '    <div class="flex-between flex-wrap" style="gap:8px">',
        '      <div>',
        '        <div class="at-eyebrow text-amber">Tournée en attente</div>',
        '        <div class="text-sm font-bold" style="margin-top:2px">' + (analytics.totalDates === 0 ? 'Aucune date réservée pour cette tournée.' : 'Toutes les dates planifiées ont été jouées !') + '</div>',
        '      </div>',
        '      <div class="flex-row" style="gap:6px">',
        '        <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-tab" data-tab="booking">+ Booker des dates</button>',
        (analytics.playedCount > 0 ? '        <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="tour-archive">Clôturer & Archiver</button>' : ''),
        '      </div>',
        '    </div>',
      ].join(''),
      '  </div>',

      // Contextual Pending Event inline banner if triggered
      ui.at31PendingEvent ? [
        '<div class="allticket-card stack-sm" style="border-color:rgba(245,158,11,0.45)">',
        '  <div class="at-eyebrow text-amber">Décision coulisses</div>',
        '  <div class="at-title-md">' + esc(ui.at31PendingEvent.title) + '</div>',
        '  <p class="text-sm text-muted">' + esc(ui.at31PendingEvent.text) + '</p>',
        '  <div class="stack-xs">',
        ui.at31PendingEvent.choices.map(function (c) {
          return '<button type="button" class="btn btn-sm btn-subtle btn-interactive w-full" style="justify-content:flex-start;min-height:42px" data-action="at31-resolve-event" data-choice="' + esc(c.id) + '">' + esc(c.label) + '</button>';
        }).join(''),
        '  </div>',
        '</div>',
      ].join('') : '',

      // Performance SVG chart
      '<div class="allticket-card">',
      renderSvgPerfChart(analytics.series, esc),
      '</div>',

      // Regional fame (clean hairline rows)
      topFameCities.length > 0 ? [
        '<div class="allticket-card stack-xs">',
        '  <div class="at-title-md">Notoriété par ville</div>',
        '  <div class="at-row-list">',
        topFameCities.map(function (fc) {
          var pct = clamp(fc.score, 0, 100);
          return [
            '<div class="at-row">',
            '  <div class="min-w-0 flex-1">',
            '    <div class="flex-between text-xs" style="margin-bottom:5px"><span class="font-bold">' + esc(fc.name) + '</span><span class="mono text-sky">' + pct + '/100</span></div>',
            '    <div class="at-progress-track"><div class="at-progress-fill" style="width:' + pct + '%"></div></div>',
            '  </div>',
            '</div>',
          ].join('');
        }).join(''),
        '  </div>',
        '</div>',
      ].join('') : '',
      '</div>',
    ].join('');
  }

  function renderConceptPanelHtml(bridge, state, tour, at) {
    var esc = bridge.escapeHtml;
    var projects = Array.isArray(state.projects) ? state.projects : [];
    return [
      '<div class="allticket-card stack-md">',
      '  <div class="allticket-concept-hero">',
      '    <label class="allticket-concept-poster-drop ' + (at.concept.posterUrl ? 'has-poster' : '') + '" for="allticket-poster-file">',
      at.concept.posterUrl ? '<img class="allticket-concept-poster-bg" src="' + esc(at.concept.posterUrl) + '" alt="Affiche tournée" />' : '',
      '      <span class="allticket-concept-poster-label">' + (at.concept.posterUrl ? 'Changer l’affiche' : '+ Ajouter une affiche') + '</span>',
      '    </label>',
      at.concept.posterUrl ? '<button type="button" class="allticket-concept-poster-clear btn-interactive" data-action="allticket-poster-clear" title="Retirer">×</button>' : '',
      '    <input id="allticket-poster-file" type="file" accept="image/*" style="display:none" />',
      '    <div class="allticket-concept-title-pill">',
      '      <input id="at-quick-title-inp" class="allticket-concept-title-input" type="text" maxlength="64" value="' + esc(tour.name) + '" placeholder="Nom de la tournée..." />',
      '    </div>',
      '  </div>',
      '  <form id="at31-wiz-step1-form" class="stack-sm">',
      '    <div class="grid-2">',
      '      <div>',
      '        <label class="field-label" for="at31-w1-name">Nom officiel</label>',
      '        <input id="at31-w1-name" class="input-field" type="text" maxlength="64" value="' + esc(tour.name) + '" required />',
      '      </div>',
      '      <div>',
      '        <label class="field-label" for="at31-w1-type">Type de tournée</label>',
      '        <select id="at31-w1-type" class="select-field">',
      D().TOUR_TYPES.map(function (t) {
        return '<option value="' + t.id + '" ' + (tour.tourType === t.id ? 'selected' : '') + '>' + esc(t.label) + '</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '    </div>',
      '    <div class="grid-2">',
      '      <div>',
      '        <label class="field-label" for="at31-w1-proj">Album / Projet associé</label>',
      '        <select id="at31-w1-proj" class="select-field">',
      '          <option value="">Tournée catalogue complet</option>',
      projects.map(function (p) {
        return '<option value="' + esc(p.id) + '" ' + (tour.linkedProjectId === p.id ? 'selected' : '') + '>' + esc(p.title) + ' (' + esc(p.format || 'album') + ')</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '      <div>',
      '        <label class="field-label" for="at31-w1-mode">Mode de gestion</label>',
      '        <select id="at31-w1-mode" class="select-field">',
      D().MANAGEMENT_MODES.map(function (m) {
        return '<option value="' + m.id + '" ' + (tour.managementMode === m.id ? 'selected' : '') + '>' + esc(m.label) + '</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '    </div>',
      '    <div>',
      '      <label class="field-label" for="at31-w1-desc">Description & Concept artistique</label>',
      '      <textarea id="at31-w1-desc" class="input-field" rows="2" maxlength="320" placeholder="Identité visuelle, promesse scénique, ère musicale...">' + esc(tour.description || at.concept.description || '') + '</textarea>',
      '    </div>',
      '    <div class="grid-3">',
      '      <div><label class="field-label" for="at31-w1-grev">Objectif revenus (€)</label><input id="at31-w1-grev" class="input-field" type="number" min="500" step="500" value="' + toInt(tour.goals && tour.goals.targetRevenue, 15000) + '" /></div>',
      '      <div><label class="field-label" for="at31-w1-gatt">Objectif public</label><input id="at31-w1-gatt" class="input-field" type="number" min="100" step="100" value="' + toInt(tour.goals && tour.goals.targetAttendance, 3000) + '" /></div>',
      '      <div><label class="field-label" for="at31-w1-gq">Objectif qualité</label><input id="at31-w1-gq" class="input-field" type="number" min="40" max="100" value="' + toInt(tour.goals && tour.goals.targetQuality, 78) + '" /></div>',
      '    </div>',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <button type="submit" class="btn btn-primary btn-interactive" style="min-height:44px">Enregistrer Concept & Affiche</button>',
      '      <button type="button" class="btn btn-subtle btn-interactive" data-action="at31-black-tab" data-tab="booking">Aller au Booking</button>',
      '    </div>',
      '  </form>',
      '</div>',
    ].join('');
  }

  function renderConceptWorkspace(bridge, state, ui, tour, at) {
    if (!tour) return renderNoTourCard(bridge, state);
    var conceptBlock = ui.at31ShowConceptEdit ? renderConceptPanelHtml(bridge, state, tour, at) : '';
    return '<div class="stack-md">' + conceptBlock + renderDashboardTab(bridge, state, ui, tour, at) + '</div>';
  }

  function renderStageTab(bridge, state, ui, tour, at) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var prodCfg = D().ShowEngine.ensureShowConfig(tour, at);
    var prodSum = D().ShowEngine.computeProductionSummary(prodCfg, tour);
    var availableDates = (tour.dates || []).filter(function (d) { return d && d.status !== 'cancelled'; });
    var activeStageDateId = ui.at31StageDateId || '';
    if (activeStageDateId && !availableDates.some(function (d) { return d.id === activeStageDateId; })) {
      activeStageDateId = '';
      ui.at31StageDateId = '';
    }
    var stageCtx = resolveActiveStageContext(bridge, state, tour, prodCfg, at, activeStageDateId || null);
    var setEntries = D().SetlistEngine.getEntriesForDate(tour, activeStageDateId || null, state);
    var setMetrics = D().SetlistEngine.computeMetrics(setEntries, state, tour.productionConfig);
    var liveStage3D = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'concert_stage',
      stageId: stageCtx.selectedStageId,
      compact: true,
      priority: 3,
      hint: stageCtx.scene ? 'Scène interactive' : 'Aucune scène',
      config: stageCtx.previewConfig,
    });
    return [
      '<div class="allticket-card stack-md">',
      '  <div class="at-split-2d3d">',
      '    <div class="stack-sm">',
      '      <div>',
      '        <div class="at-eyebrow">Scénographie & Production live</div>',
      '        <h3 class="at-title-lg" style="margin-top:4px">Niveau Show : ' + prodSum.showLevelScore + '<span class="text-muted text-sm">/100</span></h3>',
      '        <p class="text-xs text-muted mono" style="margin-top:4px">Coût technique : +' + fmtC(prodSum.costPerShow) + ' / concert</p>',
      '      </div>',
      '      <div class="at-progress-track"><div class="at-progress-fill" style="width:' + clamp(prodSum.showLevelScore, 0, 100) + '%"></div></div>',
      '      <div class="flex-row flex-wrap" style="gap:8px">',
      '        <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-black-tab" data-tab="setlist">Setlist (' + setMetrics.count + '/50)</button>',
      '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-black-tab" data-tab="logistics">Équipe</button>',
      '      </div>',
      '    </div>',
      '    <div class="at-stage-panel">' + liveStage3D + formatStagePreviewCaption(stageCtx, esc) + '</div>',
      '  </div>',
      '  <div class="at-module-grid">',
      D().PRODUCTION_MODULES.map(function (m) {
        var on = !!prodCfg[m.key];
        return [
          '<button type="button" class="at-module-tile btn-interactive ' + (on ? 'is-on' : '') + '" data-action="at31-toggle-prod" data-key="' + m.key + '">',
          '  <div class="flex-between">',
          '    <span class="text-xs font-extrabold flex-row" style="gap:7px"><span class="at-status-dot"></span>' + esc(m.label) + '</span>',
          '    <span class="mono text-xs ' + (on ? 'text-emerald' : 'text-muted') + '">' + (on ? 'Actif' : 'Off') + '</span>',
          '  </div>',
          '  <div class="text-xs text-muted mono">+' + fmtC(m.costPerShow) + '/date · +' + m.qualityBonus + ' qualité</div>',
          '</button>',
        ].join('');
      }).join(''),
      '  </div>',
      '  <form id="at31-wiz-step2-form" class="stack-sm">',
      '    <div>',
      '      <label class="field-label" for="at31-w2-dir">Direction artistique & notes de mise en scène</label>',
      '      <input id="at31-w2-dir" class="input-field" type="text" maxlength="160" value="' + esc(tour.artisticDirection || '') + '" />',
      '    </div>',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <button type="button" class="btn btn-subtle btn-interactive" data-action="at31-black-tab" data-tab="logistics">Équipe & Logistique</button>',
      '      <button type="submit" class="btn btn-primary btn-interactive" style="min-height:44px">Enregistrer → Schedule</button>',
      '    </div>',
      '  </form>',
      renderAllStageLinkBox(bridge, state, tour, activeStageDateId),
      '</div>',
    ].join('');
  }

  function renderAllStageLinkBox(bridge, state, tour, activeDateId) {
    if (!SE() || !SD()) return '';
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var scenes = SE().listScenes();
    var cfg = SE().getTourStageConfig(tour);
    var noStageToken = SE().EXPLICIT_NO_STAGE || '__none__';
    var opts = function (selId, includeInherit) {
      var head = includeInherit
        ? '<option value="" ' + (!selId ? 'selected' : '') + '>— Hériter du modèle tournée —</option>' +
          '<option value="' + esc(noStageToken) + '" ' + (selId === noStageToken ? 'selected' : '') + '>— Aucune scène pour cette date —</option>'
        : '<option value="" ' + (!selId ? 'selected' : '') + '>— Aucune scène All Stage —</option>';
      return head + scenes.map(function (s) {
        var m = s.metrics || {};
        return '<option value="' + esc(s.id) + '" ' + (selId === s.id ? 'selected' : '') + '>' + esc(s.name) + ' (' + (m.width || 0) + '×' + (m.depth || 0) + 'm · ' + (m.elementCount || 0) + ' obj)</option>';
      }).join('');
    };
    var allDates = (tour.dates || []).filter(function (d) { return d && d.status !== 'cancelled'; });
    var dates = allDates.filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });
    var targetDate = activeDateId ? allDates.find(function (d) { return d.id === activeDateId; }) : null;
    var rawDateOverride = '';
    if (targetDate && targetDate.id) {
      rawDateOverride = (typeof targetDate.selectedStageId === 'string' && targetDate.selectedStageId)
        ? targetDate.selectedStageId
        : (cfg.byDate && cfg.byDate[targetDate.id] ? cfg.byDate[targetDate.id] : '');
    }
    var sampleAlerts = [];
    if (targetDate) {
      var dRes = SE().resolveStageForDate(tour, targetDate);
      if (dRes && !dRes.missingLocal) {
        var dCompat = SD().checkVenueCompatibility(dRes.metrics || SD().computeStageMetrics(dRes), targetDate);
        if (!dCompat.ok) {
          sampleAlerts.push({ level: dCompat.level, text: (targetDate.city || 'Date') + ' (' + dCompat.venueLabel + ') — ' + dCompat.issues[0] + ' ' + (dCompat.suggestions[0] || '') });
        }
      }
    } else {
      var checkedKinds = {};
      dates.forEach(function (d) {
        var kind = SE().classifyVenueCategory(d);
        if (checkedKinds[kind]) return;
        checkedKinds[kind] = true;
        var resolved = SE().resolveStageForDate(tour, d);
        if (!resolved || resolved.missingLocal) return;
        var compat = SD().checkVenueCompatibility(resolved.metrics || SD().computeStageMetrics(resolved), d);
        if (!compat.ok) {
          sampleAlerts.push({ level: compat.level, text: d.city + ' (' + compat.venueLabel + ') — ' + compat.issues[0] + ' ' + (compat.suggestions[0] || '') });
        }
      });
    }
    var activeScene = SE().resolveStageForDate(tour, targetDate || 'salle');
    var activeMetrics = activeScene && activeScene.metrics ? activeScene.metrics : null;
    var scopeSelectHtml = allDates.length > 0 ? [
      '  <div>',
      '    <label class="field-label" for="at31-stage-date-scope">Date ciblée pour la scène</label>',
      '    <select id="at31-stage-date-scope" class="select-field">',
      '      <option value="" ' + (!targetDate ? 'selected' : '') + '>Modèle tournée (dates sans scène dédiée)</option>',
      allDates.map(function (d) {
        var dOv = (typeof d.selectedStageId === 'string' && d.selectedStageId) || (cfg.byDate && cfg.byDate[d.id]) || '';
        var tag = dOv === noStageToken ? ' • Sans scène' : (dOv ? ' • Perso' : '');
        var vLabel = d.venueName || d.venue || '';
        return '<option value="' + esc(d.id) + '" ' + (targetDate && targetDate.id === d.id ? 'selected' : '') + '>' + esc((d.city || 'Ville') + (d.date ? ' · ' + d.date : '') + (vLabel ? ' — ' + vLabel : '') + tag) + '</option>';
      }).join(''),
      '    </select>',
      '  </div>',
    ].join('') : '';
    return [
      '<div class="at-allstage-box">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <div>',
      '      <div class="at-eyebrow text-sky">All Stage · Scène 3D sur mesure' + (targetDate ? ' · ' + esc(targetDate.city || 'Date') : '') + '</div>',
      '      <div class="text-sm font-extrabold">' + (activeScene ? esc(activeScene.name) : (rawDateOverride === noStageToken ? 'Aucune scène pour cette date' : 'Aucune scène 3D associée')) + '</div>',
      (activeMetrics ? '      <div class="text-xs text-muted mono">' + activeMetrics.width + '×' + activeMetrics.depth + '×' + activeMetrics.height + 'm · ' + (activeMetrics.surfaceArea || 0) + 'm² · ' + (activeMetrics.crewRequired || 0) + ' tech. · +' + fmtC(activeMetrics.costPerShow || 0) + '/show</div>' : ''),
      '    </div>',
      '    <div class="flex-row flex-wrap" style="gap:6px">',
      (activeScene && !activeScene.missingLocal ? '      <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-open-allstage" data-kind="open_scene" data-id="' + esc(activeScene.id) + '">Modifier 3D</button>' : ''),
      '      <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-open-allstage" data-kind="new_for_tour">Créer une scène</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-open-allstage" data-kind="pick_library">Bibliothèque</button>',
      '    </div>',
      '  </div>',
      scopeSelectHtml,
      (targetDate ? [
        '  <div class="stack-xs">',
        '    <div class="flex-between flex-wrap" style="gap:6px">',
        '      <label class="field-label" for="at31-stage-date-assign" style="margin:0">Scène de cette date (' + esc(targetDate.city || targetDate.id) + ')</label>',
        (rawDateOverride ? '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-stage-date-reset" data-id="' + esc(targetDate.id) + '">Revenir au défaut</button>' : ''),
        '    </div>',
        '    <select id="at31-stage-date-assign" class="select-field" data-date-id="' + esc(targetDate.id) + '">' + opts(rawDateOverride, true) + '</select>',
        '    <div class="text-xs text-muted">' + (rawDateOverride ? 'Configuration indépendante enregistrée pour cette date uniquement.' : 'Cette date hérite actuellement du modèle tournée.') + '</div>',
        '  </div>',
      ].join('') : [
        '  <div class="flex-row" style="gap:6px">',
        '    <button type="button" class="btn btn-sm ' + (cfg.mode !== 'category' ? 'btn-primary' : 'btn-subtle') + ' btn-interactive" style="flex:1" data-action="at31-stage-mode" data-mode="single">Scène unique</button>',
        '    <button type="button" class="btn btn-sm ' + (cfg.mode === 'category' ? 'btn-primary' : 'btn-subtle') + ' btn-interactive" style="flex:1" data-action="at31-stage-mode" data-mode="category">Par lieu (Salles/Stades/Festivals)</button>',
        '  </div>',
        (cfg.mode !== 'category' ? [
          '  <div><label class="field-label" for="at31-stage-slot-default">Scène principale</label><select id="at31-stage-slot-default" class="select-field" data-slot="default">' + opts(cfg.defaultStageId, false) + '</select></div>',
        ].join('') : [
          '  <div class="grid-3">',
          '    <div><label class="field-label" for="at31-stage-slot-salle">Salles</label><select id="at31-stage-slot-salle" class="select-field" data-slot="salle">' + opts(cfg.byCategory.salle, false) + '</select></div>',
          '    <div><label class="field-label" for="at31-stage-slot-stade">Stades</label><select id="at31-stage-slot-stade" class="select-field" data-slot="stade">' + opts(cfg.byCategory.stade, false) + '</select></div>',
          '    <div><label class="field-label" for="at31-stage-slot-festival">Festivals</label><select id="at31-stage-slot-festival" class="select-field" data-slot="festival">' + opts(cfg.byCategory.festival, false) + '</select></div>',
          '  </div>',
        ].join('')),
      ].join('')),
      sampleAlerts.length > 0
        ? sampleAlerts.map(function (a) {
            return '<div class="at-allstage-alert is-' + a.level + '">⚠ ' + esc(a.text) + '</div>';
          }).join('')
        : (activeScene ? '<div class="at-allstage-alert is-ok">✓ Scène compatible ' + (targetDate ? 'avec cette date.' : 'avec les lieux planifiés de cette tournée.') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStagePromptModal(bridge, ui, tour) {
    if (!ui || !ui.at31StagePromptOpen || !tour) return '';
    return [
      '<div class="at-stage-prompt-backdrop" role="dialog" aria-modal="true" aria-label="Configurer la scène dans All Stage">',
      '  <div class="at-stage-prompt-card">',
      '    <div class="at-eyebrow text-sky">All Ticket × All Stage</div>',
      '    <h3 class="at-title-md">Configurer votre scène 3D</h3>',
      '    <p class="text-sm text-muted" style="line-height:1.5;margin:0">Votre tournée est prête à être configurée ! Vous pouvez maintenant concevoir votre propre scène dans All Stage ou sélectionner une création existante.</p>',
      '    <div class="stack-xs" style="margin-top:4px">',
      '      <button type="button" class="btn btn-primary btn-interactive w-full" style="min-height:42px" data-action="at31-open-allstage" data-kind="new_for_tour">Créer une scène</button>',
      '      <button type="button" class="btn btn-subtle btn-interactive w-full" style="min-height:42px" data-action="at31-open-allstage" data-kind="pick_library">Choisir une scène existante</button>',
      '      <button type="button" class="btn btn-subtle btn-interactive w-full" style="min-height:38px" data-action="at31-stage-prompt-later">Continuer ultérieurement</button>',
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderStep4Workspace(bridge, state, ui, tour, at) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;
    var movie = D().ShowEngine.ensureMovieProject(tour, at);
    var playedForFilm = (tour.dates || []).filter(function (d) { return d.status === 'played'; });
    var movie3D = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'smartphone',
      compact: true,
      priority: 2,
      hint: 'Captation 3D',
      config: {
        artist: movie.enabled ? movie.filmName : tour.name,
        accentColor: movie.enabled ? '#f59e0b' : '#64748b',
      },
    });
    return [
      '<div class="allticket-card stack-md">',
      '  <div class="at-split-2d3d">',
      '    <div class="stack-sm">',
      '      <div>',
      '        <div class="at-eyebrow text-amber">Captation cinéma · Optionnel</div>',
      '        <h3 class="at-title-lg" style="margin-top:4px">Film de tournée</h3>',
      '        <p class="text-xs text-muted" style="margin-top:4px;line-height:1.45">Documentaire ou concert 4K sans aucune incidence bloquante si désactivé.</p>',
      '      </div>',
      '      <div>',
      '        <button type="button" class="btn btn-sm ' + (movie.enabled ? 'btn-emerald' : 'btn-subtle') + ' btn-interactive" style="min-height:40px" data-action="at31-toggle-movie">' + (movie.enabled ? 'Projet Film activé ✓' : 'Activer un projet Film') + '</button>',
      '      </div>',
      '    </div>',
      '    <div class="at-stage-panel">' + movie3D + '</div>',
      '  </div>',
      movie.enabled ? [
        '<form id="at31-wiz-step4-form" class="stack-sm">',
        '  <div class="grid-2">',
        '    <div><label class="field-label" for="at31-m-name">Titre du film / documentaire</label><input id="at31-m-name" class="input-field" type="text" maxlength="72" value="' + esc(movie.filmName) + '" /></div>',
        '    <div><label class="field-label" for="at31-m-tier">Niveau audiovisuel</label><select id="at31-m-tier" class="select-field">',
        '      <option value="docu_light" ' + (movie.productionTier === 'docu_light' ? 'selected' : '') + '>Documentaire Caméras Légères</option>',
        '      <option value="cinema_4k" ' + (movie.productionTier === 'cinema_4k' ? 'selected' : '') + '>Captation Concert Cinéma 4K</option>',
        '      <option value="imax_world" ' + (movie.productionTier === 'imax_world' ? 'selected' : '') + '>Superproduction IMAX Monde</option>',
        '    </select></div>',
        '  </div>',
        '  <div class="grid-2">',
        '    <div><label class="field-label" for="at31-m-budget">Budget production audiovisuelle (€)</label><input id="at31-m-budget" class="input-field" type="number" min="300" max="150000" step="100" value="' + toInt(movie.audiovisualBudget, 1800) + '" /></div>',
        '    <div><label class="field-label" for="at31-m-strat">Stratégie de sortie</label><select id="at31-m-strat" class="select-field">',
        '      <option value="streaming_platform" ' + (movie.releaseStrategy === 'streaming_platform' ? 'selected' : '') + '>Plateforme Streaming Globale</option>',
        '      <option value="festival_premiere" ' + (movie.releaseStrategy === 'festival_premiere' ? 'selected' : '') + '>Avant-Première Festival</option>',
        '      <option value="cinema_event" ' + (movie.releaseStrategy === 'cinema_event' ? 'selected' : '') + '>Événement Salles de Cinéma</option>',
        '    </select></div>',
        '  </div>',
        '  <div class="at-row" style="border-top:1px solid rgba(255,255,255,0.08);border-bottom:none">',
        '    <div class="text-xs"><strong>Dates captées :</strong> ' + movie.filmedDateIds.length + ' concert(s) · ' + (movie.released ? ('Sorti (+' + fmtC(movie.revenueGenerated) + ' · +' + fmtN(movie.fansGenerated) + ' fans)') : (playedForFilm.length > 0 ? 'Prêt pour montage et sortie' : 'Joue au moins 1 concert')) + '</div>',
        (!movie.released && playedForFilm.length > 0 ? '<button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-release-movie">Sortir le film</button>' : ''),
        '  </div>',
        '  <div class="flex-between">',
        '    <button type="button" class="btn btn-subtle btn-interactive" data-action="at31-step" data-step="3">← Schedule</button>',
        '    <button type="submit" class="btn btn-primary btn-interactive" style="min-height:44px">Enregistrer → Tickets</button>',
        '  </div>',
        '</form>',
      ].join('') : [
        '<div class="flex-between">',
        '  <button type="button" class="btn btn-subtle btn-interactive" data-action="at31-step" data-step="3">← Schedule</button>',
        '  <button type="button" class="btn btn-primary btn-interactive" style="min-height:44px" data-action="at31-step" data-step="5">Continuer → Tickets</button>',
        '</div>',
      ].join(''),
      '</div>',
    ].join('');
  }

  function renderStep6Workspace(bridge, state, ui, tour, at) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;
    var analytics = E().TourAnalytics.computeSummary(bridge, state, tour, at);
    var ledger = analytics.ledger;
    var prodCfg = D().ShowEngine.ensureShowConfig(tour, at);
    var sampleBlocks = D().ScheduleEngine.getBlocksForDate(tour, ui.at31ScheduleDateId || null);
    var setEntries = D().SetlistEngine.getEntriesForDate(tour, null, state);
    var setMetrics = D().SetlistEngine.computeMetrics(setEntries, state, prodCfg);
    var rosEval = D().ScheduleEngine.evaluateSchedule(sampleBlocks, setMetrics.totalDurationMin, 350);
    var movie = D().ShowEngine.ensureMovieProject(tour, at);

    var awardLevel = ledger.netProfit >= 150000 ? 'diamond' : (ledger.netProfit >= 40000 ? 'platinum' : (analytics.playedCount >= 5 ? 'gold' : 'silver'));
    var trophy3D = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'trophy',
      compact: true,
      priority: 3,
      hint: 'Trophée de tournée',
      config: {
        level: awardLevel,
        title: tour.name,
        subtitle: analytics.playedCount + ' CONCERTS · ' + fmtN(ledger.totalAttendancePlayed) + ' FANS',
        accentColor: '#facc15',
      },
    });

    var summaryCard = [
      '<div class="allticket-card stack-md">',
      '  <div class="at-split-2d3d">',
      '    <div class="stack-xs">',
      '      <div class="at-eyebrow">Bilan exécutif & Certification</div>',
      '      <h3 class="at-title-lg">' + esc(tour.name) + '</h3>',
      '      <div class="mono text-xs font-bold ' + (ledger.overBudgetRisk ? 'text-rose' : 'text-emerald') + '">' + (ledger.overBudgetRisk ? '⚠ Budget sous tension' : '✓ Équilibre validé') + ' · Movie ' + (movie.enabled ? 'Actif' : 'Off') + '</div>',
      '    </div>',
      '    <div class="at-stage-panel">' + trophy3D + '</div>',
      '  </div>',
      '  <div class="at-kpi-strip">',
      '    <div class="at-kpi-cell"><span class="at-kpi-name">Dates</span><span class="at-kpi-val">' + analytics.totalDates + '</span><span class="at-kpi-sub">' + analytics.countriesCount + ' pays · ' + analytics.citiesCount + ' villes</span></div>',
      '    <div class="at-kpi-cell"><span class="at-kpi-name">Setlist & RoS</span><span class="at-kpi-val text-amber">' + rosEval.score + '/100</span><span class="at-kpi-sub">' + setMetrics.count + ' titres · ' + setMetrics.totalDurationMin + ' min</span></div>',
      '    <div class="at-kpi-cell"><span class="at-kpi-name">Revenus projetés</span><span class="at-kpi-val text-sky">' + fmtC(ledger.projectedTotalRev) + '</span><span class="at-kpi-sub">' + fmtN(ledger.projectedTotalAttendance) + ' places</span></div>',
      '    <div class="at-kpi-cell"><span class="at-kpi-name">Net projeté</span><span class="at-kpi-val ' + (ledger.projectedNetProfit >= 0 ? 'text-emerald' : 'text-rose') + '">' + (ledger.projectedNetProfit >= 0 ? '+' : '') + fmtC(ledger.projectedNetProfit) + '</span><span class="at-kpi-sub">Budget ' + fmtC(ledger.plannedBudget) + '</span></div>',
      '  </div>',
      '</div>',
    ].join('');

    return '<div class="stack-md">' + summaryCard + renderReportsTab(bridge, state, ui, tour, at) + '</div>';
  }

  function renderBookingTab(bridge, state, ui, tour) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;

    var cities = bridge.getAllCities ? bridge.getAllCities(state) : [];
    var selCityId = ui.selectedCityId || (cities[0] && cities[0].id) || 'city_paris';
    var matrix = D().VenueEngine.getComparisonMatrix(bridge, state, tour, selCityId);
    var routeStats = D().RoutePlanner.analyzeRoute(bridge, state, tour.dates);

    var searchQ = (ui.at31BookingSearch || '').trim().toLowerCase();
    var statusFilter = ui.at31BookingFilter || 'all';
    var allDates = Array.isArray(tour.dates) ? tour.dates.filter(function (d) { return d.status !== 'cancelled'; }) : [];
    var filtered = allDates.filter(function (d) {
      if (statusFilter === 'scheduled' && d.status !== 'scheduled' && d.status !== 'postponed') return false;
      if (statusFilter === 'played' && d.status !== 'played') return false;
      if (searchQ) {
        var hay = (d.city + ' ' + d.country + ' ' + d.venueName).toLowerCase();
        if (hay.indexOf(searchQ) === -1) return false;
      }
      return true;
    });

    var pageSize = 20;
    var totalPages = Math.max(1, Math.ceil(filtered.length / pageSize));
    var curPage = clamp(toInt(ui.at31BookingPage, 1), 1, totalPages);
    ui.at31BookingPage = curPage;
    var pageItems = filtered.slice((curPage - 1) * pageSize, curPage * pageSize);

    var nextAvailableDay = allDates.length > 0
      ? Math.max.apply(null, allDates.map(function (d) { return d.dayOffset || 0; })) + 2
      : (state.artist.dayOffset + 3);

    return [
      '<div class="stack-md">',
      // Smart Auto-Booking 1..200+ dates + RoutePlanner card
      '  <div class="allticket-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="at-eyebrow text-sky">Auto-Booking & Itinéraire</div>',
      '        <h3 class="at-title-md">Planificateur intelligent (1 à 200+ dates)</h3>',
      '      </div>',
      '      <button type="button" class="btn btn-sm btn-emerald btn-interactive" style="min-height:40px" data-action="at31-optimize-route">Optimiser route (' + routeStats.efficiencyScore + '/100)</button>',
      '    </div>',
      '    <form id="at31-autobook-form" class="grid-3">',
      '      <div><label class="field-label" for="at31-ab-count">Nombre de dates</label><input id="at31-ab-count" class="input-field" type="number" min="1" max="240" value="15" /></div>',
      '      <div><label class="field-label" for="at31-ab-cont">Zone / Continent</label><select id="at31-ab-cont" class="select-field">',
      '        <option value="all">Monde entier</option>',
      '        <option value="Europe">Europe</option>',
      '        <option value="Amérique du Nord">Amérique du Nord</option>',
      '        <option value="Amérique du Sud">Amérique du Sud</option>',
      '        <option value="Asie">Asie</option>',
      '        <option value="Afrique">Afrique</option>',
      '        <option value="Océanie">Océanie</option>',
      '      </select></div>',
      '      <div><label class="field-label" for="at31-ab-scale">Taille des salles</label><select id="at31-ab-scale" class="select-field">',
      '        <option value="auto">Automatique (selon ta notoriété)</option>',
      '        <option value="club">Clubs (300 – 1 200)</option>',
      '        <option value="theater">Théâtres & Halls (1 500 – 5 000)</option>',
      '        <option value="arena">Arenas (10 000 – 22 000)</option>',
      '        <option value="stadium">Stades (40 000 – 80 000+)</option>',
      '      </select></div>',
      '      <div><label class="field-label" for="at31-ab-gap">Espacement (jours)</label><input id="at31-ab-gap" class="input-field" type="number" min="1" max="14" value="2" /></div>',
      '      <div><label class="field-label" for="at31-ab-mode">Mode</label><select id="at31-ab-mode" class="select-field"><option value="append">Ajouter à la suite</option><option value="replace">Remplacer dates non jouées</option></select></div>',
      '      <div style="display:flex;align-items:flex-end"><button type="submit" class="btn btn-primary btn-interactive w-full" style="min-height:42px">Générer les dates</button></div>',
      '    </form>',
      renderWorldRouteSvg(bridge, state, tour),
      routeStats.tightTurnarounds > 0 ? '<div class="text-xs text-amber">⚠ ' + routeStats.tightTurnarounds + ' enchaînement(s) géographiquement serré(s) : clique sur « Optimiser route » pour réduire les trajets.</div>' : '',
      '  </div>',

      // Manual City & Venue Comparison Matrix
      '  <div class="allticket-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="at-eyebrow text-sky">Booking manuel</div>',
      '        <h3 class="at-title-md">Salles disponibles par ville</h3>',
      '      </div>',
      '      <select id="at31-city-select" class="select-field" style="max-width:240px">',
      cities.map(function (c) {
        return '<option value="' + esc(c.id) + '" ' + (c.id === selCityId ? 'selected' : '') + '>' + esc(c.name) + ' (' + esc(c.country) + ')</option>';
      }).join(''),
      '      </select>',
      '    </div>',
      '    <div class="grid-2">',
      matrix.map(function (v) {
        return [
          '<div class="allticket-subcard stack-xs">',
          '  <div class="flex-between">',
          '    <strong class="text-sm">' + esc(v.name) + '</strong>',
          '    <span class="mono text-xs text-sky">Prestige ' + v.prestige + '</span>',
          '  </div>',
          '  <div class="text-xs text-muted">' + esc(v.scaleLabel) + ' · Cap. ' + fmtN(v.capacity) + ' · ' + esc(v.availability) + '</div>',
          '  <div class="text-xs mono">Location -' + fmtC(v.rentalCost) + ' · Tarif ' + v.recommendedPrice + ' € · Potentiel <strong class="text-emerald">+' + fmtC(v.potentialRevenue) + '</strong></div>',
          '  <button type="button" class="btn btn-sm btn-primary btn-interactive w-full" style="min-height:40px" data-action="at31-book-venue" data-city="' + esc(v.cityId) + '" data-venue="' + esc(v.venueId) + '" data-price="' + v.recommendedPrice + '" data-day="' + nextAvailableDay + '">Booker (+' + fmtC(v.estNet) + ' est.)</button>',
          '</div>',
        ].join('');
      }).join(''),
      '    </div>',
      '  </div>',

      // Paginated Stop List (Hairline clean rows)
      '  <div class="allticket-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <h3 class="at-title-md">Calendrier des dates (' + filtered.length + ' / ' + allDates.length + ')</h3>',
      '      <div class="flex-row flex-wrap" style="gap:6px">',
      '        <input id="at31-book-search" class="input-field" style="width:155px;min-height:36px;padding:4px 10px" type="search" placeholder="Ville ou salle..." value="' + esc(ui.at31BookingSearch) + '" />',
      '        <select id="at31-book-filter" class="select-field" style="width:118px;min-height:36px;padding:4px 8px">',
      '          <option value="all" ' + (statusFilter === 'all' ? 'selected' : '') + '>Toutes</option>',
      '          <option value="scheduled" ' + (statusFilter === 'scheduled' ? 'selected' : '') + '>À venir</option>',
      '          <option value="played" ' + (statusFilter === 'played' ? 'selected' : '') + '>Jouées</option>',
      '        </select>',
      '      </div>',
      '    </div>',
      pageItems.length === 0 ? '<div class="allticket-empty text-sm">Aucune date pour ce filtre. Utilise l’Auto-Booking ou le comparateur ci-dessus.</div>' : [
        '<div class="at-row-list">',
        pageItems.map(function (d) {
          var isPlayed = d.status === 'played';
          var sold = d.report ? d.report.attendance : (d.ticketsSold || 0);
          var fill = d.capacity > 0 ? Math.round((sold / d.capacity) * 100) : 0;
          return [
            '<div class="at-row flex-wrap" style="gap:8px">',
            '  <div style="min-width:190px">',
            '    <div class="text-xs font-bold ' + (isPlayed ? 'text-emerald' : 'text-sky') + '">' + esc(bridge.formatShortDate(d.dayOffset)) + ' · ' + esc(d.city) + ', ' + esc(d.country) + '</div>',
            '    <div class="text-sm font-extrabold">' + esc(d.venueName) + '</div>',
            '    <div class="text-xs mono text-muted">' + fmtN(sold) + '/' + fmtN(d.capacity) + ' (' + fill + '%) · ' + d.ticketPrice + ' €' + (d.report ? (' · Net ' + (d.report.netProfit >= 0 ? '+' : '') + fmtC(d.report.netProfit)) : '') + '</div>',
            '  </div>',
            '  <div class="flex-row flex-wrap" style="gap:5px">',
            !isPlayed ? [
              '<button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-sim-one" data-id="' + esc(d.id) + '">Jouer</button>',
              '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-open-stop-schedule" data-id="' + esc(d.id) + '">Planning</button>',
              '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-open-stop-setlist" data-id="' + esc(d.id) + '">Setlist</button>',
              '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-edit-date" data-id="' + esc(d.id) + '">Éditer</button>',
              '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-duplicate-date" data-id="' + esc(d.id) + '" title="Dupliquer">+</button>',
              '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-remove-date" data-id="' + esc(d.id) + '" title="Supprimer">×</button>',
            ].join('') : '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-open-report" data-id="' + esc(d.id) + '">Rapport</button>',
            '  </div>',
            '</div>',
          ].join('');
        }).join(''),
        '</div>',
      ].join(''),
      totalPages > 1 ? [
        '<div class="flex-between" style="padding-top:6px">',
        '  <button type="button" class="btn btn-sm btn-subtle btn-interactive" ' + (curPage <= 1 ? 'disabled' : '') + ' data-action="at31-booking-page" data-page="' + (curPage - 1) + '">← Précédent</button>',
        '  <span class="text-xs mono text-muted">Page ' + curPage + ' / ' + totalPages + '</span>',
        '  <button type="button" class="btn btn-sm btn-subtle btn-interactive" ' + (curPage >= totalPages ? 'disabled' : '') + ' data-action="at31-booking-page" data-page="' + (curPage + 1) + '">Suivant →</button>',
        '</div>',
      ].join('') : '',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderScheduleTab(bridge, state, ui, tour) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var dates = (tour.dates || []).filter(function (d) { return d.status !== 'cancelled'; });
    var activeDateId = ui.at31ScheduleDateId;
    if (activeDateId && !dates.some(function (d) { return d.id === activeDateId; })) activeDateId = '';
    var selectedDate = dates.find(function (d) { return d.id === activeDateId; }) || dates.find(function (d) { return d.status === 'scheduled'; }) || dates[0] || null;
    var effectiveDateId = activeDateId || (selectedDate ? selectedDate.id : '');

    var blocks = D().ScheduleEngine.getBlocksForDate(tour, effectiveDateId);
    var setEntries = D().SetlistEngine.getEntriesForDate(tour, effectiveDateId, state);
    var setMetrics = D().SetlistEngine.computeMetrics(setEntries, state, tour.productionConfig);
    var ros = D().ScheduleEngine.evaluateSchedule(blocks, setMetrics.totalDurationMin, 350);
    var editingBlock = ui.at31EditingBlockId ? blocks.find(function (b) { return b.id === ui.at31EditingBlockId; }) : null;

    return [
      '<div class="stack-md">',
      // Run of Show Score + Date Picker + Tools
      '  <div class="allticket-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="at-eyebrow text-sky">Moteur horaire · Run of Show</div>',
      '        <h3 class="at-title-md">Organisation : <span class="' + (ros.score >= 80 ? 'text-emerald' : (ros.score >= 60 ? 'text-amber' : 'text-rose')) + '">' + ros.score + '/100</span> · ' + esc(ros.statusLabel) + '</h3>',
      '      </div>',
      '      <select id="at31-sched-date-sel" class="select-field" style="max-width:250px">',
      '        <option value="" ' + (!activeDateId ? 'selected' : '') + '>Planning courant' + (selectedDate ? (' (' + esc(selectedDate.city) + ')') : '') + '</option>',
      dates.slice(0, 80).map(function (d) {
        return '<option value="' + esc(d.id) + '" ' + (activeDateId === d.id ? 'selected' : '') + '>' + esc(bridge.formatShortDate(d.dayOffset)) + ' · ' + esc(d.city) + ' (' + esc(d.venueName) + ')</option>';
      }).join(''),
      '      </select>',
      '    </div>',
      '    <div class="at-kpi-strip">',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Concert</span><span class="at-kpi-val">' + ros.concertDurMin + ' min</span><span class="at-kpi-sub">Setlist ' + setMetrics.totalDurationMin + 'm</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Amplitude</span><span class="at-kpi-val">' + ros.daySpanHours + ' h</span><span class="at-kpi-sub">' + blocks.length + ' créneaux</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Balance</span><span class="at-kpi-val ' + (ros.checklist.hasSoundcheck ? 'text-emerald' : 'text-amber') + '">' + (ros.checklist.hasSoundcheck ? 'OK' : 'Absente') + '</span><span class="at-kpi-sub">Soundcheck</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Repos</span><span class="at-kpi-val ' + (ros.checklist.hasRestOrPrep ? 'text-emerald' : 'text-amber') + '">' + (ros.checklist.hasRestOrPrep ? 'OK' : 'Absent') + '</span><span class="at-kpi-sub">Récupération</span></div>',
      '    </div>',
      ros.warnings.length > 0 ? [
        '<div class="stack-xs" style="padding:8px 12px;border-radius:12px;background:rgba(245,158,11,0.08);border:1px solid rgba(245,158,11,0.28)">',
        ros.warnings.map(function (w) { return '<div class="text-xs text-amber">⚠ ' + esc(w) + '</div>'; }).join(''),
        '</div>',
      ].join('') : '',
      '    <div class="flex-row flex-wrap" style="gap:6px">',
      '      <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-sched-new-toggle">' + (ui.at31ShowBlockForm ? 'Fermer formulaire' : '+ Ajouter créneau') + '</button>',
      '      <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-sched-sync-setlist" data-date="' + esc(effectiveDateId) + '">Sync Setlist (' + setMetrics.totalDurationMin + 'm)</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-shift-all" data-date="' + esc(effectiveDateId) + '" data-delta="30">+30m</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-shift-all" data-date="' + esc(effectiveDateId) + '" data-delta="-15">-15m</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-batch-copy" data-date="' + esc(effectiveDateId) + '">Appliquer partout</button>',
      '    </div>',
      '  </div>',

      // Templates Strip (7 official templates)
      '  <div class="allticket-card stack-xs">',
      '    <div class="at-eyebrow">7 modèles prédéfinis</div>',
      '    <div class="quick-chip-row">',
      D().SCHEDULE_TEMPLATES.map(function (tpl) {
        return '<button type="button" class="quick-chip-btn btn-interactive" data-action="at31-apply-template" data-template="' + tpl.id + '" data-date="' + esc(effectiveDateId) + '" data-scope="date">' + esc(tpl.label) + '</button>';
      }).join(''),
      '    </div>',
      '  </div>',

      // Add/Edit Block Form
      (ui.at31ShowBlockForm || editingBlock) ? [
        '<form id="at31-sched-block-form" class="allticket-card stack-sm" data-date="' + esc(effectiveDateId) + '">',
        '  <div class="text-sm font-extrabold">' + (editingBlock ? 'Modifier le bloc horaire' : 'Nouveau bloc dans la timeline') + '</div>',
        '  <div class="grid-3">',
        '    <div><label class="field-label" for="at31-sb-start">Début</label><input id="at31-sb-start" class="input-field" type="time" value="' + esc(editingBlock ? editingBlock.start : '15:00') + '" required /></div>',
        '    <div><label class="field-label" for="at31-sb-end">Fin</label><input id="at31-sb-end" class="input-field" type="time" value="' + esc(editingBlock ? editingBlock.end : '16:15') + '" required /></div>',
        '    <div><label class="field-label" for="at31-sb-cat">Catégorie (14)</label><select id="at31-sb-cat" class="select-field">',
        D().SCHEDULE_CATEGORIES.map(function (c) {
          return '<option value="' + c.id + '" ' + (editingBlock && editingBlock.category === c.id ? 'selected' : '') + '>' + esc(c.label) + '</option>';
        }).join(''),
        '    </select></div>',
        '  </div>',
        '  <div class="grid-2">',
        '    <div><label class="field-label" for="at31-sb-title">Titre de l’activité</label><input id="at31-sb-title" class="input-field" type="text" maxlength="64" required value="' + esc(editingBlock ? editingBlock.title : '') + '" placeholder="Ex : Soundcheck façade & in-ear" /></div>',
        '    <div><label class="field-label" for="at31-sb-loc">Lieu / Zone</label><input id="at31-sb-loc" class="input-field" type="text" maxlength="48" value="' + esc(editingBlock ? editingBlock.location : '') + '" placeholder="Ex : Scène principale" /></div>',
        '  </div>',
        '  <div class="grid-2">',
        '    <div><label class="field-label" for="at31-sb-prio">Priorité</label><select id="at31-sb-prio" class="select-field"><option value="normal" ' + (editingBlock && editingBlock.priority === 'normal' ? 'selected' : '') + '>Normale</option><option value="high" ' + (editingBlock && editingBlock.priority === 'high' ? 'selected' : '') + '>Haute</option><option value="critical" ' + (editingBlock && editingBlock.priority === 'critical' ? 'selected' : '') + '>Critique</option></select></div>',
        '    <div><label class="field-label" for="at31-sb-notes">Notes opérationnelles</label><input id="at31-sb-notes" class="input-field" type="text" maxlength="100" value="' + esc(editingBlock ? editingBlock.notes : '') + '" /></div>',
        '  </div>',
        '  <div class="flex-between">',
        '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-cancel-edit">Annuler</button>',
        '    <button type="submit" class="btn btn-sm btn-primary btn-interactive">' + (editingBlock ? 'Mettre à jour' : 'Ajouter à la timeline') + '</button>',
        '  </div>',
        '</form>',
      ].join('') : '',

      // Vertical Hourly Timeline
      '  <div class="allticket-card">',
      blocks.length === 0 ? '<div class="allticket-empty text-sm">Aucun bloc planifié pour cette date. Clique sur un modèle ci-dessus.</div>' : [
        '<div class="allticket-timeline">',
        blocks.map(function (b, idx) {
          var meta = D().ScheduleEngine.getCategoryMeta(b.category);
          return [
            '<div class="allticket-timeline-item" style="border-left:3px solid ' + meta.color + '">',
            '  <span class="allticket-timeline-dot" style="background:' + meta.color + '"></span>',
            '  <div class="flex-between flex-wrap" style="gap:6px">',
            '    <div>',
            '      <div class="text-xs mono font-bold" style="color:' + meta.color + '">' + esc(b.start) + ' → ' + esc(b.end) + ' · ' + esc(meta.label) + (b.priority === 'critical' ? ' · CRITIQUE' : '') + '</div>',
            '      <div class="text-sm font-extrabold">' + esc(b.title) + '</div>',
            (b.location || b.notes ? '<div class="text-xs text-muted">' + esc(b.location) + (b.location && b.notes ? ' · ' : '') + esc(b.notes) + '</div>' : ''),
            '    </div>',
            '    <div class="flex-row" style="gap:4px">',
            '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-edit-block" data-id="' + esc(b.id) + '" data-date="' + esc(effectiveDateId) + '">Éditer</button>',
            '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-dup-block" data-id="' + esc(b.id) + '" data-date="' + esc(effectiveDateId) + '" title="Dupliquer">+</button>',
            '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sched-del-block" data-id="' + esc(b.id) + '" data-date="' + esc(effectiveDateId) + '" title="Supprimer">×</button>',
            '    </div>',
            '  </div>',
            '</div>',
          ].join('');
        }).join(''),
        '</div>',
      ].join(''),
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderSetlistTab(bridge, state, ui, tour) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var dates = (tour.dates || []).filter(function (d) { return d.status !== 'cancelled'; });
    var scopeDateId = ui.at31SetlistDateId || '';
    if (scopeDateId && !dates.some(function (d) { return d.id === scopeDateId; })) scopeDateId = '';

    var entries = D().SetlistEngine.getEntriesForDate(tour, scopeDateId || null, state);
    var metrics = D().SetlistEngine.computeMetrics(entries, state, tour.productionConfig);
    var catalog = D().SetlistEngine.getCatalogSongs(state);
    var songsById = {};
    (state.songs || []).forEach(function (s) { songsById[s.id] = s; });

    var searchQ = (ui.at31SetlistSearch || '').trim().toLowerCase();
    var filteredCatalog = catalog.filter(function (s) {
      if (!searchQ) return true;
      return String(s.title || '').toLowerCase().indexOf(searchQ) !== -1;
    }).slice(0, 40);

    var mic3D = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'microphone',
      compact: true,
      priority: 2,
      hint: 'Micro de scène',
      config: { accentColor: '#f59e0b' },
    });

    return [
      '<div class="stack-md">',
      // Metrics & Scope Controls + 3D Microphone
      '  <div class="allticket-card stack-md">',
      '    <div class="at-split-2d3d">',
      '      <div class="stack-sm">',
      '        <div>',
      '          <div class="at-eyebrow text-sky">Setlist de scène (8 à 50 titres)</div>',
      '          <h3 class="at-title-lg" style="margin-top:4px">' + metrics.count + ' / 50 titres</h3>',
      '          <div class="text-xs font-semibold ' + (metrics.meetsStrictMin ? 'text-emerald' : 'text-amber') + '" style="margin-top:2px">' + esc(metrics.statusLabel) + '</div>',
      '        </div>',
      '        <select id="at31-setlist-scope-sel" class="select-field" style="max-width:260px">',
      '          <option value="" ' + (!scopeDateId ? 'selected' : '') + '>Setlist Globale de la Tournée</option>',
      dates.slice(0, 60).map(function (d) {
        var hasCustom = !!(tour.setlistOverrides && tour.setlistOverrides[d.id]);
        return '<option value="' + esc(d.id) + '" ' + (scopeDateId === d.id ? 'selected' : '') + '>' + esc(d.city) + ' (' + esc(bridge.formatShortDate(d.dayOffset)) + ')' + (hasCustom ? ' ★' : '') + '</option>';
      }).join(''),
      '        </select>',
      '      </div>',
      '      <div class="at-stage-panel">' + mic3D + '</div>',
      '    </div>',
      !metrics.meetsStrictMin ? '<div class="text-xs text-amber" style="padding:8px 12px;border-radius:12px;background:rgba(245,158,11,0.08);border:1px solid rgba(245,158,11,0.28)">Règle All Starz : une setlist comporte entre 8 et 50 titres' + (metrics.catalogAvail < 8 ? (' (catalogue actuel : ' + metrics.catalogAvail + ' morceau(x), compose au Studio).') : '. Ajoute des titres ci-dessous.') + '</div>' : '',
      '    <div class="at-kpi-strip">',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Durée</span><span class="at-kpi-val text-sky">' + metrics.totalDurationMin + ' min</span><span class="at-kpi-sub">' + metrics.intermissions + ' pause(s)</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Flow</span><span class="at-kpi-val text-emerald">' + metrics.flowScore + '/100</span><span class="at-kpi-sub">Qualité ' + metrics.avgSongQuality + '/100</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Fatigue voix</span><span class="at-kpi-val">+' + metrics.vocalFatigueLoad + '</span><span class="at-kpi-sub">Prod ' + metrics.productionLoad + '%</span></div>',
      '      <div class="at-kpi-cell"><span class="at-kpi-name">Retard</span><span class="at-kpi-val">' + metrics.overtimeRiskPct + '%</span><span class="at-kpi-sub">Risque timing</span></div>',
      '    </div>',
      '    <div class="flex-row flex-wrap" style="gap:6px">',
      '      <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-sched-sync-setlist" data-date="' + esc(scopeDateId) + '">Sync Schedule</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-setlist-autofill" data-count="12" data-date="' + esc(scopeDateId) + '">Auto-Set 12</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-setlist-autofill" data-count="24" data-date="' + esc(scopeDateId) + '">Auto-Set 24</button>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-setlist-autofill" data-count="50" data-date="' + esc(scopeDateId) + '">50 titres max</button>',
      scopeDateId ? '<button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-setlist-apply-all" data-date="' + esc(scopeDateId) + '">Appliquer partout</button>' : '',
      '    </div>',
      '    <form id="at31-setlist-preset-form" class="flex-row flex-wrap" style="gap:6px" data-date="' + esc(scopeDateId) + '">',
      '      <input id="at31-sl-preset-name" class="input-field" style="flex:1;min-width:150px;min-height:38px" type="text" maxlength="36" placeholder="Nom d’un preset (ex: Set Stade Europe)..." required />',
      '      <button type="submit" class="btn btn-sm btn-subtle btn-interactive" style="min-height:38px">Sauver preset</button>',
      '    </form>',
      (tour.setlistPresets && tour.setlistPresets.length > 0) ? [
        '<div class="quick-chip-row">',
        tour.setlistPresets.map(function (p) {
          return '<button type="button" class="quick-chip-btn btn-interactive" data-action="at31-setlist-load-preset" data-id="' + esc(p.id) + '" data-date="' + esc(scopeDateId) + '">' + esc(p.name) + ' (' + (p.entries ? p.entries.length : 0) + ')</button>';
        }).join(''),
        '</div>',
      ].join('') : '',
      '  </div>',

      // Ordered Setlist 1..50 (Hairline rows)
      '  <div class="allticket-card stack-xs">',
      '    <div class="at-title-md">Ordre de passage (' + entries.length + ' / 50)</div>',
      entries.length === 0 ? '<div class="allticket-empty text-sm">Aucun titre dans la setlist. Sélectionne tes morceaux dans ton catalogue ci-dessous.</div>' : '<div class="at-row-list">' + entries.map(function (ent, idx) {
        var s = songsById[ent.songId] || { title: 'Titre catalogue', durationSec: 190, quality: 55 };
        var durMin = ((s.durationSec || 190) / 60).toFixed(1);
        return [
          '<div class="at-row flex-wrap" style="gap:6px">',
          '  <div class="flex-row" style="gap:8px;min-width:170px">',
          '    <span class="mono text-xs font-extrabold text-sky" style="width:22px">' + (idx + 1) + '.</span>',
          '    <div>',
          '      <div class="text-sm font-bold">' + esc(s.title) + '</div>',
          '      <div class="text-xs mono text-muted">' + durMin + 'm · Qualité ' + (s.quality || 55) + (ent.acoustic ? ' · Acoustique' : '') + (ent.medley ? ' · Medley' : '') + '</div>',
          '    </div>',
          '  </div>',
          '  <div class="flex-row flex-wrap" style="gap:4px">',
          '    <select class="select-field at31-sl-act-sel" style="width:110px;min-height:34px;padding:3px 6px;font-size:11px" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">',
          D().SETLIST_ACTS.map(function (act) {
            return '<option value="' + act.id + '" ' + (ent.act === act.id ? 'selected' : '') + '>' + esc(act.label) + '</option>';
          }).join(''),
          '    </select>',
          '    <button type="button" class="btn btn-sm ' + (ent.acoustic ? 'btn-emerald' : 'btn-subtle') + ' btn-interactive" data-action="at31-sl-toggle" data-field="acoustic" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">Acoust.</button>',
          '    <button type="button" class="btn btn-sm ' + (ent.medley ? 'btn-primary' : 'btn-subtle') + ' btn-interactive" data-action="at31-sl-toggle" data-field="medley" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">Medley</button>',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sl-move" data-dir="up" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">↑</button>',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sl-move" data-dir="down" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">↓</button>',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-sl-remove" data-idx="' + idx + '" data-date="' + esc(scopeDateId) + '">×</button>',
          '  </div>',
          '</div>',
        ].join('');
      }).join('') + '</div>',
      '  </div>',

      // Catalog picker to add songs
      '  <div class="allticket-card stack-xs">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div class="at-title-md">Catalogue (' + catalog.length + ' titres)</div>',
      '      <input id="at31-sl-search" class="input-field" style="max-width:190px;min-height:36px;padding:4px 10px" type="search" placeholder="Chercher un titre..." value="' + esc(ui.at31SetlistSearch) + '" />',
      '    </div>',
      '    <div class="at-row-list">',
      filteredCatalog.map(function (s) {
        var inCount = entries.filter(function (e) { return e.songId === s.id; }).length;
        return [
          '<div class="at-row">',
          '  <div class="min-w-0">',
          '    <div class="text-xs font-extrabold truncate">' + esc(s.title) + '</div>',
          '    <div class="text-xs mono text-muted">Q ' + (s.quality || 50) + ' · ' + ((s.durationSec || 190) / 60).toFixed(1) + 'm' + (inCount > 0 ? (' · ×' + inCount) : '') + '</div>',
          '  </div>',
          '  <button type="button" class="btn btn-sm btn-primary btn-interactive" ' + (entries.length >= 50 ? 'disabled' : '') + ' data-action="at31-sl-add" data-song="' + esc(s.id) + '" data-date="' + esc(scopeDateId) + '">+ Ajouter</button>',
          '</div>',
        ].join('');
      }).join(''),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderLogisticsTab(bridge, state, ui, tour) {
    if (!tour) return renderNoTourCard(bridge, state);
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var pro = tour.pro || {};
    var transTiers = bridge.TOUR_TRANSPORT_TIERS || [];
    var lodgTiers = bridge.TOUR_LODGING_TIERS || [];

    var spk3D = renderThreeViewport({
      esc: esc,
      type: 'object',
      kind: 'speaker',
      compact: true,
      priority: 2,
      hint: 'Système son',
      config: { accentColor: '#38bdf8' },
    });

    return [
      '<div class="stack-md">',
      '  <div class="allticket-card stack-md">',
      '    <div class="at-split-2d3d">',
      '      <div class="stack-sm">',
      '        <div>',
      '          <div class="at-eyebrow text-sky">Logistique & Santé vocale</div>',
      '          <h3 class="at-title-lg" style="margin-top:4px">Voix ' + (pro.vocalHealth || 100) + '/100 · Moral ' + (pro.crewMorale || 80) + '/100</h3>',
      '        </div>',
      '        <div class="flex-row flex-wrap" style="gap:6px">',
      '          <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-rehearse">Répétition (-220 €)</button>',
      '          <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-vocal-care">Soin vocal (-160 €)</button>',
      '          <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="tour-rest-day">Repos</button>',
      '        </div>',
      '      </div>',
      '      <div class="at-stage-panel">' + spk3D + '</div>',
      '    </div>',
      '    <div class="grid-2">',
      '      <div><label class="field-label" for="tour-trans-sel">Transport par défaut</label><select id="tour-trans-sel" class="select-field">',
      transTiers.map(function (t) {
        return '<option value="' + t.id + '" ' + (tour.defaultTransportTier === t.id ? 'selected' : '') + '>' + esc(t.label) + ' (-' + fmtC(t.costPerStop) + '/étape)</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="tour-lodg-sel">Hébergement par défaut</label><select id="tour-lodg-sel" class="select-field">',
      lodgTiers.map(function (l) {
        return '<option value="' + l.id + '" ' + (tour.defaultLodgingTier === l.id ? 'selected' : '') + '>' + esc(l.label) + ' (-' + fmtC(l.costPerStop) + '/étape)</option>';
      }).join(''),
      '      </select></div>',
      '    </div>',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-toggle-insurance">' + (pro.insuranceEnabled ? 'Assurance Annulation active ✓' : 'Activer assurance') + '</button>',
      '      <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="at31-trigger-event">Événement coulisses</button>',
      '    </div>',
      '  </div>',

      // Crew Market & Active Roster
      '  <div class="allticket-card stack-sm">',
      '    <div class="flex-between">',
      '      <h3 class="at-title-md">Équipe (' + (pro.crew ? pro.crew.length : 0) + ' actif(s))</h3>',
      '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-refresh-market">Actualiser candidats</button>',
      '    </div>',
      (pro.crew && pro.crew.length > 0) ? '<div class="at-row-list">' + pro.crew.map(function (m) {
        return [
          '<div class="at-row">',
          '  <div><div class="text-xs font-extrabold">' + esc(m.name) + '</div><div class="text-xs text-muted">' + esc(m.role) + ' · Niv.' + m.level + ' · ' + m.showsLeft + ' concerts</div></div>',
          '  <div class="flex-row" style="gap:4px"><button type="button" class="btn btn-sm btn-subtle" data-action="tour-renew-crew" data-id="' + esc(m.id) + '">+5</button><button type="button" class="btn btn-sm btn-subtle" data-action="tour-fire-crew" data-id="' + esc(m.id) + '">×</button></div>',
          '</div>',
        ].join('');
      }).join('') + '</div>' : '<div class="text-xs text-muted">Aucun technicien/musicien recruté pour le moment.</div>',
      (pro.crewMarket && pro.crewMarket.length > 0) ? '<div class="at-row-list" style="border-top:1px solid rgba(255,255,255,0.08);padding-top:6px">' + pro.crewMarket.slice(0, 6).map(function (cand) {
        return [
          '<div class="at-row">',
          '  <div><div class="text-xs font-bold">' + esc(cand.name) + '</div><div class="text-xs text-muted mono">' + esc(cand.role) + ' · Niv.' + cand.level + ' · ' + fmtC(cand.hireCost) + '</div></div>',
          '  <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="tour-hire-crew" data-id="' + esc(cand.id) + '">Recruter</button>',
          '</div>',
        ].join('');
      }).join('') + '</div>' : '',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderReportsTab(bridge, state, ui, tour, at) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;
    var hist = Array.isArray(state.tourHistory) ? state.tourHistory : [];

    var played = tour ? (tour.dates || []).filter(function (d) { return d.status === 'played'; }).slice().reverse() : [];
    var pageSize = 15;
    var totalPages = Math.max(1, Math.ceil(played.length / pageSize));
    var curPage = clamp(toInt(ui.at31ReportsPage, 1), 1, totalPages);
    var pageItems = played.slice((curPage - 1) * pageSize, curPage * pageSize);

    var analytics = tour ? E().TourAnalytics.computeSummary(bridge, state, tour, at) : null;

    return [
      '<div class="stack-md">',
      analytics ? [
        '<div class="allticket-card stack-sm">',
        '  <div class="flex-between flex-wrap" style="gap:8px">',
        '    <h3 class="text-base font-extrabold">Bilan analytique — ' + esc(tour.name) + '</h3>',
        analytics.playedCount > 0 ? '<button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="tour-archive">Clôturer & Archiver</button>' : '',
        '  </div>',
        '  <div class="grid-2">',
        analytics.bestStop && analytics.bestStop.report ? '<div class="allticket-subcard"><div class="kpi-label">Meilleure date</div><div class="text-sm font-extrabold">' + esc(analytics.bestStop.city) + ' · ' + esc(analytics.bestStop.venueName) + '</div><div class="text-xs mono text-emerald">+' + fmtC(analytics.bestStop.report.netProfit) + ' · Q ' + analytics.bestStop.report.satisfaction + '/100</div></div>' : '<div class="allticket-subcard text-xs text-muted">Aucune date jouée.</div>',
        analytics.worstStop && analytics.worstStop.report ? '<div class="allticket-subcard"><div class="kpi-label">Date à améliorer</div><div class="text-sm font-extrabold">' + esc(analytics.worstStop.city) + ' · ' + esc(analytics.worstStop.venueName) + '</div><div class="text-xs mono text-amber">' + (analytics.worstStop.report.netProfit >= 0 ? '+' : '') + fmtC(analytics.worstStop.report.netProfit) + ' · Q ' + analytics.worstStop.report.satisfaction + '/100</div></div>' : '<div class="allticket-subcard text-xs text-muted">Comparatif disponible dès 2 concerts joués.</div>',
        '  </div>',
        renderSvgPerfChart(analytics.series, esc),
        '</div>',
        '<div class="allticket-card stack-xs">',
        '  <div class="at-title-md">Rapports par concert (' + played.length + ')</div>',
        pageItems.length === 0 ? '<div class="text-xs text-muted">Joue un concert pour consulter son rapport détaillé.</div>' : '<div class="at-row-list">' + pageItems.map(function (d) {
          var r = d.report || {};
          return [
            '<div class="at-row flex-wrap" style="gap:6px">',
            '  <div>',
            '    <div class="text-xs font-bold text-sky">' + esc(bridge.formatShortDate(d.dayOffset)) + ' · ' + esc(d.city) + '</div>',
            '    <div class="text-sm font-bold">' + esc(d.venueName) + '</div>',
            '    <div class="text-xs mono text-muted">' + fmtN(r.attendance || d.ticketsSold || 0) + ' spectateurs · Q ' + (r.satisfaction || 70) + '/100 · Net ' + (r.netProfit >= 0 ? '+' : '') + fmtC(r.netProfit || 0) + '</div>',
            '  </div>',
            '  <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="tour-open-report" data-id="' + esc(d.id) + '">Inspecter</button>',
            '</div>',
          ].join('');
        }).join('') + '</div>',
        totalPages > 1 ? '<div class="flex-between" style="padding-top:6px"><button type="button" class="btn btn-sm btn-subtle" ' + (curPage <= 1 ? 'disabled' : '') + ' data-action="at31-reports-page" data-page="' + (curPage - 1) + '">← Préc.</button><span class="text-xs mono text-muted">Page ' + curPage + '/' + totalPages + '</span><button type="button" class="btn btn-sm btn-subtle" ' + (curPage >= totalPages ? 'disabled' : '') + ' data-action="at31-reports-page" data-page="' + (curPage + 1) + '">Suiv. →</button></div>' : '',
        '</div>',
      ].join('') : '',

      // Historical tour benchmark comparison
      '<div class="allticket-card stack-xs">',
      '  <div class="at-title-md">Archives & Historique (' + hist.length + ')</div>',
      hist.length === 0 ? '<div class="text-xs text-muted">Tes anciennes tournées clôturées apparaîtront ici.</div>' : '<div class="at-row-list">' + hist.slice(0, 12).map(function (h) {
        var net = h.stats ? h.stats.netProfit : (h.netProfit || 0);
        var shows = h.dates ? h.dates.filter(function (d) { return d.status === 'played'; }).length : 0;
        var att = h.stats ? h.stats.totalAttendance : 0;
        return [
          '<div class="at-row">',
          '  <div><div class="text-sm font-bold">' + esc(h.name) + '</div><div class="text-xs mono text-muted">' + shows + ' dates · ' + fmtN(att) + ' spectateurs</div></div>',
          '  <div class="mono font-extrabold ' + (net >= 0 ? 'text-emerald' : 'text-rose') + '">' + (net >= 0 ? '+' : '') + fmtC(net) + '</div>',
          '</div>',
        ].join('');
      }).join('') + '</div>',
      '</div>',
      '</div>',
    ].join('');
  }

  function renderTicketingWorkspace(bridge, state, ui, tour, at, forcedMode) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtN = bridge.formatFullNumber;
    var sub = forcedMode || 'pricing';
    var ledger = tour ? E().TourEconomyEngine.computeLedger(bridge, state, tour, at) : null;

    var body = '';
    if (sub === 'pricing') {
      if (!tour) {
        body = renderNoTourCard(bridge, state);
      } else {
        var upcoming = (tour.dates || []).filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });
        var pageSize = 15;
        var totalPages = Math.max(1, Math.ceil(upcoming.length / pageSize));
        var curPage = clamp(toInt(ui.at31TicketPage, 1), 1, totalPages);
        var pageItems = upcoming.slice((curPage - 1) * pageSize, curPage * pageSize);

        var catSpecs = E().TicketEngine.getCategorySpecs(tour, null);
        var bLimit = toInt((tour.pro && tour.pro.budgetLimit) || (at.finances && at.finances.plannedBudget), 8000);
        var stdPrice = catSpecs[0] ? catSpecs[0].price : 35;
        var vipPrice = catSpecs[2] ? catSpecs[2].price : 120;
        var vipPass3D = renderThreeViewport({
          esc: esc,
          type: 'object',
          kind: 'vip_pass',
          compact: true,
          priority: 3,
          hint: 'Pass VIP 3D',
          config: {
            title: tour.name,
            subtitle: 'TARIF DYNAMIQUE',
            priceLabel: stdPrice + '€ — VIP ' + vipPrice + '€',
            accentColor: '#38bdf8',
          },
        });
        body = [
          '<div class="allticket-card stack-md">',
          '  <div class="at-split-2d3d">',
          '    <div class="stack-sm">',
          '      <div>',
          '        <div class="at-eyebrow text-sky">Billetterie · 4 catégories</div>',
          '        <h3 class="at-title-lg" style="margin-top:4px">Tarifs & Répartition</h3>',
          '        <p class="text-xs text-muted" style="margin-top:3px">Standard, Premium, VIP et Backstage ajustés en direct.</p>',
          '      </div>',
          '      <div class="flex-row flex-wrap" style="gap:6px">',
          '        <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="at31-apply-rec-prices">Tarifs conseillés</button>',
          '        <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="allticket-app-mode" data-mode="public">Guichet & QR</button>',
          '      </div>',
          '    </div>',
          '    <div class="at-stage-panel">' + vipPass3D + '</div>',
          '  </div>',
          '  <form id="at31-wiz-step5-form" class="stack-sm">',
          '    <div class="grid-2">',
          catSpecs.map(function (c) {
            return [
              '<div class="allticket-subcard stack-xs">',
              '  <div class="flex-between">',
              '    <span class="text-xs font-extrabold" style="color:' + c.color + '">' + esc(c.label) + '</span>',
              '    <span class="text-xs text-muted">' + esc(c.desc) + '</span>',
              '  </div>',
              '  <div class="grid-2">',
              '    <div><label class="field-label" for="at31-tcat-p-' + c.key + '">Prix (€)</label><input id="at31-tcat-p-' + c.key + '" class="input-field" type="number" min="5" max="900" value="' + c.price + '" /></div>',
              '    <div><label class="field-label" for="at31-tcat-s-' + c.key + '">Part (%)</label><input id="at31-tcat-s-' + c.key + '" class="input-field" type="number" min="1" max="95" value="' + Math.round(c.share * 100) + '" /></div>',
              '  </div>',
              '</div>',
            ].join('');
          }).join(''),
          '    </div>',
          '    <div class="grid-2">',
          '      <div><label class="field-label" for="at31-w5-budget">Plafond budget tournée (€)</label><input id="at31-w5-budget" class="input-field" type="number" min="500" step="250" value="' + bLimit + '" /></div>',
          '      <div><label class="field-label" for="at31-w5-dyn">Tarification dynamique</label><select id="at31-w5-dyn" class="select-field"><option value="1" ' + (tour.ticketConfig && tour.ticketConfig.dynamicPricing !== false ? 'selected' : '') + '>Active (élasticité selon demande)</option><option value="0" ' + (tour.ticketConfig && tour.ticketConfig.dynamicPricing === false ? 'selected' : '') + '>Fixe</option></select></div>',
          '    </div>',
          '    <div class="flex-between flex-wrap" style="gap:8px">',
          '      <button type="button" class="btn btn-subtle btn-interactive" data-action="at31-black-tab" data-tab="money">Voir Finances</button>',
          '      <button type="submit" class="btn btn-primary btn-interactive" style="min-height:44px">Enregistrer → Review</button>',
          '    </div>',
          '  </form>',
          '</div>',
          '<div class="allticket-card stack-xs">',
          '  <div class="at-title-md">Demande par date (' + upcoming.length + ' à venir)</div>',
          pageItems.length === 0 ? '<div class="text-xs text-muted">Aucune date à venir en billetterie.</div>' : '<div class="at-row-list">' + pageItems.map(function (d) {
            var ev = E().TicketEngine.evaluateDateDemand(bridge, state, tour, d);
            var statusCol = ev.status === 'sold_out' || ev.status === 'almost_sold_out' ? 'text-emerald' : (ev.status === 'high' ? 'text-sky' : (ev.status === 'low_fill' || ev.status === 'slow' ? 'text-amber' : 'text-muted'));
            return [
              '<div class="at-row flex-wrap" style="gap:8px">',
              '  <div class="min-w-0 flex-1">',
              '    <div class="text-sm font-extrabold">' + esc(d.city) + ' — ' + esc(d.venueName) + '</div>',
              '    <div class="text-xs mono text-muted" style="margin-bottom:5px">' + esc(bridge.formatShortDate(d.dayOffset)) + ' · ' + fmtN(d.ticketsSold || 0) + '/' + fmtN(d.capacity) + ' (' + ev.fillPct + '%) · ' + d.ticketPrice + ' € / cons. ' + ev.recommendedPrice + ' €</div>',
              '    <div class="at-progress-track"><div class="at-progress-fill" style="width:' + clamp(ev.fillPct, 0, 100) + '%"></div></div>',
              (ev.actionHint ? '    <div class="text-xs text-muted" style="margin-top:4px">' + esc(ev.actionHint) + '</div>' : ''),
              '  </div>',
              '  <div class="flex-row" style="gap:6px">',
              '    <span class="text-xs font-bold ' + statusCol + '">' + esc(ev.label) + '</span>',
              '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="at31-apply-rec-prices" data-id="' + esc(d.id) + '">Optimiser</button>',
              '  </div>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
          totalPages > 1 ? '<div class="flex-between" style="padding-top:6px"><button type="button" class="btn btn-sm btn-subtle" ' + (curPage <= 1 ? 'disabled' : '') + ' data-action="at31-ticket-page" data-page="' + (curPage - 1) + '">← Préc.</button><span class="text-xs mono text-muted">Page ' + curPage + '/' + totalPages + '</span><button type="button" class="btn btn-sm btn-subtle" ' + (curPage >= totalPages ? 'disabled' : '') + ' data-action="at31-ticket-page" data-page="' + (curPage + 1) + '">Suiv. →</button></div>' : '',
          '</div>',
        ].join('');
      }
    } else if (sub === 'ledger') {
      if (!ledger) {
        body = renderNoTourCard(bridge, state);
      } else {
        body = [
          '<div class="allticket-card stack-md">',
          '  <div class="flex-between flex-wrap" style="gap:8px">',
          '    <div>',
          '      <div class="at-eyebrow text-emerald">Trésorerie & Grand Livre</div>',
          '      <h3 class="at-title-md">Bilan financier consolidé</h3>',
          '    </div>',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="allticket-app-mode" data-mode="public">Guichet & QR</button>',
          '  </div>',
          '  <div class="at-kpi-strip">',
          '    <div class="at-kpi-cell"><span class="at-kpi-name">Revenus réalisés</span><span class="at-kpi-val text-sky">+' + fmtC(ledger.realizedRevenue) + '</span><span class="at-kpi-sub">Projetés +' + fmtC(ledger.projectedTotalRev) + '</span></div>',
          '    <div class="at-kpi-cell"><span class="at-kpi-name">Dépenses réalisées</span><span class="at-kpi-val text-rose">-' + fmtC(ledger.realizedExpenses) + '</span><span class="at-kpi-sub">Projetées -' + fmtC(ledger.projectedTotalExpenses) + '</span></div>',
          '    <div class="at-kpi-cell"><span class="at-kpi-name">Bénéfice Net</span><span class="at-kpi-val ' + (ledger.netProfit >= 0 ? 'text-emerald' : 'text-rose') + '">' + (ledger.netProfit >= 0 ? '+' : '') + fmtC(ledger.netProfit) + '</span><span class="at-kpi-sub">Net actuel</span></div>',
          '    <div class="at-kpi-cell"><span class="at-kpi-name">Budget utilisé</span><span class="at-kpi-val">' + ledger.budgetUsedPct + '%</span><span class="at-kpi-sub">Plafond ' + fmtC(ledger.plannedBudget) + '</span></div>',
          '  </div>',
          '  <div class="grid-2 text-xs mono">',
          '    <div class="at-row-list">',
          '      <div class="at-row"><span class="text-sky font-bold">Billetterie & VIP</span><span>+' + fmtC(ledger.breakdown.tickets + ledger.breakdown.vip) + '</span></div>',
          '      <div class="at-row"><span class="text-sky font-bold">Merchandising</span><span>+' + fmtC(ledger.breakdown.merch) + '</span></div>',
          '      <div class="at-row"><span class="text-sky font-bold">Sponsors, Film & Extra</span><span>+' + fmtC(ledger.breakdown.sponsor + ledger.breakdown.movie + ledger.breakdown.extra) + '</span></div>',
          '    </div>',
          '    <div class="at-row-list">',
          '      <div class="at-row"><span class="text-amber font-bold">Salles, transport & prod</span><span>-' + fmtC(ledger.breakdown.concertsCost) + '</span></div>',
          '      <div class="at-row"><span class="text-amber font-bold">Frais organisation</span><span>-' + fmtC(ledger.breakdown.orgFees) + '</span></div>',
          '      <div class="at-row"><span class="text-amber font-bold">Budget film tournée</span><span>-' + fmtC(ledger.breakdown.movieBudget) + '</span></div>',
          '    </div>',
          '  </div>',
          '</div>',
          '<div class="allticket-card grid-2">',
          '  <form id="allticket-org-fee-form" class="stack-xs">',
          '    <div class="text-xs font-extrabold">Ajouter une dépense</div>',
          '    <input id="at-fee-label" class="input-field" type="text" maxlength="48" placeholder="Ex : Sécurité / Assurance" required />',
          '    <input id="at-fee-amt" class="input-field" type="number" min="1" placeholder="Montant (€)" required />',
          '    <input type="hidden" id="at-fee-cat" value="Organisation" />',
          '    <button type="submit" class="btn btn-sm btn-subtle btn-interactive">Enregistrer dépense</button>',
          '  </form>',
          '  <form id="allticket-extra-rev-form" class="stack-xs">',
          '    <div class="text-xs font-extrabold">Ajouter un revenu annexe</div>',
          '    <input id="at-rev-label" class="input-field" type="text" maxlength="48" placeholder="Ex : Sponsor boisson locale" required />',
          '    <input id="at-rev-amt" class="input-field" type="number" min="1" placeholder="Montant (€)" required />',
          '    <button type="submit" class="btn btn-sm btn-emerald btn-interactive">Enregistrer revenu</button>',
          '  </form>',
          '</div>',
        ].join('');
      }
    } else {
      body = bridge.renderPublicStorefront ? bridge.renderPublicStorefront(at) : '<div class="allticket-card">Guichet public prêt.</div>';
    }

    return '<div class="stack-md">' + body + '</div>';
  }

  function renderAllTicketV31(bridge, state, ui) {
    getUiState(ui);
    var esc = bridge.escapeHtml;
    var at = bridge.ensureAllTicketState(state);
    var tour = state && state.activeTour ? E().TourPersistence.migrateTourV31(state.activeTour, state) : null;
    var appMode = ui.allTicketAppMode || 'organizer';
    var activeTab = ui.at31ActiveTab || 'concept';

    var bodyHtml = '';
    if (appMode === 'public') {
      bodyHtml = renderTicketingWorkspace(bridge, state, ui, tour, at, 'storefront');
    } else {
      if (activeTab === 'booking') bodyHtml = renderBookingTab(bridge, state, ui, tour);
      else if (activeTab === 'setlist') bodyHtml = renderSetlistTab(bridge, state, ui, tour);
      else if (activeTab === 'stage') bodyHtml = renderStageTab(bridge, state, ui, tour, at);
      else if (activeTab === 'logistics') bodyHtml = renderLogisticsTab(bridge, state, ui, tour);
      else if (activeTab === 'schedule') bodyHtml = renderScheduleTab(bridge, state, ui, tour);
      else if (activeTab === 'movie') bodyHtml = renderStep4Workspace(bridge, state, ui, tour, at);
      else if (activeTab === 'tickets') bodyHtml = renderTicketingWorkspace(bridge, state, ui, tour, at, 'pricing');
      else if (activeTab === 'money') bodyHtml = renderTicketingWorkspace(bridge, state, ui, tour, at, 'ledger');
      else if (activeTab === 'review') bodyHtml = renderStep6Workspace(bridge, state, ui, tour, at);
      else bodyHtml = renderConceptWorkspace(bridge, state, ui, tour, at);
    }

    return [
      '<div class="allticket-shell">',
      '  <div class="allticket-sticky-head">',
      '    <header class="allticket-topbar">',
      '      <span class="allticket-brand-title">All Ticket</span>',
      '      <div class="allticket-mode-switch" role="tablist" aria-label="Mode All Ticket">',
      '        <button type="button" class="allticket-mode-btn btn-interactive ' + (appMode === 'organizer' ? 'active' : '') + '" data-action="allticket-app-mode" data-mode="organizer">Organisateur</button>',
      '        <button type="button" class="allticket-mode-btn btn-interactive ' + (appMode === 'public' ? 'active' : '') + '" data-action="allticket-app-mode" data-mode="public">Billetterie</button>',
      '      </div>',
      '    </header>',
      (appMode === 'organizer' ? [
        '    <nav class="allticket-black-nav" aria-label="Sections All Ticket">',
        BLACK_TABS.map(function (t) {
          return '<button type="button" class="allticket-black-pill btn-interactive ' + (activeTab === t.id ? 'active' : '') + '" data-action="at31-black-tab" data-tab="' + t.id + '">' + esc(t.label) + '</button>';
        }).join(''),
        '    </nav>',
      ].join('') : ''),
      '  </div>',
      '  <div class="allticket-body">',
      bodyHtml,
      '  </div>',
      renderStagePromptModal(bridge, ui, tour),
      '</div>',
    ].join('');
  }

  function handleAction(action, target, bridge, state, ui) {
    getUiState(ui);
    var tour = state && state.activeTour ? E().TourPersistence.migrateTourV31(state.activeTour, state) : null;
    var at = bridge.ensureAllTicketState(state);

    if (action === 'at31-step' || action === 'at31-wizard-step') {
      var nextStep = clamp(toInt(target.getAttribute('data-step'), 1), 1, 6);
      ui.at31Step = nextStep;
      ui.at31ActiveTab = STEP_DEFAULT_TAB[nextStep] || 'concept';
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-black-tab') {
      var tabId = target.getAttribute('data-tab') || 'concept';
      var meta = BLACK_TABS.find(function (t) { return t.id === tabId; }) || BLACK_TABS[0];
      ui.at31ActiveTab = meta.id;
      ui.at31Step = meta.step;
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-toggle-concept-edit') {
      ui.at31ShowConceptEdit = !ui.at31ShowConceptEdit;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-hero-3d-view') {
      var view = target.getAttribute('data-view');
      ui.at31Hero3DView = view === 'artist' ? 'artist' : 'stage';
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-c1-sub') {
      var c1 = target.getAttribute('data-sub') || 'concept';
      ui.at31Step = 1;
      if (c1 === 'booking') ui.at31ActiveTab = 'booking';
      else {
        ui.at31ActiveTab = 'concept';
        ui.at31ShowConceptEdit = (c1 === 'concept');
      }
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-c2-sub') {
      var c2 = target.getAttribute('data-sub') || 'setlist';
      ui.at31Step = 2;
      ui.at31ActiveTab = (c2 === 'stage' || c2 === 'logistics') ? c2 : 'setlist';
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-tab') {
      var tab = target.getAttribute('data-tab') || 'concept';
      if (tab === 'booking') { ui.at31Step = 1; ui.at31ActiveTab = 'booking'; }
      else if (tab === 'wizard') { ui.at31Step = 1; ui.at31ActiveTab = 'concept'; ui.at31ShowConceptEdit = true; }
      else if (tab === 'setlist') { ui.at31Step = 2; ui.at31ActiveTab = 'setlist'; }
      else if (tab === 'logistics') { ui.at31Step = 2; ui.at31ActiveTab = 'logistics'; }
      else if (tab === 'schedule') { ui.at31Step = 3; ui.at31ActiveTab = 'schedule'; }
      else if (tab === 'reports') { ui.at31Step = 6; ui.at31ActiveTab = 'review'; }
      else { ui.at31Step = 1; ui.at31ActiveTab = 'concept'; }
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-open-wizard-new') {
      ui.at31Step = 1;
      ui.at31ActiveTab = 'concept';
      ui.at31ShowConceptEdit = true;
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-toggle-prod' && tour) {
      var key = target.getAttribute('data-key');
      var cfg = D().ShowEngine.ensureShowConfig(tour, at);
      if (key && cfg.hasOwnProperty(key)) {
        cfg[key] = !cfg[key];
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-toggle-movie' && tour) {
      var mp = D().ShowEngine.ensureMovieProject(tour, at);
      mp.enabled = !mp.enabled;
      bridge.showToast(mp.enabled ? 'Module Movie activé (optionnel).' : 'Module Movie désactivé.', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-release-movie' && tour) {
      var relRes = E().TourSimulationEngine.releaseMovieProject(bridge, state, tour, at);
      bridge.showToast(relRes.msg, relRes.ok ? 'ok' : 'error');
      bridge.commit(true);
      return true;
    }
    if (action === 'at31-optimize-route' && tour) {
      var optRes = D().RoutePlanner.optimizeDates(bridge, state, tour);
      bridge.showToast(optRes.msg, optRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-book-venue' && tour) {
      var cid = target.getAttribute('data-city');
      var vid = target.getAttribute('data-venue');
      var price = toInt(target.getAttribute('data-price'), 35);
      var day = toInt(target.getAttribute('data-day'), state.artist.dayOffset + 2);
      var res = bridge.addTourDate(state, { cityId: cid, venueId: vid, ticketPrice: price, dayOffset: day });
      bridge.showToast(res.msg, res.ok ? 'ok' : 'error');
      if (res.ok) {
        E().TourPersistence.refreshPhase(tour);
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-booking-page') {
      ui.at31BookingPage = Math.max(1, toInt(target.getAttribute('data-page'), 1));
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-reports-page') {
      ui.at31ReportsPage = Math.max(1, toInt(target.getAttribute('data-page'), 1));
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-ticket-page') {
      ui.at31TicketPage = Math.max(1, toInt(target.getAttribute('data-page'), 1));
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-ticket-sub') {
      var tSub = target.getAttribute('data-sub') || 'pricing';
      ui.at31Step = 5;
      ui.at31ActiveTab = (tSub === 'ledger') ? 'money' : 'tickets';
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-apply-rec-prices' && tour) {
      var did = target.getAttribute('data-id') || null;
      var pRes = E().TicketEngine.applyRecommendedPricing(bridge, state, tour, did);
      bridge.showToast(pRes.msg, pRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-open-allstage') {
      ui.at31StagePromptOpen = false;
      ui.stageReturnTourId = tour ? (tour.id || 'active') : 'active';
      ui.stageOpenRequest = {
        kind: target.getAttribute('data-kind') || 'pick_library',
        sceneId: target.getAttribute('data-id') || '',
        suggestedName: tour ? (tour.name + ' — Scène') : 'Nouvelle scène',
      };
      ui.activeApp = 'allstage';
      ui.justNavigated = true;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-stage-prompt-later') {
      ui.at31StagePromptOpen = false;
      ui.at31StagePromptDismissed = true;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-stage-mode' && tour && SE()) {
      SE().setTourStageMode(tour, target.getAttribute('data-mode'));
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-stage-date-reset' && tour && SE()) {
      var rDateId = target.getAttribute('data-id') || '';
      var rOut = SE().assignStageToDate(state, tour, rDateId, '');
      bridge.showToast(rOut.msg, rOut.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sim-one' && tour) {
      if (SE() && !SE().hasAnyStageAssigned(tour) && !ui.at31StagePromptDismissed) {
        ui.at31StagePromptOpen = true;
        bridge.renderApp();
        return true;
      }
      var dateId = target.getAttribute('data-id') || '';
      var simRes = E().TourSimulationEngine.simulateSingleDate(bridge, state, dateId, {});
      bridge.showToast(simRes.msg, simRes.ok ? 'ok' : 'error');
      bridge.commit(true);
      return true;
    }
    if (action === 'at31-sim-batch' && tour) {
      var cnt = target.getAttribute('data-count') || '5';
      var bRes = E().TourSimulationEngine.simulateBatch(bridge, state, cnt);
      bridge.showToast(bRes.msg, bRes.ok ? 'ok' : 'error');
      bridge.commit(true);
      return true;
    }
    if (action === 'at31-trigger-event' && tour) {
      var nextStop = tour.dates.find(function (d) { return d.status === 'scheduled'; });
      ui.at31PendingEvent = E().TourEventEngine.generateContextualEvent(bridge, state, tour, nextStop);
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-resolve-event' && tour && ui.at31PendingEvent) {
      var chId = target.getAttribute('data-choice');
      var nextSt = tour.dates.find(function (d) { return d.status === 'scheduled'; });
      var evOut = E().TourEventEngine.resolveEvent(bridge, state, tour, ui.at31PendingEvent, chId, nextSt ? nextSt.id : null);
      ui.at31PendingEvent = null;
      bridge.showToast(evOut.msg, evOut.ok ? 'ok' : 'error');
      bridge.commit(true);
      return true;
    }
    if (action === 'at31-open-stop-schedule') {
      ui.at31ScheduleDateId = target.getAttribute('data-id') || '';
      ui.at31Step = 3;
      ui.at31ActiveTab = 'schedule';
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-open-stop-setlist') {
      ui.at31SetlistDateId = target.getAttribute('data-id') || '';
      ui.at31Step = 2;
      ui.at31ActiveTab = 'setlist';
      bridge.renderApp();
      centerActiveBlackPill();
      return true;
    }
    if (action === 'at31-apply-template' && tour) {
      var tplId = target.getAttribute('data-template');
      var sDateId = target.getAttribute('data-date') || '';
      var scope = target.getAttribute('data-scope') || 'date';
      var tRes = D().ScheduleEngine.applyTemplateToDate(tour, sDateId || null, tplId, scope);
      bridge.showToast(tRes.msg, tRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sched-new-toggle') {
      ui.at31ShowBlockForm = !ui.at31ShowBlockForm;
      if (!ui.at31ShowBlockForm) ui.at31EditingBlockId = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-sched-cancel-edit') {
      ui.at31ShowBlockForm = false;
      ui.at31EditingBlockId = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-sched-edit-block') {
      ui.at31EditingBlockId = target.getAttribute('data-id');
      ui.at31ShowBlockForm = true;
      bridge.renderApp();
      return true;
    }
    if (action === 'at31-sched-dup-block' && tour) {
      var dId = target.getAttribute('data-date') || '';
      var bId = target.getAttribute('data-id');
      var list = D().ScheduleEngine.getBlocksForDate(tour, dId);
      var orig = list.find(function (b) { return b.id === bId; });
      if (orig) {
        var copy = Object.assign({}, orig, { id: 'blk_' + Date.now() + '_' + Math.floor(Math.random() * 999), title: orig.title + ' (copie)' });
        list.push(copy);
        D().ScheduleEngine.saveBlocksForDate(tour, dId, list, false);
        bridge.showToast('Créneau dupliqué.', 'ok');
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-sched-del-block' && tour) {
      var delDate = target.getAttribute('data-date') || '';
      var delId = target.getAttribute('data-id');
      var blks = D().ScheduleEngine.getBlocksForDate(tour, delDate).filter(function (b) { return b.id !== delId; });
      D().ScheduleEngine.saveBlocksForDate(tour, delDate, blks, false);
      if (ui.at31EditingBlockId === delId) ui.at31EditingBlockId = null;
      bridge.showToast('Bloc supprimé.', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sched-shift-all' && tour) {
      var shDate = target.getAttribute('data-date') || '';
      var delta = toInt(target.getAttribute('data-delta'), 30);
      var sList = D().ScheduleEngine.getBlocksForDate(tour, shDate);
      var shifted = D().ScheduleEngine.shiftBlocks(sList, delta, 0);
      D().ScheduleEngine.saveBlocksForDate(tour, shDate, shifted, false);
      bridge.showToast('Planning décalé de ' + (delta > 0 ? '+' : '') + delta + ' min.', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sched-sync-setlist' && tour) {
      var syncDate = target.getAttribute('data-date') || '';
      var slEnt = D().SetlistEngine.getEntriesForDate(tour, syncDate || null, state);
      var slMet = D().SetlistEngine.computeMetrics(slEnt, state, tour.productionConfig);
      var sRes = D().ScheduleEngine.syncConcertWithSetlist(tour, syncDate || null, slMet.totalDurationMin);
      bridge.showToast(sRes.msg, sRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sched-batch-copy' && tour) {
      var srcDate = target.getAttribute('data-date') || '';
      var cRes = D().ScheduleEngine.batchCopyToScope(tour, srcDate, 'all_remaining', '');
      bridge.showToast(cRes.msg, cRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sl-add' && tour) {
      var slDate = target.getAttribute('data-date') || '';
      var sid = target.getAttribute('data-song');
      var curEntries = D().SetlistEngine.getEntriesForDate(tour, slDate || null, state);
      if (curEntries.length >= 50) {
        bridge.showToast('Maximum 50 titres atteint pour une setlist.', 'error');
        return true;
      }
      curEntries.push({
        uid: 'sl_' + Date.now() + '_' + Math.floor(Math.random() * 999),
        songId: sid,
        act: curEntries.length < 3 ? 'ouverture' : (curEntries.length > 12 ? 'rappel' : 'montee'),
        acoustic: false,
        medley: false,
        transitionMin: 1,
      });
      D().SetlistEngine.saveEntriesForDate(tour, slDate || null, curEntries, !slDate);
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-sl-remove' && tour) {
      var rDate = target.getAttribute('data-date') || '';
      var rIdx = toInt(target.getAttribute('data-idx'), -1);
      var rEntries = D().SetlistEngine.getEntriesForDate(tour, rDate || null, state);
      if (rIdx >= 0 && rIdx < rEntries.length) {
        rEntries.splice(rIdx, 1);
        D().SetlistEngine.saveEntriesForDate(tour, rDate || null, rEntries, !rDate);
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-sl-move' && tour) {
      var mDate = target.getAttribute('data-date') || '';
      var mIdx = toInt(target.getAttribute('data-idx'), -1);
      var dir = target.getAttribute('data-dir');
      var mEntries = D().SetlistEngine.getEntriesForDate(tour, mDate || null, state);
      var swapIdx = dir === 'up' ? mIdx - 1 : mIdx + 1;
      if (mIdx >= 0 && swapIdx >= 0 && swapIdx < mEntries.length) {
        var tmp = mEntries[mIdx];
        mEntries[mIdx] = mEntries[swapIdx];
        mEntries[swapIdx] = tmp;
        D().SetlistEngine.saveEntriesForDate(tour, mDate || null, mEntries, !mDate);
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-sl-toggle' && tour) {
      var tDate = target.getAttribute('data-date') || '';
      var tIdx = toInt(target.getAttribute('data-idx'), -1);
      var field = target.getAttribute('data-field');
      var tEntries = D().SetlistEngine.getEntriesForDate(tour, tDate || null, state);
      if (tIdx >= 0 && tIdx < tEntries.length && (field === 'acoustic' || field === 'medley')) {
        tEntries[tIdx][field] = !tEntries[tIdx][field];
        D().SetlistEngine.saveEntriesForDate(tour, tDate || null, tEntries, !tDate);
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'at31-setlist-autofill' && tour) {
      var afDate = target.getAttribute('data-date') || '';
      var wanted = toInt(target.getAttribute('data-count'), 12);
      var cat = D().SetlistEngine.getCatalogSongs(state);
      if (cat.length === 0) {
        bridge.showToast('Compose au moins 1 titre dans le Studio d’abord.', 'error');
        return true;
      }
      var generated = [];
      for (var i = 0; i < wanted; i++) {
        var song = cat[i % cat.length];
        if (i >= cat.length && wanted <= cat.length) break;
        generated.push({
          uid: 'sl_af_' + i + '_' + Date.now(),
          songId: song.id,
          act: i < 2 ? 'ouverture' : (i >= wanted - 3 ? 'rappel' : (i % 5 === 0 ? 'calme' : 'montee')),
          acoustic: i % 5 === 0,
          medley: wanted >= 35 && i % 4 === 2,
          transitionMin: 1,
        });
      }
      D().SetlistEngine.saveEntriesForDate(tour, afDate || null, generated, !afDate);
      bridge.showToast('Setlist générée (' + generated.length + ' titres).', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-setlist-apply-all' && tour) {
      var srcD = target.getAttribute('data-date') || '';
      var listToApply = D().SetlistEngine.getEntriesForDate(tour, srcD, state);
      D().SetlistEngine.saveEntriesForDate(tour, null, listToApply, true);
      bridge.showToast('Setlist appliquée à toute la tournée (' + listToApply.length + ' titres).', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'at31-setlist-load-preset' && tour) {
      var pId = target.getAttribute('data-id');
      var lpDate = target.getAttribute('data-date') || '';
      var preset = (tour.setlistPresets || []).find(function (p) { return p.id === pId; });
      if (preset && Array.isArray(preset.entries)) {
        D().SetlistEngine.saveEntriesForDate(tour, lpDate || null, preset.entries, !lpDate);
        bridge.showToast('Preset « ' + preset.name + ' » appliqué.', 'ok');
        bridge.commit(false);
      }
      return true;
    }

    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    getUiState(ui);
    var tour = state && state.activeTour ? E().TourPersistence.migrateTourV31(state.activeTour, state) : null;
    var at = bridge.ensureAllTicketState(state);

    if (form.id === 'at31-create-tour-form') {
      var name = ((document.getElementById('at31-new-name') || {}).value || '').trim();
      var tourType = (document.getElementById('at31-new-type') || {}).value || 'international_tour';
      var mode = (document.getElementById('at31-new-mode') || {}).value || 'assisted';
      var autoCount = toInt((document.getElementById('at31-new-autobates') || {}).value, 0);
      var cRes = bridge.createCustomTour(state, { name: name || (state.artist.stageName + ' Tour') });
      if (!cRes.ok) {
        bridge.showToast(cRes.msg, 'error');
        return true;
      }
      var newTour = E().TourPersistence.migrateTourV31(state.activeTour, state);
      newTour.tourType = tourType;
      newTour.managementMode = mode;
      if (autoCount > 0) {
        E().BookingEngine.autoBookTour(bridge, state, newTour, {
          targetDates: autoCount,
          continentFilter: tourType === 'european_tour' ? 'Europe' : 'all',
          spacingDays: autoCount >= 60 ? 2 : 3,
          venueScale: 'auto',
          replaceScheduled: true,
        });
      }
      ui.at31Step = 1;
      ui.at31ActiveTab = 'concept';
      ui.at31ShowConceptEdit = false;
      ui.at31StagePromptDismissed = false;
      if (SE() && !SE().hasAnyStageAssigned(newTour)) {
        ui.at31StagePromptOpen = true;
      }
      bridge.showToast(autoCount > 0 ? ('Tournée créée avec ' + autoCount + ' dates routées !') : 'Tournée créée !', 'ok');
      bridge.commit(false);
      return true;
    }

    if (form.id === 'at31-wiz-step1-form' && tour) {
      var n1 = ((document.getElementById('at31-w1-name') || {}).value || '').trim();
      if (n1) tour.name = n1;
      tour.tourType = (document.getElementById('at31-w1-type') || {}).value || tour.tourType;
      tour.linkedProjectId = (document.getElementById('at31-w1-proj') || {}).value || '';
      tour.managementMode = (document.getElementById('at31-w1-mode') || {}).value || 'assisted';
      tour.description = ((document.getElementById('at31-w1-desc') || {}).value || '').trim();
      tour.goals = {
        targetRevenue: Math.max(500, toInt((document.getElementById('at31-w1-grev') || {}).value, 15000)),
        targetAttendance: Math.max(100, toInt((document.getElementById('at31-w1-gatt') || {}).value, 3000)),
        targetQuality: clamp(toInt((document.getElementById('at31-w1-gq') || {}).value, 78), 40, 100),
        targetCountries: (tour.goals && tour.goals.targetCountries) || 3,
      };
      if (at && at.concept) {
        at.concept.eventName = tour.name;
        at.concept.description = tour.description;
        at.concept.configured = true;
      }
      ui.at31ShowConceptEdit = false;
      bridge.showToast('Concept & affiche enregistrés.', 'ok');
      bridge.commit(false);
      return true;
    }

    if (form.id === 'at31-wiz-step2-form' && tour) {
      tour.artisticDirection = ((document.getElementById('at31-w2-dir') || {}).value || '').trim();
      if (at && at.show) at.show.scenography = tour.artisticDirection;
      ui.at31Step = 3;
      ui.at31ActiveTab = 'schedule';
      bridge.showToast('Scène & direction artistique enregistrées.', 'ok');
      bridge.commit(false);
      centerActiveBlackPill();
      return true;
    }

    if (form.id === 'at31-wiz-step4-form' && tour) {
      var mp = D().ShowEngine.ensureMovieProject(tour, at);
      mp.filmName = ((document.getElementById('at31-m-name') || {}).value || '').trim() || (tour.name + ' — Le Film');
      mp.productionTier = (document.getElementById('at31-m-tier') || {}).value || 'docu_light';
      mp.audiovisualBudget = clamp(toInt((document.getElementById('at31-m-budget') || {}).value, 1800), 300, 150000);
      mp.releaseStrategy = (document.getElementById('at31-m-strat') || {}).value || 'streaming_platform';
      ui.at31Step = 5;
      ui.at31ActiveTab = 'tickets';
      bridge.showToast('Projet Movie enregistré.', 'ok');
      bridge.commit(false);
      centerActiveBlackPill();
      return true;
    }

    if (form.id === 'at31-wiz-step5-form' && tour) {
      if (!tour.ticketConfig) tour.ticketConfig = { categories: {}, dynamicPricing: true };
      if (!tour.ticketConfig.categories) tour.ticketConfig.categories = {};
      D().TICKET_CATEGORIES.forEach(function (c) {
        var pEl = document.getElementById('at31-tcat-p-' + c.key);
        var sEl = document.getElementById('at31-tcat-s-' + c.key);
        tour.ticketConfig.categories[c.key] = {
          price: clamp(toInt(pEl ? pEl.value : c.defaultPrice, c.defaultPrice), 5, 900),
          share: clamp(toInt(sEl ? sEl.value : Math.round(c.defaultShare * 100), 10) / 100, 0.01, 0.95),
        };
      });
      var bLim = Math.max(500, toInt((document.getElementById('at31-w5-budget') || {}).value, 8000));
      at.finances.plannedBudget = bLim;
      if (tour.pro) tour.pro.budgetLimit = bLim;
      tour.ticketConfig.dynamicPricing = (document.getElementById('at31-w5-dyn') || {}).value !== '0';
      ui.at31Step = 6;
      ui.at31ActiveTab = 'review';
      bridge.showToast('Billetterie & Budget mis à jour.', 'ok');
      bridge.commit(false);
      centerActiveBlackPill();
      return true;
    }

    if (form.id === 'at31-autobook-form' && tour) {
      var count = toInt((document.getElementById('at31-ab-count') || {}).value, 12);
      var cont = (document.getElementById('at31-ab-cont') || {}).value || 'all';
      var scale = (document.getElementById('at31-ab-scale') || {}).value || 'auto';
      var gap = toInt((document.getElementById('at31-ab-gap') || {}).value, 2);
      var replace = ((document.getElementById('at31-ab-mode') || {}).value || 'append') === 'replace';
      var res = E().BookingEngine.autoBookTour(bridge, state, tour, {
        targetDates: count,
        continentFilter: cont,
        venueScale: scale,
        spacingDays: gap,
        replaceScheduled: replace,
      });
      ui.at31BookingPage = 1;
      bridge.showToast(res.msg, res.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }

    if (form.id === 'at31-sched-block-form' && tour) {
      var dId = form.getAttribute('data-date') || '';
      var blks = D().ScheduleEngine.getBlocksForDate(tour, dId);
      var newBlk = {
        id: ui.at31EditingBlockId || ('blk_' + Date.now() + '_' + Math.floor(Math.random() * 999)),
        start: (document.getElementById('at31-sb-start') || {}).value || '15:00',
        end: (document.getElementById('at31-sb-end') || {}).value || '16:15',
        category: (document.getElementById('at31-sb-cat') || {}).value || 'preparation',
        title: ((document.getElementById('at31-sb-title') || {}).value || '').trim() || 'Activité',
        location: ((document.getElementById('at31-sb-loc') || {}).value || '').trim(),
        priority: (document.getElementById('at31-sb-prio') || {}).value || 'normal',
        notes: ((document.getElementById('at31-sb-notes') || {}).value || '').trim(),
      };
      if (ui.at31EditingBlockId) {
        var idx = blks.findIndex(function (b) { return b.id === ui.at31EditingBlockId; });
        if (idx !== -1) blks[idx] = newBlk;
        ui.at31EditingBlockId = null;
      } else {
        blks.push(newBlk);
      }
      D().ScheduleEngine.saveBlocksForDate(tour, dId, blks, false);
      ui.at31ShowBlockForm = false;
      bridge.showToast('Créneau enregistré dans le planning.', 'ok');
      bridge.commit(false);
      return true;
    }

    if (form.id === 'at31-setlist-preset-form' && tour) {
      var pName = ((document.getElementById('at31-sl-preset-name') || {}).value || '').trim();
      var pDate = form.getAttribute('data-date') || '';
      if (!pName) return true;
      var ent = D().SetlistEngine.getEntriesForDate(tour, pDate || null, state);
      if (!Array.isArray(tour.setlistPresets)) tour.setlistPresets = [];
      tour.setlistPresets.push({ id: 'slp_' + Date.now(), name: pName, entries: ent });
      bridge.showToast('Preset « ' + pName + ' » enregistré (' + ent.length + ' titres).', 'ok');
      bridge.commit(false);
      return true;
    }

    return false;
  }

  function handleChange(el, bridge, state, ui) {
    getUiState(ui);
    var tour = state && state.activeTour ? E().TourPersistence.migrateTourV31(state.activeTour, state) : null;

    if (el.id === 'at31-mode-switch-sel' && tour) {
      tour.managementMode = el.value || 'assisted';
      bridge.showToast('Mode de gestion : ' + tour.managementMode, 'ok');
      bridge.commit(false);
      return true;
    }
    if (el.id === 'at31-city-select') {
      ui.selectedCityId = el.value;
      bridge.renderApp();
      return true;
    }
    if (el.id === 'at31-book-filter') {
      ui.at31BookingFilter = el.value || 'all';
      ui.at31BookingPage = 1;
      bridge.renderApp();
      return true;
    }
    if (el.id === 'at31-sched-date-sel') {
      ui.at31ScheduleDateId = el.value || '';
      ui.at31EditingBlockId = null;
      bridge.renderApp();
      return true;
    }
    if (el.id === 'at31-setlist-scope-sel') {
      ui.at31SetlistDateId = el.value || '';
      bridge.renderApp();
      return true;
    }
    if (el.id === 'at31-stage-date-scope') {
      ui.at31StageDateId = el.value || '';
      bridge.renderApp();
      return true;
    }
    if (el.id === 'at31-stage-date-assign' && tour && SE()) {
      var dAssignId = el.getAttribute('data-date-id') || ui.at31StageDateId || '';
      var dAssign = SE().assignStageToDate(state, tour, dAssignId, el.value || '');
      bridge.showToast(dAssign.msg, dAssign.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (el.id && el.id.indexOf('at31-stage-slot-') === 0 && tour && SE()) {
      var sSlot = el.getAttribute('data-slot') || 'default';
      var sAssign = SE().assignStageToTour(state, tour, sSlot, el.value || '');
      bridge.showToast(sAssign.msg, sAssign.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (el.classList && el.classList.contains('at31-sl-act-sel') && tour) {
      var idx = toInt(el.getAttribute('data-idx'), -1);
      var sDate = el.getAttribute('data-date') || '';
      var entries = D().SetlistEngine.getEntriesForDate(tour, sDate || null, state);
      if (idx >= 0 && idx < entries.length) {
        entries[idx].act = el.value || 'montee';
        D().SetlistEngine.saveEntriesForDate(tour, sDate || null, entries, !sDate);
        bridge.commit(false);
      }
      return true;
    }
    return false;
  }

  function handleInput(el, ui, renderApp) {
    if (el.id === 'at31-book-search') {
      ui.at31BookingSearch = el.value || '';
      ui.at31BookingPage = 1;
      renderApp();
      return true;
    }
    if (el.id === 'at31-sl-search') {
      ui.at31SetlistSearch = el.value || '';
      renderApp();
      return true;
    }
    return false;
  }

  global.StarzAllTicketUI = {
    render: renderAllTicketV31,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
    handleInput: handleInput,
  };
})(typeof window !== 'undefined' ? window : globalThis);
