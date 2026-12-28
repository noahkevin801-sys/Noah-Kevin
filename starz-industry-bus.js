/* ==========================================================================
 * ALL STARZ — Internal Industry Event Bus & Persistent Memory Foundation
 * Strict ES2019 (no optional chaining, no nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  var MAX_EVENTS = 250;
  var listeners = {};

  function genId(prefix) {
    return prefix + '_' + Date.now() + '_' + Math.floor(Math.random() * 100000);
  }

  function ensureIndustryMemory(state) {
    if (!state || typeof state !== 'object') return null;
    if (!state.industryMemory || typeof state.industryMemory !== 'object') {
      state.industryMemory = {};
    }
    var mem = state.industryMemory;
    if (typeof mem.schemaVersion !== 'number') mem.schemaVersion = 1;
    if (!Array.isArray(mem.events)) mem.events = [];
    if (!mem.processedKeys || typeof mem.processedKeys !== 'object') mem.processedKeys = {};
    if (!Array.isArray(mem.snapshots)) mem.snapshots = [];
    return mem;
  }

  function subscribe(type, handler) {
    if (!type || typeof handler !== 'function') return function () {};
    if (!listeners[type]) listeners[type] = [];
    listeners[type].push(handler);
    return function () {
      var arr = listeners[type];
      if (!arr) return;
      var idx = arr.indexOf(handler);
      if (idx !== -1) arr.splice(idx, 1);
    };
  }

  function emit(state, evt) {
    if (!evt || !evt.type) return null;
    var mem = ensureIndustryMemory(state);
    var dedupeKey = evt.dedupeKey ? String(evt.dedupeKey) : '';
    if (mem && dedupeKey && mem.processedKeys[dedupeKey]) {
      return null;
    }

    var artist = (state && state.artist) || {};
    var record = {
      id: genId('ievt'),
      type: String(evt.type),
      origin: String(evt.origin || 'system'),
      dayOffset: typeof artist.dayOffset === 'number' ? artist.dayOffset : 0,
      week: typeof artist.weeksActive === 'number' ? artist.weeksActive : 1,
      ts: Date.now(),
      dedupeKey: dedupeKey || null,
      data: evt.data && typeof evt.data === 'object' ? evt.data : {},
      status: 'pending',
    };

    if (mem) {
      if (dedupeKey) mem.processedKeys[dedupeKey] = record.ts;
      mem.events.unshift(record);
      if (mem.events.length > MAX_EVENTS) {
        mem.events.length = MAX_EVENTS;
      }
      // Trim oldest dedupe keys if excessively large
      var keys = Object.keys(mem.processedKeys);
      if (keys.length > 600) {
        keys.sort(function (a, b) { return (mem.processedKeys[a] || 0) - (mem.processedKeys[b] || 0); });
        for (var i = 0; i < keys.length - 450; i++) {
          delete mem.processedKeys[keys[i]];
        }
      }
    }

    var typeHandlers = listeners[record.type] || [];
    var wildHandlers = listeners['*'] || [];
    var all = typeHandlers.concat(wildHandlers);
    for (var h = 0; h < all.length; h++) {
      try {
        all[h](record, state);
      } catch (err) {
        if (typeof console !== 'undefined' && console.warn) {
          console.warn('[StarzIndustryBus] listener error for', record.type, err);
        }
      }
    }

    record.status = 'processed';
    return record;
  }

  function getEvents(state, filter) {
    var mem = ensureIndustryMemory(state);
    if (!mem) return [];
    var f = filter || {};
    return mem.events.filter(function (e) {
      if (f.type && e.type !== f.type) return false;
      if (f.origin && e.origin !== f.origin) return false;
      if (f.status && e.status !== f.status) return false;
      return true;
    }).slice(0, f.limit || 50);
  }

  global.StarzIndustryBus = {
    ensureIndustryMemory: ensureIndustryMemory,
    subscribe: subscribe,
    emit: emit,
    getEvents: getEvents,
  };
})(typeof window !== 'undefined' ? window : globalThis);
