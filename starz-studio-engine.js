(function (global) {
  'use strict';

  function D() { return global.StarzStudioData; }

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  function genId(prefix) {
    return prefix + '_' + Date.now() + '_' + Math.floor(Math.random() * 100000);
  }

  function getFormatRule(bridge, format) {
    var rules = (bridge && bridge.PROJECT_FORMAT_RULES) || [];
    var found = rules.find(function (r) { return r.format === format; });
    if (found) return found;
    if (format === 'single') return { format: 'single', label: 'Single', minTracks: 1, maxTracks: 3, description: '1 à 3 titres', streamMultiplier: 1.0 };
    if (format === 'ep') return { format: 'ep', label: 'EP', minTracks: 4, maxTracks: 6, description: '4 à 6 titres', streamMultiplier: 1.22 };
    if (format === 'mixtape') return { format: 'mixtape', label: 'Mixtape', minTracks: 6, maxTracks: 12, description: '6 à 12 titres', streamMultiplier: 1.32 };
    if (format === 'deluxe') return { format: 'deluxe', label: 'Deluxe', minTracks: 2, maxTracks: 6, description: '2 à 6 bonus', streamMultiplier: 1.65 };
    return { format: 'album', label: 'Album', minTracks: 7, maxTracks: 20, description: '7 à 20 titres', streamMultiplier: 1.55 };
  }

  function ensureStudioState(state) {
    if (!state) return null;
    if (!state.studioPro || typeof state.studioPro !== 'object') {
      state.studioPro = {};
    }
    var sp = state.studioPro;
    if (!Array.isArray(sp.productions)) sp.productions = [];
    if (!Array.isArray(sp.contracts)) sp.contracts = [];
    if (!Array.isArray(sp.sessions)) sp.sessions = [];
    if (!Array.isArray(sp.collaborations)) sp.collaborations = [];
    if (!Array.isArray(sp.ledger)) sp.ledger = [];
    if (!Array.isArray(sp.activityLog)) sp.activityLog = [];
    if (!sp.producersState || typeof sp.producersState !== 'object') sp.producersState = {};
    if (!sp.studiosState || typeof sp.studiosState !== 'object') sp.studiosState = {};
    if (!sp.processedTxKeys || typeof sp.processedTxKeys !== 'object') sp.processedTxKeys = {};
    if (!sp.activeStudioId) sp.activeStudioId = 'home';
    if (typeof sp.globalBudget !== 'number' || !isFinite(sp.globalBudget)) {
      sp.globalBudget = Math.max(1500, Math.round(((state.artist && state.artist.cash) || 5000) * 0.65));
    }

    D().PRODUCERS_CATALOG.forEach(function (p) {
      if (!sp.producersState[p.id]) {
        sp.producersState[p.id] = {
          recruited: p.category === 'debutant',
          negotiatedFee: p.baseFee,
          negotiatedOnce: false,
          productionsCount: 0,
          history: [],
        };
      }
    });

    D().STUDIOS_CATALOG.forEach(function (st) {
      if (!sp.studiosState[st.id]) {
        sp.studiosState[st.id] = {
          owned: !!st.defaultOwned,
          rentedUntilDay: -1,
          equipmentIds: [],
        };
      }
    });

    // Ensure every production track has safe default properties
    sp.productions.forEach(function (prod) {
      if (!Array.isArray(prod.tracks)) prod.tracks = [];
      if (!Array.isArray(prod.expenses)) prod.expenses = [];
      prod.tracks.forEach(function (t) {
        if (!t.id) t.id = genId('trk');
        if (typeof t.durationSec !== 'number' || !isFinite(t.durationSec)) t.durationSec = 195;
        if (!t.status) t.status = 'en_preparation';
        if (typeof t.actualCost !== 'number') t.actualCost = 0;
        if (typeof t.plannedBudget !== 'number') t.plannedBudget = 600;
        if (!Array.isArray(t.collaborators)) t.collaborators = [];
        if (!Array.isArray(t.expenses)) t.expenses = [];
        if (!t.mixTier) t.mixTier = null;
        if (!t.masterTier) t.masterTier = null;
        if (!t.recordingData) {
          t.recordingData = { takes: 0, studioId: sp.activeStudioId || 'home', quality: 0, completed: false, retakes: 0 };
        }
      });
    });

    return sp;
  }

  function logActivity(sp, state, text, category) {
    sp.activityLog.unshift({
      id: genId('act'),
      dayOffset: state && state.artist ? state.artist.dayOffset : 0,
      text: text,
      category: category || 'studio',
      ts: Date.now(),
    });
    if (sp.activityLog.length > 40) sp.activityLog.length = 40;
  }

  function getStudioBonuses(sp, studioId) {
    var st = D().getStudioById(studioId || sp.activeStudioId || 'home');
    var stState = (sp.studiosState && sp.studiosState[st.id]) || { owned: st.defaultOwned, rentedUntilDay: -1, equipmentIds: [] };
    var qualityBonus = st.qualityBonus;
    var costReductionPct = 0;
    var speedBonus = 0;
    var capacityBonus = 0;
    (stState.equipmentIds || []).forEach(function (eid) {
      var eq = D().getEquipmentById(eid);
      if (!eq) return;
      qualityBonus += eq.qualityBonus || 0;
      costReductionPct += eq.costReductionPct || 0;
      speedBonus += eq.sessionSpeedBonus || 0;
      capacityBonus += eq.capacityBonus || 0;
    });
    return {
      studio: st,
      state: stState,
      qualityBonus: qualityBonus,
      costReductionPct: clamp(costReductionPct, 0, 35),
      speedBonus: clamp(speedBonus, 0, 50),
      capacity: st.capacity + capacityBonus,
    };
  }

  function isStudioAccessible(state, studioId) {
    var sp = ensureStudioState(state);
    var st = D().getStudioById(studioId);
    var stState = sp.studiosState[st.id];
    if (!stState) return false;
    if (stState.owned) return true;
    var day = state.artist ? state.artist.dayOffset : 0;
    return stState.rentedUntilDay >= day;
  }

  function getActiveContractForProducer(state, producerId) {
    var sp = ensureStudioState(state);
    var day = state.artist ? state.artist.dayOffset : 0;
    return sp.contracts.find(function (c) {
      return c.producerId === producerId && c.status === 'active' && c.endDay >= day && c.tracksRemaining > 0;
    }) || null;
  }

  function chargeStudio(state, bridge, opts) {
    var sp = ensureStudioState(state);
    var amount = Math.max(0, Math.round(Number(opts.amount) || 0));
    var txKey = opts.txKey || null;
    if (txKey && sp.processedTxKeys[txKey]) {
      return { ok: false, duplicate: true, msg: 'Transaction déjà effectuée.' };
    }
    if (amount > 0 && state.artist.cash < amount) {
      return { ok: false, msg: 'Fonds insuffisants (' + bridge.formatCurrency(amount) + ' requis, ' + bridge.formatCurrency(state.artist.cash) + ' disponible).' };
    }
    if (txKey) sp.processedTxKeys[txKey] = Date.now();
    if (amount > 0) {
      state.artist.cash -= amount;
      state.artist.totalExpenses = (state.artist.totalExpenses || 0) + amount;
      if (bridge && typeof bridge.addFinanceEntry === 'function') {
        state.finances = bridge.addFinanceEntry(state.finances, {
          week: state.artist.weeksActive,
          label: opts.label || 'Dépense Studio',
          category: 'studio',
          amount: -amount,
        });
      }
    }
    var entry = {
      id: genId('stx'),
      txKey: txKey,
      dayOffset: state.artist.dayOffset,
      week: state.artist.weeksActive,
      category: opts.category || 'production',
      label: opts.label || 'Dépense Studio',
      amount: amount,
      productionId: opts.productionId || null,
      trackId: opts.trackId || null,
    };
    sp.ledger.unshift(entry);
    if (sp.ledger.length > 200) sp.ledger.length = 200;

    if (opts.productionId) {
      var prod = sp.productions.find(function (p) { return p.id === opts.productionId; });
      if (prod) {
        prod.actualCost = (prod.actualCost || 0) + amount;
        prod.expenses.unshift(entry);
        if (opts.trackId) {
          var trk = prod.tracks.find(function (t) { return t.id === opts.trackId; });
          if (trk) {
            trk.actualCost = (trk.actualCost || 0) + amount;
            trk.expenses.unshift(entry);
          }
        }
      }
    }
    return { ok: true, entry: entry, amount: amount };
  }

  function computeProducerEffectiveFee(state, producerId, track) {
    var sp = ensureStudioState(state);
    var p = D().getProducerById(producerId);
    var pState = sp.producersState[p.id];
    var fee = pState ? pState.negotiatedFee : p.baseFee;
    var durFactor = D().computeDurationFactor(track ? track.durationSec : 195);
    var typeMeta = D().getProductionTypeMeta(track ? track.productionType : 'originale');
    var raw = fee * durFactor.costMult * typeMeta.costMult;
    var contract = getActiveContractForProducer(state, p.id);
    if (contract) {
      raw = raw * (1 - contract.discountPct / 100);
    }
    var stBon = getStudioBonuses(sp, (track && track.studioId) || sp.activeStudioId);
    raw = raw * (1 - stBon.costReductionPct / 100);
    return Math.max(40, Math.round(raw));
  }

  function computeTrackQualityBreakdown(state, prod, track) {
    var sp = ensureStudioState(state);
    var a = state.artist || {};
    var sk = a.skills || { vocals: 25, writing: 25, production: 25, stage: 20 };
    var p = D().getProducerById(track.producerId || 'prod_nino_b');
    var genreId = track.genre || (prod && prod.genre) || a.genre || 'pop';
    var genreFit = (p.genreRatings && p.genreRatings[genreId]) || 50;
    var typeMeta = D().getProductionTypeMeta(track.productionType || 'originale');
    var stBon = getStudioBonuses(sp, (track.recordingData && track.recordingData.studioId) || track.studioId || sp.activeStudioId);
    var dur = track.durationSec || 195;
    var durSweetSpot = (dur >= 140 && dur <= 275) ? 4 : (dur > 420 ? -2 : 0);

    var prodScore = clamp(Math.round(genreFit * 0.56 + p.creativity * 0.28 + typeMeta.qualityBonus + (track.productionStarted ? 10 : 0)), 15, 100);
    var contract = getActiveContractForProducer(state, p.id);
    var teamScore = clamp(Math.round(sk.production * 0.34 + sk.vocals * 0.22 + p.technical * 0.32 + p.experience * 0.14 + (contract ? 4 : 0)), 18, 100);

    var rec = track.recordingData || {};
    var recBase = rec.completed ? (42 + stBon.qualityBonus * 0.9 + Math.min(18, (rec.takes || 1) * 5) + (rec.budgetInvested ? Math.min(10, rec.budgetInvested / 250) : 0)) : (22 + stBon.qualityBonus * 0.4);
    var recScore = clamp(Math.round(recBase + (sk.vocals * 0.16) + (rec.qualityBonus || 0)), 15, 100);

    var mixTier = track.mixTier ? D().getServiceTier(track.mixTier) : null;
    var mixScore = mixTier
      ? clamp(Math.round(52 + mixTier.mixBonus * 1.45 + p.technical * 0.16 + stBon.qualityBonus * 0.2), 30, 100)
      : clamp(Math.round(28 + stBon.qualityBonus * 0.35), 15, 60);

    var masterTier = track.masterTier ? D().getServiceTier(track.masterTier) : null;
    var masterScore = masterTier
      ? clamp(Math.round(54 + masterTier.masterBonus * 1.5 + stBon.qualityBonus * 0.25), 32, 100)
      : clamp(Math.round(25 + (mixTier ? 12 : 0)), 15, 58);

    var conceptBonus = (prod && prod.concept && prod.concept.length >= 6) ? 6 : 0;
    var genreMatch = genreId === a.genre ? 7 : 0;
    var collabBonus = (track.collaborators && track.collaborators.length > 0) ? Math.min(10, track.collaborators.length * 5) : 0;
    var coherenceScore = clamp(Math.round(52 + conceptBonus + genreMatch + collabBonus + durSweetSpot + (track.style ? 5 : 0) + (track.mood ? 4 : 0)), 25, 100);

    var total = clamp(Math.round(
      prodScore * 0.24 +
      teamScore * 0.16 +
      recScore * 0.22 +
      mixScore * 0.15 +
      masterScore * 0.12 +
      coherenceScore * 0.11
    ), 18, 100);

    var mixDetails = {
      equilibre: clamp(mixScore - 2 + (mixTier ? 3 : 0), 15, 100),
      clarte: clamp(mixScore + (stBon.studio.level >= 2 ? 4 : -2), 15, 100),
      coherence: clamp(Math.round((mixScore + coherenceScore) * 0.5), 15, 100),
      voix: clamp(Math.round((mixScore + sk.vocals) * 0.55), 15, 100),
    };
    var masterDetails = {
      finition: clamp(masterScore + (masterTier && masterTier.id === 'premium' ? 4 : 0), 15, 100),
      optimisation: clamp(masterScore - 1 + (stBon.studio.level >= 3 ? 4 : 0), 15, 100),
      distribution: clamp(masterTier ? (masterScore + 6) : 34, 15, 100),
      validation: clamp(track.status === 'finalise' || track.status === 'archive' ? 100 : (masterTier ? 90 : 30), 0, 100),
    };

    return {
      total: total,
      production: prodScore,
      team: teamScore,
      recording: recScore,
      mixing: mixScore,
      mastering: masterScore,
      coherence: coherenceScore,
      genreFit: genreFit,
      mixDetails: mixDetails,
      masterDetails: masterDetails,
    };
  }

  function computeProductionProgress(prod) {
    var tracks = prod.tracks || [];
    if (tracks.length === 0) return { pct: 0, done: 0, inProgress: 0, pending: 0, totalDurationSec: 0, avgQuality: 0 };
    var done = 0;
    var inProg = 0;
    var pending = 0;
    var pctSum = 0;
    var durSum = 0;
    var qSum = 0;
    tracks.forEach(function (t) {
      var st = D().getStatusMeta(t.status);
      pctSum += st.pct;
      durSum += (t.durationSec || 195);
      qSum += (t.quality || 0);
      if (t.status === 'finalise' || t.status === 'archive') done += 1;
      else if (t.status === 'en_preparation') pending += 1;
      else inProg += 1;
    });
    return {
      pct: Math.round(pctSum / tracks.length),
      done: done,
      inProgress: inProg,
      pending: pending,
      totalDurationSec: durSum,
      avgQuality: Math.round(qSum / tracks.length),
    };
  }

  function refreshProductionMetrics(state, prod) {
    var sumPlanned = 0;
    (prod.tracks || []).forEach(function (t) {
      var bd = computeTrackQualityBreakdown(state, prod, t);
      t.qualityBreakdown = bd;
      t.quality = bd.total;
      sumPlanned += (t.plannedBudget || 0);
    });
    prod.plannedBudget = prod.format === 'single' && prod.tracks[0] ? prod.tracks[0].plannedBudget : Math.max(prod.plannedBudget || 0, sumPlanned);
    prod.progress = computeProductionProgress(prod);
    if (prod.tracks.length > 0 && prod.progress.done === prod.tracks.length) {
      prod.status = 'finalise';
    } else if (prod.progress.inProgress > 0 || prod.progress.done > 0) {
      prod.status = 'en_production';
    } else {
      prod.status = 'en_preparation';
    }
    prod.updatedAt = Date.now();
  }

  function makeTrackObj(state, prod, opts) {
    var o = opts || {};
    var a = state.artist || {};
    var genre = o.genre || (prod && prod.genre) || a.genre || 'pop';
    var durParts = D().clampDurationParts(o.minutes !== undefined ? o.minutes : 3, o.seconds !== undefined ? o.seconds : 15);
    var durSec = D().durationToSeconds(durParts.minutes, durParts.seconds);
    return {
      id: genId('trk'),
      title: (o.title || '').trim() || ('Piste ' + ((prod && prod.tracks ? prod.tracks.length : 0) + 1)),
      genre: genre,
      subGenre: o.subGenre || '',
      style: o.style || D().MUSICAL_STYLES[0],
      mood: o.mood || 'Solaire',
      productionType: o.productionType || 'originale',
      producerId: o.producerId || 'prod_nino_b',
      studioId: o.studioId || (state.studioPro && state.studioPro.activeStudioId) || 'home',
      durationSec: durSec,
      plannedBudget: Math.max(150, toInt(o.plannedBudget, 850)),
      actualCost: 0,
      status: 'en_preparation',
      productionStarted: false,
      mixTier: null,
      masterTier: null,
      recordingData: { takes: 0, studioId: o.studioId || 'home', qualityBonus: 0, budgetInvested: 0, completed: false, retakes: 0 },
      collaborators: Array.isArray(o.collaborators) ? o.collaborators.slice() : [],
      expenses: [],
      quality: 42,
      qualityBreakdown: null,
      vaultSongId: null,
      createdDayOffset: a.dayOffset || 0,
      createdAt: Date.now(),
      explicit: !!o.explicit,
    };
  }

  function createProduction(state, format, meta, bridge) {
    var sp = ensureStudioState(state);
    var rule = getFormatRule(bridge, format);
    var m = meta || {};
    var ts = Date.now();
    var prod = {
      id: genId('sprod'),
      format: rule.format,
      title: (m.title || '').trim() || ('Nouveau ' + rule.label),
      genre: m.genre || state.artist.genre || 'pop',
      subGenre: m.subGenre || '',
      style: m.style || D().MUSICAL_STYLES[0],
      mood: m.mood || 'Solaire',
      concept: (m.concept || '').trim(),
      artDirection: (m.artDirection || '').trim() || 'Direction artistique moderne',
      hostName: rule.format === 'mixtape' ? ((m.hostName || '').trim() || 'DJ Starz') : '',
      parentAlbumId: rule.format === 'deluxe' ? (m.parentAlbumId || null) : null,
      toneIdx: (sp.productions.length || 0) % 6,
      coverUrl: m.coverUrl || '',
      status: 'en_preparation',
      plannedBudget: Math.max(300, toInt(m.plannedBudget, rule.format === 'single' ? 950 : (rule.format === 'deluxe' ? 2600 : (rule.format === 'ep' ? 3500 : (rule.format === 'mixtape' ? 4800 : 8500))))),
      actualCost: 0,
      tracks: [],
      expenses: [],
      releasedProjectId: null,
      createdDayOffset: state.artist.dayOffset || 0,
      createdAt: ts,
      updatedAt: ts,
    };

    var initialCount = rule.format === 'single' ? 1 : clamp(toInt(m.initialTracks, rule.minTracks), 1, rule.maxTracks);
    for (var i = 0; i < initialCount; i++) {
      var trkTitle = rule.format === 'single' ? prod.title : ('Titre ' + (i + 1));
      var trk = makeTrackObj(state, prod, {
        title: trkTitle,
        genre: prod.genre,
        subGenre: prod.subGenre,
        style: prod.style,
        mood: prod.mood,
        productionType: m.productionType || 'originale',
        producerId: m.producerId || 'prod_nino_b',
        studioId: sp.activeStudioId,
        minutes: m.minutes !== undefined ? m.minutes : 3,
        seconds: m.seconds !== undefined ? m.seconds : (12 + (i * 7) % 45),
        plannedBudget: rule.format === 'single' ? prod.plannedBudget : Math.round(prod.plannedBudget / Math.max(1, initialCount)),
      });
      prod.tracks.push(trk);
    }

    refreshProductionMetrics(state, prod);
    sp.productions.unshift(prod);
    logActivity(sp, state, 'Nouvelle production ' + rule.label + ' créée : « ' + prod.title + ' » (' + prod.tracks.length + ' titre(s)).', 'create');
    return { ok: true, production: prod, msg: rule.label + ' « ' + prod.title + ' » créé dans le Studio.' };
  }

  function addTrackToProduction(state, prodId, opts, bridge) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var rule = getFormatRule(bridge, prod.format);
    if (prod.tracks.length >= rule.maxTracks) {
      return { ok: false, msg: 'Limite atteinte pour ' + rule.label + ' (' + rule.maxTracks + ' titres max).' };
    }
    var trk = makeTrackObj(state, prod, opts || {});
    prod.tracks.push(trk);
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Piste ajoutée à « ' + prod.title + ' » : ' + trk.title + '.', 'track');
    return { ok: true, track: trk, msg: '« ' + trk.title + ' » ajouté à la tracklist.' };
  }

  function removeTrackFromProduction(state, prodId, trackId, bridge) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    if (prod.format === 'single' && prod.tracks.length <= 1) {
      return { ok: false, msg: 'Un Single doit conserver au moins 1 morceau.' };
    }
    var before = prod.tracks.length;
    prod.tracks = prod.tracks.filter(function (t) { return t.id !== trackId; });
    if (prod.tracks.length === before) return { ok: false, msg: 'Piste introuvable.' };
    refreshProductionMetrics(state, prod);
    return { ok: true, msg: 'Morceau retiré de la tracklist.' };
  }

  function recruitProducer(state, bridge, producerId) {
    var sp = ensureStudioState(state);
    var p = D().getProducerById(producerId);
    var pState = sp.producersState[p.id];
    if (pState.recruited) return { ok: false, msg: p.name + ' fait déjà partie de votre carnet.' };
    var retainer = Math.round(p.baseFee * 0.45);
    var tx = chargeStudio(state, bridge, {
      amount: retainer,
      category: 'producteurs',
      label: 'Recrutement producteur : ' + p.name,
      txKey: 'recruit_' + p.id,
    });
    if (!tx.ok) return tx;
    pState.recruited = true;
    logActivity(sp, state, 'Producteur recruté : ' + p.name + ' (' + D().getCategoryMeta(p.category).label + ').', 'producer');
    return { ok: true, msg: p.name + ' recruté (' + bridge.formatCurrency(retainer) + ').' };
  }

  function negotiateProducerFee(state, bridge, producerId, offerPct) {
    var sp = ensureStudioState(state);
    var p = D().getProducerById(producerId);
    var pState = sp.producersState[p.id];
    if (pState.negotiatedOnce) return { ok: false, msg: 'Tarif déjà négocié avec ' + p.name + '.' };
    var rep = (state.artist && state.artist.reputation) || 50;
    var discount = clamp(toInt(offerPct, 12), 5, 30);
    var maxAllowed = clamp(Math.round(10 + (rep - 30) * 0.25 + ((state.artist.fame || 0) * 0.12)), 8, 26);
    pState.negotiatedOnce = true;
    if (discount <= maxAllowed) {
      var nextFee = Math.max(p.negotiableMin, Math.round(p.baseFee * (1 - discount / 100)));
      pState.negotiatedFee = nextFee;
      logActivity(sp, state, 'Négociation réussie avec ' + p.name + ' : nouveau tarif ' + bridge.formatCurrency(nextFee) + '.', 'producer');
      return { ok: true, msg: p.name + ' accepte ' + bridge.formatCurrency(nextFee) + '/titre !' };
    }
    logActivity(sp, state, p.name + ' a refusé la remise de ' + discount + '%.', 'producer');
    return { ok: false, msg: p.name + ' refuse une remise de ' + discount + '%. Tarif maintenu.' };
  }

  function signProducerContract(state, bridge, producerId, contractTypeId, prodId) {
    var sp = ensureStudioState(state);
    var p = D().getProducerById(producerId);
    var ct = D().getContractTypeMeta(contractTypeId);
    var pState = sp.producersState[p.id];
    if (!pState.recruited) {
      return { ok: false, msg: 'Recrute d’abord ' + p.name + ' avant de signer un contrat.' };
    }
    var existing = getActiveContractForProducer(state, p.id);
    if (existing) return { ok: false, msg: 'Un contrat actif existe déjà avec ' + p.name + '.' };
    var upfront = Math.round(pState.negotiatedFee * ct.tracksCount * (1 - ct.discountPct / 100) * 0.35);
    var tx = chargeStudio(state, bridge, {
      amount: upfront,
      category: 'contrats',
      label: 'Contrat ' + ct.label + ' — ' + p.name,
      productionId: prodId || null,
      txKey: 'contract_' + p.id + '_' + ct.id + '_' + state.artist.dayOffset,
    });
    if (!tx.ok) return tx;
    var contract = {
      id: genId('ctr'),
      producerId: p.id,
      producerName: p.name,
      contractTypeId: ct.id,
      label: ct.label,
      discountPct: ct.discountPct,
      tracksTotal: ct.tracksCount,
      tracksRemaining: ct.tracksCount,
      startDay: state.artist.dayOffset,
      endDay: state.artist.dayOffset + ct.durationDays,
      upfrontPaid: upfront,
      projectId: prodId || null,
      status: 'active',
    };
    sp.contracts.unshift(contract);
    logActivity(sp, state, 'Contrat signé avec ' + p.name + ' (' + ct.label + ', -' + ct.discountPct + '%).', 'contract');
    return { ok: true, contract: contract, msg: 'Contrat ' + ct.label + ' signé avec ' + p.name + ' !' };
  }

  function startTrackProduction(state, bridge, prodId, trackId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    if (trk.productionStarted) return { ok: false, msg: 'Production déjà lancée pour ce morceau.' };

    var p = D().getProducerById(trk.producerId);
    var fee = computeProducerEffectiveFee(state, p.id, trk);
    var tx = chargeStudio(state, bridge, {
      amount: fee,
      category: 'producteurs',
      label: 'Production « ' + trk.title + ' » (' + p.name + ')',
      productionId: prod.id,
      trackId: trk.id,
      txKey: 'prodstart_' + prod.id + '_' + trk.id,
    });
    if (!tx.ok) return tx;

    trk.productionStarted = true;
    trk.status = 'en_production';
    var pState = sp.producersState[p.id];
    if (pState) {
      pState.productionsCount = (pState.productionsCount || 0) + 1;
      pState.history.unshift({ title: trk.title, project: prod.title, dayOffset: state.artist.dayOffset, fee: fee });
      if (pState.history.length > 20) pState.history.length = 20;
    }
    var contract = getActiveContractForProducer(state, p.id);
    if (contract) {
      contract.tracksRemaining = Math.max(0, contract.tracksRemaining - 1);
      if (contract.tracksRemaining === 0) contract.status = 'completed';
    }
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Production lancée pour « ' + trk.title + ' » avec ' + p.name + '.', 'production');
    return { ok: true, msg: 'Production lancée pour « ' + trk.title + ' » (-' + bridge.formatCurrency(fee) + ').' };
  }

  function rentStudio(state, bridge, studioId, days) {
    var sp = ensureStudioState(state);
    var st = D().getStudioById(studioId);
    var stState = sp.studiosState[st.id];
    if (stState.owned) return { ok: false, msg: 'Vous possédez déjà ' + st.name + '.' };
    if ((state.artist.fans || 0) < st.minFans) {
      return { ok: false, msg: st.name + ' requiert ' + bridge.formatFullNumber(st.minFans) + ' fans.' };
    }
    var rentDays = clamp(toInt(days, 7), 1, 30);
    var cost = Math.round(st.rentCost * (rentDays / 7));
    var tx = chargeStudio(state, bridge, {
      amount: cost,
      category: 'studios',
      label: 'Location ' + st.name + ' (' + rentDays + ' j.)',
      txKey: 'rent_' + st.id + '_' + state.artist.dayOffset + '_' + rentDays,
    });
    if (!tx.ok) return tx;
    var base = Math.max(state.artist.dayOffset, stState.rentedUntilDay || 0);
    stState.rentedUntilDay = base + rentDays;
    sp.activeStudioId = st.id;
    logActivity(sp, state, st.name + ' loué pour ' + rentDays + ' jour(s).', 'studio');
    return { ok: true, msg: st.name + ' loué (' + rentDays + ' j. · ' + bridge.formatCurrency(cost) + ').' };
  }

  function buyStudio(state, bridge, studioId) {
    var sp = ensureStudioState(state);
    var st = D().getStudioById(studioId);
    var stState = sp.studiosState[st.id];
    if (stState.owned) return { ok: false, msg: 'Vous possédez déjà ' + st.name + '.' };
    if ((state.artist.fans || 0) < st.minFans) {
      return { ok: false, msg: st.name + ' requiert ' + bridge.formatFullNumber(st.minFans) + ' fans.' };
    }
    var tx = chargeStudio(state, bridge, {
      amount: st.buyCost,
      category: 'studios',
      label: 'Acquisition ' + st.name,
      txKey: 'buy_' + st.id,
    });
    if (!tx.ok) return tx;
    stState.owned = true;
    sp.activeStudioId = st.id;
    logActivity(sp, state, 'Studio acquis : ' + st.name + ' !', 'studio');
    return { ok: true, msg: 'Félicitations ! Vous possédez ' + st.name + '.' };
  }

  function installEquipment(state, bridge, studioId, equipId) {
    var sp = ensureStudioState(state);
    var st = D().getStudioById(studioId);
    var eq = D().getEquipmentById(equipId);
    var stState = sp.studiosState[st.id];
    if (!eq || !stState) return { ok: false, msg: 'Équipement introuvable.' };
    if (!stState.owned) return { ok: false, msg: 'Il faut posséder ce studio pour y installer des équipements.' };
    if (st.level < eq.minLevel) return { ok: false, msg: 'Requiert un studio de niveau ' + eq.minLevel + '.' };
    if (stState.equipmentIds.indexOf(eq.id) !== -1) return { ok: false, msg: 'Équipement déjà installé.' };
    var tx = chargeStudio(state, bridge, {
      amount: eq.cost,
      category: 'equipements',
      label: eq.name + ' → ' + st.name,
      txKey: 'eq_' + st.id + '_' + eq.id,
    });
    if (!tx.ok) return tx;
    stState.equipmentIds.push(eq.id);
    logActivity(sp, state, 'Amélioration installée dans ' + st.name + ' : ' + eq.name + '.', 'equipment');
    return { ok: true, msg: eq.name + ' installé (+' + eq.qualityBonus + ' qualité).' };
  }

  function createRecordingSession(state, bridge, opts) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === opts.productionId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === opts.trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    var studioId = opts.studioId || sp.activeStudioId || 'home';
    if (!isStudioAccessible(state, studioId)) {
      return { ok: false, msg: 'Louez ou achetez ce studio avant d’y programmer une session.' };
    }
    var stBon = getStudioBonuses(sp, studioId);
    var energyCost = Math.max(4, stBon.studio.energyCost - (stBon.speedBonus >= 20 ? 2 : 0));
    if (state.artist.energy < energyCost) {
      return { ok: false, msg: 'Énergie insuffisante (' + energyCost + ' requis).' };
    }
    var durFactor = D().computeDurationFactor(trk.durationSec);
    var takes = clamp(toInt(opts.takes, 3), 1, 8);
    var extraBudget = Math.max(0, toInt(opts.extraBudget, 0));
    var sessionBase = stBon.studio.owned ? 0 : Math.round(stBon.studio.rentCost * 0.25);
    var cost = Math.max(0, Math.round((sessionBase + (takes * 45) * durFactor.costMult + extraBudget) * (1 - stBon.costReductionPct / 100)));

    var tx = chargeStudio(state, bridge, {
      amount: cost,
      category: opts.isRetake ? 'reprises' : 'enregistrement',
      label: (opts.isRetake ? 'Reprise session : ' : 'Enregistrement : ') + trk.title + ' (' + stBon.studio.name + ')',
      productionId: prod.id,
      trackId: trk.id,
      txKey: 'sess_' + trk.id + '_' + state.artist.dayOffset + '_' + takes + '_' + (opts.isRetake ? 'r' + ((trk.recordingData.retakes || 0) + 1) : 'i'),
    });
    if (!tx.ok) return tx;

    state.artist.energy -= energyCost;
    var daysNeeded = Math.max(1, durFactor.sessionDays - (stBon.speedBonus >= 25 ? 1 : 0));
    var session = {
      id: genId('ses'),
      productionId: prod.id,
      productionTitle: prod.title,
      trackId: trk.id,
      trackTitle: trk.title,
      producerId: opts.producerId || trk.producerId,
      studioId: studioId,
      studioName: stBon.studio.name,
      takes: takes,
      hours: Math.round((durFactor.sessionHours + takes * 0.5) * 10) / 10,
      cost: cost,
      extraBudget: extraBudget,
      isRetake: !!opts.isRetake,
      startDay: state.artist.dayOffset,
      endDay: state.artist.dayOffset + daysNeeded,
      progressPct: 35,
      status: 'en_cours',
    };
    sp.sessions.unshift(session);
    trk.studioId = studioId;
    trk.recordingData.studioId = studioId;
    trk.recordingData.budgetInvested = (trk.recordingData.budgetInvested || 0) + cost;
    if (opts.isRetake) trk.recordingData.retakes = (trk.recordingData.retakes || 0) + 1;
    if (trk.status === 'en_preparation') trk.status = 'en_production';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Session programmée pour « ' + trk.title + ' » à ' + stBon.studio.name + ' (' + takes + ' prises).', 'session');
    return { ok: true, session: session, msg: 'Session créée pour « ' + trk.title + ' » (-' + bridge.formatCurrency(cost) + ').' };
  }

  function completeSessionNow(state, sessionId) {
    var sp = ensureStudioState(state);
    var ses = sp.sessions.find(function (s) { return s.id === sessionId; });
    if (!ses || ses.status === 'terminee') return { ok: false, msg: 'Session introuvable ou déjà terminée.' };
    ses.progressPct = 100;
    ses.status = 'terminee';
    var prod = sp.productions.find(function (p) { return p.id === ses.productionId; });
    if (prod) {
      var trk = prod.tracks.find(function (t) { return t.id === ses.trackId; });
      if (trk) {
        trk.recordingData.takes = Math.max(trk.recordingData.takes || 0, ses.takes);
        trk.recordingData.completed = true;
        trk.recordingData.qualityBonus = clamp((trk.recordingData.qualityBonus || 0) + (ses.isRetake ? 5 : 2), 0, 14);
        if (trk.status === 'en_preparation' || trk.status === 'en_production') {
          trk.status = 'enregistrement_termine';
        }
        if (state.artist.skills) {
          state.artist.skills.vocals = clamp((state.artist.skills.vocals || 25) + 1, 1, 99);
          state.artist.skills.production = clamp((state.artist.skills.production || 25) + 1, 1, 99);
        }
      }
      refreshProductionMetrics(state, prod);
    }
    logActivity(sp, state, 'Enregistrement terminé : « ' + ses.trackTitle + ' ».', 'session');
    return { ok: true, msg: 'Session terminée pour « ' + ses.trackTitle + ' » !' };
  }

  function applyMixing(state, bridge, prodId, trackId, tierId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    var tier = D().getServiceTier(tierId);
    var stBon = getStudioBonuses(sp, trk.studioId || sp.activeStudioId);
    var durFactor = D().computeDurationFactor(trk.durationSec);
    var cost = Math.round(tier.mixCost * durFactor.costMult * (1 - stBon.costReductionPct / 100));
    var tx = chargeStudio(state, bridge, {
      amount: cost,
      category: 'mixage',
      label: 'Mixage ' + tier.label + ' — « ' + trk.title + ' »',
      productionId: prod.id,
      trackId: trk.id,
      txKey: 'mix_' + trk.id + '_' + tier.id + '_' + (trk.mixTier || 'none'),
    });
    if (!tx.ok) return tx;
    trk.mixTier = tier.id;
    trk.status = trk.masterTier ? 'finalise' : 'en_mixage';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Mixage ' + tier.label + ' appliqué sur « ' + trk.title + ' ».', 'mix');
    return { ok: true, msg: 'Mixage ' + tier.label + ' validé (-' + bridge.formatCurrency(cost) + ').' };
  }

  function applyMastering(state, bridge, prodId, trackId, tierId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    var tier = D().getServiceTier(tierId);
    var stBon = getStudioBonuses(sp, trk.studioId || sp.activeStudioId);
    var durFactor = D().computeDurationFactor(trk.durationSec);
    var cost = Math.round(tier.masterCost * durFactor.costMult * (1 - stBon.costReductionPct / 100));
    var tx = chargeStudio(state, bridge, {
      amount: cost,
      category: 'mastering',
      label: 'Mastering ' + tier.label + ' — « ' + trk.title + ' »',
      productionId: prod.id,
      trackId: trk.id,
      txKey: 'master_' + trk.id + '_' + tier.id + '_' + (trk.masterTier || 'none'),
    });
    if (!tx.ok) return tx;
    trk.masterTier = tier.id;
    trk.status = 'finalise';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Mastering ' + tier.label + ' finalisé sur « ' + trk.title + ' ».', 'master');
    return { ok: true, msg: 'Mastering ' + tier.label + ' terminé ! Qualité : ' + trk.quality + '/100.' };
  }

  function getAvailableCollabArtists(bridge) {
    var base = (bridge && bridge.FEATURING_ARTISTS) || [];
    var extra = D().COLLAB_ROSTER_EXTRA || [];
    var merged = [];
    base.forEach(function (f) {
      merged.push({ name: f.name, genre: f.genre, cost: f.cost, minFans: f.minFans || 0, boost: f.boost || 12 });
    });
    extra.forEach(function (e) {
      if (!merged.some(function (m) { return m.name === e.name; })) {
        merged.push({ name: e.name, genre: e.genre, cost: e.cost, minFans: e.minFans || 0, boost: e.boost || 14 });
      }
    });
    return merged;
  }

  function proposeCollaboration(state, bridge, opts) {
    var sp = ensureStudioState(state);
    var artists = getAvailableCollabArtists(bridge);
    var target = artists.find(function (x) { return x.name === opts.artistName; });
    if (!target) return { ok: false, msg: 'Artiste introuvable.' };
    var offerFee = Math.max(0, toInt(opts.offerFee, target.cost));
    var revenueSplit = clamp(toInt(opts.revenueSplit, 25), 5, 60);
    var creditSplit = clamp(toInt(opts.creditSplit, 35), 10, 70);
    var fans = (state.artist && state.artist.fans) || 0;
    var rep = (state.artist && state.artist.reputation) || 50;

    // Deterministic acceptance check based on fame, offer vs asking fee, and revenue split
    var feeRatio = target.cost > 0 ? (offerFee / target.cost) : 1;
    var appeal = feeRatio * 55 + revenueSplit * 0.8 + (rep - 30) * 0.35 + (fans >= target.minFans ? 18 : -22);
    var accepted = appeal >= 62;

    var collab = {
      id: genId('col'),
      artistName: target.name,
      genre: target.genre,
      offerFee: offerFee,
      askingFee: target.cost,
      creditSplit: creditSplit,
      revenueSplit: revenueSplit,
      productionId: opts.productionId || null,
      trackId: opts.trackId || null,
      status: accepted ? 'acceptee' : 'refusee',
      reason: accepted ? 'Proposition alignée avec la notoriété et le partage.' : (fans < target.minFans ? 'Notoriété insuffisante ou cachet trop bas.' : 'Cachet ou part de revenus jugés insuffisants.'),
      dayOffset: state.artist.dayOffset || 0,
      paid: false,
    };

    if (accepted) {
      var tx = chargeStudio(state, bridge, {
        amount: offerFee,
        category: 'collaborations',
        label: 'Collaboration avec ' + target.name,
        productionId: opts.productionId || null,
        trackId: opts.trackId || null,
        txKey: 'collab_' + collab.id,
      });
      if (!tx.ok) return tx;
      collab.paid = true;
      if (opts.productionId && opts.trackId) {
        var prod = sp.productions.find(function (p) { return p.id === opts.productionId; });
        if (prod) {
          var trk = prod.tracks.find(function (t) { return t.id === opts.trackId; });
          if (trk) {
            if (!trk.collaborators.some(function (c) { return c.name === target.name; })) {
              trk.collaborators.push({ name: target.name, creditSplit: creditSplit, revenueSplit: revenueSplit, fee: offerFee });
            }
            refreshProductionMetrics(state, prod);
          }
        }
      }
      logActivity(sp, state, target.name + ' a accepté la collaboration (' + creditSplit + '% crédits · ' + revenueSplit + '% revenus).', 'collab');
    } else {
      logActivity(sp, state, target.name + ' a décliné l’invitation.', 'collab');
    }
    sp.collaborations.unshift(collab);
    return {
      ok: accepted,
      collab: collab,
      msg: accepted ? (target.name + ' accepte la collaboration !') : (target.name + ' refuse : ' + collab.reason),
    };
  }

  function finalizeTrackToVault(state, bridge, prodId, trackId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    if (trk.vaultSongId && state.songs.some(function (s) { return s.id === trk.vaultSongId; })) {
      return { ok: false, msg: 'Ce morceau est déjà enregistré dans votre catalogue finalisé.' };
    }
    refreshProductionMetrics(state, prod);
    var p = D().getProducerById(trk.producerId);
    var st = D().getStudioById(trk.studioId || sp.activeStudioId);
    var featName = trk.collaborators && trk.collaborators[0] ? trk.collaborators[0].name : null;
    var songId = 'song_' + Date.now() + '_' + Math.floor(Math.random() * 10000);
    var bd = trk.qualityBreakdown || computeTrackQualityBreakdown(state, prod, trk);

    var song = {
      id: songId,
      title: trk.title,
      genre: trk.genre || prod.genre,
      subGenre: trk.subGenre || '',
      language: 'Français',
      mood: trk.mood || 'Solaire',
      theme: prod.concept ? prod.concept.slice(0, 32) : 'Ambition',
      vocalStyle: 'Voix claire',
      quality: clamp(bd.total, 25, 99),
      writingQuality: clamp(bd.coherence, 25, 99),
      productionQuality: clamp(Math.round((bd.production + bd.recording + bd.mixing + bd.mastering) / 4), 25, 99),
      coherenceScore: clamp(bd.coherence, 25, 99),
      studioName: st.name,
      producerName: p.name,
      featuringArtist: featName,
      credits: [{ id: genId('cr'), role: 'Artiste principal', name: state.artist.stageName, split: Math.max(20, 100 - (trk.collaborators[0] ? trk.collaborators[0].creditSplit : 0)) }]
        .concat(trk.collaborators.map(function (c) { return { id: genId('cr'), role: 'Featuring', name: c.name, split: c.creditSplit }; }))
        .concat([{ id: genId('cr'), role: 'Producteur', name: p.name, split: 0 }]),
      lyricSections: [],
      coverUrl: prod.coverUrl || '',
      toneIdx: prod.toneIdx || 0,
      durationSec: trk.durationSec,
      explicit: !!trk.explicit,
      isFinalized: true,
      studioProductionId: prod.id,
      studioTrackId: trk.id,
      released: false,
      releaseOutcome: null,
      releaseWeek: null,
      releaseDayOffset: null,
      weeklyStreams: 0,
      dailyStreams: 0,
      totalStreams: 0,
      streamHistory: [],
      bestWeekStreams: 0,
      revenueEarned: 0,
      peakChartPos: null,
      currentChartPos: null,
      promoApplied: [],
      promoCount: 0,
      hasClip: false,
      clipStyle: null,
      certification: 'none',
      lifecyclePhase: 'sortie',
      viralBoostWeeks: 0,
      tiktokUses: 0,
      tiktokVirality: 0,
    };

    state.songs.unshift(song);
    trk.vaultSongId = songId;
    trk.status = 'finalise';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, '« ' + trk.title + ' » finalisé et envoyé au catalogue (' + song.quality + '/99).', 'final');
    return { ok: true, song: song, msg: '« ' + trk.title + ' » ajouté au Coffre finalisé (Qualité ' + song.quality + '/99).' };
  }

  function publishProductionProject(state, bridge, prodId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    if (prod.releasedProjectId) return { ok: false, msg: 'Ce projet a déjà été publié.' };
    var rule = getFormatRule(bridge, prod.format);
    if (prod.tracks.length < rule.minTracks || prod.tracks.length > rule.maxTracks) {
      return { ok: false, msg: rule.label + ' requiert entre ' + rule.minTracks + ' et ' + rule.maxTracks + ' titres.' };
    }
    var songIds = [];
    for (var i = 0; i < prod.tracks.length; i++) {
      var trk = prod.tracks[i];
      if (!trk.vaultSongId || !state.songs.some(function (s) { return s.id === trk.vaultSongId; })) {
        finalizeTrackToVault(state, bridge, prod.id, trk.id);
      }
      if (trk.vaultSongId) songIds.push(trk.vaultSongId);
    }
    if (bridge && typeof bridge.releaseProjectFromVault === 'function') {
      var res = bridge.releaseProjectFromVault(state, prod.title, prod.format, songIds, prod.format === 'deluxe' ? (prod.parentAlbumId || null) : null, {
        genre: prod.genre,
        description: prod.concept,
        artDirection: prod.artDirection,
        coverUrl: prod.coverUrl,
        credits: state.artist.stageName,
        promoBudget: 0,
      });
      if (!res.ok) return res;
      prod.releasedProjectId = res.project ? res.project.id : ('pub_' + Date.now());
      prod.status = 'finalise';
      logActivity(sp, state, rule.label + ' « ' + prod.title + ' » publié sur Alltify & Chartz !', 'release');
      return res;
    }
    return { ok: false, msg: 'Module de publication indisponible.' };
  }

  function shareStudioAnnouncement(state, platform, prodId, trackId) {
    var sp = ensureStudioState(state);
    var prod = prodId ? sp.productions.find(function (p) { return p.id === prodId; }) : null;
    var trk = prod && trackId ? prod.tracks.find(function (t) { return t.id === trackId; }) : null;
    var label = trk ? trk.title : (prod ? prod.title : 'Ma nouvelle session studio');
    var handle = '@' + String(state.artist.stageName || 'artiste').toLowerCase().replace(/[^a-z0-9]/g, '');
    var durText = trk ? D().formatDurationMMSS(trk.durationSec) : '';
    var copyMap = {
      allgram: 'En studio sur « ' + label + ' »' + (durText ? ' (' + durText + ')' : '') + '. La suite arrive bientôt.',
      alltok: 'Extrait studio de « ' + label + ' » en exclusivité ! Qu’en pensez-vous ?',
      alltub: 'Coulisses Studio — « ' + label + ' »' + (prod ? ' (' + prod.format.toUpperCase() + ')' : ''),
      allx: 'Session studio intense sur « ' + label + ' ». Hâte de vous faire écouter !',
    };
    var post = {
      id: genId('sp_st_' + platform),
      platform: platform,
      authorId: 'player',
      authorName: state.artist.stageName,
      authorHandle: handle,
      authorAvatar: state.artist.avatarUrl,
      verified: (state.artist.fame || 0) >= 25,
      isPlayer: true,
      isAi: false,
      tag: '#Studio',
      hashtags: ['#Studio', '#AllStarz'],
      title: platform === 'alltub' ? copyMap.alltub : undefined,
      content: copyMap[platform] || copyMap.allgram,
      toneIdx: prod ? prod.toneIdx : 0,
      attachedSongTitle: label,
      likes: Math.max(2, Math.round((state.artist.fans || 40) * 0.03)),
      liked: false,
      reposts: Math.max(0, Math.round((state.artist.fans || 40) * 0.008)),
      reposted: false,
      views: Math.max(40, Math.round((state.artist.fans || 40) * 0.35)),
      comments: [],
      createdAt: Date.now(),
    };
    if (!Array.isArray(state.socialPosts)) state.socialPosts = [];
    state.socialPosts.unshift(post);
    logActivity(sp, state, 'Annonce partagée sur ' + platform.toUpperCase() + ' : « ' + label + ' ».', 'social');
    return { ok: true, msg: 'Publication envoyée sur ' + platform.toUpperCase() + ' !' };
  }

  function tickStudioDay(state) {
    var sp = ensureStudioState(state);
    if (!sp || !state.artist) return;
    var day = state.artist.dayOffset;
    var completed = 0;

    sp.sessions.forEach(function (ses) {
      if (ses.status === 'en_cours') {
        if (day >= ses.endDay) {
          completeSessionNow(state, ses.id);
          completed += 1;
        } else {
          var span = Math.max(1, ses.endDay - ses.startDay);
          ses.progressPct = clamp(Math.round(((day - ses.startDay) / span) * 100), 20, 92);
        }
      }
    });

    sp.contracts.forEach(function (c) {
      if (c.status === 'active' && day > c.endDay) {
        c.status = 'expired';
        logActivity(sp, state, 'Contrat expiré avec ' + c.producerName + ' (' + c.label + ').', 'contract');
      }
    });

    return { completedSessions: completed };
  }

  function getOverviewStats(state) {
    var sp = ensureStudioState(state);
    var totalProductions = sp.productions.length;
    var inProgress = sp.productions.filter(function (p) { return p.status === 'en_production' || p.status === 'en_preparation'; }).length;
    var finalized = sp.productions.filter(function (p) { return p.status === 'finalise'; }).length;
    var scheduledSessions = sp.sessions.filter(function (s) { return s.status === 'en_cours'; }).length;
    var totalSpent = sp.ledger.reduce(function (acc, item) { return acc + (item.amount || 0); }, 0);
    var totalTracks = sp.productions.reduce(function (acc, p) { return acc + (p.tracks ? p.tracks.length : 0); }, 0);
    var avgQuality = 0;
    if (totalTracks > 0) {
      var qSum = 0;
      sp.productions.forEach(function (p) {
        (p.tracks || []).forEach(function (t) { qSum += (t.quality || 0); });
      });
      avgQuality = Math.round(qSum / totalTracks);
    }
    var activeContracts = sp.contracts.filter(function (c) { return c.status === 'active'; }).length;
    var ownedStudios = Object.keys(sp.studiosState).filter(function (k) { return sp.studiosState[k].owned; }).length;
    return {
      totalProductions: totalProductions,
      inProgress: inProgress,
      finalized: finalized,
      scheduledSessions: scheduledSessions,
      totalSpent: totalSpent,
      availableBudget: Math.max(0, state.artist.cash || 0),
      totalTracks: totalTracks,
      avgQuality: avgQuality,
      activeContracts: activeContracts,
      ownedStudios: ownedStudios,
    };
  }

  global.StarzStudioEngine = {
    getFormatRule: getFormatRule,
    ensureStudioState: ensureStudioState,
    getStudioBonuses: getStudioBonuses,
    isStudioAccessible: isStudioAccessible,
    getActiveContractForProducer: getActiveContractForProducer,
    computeProducerEffectiveFee: computeProducerEffectiveFee,
    computeTrackQualityBreakdown: computeTrackQualityBreakdown,
    computeProductionProgress: computeProductionProgress,
    refreshProductionMetrics: refreshProductionMetrics,
    createProduction: createProduction,
    addTrackToProduction: addTrackToProduction,
    removeTrackFromProduction: removeTrackFromProduction,
    recruitProducer: recruitProducer,
    negotiateProducerFee: negotiateProducerFee,
    signProducerContract: signProducerContract,
    startTrackProduction: startTrackProduction,
    rentStudio: rentStudio,
    buyStudio: buyStudio,
    installEquipment: installEquipment,
    createRecordingSession: createRecordingSession,
    completeSessionNow: completeSessionNow,
    applyMixing: applyMixing,
    applyMastering: applyMastering,
    getAvailableCollabArtists: getAvailableCollabArtists,
    proposeCollaboration: proposeCollaboration,
    finalizeTrackToVault: finalizeTrackToVault,
    publishProductionProject: publishProductionProject,
    shareStudioAnnouncement: shareStudioAnnouncement,
    tickStudioDay: tickStudioDay,
    getOverviewStats: getOverviewStats,
    chargeStudio: chargeStudio,
  };
})(typeof window !== 'undefined' ? window : globalThis);
