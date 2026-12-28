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

  function emitBus(state, type, data, dedupeKey) {
    if (global.StarzIndustryBus && typeof global.StarzIndustryBus.emit === 'function') {
      return global.StarzIndustryBus.emit(state, {
        type: type,
        origin: 'studio',
        dedupeKey: dedupeKey || null,
        data: data || {},
      });
    }
    return null;
  }

  function cloneSimple(obj) {
    try { return JSON.parse(JSON.stringify(obj)); } catch (_) { return obj; }
  }

  function ensureTrackStages(track, state) {
    var stagesDef = D().PRODUCTION_STAGES || [];
    if (!track.stages || typeof track.stages !== 'object') {
      track.stages = {};
    }
    var day = (state && state.artist && state.artist.dayOffset) || track.createdDayOffset || 0;
    stagesDef.forEach(function (st) {
      if (!track.stages[st.id] || typeof track.stages[st.id] !== 'object') {
        var preDone = false;
        if (st.id === 'production' && track.productionStarted) preDone = true;
        if (st.id === 'enregistrement' && track.recordingData && track.recordingData.completed) preDone = true;
        if (st.id === 'mixage' && track.mixTier) preDone = true;
        if (st.id === 'mastering' && track.masterTier) preDone = true;
        if (st.id === 'validation' && (track.status === 'finalise' || track.vaultSongId)) preDone = true;
        track.stages[st.id] = {
          id: st.id,
          status: preDone ? 'completed' : 'pending',
          cost: 0,
          days: st.baseDays || 0,
          quality: preDone ? Math.max(50, track.quality || 60) : 0,
          approachId: null,
          notes: '',
          startedDay: preDone ? day : null,
          completedDay: preDone ? day : null,
          attempts: preDone ? 1 : 0,
        };
      }
    });
    return track.stages;
  }

  function ensureTrackVersions(track, state, prod) {
    if (!Array.isArray(track.versions)) track.versions = [];
    if (track.versions.length === 0) {
      var initType = track.status === 'finalise' || track.vaultSongId ? 'final_master' : (track.productionStarted ? 'original' : 'demo');
      var initMeta = D().getVersionTypeMeta(initType);
      var vid = genId('ver');
      track.versions.push({
        id: vid,
        versionNumber: 1,
        type: initMeta.id,
        label: initMeta.label + ' v1',
        parentVersionId: null,
        durationSec: track.durationSec || 195,
        bpm: track.bpm || 120,
        mixTier: track.mixTier || null,
        masterTier: track.masterTier || null,
        producerId: track.producerId || 'prod_nino_b',
        collaborators: cloneSimple(track.collaborators || []),
        quality: track.quality || 42,
        identity: track.identity ? cloneSimple(track.identity) : null,
        cost: track.actualCost || 0,
        status: track.status === 'finalise' ? 'finalized' : 'draft',
        note: 'Version initiale enregistrée automatiquement.',
        createdDayOffset: (state && state.artist && state.artist.dayOffset) || track.createdDayOffset || 0,
        createdAt: track.createdAt || Date.now(),
        history: [{ at: Date.now(), dayOffset: (state && state.artist && state.artist.dayOffset) || 0, text: 'Création ' + initMeta.label }],
      });
      track.activeVersionId = vid;
    } else if (!track.activeVersionId || !track.versions.some(function (v) { return v.id === track.activeVersionId; })) {
      track.activeVersionId = track.versions[track.versions.length - 1].id;
    }
    return track.versions;
  }

  var inEnsureStudio = false;

  function ensureStudioState(state) {
    if (!state) return null;
    if (!state.studioPro || typeof state.studioPro !== 'object') {
      state.studioPro = {};
    }
    var sp = state.studioPro;
    if (typeof sp.schemaVersion !== 'number' || sp.schemaVersion < 2) {
      sp.schemaVersion = 2;
    }
    if (!Array.isArray(sp.productions)) sp.productions = [];
    if (!Array.isArray(sp.contracts)) sp.contracts = [];
    if (!Array.isArray(sp.sessions)) sp.sessions = [];
    if (!Array.isArray(sp.collaborations)) sp.collaborations = [];
    if (!Array.isArray(sp.collabRequests)) sp.collabRequests = [];
    if (!sp.artistRelations || typeof sp.artistRelations !== 'object') sp.artistRelations = {};
    if (typeof sp.lastCollabIncomingDay !== 'number' || !isFinite(sp.lastCollabIncomingDay)) {
      sp.lastCollabIncomingDay = -5;
    }
    if (!Array.isArray(sp.vaultItems)) sp.vaultItems = [];
    sp.vaultItems.forEach(function (vi) {
      if (!vi || typeof vi !== 'object') return;
      if (!Array.isArray(vi.versions)) vi.versions = [];
      if (!vi.status) vi.status = 'archived';
      if (!Array.isArray(vi.collaborators)) vi.collaborators = [];
    });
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

    // Safe migration for every existing production track (preserves IDs & existing values)
    var needsIdentity = [];
    sp.productions.forEach(function (prod) {
      if (!Array.isArray(prod.tracks)) prod.tracks = [];
      if (!Array.isArray(prod.expenses)) prod.expenses = [];
      if (prod.paused === undefined) prod.paused = false;
      if (!prod.pauseReason) prod.pauseReason = '';
      prod.tracks.forEach(function (t) {
        if (!t.id) t.id = genId('trk');
        if (typeof t.durationSec !== 'number' || !isFinite(t.durationSec)) t.durationSec = 195;
        if (typeof t.bpm !== 'number' || !isFinite(t.bpm)) t.bpm = 120;
        if (!t.status) t.status = 'en_preparation';
        if (typeof t.actualCost !== 'number') t.actualCost = 0;
        if (typeof t.plannedBudget !== 'number') t.plannedBudget = 600;
        if (!Array.isArray(t.collaborators)) t.collaborators = [];
        if (!Array.isArray(t.expenses)) t.expenses = [];
        if (!t.mixTier) t.mixTier = null;
        if (!t.masterTier) t.masterTier = null;
        if (t.paused === undefined) t.paused = false;
        if (!t.pauseReason) t.pauseReason = '';
        if (t.abandoned === undefined) t.abandoned = false;
        if (!t.recordingData) {
          t.recordingData = { takes: 0, studioId: sp.activeStudioId || 'home', quality: 0, completed: false, retakes: 0 };
        }
        ensureTrackStages(t, state);
        ensureTrackVersions(t, state, prod);
        if (!t.identity) needsIdentity.push({ prod: prod, track: t });
      });
    });

    if (needsIdentity.length > 0 && !inEnsureStudio) {
      inEnsureStudio = true;
      try {
        needsIdentity.forEach(function (pair) {
          var legBd = computeTrackQualityBreakdown(state, pair.prod, pair.track);
          pair.track.qualityBreakdown = legBd;
          pair.track.identity = computeSongIdentity(state, pair.prod, pair.track, legBd);
          if (typeof pair.track.quality !== 'number' || !isFinite(pair.track.quality)) {
            pair.track.quality = legBd.total;
          }
          if (Array.isArray(pair.track.versions) && pair.track.versions[0] && !pair.track.versions[0].identity) {
            pair.track.versions[0].identity = cloneSimple(pair.track.identity);
            pair.track.versions[0].quality = pair.track.quality;
          }
        });
      } finally {
        inEnsureStudio = false;
      }
    }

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

  function computeSongIdentity(state, prod, track, bdInput) {
    var a = (state && state.artist) || {};
    var sk = a.skills || { vocals: 25, writing: 25, production: 25, stage: 20 };
    var p = D().getProducerById(track.producerId || 'prod_nino_b');
    var bd = bdInput || computeTrackQualityBreakdown(state, prod, track);
    var stages = track.stages || {};
    var approaches = D().STAGE_APPROACHES || {};

    var modOrig = 0, modCoh = 0, modComm = 0, modCult = 0, modIntl = 0;
    ['conceptualisation', 'composition', 'ecriture'].forEach(function (sid) {
      var st = stages[sid];
      if (!st || !st.approachId || !approaches[sid]) return;
      var pick = approaches[sid].find(function (x) { return x.id === st.approachId; });
      if (!pick) return;
      modOrig += pick.originality || 0;
      modCoh += pick.coherence || 0;
      modComm += pick.commercial || 0;
      modCult += pick.cultural || 0;
      modIntl += pick.international || 0;
    });

    var compDone = stages.composition && stages.composition.status === 'completed';
    var writDone = stages.ecriture && stages.ecriture.status === 'completed';
    var concDone = stages.conceptualisation && stages.conceptualisation.status === 'completed';

    var activeVer = Array.isArray(track.versions)
      ? track.versions.find(function (v) { return v.id === track.activeVersionId; })
      : null;
    var verMeta = activeVer ? D().getVersionTypeMeta(activeVer.type) : D().getVersionTypeMeta('original');

    var genreId = track.genre || (prod && prod.genre) || a.genre || 'pop';
    var isHomeGenre = genreId === a.genre;
    var hasCollab = Array.isArray(track.collaborators) && track.collaborators.length > 0;
    var typeMeta = D().getProductionTypeMeta(track.productionType || 'originale');
    var dur = track.durationSec || 195;
    var radioBonus = (dur >= 145 && dur <= 225) ? 6 : (dur > 330 ? -5 : 0);

    var originality = clamp(Math.round(42 + p.creativity * 0.34 + typeMeta.qualityBonus * 1.4 + modOrig + (verMeta.originalityDelta || 0) + (concDone ? 6 : 0)), 15, 100);
    var sonicIdentity = clamp(Math.round(bd.production * 0.45 + bd.coherence * 0.35 + (track.style ? 10 : 0) + (concDone ? 6 : 0)), 15, 100);
    var artisticCoherence = clamp(Math.round(bd.coherence * 0.72 + modCoh + (concDone ? 8 : 0) + (isHomeGenre ? 7 : 0)), 15, 100);
    var compositionQuality = clamp(Math.round(36 + sk.writing * 0.36 + p.creativity * 0.24 + (compDone ? 14 : 0) + (writDone ? 8 : 0)), 15, 100);
    var productionQuality = clamp(bd.production, 15, 100);
    var recordingQuality = clamp(bd.recording, 15, 100);
    var mixingQuality = clamp(bd.mixing, 15, 100);
    var masteringQuality = clamp(bd.mastering, 15, 100);
    var commercialPotential = clamp(Math.round(bd.total * 0.56 + bd.genreFit * 0.22 + radioBonus + modComm + (verMeta.commercialDelta || 0) + (hasCollab ? 7 : 0)), 15, 100);
    var internationalPotential = clamp(Math.round(34 + bd.mastering * 0.25 + p.reputation * 0.24 + (genreId === 'pop' || genreId === 'afrobeat' || genreId === 'electro' || genreId === 'latin' ? 10 : 2) + modIntl + (hasCollab ? 6 : 0)), 15, 100);
    var culturalPotential = clamp(Math.round(32 + originality * 0.32 + compositionQuality * 0.24 + (writDone ? 8 : 0) + modCult + (hasCollab ? 5 : 0)), 15, 100);
    var audienceFit = clamp(Math.round(42 + (isHomeGenre ? 18 : 2) + bd.coherence * 0.26 + (commercialPotential > 65 ? 8 : 0) + (track.mood ? 4 : 0)), 15, 100);

    return {
      originality: originality,
      sonicIdentity: sonicIdentity,
      artisticCoherence: artisticCoherence,
      compositionQuality: compositionQuality,
      productionQuality: productionQuality,
      recordingQuality: recordingQuality,
      mixingQuality: mixingQuality,
      masteringQuality: masteringQuality,
      commercialPotential: commercialPotential,
      internationalPotential: internationalPotential,
      culturalPotential: culturalPotential,
      audienceFit: audienceFit,
    };
  }

  function computeProductionProgress(prod) {
    var tracks = prod.tracks || [];
    if (tracks.length === 0) return { pct: 0, done: 0, inProgress: 0, pending: 0, paused: 0, totalDurationSec: 0, avgQuality: 0 };
    var done = 0;
    var inProg = 0;
    var pending = 0;
    var paused = 0;
    var pctSum = 0;
    var durSum = 0;
    var qSum = 0;
    var stagesDef = D().PRODUCTION_STAGES || [];
    tracks.forEach(function (t) {
      var stPct = D().getStatusMeta(t.status).pct;
      if (t.stages && stagesDef.length > 0) {
        var doneStages = 0;
        for (var i = 0; i < stagesDef.length; i++) {
          var s = t.stages[stagesDef[i].id];
          if (s && s.status === 'completed') doneStages += 1;
        }
        stPct = Math.max(stPct, Math.round((doneStages / stagesDef.length) * 100));
      }
      pctSum += stPct;
      durSum += (t.durationSec || 195);
      qSum += (t.quality || 0);
      if (t.paused) paused += 1;
      else if (t.status === 'finalise' || t.status === 'archive') done += 1;
      else if (t.status === 'en_preparation') pending += 1;
      else inProg += 1;
    });
    return {
      pct: Math.round(pctSum / tracks.length),
      done: done,
      inProgress: inProg,
      pending: pending,
      paused: paused,
      totalDurationSec: durSum,
      avgQuality: Math.round(qSum / tracks.length),
    };
  }

  function refreshProductionMetrics(state, prod) {
    if (!state || !prod) return;
    if (!Array.isArray(prod.tracks)) prod.tracks = [];
    var sumPlanned = 0;
    (prod.tracks || []).forEach(function (t) {
      ensureTrackStages(t, state);
      var bd = computeTrackQualityBreakdown(state, prod, t);
      t.qualityBreakdown = bd;
      t.identity = computeSongIdentity(state, prod, t, bd);
      t.quality = bd.total;
      ensureTrackVersions(t, state, prod);
      sumPlanned += (t.plannedBudget || 0);
    });
    prod.plannedBudget = prod.format === 'single' && prod.tracks[0] ? prod.tracks[0].plannedBudget : Math.max(prod.plannedBudget || 0, sumPlanned);
    prod.progress = computeProductionProgress(prod);
    if (prod.paused || (prod.tracks.length > 0 && prod.progress.paused === prod.tracks.length)) {
      prod.status = 'en_pause';
    } else if (prod.tracks.length > 0 && prod.progress.done === prod.tracks.length) {
      prod.status = 'finalise';
    } else if (prod.progress.inProgress > 0 || prod.progress.done > 0 || prod.progress.paused > 0) {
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
    emitBus(state, 'SONG_CREATED', { productionId: prod.id, format: prod.format, title: prod.title, trackCount: prod.tracks.length }, 'song_created_' + prod.id);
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
    trk.paused = false;
    trk.status = 'en_production';
    ensureTrackStages(trk, state);
    trk.stages.production.status = 'completed';
    trk.stages.production.cost = (trk.stages.production.cost || 0) + fee;
    trk.stages.production.completedDay = state.artist.dayOffset || 0;
    trk.stages.production.attempts = (trk.stages.production.attempts || 0) + 1;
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
    emitBus(state, 'SONG_STAGE_COMPLETED', { productionId: prod.id, trackId: trk.id, stageId: 'production', cost: fee }, 'stage_' + trk.id + '_production');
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
        ensureTrackStages(trk, state);
        trk.stages.enregistrement.status = 'completed';
        trk.stages.enregistrement.cost = (trk.stages.enregistrement.cost || 0) + (ses.cost || 0);
        trk.stages.enregistrement.completedDay = (state.artist && state.artist.dayOffset) || 0;
        trk.stages.enregistrement.attempts = (trk.stages.enregistrement.attempts || 0) + 1;
        if (trk.status === 'en_preparation' || trk.status === 'en_production') {
          trk.status = 'enregistrement_termine';
        }
        if (state.artist.skills) {
          state.artist.skills.vocals = clamp((state.artist.skills.vocals || 25) + 1, 1, 99);
          state.artist.skills.production = clamp((state.artist.skills.production || 25) + 1, 1, 99);
        }
        emitBus(state, 'SONG_STAGE_COMPLETED', { productionId: prod.id, trackId: trk.id, stageId: 'enregistrement', cost: ses.cost || 0 });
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
    ensureTrackStages(trk, state);
    trk.stages.mixage.status = 'completed';
    trk.stages.mixage.cost = (trk.stages.mixage.cost || 0) + cost;
    trk.stages.mixage.completedDay = (state.artist && state.artist.dayOffset) || 0;
    trk.stages.mixage.attempts = (trk.stages.mixage.attempts || 0) + 1;
    trk.status = trk.masterTier ? 'finalise' : 'en_mixage';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Mixage ' + tier.label + ' appliqué sur « ' + trk.title + ' ».', 'mix');
    emitBus(state, 'SONG_STAGE_COMPLETED', { productionId: prod.id, trackId: trk.id, stageId: 'mixage', tier: tier.id, cost: cost });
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
    ensureTrackStages(trk, state);
    trk.stages.mastering.status = 'completed';
    trk.stages.mastering.cost = (trk.stages.mastering.cost || 0) + cost;
    trk.stages.mastering.completedDay = (state.artist && state.artist.dayOffset) || 0;
    trk.stages.mastering.attempts = (trk.stages.mastering.attempts || 0) + 1;
    trk.status = 'finalise';
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Mastering ' + tier.label + ' finalisé sur « ' + trk.title + ' ».', 'master');
    emitBus(state, 'SONG_STAGE_COMPLETED', { productionId: prod.id, trackId: trk.id, stageId: 'mastering', tier: tier.id, cost: cost });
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
      writingQuality: clamp(trk.identity ? trk.identity.compositionQuality : bd.coherence, 25, 99),
      productionQuality: clamp(Math.round((bd.production + bd.recording + bd.mixing + bd.mastering) / 4), 25, 99),
      coherenceScore: clamp(trk.identity ? trk.identity.artisticCoherence : bd.coherence, 25, 99),
      commercialPotential: clamp(trk.identity ? trk.identity.commercialPotential : bd.total, 20, 99),
      internationalPotential: clamp(trk.identity ? trk.identity.internationalPotential : bd.total, 20, 99),
      culturalPotential: clamp(trk.identity ? trk.identity.culturalPotential : bd.total, 20, 99),
      audienceFit: clamp(trk.identity ? trk.identity.audienceFit : bd.coherence, 20, 99),
      identity: trk.identity ? cloneSimple(trk.identity) : null,
      versions: cloneSimple(trk.versions || []),
      activeVersionId: trk.activeVersionId || null,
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

    ensureTrackStages(trk, state);
    trk.stages.validation.status = 'completed';
    trk.stages.validation.completedDay = (state.artist && state.artist.dayOffset) || 0;
    trk.stages.validation.quality = song.quality;

    state.songs.unshift(song);
    trk.vaultSongId = songId;
    trk.status = 'finalise';
    trk.paused = false;
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, '« ' + trk.title + ' » finalisé et envoyé au catalogue (' + song.quality + '/99).', 'final');
    emitBus(state, 'SONG_PRODUCTION_COMPLETED', { productionId: prod.id, trackId: trk.id, songId: songId, title: trk.title, quality: song.quality, identity: song.identity }, 'prod_done_' + songId);
    return { ok: true, song: song, msg: '« ' + trk.title + ' » ajouté au Coffre finalisé (Qualité ' + song.quality + '/99).' };
  }

  /* =====================================================================
   * PHASE 1 — 8-STAGE WORKFLOW, PAUSE/RESUME, IMMUTABLE VERSIONS & VAULT
   * ===================================================================== */
  function completeTrackStage(state, bridge, prodId, trackId, stageId, opts) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    if (trk.paused) return { ok: false, msg: 'Production en pause : reprends-la avant d’avancer.' };
    var o = opts || {};
    var stMeta = D().getStageMeta(stageId);
    if (!stMeta || stMeta.id !== stageId) return { ok: false, msg: 'Étape invalide.' };

    // Delegate specialized audio steps cleanly to existing engines
    if (stageId === 'production' && !trk.productionStarted) {
      return startTrackProduction(state, bridge, prodId, trackId);
    }
    if (stageId === 'mixage' && !trk.mixTier) {
      return applyMixing(state, bridge, prodId, trackId, o.tierId || 'standard');
    }
    if (stageId === 'mastering' && !trk.masterTier) {
      return applyMastering(state, bridge, prodId, trackId, o.tierId || 'standard');
    }
    if (stageId === 'validation') {
      return finalizeTrackToVault(state, bridge, prodId, trackId);
    }

    var approachList = (D().STAGE_APPROACHES && D().STAGE_APPROACHES[stageId]) || [];
    var approach = o.approachId
      ? approachList.find(function (a) { return a.id === o.approachId; })
      : (approachList[0] || null);
    var costMult = approach && approach.costMult ? approach.costMult : 1.0;
    var durFactor = D().computeDurationFactor(trk.durationSec);
    var cost = Math.round((stMeta.baseCost || 0) * costMult * durFactor.costMult);
    var energyCost = stMeta.energyCost || 4;
    if (state.artist && state.artist.energy < energyCost) {
      return { ok: false, msg: 'Énergie insuffisante (' + energyCost + ' requis).' };
    }

    ensureTrackStages(trk, state);
    var stageObj = trk.stages[stageId];
    var txKey = 'stage_' + trk.id + '_' + stageId + '_' + ((stageObj.attempts || 0) + 1);
    if (cost > 0) {
      var tx = chargeStudio(state, bridge, {
        amount: cost,
        category: 'production',
        label: stMeta.label + ' — « ' + trk.title + ' »',
        productionId: prod.id,
        trackId: trk.id,
        txKey: txKey,
      });
      if (!tx.ok) return tx;
    }

    if (state.artist) state.artist.energy = Math.max(0, state.artist.energy - energyCost);
    var day = (state.artist && state.artist.dayOffset) || 0;
    stageObj.status = 'completed';
    stageObj.cost = (stageObj.cost || 0) + cost;
    stageObj.approachId = approach ? approach.id : stageObj.approachId;
    stageObj.notes = String(o.notes || stageObj.notes || '').slice(0, 160);
    stageObj.startedDay = stageObj.startedDay !== null ? stageObj.startedDay : day;
    stageObj.completedDay = day;
    stageObj.attempts = (stageObj.attempts || 0) + 1;

    if (stageId === 'conceptualisation' && stageObj.notes && !prod.concept) {
      prod.concept = stageObj.notes;
    }
    if (stageId === 'ecriture' && state.artist && state.artist.skills) {
      state.artist.skills.writing = clamp((state.artist.skills.writing || 25) + 1, 1, 99);
    }
    if (stageId === 'composition' && trk.status === 'en_preparation') {
      trk.status = 'en_production';
    }
    if (stageId === 'enregistrement' && trk.recordingData && !trk.recordingData.completed) {
      trk.recordingData.completed = true;
      trk.recordingData.takes = Math.max(1, trk.recordingData.takes || 3);
      if (trk.status === 'en_preparation' || trk.status === 'en_production') trk.status = 'enregistrement_termine';
    }

    refreshProductionMetrics(state, prod);
    stageObj.quality = trk.quality;
    logActivity(sp, state, stMeta.label + ' validée sur « ' + trk.title + ' »' + (approach ? (' (' + approach.label + ')') : '') + '.', 'stage');
    emitBus(state, 'SONG_STAGE_COMPLETED', { productionId: prod.id, trackId: trk.id, stageId: stageId, approachId: stageObj.approachId, cost: cost, identity: trk.identity }, txKey);
    return { ok: true, stage: stageObj, identity: trk.identity, msg: stMeta.label + ' terminée sur « ' + trk.title + ' » !' };
  }

  function pauseTrackProduction(state, prodId, trackId, reason) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    trk.paused = true;
    trk.pauseReason = String(reason || 'Mise en pause volontaire').slice(0, 120);
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Production suspendue : « ' + trk.title + ' ».', 'pause');
    return { ok: true, msg: '« ' + trk.title + ' » mis en pause.' };
  }

  function resumeTrackProduction(state, prodId, trackId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    trk.paused = false;
    trk.pauseReason = '';
    prod.paused = false;
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, 'Production reprise : « ' + trk.title + ' ».', 'resume');
    return { ok: true, msg: '« ' + trk.title + ' » repris !' };
  }

  function createTrackVersion(state, bridge, prodId, trackId, versionTypeId, opts) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    ensureTrackVersions(trk, state, prod);
    var o = opts || {};
    var vMeta = D().getVersionTypeMeta(versionTypeId);
    var cost = o.free ? 0 : Math.max(0, Math.round((vMeta.cost || 0) * (1 - getStudioBonuses(sp, trk.studioId || sp.activeStudioId).costReductionPct / 100)));
    var nextNum = trk.versions.length + 1;
    var txKey = 'ver_' + trk.id + '_' + vMeta.id + '_' + nextNum;
    if (cost > 0) {
      var tx = chargeStudio(state, bridge, {
        amount: cost,
        category: 'production',
        label: vMeta.label + ' v' + nextNum + ' — « ' + trk.title + ' »',
        productionId: prod.id,
        trackId: trk.id,
        txKey: txKey,
      });
      if (!tx.ok) return tx;
    }

    var prevActive = trk.activeVersionId || trk.versions[trk.versions.length - 1].id;
    var newDur = clamp((trk.durationSec || 195) + (vMeta.durDelta || 0), 75, 659);
    var day = (state.artist && state.artist.dayOffset) || 0;
    var version = {
      id: genId('ver'),
      versionNumber: nextNum,
      type: vMeta.id,
      label: (o.label || (vMeta.label + ' v' + nextNum)).slice(0, 48),
      parentVersionId: prevActive,
      durationSec: o.durationSec ? clamp(toInt(o.durationSec, newDur), 75, 659) : newDur,
      bpm: o.bpm ? clamp(toInt(o.bpm, trk.bpm || 120), 60, 200) : (trk.bpm || 120),
      mixTier: trk.mixTier || null,
      masterTier: trk.masterTier || null,
      producerId: o.producerId || trk.producerId,
      collaborators: cloneSimple(trk.collaborators || []),
      quality: trk.quality || 42,
      identity: null,
      cost: cost,
      status: vMeta.id === 'final_master' ? 'finalized' : 'draft',
      note: String(o.note || vMeta.desc || '').slice(0, 140),
      createdDayOffset: day,
      createdAt: Date.now(),
      history: [{ at: Date.now(), dayOffset: day, text: 'Créée depuis la version précédente (' + vMeta.label + ')' }],
    };

    // Push immutable snapshot — never overwrites any previous version
    trk.versions.push(version);
    if (o.activate !== false) {
      trk.activeVersionId = version.id;
    }
    refreshProductionMetrics(state, prod);
    version.identity = cloneSimple(trk.identity);
    version.quality = trk.quality;

    // Sync version history onto finalized vault song if already exported
    if (trk.vaultSongId && Array.isArray(state.songs)) {
      var linked = state.songs.find(function (s) { return s.id === trk.vaultSongId; });
      if (linked) {
        linked.versions = cloneSimple(trk.versions);
        linked.activeVersionId = trk.activeVersionId;
        linked.identity = cloneSimple(trk.identity);
      }
    }

    logActivity(sp, state, 'Nouvelle version « ' + version.label + ' » créée pour « ' + trk.title + ' » (historique conservé).', 'version');
    emitBus(state, 'SONG_VERSION_CREATED', { productionId: prod.id, trackId: trk.id, versionId: version.id, versionType: vMeta.id, versionNumber: nextNum }, txKey);
    return { ok: true, version: version, msg: 'Version « ' + version.label + ' » sauvegardée (les précédentes restent intactes).' };
  }

  function selectActiveTrackVersion(state, prodId, trackId, versionId) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    ensureTrackVersions(trk, state, prod);
    var found = trk.versions.find(function (v) { return v.id === versionId; });
    if (!found) return { ok: false, msg: 'Version introuvable.' };
    trk.activeVersionId = found.id;
    trk.durationSec = found.durationSec || trk.durationSec;
    refreshProductionMetrics(state, prod);
    return { ok: true, version: found, msg: 'Version active : ' + found.label };
  }

  function archiveTrackToVault(state, bridge, prodId, trackId, opts) {
    var sp = ensureStudioState(state);
    var prod = sp.productions.find(function (p) { return p.id === prodId; });
    if (!prod) return { ok: false, msg: 'Production introuvable.' };
    var trk = prod.tracks.find(function (t) { return t.id === trackId; });
    if (!trk) return { ok: false, msg: 'Morceau introuvable.' };
    refreshProductionMetrics(state, prod);
    var o = opts || {};
    var vStatus = o.status || (trk.vaultSongId ? 'ready' : (trk.paused ? 'paused' : (trk.productionStarted ? 'archived' : 'demo')));
    var day = (state.artist && state.artist.dayOffset) || 0;

    var existing = sp.vaultItems.find(function (it) { return it.originTrackId === trk.id; });
    if (existing) {
      existing.status = vStatus;
      existing.title = trk.title;
      existing.quality = trk.quality;
      existing.identity = cloneSimple(trk.identity);
      existing.versions = cloneSimple(trk.versions);
      existing.activeVersionId = trk.activeVersionId;
      existing.stages = cloneSimple(trk.stages);
      existing.updatedAt = Date.now();
      existing.note = String(o.note || existing.note || '').slice(0, 180);
      trk.status = vStatus === 'abandoned' ? 'archive' : trk.status;
      if (vStatus === 'abandoned') trk.abandoned = true;
      return { ok: true, vaultItem: existing, msg: '« ' + trk.title + ' » mis à jour dans le Coffre.' };
    }

    var item = {
      id: genId('vlt'),
      originProdId: prod.id,
      originProdTitle: prod.title,
      originFormat: prod.format,
      originTrackId: trk.id,
      vaultSongId: trk.vaultSongId || null,
      title: trk.title,
      genre: trk.genre || prod.genre,
      subGenre: trk.subGenre || '',
      style: trk.style || D().MUSICAL_STYLES[0],
      mood: trk.mood || 'Solaire',
      productionType: trk.productionType || 'originale',
      producerId: trk.producerId || 'prod_nino_b',
      durationSec: trk.durationSec || 195,
      bpm: trk.bpm || 120,
      quality: trk.quality || 42,
      actualCost: trk.actualCost || 0,
      status: vStatus,
      note: String(o.note || (vStatus === 'demo' ? 'Démo conservée dans le coffre.' : 'Archivé depuis « ' + prod.title + ' ».')).slice(0, 180),
      collaborators: cloneSimple(trk.collaborators || []),
      stages: cloneSimple(trk.stages || {}),
      identity: cloneSimple(trk.identity || {}),
      versions: cloneSimple(trk.versions || []),
      activeVersionId: trk.activeVersionId || null,
      archivedDayOffset: day,
      createdAt: Date.now(),
      updatedAt: Date.now(),
    };
    sp.vaultItems.unshift(item);
    if (vStatus === 'abandoned') {
      trk.abandoned = true;
      trk.status = 'archive';
    } else if (vStatus === 'paused') {
      trk.paused = true;
    } else if (!trk.vaultSongId) {
      trk.status = 'archive';
    }
    refreshProductionMetrics(state, prod);
    logActivity(sp, state, '« ' + item.title + ' » archivé dans le Coffre (' + D().getVaultStatusMeta(vStatus).label + ').', 'vault');
    emitBus(state, 'SONG_ARCHIVED', { vaultItemId: item.id, trackId: trk.id, title: item.title, status: vStatus }, 'arch_' + item.id);
    return { ok: true, vaultItem: item, msg: '« ' + item.title + ' » archivé dans le Coffre inédit.' };
  }

  function searchVaultItems(state, filters) {
    var sp = ensureStudioState(state);
    var f = filters || {};
    var q = String(f.query || '').trim().toLowerCase();
    var stF = f.status || 'all';
    var projF = f.projectId || 'all';
    var genF = f.genre || 'all';
    var sort = f.sort || 'recent';
    var out = (sp.vaultItems || []).filter(function (it) {
      if (stF !== 'all' && it.status !== stF) return false;
      if (projF !== 'all' && it.originProdId !== projF) return false;
      if (genF !== 'all' && it.genre !== genF) return false;
      if (q) {
        var hay = (it.title + ' ' + (it.originProdTitle || '') + ' ' + (it.genre || '') + ' ' + (it.note || '')).toLowerCase();
        if (hay.indexOf(q) === -1) return false;
      }
      return true;
    });
    out.sort(function (a, b) {
      if (sort === 'quality') return (b.quality || 0) - (a.quality || 0);
      if (sort === 'title') return String(a.title || '').localeCompare(String(b.title || ''));
      if (sort === 'versions') return ((b.versions && b.versions.length) || 0) - ((a.versions && a.versions.length) || 0);
      return (b.updatedAt || b.createdAt || 0) - (a.updatedAt || a.createdAt || 0);
    });
    return out;
  }

  function resumeVaultItemToProduction(state, bridge, vaultItemId, targetProdId) {
    var sp = ensureStudioState(state);
    var item = (sp.vaultItems || []).find(function (v) { return v.id === vaultItemId; });
    if (!item) return { ok: false, msg: 'Composition introuvable dans le Coffre.' };

    var targetProd = targetProdId
      ? sp.productions.find(function (p) { return p.id === targetProdId; })
      : null;
    if (!targetProd) {
      var res = createProduction(state, 'single', {
        title: item.title,
        genre: item.genre,
        subGenre: item.subGenre,
        style: item.style,
        mood: item.mood,
        productionType: item.productionType,
        producerId: item.producerId,
        concept: item.note,
      }, bridge);
      if (!res.ok) return res;
      targetProd = res.production;
      targetProd.tracks = [];
    } else {
      var rule = getFormatRule(bridge, targetProd.format);
      if (targetProd.tracks.length >= rule.maxTracks) {
        return { ok: false, msg: 'Limite de pistes atteinte pour « ' + targetProd.title + ' » (' + rule.maxTracks + ' max).' };
      }
    }

    var trk = makeTrackObj(state, targetProd, {
      title: item.title,
      genre: item.genre,
      subGenre: item.subGenre,
      style: item.style,
      mood: item.mood,
      productionType: item.productionType,
      producerId: item.producerId,
      collaborators: cloneSimple(item.collaborators || []),
    });
    trk.durationSec = item.durationSec || 195;
    trk.bpm = item.bpm || 120;
    trk.actualCost = item.actualCost || 0;
    trk.stages = cloneSimple(item.stages || {});
    trk.versions = cloneSimple(item.versions || []);
    trk.activeVersionId = item.activeVersionId || null;
    trk.restoredFromVaultId = item.id;
    trk.status = trk.masterTier ? 'finalise' : (trk.productionStarted ? 'en_production' : 'en_preparation');
    ensureTrackStages(trk, state);
    ensureTrackVersions(trk, state, targetProd);

    targetProd.tracks.push(trk);
    targetProd.paused = false;
    item.status = 'archived';
    item.reusedInProdId = targetProd.id;
    item.updatedAt = Date.now();
    refreshProductionMetrics(state, targetProd);
    logActivity(sp, state, '« ' + item.title + ' » repris du Coffre vers « ' + targetProd.title + ' ».', 'vault');
    emitBus(state, 'SONG_RESTORED', { vaultItemId: item.id, targetProdId: targetProd.id, trackId: trk.id });
    return { ok: true, production: targetProd, track: trk, msg: '« ' + item.title + ' » chargé dans « ' + targetProd.title + ' » avec toutes ses versions !' };
  }

  function promoteVaultItemToFinal(state, bridge, vaultItemId) {
    var sp = ensureStudioState(state);
    var item = (sp.vaultItems || []).find(function (v) { return v.id === vaultItemId; });
    if (!item) return { ok: false, msg: 'Composition introuvable dans le Coffre.' };
    if (item.vaultSongId && Array.isArray(state.songs) && state.songs.some(function (s) { return s.id === item.vaultSongId; })) {
      return { ok: false, msg: 'Cette composition est déjà finalisée et prête à sortir.' };
    }
    var resumed = resumeVaultItemToProduction(state, bridge, vaultItemId, null);
    if (!resumed.ok) return resumed;
    var p = resumed.production;
    var t = resumed.track;
    createTrackVersion(state, bridge, p.id, t.id, 'final_master', { free: true, note: 'Promotion directe depuis le Coffre inédit.' });
    var fin = finalizeTrackToVault(state, bridge, p.id, t.id);
    if (fin.ok) {
      item.status = 'ready';
      item.vaultSongId = fin.song.id;
      item.versions = cloneSimple(t.versions);
      item.updatedAt = Date.now();
    }
    return fin;
  }

  function abandonVaultItem(state, vaultItemId, reason) {
    var sp = ensureStudioState(state);
    var item = (sp.vaultItems || []).find(function (v) { return v.id === vaultItemId; });
    if (!item) return { ok: false, msg: 'Composition introuvable.' };
    item.status = 'abandoned';
    item.note = String(reason || 'Projet abandonné (historique conservé).').slice(0, 180);
    item.updatedAt = Date.now();
    logActivity(sp, state, 'Composition abandonnée dans le Coffre : « ' + item.title + ' ».', 'vault');
    return { ok: true, vaultItem: item, msg: '« ' + item.title + ' » marqué comme abandonné (versions conservées).' };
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

    var incomingCreated = maybeGenerateIncomingCollab(state);
    return { completedSessions: completed, incomingCollab: incomingCreated };
  }

  /* ==========================================================================
   * ALL STARZ 2.1.3 — LIFECYCLE, 0-ENERGY RECORDING, ALBUMS, STATS & COLLABS
   * ========================================================================== */

  function isTrackInAnyProject(songId, state) {
    if (!songId || !state) return false;
    var songs = Array.isArray(state.songs) ? state.songs : [];
    var song = songs.find(function (s) { return s.id === songId; });
    if (song && song.projectId) return true;
    var projects = Array.isArray(state.projects) ? state.projects : [];
    for (var i = 0; i < projects.length; i++) {
      var p = projects[i];
      if (!p) continue;
      if (Array.isArray(p.trackIds) && p.trackIds.indexOf(songId) !== -1) return true;
    }
    return false;
  }

  function getSongLifecycleState(song, state) {
    if (!song) return 'written';
    if (song.released) {
      return isTrackInAnyProject(song.id, state) ? 'album_track' : 'published';
    }
    if (song.studioStatus === 'written') return 'written';
    return 'recorded';
  }

  function getStandalonePublishedSingles(state) {
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    return songs.filter(function (s) {
      return s && s.released && !isTrackInAnyProject(s.id, state);
    });
  }

  function getUnrecordedSingles(state) {
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    return songs.filter(function (s) {
      return s && !s.released && s.studioStatus === 'written';
    });
  }

  function getRecordedUnpublishedSingles(state) {
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    return songs.filter(function (s) {
      return s && !s.released && s.studioStatus !== 'written';
    });
  }

  function getPublishedEligibleSinglesForPromo(state) {
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    return songs.filter(function (s) {
      return s && s.released;
    });
  }

  function getScheduledReleaseForSong(songId, state) {
    var list = (state && Array.isArray(state.scheduledReleases)) ? state.scheduledReleases : [];
    for (var i = 0; i < list.length; i++) {
      var r = list[i];
      if (r && r.status === 'scheduled') {
        if (r.songId === songId) return r;
        if (Array.isArray(r.trackIds) && r.trackIds.indexOf(songId) !== -1) return r;
      }
    }
    return null;
  }

  function computeSingleDraftQuality(state, bridge, draft) {
    var sp = ensureStudioState(state);
    var artist = (state && state.artist) || {};
    var skills = artist.skills || {};
    var w = Number(skills.writing) || 35;
    var v = Number(skills.vocals) || 35;
    var p = Number(skills.production) || 35;
    var studioBonuses = sp ? getStudioBonuses(sp, sp.activeStudioId || 'home') : { qualityBonus: 0 };
    var base = 42 + (w * 0.24 + v * 0.22 + p * 0.20) * 0.72 + Math.min(18, (studioBonuses.qualityBonus || 0) * 0.65);

    var d = draft || {};
    var themesCount = Array.isArray(d.themes) ? d.themes.length : (d.theme ? 1 : 0);
    if (themesCount >= 1) base += Math.min(6, themesCount * 2);
    if (d.subGenre && String(d.subGenre).trim()) base += 3;
    if (d.lyrics && String(d.lyrics).trim().length >= 30) base += 4;
    if (d.title && String(d.title).trim().length >= 3) base += 2;
    if (d.isDissTrack) base += 2;
    if (d.explicit) base += 1;
    var dur = Number(d.durationSec) || 215;
    if (dur >= 150 && dur <= 270) base += 3;
    if (d.featuringArtist && String(d.featuringArtist).trim()) base += 5;
    var artistGenre = artist.genre || 'pop';
    var pill = D().getGenrePill213 ? D().getGenrePill213(d.genrePill || d.genre || artistGenre) : { genreId: artistGenre };
    if (pill.genreId === artistGenre) base += 4;

    return clamp(Math.round(base), 42, 98);
  }

  function createWrittenSingle(state, bridge, payload) {
    var sp = ensureStudioState(state);
    if (!state || !state.artist) return { ok: false, msg: 'Session introuvable.' };
    if (!Array.isArray(state.songs)) state.songs = [];
    var p = payload || {};
    var title = String(p.title || '').trim();
    if (!title) return { ok: false, msg: 'Saisis un titre pour ce single.' };

    var pill = D().getGenrePill213 ? D().getGenrePill213(p.genrePill || p.genre || state.artist.genre) : { id: 'pop', label: 'Pop', genreId: state.artist.genre || 'pop' };
    var durationSec = clamp(Math.round(Number(p.durationSec) || 215), 60, 659);
    var themes = Array.isArray(p.themes) ? p.themes.slice(0, 6) : [];
    var quality = computeSingleDraftQuality(state, bridge, p);
    var now = Date.now();
    var songId = 'song_' + now + '_' + Math.floor(Math.random() * 9999);

    var song = {
      id: songId,
      title: title,
      genre: pill.genreId,
      genreLabel: pill.label,
      genrePillId: pill.id,
      subGenre: String(p.subGenre || '').trim(),
      themes: themes,
      theme: themes.length > 0 ? themes.join(', ') : (p.theme || 'Ambition'),
      mood: p.mood || 'Solaire',
      vocalStyle: p.vocalStyle || 'Voix claire',
      durationSec: durationSec,
      explicit: !!p.explicit,
      isDissTrack: !!p.isDissTrack,
      featuringArtist: p.featuringArtist ? String(p.featuringArtist).trim() : null,
      lyrics: typeof p.lyrics === 'string' ? p.lyrics : '',
      coverUrl: typeof p.coverUrl === 'string' ? p.coverUrl : '',
      toneIdx: Math.floor(Math.random() * 6),
      quality: quality,
      writingQuality: quality,
      productionQuality: Math.max(40, quality - 4),
      coherenceScore: clamp(quality + (themes.length > 0 ? 3 : 0), 40, 99),
      studioName: D().getStudioById(sp.activeStudioId || 'home').name,
      studioStatus: 'written',
      isFinalized: false,
      reservedForAlbum: false,
      released: false,
      releaseWeek: null,
      releaseDayOffset: null,
      weeklyStreams: 0,
      dailyStreams: 0,
      totalStreams: 0,
      streamHistory: [],
      salesCount: 0,
      salesHistory: [],
      bestWeekStreams: 0,
      revenueEarned: 0,
      peakChartPos: null,
      currentChartPos: null,
      promoApplied: [],
      promoCount: 0,
      hasClip: false,
      clipStyle: null,
      certification: 'none',
      lifecyclePhase: 'ecriture',
      viralBoostWeeks: 0,
      tiktokUses: 0,
      tiktokVirality: 0,
      createdDayOffset: state.artist.dayOffset || 0,
    };

    state.songs.unshift(song);
    logActivity(sp, state, 'Single écrit : « ' + song.title + ' » (prêt à enregistrer).', 'writing');
    return { ok: true, song: song, msg: '« ' + song.title + ' » enregistré dans le carnet (Crayon).' };
  }

  function recordWrittenSingleZeroEnergy(state, bridge, songId) {
    var sp = ensureStudioState(state);
    if (!state || !Array.isArray(state.songs)) return { ok: false, msg: 'Catalogue introuvable.' };
    var song = state.songs.find(function (s) { return s.id === songId; });
    if (!song) return { ok: false, msg: 'Single introuvable.' };
    if (song.released) return { ok: false, msg: 'Ce single est déjà publié.' };
    if (song.studioStatus === 'recorded' && song.isFinalized !== false) {
      return { ok: false, msg: 'Ce single est déjà enregistré (disponible au Microphone).' };
    }

    // Strict Studio 2.1.3 rule: recording from Crayon consumes ZERO energy and does NOT publish.
    var prevEnergy = state.artist ? state.artist.energy : 0;
    var computed = computeSingleDraftQuality(state, bridge, {
      title: song.title,
      genrePill: song.genrePillId || song.genre,
      subGenre: song.subGenre,
      themes: song.themes,
      durationSec: song.durationSec,
      explicit: song.explicit,
      isDissTrack: song.isDissTrack,
      featuringArtist: song.featuringArtist,
      lyrics: song.lyrics,
    });
    var finalQuality = clamp(Math.max(song.quality || 0, computed), 42, 99);
    song.quality = finalQuality;
    song.writingQuality = Math.max(song.writingQuality || 0, finalQuality);
    song.productionQuality = clamp(finalQuality + (D().getStudioById(sp.activeStudioId || 'home').level || 1) * 2 - 2, 42, 99);
    song.coherenceScore = clamp(Math.round((song.writingQuality + song.productionQuality) / 2), 42, 99);
    song.studioName = D().getStudioById(sp.activeStudioId || 'home').name;
    song.studioStatus = 'recorded';
    song.isFinalized = true;
    song.recordedDayOffset = state.artist ? (state.artist.dayOffset || 0) : 0;
    song.lifecyclePhase = 'enregistre';
    if (state.artist) state.artist.energy = prevEnergy;

    logActivity(sp, state, 'Enregistrement terminé (0 énergie) : « ' + song.title + ' » (' + finalQuality + '/100).', 'recording');
    return {
      ok: true,
      song: song,
      quality: finalQuality,
      msg: '« ' + song.title + ' » enregistré · Qualité ' + finalQuality + '/100 (0 énergie).',
    };
  }

  function reserveSingleForAlbum(state, songId, flag) {
    if (!state || !Array.isArray(state.songs)) return { ok: false, msg: 'Catalogue introuvable.' };
    var song = state.songs.find(function (s) { return s.id === songId; });
    if (!song) return { ok: false, msg: 'Single introuvable.' };
    if (song.released) return { ok: false, msg: 'Ce single est déjà publié.' };
    song.reservedForAlbum = !!flag;
    song.studioStatus = 'recorded';
    song.isFinalized = true;
    return {
      ok: true,
      song: song,
      msg: song.reservedForAlbum
        ? '« ' + song.title + ' » gardé pour un album.'
        : '« ' + song.title + ' » remis en single libre.',
    };
  }

  function publishOrScheduleSingle(state, bridge, songId, opts) {
    if (!state || !bridge || !Array.isArray(state.songs)) return { ok: false, msg: 'Publication impossible.' };
    var song = state.songs.find(function (s) { return s.id === songId; });
    if (!song) return { ok: false, msg: 'Single introuvable.' };
    if (song.released) return { ok: false, msg: 'Ce single est déjà publié.' };
    if (song.studioStatus === 'written') {
      return { ok: false, msg: 'Enregistre d’abord ce single depuis le Crayon.' };
    }
    var o = opts || {};
    var curDay = state.artist ? (state.artist.dayOffset || 0) : 0;
    var mode = o.mode === 'schedule' ? 'schedule' : 'now';

    if (mode === 'schedule') {
      var targetDay = Math.round(Number(o.targetDayOffset));
      if (!isFinite(targetDay) || targetDay <= curDay) {
        return { ok: false, msg: 'Choisis une date future valide ou publie immédiatement.' };
      }
      if (typeof bridge.scheduleNewRelease !== 'function') {
        return { ok: false, msg: 'Calendrier de sorties indisponible.' };
      }
      var schedRes = bridge.scheduleNewRelease(state, {
        format: 'single',
        title: song.title,
        songId: song.id,
        targetDayOffset: targetDay,
        promoBudget: Math.max(0, Math.round(Number(o.promoBudget) || 0)),
      });
      if (schedRes && schedRes.ok) {
        song.reservedForAlbum = false;
      }
      return schedRes;
    }

    if (getScheduledReleaseForSong(song.id, state)) {
      return { ok: false, msg: 'Ce single est déjà planifié dans le calendrier.' };
    }
    if (typeof bridge.releaseSongWithPromo !== 'function') {
      return { ok: false, msg: 'Module de publication indisponible.' };
    }
    var relRes = bridge.releaseSongWithPromo(state, song.id, Array.isArray(o.promoIds) ? o.promoIds : []);
    if (relRes && (relRes.ok || song.released)) {
      song.studioStatus = 'published';
      song.reservedForAlbum = false;
    }
    return relRes;
  }

  function getAlbumAggregatedStats(state, project, bridge) {
    if (!project) return null;
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    var memberIds = Array.isArray(project.trackIds) ? project.trackIds : [];
    var baseIds = Array.isArray(project.baseTrackIds) ? project.baseTrackIds : [];
    var seen = {};
    var tracks = [];
    var allIds = baseIds.concat(memberIds);
    allIds.forEach(function (id) {
      if (!id || seen[id]) return;
      seen[id] = true;
      var s = songs.find(function (x) { return x.id === id; });
      if (s) tracks.push(s);
    });

    var totalStreams = 0;
    var totalSales = 0;
    var totalRevenue = 0;
    var maxStreamLen = 0;
    var maxSalesLen = 0;

    tracks.forEach(function (t) {
      var ts = Math.max(0, Math.round(Number(t.totalStreams) || 0));
      var sc = Math.max(0, Math.round(Number(t.salesCount) || Math.round(ts / 150)));
      totalStreams += ts;
      totalSales += sc;
      totalRevenue += Math.max(0, Number(t.revenueEarned) || 0);
      var sh = Array.isArray(t.streamHistory) ? t.streamHistory : [];
      var sah = Array.isArray(t.salesHistory) ? t.salesHistory : [];
      if (sh.length > maxStreamLen) maxStreamLen = sh.length;
      if (sah.length > maxSalesLen) maxSalesLen = sah.length;
    });

    var streamSeries = [];
    if (Array.isArray(project.streamHistory) && project.streamHistory.length >= maxStreamLen && project.streamHistory.length > 0) {
      streamSeries = project.streamHistory.slice();
    } else if (maxStreamLen > 0) {
      for (var i = 0; i < maxStreamLen; i++) {
        var wSum = 0;
        tracks.forEach(function (t) {
          var sh = Array.isArray(t.streamHistory) ? t.streamHistory : [];
          if (i < sh.length) wSum += Math.max(0, Number(sh[i]) || 0);
        });
        streamSeries.push(wSum);
      }
    }

    var salesSeries = [];
    if (Array.isArray(project.salesHistory) && project.salesHistory.length >= maxSalesLen && project.salesHistory.length > 0) {
      salesSeries = project.salesHistory.slice();
    } else if (maxSalesLen > 0) {
      for (var j = 0; j < maxSalesLen; j++) {
        var sSum = 0;
        tracks.forEach(function (t) {
          var sah = Array.isArray(t.salesHistory) ? t.salesHistory : [];
          if (j < sah.length) sSum += Math.max(0, Number(sah[j]) || 0);
        });
        salesSeries.push(sSum);
      }
    }

    var cert = (bridge && typeof bridge.computeCertification === 'function')
      ? bridge.computeCertification(totalStreams)
      : (project.certification || 'none');

    return {
      tracks: tracks,
      totalStreams: totalStreams,
      salesCount: totalSales,
      revenueEarned: Math.round(totalRevenue),
      certification: cert,
      streamSeries: streamSeries,
      salesSeries: salesSeries,
    };
  }

  function createOrPublishAlbumProject(state, bridge, payload) {
    if (!state || !bridge) return { ok: false, msg: 'Studio indisponible.' };
    var p = payload || {};
    var format = (p.format === 'mixtape' || p.format === 'deluxe') ? p.format : 'album';
    var title = String(p.title || '').trim();
    if (!title && format !== 'deluxe') {
      return { ok: false, msg: 'Saisis un nom pour ce projet.' };
    }
    if (format === 'deluxe' && !p.parentAlbumId) {
      return { ok: false, msg: 'Choisis un album existant à décliner en édition Deluxe.' };
    }
    var rawIds = Array.isArray(p.trackIds) ? p.trackIds : [];
    var uniqueIds = [];
    rawIds.forEach(function (id) {
      if (id && uniqueIds.indexOf(id) === -1) uniqueIds.push(id);
    });
    var eligible = uniqueIds.filter(function (id) {
      var s = (state.songs || []).find(function (x) { return x.id === id; });
      return s && !s.released && s.studioStatus !== 'written';
    });
    if (eligible.length === 0) {
      return { ok: false, msg: 'Sélectionne au moins un single enregistré non publié.' };
    }

    var curDay = state.artist ? (state.artist.dayOffset || 0) : 0;
    var targetDay = Math.round(Number(p.targetDayOffset));
    var shouldSchedule = isFinite(targetDay) && targetDay > curDay;
    var platforms = Array.isArray(p.platforms) ? p.platforms.slice() : ['alltify', 'allmusic', 'allcloud', 'allradio', 'alltub'];
    var promoMethod = typeof p.promoMethod === 'string' ? p.promoMethod : '';

    if (shouldSchedule && typeof bridge.scheduleNewRelease === 'function') {
      var sRes = bridge.scheduleNewRelease(state, {
        format: format,
        title: title,
        trackIds: eligible,
        parentAlbumId: p.parentAlbumId || null,
        genre: p.genre || state.artist.genre,
        description: p.concept || '',
        coverUrl: p.coverUrl || '',
        platforms: platforms,
        promoMethod: promoMethod,
        allowAnyTrackCount: true,
        targetDayOffset: targetDay,
        promoBudget: 0,
      });
      return sRes;
    }

    if (typeof bridge.releaseProjectFromVault !== 'function') {
      return { ok: false, msg: 'Module de sortie projet indisponible.' };
    }
    var rRes = bridge.releaseProjectFromVault(state, title, format, eligible, p.parentAlbumId || null, {
      genre: p.genre || state.artist.genre,
      description: p.concept || '',
      coverUrl: p.coverUrl || '',
      platforms: platforms,
      promoMethod: promoMethod,
      allowAnyTrackCount: true,
      promoBudget: 0,
    });
    return rRes;
  }

  function getRealStatsSeries(state, bridge, category, itemId) {
    if (!state) return null;
    if (category === 'albums') {
      var projs = Array.isArray(state.projects) ? state.projects : [];
      var proj = projs.find(function (p) { return p.id === itemId; }) || projs[0];
      if (!proj) return null;
      var agg = getAlbumAggregatedStats(state, proj, bridge);
      return {
        id: proj.id,
        category: 'albums',
        title: proj.title,
        subtitle: (bridge && bridge.getProjectFormatLabel ? bridge.getProjectFormatLabel(proj.format) : proj.format) + ' · ' + agg.tracks.length + ' titres',
        coverUrl: proj.coverUrl || '',
        totalStreams: agg.totalStreams,
        salesCount: agg.salesCount,
        revenueEarned: agg.revenueEarned,
        certification: agg.certification,
        streamSeries: agg.streamSeries,
        salesSeries: agg.salesSeries,
      };
    }

    var singles = getStandalonePublishedSingles(state);
    var song = singles.find(function (s) { return s.id === itemId; }) || singles[0];
    if (!song) return null;
    var sStream = Array.isArray(song.streamHistory) ? song.streamHistory.slice() : [];
    var sSales = Array.isArray(song.salesHistory) ? song.salesHistory.slice() : [];
    var totalS = Math.max(0, Math.round(Number(song.totalStreams) || 0));
    var salesC = Math.max(0, Math.round(Number(song.salesCount) || Math.round(totalS / 150)));
    return {
      id: song.id,
      category: 'singles',
      title: song.title,
      subtitle: song.genreLabel || (bridge && bridge.getGenreLabel ? bridge.getGenreLabel(song.genre) : song.genre),
      coverUrl: song.coverUrl || '',
      totalStreams: totalS,
      salesCount: salesC,
      revenueEarned: Math.round(Number(song.revenueEarned) || 0),
      certification: (bridge && bridge.computeCertification ? bridge.computeCertification(totalS) : (song.certification || 'none')),
      streamSeries: sStream,
      salesSeries: sSales,
    };
  }

  /* ==========================================================================
   * COLLABORATION & NEGOTIATION ENGINE (Section 8)
   * ========================================================================== */

  function slugifyArtistKey(name) {
    return String(name || 'artist').toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '');
  }

  function getCollabDirectory(state, bridge) {
    var sp = ensureStudioState(state);
    var byKey = {};
    var out = [];

    function upsert(entry) {
      if (!entry || !entry.name) return;
      var key = slugifyArtistKey(entry.name);
      if (byKey[key]) {
        var existing = byKey[key];
        var candFee = Math.round(Number(entry.baseFee || entry.cost || 0));
        if (candFee > 0 && candFee < existing.baseFee) existing.baseFee = candFee;
        if (entry.fame && entry.fame > existing.popularity) existing.popularity = entry.fame;
        if (entry.bio && !existing.bio) existing.bio = entry.bio;
        if (entry.city && !existing.city) existing.city = entry.city;
        if (entry.handle && !existing.handle) existing.handle = entry.handle;
        return;
      }
      var rel = (sp && sp.artistRelations && sp.artistRelations[key]) || { score: 45, collabCount: 0 };
      var pop = clamp(Math.round(Number(entry.fame || entry.popularity || 55)), 15, 99);
      var fee = Math.round(Number(entry.baseFee || entry.cost || (800 + pop * 180)));
      var item = {
        id: key,
        name: entry.name,
        handle: entry.handle || ('@' + key),
        genre: entry.genre || 'pop',
        popularity: pop,
        reputation: clamp(Math.round(pop * 0.92 + (entry.boost ? 6 : 0)), 20, 99),
        baseFee: fee,
        minFans: Math.max(0, Math.round(Number(entry.minFans) || 0)),
        boost: Math.round(Number(entry.boost) || Math.round(pop / 4)),
        city: entry.city || 'Paris',
        bio: entry.bio || 'Artiste actif de la scène All Starz.',
        relationScore: clamp(Math.round(rel.score || 45), 0, 100),
        collabCount: Math.max(0, Math.round(rel.collabCount || 0)),
      };
      byKey[key] = item;
      out.push(item);
    }

    var rivals = (bridge && Array.isArray(bridge.RIVAL_ARTISTS)) ? bridge.RIVAL_ARTISTS : [];
    rivals.forEach(function (r) {
      upsert({
        name: r.name,
        handle: r.handle,
        genre: r.genre,
        fame: r.fameLevel,
        baseFee: Math.round(600 + (r.fameLevel || 70) * 140),
        city: r.city,
        bio: r.bio,
      });
    });

    var feats = (bridge && Array.isArray(bridge.FEATURING_ARTISTS)) ? bridge.FEATURING_ARTISTS : [];
    feats.forEach(function (f) {
      upsert({
        name: f.name,
        genre: f.genre,
        cost: f.cost,
        minFans: f.minFans,
        boost: f.boost,
        fame: f.boost ? clamp(40 + f.boost * 1.4, 45, 96) : 65,
      });
    });

    (D().COLLAB_ROSTER_EXTRA || []).forEach(function (c) {
      upsert({
        name: c.name,
        genre: c.genre,
        cost: c.cost,
        minFans: c.minFans,
        boost: c.boost,
        fame: c.fame,
      });
    });

    out.sort(function (a, b) { return b.popularity - a.popularity; });
    return out;
  }

  function evaluateArtistCollabDecision(state, artistInfo, terms, trackGenre) {
    var playerFans = (state && state.artist && state.artist.fans) || 0;
    var playerPop = (state && state.artist && (state.artist.popularity || state.artist.fame)) || 0;
    var playerGenre = (state && state.artist && state.artist.genre) || 'pop';
    var targetGenre = trackGenre || playerGenre;
    var feeOffer = Math.max(0, Math.round(Number(terms && terms.feeOffer) || 0));
    var revenueSplit = clamp(Math.round(Number(terms && terms.revenueSplit) || 50), 5, 95); // % going to partner
    var rightsSplit = clamp(Math.round(Number(terms && terms.rightsSplit) || 50), 5, 95); // % going to partner
    var verses = clamp(Math.round(Number(terms && terms.versesCount) || 1), 1, 3);
    var feeRatio = artistInfo.baseFee > 0 ? (feeOffer / artistInfo.baseFee) : 1;

    var score = 0;
    // Genre affinity
    if (artistInfo.genre === targetGenre) score += 20;
    else if (artistInfo.genre === playerGenre) score += 12;
    else score += 2;
    // Relationship
    score += Math.round(((artistInfo.relationScore || 45) - 40) * 0.65);
    // Career standing vs artist popularity
    var tierGap = artistInfo.popularity - clamp(playerPop + Math.round(Math.log10(Math.max(10, playerFans)) * 8), 0, 100);
    score -= Math.max(0, Math.round(tierGap * 0.45));
    // Financial fairness
    if (feeRatio >= 1.0) score += 28;
    else if (feeRatio >= 0.78) score += 14;
    else if (feeRatio >= 0.55) score += 0;
    else score -= 24;
    // Revenue & rights fairness
    if (revenueSplit >= 40) score += 14;
    else if (revenueSplit >= 25) score += 6;
    else score -= 14;
    if (rightsSplit >= 40) score += 8;
    else if (rightsSplit < 20) score -= 10;
    if (verses >= 2 && feeRatio < 0.9) score -= 8;

    if (score >= 42) {
      return {
        verdict: 'accept',
        reason: artistInfo.name + ' valide la proposition artistique et financière.',
        counterTerms: null,
      };
    }
    if (score >= 12) {
      var counterFee = Math.max(feeOffer, Math.round(artistInfo.baseFee * (artistInfo.relationScore >= 65 ? 0.88 : 1.0)));
      var counterRev = Math.max(revenueSplit, tierGap > 20 ? 45 : 35);
      var counterRights = Math.max(rightsSplit, 35);
      return {
        verdict: 'counter',
        reason: artistInfo.name + ' est intéressé(e), mais demande un ajustement des conditions.',
        counterTerms: {
          feeOffer: counterFee,
          revenueSplit: counterRev,
          rightsSplit: counterRights,
          versesCount: verses,
          conditions: (terms && terms.conditions) || 'Crédit officiel en featuring & validation du mix final.',
          conceptNote: (terms && terms.conceptNote) || '',
        },
      };
    }
    return {
      verdict: 'refuse',
      reason: feeRatio < 0.55
        ? artistInfo.name + ' juge le cachet insuffisant pour ce projet.'
        : artistInfo.name + ' décline pour le moment (timing ou adéquation artistique).',
      counterTerms: null,
    };
  }

  function appendCollabHistory(req, actor, label, termsSnapshot) {
    if (!Array.isArray(req.history)) req.history = [];
    req.history.push({
      id: genId('ch'),
      actor: actor,
      label: label,
      terms: termsSnapshot ? cloneSimple(termsSnapshot) : null,
      ts: Date.now(),
    });
  }

  function sendCollabRequest(state, bridge, payload) {
    var sp = ensureStudioState(state);
    var p = payload || {};
    var dir = getCollabDirectory(state, bridge);
    var artistInfo = dir.find(function (a) { return a.id === p.artistId || a.name === p.artistName; });
    if (!artistInfo) return { ok: false, msg: 'Artiste introuvable dans le répertoire.' };

    var trackMode = p.trackMode === 'existing' ? 'existing' : 'future';
    var targetSong = null;
    if (trackMode === 'existing') {
      targetSong = (state.songs || []).find(function (s) { return s.id === p.songId; });
      if (!targetSong) return { ok: false, msg: 'Sélectionne un morceau existant valide.' };
    }

    var terms = {
      feeOffer: Math.max(0, Math.round(Number(p.feeOffer) || 0)),
      revenueSplit: clamp(Math.round(Number(p.revenueSplit) || 35), 5, 95),
      rightsSplit: clamp(Math.round(Number(p.rightsSplit) || 35), 5, 95),
      versesCount: clamp(Math.round(Number(p.versesCount) || 1), 1, 3),
      conditions: String(p.conditions || 'Crédit officiel en featuring & validation commune.').trim(),
      conceptNote: String(p.conceptNote || '').trim(),
    };

    var evalRes = evaluateArtistCollabDecision(state, artistInfo, terms, targetSong ? targetSong.genre : (p.genre || state.artist.genre));
    var status = evalRes.verdict === 'accept' ? 'accepted_pending_confirm' : (evalRes.verdict === 'counter' ? 'countered' : 'refused');

    var req = {
      id: genId('clb'),
      direction: 'outgoing',
      artistId: artistInfo.id,
      artistName: artistInfo.name,
      artistGenre: artistInfo.genre,
      artistPopularity: artistInfo.popularity,
      trackMode: trackMode,
      songId: targetSong ? targetSong.id : '',
      songTitle: targetSong ? targetSong.title : (String(p.futureTitle || '').trim() || 'Morceau futur (à définir)'),
      status: status,
      terms: terms,
      counterTerms: evalRes.counterTerms,
      lastReason: evalRes.reason,
      createdDayOffset: state.artist ? (state.artist.dayOffset || 0) : 0,
      updatedAt: Date.now(),
      history: [],
    };
    appendCollabHistory(req, 'player', 'Demande envoyée (' + terms.feeOffer + ' €, ' + terms.revenueSplit + '% revenus)', terms);
    appendCollabHistory(req, 'artist', evalRes.reason, evalRes.counterTerms || terms);

    sp.collabRequests.unshift(req);
    logActivity(sp, state, 'Collaboration envoyée à ' + artistInfo.name + ' (' + status + ').', 'collab');
    return {
      ok: true,
      req: req,
      verdict: evalRes.verdict,
      msg: evalRes.reason,
    };
  }

  function counterCollabRequest(state, bridge, reqId, newTerms) {
    var sp = ensureStudioState(state);
    var req = sp.collabRequests.find(function (r) { return r.id === reqId; });
    if (!req) return { ok: false, msg: 'Demande de collaboration introuvable.' };
    if (req.status === 'confirmed' || req.status === 'refused' || req.status === 'cancelled') {
      return { ok: false, msg: 'Cette négociation est déjà clôturée.' };
    }
    var dir = getCollabDirectory(state, bridge);
    var artistInfo = dir.find(function (a) { return a.id === req.artistId; }) || {
      id: req.artistId,
      name: req.artistName,
      genre: req.artistGenre || 'pop',
      popularity: req.artistPopularity || 70,
      baseFee: Math.max(800, (req.terms && req.terms.feeOffer) || 1200),
      relationScore: 50,
    };

    var updatedTerms = {
      feeOffer: Math.max(0, Math.round(Number(newTerms && newTerms.feeOffer) || 0)),
      revenueSplit: clamp(Math.round(Number(newTerms && newTerms.revenueSplit) || req.terms.revenueSplit), 5, 95),
      rightsSplit: clamp(Math.round(Number(newTerms && newTerms.rightsSplit) || req.terms.rightsSplit), 5, 95),
      versesCount: clamp(Math.round(Number(newTerms && newTerms.versesCount) || req.terms.versesCount), 1, 3),
      conditions: String((newTerms && newTerms.conditions) || req.terms.conditions || '').trim(),
      conceptNote: String((newTerms && newTerms.conceptNote) || req.terms.conceptNote || '').trim(),
    };
    req.terms = updatedTerms;
    appendCollabHistory(req, 'player', 'Contre-proposition (' + updatedTerms.feeOffer + ' €, ' + updatedTerms.revenueSplit + '% revenus)', updatedTerms);

    var targetSong = req.songId ? (state.songs || []).find(function (s) { return s.id === req.songId; }) : null;
    var evalRes = evaluateArtistCollabDecision(state, artistInfo, updatedTerms, targetSong ? targetSong.genre : req.artistGenre);
    req.counterTerms = evalRes.counterTerms;
    req.lastReason = evalRes.reason;
    req.status = evalRes.verdict === 'accept' ? 'accepted_pending_confirm' : (evalRes.verdict === 'counter' ? 'countered' : 'refused');
    req.updatedAt = Date.now();
    appendCollabHistory(req, 'artist', evalRes.reason, evalRes.counterTerms || updatedTerms);

    return { ok: true, req: req, verdict: evalRes.verdict, msg: evalRes.reason };
  }

  function respondCollabRequest(state, bridge, reqId, decision, acceptCounter) {
    var sp = ensureStudioState(state);
    var req = sp.collabRequests.find(function (r) { return r.id === reqId; });
    if (!req) return { ok: false, msg: 'Demande introuvable.' };
    if (req.status === 'confirmed' || req.status === 'refused' || req.status === 'cancelled') {
      return { ok: false, msg: 'Demande déjà traitée.' };
    }
    if (decision === 'refuse') {
      req.status = 'refused';
      req.lastReason = 'Proposition refusée par le joueur.';
      req.updatedAt = Date.now();
      appendCollabHistory(req, 'player', 'Refus de la collaboration.', null);
      return { ok: true, req: req, msg: 'Demande avec ' + req.artistName + ' refusée.' };
    }
    if (acceptCounter && req.counterTerms) {
      req.terms = cloneSimple(req.counterTerms);
      req.counterTerms = null;
      appendCollabHistory(req, 'player', 'Acceptation de la contre-proposition (' + req.terms.feeOffer + ' €).', req.terms);
    } else {
      appendCollabHistory(req, 'player', 'Acceptation des conditions (' + req.terms.feeOffer + ' €).', req.terms);
    }
    req.status = 'accepted_pending_confirm';
    req.lastReason = 'Conditions validées par les deux parties. Prêt à confirmer.';
    req.updatedAt = Date.now();
    return { ok: true, req: req, msg: 'Accord prêt à confirmer avec ' + req.artistName + '.' };
  }

  function confirmCollabRequest(state, bridge, reqId) {
    var sp = ensureStudioState(state);
    var req = sp.collabRequests.find(function (r) { return r.id === reqId; });
    if (!req) return { ok: false, msg: 'Collaboration introuvable.' };
    if (req.status === 'confirmed') return { ok: false, msg: 'Cette collaboration est déjà confirmée.' };
    if (req.status !== 'accepted_pending_confirm') {
      return { ok: false, msg: 'Les deux parties doivent accepter les termes avant confirmation.' };
    }
    var agreedFee = Math.max(0, Math.round(Number(req.terms && req.terms.feeOffer) || 0));
    var txKey = 'collab_confirm_' + req.id;
    if (sp.processedTxKeys[txKey]) {
      return { ok: false, msg: 'Paiement déjà traité pour cette collaboration.' };
    }
    if (agreedFee > 0 && ((state.artist && state.artist.cash) || 0) < agreedFee) {
      return { ok: false, msg: 'Solde insuffisant (' + agreedFee + ' € requis). Renégocie ou augmente ton budget.' };
    }

    if (agreedFee > 0 && state.artist) {
      state.artist.cash -= agreedFee;
      state.artist.totalExpenses = (state.artist.totalExpenses || 0) + agreedFee;
      if (bridge && typeof bridge.addFinanceEntry === 'function') {
        state.finances = bridge.addFinanceEntry(state.finances || [], {
          week: state.artist.weeksActive || 1,
          label: 'Collaboration ' + req.artistName + ' (« ' + req.songTitle + ' »)',
          category: 'studio',
          amount: -agreedFee,
        });
      }
    }
    sp.processedTxKeys[txKey] = true;

    // Update artist relationship (single canonical map)
    var relKey = req.artistId || slugifyArtistKey(req.artistName);
    if (!sp.artistRelations[relKey]) sp.artistRelations[relKey] = { score: 45, collabCount: 0 };
    sp.artistRelations[relKey].score = clamp(sp.artistRelations[relKey].score + 12, 0, 100);
    sp.artistRelations[relKey].collabCount = (sp.artistRelations[relKey].collabCount || 0) + 1;

    // Update existing song in place (NEVER duplicate!)
    if (req.trackMode === 'existing' && req.songId && Array.isArray(state.songs)) {
      var song = state.songs.find(function (s) { return s.id === req.songId; });
      if (song) {
        song.featuringArtist = req.artistName;
        song.collabContract = {
          reqId: req.id,
          artistName: req.artistName,
          feePaid: agreedFee,
          revenueSplit: req.terms.revenueSplit,
          rightsSplit: req.terms.rightsSplit,
          versesCount: req.terms.versesCount,
          conditions: req.terms.conditions,
        };
        if (!song.released) {
          song.quality = clamp((song.quality || 60) + 4, 42, 99);
        }
      }
    }

    req.status = 'confirmed';
    req.confirmedDayOffset = state.artist ? (state.artist.dayOffset || 0) : 0;
    req.updatedAt = Date.now();
    appendCollabHistory(req, 'system', 'Collaboration confirmée & contrat signé (' + agreedFee + ' €).', req.terms);

    sp.collaborations.unshift({
      id: req.id,
      artistName: req.artistName,
      genre: req.artistGenre,
      songId: req.songId || '',
      songTitle: req.songTitle,
      fee: agreedFee,
      revenueSplit: req.terms.revenueSplit,
      rightsSplit: req.terms.rightsSplit,
      status: 'confirmed',
      dayOffset: req.confirmedDayOffset,
    });
    logActivity(sp, state, 'Collaboration confirmée avec ' + req.artistName + ' (« ' + req.songTitle + ' »).', 'collab');
    return {
      ok: true,
      req: req,
      msg: 'Collaboration confirmée avec ' + req.artistName + (agreedFee > 0 ? ' (-' + agreedFee + ' €).' : ' !'),
    };
  }

  function cancelCollabRequest(state, reqId) {
    var sp = ensureStudioState(state);
    var req = sp.collabRequests.find(function (r) { return r.id === reqId; });
    if (!req) return { ok: false, msg: 'Demande introuvable.' };
    if (req.status === 'confirmed') return { ok: false, msg: 'Impossible d’annuler un contrat confirmé.' };
    req.status = 'cancelled';
    req.updatedAt = Date.now();
    appendCollabHistory(req, 'player', 'Demande annulée.', null);
    return { ok: true, msg: 'Demande annulée.' };
  }

  function maybeGenerateIncomingCollab(state) {
    var sp = ensureStudioState(state);
    if (!state || !state.artist) return null;
    var day = state.artist.dayOffset || 0;
    var pendingIncoming = sp.collabRequests.filter(function (r) {
      return r.direction === 'incoming' && (r.status === 'incoming_pending' || r.status === 'countered');
    });
    if (pendingIncoming.length >= 3) return null;
    if (day - (sp.lastCollabIncomingDay || -5) < 4) return null;
    var chance = (state.artist.fans || 0) >= 500 ? 0.34 : 0.16;
    // Deterministic fallback mix
    var seedVal = ((day * 37) + (state.songs ? state.songs.length * 13 : 0)) % 100;
    if (seedVal / 100 > chance) return null;

    var pool = D().COLLAB_ROSTER_EXTRA || [];
    if (pool.length === 0) return null;
    var pick = pool[day % pool.length];
    var relKey = slugifyArtistKey(pick.name);
    var feeOffer = Math.max(0, Math.round((pick.cost || 1800) * 0.45));
    var concepts = [
      'Un titre hybride calibré pour les playlists de fin de semaine.',
      'Une vibe nocturne avec refrain accrocheur et couplet croisé.',
      'Un single événement pour croiser nos publics.',
    ];
    var req = {
      id: genId('clbin'),
      direction: 'incoming',
      artistId: relKey,
      artistName: pick.name,
      artistGenre: pick.genre || 'pop',
      artistPopularity: pick.fame || 48,
      trackMode: 'future',
      songId: '',
      songTitle: 'Projet commun avec ' + pick.name,
      status: 'incoming_pending',
      terms: {
        feeOffer: feeOffer,
        revenueSplit: 40,
        rightsSplit: 40,
        versesCount: 1,
        conditions: 'Sortie partagée & crédit officiel en featuring.',
        conceptNote: concepts[day % concepts.length],
      },
      counterTerms: null,
      lastReason: pick.name + ' souhaite collaborer avec toi sur un prochain titre.',
      createdDayOffset: day,
      updatedAt: Date.now(),
      history: [],
    };
    appendCollabHistory(req, 'artist', pick.name + ' t’a envoyé une proposition de collaboration.', req.terms);
    sp.collabRequests.unshift(req);
    sp.lastCollabIncomingDay = day;
    logActivity(sp, state, 'Nouvelle demande reçue de ' + pick.name + '.', 'collab');
    return req;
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
    ensureTrackStages: ensureTrackStages,
    ensureTrackVersions: ensureTrackVersions,
    getStudioBonuses: getStudioBonuses,
    isStudioAccessible: isStudioAccessible,
    getActiveContractForProducer: getActiveContractForProducer,
    computeProducerEffectiveFee: computeProducerEffectiveFee,
    computeTrackQualityBreakdown: computeTrackQualityBreakdown,
    computeSongIdentity: computeSongIdentity,
    computeProductionProgress: computeProductionProgress,
    refreshProductionMetrics: refreshProductionMetrics,
    createProduction: createProduction,
    addTrackToProduction: addTrackToProduction,
    removeTrackFromProduction: removeTrackFromProduction,
    recruitProducer: recruitProducer,
    negotiateProducerFee: negotiateProducerFee,
    signProducerContract: signProducerContract,
    startTrackProduction: startTrackProduction,
    completeTrackStage: completeTrackStage,
    pauseTrackProduction: pauseTrackProduction,
    resumeTrackProduction: resumeTrackProduction,
    createTrackVersion: createTrackVersion,
    selectActiveTrackVersion: selectActiveTrackVersion,
    archiveTrackToVault: archiveTrackToVault,
    searchVaultItems: searchVaultItems,
    resumeVaultItemToProduction: resumeVaultItemToProduction,
    promoteVaultItemToFinal: promoteVaultItemToFinal,
    abandonVaultItem: abandonVaultItem,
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
    isTrackInAnyProject: isTrackInAnyProject,
    getSongLifecycleState: getSongLifecycleState,
    getStandalonePublishedSingles: getStandalonePublishedSingles,
    getUnrecordedSingles: getUnrecordedSingles,
    getRecordedUnpublishedSingles: getRecordedUnpublishedSingles,
    getPublishedEligibleSinglesForPromo: getPublishedEligibleSinglesForPromo,
    getScheduledReleaseForSong: getScheduledReleaseForSong,
    computeSingleDraftQuality: computeSingleDraftQuality,
    createWrittenSingle: createWrittenSingle,
    recordWrittenSingleZeroEnergy: recordWrittenSingleZeroEnergy,
    reserveSingleForAlbum: reserveSingleForAlbum,
    publishOrScheduleSingle: publishOrScheduleSingle,
    getAlbumAggregatedStats: getAlbumAggregatedStats,
    createOrPublishAlbumProject: createOrPublishAlbumProject,
    getRealStatsSeries: getRealStatsSeries,
    getCollabDirectory: getCollabDirectory,
    evaluateArtistCollabDecision: evaluateArtistCollabDecision,
    sendCollabRequest: sendCollabRequest,
    counterCollabRequest: counterCollabRequest,
    respondCollabRequest: respondCollabRequest,
    confirmCollabRequest: confirmCollabRequest,
    cancelCollabRequest: cancelCollabRequest,
    maybeGenerateIncomingCollab: maybeGenerateIncomingCollab,
  };
})(typeof window !== 'undefined' ? window : globalThis);
