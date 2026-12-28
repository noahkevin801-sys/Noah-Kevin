(function (global) {
  'use strict';

  function D() { return global.StarzStudioData; }
  function E() { return global.StarzStudioEngine; }

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  var STUDIO_TABS = [
    { id: 'overview', label: 'Vue générale' },
    { id: 'productions', label: 'Productions' },
    { id: 'team', label: 'Équipe' },
    { id: 'mixmaster', label: 'Mix & Master' },
    { id: 'catalog', label: 'Catalogue' },
    { id: 'finances', label: 'Finances' },
  ];

  function getUi(ui) {
    if (!ui.spTab) ui.spTab = 'overview';
    if (ui.spTab === 'producers' || ui.spTab === 'recording' || ui.spTab === 'collabs') {
      ui.spTeamSub = ui.spTab;
      ui.spTab = 'team';
    }
    if (!ui.spTeamSub) ui.spTeamSub = 'producers'; // producers | recording | collabs
    if (!ui.spActiveProdId) ui.spActiveProdId = null;
    if (!ui.spActiveTrackId) ui.spActiveTrackId = null;
    if (!ui.spShowNewModal) ui.spShowNewModal = false;
    if (!ui.spProdFilter) ui.spProdFilter = 'all';
    if (!ui.spProducerCatFilter) ui.spProducerCatFilter = 'all';
    if (!ui.spProducerGenreFilter) ui.spProducerGenreFilter = 'all';
    if (!Array.isArray(ui.spCompareIds)) ui.spCompareIds = [];
    if (!ui.spMixTier) ui.spMixTier = 'professionnel';
    if (!ui.spMasterTier) ui.spMasterTier = 'professionnel';
    if (!ui.spMixTrackRef) ui.spMixTrackRef = '';
    if (!ui.spCatSearch) ui.spCatSearch = '';
    if (!ui.spCatFilter) ui.spCatFilter = 'all'; // all | inprod | vault | singles | albums | deluxe
    if (!ui.spCatSort) ui.spCatSort = 'recent';
    if (!ui.spInspectTrackRef) ui.spInspectTrackRef = null;
    if (!ui.spCollabSearch) ui.spCollabSearch = '';
    if (!ui.spCollabArtist) ui.spCollabArtist = '';
    if (!ui.spFinCat) ui.spFinCat = 'all';
    if (!ui.spRecTrackRef) ui.spRecTrackRef = '';
    if (!ui.spRecStudioId) ui.spRecStudioId = 'home';
    if (!ui.spNewFormat) ui.spNewFormat = 'single';
    if (!ui.spNewParentAlbumId) ui.spNewParentAlbumId = '';
    if (!ui.spNewTitlePrefill) ui.spNewTitlePrefill = '';
    if (!ui.spNewMin) ui.spNewMin = 3;
    if (!ui.spNewSec) ui.spNewSec = 15;
    if (!ui.sp3dKind) ui.sp3dKind = 'studio_console';
    if (!ui.spVaultStatusFilter) ui.spVaultStatusFilter = 'all';
    if (!ui.spVaultProjFilter) ui.spVaultProjFilter = 'all';
    if (!ui.spStageApproach) ui.spStageApproach = {};
    if (!ui.spVersionTypePick) ui.spVersionTypePick = 'revised';
    if (!ui.spVaultTargetPick) ui.spVaultTargetPick = {};
    return ui;
  }

  function renderDraftsStrip(bridge, state) {
    var esc = bridge.escapeHtml;
    var drafts = (state.songDrafts || []).slice(0, 4);
    if (drafts.length === 0) return '';
    return [
      '<div class="sp-card stack-xs">',
      '  <div class="sp-eyebrow text-sky">Brouillons d’écriture sauvegardés</div>',
      '  <div class="flex-row flex-wrap" style="gap:8px">',
      drafts.map(function (d) {
        return '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="open-composer-workspace" data-workspace="studio" data-draft="' + esc(d.id) + '">' + esc(d.title || 'Titre brouillon') + '</button>';
      }).join(''),
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderDurationSelects(opts) {
    var parts = D().secondsToParts(opts.durationSec || 195);
    var minOpts = '';
    for (var m = 1; m <= 10; m++) {
      minOpts += '<option value="' + m + '" ' + (parts.minutes === m ? 'selected' : '') + '>' + (m < 10 ? '0' + m : m) + ' min</option>';
    }
    var secOpts = '';
    for (var s = 0; s <= 59; s++) {
      secOpts += '<option value="' + s + '" ' + (parts.seconds === s ? 'selected' : '') + '>' + (s < 10 ? '0' + s : s) + ' sec</option>';
    }
    var cls = opts.cls || 'sp-dur-sel';
    var attrs = 'data-prod="' + opts.esc(opts.prodId || '') + '" data-track="' + opts.esc(opts.trackId || '') + '"';
    if (opts.isNew) attrs += ' data-new="1"';
    return [
      '<div class="sp-dur-picker">',
      '  <select class="select-field sp-dur-min ' + cls + '" ' + attrs + ' aria-label="Minutes">' + minOpts + '</select>',
      '  <span class="sp-dur-sep">:</span>',
      '  <select class="select-field sp-dur-sec ' + cls + '" ' + attrs + ' aria-label="Secondes">' + secOpts + '</select>',
      '  <span class="sp-dur-readout mono">' + D().formatDurationMMSS(opts.durationSec || 195) + '</span>',
      '</div>',
    ].join('');
  }

  function renderCoverBox(prod, esc, cls) {
    var sizeCls = cls || 'sp-cover';
    if (prod && prod.coverUrl) {
      return '<img class="' + sizeCls + '" src="' + esc(prod.coverUrl) + '" alt="' + esc(prod.title || 'Pochette') + '" style="object-fit:cover" />';
    }
    var label = (prod && prod.title ? prod.title : 'AS').slice(0, 2).toUpperCase();
    var tone = prod && typeof prod.toneIdx === 'number' ? (prod.toneIdx % 6) : 0;
    return '<div class="' + sizeCls + ' tone-' + tone + '">' + esc(label) + '</div>';
  }

  function renderStatusText(statusId, esc) {
    var m = D().getStatusMeta(statusId);
    return '<span class="sp-status-text text-' + m.tone + '">' + esc(m.label) + '</span>';
  }

  function renderFinBarChart(ledger, esc, fmtC) {
    var cats = [
      { id: 'producteurs', label: 'Producteurs', color: '#8b5cf6' },
      { id: 'studios', label: 'Studios', color: '#38bdf8' },
      { id: 'enregistrement', label: 'Enregistrement', color: '#6366f1' },
      { id: 'mixage', label: 'Mixage', color: '#f59e0b' },
      { id: 'mastering', label: 'Mastering', color: '#10b981' },
      { id: 'collaborations', label: 'Collaborations', color: '#ec4899' },
      { id: 'equipements', label: 'Équipements', color: '#14b8a6' },
      { id: 'contrats', label: 'Contrats', color: '#a855f7' },
      { id: 'reprises', label: 'Reprises', color: '#fb7185' },
    ];
    var totals = {};
    var maxVal = 1;
    (ledger || []).forEach(function (it) {
      var k = it.category || 'production';
      totals[k] = (totals[k] || 0) + (it.amount || 0);
    });
    cats.forEach(function (c) {
      if ((totals[c.id] || 0) > maxVal) maxVal = totals[c.id];
    });
    var hasAny = (ledger || []).length > 0;
    if (!hasAny) {
      return '<div class="text-xs text-muted">Aucune dépense enregistrée pour l’instant. Lance une production ou une session pour alimenter le graphique financier.</div>';
    }
    return [
      '<div class="sp-chart-list">',
      cats.map(function (c) {
        var val = totals[c.id] || 0;
        var pct = val > 0 ? Math.max(4, Math.round((val / maxVal) * 100)) : 0;
        if (val === 0) return '';
        return [
          '<div class="sp-chart-row">',
          '  <span class="sp-chart-label">' + esc(c.label) + '</span>',
          '  <div class="sp-chart-track"><div class="sp-chart-fill" style="width:' + pct + '%;background:' + c.color + '"></div></div>',
          '  <span class="sp-chart-val mono">' + fmtC(val) + '</span>',
          '</div>',
        ].join('');
      }).join(''),
      '</div>',
    ].join('');
  }

  function renderAllTrackRefs(sp) {
    var out = [];
    (sp.productions || []).forEach(function (p) {
      (p.tracks || []).forEach(function (t) {
        out.push({ ref: p.id + '::' + t.id, prod: p, track: t });
      });
    });
    return out;
  }

  function renderOverview(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var stats = E().getOverviewStats(state);
    var activeProdList = sp.productions.slice(0, 4);
    var recentLog = sp.activityLog.slice(0, 6);
    var gearList = [
      { id: 'studio_console', label: 'Console' },
      { id: 'headphones', label: 'Casque' },
      { id: 'microphone', label: 'Micro' },
      { id: 'speaker', label: 'Enceinte' },
      { id: 'vinyl_album', label: 'Vinyle' },
      { id: 'smartphone', label: 'Mobile' },
    ];
    var activeKind = gearList.some(function (g) { return g.id === ui.sp3dKind; }) ? ui.sp3dKind : 'studio_console';
    var latestTitle = activeProdList[0] ? activeProdList[0].title : (state.artist.stageName + ' Studio');
    var vizHtml = (global.StarzAnimations && typeof global.StarzAnimations.renderAudioVisualizerHtml === 'function')
      ? global.StarzAnimations.renderAudioVisualizerHtml({ bars: 18, accent: '#a78bfa' })
      : '';

    var stage3D = [
      '<div class="sp-3d-wrap">',
      '  <div class="sp-stage-viewport" data-three-mount="1" data-three-type="object" data-three-kind="' + esc(activeKind) + '" data-three-priority="3" data-three-hint="Glisser pour pivoter" data-three-config="' + esc(JSON.stringify({ title: latestTitle, artist: state.artist.stageName, accentColor: '#8b5cf6', toneIdx: activeProdList[0] ? activeProdList[0].toneIdx : 0 })) + '"></div>',
      '  <div class="sp-gear-switch" role="group" aria-label="Aperçu matériel Studio">',
      gearList.map(function (g) {
        return '<button type="button" class="sp-gear-btn ' + (activeKind === g.id ? 'active' : '') + '" data-action="sp-3d-kind" data-kind="' + g.id + '">' + g.label + '</button>';
      }).join(''),
      '  </div>',
      '</div>',
    ].join('');

    return [
      '<div class="stack-md">',
      '  <div class="sp-card sp-hero-split">',
      '    <div class="stack-sm">',
      '      <div>',
      '        <div class="sp-eyebrow">Centre de production musicale</div>',
      '        <h2 class="sp-title-lg">Studio ' + esc(state.artist.stageName) + '</h2>',
      '        <p class="text-xs text-muted" style="line-height:1.5;margin-top:4px">Pilotez vos singles, EP, mixtapes, albums et éditions Deluxe, vos producteurs, sessions, sorties et streams au même endroit.</p>',
      '      </div>',
      (vizHtml ? '<div class="sp-viz-bar">' + vizHtml + '</div>' : ''),
      '      <div class="flex-row flex-wrap" style="gap:8px">',
      '        <button type="button" class="btn btn-primary btn-interactive" data-action="sp-open-new">Nouvelle production</button>',
      '        <button type="button" class="btn btn-subtle btn-interactive" data-action="sp-open-lyrics">Atelier paroles</button>',
      '      </div>',
      '    </div>',
      stage3D,
      '  </div>',

      '  <div class="sp-kpi-strip">',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Productions</span><span class="sp-kpi-val">' + stats.totalProductions + '</span><span class="sp-kpi-sub">' + stats.totalTracks + ' pistes au total</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">En cours</span><span class="sp-kpi-val text-sky">' + stats.inProgress + '</span><span class="sp-kpi-sub">' + stats.finalized + ' finalisée(s)</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Sessions actives</span><span class="sp-kpi-val text-violet">' + stats.scheduledSessions + '</span><span class="sp-kpi-sub">' + stats.activeContracts + ' contrat(s)</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Dépenses Studio</span><span class="sp-kpi-val text-amber">' + fmtC(stats.totalSpent) + '</span><span class="sp-kpi-sub">Budget ' + fmtC(stats.availableBudget) + '</span></div>',
      '  </div>',

      '  <div class="sp-grid-2">',
      '    <div class="sp-card stack-sm">',
      '      <div class="flex-between">',
      '        <h3 class="sp-title-md">Productions actives</h3>',
      '        <button type="button" class="btn btn-sm btn-subtle" data-action="sp-tab" data-tab="productions">Tout voir</button>',
      '      </div>',
      activeProdList.length === 0
        ? '<div class="sp-empty"><div class="text-sm font-bold">Aucune production lancée</div><div class="text-xs text-muted">Crée ton premier Single, EP, Album ou Mixtape pour démarrer.</div><button type="button" class="btn btn-sm btn-primary" data-action="sp-open-new">Nouvelle production</button></div>'
        : '<div class="sp-row-list">' + activeProdList.map(function (p) {
            var prog = E().computeProductionProgress(p);
            var rule = E().getFormatRule(bridge, p.format);
            return [
              '<div class="sp-row">',
              '  <div class="flex-row min-w-0 flex-1" style="gap:10px">',
              renderCoverBox(p, esc, 'sp-cover-sm'),
              '    <div class="min-w-0 flex-1">',
              '      <div class="text-sm font-bold truncate">' + esc(p.title) + '</div>',
              '      <div class="text-xs text-muted mono">' + esc(rule.label) + ' · ' + p.tracks.length + ' piste(s) · Qualité ' + prog.avgQuality + '/100</div>',
              '      <div class="sp-progress-track" style="margin-top:5px"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
              '    </div>',
              '  </div>',
              '  <button type="button" class="btn btn-sm btn-subtle" data-action="sp-open-prod" data-id="' + esc(p.id) + '">Ouvrir</button>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '    </div>',

      '    <div class="sp-card stack-sm">',
      '      <div class="flex-between">',
      '        <h3 class="sp-title-md">Activité récente</h3>',
      '        <span class="text-xs text-muted mono">Qualité moy. ' + stats.avgQuality + '/100</span>',
      '      </div>',
      recentLog.length === 0
        ? '<div class="text-xs text-muted">Les recrutements, sessions d’enregistrement, mixages et validations s’afficheront ici.</div>'
        : '<div class="sp-row-list">' + recentLog.map(function (ev) {
            return [
              '<div class="sp-row">',
              '  <div class="text-xs">' + esc(ev.text) + '</div>',
              '  <span class="text-xs text-muted mono" style="flex-shrink:0">J' + ev.dayOffset + '</span>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '    </div>',
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <h3 class="sp-title-md">Répartition financière du Studio</h3>',
      '      <span class="text-xs text-muted mono">' + stats.ownedStudios + ' studio(s) possédé(s) · ' + fmtC(stats.availableBudget) + ' disponible</span>',
      '    </div>',
      renderFinBarChart(sp.ledger, esc, fmtC),
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderNewProductionPanel(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var formats = ['single', 'ep', 'mixtape', 'album', 'deluxe'];
    var activeFmt = formats.indexOf(ui.spNewFormat) !== -1 ? ui.spNewFormat : 'single';
    var rule = E().getFormatRule(bridge, activeFmt);
    var descMap = {
      single: 'Production individuelle centrée sur un morceau, sa direction sonore, son producteur et sa durée exacte.',
      ep: 'Format compact cohérent respectant la capacité All Starz (' + rule.minTracks + ' à ' + rule.maxTracks + ' titres).',
      mixtape: 'Projet libre et créatif avec hôte/DJ respectant la capacité All Starz (' + rule.minTracks + ' à ' + rule.maxTracks + ' titres).',
      album: 'Projet majeur avec tracklist indépendante, budget global et gestion par morceau (' + rule.minTracks + ' à ' + rule.maxTracks + ' titres).',
      deluxe: 'Édition enrichie prolongeant un album existant (' + rule.minTracks + ' à ' + rule.maxTracks + ' titres bonus).',
    };
    var genres = bridge.GENRES || [];
    var durSec = D().durationToSeconds(ui.spNewMin, ui.spNewSec);
    var albums = (state.projects || []).filter(function (p) { return p.format === 'album'; });
    var preParent = ui.spNewParentAlbumId || (albums[0] ? albums[0].id : '');
    var preTitle = ui.spNewTitlePrefill || '';
    var defaultBudget = activeFmt === 'single' ? 950 : (activeFmt === 'deluxe' ? 2600 : (activeFmt === 'ep' ? 3500 : (activeFmt === 'mixtape' ? 4800 : 8500)));

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <div>',
      '      <div class="sp-eyebrow">Nouvelle production</div>',
      '      <h2 class="sp-title-md">Choisir le format et lancer le projet</h2>',
      '    </div>',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-close-new">Fermer</button>',
      '  </div>',

      '  <div class="sp-format-grid">',
      formats.map(function (fmt) {
        var r = E().getFormatRule(bridge, fmt);
        var sel = activeFmt === fmt;
        return [
          '<button type="button" class="sp-format-tile btn-interactive ' + (sel ? 'active' : '') + '" data-action="sp-pick-format" data-format="' + fmt + '">',
          '  <span class="text-sm font-extrabold">' + esc(r.label) + '</span>',
          '  <span class="text-xs text-muted mono">' + r.minTracks + ' à ' + r.maxTracks + ' titres</span>',
          '</button>',
        ].join('');
      }).join(''),
      '  </div>',
      '  <div class="text-xs text-muted">' + esc(descMap[activeFmt]) + '</div>',

      '  <form id="sp-create-prod-form" class="stack-sm">',
      '    <input type="hidden" id="sp-new-format" value="' + activeFmt + '" />',
      '    <div class="sp-grid-2">',
      '      <div><label class="field-label" for="sp-new-title">Titre du ' + esc(rule.label) + '</label><input id="sp-new-title" class="input-field" type="text" maxlength="56" required placeholder="Ex : Horizons Nocturnes" value="' + esc(preTitle) + '" /></div>',
      '      <div><label class="field-label" for="sp-new-genre">Genre principal</label><select id="sp-new-genre" class="select-field">',
      genres.map(function (g) {
        return '<option value="' + g.id + '" ' + (state.artist.genre === g.id ? 'selected' : '') + '>' + esc(g.name) + '</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-new-subgenre">Sous-genre</label><input id="sp-new-subgenre" class="input-field" type="text" maxlength="36" placeholder="Ex : Trap mélodique, Pop synthé" /></div>',
      '      <div><label class="field-label" for="sp-new-style">Style musical</label><select id="sp-new-style" class="select-field">',
      D().MUSICAL_STYLES.map(function (st) {
        return '<option value="' + esc(st) + '">' + esc(st) + '</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-new-mood">Ambiance</label><select id="sp-new-mood" class="select-field">',
      (bridge.SONG_MOODS || ['Solaire', 'Nocturne']).map(function (m) {
        return '<option value="' + esc(m) + '">' + esc(m) + '</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-new-prodtype">Type de production</label><select id="sp-new-prodtype" class="select-field">',
      D().PRODUCTION_TYPES.map(function (pt) {
        return '<option value="' + pt.id + '">' + esc(pt.label) + '</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-new-producer">Producteur initial</label><select id="sp-new-producer" class="select-field">',
      D().PRODUCERS_CATALOG.map(function (p) {
        var c = D().getCategoryMeta(p.category);
        return '<option value="' + p.id + '">' + esc(p.name) + ' · ' + esc(c.label) + ' (' + bridge.formatCurrency(p.baseFee) + ')</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-new-budget">Budget prévisionnel (€)</label><input id="sp-new-budget" class="input-field mono" type="number" min="300" step="50" value="' + defaultBudget + '" /></div>',
      activeFmt !== 'single' ? '      <div><label class="field-label" for="sp-new-count">Nombre de pistes initial (' + rule.minTracks + '–' + rule.maxTracks + ')</label><input id="sp-new-count" class="input-field mono" type="number" min="' + rule.minTracks + '" max="' + rule.maxTracks + '" value="' + rule.minTracks + '" /></div>' : '',
      activeFmt === 'mixtape' ? '      <div><label class="field-label" for="sp-new-host">Hôte / DJ de la Mixtape</label><input id="sp-new-host" class="input-field" type="text" maxlength="36" value="DJ Starz" /></div>' : '',
      activeFmt === 'deluxe' ? '      <div><label class="field-label" for="sp-new-parent">Album parent (délai recommandé : 12 sem. / ~3 mois)</label><select id="sp-new-parent" class="select-field"><option value="">Aucun (indépendant)</option>' + albums.map(function (al) { var wks = Math.max(0, (state.artist.weeksActive || 1) - (al.releaseWeek || state.artist.weeksActive || 1)); var ready = wks >= 12; return '<option value="' + esc(al.id) + '" ' + (preParent === al.id ? 'selected' : '') + '>' + esc(al.title) + ' (' + (ready ? 'Éligible ✓' : ('dans ' + (12 - wks) + ' sem.')) + ')</option>'; }).join('') + '</select></div>' : '',
      '    </div>',
      '    <div><label class="field-label">Durée initiale (MM:SS · sélection seconde par seconde)</label>' + renderDurationSelects({ esc: esc, durationSec: durSec, isNew: true, cls: 'sp-new-dur' }) + '</div>',
      '    <div><label class="field-label" for="sp-new-concept">Concept & direction artistique</label><input id="sp-new-concept" class="input-field" type="text" maxlength="160" placeholder="Décris l’identité du projet..." /></div>',
      '    <div class="flex-between">',
      '      <button type="button" class="btn btn-subtle" data-action="sp-close-new">Annuler</button>',
      '      <button type="submit" class="btn btn-primary btn-interactive">Ouvrir le dashboard ' + esc(rule.label) + '</button>',
      '    </div>',
      '  </form>',
      '</div>',
    ].join('');
  }

  function renderProducerOptions(state, genreId, selectedId, esc, fmtC) {
    var sp = E().ensureStudioState(state);
    return D().PRODUCERS_CATALOG.map(function (p) {
      var fit = (p.genreRatings && p.genreRatings[genreId]) || 50;
      var ps = sp.producersState[p.id] || {};
      var fee = ps.negotiatedFee || p.baseFee;
      return '<option value="' + p.id + '" ' + (selectedId === p.id ? 'selected' : '') + '>' + esc(p.name) + ' · Affinité ' + fit + '/100 · ' + fmtC(fee) + '</option>';
    }).join('');
  }

  function renderTrackStagesCompactStrip(prod, trk, esc) {
    var stages = D().PRODUCTION_STAGES || [];
    var map = trk.stages || {};
    var doneCount = 0;
    var pills = stages.map(function (st) {
      var info = map[st.id] || {};
      var done = info.status === 'completed';
      if (done) doneCount += 1;
      return '<span class="text-xs mono" style="padding:2px 6px;border-radius:6px;border:1px solid ' + (done ? 'rgba(16,185,129,0.55)' : 'rgba(255,255,255,0.12)') + ';background:' + (done ? 'rgba(16,185,129,0.14)' : 'rgba(255,255,255,0.03)') + ';color:' + (done ? '#6ee7b7' : '#94a3b8') + '">' + st.order + '. ' + esc(st.label.split(' ')[0]) + (done ? ' ✓' : '') + '</span>';
    }).join('');
    return [
      '<div class="stack-xs" style="padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.02);border:1px solid var(--hairline)">',
      '  <div class="flex-between flex-wrap" style="gap:6px">',
      '    <span class="text-xs font-bold">Pipeline 8 étapes (' + doneCount + '/' + stages.length + ')' + (trk.paused ? ' · EN PAUSE' : '') + '</span>',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-inspect-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Gérer étapes, identité & versions</button>',
      '  </div>',
      '  <div class="flex-row flex-wrap" style="gap:5px">' + pills + '</div>',
      '</div>',
    ].join('');
  }

  function renderIdentityMatrix(identity, esc) {
    if (!identity) return '<div class="text-xs text-muted">Identité calculée automatiquement dès l’ouverture du morceau.</div>';
    var axes = D().SONG_IDENTITY_AXES || [];
    return [
      '<div class="sp-grid-2" style="gap:8px">',
      axes.map(function (ax) {
        var val = clamp(toInt(identity[ax.id], 0), 0, 100);
        return [
          '<div class="stack-xs" style="padding:7px 9px;border-radius:8px;background:rgba(255,255,255,0.025);border:1px solid var(--hairline)">',
          '  <div class="flex-between text-xs"><span class="text-muted">' + esc(ax.label) + '</span><span class="mono font-bold" style="color:' + ax.color + '">' + val + '/100</span></div>',
          '  <div class="sp-progress-track" style="height:5px"><div class="sp-progress-fill" style="width:' + val + '%;background:' + ax.color + '"></div></div>',
          '</div>',
        ].join('');
      }).join(''),
      '</div>',
    ].join('');
  }

  function renderTrackStagesPanel(bridge, state, ui, prod, trk) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var stages = D().PRODUCTION_STAGES || [];
    var approachesMap = D().STAGE_APPROACHES || {};
    var durFactor = D().computeDurationFactor(trk.durationSec || 195);
    var tStages = trk.stages || {};
    var uiApproach = ui.spStageApproach || {};

    return [
      '<div class="stack-xs">',
      '  <div class="flex-between flex-wrap" style="gap:6px">',
      '    <div class="sp-eyebrow">Workflow de production (8 étapes réelles)</div>',
      '    <div class="flex-row" style="gap:6px">',
      (trk.paused
        ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-resume-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Reprendre</button>'
        : '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-pause-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Mettre en pause</button>'),
      '      <button type="button" class="btn btn-sm btn-subtle" data-action="sp-archive-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-vstatus="' + (trk.vaultSongId ? 'ready' : (trk.productionStarted ? 'archived' : 'demo')) + '">Archiver au Coffre</button>',
      '    </div>',
      '  </div>',
      (trk.paused ? '<div class="text-xs text-amber font-bold">Production suspendue' + (trk.pauseReason ? (' : ' + esc(trk.pauseReason)) : '') + '. Clique sur « Reprendre » pour continuer.</div>' : ''),
      '  <div class="sp-row-list">',
      stages.map(function (st) {
        var info = tStages[st.id] || { status: 'pending', cost: 0, attempts: 0 };
        var isDone = info.status === 'completed';
        var appList = approachesMap[st.id] || [];
        var pickKey = trk.id + '::' + st.id;
        var chosenAppId = uiApproach[pickKey] || info.approachId || (appList[0] ? appList[0].id : '');
        var chosenApp = appList.find(function (a) { return a.id === chosenAppId; }) || appList[0] || null;
        var estCost = Math.round((st.baseCost || 0) * ((chosenApp && chosenApp.costMult) || 1) * durFactor.costMult);
        return [
          '<div class="sp-row flex-wrap" style="gap:8px;align-items:center">',
          '  <div class="min-w-0 flex-1">',
          '    <div class="text-sm font-bold">' + st.order + '. ' + esc(st.label) + ' ' + (isDone ? '<span class="text-xs text-emerald">✓ Terminée</span>' : '<span class="text-xs text-muted">· À faire</span>') + '</div>',
          '    <div class="text-xs text-muted">' + esc(st.desc) + ' · Coût est. ' + (estCost > 0 ? fmtC(estCost) : 'variable/inclus') + ' · -' + (st.energyCost || 0) + ' énergie' + (info.cost ? (' · Payé ' + fmtC(info.cost)) : '') + '</div>',
          '  </div>',
          '  <div class="flex-row flex-wrap" style="gap:6px;align-items:center">',
          (appList.length > 0
            ? '<select class="select-field sp-stage-approach-sel" style="min-height:32px;max-width:190px;font-size:11px" data-key="' + esc(pickKey) + '">' + appList.map(function (a) { return '<option value="' + esc(a.id) + '" ' + (a.id === chosenAppId ? 'selected' : '') + '>' + esc(a.label) + '</option>'; }).join('') + '</select>'
            : ''),
          '    <button type="button" class="btn btn-sm ' + (isDone ? 'btn-subtle' : 'btn-primary') + '" data-action="sp-stage-done" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-stage="' + esc(st.id) + '" data-approach="' + esc(chosenAppId) + '"' + (trk.paused ? ' disabled' : '') + '>' + (isDone ? 'Refaire' : 'Valider') + '</button>',
          '  </div>',
          '</div>',
        ].join('');
      }).join(''),
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderVersionManager(bridge, state, ui, prod, trk) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var vTypes = D().SONG_VERSION_TYPES || [];
    var versions = Array.isArray(trk.versions) ? trk.versions : [];
    var activeId = trk.activeVersionId;
    var pick = ui.spVersionTypePick || 'revised';
    return [
      '<div class="stack-xs">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <div class="sp-eyebrow">Versions immuables (' + versions.length + ')</div>',
      '    <div class="flex-row flex-wrap" style="gap:6px">',
      '      <select id="sp-ver-type-sel" class="select-field" style="min-height:34px;max-width:185px;font-size:12px">',
      vTypes.map(function (vt) {
        return '<option value="' + esc(vt.id) + '" ' + (vt.id === pick ? 'selected' : '') + '>' + esc(vt.label) + (vt.cost > 0 ? (' · ' + fmtC(vt.cost)) : ' · Gratuit') + '</option>';
      }).join(''),
      '      </select>',
      '      <button type="button" class="btn btn-sm btn-primary" data-action="sp-create-version" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">+ Créer version</button>',
      '    </div>',
      '  </div>',
      '  <div class="sp-row-list">',
      versions.map(function (v) {
        var isAct = v.id === activeId;
        var vMeta = D().getVersionTypeMeta(v.type);
        return [
          '<div class="sp-row flex-wrap" style="gap:8px;' + (isAct ? 'border-color:rgba(16,185,129,0.5)' : '') + '">',
          '  <div class="min-w-0 flex-1">',
          '    <div class="text-sm font-bold">' + esc(v.label) + ' <span class="text-xs mono text-muted">[' + esc(vMeta.short) + ' · v' + (v.versionNumber || 1) + ']</span>' + (isAct ? ' <span class="text-xs text-emerald font-bold">· Active</span>' : '') + '</div>',
          '    <div class="text-xs text-muted mono">' + D().formatDurationMMSS(v.durationSec || trk.durationSec) + ' · ' + (v.bpm || trk.bpm || 120) + ' BPM · Q ' + (v.quality || trk.quality || 0) + '/100' + (v.parentVersionId ? ' · Dérivée' : ' · Source') + (v.cost ? (' · ' + fmtC(v.cost)) : '') + '</div>',
          '  </div>',
          (!isAct
            ? '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-select-version" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-version="' + esc(v.id) + '">Activer</button>'
            : '<span class="text-xs text-emerald font-bold">Sélectionnée</span>'),
          '</div>',
        ].join('');
      }).join(''),
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderTrackActionBar(prod, trk, esc) {
    return [
      '<div class="flex-row flex-wrap" style="gap:6px">',
      (!trk.productionStarted ? '<button type="button" class="btn btn-sm btn-primary" data-action="sp-start-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Lancer production</button>' : ''),
      (trk.paused
        ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-resume-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Reprendre</button>'
        : '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-pause-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Pause</button>'),
      '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-jump-record" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Enregistrer</button>',
      '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-jump-mix" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Mix & Master</button>',
      '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-inspect-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Fiche</button>',
      '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-archive-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-vstatus="' + (trk.productionStarted ? 'archived' : 'demo') + '">Coffre</button>',
      (!trk.vaultSongId ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-finalize-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Finaliser</button>' : '<span class="text-xs text-emerald font-bold">Au catalogue ✓</span>'),
      '</div>',
    ].join('');
  }

  // A. Dedicated SINGLE Dashboard
  function renderSingleDashboard(bridge, state, prod) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var trk = prod.tracks[0];
    var bd = trk ? (trk.qualityBreakdown || E().computeTrackQualityBreakdown(state, prod, trk)) : null;
    var stMeta = trk ? D().getStatusMeta(trk.status) : D().getStatusMeta('en_preparation');
    var genres = bridge.GENRES || [];
    var durMeta = D().computeDurationFactor(trk ? trk.durationSec : 195);
    var estProdFee = trk ? E().computeProducerEffectiveFee(state, trk.producerId, trk) : 0;

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-back-prods">← Productions</button>',
      '    <span class="text-xs text-muted mono">Dashboard Single · 1 piste individuelle</span>',
      '  </div>',
      '  <div class="sp-hero-split">',
      '    <div class="flex-row" style="gap:14px;align-items:center">',
      renderCoverBox(prod, esc, 'sp-cover-lg'),
      '      <div class="min-w-0 flex-1 stack-xs">',
      '        <div class="sp-eyebrow">Single · ' + esc(stMeta.label) + '</div>',
      '        <h2 class="sp-title-lg truncate">' + esc(prod.title) + '</h2>',
      '        <div class="text-xs text-muted mono">' + D().formatDurationMMSS(trk.durationSec) + ' · Qualité ' + (bd ? bd.total : 0) + '/100 · Coût réel ' + fmtC(prod.actualCost || 0) + '</div>',
      '        <div class="sp-progress-track" style="margin-top:4px"><div class="sp-progress-fill" style="width:' + stMeta.pct + '%"></div></div>',
      '      </div>',
      '    </div>',
      '    <div class="stack-xs">',
      '      <div class="text-xs text-muted">Pochette du Single</div>',
      '      <div class="flex-row flex-wrap" style="gap:6px">',
      [0, 1, 2, 3, 4, 5].map(function (ti) {
        return '<button type="button" class="tone-chip-btn tone-' + ti + ' ' + (!prod.coverUrl && prod.toneIdx === ti ? 'selected' : '') + '" data-action="sp-prod-tone" data-prod="' + esc(prod.id) + '" data-tone="' + ti + '" aria-label="Palette ' + (ti + 1) + '"></button>';
      }).join(''),
      '        <label class="btn btn-sm btn-subtle" style="cursor:pointer">Importer<input type="file" accept="image/*" class="sp-cover-upload" data-prod="' + esc(prod.id) + '" style="display:none" /></label>',
      '      </div>',
      '    </div>',
      '  </div>',

      '  <div class="sp-grid-2">',
      '    <div><label class="field-label">Titre du single</label><input class="input-field sp-prod-inp" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="title" type="text" maxlength="56" value="' + esc(trk.title) + '" /></div>',
      '    <div><label class="field-label">Genre musical</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="genre">',
      genres.map(function (g) { return '<option value="' + g.id + '" ' + (trk.genre === g.id ? 'selected' : '') + '>' + esc(g.name) + '</option>'; }).join(''),
      '    </select></div>',
      '    <div><label class="field-label">Sous-genre</label><input class="input-field sp-trk-inp" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="subGenre" type="text" value="' + esc(trk.subGenre || '') + '" placeholder="Ex : French Touch, Melodic Rap" /></div>',
      '    <div><label class="field-label">Style musical</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="style">',
      D().MUSICAL_STYLES.map(function (s) { return '<option value="' + esc(s) + '" ' + (trk.style === s ? 'selected' : '') + '>' + esc(s) + '</option>'; }).join(''),
      '    </select></div>',
      '    <div><label class="field-label">Ambiance</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="mood">',
      (bridge.SONG_MOODS || ['Solaire', 'Nocturne']).map(function (m) { return '<option value="' + esc(m) + '" ' + (trk.mood === m ? 'selected' : '') + '>' + esc(m) + '</option>'; }).join(''),
      '    </select></div>',
      '    <div><label class="field-label">Type de production</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="productionType">',
      D().PRODUCTION_TYPES.map(function (pt) { return '<option value="' + pt.id + '" ' + (trk.productionType === pt.id ? 'selected' : '') + '>' + esc(pt.label) + '</option>'; }).join(''),
      '    </select></div>',
      '    <div><label class="field-label">Producteur (estimation ' + fmtC(estProdFee) + ')</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="producerId">',
      renderProducerOptions(state, trk.genre, trk.producerId, esc, fmtC),
      '    </select></div>',
      '    <div><label class="field-label">Budget prévisionnel (€)</label><input class="input-field mono sp-trk-inp" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="plannedBudget" type="number" min="150" step="50" value="' + trk.plannedBudget + '" /></div>',
      '  </div>',

      '  <div class="sp-row" style="border-top:1px solid var(--hairline);border-bottom:1px solid var(--hairline);padding:12px 0">',
      '    <div><div class="text-xs font-bold">Durée exacte du morceau (MM:SS)</div><div class="text-xs text-muted">Impacte le temps studio (~' + durMeta.sessionHours + ' h · ×' + durMeta.costMult + ' coût).</div></div>',
      renderDurationSelects({ esc: esc, prodId: prod.id, trackId: trk.id, durationSec: trk.durationSec }),
      '  </div>',

      '  <div class="sp-row">',
      '    <div class="text-xs"><strong>Collaborations :</strong> ' + (trk.collaborators.length > 0 ? esc(trk.collaborators.map(function (c) { return c.name + ' (' + c.creditSplit + '% crédits)'; }).join(', ')) : 'Solo') + '</div>',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-jump-collab" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Gérer collaborations</button>',
      '  </div>',

      renderTrackStagesCompactStrip(prod, trk, esc),
      renderTrackActionBar(prod, trk, esc),
      (!prod.releasedProjectId ? '<button type="button" class="btn btn-primary w-full" data-action="sp-publish-prod" data-prod="' + esc(prod.id) + '">Publier ce Single sur Alltify & Chartz</button>' : '<div class="text-xs text-emerald font-bold">Single publié sur Alltify & Chartz ✓</div>'),
      '</div>',
    ].join('');
  }

  // Shared independent track row for multi-track formats (Album / EP / Mixtape)
  function renderIndependentTrackEditor(bridge, state, prod, trk, idx, showExtended) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var genres = bridge.GENRES || [];
    var bd = trk.qualityBreakdown || E().computeTrackQualityBreakdown(state, prod, trk);
    var p = D().getProducerById(trk.producerId);
    var fee = E().computeProducerEffectiveFee(state, p.id, trk);

    return [
      '<details class="sp-track-item" ' + (idx === 0 ? 'open' : '') + '>',
      '  <summary class="sp-track-summary">',
      '    <div class="flex-row min-w-0 flex-1" style="gap:10px">',
      '      <span class="mono text-xs text-muted" style="width:22px">' + (idx < 9 ? '0' + (idx + 1) : (idx + 1)) + '</span>',
      '      <div class="min-w-0 flex-1">',
      '        <div class="text-sm font-bold truncate">' + esc(trk.title) + (trk.collaborators.length ? (' feat. ' + esc(trk.collaborators[0].name)) : '') + '</div>',
      '        <div class="text-xs text-muted mono">' + D().formatDurationMMSS(trk.durationSec) + ' · ' + esc(p.name) + ' · ' + bd.total + '/100 · ' + fmtC(trk.actualCost || 0) + '/' + fmtC(trk.plannedBudget || 0) + '</div>',
      '      </div>',
      '    </div>',
      renderStatusText(trk.status, esc),
      '  </summary>',
      '  <div class="sp-track-body stack-sm">',
      '    <div class="sp-grid-2">',
      '      <div><label class="field-label">Titre</label><input class="input-field sp-trk-inp" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="title" type="text" maxlength="52" value="' + esc(trk.title) + '" /></div>',
      '      <div><label class="field-label">Budget piste (€)</label><input class="input-field mono sp-trk-inp" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="plannedBudget" type="number" min="150" step="50" value="' + trk.plannedBudget + '" /></div>',
      '      <div><label class="field-label">Genre</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="genre">',
      genres.map(function (g) { return '<option value="' + g.id + '" ' + (trk.genre === g.id ? 'selected' : '') + '>' + esc(g.name) + '</option>'; }).join(''),
      '      </select></div>',
      '      <div><label class="field-label">Producteur (' + fmtC(fee) + ')</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="producerId">',
      renderProducerOptions(state, trk.genre, trk.producerId, esc, fmtC),
      '      </select></div>',
      showExtended ? '      <div><label class="field-label">Style</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="style">' + D().MUSICAL_STYLES.map(function (s) { return '<option value="' + esc(s) + '" ' + (trk.style === s ? 'selected' : '') + '>' + esc(s) + '</option>'; }).join('') + '</select></div>' : '',
      showExtended ? '      <div><label class="field-label">Type production</label><select class="select-field sp-trk-sel" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-field="productionType">' + D().PRODUCTION_TYPES.map(function (pt) { return '<option value="' + pt.id + '" ' + (trk.productionType === pt.id ? 'selected' : '') + '>' + esc(pt.label) + '</option>'; }).join('') + '</select></div>' : '',
      '    </div>',
      '    <div class="sp-row" style="border:none;padding:2px 0">',
      '      <span class="text-xs text-muted">Durée exacte (MM:SS)</span>',
      renderDurationSelects({ esc: esc, prodId: prod.id, trackId: trk.id, durationSec: trk.durationSec }),
      '    </div>',
      '    <div class="flex-between flex-wrap" style="gap:6px">',
      renderTrackActionBar(prod, trk, esc),
      '      <div class="flex-row" style="gap:6px">',
      '        <button type="button" class="btn btn-sm btn-subtle" data-action="sp-jump-collab" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">+ Feat</button>',
      '        <button type="button" class="btn btn-sm btn-rose" data-action="sp-rm-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Retirer</button>',
      '      </div>',
      '    </div>',
      '  </div>',
      '</details>',
    ].join('');
  }

  // B. Dedicated ALBUM Dashboard
  function renderAlbumDashboard(bridge, state, prod) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var rule = E().getFormatRule(bridge, 'album');
    var prog = E().computeProductionProgress(prod);
    var sumTrackBudget = prod.tracks.reduce(function (s, t) { return s + (t.plannedBudget || 0); }, 0);
    var canAdd = prod.tracks.length < rule.maxTracks;
    var countValid = prod.tracks.length >= rule.minTracks && prod.tracks.length <= rule.maxTracks;

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-back-prods">← Productions</button>',
      '    <span class="text-xs text-muted mono">Dashboard Album · ' + prod.tracks.length + ' / ' + rule.minTracks + '–' + rule.maxTracks + ' titres</span>',
      '  </div>',
      '  <div class="sp-hero-split">',
      '    <div class="flex-row" style="gap:14px;align-items:center">',
      renderCoverBox(prod, esc, 'sp-cover-lg'),
      '      <div class="min-w-0 flex-1 stack-xs">',
      '        <div class="sp-eyebrow">Album · Projet majeur</div>',
      '        <h2 class="sp-title-lg truncate">' + esc(prod.title) + '</h2>',
      '        <div class="text-xs text-muted mono">Durée totale ' + D().formatDurationMMSS(prog.totalDurationSec) + ' · Qualité moy. ' + prog.avgQuality + '/100</div>',
      '        <div class="sp-progress-track"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
      '      </div>',
      '    </div>',
      '    <div class="stack-xs">',
      '      <input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="title" type="text" maxlength="56" value="' + esc(prod.title) + '" placeholder="Nom de l’album" />',
      '      <div class="flex-row flex-wrap" style="gap:6px">',
      [0, 1, 2, 3, 4, 5].map(function (ti) {
        return '<button type="button" class="tone-chip-btn tone-' + ti + ' ' + (!prod.coverUrl && prod.toneIdx === ti ? 'selected' : '') + '" data-action="sp-prod-tone" data-prod="' + esc(prod.id) + '" data-tone="' + ti + '" aria-label="Palette ' + (ti + 1) + '"></button>';
      }).join(''),
      '        <label class="btn btn-sm btn-subtle" style="cursor:pointer">Pochette<input type="file" accept="image/*" class="sp-cover-upload" data-prod="' + esc(prod.id) + '" style="display:none" /></label>',
      '      </div>',
      '    </div>',
      '  </div>',

      '  <div class="sp-kpi-strip">',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Terminés</span><span class="sp-kpi-val text-emerald">' + prog.done + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">En production</span><span class="sp-kpi-val text-sky">' + prog.inProgress + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">À produire</span><span class="sp-kpi-val text-amber">' + prog.pending + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Budget global</span><span class="sp-kpi-val">' + fmtC(prod.actualCost || 0) + '</span><span class="sp-kpi-sub">Prévu ' + fmtC(sumTrackBudget) + '</span></div>',
      '  </div>',

      '  <div class="sp-grid-2">',
      '    <div><label class="field-label">Concept de l’album</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="concept" type="text" maxlength="160" value="' + esc(prod.concept || '') + '" placeholder="Fil rouge narratif, ère musicale..." /></div>',
      '    <div><label class="field-label">Direction artistique</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="artDirection" type="text" maxlength="120" value="' + esc(prod.artDirection || '') + '" /></div>',
      '  </div>',

      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <h3 class="sp-title-md">Tracklist indépendante (' + prod.tracks.length + '/' + rule.maxTracks + ')</h3>',
      '    <button type="button" class="btn btn-sm btn-primary" ' + (!canAdd ? 'disabled' : '') + ' data-action="sp-add-track" data-prod="' + esc(prod.id) + '">+ Ajouter un morceau</button>',
      '  </div>',
      '  <div class="sp-track-list">',
      prod.tracks.map(function (t, i) { return renderIndependentTrackEditor(bridge, state, prod, t, i, true); }).join(''),
      '  </div>',

      !countValid ? '<div class="text-xs text-amber">Un Album All Starz requiert entre ' + rule.minTracks + ' et ' + rule.maxTracks + ' morceaux pour la publication.</div>' : '',
      (!prod.releasedProjectId ? '<button type="button" ' + (!countValid ? 'disabled' : '') + ' class="btn btn-primary w-full" data-action="sp-publish-prod" data-prod="' + esc(prod.id) + '">Finaliser & Publier l’Album sur Alltify</button>' : '<div class="text-xs text-emerald font-bold">Album publié sur Alltify & Chartz ✓</div>'),
      '</div>',
    ].join('');
  }

  // C. Dedicated EP Dashboard
  function renderEpDashboard(bridge, state, prod) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var rule = E().getFormatRule(bridge, 'ep');
    var prog = E().computeProductionProgress(prod);
    var canAdd = prod.tracks.length < rule.maxTracks;
    var countValid = prod.tracks.length >= rule.minTracks && prod.tracks.length <= rule.maxTracks;
    var distinctGenres = {};
    prod.tracks.forEach(function (t) { distinctGenres[t.genre] = true; });
    var cohesion = Math.max(55, 100 - (Object.keys(distinctGenres).length - 1) * 14);

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-back-prods">← Productions</button>',
      '    <span class="text-xs text-muted mono">Dashboard EP · Limite jeu : ' + rule.minTracks + ' à ' + rule.maxTracks + ' titres</span>',
      '  </div>',
      '  <div class="flex-row flex-wrap" style="gap:14px;align-items:center">',
      renderCoverBox(prod, esc, 'sp-cover-md'),
      '    <div class="min-w-0 flex-1 stack-xs">',
      '      <div class="sp-eyebrow text-violet">Extended Play · Format condensé</div>',
      '      <h2 class="sp-title-lg truncate">' + esc(prod.title) + '</h2>',
      '      <div class="text-xs text-muted mono">' + prod.tracks.length + '/' + rule.maxTracks + ' titres · Cohésion ' + cohesion + '% · ' + D().formatDurationMMSS(prog.totalDurationSec) + ' · ' + fmtC(prod.actualCost || 0) + '</div>',
      '      <div class="sp-progress-track"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
      '    </div>',
      '  </div>',
      '  <div class="sp-grid-2">',
      '    <div><label class="field-label">Nom de l’EP</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="title" type="text" maxlength="56" value="' + esc(prod.title) + '" /></div>',
      '    <div><label class="field-label">Concept de l’EP</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="concept" type="text" maxlength="140" value="' + esc(prod.concept || '') + '" placeholder="Atmosphère commune des pistes..." /></div>',
      '  </div>',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <h3 class="sp-title-md">Pistes de l’EP (' + prod.tracks.length + '/' + rule.maxTracks + ')</h3>',
      '    <button type="button" class="btn btn-sm btn-primary" ' + (!canAdd ? 'disabled' : '') + ' data-action="sp-add-track" data-prod="' + esc(prod.id) + '">+ Ajouter</button>',
      '  </div>',
      '  <div class="sp-track-list">',
      prod.tracks.map(function (t, i) { return renderIndependentTrackEditor(bridge, state, prod, t, i, false); }).join(''),
      '  </div>',
      (!prod.releasedProjectId ? '<button type="button" ' + (!countValid ? 'disabled' : '') + ' class="btn btn-primary w-full" data-action="sp-publish-prod" data-prod="' + esc(prod.id) + '">Publier l’EP sur Alltify</button>' : '<div class="text-xs text-emerald font-bold">EP publié sur Alltify & Chartz ✓</div>'),
      '</div>',
    ].join('');
  }

  // D. Dedicated MIXTAPE Dashboard
  function renderMixtapeDashboard(bridge, state, prod) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var rule = E().getFormatRule(bridge, 'mixtape');
    var prog = E().computeProductionProgress(prod);
    var canAdd = prod.tracks.length < rule.maxTracks;
    var countValid = prod.tracks.length >= rule.minTracks && prod.tracks.length <= rule.maxTracks;

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-back-prods">← Productions</button>',
      '    <span class="text-xs text-muted mono">Dashboard Mixtape · Limite jeu : ' + rule.minTracks + ' à ' + rule.maxTracks + ' titres</span>',
      '  </div>',
      '  <div class="flex-row flex-wrap" style="gap:14px;align-items:center">',
      renderCoverBox(prod, esc, 'sp-cover-md'),
      '    <div class="min-w-0 flex-1 stack-xs">',
      '      <div class="sp-eyebrow text-amber">Mixtape libre · Hosted by ' + esc(prod.hostName || 'DJ Starz') + '</div>',
      '      <h2 class="sp-title-lg truncate">' + esc(prod.title) + '</h2>',
      '      <div class="text-xs text-muted mono">' + prod.tracks.length + '/' + rule.maxTracks + ' titres · Progression ' + prog.pct + '% · ' + D().formatDurationMMSS(prog.totalDurationSec) + ' · ' + fmtC(prod.actualCost || 0) + '</div>',
      '      <div class="sp-progress-track"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
      '    </div>',
      '  </div>',
      '  <div class="sp-grid-3">',
      '    <div><label class="field-label">Nom de la mixtape</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="title" type="text" maxlength="56" value="' + esc(prod.title) + '" /></div>',
      '    <div><label class="field-label">DJ / Hôte</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="hostName" type="text" maxlength="36" value="' + esc(prod.hostName || 'DJ Starz') + '" /></div>',
      '    <div><label class="field-label">Concept</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="concept" type="text" maxlength="120" value="' + esc(prod.concept || '') + '" placeholder="Énergie rue, freestyles..." /></div>',
      '  </div>',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <h3 class="sp-title-md">Tracklist Mixtape (' + prod.tracks.length + '/' + rule.maxTracks + ')</h3>',
      '    <button type="button" class="btn btn-sm btn-primary" ' + (!canAdd ? 'disabled' : '') + ' data-action="sp-add-track" data-prod="' + esc(prod.id) + '">+ Ajouter piste</button>',
      '  </div>',
      '  <div class="sp-track-list">',
      prod.tracks.map(function (t, i) { return renderIndependentTrackEditor(bridge, state, prod, t, i, false); }).join(''),
      '  </div>',
      (!prod.releasedProjectId ? '<button type="button" ' + (!countValid ? 'disabled' : '') + ' class="btn btn-primary w-full" data-action="sp-publish-prod" data-prod="' + esc(prod.id) + '">Publier la Mixtape sur Alltify</button>' : '<div class="text-xs text-emerald font-bold">Mixtape publiée sur Alltify & Chartz ✓</div>'),
      '</div>',
    ].join('');
  }

  // E. Dedicated DELUXE Dashboard
  function renderDeluxeDashboard(bridge, state, prod) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var rule = E().getFormatRule(bridge, 'deluxe');
    var prog = E().computeProductionProgress(prod);
    var canAdd = prod.tracks.length < rule.maxTracks;
    var countValid = prod.tracks.length >= rule.minTracks && prod.tracks.length <= rule.maxTracks;
    var albums = (state.projects || []).filter(function (p) { return p.format === 'album'; });
    var parentAlb = albums.find(function (a) { return a.id === prod.parentAlbumId; });

    return [
      '<div class="sp-card stack-md">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-back-prods">← Productions</button>',
      '    <span class="text-xs text-muted mono">Édition Deluxe · Limite jeu : ' + rule.minTracks + ' à ' + rule.maxTracks + ' titres bonus</span>',
      '  </div>',
      '  <div class="flex-row flex-wrap" style="gap:14px;align-items:center">',
      renderCoverBox(prod, esc, 'sp-cover-md'),
      '    <div class="min-w-0 flex-1 stack-xs">',
      '      <div class="sp-eyebrow text-amber">Édition Deluxe' + (parentAlb ? (' · Suite de « ' + esc(parentAlb.title) + ' »') : '') + '</div>',
      '      <h2 class="sp-title-lg truncate">' + esc(prod.title) + '</h2>',
      '      <div class="text-xs text-muted mono">' + prod.tracks.length + '/' + rule.maxTracks + ' bonus · Progression ' + prog.pct + '% · ' + D().formatDurationMMSS(prog.totalDurationSec) + ' · ' + fmtC(prod.actualCost || 0) + '</div>',
      '      <div class="sp-progress-track"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
      '    </div>',
      '  </div>',
      '  <div class="sp-grid-2">',
      '    <div><label class="field-label">Titre de l’édition Deluxe</label><input class="input-field sp-proj-inp" data-prod="' + esc(prod.id) + '" data-field="title" type="text" maxlength="56" value="' + esc(prod.title) + '" /></div>',
      '    <div><label class="field-label">Album parent associé</label><select class="select-field sp-proj-sel" data-prod="' + esc(prod.id) + '" data-field="parentAlbumId"><option value="">Aucun (indépendant)</option>' + albums.map(function (al) { return '<option value="' + esc(al.id) + '" ' + (prod.parentAlbumId === al.id ? 'selected' : '') + '>' + esc(al.title) + '</option>'; }).join('') + '</select></div>',
      '  </div>',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <h3 class="sp-title-md">Titres bonus (' + prod.tracks.length + '/' + rule.maxTracks + ')</h3>',
      '    <button type="button" class="btn btn-sm btn-primary" ' + (!canAdd ? 'disabled' : '') + ' data-action="sp-add-track" data-prod="' + esc(prod.id) + '">+ Ajouter bonus</button>',
      '  </div>',
      '  <div class="sp-track-list">',
      prod.tracks.map(function (t, i) { return renderIndependentTrackEditor(bridge, state, prod, t, i, false); }).join(''),
      '  </div>',
      (!prod.releasedProjectId ? '<button type="button" ' + (!countValid ? 'disabled' : '') + ' class="btn btn-primary w-full" data-action="sp-publish-prod" data-prod="' + esc(prod.id) + '">Publier l’Édition Deluxe sur Alltify</button>' : '<div class="text-xs text-emerald font-bold">Édition Deluxe publiée sur Alltify & Chartz ✓</div>'),
      '</div>',
    ].join('');
  }

  function renderProductionsTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    if (ui.spShowNewModal) {
      return renderNewProductionPanel(bridge, state, ui);
    }
    if (ui.spActiveProdId) {
      var prod = sp.productions.find(function (p) { return p.id === ui.spActiveProdId; });
      if (prod) {
        if (prod.format === 'single') return renderSingleDashboard(bridge, state, prod);
        if (prod.format === 'ep') return renderEpDashboard(bridge, state, prod);
        if (prod.format === 'mixtape') return renderMixtapeDashboard(bridge, state, prod);
        if (prod.format === 'deluxe') return renderDeluxeDashboard(bridge, state, prod);
        return renderAlbumDashboard(bridge, state, prod);
      }
      ui.spActiveProdId = null;
    }

    var filter = ui.spProdFilter || 'all';
    var list = sp.productions.filter(function (p) { return filter === 'all' || p.format === filter; });

    return [
      '<div class="stack-md">',
      renderDraftsStrip(bridge, state),
      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="sp-eyebrow">Gestion de projets</div>',
      '        <h2 class="sp-title-md">Productions (' + list.length + ')</h2>',
      '      </div>',
      '      <button type="button" class="btn btn-primary btn-interactive" data-action="sp-open-new">+ Nouvelle production</button>',
      '    </div>',
      '    <div class="sp-filter-row">',
      [
        { id: 'all', label: 'Toutes' },
        { id: 'single', label: 'Singles' },
        { id: 'ep', label: 'EP' },
        { id: 'mixtape', label: 'Mixtapes' },
        { id: 'album', label: 'Albums' },
        { id: 'deluxe', label: 'Deluxe' },
      ].map(function (f) {
        return '<button type="button" class="sp-filter-btn ' + (filter === f.id ? 'active' : '') + '" data-action="sp-prod-filter" data-filter="' + f.id + '">' + f.label + '</button>';
      }).join(''),
      '    </div>',
      list.length === 0
        ? '<div class="sp-empty"><div class="text-sm font-bold">Aucune production dans ce filtre</div><div class="text-xs text-muted">Chaque format possède son propre tableau de bord dédié.</div><button type="button" class="btn btn-sm btn-primary" data-action="sp-open-new">Créer une production</button></div>'
        : '<div class="sp-row-list">' + list.map(function (p) {
            var prog = E().computeProductionProgress(p);
            var rule = E().getFormatRule(bridge, p.format);
            return [
              '<div class="sp-row">',
              '  <div class="flex-row min-w-0 flex-1" style="gap:10px">',
              renderCoverBox(p, esc, 'sp-cover-sm'),
              '    <div class="min-w-0 flex-1">',
              '      <div class="text-sm font-bold truncate">' + esc(p.title) + '</div>',
              '      <div class="text-xs text-muted mono">' + esc(rule.label) + ' · ' + p.tracks.length + ' piste(s) · ' + D().formatDurationMMSS(prog.totalDurationSec) + ' · ' + fmtC(p.actualCost || 0) + '</div>',
              '      <div class="sp-progress-track" style="margin-top:5px"><div class="sp-progress-fill" style="width:' + prog.pct + '%"></div></div>',
              '    </div>',
              '  </div>',
              '  <button type="button" class="btn btn-sm btn-primary" data-action="sp-open-prod" data-id="' + esc(p.id) + '">Gérer</button>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderProducersTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var catF = ui.spProducerCatFilter || 'all';
    var genF = ui.spProducerGenreFilter || 'all';
    var genres = bridge.GENRES || [];
    var targetGenre = genF !== 'all' ? genF : state.artist.genre;

    var list = D().PRODUCERS_CATALOG.filter(function (p) {
      if (catF !== 'all' && p.category !== catF) return false;
      if (genF !== 'all' && p.specialties.indexOf(genF) === -1) return false;
      return true;
    });

    var compA = ui.spCompareIds[0] ? D().getProducerById(ui.spCompareIds[0]) : null;
    var compB = ui.spCompareIds[1] ? D().getProducerById(ui.spCompareIds[1]) : null;

    return [
      '<div class="stack-md">',
      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="sp-eyebrow">Talents & contrats</div>',
      '        <h2 class="sp-title-md">Producteurs (' + list.length + ')</h2>',
      '      </div>',
      '      <select id="sp-prod-genre-sel" class="select-field" style="width:auto;min-height:36px">',
      '        <option value="all" ' + (genF === 'all' ? 'selected' : '') + '>Tous genres</option>',
      genres.map(function (g) { return '<option value="' + g.id + '" ' + (genF === g.id ? 'selected' : '') + '>' + esc(g.name) + '</option>'; }).join(''),
      '      </select>',
      '    </div>',
      '    <div class="sp-filter-row">',
      '<button type="button" class="sp-filter-btn ' + (catF === 'all' ? 'active' : '') + '" data-action="sp-producer-cat" data-cat="all">Tous</button>',
      D().PRODUCER_CATEGORIES.map(function (c) {
        return '<button type="button" class="sp-filter-btn ' + (catF === c.id ? 'active' : '') + '" data-action="sp-producer-cat" data-cat="' + c.id + '">' + esc(c.label) + '</button>';
      }).join(''),
      '    </div>',
      (compA && compB ? [
        '<div class="sp-compare-box">',
        '  <div class="flex-between"><span class="text-xs font-bold">Comparaison sur ' + esc(targetGenre.toUpperCase()) + '</span><button type="button" class="btn btn-sm btn-subtle" data-action="sp-compare-clear">Fermer</button></div>',
        '  <div class="sp-grid-2" style="margin-top:8px">',
        [compA, compB].map(function (cp) {
          var fit = cp.genreRatings[targetGenre] || 50;
          return '<div class="stack-xs"><div class="text-sm font-bold">' + esc(cp.name) + '</div><div class="text-xs text-muted mono">Affinité ' + fit + '/100 · Exp. ' + cp.experience + ' · Créa. ' + cp.creativity + ' · Tech. ' + cp.technical + ' · Tarif ' + fmtC(sp.producersState[cp.id].negotiatedFee) + '</div></div>';
        }).join(''),
        '  </div>',
        '</div>',
      ].join('') : ''),
      '    <div class="sp-row-list">',
      list.map(function (p) {
        var ps = sp.producersState[p.id] || {};
        var cat = D().getCategoryMeta(p.category);
        var fit = p.genreRatings[targetGenre] || 50;
        var contract = E().getActiveContractForProducer(state, p.id);
        var inComp = ui.spCompareIds.indexOf(p.id) !== -1;
        return [
          '<div class="sp-producer-row">',
          '  <div class="min-w-0 flex-1">',
          '    <div class="flex-row flex-wrap" style="gap:8px"><strong class="text-sm">' + esc(p.name) + '</strong><span class="text-xs text-muted">' + esc(cat.label) + (ps.recruited ? ' · Recruté' : '') + (contract ? ' · Contrat actif (-' + contract.discountPct + '%)' : '') + '</span></div>',
          '    <div class="text-xs text-muted">' + esc(p.identity) + ' · Spécialités : ' + esc(p.specialties.join(', ')) + '</div>',
          '    <div class="text-xs mono text-muted" style="margin-top:3px">Affinité ' + esc(targetGenre) + ' ' + fit + '/100 · Exp ' + p.experience + ' · Créa ' + p.creativity + ' · Tech ' + p.technical + ' · Tarif ' + fmtC(ps.negotiatedFee || p.baseFee) + ' · ' + (ps.productionsCount || 0) + ' prod.</div>',
          '  </div>',
          '  <div class="flex-row flex-wrap" style="gap:5px">',
          '    <button type="button" class="btn btn-sm ' + (inComp ? 'btn-primary' : 'btn-subtle') + '" data-action="sp-compare-toggle" data-id="' + p.id + '">Comparer</button>',
          (!ps.recruited ? '<button type="button" class="btn btn-sm btn-primary" data-action="sp-recruit" data-id="' + p.id + '">Recruter (' + fmtC(Math.round(p.baseFee * 0.45)) + ')</button>' : ''),
          (!ps.negotiatedOnce ? '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-negotiate" data-id="' + p.id + '" data-pct="12">Négocier -12%</button>' : ''),
          (ps.recruited && !contract ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-sign-contract" data-id="' + p.id + '" data-type="multi_track">Contrat 4 titres</button>' : ''),
          '  </div>',
          '</div>',
        ].join('');
      }).join(''),
      '    </div>',
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Contrats de production (' + sp.contracts.length + ')</h3>',
      sp.contracts.length === 0
        ? '<div class="text-xs text-muted">Recrute un producteur puis signe un contrat (1 morceau, pack 4 titres, album ou multi-projets) pour réduire tes tarifs.</div>'
        : '<div class="sp-row-list">' + sp.contracts.map(function (c) {
            return [
              '<div class="sp-row">',
              '  <div><div class="text-sm font-bold">' + esc(c.producerName) + ' · ' + esc(c.label) + '</div><div class="text-xs text-muted mono">-' + c.discountPct + '% · ' + c.tracksRemaining + '/' + c.tracksTotal + ' titres restants · Fin J' + c.endDay + '</div></div>',
              '  <span class="text-xs font-bold ' + (c.status === 'active' ? 'text-emerald' : 'text-muted') + '">' + esc(c.status === 'active' ? 'Actif' : (c.status === 'completed' ? 'Terminé' : 'Expiré')) + '</span>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderRecordingTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var trackRefs = renderAllTrackRefs(sp);
    var activeRef = ui.spRecTrackRef && trackRefs.some(function (x) { return x.ref === ui.spRecTrackRef; })
      ? ui.spRecTrackRef
      : (trackRefs[0] ? trackRefs[0].ref : '');
    var selectedStudioId = ui.spRecStudioId || sp.activeStudioId || 'home';

    return [
      '<div class="stack-md">',
      '  <div class="sp-card stack-sm">',
      '    <div>',
      '      <div class="sp-eyebrow">Sessions studio</div>',
      '      <h2 class="sp-title-md">Programmer une session d’enregistrement</h2>',
      '    </div>',
      trackRefs.length === 0
        ? '<div class="sp-empty"><div class="text-sm font-bold">Aucune piste prête</div><div class="text-xs text-muted">Crée d’abord une production pour programmer des sessions.</div><button type="button" class="btn btn-sm btn-primary" data-action="sp-open-new">Nouvelle production</button></div>'
        : [
          '<form id="sp-create-session-form" class="sp-grid-2">',
          '  <div><label class="field-label" for="sp-ses-track">Morceau</label><select id="sp-ses-track" class="select-field">',
          trackRefs.map(function (tr) {
            return '<option value="' + esc(tr.ref) + '" ' + (tr.ref === activeRef ? 'selected' : '') + '>' + esc(tr.track.title) + ' — ' + esc(tr.prod.title) + ' (' + D().formatDurationMMSS(tr.track.durationSec) + ')</option>';
          }).join(''),
          '  </select></div>',
          '  <div><label class="field-label" for="sp-ses-studio">Studio</label><select id="sp-ses-studio" class="select-field">',
          D().STUDIOS_CATALOG.map(function (st) {
            var acc = E().isStudioAccessible(state, st.id);
            return '<option value="' + st.id + '" ' + (st.id === selectedStudioId ? 'selected' : '') + '>' + esc(st.name) + ' · Niv.' + st.level + (acc ? ' (Dispo)' : ' (À louer/acheter)') + '</option>';
          }).join(''),
          '  </select></div>',
          '  <div><label class="field-label" for="sp-ses-takes">Nombre de prises (1–8)</label><input id="sp-ses-takes" class="input-field mono" type="number" min="1" max="8" value="4" /></div>',
          '  <div><label class="field-label" for="sp-ses-budget">Budget qualité bonus (€)</label><input id="sp-ses-budget" class="input-field mono" type="number" min="0" step="50" value="0" /></div>',
          '  <div style="grid-column:1 / -1"><button type="submit" class="btn btn-primary w-full">Lancer la session d’enregistrement</button></div>',
          '</form>',
        ].join(''),
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">File des sessions (' + sp.sessions.length + ')</h3>',
      sp.sessions.length === 0
        ? '<div class="text-xs text-muted">Aucune session enregistrée pour l’instant.</div>'
        : '<div class="sp-row-list">' + sp.sessions.slice(0, 15).map(function (ses) {
            return [
              '<div class="sp-row flex-wrap">',
              '  <div class="min-w-0 flex-1">',
              '    <div class="text-sm font-bold">' + esc(ses.trackTitle) + (ses.isRetake ? ' · Reprise' : '') + '</div>',
              '    <div class="text-xs text-muted mono">' + esc(ses.studioName) + ' · ' + ses.takes + ' prises · ' + ses.hours + ' h · ' + fmtC(ses.cost) + ' · Fin J' + ses.endDay + '</div>',
              '    <div class="sp-progress-track" style="margin-top:5px"><div class="sp-progress-fill" style="width:' + ses.progressPct + '%"></div></div>',
              '  </div>',
              '  <div class="flex-row" style="gap:5px">',
              ses.status === 'en_cours'
                ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-complete-session" data-id="' + esc(ses.id) + '">Terminer</button>'
                : '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-retake-session" data-prod="' + esc(ses.productionId) + '" data-track="' + esc(ses.trackId) + '" data-studio="' + esc(ses.studioId) + '">Refaire</button>',
              '  </div>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Studios & Installations</h3>',
      '    <div class="sp-grid-2">',
      D().STUDIOS_CATALOG.map(function (st) {
        var bon = E().getStudioBonuses(sp, st.id);
        var stState = bon.state;
        var rentedDaysLeft = Math.max(0, (stState.rentedUntilDay || -1) - state.artist.dayOffset);
        return [
          '<div class="sp-studio-tile stack-xs">',
          '  <div class="flex-between">',
          '    <strong class="text-sm">' + esc(st.name) + '</strong>',
          '    <span class="text-xs text-muted mono">Niv.' + st.level + ' · Cap. ' + bon.capacity + '</span>',
          '  </div>',
          '  <div class="text-xs text-muted">' + esc(st.subtitle) + '</div>',
          '  <div class="text-xs mono">Qualité +' + bon.qualityBonus + ' · Remise coût -' + bon.costReductionPct + '% · Installations ' + st.installQuality + '/100</div>',
          '  <div class="text-xs ' + (stState.owned ? 'text-emerald' : (rentedDaysLeft > 0 ? 'text-sky' : 'text-muted')) + '">' + (stState.owned ? 'Possédé' : (rentedDaysLeft > 0 ? ('Loué · ' + rentedDaysLeft + ' j. restants') : ('Location ' + fmtC(st.rentCost) + '/sem. · Achat ' + fmtC(st.buyCost)))) + '</div>',
          (!stState.owned ? '<div class="flex-row" style="gap:6px"><button type="button" class="btn btn-sm btn-subtle" data-action="sp-rent-studio" data-id="' + st.id + '" data-days="7">Louer 7j</button><button type="button" class="btn btn-sm btn-primary" data-action="sp-buy-studio" data-id="' + st.id + '">Acheter</button></div>' : '<button type="button" class="btn btn-sm ' + (sp.activeStudioId === st.id ? 'btn-emerald' : 'btn-subtle') + '" data-action="sp-set-active-studio" data-id="' + st.id + '">' + (sp.activeStudioId === st.id ? 'Studio actif' : 'Définir actif') + '</button>'),
          '</div>',
        ].join('');
      }).join(''),
      '    </div>',
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Équipements & Améliorations (studio actif : ' + esc(D().getStudioById(sp.activeStudioId).name) + ')</h3>',
      '    <div class="sp-row-list">',
      D().EQUIPMENT_UPGRADES.map(function (eq) {
        var curSt = sp.studiosState[sp.activeStudioId] || { owned: false, equipmentIds: [] };
        var curMeta = D().getStudioById(sp.activeStudioId);
        var installed = curSt.equipmentIds.indexOf(eq.id) !== -1;
        var canBuy = curSt.owned && !installed && curMeta.level >= eq.minLevel;
        return [
          '<div class="sp-row">',
          '  <div class="min-w-0 flex-1">',
          '    <div class="text-sm font-bold">' + esc(eq.name) + '</div>',
          '    <div class="text-xs text-muted">' + esc(eq.desc) + '</div>',
          '    <div class="text-xs mono text-muted">Qualité +' + eq.qualityBonus + ' · Coût -' + eq.costReductionPct + '% · Vitesse +' + eq.sessionSpeedBonus + '% · Niv. min ' + eq.minLevel + '</div>',
          '  </div>',
          installed
            ? '<span class="text-xs font-bold text-emerald">Installé ✓</span>'
            : '<button type="button" class="btn btn-sm btn-primary" ' + (!canBuy ? 'disabled' : '') + ' data-action="sp-install-eq" data-studio="' + esc(sp.activeStudioId) + '" data-eq="' + eq.id + '">' + fmtC(eq.cost) + '</button>',
          '</div>',
        ].join('');
      }).join(''),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderMixMasterTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var trackRefs = renderAllTrackRefs(sp);
    var cur = trackRefs.find(function (x) { return x.ref === ui.spMixTrackRef; }) || trackRefs[0] || null;
    if (!cur) {
      return '<div class="sp-card sp-empty"><div class="text-sm font-bold">Aucun morceau à mixer</div><div class="text-xs text-muted">Crée une production puis lance l’enregistrement pour accéder à la console Mixage & Mastering.</div><button type="button" class="btn btn-sm btn-primary" data-action="sp-open-new">Nouvelle production</button></div>';
    }
    var trk = cur.track;
    var prod = cur.prod;
    var bd = trk.qualityBreakdown || E().computeTrackQualityBreakdown(state, prod, trk);
    var durF = D().computeDurationFactor(trk.durationSec);
    var red = E().getStudioBonuses(sp, trk.studioId || sp.activeStudioId).costReductionPct;
    var mixTier = ui.spMixTier || 'professionnel';
    var masterTier = ui.spMasterTier || 'professionnel';

    return [
      '<div class="stack-md">',
      '  <div class="sp-card stack-md">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="sp-eyebrow">Post-production audio</div>',
      '        <h2 class="sp-title-md">Mixage & Mastering</h2>',
      '      </div>',
      '      <select id="sp-mix-track-sel" class="select-field" style="max-width:260px">',
      trackRefs.map(function (x) {
        return '<option value="' + esc(x.ref) + '" ' + (x.ref === cur.ref ? 'selected' : '') + '>' + esc(x.track.title) + ' (' + esc(x.prod.title) + ')</option>';
      }).join(''),
      '      </select>',
      '    </div>',

      '    <div class="sp-grid-2">',
      '      <div class="sp-console-col stack-xs">',
      '        <div class="flex-between"><h3 class="text-sm font-extrabold">Mixage</h3><span class="mono text-xs text-sky">' + bd.mixing + '/100</span></div>',
      [
        { l: 'Équilibre sonore', v: bd.mixDetails.equilibre },
        { l: 'Clarté', v: bd.mixDetails.clarte },
        { l: 'Cohérence instrumentale', v: bd.mixDetails.coherence },
        { l: 'Qualité vocale', v: bd.mixDetails.voix },
      ].map(function (row) {
        return '<div class="stack-xs"><div class="flex-between text-xs text-muted"><span>' + row.l + '</span><span class="mono">' + row.v + '</span></div><div class="sp-progress-track"><div class="sp-progress-fill" style="width:' + row.v + '%"></div></div></div>';
      }).join(''),
      '        <div class="sp-tier-row">',
      D().SERVICE_TIERS.map(function (t) {
        var cost = Math.round(t.mixCost * durF.costMult * (1 - red / 100));
        return '<button type="button" class="sp-tier-btn ' + (mixTier === t.id ? 'active' : '') + '" data-action="sp-pick-mix-tier" data-tier="' + t.id + '"><span class="text-xs font-bold">' + t.label + '</span><span class="mono text-xs">' + fmtC(cost) + '</span></button>';
      }).join(''),
      '        </div>',
      '        <button type="button" class="btn btn-primary w-full" data-action="sp-apply-mix" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-tier="' + mixTier + '">Appliquer Mixage (' + esc(D().getServiceTier(mixTier).label) + ')</button>',
      '      </div>',

      '      <div class="sp-console-col stack-xs">',
      '        <div class="flex-between"><h3 class="text-sm font-extrabold">Mastering</h3><span class="mono text-xs text-emerald">' + bd.mastering + '/100</span></div>',
      [
        { l: 'Finition sonore', v: bd.masterDetails.finition },
        { l: 'Optimisation qualité', v: bd.masterDetails.optimisation },
        { l: 'Préparation distribution', v: bd.masterDetails.distribution },
        { l: 'Validation finale', v: bd.masterDetails.validation },
      ].map(function (row) {
        return '<div class="stack-xs"><div class="flex-between text-xs text-muted"><span>' + row.l + '</span><span class="mono">' + row.v + '</span></div><div class="sp-progress-track"><div class="sp-progress-fill fill-emerald" style="width:' + row.v + '%"></div></div></div>';
      }).join(''),
      '        <div class="sp-tier-row">',
      D().SERVICE_TIERS.map(function (t) {
        var cost = Math.round(t.masterCost * durF.costMult * (1 - red / 100));
        return '<button type="button" class="sp-tier-btn ' + (masterTier === t.id ? 'active' : '') + '" data-action="sp-pick-master-tier" data-tier="' + t.id + '"><span class="text-xs font-bold">' + t.label + '</span><span class="mono text-xs">' + fmtC(cost) + '</span></button>';
      }).join(''),
      '        </div>',
      '        <button type="button" class="btn btn-emerald w-full" data-action="sp-apply-master" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '" data-tier="' + masterTier + '">Valider Mastering (' + esc(D().getServiceTier(masterTier).label) + ')</button>',
      '      </div>',
      '    </div>',
      '    <div class="sp-row">',
      '      <span class="text-xs text-muted">Note globale actuelle : <strong class="mono text-primary">' + bd.total + '/100</strong> · Durée ' + D().formatDurationMMSS(trk.durationSec) + '</span>',
      (!trk.vaultSongId ? '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-finalize-track" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">Envoyer au Coffre</button>' : '<span class="text-xs text-emerald font-bold">Finalisé dans le catalogue ✓</span>'),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderCollabsTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var q = (ui.spCollabSearch || '').trim().toLowerCase();
    var artists = E().getAvailableCollabArtists(bridge).filter(function (a) {
      if (!q) return true;
      return a.name.toLowerCase().indexOf(q) !== -1 || a.genre.toLowerCase().indexOf(q) !== -1;
    });
    var trackRefs = renderAllTrackRefs(sp);
    var defArtist = ui.spCollabArtist && artists.some(function (a) { return a.name === ui.spCollabArtist; })
      ? ui.spCollabArtist
      : (artists[0] ? artists[0].name : '');
    var defObj = artists.find(function (a) { return a.name === defArtist; }) || artists[0];

    return [
      '<div class="stack-md">',
      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="sp-eyebrow">Featurings & invitations</div>',
      '        <h2 class="sp-title-md">Collaborations artistiques</h2>',
      '      </div>',
      '      <input id="sp-collab-search" class="input-field" style="max-width:190px;min-height:36px" type="search" placeholder="Chercher un artiste..." value="' + esc(ui.spCollabSearch) + '" />',
      '    </div>',
      '    <form id="sp-collab-form" class="sp-grid-2">',
      '      <div><label class="field-label" for="sp-col-artist">Artiste invité</label><select id="sp-col-artist" class="select-field">',
      artists.map(function (a) {
        return '<option value="' + esc(a.name) + '" ' + (a.name === defArtist ? 'selected' : '') + '>' + esc(a.name) + ' · ' + esc(a.genre) + ' (réf. ' + fmtC(a.cost) + ')</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-col-track">Associer au morceau</label><select id="sp-col-track" class="select-field">',
      '        <option value="">Proposition libre</option>',
      trackRefs.map(function (tr) {
        return '<option value="' + esc(tr.ref) + '" ' + (ui.spCollabTrackRef === tr.ref ? 'selected' : '') + '>' + esc(tr.track.title) + ' — ' + esc(tr.prod.title) + '</option>';
      }).join(''),
      '      </select></div>',
      '      <div><label class="field-label" for="sp-col-fee">Cachet proposé (€)</label><input id="sp-col-fee" class="input-field mono" type="number" min="0" step="100" value="' + (defObj ? defObj.cost : 1200) + '" /></div>',
      '      <div><label class="field-label" for="sp-col-credits">Crédits (%) / Revenus (%)</label><div class="flex-row" style="gap:8px"><input id="sp-col-credits" class="input-field mono" type="number" min="10" max="70" value="35" /><input id="sp-col-rev" class="input-field mono" type="number" min="5" max="60" value="25" /></div></div>',
      '      <div style="grid-column:1 / -1"><button type="submit" class="btn btn-primary w-full">Envoyer la proposition</button></div>',
      '    </form>',
      '  </div>',

      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Historique des collaborations (' + sp.collaborations.length + ')</h3>',
      sp.collaborations.length === 0
        ? '<div class="text-xs text-muted">Aucune proposition envoyée pour le moment.</div>'
        : '<div class="sp-row-list">' + sp.collaborations.map(function (c) {
            return [
              '<div class="sp-row">',
              '  <div>',
              '    <div class="text-sm font-bold">' + esc(c.artistName) + ' · ' + fmtC(c.offerFee) + '</div>',
              '    <div class="text-xs text-muted mono">Crédits ' + c.creditSplit + '% · Revenus ' + c.revenueSplit + '% · ' + esc(c.reason) + '</div>',
              '  </div>',
              '  <span class="text-xs font-bold ' + (c.status === 'acceptee' ? 'text-emerald' : 'text-rose') + '">' + (c.status === 'acceptee' ? 'Acceptée' : 'Refusée') + '</span>',
              '</div>',
            ].join('');
          }).join('') + '</div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderTrackDetailModalHtml(bridge, state, ui, sp, refStr) {
    var parts = String(refStr || '').split('::');
    var prod = sp.productions.find(function (p) { return p.id === parts[0]; });
    var trk = prod ? prod.tracks.find(function (t) { return t.id === parts[1]; }) : null;
    if (!prod || !trk) return '';
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    E().ensureTrackStages(trk, state);
    E().ensureTrackVersions(trk, state, prod);
    var bd = trk.qualityBreakdown || E().computeTrackQualityBreakdown(state, prod, trk);
    var identity = trk.identity || E().computeSongIdentity(state, prod, trk, bd);
    var p = D().getProducerById(trk.producerId);

    return [
      '<div class="sp-card stack-md" style="border-color:rgba(139,92,246,0.4)">',
      '  <div class="flex-between flex-wrap" style="gap:8px">',
      '    <div>',
      '      <div class="sp-eyebrow">Fiche détaillée du morceau' + (trk.paused ? ' · EN PAUSE' : '') + '</div>',
      '      <h3 class="sp-title-lg">' + esc(trk.title) + '</h3>',
      '      <div class="text-xs text-muted mono">' + esc(prod.title) + ' · ' + D().formatDurationMMSS(trk.durationSec) + ' · ' + (trk.bpm || 120) + ' BPM · ' + esc(p.name) + ' · Coût ' + fmtC(trk.actualCost || 0) + '</div>',
      '    </div>',
      '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-close-inspect">Fermer</button>',
      '  </div>',
      '  <div class="sp-kpi-strip">',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Qualité globale</span><span class="sp-kpi-val text-amber">' + bd.total + '/100</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Potentiel commercial</span><span class="sp-kpi-val">' + identity.commercialPotential + '/100</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Potentiel mondial</span><span class="sp-kpi-val">' + identity.internationalPotential + '/100</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Versions</span><span class="sp-kpi-val">' + (trk.versions ? trk.versions.length : 1) + '</span></div>',
      '  </div>',
      renderTrackStagesPanel(bridge, state, ui, prod, trk),
      '  <div class="stack-xs">',
      '    <div class="sp-eyebrow">Identité musicale (12 axes actifs en simulation)</div>',
      renderIdentityMatrix(identity, esc),
      '  </div>',
      renderVersionManager(bridge, state, ui, prod, trk),
      '  <div class="sp-row">',
      '    <span class="text-xs"><strong>Partager l’annonce :</strong></span>',
      '    <div class="flex-row flex-wrap" style="gap:6px">',
      ['allgram', 'alltok', 'alltub', 'allx'].map(function (pl) {
        var names = { allgram: 'AllGram', alltok: 'AllTok', alltub: 'AllTub', allx: 'AllX' };
        return '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-share-social" data-platform="' + pl + '" data-prod="' + esc(prod.id) + '" data-track="' + esc(trk.id) + '">' + names[pl] + '</button>';
      }).join(''),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderCatalogTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var fmtCompact = bridge.formatCompactNumber || function (n) { return String(Math.round(Number(n) || 0)); };
    var getGenreName = bridge.getGenreLabel || function (id) { return id || ''; };
    var getFmtLabel = bridge.getProjectFormatLabel || function (id) { return id || ''; };
    var getCertLabel = bridge.getCertificationLabel || function () { return 'Aucune'; };
    var getLifeLabel = bridge.getLifecycleLabel || function () { return ''; };
    var getPlaylists = bridge.getEligiblePlaylistsForSong || function () { return []; };
    var certTiers = bridge.CERT_TIERS || [];
    var promoCampaigns = bridge.PROMO_CAMPAIGNS || [];
    var clipOptions = bridge.CLIP_OPTIONS || [];
    var playIcon = bridge.svgIcon ? bridge.svgIcon('play', 15) : '▶';

    var q = (ui.spCatSearch || '').trim().toLowerCase();
    var catF = ui.spCatFilter || 'all';
    var sortBy = ui.spCatSort || 'recent';

    var studioByVaultId = {};
    renderAllTrackRefs(sp).forEach(function (x) {
      if (x.track.vaultSongId) studioByVaultId[x.track.vaultSongId] = x;
    });

    var entries = [];

    // 1. Released & Vault singles (state.songs)
    (state.songs || []).forEach(function (s, idx) {
      var stRef = studioByVaultId[s.id] || null;
      var category = s.released ? 'singles' : 'vault';
      entries.push({
        kind: s.released ? 'released_song' : 'vault_song',
        category: category,
        song: s,
        idx: idx,
        studioRef: stRef,
        title: s.title,
        subtitle: (stRef ? stRef.prod.title : (s.studioName || '')) + ' ' + getGenreName(s.genre) + ' ' + (s.featuringArtist || ''),
        streams: s.totalStreams || 0,
        quality: s.quality || 60,
        cost: stRef ? (stRef.track.actualCost || 0) : 0,
        dayOffset: s.releaseDayOffset || s.createdDayOffset || (stRef ? stRef.track.createdDayOffset : 0) || 0,
      });
    });

    // 2. Projects (Albums / EP / Mixtapes / Deluxe)
    (state.projects || []).forEach(function (p, idx) {
      var isDeluxe = p.format === 'deluxe';
      entries.push({
        kind: isDeluxe ? 'deluxe_project' : 'album_project',
        category: isDeluxe ? 'deluxe' : 'albums',
        project: p,
        idx: idx + 12,
        title: p.title,
        subtitle: getFmtLabel(p.format) + ' ' + getGenreName(p.genre),
        streams: p.totalStreams || 0,
        quality: p.quality || 60,
        cost: 0,
        dayOffset: p.releaseDayOffset || 0,
      });
    });

    // 3. In-production Studio tracks not yet sent to vault
    renderAllTrackRefs(sp).forEach(function (x) {
      if (x.track.vaultSongId && (state.songs || []).some(function (s) { return s.id === x.track.vaultSongId; })) return;
      var pr = D().getProducerById(x.track.producerId);
      entries.push({
        kind: 'studio_wip',
        category: 'inprod',
        studioRef: x,
        title: x.track.title,
        subtitle: x.prod.title + ' ' + getGenreName(x.track.genre) + ' ' + pr.name,
        streams: 0,
        quality: x.track.quality || 0,
        cost: x.track.actualCost || 0,
        dayOffset: x.track.createdDayOffset || 0,
      });
    });

    var counts = {
      all: entries.length,
      inprod: entries.filter(function (e) { return e.category === 'inprod'; }).length,
      vault: entries.filter(function (e) { return e.category === 'vault'; }).length,
      singles: entries.filter(function (e) { return e.category === 'singles'; }).length,
      albums: entries.filter(function (e) { return e.category === 'albums'; }).length,
      deluxe: entries.filter(function (e) { return e.category === 'deluxe'; }).length,
    };

    var filtered = entries.filter(function (it) {
      if (catF !== 'all' && it.category !== catF) return false;
      if (q && (it.title + ' ' + it.subtitle).toLowerCase().indexOf(q) === -1) return false;
      return true;
    });

    filtered.sort(function (a, b) {
      if (sortBy === 'streams') return b.streams - a.streams;
      if (sortBy === 'quality') return b.quality - a.quality;
      if (sortBy === 'title') return a.title.localeCompare(b.title);
      if (sortBy === 'cost') return b.cost - a.cost;
      return b.dayOffset - a.dayOffset;
    });

    function renderCertProgress(totalStreams, fillCls) {
      if (certTiers.length === 0) return '';
      var nextTier = certTiers.find(function (t) { return totalStreams < t.threshold; });
      var pct = nextTier ? clamp(Math.round((totalStreams / nextTier.threshold) * 100), 3, 100) : 100;
      return [
        '<div class="stack-xs">',
        '  <div class="flex-between text-xs text-muted">',
        '    <span>' + (nextTier ? ('Cap ' + esc(nextTier.label) + ' (' + fmtCompact(nextTier.threshold) + ')') : 'Certification maximale atteinte') + '</span>',
        '    <span class="mono">' + pct + '%</span>',
        '  </div>',
        '  <div class="sp-progress-track"><div class="sp-progress-fill ' + (fillCls || '') + '" style="width:' + pct + '%"></div></div>',
        '</div>',
      ].join('');
    }

    function renderEntryHtml(it) {
      if (it.kind === 'released_song') {
        var s = it.song;
        var playlists = getPlaylists(s, state);
        return [
          '<div class="sp-catalog-card stack-sm">',
          '  <div class="flex-between flex-wrap" style="gap:10px">',
          '    <div class="flex-row min-w-0 flex-1" style="gap:10px">',
          '      <button type="button" class="icon-btn btn-interactive" data-action="preview-track" data-seed="' + it.idx + '" title="Écouter un extrait">' + playIcon + '</button>',
          '      <div class="min-w-0 flex-1">',
          '        <div class="text-xs text-muted">' + esc(getCertLabel(s.certification)) + (getLifeLabel(s.lifecyclePhase) ? (' · ' + esc(getLifeLabel(s.lifecyclePhase))) : '') + (s.releaseOutcome ? (' · ' + esc(s.releaseOutcome)) : '') + (playlists.length ? (' · ' + esc(playlists.map(function (pl) { return pl.name; }).join(', '))) : '') + '</div>',
          '        <div class="text-sm font-extrabold truncate">' + esc(s.title) + (s.featuringArtist ? (' (feat. ' + esc(s.featuringArtist) + ')') : '') + '</div>',
          '        <div class="text-xs text-muted mono">' + fmtCompact(s.totalStreams || 0) + ' streams · +' + fmtCompact(s.dailyStreams || 0) + '/j · ' + fmtC(s.revenueEarned || 0) + (s.currentChartPos ? (' · Chart #' + s.currentChartPos) : '') + '</div>',
          '      </div>',
          '    </div>',
          (it.studioRef ? '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-inspect-track-ref" data-ref="' + esc(it.studioRef.ref) + '">Fiche</button>' : ''),
          '  </div>',
          renderCertProgress(s.totalStreams || 0, ''),
          '  <div class="flex-row flex-wrap" style="gap:6px">',
          promoCampaigns.slice(0, 3).map(function (pm) {
            return '<button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="promote-song" data-song="' + esc(s.id) + '" data-promo="' + esc(pm.id) + '">' + esc(pm.name) + ' (' + fmtC(pm.cost) + ')</button>';
          }).join(''),
          (!s.hasClip ? clipOptions.slice(0, 2).map(function (cl) {
            return '<button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="shoot-clip" data-song="' + esc(s.id) + '" data-clip="' + esc(cl.id) + '">Clip ' + esc(cl.name) + ' (' + fmtC(cl.cost) + ')</button>';
          }).join('') : '<span class="text-xs font-bold text-emerald">Clip AllTub actif (' + esc(s.clipStyle || 'Officiel') + ')</span>'),
          '  </div>',
          '</div>',
        ].join('');
      }

      if (it.kind === 'vault_song') {
        var vs = it.song;
        return [
          '<div class="sp-catalog-card stack-xs">',
          '  <div class="flex-between flex-wrap" style="gap:10px">',
          '    <div class="min-w-0 flex-1">',
          '      <div class="text-xs text-sky font-bold">Coffre · Prêt à sortir · ' + esc(getGenreName(vs.genre)) + '</div>',
          '      <div class="text-sm font-extrabold truncate">' + esc(vs.title) + (vs.featuringArtist ? (' (feat. ' + esc(vs.featuringArtist) + ')') : '') + '</div>',
          '      <div class="text-xs text-muted mono">Qualité ' + (vs.quality || 60) + '/99 · ' + D().formatDurationMMSS(vs.durationSec || 192) + (vs.studioName ? (' · ' + esc(vs.studioName)) : '') + '</div>',
          '    </div>',
          '    <div class="flex-row flex-wrap" style="gap:6px">',
          '      <button type="button" class="btn btn-sm btn-contrast btn-interactive" data-action="release-song" data-id="' + esc(vs.id) + '" data-promo="">Publier</button>',
          '      <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="open-release-planner" data-song="' + esc(vs.id) + '">Planifier</button>',
          '      <button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="release-song" data-id="' + esc(vs.id) + '" data-promo="teasers_buzz">+ AllGram</button>',
          '      <button type="button" class="btn btn-sm btn-emerald btn-interactive" data-action="release-song" data-id="' + esc(vs.id) + '" data-promo="press_itw">+ Médias</button>',
          (it.studioRef ? '<button type="button" class="btn btn-sm btn-subtle" data-action="sp-inspect-track-ref" data-ref="' + esc(it.studioRef.ref) + '">Fiche</button>' : ''),
          '    </div>',
          '  </div>',
          '</div>',
        ].join('');
      }

      if (it.kind === 'album_project' || it.kind === 'deluxe_project') {
        var pj = it.project;
        var isDel = it.kind === 'deluxe_project';
        var parentAlb = isDel ? (state.projects || []).find(function (al) { return al.id === pj.parentAlbumId; }) : null;
        var trackTitles = (pj.trackIds || []).map(function (tid) {
          var found = (state.songs || []).find(function (sg) { return sg.id === tid; });
          return found ? found.title : '';
        }).filter(Boolean);
        return [
          '<div class="sp-catalog-card stack-sm">',
          '  <div class="flex-between flex-wrap" style="gap:10px">',
          '    <div class="flex-row min-w-0 flex-1" style="gap:10px">',
          '      <button type="button" class="icon-btn btn-interactive" data-action="preview-track" data-seed="' + it.idx + '" title="Écouter un extrait">' + playIcon + '</button>',
          '      <div class="min-w-0 flex-1">',
          '        <div class="text-xs ' + (isDel ? 'text-amber' : 'text-violet') + ' font-bold">' + (isDel ? ('Édition Deluxe' + (parentAlb ? (' · Suite de « ' + esc(parentAlb.title) + ' »') : '')) : (esc(getFmtLabel(pj.format)) + ' · Qualité ' + (pj.quality || 60) + '/99')) + (pj.releaseOutcome ? (' · ' + esc(pj.releaseOutcome)) : '') + '</div>',
          '        <div class="text-sm font-extrabold truncate">' + esc(pj.title) + '</div>',
          '        <div class="text-xs text-muted mono">' + (pj.trackIds || []).length + ' titre(s) · ' + esc(getCertLabel(pj.certification)) + ' · ' + fmtCompact(pj.totalStreams || 0) + ' streams</div>',
          '      </div>',
          '    </div>',
          '  </div>',
          (trackTitles.length ? '<div class="text-xs text-muted truncate">' + (isDel ? 'Bonus : ' : 'Titres : ') + esc(trackTitles.join(' · ')) + '</div>' : ''),
          renderCertProgress(pj.totalStreams || 0, isDel ? '' : 'fill-emerald'),
          '  <div class="flex-row flex-wrap" style="gap:6px">',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="promote-project" data-id="' + esc(pj.id) + '" data-promo="teasers_buzz">Promo AllGram (420 €)</button>',
          '    <button type="button" class="btn btn-sm btn-subtle btn-interactive" data-action="promote-project" data-id="' + esc(pj.id) + '" data-promo="targeted_ads">Sponsoring Alltify (4 200 €)</button>',
          (pj.format === 'album' ? '<button type="button" class="btn btn-sm btn-primary btn-interactive" data-action="sp-open-deluxe-for" data-id="' + esc(pj.id) + '">Créer une Deluxe</button>' : ''),
          '  </div>',
          '</div>',
        ].join('');
      }

      // studio_wip
      var x = it.studioRef;
      var pr = D().getProducerById(x.track.producerId);
      return [
        '<div class="sp-row flex-wrap">',
        '  <div class="min-w-0 flex-1">',
        '    <div class="text-sm font-bold truncate">' + esc(x.track.title) + (x.track.collaborators.length ? (' · feat. ' + esc(x.track.collaborators.map(function (c) { return c.name; }).join(', '))) : '') + '</div>',
        '    <div class="text-xs text-muted mono">' + esc(x.prod.title) + ' · ' + esc(getGenreName(x.track.genre)) + ' · ' + esc(pr.name) + ' · ' + D().formatDurationMMSS(x.track.durationSec) + ' · Q ' + (x.track.quality || 0) + '/100 · ' + fmtC(x.track.actualCost || 0) + '</div>',
        '  </div>',
        '  <div class="flex-row" style="gap:6px">',
        renderStatusText(x.track.status, esc),
        '    <button type="button" class="btn btn-sm btn-subtle" data-action="sp-inspect-track-ref" data-ref="' + esc(x.ref) + '">Fiche</button>',
        '    <button type="button" class="btn btn-sm btn-primary" data-action="sp-open-prod" data-id="' + esc(x.prod.id) + '">Ouvrir</button>',
        '  </div>',
        '</div>',
      ].join('');
    }

    var vaultMatches = E().searchVaultItems(state, {
      query: q,
      status: ui.spVaultStatusFilter || 'all',
      projectId: ui.spVaultProjFilter || 'all',
      sort: sortBy === 'quality' || sortBy === 'title' ? sortBy : 'recent',
    });

    function renderVaultArchivesPanel() {
      var vStatuses = D().VAULT_STATUSES || [];
      var targetPickMap = ui.spVaultTargetPick || {};
      var openProds = (sp.productions || []).filter(function (p) { return !p.releasedProjectId; });
      if ((sp.vaultItems || []).length === 0 && catF !== 'vault') return '';
      return [
        '  <div class="sp-card stack-sm">',
        '    <div class="flex-between flex-wrap" style="gap:8px">',
        '      <div>',
        '        <div class="sp-eyebrow">Coffre inédit persistant (démos, pauses & archives)</div>',
        '        <h3 class="sp-title-md">Archives musicales (' + vaultMatches.length + ' / ' + (sp.vaultItems || []).length + ')</h3>',
        '      </div>',
        '      <div class="flex-row flex-wrap" style="gap:6px">',
        '        <select id="sp-vault-status-sel" class="select-field" style="width:142px;min-height:36px">',
        '          <option value="all" ' + ((ui.spVaultStatusFilter || 'all') === 'all' ? 'selected' : '') + '>Tous statuts</option>',
        vStatuses.map(function (vs) {
          return '<option value="' + esc(vs.id) + '" ' + (ui.spVaultStatusFilter === vs.id ? 'selected' : '') + '>' + esc(vs.label) + '</option>';
        }).join(''),
        '        </select>',
        '        <select id="sp-vault-proj-sel" class="select-field" style="width:162px;min-height:36px">',
        '          <option value="all" ' + ((ui.spVaultProjFilter || 'all') === 'all' ? 'selected' : '') + '>Tous projets</option>',
        (sp.productions || []).map(function (pr) {
          return '<option value="' + esc(pr.id) + '" ' + (ui.spVaultProjFilter === pr.id ? 'selected' : '') + '>' + esc(pr.title) + '</option>';
        }).join(''),
        '        </select>',
        '      </div>',
        '    </div>',
        vaultMatches.length === 0
          ? '<div class="text-xs text-muted">Aucune archive dans ce filtre. Utilise le bouton « Coffre » sur un morceau en production pour conserver une démo ou une piste en pause sans perte.</div>'
          : '<div class="sp-row-list">' + vaultMatches.map(function (vi) {
              var stMeta = D().getVaultStatusMeta(vi.status);
              var verCount = Array.isArray(vi.versions) ? vi.versions.length : 1;
              var pickedTarget = targetPickMap[vi.id] || '';
              return [
                '<div class="sp-catalog-card stack-xs">',
                '  <div class="flex-between flex-wrap" style="gap:8px">',
                '    <div class="min-w-0 flex-1">',
                '      <div class="text-xs font-bold text-' + stMeta.tone + '">' + esc(stMeta.label) + ' · ' + esc(getGenreName(vi.genre)) + ' · ' + verCount + ' version(s)</div>',
                '      <div class="text-sm font-extrabold truncate">' + esc(vi.title) + '</div>',
                '      <div class="text-xs text-muted mono">Origine : ' + esc(vi.originProdTitle || '—') + ' · Q ' + (vi.quality || 0) + '/100 · ' + D().formatDurationMMSS(vi.durationSec || 195) + '</div>',
                '    </div>',
                '    <div class="flex-row flex-wrap" style="gap:6px">',
                '      <select class="select-field sp-vault-target-sel" data-vault="' + esc(vi.id) + '" style="min-height:32px;max-width:155px;font-size:11px">',
                '        <option value="">Nouveau single</option>',
                openProds.map(function (op) {
                  return '<option value="' + esc(op.id) + '" ' + (pickedTarget === op.id ? 'selected' : '') + '>Vers : ' + esc(op.title) + '</option>';
                }).join(''),
                '      </select>',
                '      <button type="button" class="btn btn-sm btn-primary" data-action="sp-vault-resume" data-vault="' + esc(vi.id) + '">Reprendre</button>',
                (vi.status !== 'ready' ? '<button type="button" class="btn btn-sm btn-emerald" data-action="sp-vault-promote" data-vault="' + esc(vi.id) + '">Finaliser</button>' : ''),
                (vi.status !== 'abandoned' ? '<button type="button" class="btn btn-sm btn-rose" data-action="sp-vault-abandon" data-vault="' + esc(vi.id) + '">Abandonner</button>' : ''),
                '    </div>',
                '  </div>',
                '</div>',
              ].join('');
            }).join('') + '</div>',
        '  </div>',
      ].join('');
    }

    return [
      '<div class="stack-md">',
      (ui.spInspectTrackRef ? renderTrackDetailModalHtml(bridge, state, ui, sp, ui.spInspectTrackRef) : ''),
      renderDraftsStrip(bridge, state),
      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <div>',
      '        <div class="sp-eyebrow">Discographie, streams & productions</div>',
      '        <h2 class="sp-title-md">Catalogue (' + filtered.length + ')</h2>',
      '      </div>',
      '      <div class="flex-row flex-wrap" style="gap:6px">',
      '        <input id="sp-cat-search" class="input-field" style="width:170px;min-height:38px" type="search" placeholder="Rechercher..." value="' + esc(ui.spCatSearch) + '" />',
      '        <select id="sp-cat-sort" class="select-field" style="width:128px;min-height:38px">',
      '          <option value="recent" ' + (sortBy === 'recent' ? 'selected' : '') + '>Récents</option>',
      '          <option value="streams" ' + (sortBy === 'streams' ? 'selected' : '') + '>Streams</option>',
      '          <option value="quality" ' + (sortBy === 'quality' ? 'selected' : '') + '>Qualité</option>',
      '          <option value="title" ' + (sortBy === 'title' ? 'selected' : '') + '>Titre A–Z</option>',
      '          <option value="cost" ' + (sortBy === 'cost' ? 'selected' : '') + '>Coût</option>',
      '        </select>',
      '      </div>',
      '    </div>',
      '    <div class="sp-filter-row">',
      [
        { id: 'all', label: 'Tous (' + counts.all + ')' },
        { id: 'inprod', label: 'En prod (' + counts.inprod + ')' },
        { id: 'vault', label: 'Coffre (' + (counts.vault + (sp.vaultItems || []).length) + ')' },
        { id: 'singles', label: 'Singles (' + counts.singles + ')' },
        { id: 'albums', label: 'Albums (' + counts.albums + ')' },
        { id: 'deluxe', label: 'Deluxe (' + counts.deluxe + ')' },
      ].map(function (f) {
        return '<button type="button" class="sp-filter-btn ' + (catF === f.id ? 'active' : '') + '" data-action="sp-cat-filter" data-filter="' + f.id + '">' + f.label + '</button>';
      }).join(''),
      '    </div>',
      filtered.length === 0
        ? '<div class="sp-empty"><div class="text-sm font-bold">Aucun élément dans ce filtre</div><div class="text-xs text-muted">Lance une nouvelle production ou écris un titre pour remplir ton catalogue.</div><div class="flex-row" style="gap:8px"><button type="button" class="btn btn-sm btn-primary" data-action="sp-open-new">Nouvelle production</button><button type="button" class="btn btn-sm btn-subtle" data-action="sp-open-lyrics">Atelier paroles</button></div></div>'
        : '<div class="sp-row-list">' + filtered.map(renderEntryHtml).join('') + '</div>',
      '  </div>',
      ((catF === 'vault' || catF === 'all') ? renderVaultArchivesPanel() : ''),
      '</div>',
    ].join('');
  }

  function renderFinancesTab(bridge, state, ui, sp) {
    var esc = bridge.escapeHtml;
    var fmtC = bridge.formatCurrency;
    var stats = E().getOverviewStats(state);
    var catF = ui.spFinCat || 'all';
    var ledger = sp.ledger.filter(function (it) { return catF === 'all' || it.category === catF; });

    return [
      '<div class="stack-md">',
      '  <div class="sp-kpi-strip">',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Solde disponible</span><span class="sp-kpi-val text-emerald">' + fmtC(stats.availableBudget) + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Dépenses Studio</span><span class="sp-kpi-val text-amber">' + fmtC(stats.totalSpent) + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Transactions</span><span class="sp-kpi-val">' + sp.ledger.length + '</span></div>',
      '    <div class="sp-kpi-cell"><span class="sp-kpi-label">Contrats actifs</span><span class="sp-kpi-val text-violet">' + stats.activeContracts + '</span></div>',
      '  </div>',
      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Dépenses par poste</h3>',
      renderFinBarChart(sp.ledger, esc, fmtC),
      '  </div>',
      '  <div class="sp-card stack-sm">',
      '    <h3 class="sp-title-md">Budget prévu vs Coût réel par projet</h3>',
      sp.productions.length === 0
        ? '<div class="text-xs text-muted">Aucune production créée.</div>'
        : '<div class="sp-row-list">' + sp.productions.map(function (p) {
            var over = (p.actualCost || 0) > (p.plannedBudget || 0);
            return '<div class="sp-row"><div><div class="text-sm font-bold">' + esc(p.title) + '</div><div class="text-xs text-muted mono">Prévu ' + fmtC(p.plannedBudget || 0) + '</div></div><span class="mono font-bold ' + (over ? 'text-rose' : 'text-emerald') + '">' + fmtC(p.actualCost || 0) + '</span></div>';
          }).join('') + '</div>',
      '  </div>',
      '  <div class="sp-card stack-sm">',
      '    <div class="flex-between flex-wrap" style="gap:8px">',
      '      <h3 class="sp-title-md">Journal financier Studio</h3>',
      '      <select id="sp-fin-cat-sel" class="select-field" style="width:auto;min-height:36px">',
      '        <option value="all" ' + (catF === 'all' ? 'selected' : '') + '>Toutes catégories</option>',
      ['producteurs', 'studios', 'enregistrement', 'mixage', 'mastering', 'collaborations', 'equipements', 'contrats', 'reprises'].map(function (c) {
        return '<option value="' + c + '" ' + (catF === c ? 'selected' : '') + '>' + c + '</option>';
      }).join(''),
      '      </select>',
      '    </div>',
      ledger.length === 0
        ? '<div class="text-xs text-muted">Aucune écriture pour ce filtre.</div>'
        : '<div class="sp-row-list">' + ledger.slice(0, 40).map(function (it) {
            return '<div class="sp-row"><div><div class="text-xs font-bold">' + esc(it.label) + '</div><div class="text-xs text-muted mono">Sem. ' + it.week + ' · J' + it.dayOffset + ' · ' + esc(it.category) + '</div></div><span class="mono text-xs font-bold text-rose">-' + fmtC(it.amount) + '</span></div>';
          }).join('') + '</div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderTeamTab(bridge, state, ui, sp) {
    var sub = ui.spTeamSub || 'producers';
    var body = sub === 'recording'
      ? renderRecordingTab(bridge, state, ui, sp)
      : (sub === 'collabs' ? renderCollabsTab(bridge, state, ui, sp) : renderProducersTab(bridge, state, ui, sp));
    return [
      '<div class="stack-md">',
      '  <div class="sp-subnav" role="tablist" aria-label="Sous-rubriques Équipe">',
      [
        { id: 'producers', label: 'Producteurs' },
        { id: 'recording', label: 'Studios & Sessions' },
        { id: 'collabs', label: 'Collaborations' },
      ].map(function (s) {
        return '<button type="button" role="tab" aria-selected="' + (sub === s.id ? 'true' : 'false') + '" class="sp-subnav-btn ' + (sub === s.id ? 'active' : '') + '" data-action="sp-team-sub" data-sub="' + s.id + '">' + s.label + '</button>';
      }).join(''),
      '  </div>',
      body,
      '</div>',
    ].join('');
  }

  function renderStudioCenter(bridge, state, ui) {
    getUi(ui);
    if (global.StarzStudio213) {
      return global.StarzStudio213.render(bridge, state, ui);
    }
    var sp = E().ensureStudioState(state);
    var esc = bridge.escapeHtml;
    var tab = ui.spTab || 'overview';
    var contentHtml = '';
    if (tab === 'productions') contentHtml = renderProductionsTab(bridge, state, ui, sp);
    else if (tab === 'team') contentHtml = renderTeamTab(bridge, state, ui, sp);
    else if (tab === 'mixmaster') contentHtml = renderMixMasterTab(bridge, state, ui, sp);
    else if (tab === 'catalog') contentHtml = renderCatalogTab(bridge, state, ui, sp);
    else if (tab === 'finances') contentHtml = renderFinancesTab(bridge, state, ui, sp);
    else contentHtml = renderOverview(bridge, state, ui, sp);

    return [
      '<div class="sp-shell stack-md">',
      '  <div class="sp-topbar">',
      '    <span class="sp-brand">Studio</span>',
      '    <span class="text-xs text-muted mono">Solde ' + bridge.formatCurrency(state.artist.cash || 0) + '</span>',
      '  </div>',
      '  <nav class="sp-nav-bar" aria-label="Rubriques du Studio">',
      STUDIO_TABS.map(function (t) {
        return '<button type="button" class="sp-nav-pill ' + (tab === t.id ? 'active' : '') + '" data-action="sp-tab" data-tab="' + t.id + '">' + esc(t.label) + '</button>';
      }).join(''),
      '  </nav>',
      (global.StarzEmpireStudioUI ? global.StarzEmpireStudioUI.renderStudioLauncherStrip(bridge, state, ui) : ''),
      contentHtml,
      (global.StarzEmpireStudioUI ? global.StarzEmpireStudioUI.renderHubModal(bridge, state, ui) : ''),
      '</div>',
    ].join('');
  }

  function handleAction(action, target, bridge, state, ui) {
    if (global.StarzStudio213 && global.StarzStudio213.handleAction(action, target, bridge, state, ui)) {
      return true;
    }
    if (!action || action.indexOf('sp-') !== 0) return false;
    getUi(ui);
    var sp = E().ensureStudioState(state);

    if (action === 'sp-tab') {
      var reqTab = target.getAttribute('data-tab') || 'overview';
      if (reqTab === 'producers' || reqTab === 'recording' || reqTab === 'collabs') {
        ui.spTab = 'team';
        ui.spTeamSub = reqTab;
      } else {
        ui.spTab = reqTab;
      }
      if (ui.spTab === 'productions') ui.spShowNewModal = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-team-sub') {
      ui.spTab = 'team';
      ui.spTeamSub = target.getAttribute('data-sub') || 'producers';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-cat-filter') {
      ui.spCatFilter = target.getAttribute('data-filter') || 'all';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-open-deluxe-for') {
      var albId = target.getAttribute('data-id') || '';
      var alb = (state.projects || []).find(function (p) { return p.id === albId; });
      if (alb && alb.releaseWeek) {
        var elapsed = Math.max(0, (state.artist.weeksActive || 1) - alb.releaseWeek);
        if (elapsed < 12) {
          bridge.showToast('Une édition Deluxe se sort idéalement ~3 mois (12 sem.) après l’album parent (' + (12 - elapsed) + ' sem. restantes).', 'warn');
          return true;
        }
      }
      ui.spTab = 'productions';
      ui.spShowNewModal = true;
      ui.spActiveProdId = null;
      ui.spNewFormat = 'deluxe';
      ui.spNewParentAlbumId = albId;
      ui.spNewTitlePrefill = alb ? (alb.title + ' (Deluxe)') : '';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-3d-kind') {
      ui.sp3dKind = target.getAttribute('data-kind') || 'studio_console';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-open-lyrics') {
      ui.activeComposer = 'studio';
      ui.studioSection = 'accueil';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-open-new') {
      ui.spTab = 'productions';
      ui.spShowNewModal = true;
      ui.spActiveProdId = null;
      ui.spNewTitlePrefill = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-close-new') {
      ui.spShowNewModal = false;
      ui.spNewTitlePrefill = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-pick-format') {
      ui.spNewFormat = target.getAttribute('data-format') || 'single';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-prod-filter') {
      ui.spProdFilter = target.getAttribute('data-filter') || 'all';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-open-prod') {
      ui.spTab = 'productions';
      ui.spShowNewModal = false;
      ui.spActiveProdId = target.getAttribute('data-id');
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-back-prods') {
      ui.spActiveProdId = null;
      ui.spShowNewModal = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-prod-tone') {
      var prod = sp.productions.find(function (p) { return p.id === target.getAttribute('data-prod'); });
      if (prod) {
        prod.toneIdx = toInt(target.getAttribute('data-tone'), 0);
        prod.coverUrl = '';
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'sp-add-track') {
      var resAdd = E().addTrackToProduction(state, target.getAttribute('data-prod'), {}, bridge);
      bridge.showToast(resAdd.msg, resAdd.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-rm-track') {
      var resRm = E().removeTrackFromProduction(state, target.getAttribute('data-prod'), target.getAttribute('data-track'), bridge);
      bridge.showToast(resRm.msg, resRm.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-start-track') {
      var resSt = E().startTrackProduction(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'));
      bridge.showToast(resSt.msg, resSt.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-jump-record') {
      ui.spRecTrackRef = target.getAttribute('data-prod') + '::' + target.getAttribute('data-track');
      ui.spTab = 'team';
      ui.spTeamSub = 'recording';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-jump-mix') {
      ui.spMixTrackRef = target.getAttribute('data-prod') + '::' + target.getAttribute('data-track');
      ui.spTab = 'mixmaster';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-jump-collab') {
      ui.spCollabTrackRef = target.getAttribute('data-prod') + '::' + target.getAttribute('data-track');
      ui.spTab = 'team';
      ui.spTeamSub = 'collabs';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-inspect-track') {
      ui.spInspectTrackRef = target.getAttribute('data-prod') + '::' + target.getAttribute('data-track');
      ui.spTab = 'catalog';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-inspect-track-ref') {
      ui.spInspectTrackRef = target.getAttribute('data-ref');
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-close-inspect') {
      ui.spInspectTrackRef = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-finalize-track') {
      var fRes = E().finalizeTrackToVault(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'));
      bridge.showToast(fRes.msg, fRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-publish-prod') {
      var pubRes = E().publishProductionProject(state, bridge, target.getAttribute('data-prod'));
      bridge.showToast(pubRes.msg, pubRes.ok ? 'ok' : 'error');
      bridge.commit(true);
      return true;
    }
    if (action === 'sp-producer-cat') {
      ui.spProducerCatFilter = target.getAttribute('data-cat') || 'all';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-compare-toggle') {
      var cid = target.getAttribute('data-id');
      var idx = ui.spCompareIds.indexOf(cid);
      if (idx !== -1) ui.spCompareIds.splice(idx, 1);
      else {
        ui.spCompareIds.push(cid);
        if (ui.spCompareIds.length > 2) ui.spCompareIds.shift();
      }
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-compare-clear') {
      ui.spCompareIds = [];
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-recruit') {
      var rRes = E().recruitProducer(state, bridge, target.getAttribute('data-id'));
      bridge.showToast(rRes.msg, rRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-negotiate') {
      var nRes = E().negotiateProducerFee(state, bridge, target.getAttribute('data-id'), toInt(target.getAttribute('data-pct'), 12));
      bridge.showToast(nRes.msg, nRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-sign-contract') {
      var scRes = E().signProducerContract(state, bridge, target.getAttribute('data-id'), target.getAttribute('data-type') || 'multi_track', ui.spActiveProdId);
      bridge.showToast(scRes.msg, scRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-complete-session') {
      var csRes = E().completeSessionNow(state, target.getAttribute('data-id'));
      bridge.showToast(csRes.msg, csRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-retake-session') {
      var rtRes = E().createRecordingSession(state, bridge, {
        productionId: target.getAttribute('data-prod'),
        trackId: target.getAttribute('data-track'),
        studioId: target.getAttribute('data-studio'),
        takes: 3,
        isRetake: true,
      });
      bridge.showToast(rtRes.msg, rtRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-rent-studio') {
      var rnRes = E().rentStudio(state, bridge, target.getAttribute('data-id'), toInt(target.getAttribute('data-days'), 7));
      bridge.showToast(rnRes.msg, rnRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-buy-studio') {
      var bRes = E().buyStudio(state, bridge, target.getAttribute('data-id'));
      bridge.showToast(bRes.msg, bRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-set-active-studio') {
      sp.activeStudioId = target.getAttribute('data-id') || 'home';
      ui.spRecStudioId = sp.activeStudioId;
      bridge.showToast('Studio actif mis à jour.', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-install-eq') {
      var eqRes = E().installEquipment(state, bridge, target.getAttribute('data-studio'), target.getAttribute('data-eq'));
      bridge.showToast(eqRes.msg, eqRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-pick-mix-tier') {
      ui.spMixTier = target.getAttribute('data-tier') || 'professionnel';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-pick-master-tier') {
      ui.spMasterTier = target.getAttribute('data-tier') || 'professionnel';
      bridge.renderApp();
      return true;
    }
    if (action === 'sp-apply-mix') {
      var mxRes = E().applyMixing(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'), target.getAttribute('data-tier'));
      bridge.showToast(mxRes.msg, mxRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-apply-master') {
      var msRes = E().applyMastering(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'), target.getAttribute('data-tier'));
      bridge.showToast(msRes.msg, msRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-share-social') {
      var shRes = E().shareStudioAnnouncement(state, target.getAttribute('data-platform'), target.getAttribute('data-prod'), target.getAttribute('data-track'));
      bridge.showToast(shRes.msg, shRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-stage-done') {
      var sgRes = E().completeTrackStage(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'), target.getAttribute('data-stage'), {
        approachId: target.getAttribute('data-approach') || undefined,
      });
      bridge.showToast(sgRes.msg, sgRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-pause-track') {
      var pzRes = E().pauseTrackProduction(state, target.getAttribute('data-prod'), target.getAttribute('data-track'), 'Mise en pause depuis le Studio');
      bridge.showToast(pzRes.msg, pzRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-resume-track') {
      var rzRes = E().resumeTrackProduction(state, target.getAttribute('data-prod'), target.getAttribute('data-track'));
      bridge.showToast(rzRes.msg, rzRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-archive-track') {
      var arRes = E().archiveTrackToVault(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'), {
        status: target.getAttribute('data-vstatus') || undefined,
      });
      bridge.showToast(arRes.msg, arRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-create-version') {
      var cvRes = E().createTrackVersion(state, bridge, target.getAttribute('data-prod'), target.getAttribute('data-track'), ui.spVersionTypePick || 'revised', {});
      bridge.showToast(cvRes.msg, cvRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-select-version') {
      var svRes = E().selectActiveTrackVersion(state, target.getAttribute('data-prod'), target.getAttribute('data-track'), target.getAttribute('data-version'));
      bridge.showToast(svRes.msg, svRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-vault-resume') {
      var vid = target.getAttribute('data-vault');
      var tProd = (ui.spVaultTargetPick && ui.spVaultTargetPick[vid]) || null;
      var vrRes = E().resumeVaultItemToProduction(state, bridge, vid, tProd);
      bridge.showToast(vrRes.msg, vrRes.ok ? 'ok' : 'error');
      if (vrRes.ok && vrRes.production) {
        ui.spActiveProdId = vrRes.production.id;
        ui.spTab = 'productions';
      }
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-vault-promote') {
      var vpRes = E().promoteVaultItemToFinal(state, bridge, target.getAttribute('data-vault'));
      bridge.showToast(vpRes.msg, vpRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    if (action === 'sp-vault-abandon') {
      var vaRes = E().abandonVaultItem(state, target.getAttribute('data-vault'), 'Abandonné depuis le Coffre (historique conservé).');
      bridge.showToast(vaRes.msg, vaRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    if (!form || !form.id || form.id.indexOf('sp-') !== 0) return false;
    getUi(ui);

    if (form.id === 'sp-create-prod-form') {
      var fmt = (document.getElementById('sp-new-format') || {}).value || 'single';
      var res = E().createProduction(state, fmt, {
        title: (document.getElementById('sp-new-title') || {}).value,
        genre: (document.getElementById('sp-new-genre') || {}).value,
        subGenre: (document.getElementById('sp-new-subgenre') || {}).value,
        style: (document.getElementById('sp-new-style') || {}).value,
        mood: (document.getElementById('sp-new-mood') || {}).value,
        productionType: (document.getElementById('sp-new-prodtype') || {}).value,
        producerId: (document.getElementById('sp-new-producer') || {}).value,
        plannedBudget: (document.getElementById('sp-new-budget') || {}).value,
        initialTracks: (document.getElementById('sp-new-count') || {}).value,
        hostName: (document.getElementById('sp-new-host') || {}).value,
        parentAlbumId: (document.getElementById('sp-new-parent') || {}).value || ui.spNewParentAlbumId || null,
        concept: (document.getElementById('sp-new-concept') || {}).value,
        minutes: ui.spNewMin,
        seconds: ui.spNewSec,
      }, bridge);
      bridge.showToast(res.msg, res.ok ? 'ok' : 'error');
      if (res.ok) {
        ui.spShowNewModal = false;
        ui.spNewTitlePrefill = '';
        ui.spNewParentAlbumId = '';
        ui.spActiveProdId = res.production.id;
        ui.spTab = 'productions';
        bridge.commit(false);
      }
      return true;
    }

    if (form.id === 'sp-create-session-form') {
      var refVal = (document.getElementById('sp-ses-track') || {}).value || '';
      var parts = refVal.split('::');
      var sesRes = E().createRecordingSession(state, bridge, {
        productionId: parts[0],
        trackId: parts[1],
        studioId: (document.getElementById('sp-ses-studio') || {}).value,
        takes: toInt((document.getElementById('sp-ses-takes') || {}).value, 4),
        extraBudget: toInt((document.getElementById('sp-ses-budget') || {}).value, 0),
      });
      bridge.showToast(sesRes.msg, sesRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }

    if (form.id === 'sp-collab-form') {
      var trackRef = (document.getElementById('sp-col-track') || {}).value || '';
      var tp = trackRef ? trackRef.split('::') : [null, null];
      var colRes = E().proposeCollaboration(state, bridge, {
        artistName: (document.getElementById('sp-col-artist') || {}).value,
        offerFee: (document.getElementById('sp-col-fee') || {}).value,
        creditSplit: (document.getElementById('sp-col-credits') || {}).value,
        revenueSplit: (document.getElementById('sp-col-rev') || {}).value,
        productionId: tp[0],
        trackId: tp[1],
      });
      bridge.showToast(colRes.msg, colRes.ok ? 'ok' : 'error');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (global.StarzStudio213 && global.StarzStudio213.handleChange(el, bridge, state, ui)) {
      return true;
    }
    if (!el) return false;
    getUi(ui);
    var sp = E().ensureStudioState(state);

    if (el.id === 'sp-prod-genre-sel') { ui.spProducerGenreFilter = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-mix-track-sel') { ui.spMixTrackRef = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-col-artist') { ui.spCollabArtist = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-cat-status') { ui.spCatStatus = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-cat-sort') { ui.spCatSort = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-fin-cat-sel') { ui.spFinCat = el.value; bridge.renderApp(); return true; }
    if (el.id === 'sp-ses-studio') { ui.spRecStudioId = el.value; return true; }
    if (el.id === 'sp-ver-type-sel') { ui.spVersionTypePick = el.value || 'revised'; return true; }
    if (el.id === 'sp-vault-status-sel') { ui.spVaultStatusFilter = el.value || 'all'; bridge.renderApp(); return true; }
    if (el.id === 'sp-vault-proj-sel') { ui.spVaultProjFilter = el.value || 'all'; bridge.renderApp(); return true; }
    if (el.classList && el.classList.contains('sp-stage-approach-sel')) {
      if (!ui.spStageApproach) ui.spStageApproach = {};
      ui.spStageApproach[el.getAttribute('data-key')] = el.value;
      bridge.renderApp();
      return true;
    }
    if (el.classList && el.classList.contains('sp-vault-target-sel')) {
      if (!ui.spVaultTargetPick) ui.spVaultTargetPick = {};
      ui.spVaultTargetPick[el.getAttribute('data-vault')] = el.value || '';
      return true;
    }

    if (el.classList && (el.classList.contains('sp-dur-min') || el.classList.contains('sp-dur-sec'))) {
      var isNew = el.getAttribute('data-new') === '1';
      if (isNew) {
        var wrap = el.parentElement;
        var mEl = wrap ? wrap.querySelector('.sp-dur-min') : null;
        var sEl = wrap ? wrap.querySelector('.sp-dur-sec') : null;
        var pNew = D().clampDurationParts(mEl ? mEl.value : 3, sEl ? sEl.value : 15);
        ui.spNewMin = pNew.minutes;
        ui.spNewSec = pNew.seconds;
        var read = wrap ? wrap.querySelector('.sp-dur-readout') : null;
        if (read) read.textContent = D().formatDurationMMSS(D().durationToSeconds(pNew.minutes, pNew.seconds));
        return true;
      }
      var prod = sp.productions.find(function (p) { return p.id === el.getAttribute('data-prod'); });
      var trk = prod ? prod.tracks.find(function (t) { return t.id === el.getAttribute('data-track'); }) : null;
      if (prod && trk) {
        var w = el.parentElement;
        var m2 = w ? w.querySelector('.sp-dur-min') : null;
        var s2 = w ? w.querySelector('.sp-dur-sec') : null;
        trk.durationSec = D().durationToSeconds(m2 ? m2.value : 3, s2 ? s2.value : 0);
        E().refreshProductionMetrics(state, prod);
        bridge.commit(false);
        return true;
      }
    }

    if (el.classList && (el.classList.contains('sp-trk-sel') || el.classList.contains('sp-proj-sel'))) {
      var p2 = sp.productions.find(function (p) { return p.id === el.getAttribute('data-prod'); });
      var f2 = el.getAttribute('data-field');
      if (p2 && f2) {
        if (el.classList.contains('sp-proj-sel')) {
          p2[f2] = el.value || null;
          bridge.commit(false);
          return true;
        }
        var t2 = p2.tracks.find(function (t) { return t.id === el.getAttribute('data-track'); });
        if (t2) {
          t2[f2] = el.value;
          E().refreshProductionMetrics(state, p2);
          bridge.commit(false);
          return true;
        }
      }
    }

    if (el.classList && el.classList.contains('sp-cover-upload') && el.files && el.files[0]) {
      var prodImg = sp.productions.find(function (p) { return p.id === el.getAttribute('data-prod'); });
      if (prodImg && typeof FileReader !== 'undefined') {
        var reader = new FileReader();
        reader.onload = function (ev) {
          prodImg.coverUrl = String((ev.target && ev.target.result) || '');
          bridge.commit(false);
        };
        reader.readAsDataURL(el.files[0]);
        return true;
      }
    }
    return false;
  }

  function handleInput(el, state, ui, renderApp, saveGame) {
    if (global.StarzStudio213 && global.StarzStudio213.handleInput(el, state, ui, renderApp)) {
      return true;
    }
    if (!el) return false;
    getUi(ui);
    var sp = E().ensureStudioState(state);

    if (el.id === 'sp-cat-search' || el.id === 'sp-collab-search') {
      var prevId = el.id;
      var pos = typeof el.selectionStart === 'number' ? el.selectionStart : (el.value || '').length;
      if (el.id === 'sp-cat-search') ui.spCatSearch = el.value || '';
      else ui.spCollabSearch = el.value || '';
      renderApp();
      if (typeof document !== 'undefined' && typeof document.getElementById === 'function') {
        var nextEl = document.getElementById(prevId);
        if (nextEl && typeof nextEl.focus === 'function') {
          nextEl.focus();
          if (typeof nextEl.setSelectionRange === 'function') {
            try { nextEl.setSelectionRange(pos, pos); } catch (err) {}
          }
        }
      }
      return true;
    }

    if (el.classList && (el.classList.contains('sp-trk-inp') || el.classList.contains('sp-prod-inp') || el.classList.contains('sp-proj-inp'))) {
      var prod = sp.productions.find(function (p) { return p.id === el.getAttribute('data-prod'); });
      if (!prod) return true;
      var field = el.getAttribute('data-field');
      if (el.classList.contains('sp-proj-inp')) {
        prod[field] = el.value;
      } else {
        var trk = prod.tracks.find(function (t) { return t.id === el.getAttribute('data-track'); });
        if (trk) {
          trk[field] = field === 'plannedBudget' ? Math.max(150, toInt(el.value, 150)) : el.value;
          if (el.classList.contains('sp-prod-inp') && field === 'title') prod.title = el.value;
        }
      }
      E().refreshProductionMetrics(state, prod);
      if (typeof saveGame === 'function') saveGame();
      return true;
    }
    return false;
  }

  global.StarzStudioUI = {
    render: renderStudioCenter,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
    handleInput: handleInput,
  };
})(typeof window !== 'undefined' ? window : globalThis);
