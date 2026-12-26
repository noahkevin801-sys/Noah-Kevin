/* =========================================================================
 * ALL STARZ — Saisons (8 semaines) & Battle Pass 100 % Gratuit (30 niveaux)
 * ES2019 compatible (no optional chaining, no nullish coalescing)
 * AUCUN Battle Pass payant, AUCUNE monnaie premium, AUCUNE transaction réelle.
 * ========================================================================= */
(function (global) {
  'use strict';

  var SEASON_LENGTH_WEEKS = 8;
  var MAX_LEVEL = 30;
  var XP_PER_LEVEL = 100;

  var SEASON_THEMES = [
    { name: 'Ère de l’Ascension', theme: 'Nouvelles voix & percée streaming', accent: '#8b5cf6' },
    { name: 'Nuits de Platine', theme: 'Albums concepts & scène live', accent: '#38bdf8' },
    { name: 'Onde Mondiale', theme: 'Rayonnement radio & expansion', accent: '#10b981' },
    { name: 'Cercle des Icônes', theme: 'Prestige critique & héritage durable', accent: '#f59e0b' },
    { name: 'Éclipse Dorée', theme: 'Créations visuelles & partenariats', accent: '#ec4899' },
  ];

  function buildFreeTiers() {
    var tiers = [];
    for (var lvl = 1; lvl <= MAX_LEVEL; lvl++) {
      var reward;
      if (lvl === 30) {
        reward = { kind: 'badge_cash', label: 'Badge Légende de Saison + 4 500 €', badge: 'Légende de Saison', cash: 4500, repMed: 4 };
      } else if (lvl % 10 === 0) {
        reward = { kind: 'badge_cash', label: 'Badge Palier ' + lvl + ' + ' + (lvl * 120) + ' €', badge: 'Étoile Palier ' + lvl, cash: lvl * 120, repPro: 2 };
      } else if (lvl % 5 === 0) {
        reward = { kind: 'cosmetic', label: 'Cadre de profil cosmétique « Aura N°' + lvl + ' »', cosmetic: 'Aura N°' + lvl, repMed: 2 };
      } else if (lvl % 3 === 0) {
        reward = { kind: 'cash', label: '+' + (250 + lvl * 45) + ' € prime de saison', cash: 250 + lvl * 45 };
      } else if (lvl % 2 === 0) {
        reward = { kind: 'energy', label: '+18 Énergie & +12 Inspiration', energy: 18, inspiration: 12 };
      } else {
        reward = { kind: 'rep', label: '+1 Réputation pro & +1 Médiatique', repPro: 1, repMed: 1 };
      }
      tiers.push({ level: lvl, xpRequired: lvl * XP_PER_LEVEL, reward: reward });
    }
    return tiers;
  }

  var FREE_TIERS = buildFreeTiers();

  function num(v, fb) {
    var n = Number(v);
    return isFinite(n) ? n : (fb || 0);
  }

  function clamp(v, a, b) {
    return Math.max(a, Math.min(b, v));
  }

  function currentSeasonNumber(state) {
    var week = Math.max(1, Math.round(num(state && state.artist && state.artist.weeksActive, 1)));
    return Math.floor((week - 1) / SEASON_LENGTH_WEEKS) + 1;
  }

  function getSeasonMeta(seasonNum) {
    var idx = (Math.max(1, seasonNum) - 1) % SEASON_THEMES.length;
    var base = SEASON_THEMES[idx];
    var startWeek = (seasonNum - 1) * SEASON_LENGTH_WEEKS + 1;
    var endWeek = seasonNum * SEASON_LENGTH_WEEKS;
    return {
      seasonNumber: seasonNum,
      name: 'Saison ' + seasonNum + ' — ' + base.name,
      shortName: 'Saison ' + seasonNum,
      theme: base.theme,
      accent: base.accent,
      startWeek: startWeek,
      endWeek: endWeek,
    };
  }

  function computeSnapshotMetrics(state) {
    var songs = Array.isArray(state && state.songs) ? state.songs : [];
    var released = songs.filter(function (s) { return s && s.released; });
    var totalStreams = Math.max(0, Math.round(num(state && state.artist && state.artist.totalStreams, 0)));
    var concerts = Math.max(0, Math.round(num(state && state.artist && state.artist.concertsPlayed, 0)));
    var emp = (state && state.empire) ? state.empire : {};
    var rotations = (emp.radio && Array.isArray(emp.radio.rotations)) ? emp.radio.rotations.length : 0;
    var deals = Array.isArray(emp.brandDeals) ? emp.brandDeals.length : 0;
    var awards = (emp.awardsExt && Array.isArray(emp.awardsExt.wins)) ? emp.awardsExt.wins.length : 0;
    var certs = released.filter(function (s) { return s.certification && s.certification !== 'none'; }).length;
    var posts = Array.isArray(state && state.socialPosts) ? state.socialPosts.filter(function (p) { return p && p.isPlayer; }).length : 0;
    return {
      releasedCount: released.length,
      totalStreams: totalStreams,
      concertsPlayed: concerts,
      radioRotations: rotations,
      brandDeals: deals,
      awardsWon: awards,
      certifications: certs,
      playerPosts: posts,
    };
  }

  function ensureSeasonState(state) {
    if (!state || typeof state !== 'object') return null;
    if (!state.artist || typeof state.artist !== 'object') state.artist = {};
    var sNum = currentSeasonNumber(state);
    var curMetrics = computeSnapshotMetrics(state);

    if (!state.seasonPass || typeof state.seasonPass !== 'object') {
      state.seasonPass = {
        seasonNumber: sNum,
        xp: 0,
        claimedLevels: [],
        unlockedCosmetics: [],
        earnedBadges: [],
        claimedMissionIds: [],
        baseline: curMetrics,
        history: [],
      };
    }

    var sp = state.seasonPass;
    if (!Array.isArray(sp.claimedLevels)) sp.claimedLevels = [];
    if (!Array.isArray(sp.unlockedCosmetics)) sp.unlockedCosmetics = [];
    if (!Array.isArray(sp.earnedBadges)) sp.earnedBadges = [];
    if (!Array.isArray(sp.claimedMissionIds)) sp.claimedMissionIds = [];
    if (!Array.isArray(sp.history)) sp.history = [];
    if (!sp.baseline || typeof sp.baseline !== 'object') sp.baseline = curMetrics;

    /* Roll over automatically to a new 8-week season while preserving full history */
    if (num(sp.seasonNumber, 1) < sNum) {
      var prevMeta = getSeasonMeta(num(sp.seasonNumber, 1));
      var prevLvl = Math.min(MAX_LEVEL, Math.floor(num(sp.xp, 0) / XP_PER_LEVEL));
      sp.history.unshift({
        seasonNumber: prevMeta.seasonNumber,
        name: prevMeta.name,
        levelReached: prevLvl,
        xp: Math.round(num(sp.xp, 0)),
        claimedCount: sp.claimedLevels.length,
        endedWeek: prevMeta.endWeek,
      });
      if (sp.history.length > 20) sp.history = sp.history.slice(0, 20);
      sp.seasonNumber = sNum;
      sp.xp = 0;
      sp.claimedLevels = [];
      sp.claimedMissionIds = [];
      sp.baseline = curMetrics;
    }

    return sp;
  }

  function getSeasonMissions(state) {
    var sp = ensureSeasonState(state);
    var base = sp.baseline || {};
    var cur = computeSnapshotMetrics(state);
    var defs = [
      { id: 'sm_release_1', title: 'Sortir un morceau cette saison', target: 1, val: Math.max(0, cur.releasedCount - num(base.releasedCount, 0)), xp: 250 },
      { id: 'sm_streams_25k', title: 'Cumuler +25 000 écoutes réelles', target: 25000, val: Math.max(0, cur.totalStreams - num(base.totalStreams, 0)), xp: 350 },
      { id: 'sm_streams_150k', title: 'Cumuler +150 000 écoutes réelles', target: 150000, val: Math.max(0, cur.totalStreams - num(base.totalStreams, 0)), xp: 600 },
      { id: 'sm_social_2', title: 'Publier 2 contenus officiels', target: 2, val: Math.max(0, cur.playerPosts - num(base.playerPosts, 0)), xp: 200 },
      { id: 'sm_radio_1', title: 'Obtenir 1 rotation AllRadio', target: 1, val: Math.max(0, cur.radioRotations - num(base.radioRotations, 0)), xp: 300 },
      { id: 'sm_deal_1', title: 'Signer 1 partenariat Starz Brands', target: 1, val: Math.max(0, cur.brandDeals - num(base.brandDeals, 0)), xp: 400 },
      { id: 'sm_concert_1', title: 'Assurer 1 concert ou date de tournée', target: 1, val: Math.max(0, cur.concertsPlayed - num(base.concertsPlayed, 0)), xp: 350 },
      { id: 'sm_cert_1', title: 'Obtenir 1 nouvelle certification', target: 1, val: Math.max(0, cur.certifications - num(base.certifications, 0)), xp: 500 },
      { id: 'sm_award_1', title: 'Remporter 1 trophée AllAwards', target: 1, val: Math.max(0, cur.awardsWon - num(base.awardsWon, 0)), xp: 550 },
    ];
    return defs.map(function (m) {
      var clampedVal = Math.min(m.target, m.val);
      return {
        id: m.id,
        title: m.title,
        target: m.target,
        progress: clampedVal,
        xp: m.xp,
        completed: m.val >= m.target,
        claimed: sp.claimedMissionIds.indexOf(m.id) !== -1,
      };
    });
  }

  function grantSeasonXp(state, amount) {
    var sp = ensureSeasonState(state);
    if (!sp) return 0;
    var add = Math.max(0, Math.round(num(amount, 0)));
    sp.xp = Math.min(MAX_LEVEL * XP_PER_LEVEL, num(sp.xp, 0) + add);
    return sp.xp;
  }

  function claimMission(state, missionId) {
    var sp = ensureSeasonState(state);
    var m = getSeasonMissions(state).find(function (x) { return x.id === missionId; });
    if (!m || !m.completed || m.claimed) {
      return { ok: false, message: 'Mission non terminée ou déjà réclamée.' };
    }
    sp.claimedMissionIds.push(missionId);
    grantSeasonXp(state, m.xp);
    return { ok: true, message: 'Mission validée ! +' + m.xp + ' XP de saison.' };
  }

  function claimLevelReward(state, level, bridge) {
    var sp = ensureSeasonState(state);
    var lvl = clamp(Math.round(num(level, 0)), 1, MAX_LEVEL);
    var curLvl = Math.min(MAX_LEVEL, Math.floor(num(sp.xp, 0) / XP_PER_LEVEL));
    if (lvl > curLvl) return { ok: false, message: 'Niveau ' + lvl + ' pas encore atteint.' };
    if (sp.claimedLevels.indexOf(lvl) !== -1) return { ok: false, message: 'Récompense déjà récupérée.' };

    var tier = FREE_TIERS[lvl - 1];
    if (!tier) return { ok: false, message: 'Palier introuvable.' };
    var r = tier.reward;
    var week = Math.max(1, Math.round(num(state.artist && state.artist.weeksActive, 1)));

    if (r.cash && r.cash > 0) {
      state.artist.cash = Math.round(num(state.artist.cash, 0) + r.cash);
      state.artist.totalRevenue = Math.round(num(state.artist.totalRevenue, 0) + r.cash);
      if (Array.isArray(state.finances)) {
        state.finances.unshift({
          id: 'fin_sp_' + Date.now() + '_' + lvl,
          week: week,
          label: 'Pass Gratuit Saison ' + sp.seasonNumber + ' (Niv. ' + lvl + ')',
          category: 'event',
          amount: r.cash,
        });
      }
    }
    if (r.energy) {
      var maxE = num(state.artist.maxEnergy, 100);
      state.artist.energy = clamp(num(state.artist.energy, 80) + r.energy, 0, maxE);
    }
    if (r.inspiration) {
      state.artist.inspiration = clamp(num(state.artist.inspiration, 80) + r.inspiration, 0, 100);
    }
    if (r.repPro && state.empire && state.empire.reputation6) {
      state.empire.reputation6.professionnelle = clamp(num(state.empire.reputation6.professionnelle, 50) + r.repPro, 0, 100);
    }
    if (r.repMed && state.empire && state.empire.reputation6) {
      state.empire.reputation6.mediatique = clamp(num(state.empire.reputation6.mediatique, 50) + r.repMed, 0, 100);
    }
    if (r.cosmetic && sp.unlockedCosmetics.indexOf(r.cosmetic) === -1) {
      sp.unlockedCosmetics.push(r.cosmetic);
    }
    if (r.badge && sp.earnedBadges.indexOf(r.badge) === -1) {
      sp.earnedBadges.push(r.badge);
    }

    sp.claimedLevels.push(lvl);
    if (global.StarzEmpireEngine && typeof global.StarzEmpireEngine.pushTimeline === 'function' && (lvl % 10 === 0)) {
      global.StarzEmpireEngine.pushTimeline(state, 'season', 'Palier ' + lvl + ' Saison ' + sp.seasonNumber, r.label, 'Saison');
    }
    return { ok: true, message: 'Palier ' + lvl + ' réclamé : ' + r.label };
  }

  /* Passive weekly progression based on real activity (called once per game week) */
  function tickSeasonWeek(state) {
    if (!state || !state.artist) return;
    ensureSeasonState(state);
    var sp = state.seasonPass;
    var base = sp.baseline || {};
    var cur = computeSnapshotMetrics(state);
    var activeGain = 80;
    if (cur.releasedCount > num(base.releasedCount, 0)) activeGain += 45;
    if (cur.concertsPlayed > num(base.concertsPlayed, 0)) activeGain += 35;
    if (cur.brandDeals > num(base.brandDeals, 0)) activeGain += 35;
    grantSeasonXp(state, activeGain);
  }

  function renderSeasonPanel(bridge, state, ui) {
    var esc = bridge.escapeHtml;
    var sp = ensureSeasonState(state);
    var meta = getSeasonMeta(sp.seasonNumber);
    var week = Math.max(1, Math.round(num(state.artist.weeksActive, 1)));
    var weeksLeft = Math.max(0, meta.endWeek - week + 1);
    var curLvl = Math.min(MAX_LEVEL, Math.floor(num(sp.xp, 0) / XP_PER_LEVEL));
    var xpInLvl = curLvl >= MAX_LEVEL ? XP_PER_LEVEL : (num(sp.xp, 0) % XP_PER_LEVEL);
    var subTab = ui.seasonTab || 'pass'; // pass | missions | history
    var fmtN = function (v) { return global.StarzStats ? global.StarzStats.formatCompact(v) : String(Math.round(num(v, 0))); };

    var missions = getSeasonMissions(state);
    var readyCount = missions.filter(function (m) { return m.completed && !m.claimed; }).length;

    var body = '';
    if (subTab === 'missions') {
      body = '<div class="emp-list">' + missions.map(function (m) {
        var pct = Math.min(100, Math.round((m.progress / Math.max(1, m.target)) * 100));
        return [
          '<div class="emp-mini-card emp-stack">',
          '  <div class="emp-row-between"><strong>' + esc(m.title) + '</strong><span class="mono emp-meta">+' + m.xp + ' XP</span></div>',
          '  <div class="emp-bar"><div class="emp-bar-fill" style="width:' + pct + '%;background:' + meta.accent + '"></div></div>',
          '  <div class="emp-row-between">',
          '    <span class="emp-sub mono">' + fmtN(m.progress) + ' / ' + fmtN(m.target) + '</span>',
          (m.claimed
            ? '<span class="emp-meta">Réclamé ✓</span>'
            : (m.completed
              ? '<button type="button" class="emp-btn-primary" data-action="sea-claim-mission" data-id="' + esc(m.id) + '">Valider (+' + m.xp + ' XP)</button>'
              : '<span class="emp-sub">En cours</span>')),
          '  </div>',
          '</div>',
        ].join('');
      }).join('') + '</div>';
    } else if (subTab === 'history') {
      var hist = sp.history || [];
      body = [
        '<div class="emp-stack">',
        '  <div class="emp-mini-card emp-stack">',
        '    <div class="emp-eyebrow">Cosmétiques & Badges obtenus</div>',
        '    <div class="emp-sub">' + ((sp.earnedBadges.concat(sp.unlockedCosmetics)).length ? esc(sp.earnedBadges.concat(sp.unlockedCosmetics).join(' · ')) : 'Aucun badge ou cosmétique débloqué pour le moment.') + '</div>',
        '  </div>',
        (hist.length ? hist.map(function (h) {
          return '<div class="emp-list-row"><span><strong>' + esc(h.name) + '</strong> · Niv. ' + h.levelReached + '/' + MAX_LEVEL + '</span><span class="mono emp-meta">' + h.claimedCount + ' récomp.</span></div>';
        }).join('') : '<div class="emp-empty">Aucune saison terminée pour l’instant. Chaque saison dure 8 semaines.</div>'),
        '</div>',
      ].join('');
    } else {
      body = '<div class="emp-list">' + FREE_TIERS.map(function (t) {
        var reached = t.level <= curLvl;
        var claimed = sp.claimedLevels.indexOf(t.level) !== -1;
        return [
          '<div class="emp-item" style="' + (reached ? ('border-color:' + meta.accent + ';') : 'opacity:0.7;') + '">',
          '  <div>',
          '    <strong>Niv. ' + t.level + '</strong> <span class="emp-meta">· Gratuit</span>',
          '    <div class="emp-sub">' + esc(t.reward.label) + '</div>',
          '  </div>',
          (claimed
            ? '<span class="emp-meta mono">Réclamé ✓</span>'
            : (reached
              ? '<button type="button" class="emp-btn-primary" data-action="sea-claim-lvl" data-lvl="' + t.level + '">Récupérer</button>'
              : '<span class="emp-sub mono">' + t.xpRequired + ' XP</span>')),
          '</div>',
        ].join('');
      }).join('') + '</div>';
    }

    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head">',
      '    <div>',
      '      <div class="emp-eyebrow" style="color:' + meta.accent + '">SAISON ' + meta.seasonNumber + ' · 100 % GRATUIT</div>',
      '      <h3>' + esc(meta.name) + '</h3>',
      '      <div class="emp-sub">' + esc(meta.theme) + ' · Sem. ' + meta.startWeek + '–' + meta.endWeek + ' (' + weeksLeft + ' sem. restante' + (weeksLeft > 1 ? 's' : '') + ')</div>',
      '    </div>',
      '    <span class="mono emp-meta">Niv. ' + curLvl + '/' + MAX_LEVEL + '</span>',
      '  </div>',
      '  <div class="emp-bar"><div class="emp-bar-fill" style="width:' + Math.round((xpInLvl / XP_PER_LEVEL) * 100) + '%;background:' + meta.accent + '"></div></div>',
      '  <div class="emp-sub mono">' + xpInLvl + ' / ' + XP_PER_LEVEL + ' XP vers le niveau ' + Math.min(MAX_LEVEL, curLvl + 1) + ' · Total ' + sp.xp + ' XP · Aucune formule payante</div>',
      '  <div class="emp-launcher-actions">',
      '    <button type="button" class="' + (subTab === 'pass' ? 'emp-btn-primary' : 'emp-btn') + '" data-action="sea-tab" data-tab="pass">Pass Gratuit (30)</button>',
      '    <button type="button" class="' + (subTab === 'missions' ? 'emp-btn-primary' : 'emp-btn') + '" data-action="sea-tab" data-tab="missions">Missions' + (readyCount ? ' (' + readyCount + ')' : '') + '</button>',
      '    <button type="button" class="' + (subTab === 'history' ? 'emp-btn-primary' : 'emp-btn') + '" data-action="sea-tab" data-tab="history">Historique</button>',
      '  </div>',
      body,
      '</div>',
    ].join('');
  }

  function handleAction(action, target, bridge, state, ui) {
    if (!action || action.indexOf('sea-') !== 0) return false;
    var res = null;
    if (action === 'sea-tab') {
      ui.seasonTab = target.getAttribute('data-tab') || 'pass';
      bridge.renderApp();
      return true;
    }
    if (action === 'sea-claim-mission') {
      res = claimMission(state, target.getAttribute('data-id'));
    } else if (action === 'sea-claim-lvl') {
      res = claimLevelReward(state, Number(target.getAttribute('data-lvl') || 0), bridge);
    }
    if (res) {
      bridge.showToast(res.message, res.ok ? 'ok' : 'warn');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  global.StarzSeasons = {
    SEASON_LENGTH_WEEKS: SEASON_LENGTH_WEEKS,
    MAX_LEVEL: MAX_LEVEL,
    XP_PER_LEVEL: XP_PER_LEVEL,
    FREE_TIERS: FREE_TIERS,
    currentSeasonNumber: currentSeasonNumber,
    getSeasonMeta: getSeasonMeta,
    ensureSeasonState: ensureSeasonState,
    getSeasonMissions: getSeasonMissions,
    grantSeasonXp: grantSeasonXp,
    claimMission: claimMission,
    claimLevelReward: claimLevelReward,
    tickSeasonWeek: tickSeasonWeek,
    renderSeasonPanel: renderSeasonPanel,
    handleAction: handleAction,
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = global.StarzSeasons;
  }
})(typeof window !== 'undefined' ? window : globalThis);
