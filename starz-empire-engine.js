(function (global) {
  'use strict';

  function D() { return global.StarzEmpireData; }

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function num(v, fallback) {
    var n = Number(v);
    return isFinite(n) ? n : (fallback || 0);
  }

  function uid(prefix) {
    return prefix + '_' + Date.now() + '_' + Math.floor(Math.random() * 10000);
  }

  function ensureArray(val) {
    return Array.isArray(val) ? val : [];
  }

  function calcDefaultDna(state) {
    var g = (state && state.artist && state.artist.genre) ? state.artist.genre : 'pop';
    var base = {
      primaryGenre: g,
      secondaryGenre: g === 'pop' ? 'rnb' : (g === 'rap' ? 'trap' : 'electro'),
      signatureName: 'Signature ' + (g.charAt(0).toUpperCase() + g.slice(1)) + ' Nocturne',
      warmth: 62,
      aggression: g === 'rap' || g === 'trap' ? 74 : 42,
      innovation: 58,
      mainstream: 64,
      coherence: 76,
      history: [],
    };
    return base;
  }

  function ensureEmpireState(state) {
    if (!state || typeof state !== 'object') return null;
    if (!state.artist || typeof state.artist !== 'object') state.artist = {};
    if (!state.empire || typeof state.empire !== 'object') state.empire = {};
    var emp = state.empire;
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var day = Math.max(0, num(state.artist.dayOffset, 0));

    // 1. Studio DNA
    if (!emp.dna || typeof emp.dna !== 'object') emp.dna = calcDefaultDna(state);
    if (!Array.isArray(emp.dna.history)) emp.dna.history = [];

    // 2. Album Universe
    if (!Array.isArray(emp.universes)) emp.universes = [];

    // 3. Producer Legacy extensions (tracks custom stats / legacy XP per producer id)
    if (!emp.producerLegacy || typeof emp.producerLegacy !== 'object') emp.producerLegacy = {};

    // 4. Unreleased Vault
    if (!Array.isArray(emp.vault)) emp.vault = [];

    // 5. Music Experiment Lab
    if (!Array.isArray(emp.experiments)) emp.experiments = [];

    // 6. Industry Influence
    if (!emp.influence || typeof emp.influence !== 'object') {
      emp.influence = {
        labelName: (state.artist.stageName || 'Artiste') + ' Records',
        labelLevel: 1,
        labelValue: 25000,
        score: Math.min(100, Math.round(num(state.artist.fame, 10) * 0.6 + 8)),
        backedArtists: [],
        collectiveProjects: [],
        trendPushGenre: state.artist.genre || 'pop',
      };
    }
    if (!Array.isArray(emp.influence.backedArtists)) emp.influence.backedArtists = [];
    if (!Array.isArray(emp.influence.collectiveProjects)) emp.influence.collectiveProjects = [];

    // 7. Project Autopsy
    if (!Array.isArray(emp.autopsies)) emp.autopsies = [];

    // 8. Secret Collaborations
    if (!Array.isArray(emp.secretCollabs)) emp.secretCollabs = [];

    // 9. Artistic Reinvention
    if (!emp.reinvention || typeof emp.reinvention !== 'object') {
      emp.reinvention = { activeEra: 'Ère Fondatrice', eras: [], lastShiftWeek: 0 };
    }
    if (!Array.isArray(emp.reinvention.eras)) emp.reinvention.eras = [];

    // 10. Music Industry Archive
    if (!Array.isArray(emp.archive) || emp.archive.length === 0) {
      emp.archive = D().INDUSTRY_ARCHIVE_SEED.map(function (it) {
        return Object.assign({}, it, { isPlayer: false });
      });
    }

    // 11. Contract Intelligence
    if (!Array.isArray(emp.contracts)) emp.contracts = [];

    // 12. Creative Crisis
    if (!emp.pendingCrisis) emp.pendingCrisis = null;
    if (!Array.isArray(emp.crisisHistory)) emp.crisisHistory = [];

    // 13. Project Genesis Wizard draft
    if (!emp.genesisDraft || typeof emp.genesisDraft !== 'object') {
      emp.genesisDraft = {
        step: 1,
        title: '',
        format: 'album',
        genre: state.artist.genre || 'pop',
        theme: 'Renaissance nocturne',
        mood: 'Ambitieux',
        targetBudget: 8500,
        producerId: 'prod_luna',
        promoPlan: 'multi_canal',
        trackCount: 8,
        releaseWeek: week + 4,
      };
    }

    // 14. Career Timeline
    if (!Array.isArray(emp.timeline)) {
      emp.timeline = [
        {
          id: 'tl_debut',
          week: 1,
          day: 0,
          kind: 'debut',
          title: 'Début de carrière de ' + (state.artist.stageName || 'Artiste'),
          detail: 'Premiers pas dans l’industrie musicale (' + (state.artist.genre || 'pop') + ').',
          impact: 'Fondation',
        },
      ];
    }

    // 15. Market Intelligence (weekly genre shifts)
    if (!emp.market || typeof emp.market !== 'object' || !Array.isArray(emp.market.genres)) {
      emp.market = {
        lastWeek: week,
        genres: [
          { id: 'pop', name: 'Pop', share: 24, trend: 2, status: 'Populaire' },
          { id: 'rap', name: 'Rap / Hip-Hop', share: 26, trend: 3, status: 'Dominant' },
          { id: 'rnb', name: 'R&B / Soul', share: 13, trend: 1, status: 'Stable' },
          { id: 'afro', name: 'Afrobeats', share: 11, trend: 5, status: 'Émergent' },
          { id: 'electro', name: 'Électro', share: 14, trend: 0, status: 'Stable' },
          { id: 'indie', name: 'Indie / Alt', share: 7, trend: -1, status: 'Niche' },
          { id: 'rock', name: 'Rock', share: 5, trend: -2, status: 'En déclin' },
        ],
      };
    }

    // 16. Artist Management Board (6 executive roles)
    if (!emp.board || typeof emp.board !== 'object') emp.board = {};

    // 17. Music Rights Empire
    if (!emp.rights || typeof emp.rights !== 'object') {
      emp.rights = {
        ownedMasterPct: 100,
        ownedPublishingPct: 100,
        acquiredCatalogs: [],
        licenses: [],
        totalRoyaltiesEarned: 0,
      };
    }
    if (!Array.isArray(emp.rights.acquiredCatalogs)) emp.rights.acquiredCatalogs = [];
    if (!Array.isArray(emp.rights.licenses)) emp.rights.licenses = [];
    if (!Array.isArray(emp.rights.history)) emp.rights.history = [];

    // 18. Global Market Expansion
    if (!emp.territories || typeof emp.territories !== 'object') {
      emp.territories = {};
      D().GLOBAL_TERRITORIES.forEach(function (t) {
        emp.territories[t.id] = {
          unlocked: t.id === 'france',
          presence: t.id === 'france' ? 52 : 6,
          demand: t.baseDemand,
          listeners: t.id === 'france' ? Math.round(num(state.artist.monthlyListeners, 0) * 0.85) : 0,
          promoRuns: 0,
        };
      });
    }

    // 19. Brand Partnerships & AllDeals
    if (!Array.isArray(emp.brandDeals)) emp.brandDeals = [];
    if (!Array.isArray(emp.brandHistory)) emp.brandHistory = [];
    if (!Array.isArray(emp.dealOffers)) emp.dealOffers = buildInitialDealOffers(state, week);
    if (!emp.publicPosture || ['accessible', 'discret', 'mysterieux', 'provocateur'].indexOf(emp.publicPosture) === -1) {
      emp.publicPosture = 'accessible';
    }

    // 20. Career Strategy Planner
    if (!Array.isArray(emp.planner)) emp.planner = [];

    // 21. Industry Reputation 6-axis
    var baseRep = clamp(Math.round(num(state.artist.reputation, 50)), 10, 100);
    if (!emp.reputation6 || typeof emp.reputation6 !== 'object') {
      emp.reputation6 = {
        artistique: baseRep,
        commerciale: clamp(baseRep - 4, 5, 100),
        professionnelle: clamp(baseRep + 2, 5, 100),
        mediatique: clamp(Math.round((baseRep + num(state.artist.fame, 10)) / 2), 5, 100),
        internationale: clamp(Math.round(num(state.artist.fame, 10) * 0.7 + 10), 5, 100),
        entrepreneuriale: clamp(baseRep - 6, 5, 100),
      };
    }

    // 22. Catalog Revival
    if (!Array.isArray(emp.revivals)) emp.revivals = [];

    // 23. Executive KPI Snapshots
    if (!Array.isArray(emp.kpiHistory)) {
      emp.kpiHistory = [{
        week: week,
        day: day,
        revenue: Math.round(num(state.artist.totalRevenue, 0)),
        expenses: Math.round(num(state.artist.totalExpenses, 0)),
        cash: Math.round(num(state.artist.cash, 0)),
        fans: Math.round(num(state.artist.fans, 0)),
      }];
    }

    // 24. Legacy Impact
    if (!emp.legacy || typeof emp.legacy !== 'object') {
      emp.legacy = { score: 0, tier: 'Émergent', milestones: [] };
    }

    // App-specific persistent states
    if (!emp.tune || typeof emp.tune !== 'object') {
      emp.tune = { likedIds: [], playlists: [{ id: 'pl_fav', name: 'Sélection All Starz', songIds: [] }], nowPlayingId: null, playing: false };
    }
    if (!Array.isArray(emp.tune.likedIds)) emp.tune.likedIds = [];
    if (!Array.isArray(emp.tune.playlists)) emp.tune.playlists = [];

    if (!emp.radio || typeof emp.radio !== 'object') {
      emp.radio = { rotations: [], totalAirplay: 0, lastWeekBoost: 0 };
    }
    if (!Array.isArray(emp.radio.rotations)) emp.radio.rotations = [];

    if (!emp.awardsExt || typeof emp.awardsExt !== 'object') {
      emp.awardsExt = { nominations: [], wins: [], history: [], lastCeremonyWeek: 0 };
    }
    if (!Array.isArray(emp.awardsExt.nominations)) emp.awardsExt.nominations = [];
    if (!Array.isArray(emp.awardsExt.wins)) emp.awardsExt.wins = [];
    if (!Array.isArray(emp.awardsExt.history)) emp.awardsExt.history = [];

    if (!emp.industryNet || typeof emp.industryNet !== 'object') {
      emp.industryNet = {
        connectedIds: ['pro_1'],
        posts: [
          {
            id: 'ind_p1',
            author: 'Laurent Vassal',
            role: 'Directeur A&R · Horizon Records',
            text: 'Le marché récompense les univers d’album cohérents et les sorties avec une vraie signature sonore. Les catalogues indépendants gagnent en valorisation.',
            likes: 42,
            week: week,
          },
          {
            id: 'ind_p2',
            author: 'Yuki Tanaka',
            role: 'Curatrice · Alltify Global',
            text: 'L’Afro-pop et les fusions électro-R&B enregistrent la meilleure rétention sur 30 jours dans les playlists éditoriales.',
            likes: 67,
            week: week,
          },
        ],
        messages: [],
      };
    }

    if (!emp.igoogleHistory) emp.igoogleHistory = ['AllCharts Top 10', 'Maison Noir Paris'];
    if (!emp.snap || typeof emp.snap !== 'object') {
      emp.snap = {
        stories: [
          { id: 'sn_1', author: 'Kaelen', caption: 'Late night mix in Paris studio', mood: 'Studio', expiresWeek: week + 1, views: 1240, isPlayer: false },
          { id: 'sn_2', author: 'Naya', caption: 'Soundcheck Arena London', mood: 'Live', expiresWeek: week + 1, views: 2890, isPlayer: false },
        ],
        archive: [],
        friends: ['Kaelen', 'Naya', 'Solana', 'Devon Brooks'],
        messages: [{ id: 'sm_1', with: 'Kaelen', from: 'Kaelen', text: 'Chaud pour un extrait secret cette semaine ?', week: week }],
      };
    }

    if (!Array.isArray(emp.allgptChats) || emp.allgptChats.length === 0) {
      emp.allgptChats = [{
        id: 'gpt_welcome',
        title: 'Stratégie de carrière',
        module: 'career',
        createdAt: Date.now(),
        messages: [],
      }];
    }
    if (!emp.allgptActiveId) emp.allgptActiveId = emp.allgptChats[0].id;

    // Seed an initial deal if completely empty
    if (emp.dealOffers.length === 0 && emp.brandDeals.length === 0) {
      emp.dealOffers = buildInitialDealOffers(state, week);
    }

    recomputeLegacyScore(state);
    return emp;
  }

  function buildInitialDealOffers(state, week) {
    var fame = num(state.artist && state.artist.fame, 10);
    return [
      {
        id: uid('deal'),
        kind: 'brand',
        brandId: 'brd_kinetix_wear',
        partner: 'Kinetix Street',
        title: 'Capsule Streetwear & Drop Fans',
        amount: Math.round(9500 + fame * 140),
        durationWeeks: 6,
        obligations: '2 posts AllGram + mention tournée',
        status: 'pending',
        week: week,
      },
      {
        id: uid('deal'),
        kind: 'sync',
        partner: 'Aurora Audio',
        title: 'Licence Sync Publicité Audio',
        amount: Math.round(12000 + fame * 190),
        durationWeeks: 8,
        obligations: 'Droits non exclusifs sur 1 single',
        status: 'pending',
        week: week,
      },
      {
        id: uid('deal'),
        kind: 'distribution',
        partner: 'Horizon Records',
        title: 'Avance Distribution Europe',
        amount: Math.round(18000 + fame * 260),
        durationWeeks: 12,
        obligations: 'Partage 18% streaming sur 1 projet',
        royaltySharePct: 18,
        status: 'pending',
        week: week,
      },
    ];
  }

  function pushTimeline(state, kind, title, detail, impact) {
    var emp = ensureEmpireState(state);
    emp.timeline.unshift({
      id: uid('tl'),
      week: Math.max(1, num(state.artist.weeksActive, 1)),
      day: Math.max(0, num(state.artist.dayOffset, 0)),
      kind: kind || 'event',
      title: title || 'Événement',
      detail: detail || '',
      impact: impact || 'Carrière',
    });
    if (emp.timeline.length > 80) emp.timeline = emp.timeline.slice(0, 80);
  }

  function pushArchive(state, kind, title, impact) {
    var emp = ensureEmpireState(state);
    emp.archive.unshift({
      id: uid('arch'),
      year: 2026 + Math.floor(num(state.artist.weeksActive, 1) / 52),
      kind: kind || 'record',
      title: title,
      artist: state.artist.stageName || 'Artiste',
      impact: impact || '',
      isPlayer: true,
    });
    if (emp.archive.length > 60) emp.archive = emp.archive.slice(0, 60);
  }

  function getExecutiveBonuses(state) {
    var emp = ensureEmpireState(state);
    var res = { revMult: 1, qualityBonus: 0, costReductionPct: 0, streamMult: 1, repMult: 1, tourMult: 1, totalSalary: 0, count: 0 };
    var roles = D().EXECUTIVE_ROLES;
    roles.forEach(function (r) {
      var hired = emp.board[r.id];
      if (!hired) return;
      res.count += 1;
      res.totalSalary += num(hired.salary, 0);
      var sk = num(hired.skill, 70) / 100;
      if (r.id === 'manager') res.revMult += 0.08 * sk;
      if (r.id === 'art_director') res.qualityBonus += Math.round(5 * sk);
      if (r.id === 'cfo') res.costReductionPct += Math.round(11 * sk);
      if (r.id === 'marketing') res.streamMult += 0.14 * sk;
      if (r.id === 'comms') res.repMult += 0.16 * sk;
      if (r.id === 'touring') res.tourMult += 0.18 * sk;
    });
    return res;
  }

  function addCash(state, bridge, amount, label, category) {
    var amt = Math.round(num(amount, 0));
    state.artist.cash = Math.max(0, Math.round(num(state.artist.cash, 0) + amt));
    if (amt > 0) state.artist.totalRevenue = Math.round(num(state.artist.totalRevenue, 0) + amt);
    if (amt < 0) state.artist.totalExpenses = Math.round(num(state.artist.totalExpenses, 0) + Math.abs(amt));
    if (bridge && typeof bridge.addFinanceEntry === 'function') {
      state.finances = bridge.addFinanceEntry(state.finances || [], {
        week: Math.max(1, num(state.artist.weeksActive, 1)),
        label: label || 'Opération Empire',
        category: category || (amt >= 0 ? 'empire' : 'studio'),
        amount: amt,
      });
    }
  }

  function adjustReputation6(state, deltas) {
    var emp = ensureEmpireState(state);
    var bon = getExecutiveBonuses(state);
    Object.keys(deltas || {}).forEach(function (k) {
      if (typeof emp.reputation6[k] === 'number') {
        var raw = num(deltas[k], 0);
        var scaled = raw > 0 ? Math.round(raw * bon.repMult) : raw;
        emp.reputation6[k] = clamp(emp.reputation6[k] + scaled, 0, 100);
      }
    });
    var vals = ['artistique', 'commerciale', 'professionnelle', 'mediatique', 'internationale', 'entrepreneuriale'].map(function (k) { return emp.reputation6[k]; });
    var avg = Math.round(vals.reduce(function (a, b) { return a + b; }, 0) / vals.length);
    state.artist.reputation = clamp(avg, 0, 100);
  }

  function computeCatalogValue(state) {
    var emp = ensureEmpireState(state);
    var songs = ensureArray(state.songs);
    var songVal = songs.reduce(function (sum, s) {
      var streams = num(s.totalStreams, 0);
      var q = num(s.quality, 55);
      return sum + Math.round(streams * 0.012 + (s.released ? q * 18 : q * 6));
    }, 0);
    var rightsMult = (num(emp.rights.ownedMasterPct, 100) * 0.65 + num(emp.rights.ownedPublishingPct, 100) * 0.35) / 100;
    var acqVal = emp.rights.acquiredCatalogs.reduce(function (sum, c) { return sum + num(c.value, 0); }, 0);
    return Math.round(songVal * rightsMult + acqVal);
  }

  function recomputeLegacyScore(state) {
    if (!state || !state.empire) return 0;
    var emp = state.empire;
    var songs = ensureArray(state.songs).filter(function (s) { return s.released; });
    var certs = songs.filter(function (s) { return s.certification && s.certification !== 'none'; }).length;
    var totalStreams = num(state.artist && state.artist.totalStreams, 0);
    var wins = emp.awardsExt ? ensureArray(emp.awardsExt.wins).length : 0;
    var inf = emp.influence ? num(emp.influence.score, 0) : 0;
    var score = Math.round(
      Math.min(250, totalStreams / 45000) +
      certs * 18 +
      wins * 35 +
      inf * 1.4 +
      ensureArray(emp.revivals).length * 10 +
      Math.min(80, num(state.artist && state.artist.weeksActive, 1) * 1.5)
    );
    var tier = score >= 500 ? 'Légende Mondiale' : (score >= 300 ? 'Icône Culturelle' : (score >= 160 ? 'Poids Lourd' : (score >= 70 ? 'Artiste Confirmé' : 'Émergent')));
    emp.legacy.score = score;
    emp.legacy.tier = tier;
    return score;
  }

  // 1. Studio DNA update
  function updateStudioDna(state, bridge, payload) {
    var emp = ensureEmpireState(state);
    var prev = Object.assign({}, emp.dna);
    if (payload.signatureName) emp.dna.signatureName = String(payload.signatureName).trim().slice(0, 60);
    if (payload.primaryGenre) emp.dna.primaryGenre = payload.primaryGenre;
    if (payload.secondaryGenre) emp.dna.secondaryGenre = payload.secondaryGenre;
    emp.dna.warmth = clamp(num(payload.warmth, emp.dna.warmth), 0, 100);
    emp.dna.aggression = clamp(num(payload.aggression, emp.dna.aggression), 0, 100);
    emp.dna.innovation = clamp(num(payload.innovation, emp.dna.innovation), 0, 100);
    emp.dna.mainstream = clamp(num(payload.mainstream, emp.dna.mainstream), 0, 100);
    // Coherence drops slightly on radical shifts, rewards focused identity
    var drift = Math.abs(emp.dna.warmth - prev.warmth) + Math.abs(emp.dna.aggression - prev.aggression) + Math.abs(emp.dna.innovation - prev.innovation);
    emp.dna.coherence = clamp(Math.round(prev.coherence + (drift > 80 ? -6 : (drift < 35 ? 4 : 1))), 25, 100);
    emp.dna.history.unshift({
      id: uid('dna'),
      week: Math.max(1, num(state.artist.weeksActive, 1)),
      signature: emp.dna.signatureName,
      genre: emp.dna.primaryGenre + ' / ' + emp.dna.secondaryGenre,
      coherence: emp.dna.coherence,
    });
    if (emp.dna.history.length > 20) emp.dna.history = emp.dna.history.slice(0, 20);
    adjustReputation6(state, { artistique: emp.dna.coherence >= 75 ? 2 : 0 });
    return { ok: true, message: 'Studio DNA mis à jour (cohérence ' + emp.dna.coherence + '/100).' };
  }

  // 2. Album Universe
  function saveAlbumUniverse(state, payload) {
    var emp = ensureEmpireState(state);
    var title = String(payload.title || '').trim().slice(0, 60);
    if (!title) return { ok: false, message: 'Indique un titre d’univers.' };
    var daBonus = getExecutiveBonuses(state).qualityBonus;
    var coherence = clamp(Math.round(62 + (payload.theme ? 10 : 0) + (payload.artDirection ? 10 : 0) + (payload.palette ? 8 : 0) + daBonus), 40, 100);
    var rec = {
      id: uid('univ'),
      title: title,
      concept: String(payload.concept || '').trim().slice(0, 180),
      theme: String(payload.theme || 'Nuit urbaine').trim().slice(0, 60),
      mood: String(payload.mood || 'Intense').trim().slice(0, 40),
      artDirection: String(payload.artDirection || 'Minimalisme architectural').trim().slice(0, 90),
      palette: String(payload.palette || '#0f172a').slice(0, 16),
      promoAngle: String(payload.promoAngle || 'Teasing mystère').trim().slice(0, 80),
      coherence: coherence,
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    };
    emp.universes.unshift(rec);
    adjustReputation6(state, { artistique: 2, mediatique: 1 });
    pushTimeline(state, 'universe', 'Univers d’album : ' + title, rec.theme + ' · Cohérence ' + coherence + '/100', 'Direction artistique');
    return { ok: true, message: 'Univers « ' + title + ' » créé (cohérence ' + coherence + '/100).', universe: rec };
  }

  // 4. Unreleased Vault
  function addVaultTrack(state, payload) {
    var emp = ensureEmpireState(state);
    var title = String(payload.title || '').trim().slice(0, 60);
    if (!title) return { ok: false, message: 'Titre requis pour le Coffre.' };
    var item = {
      id: uid('vlt'),
      title: title,
      genre: payload.genre || state.artist.genre || 'pop',
      status: payload.status || 'Démo archivée',
      producer: payload.producer || 'Auto-produit',
      collab: payload.collab || '',
      progress: clamp(num(payload.progress, 48), 10, 100),
      reason: String(payload.reason || 'Conservé pour la bonne ère').trim().slice(0, 100),
      version: 'v1',
      week: Math.max(1, num(state.artist.weeksActive, 1)),
      quality: clamp(num(payload.quality, 68), 35, 98),
    };
    emp.vault.unshift(item);
    return { ok: true, message: '« ' + title + ' » archivé dans le Coffre.', item: item };
  }

  function advanceVaultTrack(state, vaultId, mode, bridge) {
    var emp = ensureEmpireState(state);
    var it = emp.vault.find(function (v) { return v.id === vaultId; });
    if (!it) return { ok: false, message: 'Morceau introuvable.' };
    if (mode === 'work') {
      if (num(state.artist.cash, 0) < 600) return { ok: false, message: '600 € requis pour reprendre le morceau.' };
      addCash(state, bridge, -600, 'Reprise Coffre : ' + it.title, 'studio');
      it.progress = clamp(it.progress + 28, 0, 100);
      it.quality = clamp(it.quality + 6, 0, 99);
      it.version = 'v' + (parseInt((it.version || 'v1').slice(1), 10) + 1);
      it.status = it.progress >= 100 ? 'Prêt à sortir' : 'En révision';
      return { ok: true, message: '« ' + it.title + ' » passe en ' + it.version + ' (' + it.progress + '%).' };
    }
    if (mode === 'release') {
      var newSong = {
        id: uid('song'),
        title: it.title,
        genre: it.genre,
        quality: Math.max(it.quality, 60),
        released: true,
        releaseWeek: Math.max(1, num(state.artist.weeksActive, 1)),
        totalStreams: Math.round(12000 + it.quality * 420 + num(state.artist.fans, 0) * 0.4),
        weeklyStreams: Math.round(6500 + it.quality * 160),
        dailyStreams: Math.round(950 + it.quality * 22),
        bestWeekStreams: Math.round(6500 + it.quality * 160),
        streamHistory: [],
        revenueEarned: 0,
        certification: 'none',
        fromVault: true,
      };
      state.songs.unshift(newSong);
      state.artist.totalStreams = num(state.artist.totalStreams, 0) + newSong.totalStreams;
      emp.vault = emp.vault.filter(function (v) { return v.id !== vaultId; });
      pushTimeline(state, 'release', 'Sortie du Coffre : ' + it.title, 'Version ' + it.version + ' · Qualité ' + newSong.quality + '/100', 'Catalogue');
      adjustReputation6(state, { artistique: 2, mediatique: 2 });
      generateAutopsyForSong(state, newSong);
      return { ok: true, message: '« ' + it.title + ' » est sorti depuis le Coffre sur Alltify !' };
    }
    return { ok: false, message: 'Action inconnue.' };
  }

  // 5. Music Experiment Lab
  function runExperiment(state, presetId, bridge) {
    var emp = ensureEmpireState(state);
    var p = D().EXPERIMENT_PRESETS.find(function (x) { return x.id === presetId; });
    if (!p) return { ok: false, message: 'Protocole introuvable.' };
    if (num(state.artist.cash, 0) < p.cost) return { ok: false, message: p.cost + ' € requis pour cette expérience.' };
    addCash(state, bridge, -p.cost, 'Labo musical : ' + p.title, 'studio');
    var dnaInn = num(emp.dna.innovation, 55);
    var roll = ((num(state.artist.dayOffset, 0) * 17 + emp.experiments.length * 31 + dnaInn) % 100);
    var success = roll >= Math.max(12, p.risk - Math.round(dnaInn * 0.25));
    var outcome = success
      ? 'Percée créative : +innovation DNA et nouveau son prêt.'
      : 'Réception mitigée : expérience polarisante mais formatrice.';
    emp.dna.innovation = clamp(emp.dna.innovation + (success ? 8 : 3), 0, 100);
    emp.dna.coherence = clamp(emp.dna.coherence + (success ? 3 : -4), 25, 100);
    if (success) {
      adjustReputation6(state, { artistique: 4, mediatique: 2 });
      emp.influence.score = clamp(emp.influence.score + 4, 0, 100);
    } else {
      adjustReputation6(state, { artistique: 1, commerciale: -1 });
    }
    var rec = {
      id: uid('exp'),
      presetId: p.id,
      title: p.title,
      arrangement: p.arrangement,
      cost: p.cost,
      success: success,
      outcome: outcome,
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    };
    emp.experiments.unshift(rec);
    return { ok: true, message: outcome, experiment: rec };
  }

  // 6. Industry Influence
  function runInfluenceAction(state, mode, payload, bridge) {
    var emp = ensureEmpireState(state);
    var inf = emp.influence;
    if (mode === 'upgrade_label') {
      var cost = 15000 * inf.labelLevel;
      if (num(state.artist.cash, 0) < cost) return { ok: false, message: cost + ' € requis.' };
      addCash(state, bridge, -cost, 'Expansion label ' + inf.labelName, 'empire');
      inf.labelLevel += 1;
      inf.labelValue = Math.round(inf.labelValue * 1.85 + cost * 0.9);
      inf.score = clamp(inf.score + 8, 0, 100);
      adjustReputation6(state, { entrepreneuriale: 5, professionnelle: 3 });
      pushTimeline(state, 'label', 'Label niveau ' + inf.labelLevel + ' : ' + inf.labelName, 'Valorisation portée à ' + inf.labelValue + ' €', 'Industrie');
      return { ok: true, message: inf.labelName + ' passe au niveau ' + inf.labelLevel + ' !' };
    }
    if (mode === 'back_artist') {
      var name = String((payload && payload.name) || 'Talent Émergent').trim().slice(0, 40);
      var fund = 5000;
      if (num(state.artist.cash, 0) < fund) return { ok: false, message: fund + ' € requis pour financer un talent.' };
      addCash(state, bridge, -fund, 'Financement artiste : ' + name, 'empire');
      inf.backedArtists.unshift({ id: uid('ba'), name: name, invested: fund, status: 'En développement', week: Math.max(1, num(state.artist.weeksActive, 1)) });
      inf.score = clamp(inf.score + 6, 0, 100);
      inf.labelValue += 8500;
      adjustReputation6(state, { entrepreneuriale: 3, professionnelle: 4 });
      return { ok: true, message: name + ' rejoint l’écurie ' + inf.labelName + '.' };
    }
    if (mode === 'push_trend') {
      var g = (payload && payload.genre) || state.artist.genre || 'pop';
      var tCost = 3500;
      if (num(state.artist.cash, 0) < tCost) return { ok: false, message: tCost + ' € requis.' };
      addCash(state, bridge, -tCost, 'Campagne d’influence tendance : ' + g, 'marketing');
      inf.trendPushGenre = g;
      inf.score = clamp(inf.score + 4, 0, 100);
      var gm = emp.market.genres.find(function (x) { return x.id === g; });
      if (gm) {
        gm.trend = clamp(gm.trend + 3, -5, 10);
        gm.share = clamp(gm.share + 2, 3, 45);
        gm.status = 'En hausse';
      }
      return { ok: true, message: 'Ton influence pousse la tendance ' + g.toUpperCase() + ' dans le marché.' };
    }
    return { ok: false, message: 'Action invalide.' };
  }

  // 7. Project Autopsy (derived strictly from real game data)
  function generateAutopsyForSong(state, song) {
    var emp = ensureEmpireState(state);
    if (!song) return null;
    var existing = emp.autopsies.find(function (a) { return a.songId === song.id; });
    if (existing) return existing;
    var streams = num(song.totalStreams, 0);
    var quality = num(song.quality, 60);
    var revenue = Math.round(num(song.revenueEarned, streams * 0.0034));
    var estimatedCost = Math.round(1400 + quality * 28);
    var profit = revenue - estimatedCost;
    var forecast = Math.round(8000 + num(state.artist.fans, 0) * 0.55 + quality * 220);
    var vsForecast = forecast > 0 ? Math.round(((streams - forecast) / forecast) * 100) : 0;
    var autopsy = {
      id: uid('aut'),
      songId: song.id,
      title: song.title || 'Titre',
      genre: song.genre || state.artist.genre || 'pop',
      streams: streams,
      forecast: forecast,
      vsForecastPct: vsForecast,
      revenue: revenue,
      estimatedCost: estimatedCost,
      profit: profit,
      criticalScore: clamp(Math.round(quality * 0.72 + num(emp.dna.coherence, 70) * 0.28), 20, 99),
      audienceScore: clamp(Math.round(quality * 0.6 + num(state.artist.reputation, 50) * 0.4), 20, 99),
      bestTerritory: 'France',
      strength: quality >= 75 ? 'Exécution studio et cohérence DNA' : 'Potentiel d’audience à développer',
      weakness: profit < 0 ? 'Coût de production supérieur au retour initial' : (vsForecast < 0 ? 'Exposition marketing inférieure au potentiel' : 'Peu de faiblesse critique relevée'),
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    };
    emp.autopsies.unshift(autopsy);
    if (emp.autopsies.length > 30) emp.autopsies = emp.autopsies.slice(0, 30);
    return autopsy;
  }

  // 8. Secret Collaborations
  function createSecretCollab(state, payload, bridge) {
    var emp = ensureEmpireState(state);
    var guest = String(payload.guest || '').trim().slice(0, 45);
    var title = String(payload.title || '').trim().slice(0, 50);
    if (!guest || !title) return { ok: false, message: 'Renseigne l’invité et le nom du projet secret.' };
    var fee = clamp(num(payload.fee, 3500), 1000, 35000);
    if (num(state.artist.cash, 0) < fee) return { ok: false, message: fee + ' € requis pour sécuriser l’accord confidentiel.' };
    addCash(state, bridge, -fee, 'Collaboration secrète : ' + guest, 'studio');
    var sc = {
      id: uid('scol'),
      guest: guest,
      title: title,
      fee: fee,
      confidentiality: 96,
      revealWeek: Math.max(1, num(state.artist.weeksActive, 1)) + clamp(num(payload.weeksDelay, 2), 1, 12),
      revealed: false,
      hypePotential: clamp(Math.round(52 + fee / 450 + num(state.artist.fame, 10) * 0.3), 40, 99),
    };
    emp.secretCollabs.unshift(sc);
    return { ok: true, message: 'Invitation secrète signée avec ' + guest + '. Révélation S' + sc.revealWeek + '.', collab: sc };
  }

  function revealSecretCollab(state, collabId) {
    var emp = ensureEmpireState(state);
    var sc = emp.secretCollabs.find(function (c) { return c.id === collabId; });
    if (!sc || sc.revealed) return { ok: false, message: 'Collaboration introuvable ou déjà révélée.' };
    sc.revealed = true;
    sc.confidentiality = 0;
    var bonusFans = Math.round(sc.hypePotential * 42);
    state.artist.fans = num(state.artist.fans, 0) + bonusFans;
    state.artist.fame = clamp(num(state.artist.fame, 10) + 4, 0, 100);
    adjustReputation6(state, { mediatique: 6, artistique: 3, internationale: 2 });
    pushTimeline(state, 'collab', 'Révélation secrète : ' + sc.title, 'Duo surprise avec ' + sc.guest + ' (+' + bonusFans + ' fans)', 'Événement');
    pushArchive(state, 'collab', sc.title + ' (feat. ' + sc.guest + ')', 'Révélation mondiale surprise déclenchant un pic médiatique.');
    emp.snap.stories.unshift({
      id: uid('sn'),
      author: state.artist.stageName || 'Moi',
      caption: 'DROP SURPRISE avec ' + sc.guest + ' : ' + sc.title,
      mood: 'Reveal',
      expiresWeek: Math.max(1, num(state.artist.weeksActive, 1)) + 1,
      views: bonusFans * 2,
      isPlayer: true,
    });
    return { ok: true, message: 'Révélation explosive ! +' + bonusFans + ' fans et +4 notoriété.' };
  }

  // 9. Artistic Reinvention
  function triggerReinvention(state, payload, bridge) {
    var emp = ensureEmpireState(state);
    var eraName = String(payload.eraName || '').trim().slice(0, 50);
    var newGenre = payload.genre || state.artist.genre || 'pop';
    var strategy = payload.strategy || 'progressive';
    if (!eraName) return { ok: false, message: 'Nomme la nouvelle ère artistique.' };
    var cost = strategy === 'radical' ? 6500 : 2800;
    if (num(state.artist.cash, 0) < cost) return { ok: false, message: cost + ' € requis pour repositionner l’image.' };
    addCash(state, bridge, -cost, 'Réinvention : ' + eraName, 'marketing');
    var fanShift = strategy === 'radical' ? -Math.round(num(state.artist.fans, 0) * 0.05) : Math.round(num(state.artist.fans, 0) * 0.02);
    state.artist.fans = Math.max(0, num(state.artist.fans, 0) + fanShift);
    state.artist.genre = newGenre;
    emp.dna.primaryGenre = newGenre;
    emp.dna.signatureName = eraName;
    emp.dna.innovation = clamp(emp.dna.innovation + (strategy === 'radical' ? 14 : 6), 0, 100);
    emp.dna.coherence = clamp(emp.dna.coherence + (strategy === 'radical' ? -10 : 4), 25, 100);
    emp.reinvention.activeEra = eraName;
    emp.reinvention.lastShiftWeek = Math.max(1, num(state.artist.weeksActive, 1));
    emp.reinvention.eras.unshift({
      id: uid('era'),
      name: eraName,
      genre: newGenre,
      strategy: strategy,
      visual: String(payload.visual || 'Palette chromée & contraste').slice(0, 70),
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    });
    adjustReputation6(state, strategy === 'radical' ? { artistique: 6, mediatique: 5, commerciale: -3 } : { artistique: 3, mediatique: 2 });
    pushTimeline(state, 'era', 'Nouvelle ère : ' + eraName, 'Direction ' + newGenre.toUpperCase() + ' (' + strategy + ')', 'Réinvention');
    return { ok: true, message: 'L’ère « ' + eraName + ' » est lancée (' + (fanShift >= 0 ? '+' : '') + fanShift + ' fans).' };
  }

  // 11. Contract Intelligence
  function negotiateContract(state, payload, bridge) {
    var emp = ensureEmpireState(state);
    var partner = String(payload.partner || 'Horizon Records').trim().slice(0, 50);
    var durationYears = clamp(num(payload.durationYears, 2), 1, 5);
    var revShare = clamp(num(payload.revShare, 22), 10, 45);
    var keepMasters = !!payload.keepMasters;
    var keepPub = !!payload.keepPublishing;
    var advance = Math.round((durationYears * 9000 + revShare * 600 + (keepMasters ? -4000 : 11000) + (keepPub ? -3000 : 6000)));
    advance = Math.max(3000, advance);
    var riskScore = clamp(Math.round((keepMasters ? 18 : 48) + (durationYears * 7) + (revShare < 18 ? 15 : 0)), 15, 95);
    var rec = {
      id: uid('ctr'),
      partner: partner,
      durationYears: durationYears,
      projectsCount: clamp(num(payload.projectsCount, 2), 1, 6),
      revSharePct: revShare,
      masterOwner: keepMasters ? 'Artiste (100%)' : 'Partagé / Label',
      publishingOwner: keepPub ? 'Artiste (100%)' : 'Co-édition',
      advance: advance,
      exclusive: !!payload.exclusive,
      riskScore: riskScore,
      status: 'Signé',
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    };
    emp.contracts.unshift(rec);
    emp.rights.ownedMasterPct = keepMasters ? Math.min(100, emp.rights.ownedMasterPct) : Math.max(35, emp.rights.ownedMasterPct - 18);
    emp.rights.ownedPublishingPct = keepPub ? Math.min(100, emp.rights.ownedPublishingPct) : Math.max(40, emp.rights.ownedPublishingPct - 12);
    addCash(state, bridge, advance, 'Avance contrat : ' + partner, 'contract');
    adjustReputation6(state, { professionnelle: 4, entrepreneuriale: keepMasters ? 5 : 1 });
    pushTimeline(state, 'contract', 'Contrat signé : ' + partner, 'Avance ' + advance + ' € · Masters : ' + rec.masterOwner, 'Juridique');
    return { ok: true, message: 'Contrat signé avec ' + partner + ' (+' + advance + ' € d’avance).', contract: rec };
  }

  // 12. Creative Crisis
  function triggerCreativeCrisis(state) {
    var emp = ensureEmpireState(state);
    if (emp.pendingCrisis) return emp.pendingCrisis;
    var deck = D().CREATIVE_CRISIS_DECK;
    var idx = (num(state.artist.dayOffset, 0) + emp.crisisHistory.length) % deck.length;
    emp.pendingCrisis = Object.assign({}, deck[idx], { uid: uid('cr'), week: Math.max(1, num(state.artist.weeksActive, 1)) });
    return emp.pendingCrisis;
  }

  function resolveCreativeCrisis(state, optionId, bridge) {
    var emp = ensureEmpireState(state);
    var c = emp.pendingCrisis;
    if (!c) return { ok: false, message: 'Aucune crise active.' };
    var opt = c.options.find(function (o) { return o.id === optionId; });
    if (!opt) return { ok: false, message: 'Décision invalide.' };
    if (opt.cost > 0 && num(state.artist.cash, 0) < opt.cost) return { ok: false, message: opt.cost + ' € requis pour cette décision.' };
    if (opt.cost > 0) addCash(state, bridge, -opt.cost, 'Crise créative : ' + opt.label, 'studio');
    adjustReputation6(state, { professionnelle: opt.repDelta || 0, artistique: Math.round((opt.qualityDelta || 0) / 2) });
    if (opt.buzzDelta) state.artist.fame = clamp(num(state.artist.fame, 10) + Math.round(opt.buzzDelta / 6), 0, 100);
    emp.crisisHistory.unshift({
      id: c.uid,
      title: c.title,
      choice: opt.label,
      note: opt.note,
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    });
    emp.pendingCrisis = null;
    pushTimeline(state, 'crisis', 'Crise résolue : ' + c.title, opt.label + ' — ' + opt.note, 'Studio');
    return { ok: true, message: opt.note };
  }

  // 13. Project Genesis 5-step launch
  function launchProjectGenesis(state, bridge) {
    var emp = ensureEmpireState(state);
    var d = emp.genesisDraft;
    var title = String(d.title || '').trim();
    if (!title) return { ok: false, message: 'Donne un titre au projet à l’étape 1.' };
    var budget = Math.max(1500, num(d.targetBudget, 6000));
    if (num(state.artist.cash, 0) < budget) return { ok: false, message: budget + ' € requis pour lancer Project Genesis.' };
    addCash(state, bridge, -budget, 'Project Genesis : ' + title, 'studio');

    var q = clamp(Math.round(58 + Math.min(24, budget / 850) + num(emp.dna.coherence, 70) * 0.14 + getExecutiveBonuses(state).qualityBonus), 50, 99);
    var newSong = {
      id: uid('gen'),
      title: title,
      genre: d.genre || state.artist.genre || 'pop',
      format: d.format || 'album',
      quality: q,
      released: true,
      releaseWeek: Math.max(1, num(state.artist.weeksActive, 1)),
      totalStreams: Math.round(18000 + q * 540 + num(state.artist.fans, 0) * 0.65),
      weeklyStreams: Math.round(9200 + q * 210),
      dailyStreams: Math.round(1350 + q * 30),
      bestWeekStreams: Math.round(9200 + q * 210),
      streamHistory: [],
      revenueEarned: 0,
      certification: 'none',
    };
    state.songs.unshift(newSong);
    state.artist.totalStreams = num(state.artist.totalStreams, 0) + newSong.totalStreams;
    state.artist.lastReleaseWeek = newSong.releaseWeek;

    // Also link album universe & timeline & autopsy
    emp.universes.unshift({
      id: uid('univ'),
      title: title,
      theme: d.theme || 'Vision stratégique',
      mood: d.mood || 'Ambitieux',
      artDirection: 'Project Genesis (' + d.format + ')',
      palette: '#38bdf8',
      promoAngle: d.promoPlan || 'multi_canal',
      coherence: clamp(q + 4, 50, 100),
      week: newSong.releaseWeek,
    });
    generateAutopsyForSong(state, newSong);
    pushTimeline(state, 'genesis', 'Lancement Genesis : ' + title, d.format.toUpperCase() + ' · Qualité ' + q + '/100 · Budget ' + budget + ' €', 'Sortie majeure');
    adjustReputation6(state, { artistique: 4, commerciale: 4, mediatique: 3 });

    // Reset draft
    d.step = 1;
    d.title = '';
    return { ok: true, message: '« ' + title + ' » lancé via Project Genesis (qualité ' + q + '/100) !', song: newSong };
  }

  // 16. Management Board hire/fire
  function hireExecutive(state, roleId, candidateId, bridge) {
    var emp = ensureEmpireState(state);
    var role = D().EXECUTIVE_ROLES.find(function (r) { return r.id === roleId; });
    if (!role) return { ok: false, message: 'Poste introuvable.' };
    var cand = role.candidates.find(function (c) { return c.id === candidateId; });
    if (!cand) return { ok: false, message: 'Candidat introuvable.' };
    var signFee = cand.salary * 2;
    if (num(state.artist.cash, 0) < signFee) return { ok: false, message: signFee + ' € requis (prime de recrutement).' };
    addCash(state, bridge, -signFee, 'Recrutement ' + role.shortTitle + ' : ' + cand.name, 'staff');
    emp.board[roleId] = Object.assign({}, cand, { roleId: roleId, hiredWeek: Math.max(1, num(state.artist.weeksActive, 1)) });
    adjustReputation6(state, { professionnelle: 3, entrepreneuriale: 2 });
    pushTimeline(state, 'board', 'Nomination : ' + cand.name, role.title + ' rejoint le comité de direction.', 'Équipe');
    return { ok: true, message: cand.name + ' nommé(e) ' + role.title + '.' };
  }

  function fireExecutive(state, roleId) {
    var emp = ensureEmpireState(state);
    if (!emp.board[roleId]) return { ok: false, message: 'Poste déjà vacant.' };
    var name = emp.board[roleId].name;
    delete emp.board[roleId];
    return { ok: true, message: name + ' quitte le comité de direction.' };
  }

  // 17. Music Rights Empire
  function rightsAction(state, mode, payload, bridge) {
    var emp = ensureEmpireState(state);
    if (mode === 'buyback_masters') {
      var cost = 18000;
      if (emp.rights.ownedMasterPct >= 100) return { ok: false, message: 'Tu détiens déjà 100% de tes masters.' };
      if (num(state.artist.cash, 0) < cost) return { ok: false, message: cost + ' € requis.' };
      addCash(state, bridge, -cost, 'Rachat de droits masters (+10%)', 'rights');
      emp.rights.ownedMasterPct = Math.min(100, emp.rights.ownedMasterPct + 10);
      emp.rights.history.unshift({ id: uid('rh'), kind: 'buyback', label: 'Rachat +10% Masters', amount: -cost, week: Math.max(1, num(state.artist.weeksActive, 1)) });
      adjustReputation6(state, { entrepreneuriale: 4 });
      return { ok: true, message: 'Masters portés à ' + emp.rights.ownedMasterPct + '%.' };
    }
    if (mode === 'acquire_catalog') {
      var title = String((payload && payload.title) || 'Catalogue Indé 2018').slice(0, 50);
      var price = num(payload && payload.price, 26000);
      if (num(state.artist.cash, 0) < price) return { ok: false, message: price + ' € requis.' };
      addCash(state, bridge, -price, 'Acquisition catalogue : ' + title, 'rights');
      emp.rights.acquiredCatalogs.unshift({
        id: uid('cat'),
        title: title,
        purchasePrice: price,
        value: Math.round(price * 1.18),
        weeklyYield: Math.round(price * 0.045),
        week: Math.max(1, num(state.artist.weeksActive, 1)),
      });
      emp.rights.history.unshift({ id: uid('rh'), kind: 'acquire', label: 'Achat : ' + title, amount: -price, week: Math.max(1, num(state.artist.weeksActive, 1)) });
      emp.influence.labelValue += Math.round(price * 0.8);
      adjustReputation6(state, { entrepreneuriale: 5, commerciale: 3 });
      pushTimeline(state, 'rights', 'Rachat de catalogue : ' + title, 'Actif valorisé à ' + Math.round(price * 1.18) + ' €', 'Droits');
      return { ok: true, message: 'Catalogue « ' + title + ' » acquis ! Revenus passifs activés.' };
    }
    if (mode === 'sell_acquired_catalog') {
      var cid = payload && payload.id;
      var idx = emp.rights.acquiredCatalogs.findIndex(function (c) { return c.id === cid; });
      if (idx === -1) return { ok: false, message: 'Catalogue acquis introuvable.' };
      var cat = emp.rights.acquiredCatalogs[idx];
      var weeksHeld = Math.max(0, num(state.artist.weeksActive, 1) - num(cat.week, 1));
      var salePrice = Math.round(num(cat.value, 26000) * (1 + Math.min(0.45, weeksHeld * 0.015)));
      emp.rights.acquiredCatalogs.splice(idx, 1);
      addCash(state, bridge, salePrice, 'Revente catalogue acquis : ' + cat.title, 'rights');
      emp.rights.totalRoyaltiesEarned += salePrice;
      emp.rights.history.unshift({ id: uid('rh'), kind: 'sale', label: 'Revente : ' + cat.title, amount: salePrice, week: Math.max(1, num(state.artist.weeksActive, 1)) });
      emp.influence.labelValue = Math.max(25000, emp.influence.labelValue - Math.round(num(cat.purchasePrice, 20000) * 0.6));
      pushTimeline(state, 'rights', 'Revente de catalogue : ' + cat.title, 'Plus-value réalisée (+' + salePrice + ' €).', 'Droits');
      return { ok: true, message: 'Catalogue « ' + cat.title + ' » revendu (+' + salePrice + ' €).' };
    }
    if (mode === 'sell_license') {
      var brand = String((payload && payload.partner) || 'Cinéma Indépendant').slice(0, 45);
      var rev = 4200 + Math.round(num(state.artist.fame, 10) * 110);
      addCash(state, bridge, rev, 'Licence commerciale : ' + brand, 'rights');
      emp.rights.totalRoyaltiesEarned += rev;
      emp.rights.licenses.unshift({ id: uid('lic'), partner: brand, revenue: rev, type: 'Sync / Pub', week: Math.max(1, num(state.artist.weeksActive, 1)) });
      emp.rights.history.unshift({ id: uid('rh'), kind: 'license', label: 'Licence : ' + brand, amount: rev, week: Math.max(1, num(state.artist.weeksActive, 1)) });
      return { ok: true, message: 'Licence signée avec ' + brand + ' (+' + rev + ' €).' };
    }
    return { ok: false, message: 'Action invalide.' };
  }

  // 18. Global Market Expansion
  function expandTerritory(state, terrId, mode, bridge) {
    var emp = ensureEmpireState(state);
    var meta = D().GLOBAL_TERRITORIES.find(function (t) { return t.id === terrId; });
    if (!meta) return { ok: false, message: 'Territoire introuvable.' };
    var tState = emp.territories[terrId];
    if (!tState) return { ok: false, message: 'État territoire manquant.' };
    var red = getExecutiveBonuses(state).costReductionPct;
    if (mode === 'unlock') {
      var uCost = Math.round(meta.unlockCost * (1 - red / 100));
      if (tState.unlocked) return { ok: false, message: 'Déjà implanté sur ce marché.' };
      if (num(state.artist.cash, 0) < uCost) return { ok: false, message: uCost + ' € requis.' };
      addCash(state, bridge, -uCost, 'Implantation : ' + meta.name, 'expansion');
      tState.unlocked = true;
      tState.presence = 24;
      tState.listeners += 8500;
      adjustReputation6(state, { internationale: 6, commerciale: 2 });
      pushTimeline(state, 'expansion', 'Nouveau marché : ' + meta.name, 'Distribution locale et relations médias activées.', 'International');
      return { ok: true, message: 'Implantation réussie : ' + meta.name + ' !' };
    }
    if (mode === 'promo') {
      var pCost = Math.round(meta.promoCost * (1 - red / 100));
      if (num(state.artist.cash, 0) < pCost) return { ok: false, message: pCost + ' € requis.' };
      addCash(state, bridge, -pCost, 'Campagne locale : ' + meta.name, 'marketing');
      var gain = Math.round(12 * getExecutiveBonuses(state).tourMult);
      tState.presence = clamp(tState.presence + gain, 0, 100);
      tState.promoRuns += 1;
      tState.listeners += Math.round(4500 + meta.potential * 80);
      state.artist.fans = num(state.artist.fans, 0) + Math.round(120 + meta.potential * 3);
      adjustReputation6(state, { internationale: 3, mediatique: 2 });
      return { ok: true, message: 'Présence en ' + meta.name + ' portée à ' + tState.presence + '/100.' };
    }
    return { ok: false, message: 'Action invalide.' };
  }

  // 19. Brand Deals & AllDeals
  function respondDealOffer(state, offerId, decision, bridge) {
    var emp = ensureEmpireState(state);
    var offer = emp.dealOffers.find(function (o) { return o.id === offerId; });
    if (!offer || offer.status !== 'pending') return { ok: false, message: 'Offre non disponible.' };
    if (decision === 'refuse') {
      offer.status = 'refused';
      return { ok: true, message: 'Offre de ' + offer.partner + ' refusée.' };
    }
    if (decision === 'negotiate') {
      offer.amount = Math.round(offer.amount * 1.18);
      offer.negotiated = true;
      return { ok: true, message: 'Contre-offre acceptée : montant porté à ' + offer.amount + ' €.' };
    }
    if (decision === 'accept') {
      offer.status = 'accepted';
      var bonusRev = Math.round(offer.amount * getExecutiveBonuses(state).revMult);
      addCash(state, bridge, bonusRev, 'Deal : ' + offer.partner + ' — ' + offer.title, 'brand');
      var durWeeks = Math.max(1, num(offer.durationWeeks, 26));
      var curWeek = Math.max(1, num(state.artist.weeksActive, 1));
      emp.brandDeals.unshift({
        id: uid('bd'),
        offerId: offer.id,
        partner: offer.partner,
        title: offer.title,
        kind: offer.kind,
        amount: bonusRev,
        obligations: offer.obligations,
        durationWeeks: durWeeks,
        contractMonths: num(offer.contractMonths, durWeeks >= 48 ? 12 : (durWeeks >= 24 ? 6 : 3)),
        startWeek: curWeek,
        endWeek: num(offer.endWeek, curWeek + durWeeks),
        roi: clamp(Math.round(115 + num(state.artist.fame, 10) * 0.9), 100, 260),
        status: 'Actif',
      });
      adjustReputation6(state, { commerciale: 4, entrepreneuriale: 3, mediatique: 2 });
      pushTimeline(state, 'deal', 'Contrat signé : ' + offer.partner, offer.title + ' (+' + bonusRev + ' €)', 'Business');
      return { ok: true, message: 'Partenariat signé avec ' + offer.partner + ' (+' + bonusRev + ' €).' };
    }
    return { ok: false, message: 'Décision invalide.' };
  }

  function manageBrandDeal(state, dealId, action, bridge) {
    var emp = ensureEmpireState(state);
    var idx = emp.brandDeals.findIndex(function (d) { return d && d.id === dealId; });
    if (idx === -1) return { ok: false, message: 'Contrat actif introuvable.' };
    var deal = emp.brandDeals[idx];
    var curWeek = Math.max(1, num(state.artist.weeksActive, 1));
    if (action === 'renew') {
      var durW = Math.max(12, num(deal.durationWeeks, 26));
      var renewalBonus = Math.round(num(deal.amount, 8000) * 0.92 * getExecutiveBonuses(state).revMult);
      deal.endWeek = Math.max(curWeek, num(deal.endWeek, curWeek)) + durW;
      deal.renewedCount = num(deal.renewedCount, 0) + 1;
      deal.amount = Math.round(num(deal.amount, 0) + renewalBonus);
      deal.roi = clamp(num(deal.roi, 120) + 14, 100, 320);
      addCash(state, bridge, renewalBonus, 'Renouvellement deal : ' + deal.partner, 'brand');
      adjustReputation6(state, { commerciale: 3, professionnelle: 2 });
      pushTimeline(state, 'deal', 'Partenariat renouvelé : ' + deal.partner, 'Prolongation de ' + durW + ' sem. (+' + renewalBonus + ' €)', 'Business');
      return { ok: true, message: 'Contrat ' + deal.partner + ' renouvelé (+' + renewalBonus + ' €).' };
    }
    if (action === 'terminate') {
      emp.brandDeals.splice(idx, 1);
      emp.brandHistory.unshift(Object.assign({}, deal, { status: 'Résilié', endedWeek: curWeek }));
      if (emp.brandHistory.length > 40) emp.brandHistory = emp.brandHistory.slice(0, 40);
      adjustReputation6(state, { commerciale: -2, professionnelle: -2 });
      pushTimeline(state, 'deal', 'Résiliation : ' + deal.partner, 'Contrat clôturé par anticipation à S' + curWeek + '.', 'Contrats');
      return { ok: true, message: 'Contrat ' + deal.partner + ' résilié et archivé.' };
    }
    return { ok: false, message: 'Action invalide.' };
  }

  // 20. Career Strategy Planner
  function getPlannerSnapshot(state) {
    var emp = ensureEmpireState(state);
    var unlockedTerr = 0;
    Object.keys(emp.territories || {}).forEach(function (k) {
      if (emp.territories[k] && emp.territories[k].unlocked) unlockedTerr += 1;
    });
    return {
      released: ensureArray(state.songs).filter(function (s) { return s && s.released; }).length,
      concerts: Math.max(num(state.artist.concertsPlayed, 0), ensureArray(state.tourHistory).length),
      deals: emp.brandDeals.length + emp.brandHistory.length,
      collabs: emp.secretCollabs.length + ensureArray(state.songs).filter(function (s) { return s && s.featuredArtist; }).length,
      territories: unlockedTerr,
    };
  }

  function addPlannerItem(state, payload) {
    var emp = ensureEmpireState(state);
    var title = String(payload.title || '').trim().slice(0, 60);
    var targetWeek = Math.max(1, num(payload.week, num(state.artist.weeksActive, 1) + 2));
    if (!title) return { ok: false, message: 'Saisis un titre d’objectif.' };
    var conflict = emp.planner.some(function (p) { return p.week === targetWeek && p.kind === payload.kind; });
    emp.planner.push({
      id: uid('pln'),
      title: title,
      kind: payload.kind || 'release',
      week: targetWeek,
      priority: payload.priority || 'Haute',
      conflict: conflict,
      done: false,
      autoTracked: true,
      createdWeek: Math.max(1, num(state.artist.weeksActive, 1)),
      baseline: getPlannerSnapshot(state),
    });
    emp.planner.sort(function (a, b) { return a.week - b.week; });
    return { ok: true, message: conflict ? 'Ajouté avec alerte de conflit S' + targetWeek + '.' : 'Planifié en semaine S' + targetWeek + '.' };
  }

  function syncPlannerObjectives(state) {
    var emp = ensureEmpireState(state);
    var cur = getPlannerSnapshot(state);
    var completedNow = 0;
    emp.planner.forEach(function (p) {
      if (!p || p.done || !p.baseline) return;
      var ok = false;
      if (p.kind === 'release' && cur.released > num(p.baseline.released, 0)) ok = true;
      else if (p.kind === 'tour' && cur.concerts > num(p.baseline.concerts, 0)) ok = true;
      else if (p.kind === 'brand' && cur.deals > num(p.baseline.deals, 0)) ok = true;
      else if (p.kind === 'collab' && cur.collabs > num(p.baseline.collabs, 0)) ok = true;
      else if (p.kind === 'expansion' && cur.territories > num(p.baseline.territories, 0)) ok = true;
      if (ok) {
        p.done = true;
        p.completedWeek = Math.max(1, num(state.artist.weeksActive, 1));
        completedNow += 1;
        pushTimeline(state, 'event', 'Objectif atteint : ' + p.title, 'Validé automatiquement (' + p.kind + ').', 'Stratégie');
      }
    });
    return completedNow;
  }

  function togglePlannerItem(state, itemId) {
    var emp = ensureEmpireState(state);
    var item = emp.planner.find(function (p) { return p && p.id === itemId; });
    if (!item) return { ok: false, message: 'Objectif introuvable.' };
    item.done = !item.done;
    item.completedWeek = item.done ? Math.max(1, num(state.artist.weeksActive, 1)) : null;
    return { ok: true, message: item.done ? 'Objectif marqué comme accompli.' : 'Objectif rouvert.' };
  }

  function removePlannerItem(state, itemId) {
    var emp = ensureEmpireState(state);
    var before = emp.planner.length;
    emp.planner = emp.planner.filter(function (p) { return p && p.id !== itemId; });
    if (emp.planner.length === before) return { ok: false, message: 'Objectif introuvable.' };
    return { ok: true, message: 'Objectif retiré du planificateur.' };
  }

  // 22. Catalog Revival
  function launchCatalogRevival(state, songId, kind, bridge) {
    var emp = ensureEmpireState(state);
    var song = ensureArray(state.songs).find(function (s) { return s.id === songId; });
    if (!song) return { ok: false, message: 'Titre introuvable dans le catalogue.' };
    var costs = { remaster: 1800, deluxe: 3400, anniversary: 4200, vinyl: 2900 };
    var boosts = { remaster: 1.25, deluxe: 1.55, anniversary: 1.75, vinyl: 1.4 };
    var cost = costs[kind] || 2200;
    if (num(state.artist.cash, 0) < cost) return { ok: false, message: cost + ' € requis.' };
    addCash(state, bridge, -cost, 'Revival catalogue (' + kind + ') : ' + song.title, 'marketing');
    var ST = global.StarzStats;
    var beforeWeekly = Math.round(num(song.weeklyStreams, 0));
    var beforeTotal = Math.round(num(song.totalStreams, 0));
    var capBoost = ST
      ? ST.applyBoundedWeeklyBoost(song, state.artist, Math.min(1.55, boosts[kind] || 1.25), 0)
      : { boosted: Math.round(num(song.weeklyStreams, 1000) * Math.min(1.55, boosts[kind] || 1.25)), extra: 0 };
    var addedStreams = Math.max(2500, Math.min(ST ? ST.MAX_SONG_WEEKLY_STREAMS : 65000000, Math.round(Math.max(5000, Math.min(capBoost.extra * 2 + 5000, num(song.totalStreams, 0) * 0.1 * (boosts[kind] || 1.2))))));
    var bonusRev = Math.round(addedStreams * 0.0038);
    song.weeklyStreams = capBoost.boosted;
    song.dailyStreams = Math.round(capBoost.boosted / 7);
    song.totalStreams = ST ? ST.sanitizeInt(num(song.totalStreams, 0) + addedStreams, ST.MAX_SONG_TOTAL_STREAMS, 0) : (num(song.totalStreams, 0) + addedStreams);
    song.monthlyStreams = ST ? ST.computeMonthlyStreams(song) : Math.max(num(song.monthlyStreams, 0), capBoost.boosted);
    song.bestWeekStreams = Math.max(num(song.bestWeekStreams, 0), capBoost.boosted);
    state.artist.totalStreams = ST ? ST.sanitizeInt(num(state.artist.totalStreams, 0) + addedStreams, ST.MAX_ARTIST_TOTAL_STREAMS, 0) : (num(state.artist.totalStreams, 0) + addedStreams);
    addCash(state, bridge, bonusRev, 'Ventes édition ' + kind + ' : ' + song.title, 'streaming');
    var fmtAdd = ST ? ST.formatCompact(addedStreams) : String(addedStreams);
    emp.revivals.unshift({
      id: uid('rev'),
      songId: song.id,
      title: song.title,
      kind: kind,
      cost: cost,
      beforeWeekly: beforeWeekly,
      afterWeekly: Math.round(song.weeklyStreams),
      beforeTotal: beforeTotal,
      afterTotal: Math.round(song.totalStreams),
      addedStreams: addedStreams,
      revenue: bonusRev,
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    });
    pushTimeline(state, 'revival', 'Réédition ' + kind + ' : ' + song.title, '+' + fmtAdd + ' streams générés.', 'Catalogue');
    return { ok: true, message: 'Édition ' + kind + ' réussie ! +' + fmtAdd + ' streams (+' + bonusRev + ' €).' };
  }

  // Radio pitch
  function pitchToRadio(state, stationId, songId, bridge) {
    var emp = ensureEmpireState(state);
    var st = D().RADIO_STATIONS.find(function (x) { return x.id === stationId; });
    var song = ensureArray(state.songs).find(function (s) { return s.id === songId; });
    if (!st || !song) return { ok: false, message: 'Sélectionne une station et un titre sorti.' };
    var fee = 1200;
    if (num(state.artist.cash, 0) < fee) return { ok: false, message: fee + ' € requis pour la campagne radio.' };
    addCash(state, bridge, -fee, 'Promotion radio : ' + st.name, 'marketing');
    var ST = global.StarzStats;
    var rawBoost = Math.round(st.reach * 0.0022 * (num(song.quality, 60) / 70));
    var boostRes = ST ? ST.applyBoundedWeeklyBoost(song, state.artist, 1, rawBoost) : { boosted: num(song.weeklyStreams, 0) + rawBoost, extra: rawBoost };
    var boost = Math.max(120, boostRes.extra);
    song.weeklyStreams = boostRes.boosted;
    song.dailyStreams = Math.round(boostRes.boosted / 7);
    song.totalStreams = ST ? ST.sanitizeInt(num(song.totalStreams, 0) + boost, ST.MAX_SONG_TOTAL_STREAMS, 0) : (num(song.totalStreams, 0) + boost);
    song.monthlyStreams = ST ? ST.computeMonthlyStreams(song) : Math.max(num(song.monthlyStreams, 0), boostRes.boosted);
    song.bestWeekStreams = Math.max(num(song.bestWeekStreams, 0), boostRes.boosted);
    state.artist.totalStreams = ST ? ST.sanitizeInt(num(state.artist.totalStreams, 0) + boost, ST.MAX_ARTIST_TOTAL_STREAMS, 0) : (num(state.artist.totalStreams, 0) + boost);
    emp.radio.rotations.unshift({
      id: uid('rot'),
      stationId: st.id,
      stationName: st.name,
      songTitle: song.title,
      spins: Math.round(14 + num(song.quality, 60) / 3),
      boost: boost,
      week: Math.max(1, num(state.artist.weeksActive, 1)),
    });
    emp.radio.totalAirplay += boost;
    emp.radio.lastWeekBoost = boost;
    adjustReputation6(state, { mediatique: 2, commerciale: 1 });
    var fmtBoost = ST ? ST.formatCompact(boost) : String(boost);
    return { ok: true, message: '« ' + song.title + ' » entre en rotation sur ' + st.name + ' (+' + fmtBoost + ' écoutes).' };
  }

  // Awards Gala resolution
  function runAwardCeremony(state, ceremonyId) {
    var emp = ensureEmpireState(state);
    var cer = D().AWARD_CEREMONIES.find(function (c) { return c.id === ceremonyId; });
    if (!cer) return { ok: false, message: 'Cérémonie introuvable.' };
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var songs = ensureArray(state.songs).filter(function (s) { return s.released; });
    var topSong = songs.slice().sort(function (a, b) { return num(b.totalStreams, 0) - num(a.totalStreams, 0); })[0];
    var score = num(state.artist.fame, 10) * 0.55 + num(state.artist.reputation, 50) * 0.45 + (topSong ? num(topSong.quality, 50) * 0.4 : 0);
    var results = [];
    cer.categories.forEach(function (cat, idx) {
      var won = score >= (64 + idx * 8);
      if (won) {
        emp.awardsExt.wins.unshift({ id: uid('win'), ceremony: cer.name, category: cat.name, week: week, work: topSong ? topSong.title : (state.artist.stageName || 'Artiste') });
        pushTimeline(state, 'award', 'Lauréat ' + cer.shortName + ' : ' + cat.name, topSong ? ('Pour « ' + topSong.title + ' »') : 'Distinction carrière', 'Prestige');
        pushArchive(state, 'award', cer.name + ' — ' + cat.name, 'Trophée majeur remporté par ' + (state.artist.stageName || 'Artiste') + '.');
        adjustReputation6(state, { artistique: 4, mediatique: 5, internationale: cer.prestige >= 90 ? 4 : 1 });
      } else {
        emp.awardsExt.nominations.unshift({ id: uid('nom'), ceremony: cer.name, category: cat.name, week: week });
      }
      results.push({ category: cat.name, won: won, winner: won ? (state.artist.stageName || 'Moi') : (idx % 2 === 0 ? 'Naya' : 'Kaelen') });
    });
    emp.awardsExt.history.unshift({ id: uid('cer'), ceremony: cer.name, week: week, city: cer.city, results: results });
    emp.awardsExt.lastCeremonyWeek = week;
    recomputeLegacyScore(state);
    var winCount = results.filter(function (r) { return r.won; }).length;
    return { ok: true, message: winCount > 0 ? ('Bravo ! ' + winCount + ' trophée(s) remporté(s) aux ' + cer.shortName + ' !') : ('Nommé aux ' + cer.shortName + '. Continue à booster tes stats pour gagner.') };
  }

  // Tick hooks (deterministic, respects game time progression)
  function tickEmpireDay(state) {
    if (!state || !state.artist) return;
    var emp = ensureEmpireState(state);
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    // Auto-expire old snap stories
    emp.snap.stories = emp.snap.stories.filter(function (s) { return num(s.expiresWeek, week + 1) >= week; });
  }

  var PUBLIC_POSTURES = [
    { id: 'accessible', label: 'Accessible', desc: 'Proche du public et des marques : fidélité renforcée et contrats facilités.', effectLabel: '+Partenariats · +Fidélité · Presse bienveillante', medDelta: 1, artDelta: 0, hypeMul: 1.0, brandBonusPct: 10 },
    { id: 'discret', label: 'Discret', desc: 'Peu d’apparitions média : crédibilité artistique solide et crises atténuées.', effectLabel: '+Artistique · -Crises · Presse mesurée', medDelta: -1, artDelta: 2, hypeMul: 0.94, brandBonusPct: 0 },
    { id: 'mysterieux', label: 'Mystérieux', desc: 'Rareté maîtrisée : forte attente autour des sorties et aura éditoriale.', effectLabel: '+Attente sorties · +Prestige · Buzz ciblé', medDelta: 1, artDelta: 1, hypeMul: 1.08, brandBonusPct: 5 },
    { id: 'provocateur', label: 'Provocateur', desc: 'Prises de position fortes : buzz viral élevé mais image média plus volatile.', effectLabel: '+Buzz viral · +Médiatisation · Risque polémique', medDelta: 2, artDelta: 0, hypeMul: 1.15, brandBonusPct: -5 },
  ];

  function getPostureModifiers(state) {
    var emp = ensureEmpireState(state);
    var pid = emp ? emp.publicPosture : 'accessible';
    return PUBLIC_POSTURES.find(function (p) { return p.id === pid; }) || PUBLIC_POSTURES[0];
  }

  function setPublicPosture(state, postureId) {
    var emp = ensureEmpireState(state);
    var meta = PUBLIC_POSTURES.find(function (p) { return p.id === postureId; });
    if (!meta) return { ok: false, message: 'Posture invalide.' };
    if (emp.publicPosture === meta.id) return { ok: true, message: 'Posture « ' + meta.label + ' » déjà active.' };
    emp.publicPosture = meta.id;
    adjustReputation6(state, { mediatique: meta.medDelta, artistique: meta.artDelta });
    pushTimeline(state, 'image', 'Posture publique : ' + meta.label, meta.effectLabel, 'Médias');
    return { ok: true, message: 'Image publique ajustée : ' + meta.label + ' (' + meta.effectLabel + ').' };
  }

  function tickEmpireWeek(state) {
    if (!state || !state.artist) return;
    var emp = ensureEmpireState(state);
    var week = Math.max(1, num(state.artist.weeksActive, 1));
    var day = Math.max(0, num(state.artist.dayOffset, 0));

    // Auto-complete expired 6/12-month brand partnerships into history
    var stillActive = [];
    emp.brandDeals.forEach(function (d) {
      if (!d) return;
      var endW = num(d.endWeek, num(d.week, week) + num(d.durationWeeks, 26));
      if (week >= endW) {
        emp.brandHistory.unshift(Object.assign({}, d, { status: 'Terminé', endedWeek: week }));
        pushTimeline(state, 'deal', 'Partenariat terminé : ' + (d.partner || 'Marque'), (d.title || 'Contrat') + ' clôturé à S' + week + '.', 'Contrats');
      } else {
        stillActive.push(Object.assign({}, d, { endWeek: endW }));
      }
    });
    emp.brandDeals = stillActive;
    if (emp.brandHistory.length > 40) emp.brandHistory = emp.brandHistory.slice(0, 40);

    // Subtle coherent media posture effect every 4 weeks
    if (week % 4 === 0) {
      var pMod = getPostureModifiers(state);
      if (pMod.medDelta || pMod.artDelta) {
        adjustReputation6(state, { mediatique: pMod.medDelta > 0 ? 1 : (pMod.medDelta < 0 ? -1 : 0), artistique: pMod.artDelta > 0 ? 1 : 0 });
      }
    }

    // Advance 8-week free season progress once per week
    if (global.StarzSeasons && typeof global.StarzSeasons.tickSeasonWeek === 'function') {
      global.StarzSeasons.tickSeasonWeek(state);
    }

    // Automatically validate strategy planner objectives
    syncPlannerObjectives(state);

    // Executive board weekly salaries
    var bon = getExecutiveBonuses(state);
    if (bon.totalSalary > 0) {
      state.artist.cash = Math.max(0, num(state.artist.cash, 0) - bon.totalSalary);
      state.artist.totalExpenses = num(state.artist.totalExpenses, 0) + bon.totalSalary;
    }

    // Acquired catalog weekly passive royalties
    var passiveRoy = emp.rights.acquiredCatalogs.reduce(function (s, c) { return s + num(c.weeklyYield, 0); }, 0);
    if (passiveRoy > 0) {
      state.artist.cash = num(state.artist.cash, 0) + passiveRoy;
      state.artist.totalRevenue = num(state.artist.totalRevenue, 0) + passiveRoy;
      emp.rights.totalRoyaltiesEarned += passiveRoy;
    }

    // Deterministic gentle market shift
    emp.market.genres.forEach(function (g, idx) {
      var wave = ((week + idx * 3) % 5) - 2;
      g.trend = clamp(Math.round(wave + (emp.influence.trendPushGenre === g.id ? 2 : 0)), -4, 6);
      g.status = g.trend >= 3 ? 'Émergent' : (g.trend >= 1 ? 'En hausse' : (g.trend <= -2 ? 'En déclin' : 'Stable'));
    });
    emp.market.lastWeek = week;

    // Generate weekly brand deal opportunity deterministically if fewer than 4 pending
    var pendingCount = emp.dealOffers.filter(function (o) { return o.status === 'pending'; }).length;
    if (pendingCount < 4) {
      var brands = D().BRAND_PARTNERS;
      var pick = brands[(week + emp.dealOffers.length) % brands.length];
      emp.dealOffers.unshift({
        id: uid('deal'),
        kind: 'brand',
        brandId: pick.id,
        partner: pick.name,
        title: pick.sector + ' — Campagne S' + week,
        amount: Math.round(pick.budget * (0.45 + Math.min(0.9, num(state.artist.fame, 10) / 100))),
        durationWeeks: 6,
        obligations: pick.desc,
        status: 'pending',
        week: week,
      });
    }

    // Occasional creative crisis if none pending
    if (!emp.pendingCrisis && week % 5 === 0) {
      triggerCreativeCrisis(state);
    }

    // KPI snapshot
    emp.kpiHistory.unshift({
      week: week,
      day: day,
      revenue: Math.round(num(state.artist.totalRevenue, 0)),
      expenses: Math.round(num(state.artist.totalExpenses, 0)),
      cash: Math.round(num(state.artist.cash, 0)),
      fans: Math.round(num(state.artist.fans, 0)),
    });
    if (emp.kpiHistory.length > 24) emp.kpiHistory = emp.kpiHistory.slice(0, 24);

    // Ensure autopsies exist for top released songs
    ensureArray(state.songs).filter(function (s) { return s.released; }).slice(0, 3).forEach(function (s) {
      generateAutopsyForSong(state, s);
    });

    recomputeLegacyScore(state);
  }

  // AllGPT real context snapshot builder
  function buildAllGptContext(state) {
    var emp = ensureEmpireState(state);
    var songs = ensureArray(state.songs);
    var released = songs.filter(function (s) { return s.released; });
    var topSong = released.slice().sort(function (a, b) { return num(b.totalStreams, 0) - num(a.totalStreams, 0); })[0];
    var catVal = computeCatalogValue(state);
    var netWorth = Math.round(num(state.artist.cash, 0) + catVal + num(emp.influence.labelValue, 0));
    var sortedGenres = emp.market.genres.slice().sort(function (a, b) { return b.trend - a.trend; });
    var repKeys = ['artistique', 'commerciale', 'professionnelle', 'mediatique', 'internationale', 'entrepreneuriale'];
    var topRep = repKeys.slice().sort(function (a, b) { return emp.reputation6[b] - emp.reputation6[a]; })[0];
    return {
      stageName: String(state.artist.stageName || 'Artiste'),
      genre: String(state.artist.genre || 'pop'),
      labelName: String(emp.influence.labelName || 'Indépendant'),
      dnaSignature: String(emp.dna.signatureName || ''),
      activeTour: state.activeTour ? String(state.activeTour.name || 'Tournée active') : 'Aucune',
      topSong: topSong ? (topSong.title + ' (' + (global.StarzStats ? global.StarzStats.formatCompact(topSong.totalStreams) : num(topSong.totalStreams, 0)) + ' streams)') : 'Aucun single sorti',
      phase: emp.legacy.tier,
      topTerritory: 'France',
      marketTrend: sortedGenres[0] ? (sortedGenres[0].name + ' (+' + sortedGenres[0].trend + ')') : 'Stable',
      reputationTop: topRep + ' (' + emp.reputation6[topRep] + '/100)',
      recentEvent: emp.timeline[0] ? emp.timeline[0].title : '',
      cash: Math.round(num(state.artist.cash, 0)),
      fans: Math.round(num(state.artist.fans, 0)),
      monthlyListeners: Math.round(num(state.artist.monthlyListeners, 0)),
      totalStreams: Math.round(num(state.artist.totalStreams, 0)),
      fame: Math.round(num(state.artist.fame, 0)),
      reputation: Math.round(num(state.artist.reputation, 50)),
      catalogCount: songs.length,
      releasedCount: released.length,
      vaultCount: emp.vault.length,
      weeksActive: Math.max(1, num(state.artist.weeksActive, 1)),
      profitNet: Math.round(num(state.artist.totalRevenue, 0) - num(state.artist.totalExpenses, 0)),
      catalogValue: catVal,
      netWorth: netWorth,
      legacyScore: num(emp.legacy.score, 0),
      activeDeals: emp.brandDeals.length,
      awardsCount: emp.awardsExt.wins.length,
      airplayScore: num(emp.radio.totalAirplay, 0),
    };
  }

  // Clearly labeled local offline analysis (NEVER masqueraded as Gemini)
  function buildLocalAdvisorReport(state, moduleKey, question) {
    var ctx = buildAllGptContext(state);
    if (moduleKey === 'industry') {
      return [
        '[ANALYSE LOCALE HORS LIGNE — moteur statistique interne]',
        '',
        'Lecture marché : La tendance dominante actuelle est « ' + ctx.marketTrend + ' ». Ta valeur catalogue est estimée à ' + ctx.catalogValue.toLocaleString('fr-FR') + ' € pour une fortune nette globale de ' + ctx.netWorth.toLocaleString('fr-FR') + ' €.',
        'Positionnement : ' + ctx.activeDeals + ' deal(s) de marque actif(s), ' + ctx.airplayScore.toLocaleString('fr-FR') + ' écoutes radio cumulées et ' + ctx.awardsCount + ' trophée(s).',
        'Priorité recommandée : ' + (ctx.cash > 25000 ? 'Débloquer un nouveau territoire international ou acquérir un catalogue dans Droits Musicaux.' : 'Valider un partenariat dans AllDeals / Starz Brands pour sécuriser la trésorerie avant de dépenser.'),
      ].join('\n');
    }
    if (moduleKey === 'creative') {
      return [
        '[ANALYSE LOCALE HORS LIGNE — moteur statistique interne]',
        '',
        'Direction artistique : Ton Studio DNA « ' + ctx.dnaSignature + ' » (' + ctx.genre + ') porte actuellement ' + ctx.releasedCount + ' titre(s) sorti(s) et ' + ctx.vaultCount + ' démo(s) dans le Coffre.',
        'Axe fort : ' + ctx.reputationTop + '. Titre phare : ' + ctx.topSong + '.',
        'Idées immédiates :',
        '1. Tester une fusion dans le Labo Musical pour relever ton score d’innovation.',
        '2. Structurer ton prochain album via Project Genesis en 5 étapes.',
        '3. Préparer une collaboration secrète pour créer un événement média.',
      ].join('\n');
    }
    return [
      '[ANALYSE LOCALE HORS LIGNE — moteur statistique interne]',
      '',
      'Diagnostic (' + ctx.stageName + ' — S' + ctx.weeksActive + ') : Trésorerie ' + (global.StarzStats ? global.StarzStats.formatCompact(ctx.cash) : ctx.cash.toLocaleString('fr-FR')) + ' € · Fans ' + (global.StarzStats ? global.StarzStats.formatCompact(ctx.fans) : ctx.fans.toLocaleString('fr-FR')) + ' · Streams totaux ' + (global.StarzStats ? global.StarzStats.formatCompact(ctx.totalStreams) : ctx.totalStreams.toLocaleString('fr-FR')) + '.',
      'Statut héritage : ' + ctx.phase + ' (' + ctx.legacyScore + ' pts) · Bénéfice cumulé : ' + ctx.profitNet.toLocaleString('fr-FR') + ' €.',
      'Plan d’action (3 points) :',
      '1. ' + (ctx.releasedCount < 3 ? 'Publier un nouveau single via Studio / Project Genesis pour activer Alltify & AllCharts.' : 'Lancer une réédition Deluxe ou Remaster dans Catalog Revival sur ton hit.'),
      '2. ' + (ctx.activeDeals === 0 ? 'Accepter une offre dans AllDeals pour accélérer le cash-flow.' : 'Utiliser AllRadio pour amplifier la rotation de ton meilleur titre.'),
      '3. Renforcer ton point fort (' + ctx.reputationTop + ') et préparer la prochaine cérémonie AllAwards.',
    ].join('\n');
  }

  function getExecutiveSnapshot(state) {
    var emp = ensureEmpireState(state);
    var catVal = computeCatalogValue(state);
    var labelVal = num(emp.influence.labelValue, 25000);
    var cash = num(state.artist.cash, 0);
    var rev = num(state.artist.totalRevenue, 0);
    var exp = num(state.artist.totalExpenses, 0);
    return {
      cash: Math.round(cash),
      revenue: Math.round(rev),
      expenses: Math.round(exp),
      profit: Math.round(rev - exp),
      catalogValue: catVal,
      labelValue: labelVal,
      netWorth: Math.round(cash + catVal + labelVal),
      activeContracts: emp.brandDeals.length + emp.contracts.length,
      forecastNextWeek: Math.round(Math.max(400, ensureArray(state.songs).reduce(function (s, x) { return s + (x.released ? num(x.weeklyStreams, 0) * 0.0036 : 0); }, 0) + emp.rights.acquiredCatalogs.reduce(function (s, c) { return s + num(c.weeklyYield, 0); }, 0))),
      legacyScore: num(emp.legacy.score, 0),
      legacyTier: emp.legacy.tier,
      reputationAvg: Math.round(num(state.artist.reputation, 50)),
    };
  }

  function getFinancialReport(state) {
    var emp = ensureEmpireState(state);
    var fin = ensureArray(state.finances);
    var byCat = { streaming: 0, tour: 0, brand: 0, rights: 0, otherIn: 0, studio: 0, marketing: 0, salary: 0, otherOut: 0 };
    fin.forEach(function (f) {
      if (!f) return;
      var amt = num(f.amount, 0);
      var cat = String(f.category || '').toLowerCase();
      if (amt >= 0) {
        if (cat.indexOf('stream') !== -1) byCat.streaming += amt;
        else if (cat.indexOf('tour') !== -1 || cat.indexOf('concert') !== -1 || cat.indexOf('ticket') !== -1) byCat.tour += amt;
        else if (cat.indexOf('brand') !== -1 || cat.indexOf('deal') !== -1) byCat.brand += amt;
        else if (cat.indexOf('right') !== -1 || cat.indexOf('royalt') !== -1 || cat.indexOf('licen') !== -1) byCat.rights += amt;
        else byCat.otherIn += amt;
      } else {
        var abs = Math.abs(amt);
        if (cat.indexOf('studio') !== -1 || cat.indexOf('prod') !== -1) byCat.studio += abs;
        else if (cat.indexOf('market') !== -1 || cat.indexOf('promo') !== -1) byCat.marketing += abs;
        else if (cat.indexOf('salar') !== -1 || cat.indexOf('board') !== -1) byCat.salary += abs;
        else byCat.otherOut += abs;
      }
    });
    var songs = ensureArray(state.songs).filter(function (s) { return s && s.released; });
    var songRevenues = songs.map(function (s) {
      var rev = Math.round(num(s.totalStreams, 0) * 0.0036);
      return { id: s.id, title: s.title || 'Titre', totalStreams: Math.round(num(s.totalStreams, 0)), revenue: rev };
    }).sort(function (a, b) { return b.revenue - a.revenue; }).slice(0, 6);
    var albumRevenues = ensureArray(state.projects).filter(function (p) { return p && p.released; }).map(function (p) {
      var trackIds = ensureArray(p.trackIds);
      var pSongs = songs.filter(function (s) { return trackIds.indexOf(s.id) !== -1 || s.projectId === p.id; });
      var streams = pSongs.reduce(function (sum, s) { return sum + num(s.totalStreams, 0); }, 0);
      return { id: p.id, title: p.title || 'Projet', type: String(p.type || 'album').toUpperCase(), streams: Math.round(streams), revenue: Math.round(streams * 0.0036) };
    }).sort(function (a, b) { return b.revenue - a.revenue; }).slice(0, 5);
    var bon = getExecutiveBonuses(state);
    var weeklyStreamRev = songs.reduce(function (sum, s) { return sum + num(s.weeklyStreams, 0) * 0.0036; }, 0);
    var weeklyCatalogYield = emp.rights.acquiredCatalogs.reduce(function (sum, c) { return sum + num(c.weeklyYield, 0); }, 0);
    var netWeekly = Math.round(weeklyStreamRev + weeklyCatalogYield - num(bon.totalSalary, 0));
    var revTotal = Math.round(num(state.artist.totalRevenue, 0));
    var expTotal = Math.round(num(state.artist.totalExpenses, 0));
    return {
      byCat: byCat,
      songRevenues: songRevenues,
      albumRevenues: albumRevenues,
      weeklyNetForecast: netWeekly,
      monthlyForecast: netWeekly * 4,
      annualForecast: netWeekly * 52,
      weeklySalaries: Math.round(num(bon.totalSalary, 0)),
      weeklyCatalogYield: Math.round(weeklyCatalogYield),
      marginPct: revTotal > 0 ? Math.round(((revTotal - expTotal) / revTotal) * 100) : 0,
    };
  }

  function getMarketIntelligence(state) {
    var emp = ensureEmpireState(state);
    var genres = ensureArray(emp.market.genres).slice().sort(function (a, b) { return b.trend - a.trend; });
    var topGenre = genres[0] || { id: 'pop', name: 'Pop', trend: 1, share: 20 };
    var artistGenre = String(state.artist.genre || 'pop').toLowerCase();
    var myGenreRow = genres.find(function (g) { return g.id === artistGenre; });
    var released = ensureArray(state.songs).filter(function (s) { return s && s.released; });
    var rivals = ensureArray(state.rivals).slice().sort(function (a, b) { return num(b.monthlyListeners || b.fans, 0) - num(a.monthlyListeners || a.fans, 0); }).slice(0, 4);
    var unlockedTerr = Object.keys(emp.territories || {}).filter(function (k) { return emp.territories[k] && emp.territories[k].unlocked; }).length;
    var recs = [];
    if (myGenreRow && myGenreRow.trend >= 2) recs.push('Ton genre (' + myGenreRow.name + ') est en forte hausse (+' + myGenreRow.trend + ') : moment idéal pour publier un projet.');
    else recs.push('Tendance dominante : ' + topGenre.name + ' (+' + topGenre.trend + '). Une fusion au Labo Musical peut booster ton audience.');
    if (unlockedTerr < 3 && num(state.artist.cash, 0) > 15000) recs.push('Expansion recommandée : ouvre un nouveau territoire dans Global Market Expansion.');
    if (emp.brandDeals.length === 0) recs.push('Aucun deal de marque actif : consulte Starz Brands ou AllDeals pour sécuriser ton cash-flow.');
    if (released.length >= 2 && emp.revivals.length === 0) recs.push('Relance ton meilleur titre via Catalog Revival pour capter un second cycle de streams.');
    var growthPct = clamp(Math.round((myGenreRow ? myGenreRow.trend : 0) * 4 + (num(state.artist.fame, 10) / 10) + emp.brandDeals.length * 2), -12, 48);
    return {
      topGenre: topGenre,
      myGenreRow: myGenreRow || null,
      rivals: rivals,
      recommendations: recs,
      growthForecastPct: growthPct,
      unlockedTerritories: unlockedTerr,
    };
  }

  function getLegacyReport(state) {
    var emp = ensureEmpireState(state);
    var songs = ensureArray(state.songs).filter(function (s) { return s && s.released; });
    var topSongs = songs.slice().sort(function (a, b) { return num(b.totalStreams, 0) - num(a.totalStreams, 0); }).slice(0, 5);
    var iconicAlbums = ensureArray(state.projects).filter(function (p) { return p && p.released; }).map(function (p) {
      var tids = ensureArray(p.trackIds);
      var streams = songs.filter(function (s) { return tids.indexOf(s.id) !== -1 || s.projectId === p.id; }).reduce(function (s, x) { return s + num(x.totalStreams, 0); }, 0);
      return { id: p.id, title: p.title, type: String(p.type || 'album').toUpperCase(), streams: Math.round(streams), week: num(p.releaseWeek, 1) };
    }).sort(function (a, b) { return b.streams - a.streams; }).slice(0, 4);
    var bestWeekSong = songs.reduce(function (best, s) { return num(s.bestWeekStreams, 0) > num(best && best.bestWeekStreams, 0) ? s : best; }, null);
    var bestQualitySong = songs.reduce(function (best, s) { return num(s.quality, 0) > num(best && best.quality, 0) ? s : best; }, null);
    var certs = songs.filter(function (s) { return s.certification && s.certification !== 'none'; }).length;
    var activeYears = Math.max(1, Math.ceil(Math.max(1, num(state.artist.weeksActive, 1)) / 52));
    return {
      topSongs: topSongs,
      iconicAlbums: iconicAlbums,
      bestWeekStreams: bestWeekSong ? Math.round(num(bestWeekSong.bestWeekStreams, 0)) : 0,
      bestWeekTitle: bestWeekSong ? bestWeekSong.title : '—',
      bestQuality: bestQualitySong ? Math.round(num(bestQualitySong.quality, 0)) : 0,
      bestQualityTitle: bestQualitySong ? bestQualitySong.title : '—',
      certifications: certs,
      activeYears: activeYears,
      totalStreams: Math.round(num(state.artist.totalStreams, 0)),
      archiveHighlights: emp.archive.slice(0, 5),
    };
  }

  global.StarzEmpireEngine = {
    ensureEmpireState: ensureEmpireState,
    tickEmpireDay: tickEmpireDay,
    tickEmpireWeek: tickEmpireWeek,
    getExecutiveBonuses: getExecutiveBonuses,
    computeCatalogValue: computeCatalogValue,
    getExecutiveSnapshot: getExecutiveSnapshot,
    getFinancialReport: getFinancialReport,
    getMarketIntelligence: getMarketIntelligence,
    getLegacyReport: getLegacyReport,
    recomputeLegacyScore: recomputeLegacyScore,
    updateStudioDna: updateStudioDna,
    saveAlbumUniverse: saveAlbumUniverse,
    addVaultTrack: addVaultTrack,
    advanceVaultTrack: advanceVaultTrack,
    runExperiment: runExperiment,
    runInfluenceAction: runInfluenceAction,
    generateAutopsyForSong: generateAutopsyForSong,
    createSecretCollab: createSecretCollab,
    revealSecretCollab: revealSecretCollab,
    triggerReinvention: triggerReinvention,
    negotiateContract: negotiateContract,
    triggerCreativeCrisis: triggerCreativeCrisis,
    resolveCreativeCrisis: resolveCreativeCrisis,
    launchProjectGenesis: launchProjectGenesis,
    hireExecutive: hireExecutive,
    fireExecutive: fireExecutive,
    rightsAction: rightsAction,
    expandTerritory: expandTerritory,
    respondDealOffer: respondDealOffer,
    manageBrandDeal: manageBrandDeal,
    addPlannerItem: addPlannerItem,
    syncPlannerObjectives: syncPlannerObjectives,
    togglePlannerItem: togglePlannerItem,
    removePlannerItem: removePlannerItem,
    launchCatalogRevival: launchCatalogRevival,
    pitchToRadio: pitchToRadio,
    runAwardCeremony: runAwardCeremony,
    pushTimeline: pushTimeline,
    pushArchive: pushArchive,
    buildAllGptContext: buildAllGptContext,
    buildLocalAdvisorReport: buildLocalAdvisorReport,
    adjustReputation6: adjustReputation6,
    PUBLIC_POSTURES: PUBLIC_POSTURES,
    getPostureModifiers: getPostureModifiers,
    setPublicPosture: setPublicPosture,
  };
})(typeof window !== 'undefined' ? window : globalThis);
