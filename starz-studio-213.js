(function (global) {
  'use strict';

  function D() { return global.StarzStudioData; }
  function E() { return global.StarzStudioEngine; }

  function escFallback(s) {
    return String(s === null || s === undefined ? '' : s)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function safeFmtNum(bridge, n) {
    var v = Math.max(0, Math.round(Number(n) || 0));
    if (bridge && typeof bridge.formatFullNumber === 'function') return bridge.formatFullNumber(v);
    return String(v).replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  }

  function safeFmtCompact(bridge, n) {
    var v = Math.max(0, Math.round(Number(n) || 0));
    if (bridge && typeof bridge.formatCompactNumber === 'function') return bridge.formatCompactNumber(v);
    if (v >= 1000000) return (v / 1000000).toFixed(1) + 'M';
    if (v >= 1000) return (v / 1000).toFixed(1) + 'k';
    return String(v);
  }

  function safeFmtCur(bridge, n) {
    var v = Math.round(Number(n) || 0);
    if (bridge && typeof bridge.formatCurrency === 'function') return bridge.formatCurrency(v);
    return String(v).replace(/\B(?=(\d{3})+(?!\d))/g, ' ') + ' €';
  }

  function coverBg(toneIdx) {
    var grads = [
      'linear-gradient(135deg, #4c1d95, #0f172a)',
      'linear-gradient(135deg, #1d4ed8, #1e1b4b)',
      'linear-gradient(135deg, #9d174d, #18181b)',
      'linear-gradient(135deg, #065f46, #09090b)',
      'linear-gradient(135deg, #b45309, #18181b)',
      'linear-gradient(135deg, #334155, #09090b)',
    ];
    return grads[Math.abs(Math.round(Number(toneIdx) || 0)) % grads.length];
  }

  function formatMMSS(sec) {
    if (D() && typeof D().formatDurationMMSS === 'function') {
      var raw = D().formatDurationMMSS(sec);
      return raw.charAt(0) === '0' ? raw.slice(1) : raw;
    }
    var s = Math.max(60, Math.round(Number(sec) || 215));
    var m = Math.floor(s / 60);
    var r = s % 60;
    return m + ':' + (r < 10 ? '0' + r : String(r));
  }

  function getDayDateInfo(dayOffset) {
    // Base reference date matching Canvas__16 aesthetic: 12 Février 2028
    var base = new Date(2028, 1, 12);
    base.setDate(base.getDate() + Math.max(0, Math.round(Number(dayOffset) || 0)));
    var months = (D() && D().MONTHS_FR) || ['Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin', 'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre'];
    var days = (D() && D().WEEKDAYS_FR) || ['Dimanche', 'Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi'];
    return {
      dayNum: base.getDate(),
      weekday: days[base.getDay()],
      monthIdx: base.getMonth(),
      monthLabel: months[base.getMonth()],
      year: base.getFullYear(),
      label: days[base.getDay()] + ' ' + base.getDate() + ' ' + months[base.getMonth()] + ' ' + base.getFullYear(),
    };
  }

  function ensureUi(ui, state) {
    if (!ui.st213Tab) ui.st213Tab = 'singles'; // singles | albums
    if (!ui.st213View) ui.st213View = 'home'; // home | crayon | micro | promo | stats | album_detail | single_detail | single_wizard | album_wizard | collab
    if (ui.st213PlusOpen === undefined) ui.st213PlusOpen = false;
    if (!ui.st213ActiveSongId) ui.st213ActiveSongId = '';
    if (!ui.st213ActiveAlbumId) ui.st213ActiveAlbumId = '';
    if (!ui.st213StatsCat) ui.st213StatsCat = 'singles';
    if (!ui.st213StatsItemId) ui.st213StatsItemId = '';
    if (!ui.st213RecordResult) ui.st213RecordResult = null;
    if (!ui.st213ScheduleDateOffset && state && state.artist) {
      ui.st213ScheduleDateOffset = (state.artist.dayOffset || 0) + 7;
    }
    if (!ui.st213ReleaseMode) ui.st213ReleaseMode = 'now'; // now | schedule

    if (!ui.st213SingleDraft) {
      ui.st213SingleDraft = {
        step: 1,
        title: '',
        coverUrl: '',
        durationSec: 215,
        genreMode: 'genre', // genre | subgenre
        genrePill: 'pop',
        subGenre: '',
        themes: [],
        isDissTrack: false,
        explicit: false,
        collabSearch: '',
        featuringArtist: '',
        lyrics: '',
        lyricsOpen: false,
      };
    }

    if (!ui.st213AlbumDraft) {
      var curDay = (state && state.artist) ? (state.artist.dayOffset || 0) : 0;
      ui.st213AlbumDraft = {
        step: 1,
        title: '',
        coverUrl: '',
        format: 'album', // album | mixtape | deluxe
        parentAlbumId: '',
        concept: '',
        trackIds: [],
        filterUnpublished: true,
        releaseMode: 'now', // now | schedule
        targetDayOffset: curDay + 7,
        calPageOffset: 0,
        platforms: ['alltify', 'allmusic', 'allcloud', 'allradio', 'alltub'],
        promoMethod: '',
      };
    }

    if (!ui.st213CollabUi) {
      ui.st213CollabUi = {
        tab: 'send', // send | received | sent | confirmed | history
        search: '',
        selectedArtistId: '',
        trackMode: 'future', // existing | future
        songId: '',
        futureTitle: '',
        feeOffer: 1200,
        revenueSplit: 40,
        rightsSplit: 40,
        versesCount: 1,
        conditions: 'Crédit officiel en featuring & validation commune.',
        conceptNote: '',
        counterReqId: '',
        counterFee: 1200,
        counterRev: 40,
        counterRights: 40,
        counterVerses: 1,
        counterConditions: '',
      };
    }

    return ui;
  }

  var STUDIO_NAV_VISIBILITY = {
    home: true,
    single_wizard: false,
    album_wizard: false,
    crayon: true,
    micro: true,
    promo: true,
    stats: true,
    single_detail: true,
    album_detail: true,
    collab: true,
  };

  function shouldHideGlobalNav(ui) {
    if (!ui) return false;
    var view = ui.st213View || 'home';
    return STUDIO_NAV_VISIBILITY[view] === false;
  }

  function rootAttrs(ui, extraCls, stepNum) {
    var view = (ui && ui.st213View) || 'home';
    var cls = 'st213-root' + (shouldHideGlobalNav(ui) ? ' is-dock-hidden' : '') + (extraCls ? ' ' + extraCls : '');
    var stepAttr = stepNum !== undefined ? ' data-st213-step="' + stepNum + '"' : '';
    return 'class="' + cls + '" data-st213-view="' + view + '"' + stepAttr;
  }

  function renderCoverTile(item, esc, extraCls) {
    var url = item && item.coverUrl ? String(item.coverUrl) : '';
    if (url) {
      return '<div class="st213-cover-tile ' + (extraCls || '') + '"><img src="' + esc(url) + '" alt="' + esc((item && item.title) || 'Pochette') + '" /></div>';
    }
    return '<div class="st213-cover-tile ' + (extraCls || '') + '" style="background:' + coverBg(item && item.toneIdx) + '"><span>' + esc(((item && item.title) || '♪').charAt(0).toUpperCase()) + '</span></div>';
  }

  function renderGenreDisplay(song, bridge) {
    if (!song) return '';
    if (song.genreLabel) return song.genreLabel;
    if (bridge && typeof bridge.getGenreLabel === 'function') return bridge.getGenreLabel(song.genre);
    return song.genre || 'Pop';
  }

  function renderCertBadge(cert, bridge, esc) {
    if (!cert || cert === 'none') return '';
    var label = (bridge && typeof bridge.getCertificationLabel === 'function')
      ? bridge.getCertificationLabel(cert)
      : cert;
    return '<span class="st213-cert-pill cert-' + esc(cert) + '">' + esc(label) + '</span>';
  }

  function renderHomeView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var tab = ui.st213Tab === 'albums' ? 'albums' : 'singles';
    var standaloneSingles = E().getStandalonePublishedSingles(state);
    var albums = Array.isArray(state.projects) ? state.projects : [];
    var writtenCount = E().getUnrecordedSingles(state).length;
    var recordedCount = E().getRecordedUnpublishedSingles(state).length;
    var promoCount = E().getPublishedEligibleSinglesForPromo(state).length;

    var gridHtml = '';
    if (tab === 'singles') {
      if (standaloneSingles.length === 0) {
        gridHtml = '<div class="st213-empty">Aucun single disponible</div>';
      } else {
        // Strictly per Section 2.1: thumbnail, title, genre ONLY (zero album tracks!)
        gridHtml = '<div class="st213-release-grid">' + standaloneSingles.map(function (s) {
          return [
            '<button type="button" class="st213-release-card" data-action="st213-open-single" data-id="' + esc(s.id) + '">',
            '  ' + renderCoverTile(s, esc, 'st213-cover-square'),
            '  <div class="st213-release-title">' + esc(s.title) + '</div>',
            '  <div class="st213-release-genre">' + esc(renderGenreDisplay(s, bridge)) + '</div>',
            '</button>',
          ].join('');
        }).join('') + '</div>';
      }
    } else {
      if (albums.length === 0) {
        gridHtml = '<div class="st213-empty">Aucun album disponible</div>';
      } else {
        gridHtml = '<div class="st213-release-grid">' + albums.map(function (p) {
          var fmtLabel = (bridge && bridge.getProjectFormatLabel) ? bridge.getProjectFormatLabel(p.format) : p.format;
          return [
            '<button type="button" class="st213-release-card" data-action="st213-open-album" data-id="' + esc(p.id) + '">',
            '  ' + renderCoverTile(p, esc, 'st213-cover-square'),
            '  <div class="st213-release-title">' + esc(p.title) + '</div>',
            '  <div class="st213-release-genre">' + esc(fmtLabel) + ' · ' + esc(renderGenreDisplay(p, bridge)) + '</div>',
            '</button>',
          ].join('');
        }).join('') + '</div>';
      }
    }

    var plusMenuHtml = '';
    if (ui.st213PlusOpen) {
      // EXACTLY 3 entries matching spec Section 2 / Plus button requirement
      plusMenuHtml = [
        '<div class="st213-popover-backdrop" data-action="st213-plus-close"></div>',
        '<div class="st213-plus-popover" role="menu" aria-label="Créer dans le Studio">',
        '  <button type="button" class="st213-pop-item" role="menuitem" data-action="st213-start-single">',
        '    <span class="st213-pop-ico">✏️</span><span>Écrire un single</span>',
        '  </button>',
        '  <button type="button" class="st213-pop-item" role="menuitem" data-action="st213-start-album">',
        '    <span class="st213-pop-ico">💿</span><span>Créer un projet</span>',
        '  </button>',
        '  <button type="button" class="st213-pop-item" role="menuitem" data-action="st213-open-collab">',
        '    <span class="st213-pop-ico">🤝</span><span>Collaboration</span>',
        '  </button>',
        '</div>',
      ].join('');
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-header">',
      '    <div class="st213-row-1">',
      '      <div class="st213-seg" role="tablist" aria-label="Catalogue Studio">',
      '        <button type="button" class="st213-seg-btn ' + (tab === 'singles' ? 'active' : '') + '" data-action="st213-tab" data-tab="singles">Singles</button>',
      '        <button type="button" class="st213-seg-btn ' + (tab === 'albums' ? 'active' : '') + '" data-action="st213-tab" data-tab="albums">Albums</button>',
      '      </div>',
      '      <button type="button" class="st213-circle-btn" data-action="st213-open-stats" aria-label="Statistiques">📊</button>',
      '      <div class="st213-plus-wrap">',
      '        <button type="button" class="st213-circle-btn st213-plus-btn ' + (ui.st213PlusOpen ? 'open' : '') + '" data-action="st213-plus-toggle" aria-label="Nouvelle création">+</button>',
      '        ' + plusMenuHtml,
      '      </div>',
      '    </div>',
      '    <div class="st213-row-2">',
      '      <button type="button" class="st213-circle-btn st213-tool-btn" data-action="st213-open-view" data-view="crayon" aria-label="Singles écrits">',
      '        <span>✏️</span>' + (writtenCount > 0 ? '<span class="st213-dot-badge">' + writtenCount + '</span>' : ''),
      '      </button>',
      '      <button type="button" class="st213-circle-btn st213-tool-btn" data-action="st213-open-view" data-view="micro" aria-label="Singles enregistrés">',
      '        <span>🎤</span>' + (recordedCount > 0 ? '<span class="st213-dot-badge">' + recordedCount + '</span>' : ''),
      '      </button>',
      '      <button type="button" class="st213-circle-btn st213-tool-btn" data-action="st213-open-view" data-view="promo" aria-label="Promotion">',
      '        <span>📢</span>' + (promoCount > 0 ? '<span class="st213-dot-badge st213-dot-purple">' + promoCount + '</span>' : ''),
      '      </button>',
      '    </div>',
      '  </div>',
      '  <div class="st213-home-body">',
      '    ' + gridHtml,
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderStepper(total, current, targetAction) {
    var html = ['<div class="st213-stepper" role="navigation" aria-label="Étapes">'];
    for (var i = 1; i <= total; i++) {
      html.push(
        '<button type="button" class="st213-step-num ' + (i === current ? 'active' : '') + '" data-action="' + targetAction + '" data-step="' + i + '">' + i + '</button>'
      );
    }
    html.push('</div>');
    return html.join('');
  }

  function renderSingleWizard(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var d = ui.st213SingleDraft;
    var step = Math.max(1, Math.min(4, Number(d.step) || 1));
    var genres = (D() && D().GENRE_PILLS_213) || [];
    var themes = (D() && D().THEME_OPTIONS_213) || [];
    var activeGenreObj = D().getGenrePill213 ? D().getGenrePill213(d.genrePill) : genres[0];
    var quality = E().computeSingleDraftQuality(state, bridge, d);

    var backHeader = [
      '<div class="st213-sub-head">',
      '  <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '  <span class="st213-sub-title">Single</span>',
      '  <span style="width:52px"></span>',
      '</div>',
    ].join('');

    if (step === 4) {
      // Exact visual match to Canvas__12__4b2eb027.png
      var modeDesc = [];
      if (d.explicit) modeDesc.push('Explicite');
      else modeDesc.push('Clean');
      if (d.isDissTrack) modeDesc.push('Diss track');
      if (d.featuringArtist) modeDesc.push('feat. ' + d.featuringArtist);
      else modeDesc.push('solo');

      return [
        '<div ' + rootAttrs(ui, 'st213-wizard', 4) + '>',
        '  ' + backHeader,
        '  <div class="st213-resume-top">',
        '    ' + renderStepper(4, 4, 'st213-sw-step'),
        '    <h2 class="st213-resume-h">Résumé</h2>',
        '  </div>',
        '  <div class="st213-resume-title-row">',
        '    <input type="text" id="st213-sw-title" class="st213-resume-title-pill" placeholder="Titre" value="' + esc(d.title) + '" />',
        '    <label class="st213-resume-cover-btn">',
        '      <input type="file" accept="image/*" class="st213-file-inp" id="st213-sw-cover-file" />',
        '      ' + (d.coverUrl ? '<img src="' + esc(d.coverUrl) + '" alt="Pochette" />' : '<span>Pochette</span>'),
        '    </label>',
        '  </div>',
        '  <div class="st213-resume-chips">',
        '    <div class="st213-resume-chip-pair">',
        '      <div class="st213-info-chip">Genre: ' + esc(activeGenreObj ? activeGenreObj.label : 'Pop') + '</div>',
        '      <div class="st213-info-chip">Durée: ' + esc(formatMMSS(d.durationSec)) + '</div>',
        '    </div>',
        '    <div class="st213-info-chip">Sous-genre: ' + esc(d.subGenre || 'Aucun') + '</div>',
        '    <div class="st213-info-chip">Thème: ' + esc(d.themes.length > 0 ? d.themes.join(', ') : 'Libre') + '</div>',
        '    <div class="st213-info-chip">' + esc(modeDesc.join(', ')) + '</div>',
        '  </div>',
        '  <div class="st213-quality-block">',
        '    <div class="st213-quality-label">Qualité du single</div>',
        '    <div class="st213-quality-pill">' + quality + '/100</div>',
        '  </div>',
        '  <div class="st213-wizard-foot">',
        '    <button type="button" class="st213-next-lavender" data-action="st213-sw-finish">Terminé</button>',
        '  </div>',
        '</div>',
      ].join('');
    }

    var coverCard = [
      '<div class="st213-cover-card">',
      '  <label class="st213-cover-import-area">',
      '    <input type="file" accept="image/*" class="st213-file-inp" id="st213-sw-cover-file" />',
      '    ' + (d.coverUrl
        ? '<img src="' + esc(d.coverUrl) + '" alt="Pochette" class="st213-cover-preview-img" />'
        : '<span class="st213-import-txt">Importer</span>'),
      '  </label>',
      '  <div class="st213-cover-bottom">',
      '    <button type="button" class="st213-dur-pill" data-action="st213-sw-cycle-dur" title="Changer la durée">' + esc(formatMMSS(d.durationSec)) + '</button>',
      '    <div class="st213-title-pill-wrap">',
      '      <input type="text" id="st213-sw-title" class="st213-title-inp" placeholder="Titre" value="' + esc(d.title) + '" />',
      '      <button type="button" class="st213-dice-btn" data-action="st213-sw-dice" aria-label="Titre aléatoire">🎲</button>',
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');

    var bodyHtml = '';
    if (step === 1) {
      // Exact visual match to Canvas__9__8c94ea1d.png
      var subList = (activeGenreObj && Array.isArray(activeGenreObj.subGenres)) ? activeGenreObj.subGenres : [];
      var lowerPanel = d.genreMode === 'subgenre'
        ? [
          '<div class="st213-purple-grid">',
          subList.map(function (sg) {
            var active = d.subGenre === sg;
            return '<button type="button" class="st213-purple-pill ' + (active ? 'selected' : '') + '" data-action="st213-sw-subgenre" data-val="' + esc(sg) + '">' + esc(sg) + '</button>';
          }).join(''),
          '</div>',
          '<input type="text" id="st213-sw-subgenre-inp" class="st213-dark-inp" placeholder="Ou saisis un sous-genre personnalisé..." value="' + esc(d.subGenre) + '" />',
        ].join('')
        : [
          '<div class="st213-purple-grid">',
          genres.map(function (g) {
            var active = d.genrePill === g.id;
            return '<button type="button" class="st213-purple-pill ' + (active ? 'selected' : '') + '" data-action="st213-sw-genre" data-val="' + esc(g.id) + '">' + esc(g.label) + '</button>';
          }).join(''),
          '</div>',
        ].join('');

      bodyHtml = [
        '<div class="st213-mode-pair">',
        '  <button type="button" class="st213-grey-pill ' + (d.genreMode === 'genre' ? 'active' : '') + '" data-action="st213-sw-gmode" data-mode="genre">Genre</button>',
        '  <button type="button" class="st213-grey-pill ' + (d.genreMode === 'subgenre' ? 'active' : '') + '" data-action="st213-sw-gmode" data-mode="subgenre">Sous-genre</button>',
        '</div>',
        lowerPanel,
      ].join('');
    } else if (step === 2) {
      // Exact visual match to Canvas__10__82164704.png
      bodyHtml = [
        '<h3 class="st213-section-h">Thèmes du single</h3>',
        '<div class="st213-purple-grid st213-theme-grid">',
        themes.map(function (th) {
          var sel = d.themes.indexOf(th) !== -1;
          return '<button type="button" class="st213-purple-pill ' + (sel ? 'selected' : '') + '" data-action="st213-sw-theme" data-val="' + esc(th) + '">' + esc(th) + (sel ? ' ✓' : '') + '</button>';
        }).join(''),
        '</div>',
      ].join('');
    } else if (step === 3) {
      // Exact visual match to Canvas__11__881ac05a.png
      var q = String(d.collabSearch || '').toLowerCase().trim();
      var dir = E().getCollabDirectory(state, bridge);
      var matches = dir.filter(function (a) {
        if (!q) return false;
        return a.name.toLowerCase().indexOf(q) !== -1 || a.genre.toLowerCase().indexOf(q) !== -1;
      }).slice(0, 5);

      bodyHtml = [
        '<div class="st213-caps-h">COLLABORATION ET INTENTION</div>',
        '<div class="st213-checks-row">',
        '  <button type="button" class="st213-check-item" data-action="st213-sw-toggle" data-field="isDissTrack">',
        '    <span>Diss track</span>',
        '    <span class="st213-square-box ' + (d.isDissTrack ? 'checked' : '') + '">' + (d.isDissTrack ? '✓' : '') + '</span>',
        '  </button>',
        '  <button type="button" class="st213-check-item" data-action="st213-sw-toggle" data-field="explicit">',
        '    <span>Explicite</span>',
        '    <span class="st213-square-box ' + (d.explicit ? 'checked' : '') + '">' + (d.explicit ? '✓' : '') + '</span>',
        '  </button>',
        '</div>',
        '<h3 class="st213-section-h">Collaboration</h3>',
        '<input type="text" id="st213-sw-collab-search" class="st213-search-pill" placeholder="Recherche nom d\'artiste" value="' + esc(d.collabSearch) + '" />',
        (d.featuringArtist
          ? '<div class="st213-picked-chip">Feat. ' + esc(d.featuringArtist) + ' <button type="button" data-action="st213-sw-clear-feat">✕</button></div>'
          : ''),
        (matches.length > 0
          ? '<div class="st213-search-results">' + matches.map(function (a) {
            return '<button type="button" class="st213-search-row" data-action="st213-sw-pick-feat" data-name="' + esc(a.name) + '"><strong>' + esc(a.name) + '</strong><span>' + esc(a.genre) + ' · Pop ' + a.popularity + '</span></button>';
          }).join('') + '</div>'
          : ''),
        '<button type="button" class="st213-lyrics-toggle" data-action="st213-sw-toggle" data-field="lyricsOpen">' + (d.lyricsOpen ? 'Masquer les paroles' : 'Ajouter des paroles (optionnel)') + '</button>',
        (d.lyricsOpen
          ? '<textarea id="st213-sw-lyrics" class="st213-lyrics-area" placeholder="Écris librement tes couplets ou notes de refrain (optionnel)...">' + esc(d.lyrics) + '</textarea>'
          : ''),
      ].join('');
    }

    return [
      '<div ' + rootAttrs(ui, 'st213-wizard', step) + '>',
      '  ' + backHeader,
      '  ' + coverCard,
      '  <div class="st213-stepper-row-left">' + renderStepper(4, step, 'st213-sw-step') + '</div>',
      '  <div class="st213-wizard-body">' + bodyHtml + '</div>',
      '  <div class="st213-wizard-foot">',
      '    <button type="button" class="st213-next-lavender" data-action="st213-sw-next">Suivant</button>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderAlbumWizard(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var d = ui.st213AlbumDraft;
    var step = Math.max(1, Math.min(3, Number(d.step) || 1));
    var curDay = (state && state.artist) ? (state.artist.dayOffset || 0) : 0;
    var existingAlbums = (Array.isArray(state.projects) ? state.projects : []).filter(function (p) { return p.format === 'album'; });

    var backHeader = [
      '<div class="st213-sub-head">',
      '  <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '  <span class="st213-sub-title">Projet</span>',
      '  <span style="width:52px"></span>',
      '</div>',
    ].join('');

    var coverCard = [
      '<div class="st213-cover-card st213-cover-card-album">',
      '  <label class="st213-cover-import-area">',
      '    <input type="file" accept="image/*" class="st213-file-inp" id="st213-aw-cover-file" />',
      '    ' + (d.coverUrl
        ? '<img src="' + esc(d.coverUrl) + '" alt="Pochette" class="st213-cover-preview-img" />'
        : '<span class="st213-import-txt">Importer</span>'),
      '  </label>',
      '  <div class="st213-cover-bottom st213-cover-bottom-center">',
      '    <input type="text" id="st213-aw-title" class="st213-album-name-pill" placeholder="Nom d\'album" value="' + esc(d.title) + '" />',
      '  </div>',
      '</div>',
    ].join('');

    var bodyHtml = '';
    var footerHtml = '';

    if (step === 1) {
      // Exact visual match to Canvas__14__404cf40d.png
      var formats = [
        { id: 'album', label: 'Album' },
        { id: 'mixtape', label: 'Mixtape' },
        { id: 'deluxe', label: 'Deluxe' },
      ];
      bodyHtml = [
        '<div class="st213-format-pills">',
        formats.map(function (f) {
          return '<button type="button" class="st213-format-pill ' + (d.format === f.id ? 'active' : '') + '" data-action="st213-aw-format" data-format="' + f.id + '">' + f.label + '</button>';
        }).join(''),
        '</div>',
        (d.format === 'deluxe'
          ? [
            '<div class="st213-deluxe-pick">',
            '  <div class="st213-muted-label">Album parent (non modifié)</div>',
            (existingAlbums.length === 0
              ? '<div class="st213-inline-note">Crée d’abord un album pour préparer une édition Deluxe.</div>'
              : '<div class="st213-purple-grid">' + existingAlbums.map(function (a) {
                return '<button type="button" class="st213-purple-pill ' + (d.parentAlbumId === a.id ? 'selected' : '') + '" data-action="st213-aw-parent" data-id="' + esc(a.id) + '">' + esc(a.title) + '</button>';
              }).join('') + '</div>'),
            '</div>',
          ].join('')
          : ''),
        '<input type="text" id="st213-aw-concept" class="st213-dark-inp" placeholder="Concept ou direction artistique (optionnel)" value="' + esc(d.concept) + '" />',
      ].join('');
      footerHtml = '<button type="button" class="st213-next-green" data-action="st213-aw-next">Terminé</button>';
    } else if (step === 2) {
      // Exact visual match to Canvas__15__ac7dcca8.png
      var unpubRecorded = E().getRecordedUnpublishedSingles(state);
      var parentProj = (d.format === 'deluxe' && d.parentAlbumId)
        ? existingAlbums.find(function (a) { return a.id === d.parentAlbumId; })
        : null;
      var parentTracksHtml = '';
      if (parentProj && Array.isArray(parentProj.trackIds) && parentProj.trackIds.length > 0) {
        parentTracksHtml = '<div class="st213-muted-label">Titres de l’album parent (conservés tels quels)</div><div class="st213-track-chips">' +
          parentProj.trackIds.map(function (tid) {
            var s = (state.songs || []).find(function (x) { return x.id === tid; });
            return s ? '<span class="st213-parent-chip">' + esc(s.title) + '</span>' : '';
          }).join('') + '</div>';
      }

      bodyHtml = [
        '<h3 class="st213-section-h">Sélection de Tracklist</h3>',
        '<div class="st213-tracklist-head">',
        '  <span class="st213-tracklist-sub">Bibliothèque des singles disponibles</span>',
        '  <button type="button" class="st213-unpub-pill ' + (d.filterUnpublished ? 'active' : '') + '" data-action="st213-aw-toggle-filter">Non-publié</button>',
        '</div>',
        parentTracksHtml,
        (unpubRecorded.length === 0
          ? '<div class="st213-inline-note">Aucun single enregistré non publié disponible. Enregistre un single depuis le Crayon.</div>'
          : '<div class="st213-track-list-pills">' + unpubRecorded.map(function (s) {
            var picked = d.trackIds.indexOf(s.id) !== -1;
            return '<button type="button" class="st213-track-pill ' + (picked ? 'selected' : '') + '" data-action="st213-aw-toggle-track" data-id="' + esc(s.id) + '">' + esc(s.title) + (picked ? ' <span class="st213-green-check">✓</span>' : '') + '</button>';
          }).join('') + '</div>'),
      ].join('');
      footerHtml = '<button type="button" class="st213-next-green" data-action="st213-aw-next">Terminé</button>';
    } else {
      // Exact visual match to Canvas__16__0bc60130.png + NEW Méthodes de promotion (Section 3.2)
      var startDay = curDay + (Math.max(0, Number(d.calPageOffset) || 0) * 7);
      var headerInfo = getDayDateInfo(startDay);
      var dayCards = [];
      for (var i = 0; i < 14; i++) {
        var offset = startDay + i;
        var info = getDayDateInfo(offset);
        var active = d.releaseMode === 'schedule' && d.targetDayOffset === offset;
        dayCards.push(
          '<button type="button" class="st213-day-card ' + (active ? 'active' : '') + '" data-action="st213-aw-pick-day" data-day="' + offset + '">' +
          '  <span class="st213-day-name">' + esc(info.weekday) + '</span>' +
          '  <span class="st213-day-num">' + info.dayNum + '</span>' +
          '</button>'
        );
      }

      var platforms = (D() && D().PLATFORMS_213) || [];
      var promoMethods = (D() && D().STUDIO_PROMO_METHODS) || [];

      bodyHtml = [
        '<h3 class="st213-section-h">Date de Publication</h3>',
        '<div class="st213-cal-pills">',
        '  <button type="button" class="st213-purple-pill selected" data-action="st213-aw-cal-shift" data-delta="1">' + esc(headerInfo.monthLabel) + '</button>',
        '  <button type="button" class="st213-purple-pill" data-action="st213-aw-cal-shift" data-delta="0">' + headerInfo.year + '</button>',
        '  <button type="button" class="st213-now-toggle ' + (d.releaseMode === 'now' ? 'active' : '') + '" data-action="st213-aw-mode-now">Maintenant</button>',
        '</div>',
        '<div class="st213-day-strip">' + dayCards.join('') + '</div>',
        '<h3 class="st213-section-h">Plate-forme de publication</h3>',
        '<div class="st213-platforms-row">',
        platforms.map(function (pl) {
          var sel = d.platforms.indexOf(pl.id) !== -1;
          return '<button type="button" class="st213-platform-sq ' + (sel ? 'active' : '') + '" data-action="st213-aw-toggle-platform" data-id="' + esc(pl.id) + '" title="' + esc(pl.label) + '"><span>' + esc(pl.short) + '</span><small>' + esc(pl.label.replace('All', '')) + '</small></button>';
        }).join(''),
        '</div>',
        '<h3 class="st213-section-h">Méthodes de promotion</h3>',
        '<div class="st213-promo-methods-grid">',
        promoMethods.map(function (pm) {
          var sel = d.promoMethod === pm.id;
          return [
            '<button type="button" class="st213-promo-method-btn ' + (sel ? 'active' : '') + '" data-action="st213-aw-promo-method" data-id="' + esc(pm.id) + '">',
            '  <strong>' + esc(pm.label) + '</strong>',
            '  <span>' + esc(pm.desc) + '</span>',
            '</button>',
          ].join('');
        }).join(''),
        '</div>',
      ].join('');
      footerHtml = '<button type="button" class="st213-check-confirm-sq" data-action="st213-aw-finish" aria-label="Valider le projet"><span>✓</span></button>';
    }

    return [
      '<div ' + rootAttrs(ui, 'st213-wizard', step) + '>',
      '  ' + backHeader,
      '  ' + coverCard,
      '  <div class="st213-stepper-row-center">' + renderStepper(3, step, 'st213-aw-step') + '</div>',
      '  <div class="st213-wizard-body">' + bodyHtml + '</div>',
      '  <div class="st213-wizard-foot">' + footerHtml + '</div>',
      '</div>',
    ].join('');
  }

  function renderCrayonView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var written = E().getUnrecordedSingles(state);
    var active = written.find(function (s) { return s.id === ui.st213ActiveSongId; }) || null;

    var recBanner = ui.st213RecordResult
      ? '<div class="st213-result-banner">« ' + esc(ui.st213RecordResult.title) + ' » enregistré · Qualité <strong>' + ui.st213RecordResult.quality + '/100</strong> (0 énergie). Disponible au Microphone !</div>'
      : '';

    var body = '';
    if (active) {
      body = [
        '<div class="st213-detail-card">',
        '  <div class="st213-detail-top">',
        '    ' + renderCoverTile(active, esc, 'st213-cover-md'),
        '    <div class="st213-detail-meta">',
        '      <h3>' + esc(active.title) + '</h3>',
        '      <div class="st213-muted">' + esc(renderGenreDisplay(active, bridge)) + ' · ' + esc(formatMMSS(active.durationSec)) + '</div>',
        '      <div class="st213-muted">Qualité estimée : ' + (active.quality || 0) + '/100</div>',
        '    </div>',
        '  </div>',
        (active.theme ? '<div class="st213-info-chip">Thèmes : ' + esc(active.theme) + '</div>' : ''),
        (active.featuringArtist ? '<div class="st213-info-chip">Collaboration : ' + esc(active.featuringArtist) + '</div>' : ''),
        (active.lyrics ? '<div class="st213-lyrics-box">' + esc(active.lyrics) + '</div>' : '<div class="st213-muted-note">Aucune parole ajoutée (optionnel).</div>'),
        '  <div class="st213-detail-actions">',
        '    <button type="button" class="st213-record-cta" data-action="st213-record-song" data-id="' + esc(active.id) + '">🎤 Enregistrer · 0 énergie</button>',
        '    <button type="button" class="st213-ghost-btn" data-action="st213-clear-active-song">Retour à la liste</button>',
        '  </div>',
        '</div>',
      ].join('');
    } else if (written.length === 0) {
      body = '<div class="st213-empty">Aucun single écrit en attente</div>';
    } else {
      body = '<div class="st213-list">' + written.map(function (s) {
        return [
          '<button type="button" class="st213-list-row" data-action="st213-pick-song" data-id="' + esc(s.id) + '">',
          '  ' + renderCoverTile(s, esc, 'st213-cover-sm'),
          '  <div class="st213-list-info"><strong>' + esc(s.title) + '</strong><span>' + esc(renderGenreDisplay(s, bridge)) + ' · ' + (s.quality || 0) + '/100</span></div>',
          '  <span class="st213-list-tag">À enregistrer</span>',
          '</button>',
        ].join('');
      }).join('') + '</div>';
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">✏️ Singles écrits</span>',
      '    <button type="button" class="st213-mini-add" data-action="st213-start-single">+</button>',
      '  </div>',
      '  ' + recBanner,
      '  ' + body,
      '</div>',
    ].join('');
  }

  function renderMicroView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var recorded = E().getRecordedUnpublishedSingles(state);
    var active = recorded.find(function (s) { return s.id === ui.st213ActiveSongId; }) || null;
    var curDay = (state && state.artist) ? (state.artist.dayOffset || 0) : 0;

    var body = '';
    if (active) {
      var sched = E().getScheduledReleaseForSong(active.id, state);
      var dateChoices = [];
      for (var i = 1; i <= 7; i++) {
        var off = curDay + i * 2;
        var inf = getDayDateInfo(off);
        dateChoices.push(
          '<button type="button" class="st213-purple-pill ' + (ui.st213ScheduleDateOffset === off ? 'selected' : '') + '" data-action="st213-micro-date" data-day="' + off + '">' + esc(inf.weekday.slice(0, 3) + ' ' + inf.dayNum + ' ' + inf.monthLabel.slice(0, 4)) + '</button>'
        );
      }

      body = [
        '<div class="st213-detail-card">',
        '  <div class="st213-detail-top">',
        '    ' + renderCoverTile(active, esc, 'st213-cover-md'),
        '    <div class="st213-detail-meta">',
        '      <h3>' + esc(active.title) + '</h3>',
        '      <div class="st213-muted">' + esc(renderGenreDisplay(active, bridge)) + ' · ' + (active.quality || 0) + '/100</div>',
        (active.reservedForAlbum ? '<span class="st213-reserved-pill">Gardé pour un album</span>' : ''),
        (sched ? '<span class="st213-reserved-pill">Planifié : ' + esc(getDayDateInfo(sched.targetDayOffset).label) + '</span>' : ''),
        '    </div>',
        '  </div>',
        '  <div class="st213-choice-block">',
        '    <div class="st213-caps-h">OPTION A · PUBLIER</div>',
        '    <div class="st213-mode-pair">',
        '      <button type="button" class="st213-grey-pill ' + (ui.st213ReleaseMode === 'now' ? 'active' : '') + '" data-action="st213-micro-mode" data-mode="now">Publier maintenant</button>',
        '      <button type="button" class="st213-grey-pill ' + (ui.st213ReleaseMode === 'schedule' ? 'active' : '') + '" data-action="st213-micro-mode" data-mode="schedule">Choisir une date</button>',
        '    </div>',
        (ui.st213ReleaseMode === 'schedule' ? '<div class="st213-purple-grid">' + dateChoices.join('') + '</div>' : ''),
        '    <button type="button" class="st213-next-green st213-full-btn" data-action="st213-micro-publish" data-id="' + esc(active.id) + '">' + (ui.st213ReleaseMode === 'schedule' ? 'Planifier la sortie' : 'Publier le single') + '</button>',
        '  </div>',
        '  <div class="st213-choice-block">',
        '    <div class="st213-caps-h">OPTION B · ALBUM</div>',
        '    <button type="button" class="st213-next-lavender st213-full-btn" data-action="st213-micro-reserve" data-id="' + esc(active.id) + '" data-flag="' + (active.reservedForAlbum ? '0' : '1') + '">' + (active.reservedForAlbum ? 'Retirer la réserve album' : 'Garder pour un album') + '</button>',
        '  </div>',
        '  <button type="button" class="st213-ghost-btn" data-action="st213-clear-active-song">Retour à la liste</button>',
        '</div>',
      ].join('');
    } else if (recorded.length === 0) {
      body = '<div class="st213-empty">Aucun single enregistré disponible</div>';
    } else {
      body = '<div class="st213-list">' + recorded.map(function (s) {
        var schedItem = E().getScheduledReleaseForSong(s.id, state);
        var tag = schedItem ? 'Planifié' : (s.reservedForAlbum ? 'Pour album' : 'Prêt');
        return [
          '<button type="button" class="st213-list-row" data-action="st213-pick-song" data-id="' + esc(s.id) + '">',
          '  ' + renderCoverTile(s, esc, 'st213-cover-sm'),
          '  <div class="st213-list-info"><strong>' + esc(s.title) + '</strong><span>' + esc(renderGenreDisplay(s, bridge)) + ' · ' + (s.quality || 0) + '/100</span></div>',
          '  <span class="st213-list-tag">' + tag + '</span>',
          '</button>',
        ].join('');
      }).join('') + '</div>';
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">🎤 Enregistrés</span>',
      '    <span style="width:52px"></span>',
      '  </div>',
      '  ' + body,
      '</div>',
    ].join('');
  }

  function renderPromoView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var eligible = E().getPublishedEligibleSinglesForPromo(state);
    var active = eligible.find(function (s) { return s.id === ui.st213ActiveSongId; }) || null;
    var campaigns = (bridge && Array.isArray(bridge.PROMO_CAMPAIGNS)) ? bridge.PROMO_CAMPAIGNS : [];
    var clips = (bridge && Array.isArray(bridge.CLIP_OPTIONS)) ? bridge.CLIP_OPTIONS : [];
    var radios = (bridge && Array.isArray(bridge.RADIO_STATIONS)) ? bridge.RADIO_STATIONS : [];

    var body = '';
    if (active) {
      body = [
        '<div class="st213-detail-card">',
        '  <div class="st213-detail-top">',
        '    ' + renderCoverTile(active, esc, 'st213-cover-md'),
        '    <div class="st213-detail-meta">',
        '      <h3>' + esc(active.title) + '</h3>',
        '      <div class="st213-muted">' + safeFmtCompact(bridge, active.totalStreams) + ' streams · ' + safeFmtCompact(bridge, active.salesCount || Math.round((active.totalStreams || 0) / 150)) + ' ventes</div>',
        '      ' + renderCertBadge(active.certification, bridge, esc),
        '    </div>',
        '  </div>',
        '  <div class="st213-caps-h">CAMPAGNES DE PROMOTION</div>',
        '  <div class="st213-promo-list">' + campaigns.map(function (c) {
          return '<button type="button" class="st213-promo-action-row" data-action="st213-promo-campaign" data-song="' + esc(active.id) + '" data-promo="' + esc(c.id) + '"><div><strong>' + esc(c.name) + '</strong><span>' + esc(c.description) + '</span></div><b>' + safeFmtCur(bridge, c.cost) + '</b></button>';
        }).join('') + '</div>',
        '  <div class="st213-caps-h">CLIPS VIDÉO</div>',
        (active.hasClip
          ? '<div class="st213-inline-note">Clip déjà publié (' + esc(active.clipStyle || 'Officiel') + ').</div>'
          : '<div class="st213-promo-list">' + clips.slice(0, 3).map(function (cl) {
            return '<button type="button" class="st213-promo-action-row" data-action="st213-promo-clip" data-song="' + esc(active.id) + '" data-clip="' + esc(cl.id) + '"><div><strong>' + esc(cl.name) + '</strong><span>' + esc(cl.style) + '</span></div><b>' + safeFmtCur(bridge, cl.cost) + '</b></button>';
          }).join('') + '</div>'),
        '  <div class="st213-caps-h">ALLRADIO</div>',
        '  <div class="st213-promo-list">' + radios.slice(0, 3).map(function (r) {
          return '<button type="button" class="st213-promo-action-row" data-action="st213-promo-radio" data-song="' + esc(active.id) + '" data-radio="' + esc(r.id) + '"><div><strong>' + esc(r.name) + '</strong><span>' + esc(r.format) + '</span></div><b>' + safeFmtCur(bridge, r.fee) + '</b></button>';
        }).join('') + '</div>',
        '  <button type="button" class="st213-ghost-btn" data-action="st213-clear-active-song">Retour à la liste</button>',
        '</div>',
      ].join('');
    } else if (eligible.length === 0) {
      body = '<div class="st213-empty">Aucun morceau publié éligible</div>';
    } else {
      body = '<div class="st213-list">' + eligible.map(function (s) {
        return [
          '<button type="button" class="st213-list-row" data-action="st213-pick-song" data-id="' + esc(s.id) + '">',
          '  ' + renderCoverTile(s, esc, 'st213-cover-sm'),
          '  <div class="st213-list-info"><strong>' + esc(s.title) + '</strong><span>' + safeFmtCompact(bridge, s.totalStreams) + ' streams · ' + esc(renderGenreDisplay(s, bridge)) + '</span></div>',
          '  <span class="st213-list-tag">Promouvoir</span>',
          '</button>',
        ].join('');
      }).join('') + '</div>';
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">📢 Promotion</span>',
      '    <span class="st213-cash-tag">' + safeFmtCur(bridge, (state.artist && state.artist.cash) || 0) + '</span>',
      '  </div>',
      '  ' + body,
      '</div>',
    ].join('');
  }

  function renderSingleDetailView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var song = (state.songs || []).find(function (s) { return s.id === ui.st213ActiveSongId; });
    if (!song) return renderHomeView(bridge, state, ui);
    var totalStreams = Math.max(0, Math.round(Number(song.totalStreams) || 0));
    var sales = Math.max(0, Math.round(Number(song.salesCount) || Math.round(totalStreams / 150)));
    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">Single</span>',
      '    <span style="width:52px"></span>',
      '  </div>',
      '  <div class="st213-detail-card">',
      '    <div class="st213-detail-top">',
      '      ' + renderCoverTile(song, esc, 'st213-cover-md'),
      '      <div class="st213-detail-meta">',
      '        <h3>' + esc(song.title) + '</h3>',
      '        <div class="st213-muted">' + esc(renderGenreDisplay(song, bridge)) + ' · ' + esc(formatMMSS(song.durationSec)) + '</div>',
      '        ' + renderCertBadge(song.certification, bridge, esc),
      '      </div>',
      '    </div>',
      '    <div class="st213-kpi-grid">',
      '      <div class="st213-kpi-box"><span>Streams</span><strong>' + safeFmtNum(bridge, totalStreams) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Ventes</span><strong>' + safeFmtNum(bridge, sales) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Revenus</span><strong>' + safeFmtCur(bridge, song.revenueEarned || 0) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Qualité</span><strong>' + (song.quality || 0) + '/100</strong></div>',
      '    </div>',
      (song.featuringArtist ? '<div class="st213-info-chip">Featuring : ' + esc(song.featuringArtist) + '</div>' : ''),
      (song.theme ? '<div class="st213-info-chip">Thèmes : ' + esc(song.theme) + '</div>' : ''),
      '    <div class="st213-detail-actions">',
      '      <button type="button" class="st213-next-lavender" data-action="st213-open-view-song" data-view="promo" data-id="' + esc(song.id) + '">Promouvoir</button>',
      '      <button type="button" class="st213-ghost-btn" data-action="st213-open-stats-for" data-cat="singles" data-id="' + esc(song.id) + '">Voir stats</button>',
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderAlbumDetailView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var proj = (state.projects || []).find(function (p) { return p.id === ui.st213ActiveAlbumId; });
    if (!proj) return renderHomeView(bridge, state, ui);
    var agg = E().getAlbumAggregatedStats(state, proj, bridge);
    var fmtLabel = (bridge && bridge.getProjectFormatLabel) ? bridge.getProjectFormatLabel(proj.format) : proj.format;
    var promoMeta = proj.promoMethod && D().getPromoMethodMeta ? D().getPromoMethodMeta(proj.promoMethod) : null;

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Albums</button>',
      '    <span class="st213-sub-title">' + esc(fmtLabel) + '</span>',
      '    <span style="width:52px"></span>',
      '  </div>',
      '  <div class="st213-detail-card">',
      '    <div class="st213-detail-top">',
      '      ' + renderCoverTile(proj, esc, 'st213-cover-md'),
      '      <div class="st213-detail-meta">',
      '        <h3>' + esc(proj.title) + '</h3>',
      '        <div class="st213-muted">' + esc(fmtLabel) + ' · ' + esc(renderGenreDisplay(proj, bridge)) + '</div>',
      '        ' + renderCertBadge(agg.certification, bridge, esc),
      '      </div>',
      '    </div>',
      '    <div class="st213-kpi-grid">',
      '      <div class="st213-kpi-box"><span>Streams totaux</span><strong>' + safeFmtNum(bridge, agg.totalStreams) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Ventes</span><strong>' + safeFmtNum(bridge, agg.salesCount) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Revenus</span><strong>' + safeFmtCur(bridge, agg.revenueEarned) + '</strong></div>',
      '      <div class="st213-kpi-box"><span>Titres</span><strong>' + agg.tracks.length + '</strong></div>',
      '    </div>',
      (promoMeta ? '<div class="st213-info-chip">Promo : ' + esc(promoMeta.label) + '</div>' : ''),
      '    <div class="st213-caps-h">TRACKLIST</div>',
      '    <div class="st213-list">' + agg.tracks.map(function (t, idx) {
        return [
          '<button type="button" class="st213-list-row" data-action="st213-open-single" data-id="' + esc(t.id) + '">',
          '  <span class="st213-track-num">' + (idx + 1) + '</span>',
          '  <div class="st213-list-info"><strong>' + esc(t.title) + '</strong><span>' + safeFmtCompact(bridge, t.totalStreams) + ' streams · ' + safeFmtCompact(bridge, t.salesCount || Math.round((t.totalStreams || 0) / 150)) + ' ventes</span></div>',
          '  ' + renderCertBadge(t.certification, bridge, esc),
          '</button>',
        ].join('');
      }).join('') + '</div>',
      '    <div class="st213-detail-actions">',
      '      <button type="button" class="st213-next-lavender" data-action="st213-open-stats-for" data-cat="albums" data-id="' + esc(proj.id) + '">Statistiques</button>',
      (proj.format === 'album' ? '<button type="button" class="st213-ghost-btn" data-action="st213-start-deluxe" data-id="' + esc(proj.id) + '">Créer Deluxe</button>' : ''),
      '    </div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderSvgChart(series, strokeColor, label, bridge) {
    var vals = Array.isArray(series) ? series.map(function (n) { return Math.max(0, Number(n) || 0); }) : [];
    if (vals.length === 0) {
      return '<div class="st213-chart-empty">Aucune donnée enregistrée pour « ' + label + ' ».</div>';
    }
    var w = 320;
    var h = 116;
    var padX = 16;
    var padY = 14;
    var maxVal = Math.max.apply(null, vals);
    var minVal = Math.min.apply(null, vals);
    if (maxVal === minVal) maxVal = minVal + 1;
    var points = vals.map(function (v, i) {
      var x = vals.length === 1 ? (w / 2) : (padX + (i / (vals.length - 1)) * (w - padX * 2));
      var y = (h - padY) - ((v - minVal) / (maxVal - minVal)) * (h - padY * 2);
      return { x: Math.round(x * 10) / 10, y: Math.round(y * 10) / 10, v: v };
    });
    var pathD = points.map(function (p, i) { return (i === 0 ? 'M' : 'L') + p.x + ',' + p.y; }).join(' ');
    var areaD = points.length > 1
      ? (pathD + ' L' + points[points.length - 1].x + ',' + (h - padY) + ' L' + points[0].x + ',' + (h - padY) + ' Z')
      : '';

    return [
      '<div class="st213-chart-box">',
      '  <div class="st213-chart-head"><strong>' + label + '</strong><span>' + safeFmtCompact(bridge, vals[vals.length - 1]) + '</span></div>',
      '  <svg viewBox="0 0 ' + w + ' ' + h + '" class="st213-svg-chart" role="img" aria-label="' + label + '">',
      (areaD ? '    <path class="st213-chart-area" d="' + areaD + '" fill="' + strokeColor + '" fill-opacity="0.16" />' : ''),
      (points.length > 1 ? '    <path class="st213-chart-line" pathLength="1" d="' + pathD + '" fill="none" stroke="' + strokeColor + '" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" />' : ''),
      points.map(function (p) {
        return '    <circle class="st213-chart-dot" cx="' + p.x + '" cy="' + p.y + '" r="3.4" fill="' + strokeColor + '" />';
      }).join(''),
      '  </svg>',
      '  <div class="st213-chart-foot"><span>' + vals.length + (vals.length > 1 ? ' points d’historique' : ' point (début de sortie)') + '</span><span>Max ' + safeFmtCompact(bridge, Math.max.apply(null, vals)) + '</span></div>',
      '</div>',
    ].join('');
  }

  function renderStatsView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var cat = ui.st213StatsCat === 'albums' ? 'albums' : 'singles';
    var items = cat === 'albums' ? (state.projects || []) : E().getStandalonePublishedSingles(state);
    var stats = E().getRealStatsSeries(state, bridge, cat, ui.st213StatsItemId);

    var pickerHtml = items.length === 0
      ? '<div class="st213-empty">Aucune donnée ' + (cat === 'albums' ? 'album' : 'single indépendant') + ' disponible</div>'
      : '<div class="st213-stats-picker">' + items.map(function (it) {
        var active = stats && stats.id === it.id;
        return '<button type="button" class="st213-purple-pill ' + (active ? 'selected' : '') + '" data-action="st213-stats-item" data-id="' + esc(it.id) + '">' + esc(it.title) + '</button>';
      }).join('') + '</div>';

    var detailHtml = '';
    if (stats) {
      detailHtml = [
        '<div class="st213-detail-card">',
        '  <div class="st213-detail-top">',
        '    ' + renderCoverTile({ title: stats.title, coverUrl: stats.coverUrl }, esc, 'st213-cover-sm'),
        '    <div class="st213-detail-meta"><h3>' + esc(stats.title) + '</h3><div class="st213-muted">' + esc(stats.subtitle) + '</div>' + renderCertBadge(stats.certification, bridge, esc) + '</div>',
        '  </div>',
        '  <div class="st213-kpi-grid">',
        '    <div class="st213-kpi-box"><span>Streams totaux</span><strong>' + safeFmtNum(bridge, stats.totalStreams) + '</strong></div>',
        '    <div class="st213-kpi-box"><span>Ventes</span><strong>' + safeFmtNum(bridge, stats.salesCount) + '</strong></div>',
        '    <div class="st213-kpi-box"><span>Revenus</span><strong>' + safeFmtCur(bridge, stats.revenueEarned) + '</strong></div>',
        '    <div class="st213-kpi-box"><span>Catégorie</span><strong>' + (cat === 'albums' ? 'Album' : 'Single') + '</strong></div>',
        '  </div>',
        '  ' + renderSvgChart(stats.streamSeries, 'var(--accent-primary)', 'Évolution des streams', bridge),
        '  ' + renderSvgChart(stats.salesSeries, 'var(--accent-emerald)', 'Évolution des ventes', bridge),
        '</div>',
      ].join('');
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">📊 Statistiques</span>',
      '    <span style="width:52px"></span>',
      '  </div>',
      '  <div class="st213-seg st213-seg-full">',
      '    <button type="button" class="st213-seg-btn ' + (cat === 'singles' ? 'active' : '') + '" data-action="st213-stats-cat" data-cat="singles">Singles</button>',
      '    <button type="button" class="st213-seg-btn ' + (cat === 'albums' ? 'active' : '') + '" data-action="st213-stats-cat" data-cat="albums">Albums</button>',
      '  </div>',
      '  ' + pickerHtml,
      '  ' + detailHtml,
      '</div>',
    ].join('');
  }

  function statusLabelCollab(status) {
    if (status === 'incoming_pending') return 'Reçue';
    if (status === 'accepted_pending_confirm') return 'Prête à confirmer';
    if (status === 'countered') return 'Contre-offre';
    if (status === 'confirmed') return 'Confirmée';
    if (status === 'refused') return 'Refusée';
    if (status === 'cancelled') return 'Annulée';
    return status || 'En cours';
  }

  function renderCollabView(bridge, state, ui) {
    var esc = (bridge && bridge.escapeHtml) || escFallback;
    var sp = E().ensureStudioState(state);
    var cu = ui.st213CollabUi;
    var dir = E().getCollabDirectory(state, bridge);
    var allReqs = Array.isArray(sp.collabRequests) ? sp.collabRequests : [];

    var tabs = [
      { id: 'send', label: 'Envoyer' },
      { id: 'received', label: 'Reçues' },
      { id: 'sent', label: 'Envoyées' },
      { id: 'confirmed', label: 'Confirmées' },
      { id: 'history', label: 'Historique' },
    ];

    var body = '';
    if (cu.tab === 'send') {
      var q = String(cu.search || '').toLowerCase().trim();
      var filtered = dir.filter(function (a) {
        if (!q) return true;
        return a.name.toLowerCase().indexOf(q) !== -1 || a.genre.toLowerCase().indexOf(q) !== -1;
      });
      var picked = dir.find(function (a) { return a.id === cu.selectedArtistId; }) || null;
      var songs = Array.isArray(state.songs) ? state.songs : [];

      body = [
        '<input type="text" id="st213-clb-search" class="st213-search-pill" placeholder="Rechercher un artiste ou un genre..." value="' + esc(cu.search) + '" />',
        '<div class="st213-list">' + filtered.slice(0, 12).map(function (a) {
          var isSel = picked && picked.id === a.id;
          return [
            '<button type="button" class="st213-list-row ' + (isSel ? 'selected' : '') + '" data-action="st213-clb-pick-artist" data-id="' + esc(a.id) + '" data-fee="' + a.baseFee + '">',
            '  <div class="st213-avatar-circle">' + esc(a.name.charAt(0).toUpperCase()) + '</div>',
            '  <div class="st213-list-info"><strong>' + esc(a.name) + '</strong><span>' + esc(a.genre) + ' · Pop ' + a.popularity + ' · Relation ' + a.relationScore + ' · ' + a.collabCount + ' collab(s)</span></div>',
            '  <span class="st213-list-tag">' + safeFmtCur(bridge, a.baseFee) + '</span>',
            '</button>',
          ].join('');
        }).join('') + '</div>',
        (picked ? [
          '<div class="st213-detail-card">',
          '  <h3>' + esc(picked.name) + ' <span class="st213-muted">' + esc(picked.handle) + '</span></h3>',
          '  <div class="st213-muted">' + esc(picked.bio) + '</div>',
          '  <div class="st213-kpi-grid">',
          '    <div class="st213-kpi-box"><span>Popularité</span><strong>' + picked.popularity + '</strong></div>',
          '    <div class="st213-kpi-box"><span>Réputation</span><strong>' + picked.reputation + '</strong></div>',
          '    <div class="st213-kpi-box"><span>Relation</span><strong>' + picked.relationScore + '/100</strong></div>',
          '    <div class="st213-kpi-box"><span>Tarif réf.</span><strong>' + safeFmtCur(bridge, picked.baseFee) + '</strong></div>',
          '  </div>',
          '  <div class="st213-mode-pair">',
          '    <button type="button" class="st213-grey-pill ' + (cu.trackMode === 'future' ? 'active' : '') + '" data-action="st213-clb-tmode" data-mode="future">Morceau futur</button>',
          '    <button type="button" class="st213-grey-pill ' + (cu.trackMode === 'existing' ? 'active' : '') + '" data-action="st213-clb-tmode" data-mode="existing">Morceau existant</button>',
          '  </div>',
          (cu.trackMode === 'existing'
            ? '<select id="st213-clb-song" class="st213-dark-inp">' + (songs.length === 0 ? '<option value="">Aucun morceau</option>' : songs.map(function (s) {
              return '<option value="' + esc(s.id) + '" ' + (cu.songId === s.id ? 'selected' : '') + '>' + esc(s.title) + (s.released ? ' (publié)' : '') + '</option>';
            }).join('')) + '</select>'
            : '<input type="text" id="st213-clb-future-title" class="st213-dark-inp" placeholder="Idée de titre (optionnel, aucun single incomplet créé)" value="' + esc(cu.futureTitle) + '" />'),
          '  <div class="st213-form-2col">',
          '    <label class="st213-fld"><span>Cachet proposé (€)</span><input type="number" id="st213-clb-fee" class="st213-dark-inp" min="0" value="' + Math.max(0, Math.round(Number(cu.feeOffer) || 0)) + '" /></label>',
          '    <label class="st213-fld"><span>Part revenus (%)</span><input type="number" id="st213-clb-rev" class="st213-dark-inp" min="5" max="95" value="' + Math.max(5, Math.min(95, Math.round(Number(cu.revenueSplit) || 40))) + '" /></label>',
          '    <label class="st213-fld"><span>Part droits (%)</span><input type="number" id="st213-clb-rights" class="st213-dark-inp" min="5" max="95" value="' + Math.max(5, Math.min(95, Math.round(Number(cu.rightsSplit) || 40))) + '" /></label>',
          '    <label class="st213-fld"><span>Couplets / prises</span><input type="number" id="st213-clb-verses" class="st213-dark-inp" min="1" max="3" value="' + Math.max(1, Math.min(3, Math.round(Number(cu.versesCount) || 1))) + '" /></label>',
          '  </div>',
          '  <input type="text" id="st213-clb-conditions" class="st213-dark-inp" placeholder="Conditions de participation" value="' + esc(cu.conditions) + '" />',
          '  <input type="text" id="st213-clb-concept" class="st213-dark-inp" placeholder="Notes artistiques / concept" value="' + esc(cu.conceptNote) + '" />',
          '  <button type="button" class="st213-next-lavender st213-full-btn" data-action="st213-clb-send">Envoyer la demande</button>',
          '</div>',
        ].join('') : '<div class="st213-inline-note">Sélectionne un artiste ci-dessus pour consulter son profil et préparer une offre.</div>'),
      ].join('');
    } else {
      var list = allReqs.filter(function (r) {
        if (cu.tab === 'received') return r.direction === 'incoming' && r.status !== 'confirmed' && r.status !== 'refused' && r.status !== 'cancelled';
        if (cu.tab === 'sent') return r.direction === 'outgoing' && r.status !== 'confirmed' && r.status !== 'refused' && r.status !== 'cancelled';
        if (cu.tab === 'confirmed') return r.status === 'confirmed';
        return true; // history
      });

      if (list.length === 0) {
        body = '<div class="st213-empty">Aucune collaboration dans cette section</div>';
      } else {
        body = '<div class="st213-collab-cards">' + list.map(function (r) {
          var isCounterOpen = cu.counterReqId === r.id;
          var actions = '';
          if (r.status === 'incoming_pending') {
            actions = [
              '<button type="button" class="st213-next-green" data-action="st213-clb-accept" data-id="' + esc(r.id) + '" data-counter="0">Accepter</button>',
              '<button type="button" class="st213-grey-pill" data-action="st213-clb-open-counter" data-id="' + esc(r.id) + '">Négocier</button>',
              '<button type="button" class="st213-ghost-btn" data-action="st213-clb-refuse" data-id="' + esc(r.id) + '">Refuser</button>',
            ].join('');
          } else if (r.status === 'countered') {
            actions = [
              '<button type="button" class="st213-next-green" data-action="st213-clb-accept" data-id="' + esc(r.id) + '" data-counter="1">Accepter contre-offre</button>',
              '<button type="button" class="st213-grey-pill" data-action="st213-clb-open-counter" data-id="' + esc(r.id) + '">Contre-proposer</button>',
              '<button type="button" class="st213-ghost-btn" data-action="st213-clb-refuse" data-id="' + esc(r.id) + '">Refuser</button>',
            ].join('');
          } else if (r.status === 'accepted_pending_confirm') {
            actions = [
              '<button type="button" class="st213-next-green" data-action="st213-clb-confirm" data-id="' + esc(r.id) + '">Confirmer (' + safeFmtCur(bridge, r.terms.feeOffer) + ')</button>',
              '<button type="button" class="st213-ghost-btn" data-action="st213-clb-cancel" data-id="' + esc(r.id) + '">Annuler</button>',
            ].join('');
          }

          var counterBox = '';
          if (isCounterOpen) {
            counterBox = [
              '<div class="st213-counter-box">',
              '  <div class="st213-form-2col">',
              '    <label class="st213-fld"><span>Cachet (€)</span><input type="number" id="st213-cnt-fee" class="st213-dark-inp" min="0" value="' + cu.counterFee + '" /></label>',
              '    <label class="st213-fld"><span>Revenus (%)</span><input type="number" id="st213-cnt-rev" class="st213-dark-inp" min="5" max="95" value="' + cu.counterRev + '" /></label>',
              '    <label class="st213-fld"><span>Droits (%)</span><input type="number" id="st213-cnt-rights" class="st213-dark-inp" min="5" max="95" value="' + cu.counterRights + '" /></label>',
              '    <label class="st213-fld"><span>Couplets</span><input type="number" id="st213-cnt-verses" class="st213-dark-inp" min="1" max="3" value="' + cu.counterVerses + '" /></label>',
              '  </div>',
              '  <button type="button" class="st213-next-lavender st213-full-btn" data-action="st213-clb-send-counter" data-id="' + esc(r.id) + '">Envoyer contre-proposition</button>',
              '</div>',
            ].join('');
          }

          var histHtml = '';
          if (Array.isArray(r.history) && r.history.length > 0 && (cu.tab === 'history' || r.status === 'countered' || r.status === 'confirmed')) {
            histHtml = '<div class="st213-hist-list">' + r.history.map(function (h) {
              return '<div class="st213-hist-item"><b>' + esc(h.actor === 'player' ? 'Toi' : (h.actor === 'artist' ? r.artistName : 'Système')) + '</b> · ' + esc(h.label) + '</div>';
            }).join('') + '</div>';
          }

          return [
            '<div class="st213-detail-card">',
            '  <div class="st213-clb-head"><strong>' + esc(r.artistName) + '</strong><span class="st213-list-tag">' + esc(statusLabelCollab(r.status)) + '</span></div>',
            '  <div class="st213-muted">' + esc(r.songTitle) + ' · ' + (r.trackMode === 'existing' ? 'Existant' : 'Futur') + '</div>',
            '  <div class="st213-info-chip">Cachet : ' + safeFmtCur(bridge, r.terms.feeOffer) + ' · Revenus : ' + r.terms.revenueSplit + '% · Droits : ' + r.terms.rightsSplit + '% · ' + r.terms.versesCount + ' couplet(s)</div>',
            (r.counterTerms ? '<div class="st213-info-chip st213-chip-purple">Contre-offre : ' + safeFmtCur(bridge, r.counterTerms.feeOffer) + ' · ' + r.counterTerms.revenueSplit + '% rev. · ' + r.counterTerms.rightsSplit + '% droits</div>' : ''),
            '  <div class="st213-muted">' + esc(r.lastReason || '') + '</div>',
            (actions ? '<div class="st213-clb-actions">' + actions + '</div>' : ''),
            '  ' + counterBox,
            '  ' + histHtml,
            '</div>',
          ].join('');
        }).join('') + '</div>';
      }
    }

    return [
      '<div ' + rootAttrs(ui) + '>',
      '  <div class="st213-sub-head">',
      '    <button type="button" class="st213-back-btn" data-action="st213-go-home">‹ Studio</button>',
      '    <span class="st213-sub-title">🤝 Collaborations</span>',
      '    <span class="st213-cash-tag">' + safeFmtCur(bridge, (state.artist && state.artist.cash) || 0) + '</span>',
      '  </div>',
      '  <div class="st213-clb-tabs">' + tabs.map(function (t) {
        return '<button type="button" class="st213-clb-tab ' + (cu.tab === t.id ? 'active' : '') + '" data-action="st213-clb-tab" data-tab="' + t.id + '">' + t.label + '</button>';
      }).join('') + '</div>',
      '  ' + body,
      '</div>',
    ].join('');
  }

  function render(bridge, state, ui) {
    ensureUi(ui, state);
    var v = ui.st213View;
    if (v === 'single_wizard') return renderSingleWizard(bridge, state, ui);
    if (v === 'album_wizard') return renderAlbumWizard(bridge, state, ui);
    if (v === 'crayon') return renderCrayonView(bridge, state, ui);
    if (v === 'micro') return renderMicroView(bridge, state, ui);
    if (v === 'promo') return renderPromoView(bridge, state, ui);
    if (v === 'stats') return renderStatsView(bridge, state, ui);
    if (v === 'single_detail') return renderSingleDetailView(bridge, state, ui);
    if (v === 'album_detail') return renderAlbumDetailView(bridge, state, ui);
    if (v === 'collab') return renderCollabView(bridge, state, ui);
    return renderHomeView(bridge, state, ui);
  }

  function commitAndRender(bridge) {
    if (bridge && typeof bridge.commit === 'function') bridge.commit();
    else if (bridge && typeof bridge.renderApp === 'function') bridge.renderApp();
  }

  function toast(bridge, msg, kind) {
    if (bridge && typeof bridge.showToast === 'function' && msg) bridge.showToast(msg, kind || 'ok');
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action || action.indexOf('st213-') !== 0) return false;
    ensureUi(ui, state);

    if (action === 'st213-go-home') {
      ui.st213View = 'home';
      ui.st213PlusOpen = false;
      ui.st213RecordResult = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-tab') {
      ui.st213Tab = target.getAttribute('data-tab') || 'singles';
      ui.st213PlusOpen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-plus-toggle') {
      ui.st213PlusOpen = !ui.st213PlusOpen;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-plus-close') {
      ui.st213PlusOpen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-view') {
      ui.st213View = target.getAttribute('data-view') || 'home';
      ui.st213ActiveSongId = '';
      ui.st213RecordResult = null;
      ui.st213PlusOpen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-view-song') {
      ui.st213View = target.getAttribute('data-view') || 'promo';
      ui.st213ActiveSongId = target.getAttribute('data-id') || '';
      ui.st213PlusOpen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-stats') {
      ui.st213View = 'stats';
      ui.st213PlusOpen = false;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-stats-for') {
      ui.st213View = 'stats';
      ui.st213StatsCat = target.getAttribute('data-cat') || 'singles';
      ui.st213StatsItemId = target.getAttribute('data-id') || '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-stats-cat') {
      ui.st213StatsCat = target.getAttribute('data-cat') || 'singles';
      ui.st213StatsItemId = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-stats-item') {
      ui.st213StatsItemId = target.getAttribute('data-id') || '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-single') {
      ui.st213ActiveSongId = target.getAttribute('data-id') || '';
      ui.st213View = 'single_detail';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-album') {
      ui.st213ActiveAlbumId = target.getAttribute('data-id') || '';
      ui.st213View = 'album_detail';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-pick-song') {
      ui.st213ActiveSongId = target.getAttribute('data-id') || '';
      ui.st213RecordResult = null;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-clear-active-song') {
      ui.st213ActiveSongId = '';
      bridge.renderApp();
      return true;
    }

    // Launchers from + popover
    if (action === 'st213-start-single') {
      ui.st213PlusOpen = false;
      ui.st213SingleDraft = {
        step: 1, title: '', coverUrl: '', durationSec: 215,
        genreMode: 'genre', genrePill: 'pop', subGenre: '',
        themes: [], isDissTrack: false, explicit: false,
        collabSearch: '', featuringArtist: '', lyrics: '', lyricsOpen: false,
      };
      ui.st213View = 'single_wizard';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-start-album' || action === 'st213-start-deluxe') {
      ui.st213PlusOpen = false;
      var curDay = (state && state.artist) ? (state.artist.dayOffset || 0) : 0;
      var isDeluxe = action === 'st213-start-deluxe';
      ui.st213AlbumDraft = {
        step: 1, title: '', coverUrl: '',
        format: isDeluxe ? 'deluxe' : 'album',
        parentAlbumId: isDeluxe ? (target.getAttribute('data-id') || '') : '',
        concept: '', trackIds: [], filterUnpublished: true,
        releaseMode: 'now', targetDayOffset: curDay + 7, calPageOffset: 0,
        platforms: ['alltify', 'allmusic', 'allcloud', 'allradio', 'alltub'],
        promoMethod: '',
      };
      ui.st213View = 'album_wizard';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-open-collab') {
      ui.st213PlusOpen = false;
      ui.st213View = 'collab';
      bridge.renderApp();
      return true;
    }

    // Single Wizard Actions
    var sw = ui.st213SingleDraft;
    if (action === 'st213-sw-step') {
      sw.step = Math.max(1, Math.min(4, Number(target.getAttribute('data-step')) || 1));
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-next') {
      sw.step = Math.min(4, (Number(sw.step) || 1) + 1);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-cycle-dur') {
      var presets = (D() && D().DURATION_PRESETS_SEC) || [135, 165, 185, 215, 245, 296];
      var idx = presets.indexOf(sw.durationSec);
      sw.durationSec = presets[(idx + 1) % presets.length];
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-dice') {
      var pool = (D() && D().RANDOM_SINGLE_TITLES) || ['Minuit Doré', 'Solstice', 'Horizon'];
      sw.title = pool[Math.floor(Math.random() * pool.length)];
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-gmode') {
      sw.genreMode = target.getAttribute('data-mode') || 'genre';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-genre') {
      sw.genrePill = target.getAttribute('data-val') || 'pop';
      sw.subGenre = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-subgenre') {
      var sgVal = target.getAttribute('data-val') || '';
      sw.subGenre = sw.subGenre === sgVal ? '' : sgVal;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-theme') {
      var thVal = target.getAttribute('data-val') || '';
      var tIdx = sw.themes.indexOf(thVal);
      if (tIdx === -1) sw.themes.push(thVal);
      else sw.themes.splice(tIdx, 1);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-toggle') {
      var fld = target.getAttribute('data-field');
      if (fld) sw[fld] = !sw[fld];
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-pick-feat') {
      sw.featuringArtist = target.getAttribute('data-name') || '';
      sw.collabSearch = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-clear-feat') {
      sw.featuringArtist = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-sw-finish') {
      if (!String(sw.title || '').trim()) {
        sw.step = 1;
        toast(bridge, 'Saisis un titre avant de terminer.', 'err');
        bridge.renderApp();
        return true;
      }
      var resSw = E().createWrittenSingle(state, bridge, sw);
      if (resSw.ok) {
        ui.st213View = 'crayon';
        ui.st213ActiveSongId = resSw.song.id;
        ui.st213RecordResult = null;
        toast(bridge, resSw.msg, 'ok');
        commitAndRender(bridge);
      } else {
        toast(bridge, resSw.msg, 'err');
      }
      return true;
    }

    // Album Wizard Actions
    var aw = ui.st213AlbumDraft;
    if (action === 'st213-aw-step') {
      aw.step = Math.max(1, Math.min(3, Number(target.getAttribute('data-step')) || 1));
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-next') {
      aw.step = Math.min(3, (Number(aw.step) || 1) + 1);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-format') {
      aw.format = target.getAttribute('data-format') || 'album';
      if (aw.format !== 'deluxe') aw.parentAlbumId = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-parent') {
      aw.parentAlbumId = target.getAttribute('data-id') || '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-toggle-filter') {
      aw.filterUnpublished = !aw.filterUnpublished;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-toggle-track') {
      var tid = target.getAttribute('data-id') || '';
      var pIdx = aw.trackIds.indexOf(tid);
      if (pIdx === -1) aw.trackIds.push(tid);
      else aw.trackIds.splice(pIdx, 1);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-cal-shift') {
      var delta = Number(target.getAttribute('data-delta')) || 0;
      aw.calPageOffset = Math.max(0, (Number(aw.calPageOffset) || 0) + (delta === 0 ? 4 : delta));
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-mode-now') {
      aw.releaseMode = 'now';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-pick-day') {
      aw.releaseMode = 'schedule';
      aw.targetDayOffset = Math.round(Number(target.getAttribute('data-day')) || 0);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-toggle-platform') {
      var plId = target.getAttribute('data-id') || '';
      var plIdx = aw.platforms.indexOf(plId);
      if (plIdx === -1) aw.platforms.push(plId);
      else if (aw.platforms.length > 1) aw.platforms.splice(plIdx, 1);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-promo-method') {
      var pmId = target.getAttribute('data-id') || '';
      // Optional single-select: tapping active deselects it
      aw.promoMethod = (aw.promoMethod === pmId) ? '' : pmId;
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-aw-finish') {
      var awRes = E().createOrPublishAlbumProject(state, bridge, {
        title: aw.title,
        format: aw.format,
        parentAlbumId: aw.parentAlbumId,
        concept: aw.concept,
        coverUrl: aw.coverUrl,
        trackIds: aw.trackIds,
        platforms: aw.platforms,
        promoMethod: aw.promoMethod,
        targetDayOffset: aw.releaseMode === 'schedule' ? aw.targetDayOffset : ((state.artist && state.artist.dayOffset) || 0),
      });
      if (awRes && awRes.ok) {
        ui.st213View = 'home';
        ui.st213Tab = 'albums';
        toast(bridge, awRes.msg, 'ok');
        commitAndRender(bridge);
      } else {
        toast(bridge, (awRes && awRes.msg) || 'Impossible de publier ce projet.', 'err');
      }
      return true;
    }

    // Crayon -> Record 0 energy
    if (action === 'st213-record-song') {
      var rId = target.getAttribute('data-id') || '';
      var recRes = E().recordWrittenSingleZeroEnergy(state, bridge, rId);
      if (recRes.ok) {
        ui.st213RecordResult = { title: recRes.song.title, quality: recRes.quality };
        ui.st213ActiveSongId = '';
        toast(bridge, recRes.msg, 'ok');
        commitAndRender(bridge);
      } else {
        toast(bridge, recRes.msg, 'err');
      }
      return true;
    }

    // Micro -> Publish / Reserve
    if (action === 'st213-micro-mode') {
      ui.st213ReleaseMode = target.getAttribute('data-mode') || 'now';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-micro-date') {
      ui.st213ScheduleDateOffset = Math.round(Number(target.getAttribute('data-day')) || 0);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-micro-reserve') {
      var resSongId = target.getAttribute('data-id') || '';
      var flag = target.getAttribute('data-flag') === '1';
      var rv = E().reserveSingleForAlbum(state, resSongId, flag);
      toast(bridge, rv.msg, rv.ok ? 'ok' : 'err');
      commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-micro-publish') {
      var pId = target.getAttribute('data-id') || '';
      var pRes = E().publishOrScheduleSingle(state, bridge, pId, {
        mode: ui.st213ReleaseMode,
        targetDayOffset: ui.st213ScheduleDateOffset,
        promoIds: [],
      });
      if (pRes && (pRes.ok || (pRes.outcome && pRes.outcome.key))) {
        ui.st213ActiveSongId = '';
        ui.st213View = 'home';
        ui.st213Tab = 'singles';
        toast(bridge, pRes.msg, 'ok');
        commitAndRender(bridge);
      } else {
        toast(bridge, (pRes && pRes.msg) || 'Publication impossible.', 'err');
      }
      return true;
    }

    // Megaphone -> Real Promo
    if (action === 'st213-promo-campaign') {
      var cSong = target.getAttribute('data-song') || '';
      var cId = target.getAttribute('data-promo') || '';
      var cRes = bridge.promoteReleasedSong ? bridge.promoteReleasedSong(state, cSong, cId) : { ok: false, msg: 'Indisponible' };
      toast(bridge, cRes.msg, cRes.ok ? 'ok' : 'err');
      if (cRes.ok) commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-promo-clip') {
      var clSong = target.getAttribute('data-song') || '';
      var clId = target.getAttribute('data-clip') || '';
      var clRes = bridge.createMusicVideoForSong ? bridge.createMusicVideoForSong(state, clSong, clId) : { ok: false, msg: 'Indisponible' };
      toast(bridge, clRes.msg, clRes.ok ? 'ok' : 'err');
      if (clRes.ok) commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-promo-radio') {
      var rdSong = target.getAttribute('data-song') || '';
      var rdId = target.getAttribute('data-radio') || '';
      var station = (bridge.RADIO_STATIONS || []).find(function (r) { return r.id === rdId; });
      var rdRes = (station && bridge.submitToRadio) ? bridge.submitToRadio(state, rdSong, station) : { ok: false, msg: 'Station introuvable.' };
      toast(bridge, rdRes.msg, rdRes.ok ? 'ok' : 'err');
      if (rdRes.ok) commitAndRender(bridge);
      return true;
    }

    // Collaborations
    var cu = ui.st213CollabUi;
    if (action === 'st213-clb-tab') {
      cu.tab = target.getAttribute('data-tab') || 'send';
      cu.counterReqId = '';
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-clb-pick-artist') {
      cu.selectedArtistId = target.getAttribute('data-id') || '';
      cu.feeOffer = Math.round(Number(target.getAttribute('data-fee')) || 1200);
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-clb-tmode') {
      cu.trackMode = target.getAttribute('data-mode') || 'future';
      if (cu.trackMode === 'existing' && !cu.songId && state.songs && state.songs[0]) {
        cu.songId = state.songs[0].id;
      }
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-clb-send') {
      var csRes = E().sendCollabRequest(state, bridge, {
        artistId: cu.selectedArtistId,
        trackMode: cu.trackMode,
        songId: cu.songId,
        futureTitle: cu.futureTitle,
        feeOffer: cu.feeOffer,
        revenueSplit: cu.revenueSplit,
        rightsSplit: cu.rightsSplit,
        versesCount: cu.versesCount,
        conditions: cu.conditions,
        conceptNote: cu.conceptNote,
      });
      toast(bridge, csRes.msg, csRes.ok ? 'ok' : 'err');
      if (csRes.ok) {
        cu.tab = 'sent';
        commitAndRender(bridge);
      }
      return true;
    }
    if (action === 'st213-clb-accept') {
      var accRes = E().respondCollabRequest(state, bridge, target.getAttribute('data-id'), 'accept', target.getAttribute('data-counter') === '1');
      toast(bridge, accRes.msg, accRes.ok ? 'ok' : 'err');
      commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-clb-refuse') {
      var refRes = E().respondCollabRequest(state, bridge, target.getAttribute('data-id'), 'refuse', false);
      toast(bridge, refRes.msg, refRes.ok ? 'ok' : 'err');
      commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-clb-cancel') {
      var canRes = E().cancelCollabRequest(state, target.getAttribute('data-id'));
      toast(bridge, canRes.msg, canRes.ok ? 'ok' : 'err');
      commitAndRender(bridge);
      return true;
    }
    if (action === 'st213-clb-confirm') {
      var cfRes = E().confirmCollabRequest(state, bridge, target.getAttribute('data-id'));
      toast(bridge, cfRes.msg, cfRes.ok ? 'ok' : 'err');
      if (cfRes.ok) {
        cu.tab = 'confirmed';
        commitAndRender(bridge);
      }
      return true;
    }
    if (action === 'st213-clb-open-counter') {
      var reqId = target.getAttribute('data-id') || '';
      var spC = E().ensureStudioState(state);
      var reqObj = spC.collabRequests.find(function (r) { return r.id === reqId; });
      if (reqObj) {
        var baseT = reqObj.counterTerms || reqObj.terms;
        cu.counterReqId = reqId;
        cu.counterFee = baseT.feeOffer;
        cu.counterRev = baseT.revenueSplit;
        cu.counterRights = baseT.rightsSplit;
        cu.counterVerses = baseT.versesCount;
      }
      bridge.renderApp();
      return true;
    }
    if (action === 'st213-clb-send-counter') {
      var cntRes = E().counterCollabRequest(state, bridge, target.getAttribute('data-id'), {
        feeOffer: cu.counterFee,
        revenueSplit: cu.counterRev,
        rightsSplit: cu.counterRights,
        versesCount: cu.counterVerses,
      });
      toast(bridge, cntRes.msg, cntRes.ok ? 'ok' : 'err');
      cu.counterReqId = '';
      commitAndRender(bridge);
      return true;
    }

    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (!el || !el.id) return false;
    ensureUi(ui, state);

    if (el.id === 'st213-sw-cover-file' || el.id === 'st213-aw-cover-file') {
      var file = el.files && el.files[0];
      if (!file) return true;
      if (typeof FileReader === 'function') {
        var reader = new FileReader();
        reader.onload = function (ev) {
          var dataUrl = ev && ev.target ? String(ev.target.result || '') : '';
          if (el.id === 'st213-sw-cover-file') ui.st213SingleDraft.coverUrl = dataUrl;
          else ui.st213AlbumDraft.coverUrl = dataUrl;
          bridge.renderApp();
        };
        reader.readAsDataURL(file);
      }
      return true;
    }
    if (el.id === 'st213-clb-song') {
      ui.st213CollabUi.songId = el.value || '';
      return true;
    }
    return false;
  }

  function handleInput(el, state, ui, renderApp) {
    if (!el || !el.id || el.id.indexOf('st213-') !== 0) return false;
    ensureUi(ui, state);
    var sw = ui.st213SingleDraft;
    var aw = ui.st213AlbumDraft;
    var cu = ui.st213CollabUi;

    if (el.id === 'st213-sw-title') { sw.title = el.value || ''; return true; }
    if (el.id === 'st213-sw-subgenre-inp') { sw.subGenre = el.value || ''; return true; }
    if (el.id === 'st213-sw-lyrics') { sw.lyrics = el.value || ''; return true; }
    if (el.id === 'st213-aw-title') { aw.title = el.value || ''; return true; }
    if (el.id === 'st213-aw-concept') { aw.concept = el.value || ''; return true; }
    if (el.id === 'st213-clb-future-title') { cu.futureTitle = el.value || ''; return true; }
    if (el.id === 'st213-clb-fee') { cu.feeOffer = Number(el.value) || 0; return true; }
    if (el.id === 'st213-clb-rev') { cu.revenueSplit = Number(el.value) || 40; return true; }
    if (el.id === 'st213-clb-rights') { cu.rightsSplit = Number(el.value) || 40; return true; }
    if (el.id === 'st213-clb-verses') { cu.versesCount = Number(el.value) || 1; return true; }
    if (el.id === 'st213-clb-conditions') { cu.conditions = el.value || ''; return true; }
    if (el.id === 'st213-clb-concept') { cu.conceptNote = el.value || ''; return true; }
    if (el.id === 'st213-cnt-fee') { cu.counterFee = Number(el.value) || 0; return true; }
    if (el.id === 'st213-cnt-rev') { cu.counterRev = Number(el.value) || 40; return true; }
    if (el.id === 'st213-cnt-rights') { cu.counterRights = Number(el.value) || 40; return true; }
    if (el.id === 'st213-cnt-verses') { cu.counterVerses = Number(el.value) || 1; return true; }

    if (el.id === 'st213-sw-collab-search' || el.id === 'st213-clb-search') {
      var prevId = el.id;
      var pos = typeof el.selectionStart === 'number' ? el.selectionStart : (el.value || '').length;
      if (el.id === 'st213-sw-collab-search') sw.collabSearch = el.value || '';
      else cu.search = el.value || '';
      if (typeof renderApp === 'function') renderApp();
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

    return false;
  }

  global.StarzStudio213 = {
    STUDIO_NAV_VISIBILITY: STUDIO_NAV_VISIBILITY,
    shouldHideGlobalNav: shouldHideGlobalNav,
    render: render,
    handleAction: handleAction,
    handleChange: handleChange,
    handleInput: handleInput,
  };
})(typeof window !== 'undefined' ? window : globalThis);
