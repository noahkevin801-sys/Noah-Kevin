(function (global) {
  'use strict';

  var STORAGE_KEY = 'all_starz_lang_v1';
  var STORAGE_MANUAL_KEY = 'all_starz_lang_manual_v1';
  var DEFAULT_LANG = 'en';

  var SUPPORTED_LANGUAGES = [
    { code: 'en', nativeName: 'English', englishName: 'English', bcp47: 'en-US', dir: 'ltr' },
    { code: 'fr', nativeName: 'Français', englishName: 'French', bcp47: 'fr-FR', dir: 'ltr' },
    { code: 'es', nativeName: 'Español', englishName: 'Spanish', bcp47: 'es-ES', dir: 'ltr' },
    { code: 'pt', nativeName: 'Português', englishName: 'Portuguese', bcp47: 'pt-PT', dir: 'ltr' },
    { code: 'pt-BR', nativeName: 'Português (Brasil)', englishName: 'Portuguese (Brazil)', bcp47: 'pt-BR', dir: 'ltr' },
    { code: 'de', nativeName: 'Deutsch', englishName: 'German', bcp47: 'de-DE', dir: 'ltr' },
    { code: 'it', nativeName: 'Italiano', englishName: 'Italian', bcp47: 'it-IT', dir: 'ltr' },
    { code: 'ja', nativeName: '日本語', englishName: 'Japanese', bcp47: 'ja-JP', dir: 'ltr' },
    { code: 'ko', nativeName: '한국어', englishName: 'Korean', bcp47: 'ko-KR', dir: 'ltr' },
    { code: 'zh-CN', nativeName: '简体中文', englishName: 'Chinese (Simplified)', bcp47: 'zh-CN', dir: 'ltr' }
  ];

  var INLINE_FALLBACK = {
    en: {
      meta: { code: 'en', nativeName: 'English', englishName: 'English', bcp47: 'en-US', dir: 'ltr' },
      settings: {
        langTitle: 'Language & Region',
        langSubtitle: 'Choose the interface language and regional number/date formats. Your manual choice always overrides auto-detection.',
        langActive: 'Active',
        langAutoNote: 'Detected device language: {detected}. Economic values remain unchanged.',
        langPreview: 'Regional format preview',
        langChanged: 'Language switched to {name}',
        langResetAuto: 'Use device language'
      },
      nav: { home: 'Home', studio: 'Studio', charts: 'Charts', apps: 'Apps', chat: 'Chat', settings: 'Settings' },
      apps: { catSocial: 'Social networks', catMusic: 'Music & streaming', catCareer: 'Career & money' },
      phrases: {
        'Accueil': 'Home',
        'Paramètres': 'Settings',
        'Profil & Paramètres': 'Profile & Settings',
        'Réseaux sociaux': 'Social networks',
        'Musique et streaming': 'Music & streaming',
        'Carrière et argent': 'Career & money',
        'Actif': 'Active',
        'Choisir': 'Choose'
      }
    },
    fr: {
      meta: { code: 'fr', nativeName: 'Français', englishName: 'French', bcp47: 'fr-FR', dir: 'ltr' },
      settings: {
        langTitle: 'Langue et région',
        langSubtitle: 'Choisissez la langue de l’interface et les formats régionaux. Votre choix manuel est toujours prioritaire sur la détection automatique.',
        langActive: 'Actif',
        langAutoNote: 'Langue détectée sur l’appareil : {detected}. Les valeurs économiques restent inchangées.',
        langPreview: 'Aperçu des formats régionaux',
        langChanged: 'Langue changée vers {name}',
        langResetAuto: 'Utiliser la langue de l’appareil'
      },
      nav: { home: 'Accueil', studio: 'Studio', charts: 'Charts', apps: 'Apps', chat: 'Chat', settings: 'Paramètres' },
      apps: { catSocial: 'Réseaux sociaux', catMusic: 'Musique et streaming', catCareer: 'Carrière et argent' },
      phrases: {}
    }
  };

  var dicts = {
    en: INLINE_FALLBACK.en,
    fr: INLINE_FALLBACK.fr
  };
  var loadedFromDisk = {};
  var normalizedPhraseCaches = {};
  var activeLang = DEFAULT_LANG;
  var detectedLang = DEFAULT_LANG;
  var isManualSelection = false;
  var initialized = false;
  var listeners = [];
  var pendingLoads = {};

  var hasWeakMap = typeof WeakMap === 'function';
  var origTextMap = hasWeakMap ? new WeakMap() : null;
  var lastWrittenTextMap = hasWeakMap ? new WeakMap() : null;
  var origAttrMap = hasWeakMap ? new WeakMap() : null;
  var lastWrittenAttrMap = hasWeakMap ? new WeakMap() : null;

  var SKIP_TEXT_TAGS = {
    SCRIPT: true,
    STYLE: true,
    NOSCRIPT: true,
    TEXTAREA: true,
    INPUT: true,
    OPTION: false,
    CODE: true,
    PRE: true
  };

  var SKIP_SELECTOR = [
    '[data-no-i18n="true"]',
    '[data-user-content="true"]',
    '.is-world-post',
    '.world-post-text',
    '.dm-msg-text',
    '.chat-msg-text',
    '.allgpt-msg-body',
    '.snap-chat-msg',
    '.lyrics-editor',
    '[contenteditable="true"]'
  ].join(',');

  function safeStorageGet(key) {
    try {
      return global.localStorage ? global.localStorage.getItem(key) : null;
    } catch (_) {
      return null;
    }
  }

  function safeStorageSet(key, value) {
    try {
      if (global.localStorage) global.localStorage.setItem(key, value);
    } catch (_) {}
  }

  function safeStorageRemove(key) {
    try {
      if (global.localStorage) global.localStorage.removeItem(key);
    } catch (_) {}
  }

  function getLanguageMeta(code) {
    var target = String(code || '').trim();
    for (var i = 0; i < SUPPORTED_LANGUAGES.length; i++) {
      if (SUPPORTED_LANGUAGES[i].code === target) return SUPPORTED_LANGUAGES[i];
    }
    return null;
  }

  function findSupportedCode(rawTag) {
    if (!rawTag) return null;
    var clean = String(rawTag).trim().replace(/_/g, '-');
    if (!clean) return null;
    var lower = clean.toLowerCase();

    for (var i = 0; i < SUPPORTED_LANGUAGES.length; i++) {
      if (SUPPORTED_LANGUAGES[i].code.toLowerCase() === lower) return SUPPORTED_LANGUAGES[i].code;
    }
    if (lower === 'zh' || lower.indexOf('zh-hans') === 0 || lower === 'zh-sg' || lower === 'zh-cn') {
      return 'zh-CN';
    }
    if (lower === 'pt-br') return 'pt-BR';

    var base = lower.split('-')[0];
    for (var j = 0; j < SUPPORTED_LANGUAGES.length; j++) {
      if (SUPPORTED_LANGUAGES[j].code.toLowerCase() === base) return SUPPORTED_LANGUAGES[j].code;
    }
    return null;
  }

  function detectDeviceLanguage(navOverride) {
    var nav = navOverride || (typeof navigator !== 'undefined' ? navigator : null);
    if (!nav) return DEFAULT_LANG;
    var candidates = [];
    if (Array.isArray(nav.languages) && nav.languages.length) {
      for (var i = 0; i < nav.languages.length; i++) {
        candidates.push(nav.languages[i]);
      }
    }
    if (nav.language) candidates.push(nav.language);
    if (nav.userLanguage) candidates.push(nav.userLanguage);

    for (var k = 0; k < candidates.length; k++) {
      var matched = findSupportedCode(candidates[k]);
      if (matched) return matched;
    }
    return DEFAULT_LANG;
  }

  function normalizeApostrophe(str) {
    return String(str || '').replace(/\u2019/g, "'").replace(/\u00a0/g, ' ');
  }

  function buildNormalizedPhraseCache(code, dict) {
    var cache = {};
    var phrases = dict && dict.phrases && typeof dict.phrases === 'object' ? dict.phrases : null;
    if (phrases) {
      var keys = Object.keys(phrases);
      for (var i = 0; i < keys.length; i++) {
        var k = keys[i];
        cache[k] = phrases[k];
        var nk = normalizeApostrophe(k);
        if (nk !== k && !Object.prototype.hasOwnProperty.call(cache, nk)) {
          cache[nk] = phrases[k];
        }
      }
    }
    normalizedPhraseCaches[code] = cache;
    return cache;
  }

  function registerLanguage(meta, data) {
    if (!meta || !meta.code || !data) return false;
    var existing = getLanguageMeta(meta.code);
    if (!existing) {
      SUPPORTED_LANGUAGES.push({
        code: String(meta.code),
        nativeName: String(meta.nativeName || meta.code),
        englishName: String(meta.englishName || meta.nativeName || meta.code),
        bcp47: String(meta.bcp47 || meta.code),
        dir: meta.dir === 'rtl' ? 'rtl' : 'ltr'
      });
    }
    dicts[meta.code] = data;
    loadedFromDisk[meta.code] = true;
    buildNormalizedPhraseCache(meta.code, data);
    return true;
  }

  function applyHtmlAttributes(code) {
    if (typeof document === 'undefined' || !document.documentElement) return;
    var meta = getLanguageMeta(code) || getLanguageMeta(DEFAULT_LANG);
    document.documentElement.lang = meta ? meta.bcp47 : 'en';
    document.documentElement.setAttribute('data-lang', meta ? meta.code : 'en');
    document.documentElement.dir = meta && meta.dir === 'rtl' ? 'rtl' : 'ltr';
  }

  function loadLanguage(code) {
    var validCode = getLanguageMeta(code) ? code : DEFAULT_LANG;
    if (loadedFromDisk[validCode] && dicts[validCode]) {
      return Promise.resolve(dicts[validCode]);
    }
    if (pendingLoads[validCode]) {
      return pendingLoads[validCode];
    }
    if (typeof fetch !== 'function') {
      return Promise.resolve(dicts[validCode] || dicts[DEFAULT_LANG] || {});
    }
    var url = 'localization/' + validCode + '.json';
    var p = fetch(url, { cache: 'no-cache' })
      .then(function (res) {
        if (!res || !res.ok) throw new Error('HTTP ' + (res ? res.status : 'err'));
        return res.json();
      })
      .then(function (json) {
        if (json && typeof json === 'object') {
          dicts[validCode] = json;
          loadedFromDisk[validCode] = true;
          buildNormalizedPhraseCache(validCode, json);
        }
        delete pendingLoads[validCode];
        return dicts[validCode] || dicts[DEFAULT_LANG] || {};
      })
      .catch(function () {
        delete pendingLoads[validCode];
        if (dicts[validCode]) {
          buildNormalizedPhraseCache(validCode, dicts[validCode]);
          return dicts[validCode];
        }
        return dicts[DEFAULT_LANG] || {};
      });

    pendingLoads[validCode] = p;
    return p;
  }

  function lookupDotPath(obj, dotKey) {
    if (!obj || typeof obj !== 'object' || !dotKey) return null;
    var parts = String(dotKey).split('.');
    var cur = obj;
    for (var i = 0; i < parts.length; i++) {
      if (cur && typeof cur === 'object' && Object.prototype.hasOwnProperty.call(cur, parts[i])) {
        cur = cur[parts[i]];
      } else {
        return null;
      }
    }
    return typeof cur === 'string' ? cur : null;
  }

  function interpolate(template, vars) {
    if (!vars || typeof vars !== 'object') return template;
    return String(template).replace(/\{([a-zA-Z0-9_]+)\}/g, function (match, name) {
      return Object.prototype.hasOwnProperty.call(vars, name) ? String(vars[name]) : match;
    });
  }

  function t(key, vars) {
    var activeDict = dicts[activeLang];
    var val = lookupDotPath(activeDict, key);
    if (val === null && activeLang !== DEFAULT_LANG) {
      val = lookupDotPath(dicts[DEFAULT_LANG], key);
    }
    if (val === null) return String(key || '');
    return interpolate(val, vars);
  }

  function notifyListeners() {
    var meta = getLanguageMeta(activeLang) || getLanguageMeta(DEFAULT_LANG);
    for (var i = 0; i < listeners.length; i++) {
      try {
        listeners[i](activeLang, meta);
      } catch (_) {}
    }
    if (typeof global.dispatchEvent === 'function' && typeof global.CustomEvent === 'function') {
      try {
        global.dispatchEvent(new global.CustomEvent('allstarz:lang-change', {
          detail: { code: activeLang, meta: meta, isManual: isManualSelection }
        }));
      } catch (_) {}
    }
  }

  function setLanguage(code, isManual) {
    var meta = getLanguageMeta(code);
    var target = meta ? meta.code : DEFAULT_LANG;
    var manualFlag = isManual !== false;
    activeLang = target;
    isManualSelection = manualFlag;

    safeStorageSet(STORAGE_KEY, target);
    if (manualFlag) {
      safeStorageSet(STORAGE_MANUAL_KEY, '1');
    } else {
      safeStorageRemove(STORAGE_MANUAL_KEY);
    }
    applyHtmlAttributes(target);

    var tasks = [loadLanguage(target)];
    if (target !== DEFAULT_LANG && !loadedFromDisk[DEFAULT_LANG]) {
      tasks.push(loadLanguage(DEFAULT_LANG));
    }

    return Promise.all(tasks).then(function () {
      notifyListeners();
      return target;
    });
  }

  function resetToAuto() {
    detectedLang = detectDeviceLanguage();
    return setLanguage(detectedLang, false);
  }

  function init(options) {
    var opts = options || {};
    detectedLang = detectDeviceLanguage(opts.navigator);

    var savedManual = safeStorageGet(STORAGE_MANUAL_KEY) === '1';
    var savedCode = safeStorageGet(STORAGE_KEY);
    var stateCode = opts.savedLanguage ? findSupportedCode(opts.savedLanguage) : null;

    if (savedManual && savedCode && getLanguageMeta(savedCode)) {
      activeLang = savedCode;
      isManualSelection = true;
    } else if (stateCode && getLanguageMeta(stateCode)) {
      activeLang = stateCode;
      isManualSelection = true;
    } else {
      activeLang = detectedLang;
      isManualSelection = false;
    }

    applyHtmlAttributes(activeLang);

    var tasks = [loadLanguage(DEFAULT_LANG)];
    if (activeLang !== DEFAULT_LANG) tasks.push(loadLanguage(activeLang));

    return Promise.all(tasks).then(function () {
      initialized = true;
      if (typeof global.dispatchEvent === 'function' && typeof global.CustomEvent === 'function') {
        try {
          global.dispatchEvent(new global.CustomEvent('allstarz:lang-ready', {
            detail: { code: activeLang, detected: detectedLang, isManual: isManualSelection }
          }));
        } catch (_) {}
      }
      if (typeof opts.onReady === 'function') {
        try { opts.onReady(activeLang); } catch (_) {}
      }
      return activeLang;
    });
  }

  function getActiveBcp47() {
    var meta = getLanguageMeta(activeLang) || getLanguageMeta(DEFAULT_LANG);
    return meta ? meta.bcp47 : 'en-US';
  }

  function formatCurrency(amount, opts) {
    var n = Math.round(Number(amount) || 0);
    var options = opts || {};
    try {
      return new Intl.NumberFormat(getActiveBcp47(), {
        style: 'currency',
        currency: 'EUR',
        maximumFractionDigits: typeof options.maximumFractionDigits === 'number' ? options.maximumFractionDigits : 0
      }).format(n);
    } catch (_) {
      return n + ' €';
    }
  }

  function formatNumber(num, opts) {
    var n = Number(num) || 0;
    try {
      return new Intl.NumberFormat(getActiveBcp47(), opts || { maximumFractionDigits: 0 }).format(n);
    } catch (_) {
      return String(Math.round(n));
    }
  }

  function formatCompact(num) {
    if (global.StarzStats && typeof global.StarzStats.formatCompact === 'function') {
      return global.StarzStats.formatCompact(num);
    }
    var n = Number(num);
    if (!isFinite(n) || isNaN(n)) return '0';
    var sign = n < 0 ? '-' : '';
    var abs = Math.abs(n);
    var fmt = function (val, suf) {
      var r = Math.round(val * 100) / 100;
      return sign + r.toFixed(2).replace('.', ',').replace(/,?0+$/, '') + ' ' + suf;
    };
    if (abs >= 1e12) return fmt(abs / 1e12, 'Bn');
    if (abs >= 1e9) return fmt(abs / 1e9, 'Md');
    if (abs >= 1e6) return fmt(abs / 1e6, 'M');
    if (abs >= 1e3) return fmt(abs / 1e3, 'K');
    return sign + String(Math.round(abs));
  }

  function toDateObject(dateOrMs) {
    if (dateOrMs instanceof Date) return dateOrMs;
    var parsed = new Date(dateOrMs);
    return isNaN(parsed.getTime()) ? new Date() : parsed;
  }

  function formatDate(dateOrMs, opts) {
    var d = toDateObject(dateOrMs);
    try {
      return new Intl.DateTimeFormat(getActiveBcp47(), opts || {
        day: '2-digit',
        month: 'short',
        year: 'numeric'
      }).format(d);
    } catch (_) {
      return d.toISOString().slice(0, 10);
    }
  }

  function formatTime(dateOrMs, opts) {
    var d = toDateObject(dateOrMs);
    try {
      return new Intl.DateTimeFormat(getActiveBcp47(), opts || {
        hour: '2-digit',
        minute: '2-digit'
      }).format(d);
    } catch (_) {
      return d.toISOString().slice(11, 16);
    }
  }

  function formatPercent(val, digits) {
    var n = Number(val) || 0;
    var ratio = Math.abs(n) > 1 ? n / 100 : n;
    var frac = typeof digits === 'number' ? digits : 0;
    try {
      return new Intl.NumberFormat(getActiveBcp47(), {
        style: 'percent',
        minimumFractionDigits: frac,
        maximumFractionDigits: frac
      }).format(ratio);
    } catch (_) {
      return (ratio * 100).toFixed(frac) + '%';
    }
  }

  function formatDuration(seconds) {
    var total = Math.max(0, Math.round(Number(seconds) || 0));
    var mins = Math.floor(total / 60);
    var secs = total % 60;
    var pad = secs < 10 ? '0' + secs : String(secs);
    return mins + ':' + pad;
  }

  function formatAccueilDateLines(dateOrMs) {
    var d = toDateObject(dateOrMs);
    var locale = getActiveBcp47();
    try {
      var weekday = new Intl.DateTimeFormat(locale, { weekday: 'long' }).format(d);
      var capWeek = weekday ? weekday.charAt(0).toUpperCase() + weekday.slice(1) : '';
      var monthDay = new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'long' }).format(d);
      var year = String(d.getFullYear());
      return {
        weekday: capWeek,
        line2: monthDay,
        year: year
      };
    } catch (_) {
      return { weekday: '', line2: d.toISOString().slice(0, 10), year: String(d.getFullYear()) };
    }
  }

  function translatePhrase(sourceText) {
    if (!sourceText || activeLang === 'fr') return sourceText;
    var trimmed = sourceText.trim();
    if (!trimmed) return sourceText;

    var cache = normalizedPhraseCaches[activeLang];
    if (!cache) cache = buildNormalizedPhraseCache(activeLang, dicts[activeLang]);

    var translated = null;
    if (cache && Object.prototype.hasOwnProperty.call(cache, trimmed)) {
      translated = cache[trimmed];
    } else {
      var norm = normalizeApostrophe(trimmed);
      if (cache && Object.prototype.hasOwnProperty.call(cache, norm)) {
        translated = cache[norm];
      }
    }

    if (translated === null && activeLang !== DEFAULT_LANG) {
      var enCache = normalizedPhraseCaches[DEFAULT_LANG];
      if (!enCache) enCache = buildNormalizedPhraseCache(DEFAULT_LANG, dicts[DEFAULT_LANG]);
      if (enCache && Object.prototype.hasOwnProperty.call(enCache, trimmed)) {
        translated = enCache[trimmed];
      } else {
        var normEn = normalizeApostrophe(trimmed);
        if (enCache && Object.prototype.hasOwnProperty.call(enCache, normEn)) {
          translated = enCache[normEn];
        }
      }
    }

    if (translated === null) return sourceText;
    var lead = sourceText.match(/^\s*/);
    var trail = sourceText.match(/\s*$/);
    return (lead ? lead[0] : '') + translated + (trail ? trail[0] : '');
  }

  function isElementSkipped(el) {
    if (!el || el.nodeType !== 1) return false;
    if (typeof el.closest === 'function') {
      return Boolean(el.closest(SKIP_SELECTOR));
    }
    var cur = el;
    while (cur && cur.nodeType === 1) {
      if (cur.getAttribute && (cur.getAttribute('data-no-i18n') === 'true' || cur.getAttribute('data-user-content') === 'true')) {
        return true;
      }
      cur = cur.parentNode;
    }
    return false;
  }

  function translateElementAttributes(el) {
    if (!el || el.nodeType !== 1) return;
    if (el.getAttribute && (el.getAttribute('data-no-i18n') === 'true' || el.getAttribute('data-user-content') === 'true')) {
      return;
    }
    var attrs = ['placeholder', 'title', 'aria-label'];
    for (var i = 0; i < attrs.length; i++) {
      var attr = attrs[i];
      var i18nKey = el.getAttribute('data-i18n-' + attr);
      if (i18nKey) {
        el.setAttribute(attr, t(i18nKey));
        continue;
      }
      var cur = el.getAttribute(attr);
      if (!cur) continue;
      if (hasWeakMap) {
        var storedOrig = origAttrMap.get(el);
        var storedLast = lastWrittenAttrMap.get(el);
        if (!storedOrig) { storedOrig = {}; origAttrMap.set(el, storedOrig); }
        if (!storedLast) { storedLast = {}; lastWrittenAttrMap.set(el, storedLast); }
        if (storedLast[attr] !== cur) {
          storedOrig[attr] = cur;
        }
        var next = translatePhrase(storedOrig[attr]);
        if (next !== cur) el.setAttribute(attr, next);
        storedLast[attr] = next;
      } else {
        var fallbackNext = translatePhrase(cur);
        if (fallbackNext !== cur) el.setAttribute(attr, fallbackNext);
      }
    }
  }

  var lastDomLangMap = hasWeakMap ? new WeakMap() : null;

  function applyToDom(root) {
    var container = root || (typeof document !== 'undefined' ? document.body : null);
    if (!container || typeof document === 'undefined') return;
    if (lastDomLangMap && activeLang === 'fr' && (!lastDomLangMap.has(container) || lastDomLangMap.get(container) === 'fr')) {
      lastDomLangMap.set(container, 'fr');
      return;
    }
    if (lastDomLangMap) lastDomLangMap.set(container, activeLang);

    var keyEls = container.querySelectorAll ? container.querySelectorAll('[data-i18n]') : [];
    for (var k = 0; k < keyEls.length; k++) {
      var kel = keyEls[k];
      if (isElementSkipped(kel)) continue;
      var dataKey = kel.getAttribute('data-i18n');
      if (dataKey) kel.textContent = t(dataKey);
    }

    var attrEls = container.querySelectorAll ? container.querySelectorAll('[placeholder], [title], [aria-label], [data-i18n-placeholder], [data-i18n-title], [data-i18n-aria-label]') : [];
    for (var a = 0; a < attrEls.length; a++) {
      var ael = attrEls[a];
      var parentSkipped = ael.parentNode && ael.parentNode.nodeType === 1 && isElementSkipped(ael.parentNode);
      if (parentSkipped) continue;
      translateElementAttributes(ael);
    }

    if (typeof document.createTreeWalker !== 'function') return;
    var walker = document.createTreeWalker(container, 4 /* NodeFilter.SHOW_TEXT */, null, false);
    var node;
    while ((node = walker.nextNode())) {
      var parent = node.parentNode;
      if (!parent || parent.nodeType !== 1) continue;
      if (SKIP_TEXT_TAGS[parent.tagName]) continue;
      if (parent.hasAttribute && parent.hasAttribute('data-i18n')) continue;
      if (isElementSkipped(parent)) continue;

      var curText = node.nodeValue;
      if (!curText || !curText.trim()) continue;

      if (hasWeakMap) {
        var lastVal = lastWrittenTextMap.get(node);
        if (lastVal !== curText) {
          origTextMap.set(node, curText);
        }
        var sourceText = origTextMap.get(node);
        var nextText = translatePhrase(sourceText);
        if (nextText !== curText) {
          node.nodeValue = nextText;
        }
        lastWrittenTextMap.set(node, nextText);
      } else {
        var nextSimple = translatePhrase(curText);
        if (nextSimple !== curText) {
          node.nodeValue = nextSimple;
        }
      }
    }
  }

  function onChange(cb) {
    if (typeof cb === 'function') listeners.push(cb);
    return function () {
      var idx = listeners.indexOf(cb);
      if (idx >= 0) listeners.splice(idx, 1);
    };
  }

  global.StarzI18n = {
    SUPPORTED_LANGUAGES: SUPPORTED_LANGUAGES,
    DEFAULT_LANG: DEFAULT_LANG,
    STORAGE_KEY: STORAGE_KEY,
    init: init,
    registerLanguage: registerLanguage,
    getLanguages: function () { return SUPPORTED_LANGUAGES.slice(); },
    getLanguageMeta: getLanguageMeta,
    getLang: function () { return activeLang; },
    getDetectedLang: function () { return detectedLang; },
    isManual: function () { return isManualSelection; },
    isReady: function () { return initialized; },
    detectDeviceLanguage: detectDeviceLanguage,
    loadLanguage: loadLanguage,
    setLanguage: setLanguage,
    resetToAuto: resetToAuto,
    t: t,
    translatePhrase: translatePhrase,
    applyToDom: applyToDom,
    formatCurrency: formatCurrency,
    formatNumber: formatNumber,
    formatCompact: formatCompact,
    formatDate: formatDate,
    formatTime: formatTime,
    formatPercent: formatPercent,
    formatDuration: formatDuration,
    formatAccueilDateLines: formatAccueilDateLines,
    onChange: onChange
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = global.StarzI18n;
  }
})(typeof window !== 'undefined' ? window : globalThis);
