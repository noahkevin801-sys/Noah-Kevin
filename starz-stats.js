/* =========================================================================
 * ALL STARZ — Centralized Streaming, Statistics, Formatting & Migration
 * ES2019 compatible (no optional chaining, no nullish coalescing)
 * ========================================================================= */
(function (global) {
  'use strict';

  var BACKUP_KEY = 'all_starz_save_backup_stats_v1';
  var STATS_SCHEMA_VERSION = 2;

  /* Realistic industry ceilings (well below Number.MAX_SAFE_INTEGER) */
  var MAX_SONG_WEEKLY_STREAMS = 65000000;      /* 65 M / week (mega global smash peak) */
  var MAX_SONG_DAILY_STREAMS = 12000000;       /* 12 M / day */
  var MAX_SONG_MONTHLY_STREAMS = 260000000;    /* 260 M / month */
  var MAX_SONG_TOTAL_STREAMS = 15000000000;    /* 15 Md lifetime per track */
  var MAX_RIVAL_WEEKLY_STREAMS = 45000000;     /* 45 M / week for NPC chart tracks */
  var MAX_RIVAL_TOTAL_STREAMS = 8000000000;    /* 8 Md lifetime for NPC tracks */
  var MAX_PROJECT_TOTAL_STREAMS = 50000000000; /* 50 Md lifetime per album/project */
  var MAX_ARTIST_TOTAL_STREAMS = 200000000000; /* 200 Md career lifetime total */
  var MAX_REMOTE_WEEKLY_STREAMS = 65000000;
  var MAX_REMOTE_TOTAL_STREAMS = 15000000000;
  var MAX_ARTIST_FANS = 2500000000;            /* 2,5 Md */
  var MAX_WEEKS_ON_CHART = 260;                /* 5 years max credible chart run */

  /* Detection thresholds for corrupted/exploded saves */
  var CORRUPT_WEEKLY_THRESHOLD = 100000000;    /* > 100 M / week is anomalous */
  var CORRUPT_DAILY_THRESHOLD = 20000000;      /* > 20 M / day is anomalous */
  var CORRUPT_TOTAL_THRESHOLD = 25000000000;   /* > 25 Md single track is anomalous */
  var CORRUPT_ARTIST_TOTAL_THRESHOLD = 250000000000; /* > 250 Md career is anomalous */

  function isFinitePositiveOrZero(v) {
    var n = typeof v === 'number' ? v : Number(v);
    return isFinite(n) && !isNaN(n) && n >= 0;
  }

  function sanitizeNumber(value, maxCap, fallback) {
    var fb = typeof fallback === 'number' && isFinite(fallback) ? fallback : 0;
    if (value === null || value === undefined || value === '') return fb;
    var n = typeof value === 'number' ? value : Number(value);
    if (!isFinite(n) || isNaN(n)) return fb;
    if (n < 0) n = 0;
    if (typeof maxCap === 'number' && isFinite(maxCap) && n > maxCap) {
      n = maxCap;
    }
    return n;
  }

  function sanitizeInt(value, maxCap, fallback) {
    return Math.round(sanitizeNumber(value, maxCap, fallback));
  }

  function clamp(v, minVal, maxVal) {
    return Math.max(minVal, Math.min(maxVal, v));
  }

  function isCorruptedValue(value, threshold) {
    if (value === null || value === undefined) return false;
    var n = typeof value === 'number' ? value : Number(value);
    if (!isFinite(n) || isNaN(n)) return true;
    if (n < 0) return true;
    if (typeof threshold === 'number' && n > threshold) return true;
    return false;
  }

  function stripTrailingZeros(str) {
    if (str.indexOf(',') === -1) return str;
    return str.replace(/,?0+$/, '');
  }

  function formatScaled(val, suffix) {
    var rounded = Math.round(val * 100) / 100;
    var s = rounded.toFixed(2).replace('.', ',');
    return stripTrailingZeros(s) + ' ' + suffix;
  }

  /* =====================================================================
   * Universal Compact Number Formatter
   * 850             -> 850
   * 1 250           -> 1,25 K
   * 15 800          -> 15,8 K
   * 250 000         -> 250 K
   * 1 250 000       -> 1,25 M
   * 15 800 000      -> 15,8 M
   * 250 000 000     -> 250 M
   * 1 250 000 000   -> 1,25 Md
   * 15 800 000 000  -> 15,8 Md
   * 1 250 000 000 000 -> 1,25 Bn
   * Never modifies the stored value, max 2 decimals, single unit only.
   * ===================================================================== */
  function formatCompact(value) {
    if (value === null || value === undefined || value === '') return '0';
    var n = typeof value === 'number' ? value : Number(value);
    if (!isFinite(n) || isNaN(n)) return '0';
    var sign = n < 0 ? '-' : '';
    var abs = Math.abs(n);

    if (abs < 1000) {
      return sign + String(Math.round(abs));
    }

    var units = [
      { value: 1e12, suffix: 'Bn' },
      { value: 1e9,  suffix: 'Md' },
      { value: 1e6,  suffix: 'M' },
      { value: 1e3,  suffix: 'K' },
    ];

    /* Guard against absurd legacy strings overflowing even Bn cleanly */
    if (abs >= 9.99999e17) {
      return sign + '999 999 Bn';
    }

    for (var i = 0; i < units.length; i++) {
      var u = units[i];
      if (abs >= u.value) {
        var scaled = Math.round((abs / u.value) * 100) / 100;
        /* Promote e.g. 1000 K -> 1 M */
        if (scaled >= 1000 && i > 0) {
          var nextU = units[i - 1];
          return sign + formatScaled(abs / nextU.value, nextU.suffix);
        }
        return sign + formatScaled(scaled, u.suffix);
      }
    }
    return sign + String(Math.round(abs));
  }

  function formatFull(value) {
    var n = typeof value === 'number' ? value : Number(value);
    if (!isFinite(n) || isNaN(n)) return '0';
    var rounded = Math.round(n);
    var sign = rounded < 0 ? '-' : '';
    var s = String(Math.abs(rounded));
    return sign + s.replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  }

  function computeMonthlyStreams(song) {
    if (!song || !song.released) return 0;
    var hist = Array.isArray(song.streamHistory) ? song.streamHistory : [];
    var sane = [];
    for (var i = Math.max(0, hist.length - 4); i < hist.length; i++) {
      var h = Number(hist[i]);
      if (isFinite(h) && h >= 0 && h <= MAX_SONG_WEEKLY_STREAMS) {
        sane.push(Math.round(h));
      }
    }
    var sum = 0;
    if (sane.length > 0) {
      for (var j = 0; j < sane.length; j++) sum += sane[j];
    } else {
      sum = sanitizeInt(song.weeklyStreams, MAX_SONG_WEEKLY_STREAMS, 0);
    }
    return clamp(sum, 0, MAX_SONG_MONTHLY_STREAMS);
  }

  function computeWeeklyStreamCap(song, artist) {
    var q = clamp(sanitizeNumber(song && song.quality, 100, 55), 25, 99);
    var fans = sanitizeNumber(artist && artist.fans, MAX_ARTIST_FANS, 0);
    var fame = clamp(sanitizeNumber(artist && artist.fame, 100, 0), 0, 100);
    var pop = clamp(sanitizeNumber(artist && artist.popularity !== undefined ? artist.popularity : fame, 100, fame), 0, 100);
    /* Organic ceiling scales smoothly with artist stature & quality, capped at 65M/week */
    var baseCeiling = 180000 + fans * 12 + fame * 45000 + pop * 35000 + q * 3000;
    return Math.min(MAX_SONG_WEEKLY_STREAMS, Math.max(250000, Math.round(baseCeiling)));
  }

  function computeRealisticBaselineWeekly(song, artist, weeksActive) {
    var q = clamp(sanitizeNumber(song && song.quality, 100, 55), 25, 99);
    var fans = sanitizeNumber(artist && artist.fans, MAX_ARTIST_FANS, 0);
    var fame = clamp(sanitizeNumber(artist && artist.fame, 100, 0), 0, 100);
    var age = Math.max(0, Math.round(sanitizeNumber(weeksActive, 5000, 1) - sanitizeNumber(song && song.releaseWeek, 5000, 1)));
    var decay = Math.max(0.18, Math.pow(0.92, Math.min(age, 30)));
    var featBoost = song && song.featuringArtist ? 1.25 : 1.0;
    var clipBoost = song && song.hasClip ? 1.18 : 1.0;
    var raw = (350 + q * 38 + fans * 0.42 + fame * 850) * featBoost * clipBoost * decay;
    return clamp(Math.round(raw), 75, computeWeeklyStreamCap(song, artist));
  }

  /* Bounded, non-exploding weekly progression for a single released song */
  function computeNextSongWeek(song, state, curPop, playlists, randValue) {
    var artist = state && state.artist ? state.artist : {};
    var nextWeek = Math.max(1, sanitizeInt(artist.weeksActive, 5000, 1) + 1);
    var releaseWeek = Math.max(1, sanitizeInt(song.releaseWeek, nextWeek, nextWeek));
    var age = Math.max(0, nextWeek - releaseWeek);
    var currentWeekly = sanitizeInt(song.weeklyStreams, MAX_SONG_WEEKLY_STREAMS, 75);
    var cap = computeWeeklyStreamCap(song, artist);

    var outcomeBonus = 1.0;
    if (typeof song.releaseOutcome === 'string') {
      if (song.releaseOutcome.indexOf('international') !== -1) outcomeBonus = 1.04;
      else if (song.releaseOutcome.indexOf('Échec') !== -1) outcomeBonus = 0.78;
    }

    /* Realistic lifecycle curve: launch surge ends by week 2, steady tail afterwards */
    var lifecycleRate;
    if (age <= 1) lifecycleRate = 1.04;
    else if (age <= 2) lifecycleRate = 0.99;
    else if (age <= 5) lifecycleRate = 0.91;
    else if (age <= 10) lifecycleRate = 0.84;
    else if (age <= 20) lifecycleRate = 0.79;
    else lifecycleRate = 0.88; /* recurrent catalog floor decay */

    /* Soft-capped additive bonuses instead of stacked exponential products */
    var popBonus = Math.min(0.12, sanitizeNumber(curPop, 100, 0) / 800);
    var viralBonus = (sanitizeInt(song.viralBoostWeeks, 20, 0) > 0) ? 0.16 : 0;
    var tiktokBonus = Math.min(0.22, sanitizeNumber(song.tiktokVirality, 500, 0) / 360);
    var bestPlaylistBoost = 1.0;
    if (Array.isArray(playlists) && playlists.length > 0) {
      for (var i = 0; i < playlists.length; i++) {
        var b = Number(playlists[i] && playlists[i].boost);
        if (isFinite(b) && b > bestPlaylistBoost) bestPlaylistBoost = b;
      }
    }
    var playlistBonus = Math.min(0.16, Math.max(0, bestPlaylistBoost - 1.0) * 0.55);

    /* Combined modifier is strictly bounded so a track can never explode week-over-week */
    var combinedBonus = Math.min(0.36, popBonus + viralBonus + tiktokBonus + playlistBonus);
    var jitter = typeof randValue === 'number' && isFinite(randValue)
      ? clamp(randValue, 0.92, 1.08)
      : (0.94 + Math.random() * 0.12);

    var rawNext = currentWeekly * lifecycleRate * outcomeBonus * (1 + combinedBonus) * jitter;

    /* Diminishing returns as a song approaches its audience ceiling */
    if (rawNext > cap * 0.75) {
      var excess = rawNext - cap * 0.75;
      rawNext = cap * 0.75 + excess * 0.25;
    }

    /* Recurrent catalog floor so classics keep realistic residual listens */
    var catalogFloor = Math.max(75, Math.round(clamp(sanitizeNumber(song.quality, 100, 50), 30, 99) * 1.4));
    var nextWeekly = clamp(Math.round(rawNext), catalogFloor, cap);
    return Math.min(MAX_SONG_WEEKLY_STREAMS, nextWeekly);
  }

  /* Safe bounded boost helper for promos, clips, radio pitches & revivals */
  function applyBoundedWeeklyBoost(song, artist, multiplier, flatAdd) {
    var curWeekly = sanitizeInt(song.weeklyStreams, MAX_SONG_WEEKLY_STREAMS, 0);
    var cap = computeWeeklyStreamCap(song, artist);
    var safeMul = clamp(sanitizeNumber(multiplier, 3, 1), 1, 1.85);
    var safeAdd = sanitizeInt(flatAdd, cap, 0);

    var rawTarget = Math.round(Math.max(120, curWeekly) * safeMul + safeAdd);
    /* Soft ceiling near cap so repeated promos diminish instead of exploding */
    if (rawTarget > cap) {
      var over = rawTarget - cap;
      rawTarget = cap + Math.round(over * 0.05);
    }
    var boosted = clamp(rawTarget, curWeekly, MAX_SONG_WEEKLY_STREAMS);
    var extra = Math.max(0, boosted - curWeekly);
    return { boosted: boosted, extra: extra };
  }

  /* Sanitize remote multiplayer artist & song entries so nobody can poison charts */
  function sanitizeRemoteSong(rs, idx) {
    if (!rs || typeof rs !== 'object') return null;
    var weekly = sanitizeInt(rs.weeklyStreams, MAX_REMOTE_WEEKLY_STREAMS, 0);
    var total = sanitizeInt(rs.totalStreams, MAX_REMOTE_TOTAL_STREAMS, weekly);
    if (total < weekly) total = weekly;
    return {
      id: String(rs.id || ('rs_' + (idx || 0))),
      title: String(rs.title || 'Titre').slice(0, 120),
      genre: String(rs.genre || 'pop').slice(0, 32),
      explicit: !!rs.explicit,
      featuringArtist: rs.featuringArtist ? String(rs.featuringArtist).slice(0, 80) : '',
      weeklyStreams: weekly,
      totalStreams: total,
      durationSec: clamp(sanitizeInt(rs.durationSec, 1200, 192), 30, 1200),
      toneIdx: clamp(sanitizeInt(rs.toneIdx, 20, (idx || 0) % 6), 0, 12),
      coverUrl: typeof rs.coverUrl === 'string' && rs.coverUrl.length < 24000 ? rs.coverUrl : '',
      tiktokUses: sanitizeInt(rs.tiktokUses, 50000000, 0),
      releaseWeek: Math.max(1, sanitizeInt(rs.releaseWeek, 5000, 1)),
    };
  }

  function sanitizeRemoteArtist(ra) {
    if (!ra || typeof ra !== 'object' || !ra.playerId) return null;
    var songs = Array.isArray(ra.songs) ? ra.songs.map(sanitizeRemoteSong).filter(Boolean) : [];
    var sumSongs = 0;
    for (var i = 0; i < songs.length; i++) sumSongs += songs[i].totalStreams;
    var totalStreams = sanitizeInt(ra.totalStreams, MAX_ARTIST_TOTAL_STREAMS, sumSongs);
    if (totalStreams < sumSongs && sumSongs <= MAX_ARTIST_TOTAL_STREAMS) totalStreams = sumSongs;
    var fans = sanitizeInt(ra.fans, MAX_ARTIST_FANS, 0);
    var listeners = sanitizeInt(ra.monthlyListeners, MAX_ARTIST_FANS, Math.round(fans * 1.2));
    return Object.assign({}, ra, {
      playerId: String(ra.playerId),
      stageName: String(ra.stageName || 'Artiste').slice(0, 80),
      genre: String(ra.genre || 'pop').slice(0, 32),
      fans: fans,
      monthlyListeners: listeners,
      totalStreams: totalStreams,
      fame: clamp(sanitizeInt(ra.fame, 100, 0), 0, 100),
      popularity: clamp(sanitizeInt(ra.popularity !== undefined ? ra.popularity : ra.fame, 100, 0), 0, 100),
      concertsPlayed: sanitizeInt(ra.concertsPlayed, 10000, 0),
      songs: songs,
    });
  }

  /* Safe backup snapshot in localStorage (or custom callback) before repairing a save */
  function createBackupSnapshot(rawState, reason) {
    var payload = {
      reason: reason || 'stats_migration',
      createdAt: Date.now(),
      saveVersion: rawState && rawState.version ? rawState.version : 0,
      snapshot: rawState,
    };
    try {
      if (global.localStorage && typeof global.localStorage.setItem === 'function') {
        global.localStorage.setItem(BACKUP_KEY, JSON.stringify(payload));
        return BACKUP_KEY;
      }
    } catch (_) {
      /* Fallback: store a compact summary backup if storage is nearly full */
      try {
        if (global.localStorage && rawState && rawState.artist) {
          var slim = {
            reason: payload.reason,
            createdAt: payload.createdAt,
            stageName: rawState.artist.stageName,
            weeksActive: rawState.artist.weeksActive,
            fans: rawState.artist.fans,
            cash: rawState.artist.cash,
            songCount: Array.isArray(rawState.songs) ? rawState.songs.length : 0,
          };
          global.localStorage.setItem(BACKUP_KEY, JSON.stringify(slim));
          return BACKUP_KEY;
        }
      } catch (__) {}
    }
    return null;
  }

  function detectAnomalies(state) {
    var issues = [];
    if (!state || !state.artist) return issues;
    var a = state.artist;

    if (isCorruptedValue(a.totalStreams, CORRUPT_ARTIST_TOTAL_THRESHOLD)) {
      issues.push('artist.totalStreams');
    }
    if (isCorruptedValue(a.fans, MAX_ARTIST_FANS)) {
      issues.push('artist.fans');
    }
    if (isCorruptedValue(a.monthlyListeners, MAX_ARTIST_FANS)) {
      issues.push('artist.monthlyListeners');
    }

    var songs = Array.isArray(state.songs) ? state.songs : [];
    for (var i = 0; i < songs.length; i++) {
      var s = songs[i];
      if (!s) continue;
      if (isCorruptedValue(s.weeklyStreams, CORRUPT_WEEKLY_THRESHOLD)) issues.push('song.weeklyStreams:' + s.id);
      if (isCorruptedValue(s.dailyStreams, CORRUPT_DAILY_THRESHOLD)) issues.push('song.dailyStreams:' + s.id);
      if (isCorruptedValue(s.monthlyStreams, MAX_SONG_MONTHLY_STREAMS)) issues.push('song.monthlyStreams:' + s.id);
      if (isCorruptedValue(s.totalStreams, CORRUPT_TOTAL_THRESHOLD)) issues.push('song.totalStreams:' + s.id);
      if (isCorruptedValue(s.bestWeekStreams, CORRUPT_WEEKLY_THRESHOLD)) issues.push('song.bestWeekStreams:' + s.id);
      if (Array.isArray(s.streamHistory)) {
        for (var h = 0; h < s.streamHistory.length; h++) {
          if (isCorruptedValue(s.streamHistory[h], CORRUPT_WEEKLY_THRESHOLD)) {
            issues.push('song.streamHistory:' + s.id);
            break;
          }
        }
      }
    }

    var charts = Array.isArray(state.charts) ? state.charts : [];
    var seenChartIds = {};
    var maxAllowedWeeks = Math.max(80, sanitizeInt(a.weeksActive, 5000, 1) + 40);
    for (var c = 0; c < charts.length; c++) {
      var ch = charts[c];
      if (!ch) continue;
      if (ch.id && seenChartIds[ch.id]) issues.push('chart.duplicate:' + ch.id);
      if (ch.id) seenChartIds[ch.id] = true;
      if (isCorruptedValue(ch.weeklyStreams, MAX_RIVAL_WEEKLY_STREAMS)) {
        issues.push('chart.weeklyStreams:' + (ch.id || c));
      }
      if (isCorruptedValue(ch.weeksOnChart, Math.min(MAX_WEEKS_ON_CHART, maxAllowedWeeks))) {
        issues.push('chart.weeksOnChart:' + (ch.id || c));
      }
    }

    var rcat = Array.isArray(state.rivalCatalog) ? state.rivalCatalog : [];
    for (var r = 0; r < rcat.length; r++) {
      var rc = rcat[r];
      if (!rc) continue;
      if (isCorruptedValue(rc.weeklyStreams, MAX_RIVAL_WEEKLY_STREAMS) || isCorruptedValue(rc.totalStreams, MAX_RIVAL_TOTAL_STREAMS)) {
        issues.push('rivalCatalog:' + (rc.id || r));
      }
    }

    return issues;
  }

  /* Deterministic, non-random repair of any corrupted numeric stats while preserving career progress */
  function auditAndRepairState(state, opts) {
    if (!state || typeof state !== 'object' || !state.artist) return state;
    var safeOpts = opts || {};
    var certFn = (typeof safeOpts.computeCertification === 'function') ? safeOpts.computeCertification : null;
    var backupFn = (typeof safeOpts.backupFn === 'function') ? safeOpts.backupFn : createBackupSnapshot;
    var issues = detectAnomalies(state);
    var alreadyV2 = state.statsSchemaVersion === STATS_SCHEMA_VERSION;
    var backupKey = null;

    if (issues.length > 0 && !safeOpts.skipBackup) {
      backupKey = backupFn(JSON.parse(JSON.stringify(state)), 'corrupted_stats_detected:' + issues.length);
    }

    var a = state.artist;
    var weeksActive = Math.max(1, sanitizeInt(a.weeksActive, 5000, 1));
    a.fans = sanitizeInt(a.fans, MAX_ARTIST_FANS, 0);
    a.fame = clamp(sanitizeInt(a.fame, 100, 0), 0, 100);
    a.popularity = clamp(sanitizeInt(a.popularity !== undefined ? a.popularity : a.fame, 100, a.fame), 0, 100);
    a.monthlyListeners = sanitizeInt(a.monthlyListeners, MAX_ARTIST_FANS, Math.round(a.fans * 1.25));

    var songs = Array.isArray(state.songs) ? state.songs : [];
    var repairedSongsCount = 0;
    var totalFromSongs = 0;

    for (var i = 0; i < songs.length; i++) {
      var s = songs[i];
      if (!s || typeof s !== 'object') continue;
      var released = !!s.released;
      var changed = false;

      if (!released) {
        if (s.weeklyStreams !== 0) { s.weeklyStreams = 0; changed = true; }
        if (s.dailyStreams !== 0) { s.dailyStreams = 0; changed = true; }
        if (s.monthlyStreams !== 0) { s.monthlyStreams = 0; changed = true; }
        if (s.totalStreams !== 0) { s.totalStreams = 0; changed = true; }
        s.currentWeekAccum = 0;
        continue;
      }

      /* Filter streamHistory down to strictly valid entries */
      var rawHist = Array.isArray(s.streamHistory) ? s.streamHistory : [];
      var saneHist = [];
      for (var h = 0; h < rawHist.length; h++) {
        var hv = Number(rawHist[h]);
        if (isFinite(hv) && hv >= 0 && hv <= CORRUPT_WEEKLY_THRESHOLD) {
          saneHist.push(Math.round(hv));
        } else {
          changed = true;
        }
      }

      var baseline = computeRealisticBaselineWeekly(s, a, weeksActive);
      var songWeeklyCorrupt = isCorruptedValue(s.weeklyStreams, CORRUPT_WEEKLY_THRESHOLD);
      var songTotalCorrupt = isCorruptedValue(s.totalStreams, CORRUPT_TOTAL_THRESHOLD);
      var weekly;
      if (!songWeeklyCorrupt && isFinitePositiveOrZero(s.weeklyStreams)) {
        weekly = clamp(Math.round(Number(s.weeklyStreams)), 0, MAX_SONG_WEEKLY_STREAMS);
      } else if (saneHist.length > 0) {
        weekly = clamp(saneHist[saneHist.length - 1], 0, MAX_SONG_WEEKLY_STREAMS);
        changed = true;
      } else {
        weekly = baseline;
        changed = true;
      }

      var histSum = 0;
      for (var hs = 0; hs < saneHist.length; hs++) histSum += saneHist[hs];

      var total;
      if (!songTotalCorrupt && isFinitePositiveOrZero(s.totalStreams)) {
        total = clamp(Math.round(Number(s.totalStreams)), weekly, MAX_SONG_TOTAL_STREAMS);
      } else if (histSum > 0) {
        total = clamp(Math.max(histSum, weekly), weekly, MAX_SONG_TOTAL_STREAMS);
        changed = true;
      } else {
        var ageWeeks = Math.max(1, weeksActive - sanitizeInt(s.releaseWeek, weeksActive, weeksActive) + 1);
        total = clamp(Math.round(baseline * Math.min(ageWeeks, 16) * 0.72), weekly, MAX_SONG_TOTAL_STREAMS);
        changed = true;
      }

      if (saneHist.length === 0 && weekly > 0) {
        saneHist = [weekly];
      }
      s.streamHistory = saneHist.slice(-12);
      s.weeklyStreams = weekly;

      var dailyCorrupt = isCorruptedValue(s.dailyStreams, CORRUPT_DAILY_THRESHOLD);
      if (dailyCorrupt || !isFinitePositiveOrZero(s.dailyStreams) || Number(s.dailyStreams) > weekly) {
        s.dailyStreams = Math.round(weekly / 7);
        changed = true;
      } else {
        s.dailyStreams = Math.round(Number(s.dailyStreams));
      }

      s.monthlyStreams = computeMonthlyStreams(s);
      s.totalStreams = total;
      s.currentWeekAccum = clamp(sanitizeInt(s.currentWeekAccum, weekly, 0), 0, weekly);

      var bestHist = saneHist.length > 0 ? Math.max.apply(null, saneHist) : weekly;
      var bestCorrupt = isCorruptedValue(s.bestWeekStreams, CORRUPT_WEEKLY_THRESHOLD);
      s.bestWeekStreams = (!bestCorrupt && isFinitePositiveOrZero(s.bestWeekStreams))
        ? clamp(Math.max(Math.round(Number(s.bestWeekStreams)), weekly, bestHist), 0, MAX_SONG_WEEKLY_STREAMS)
        : Math.max(weekly, bestHist);

      if (s.peakChartPos !== null && s.peakChartPos !== undefined) {
        var pk = Number(s.peakChartPos);
        s.peakChartPos = (isFinite(pk) && pk >= 1 && pk <= 200) ? Math.round(pk) : null;
      }
      if (s.currentChartPos !== null && s.currentChartPos !== undefined) {
        var cp = Number(s.currentChartPos);
        s.currentChartPos = (isFinite(cp) && cp >= 1 && cp <= 200) ? Math.round(cp) : null;
      }
      if (certFn) {
        s.certification = certFn(s.totalStreams);
      }

      totalFromSongs += s.totalStreams;
      if (changed) repairedSongsCount++;
    }

    /* Rebuild artist.totalStreams strictly from valid released catalog totals */
    if (isCorruptedValue(a.totalStreams, CORRUPT_ARTIST_TOTAL_THRESHOLD) || a.totalStreams < totalFromSongs) {
      a.totalStreams = clamp(totalFromSongs, 0, MAX_ARTIST_TOTAL_STREAMS);
    } else if (songs.length > 0 && a.totalStreams > totalFromSongs * 1.25 && totalFromSongs > 0) {
      /* Eliminate historical double-counted artist totals vs song totals */
      a.totalStreams = clamp(totalFromSongs, 0, MAX_ARTIST_TOTAL_STREAMS);
    } else {
      a.totalStreams = clamp(sanitizeInt(a.totalStreams, MAX_ARTIST_TOTAL_STREAMS, totalFromSongs), 0, MAX_ARTIST_TOTAL_STREAMS);
    }

    /* Recompute projects from member songs */
    var projects = Array.isArray(state.projects) ? state.projects : [];
    for (var p = 0; p < projects.length; p++) {
      var proj = projects[p];
      if (!proj || typeof proj !== 'object') continue;
      var trackIds = Array.isArray(proj.trackIds) ? proj.trackIds : [];
      var pTotal = 0;
      var pWeekly = 0;
      var foundTracks = 0;
      for (var si = 0; si < songs.length; si++) {
        var tr = songs[si];
        if (!tr || !tr.released) continue;
        if (tr.projectId === proj.id || trackIds.indexOf(tr.id) !== -1) {
          pTotal += sanitizeInt(tr.totalStreams, MAX_SONG_TOTAL_STREAMS, 0);
          pWeekly += sanitizeInt(tr.weeklyStreams, MAX_SONG_WEEKLY_STREAMS, 0);
          foundTracks++;
        }
      }
      if (foundTracks > 0) {
        proj.totalStreams = clamp(pTotal, 0, MAX_PROJECT_TOTAL_STREAMS);
        proj.weeklyStreams = clamp(pWeekly, 0, MAX_PROJECT_TOTAL_STREAMS);
      } else {
        proj.totalStreams = clamp(sanitizeInt(proj.totalStreams, MAX_PROJECT_TOTAL_STREAMS, 0), 0, MAX_PROJECT_TOTAL_STREAMS);
        proj.weeklyStreams = clamp(sanitizeInt(proj.weeklyStreams, MAX_PROJECT_TOTAL_STREAMS, 0), 0, MAX_PROJECT_TOTAL_STREAMS);
      }
      if (certFn) proj.certification = certFn(proj.totalStreams);
    }

    /* Repair rivalCatalog */
    var rcat = Array.isArray(state.rivalCatalog) ? state.rivalCatalog : [];
    var repairedRivals = 0;
    for (var ri = 0; ri < rcat.length; ri++) {
      var rc = rcat[ri];
      if (!rc || typeof rc !== 'object') continue;
      if (isCorruptedValue(rc.weeklyStreams, MAX_RIVAL_WEEKLY_STREAMS)) {
        rc.weeklyStreams = clamp(45000 - (ri % 12) * 2800, 3500, MAX_RIVAL_WEEKLY_STREAMS);
        repairedRivals++;
      } else {
        rc.weeklyStreams = sanitizeInt(rc.weeklyStreams, MAX_RIVAL_WEEKLY_STREAMS, 4500);
      }
      if (isCorruptedValue(rc.totalStreams, MAX_RIVAL_TOTAL_STREAMS)) {
        var rAge = Math.max(1, weeksActive - sanitizeInt(rc.releaseWeek, weeksActive, weeksActive) + 1);
        rc.totalStreams = clamp(rc.weeklyStreams * Math.min(rAge, 16), rc.weeklyStreams, MAX_RIVAL_TOTAL_STREAMS);
        repairedRivals++;
      } else {
        rc.totalStreams = Math.max(rc.weeklyStreams, sanitizeInt(rc.totalStreams, MAX_RIVAL_TOTAL_STREAMS, rc.weeklyStreams));
      }
    }

    /* Repair & deduplicate charts */
    var charts = Array.isArray(state.charts) ? state.charts : [];
    var cleanCharts = [];
    var seenIds = {};
    var repairedCharts = 0;
    for (var ci = 0; ci < charts.length; ci++) {
      var ch = charts[ci];
      if (!ch || typeof ch !== 'object') continue;
      var cid = String(ch.id || ('ch_' + ci));
      if (seenIds[cid]) {
        repairedCharts++;
        continue;
      }
      seenIds[cid] = true;

      var cw = ch.weeklyStreams;
      var needsWeeklyFix = isCorruptedValue(cw, ch.isPlayer ? MAX_SONG_WEEKLY_STREAMS : MAX_RIVAL_WEEKLY_STREAMS);
      if (needsWeeklyFix) {
        /* Deterministic realistic rank-ordered rival curve (no randomness) */
        var rankHint = clamp(sanitizeInt(ch.rank, 200, ci + 1), 1, 200);
        cw = Math.max(2800, Math.round(280000 * Math.pow(0.955, rankHint - 1)));
        repairedCharts++;
      } else {
        cw = sanitizeInt(cw, ch.isPlayer ? MAX_SONG_WEEKLY_STREAMS : MAX_RIVAL_WEEKLY_STREAMS, 2800);
      }

      var rawWoc = ch.weeksOnChart;
      var maxWoc = ch.isPlayer
        ? Math.max(1, weeksActive)
        : Math.min(MAX_WEEKS_ON_CHART, Math.max(24, weeksActive + 16));
      var woc = sanitizeInt(rawWoc, maxWoc, 1);
      if (woc < 1) woc = 1;
      if (rawWoc !== woc) repairedCharts++;

      cleanCharts.push(Object.assign({}, ch, {
        id: cid,
        weeklyStreams: cw,
        weeksOnChart: woc,
      }));
    }
    state.charts = cleanCharts;

    if (!state.lastSimulatedWeek || !isFinite(Number(state.lastSimulatedWeek))) {
      state.lastSimulatedWeek = weeksActive;
    }
    if (state.lastRivalChartWeek === undefined || !isFinite(Number(state.lastRivalChartWeek))) {
      state.lastRivalChartWeek = weeksActive;
    }

    if (issues.length > 0 || !alreadyV2) {
      state._statsMigrationReport = {
        migratedAt: Date.now(),
        backupKey: backupKey,
        detectedIssues: issues.slice(0, 30),
        totalIssuesCount: issues.length,
        repairedSongsCount: repairedSongsCount,
        repairedRivals: repairedRivals,
        repairedCharts: repairedCharts,
      };
    }
    state.statsSchemaVersion = STATS_SCHEMA_VERSION;
    return state;
  }

  global.StarzStats = {
    BACKUP_KEY: BACKUP_KEY,
    STATS_SCHEMA_VERSION: STATS_SCHEMA_VERSION,
    MAX_SONG_WEEKLY_STREAMS: MAX_SONG_WEEKLY_STREAMS,
    MAX_SONG_DAILY_STREAMS: MAX_SONG_DAILY_STREAMS,
    MAX_SONG_MONTHLY_STREAMS: MAX_SONG_MONTHLY_STREAMS,
    MAX_SONG_TOTAL_STREAMS: MAX_SONG_TOTAL_STREAMS,
    MAX_RIVAL_WEEKLY_STREAMS: MAX_RIVAL_WEEKLY_STREAMS,
    MAX_RIVAL_TOTAL_STREAMS: MAX_RIVAL_TOTAL_STREAMS,
    MAX_PROJECT_TOTAL_STREAMS: MAX_PROJECT_TOTAL_STREAMS,
    MAX_ARTIST_TOTAL_STREAMS: MAX_ARTIST_TOTAL_STREAMS,
    MAX_ARTIST_FANS: MAX_ARTIST_FANS,
    MAX_WEEKS_ON_CHART: MAX_WEEKS_ON_CHART,
    CORRUPT_WEEKLY_THRESHOLD: CORRUPT_WEEKLY_THRESHOLD,
    CORRUPT_TOTAL_THRESHOLD: CORRUPT_TOTAL_THRESHOLD,
    sanitizeNumber: sanitizeNumber,
    sanitizeInt: sanitizeInt,
    isCorruptedValue: isCorruptedValue,
    formatCompact: formatCompact,
    formatFull: formatFull,
    computeMonthlyStreams: computeMonthlyStreams,
    computeWeeklyStreamCap: computeWeeklyStreamCap,
    computeRealisticBaselineWeekly: computeRealisticBaselineWeekly,
    computeNextSongWeek: computeNextSongWeek,
    applyBoundedWeeklyBoost: applyBoundedWeeklyBoost,
    sanitizeRemoteSong: sanitizeRemoteSong,
    sanitizeRemoteArtist: sanitizeRemoteArtist,
    createBackupSnapshot: createBackupSnapshot,
    detectAnomalies: detectAnomalies,
    auditAndRepairState: auditAndRepairState,
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = global.StarzStats;
  }
})(typeof window !== 'undefined' ? window : globalThis);
