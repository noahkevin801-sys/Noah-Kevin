(function (global) {
  'use strict';

  function AD() { return global.StarzAppsData; }
  function E() { return global.StarzEmpireEngine; }
  function num(v, f) { var n = Number(v); return isFinite(n) ? n : (f || 0); }
  function clamp(v, a, b) { return Math.max(a, Math.min(b, v)); }
  function uid(p) { return p + '_' + Date.now() + '_' + Math.floor(Math.random() * 9999); }

  var activeAbort = null;

  function computeBrandValue(state) {
    var emp = E().ensureEmpireState(state);
    var pop = num(state.artist.popularity !== undefined ? state.artist.popularity : state.artist.fame, 15);
    var fame = num(state.artist.fame, 10);
    var rep = num(state.artist.reputation, 50);
    var fans = num(state.artist.fans, 0);
    var past = (emp.brandDeals || []).length;
    return Math.round(12000 + pop * 1250 + fame * 1550 + rep * 480 + fans * 1.5 + past * 11000);
  }

  /* ======================================================================
   * 6. STARZ BRANDS — LUXURY BRAND PARTNERSHIPS & REPRESENTATION
   * ====================================================================== */
  function renderStarzBrands(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = E().ensureEmpireState(state);
    if (!Array.isArray(emp.brandCampaigns)) emp.brandCampaigns = [];
    if (!Array.isArray(emp.brandPortfolio)) emp.brandPortfolio = [];
    var tab = ui.sbrandTab || 'dashboard'; // dashboard | brands | campaigns | portfolio
    var sector = ui.sbrandSector || 'Tous';
    var fame = num(state.artist.fame, 0);
    var rep = num(state.artist.reputation, 50);
    var commVal = computeBrandValue(state);
    emp.commercialValue = commVal;

    // Negotiation drawer for a selected brand
    if (ui.sbrandPitchId) {
      var b = AD().BRAND_CATALOG_V2.find(function (x) { return x.id === ui.sbrandPitchId; });
      if (b) {
        return [
          '<div class="app-starzbrands">',
          '  <header class="sbrd-head"><div><div class="sbrd-kicker">DOSSIER PARTENARIAT</div><h1>' + esc(b.name) + '</h1></div><button type="button" class="sbrd-btn-sm" data-action="sbrd-close-pitch">Fermer</button></header>',
          '  <main class="sbrd-main">',
          '    <article class="sbrd-card" style="border-top:3px solid ' + b.accent + '"><div class="sbrd-sector">' + esc(b.sector) + ' · ' + esc(b.positioning) + '</div><p>' + esc(b.desc) + '</p><div class="sbrd-meta mono">Valeur marque : ' + bridge.formatCompactNumber(b.value) + ' € · Budget estimé : ' + bridge.formatCurrency(b.budget) + '</div></article>',
          '    <form id="sbrd-pitch-form" class="sbrd-card sbrd-form" data-id="' + esc(b.id) + '">',
          '      <h3>Configurer la proposition</h3>',
          '      <label>Type de contrat<select name="contractType" class="sbrd-inp">' + AD().BRAND_CONTRACT_TYPES.map(function (ct) { return '<option value="' + esc(ct) + '">' + esc(ct) + '</option>'; }).join('') + '</select></label>',
          '      <label>Cachet demandé (€)<input name="amount" type="number" min="5000" step="500" class="sbrd-inp mono" value="' + b.budget + '" /></label>',
          '      <label>Durée du contrat<select name="durationWeeks" class="sbrd-inp mono"><option value="26" selected>6 mois (26 semaines)</option><option value="52">12 mois (52 semaines)</option><option value="12">3 mois (12 semaines)</option></select></label>',
          '      <label>Territoires<input name="territories" class="sbrd-inp" value="France & Europe" /></label>',
          '      <label>Nombre de campagnes<input name="campaigns" type="number" min="1" max="6" class="sbrd-inp mono" value="2" /></label>',
          '      <label>Publications sociales engagées<input name="posts" type="number" min="1" max="12" class="sbrd-inp mono" value="3" /></label>',
          '      <label class="sbrd-check"><input type="checkbox" name="exclusive" /> Exclusivité sectorielle (+20% valeur)</label>',
          '      <button type="submit" class="sbrd-btn">Envoyer vers AllDeals & Signer</button>',
          '    </form>',
          '  </main>',
          '</div>',
        ].join('');
      }
    }

    var body = '';
    if (tab === 'brands') {
      var list = AD().BRAND_CATALOG_V2.filter(function (b) { return sector === 'Tous' || b.sector === sector; });
      body = [
        '<div class="sbrd-sectors">' + AD().BRAND_SECTORS.map(function (s) {
          return '<button type="button" class="' + (sector === s ? 'active' : '') + '" data-action="sbrd-sector" data-sec="' + esc(s) + '">' + esc(s) + '</button>';
        }).join('') + '</div>',
        '<div class="sbrd-grid">' + list.map(function (b) {
          var ok = fame >= b.minFame && rep >= b.minRep;
          return '<article class="sbrd-card" style="border-top:2px solid ' + b.accent + '"><div class="sbrd-row"><div class="sbrd-brand-logo" style="border-color:' + b.accent + ';color:' + b.accent + '">' + esc(b.code) + '</div><div class="sbrd-flex1"><span class="sbrd-sector">' + esc(b.sector) + '</span><h3>' + esc(b.name) + '</h3></div><strong class="mono sbrd-gold">' + bridge.formatCompactNumber(b.budget) + ' €</strong></div><p>' + esc(b.desc) + '</p><div class="sbrd-meta mono">Notoriété ' + b.fame + '/100 · Requis : Fame ' + b.minFame + ' / Rép. ' + b.minRep + '</div>' + (ok ? '<button type="button" class="sbrd-btn" data-action="sbrd-open-pitch" data-id="' + esc(b.id) + '">Négocier un partenariat</button>' : '<div class="sbrd-locked">Accès verrouillé (développe ta notoriété)</div>') + '</article>';
        }).join('') + '</div>',
      ].join('');
    } else if (tab === 'campaigns') {
      var histDeals = Array.isArray(emp.brandHistory) ? emp.brandHistory : [];
      var activeHtml = emp.brandDeals.length ? emp.brandDeals.map(function (d) {
        var durLbl = d.contractMonths ? (d.contractMonths + ' mois') : (d.durationWeeks ? (d.durationWeeks + ' sem.') : '6 mois');
        return '<article class="sbrd-card"><div class="sbrd-row"><div><span class="sbrd-sector">CAMPAGNE ACTIVE · ' + esc(durLbl.toUpperCase()) + '</span><h3>' + esc(d.partner) + '</h3></div><strong class="mono sbrd-gold">' + bridge.formatCurrency(d.amount) + '</strong></div><div class="sbrd-title">' + esc(d.title) + '</div><p>' + esc(d.obligations || '') + '</p><div class="sbrd-kpis-3 mono"><div><small>ROI estimé</small><strong>' + (d.roi || 135) + '%</strong></div><div><small>Fin</small><strong>S' + (d.endWeek || 26) + '</strong></div><div><small>Statut</small><strong>' + esc(d.status || 'Actif') + '</strong></div></div><div class="sbrd-row" style="margin-top:8px;gap:8px"><button type="button" class="sbrd-btn" data-action="sbrd-renew" data-id="' + esc(d.id) + '">Renouveler</button><button type="button" class="sbrd-btn-sm" data-action="sbrd-terminate" data-id="' + esc(d.id) + '">Résilier</button></div></article>';
      }).join('') : '<div class="sbrd-empty">Aucune campagne active. Sélectionne une maison dans l’onglet Marques.</div>';
      var pastHtml = histDeals.length ? '<div class="sbrd-section-lbl" style="margin-top:14px;font-size:11px;font-weight:800;letter-spacing:.08em;opacity:.7">PARTENARIATS TERMINÉS (' + histDeals.length + ')</div>' + histDeals.map(function (d) {
        return '<article class="sbrd-card" style="opacity:.82"><div class="sbrd-row"><div><span class="sbrd-sector">TERMINÉ</span><h3>' + esc(d.partner) + '</h3></div><strong class="mono">' + bridge.formatCurrency(d.amount) + '</strong></div><div class="sbrd-meta mono">' + esc(d.title || '') + ' · Clôturé S' + (d.endedWeek || d.endWeek || 1) + '</div></article>';
      }).join('') : '';
      body = activeHtml + pastHtml;
    } else if (tab === 'portfolio') {
      var histP = Array.isArray(emp.brandHistory) ? emp.brandHistory : [];
      var names = emp.brandDeals.map(function (d) { return { name: d.partner, amt: d.amount, status: 'Actif' }; })
        .concat(histP.map(function (d) { return { name: d.partner, amt: d.amount, status: 'Terminé' }; }));
      body = names.length ? '<div class="sbrd-grid">' + names.map(function (n) {
        return '<article class="sbrd-card"><h3>' + esc(n.name) + '</h3><div class="sbrd-meta mono">' + bridge.formatCurrency(n.amt) + ' · ' + n.status + '</div></article>';
      }).join('') + '</div>' : '<div class="sbrd-empty">Ton portefeuille de marques partenaires est encore vide.</div>';
    } else {
      var brandRev = emp.brandDeals.reduce(function (s, d) { return s + num(d.amount, 0); }, 0);
      var avgRoi = emp.brandDeals.length ? Math.round(emp.brandDeals.reduce(function (s, d) { return s + num(d.roi, 125); }, 0) / emp.brandDeals.length) : 0;
      body = [
        '<div class="sbrd-hero"><span>VALEUR COMMERCIALE ESTIMÉE</span><strong class="mono">' + bridge.formatCurrency(commVal) + '</strong><p>Calculée selon ta notoriété, ta réputation, ton audience et l’historique de tes campagnes.</p></div>',
        '<div class="sbrd-kpis-3">',
        '  <div><span>Partenariats</span><strong class="mono">' + emp.brandDeals.length + '</strong></div>',
        '  <div><span>Revenus marques</span><strong class="mono sbrd-gold">' + bridge.formatCompactNumber(brandRev) + ' €</strong></div>',
        '  <div><span>ROI moyen</span><strong class="mono">' + (avgRoi ? (avgRoi + '%') : '—') + '</strong></div>',
        '</div>',
        '<button type="button" class="sbrd-btn" data-action="sbrd-tab" data-tab="brands">Découvrir les 11 secteurs de marques →</button>',
      ].join('');
    }

    return [
      '<div class="app-starzbrands">',
      '  <header class="sbrd-head"><div><div class="sbrd-kicker">REPRÉSENTATION & LUXE</div><h1>Starz Brands</h1></div><span class="mono sbrd-gold">' + bridge.formatCompactNumber(commVal) + ' €</span></header>',
      '  <nav class="sbrd-tabs">',
      '    <button type="button" class="' + (tab === 'dashboard' ? 'active' : '') + '" data-action="sbrd-tab" data-tab="dashboard">Aperçu</button>',
      '    <button type="button" class="' + (tab === 'brands' ? 'active' : '') + '" data-action="sbrd-tab" data-tab="brands">Marques</button>',
      '    <button type="button" class="' + (tab === 'campaigns' ? 'active' : '') + '" data-action="sbrd-tab" data-tab="campaigns">Campagnes</button>',
      '    <button type="button" class="' + (tab === 'portfolio' ? 'active' : '') + '" data-action="sbrd-tab" data-tab="portfolio">Portfolio</button>',
      '  </nav>',
      '  <main class="sbrd-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 7. ALL FORBES — EDITORIAL BUSINESS & WEALTH PLATFORM
   * ====================================================================== */
  function renderAllForbes(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = E().ensureEmpireState(state);
    var snap = E().getExecutiveSnapshot(state);
    var tab = ui.aforbTab || 'home'; // home | rankings | companies | articles
    var rankKey = ui.aforbRank || 'richest_artists';

    if (ui.aforbArticleId) {
      var art = AD().FORBES_ARTICLES.find(function (a) { return a.id === ui.aforbArticleId; });
      if (art) {
        return [
          '<div class="app-allforbes">',
          '  <header class="aforb-head"><button type="button" class="aforb-back" data-action="aforb-close-art">← Retour</button><div class="aforb-brand">ALL FORBES</div></header>',
          '  <article class="aforb-article"><span class="aforb-tag">' + esc(art.tag) + '</span><h1>' + esc(art.title) + '</h1><div class="aforb-byline">' + esc(art.author) + ' · ' + esc(art.date) + '</div><p class="aforb-lead">' + esc(art.summary) + '</p><p>' + esc(art.body) + '</p></article>',
          '</div>',
        ].join('');
      }
    }

    var playerEntry = {
      id: 'fb_player',
      name: state.artist.stageName || 'Artiste',
      age: 24,
      role: (emp.influence && emp.influence.labelName) || 'Indépendant',
      category: 'artist',
      netWorth: snap.netWorth,
      annualRev: Math.max(snap.revenue, snap.forecastNextWeek * 52),
      cash: snap.cash,
      companies: [emp.influence.labelName || 'Indépendant'],
      sources: ['Streaming', 'Tournées', 'Starz Brands'],
      trend: snap.profit >= 0 ? '+12%' : '-2%',
      isPlayer: true,
    };
    var people = [playerEntry].concat(AD().FORBES_PEOPLE_V2);
    if (rankKey === 'richest_musicians') people = people.filter(function (p) { return p.category === 'musician' || p.category === 'artist'; });
    else if (rankKey === 'youngest') people = people.filter(function (p) { return p.age <= 29; });
    else if (rankKey === 'billionaires') people = people.filter(function (p) { return p.netWorth >= 1000000000; });
    else if (rankKey === 'executives') people = people.filter(function (p) { return p.category === 'executive'; });
    people.sort(function (a, b) { return rankKey === 'highest_paid' ? (b.annualRev - a.annualRev) : (b.netWorth - a.netWorth); });

    var body = '';
    if (tab === 'rankings') {
      body = [
        '<div class="aforb-pills">' + AD().FORBES_RANKINGS.map(function (r) {
          return '<button type="button" class="' + (rankKey === r.id ? 'active' : '') + '" data-action="aforb-rank" data-rank="' + r.id + '">' + esc(r.label) + '</button>';
        }).join('') + '</div>',
        (rankKey === 'companies'
          ? '<div class="aforb-list">' + AD().INDUSTRY_COMPANIES.slice().sort(function (a, b) { return b.valuation - a.valuation; }).map(function (c, i) {
            return '<div class="aforb-row"><span class="aforb-rank mono">#' + (i + 1) + '</span><div class="aforb-info"><strong>' + esc(c.name) + '</strong><span>' + esc(c.type) + ' · ' + esc(c.city) + '</span></div><div class="aforb-vals mono"><strong>' + bridge.formatCompactNumber(c.valuation) + ' €</strong><span>' + c.employees + ' emp.</span></div></div>';
          }).join('') + '</div>'
          : '<div class="aforb-list">' + (people.length ? people.map(function (p, i) {
            return '<div class="aforb-row ' + (p.isPlayer ? 'is-me' : '') + '"><span class="aforb-rank mono">#' + (i + 1) + '</span><div class="aforb-info"><strong>' + esc(p.name) + (p.isPlayer ? ' ★' : '') + '</strong><span>' + esc(p.role) + ' · Cash ' + bridge.formatCompactNumber(p.cash) + ' € · ' + esc(p.trend) + '</span></div><div class="aforb-vals mono"><strong>' + bridge.formatCompactNumber(p.netWorth) + ' €</strong><span>CA/an ' + bridge.formatCompactNumber(p.annualRev) + '</span></div></div>';
          }).join('') : '<div class="aforb-empty">Aucune personnalité dans ce classement pour l’instant.</div>') + '</div>'),
      ].join('');
    } else if (tab === 'articles') {
      body = '<div class="aforb-articles">' + AD().FORBES_ARTICLES.map(function (a) {
        return '<button type="button" class="aforb-art-card" data-action="aforb-open-art" data-id="' + esc(a.id) + '"><span class="aforb-tag">' + esc(a.tag) + '</span><h3>' + esc(a.title) + '</h3><p>' + esc(a.summary) + '</p><small>' + esc(a.author) + ' · ' + esc(a.date) + '</small></button>';
      }).join('') + '</div>';
    } else {
      body = [
        '<section class="aforb-feature"><span class="aforb-tag">PATRIMOINE ESTIMÉ</span><h2>' + esc(state.artist.stageName || 'Artiste') + ' — ' + bridge.formatCurrency(snap.netWorth) + '</h2><div class="aforb-tri mono"><div><small>Patrimoine</small><strong>' + bridge.formatCompactNumber(snap.netWorth) + ' €</strong></div><div><small>Trésorerie</small><strong>' + bridge.formatCompactNumber(snap.cash) + ' €</strong></div><div><small>Revenus cumulés</small><strong>' + bridge.formatCompactNumber(snap.revenue) + ' €</strong></div></div></section>',
        '<section class="aforb-sec"><div class="aforb-sec-head"><h3>Top 4 Richest Artists</h3><button type="button" data-action="aforb-tab" data-tab="rankings">Tous les classements →</button></div>' + people.slice(0, 4).map(function (p, i) {
          return '<div class="aforb-row ' + (p.isPlayer ? 'is-me' : '') + '"><span class="aforb-rank mono">#' + (i + 1) + '</span><div class="aforb-info"><strong>' + esc(p.name) + '</strong><span>' + esc(p.role) + '</span></div><div class="aforb-vals mono"><strong>' + bridge.formatCompactNumber(p.netWorth) + ' €</strong></div></div>';
        }).join('') + '</section>',
        '<section class="aforb-sec"><h3>À la une économique</h3>' + AD().FORBES_ARTICLES.slice(0, 2).map(function (a) {
          return '<button type="button" class="aforb-art-card" data-action="aforb-open-art" data-id="' + esc(a.id) + '"><span class="aforb-tag">' + esc(a.tag) + '</span><h3>' + esc(a.title) + '</h3></button>';
        }).join('') + '</section>',
      ].join('');
    }

    return [
      '<div class="app-allforbes">',
      '  <header class="aforb-head"><div class="aforb-brand">ALL FORBES</div><div class="aforb-sub">FORTUNES, PATRIMOINES & INDUSTRIE</div></header>',
      '  <nav class="aforb-tabs">',
      '    <button type="button" class="' + (tab === 'home' ? 'active' : '') + '" data-action="aforb-tab" data-tab="home">À la une</button>',
      '    <button type="button" class="' + (tab === 'rankings' ? 'active' : '') + '" data-action="aforb-tab" data-tab="rankings">Classements (7)</button>',
      '    <button type="button" class="' + (tab === 'articles' ? 'active' : '') + '" data-action="aforb-tab" data-tab="articles">Articles</button>',
      '  </nav>',
      '  <main class="aforb-main">' + body + '</main>',
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 8. IGOOGLE — INTERNAL SEARCH ENGINE ACROSS ALL APPS
   * ====================================================================== */
  function buildIndex(state) {
    var emp = E().ensureEmpireState(state);
    var out = [];
    var fmtNum = function (v) { return global.StarzStats ? global.StarzStats.formatCompact(v) : String(Math.round(num(v, 0))); };
    // Artist
    out.push({ cat: 'Artistes', title: state.artist.stageName || 'Artiste', sub: 'Profil principal · ' + (state.artist.genre || 'pop') + ' · ' + fmtNum(state.artist.fans || 0) + ' fans', app: 'alltify' });
    // Songs & Albums
    (state.songs || []).forEach(function (s) {
      out.push({ cat: 'Musique', title: s.title || 'Titre', sub: (s.released ? 'Sorti sur Alltify' : 'En studio') + ' · ' + (s.genre || '') + ' · ' + fmtNum(s.totalStreams || 0) + ' streams', app: 'alltify' });
    });
    (state.projects || []).forEach(function (p) {
      out.push({ cat: 'Albums', title: p.title || 'Album', sub: (p.format || 'Album') + ' · ' + (p.status || 'Catalogue'), app: 'allcharts' });
    });
    // News from AllX / AllPress
    (state.socialPosts || []).slice(0, 20).forEach(function (p) {
      if (p && p.content) out.push({ cat: 'Actualités', title: (p.authorName || 'AllX') + ' sur ' + (p.platform || 'AllX'), sub: String(p.content).slice(0, 110), app: p.platform || 'allx' });
    });
    // Brands
    AD().BRAND_CATALOG_V2.forEach(function (b) {
      out.push({ cat: 'Entreprises', title: b.name, sub: b.sector + ' · ' + b.positioning + ' · Budget ' + b.budget + ' €', app: 'starzbrands' });
    });
    // Industry companies & pros
    AD().INDUSTRY_COMPANIES.forEach(function (c) {
      out.push({ cat: 'Entreprises', title: c.name, sub: c.type + ' · ' + c.city + ' · Valorisation ' + c.valuation + ' €', app: 'allindustry' });
    });
    AD().INDUSTRY_PROS_V2.forEach(function (p) {
      out.push({ cat: 'Personnalités', title: p.name, sub: p.role + ' chez ' + p.company + ' (' + p.city + ')', app: 'allindustry' });
    });
    // Forbes figures & articles
    AD().FORBES_PEOPLE_V2.forEach(function (f) {
      out.push({ cat: 'Personnalités', title: f.name, sub: 'All Forbes · ' + f.role + ' · ' + f.netWorth + ' €', app: 'allforbes' });
    });
    AD().FORBES_ARTICLES.forEach(function (a) {
      out.push({ cat: 'Actualités', title: a.title, sub: 'All Forbes · ' + a.summary, app: 'allforbes' });
    });
    // Awards & Archive
    (emp.awardsExt.wins || []).forEach(function (w) {
      out.push({ cat: 'Actualités', title: 'Lauréat ' + w.ceremony + ' : ' + w.category, sub: 'Œuvre : ' + w.work + ' (S' + w.week + ')', app: 'allawards' });
    });
    AD().AWARD_CEREMONIES_V2.forEach(function (c) {
      out.push({ cat: 'Actualités', title: c.name, sub: c.city + ' · ' + c.date + ' · Prestige ' + c.prestige, app: 'allawards' });
    });
    AD().RADIO_STATIONS_V2.forEach(function (r) {
      out.push({ cat: 'Musique', title: r.name + ' (' + r.freq + ' FM)', sub: r.country + ' · ' + r.genre, app: 'allradio' });
    });
    return out;
  }

  function renderIGoogle(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = E().ensureEmpireState(state);
    var q = (ui.igooQuery || '').trim();
    var cat = ui.igooCat || 'Tous';
    var cats = ['Tous', 'Artistes', 'Musique', 'Albums', 'Entreprises', 'Personnalités', 'Actualités', 'Images', 'Vidéos'];
    var ql = q.toLowerCase();
    var all = q ? buildIndex(state).filter(function (it) {
      return (it.title + ' ' + it.sub + ' ' + it.cat).toLowerCase().indexOf(ql) !== -1;
    }) : [];
    var filtered = cat === 'Tous' ? all : all.filter(function (it) { return it.cat === cat; });

    return [
      '<div class="app-igoogle">',
      '  <div class="igoo-top ' + (q ? 'compact' : '') + '">',
      '    <div class="igoo-logo"><span>i</span><span>G</span><span>o</span><span>o</span><span>g</span><span>l</span><span>e</span></div>',
      '    <form id="igoo-search-form" class="igoo-bar"><input id="igoo-inp" name="q" type="search" value="' + esc(q) + '" placeholder="Rechercher artistes, titres, labels, marques, actus…" autocomplete="off" /><button type="submit">Rechercher</button></form>',
      (!q ? '<div class="igoo-popular"><span>Tendances :</span>' + ['AllCharts', 'Maison Noir', 'Horizon Records', 'AllAwards', state.artist.stageName || 'Kaelen'].map(function (p) {
        return '<button type="button" data-action="igoo-pick" data-q="' + esc(p) + '">' + esc(p) + '</button>';
      }).join('') + '</div>' : ''),
      (!q && emp.igoogleHistory.length ? '<div class="igoo-hist"><strong>Récents :</strong>' + emp.igoogleHistory.slice(0, 5).map(function (h) {
        return '<button type="button" data-action="igoo-pick" data-q="' + esc(h) + '">' + esc(h) + '</button>';
      }).join('') + '</div>' : ''),
      '  </div>',
      (q ? [
        '<nav class="igoo-tabs">' + cats.map(function (c) {
          return '<button type="button" class="' + (cat === c ? 'active' : '') + '" data-action="igoo-cat" data-cat="' + c + '">' + c + '</button>';
        }).join('') + '</nav>',
        '<main class="igoo-results"><div class="igoo-count mono">' + filtered.length + ' résultat(s) indexé(s) pour « ' + esc(q) + ' »</div>',
        (filtered.length ? filtered.slice(0, 30).map(function (r) {
          return '<button type="button" class="igoo-res" data-action="open-app" data-app="' + esc(r.app) + '"><span class="igoo-cat">' + esc(r.cat) + ' · Ouvrir ' + esc(r.app) + '</span><h3>' + esc(r.title) + '</h3><p>' + esc(r.sub) + '</p></button>';
        }).join('') : '<div class="igoo-empty">Aucun résultat réel trouvé dans l’écosystème All Starz. Aucun résultat fictif n’est généré.</div>'),
        '</main>',
      ].join('') : ''),
      '</div>',
    ].join('');
  }

  /* ======================================================================
   * 9. ALL GPT — CHATGPT-STYLE AI WORKSPACE
   * ====================================================================== */
  var GPT_MODES = [
    { id: 'music', label: 'Music', desc: 'Sorties, qualité, Alltify, AllCharts & AllRadio' },
    { id: 'career', label: 'Career', desc: 'Progression, réputation, AllAwards & stratégie' },
    { id: 'business', label: 'Business', desc: 'Trésorerie, AllDeals, droits & All Forbes' },
    { id: 'marketing', label: 'Marketing', desc: 'Promo, réseaux, Snap Starz & positionnement' },
    { id: 'industry', label: 'Industry', desc: 'Labels, entreprises, AllIndustry & marchés' },
  ];

  var GPT_PROMPTS = {
    music: ['Analyse les performances de mon dernier single.', 'Pourquoi mon titre gagne ou perd des places dans AllCharts ?', 'Quelle stratégie radio sur AllRadio ?'],
    career: ['Analyse ma carrière et mes priorités cette semaine.', 'Comment obtenir plus de nominations AllAwards ?', 'Comment développer ma réputation artistique ?'],
    business: ['Analyse mes revenus, dépenses et patrimoine All Forbes.', 'Quels partenariats Starz Brands sont les plus rentables ?', 'Quelle clause négocier dans AllDeals ?'],
    marketing: ['Propose un plan de lancement sur 2 semaines.', 'Comment utiliser Snap Starz pour un drop ?', 'Quel angle pour renforcer mon image ?'],
    industry: ['Quels labels et pros cibler dans AllIndustry ?', 'Quels marchés internationaux ouvrir en priorité ?', 'Tendances de genres à exploiter ?'],
  };

  function getActiveChat(emp) {
    if (!Array.isArray(emp.allgptChats) || emp.allgptChats.length === 0) {
      emp.allgptChats = [{ id: 'gpt_init', title: 'Nouvelle discussion', module: 'career', createdAt: Date.now(), messages: [] }];
    }
    var cur = emp.allgptChats.find(function (c) { return c.id === emp.allgptActiveId; }) || emp.allgptChats[0];
    emp.allgptActiveId = cur.id;
    return cur;
  }

  function renderSafeMarkdown(raw, esc) {
    var lines = String(raw || '').split('\n');
    var html = [];
    var inCode = false;
    var inTable = false;
    for (var i = 0; i < lines.length; i++) {
      var line = lines[i];
      if (line.indexOf('```') === 0) {
        if (inCode) { html.push('</code></pre>'); inCode = false; }
        else { html.push('<pre class="agpt-code"><code>'); inCode = true; }
        continue;
      }
      if (inCode) { html.push(esc(line) + '\n'); continue; }
      if (/^\|.+\|$/.test(line.trim())) {
        var cells = line.trim().slice(1, -1).split('|').map(function (c) { return c.trim(); });
        if (cells.every(function (c) { return /^-+$/.test(c.replace(/:/g, '')); })) continue;
        if (!inTable) { html.push('<div class="agpt-table-wrap"><table class="agpt-table">'); inTable = true; }
        html.push('<tr>' + cells.map(function (c) { return '<td>' + esc(c).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>') + '</td>'; }).join('') + '</tr>');
        continue;
      } else if (inTable) { html.push('</table></div>'); inTable = false; }
      var safe = esc(line).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>').replace(/`([^`]+)`/g, '<code class="agpt-inline">$1</code>');
      if (line.indexOf('### ') === 0) html.push('<h4>' + safe.slice(4) + '</h4>');
      else if (line.indexOf('## ') === 0) html.push('<h3>' + safe.slice(3) + '</h3>');
      else if (line.indexOf('# ') === 0) html.push('<h3>' + safe.slice(2) + '</h3>');
      else if (/^[-*]\s+/.test(line)) html.push('<div class="agpt-li">• ' + safe.replace(/^[-*]\s+/, '') + '</div>');
      else if (/^\d+\.\s+/.test(line)) html.push('<div class="agpt-li">' + safe + '</div>');
      else if (line.trim() === '') html.push('<div class="agpt-sp"></div>');
      else html.push('<p>' + safe + '</p>');
    }
    if (inCode) html.push('</code></pre>');
    if (inTable) html.push('</table></div>');
    return html.join('');
  }

  function buildRichGptContext(state) {
    var base = E().buildAllGptContext(state);
    var emp = E().ensureEmpireState(state);
    var songs = (state.songs || []).filter(function (s) { return s.released; });
    var lastSingle = songs[0];
    var fmtNum = function (v) { return global.StarzStats ? global.StarzStats.formatCompact(v) : String(Math.round(num(v, 0))); };
    base.lastSingle = lastSingle ? (lastSingle.title + ' (' + fmtNum(lastSingle.totalStreams || 0) + ' streams, Q' + num(lastSingle.quality, 60) + ')') : 'Aucun';
    base.brandValue = computeBrandValue(state);
    base.totalRevenue = Math.round(num(state.artist.totalRevenue, 0));
    base.totalExpenses = Math.round(num(state.artist.totalExpenses, 0));
    base.dealsSummary = emp.brandDeals.length + ' actif(s), ' + emp.dealOffers.filter(function (o) { return o.status === 'pending' || o.status === 'negotiating'; }).length + ' en négociation';
    base.radioSummary = (emp.radio.rotations || []).length + ' rotation(s), ' + num(emp.radio.totalAirplay, 0) + ' auditeurs';
    base.awardsSummary = emp.awardsExt.wins.length + ' victoire(s), ' + emp.awardsExt.nominations.length + ' nomination(s)';
    return base;
  }

  function sendGpt(question, bridge, state, ui, isRegen) {
    var emp = E().ensureEmpireState(state);
    var chat = getActiveChat(emp);
    var q = String(question || '').trim().slice(0, 1500);
    if (!q || ui.agptLoading) return;
    if (!isRegen) {
      if (chat.messages.length === 0) chat.title = q.slice(0, 34);
      chat.messages.push({ id: uid('gm'), role: 'user', text: q, ts: Date.now() });
    }
    var useCtx = ui.agptUseCtx !== false;
    ui.agptLoading = true;
    ui.agptError = '';
    ui.agptLastQ = q;
    bridge.commit(false);

    if (activeAbort && typeof activeAbort.abort === 'function') activeAbort.abort();
    activeAbort = typeof AbortController !== 'undefined' ? new AbortController() : null;

    var apiOrigin = (typeof window !== 'undefined' && window.ALLSTARZ_API_ORIGIN) ? window.ALLSTARZ_API_ORIGIN : '';
    fetch(apiOrigin + '/api/allgpt', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      signal: activeAbort ? activeAbort.signal : undefined,
      body: JSON.stringify({
        module: chat.module || 'career',
        useContext: useCtx,
        question: q,
        lang: (global.StarzI18n && typeof global.StarzI18n.getLang === 'function') ? global.StarzI18n.getLang() : 'en',
        history: chat.messages.slice(-12).map(function (m) { return { role: m.role, text: m.text }; }),
        context: useCtx ? buildRichGptContext(state) : {},
      }),
    }).then(function (r) {
      return r.json().then(function (d) { return { status: r.status, data: d }; });
    }).then(function (res) {
      ui.agptLoading = false;
      activeAbort = null;
      if (res.data && res.data.ok && res.data.reply) {
        chat.messages.push({ id: uid('ga'), role: 'model', text: res.data.reply, mode: 'gemini', ts: Date.now() });
      } else {
        ui.agptError = (res.data && res.data.error) ? res.data.error : 'Service IA indisponible.';
      }
      bridge.commit(false);
    }).catch(function (err) {
      ui.agptLoading = false;
      activeAbort = null;
      if (err && err.name === 'AbortError') {
        ui.agptError = 'Génération interrompue par l’utilisateur.';
      } else {
        ui.agptError = 'Impossible de contacter le serveur IA. Aucune réponse simulée n’est affichée comme de l’IA réelle.';
      }
      bridge.commit(false);
    });
  }

  function renderAllGPT(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var emp = E().ensureEmpireState(state);
    var chat = getActiveChat(emp);
    var mod = chat.module || 'career';
    var loading = !!ui.agptLoading;
    var sidebarOpen = !!ui.agptSidebar;
    var useCtx = ui.agptUseCtx !== false;

    return [
      '<div class="app-allgpt">',
      (sidebarOpen ? [
        '<aside class="agpt-drawer">',
        '  <div class="agpt-drawer-head"><strong>Historique</strong><button type="button" data-action="agpt-sidebar">✕</button></div>',
        '  <button type="button" class="agpt-new-full" data-action="agpt-new">+ Nouvelle discussion</button>',
        '  <div class="agpt-chat-list">' + emp.allgptChats.map(function (c) {
          return '<div class="agpt-chat-item ' + (c.id === chat.id ? 'active' : '') + '"><button type="button" class="agpt-chat-sel" data-action="agpt-open-chat" data-id="' + esc(c.id) + '">' + esc(c.title || 'Discussion') + '</button><button type="button" class="agpt-chat-del" data-action="agpt-del-chat" data-id="' + esc(c.id) + '" aria-label="Supprimer">✕</button></div>';
        }).join('') + '</div>',
        '  <label class="agpt-ctx-toggle"><input type="checkbox" id="agpt-ctx-chk" ' + (useCtx ? 'checked' : '') + ' /> Partager mes données All Starz</label>',
        '</aside>',
      ].join('') : ''),
      '  <header class="agpt-head">',
      '    <button type="button" class="agpt-icon-btn" data-action="agpt-sidebar" aria-label="Historique">☰</button>',
      '    <div class="agpt-head-mid"><strong>All GPT</strong><span>' + esc((GPT_MODES.find(function (m) { return m.id === mod; }) || GPT_MODES[1]).label) + ' Assistant</span></div>',
      '    <button type="button" class="agpt-icon-btn" data-action="agpt-new" aria-label="Nouveau">＋</button>',
      '  </header>',
      '  <nav class="agpt-mods">' + GPT_MODES.map(function (m) {
        return '<button type="button" class="' + (mod === m.id ? 'active' : '') + '" data-action="agpt-mod" data-mod="' + m.id + '">' + esc(m.label) + '</button>';
      }).join('') + '</nav>',
      '  <main class="agpt-msgs" id="agpt-scroll">',
      (chat.messages.length ? chat.messages.map(function (m, i) {
        var isLastAi = m.role === 'model' && i === chat.messages.length - 1;
        return '<article class="agpt-msg ' + (m.role === 'user' ? 'is-user' : 'is-ai') + '"><div class="agpt-msg-body">' + (m.role === 'model' ? renderSafeMarkdown(m.text, esc) : esc(m.text)) + '</div><div class="agpt-msg-actions"><button type="button" data-action="agpt-copy" data-idx="' + i + '">Copier</button>' + (isLastAi && !loading ? '<button type="button" data-action="agpt-regen">Régénérer</button>' : '') + '</div></article>';
      }).join('') : [
        '<div class="agpt-welcome">',
        '  <div class="agpt-orb">✦</div>',
        '  <h2>Comment puis-je t’aider ?</h2>',
        '  <p>' + (useCtx ? 'Contexte All Starz autorisé : analyses appuyées sur tes vraies statistiques.' : 'Contexte personnel désactivé : mode conversation générale.') + '</p>',
        '  <div class="agpt-prompts">' + (GPT_PROMPTS[mod] || []).map(function (p) {
          return '<button type="button" data-action="agpt-prompt" data-q="' + esc(p) + '">' + esc(p) + '</button>';
        }).join('') + '</div>',
        '</div>',
      ].join('')),
      (loading ? '<div class="agpt-loading"><span>Génération IA en cours…</span><button type="button" class="agpt-stop-btn" data-action="agpt-stop">■ Arrêter</button></div>' : ''),
      (ui.agptError ? '<div class="agpt-error"><strong>Indisponible :</strong> ' + esc(ui.agptError) + '</div>' : ''),
      '  </main>',
      '  <form id="agpt-form" class="agpt-bar">',
      '    <input id="agpt-inp" name="question" type="text" maxlength="1500" placeholder="Message à All GPT…" ' + (loading ? 'disabled' : '') + ' />',
      (loading ? '<button type="button" class="stop" data-action="agpt-stop">Stop</button>' : '<button type="submit">↑</button>'),
      '  </form>',
      '</div>',
    ].join('');
  }

  function render(appId, bridge, state, ui) {
    if (appId === 'starzbrands') return renderStarzBrands(bridge, state, ui);
    if (appId === 'allforbes') return renderAllForbes(bridge, state, ui);
    if (appId === 'igoogle') return renderIGoogle(bridge, state, ui);
    if (appId === 'allgpt') return renderAllGPT(bridge, state, ui);
    return null;
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action) return false;
    var emp = E().ensureEmpireState(state);

    // Starz Brands
    if (action === 'sbrd-tab') { ui.sbrandTab = target.getAttribute('data-tab') || 'dashboard'; ui.sbrandPitchId = null; bridge.renderApp(); return true; }
    if (action === 'sbrd-sector') { ui.sbrandSector = target.getAttribute('data-sec') || 'Tous'; bridge.renderApp(); return true; }
    if (action === 'sbrd-open-pitch') { ui.sbrandPitchId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'sbrd-close-pitch') { ui.sbrandPitchId = null; bridge.renderApp(); return true; }
    if (action === 'sbrd-renew' || action === 'sbrd-terminate') {
      var actRes = E().manageBrandDeal(state, target.getAttribute('data-id'), action === 'sbrd-renew' ? 'renew' : 'terminate', bridge);
      bridge.showToast(actRes.message, actRes.ok ? 'ok' : 'warn');
      bridge.commit(false);
      return true;
    }

    // All Forbes
    if (action === 'aforb-tab') { ui.aforbTab = target.getAttribute('data-tab') || 'home'; ui.aforbArticleId = null; bridge.renderApp(); return true; }
    if (action === 'aforb-rank') { ui.aforbRank = target.getAttribute('data-rank') || 'richest_artists'; bridge.renderApp(); return true; }
    if (action === 'aforb-open-art') { ui.aforbArticleId = target.getAttribute('data-id'); bridge.renderApp(); return true; }
    if (action === 'aforb-close-art') { ui.aforbArticleId = null; bridge.renderApp(); return true; }

    // iGoogle
    if (action === 'igoo-pick') { ui.igooQuery = target.getAttribute('data-q') || ''; bridge.renderApp(); return true; }
    if (action === 'igoo-cat') { ui.igooCat = target.getAttribute('data-cat') || 'Tous'; bridge.renderApp(); return true; }

    // All GPT
    if (action === 'agpt-sidebar') { ui.agptSidebar = !ui.agptSidebar; bridge.renderApp(); return true; }
    if (action === 'agpt-new') {
      var nc = { id: uid('gpt'), title: 'Nouvelle discussion', module: getActiveChat(emp).module || 'career', createdAt: Date.now(), messages: [] };
      emp.allgptChats.unshift(nc);
      emp.allgptActiveId = nc.id;
      ui.agptError = '';
      ui.agptSidebar = false;
      bridge.commit(false);
      return true;
    }
    if (action === 'agpt-open-chat') { emp.allgptActiveId = target.getAttribute('data-id'); ui.agptSidebar = false; ui.agptError = ''; bridge.commit(false); return true; }
    if (action === 'agpt-del-chat') {
      var did = target.getAttribute('data-id');
      emp.allgptChats = emp.allgptChats.filter(function (c) { return c.id !== did; });
      if (emp.allgptChats.length === 0) emp.allgptChats.push({ id: uid('gpt'), title: 'Nouvelle discussion', module: 'career', createdAt: Date.now(), messages: [] });
      emp.allgptActiveId = emp.allgptChats[0].id;
      bridge.commit(false);
      return true;
    }
    if (action === 'agpt-mod') { getActiveChat(emp).module = target.getAttribute('data-mod') || 'career'; bridge.commit(false); return true; }
    if (action === 'agpt-prompt') { sendGpt(target.getAttribute('data-q') || '', bridge, state, ui, false); return true; }
    if (action === 'agpt-stop') { if (activeAbort) activeAbort.abort(); return true; }
    if (action === 'agpt-regen') {
      var c = getActiveChat(emp);
      if (c.messages.length && c.messages[c.messages.length - 1].role === 'model') c.messages.pop();
      var lastU = c.messages.slice().reverse().find(function (m) { return m.role === 'user'; });
      if (lastU) sendGpt(lastU.text, bridge, state, ui, true);
      return true;
    }
    if (action === 'agpt-copy') {
      var cm = getActiveChat(emp).messages[num(target.getAttribute('data-idx'), -1)];
      if (cm && typeof navigator !== 'undefined' && navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(cm.text).then(function () { bridge.showToast('Copié.', 'ok'); }).catch(function () {});
      }
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    if (!form || !form.id) return false;
    var emp = E().ensureEmpireState(state);
    var fd = new FormData(form);
    var week = Math.max(1, num(state.artist.weeksActive, 1));

    if (form.id === 'sbrd-pitch-form') {
      var b = AD().BRAND_CATALOG_V2.find(function (x) { return x.id === form.getAttribute('data-id'); });
      if (b) {
        var ct = String(fd.get('contractType') || 'Ambassadeur');
        var amt = Math.max(2000, num(fd.get('amount'), b.budget));
        var exc = !!fd.get('exclusive');
        if (exc) amt = Math.round(amt * 1.15);
        var durW = clamp(num(fd.get('durationWeeks'), 26), 4, 52);
        var durMonths = durW >= 48 ? 12 : (durW >= 24 ? 6 : 3);
        var off = {
          id: uid('deal_sb'),
          kind: 'brand',
          brandId: b.id,
          partner: b.name,
          title: ct + ' — ' + b.sector + ' (' + durMonths + ' mois)',
          amount: amt,
          durationWeeks: durW,
          contractMonths: durMonths,
          endWeek: week + durW,
          obligations: fd.get('campaigns') + ' campagne(s), ' + fd.get('posts') + ' post(s) · ' + String(fd.get('territories') || 'France'),
          status: 'pending',
          week: week,
        };
        emp.dealOffers.unshift(off);
        E().respondDealOffer(state, off.id, 'accept', bridge);
        ui.sbrandPitchId = null;
        ui.sbrandTab = 'campaigns';
        bridge.showToast('Partenariat signé avec ' + b.name + ' (+' + bridge.formatCurrency(amt) + ') et synchronisé dans AllDeals & All Forbes !', 'ok');
        bridge.commit(false);
      }
      return true;
    }

    if (form.id === 'igoo-search-form') {
      var q = String(fd.get('q') || '').trim();
      ui.igooQuery = q;
      if (q && emp.igoogleHistory.indexOf(q) === -1) emp.igoogleHistory.unshift(q);
      if (emp.igoogleHistory.length > 10) emp.igoogleHistory = emp.igoogleHistory.slice(0, 10);
      bridge.commit(false);
      return true;
    }

    if (form.id === 'agpt-form') {
      sendGpt(String(fd.get('question') || ''), bridge, state, ui, false);
      return true;
    }

    return false;
  }

  function handleChange(el, bridge, state, ui) {
    if (el && el.id === 'agpt-ctx-chk') {
      ui.agptUseCtx = !!el.checked;
      bridge.renderApp();
      return true;
    }
    return false;
  }

  global.StarzAppsB = {
    IDS: ['starzbrands', 'allforbes', 'igoogle', 'allgpt'],
    render: render,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
    handleChange: handleChange,
  };
})(typeof window !== 'undefined' ? window : globalThis);
