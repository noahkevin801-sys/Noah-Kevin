(function (global) {
  'use strict';

  function AD() { return global.StarzAppsData; }
  function E() { return global.StarzEmpireEngine; }
  function num(v, f) { var n = Number(v); return isFinite(n) ? n : (f || 0); }
  function clamp(v, a, b) { return Math.max(a, Math.min(b, v)); }
  function uid(p) { return p + '_' + Date.now() + '_' + Math.floor(Math.random() * 9999); }

  function releasedSongs(state) {
    return (state.songs || []).filter(function (s) { return s && s.released; });
  }

  function ensureExtState(state) {
    var emp = E().ensureEmpireState(state);
    if (!emp.chartsExt || typeof emp.chartsExt !== 'object') {
      emp.chartsExt = { snapshots: [], records: [] };
    }
    if (!Array.isArray(emp.chartsExt.snapshots)) emp.chartsExt.snapshots = [];
    if (!emp.dealsExt || typeof emp.dealsExt !== 'object') {
      emp.dealsExt = { sentOffers: [], ledger: [], notes: [] };
    }
    if (!Array.isArray(emp.dealsExt.sentOffers)) emp.dealsExt.sentOffers = [];
    if (!Array.isArray(emp.dealsExt.ledger)) emp.dealsExt.ledger = [];
    if (!Array.isArray(emp.radio.requests)) emp.radio.requests = [];
    if (!Array.isArray(emp.radio.schedule)) emp.radio.schedule = [];
    if (!emp.awardsExt.votes || typeof emp.awardsExt.votes !== 'object') emp.awardsExt.votes = {};
    if (!emp.industryNet.comments || typeof emp.industryNet.comments !== 'object') emp.industryNet.comments = {};
    if (!Array.isArray(emp.industryNet.dms)) {
      emp.industryNet.dms = [
        { id: 'idm_1', withId: 'pro_1', withName: 'Laurent Vassal', from: 'Laurent Vassal', text: 'Bonjour, notre comité A&R suit attentivement vos chiffres Alltify et AllCharts. Disponible pour échanger ?', week: Math.max(1, num(state.artist.weeksActive, 1)) },
      ];
    }
    if (!Array.isArray(emp.industryNet.followedCompanies)) emp.industryNet.followedCompanies = ['cmp_horizon'];
    if (!Array.isArray(emp.brandPortfolio)) emp.brandPortfolio = [];
    if (!Array.isArray(emp.brandCampaigns)) emp.brandCampaigns = [];
    if (!Array.isArray(emp.forbesHistory)) emp.forbesHistory = [];
    if (!emp.commercialValue) emp.commercialValue = computeCommercialValue(state);
    return emp;
  }

  function computeCommercialValue(state) {
    var emp = E().ensureEmpireState(state);
    var pop = num(state.artist.popularity !== undefined ? state.artist.popularity : state.artist.fame, 15);
    var fame = num(state.artist.fame, 10);
    var rep = num(state.artist.reputation, 50);
    var fans = num(state.artist.fans, 0);
    var dealsCount = (emp.brandDeals || []).length;
    var val = Math.round(12000 + pop * 1100 + fame * 1400 + rep * 450 + fans * 1.4 + dealsCount * 9500);
    return val;
  }

  function calcRadioBoostForSong(emp, song) {
    if (!emp || !emp.radio || !Array.isArray(emp.radio.rotations)) return 0;
    var title = (song.title || '').toLowerCase();
    return emp.radio.rotations.reduce(function (sum, r) {
      return sum + ((r.songTitle || '').toLowerCase() === title ? num(r.boost, 0) : 0);
    }, 0);
  }

  function buildWeightedSingleChart(state, chartId) {
    var emp = ensureExtState(state);
    var ST = global.StarzStats;
    var maxPlayerW = ST ? ST.MAX_SONG_WEEKLY_STREAMS : 65000000;
    var maxRivalW = ST ? ST.MAX_RIVAL_WEEKLY_STREAMS : 45000000;
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var items = [];
    releasedSongs(state).forEach(function (s) {
      var streams = ST ? ST.sanitizeInt(s.weeklyStreams, maxPlayerW, 0) : Math.max(0, num(s.weeklyStreams, 0));
      var radio = Math.max(0, calcRadioBoostForSong(emp, s));
      var sales = Math.round(streams * 0.045 + num(s.quality, 60) * 18);
      var viral = Math.round(num(s.tiktokVirality, 0) * 420 + (s.viralBoostWeeks > 0 ? 8500 : 0) + num(state.artist.fame, 10) * 120);
      var score = streams * 0.5 + radio * 0.25 + sales * 0.15 + viral * 0.1;
      if (chartId === 'streaming') score = streams;
      else if (chartId === 'radio') score = radio;
      else if (chartId === 'sales') score = sales;
      else if (chartId === 'viral') score = viral;
      else if (chartId === 'global200') score = score * (0.7 + num(emp.reputation6.internationale, 20) / 100);
      else if (chartId === 'emerging') score = (week - num(s.releaseWeek, week) <= 6) ? score * 1.35 : score * 0.35;
      var age = Math.max(1, week - num(s.releaseWeek, week) + 1);
      var peakVal = s.peakChartPos !== null && s.peakChartPos !== undefined ? Math.max(1, Math.round(num(s.peakChartPos, 0))) : Math.max(1, Math.round(num(s.bestChartRank, 0)));
      items.push({
        id: 'p_' + s.id,
        title: s.title || 'Titre',
        artist: state.artist.stageName || 'Artiste',
        genre: s.genre || state.artist.genre || 'pop',
        coverUrl: s.coverUrl || state.artist.avatarUrl || '',
        score: Math.round(score),
        streams: streams,
        radio: radio,
        sales: sales,
        viral: viral,
        quality: num(s.quality, 60),
        weeks: age,
        isPlayer: true,
        isNew: age <= 1,
        prevRank: Math.max(0, Math.round(num(s.currentChartPos || s.lastChartRank, 0))),
        peak: peakVal,
        history: Array.isArray(s.chartHistory) ? s.chartHistory : [18, 12, 8, 5],
      });
    });

    (state.charts || []).slice(0, 32).forEach(function (c, i) {
      if (!c || c.isPlayer) return;
      var streams = ST ? ST.sanitizeInt(c.weeklyStreams, maxRivalW, Math.max(4000, 115000 - i * 3100)) : Math.max(0, num(c.weeklyStreams, Math.max(4000, 115000 - i * 3100)));
      var radio = Math.round(streams * (0.28 + ((i * 7) % 15) / 40));
      var sales = Math.round(streams * 0.038);
      var viral = Math.round(streams * (0.14 + ((i * 11) % 20) / 50));
      var score = streams * 0.5 + radio * 0.25 + sales * 0.15 + viral * 0.1;
      if (chartId === 'streaming') score = streams;
      else if (chartId === 'radio') score = radio;
      else if (chartId === 'sales') score = sales;
      else if (chartId === 'viral') score = viral;
      else if (chartId === 'global200') score = score * 0.96;
      else if (chartId === 'emerging') score = score * (i % 3 === 0 ? 1.1 : 0.48);
      var prev = num(c.previousRank || c.prevRank, i + 1 + ((i % 4) - 1));
      var woc = clamp(Math.round(num(c.weeksOnChart || c.weeks, (i % 14) + 2)), 1, ST ? ST.MAX_WEEKS_ON_CHART : 260);
      items.push({
        id: 'r_' + i + '_' + (c.title || 't').slice(0, 6),
        title: c.title || 'Titre',
        artist: c.artist || c.artistName || 'Artiste',
        genre: c.genre || 'pop',
        coverUrl: c.coverUrl || '',
        score: Math.round(score),
        streams: streams,
        radio: radio,
        sales: sales,
        viral: viral,
        quality: 74,
        weeks: woc,
        isPlayer: false,
        isNew: (i === 7 && week % 2 === 0),
        prevRank: Math.max(1, prev),
        peak: Math.max(1, Math.min(i + 1, num(c.peak, i + 1))),
        history: [i + 6, i + 4, i + 2, i + 1],
      });
    });

    items.sort(function (a, b) { return b.score - a.score; });
    return items.slice(0, 30).map(function (it, idx) {
      var rank = idx + 1;
      var prev = it.prevRank > 0 ? it.prevRank : rank;
      it.rank = rank;
      it.delta = prev - rank;
      it.peak = it.peak > 0 ? Math.min(it.peak, rank) : rank;
      if (!it.isPlayer) it.history = it.history.slice(-5).concat([rank]);
      return it;
    });
  }

  function buildAlbumChart(state, chartId) {
    var ST = global.StarzStats;
    var maxProj = ST ? ST.MAX_PROJECT_TOTAL_STREAMS : 50000000000;
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var projects = (state.projects || []).filter(function (p) { return p && (p.released || p.status === 'released'); });
    var items = projects.map(function (p) {
      var streams = ST ? ST.sanitizeInt(p.totalStreams, maxProj, ST.sanitizeInt(p.weeklyStreams, maxProj, 0)) : Math.max(0, num(p.totalStreams, num(p.weeklyStreams, 24000)));
      var sales = Math.round(streams * 0.018);
      var age = Math.max(1, week - num(p.releaseWeek, week) + 1);
      return {
        id: 'ap_' + p.id,
        title: p.title || 'Album',
        artist: state.artist.stageName || 'Artiste',
        genre: (p.genre || state.artist.genre || 'pop').toLowerCase(),
        format: p.format || 'Album',
        streams: streams,
        sales: sales,
        score: chartId === 'alb_sales' ? sales : streams,
        weeks: age,
        isPlayer: true,
      };
    });
    var baseAlbums = [
      { title: 'Nébuleuse d’Argent', artist: 'Kaelen', genre: 'rap', streams: 482000, sales: 14200, weeks: 19 },
      { title: 'Velvet Horizon', artist: 'Naya', genre: 'pop', streams: 615000, sales: 21400, weeks: 14 },
      { title: 'Lagos Midnight', artist: 'Solana', genre: 'rnb', streams: 392000, sales: 10800, weeks: 8 },
      { title: 'Chrome Boulevard', artist: 'Darius V', genre: 'rap', streams: 540000, sales: 16900, weeks: 11 },
      { title: 'Synthwave 04', artist: 'Mina Sato', genre: 'pop', streams: 325000, sales: 9800, weeks: 6 },
      { title: 'Satin Noir', artist: 'Noa', genre: 'rnb', streams: 268000, sales: 7400, weeks: 5 },
      { title: 'Polaris', artist: 'Soren K', genre: 'pop', streams: 218000, sales: 6100, weeks: 10 },
    ];
    baseAlbums.forEach(function (a, i) {
      items.push({
        id: 'ab_' + i,
        title: a.title, artist: a.artist, genre: a.genre, format: 'Album',
        streams: a.streams, sales: a.sales, score: chartId === 'alb_sales' ? a.sales : a.streams,
        weeks: a.weeks, isPlayer: false,
      });
    });
    if (chartId === 'alb_pop') items = items.filter(function (x) { return x.genre.indexOf('pop') !== -1; });
    else if (chartId === 'alb_rap') items = items.filter(function (x) { return x.genre.indexOf('rap') !== -1 || x.genre.indexOf('hip') !== -1 || x.genre.indexOf('trap') !== -1; });
    else if (chartId === 'alb_rnb') items = items.filter(function (x) { return x.genre.indexOf('rnb') !== -1 || x.genre.indexOf('soul') !== -1; });
    else if (chartId === 'alb_new') items = items.filter(function (x) { return x.weeks <= 8; });
    items.sort(function (a, b) { return b.score - a.score; });
    return items.map(function (it, i) { it.rank = i + 1; it.delta = (i % 3 === 0 ? 1 : (i % 3 === 1 ? 0 : -1)); return it; });
  }

  function renderSparklineSvg(points, color) {
    var arr = (points && points.length > 1) ? points : [20, 14, 10, 6];
    var max = Math.max.apply(null, arr.concat([10]));
    var w = 260, h = 68;
    var coords = arr.map(function (v, i) {
      var x = (i / (arr.length - 1)) * (w - 16) + 8;
      var y = (v / max) * (h - 18) + 9;
      return Math.round(x) + ',' + Math.round(y);
    }).join(' ');
    return '<svg viewBox="0 0 ' + w + ' ' + h + '" class="achart-spark" aria-label="Historique des positions"><polyline fill="none" stroke="' + (color || '#e11d48') + '" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" points="' + coords + '"/></svg>';
  }

  /* ======================================================================
   * 1. ALLCHARTS — BILLBOARD REFERENCE
   * ====================================================================== */
  function renderAllCharts(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = ensureExtState(state);
    var tab = ui.achTab || 'home'; // home | singles | albums | archive | records
    var sChart = ui.achSingleChart || 'hot100';
    var aChart = ui.achAlbumChart || 'alb200';
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var hot100 = buildWeightedSingleChart(state, sChart);
    var albums = buildAlbumChart(state, aChart);

    // Detail drawer for a selected entry
    if (ui.achDetailItem) {
      var d = ui.achDetailItem;
      return [
        '<div class="app-allcharts">',
        '  <header class="ach-head"><div class="ach-brand">ALLCHARTS<span>HOT 100</span></div><button type="button" class="ach-back-btn" data-action="ach-close-detail">← Retour</button></header>',
        '  <main class="ach-detail">',
        '    <div class="ach-detail-hero">',
        '      <div class="ach-detail-rank mono">#' + (d.rank || 1) + '</div>',
        '      <div><div class="ach-kicker">' + esc((d.genre || 'POP').toUpperCase()) + (d.isPlayer ? ' · TON TITRE' : '') + '</div><h1>' + esc(d.title) + '</h1><p>' + esc(d.artist) + ' · Meilleure position #' + (d.peak || d.rank || 1) + ' · ' + (d.weeks || 1) + ' semaine(s) classée(s)</p></div>',
        '    </div>',
        '    <div class="ach-kpi-grid">',
        '      <div><span>Streams / sem.</span><strong class="mono">' + bridge.formatCompactNumber(d.streams || 0) + '</strong></div>',
        '      <div><span>Diffusions radio</span><strong class="mono">' + bridge.formatCompactNumber(d.radio || 0) + '</strong></div>',
        '      <div><span>Ventes digitales</span><strong class="mono">' + bridge.formatCompactNumber(d.sales || 0) + '</strong></div>',
        '      <div><span>Score viral</span><strong class="mono">' + bridge.formatCompactNumber(d.viral || 0) + '</strong></div>',
        '    </div>',
        '    <section class="ach-box"><h3>Évolution des positions (1 = sommet)</h3>' + renderSparklineSvg(d.history, '#e11d48') + '</section>',
        '    <section class="ach-box"><h3>Pondération officielle</h3><p class="ach-muted">AllCharts calcule chaque rang à partir de : Streams Alltify (50%), Rotations AllRadio (25%), Ventes digitales (15%), Viralité sociale (10%).</p></section>',
        '  </main>',
        '</div>',
      ].join('');
    }

    var body = '';
    if (tab === 'home') {
      var no1 = hot100[0];
      var risers = hot100.slice().sort(function (a, b) { return b.delta - a.delta; }).slice(0, 3);
      var fallers = hot100.slice().sort(function (a, b) { return a.delta - b.delta; }).slice(0, 3);
      var newEntries = hot100.filter(function (x) { return x.isNew; }).slice(0, 3);
      body = [
        no1 ? '<section class="ach-hero-card" data-action="ach-open-detail" data-idx="0" data-chart="' + esc(sChart) + '"><div class="ach-hero-tag">NUMÉRO 1 DE LA SEMAINE · HOT 100</div><div class="ach-hero-row"><span class="ach-hero-num mono">1</span><div><h2>' + esc(no1.title) + '</h2><p>' + esc(no1.artist) + ' · ' + bridge.formatCompactNumber(no1.streams) + ' streams/sem · ' + no1.weeks + ' sem.</p></div></div></section>' : '',
        '<div class="ach-two-col">',
        '  <section class="ach-box"><div class="ach-box-head"><h3>Top 5 Singles</h3><button type="button" data-action="ach-tab" data-tab="singles">Voir tout</button></div>' + hot100.slice(0, 5).map(function (it, i) {
          return '<button type="button" class="ach-mini-row" data-action="ach-open-detail" data-idx="' + i + '" data-chart="' + esc(sChart) + '"><span class="mono ach-rk">' + it.rank + '</span><span class="ach-mt"><strong>' + esc(it.title) + '</strong><small>' + esc(it.artist) + '</small></span><span class="ach-d ' + (it.delta > 0 ? 'up' : (it.delta < 0 ? 'dn' : '')) + ' mono">' + (it.delta > 0 ? '▲' + it.delta : (it.delta < 0 ? '▼' + Math.abs(it.delta) : '–')) + '</span></button>';
        }).join('') + '</section>',
        '  <section class="ach-box"><div class="ach-box-head"><h3>Top 5 Albums</h3><button type="button" data-action="ach-tab" data-tab="albums">Voir tout</button></div>' + albums.slice(0, 5).map(function (a) {
          return '<div class="ach-mini-row"><span class="mono ach-rk">' + a.rank + '</span><span class="ach-mt"><strong>' + esc(a.title) + '</strong><small>' + esc(a.artist) + ' · ' + bridge.formatCompactNumber(a.streams) + '</small></span><span class="ach-d mono">' + (a.delta > 0 ? '▲' : (a.delta < 0 ? '▼' : '–')) + '</span></div>';
        }).join('') + '</section>',
        '</div>',
        '<div class="ach-two-col">',
        '  <section class="ach-box"><h3>Plus fortes progressions</h3>' + risers.map(function (r) { return '<div class="ach-stat-line"><span>' + esc(r.title) + '</span><strong class="up mono">+' + r.delta + '</strong></div>'; }).join('') + '</section>',
        '  <section class="ach-box"><h3>Plus fortes chutes</h3>' + fallers.map(function (r) { return '<div class="ach-stat-line"><span>' + esc(r.title) + '</span><strong class="dn mono">' + r.delta + '</strong></div>'; }).join('') + '</section>',
        '</div>',
        '<section class="ach-box"><h3>Nouvelles entrées & Actualités</h3>' + (newEntries.length ? newEntries.map(function (n) {
          return '<div class="ach-stat-line"><span><strong>NEW</strong> · ' + esc(n.title) + ' (' + esc(n.artist) + ')</span><span class="mono">#' + n.rank + '</span></div>';
        }).join('') : '<p class="ach-muted">Le classement reste dominé par les hits installés. Sors un single ou lance une campagne AllRadio pour créer une nouvelle entrée.</p>') + '</section>',
      ].join('');
    } else if (tab === 'singles') {
      body = [
        '<div class="ach-sub-pills">' + AD().SINGLE_CHARTS.map(function (c) {
          return '<button type="button" class="' + (sChart === c.id ? 'active' : '') + '" data-action="ach-s-chart" data-chart="' + c.id + '">' + esc(c.short) + '</button>';
        }).join('') + '</div>',
        '<div class="ach-chart-banner"><h2>' + esc((AD().SINGLE_CHARTS.find(function (c) { return c.id === sChart; }) || AD().SINGLE_CHARTS[0]).name) + '</h2><p>' + esc((AD().SINGLE_CHARTS.find(function (c) { return c.id === sChart; }) || AD().SINGLE_CHARTS[0]).desc) + '</p></div>',
        '<div class="ach-table">' + hot100.map(function (it, i) {
          return '<button type="button" class="ach-row ' + (it.isPlayer ? 'is-me' : '') + '" data-action="ach-open-detail" data-idx="' + i + '" data-chart="' + esc(sChart) + '"><span class="ach-num mono">' + it.rank + '</span><div class="ach-info"><strong>' + esc(it.title) + (it.isPlayer ? ' ★' : '') + '</strong><span>' + esc(it.artist) + ' · Peak #' + it.peak + ' · ' + it.weeks + ' sem.</span></div><div class="ach-metrics mono"><span class="ach-d ' + (it.delta > 0 ? 'up' : (it.delta < 0 ? 'dn' : '')) + '">' + (it.delta > 0 ? '▲ +' + it.delta : (it.delta < 0 ? '▼ ' + it.delta : '=')) + '</span><small>' + bridge.formatCompactNumber(it.streams) + '</small></div></button>';
        }).join('') + '</div>',
      ].join('');
    } else if (tab === 'albums') {
      body = [
        '<div class="ach-sub-pills">' + AD().ALBUM_CHARTS.map(function (c) {
          return '<button type="button" class="' + (aChart === c.id ? 'active' : '') + '" data-action="ach-a-chart" data-chart="' + c.id + '">' + esc(c.short) + '</button>';
        }).join('') + '</div>',
        '<div class="ach-table">' + (albums.length ? albums.map(function (a) {
          return '<div class="ach-row ' + (a.isPlayer ? 'is-me' : '') + '"><span class="ach-num mono">' + a.rank + '</span><div class="ach-info"><strong>' + esc(a.title) + (a.isPlayer ? ' ★' : '') + '</strong><span>' + esc(a.artist) + ' · ' + esc(a.format) + ' · ' + a.weeks + ' sem.</span></div><div class="ach-metrics mono"><strong>' + bridge.formatCompactNumber(a.score) + '</strong><small>' + (aChart === 'alb_sales' ? 'ventes' : 'streams') + '</small></div></div>';
        }).join('') : '<div class="ach-empty">Aucun album classé dans ce genre pour le moment.</div>') + '</div>',
      ].join('');
    } else if (tab === 'archive') {
      var snaps = emp.chartsExt.snapshots;
      body = [
        '<div class="ach-box"><div class="ach-box-head"><h3>Archives hebdomadaires</h3><button type="button" class="ach-btn-sm" data-action="ach-save-snap">Archiver S' + week + '</button></div>',
        snaps.length ? snaps.map(function (sn) {
          return '<div class="ach-archive-card"><div class="ach-row-between"><strong>Semaine ' + sn.week + '</strong><span class="mono">' + sn.top3.length + ' titres</span></div>' + sn.top3.map(function (t) {
            return '<div class="ach-stat-line"><span>#' + t.rank + ' ' + esc(t.title) + ' — ' + esc(t.artist) + '</span><span class="mono">' + bridge.formatCompactNumber(t.streams) + '</span></div>';
          }).join('') + '</div>';
        }).join('') : '<p class="ach-muted">Aucune archive enregistrée. Clique sur « Archiver S' + week + ' » pour figer le classement actuel.</p>',
        '</div>',
      ].join('');
    } else {
      body = [
        '<div class="ach-box"><h3>Records Historiques AllCharts</h3>',
        '<div class="ach-rec-grid">',
        '  <div class="ach-rec"><span>Plus de semaines #1</span><strong>Naya · 42 sem.</strong></div>',
        '  <div class="ach-rec"><span>Plus longue présence</span><strong>Kaelen · 78 sem.</strong></div>',
        '  <div class="ach-rec"><span>Meilleure 1ère semaine</span><strong>Darius V · 620K</strong></div>',
        '  <div class="ach-rec"><span>Plus forte progression</span><strong>Solana · +34 places</strong></div>',
        '  <div class="ach-rec"><span>Titres classés (toi)</span><strong class="mono">' + hot100.filter(function (x) { return x.isPlayer; }).length + ' titre(s)</strong></div>',
        '  <div class="ach-rec"><span>Albums classés (toi)</span><strong class="mono">' + albums.filter(function (x) { return x.isPlayer; }).length + ' album(s)</strong></div>',
        '</div></div>',
      ].join('');
    }

    return [
      '<div class="app-allcharts">',
      '  <header class="ach-head"><div class="ach-brand">ALLCHARTS<span>HOT 100</span></div><div class="ach-week mono">MAJ S' + week + '</div></header>',
      '  <nav class="ach-tabs">',
      '    <button type="button" class="' + (tab === 'home' ? 'active' : '') + '" data-action="ach-tab" data-tab="home">Accueil</button>',
      '    <button type="button" class="' + (tab === 'singles' ? 'active' : '') + '" data-action="ach-tab" data-tab="singles">Singles</button>',
      '    <button type="button" class="' + (tab === 'albums' ? 'active' : '') + '" data-action="ach-tab" data-tab="albums">Albums</button>',
      '    <button type="button" class="' + (tab === 'archive' ? 'active' : '') + '" data-action="ach-tab" data-tab="archive">Archives</button>',
      '    <button type="button" class="' + (tab === 'records' ? 'active' : '') + '" data-action="ach-tab" data-tab="records">Records</button>',
      '  </nav>',
      '  <main class="ach-main">' + (global.StarzDramaUI ? global.StarzDramaUI.renderAppBannerHtml(state, esc, 'allcharts') : '') + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 2. ALLDEALS — PROFESSIONAL B2B NEGOTIATION ROOM
   * ====================================================================== */
  function renderAllDeals(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = ensureExtState(state);
    var tab = ui.adealTab || 'dashboard'; // dashboard | market | neg | contracts | history
    var pending = emp.dealOffers.filter(function (o) { return o.status === 'pending' || o.status === 'negotiating'; });
    var signed = emp.brandDeals.concat(emp.contracts);
    var totalContractVal = emp.brandDeals.reduce(function (s, b) { return s + num(b.amount, 0); }, 0) + emp.contracts.reduce(function (s, c) { return s + num(c.advance, 0); }, 0);
    var body = '';

    if (ui.adealNegId) {
      var off = emp.dealOffers.find(function (o) { return o.id === ui.adealNegId; });
      if (off) {
        return [
          '<div class="app-alldeals">',
          '  <header class="adl-head"><div><div class="adl-kicker">SALLE DE NÉGOCIATION</div><h1>' + esc(off.partner) + '</h1></div><button type="button" class="adl-btn-sec" data-action="adl-close-neg">Fermer</button></header>',
          '  <main class="adl-main">',
          '    <div class="adl-card"><h3>' + esc(off.title) + '</h3><p class="adl-muted">' + esc(off.obligations || '') + '</p><div class="adl-kpis-inline"><span>Statut : <strong>' + esc(off.status) + '</strong></span><span>Offre actuelle : <strong class="mono adl-green">' + bridge.formatCurrency(off.amount) + '</strong></span><span>Durée : <strong>' + num(off.durationWeeks, 8) + ' sem.</strong></span></div></div>',
          '    <form id="adl-counter-form" class="adl-card adl-form" data-id="' + esc(off.id) + '">',
          '      <h3>Faire une contre-proposition</h3>',
          '      <label>Montant demandé (€)<input name="amount" type="number" min="1000" step="500" class="adl-inp mono" value="' + Math.round(num(off.amount, 10000) * 1.15) + '" /></label>',
          '      <label>Part de revenus (%)<input name="revSharePct" type="number" min="0" max="45" class="adl-inp mono" value="' + num(off.revSharePct, 15) + '" /></label>',
          '      <label>Durée (semaines)<input name="durationWeeks" type="number" min="2" max="52" class="adl-inp mono" value="' + num(off.durationWeeks, 8) + '" /></label>',
          '      <label>Conditions particulières<input name="terms" class="adl-inp" placeholder="Ex : Exclusivité limitée France, versement 50% signature" /></label>',
          '      <div class="adl-btns"><button type="submit" class="adl-btn-pri">Envoyer contre-offre</button><button type="button" class="adl-btn-ok" data-action="adl-decide" data-id="' + esc(off.id) + '" data-dec="accept">Accepter en l’état</button><button type="button" class="adl-btn-ref" data-action="adl-decide" data-id="' + esc(off.id) + '" data-dec="refuse">Refuser</button></div>',
          '    </form>',
          (Array.isArray(off.rounds) && off.rounds.length ? '<div class="adl-card"><h3>Historique des échanges</h3>' + off.rounds.map(function (r) {
            return '<div class="adl-hist-row"><span><strong>' + esc(r.by) + '</strong> — ' + esc(r.note) + '</span><span class="mono">' + bridge.formatCurrency(r.amount) + '</span></div>';
          }).join('') + '</div>' : ''),
          '  </main>',
          '</div>',
        ].join('');
      }
    }

    if (tab === 'market') {
      body = '<div class="adl-grid">' + AD().DEAL_MARKETPLACE.map(function (m) {
        return '<article class="adl-card"><div class="adl-row"><div><span class="adl-tag">' + esc(m.kind.toUpperCase()) + '</span><h3>' + esc(m.partner) + '</h3></div><strong class="mono adl-green">' + bridge.formatCurrency(m.baseAmount) + '</strong></div><div class="adl-title">' + esc(m.title) + '</div><p class="adl-muted">' + esc(m.obligations) + '</p><div class="adl-meta mono">Durée ' + m.durationWeeks + ' sem. · Part ' + m.revSharePct + '%</div><button type="button" class="adl-btn-pri" data-action="adl-start-mkt" data-id="' + esc(m.id) + '">Ouvrir une négociation</button></article>';
      }).join('') + '</div>';
    } else if (tab === 'neg') {
      body = pending.length ? pending.map(function (o) {
        return '<article class="adl-card"><div class="adl-row"><div><span class="adl-tag">' + esc(o.status === 'negotiating' ? 'EN NÉGOCIATION' : 'PROPOSITION REÇUE') + '</span><h3>' + esc(o.partner) + '</h3></div><strong class="mono adl-green">' + bridge.formatCurrency(o.amount) + '</strong></div><div class="adl-title">' + esc(o.title) + '</div><p class="adl-muted">' + esc(o.obligations || '') + '</p><div class="adl-btns"><button type="button" class="adl-btn-pri" data-action="adl-open-neg" data-id="' + esc(o.id) + '">Négocier</button><button type="button" class="adl-btn-ok" data-action="adl-decide" data-id="' + esc(o.id) + '" data-dec="accept">Signer</button><button type="button" class="adl-btn-ref" data-action="adl-decide" data-id="' + esc(o.id) + '" data-dec="refuse">Refuser</button></div></article>';
      }).join('') : '<div class="adl-empty">Aucune négociation en cours. Parcours le Marché pour démarrer un accord.</div>';
    } else if (tab === 'contracts') {
      body = signed.length ? signed.map(function (c) {
        var val = num(c.amount, num(c.advance, 0));
        return '<article class="adl-card"><div class="adl-row"><div><span class="adl-tag ok">' + esc((c.status || 'ACTIF').toUpperCase()) + '</span><h3>' + esc(c.partner) + '</h3></div><strong class="mono adl-green">' + bridge.formatCurrency(val) + '</strong></div><div class="adl-title">' + esc(c.title || 'Accord cadre') + '</div><div class="adl-meta mono">' + (c.startWeek ? ('S' + c.startWeek + ' → S' + c.endWeek) : ('Durée ' + (c.durationYears || 2) + ' ans')) + ' · ' + esc(c.masterOwner || c.obligations || '') + '</div></article>';
      }).join('') : '<div class="adl-empty">Aucun contrat signé pour le moment.</div>';
    } else if (tab === 'history') {
      var ledger = emp.dealsExt.ledger;
      body = '<div class="adl-card"><h3>Registre des transactions commerciales</h3>' + (ledger.length ? ledger.map(function (l) {
        return '<div class="adl-hist-row"><span><strong>' + esc(l.partner) + '</strong> · ' + esc(l.label) + ' (S' + l.week + ')</span><strong class="mono adl-green">' + bridge.formatCurrency(l.amount) + '</strong></div>';
      }).join('') : '<p class="adl-muted">Les signatures et avenants apparaîtront automatiquement ici.</p>') + '</div>';
    } else {
      body = [
        '<div class="adl-kpis">',
        '  <div><span>Contrats actifs</span><strong class="mono">' + signed.length + '</strong></div>',
        '  <div><span>Négociations</span><strong class="mono">' + pending.length + '</strong></div>',
        '  <div><span>Volume signé</span><strong class="mono adl-green">' + bridge.formatCompactNumber(totalContractVal) + ' €</strong></div>',
        '</div>',
        pending.length ? '<div class="adl-alert"><strong>Action requise :</strong> ' + pending.length + ' offre(s) attendent une décision ou contre-proposition.</div>' : '',
        '<div class="adl-card"><div class="adl-row"><h3>Propositions prioritaires</h3><button type="button" class="adl-link" data-action="adl-tab" data-tab="market">Explorer marché →</button></div>' + (pending.slice(0, 3).map(function (o) {
          return '<div class="adl-hist-row"><span><strong>' + esc(o.partner) + '</strong> — ' + esc(o.title) + '</span><button type="button" class="adl-btn-sm" data-action="adl-open-neg" data-id="' + esc(o.id) + '">' + bridge.formatCurrency(o.amount) + '</button></div>';
        }).join('') || '<p class="adl-muted">Aucune offre en attente.</p>') + '</div>',
      ].join('');
    }

    return [
      '<div class="app-alldeals">',
      '  <header class="adl-head"><div><div class="adl-kicker">B2B DEAL & CONTRACT DESK</div><h1>AllDeals</h1></div><span class="mono adl-cash">' + bridge.formatCurrency(state.artist.cash || 0) + '</span></header>',
      '  <nav class="adl-tabs">',
      '    <button type="button" class="' + (tab === 'dashboard' ? 'active' : '') + '" data-action="adl-tab" data-tab="dashboard">Bureau</button>',
      '    <button type="button" class="' + (tab === 'market' ? 'active' : '') + '" data-action="adl-tab" data-tab="market">Marché</button>',
      '    <button type="button" class="' + (tab === 'neg' ? 'active' : '') + '" data-action="adl-tab" data-tab="neg">Négoc. (' + pending.length + ')</button>',
      '    <button type="button" class="' + (tab === 'contracts' ? 'active' : '') + '" data-action="adl-tab" data-tab="contracts">Contrats</button>',
      '    <button type="button" class="' + (tab === 'history' ? 'active' : '') + '" data-action="adl-tab" data-tab="history">Registre</button>',
      '  </nav>',
      '  <main class="adl-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 3. ALLRADIO — BROADCAST RADIO PLATFORM
   * ====================================================================== */
  function computeRadioChance(state, station, song) {
    if (!song) return 0;
    var pop = num(state.artist.popularity !== undefined ? state.artist.popularity : state.artist.fame, 15);
    var q = num(song.quality, 55);
    var genreFit = ((song.genre || '').toLowerCase().indexOf(station.genre.toLowerCase().slice(0, 3)) !== -1) ? 18 : 0;
    var rep = num(state.artist.reputation, 50) * 0.2;
    return clamp(Math.round(28 + q * 0.35 + pop * 0.32 + genreFit + rep - station.minPop * 0.55), 12, 96);
  }

  function renderAllRadio(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = ensureExtState(state);
    var tab = ui.aradTab || 'home'; // home | stations | pitch | stats | schedule
    var songs = releasedSongs(state);
    var genreF = ui.aradGenre || 'Tous';
    var selSongId = ui.aradSongId || (songs[0] ? songs[0].id : '');
    var selSong = songs.find(function (s) { return s.id === selSongId; }) || songs[0] || null;
    var stations = AD().RADIO_STATIONS_V2.filter(function (s) { return genreF === 'Tous' || s.genre === genreF; });
    var body = '';

    if (tab === 'stations') {
      body = [
        '<div class="arad-filters">' + ['Tous', 'Pop', 'Rap', 'R&B', 'Afrobeats', 'Dance', 'Rock', 'Jazz'].map(function (g) {
          return '<button type="button" class="' + (genreF === g ? 'active' : '') + '" data-action="arad-genre" data-g="' + g + '">' + g + '</button>';
        }).join('') + '</div>',
        '<div class="arad-grid">' + stations.map(function (st) {
          var chance = computeRadioChance(state, st, selSong);
          return '<article class="arad-card" style="border-top:3px solid ' + st.color + '"><div class="arad-top"><span class="arad-badge" style="background:' + st.color + '">' + esc(st.code) + '</span><div class="arad-tmeta"><strong class="mono">' + esc(st.freq) + ' FM</strong><span>' + esc(st.city) + ', ' + esc(st.country) + '</span></div><span class="arad-pop mono">#' + st.rank + '</span></div><h3>' + esc(st.name) + '</h3><p>' + esc(st.editorial) + '</p><div class="arad-specs mono"><span>' + bridge.formatCompactNumber(st.reach) + ' auditeurs</span><span>' + esc(st.genre) + '</span><span>' + esc(st.type) + '</span></div><div class="arad-sched">' + esc(st.schedule) + '</div><div class="arad-row-foot"><span class="mono">Acceptation : <strong>' + chance + '%</strong></span><button type="button" class="arad-btn" data-action="arad-pitch-v2" data-station="' + esc(st.id) + '">Proposer (' + bridge.formatCurrency(st.fee) + ')</button></div></article>';
        }).join('') + '</div>',
      ].join('');
    } else if (tab === 'stats') {
      body = '<div class="arad-list">' + (songs.length ? songs.map(function (s) {
        var rots = emp.radio.rotations.filter(function (r) { return r.songTitle === s.title; });
        var spins = rots.reduce(function (sum, r) { return sum + num(r.spins, 0); }, 0);
        var airplay = rots.reduce(function (sum, r) { return sum + num(r.boost, 0); }, 0);
        return '<div class="arad-stat-card"><div class="arad-row-foot"><strong>' + esc(s.title) + '</strong><span class="mono">' + rots.length + ' station(s)</span></div><div class="arad-kpis-3 mono"><div><small>Spins</small><strong>' + spins + '</strong></div><div><small>Audience</small><strong>' + bridge.formatCompactNumber(airplay) + '</strong></div><div><small>Impact Charts</small><strong>' + (airplay > 0 ? 'Actif' : '–') + '</strong></div></div></div>';
      }).join('') : '<div class="arad-empty">Publie un morceau sur Alltify pour suivre ses statistiques radio.</div>') + '</div>';
    } else if (tab === 'schedule') {
      body = '<div class="arad-list">' + (emp.radio.rotations.length ? emp.radio.rotations.map(function (r) {
        return '<div class="arad-sched-row"><div><strong>' + esc(r.songTitle) + '</strong><span>' + esc(r.stationName) + ' · S' + r.week + '</span></div><div class="mono arad-right"><strong>' + r.spins + ' diff.</strong><small>+' + bridge.formatCompactNumber(r.boost) + ' aud.</small></div></div>';
      }).join('') : '<div class="arad-empty">Aucune rotation programmée actuellement.</div>') + '</div>';
    } else {
      var radioChart = buildWeightedSingleChart(state, 'radio').slice(0, 6);
      body = [
        '<div class="arad-banner"><div><span class="arad-live">● ON AIR GLOBAL</span><h2>' + bridge.formatCompactNumber(emp.radio.totalAirplay || 0) + ' écoutes radio cumulées</h2><p>' + emp.radio.rotations.length + ' rotation(s) active(s) reliée(s) à AllCharts Radio Songs</p></div></div>',
        '<section class="arad-box"><h3>Stations Populaires</h3><div class="arad-grid-sm">' + AD().RADIO_STATIONS_V2.slice(0, 4).map(function (st) {
          return '<button type="button" class="arad-tile" data-action="arad-tab" data-tab="stations" style="border-left:4px solid ' + st.color + '"><strong>' + esc(st.name) + '</strong><span class="mono">' + esc(st.freq) + ' · ' + esc(st.country) + '</span></button>';
        }).join('') + '</div></section>',
        '<section class="arad-box"><h3>Top Radio Songs (AllCharts)</h3>' + radioChart.map(function (r) {
          return '<div class="arad-sched-row"><span><strong class="mono">#' + r.rank + '</strong> ' + esc(r.title) + ' — ' + esc(r.artist) + '</span><span class="mono">' + bridge.formatCompactNumber(r.radio) + '</span></div>';
        }).join('') + '</section>',
      ].join('');
    }

    return [
      '<div class="app-allradio">',
      '  <header class="arad-head"><div><div class="arad-live">● BROADCAST NETWORK</div><h1>AllRadio</h1></div><select id="arad-song-sel" class="arad-sel">' + (songs.length ? songs.map(function (s) { return '<option value="' + esc(s.id) + '" ' + (selSong && selSong.id === s.id ? 'selected' : '') + '>' + esc(s.title) + '</option>'; }).join('') : '<option value="">Aucun titre sorti</option>') + '</select></header>',
      '  <nav class="arad-tabs">',
      '    <button type="button" class="' + (tab === 'home' ? 'active' : '') + '" data-action="arad-tab" data-tab="home">Accueil</button>',
      '    <button type="button" class="' + (tab === 'stations' ? 'active' : '') + '" data-action="arad-tab" data-tab="stations">Stations (12)</button>',
      '    <button type="button" class="' + (tab === 'stats' ? 'active' : '') + '" data-action="arad-tab" data-tab="stats">Stats</button>',
      '    <button type="button" class="' + (tab === 'schedule' ? 'active' : '') + '" data-action="arad-tab" data-tab="schedule">Rotations</button>',
      '  </nav>',
      '  <main class="arad-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 4. ALLAWARDS — OFFICIAL CEREMONIES PLATFORM
   * ====================================================================== */
  function renderAllAwards(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = ensureExtState(state);
    var tab = ui.aawdTab || 'home'; // home | ceremonies | vote | palmares | archives
    var body = '';

    if (tab === 'vote') {
      var voteCer = AD().AWARD_CEREMONIES_V2.filter(function (c) { return c.publicVote; });
      body = voteCer.map(function (c) {
        return '<article class="aawd-card"><div class="aawd-card-head"><span>VOTE PUBLIC OUVERT</span><span class="mono gold">' + esc(c.date) + '</span></div><h3>' + esc(c.name) + '</h3>' + c.categories.map(function (cat) {
          var key = c.id + ':' + cat.id;
          var voted = emp.awardsExt.votes[key] || '';
          var nominees = [state.artist.stageName || 'Moi', 'Naya', 'Kaelen', 'Solana'];
          return '<div class="aawd-vote-block"><strong>' + esc(cat.name) + '</strong><div class="aawd-nom-grid">' + nominees.map(function (n) {
            return '<button type="button" class="aawd-nom ' + (voted === n ? 'voted' : '') + '" data-action="aawd-vote" data-key="' + esc(key) + '" data-nom="' + esc(n) + '">' + esc(n) + (voted === n ? ' ✓' : '') + '</button>';
          }).join('') + '</div></div>';
        }).join('') + '</article>';
      }).join('');
    } else if (tab === 'palmares') {
      body = '<div class="aawd-summary"><strong class="mono">' + emp.awardsExt.wins.length + '</strong><span>victoire(s)</span><strong class="mono">' + emp.awardsExt.nominations.length + '</strong><span>nomination(s)</span></div>' + (emp.awardsExt.wins.length ? emp.awardsExt.wins.map(function (w) {
        return '<div class="aawd-win"><span class="aawd-trophy">♛</span><div><strong>' + esc(w.category) + '</strong><span>' + esc(w.ceremony) + ' · « ' + esc(w.work) + ' » · S' + w.week + '</span></div></div>';
      }).join('') : '<div class="aawd-empty">Aucun trophée remporté pour le moment. Lance une cérémonie pour découvrir les résultats !</div>');
    } else if (tab === 'archives') {
      body = emp.awardsExt.history.length ? emp.awardsExt.history.map(function (h) {
        return '<article class="aawd-card"><h3>' + esc(h.ceremony) + ' · S' + h.week + ' (' + esc(h.city) + ')</h3>' + h.results.map(function (r) {
          return '<div class="aawd-res-row"><span>' + esc(r.category) + '</span><strong class="' + (r.won ? 'gold' : '') + '">' + esc(r.winner) + '</strong></div>';
        }).join('') + '</article>';
      }).join('') : '<div class="aawd-empty">Aucune édition archivée.</div>';
    } else {
      body = (tab === 'home' ? '<div class="aawd-hero"><span>SAISON OFFICIELLE DES CÉRÉMONIES</span><h2>6 Galas Internationaux · 12 Catégories</h2><p>Nominations calculées à partir des vraies ventes, streams Alltify, classements AllCharts et présence scénique.</p></div>' : '') + AD().AWARD_CEREMONIES_V2.map(function (c) {
        return '<article class="aawd-card" style="border-color:' + c.accent + '55"><div class="aawd-card-head"><span style="color:' + c.accent + '">' + esc(c.shortName) + ' · ' + esc(c.city) + '</span><span class="mono gold">' + esc(c.date) + ' · Prestige ' + c.prestige + '</span></div><h3>' + esc(c.name) + '</h3><p>' + esc(c.desc) + '</p><div class="aawd-cats">' + c.categories.map(function (cat) { return '<span>' + esc(cat.name) + '</span>'; }).join('') + '</div><button type="button" class="aawd-btn" data-action="aawd-run-v2" data-id="' + esc(c.id) + '">Lancer la cérémonie & Résultats</button></article>';
      }).join('');
    }

    return [
      '<div class="app-allawards">',
      '  <header class="aawd-head"><div class="aawd-crest">♛ ALLAWARDS</div><div class="mono gold">' + emp.awardsExt.wins.length + ' Trophées</div></header>',
      '  <nav class="aawd-tabs">',
      '    <button type="button" class="' + (tab === 'home' ? 'active' : '') + '" data-action="aawd-tab" data-tab="home">Accueil</button>',
      '    <button type="button" class="' + (tab === 'vote' ? 'active' : '') + '" data-action="aawd-tab" data-tab="vote">Votes</button>',
      '    <button type="button" class="' + (tab === 'palmares' ? 'active' : '') + '" data-action="aawd-tab" data-tab="palmares">Palmarès</button>',
      '    <button type="button" class="' + (tab === 'archives' ? 'active' : '') + '" data-action="aawd-tab" data-tab="archives">Archives</button>',
      '  </nav>',
      '  <main class="aawd-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 5. ALLINDUSTRY — LINKEDIN PROFESSIONAL NETWORK
   * ====================================================================== */
  function renderAllIndustry(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = ensureExtState(state);
    var tab = ui.aindTab || 'feed'; // feed | network | companies | jobs | messages
    var body = '';

    if (ui.aindProfileId) {
      var pro = AD().INDUSTRY_PROS_V2.find(function (p) { return p.id === ui.aindProfileId; });
      if (pro) {
        var isConn = emp.industryNet.connectedIds.indexOf(pro.id) !== -1;
        return [
          '<div class="app-allindustry">',
          '  <header class="aind-head"><button type="button" class="aind-back" data-action="aind-close-pro">← Retour</button><span class="aind-logo">in<span>AllIndustry</span></span></header>',
          '  <main class="aind-main"><article class="aind-card"><div class="aind-banner"></div><div class="aind-pro-top"><div class="aind-avatar lg">' + esc(pro.name.slice(0, 2)) + '</div><div class="aind-pro-meta"><h2>' + esc(pro.name) + (pro.verified ? ' ✓' : '') + '</h2><span>' + esc(pro.role) + ' · ' + esc(pro.company) + '</span><small>' + esc(pro.city) + ' · ' + esc(pro.exp) + '</small></div></div><p>' + esc(pro.bio) + '</p><div class="aind-skills">' + pro.skills.map(function (s) { return '<span>' + esc(s) + '</span>'; }).join('') + '</div><div class="aind-actions"><button type="button" class="aind-btn ' + (isConn ? 'connected' : '') + '" data-action="aind-connect" data-id="' + esc(pro.id) + '">' + (isConn ? 'Connecté' : '+ Se connecter') + '</button><button type="button" class="aind-btn-out" data-action="aind-tab-msg" data-id="' + esc(pro.id) + '">Envoyer un message</button></div></article><article class="aind-card"><h3>Projets notables</h3>' + pro.projects.map(function (pj) { return '<div class="aind-list-line">• ' + esc(pj) + '</div>'; }).join('') + '</article></main>',
          '</div>',
        ].join('');
      }
    }

    if (tab === 'network') {
      body = AD().INDUSTRY_PROS_V2.map(function (p) {
        var conn = emp.industryNet.connectedIds.indexOf(p.id) !== -1;
        return '<article class="aind-card"><div class="aind-pro-top"><div class="aind-avatar">' + esc(p.name.slice(0, 2)) + '</div><button type="button" class="aind-pro-link" data-action="aind-open-pro" data-id="' + esc(p.id) + '"><strong>' + esc(p.name) + (p.verified ? ' ✓' : '') + '</strong><span>' + esc(p.role) + ' · ' + esc(p.company) + ' (' + esc(p.city) + ')</span></button></div><p>' + esc(p.bio) + '</p><button type="button" class="aind-btn ' + (conn ? 'connected' : '') + '" data-action="aind-connect" data-id="' + esc(p.id) + '">' + (conn ? 'Connecté' : '+ Se connecter') + '</button></article>';
      }).join('');
    } else if (tab === 'companies') {
      body = AD().INDUSTRY_COMPANIES.map(function (c) {
        var fol = emp.industryNet.followedCompanies.indexOf(c.id) !== -1;
        return '<article class="aind-card"><div class="aind-row"><div><h3>' + esc(c.name) + (c.verified ? ' ✓' : '') + '</h3><span class="aind-sub">' + esc(c.type) + ' · ' + esc(c.city) + ' · ' + c.employees + ' employés</span></div><strong class="mono">' + bridge.formatCompactNumber(c.valuation) + ' €</strong></div><p>' + esc(c.desc) + '</p><div class="aind-skills">' + c.openRoles.map(function (r) { return '<span>' + esc(r) + '</span>'; }).join('') + '</div><button type="button" class="aind-btn ' + (fol ? 'connected' : '') + '" data-action="aind-follow-cmp" data-id="' + esc(c.id) + '">' + (fol ? 'Suivi ✓' : '+ Suivre l’entreprise') + '</button></article>';
      }).join('');
    } else if (tab === 'jobs') {
      body = AD().INDUSTRY_JOBS.map(function (j) {
        return '<article class="aind-card"><div class="aind-row"><div><span class="aind-job-type">' + esc(j.type.toUpperCase()) + '</span><h3>' + esc(j.title) + '</h3><span class="aind-sub">' + esc(j.company) + ' · ' + esc(j.location) + '</span></div><strong class="mono">' + bridge.formatCurrency(j.budget) + '</strong></div><p>' + esc(j.desc) + '</p><button type="button" class="aind-btn" data-action="aind-to-deals" data-id="' + esc(j.id) + '">Transférer vers AllDeals →</button></article>';
      }).join('');
    } else if (tab === 'messages') {
      body = '<form id="aind-dm-form" class="aind-compose"><input name="text" class="aind-inp" placeholder="Écrire un message professionnel à Laurent Vassal…" required /><button type="submit" class="aind-btn">Envoyer</button></form>' + emp.industryNet.dms.map(function (m) {
        return '<article class="aind-card"><div class="aind-post-head"><strong>' + esc(m.from) + '</strong><span>Semaine ' + m.week + '</span></div><p>' + esc(m.text) + '</p></article>';
      }).join('');
    } else {
      body = '<form id="aind-post-form" class="aind-compose"><input name="text" class="aind-inp" placeholder="Partager une signature, sortie ou recherche de collab…" required /><button type="submit" class="aind-btn">Publier</button></form>' + emp.industryNet.posts.map(function (p) {
        var cmList = emp.industryNet.comments[p.id] || [];
        return '<article class="aind-card"><div class="aind-post-head"><strong>' + esc(p.author) + '</strong><span>' + esc(p.role) + ' · S' + (p.week || 1) + '</span></div><p>' + esc(p.text) + '</p><div class="aind-post-foot"><button type="button" class="aind-like" data-action="aind-like" data-id="' + esc(p.id) + '">👍 Recommander (' + num(p.likes, 0) + ')</button><span class="aind-sub">' + cmList.length + ' commentaire(s)</span></div></article>';
      }).join('');
    }

    return [
      '<div class="app-allindustry">',
      '  <header class="aind-head"><div class="aind-logo">in<span>AllIndustry</span></div><span class="mono aind-conn">' + emp.industryNet.connectedIds.length + ' relations</span></header>',
      '  <nav class="aind-tabs">',
      '    <button type="button" class="' + (tab === 'feed' ? 'active' : '') + '" data-action="aind-tab" data-tab="feed">Fil</button>',
      '    <button type="button" class="' + (tab === 'network' ? 'active' : '') + '" data-action="aind-tab" data-tab="network">Réseau</button>',
      '    <button type="button" class="' + (tab === 'companies' ? 'active' : '') + '" data-action="aind-tab" data-tab="companies">Labels</button>',
      '    <button type="button" class="' + (tab === 'jobs' ? 'active' : '') + '" data-action="aind-tab" data-tab="jobs">Offres</button>',
      '    <button type="button" class="' + (tab === 'messages' ? 'active' : '') + '" data-action="aind-tab" data-tab="messages">Inbox</button>',
      '  </nav>',
      '  <main class="aind-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  function render(appId, bridge, state, ui) {
    if (appId === 'allcharts') return renderAllCharts(bridge, state, ui);
    if (appId === 'alldeals') return renderAllDeals(bridge, state, ui);
    if (appId === 'allradio') return renderAllRadio(bridge, state, ui);
    if (appId === 'allawards') return renderAllAwards(bridge, state, ui);
    if (appId === 'allindustry') return renderAllIndustry(bridge, state, ui);
    return null;
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action) return false;
    var emp = ensureExtState(state);
    var week = Math.max(1, num(state.artist.weeksActive, 1));

    // AllCharts
    if (action === 'ach-tab') { ui.achTab = target.getAttribute('data-tab') || 'home'; ui.achDetailItem = null; bridge.renderApp(); return true; }
    if (action === 'ach-s-chart') { ui.achSingleChart = target.getAttribute('data-chart') || 'hot100'; bridge.renderApp(); return true; }
    if (action === 'ach-a-chart') { ui.achAlbumChart = target.getAttribute('data-chart') || 'alb200'; bridge.renderApp(); return true; }
    if (action === 'ach-open-detail') {
      var list = buildWeightedSingleChart(state, target.getAttribute('data-chart') || 'hot100');
      ui.achDetailItem = list[num(target.getAttribute('data-idx'), 0)] || null;
      bridge.renderApp();
      return true;
    }
    if (action === 'ach-close-detail') { ui.achDetailItem = null; bridge.renderApp(); return true; }
    if (action === 'ach-save-snap') {
      var top = buildWeightedSingleChart(state, 'hot100').slice(0, 3);
      emp.chartsExt.snapshots.unshift({ week: week, top3: top.map(function (t) { return { rank: t.rank, title: t.title, artist: t.artist, streams: t.streams }; }) });
      bridge.showToast('Classement semaine ' + week + ' archivé.', 'ok');
      bridge.commit(false);
      return true;
    }

    // AllDeals
    if (action === 'adl-tab') { ui.adealTab = target.getAttribute('data-tab') || 'dashboard'; ui.adealNegId = null; bridge.renderApp(); return true; }
    if (action === 'adl-open-neg') { ui.adealNegId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'adl-close-neg') { ui.adealNegId = null; bridge.renderApp(); return true; }
    if (action === 'adl-start-mkt') {
      var mk = AD().DEAL_MARKETPLACE.find(function (m) { return m.id === target.getAttribute('data-id'); });
      if (mk) {
        var newOff = {
          id: uid('deal'),
          kind: mk.kind,
          partner: mk.partner,
          title: mk.title,
          amount: mk.baseAmount,
          revSharePct: mk.revSharePct,
          durationWeeks: mk.durationWeeks,
          obligations: mk.obligations,
          status: 'negotiating',
          rounds: [{ by: mk.partner, amount: mk.baseAmount, note: 'Offre initiale marché' }],
          week: week,
        };
        emp.dealOffers.unshift(newOff);
        ui.adealNegId = newOff.id;
        bridge.showToast('Négociation ouverte avec ' + mk.partner + '.', 'ok');
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'adl-decide') {
      var offId = target.getAttribute('data-id');
      var dec = target.getAttribute('data-dec');
      var off = emp.dealOffers.find(function (o) { return o.id === offId; });
      if (off && (off.status === 'pending' || off.status === 'negotiating')) {
        off.status = 'pending';
        var res = E().respondDealOffer(state, offId, dec, bridge);
        if (res.ok && dec === 'accept') {
          emp.dealsExt.ledger.unshift({ id: uid('ldg'), partner: off.partner, label: off.title, amount: off.amount, week: week });
          emp.brandPortfolio.unshift({ id: uid('bp'), name: off.partner, value: off.amount, week: week });
        }
        ui.adealNegId = null;
        bridge.showToast(res.message, res.ok ? 'ok' : 'warn');
        bridge.commit(false);
      }
      return true;
    }

    // AllRadio
    if (action === 'arad-tab') { ui.aradTab = target.getAttribute('data-tab') || 'home'; bridge.renderApp(); return true; }
    if (action === 'arad-genre') { ui.aradGenre = target.getAttribute('data-g') || 'Tous'; bridge.renderApp(); return true; }
    if (action === 'arad-pitch-v2') {
      var st = AD().RADIO_STATIONS_V2.find(function (x) { return x.id === target.getAttribute('data-station'); });
      var songs = releasedSongs(state);
      var song = songs.find(function (s) { return s.id === ui.aradSongId; }) || songs[0];
      if (!st || !song) { bridge.showToast('Publie d’abord un titre sur Alltify.', 'warn'); return true; }
      if (num(state.artist.cash, 0) < st.fee) { bridge.showToast(st.fee + ' € requis pour la campagne.', 'warn'); return true; }
      state.artist.cash = Math.max(0, num(state.artist.cash, 0) - st.fee);
      state.artist.totalExpenses = num(state.artist.totalExpenses, 0) + st.fee;
      var chance = computeRadioChance(state, st, song);
      var accepted = chance >= 40 || (num(state.artist.dayOffset, 0) % 2 === 0);
      if (accepted) {
        var boost = Math.round(st.reach * 0.0024 * (num(song.quality, 60) / 70));
        song.weeklyStreams = num(song.weeklyStreams, 0) + boost;
        song.totalStreams = num(song.totalStreams, 0) + boost;
        state.artist.totalStreams = num(state.artist.totalStreams, 0) + boost;
        emp.radio.rotations.unshift({ id: uid('rot'), stationId: st.id, stationName: st.name, songTitle: song.title, spins: Math.round(18 + chance / 4), boost: boost, week: week });
        emp.radio.totalAirplay += boost;
        E().adjustReputation6(state, { mediatique: 2, commerciale: 1 });
        bridge.showToast('Accepté sur ' + st.name + ' ! +' + bridge.formatCompactNumber(boost) + ' auditeurs.', 'ok');
      } else {
        bridge.showToast(st.name + ' décline cette semaine (probabilité ' + chance + '%).', 'warn');
      }
      bridge.commit(false);
      return true;
    }

    // AllAwards
    if (action === 'aawd-tab') { ui.aawdTab = target.getAttribute('data-tab') || 'home'; bridge.renderApp(); return true; }
    if (action === 'aawd-vote') {
      emp.awardsExt.votes[target.getAttribute('data-key')] = target.getAttribute('data-nom');
      bridge.showToast('Vote enregistré !', 'ok');
      bridge.commit(false);
      return true;
    }
    if (action === 'aawd-run-v2') {
      var cer = AD().AWARD_CEREMONIES_V2.find(function (c) { return c.id === target.getAttribute('data-id'); });
      if (cer) {
        var topS = releasedSongs(state).sort(function (a, b) { return num(b.totalStreams, 0) - num(a.totalStreams, 0); })[0];
        var pScore = num(state.artist.fame, 10) * 0.5 + num(state.artist.reputation, 50) * 0.45 + (topS ? num(topS.quality, 55) * 0.42 : 0);
        var results = [];
        var winCount = 0;
        cer.categories.forEach(function (cat, i) {
          var vBonus = emp.awardsExt.votes[cer.id + ':' + cat.id] === (state.artist.stageName || 'Moi') ? 10 : 0;
          var won = (pScore + vBonus) >= (62 + i * 7);
          if (won) {
            winCount += 1;
            emp.awardsExt.wins.unshift({ id: uid('win'), ceremony: cer.name, category: cat.name, week: week, work: topS ? topS.title : (state.artist.stageName || 'Artiste') });
            E().pushTimeline(state, 'award', 'Lauréat ' + cer.shortName + ' : ' + cat.name, cer.city, 'Prestige');
            E().pushArchive(state, 'award', cer.name + ' — ' + cat.name, 'Victoire de ' + (state.artist.stageName || 'Artiste'));
            E().adjustReputation6(state, { artistique: 3, mediatique: 4, internationale: cer.prestige >= 92 ? 3 : 1 });
          } else {
            emp.awardsExt.nominations.unshift({ id: uid('nom'), ceremony: cer.name, category: cat.name, week: week });
          }
          results.push({ category: cat.name, won: won, winner: won ? (state.artist.stageName || 'Moi') : (i % 2 === 0 ? 'Naya' : 'Kaelen') });
        });
        emp.awardsExt.history.unshift({ id: uid('ch'), ceremony: cer.name, week: week, city: cer.city, results: results });
        // Cross-app link to AllIndustry!
        emp.industryNet.posts.unshift({
          id: uid('ind_awd'),
          author: 'AllAwards Officiel',
          role: 'Cérémonies Internationales',
          text: (winCount > 0 ? (state.artist.stageName || 'Artiste') + ' remporte ' + winCount + ' trophée(s) aux ' + cer.name + ' (' + cer.city + ') !' : (state.artist.stageName || 'Artiste') + ' figure parmi les nominés aux ' + cer.name + '.'),
          likes: 38 + winCount * 24,
          week: week,
        });
        E().recomputeLegacyScore(state);
        bridge.showToast(winCount > 0 ? ('🏆 ' + winCount + ' trophée(s) remporté(s) aux ' + cer.shortName + ' !') : ('Nominé aux ' + cer.shortName + ' — publié sur AllIndustry.'), 'ok');
        bridge.commit(false);
      }
      return true;
    }

    // AllIndustry
    if (action === 'aind-tab') { ui.aindTab = target.getAttribute('data-tab') || 'feed'; ui.aindProfileId = null; bridge.renderApp(); return true; }
    if (action === 'aind-open-pro') { ui.aindProfileId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'aind-close-pro') { ui.aindProfileId = null; bridge.renderApp(); return true; }
    if (action === 'aind-tab-msg') { ui.aindProfileId = null; ui.aindTab = 'messages'; bridge.renderApp(); return true; }
    if (action === 'aind-connect') {
      var pid = target.getAttribute('data-id');
      if (emp.industryNet.connectedIds.indexOf(pid) === -1) {
        emp.industryNet.connectedIds.push(pid);
        E().adjustReputation6(state, { professionnelle: 1 });
        bridge.showToast('Connexion professionnelle établie.', 'ok');
        bridge.commit(false);
      }
      return true;
    }
    if (action === 'aind-follow-cmp') {
      var cid = target.getAttribute('data-id');
      var idx = emp.industryNet.followedCompanies.indexOf(cid);
      if (idx === -1) emp.industryNet.followedCompanies.push(cid);
      else emp.industryNet.followedCompanies.splice(idx, 1);
      bridge.commit(false);
      return true;
    }
    if (action === 'aind-like') {
      var post = emp.industryNet.posts.find(function (x) { return x.id === target.getAttribute('data-id'); });
      if (post) post.likes = num(post.likes, 0) + 1;
      bridge.commit(false);
      return true;
    }
    if (action === 'aind-to-deals') {
      var job = AD().INDUSTRY_JOBS.find(function (j) { return j.id === target.getAttribute('data-id'); });
      if (job) {
        emp.dealOffers.unshift({
          id: uid('deal'),
          kind: job.type.toLowerCase(),
          partner: job.company,
          title: job.title,
          amount: job.budget,
          durationWeeks: 10,
          obligations: job.desc,
          status: 'negotiating',
          rounds: [{ by: job.company, amount: job.budget, note: 'Opportunité importée depuis AllIndustry' }],
          week: week,
        });
        bridge.showToast('Transféré vers AllDeals pour négociation !', 'ok');
        bridge.commit(false);
      }
      return true;
    }

    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    if (!form || !form.id) return false;
    var emp = ensureExtState(state);
    var fd = new FormData(form);
    var week = Math.max(1, num(state.artist.weeksActive, 1));

    if (form.id === 'adl-counter-form') {
      var off = emp.dealOffers.find(function (o) { return o.id === form.getAttribute('data-id'); });
      if (off) {
        var reqAmt = Math.max(1000, num(fd.get('amount'), off.amount));
        var ratio = reqAmt / Math.max(1, num(off.amount, 1000));
        if (!Array.isArray(off.rounds)) off.rounds = [];
        off.status = 'negotiating';
        off.durationWeeks = clamp(num(fd.get('durationWeeks'), off.durationWeeks), 2, 52);
        off.revSharePct = clamp(num(fd.get('revSharePct'), off.revSharePct), 0, 45);
        off.rounds.unshift({ by: state.artist.stageName || 'Moi', amount: reqAmt, note: String(fd.get('terms') || 'Contre-proposition').slice(0, 90) });
        if (ratio <= 1.28) {
          off.amount = reqAmt;
          off.rounds.unshift({ by: off.partner, amount: reqAmt, note: 'Contre-offre acceptée par le partenaire.' });
          bridge.showToast(off.partner + ' accepte votre montant de ' + bridge.formatCurrency(reqAmt) + ' !', 'ok');
        } else {
          var mid = Math.round((num(off.amount, 10000) + reqAmt) / 2);
          off.amount = mid;
          off.rounds.unshift({ by: off.partner, amount: mid, note: 'Proposition intermédiaire du comité.' });
          bridge.showToast('Contre-offre trop élevée. Compromis proposé : ' + bridge.formatCurrency(mid), 'warn');
        }
        bridge.commit(false);
      }
      return true;
    }

    if (form.id === 'aind-post-form') {
      var txt = String(fd.get('text') || '').trim().slice(0, 320);
      if (txt) {
        emp.industryNet.posts.unshift({ id: uid('ind_p'), author: state.artist.stageName || 'Artiste', role: 'Artiste & Fondateur · ' + (emp.influence.labelName || 'Indépendant'), text: txt, likes: 1, week: week });
        bridge.showToast('Publié sur AllIndustry.', 'ok');
        bridge.commit(false);
      }
      return true;
    }

    if (form.id === 'aind-dm-form') {
      var msg = String(fd.get('text') || '').trim().slice(0, 240);
      if (msg) {
        emp.industryNet.dms.unshift({ id: uid('idm'), withId: 'pro_1', withName: 'Laurent Vassal', from: state.artist.stageName || 'Moi', text: msg, week: week });
        bridge.commit(false);
      }
      return true;
    }

    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (el && el.id === 'arad-song-sel') { ui.aradSongId = el.value; bridge.renderApp(); return true; }
    return false;
  }

  global.StarzAppsA = {
    IDS: ['allcharts', 'alldeals', 'allradio', 'allawards', 'allindustry'],
    render: render,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
    handleInput: function () { return false; },
  };
})(typeof window !== 'undefined' ? window : globalThis);
