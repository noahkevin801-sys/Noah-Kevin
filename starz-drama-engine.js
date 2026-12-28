/* ==========================================================================
 * ALL STARZ — ALLDRAMA ENGINE 1.1 (Core Simulation & Subsystems)
 * Exposes window.DramaEngine & window.StarzDramaEngine
 * Reuses existing popularity, reputation6, studio, staff, brandDeals,
 * socialPosts, streamNews, finances, AllTicket, AllCharts & IndustryBus.
 * Strict ES2019 (no optional chaining, no nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  var DAY_MS = 24 * 60 * 60 * 1000;
  var MAX_VISIBLE_POSTS = 20;
  var MAX_HISTORY = 40;
  var MAJOR_COOLDOWN_DAYS = 7;
  var BAD_BUZZ_MIN_GAP_DAYS = 14;
  var DEEPFAKE_IGNORE_DAYS = 7;

  function D() { return global.StarzDramaData; }
  function BUS() { return global.StarzIndustryBus || null; }
  function EMP() { return global.StarzEmpireEngine || null; }

  function num(v, fb) {
    var n = Number(v);
    return Number.isFinite(n) ? n : (fb !== undefined ? fb : 0);
  }

  function clamp(v, lo, hi) {
    return v < lo ? lo : (v > hi ? hi : v);
  }

  function uid(prefix) {
    return prefix + '_' + Date.now() + '_' + Math.floor(Math.random() * 100000);
  }

  function hashSeed(str) {
    var s = String(str || 'drama');
    var h = 2166136261;
    for (var i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return (h >>> 0) || 482917;
  }

  function mulberry32(seed) {
    var a = (seed >>> 0) || 1;
    return function () {
      a |= 0;
      a = (a + 0x6D2B79F5) | 0;
      var t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function sanitizeTag(raw) {
    var s = String(raw || 'Drama').replace(/[^A-Za-zÀ-ÖØ-öø-ÿ0-9]/g, '');
    return s.length > 0 ? s.slice(0, 18) : 'Drama';
  }

  function replaceVars(tpl, vars) {
    return String(tpl || '')
      .replace(/\{artist\}/g, vars.artist || 'Artiste')
      .replace(/\{rival\}/g, vars.rival || 'un rival')
      .replace(/\{song\}/g, vars.song || 'son dernier titre')
      .replace(/\{city\}/g, vars.city || 'Paris')
      .replace(/\{label\}/g, vars.label || 'son label')
      .replace(/\{hashtag\}/g, vars.hashtag || '#AllStarz');
  }

  function getArtistPop(state) {
    var a = (state && state.artist) || {};
    if (typeof a.popularity === 'number' && Number.isFinite(a.popularity)) return clamp(Math.round(a.popularity), 0, 100);
    return clamp(Math.round(num(a.fame, 10)), 0, 100);
  }

  function getArtistLife(state) {
    var a = (state && state.artist) || {};
    var maxE = Math.max(1, num(a.maxEnergy, 100));
    return clamp(Math.round((num(a.energy, 70) / maxE) * 100), 0, 100);
  }

  function getArtistInsp(state) {
    var a = (state && state.artist) || {};
    return clamp(Math.round(num(a.inspiration, 70)), 0, 100);
  }

  function getMediaReputation(state) {
    if (!state || !state.artist) return 50;
    var emp = state.empire;
    if (emp && emp.reputation6 && typeof emp.reputation6.mediatique === 'number') {
      return clamp(Math.round(emp.reputation6.mediatique), 0, 100);
    }
    return clamp(Math.round(num(state.artist.reputation, 50)), 0, 100);
  }

  function adjustMediaReputation(state, delta) {
    if (!state || !state.artist || !delta) return getMediaReputation(state);
    var d = Math.round(num(delta, 0));
    var e = EMP();
    if (e && typeof e.adjustReputation6 === 'function') {
      e.adjustReputation6(state, { mediatique: d });
    } else {
      state.artist.reputation = clamp(Math.round(num(state.artist.reputation, 50) + d), 0, 100);
    }
    return getMediaReputation(state);
  }

  function adjustPopularity(state, delta) {
    if (!state || !state.artist || !delta) return getArtistPop(state);
    var next = clamp(getArtistPop(state) + Math.round(num(delta, 0)), 0, 100);
    state.artist.popularity = next;
    return next;
  }

  function getBuzzThreshold(buzz) {
    var val = clamp(Math.round(num(buzz, 0)), 0, 100);
    var list = D().BUZZ_THRESHOLDS;
    for (var i = 0; i < list.length; i++) {
      if (val >= list[i].min && val <= list[i].max) return list[i];
    }
    return list[0];
  }

  function getCommManagerProfile(state) {
    // Reuses existing hired STAFF_CATALOG (publicist) + StarzEmpireEngine executive board (com_ines/com_david/com_chloe)
    var a = (state && state.artist) || {};
    var hiredStaff = Array.isArray(a.hiredStaffIds) ? a.hiredStaffIds : [];
    var hasPublicist = hiredStaff.indexOf('publicist') !== -1;
    var execs = (state && state.empire && Array.isArray(state.empire.executives)) ? state.empire.executives : [];
    var comExecs = execs.filter(function (ex) {
      return ex && (ex.roleId === 'com' || String(ex.id || '').indexOf('com_') === 0 || ex.dept === 'communication');
    });
    var bestSkill = hasPublicist ? 72 : 0;
    var name = hasPublicist ? 'Attaché de Presse' : '';
    var hasCrisisSpecialist = false;
    for (var i = 0; i < comExecs.length; i++) {
      var sk = num(comExecs[i].skill, 70);
      if (sk > bestSkill) {
        bestSkill = sk;
        name = comExecs[i].name || 'Responsable Com’';
      }
      if (String(comExecs[i].id || '') === 'com_david' || sk >= 88) hasCrisisSpecialist = true;
    }
    if (bestSkill <= 0) {
      return { hired: false, level: 'Aucun', skill: 0, name: '', trendAnalysis: 0, statementQuality: 0, sponsorShield: 0, riskReduction: 0, identityGuard: 0, mediaRelations: 0 };
    }
    var level = bestSkill >= 88 ? 'Expert' : (bestSkill >= 78 ? 'Professionnel' : (bestSkill >= 66 ? 'Intermédiaire' : 'Débutant'));
    var mult = bestSkill / 100;
    return {
      hired: true,
      level: level,
      skill: Math.round(bestSkill),
      name: name,
      hasCrisisSpecialist: hasCrisisSpecialist,
      trendAnalysis: Math.round(mult * 100),
      statementQuality: Math.round(1 + mult * 3),
      sponsorShield: Math.round(mult * 40),
      riskReduction: Math.round(mult * 25),
      identityGuard: Math.round(mult * 35),
      mediaRelations: Math.round(mult * 30),
    };
  }

  /* ------------------------------------------------------------------------
   * 1. DramaPersistence — Non-destructive save migration
   * ------------------------------------------------------------------------ */
  function ensureDramaState(state) {
    if (!state || typeof state !== 'object') return null;
    if (!state.dramaEngine || typeof state.dramaEngine !== 'object') {
      state.dramaEngine = {};
    }
    var de = state.dramaEngine;
    if (typeof de.schemaVersion !== 'number') de.schemaVersion = 1;
    if (de.activeMajor === undefined) de.activeMajor = null;
    if (de.activeMinor === undefined) de.activeMinor = null;
    if (!Array.isArray(de.history)) de.history = [];
    if (!Array.isArray(de.pendingConsequences)) de.pendingConsequences = [];
    if (!Array.isArray(de.badges)) de.badges = [];
    if (!de.processedKeys || typeof de.processedKeys !== 'object') de.processedKeys = {};
    if (!de.cooldowns || typeof de.cooldowns !== 'object') {
      de.cooldowns = { lastMajorResolvedDay: -999, lastRandomBadBuzzDay: -999, lastImpersonationDay: -999 };
    }
    if (typeof de.lastScenarioId !== 'string') de.lastScenarioId = '';
    if (typeof de.lastSimulatedAt !== 'number') de.lastSimulatedAt = Date.now();
    if (typeof de.lastSimulatedDay !== 'number') de.lastSimulatedDay = num(state.artist && state.artist.dayOffset, 0);
    if (!de.offlineRecap) de.offlineRecap = null;
    if (!de.streamModifiers || typeof de.streamModifiers !== 'object') de.streamModifiers = { pct: 0, untilDay: -1, label: '' };
    if (!de.ticketModifiers || typeof de.ticketModifiers !== 'object') de.ticketModifiers = { pct: 0, untilDay: -1, label: '' };
    if (!de.stats || typeof de.stats !== 'object') {
      de.stats = {
        totalCrises: 0,
        goodManaged: 0,
        badManaged: 0,
        criticalSurvived: 0,
        clashesWon: 0,
        fakesResolved: 0,
        internationalCrises: 0,
        highPopRecovered: 0,
      };
    }
    return de;
  }

  function hasProcessed(de, key) {
    return !!(de && key && de.processedKeys[key]);
  }

  function markProcessed(de, key) {
    if (!de || !key) return;
    de.processedKeys[key] = Date.now();
    var keys = Object.keys(de.processedKeys);
    if (keys.length > 350) {
      keys.sort(function (a, b) { return (de.processedKeys[a] || 0) - (de.processedKeys[b] || 0); });
      for (var i = 0; i < keys.length - 250; i++) delete de.processedKeys[keys[i]];
    }
  }

  /* ------------------------------------------------------------------------
   * 2. Context Builders (REAL game state only — zero invented activity!)
   * ------------------------------------------------------------------------ */
  function buildPlayerContext(state, rivalsCatalog) {
    var a = (state && state.artist) || {};
    var songs = Array.isArray(state && state.songs) ? state.songs : [];
    var released = songs.filter(function (s) { return s && s.released; });
    var topSong = released.slice().sort(function (x, y) { return num(y.totalStreams, 0) - num(x.totalStreams, 0); })[0] || null;
    var hasConcert = false;
    var lastConcertCity = '';
    if (state && Array.isArray(state.tourHistory) && state.tourHistory.length > 0) {
      hasConcert = true;
      var lastTour = state.tourHistory[0];
      if (lastTour && Array.isArray(lastTour.dates) && lastTour.dates.length > 0) {
        lastConcertCity = lastTour.dates[0].city || '';
      }
    }
    if (!hasConcert && state && state.activeTour && Array.isArray(state.activeTour.dates)) {
      var played = state.activeTour.dates.filter(function (d) { return d && d.status === 'completed'; });
      if (played.length > 0) {
        hasConcert = true;
        lastConcertCity = played[played.length - 1].city || '';
      }
    }
    var hasLabel = !!(a.labelId && a.labelId !== 'independent');
    var labelName = hasLabel ? (a.labelName || a.labelId) : '';
    var hasActiveRivalConflict = false;
    if (state && Array.isArray(state.onlineNotifiedBeefIds) && state.onlineNotifiedBeefIds.length > 0) {
      hasActiveRivalConflict = true;
    }
    var rivalList = Array.isArray(rivalsCatalog) && rivalsCatalog.length > 0 ? rivalsCatalog : [
      { name: 'Kaelen', handle: '@kaelen_93', personality: 'ambitieux', city: 'Paris' },
      { name: 'Dorian K', handle: '@doriank', personality: 'provocateur', city: 'Marseille' },
      { name: 'Naya', handle: '@nayamusic', personality: 'perfectionniste', city: 'Montréal' },
      { name: 'Léna Moreau', handle: '@lenamoreau', personality: 'spontanée', city: 'Lyon' },
      { name: 'Solène', handle: '@solenesoul', personality: 'chaleureuse', city: 'Bruxelles' },
    ];
    var city = lastConcertCity || a.homeCity || a.origin || 'Paris';
    var cityFame = (a.cityFame && typeof a.cityFame === 'object') ? a.cityFame : {};
    return {
      artistName: a.stageName || 'Artiste',
      artistHandle: '@' + sanitizeTag(a.stageName || 'artiste').toLowerCase(),
      popularity: getArtistPop(state),
      fame: clamp(Math.round(num(a.fame, 10)), 0, 100),
      mediaRep: getMediaReputation(state),
      life: getArtistLife(state),
      inspiration: getArtistInsp(state),
      releasedSongs: released,
      topSong: topSong,
      hasConcert: hasConcert,
      hasLabel: hasLabel,
      labelName: labelName,
      hasActiveRivalConflict: hasActiveRivalConflict,
      city: city,
      cityFame: cityFame,
      rivals: rivalList,
      dayOffset: num(a.dayOffset, 0),
      week: Math.max(1, num(a.weeksActive, 1)),
    };
  }

  function pickEligibleScenarios(ctx, lastScenarioId) {
    var pool = D().BAD_BUZZ_SCENARIOS.filter(function (sc) {
      if (sc.requires === 'concert' && !ctx.hasConcert) return false;
      if (sc.requires === 'concert_or_fame' && !ctx.hasConcert && ctx.fame < 25) return false;
      if (sc.requires === 'label' && !ctx.hasLabel) return false;
      if (sc.requires === 'song' && ctx.releasedSongs.length === 0) return false;
      if (sc.requires === 'rival' && ctx.rivals.length === 0) return false;
      if (sc.requires === 'fame25' && ctx.fame < 25) return false;
      if (sc.requires === 'fame30' && ctx.fame < 30) return false;
      return true;
    });
    if (pool.length === 0) {
      pool = D().BAD_BUZZ_SCENARIOS.filter(function (sc) { return sc.requires === 'any'; });
    }
    var nonRepeat = pool.filter(function (sc) { return sc.id !== lastScenarioId; });
    return nonRepeat.length > 0 ? nonRepeat : pool;
  }

  /* ------------------------------------------------------------------------
   * 3. TriggerManager — Balanced, capped probabilities
   * ------------------------------------------------------------------------ */
  function computeBadBuzzProbability(state) {
    var de = ensureDramaState(state);
    var ctx = buildPlayerContext(state);
    if (!de || de.activeMajor) return { eligible: false, prob: 0, reason: 'Crise majeure déjà active' };
    if (ctx.popularity < 20) return { eligible: false, prob: 0, reason: 'Popularité < 20/100' };
    if (ctx.mediaRep > 60) return { eligible: false, prob: 0, reason: 'Réputation médiatique > 60/100' };
    if (ctx.dayOffset - num(de.cooldowns.lastMajorResolvedDay, -999) < MAJOR_COOLDOWN_DAYS) {
      return { eligible: false, prob: 0, reason: 'Cooldown 7 jours actif' };
    }
    if (ctx.dayOffset - num(de.cooldowns.lastRandomBadBuzzDay, -999) < BAD_BUZZ_MIN_GAP_DAYS) {
      return { eligible: false, prob: 0, reason: 'Limite : 1 bad buzz / 2 semaines' };
    }
    var prob = 5;
    if (ctx.popularity > 50) prob += Math.floor((ctx.popularity - 50) / 10) * 2;
    if (ctx.mediaRep < 40) prob += 3;
    if (ctx.life < 40) prob += 3;
    if (ctx.hasActiveRivalConflict) prob += 2;
    var comm = getCommManagerProfile(state);
    if (comm.hired) prob -= Math.round(comm.riskReduction / 8);
    prob = clamp(prob, 2, 20);
    return { eligible: true, prob: prob, reason: 'OK' };
  }

  function computeImpersonationProbability(state) {
    var de = ensureDramaState(state);
    var ctx = buildPlayerContext(state);
    if (!de || de.activeMinor) return { eligible: false, prob: 0, reason: 'Usurpation déjà active' };
    if (ctx.popularity < 15) return { eligible: false, prob: 0, reason: 'Popularité < 15/100' };
    if (ctx.fame < 20) return { eligible: false, prob: 0, reason: 'Notoriété < 20/100' };
    if (ctx.dayOffset - num(de.cooldowns.lastImpersonationDay, -999) < 14) {
      return { eligible: false, prob: 0, reason: 'Cooldown protection identité' };
    }
    var prob = 3;
    if (ctx.popularity > 30) prob += Math.floor((ctx.popularity - 30) / 10) * 1;
    var comm = getCommManagerProfile(state);
    if (comm.hired) prob = Math.max(1, prob - (comm.hasCrisisSpecialist ? 1 : 0));
    prob = clamp(prob, 1, 15);
    return { eligible: true, prob: prob, reason: 'OK' };
  }

  /* ------------------------------------------------------------------------
   * 4. PostGenerator — Seeded, deterministic, 10 archetypes, max 20 initial
   * ------------------------------------------------------------------------ */
  function generatePostsForEvent(evt, state, targetCount) {
    if (!evt) return [];
    var count = Math.min(40, Math.max(1, num(targetCount, 8)));
    var rng = mulberry32(hashSeed(evt.seed + ':' + evt.current_phase + ':' + count));
    var tplFr = D().POST_TEMPLATES_FR;
    var tplEn = D().POST_TEMPLATES_EN;
    var ctx = buildPlayerContext(state);
    var vars = {
      artist: evt.artistName || ctx.artistName,
      rival: evt.rivalName || (ctx.rivals[0] ? ctx.rivals[0].name : 'un artiste'),
      song: evt.songTitle || (ctx.topSong ? ctx.topSong.title : 'son dernier titre'),
      city: evt.originCity || ctx.city,
      label: evt.labelName || ctx.labelName || 'son entourage',
      hashtag: evt.hashtag || '#AllStarz',
    };
    var existing = Array.isArray(evt.generated_posts) ? evt.generated_posts : [];
    var out = existing.slice();
    var seenIds = {};
    for (var s = 0; s < out.length; s++) seenIds[out[s].id] = true;

    var baseReach = Math.max(120, Math.round((ctx.popularity * 45 + ctx.fame * 60 + evt.buzz_meter * 35) * (0.7 + rng() * 0.6)));
    var fanNames = ['Camille R.', 'Mehdi_92', 'Chloé_Live', 'Lucas B.', 'Inès K.', 'Théo_Mtl', 'Nina_Wave', 'Samy_Off'];
    var mediaNames = [
      { name: 'StarFeed Média', handle: '@starfeed_fr', platform: 'allx' },
      { name: 'AllPress Rédac', handle: '@allpress_fr', platform: 'allpress' },
      { name: 'Chartz Radar', handle: '@chartz_radar', platform: 'allx' },
    ];
    var archetypesOrder = [
      'music_media', 'fan_loyal', 'detractor', 'influencer', 'fan_disappointed',
      'people_media', 'rival_artist', 'journalist', 'sponsor', 'official',
    ];

    var idx = out.length;
    var guard = 0;
    while (out.length < count && guard < 80) {
      guard++;
      var pid = evt.event_id + '_p' + idx;
      if (seenIds[pid]) { idx++; continue; }
      var arch = archetypesOrder[idx % archetypesOrder.length];
      var author = '';
      var handle = '';
      var platform = 'allx';
      var verified = false;
      var text = '';
      var sentiment = 'neutral';
      var isRumor = false;
      var lang = 'fr';

      var useIntlEn = Array.isArray(evt.affected_markets) && evt.affected_markets.some(function (m) { return m.lang === 'en'; }) && rng() < 0.25;
      if (useIntlEn && (arch === 'music_media' || arch === 'influencer' || arch === 'detractor')) {
        text = replaceVars(tplEn[Math.floor(rng() * tplEn.length)], vars);
        lang = 'en';
        author = arch === 'music_media' ? 'Global Beats Wire' : 'UK/US Pop Pulse';
        handle = arch === 'music_media' ? '@globalbeatswire' : '@pop_pulse_intl';
        platform = arch === 'music_media' ? 'allpress' : 'allx';
        verified = arch === 'music_media';
        isRumor = true;
      } else if (arch === 'fan_loyal') {
        author = fanNames[Math.floor(rng() * fanNames.length)];
        handle = '@' + sanitizeTag(author).toLowerCase();
        text = replaceVars(tplFr.fan_loyal[Math.floor(rng() * tplFr.fan_loyal.length)], vars);
        platform = rng() < 0.45 ? 'allgram' : 'allx';
        sentiment = 'support';
      } else if (arch === 'fan_disappointed') {
        author = fanNames[Math.floor(rng() * fanNames.length)];
        handle = '@' + sanitizeTag(author).toLowerCase() + '_fan';
        text = replaceVars(tplFr.fan_disappointed[Math.floor(rng() * tplFr.fan_disappointed.length)], vars);
        platform = 'allx';
        sentiment = 'mixed';
      } else if (arch === 'detractor') {
        author = 'Critique_' + Math.floor(10 + rng() * 89);
        handle = '@avis_' + Math.floor(100 + rng() * 899);
        text = replaceVars(tplFr.detractor[Math.floor(rng() * tplFr.detractor.length)], vars);
        platform = rng() < 0.35 ? 'alltok' : 'allx';
        sentiment = 'negative';
        isRumor = true;
      } else if (arch === 'music_media' || arch === 'journalist') {
        var md = mediaNames[Math.floor(rng() * mediaNames.length)];
        author = md.name;
        handle = md.handle;
        platform = 'allpress';
        verified = true;
        var mPool = arch === 'journalist' ? tplFr.journalist : tplFr.music_media;
        text = replaceVars(mPool[Math.floor(rng() * mPool.length)], vars);
        isRumor = true;
      } else if (arch === 'people_media') {
        author = 'Pulse People';
        handle = '@pulse_people';
        platform = 'allgram';
        verified = true;
        text = replaceVars(tplFr.people_media[Math.floor(rng() * tplFr.people_media.length)], vars);
        isRumor = true;
      } else if (arch === 'influencer') {
        author = 'Léo Réact';
        handle = '@leoreact_tok';
        platform = 'alltok';
        verified = true;
        text = replaceVars(tplFr.influencer[Math.floor(rng() * tplFr.influencer.length)], vars);
        sentiment = 'mixed';
      } else if (arch === 'rival_artist') {
        var rObj = evt.rivalObj || ctx.rivals[Math.floor(rng() * ctx.rivals.length)];
        author = rObj ? rObj.name : 'Artiste';
        handle = rObj ? (rObj.handle || '@' + sanitizeTag(rObj.name).toLowerCase()) : '@artiste';
        verified = true;
        platform = 'allx';
        var pers = (rObj && rObj.personality) || 'neutre';
        if (pers === 'provocateur' || pers === 'ambitieux') {
          text = replaceVars(tplFr.rival_provoc[Math.floor(rng() * tplFr.rival_provoc.length)], vars);
          sentiment = 'negative';
        } else if (pers === 'solaire' || pers === 'chaleureuse' || pers === 'spontanée') {
          text = replaceVars(tplFr.rival_support[Math.floor(rng() * tplFr.rival_support.length)], vars);
          sentiment = 'support';
        } else {
          text = replaceVars(tplFr.rival_neutral[0], vars);
          sentiment = 'neutral';
        }
      } else if (arch === 'sponsor') {
        var spName = (evt.affected_contracts && evt.affected_contracts[0]) ? evt.affected_contracts[0].partner : 'Partenaire Marque';
        author = spName;
        handle = '@' + sanitizeTag(spName).toLowerCase();
        verified = true;
        platform = 'allgram';
        text = replaceVars(tplFr.sponsor[Math.floor(rng() * tplFr.sponsor.length)], vars);
        sentiment = 'neutral';
      } else {
        author = vars.artist;
        handle = ctx.artistHandle;
        verified = true;
        platform = 'allx';
        text = replaceVars(tplFr.official[Math.floor(rng() * tplFr.official.length)], vars);
        sentiment = 'support';
      }

      var likes = Math.max(8, Math.round(baseReach * (0.04 + rng() * 0.14)));
      var reposts = Math.max(1, Math.round(likes * (0.1 + rng() * 0.25)));
      out.push({
        id: pid,
        archetype: arch,
        authorName: author,
        authorHandle: handle,
        platform: platform,
        verified: verified,
        lang: lang,
        isRumor: isRumor,
        sentiment: sentiment,
        text: text,
        hashtag: evt.hashtag,
        reach: baseReach + Math.floor(rng() * 1400),
        likes: likes,
        reposts: reposts,
        createdHour: evt.elapsed_hours,
        createdAt: Date.now() - Math.floor(rng() * 600000),
      });
      seenIds[pid] = true;
      idx++;
    }
    evt.generated_posts = out;
    return out;
  }

  function injectTopPostsIntoSocialFeed(state, evt, maxInject) {
    if (!state || !Array.isArray(state.socialPosts) || !evt || !Array.isArray(evt.generated_posts)) return;
    var limit = Math.max(1, num(maxInject, 2));
    var injected = 0;
    for (var i = 0; i < evt.generated_posts.length && injected < limit; i++) {
      var gp = evt.generated_posts[i];
      var sid = 'drama_sp_' + gp.id;
      if (state.socialPosts.some(function (p) { return p && p.id === sid; })) continue;
      if (gp.platform !== 'allx' && gp.platform !== 'allgram' && gp.platform !== 'alltok') continue;
      state.socialPosts.unshift({
        id: sid,
        platform: gp.platform,
        mediaType: 'text',
        authorId: 'drama_' + gp.archetype,
        authorName: gp.authorName,
        authorHandle: gp.authorHandle,
        verified: !!gp.verified,
        isPlayer: false,
        tag: evt.hashtag,
        hashtags: [evt.hashtag, '#AllDrama'],
        content: (gp.isRumor ? '[Rumeur] ' : '') + gp.text,
        likes: gp.likes,
        liked: false,
        reposts: gp.reposts,
        reposted: false,
        views: gp.reach,
        comments: [],
        createdAt: Date.now(),
        dramaEventId: evt.event_id,
      });
      injected++;
    }
    if (state.socialPosts.length > 90) {
      var playerPosts = state.socialPosts.filter(function (p) { return p && p.isPlayer; });
      var otherPosts = state.socialPosts.filter(function (p) { return p && !p.isPlayer; }).slice(0, Math.max(40, 90 - playerPosts.length));
      state.socialPosts = playerPosts.concat(otherPosts).sort(function (a, b) { return (b.createdAt || 0) - (a.createdAt || 0); }).slice(0, 90);
    }
  }

  function pushNews(state, title, detail, category, deltaText) {
    if (!state) return;
    if (!Array.isArray(state.streamNews)) state.streamNews = [];
    state.streamNews.unshift({
      id: uid('dnews'),
      dateLabel: 'J' + (num(state.artist && state.artist.dayOffset, 0) + 1),
      title: title,
      detail: detail,
      category: category || 'drama',
      deltaText: deltaText || undefined,
    });
    if (state.streamNews.length > 40) state.streamNews.length = 40;
  }

  function pushNotif(state, title, message) {
    if (!state) return;
    if (!Array.isArray(state.notifications)) state.notifications = [];
    state.notifications.unshift({
      id: uid('dnotif'),
      week: Math.max(1, num(state.artist && state.artist.weeksActive, 1)),
      title: title,
      message: message,
      category: 'drama',
      read: false,
      timeLabel: 'À l’instant',
    });
    if (state.notifications.length > 50) state.notifications.length = 50;
  }

  /* ------------------------------------------------------------------------
   * 5. Internationalization & Autonomous Industry Reactions
   * ------------------------------------------------------------------------ */
  function evaluateInternationalization(evt, state) {
    if (!evt || !state || !state.artist) return [];
    var ctx = buildPlayerContext(state);
    var markets = D().INTERNATIONAL_MARKETS;
    var active = [];
    var cityLow = String(evt.originCity || ctx.city || '').toLowerCase();
    for (var i = 0; i < markets.length; i++) {
      var m = markets[i];
      var isOrigin = m.cities.some(function (c) { return cityLow.indexOf(c) !== -1; });
      var marketScore = 0;
      if (ctx.cityFame && typeof ctx.cityFame === 'object') {
        for (var k = 0; k < m.cities.length; k++) {
          var cname = m.cities[k];
          Object.keys(ctx.cityFame).forEach(function (ck) {
            if (ck.toLowerCase().indexOf(cname) !== -1) {
              marketScore = Math.max(marketScore, num(ctx.cityFame[ck], 0));
            }
          });
        }
      }
      if (isOrigin || (evt.buzz_meter >= 60 && evt.current_phase >= 3 && (marketScore >= 25 || (m.lang === 'en' && ctx.fame >= 65)))) {
        active.push({ code: m.code, label: m.label, lang: m.lang, isOrigin: isOrigin });
      }
    }
    if (active.length === 0) active.push({ code: 'FR', label: 'France', lang: 'fr', isOrigin: true });
    evt.affected_markets = active.slice(0, 5);
    evt.internationalized = evt.affected_markets.length > 1;
    return evt.affected_markets;
  }

  function generateAutonomousReactions(evt, state) {
    if (!evt || !state) return [];
    var ctx = buildPlayerContext(state);
    var rng = mulberry32(hashSeed(evt.seed + ':auto:' + evt.current_phase));
    var reactions = Array.isArray(evt.autonomous_reactions) ? evt.autonomous_reactions : [];
    var seen = {};
    reactions.forEach(function (r) { seen[r.actor] = true; });
    var pool = ctx.rivals.slice(0, 6);
    var added = 0;
    for (var i = 0; i < pool.length && added < 2; i++) {
      var rv = pool[Math.floor(rng() * pool.length)];
      if (!rv || seen[rv.name]) continue;
      if (rng() > 0.65) continue;
      var pers = rv.personality || 'neutre';
      var stance = 'neutre';
      var msg = rv.name + ' reste discret et évite de commenter ' + evt.hashtag + '.';
      if (pers === 'provocateur' || pers === 'ambitieux') {
        stance = 'opportuniste';
        msg = rv.name + ' profite de ' + evt.hashtag + ' pour mettre en avant sa propre actualité.';
      } else if (pers === 'solaire' || pers === 'chaleureuse' || pers === 'spontanée') {
        stance = 'soutien';
        msg = rv.name + ' apporte publiquement son soutien à ' + ctx.artistName + '.';
      }
      reactions.push({
        id: uid('ar'),
        actor: rv.name,
        handle: rv.handle || '',
        stance: stance,
        text: msg,
        phase: evt.current_phase,
      });
      seen[rv.name] = true;
      added++;
    }
    evt.autonomous_reactions = reactions;
    return reactions;
  }

  /* ------------------------------------------------------------------------
   * 6. SponsorImpactManager — Direct integration with existing emp.brandDeals
   * ------------------------------------------------------------------------ */
  function evaluateSponsorImpacts(evt, state, mode) {
    var emp = state && state.empire;
    if (!emp || !Array.isArray(emp.brandDeals) || emp.brandDeals.length === 0) {
      evt.affected_contracts = [];
      return [];
    }
    var ctx = buildPlayerContext(state);
    var comm = getCommManagerProfile(state);
    var rng = mulberry32(hashSeed(evt.seed + ':sp:' + evt.current_phase));
    var out = Array.isArray(evt.affected_contracts) ? evt.affected_contracts.slice() : [];
    var byId = {};
    out.forEach(function (c) { byId[c.dealId] = c; });

    for (var i = 0; i < emp.brandDeals.length; i++) {
      var deal = emp.brandDeals[i];
      if (!deal || !deal.id) continue;
      if (mode === 'restore') {
        if (deal.dramaSuspended) {
          deal.dramaSuspended = false;
          deal.status = 'Actif';
          if (byId[deal.id]) byId[deal.id].reaction = 'Confiance renouvelée après gestion maîtrisée';
        }
        continue;
      }
      var risk = evt.severity * 22 + evt.buzz_meter * 0.4 - ctx.mediaRep * 0.45 - comm.sponsorShield * 0.6;
      var reaction = 'Contrat maintenu';
      var statusTag = 'maintained';
      if (risk >= 48 && rng() < 0.7) {
        reaction = 'Partenariat temporairement suspendu (7 j)';
        statusTag = 'suspended';
        deal.dramaSuspended = true;
        deal.suspendedUntilDay = ctx.dayOffset + 7;
        deal.status = 'Suspendu';
      } else if (risk >= 32 && rng() < 0.75) {
        reaction = 'Campagne publicitaire reportée';
        statusTag = 'postponed';
      } else if (risk >= 18) {
        reaction = 'Le sponsor demande des explications';
        statusTag = 'inquiry';
      }
      if (byId[deal.id]) {
        byId[deal.id].reaction = reaction;
        byId[deal.id].statusTag = statusTag;
      } else {
        out.push({
          dealId: deal.id,
          partner: deal.partner || 'Marque',
          title: deal.title || 'Partenariat',
          reaction: reaction,
          statusTag: statusTag,
        });
      }
    }
    evt.affected_contracts = out;
    return out;
  }

  function releaseExpiredSponsorSuspensions(state) {
    var emp = state && state.empire;
    if (!emp || !Array.isArray(emp.brandDeals)) return 0;
    var day = num(state.artist && state.artist.dayOffset, 0);
    var count = 0;
    for (var i = 0; i < emp.brandDeals.length; i++) {
      var d = emp.brandDeals[i];
      if (d && d.dramaSuspended && day >= num(d.suspendedUntilDay, 0)) {
        d.dramaSuspended = false;
        d.status = 'Actif';
        delete d.suspendedUntilDay;
        count++;
      }
    }
    return count;
  }

  /* ------------------------------------------------------------------------
   * 7. ReputationEngine — Balanced Buzz meter & Badges
   * ------------------------------------------------------------------------ */
  function recomputeBuzzMeter(evt, state, deltaHint) {
    if (!evt) return 10;
    var ctx = buildPlayerContext(state);
    var postFactor = Math.min(18, Math.round((Array.isArray(evt.generated_posts) ? evt.generated_posts.length : 0) * 0.9));
    var sevBase = evt.severity * 10;
    var repDrag = ctx.mediaRep < 45 ? 6 : (ctx.mediaRep > 75 ? -4 : 0);
    var popAmp = ctx.popularity > 60 ? 5 : 0;
    var detWeight = num(evt.factions && evt.factions.detractors, 40) > 55 ? 6 : -2;
    var target = clamp(Math.round(evt.buzz_meter + num(deltaHint, 0)), 0, 100);
    if (deltaHint === undefined) {
      target = clamp(Math.round(10 + sevBase * 0.6 + postFactor + repDrag + popAmp + detWeight), 10, 96);
    }
    // Never jump more than 28 in a single automatic tick
    var capped = deltaHint !== undefined
      ? clamp(target, Math.max(0, evt.buzz_meter - 28), Math.min(100, evt.buzz_meter + 28))
      : clamp(target, 10, 96);
    evt.buzz_meter = capped;
    if (capped > num(evt.peak_buzz, 0)) evt.peak_buzz = capped;
    return capped;
  }

  function unlockBadge(state, badgeId) {
    var de = ensureDramaState(state);
    if (!de || !badgeId) return false;
    if (de.badges.indexOf(badgeId) !== -1) return false;
    de.badges.push(badgeId);
    var b = D().DRAMA_BADGES.filter(function (x) { return x.id === badgeId; })[0];
    if (b) pushNotif(state, 'Badge débloqué : ' + b.label, b.desc);
    return true;
  }

  function evaluateBadges(state, resolvedEvt) {
    var de = ensureDramaState(state);
    var newly = [];
    if (!de) return newly;
    var st = de.stats;
    if (st.goodManaged >= 2 && unlockBadge(state, 'bete_de_com')) newly.push('bete_de_com');
    if (st.criticalSurvived >= 1 && unlockBadge(state, 'cible_medias')) newly.push('cible_medias');
    if (st.clashesWon >= 1 && unlockBadge(state, 'roi_du_clash')) newly.push('roi_du_clash');
    if (getMediaReputation(state) >= 75 && st.totalCrises >= 1 && unlockBadge(state, 'authentique')) newly.push('authentique');
    if (st.fakesResolved >= 1 && unlockBadge(state, 'impermeable_fakes')) newly.push('impermeable_fakes');
    if (st.totalCrises >= 3 && unlockBadge(state, 'survivant_mediatique')) newly.push('survivant_mediatique');
    if (st.highPopRecovered >= 1 && unlockBadge(state, 'icone_controversee')) newly.push('icone_controversee');
    if (resolvedEvt) resolvedEvt.unlocked_badges = newly;
    return newly;
  }

  /* ------------------------------------------------------------------------
   * 8. ConsequenceManager — Deduped single-application impacts + Bus events
   * ------------------------------------------------------------------------ */
  function addCashTransaction(state, amount, label, bridge) {
    if (!state || !state.artist || !amount) return;
    var amt = Math.round(amount);
    if (amt < 0) {
      state.artist.cash = Math.max(0, num(state.artist.cash, 0) + amt);
      state.artist.totalExpenses = num(state.artist.totalExpenses, 0) + Math.abs(amt);
    } else {
      state.artist.cash = num(state.artist.cash, 0) + amt;
      state.artist.totalRevenue = num(state.artist.totalRevenue, 0) + amt;
    }
    var entry = {
      id: uid('dfin'),
      week: Math.max(1, num(state.artist.weeksActive, 1)),
      label: label,
      category: amt < 0 ? 'drama' : 'streaming',
      amount: amt,
    };
    if (bridge && typeof bridge.addFinanceEntry === 'function') {
      state.finances = bridge.addFinanceEntry(state.finances || [], entry);
    } else {
      if (!Array.isArray(state.finances)) state.finances = [];
      state.finances.unshift(entry);
      if (state.finances.length > 100) state.finances.length = 100;
    }
  }

  function applyStatDeltaOnce(state, dedupeKey, deltas) {
    var de = ensureDramaState(state);
    if (!de || hasProcessed(de, dedupeKey)) return false;
    markProcessed(de, dedupeKey);
    var a = state.artist;
    if (deltas.life) a.energy = clamp(num(a.energy, 70) + deltas.life, 0, num(a.maxEnergy, 100));
    if (deltas.inspiration) a.inspiration = clamp(num(a.inspiration, 70) + deltas.inspiration, 0, 100);
    if (deltas.pop) adjustPopularity(state, deltas.pop);
    if (deltas.mediaRep) adjustMediaReputation(state, deltas.mediaRep);
    if (deltas.fans) a.fans = Math.max(0, num(a.fans, 0) + Math.round(deltas.fans));
    var bus = BUS();
    if (bus && typeof bus.emit === 'function') {
      bus.emit(state, {
        type: 'drama.consequence_applied',
        origin: 'DramaEngine',
        dedupeKey: 'drama_' + dedupeKey,
        data: deltas,
      });
    }
    return true;
  }

  function setStreamModifier(state, pct, days, label) {
    var de = ensureDramaState(state);
    if (!de) return;
    var day = num(state.artist && state.artist.dayOffset, 0);
    de.streamModifiers = {
      pct: clamp(Math.round(pct), -25, 30),
      untilDay: day + Math.max(1, num(days, 7)),
      label: label || '',
    };
  }

  function setTicketModifier(state, pct, days, label) {
    var de = ensureDramaState(state);
    if (!de) return;
    var day = num(state.artist && state.artist.dayOffset, 0);
    de.ticketModifiers = {
      pct: clamp(Math.round(pct), -25, 20),
      untilDay: day + Math.max(1, num(days, 7)),
      label: label || '',
    };
  }

  function getStreamMultiplier(state) {
    var de = state && state.dramaEngine;
    if (!de || !de.streamModifiers) return 1;
    var day = num(state.artist && state.artist.dayOffset, 0);
    if (day > num(de.streamModifiers.untilDay, -1)) return 1;
    return 1 + clamp(num(de.streamModifiers.pct, 0), -25, 30) / 100;
  }

  function getTicketDemandMultiplier(state) {
    var de = state && state.dramaEngine;
    if (!de || !de.ticketModifiers) return 1;
    var day = num(state.artist && state.artist.dayOffset, 0);
    if (day > num(de.ticketModifiers.untilDay, -1)) return 1;
    return 1 + clamp(num(de.ticketModifiers.pct, 0), -25, 20) / 100;
  }

  function processPendingConsequences(state, bridge) {
    var de = ensureDramaState(state);
    if (!de || !Array.isArray(de.pendingConsequences) || de.pendingConsequences.length === 0) return 0;
    var day = num(state.artist && state.artist.dayOffset, 0);
    var remaining = [];
    var applied = 0;
    for (var i = 0; i < de.pendingConsequences.length; i++) {
      var pc = de.pendingConsequences[i];
      if (!pc) continue;
      if (day >= num(pc.triggerDay, 0)) {
        if (!hasProcessed(de, 'pc_' + pc.id)) {
          if (pc.kind === 'legal_resolution') {
            var rng = mulberry32(hashSeed(pc.eventId + ':legal'));
            var contested = rng() < 0.22;
            if (contested && !pc.extendedOnce) {
              pc.extendedOnce = true;
              pc.triggerDay = day + 1;
              remaining.push(pc);
              pushNews(state, 'Procédure juridique prolongée', 'Le compte contestataire ralentit le retrait. Décision reportée de 24h.', 'drama');
              continue;
            }
            markProcessed(de, 'pc_' + pc.id);
            adjustMediaReputation(state, 5);
            de.stats.fakesResolved += 1;
            if (de.activeMinor && de.activeMinor.event_id === pc.eventId) {
              archiveResolvedEvent(state, de.activeMinor, 'reussi', 'Compte frauduleux retiré suite à la procédure juridique (+5 rép. média).');
              de.activeMinor = null;
            }
            pushNews(state, 'Compte usurpateur supprimé', 'Votre procédure juridique a abouti : contenu frauduleux retiré (+5 rép. média).', 'drama', '+5 rép.');
          } else if (pc.kind === 'deepfake_ignored') {
            markProcessed(de, 'pc_' + pc.id);
            var penPct = -(5 + Math.floor(mulberry32(hashSeed(pc.eventId + ':dfpen'))() * 11)); // -5% to -15%
            setStreamModifier(state, penPct, 7, 'Confusion faux album / deepfake');
            applyStatDeltaOnce(state, 'dfign_' + pc.eventId, { life: -5, inspiration: -5, pop: -3, mediaRep: -10 });
            pushNews(state, 'Faux album repéré sur les réseaux', 'L’usurpation ignorée crée la confusion : ' + penPct + '% streams pendant 7 jours.', 'drama', penPct + '% streams');
            if (de.activeMinor && de.activeMinor.event_id === pc.eventId) {
              archiveResolvedEvent(state, de.activeMinor, 'echec', 'Usurpation ignorée : faux album et baisse temporaire des streams (' + penPct + '%).');
              de.activeMinor = null;
            }
            if (!de.activeMajor) {
              createBadBuzzEvent(state, { forcedScenarioId: 'authenticity_accusation', scripted: true });
            }
          } else if (pc.kind === 'deferred_stream_shift') {
            markProcessed(de, 'pc_' + pc.id);
            setStreamModifier(state, pc.pct || 0, pc.days || 7, pc.label || 'Effet médiatique');
          }
          applied++;
        }
      } else {
        remaining.push(pc);
      }
    }
    de.pendingConsequences = remaining;
    return applied;
  }

  /* ------------------------------------------------------------------------
   * 9. EventManager — Create, Advance Phases (0–6 / 6–24 / 24–48 / 48–72h) & Resolve
   * ------------------------------------------------------------------------ */
  function createBadBuzzEvent(state, opts) {
    var de = ensureDramaState(state);
    if (!de || de.activeMajor) return null;
    var o = opts || {};
    var ctx = buildPlayerContext(state, o.rivals);
    var eligible = pickEligibleScenarios(ctx, de.lastScenarioId);
    var sc = null;
    if (o.forcedScenarioId) {
      sc = D().BAD_BUZZ_SCENARIOS.filter(function (x) { return x.id === o.forcedScenarioId; })[0] || eligible[0];
    } else {
      sc = eligible[Math.floor(Math.random() * eligible.length)];
    }
    var rival = ctx.rivals[Math.floor(Math.random() * ctx.rivals.length)];
    var songTitle = ctx.topSong ? ctx.topSong.title : '';
    var hashtag = '#' + sanitizeTag(ctx.artistName) + sanitizeTag(sc.hashtagBase);
    var vars = {
      artist: ctx.artistName,
      rival: rival ? rival.name : 'un rival',
      song: songTitle || 'dernier titre',
      city: ctx.city,
      label: ctx.labelName || 'son label',
      hashtag: hashtag,
    };
    var id = uid('buzz');
    var evt = {
      event_id: id,
      type: 'bad_buzz',
      isMajor: true,
      scenario_id: sc.id,
      title: replaceVars(sc.title, vars),
      summary: replaceVars(sc.summary, vars),
      rumorNote: replaceVars(sc.rumorNote, vars),
      originChannel: sc.originChannel,
      severity: sc.severity,
      trigger_context: sc.id,
      status: 'active',
      start_day: ctx.dayOffset,
      start_ts: Date.now(),
      elapsed_hours: 0,
      current_phase: 1,
      buzz_meter: 10,
      peak_buzz: 10,
      hashtag: hashtag,
      artistName: ctx.artistName,
      rivalName: rival ? rival.name : '',
      rivalObj: rival || null,
      songTitle: songTitle,
      originCity: ctx.city,
      labelName: ctx.labelName,
      factions: { supporters: 55 + (ctx.mediaRep > 50 ? 5 : -5), detractors: 45 - (ctx.mediaRep > 50 ? 5 : -5) },
      player_choices: [],
      escalation_choice: null,
      peak_choice: null,
      statement: null,
      generated_posts: [],
      autonomous_reactions: [],
      pending_consequences: [],
      affected_contracts: [],
      affected_markets: [],
      internationalized: false,
      multiplayer_reactions: [],
      seed: hashSeed(id + ':' + ctx.artistName + ':' + ctx.dayOffset),
      scripted: !!o.scripted,
      streamEffectBase: num(sc.streamEffect, 0),
    };
    evaluateInternationalization(evt, state);
    generatePostsForEvent(evt, state, 6);
    injectTopPostsIntoSocialFeed(state, evt, 2);
    de.activeMajor = evt;
    de.lastScenarioId = sc.id;
    de.cooldowns.lastRandomBadBuzzDay = ctx.dayOffset;
    pushNotif(state, 'Alerte AllDrama · ' + evt.title, evt.hashtag + ' émerge sur ' + evt.originChannel + '.');
    pushNews(state, 'AllDrama · ' + evt.title, evt.summary + ' (' + evt.hashtag + ')', 'drama', 'Buzz ' + evt.buzz_meter);
    var bus = BUS();
    if (bus && typeof bus.emit === 'function') {
      bus.emit(state, { type: 'drama.created', origin: 'DramaEngine', dedupeKey: 'created_' + id, data: { eventId: id, type: 'bad_buzz', hashtag: hashtag } });
    }
    if (o.syncCloud && global.AllStarzFirebaseRTDB && typeof global.AllStarzFirebaseRTDB.publishDramaEvent === 'function' && state.playerId) {
      try { global.AllStarzFirebaseRTDB.publishDramaEvent(buildPublicSummary(evt, state)); } catch (_) {}
    }
    return evt;
  }

  function createImpersonationEvent(state, opts) {
    var de = ensureDramaState(state);
    if (!de || de.activeMinor) return null;
    var o = opts || {};
    var ctx = buildPlayerContext(state);
    var tpls = D().IMPERSONATION_TEMPLATES;
    var tpl = tpls[Math.floor(Math.random() * tpls.length)];
    var id = uid('fake');
    var handleFake = '@' + sanitizeTag(ctx.artistName).toLowerCase() + '_officiel_99';
    var hashtag = '#' + sanitizeTag(ctx.artistName) + 'Fake';
    var evt = {
      event_id: id,
      type: 'impersonation',
      isMajor: false,
      scenario_id: tpl.id,
      title: replaceVars(tpl.title, { artist: ctx.artistName }),
      summary: replaceVars(tpl.summary, { artist: ctx.artistName }),
      originChannel: 'AllX / Alltify',
      severity: tpl.severity,
      status: 'active',
      start_day: ctx.dayOffset,
      start_ts: Date.now(),
      elapsed_hours: 0,
      current_phase: 1,
      buzz_meter: 12,
      peak_buzz: 12,
      hashtag: hashtag,
      artistName: ctx.artistName,
      originCity: ctx.city,
      factions: { supporters: 70, detractors: 30 },
      fakeAccount: {
        handle: handleFake,
        displayName: ctx.artistName + ' (Officiel)',
        fakeTrackTitle: tpl.fakeTrackTitle,
        createdDaysAgo: 3,
        certified: false,
        clueIds: ['uncertified', 'recent_account', 'inconsistent_history', 'contradictory_profile', 'fake_content'],
      },
      verificationDone: false,
      verificationScore: 0,
      player_choices: [],
      generated_posts: [],
      autonomous_reactions: [],
      affected_contracts: [],
      affected_markets: [{ code: 'FR', label: 'France', lang: 'fr', isOrigin: true }],
      multiplayer_reactions: [],
      seed: hashSeed(id + ':fake:' + ctx.dayOffset),
      ignoredPenaltyScheduled: true,
    };
    generatePostsForEvent(evt, state, 5);
    de.activeMinor = evt;
    de.cooldowns.lastImpersonationDay = ctx.dayOffset;
    de.pendingConsequences.push({
      id: 'dfign_' + id,
      kind: 'deepfake_ignored',
      eventId: id,
      triggerDay: ctx.dayOffset + DEEPFAKE_IGNORE_DAYS,
    });
    pushNotif(state, 'Usurpation détectée !', 'Un compte suspect (' + handleFake + ') utilise ton identité et vient de publier un nouveau morceau.');
    pushNews(state, 'Alerte Identité · ' + evt.title, evt.summary, 'drama', 'À vérifier');
    return evt;
  }

  function computePhaseFromHours(h) {
    if (h >= 48) return 4;
    if (h >= 24) return 3;
    if (h >= 6) return 2;
    return 1;
  }

  function archiveResolvedEvent(state, evt, outcome, summaryText) {
    var de = ensureDramaState(state);
    if (!de || !evt) return;
    if (de.history.some(function (h) { return h && h.event_id === evt.event_id; })) return;
    evt.status = 'resolved';
    evt.current_phase = 4;
    var record = {
      event_id: evt.event_id,
      type: evt.type,
      title: evt.title,
      hashtag: evt.hashtag,
      severity: evt.severity,
      outcome: outcome, // 'reussi' | 'mitige' | 'echec'
      summary: summaryText || '',
      dayStart: evt.start_day,
      dayEnd: num(state.artist && state.artist.dayOffset, 0),
      peak_buzz: evt.peak_buzz || evt.buzz_meter,
      choices: (evt.player_choices || []).slice(),
      economicImpact: evt.economicImpact || 0,
      internationalized: !!evt.internationalized,
      affected_markets: evt.affected_markets || [],
      unlocked_badges: [],
      resolvedAt: Date.now(),
    };
    de.stats.totalCrises += 1;
    if (outcome === 'reussi') de.stats.goodManaged += 1;
    if (outcome === 'echec') de.stats.badManaged += 1;
    if (evt.peak_buzz >= 86) de.stats.criticalSurvived += 1;
    if (evt.internationalized) de.stats.internationalCrises += 1;
    if (evt.isMajor) {
      de.cooldowns.lastMajorResolvedDay = num(state.artist && state.artist.dayOffset, 0);
    }
    de.history.unshift(record);
    if (de.history.length > MAX_HISTORY) de.history.length = MAX_HISTORY;
    evaluateBadges(state, record);
    var bus = BUS();
    if (bus && typeof bus.emit === 'function') {
      bus.emit(state, { type: 'drama.resolved', origin: 'DramaEngine', dedupeKey: 'resolved_' + evt.event_id, data: { outcome: outcome, eventId: evt.event_id } });
    }
  }

  function resolveMajorEvent(state, evt, bridge) {
    if (!evt || evt.status === 'resolved') return null;
    var de = ensureDramaState(state);
    var comm = getCommManagerProfile(state);
    var c1 = evt.escalation_choice;
    var c2 = evt.peak_choice;
    var rng = mulberry32(hashSeed(evt.seed + ':resolve:' + (c1 || 'none') + ':' + (c2 || 'none')));
    var score = 0;
    if (c1 === 'humour') score += (rng() < 0.62 + comm.riskReduction * 0.005 ? 2 : -1);
    else if (c1 === 'artistic') score += (rng() < 0.68 + comm.mediaRelations * 0.004 ? 3 : 0);
    else if (c1 === 'silence') score += (evt.buzz_meter < 60 ? 1 : -1);
    else score -= 2;

    if (c2 === 'make_statement' || c2 === 'press_release' || c2 === 'defend_interview') score += 2;
    else if (c2 === 'promo_campaign') score += 2;
    else if (c2 === 'publish_meme' || c2 === 'organize_interview') score += (rng() < 0.6 ? 2 : -1);
    else if (c2 === 'let_numbers_speak' || c2 === 'end_comms') score += 1;
    else if (c2 === 'keep_silence') score += (evt.buzz_meter < 50 ? 0 : -1);
    else score -= 1;

    if (evt.statement) score += (evt.statement.qualityBonus || 0);

    var outcome = score >= 3 ? 'reussi' : (score >= 0 ? 'mitige' : 'echec');
    var deltas = { life: -5, inspiration: 5, pop: 5, mediaRep: 3 };
    if (outcome === 'mitige') deltas = { life: -8, inspiration: 0, pop: 1, mediaRep: -3 };
    if (outcome === 'echec') deltas = { life: -15, inspiration: -10, pop: -5, mediaRep: -15 };

    // Scale gently by severity
    var sevScale = evt.severity === 3 ? 1.15 : (evt.severity === 1 ? 0.75 : 1);
    deltas.life = Math.round(deltas.life * sevScale);
    deltas.mediaRep = Math.round(deltas.mediaRep * sevScale);

    applyStatDeltaOnce(state, 'res_' + evt.event_id, deltas);

    if (outcome === 'reussi') {
      if (evt.scenario_id === 'artist_clash' || c1 === 'artistic') de.stats.clashesWon += 1;
      if (evt.peak_buzz >= 61) de.stats.highPopRecovered += 1;
      evaluateSponsorImpacts(evt, state, 'restore');
      if (evt.streamEffectBase > 0) setStreamModifier(state, Math.round(evt.streamEffectBase * 100 + 6), 7, 'Effet curiosité ' + evt.hashtag);
      setTicketModifier(state, 4, 7, 'Engouement post-crise');
    } else if (outcome === 'echec') {
      setStreamModifier(state, -8, 7, 'Baisse post-crise ' + evt.hashtag);
      setTicketModifier(state, -8, 7, 'Réticence billetterie');
    } else {
      setStreamModifier(state, Math.round(evt.streamEffectBase * 60), 5, 'Curiosité médiatique');
    }

    var summaryText = outcome === 'reussi'
      ? 'Crise maîtrisée : image renforcée (+' + deltas.pop + ' pop., +' + deltas.mediaRep + ' rép. média).'
      : (outcome === 'mitige'
        ? 'Impact contenu : discussions apaisées (' + deltas.mediaRep + ' rép. média).'
        : 'Gestion difficile : perte de confiance (' + deltas.mediaRep + ' rép. média, ' + deltas.life + ' Vie).');

    archiveResolvedEvent(state, evt, outcome, summaryText);
    de.activeMajor = null;
    pushNotif(state, 'Crise résolue · ' + evt.title, summaryText);
    pushNews(state, 'Bilan AllDrama · ' + evt.title, summaryText, 'drama', outcome === 'reussi' ? 'Maîtrisé' : (outcome === 'echec' ? 'Impact' : 'Mitigé'));
    return { outcome: outcome, deltas: deltas, summary: summaryText };
  }

  function advanceDramaHours(state, hours, bridge) {
    var de = ensureDramaState(state);
    if (!de || !hours || hours <= 0) return { progressed: false };
    var changed = false;

    if (de.activeMajor && de.activeMajor.status === 'active') {
      var ev = de.activeMajor;
      var prevPhase = ev.current_phase;
      ev.elapsed_hours = Math.min(D().TOTAL_CRISIS_HOURS, num(ev.elapsed_hours, 0) + hours);
      ev.current_phase = computePhaseFromHours(ev.elapsed_hours);

      if (ev.current_phase !== prevPhase) {
        changed = true;
        if (ev.current_phase === 2) {
          recomputeBuzzMeter(ev, state, 18);
          generatePostsForEvent(ev, state, 12);
          injectTopPostsIntoSocialFeed(state, ev, 2);
          pushNews(state, 'Tendance : ' + ev.hashtag, 'La crise entre en phase d’escalade. Première décision recommandée !', 'drama', 'Buzz ' + ev.buzz_meter);
        } else if (ev.current_phase === 3) {
          recomputeBuzzMeter(ev, state, 16);
          evaluateInternationalization(ev, state);
          generateAutonomousReactions(ev, state);
          evaluateSponsorImpacts(ev, state, 'evaluate');
          generatePostsForEvent(ev, state, 20);
          injectTopPostsIntoSocialFeed(state, ev, 2);
          pushNews(state, 'Pic médiatique : ' + ev.title, 'Médias, artistes et sponsors réagissent' + (ev.internationalized ? ' à l’international.' : '.'), 'drama', 'Buzz ' + ev.buzz_meter);
        } else if (ev.current_phase === 4) {
          resolveMajorEvent(state, ev, bridge);
        }
      } else if (hours >= 6) {
        // Gentle buzz drift inside same phase
        var drift = ev.escalation_choice === 'silence' ? -4 : (ev.current_phase <= 2 ? 3 : -3);
        recomputeBuzzMeter(ev, state, drift);
        changed = true;
      }
    }

    if (de.activeMinor && de.activeMinor.status === 'active') {
      de.activeMinor.elapsed_hours = Math.min(168, num(de.activeMinor.elapsed_hours, 0) + hours);
      de.activeMinor.current_phase = computePhaseFromHours(Math.min(72, de.activeMinor.elapsed_hours));
      changed = true;
    }

    return { progressed: changed };
  }

  /* ------------------------------------------------------------------------
   * 10. DecisionEngine — Real choices with visible risk & partial uncertainty
   * ------------------------------------------------------------------------ */
  function chooseEscalationDecision(state, optionId, bridge) {
    var de = ensureDramaState(state);
    var ev = de && de.activeMajor;
    if (!ev || ev.status !== 'active') return { ok: false, message: 'Aucune crise majeure active.' };
    if (ev.escalation_choice) return { ok: false, message: 'Première décision déjà prise.' };

    var rng = mulberry32(hashSeed(ev.seed + ':c1:' + optionId));
    var comm = getCommManagerProfile(state);

    if (optionId === 'artistic') {
      if (getArtistInsp(state) < 15) return { ok: false, message: 'Il faut 15 points d’Inspiration pour préparer une réponse au Studio.' };
      state.artist.inspiration = clamp(num(state.artist.inspiration, 0) - 15, 0, 100);
      var viralHit = rng() < (0.10 + comm.mediaRelations * 0.001);
      recomputeBuzzMeter(ev, state, viralHit ? 16 : 9);
      if (viralHit) {
        adjustPopularity(state, 3);
        setStreamModifier(state, 12, 7, 'Réponse artistique virale');
      }
      ev.factions.supporters = clamp(ev.factions.supporters + (viralHit ? 12 : 6), 10, 90);
      ev.factions.detractors = 100 - ev.factions.supporters;
      ev.escalation_choice = 'artistic';
      ev.player_choices.push({ phase: 2, id: 'artistic', label: 'Réponse artistique (Studio)', note: viralHit ? 'Extrait viral !' : 'Réception attentive' });
      // Auto-advance to Peak if still early so player feels immediate momentum
      if (ev.elapsed_hours < 24) advanceDramaHours(state, 24 - ev.elapsed_hours, bridge);
      return { ok: true, message: viralHit ? 'Ta réponse artistique devient virale (+3 pop., +12% streams) !' : 'Réponse préparée au Studio (-15 Inspiration). Le pic médiatique arrive.' };
    }

    if (optionId === 'humour') {
      var goodJoke = rng() < (0.58 + comm.riskReduction * 0.005);
      if (goodJoke) {
        var pGain = 2 + Math.floor(rng() * 4); // +2 to +5
        adjustPopularity(state, pGain);
        recomputeBuzzMeter(ev, state, 6);
        ev.factions.supporters = clamp(ev.factions.supporters + 10, 10, 90);
        ev.factions.detractors = 100 - ev.factions.supporters;
        ev.escalation_choice = 'humour';
        ev.player_choices.push({ phase: 2, id: 'humour', label: 'Humour et autodérision', note: 'Meme viral (+' + pGain + ' pop.)' });
        if (ev.elapsed_hours < 24) advanceDramaHours(state, 24 - ev.elapsed_hours, bridge);
        return { ok: true, message: 'L’autodérision fait mouche ! Meme viral et +' + pGain + ' Popularité.' };
      } else {
        adjustMediaReputation(state, -5);
        recomputeBuzzMeter(ev, state, 10);
        ev.escalation_choice = 'humour';
        ev.player_choices.push({ phase: 2, id: 'humour', label: 'Humour et autodérision', note: 'Blague mal reçue (-5 rép.)' });
        if (ev.elapsed_hours < 24) advanceDramaHours(state, 24 - ev.elapsed_hours, bridge);
        return { ok: true, message: 'Ton trait d’humour divise (-5 réputation médiatique). Prépare la 2e décision.' };
      }
    }

    if (optionId === 'silence') {
      var cools = rng() < 0.55;
      recomputeBuzzMeter(ev, state, cools ? -10 : 8);
      ev.escalation_choice = 'silence';
      ev.player_choices.push({ phase: 2, id: 'silence', label: 'Silence médiatique', note: cools ? 'Désescalade' : 'Rumeurs persistantes' });
      if (ev.elapsed_hours < 24) advanceDramaHours(state, 24 - ev.elapsed_hours, bridge);
      return { ok: true, message: cools ? 'Le silence commence à calmer les discussions.' : 'Ton silence laisse les médias amplifier la rumeur.' };
    }

    return { ok: false, message: 'Décision invalide.' };
  }

  function choosePeakDecision(state, optionId, bridge) {
    var de = ensureDramaState(state);
    var ev = de && de.activeMajor;
    if (!ev || ev.status !== 'active') return { ok: false, message: 'Aucune crise majeure active.' };
    if (!ev.escalation_choice) return { ok: false, message: 'Prends d’abord la décision d’escalade.' };
    if (ev.peak_choice) return { ok: false, message: 'Deuxième décision déjà prise.' };

    var branch = D().PEAK_DECISIONS[ev.escalation_choice] || [];
    var opt = branch.filter(function (x) { return x.id === optionId; })[0];
    if (!opt) return { ok: false, message: 'Option non disponible pour cette branche.' };

    if (opt.cashCost && opt.cashCost > 0) {
      if (num(state.artist && state.artist.cash, 0) < opt.cashCost) {
        return { ok: false, message: 'Fonds insuffisants (' + opt.cashCost + ' € requis).' };
      }
      addCashTransaction(state, -opt.cashCost, 'Campagne crise AllDrama : ' + ev.hashtag, bridge);
      ev.economicImpact = num(ev.economicImpact, 0) - opt.cashCost;
    }

    ev.peak_choice = optionId;
    ev.player_choices.push({ phase: 3, id: optionId, label: opt.label, note: 'Phase Pic' });
    if (optionId === 'end_comms' || optionId === 'press_release') recomputeBuzzMeter(ev, state, -14);
    if (optionId === 'promo_campaign') setStreamModifier(state, 10, 7, 'Promo post-crise');
    if (optionId === 'make_statement' || optionId === 'press_release') adjustMediaReputation(state, 2);

    var res = resolveMajorEvent(state, ev, bridge);
    return { ok: true, message: res ? res.summary : 'Décision appliquée.', resolved: res };
  }

  function submitOfficialStatement(state, toneId, customText, bridge) {
    var de = ensureDramaState(state);
    var ev = de && (de.activeMajor || de.activeMinor);
    if (!ev || ev.status !== 'active') return { ok: false, message: 'Aucune crise active à commenter.' };
    var tone = D().STATEMENT_TONES.filter(function (t) { return t.id === toneId; })[0] || D().STATEMENT_TONES[0];
    var comm = getCommManagerProfile(state);
    var expBonus = (getArtistPop(state) >= 50 ? 1 : 0) + comm.statementQuality;
    var repDelta = tone.repBonus + Math.min(2, Math.floor(expBonus / 2));
    var text = String(customText || '').trim().slice(0, 260) || ('Déclaration officielle concernant ' + ev.hashtag + ' : nous restons transparents et concentrés sur la musique.');
    ev.statement = { toneId: tone.id, toneLabel: tone.label, text: text, qualityBonus: repDelta > 0 ? 1 : 0, createdAt: Date.now() };
    adjustMediaReputation(state, repDelta);
    if (tone.popDelta) adjustPopularity(state, tone.popDelta);
    recomputeBuzzMeter(ev, state, tone.buzzDelta);
    if (!Array.isArray(state.pressReleases)) state.pressReleases = [];
    state.pressReleases.unshift({
      id: uid('pr_drama'),
      headline: 'Communiqué officiel · ' + ev.hashtag,
      title: 'Communiqué officiel · ' + ev.hashtag,
      body: text,
      summary: 'Ton ' + tone.label + ' — AllPress',
      dateLabel: 'AllDrama',
    });
    if (state.pressReleases.length > 30) state.pressReleases.length = 30;
    pushNews(state, 'Communiqué publié (' + tone.label + ')', text, 'drama', (repDelta >= 0 ? '+' : '') + repDelta + ' rép.');
    return { ok: true, message: 'Communiqué officiel diffusé sur AllPress (' + (repDelta >= 0 ? '+' : '') + repDelta + ' rép. média).' };
  }

  /* ------------------------------------------------------------------------
   * 11. IdentityProtection — Clue verification & Impersonation decisions
   * ------------------------------------------------------------------------ */
  function verifyImpersonationClues(state, selectedClueIds) {
    var de = ensureDramaState(state);
    var ev = de && de.activeMinor;
    if (!ev || !ev.fakeAccount) return { ok: false, message: 'Aucune alerte d’usurpation active.' };
    var picks = Array.isArray(selectedClueIds) ? selectedClueIds : [];
    var realSet = {};
    (ev.fakeAccount.clueIds || []).forEach(function (id) { realSet[id] = true; });
    var score = 0;
    var onlyWeak = picks.length > 0 && picks.every(function (id) { return id === 'uncertified' || id === 'recent_account'; });
    for (var i = 0; i < picks.length; i++) {
      if (realSet[picks[i]]) score += (picks[i] === 'fake_content' ? 3 : (picks[i] === 'uncertified' || picks[i] === 'recent_account' ? 1 : 2));
    }
    if (onlyWeak) {
      return { ok: false, score: score, verdict: 'insufficient', message: 'Un compte ne peut pas être jugé frauduleux uniquement car il est récent ou non certifié. Sélectionne d’autres indices.' };
    }
    var verified = score >= 4;
    ev.verificationDone = verified;
    ev.verificationScore = score;
    return {
      ok: true,
      verified: verified,
      score: score,
      message: verified
        ? 'Usurpation confirmée par faisceau d’indices (' + score + ' pts) ! Tes démarches seront mieux fondées.'
        : 'Indices insuffisants (' + score + ' pts). Examine l’historique, le profil et le contenu frauduleux.',
    };
  }

  function resolveImpersonationAction(state, optionId, bridge) {
    var de = ensureDramaState(state);
    var ev = de && de.activeMinor;
    if (!ev || ev.status !== 'active') return { ok: false, message: 'Aucune usurpation active.' };

    // Remove pending ignore penalty when player actively acts
    function cancelIgnorePenalty() {
      de.pendingConsequences = de.pendingConsequences.filter(function (pc) {
        return !(pc && pc.kind === 'deepfake_ignored' && pc.eventId === ev.event_id);
      });
    }

    if (optionId === 'legal_action') {
      if (num(state.artist && state.artist.cash, 0) < 2000) {
        return { ok: false, message: 'Fonds insuffisants (2 000 € requis pour la procédure juridique).' };
      }
      addCashTransaction(state, -2000, 'Procédure juridique usurpation (' + ev.fakeAccount.handle + ')', bridge);
      ev.economicImpact = -2000;
      cancelIgnorePenalty();
      de.pendingConsequences.push({
        id: 'legal_' + ev.event_id,
        kind: 'legal_resolution',
        eventId: ev.event_id,
        triggerDay: num(state.artist && state.artist.dayOffset, 0) + 1, // 24h in-game
      });
      ev.player_choices.push({ phase: ev.current_phase, id: 'legal_action', label: 'Procédure juridique (2 000 €)', note: 'Résolution sous 24h' });
      return { ok: true, message: 'Procédure lancée (-2 000 €). Retrait simulé sous 24h in-game (contestation possible).' };
    }

    if (optionId === 'public_denounce') {
      cancelIgnorePenalty();
      recomputeBuzzMeter(ev, state, 14);
      adjustMediaReputation(state, ev.verificationDone ? 3 : -2);
      de.stats.fakesResolved += 1;
      archiveResolvedEvent(state, ev, ev.verificationDone ? 'reussi' : 'mitige', 'Compte signalé via les outils de modération et public prévenu avec calme.');
      de.activeMinor = null;
      return { ok: true, message: 'Public informé et signalement transmis à la modération.' };
    }

    if (optionId === 'humour_fake') {
      cancelIgnorePenalty();
      var rng = mulberry32(hashSeed(ev.seed + ':hfake'));
      var ok = rng() < 0.62;
      if (ok) {
        adjustPopularity(state, 2);
        adjustMediaReputation(state, 2);
      } else {
        adjustMediaReputation(state, -4);
      }
      de.stats.fakesResolved += 1;
      archiveResolvedEvent(state, ev, ok ? 'reussi' : 'mitige', ok ? 'Réponse humoristique réussie face au faux compte.' : 'Traitement humoristique risqué (-4 rép. média).');
      de.activeMinor = null;
      return { ok: true, message: ok ? 'Bonne réaction humoristique (+2 pop., +2 rép. média).' : 'Le ton léger divise (-4 rép. média), mais l’alerte est levée.' };
    }

    if (optionId === 'pro_pr') {
      var comm = getCommManagerProfile(state);
      if (!comm.hired) {
        return { ok: false, message: 'Recrute un Attaché de Presse / Responsable Com’ dans le Staff ou le Comité Exécutif.' };
      }
      cancelIgnorePenalty();
      adjustMediaReputation(state, 5);
      de.stats.fakesResolved += 1;
      archiveResolvedEvent(state, ev, 'reussi', 'Pris en charge par ' + comm.name + ' (' + comm.level + ') : identité vérifiée et retrait demandé (+5 rép.).');
      de.activeMinor = null;
      return { ok: true, message: comm.name + ' a géré le dossier professionnellement (+5 rép. média).' };
    }

    return { ok: false, message: 'Option invalide.' };
  }

  /* ------------------------------------------------------------------------
   * 12. Time Ticks & Offline Progression (no spam!)
   * ------------------------------------------------------------------------ */
  function tickDay(state, bridge) {
    var de = ensureDramaState(state);
    if (!de) return null;
    de.lastSimulatedAt = Date.now();
    de.lastSimulatedDay = num(state.artist && state.artist.dayOffset, 0);
    releaseExpiredSponsorSuspensions(state);
    processPendingConsequences(state, bridge);
    advanceDramaHours(state, 24, bridge);
    return { major: de.activeMajor, minor: de.activeMinor };
  }

  function tickWeek(state, bridge, opts) {
    var de = ensureDramaState(state);
    if (!de) return null;
    de.lastSimulatedAt = Date.now();
    de.lastSimulatedDay = num(state.artist && state.artist.dayOffset, 0);
    releaseExpiredSponsorSuspensions(state);
    processPendingConsequences(state, bridge);
    if (de.activeMajor) advanceDramaHours(state, 24, bridge);
    if (!de.activeMajor) {
      var bb = computeBadBuzzProbability(state);
      if (bb.eligible && Math.random() * 100 < bb.prob) {
        createBadBuzzEvent(state, { rivals: opts && opts.rivals, syncCloud: true });
      }
    }
    if (!de.activeMinor) {
      var imp = computeImpersonationProbability(state);
      if (imp.eligible && Math.random() * 100 < imp.prob) {
        createImpersonationEvent(state);
      }
    }
    return { major: de.activeMajor, minor: de.activeMinor };
  }

  function applyOfflineProgress(state, bridge) {
    var de = ensureDramaState(state);
    if (!de) return null;
    var now = Date.now();
    var elapsedMs = now - num(de.lastSimulatedAt, now);
    de.lastSimulatedAt = now;
    // Map real offline time gently: only if >= 10 min away and an active crisis exists
    if (elapsedMs < 10 * 60 * 1000) return null;
    var hoursGain = clamp(Math.floor(elapsedMs / (20 * 60 * 1000)), 1, 24);
    if (!de.activeMajor && !de.activeMinor) return null;
    var beforePhase = de.activeMajor ? de.activeMajor.current_phase : 0;
    advanceDramaHours(state, hoursGain, bridge);
    processPendingConsequences(state, bridge);
    var afterPhase = de.activeMajor ? de.activeMajor.current_phase : 4;
    if (beforePhase !== afterPhase || hoursGain >= 2) {
      de.offlineRecap = {
        hours: hoursGain,
        headline: de.activeMajor
          ? 'Pendant ton absence, la crise ' + de.activeMajor.hashtag + ' a progressé en phase ' + de.activeMajor.current_phase + '.'
          : 'Une crise médiatique s’est clôturée pendant ton absence.',
        at: now,
      };
    }
    return de.offlineRecap;
  }

  /* ------------------------------------------------------------------------
   * 13. Multiplayer Helpers (Firebase RTDB compatible)
   * ------------------------------------------------------------------------ */
  function buildPublicSummary(evt, state) {
    if (!evt || !state) return null;
    return {
      id: evt.event_id,
      playerId: String(state.playerId || ''),
      artistName: evt.artistName || (state.artist && state.artist.stageName) || 'Artiste',
      type: evt.type,
      title: evt.title,
      hashtag: evt.hashtag,
      severity: evt.severity,
      buzz_meter: evt.buzz_meter,
      phase: evt.current_phase,
      status: evt.status,
      createdAt: evt.start_ts || Date.now(),
    };
  }

  function mergeRemoteReaction(state, eventId, reaction) {
    var de = ensureDramaState(state);
    if (!de || !reaction || !reaction.id) return false;
    var ev = (de.activeMajor && de.activeMajor.event_id === eventId)
      ? de.activeMajor
      : ((de.activeMinor && de.activeMinor.event_id === eventId) ? de.activeMinor : null);
    if (!ev) return false;
    if (!Array.isArray(ev.multiplayer_reactions)) ev.multiplayer_reactions = [];
    if (ev.multiplayer_reactions.some(function (r) { return r && r.id === reaction.id; })) return false;
    ev.multiplayer_reactions.unshift(reaction);
    if (ev.multiplayer_reactions.length > 25) ev.multiplayer_reactions.length = 25;
    recomputeBuzzMeter(ev, state, 2);
    return true;
  }

  global.DramaEngine = {
    MAX_VISIBLE_POSTS: MAX_VISIBLE_POSTS,
    ensureDramaState: ensureDramaState,
    getMediaReputation: getMediaReputation,
    adjustMediaReputation: adjustMediaReputation,
    getBuzzThreshold: getBuzzThreshold,
    getCommManagerProfile: getCommManagerProfile,
    computeBadBuzzProbability: computeBadBuzzProbability,
    computeImpersonationProbability: computeImpersonationProbability,
    createBadBuzzEvent: createBadBuzzEvent,
    createImpersonationEvent: createImpersonationEvent,
    generatePostsForEvent: generatePostsForEvent,
    advanceDramaHours: advanceDramaHours,
    chooseEscalationDecision: chooseEscalationDecision,
    choosePeakDecision: choosePeakDecision,
    submitOfficialStatement: submitOfficialStatement,
    verifyImpersonationClues: verifyImpersonationClues,
    resolveImpersonationAction: resolveImpersonationAction,
    processPendingConsequences: processPendingConsequences,
    releaseExpiredSponsorSuspensions: releaseExpiredSponsorSuspensions,
    getStreamMultiplier: getStreamMultiplier,
    getTicketDemandMultiplier: getTicketDemandMultiplier,
    tickDay: tickDay,
    tickWeek: tickWeek,
    applyOfflineProgress: applyOfflineProgress,
    evaluateBadges: evaluateBadges,
    buildPublicSummary: buildPublicSummary,
    mergeRemoteReaction: mergeRemoteReaction,
    // Subsystem namespace aliases per specification
    EventManager: { createBadBuzz: createBadBuzzEvent, createImpersonation: createImpersonationEvent, advanceHours: advanceDramaHours, resolveMajor: resolveMajorEvent },
    TriggerManager: { badBuzzProb: computeBadBuzzProbability, impersonationProb: computeImpersonationProbability },
    PostGenerator: { generate: generatePostsForEvent },
    DecisionEngine: { escalation: chooseEscalationDecision, peak: choosePeakDecision, statement: submitOfficialStatement, impersonation: resolveImpersonationAction },
    ReputationEngine: { getMediaRep: getMediaReputation, adjustMediaRep: adjustMediaReputation, buzzThreshold: getBuzzThreshold },
    IdentityProtection: { verifyClues: verifyImpersonationClues, resolve: resolveImpersonationAction },
    MediaResponseManager: { generate: generateAutonomousReactions },
    SponsorImpactManager: { evaluate: evaluateSponsorImpacts, releaseExpired: releaseExpiredSponsorSuspensions },
    ConsequenceManager: { processPending: processPendingConsequences, streamMultiplier: getStreamMultiplier, ticketMultiplier: getTicketDemandMultiplier },
    DramaHistory: { archive: archiveResolvedEvent },
    DramaPersistence: { ensure: ensureDramaState },
  };
  global.StarzDramaEngine = global.DramaEngine;
})(typeof window !== 'undefined' ? window : globalThis);
