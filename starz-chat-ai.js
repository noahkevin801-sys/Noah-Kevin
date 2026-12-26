(function (global) {
  'use strict';

  /* ==========================================================================
   * ALL STARZ — Autonomous Messaging, Memory, Persona & Relationship Engine
   * Strict ES2019 (no optional chaining / nullish coalescing)
   * ========================================================================== */

  var BASE_DATE_MS = Date.UTC(2026, 0, 1);

  var RELATIONSHIP_STAGES = {
    ACQUAINTANCE: 'Connaissance professionnelle',
    CORDIAL: 'Relation cordiale',
    FRIENDSHIP: 'Amitié',
    REGULAR_COLLAB: 'Collaboration régulière',
    DISTANT: 'Relation distante',
    TENSION: 'Tension / désaccord',
    BROKEN: 'Rupture de collaboration'
  };

  var CORE_PROFILES = {
    contact_manager: {
      id: 'contact_manager',
      name: 'Claire Delacroix',
      role: 'Manager · Conseillère Carrière',
      handle: '@claire_mgmt',
      city: 'Paris',
      archetype: 'manager',
      temperament: 'pragmatic',
      professionalism: 94,
      sociability: 72,
      ambition: 90,
      patience: 74,
      statusBase: 'Disponible',
      delayRangeMs: [750, 1800],
      gameMinutesStep: [12, 45],
      initiativeChance: 0.24,
      interests: ['contract', 'label', 'stats', 'release_timing', 'budget', 'tour', 'marketing', 'awards', 'career'],
      activities: [
        'entre deux réunions de négociation',
        'sur le bilan trimestriel de tes sorties',
        'en appel avec un bookeur tournée',
        'en train d’examiner des propositions de partenariat'
      ],
      greeting: 'Salut Carter. Envoie-moi un point quand tu veux caler la stratégie, un contrat ou le timing de ta prochaine sortie.',
      initialStage: RELATIONSHIP_STAGES.REGULAR_COLLAB,
      initialScore: 76,
      initialTrust: 82,
      initialRespect: 84,
      humor: 20,
      emojiLevel: 0
    },
    contact_gabriel: {
      id: 'contact_gabriel',
      name: 'Gabriel Vance',
      role: 'Producteur Exécutif & A&R',
      handle: '@gabrielvance',
      city: 'Toronto',
      archetype: 'producer',
      temperament: 'warm',
      professionalism: 86,
      sociability: 80,
      ambition: 84,
      patience: 82,
      statusBase: 'En studio',
      delayRangeMs: [1100, 2600],
      gameMinutesStep: [18, 95],
      initiativeChance: 0.22,
      interests: ['production', 'studio', 'feat', 'album', 'single', 'release_timing', 'lyrics', 'collab', 'personal'],
      activities: [
        'en session sur un nouveau projet à Toronto',
        'en train de trier des compositions analogiques',
        'en mix de fin de journée',
        'en écoute de maquettes avec deux ingés son'
      ],
      greeting: 'Salut Carter. Quand tu cherches une direction sonore solide ou une vraie session d’écriture, tu sais où me trouver.',
      initialStage: RELATIONSHIP_STAGES.CORDIAL,
      initialScore: 58,
      initialTrust: 64,
      initialRespect: 70,
      humor: 45,
      emojiLevel: 0
    },
    contact_kaelen: {
      id: 'contact_kaelen',
      name: 'Kaelen',
      role: 'Artiste Rap · Top 5 Global',
      handle: '@kaelen_93',
      city: 'Paris',
      archetype: 'superstar',
      temperament: 'selective',
      professionalism: 82,
      sociability: 52,
      ambition: 98,
      patience: 54,
      statusBase: 'Occupé',
      delayRangeMs: [1800, 3800],
      gameMinutesStep: [35, 210],
      initiativeChance: 0.14,
      interests: ['feat', 'single', 'album', 'release_timing', 'stats', 'awards', 'tour', 'studio'],
      activities: [
        'en cabine sur un couplet de nuit',
        'en déplacement entre deux dates',
        'en séance de sélection pour son prochain projet',
        'en répétition scène'
      ],
      greeting: 'Bien vu pour ton lancement. Je garde un œil sur ce que tu sors — envoie du concret quand tu vises un vrai morceau.',
      initialStage: RELATIONSHIP_STAGES.ACQUAINTANCE,
      initialScore: 46,
      initialTrust: 44,
      initialRespect: 58,
      humor: 18,
      emojiLevel: 0
    },
    contact_naya: {
      id: 'contact_naya',
      name: 'Naya',
      role: 'Artiste R&B & Songwriter',
      handle: '@nayamusic',
      city: 'Montréal',
      archetype: 'accessible_artist',
      temperament: 'warm',
      professionalism: 78,
      sociability: 92,
      ambition: 79,
      patience: 88,
      statusBase: 'En ligne',
      delayRangeMs: [700, 1700],
      gameMinutesStep: [6, 38],
      initiativeChance: 0.26,
      interests: ['personal', 'feat', 'clip', 'lyrics', 'album', 'single', 'studio', 'tour', 'awards'],
      activities: [
        'sur des harmonies vocales à Montréal',
        'en train d’esquisser un moodboard de clip',
        'en pause café après le studio',
        'en écriture tardive'
      ],
      greeting: 'Hey Carter ! Je suis tes sorties de près sur AllGram. Passe quand tu veux parler sons, visuels ou simplement prendre des nouvelles.',
      initialStage: RELATIONSHIP_STAGES.FRIENDSHIP,
      initialScore: 68,
      initialTrust: 74,
      initialRespect: 72,
      humor: 70,
      emojiLevel: 1
    },
    contact_milo: {
      id: 'contact_milo',
      name: 'Milo Vance',
      role: 'Producteur Électro & Sound Designer',
      handle: '@milovance',
      city: 'Berlin',
      archetype: 'producer',
      temperament: 'nocturnal',
      professionalism: 84,
      sociability: 60,
      ambition: 80,
      patience: 76,
      statusBase: 'En studio',
      delayRangeMs: [1400, 3200],
      gameMinutesStep: [25, 160],
      initiativeChance: 0.17,
      interests: ['production', 'studio', 'album', 'clip', 'feat', 'marketing'],
      activities: [
        'sur des synthés modulaires à Berlin',
        'en train de retravailler une ligne de basse',
        'en mastering nocturne',
        'en préparation d’un set live'
      ],
      greeting: 'Yo Carter. Si tu veux tester des textures plus nocturnes ou bosser un arrangement propre, laisse-moi un mot.',
      initialStage: RELATIONSHIP_STAGES.ACQUAINTANCE,
      initialScore: 48,
      initialTrust: 52,
      initialRespect: 62,
      humor: 32,
      emojiLevel: 0
    },
    contact_label_dir: {
      id: 'contact_label_dir',
      name: 'Marc-Antoine Laurent',
      role: 'Directeur A&R · Horizon Records',
      handle: '@malaurent_label',
      city: 'Paris',
      archetype: 'label_exec',
      temperament: 'direct',
      professionalism: 97,
      sociability: 48,
      ambition: 95,
      patience: 60,
      statusBase: 'Occupé',
      delayRangeMs: [1900, 4100],
      gameMinutesStep: [45, 260],
      initiativeChance: 0.13,
      interests: ['label', 'contract', 'budget', 'stats', 'release_timing', 'marketing', 'awards', 'tour'],
      activities: [
        'en comité de signature',
        'sur les projections de distribution Q3',
        'en rendez-vous avec l’équipe marketing',
        'en analyse des parts de marché streaming'
      ],
      greeting: 'Bonjour Carter. Pour toute discussion liée au développement artistique, aux budgets ou à une distribution label, je reste joignable ici.',
      initialStage: RELATIONSHIP_STAGES.ACQUAINTANCE,
      initialScore: 42,
      initialTrust: 45,
      initialRespect: 56,
      humor: 8,
      emojiLevel: 0
    },
    contact_starfeed: {
      id: 'contact_starfeed',
      name: 'Rédaction StarFeed',
      role: 'Média Musical & Interviews',
      handle: '@starfeed_fr',
      city: 'Paris',
      archetype: 'media',
      temperament: 'direct',
      professionalism: 85,
      sociability: 78,
      ambition: 74,
      patience: 68,
      statusBase: 'En ligne',
      delayRangeMs: [900, 2100],
      gameMinutesStep: [15, 65],
      initiativeChance: 0.16,
      interests: ['clip', 'single', 'album', 'awards', 'stats', 'tour', 'controversy', 'marketing'],
      activities: [
        'en bouclage du numéro hebdo',
        'en montage d’une interview artiste',
        'sur les tendances charts du matin',
        'à la recherche d’une exclu de sortie'
      ],
      greeting: 'Salut Carter ! Préviens la rédaction dès qu’il y a une sortie, un clip ou une annonce d’envergure à couvrir.',
      initialStage: RELATIONSHIP_STAGES.ACQUAINTANCE,
      initialScore: 50,
      initialTrust: 48,
      initialRespect: 60,
      humor: 25,
      emojiLevel: 0
    },
    contact_fanclub: {
      id: 'contact_fanclub',
      name: 'Club Premiers Fans',
      role: 'Communauté Officielle',
      handle: '@fans_officiel',
      city: 'Lyon',
      archetype: 'fan_community',
      temperament: 'enthusiastic',
      professionalism: 45,
      sociability: 98,
      ambition: 40,
      patience: 94,
      statusBase: 'En ligne',
      delayRangeMs: [600, 1400],
      gameMinutesStep: [4, 22],
      initiativeChance: 0.15,
      interests: ['tour', 'single', 'album', 'clip', 'personal', 'awards'],
      activities: [
        'en train de préparer un post de soutien',
        'à débattre de ton meilleur morceau',
        'à guetter les prochaines dates de concert',
        'en écoute groupée de ta discographie'
      ],
      greeting: 'Salut Carter ! On suit chaque étape de ton parcours ici. Dis-nous vite quand tu prépares une nouveauté ou une date.',
      initialStage: RELATIONSHIP_STAGES.CORDIAL,
      initialScore: 80,
      initialTrust: 82,
      initialRespect: 86,
      humor: 65,
      emojiLevel: 1
    }
  };

  function hashStr(str) {
    var h = 2166136261;
    var s = String(str || '');
    for (var i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return Math.abs(h >>> 0);
  }

  function clamp(v, lo, hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  function normalizeText(str) {
    return String(str || '')
      .toLowerCase()
      .replace(/[\u2018\u2019`]/g, "'")
      .replace(/\s+/g, ' ')
      .trim();
  }

  function stripAccents(str) {
    var s = String(str || '');
    try {
      return s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
    } catch (_) {
      return s;
    }
  }

  function pickNonRepeating(candidates, mem, seedNum) {
    var list = Array.isArray(candidates) ? candidates.filter(Boolean) : [];
    if (list.length === 0) return '';
    var recent = mem && Array.isArray(mem.lastReplies) ? mem.lastReplies : [];
    var fresh = [];
    for (var i = 0; i < list.length; i++) {
      var sig = normalizeText(list[i]).slice(0, 72);
      var openSig = normalizeText(list[i]).split(' ').slice(0, 4).join(' ');
      var used = false;
      for (var r = 0; r < recent.length; r++) {
        if (recent[r] === sig || recent[r] === ('OP:' + openSig)) {
          used = true;
          break;
        }
      }
      if (!used) fresh.push(list[i]);
    }
    var pool = fresh.length > 0 ? fresh : list;
    var idx = Math.abs(seedNum) % pool.length;
    return pool[idx];
  }

  function recordReplySignature(mem, text) {
    if (!mem || !text) return;
    if (!Array.isArray(mem.lastReplies)) mem.lastReplies = [];
    var sig = normalizeText(text).slice(0, 72);
    var openSig = 'OP:' + normalizeText(text).split(' ').slice(0, 4).join(' ');
    mem.lastReplies.push(sig);
    mem.lastReplies.push(openSig);
    if (mem.lastReplies.length > 24) mem.lastReplies = mem.lastReplies.slice(-24);
  }

  function formatNumberCompact(num) {
    if (global.StarzStats && typeof global.StarzStats.formatCompact === 'function') {
      return global.StarzStats.formatCompact(num);
    }
    if (global.StarzI18n && typeof global.StarzI18n.formatCompact === 'function') {
      return global.StarzI18n.formatCompact(num);
    }
    var n = Number(num);
    if (!isFinite(n) || isNaN(n)) return '0';
    var abs = Math.abs(n);
    var sign = n < 0 ? '-' : '';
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

  function getLocaleTag() {
    if (global.StarzI18n && typeof global.StarzI18n.getLanguageMeta === 'function') {
      var m = global.StarzI18n.getLanguageMeta(global.StarzI18n.getLang());
      if (m && m.bcp47) return m.bcp47;
    }
    return 'fr-FR';
  }

  function formatGameDateTime(dayOffset, hour, minute) {
    var d = new Date(BASE_DATE_MS + (Number(dayOffset) || 0) * 86400000);
    var hh = clamp(Math.floor(Number(hour) || 14), 0, 23);
    var mm = clamp(Math.floor(Number(minute) || 0), 0, 59);
    var hhStr = hh < 10 ? '0' + hh : String(hh);
    var mmStr = mm < 10 ? '0' + mm : String(mm);
    try {
      var datePart = new Intl.DateTimeFormat(getLocaleTag(), { day: 'numeric', month: 'short' }).format(d);
      return datePart + ' · ' + hhStr + ':' + mmStr;
    } catch (_) {
      return 'J' + (Number(dayOffset) || 0) + ' · ' + hhStr + ':' + mmStr;
    }
  }

  function inferArchetypeFromContact(contact) {
    var roleLow = normalizeText((contact && contact.role) || '');
    var nameLow = normalizeText((contact && contact.name) || '');
    if (roleLow.indexOf('manager') >= 0 || roleLow.indexOf('conseill') >= 0 || roleLow.indexOf('agent') >= 0) return 'manager';
    if (roleLow.indexOf('label') >= 0 || roleLow.indexOf('directeur') >= 0 || roleLow.indexOf('a&r') >= 0) return 'label_exec';
    if (roleLow.indexOf('producteur') >= 0 || roleLow.indexOf('beatmaker') >= 0 || roleLow.indexOf('studio') >= 0 || roleLow.indexOf('mix') >= 0) return 'producer';
    if (roleLow.indexOf('média') >= 0 || roleLow.indexOf('media') >= 0 || roleLow.indexOf('journal') >= 0 || roleLow.indexOf('radio') >= 0 || nameLow.indexOf('starfeed') >= 0) return 'media';
    if (roleLow.indexOf('communauté') >= 0 || roleLow.indexOf('fan') >= 0) return 'fan_community';
    if (roleLow.indexOf('top ') >= 0 || roleLow.indexOf('star') >= 0 || roleLow.indexOf('global') >= 0) return 'superstar';
    if (roleLow.indexOf('artiste') >= 0 || roleLow.indexOf('rap') >= 0 || roleLow.indexOf('pop') >= 0 || roleLow.indexOf('r&b') >= 0 || roleLow.indexOf('chanteu') >= 0) return 'accessible_artist';
    return 'creator';
  }

  function getCharacterProfile(contactOrId, state) {
    var id = typeof contactOrId === 'string' ? contactOrId : (contactOrId && contactOrId.id ? contactOrId.id : 'unknown');
    if (CORE_PROFILES[id]) {
      return CORE_PROFILES[id];
    }
    var contact = typeof contactOrId === 'object' && contactOrId ? contactOrId : { id: id, name: id };
    var seed = hashStr(id + '|' + ((state && state.playerId) || ''));
    var archetype = inferArchetypeFromContact(contact);
    var temps = ['warm', 'direct', 'perfectionist', 'pragmatic', 'nocturnal', 'playful', 'selective'];
    var temperament = temps[seed % temps.length];
    var city = contact.city || ['Paris', 'Lyon', 'Montréal', 'Bruxelles', 'Londres', 'Toronto', 'Berlin', 'Marseille'][seed % 8];

    var delayBase = archetype === 'superstar' ? [1800, 3900]
      : archetype === 'label_exec' ? [1700, 3600]
      : archetype === 'producer' ? [1100, 2600]
      : archetype === 'manager' ? [800, 1900]
      : [650, 1650];

    var acts = {
      producer: ['en mix dans son home-studio à ' + city, 'en train de bosser des percussions', 'sur une session d’arrangements'],
      manager: ['en rendez-vous partenaire à ' + city, 'sur le suivi de planning artiste', 'en appel de négociation'],
      label_exec: ['en comité éditorial à ' + city, 'sur les budgets de sortie', 'en réunion distribution'],
      superstar: ['en répétition à ' + city, 'en cabine voix', 'en déplacement promo'],
      media: ['en bouclage d’article à ' + city, 'en interview vidéo', 'sur le fil d’actualité charts'],
      fan_community: ['à suivre tes sorties depuis ' + city, 'en écoute de ta discographie', 'à préparer un post de soutien'],
      accessible_artist: ['en session écriture à ' + city, 'en train de répéter un refrain', 'en pause après le studio'],
      creator: ['en tournage à ' + city, 'en préparation de contenu', 'en veille sur les tendances']
    };

    var interestsByArch = {
      producer: ['production', 'studio', 'feat', 'single', 'album', 'release_timing'],
      manager: ['contract', 'label', 'stats', 'budget', 'tour', 'marketing', 'awards'],
      label_exec: ['label', 'contract', 'budget', 'stats', 'release_timing', 'marketing'],
      superstar: ['feat', 'single', 'album', 'stats', 'awards', 'tour'],
      media: ['clip', 'single', 'album', 'awards', 'stats', 'tour', 'controversy'],
      fan_community: ['tour', 'single', 'album', 'clip', 'personal'],
      accessible_artist: ['personal', 'feat', 'studio', 'lyrics', 'clip', 'tour'],
      creator: ['personal', 'clip', 'marketing', 'single', 'tour']
    };

    return {
      id: id,
      name: contact.name || 'Contact',
      role: contact.role || 'Membre de l’industrie',
      handle: contact.handle || '',
      city: city,
      archetype: archetype,
      temperament: temperament,
      professionalism: 45 + (seed % 50),
      sociability: 40 + ((seed >> 3) % 55),
      ambition: 42 + ((seed >> 5) % 55),
      patience: 42 + ((seed >> 7) % 50),
      statusBase: (seed % 4 === 0) ? 'En studio' : ((seed % 4 === 1) ? 'Occupé' : 'En ligne'),
      delayRangeMs: delayBase,
      gameMinutesStep: [8 + (seed % 15), 35 + (seed % 120)],
      initiativeChance: archetype === 'producer' || archetype === 'manager' ? 0.14 : 0.08,
      interests: interestsByArch[archetype] || interestsByArch.creator,
      activities: acts[archetype] || acts.creator,
      greeting: contact.greeting || ('Salut, ravi de te lire ici.'),
      initialStage: (archetype === 'manager' || archetype === 'producer' || archetype === 'label_exec') ? RELATIONSHIP_STAGES.ACQUAINTANCE : RELATIONSHIP_STAGES.CORDIAL,
      initialScore: 28 + (seed % 32),
      initialTrust: 32 + (seed % 30),
      initialRespect: 38 + (seed % 28),
      humor: 15 + ((seed >> 2) % 65),
      emojiLevel: archetype === 'label_exec' ? 0 : (seed % 3 === 0 ? 1 : 0)
    };
  }

  function ensureChatMemoryRoot(state) {
    if (!state || typeof state !== 'object') return {};
    if (!state.chatMemory || typeof state.chatMemory !== 'object') {
      state.chatMemory = {};
    }
    return state.chatMemory;
  }

  function computeRelationshipStage(rel) {
    if (!rel) return RELATIONSHIP_STAGES.ACQUAINTANCE;
    var score = Number(rel.score) || 0;
    var friction = Number(rel.friction) || 0;
    var collabs = Number(rel.collabsCount) || 0;
    if (friction >= 70 || score <= 12) return RELATIONSHIP_STAGES.BROKEN;
    if (friction >= 18 || ((rel.declinedDeals || 0) >= 3 && score < 40)) return RELATIONSHIP_STAGES.TENSION;
    if (collabs >= 2 && score >= 62 && friction < 22) return RELATIONSHIP_STAGES.REGULAR_COLLAB;
    if (score >= 76 && (rel.trust || 0) >= 68 && friction < 18) return RELATIONSHIP_STAGES.FRIENDSHIP;
    if (score >= 52 && friction < 25) return RELATIONSHIP_STAGES.CORDIAL;
    if (score < 32) return RELATIONSHIP_STAGES.DISTANT;
    return RELATIONSHIP_STAGES.ACQUAINTANCE;
  }

  function ensureCharacterMemory(state, contactOrId) {
    var root = ensureChatMemoryRoot(state);
    var id = typeof contactOrId === 'string' ? contactOrId : (contactOrId && contactOrId.id ? contactOrId.id : '');
    if (!id) return null;
    var profile = getCharacterProfile(contactOrId, state);
    var curDay = (state && state.artist && typeof state.artist.dayOffset === 'number') ? state.artist.dayOffset : 0;

    if (!root[id] || typeof root[id] !== 'object') {
      root[id] = {
        contactId: id,
        profileVersion: 2,
        archetype: profile.archetype,
        temperament: profile.temperament,
        city: profile.city,
        currentActivity: profile.activities[0] || '',
        firstInteractionDay: curDay,
        lastInteractionDay: -1,
        lastInteractionHour: 11,
        lastInteractionMinute: 20,
        lastInteractionTs: 0,
        totalPlayerMsgs: 0,
        totalContactMsgs: 0,
        topics: [],
        openThreads: [],
        proposals: [],
        appointments: [],
        disagreements: [],
        promises: [],
        playerFacts: {
          mentionedSongs: [],
          mentionedProjects: [],
          goals: []
        },
        lastReplies: [],
        lastEventReactedKeys: [],
        conversationState: 'fresh',
        lastInitiativeDay: curDay,
        pendingReply: null,
        relationship: {
          score: profile.initialScore,
          stage: profile.initialStage,
          trust: profile.initialTrust,
          respect: profile.initialRespect,
          friction: 0,
          collabsCount: profile.initialStage === RELATIONSHIP_STAGES.REGULAR_COLLAB ? 2 : 0,
          promisesKept: 0,
          promisesBroken: 0,
          acceptedDeals: 0,
          declinedDeals: 0,
          flirtOpen: false,
          history: []
        }
      };
    }

    var mem = root[id];
    if (!Array.isArray(mem.topics)) mem.topics = [];
    if (!Array.isArray(mem.openThreads)) mem.openThreads = [];
    if (!Array.isArray(mem.proposals)) mem.proposals = [];
    if (!Array.isArray(mem.appointments)) mem.appointments = [];
    if (!Array.isArray(mem.disagreements)) mem.disagreements = [];
    if (!Array.isArray(mem.promises)) mem.promises = [];
    if (!mem.playerFacts || typeof mem.playerFacts !== 'object') {
      mem.playerFacts = { mentionedSongs: [], mentionedProjects: [], goals: [] };
    }
    if (!Array.isArray(mem.playerFacts.mentionedSongs)) mem.playerFacts.mentionedSongs = [];
    if (!Array.isArray(mem.playerFacts.mentionedProjects)) mem.playerFacts.mentionedProjects = [];
    if (!Array.isArray(mem.lastReplies)) mem.lastReplies = [];
    if (!Array.isArray(mem.lastEventReactedKeys)) mem.lastEventReactedKeys = [];
    if (!mem.relationship || typeof mem.relationship !== 'object') {
      mem.relationship = {
        score: profile.initialScore,
        stage: profile.initialStage,
        trust: profile.initialTrust,
        respect: profile.initialRespect,
        friction: 0,
        collabsCount: 0,
        promisesKept: 0,
        promisesBroken: 0,
        acceptedDeals: 0,
        declinedDeals: 0,
        flirtOpen: false,
        history: []
      };
    }
    if (!Array.isArray(mem.relationship.history)) mem.relationship.history = [];

    // Rotate activity naturally per day
    var actIdx = Math.abs(hashStr(id) + curDay) % profile.activities.length;
    mem.currentActivity = profile.activities[actIdx] || profile.activities[0];

    // Sync social relations table when present
    if (state && state.social && state.social.dmMeta && state.social.dmMeta.relations) {
      var prevRel = state.social.dmMeta.relations[id];
      if (prevRel && typeof prevRel.affinity === 'number' && mem.totalPlayerMsgs === 0 && !mem._syncedSocial) {
        mem.relationship.score = clamp(Math.round((mem.relationship.score + prevRel.affinity) / 2), 0, 100);
        mem.relationship.flirtOpen = Boolean(prevRel.flirtOpen);
        mem._syncedSocial = true;
      }
      mem.relationship.stage = computeRelationshipStage(mem.relationship);
      state.social.dmMeta.relations[id] = {
        tier: mem.relationship.stage,
        affinity: Math.round(mem.relationship.score),
        flirtOpen: Boolean(mem.relationship.flirtOpen)
      };
    } else {
      mem.relationship.stage = computeRelationshipStage(mem.relationship);
    }

    return mem;
  }

  function shiftRelationship(state, mem, deltaScore, deltaTrust, deltaRespect, deltaFriction, reason) {
    if (!mem || !mem.relationship) return;
    var rel = mem.relationship;
    rel.score = clamp((rel.score || 0) + (deltaScore || 0), 0, 100);
    rel.trust = clamp((rel.trust || 0) + (deltaTrust || 0), 0, 100);
    rel.respect = clamp((rel.respect || 0) + (deltaRespect || 0), 0, 100);
    rel.friction = clamp((rel.friction || 0) + (deltaFriction || 0), 0, 100);
    rel.stage = computeRelationshipStage(rel);
    if (reason) {
      rel.history.push({
        day: (state && state.artist && state.artist.dayOffset) || 0,
        reason: reason,
        stage: rel.stage,
        score: rel.score
      });
      if (rel.history.length > 12) rel.history = rel.history.slice(-12);
    }
    if (state && state.social && state.social.dmMeta && state.social.dmMeta.relations) {
      state.social.dmMeta.relations[mem.contactId] = {
        tier: rel.stage,
        affinity: Math.round(rel.score),
        flirtOpen: Boolean(rel.flirtOpen)
      };
    }
  }

  function recordTopic(mem, topic, summary, day) {
    if (!mem || !topic) return;
    var found = null;
    for (var i = 0; i < mem.topics.length; i++) {
      if (mem.topics[i].topic === topic) { found = mem.topics[i]; break; }
    }
    if (found) {
      found.count = (found.count || 1) + 1;
      found.lastDay = day;
      if (summary) found.summary = summary;
    } else {
      mem.topics.push({ topic: topic, lastDay: day, count: 1, summary: summary || topic, status: 'active' });
      if (mem.topics.length > 16) mem.topics = mem.topics.slice(-16);
    }
  }

  function getLastTopic(mem) {
    if (!mem || !mem.topics || mem.topics.length === 0) return null;
    var best = mem.topics[0];
    for (var i = 1; i < mem.topics.length; i++) {
      if ((mem.topics[i].lastDay || 0) >= (best.lastDay || 0)) best = mem.topics[i];
    }
    return best;
  }

  function getOpenProposal(mem) {
    if (!mem || !Array.isArray(mem.proposals)) return null;
    for (var i = mem.proposals.length - 1; i >= 0; i--) {
      var p = mem.proposals[i];
      if (p && (p.status === 'pending' || p.status === 'thinking' || p.status === 'negotiating')) {
        return p;
      }
    }
    return null;
  }

  function getOpenThread(mem) {
    if (!mem || !Array.isArray(mem.openThreads)) return null;
    for (var i = mem.openThreads.length - 1; i >= 0; i--) {
      if (mem.openThreads[i] && !mem.openThreads[i].resolved) return mem.openThreads[i];
    }
    return null;
  }

  function extractRealCareerContext(state) {
    var a = (state && state.artist) || {};
    var songs = (state && Array.isArray(state.songs)) ? state.songs : [];
    var releasedSongs = songs.filter(function (s) { return s && s.released; });
    var drafts = songs.filter(function (s) { return s && !s.released; });
    var projects = (state && Array.isArray(state.projects)) ? state.projects : [];
    var activeTour = (state && state.activeTour) ? state.activeTour : null;
    var topSong = null;
    for (var i = 0; i < releasedSongs.length; i++) {
      if (!topSong || (releasedSongs[i].totalStreams || 0) > (topSong.totalStreams || 0)) {
        topSong = releasedSongs[i];
      }
    }
    var latestSong = releasedSongs.length > 0 ? releasedSongs[0] : null;
    var latestProject = projects.length > 0 ? projects[projects.length - 1] : null;
    var labelId = a.labelId || 'indie';
    var hasLabel = labelId !== 'indie' && labelId !== 'independent';
    var certsCount = 0;
    for (var c = 0; c < releasedSongs.length; c++) {
      if (releasedSongs[c].certification && releasedSongs[c].certification !== 'none') certsCount++;
    }
    var fullStageName = a.stageName || 'Carter';
    return {
      playerName: String(fullStageName).trim().split(/\s+/)[0] || fullStageName,
      fullPlayerName: fullStageName,
      dayOffset: Number(a.dayOffset) || 0,
      weeksActive: Number(a.weeksActive) || 1,
      fans: Number(a.fans) || 0,
      monthlyListeners: Number(a.monthlyListeners) || 0,
      fame: Number(a.fame) || 0,
      popularity: Number(a.popularity) || 0,
      energy: Number(a.energy) || 0,
      cash: Number(a.cash) || 0,
      concertsPlayed: Number(a.concertsPlayed) || 0,
      hasLabel: hasLabel,
      labelName: hasLabel ? (a.labelName || labelId) : 'Indépendant',
      releasedCount: releasedSongs.length,
      draftCount: drafts.length,
      projectCount: projects.length,
      topSong: topSong,
      latestSong: latestSong,
      latestDraft: drafts.length > 0 ? drafts[0] : null,
      latestProject: latestProject,
      activeTour: activeTour,
      certsCount: certsCount,
      releasedSongs: releasedSongs,
      drafts: drafts,
      projects: projects
    };
  }

  function analyzeMessage(text, ctx, mem) {
    var raw = String(text || '').trim();
    var low = stripAccents(normalizeText(raw));

    var matchedSong = null;
    var allSongs = (ctx.releasedSongs || []).concat(ctx.drafts || []);
    for (var i = 0; i < allSongs.length; i++) {
      var st = stripAccents(normalizeText(allSongs[i].title));
      if (st && st.length >= 3 && low.indexOf(st) >= 0) {
        matchedSong = allSongs[i];
        break;
      }
    }

    var matchedProject = null;
    for (var p = 0; p < (ctx.projects || []).length; p++) {
      var pt = stripAccents(normalizeText(ctx.projects[p].title));
      if (pt && pt.length >= 3 && low.indexOf(pt) >= 0) {
        matchedProject = ctx.projects[p];
        break;
      }
    }

    var scores = [];
    function check(intent, re, weight) {
      if (re.test(low)) scores.push({ intent: intent, weight: weight });
    }

    check('farewell', /\b(a plus|a bientot|bonne nuit|bonne soiree|je te laisse|on se reparle|ciao|bye|plus tard)\b/, 12);
    check('decline_proposal', /\b(pas interesse|je refuse|pas pour moi|je passe|non merci|laisse tomber|pas chaud|pas possible pour)\b/, 14);
    check('defer_thinking', /\b(je vais reflechir|laisse-moi reflechir|je te dis|je reviens vers toi|je reflechis|j'y pense|on verra|pas encore decide)\b/, 14);
    check('accept_proposal', /\b(j'accepte|on valide|banco|marche conclu|ok pour moi|ca me va|je suis chaud|partant|avec plaisir|deal|go pour)\b/, 13);
    check('counter_negotiate', /\b(termes|conditions|pourcentage|split|budget|prix|tarif|negoci|contre-offre|combien|repartir|partage)\b/, 12);
    check('propose_release_timing', /\b(sortir|lancer|publier)\b.*\b(semaine prochaine|demain|ce soir|bientot|vendredi|maintenant|date)\b/, 13);
    check('propose_session', /\b(session|studio|enregistr|cabine|passe au studio|se voir au studio|calons une date|rendez-vous)\b/, 12);
    check('propose_feat', /\b(feat|featuring|collab|collaboration|morceau ensemble|titre ensemble|poser dessus|invite)\b/, 12);
    check('ask_production', /\b(prod|production|beat|instrumental|compo|composition|mix|master|arrangement|synthe|instru)\b/, 11);
    check('talk_clip_visual', /\b(clip|video|tournage|visuel|pochette|cover|realisateur|alltub|esth)\b/, 10);
    check('talk_lyrics', /\b(parole|texte|ecrire|ecriture|refrain|couplet|punchline|theme)\b/, 10);
    check('talk_album_project', /\b(album|ep|mixtape|deluxe|prochain projet|mon projet|tracklist)\b/, 10);
    check('ask_contract_label', /\b(label|contrat|signature|signer|distrib|distribution|avance|maison de disque|edition)\b/, 11);
    check('ask_stats_charts', /\b(stream|chart|chiffre|stat|bilan|classement|ecoute|fan|auditeur|perf|resultat)\b/, 11);
    check('talk_tour_concert', /\b(tournee|concert|scene|show|date|ville|allticket|billet|festival|live)\b/, 11);
    check('talk_marketing_promo', /\b(promo|marketing|campagne|alltok|allgram|allx|radio|sponsor|partenariat|marque|buzz|visibilite)\b/, 10);
    check('talk_awards_event', /\b(prix|award|allawards|ceremonie|nomination|trophee|disque d'or|platine|certif|forbes)\b/, 10);
    check('ask_advice', /\b(conseil|avis|tu en penses|que faire|strategie|recommand|opinion|honnête|honnetement)\b/, 9);
    check('disagree_pushback', /\b(pas d'accord|faux|n'importe quoi|exagere|abuse|tu te trompes|pas convaincu|bof|complique)\b/, 11);
    check('express_apology', /\b(desole|pardon|excuse|mauvais moment|j'ai zappe|j'avais oublie|retard)\b/, 10);
    check('express_thanks', /\b(merci|sympa|cool|genial|top|ador|force|respect|chapeau)\b/, 8);
    check('flirt_warm', /\b(diner|verre|sortir ensemble|mignon|magnifique|jolie|beau|belle|flirt|complice|cafe)\b/, 9);
    check('checkin_howareyou', /\b(ca va|comment tu vas|quoi de neuf|la forme|tu deviens quoi|tu fais quoi)\b/, 8);
    check('greeting', /\b(salut|bonjour|bonsoir|coucou|hey|yo|hello|wesh)\b/, 6);

    scores.sort(function (a, b) { return b.weight - a.weight; });
    var primary = scores.length > 0 ? scores[0].intent : 'general';

    // Disambiguate when greeting is paired with a real question/topic
    if (primary === 'greeting' && scores.length > 1) {
      primary = scores[1].intent;
    }

    var isQuestion = raw.indexOf('?') >= 0 || /^(tu |vous |est-ce |pourquoi |comment |quand |combien |quel |quelle |on |peut-on )/i.test(low);
    var tone = 'neutral';
    if (/\b(merci|genial|top|super|adore|hate|parfait|bravo|respect|incroyable|content)\b/.test(low)) tone = 'warm';
    if (/\b(nul|merde|abuse|chiant|agace|faux|arrete|degage|fout|inutile)\b/.test(low)) tone = 'hostile';
    if (/\b(stp|s'il te plait|desole|excuse|pardon)\b/.test(low)) tone = 'polite';

    return {
      raw: raw,
      low: low,
      primaryIntent: primary,
      allIntents: scores.map(function (s) { return s.intent; }),
      isQuestion: isQuestion,
      tone: tone,
      matchedSong: matchedSong,
      matchedProject: matchedProject,
      mentionsTimingSoon: /\b(demain|semaine prochaine|ce soir|vendredi|maintenant)\b/.test(low),
      length: raw.length
    };
  }

  function advanceClock(mem, profile, seedNum) {
    var curDay = mem.lastInteractionDay >= 0 ? mem.lastInteractionDay : 0;
    var hh = typeof mem.lastInteractionHour === 'number' ? mem.lastInteractionHour : 11;
    var mm = typeof mem.lastInteractionMinute === 'number' ? mem.lastInteractionMinute : 20;
    var minStep = profile.gameMinutesStep ? profile.gameMinutesStep[0] : 10;
    var maxStep = profile.gameMinutesStep ? profile.gameMinutesStep[1] : 45;
    var step = minStep + (Math.abs(seedNum) % Math.max(1, maxStep - minStep));
    mm += step;
    while (mm >= 60) { mm -= 60; hh += 1; }
    if (hh >= 23) { hh = 9 + (Math.abs(seedNum) % 4); }
    return { day: curDay, hour: hh, minute: mm };
  }

  function computeReplyDelayMs(profile, mem, ctx, nowTs) {
    var lo = (profile.delayRangeMs && profile.delayRangeMs[0]) || 800;
    var hi = (profile.delayRangeMs && profile.delayRangeMs[1]) || 2200;
    var seed = hashStr(profile.id + '|' + Math.floor((nowTs || Date.now()) / 1000) + '|' + (mem.totalPlayerMsgs || 0));
    var base = lo + (seed % Math.max(100, hi - lo));
    if (mem.relationship && mem.relationship.stage === RELATIONSHIP_STAGES.FRIENDSHIP) {
      base = Math.round(base * 0.78);
    } else if (mem.relationship && (mem.relationship.stage === RELATIONSHIP_STAGES.DISTANT || mem.relationship.stage === RELATIONSHIP_STAGES.TENSION)) {
      base = Math.round(base * 1.45);
    }
    return clamp(base, 550, 4800);
  }

  function getCharacterStatus(state, contactOrId) {
    var profile = getCharacterProfile(contactOrId, state);
    var mem = ensureCharacterMemory(state, contactOrId);
    if (mem && mem.pendingReply) {
      var remaining = (mem.pendingReply.triggerAtTs || 0) - Date.now();
      if (remaining > 2200) return profile.statusBase || 'Occupé';
      return 'En train d’écrire…';
    }
    return profile.statusBase || 'Disponible';
  }

  function buildContinuationPrefix(mem, profile, ctx, daysGap, seed) {
    if (mem.totalPlayerMsgs <= 1) return '';
    if (daysGap >= 5) {
      var lastTopic = getLastTopic(mem);
      var openProp = getOpenProposal(mem);
      if (openProp && openProp.status === 'thinking') {
        return pickNonRepeating([
          'Ça fait quelques jours ! Tu as pu avancer ta réflexion sur ' + openProp.title + ' ? ',
          'Content de te relire après ces ' + daysGap + ' jours. D’ailleurs, on en est où pour ' + openProp.title + ' ? ',
          'Tiens, salut ' + ctx.playerName + ' ! J’ai justement repensé à ' + openProp.title + ' cette semaine. '
        ], mem, seed);
      }
      if (lastTopic && lastTopic.summary) {
        return pickNonRepeating([
          'Ça faisait un moment ! Depuis qu’on avait parlé de ' + lastTopic.summary + ', comment ça avance de ton côté ? ',
          'Salut ' + ctx.playerName + ', ça fait un bail. Tu travailles toujours sur ce qu’on avait évoqué (' + lastTopic.summary + ') ? ',
          'Re-salut ! Je suis ' + mem.currentActivity + '. J’ai repensé à notre dernier échange sur ' + lastTopic.summary + '. '
        ], mem, seed);
      }
      if (profile.archetype === 'label_exec') {
        return 'Bonjour ' + ctx.playerName + ', ravi de reprendre le fil après ces quelques jours. ';
      }
      return pickNonRepeating([
        'Ça faisait un moment ! ',
        'Content de te relire après ces quelques jours. '
      ], mem, seed);
    }
    return '';
  }

  function buildContextualReply(state, contact, playerMessage, opts) {
    var ctx = extractRealCareerContext(state);
    var profile = getCharacterProfile(contact, state);
    var mem = ensureCharacterMemory(state, contact);
    var nowTs = (opts && opts.ts) || Date.now();
    var daysGap = mem.lastInteractionDay >= 0 ? Math.max(0, ctx.dayOffset - mem.lastInteractionDay) : 0;

    var analysis = analyzeMessage(playerMessage, ctx, mem);
    var seed = hashStr(profile.id + '|' + playerMessage + '|' + ctx.dayOffset + '|' + (mem.totalPlayerMsgs || 0));

    // Update memory with player's message
    mem.totalPlayerMsgs = (mem.totalPlayerMsgs || 0) + 1;
    mem.lastInteractionDay = ctx.dayOffset;
    mem.lastInteractionTs = nowTs;
    mem.conversationState = 'active';

    if (analysis.matchedSong && mem.playerFacts.mentionedSongs.indexOf(analysis.matchedSong.title) < 0) {
      mem.playerFacts.mentionedSongs.push(analysis.matchedSong.title);
      if (mem.playerFacts.mentionedSongs.length > 10) mem.playerFacts.mentionedSongs = mem.playerFacts.mentionedSongs.slice(-10);
    }
    if (analysis.matchedProject && mem.playerFacts.mentionedProjects.indexOf(analysis.matchedProject.title) < 0) {
      mem.playerFacts.mentionedProjects.push(analysis.matchedProject.title);
      if (mem.playerFacts.mentionedProjects.length > 8) mem.playerFacts.mentionedProjects = mem.playerFacts.mentionedProjects.slice(-8);
    }

    // Relationship reaction to tone
    if (analysis.tone === 'hostile') {
      shiftRelationship(state, mem, -12, -10, -8, 20, 'Échange tendu');
      mem.disagreements.push({ topic: analysis.primaryIntent, day: ctx.dayOffset, note: analysis.raw.slice(0, 60), resolved: false });
      if (mem.disagreements.length > 6) mem.disagreements = mem.disagreements.slice(-6);
    } else if (analysis.tone === 'warm' || analysis.tone === 'polite') {
      shiftRelationship(state, mem, 4, 3, 2, -4, 'Échange constructif');
    } else {
      shiftRelationship(state, mem, 2, 1, 1, -1, '');
    }

    var rel = mem.relationship;
    var openProp = getOpenProposal(mem);
    var openThread = getOpenThread(mem);
    var prefix = buildContinuationPrefix(mem, profile, ctx, daysGap, seed);
    var songRef = analysis.matchedSong ? analysis.matchedSong : (ctx.topSong || ctx.latestSong);
    var songName = songRef ? songRef.title : null;
    var reply = '';
    var nextMeta = { intent: analysis.primaryIntent, topic: analysis.primaryIntent };

    // Handle broken or hostile relationship sharply and authentically
    if (rel.stage === RELATIONSHIP_STAGES.BROKEN && analysis.primaryIntent !== 'express_apology') {
      reply = pickNonRepeating([
        ctx.playerName + ', vu comment nos derniers échanges se sont passés, je préfère qu’on en reste là pour l’instant. On en reparlera quand les choses seront posées.',
        'Je vais être franc avec toi : je n’ai plus envie d’avancer sur des projets ensemble dans ce climat. Reviens quand tu voudras repartir sur des bases claires.',
        'Actuellement ce n’est pas la peine qu’on insiste. Je garde mes distances.'
      ], mem, seed);
      mem.conversationState = 'closed';
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    if (analysis.tone === 'hostile') {
      if (profile.archetype === 'label_exec' || profile.archetype === 'manager') {
        reply = pickNonRepeating([
          'On peut ne pas être d’accord sur la direction, ' + ctx.playerName + ', mais garde un ton professionnel si tu veux qu’on continue à travailler sérieusement.',
          'Je comprends la frustration, mais ce n’est pas comme ça qu’on règle un blocage. Reviens avec des arguments concrets et on en discute posément.'
        ], mem, seed);
      } else {
        reply = pickNonRepeating([
          'Doucement ' + ctx.playerName + '… Si tu veux qu’on bosse ou qu’on discute, parle-moi autrement. Là ça donne pas envie.',
          'Franchement, je ne comprends pas pourquoi tu montes dans les tours. On reprend quand tu seras redescendu.'
        ], mem, seed);
      }
      mem.conversationState = 'cooling';
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    if (analysis.primaryIntent === 'express_apology') {
      shiftRelationship(state, mem, 8, 6, 4, -18, 'Excuses acceptées');
      if (mem.disagreements.length > 0) mem.disagreements[mem.disagreements.length - 1].resolved = true;
      reply = pickNonRepeating([
        'C’est noté, ' + ctx.playerName + '. J’apprécie que tu le dises franchement. On repart sur de bonnes bases — tu avais un point précis à régler ?',
        'Pas de souci, ça arrive quand les semaines sont chargées. On passe à autre chose : où est-ce que tu en es dans tes projets ?'
      ], mem, seed);
      mem.conversationState = 'active';
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    if (analysis.primaryIntent === 'farewell') {
      reply = pickNonRepeating([
        'Ça marche, bonne fin de journée ' + ctx.playerName + '. On reprend dès que tu as du neuf.',
        'Compris, je retourne ' + mem.currentActivity + '. À bientôt.',
        'Parfait, je file aussi de mon côté. Garde le cap sur ta semaine.'
      ], mem, seed);
      mem.conversationState = 'paused';
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    // Handle active proposals reactions
    if (openProp && analysis.primaryIntent === 'accept_proposal') {
      openProp.status = 'accepted';
      rel.acceptedDeals = (rel.acceptedDeals || 0) + 1;
      if (openProp.kind === 'feat' || openProp.kind === 'session' || openProp.kind === 'collab') {
        rel.collabsCount = (rel.collabsCount || 0) + 1;
      }
      shiftRelationship(state, mem, 10, 8, 8, -10, 'Proposition acceptée : ' + openProp.title);
      mem.appointments.push({
        id: 'appt_' + nowTs,
        label: openProp.title,
        dayOffset: ctx.dayOffset + 3,
        hour: profile.archetype === 'producer' ? 20 : 15,
        status: 'scheduled'
      });
      reply = pickNonRepeating([
        'Parfait ! Je bloque « ' + openProp.title + ' » dans mon agenda pour dans 3 jours. Prépare tes idées d’ici là, on va faire quelque chose de propre.',
        'Top, c’est validé pour « ' + openProp.title + ' ». Je t’envoie les détails pratiques avant notre session prévue dans 3 jours.',
        'Bonne décision. On lance officiellement « ' + openProp.title + ' » cette semaine — tu préfères démarrer sur une base rythmique ou vocale ?'
      ], mem, seed);
      recordTopic(mem, openProp.kind, openProp.title + ' (validé)', ctx.dayOffset);
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    if (openProp && analysis.primaryIntent === 'decline_proposal') {
      openProp.status = 'declined';
      rel.declinedDeals = (rel.declinedDeals || 0) + 1;
      shiftRelationship(state, mem, -4, -2, -2, profile.archetype === 'superstar' ? 12 : 4, 'Proposition refusée : ' + openProp.title);
      reply = pickNonRepeating([
        'Je respecte ton choix. On met « ' + openProp.title + ' » de côté pour l’instant — dis-moi si ta direction évolue.',
        'Très bien, pas de problème. C’est mieux de refuser que de forcer une collab qui ne colle pas à ton timing.',
        profile.archetype === 'label_exec'
          ? 'Noté. Je clos le dossier « ' + openProp.title + ' » de mon côté. N’hésite pas à revenir si les chiffres évoluent.'
          : 'Dommage, je pensais vraiment que « ' + openProp.title + ' » collait à ton univers. On verra une prochaine fois.'
      ], mem, seed);
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    if (openProp && analysis.primaryIntent === 'defer_thinking') {
      openProp.status = 'thinking';
      openProp.followUpDay = ctx.dayOffset + 3 + (seed % 3);
      reply = pickNonRepeating([
        'Prends le temps qu’il faut sur « ' + openProp.title + ' ». Je reviendrai vers toi d’ici quelques jours pour voir où tu en es.',
        'Pas de pression, réfléchis bien au timing. Je te relancerai dans la semaine si je n’ai pas de nouvelles.',
        'Sage réaction. Valide seulement si tu le sens vraiment — je note de refaire le point bientôt.'
      ], mem, seed);
      recordReplySignature(mem, reply);
      return { text: reply, meta: nextMeta, analysis: analysis };
    }

    // Intent-driven responses deeply differentiated by archetype + real stats + memory
    var intent = analysis.primaryIntent;

    if (intent === 'propose_release_timing') {
      recordTopic(mem, 'release_timing', 'calendrier de sortie', ctx.dayOffset);
      var qualityLow = songRef && (songRef.quality || 0) < 68;
      if (profile.archetype === 'manager' || profile.archetype === 'label_exec' || profile.archetype === 'producer') {
        if (qualityLow || (ctx.latestDraft && (ctx.latestDraft.quality || 0) < 68)) {
          reply = prefix + pickNonRepeating([
            'Honnêtement, je doute que ce soit le bon moment. Mieux vaut retravailler le mix et préparer un minimum de promo avant de lancer la sortie.',
            'Je freinerais un peu là-dessus. Si on sort trop vite sans montée de hype, le titre risque de passer sous les radars. On se donne une semaine de plus ?',
            'À ta place, j’attendrais. Un lancement bâclé coûte plus cher en image qu’un léger report.'
          ], mem, seed);
        } else {
          reply = prefix + pickNonRepeating([
            'Le timing est jouable si la promo démarre dès 48h avant. Tu veux miser sur AllTok en priorité ou un pitch AllRadio ?',
            'La semaine prochaine ça tient la route vu ta dynamique actuelle (' + formatNumberCompact(ctx.fans) + ' fans). Vérifie juste que ton niveau d’énergie suit pour assurer la sortie.'
          ], mem, seed);
        }
      } else {
        reply = prefix + pickNonRepeating([
          'Franchement si le morceau te fait vibrer maintenant, lance-le… mais garde quand même un extrait prêt pour AllGram sinon les gens le loupent.',
          'La semaine prochaine ? Fais gaffe si les grosses sorties tombent le même vendredi, sinon fonce !'
        ], mem, seed);
      }
    } else if (intent === 'propose_feat') {
      recordTopic(mem, 'feat', 'collaboration / featuring', ctx.dayOffset);
      if (profile.archetype === 'manager') {
        reply = ctx.fans < 2000
          ? prefix + 'Un featuring maintenant peut t’ouvrir des portes, mais avec ' + formatNumberCompact(ctx.fans) + ' fans, vise d’abord un artiste accessible ou un producteur affûté qui partage ton univers. Tu as un nom précis en tête ?'
          : prefix + 'Avec ' + formatNumberCompact(ctx.fans) + ' fans et ' + formatNumberCompact(ctx.monthlyListeners) + ' auditeurs/mois, tu as du levier pour un feat crédible. Quel budget et quel partage de droits es-tu prêt à poser ?';
      } else if (profile.archetype === 'superstar') {
        if (ctx.fans < 12000 && rel.score < 60) {
          reply = prefix + pickNonRepeating([
            'Je sélectionne pas mal mes feats en ce moment — mon agenda est chargé. Continue d’empiler des sorties solides et envoie-moi un extrait vraiment hors normes quand tu en as un.',
            'Honnêtement je reçois beaucoup de demandes chaque semaine. Si le son est fort et que le timing colle après ma tournée, on en reparle.'
          ], mem, seed);
        } else {
          mem.proposals.push({ id: 'prop_' + nowTs, kind: 'feat', title: 'Featuring avec ' + profile.name, status: 'pending', createdDay: ctx.dayOffset, followUpDay: ctx.dayOffset + 4, source: 'player' });
          reply = prefix + 'Je respecte la régularité que tu tiens' + (songName ? ' depuis « ' + songName + ' »' : '') + '. Envoie une base avec de l’espace pour un couplet — si je sens le morceau, on cale une prise.';
        }
      } else if (profile.archetype === 'producer') {
        mem.proposals.push({ id: 'prop_' + nowTs, kind: 'collab', title: 'Morceau commun avec ' + profile.name, status: 'pending', createdDay: ctx.dayOffset, followUpDay: ctx.dayOffset + 3, source: 'player' });
        reply = prefix + pickNonRepeating([
          'Je viens justement de bosser sur deux compositions qui pourraient coller à ta voix. Tu préfères une vibe plutôt nocturne ou plus rythmée ?',
          'Ça me parle carrément. J’ai une prod presque prête' + (songName ? ' dans la continuité de « ' + songName + ' »' : '') + ' — tu veux qu’on fasse une session pour poser la structure ?'
        ], mem, seed);
      } else if (profile.archetype === 'accessible_artist') {
        mem.proposals.push({ id: 'prop_' + nowTs, kind: 'feat', title: 'Duo avec ' + profile.name, status: 'pending', createdDay: ctx.dayOffset, followUpDay: ctx.dayOffset + 3, source: 'player' });
        reply = prefix + pickNonRepeating([
          'J’adore l’idée ! J’ai une mélodie de refrain que je gardais pour un duo. Tu veux qu’on la teste ensemble cette semaine ?',
          'Complètement partante' + (songName ? ' — surtout vu l’énergie que tu as mise sur « ' + songName + ' »' : '') + '. Quel thème tu veux qu’on raconte dessus ?'
        ], mem, seed);
      } else if (profile.archetype === 'label_exec') {
        reply = prefix + 'Les collaborations sont un bon levier de visibilité, mais je veux voir la cohérence catalogue et la répartition des royalties avant validation. Tu vises qui exactement ?';
      } else {
        reply = prefix + 'Si tu as un feat sérieux qui se confirme, garde-nous l’exclu sur ' + profile.name + ' — ça fait toujours un bon sujet de lancement.';
      }
    } else if (intent === 'propose_session' || intent === 'ask_production') {
      recordTopic(mem, 'studio', 'session studio / production', ctx.dayOffset);
      if (profile.archetype === 'producer') {
        mem.proposals.push({ id: 'prop_' + nowTs, kind: 'session', title: 'Session studio avec ' + profile.name, status: 'pending', createdDay: ctx.dayOffset, followUpDay: ctx.dayOffset + 3, source: 'player' });
        reply = prefix + pickNonRepeating([
          'Je suis justement ' + mem.currentActivity + '. On peut ouvrir une session ensemble d’ici 2-3 jours — tu arrives avec un texte déjà posé ou on compose de zéro ?',
          'Niveau prod, j’ai envie de pousser quelque chose de plus texturé pour toi. On se bloque une soirée studio ou tu veux d’abord écouter deux maquettes ?'
        ], mem, seed);
      } else if (profile.archetype === 'manager') {
        reply = prefix + 'Une bonne session studio coûte cher si elle n’est pas préparée. Arrive avec au moins deux refrains prêts pour rentabiliser les heures et protéger ton budget.';
      } else if (profile.archetype === 'accessible_artist') {
        reply = prefix + 'Carrément ! Je préfère les sessions tardives où on laisse la voix venir naturellement. Dis-moi quel jour t’arrange le mieux.';
      } else {
        reply = prefix + 'De mon côté je passe souvent en cabine tard le soir. Si tu prépares une vraie maquette, envoie-la avant qu’on bloque un créneau.';
      }
    } else if (intent === 'ask_contract_label' || intent === 'counter_negotiate') {
      recordTopic(mem, 'contract', 'contrats & négociations', ctx.dayOffset);
      if (profile.archetype === 'label_exec') {
        if (ctx.monthlyListeners < 2000) {
          reply = prefix + 'Je suis transparent : à ' + formatNumberCompact(ctx.monthlyListeners) + ' auditeurs/mois, un gros deal serait prématuré pour toi comme pour nous. Montre une constance sur deux ou trois sorties et on ouvre un vrai dossier.';
        } else {
          mem.proposals.push({ id: 'prop_' + nowTs, kind: 'contract', title: 'Discussion contrat distribution ' + profile.name, status: 'negotiating', createdDay: ctx.dayOffset, followUpDay: ctx.dayOffset + 4, source: 'contact' });
          reply = prefix + 'Avec ' + formatNumberCompact(ctx.monthlyListeners) + ' auditeurs mensuels, tu entres dans nos radars. On peut envisager un contrat de distribution souple avec avance mesurée — quels sont tes objectifs prioritaires : indépendance des masters ou puissance marketing ?';
        }
      } else if (profile.archetype === 'manager') {
        reply = prefix + pickNonRepeating([
          'Ne signe jamais un pourcentage sans regarder la durée, la récupération des avances et qui garde les masters. Si tu as une offre concrète, transfère-la sur AllDeals qu’on épluche chaque ligne.',
          'Sur la négociation, ta vraie force c’est la rétention d’audience (' + formatNumberCompact(ctx.fans) + ' fans). Tant que tu n’es pas pressé par la trésorerie, garde la main sur tes droits.'
        ], mem, seed);
      } else {
        reply = prefix + 'Côté contrats, je ne suis pas le meilleur conseiller juridique — fais toujours relire les termes à Claire avant de signer quoi que ce soit.';
      }
    } else if (intent === 'ask_stats_charts') {
      recordTopic(mem, 'stats', 'streams & classements', ctx.dayOffset);
      if (ctx.releasedCount === 0) {
        reply = prefix + 'Tu n’as encore aucun titre sorti dans le catalogue. Concentre-toi sur ton premier single au Studio avant de regarder les charts.';
      } else if (profile.archetype === 'manager' || profile.archetype === 'label_exec') {
        reply = prefix + 'Regardons les chiffres réels : « ' + ctx.topSong.title + ' » cumule ' + formatNumberCompact(ctx.topSong.totalStreams) + ' streams. Tu es à ' + formatNumberCompact(ctx.monthlyListeners) + ' auditeurs/mois pour ' + formatNumberCompact(ctx.fans) + ' fans fidèles. ' + (ctx.certsCount > 0 ? 'Tes ' + ctx.certsCount + ' certification(s) pèsent déjà lourd en négociation.' : 'Prochain cap crédible : viser les 25k streams sur un titre pour le Bronze.');
      } else if (profile.archetype === 'media') {
        reply = prefix + 'On suit la courbe de « ' + ctx.topSong.title + ' » (' + formatNumberCompact(ctx.topSong.totalStreams) + ' écoutes). Si le morceau accélère encore cette semaine, on peut caler un sujet dans le point charts.';
      } else {
        reply = prefix + 'Franchement « ' + ctx.topSong.title + ' » tourne bien (' + formatNumberCompact(ctx.topSong.totalStreams) + ' écoutes). Ce n’est pas que les chiffres qui comptent, c’est que les gens s’en souviennent encore dans six mois.';
      }
    } else if (intent === 'talk_tour_concert') {
      recordTopic(mem, 'tour', 'concerts & tournée', ctx.dayOffset);
      if (ctx.activeTour) {
        reply = prefix + 'Tu es déjà en pleine dynamique sur « ' + (ctx.activeTour.name || 'ta tournée') + ' » ! ' + (profile.archetype === 'fan_community' ? 'On surveille chaque date sur All Ticket, garde une grosse énergie pour le rappel.' : 'Surveille bien ta récupération vocale entre deux villes — un show réussi bâtit des fans beaucoup plus fidèles que la promo payante.');
      } else if (ctx.concertsPlayed > 0) {
        reply = prefix + 'Tu as déjà ' + ctx.concertsPlayed + ' concert(s) au compteur. ' + (profile.archetype === 'manager' ? 'On pourrait structurer une petite série de dates rentables dès que ta trésorerie le permet.' : 'La scène change complètement le lien avec le public. Tu penses remonter quand sur scène ?');
      } else {
        reply = prefix + (profile.archetype === 'fan_community' ? 'On attend ta toute première date avec impatience ! Préviens-nous dès que la billetterie All Ticket ouvre.' : 'Tu n’as pas encore fait ta première date. Une petite salle intimiste remplie à bloc vaut mieux qu’une grande salle à moitié vide.');
      }
    } else if (intent === 'talk_album_project') {
      recordTopic(mem, 'album', 'projet EP / Album', ctx.dayOffset);
      if (ctx.latestProject) {
        reply = prefix + 'Ton projet « ' + ctx.latestProject.title + ' » existe déjà — la vraie question maintenant c’est la cohérence de la suite. Tu veux capitaliser dessus avec un visuel ou basculer vers un nouvel arc ?';
      } else if (profile.archetype === 'producer') {
        reply = prefix + 'Si tu construis ton premier vrai projet (EP ou album), vise d’abord une identité claire sur 5 à 7 titres soudés plutôt que de remplir avec du moyen. Je peux t’aider à verrouiller la couleur sonore.';
      } else {
        reply = prefix + 'Préparer un projet long demande du souffle. Assure-toi d’avoir au moins un single porteur bien identifié avant d’annoncer la tracklist.';
      }
    } else if (intent === 'talk_clip_visual') {
      recordTopic(mem, 'clip', 'clip & direction visuelle', ctx.dayOffset);
      reply = prefix + pickNonRepeating([
        profile.archetype === 'media'
          ? 'Un clip marquant sur AllTub nous donne tout de suite de la matière à relayer. Prévois un extrait court de 15 secondes pour accompagner la sortie.'
          : 'L’image prolonge la musique. Même avec un budget simple, une lumière forte et une idée claire restent plus mémorables qu’un gros décor sans âme.'
      ], mem, seed);
    } else if (intent === 'talk_lyrics') {
      recordTopic(mem, 'lyrics', 'écriture & textes', ctx.dayOffset);
      reply = prefix + pickNonRepeating([
        'Les gens reviennent pour un refrain qui accroche, mais ils restent fidèles pour une phrase honnête qu’ils n’ont entendue nulle part ailleurs.',
        'Pars d’une vraie situation ou d’une émotion précise — dès que tu essaies d’écrire « comme ce qui marche », ça s’entend tout de suite.'
      ], mem, seed);
    } else if (intent === 'talk_marketing_promo') {
      recordTopic(mem, 'marketing', 'promotion & image', ctx.dayOffset);
      reply = prefix + pickNonRepeating([
        profile.archetype === 'label_exec' || profile.archetype === 'manager'
          ? 'La promo amplifie ce qui fonctionne déjà : ne dépense jamais tout ton budget d’un coup le jour 1. Teste les formats courts sur AllTok, puis pousse ce qui retient vraiment l’attention.'
          : 'Poste les coulisses plutôt que juste « lien dans la bio ». Les gens veulent suivre le chemin, pas seulement la pub.'
      ], mem, seed);
    } else if (intent === 'talk_awards_event') {
      recordTopic(mem, 'awards', 'récompenses & cérémonies', ctx.dayOffset);
      reply = prefix + (ctx.certsCount > 0
        ? 'Tu as déjà ' + ctx.certsCount + ' certification(s) à ton actif. Continue sur cette régularité et les nominations AllAwards deviendront naturelles.'
        : 'Les trophées récompensent rarement un seul coup d’éclat : construis une année solide et l’industrie finit par te regarder.');
    } else if (intent === 'ask_advice') {
      recordTopic(mem, 'advice', 'conseil carrière', ctx.dayOffset);
      var adviceByArch = {
        manager: 'Ma règle simple : surveille ton énergie, évite les sorties rapprochées qui se cannibalisent et réinvestis dans la qualité studio avant la promo.',
        producer: 'Protège ton identité sonore. Si tu changes de style à chaque sortie pour suivre la tendance, les auditeurs ne sauront plus pourquoi ils te suivent.',
        superstar: 'Ne cherche pas l’approbation de tout le monde. Rends chaque apparition rare et soignée — c’est ça qui crée de l’attente.',
        label_exec: 'Regarde ce que font tes auditeurs après la première écoute : la fidélité compte dix fois plus que le pic d’un jour.',
        accessible_artist: 'Prends du recul quand tu satures. Mes meilleurs morceaux sont toujours nés quand j’ai arrêté de forcer.',
        media: 'Donne à ton public une histoire à suivre : un changement de look, un fil rouge entre deux clips, une vraie prise de parole.',
        fan_community: 'Reste toi-même et parle-nous simplement ! C’est ce qui donne envie de soutenir un artiste sur la durée.'
      };
      reply = prefix + (adviceByArch[profile.archetype] || adviceByArch.producer);
    } else if (intent === 'flirt_warm') {
      if (profile.archetype === 'label_exec' || profile.archetype === 'manager') {
        shiftRelationship(state, mem, -2, -2, 0, 5, 'Limite pro rappelée');
        reply = prefix + 'Je préfère qu’on reste sur un cadre strictement professionnel, ' + ctx.playerName + '. C’est plus sain pour ta carrière comme pour notre collaboration.';
      } else if (rel.score < 42) {
        reply = prefix + 'Haha, c’est direct ' + ctx.playerName + ' ! On apprend déjà à mieux se connaître avant d’improviser des sorties.';
      } else {
        rel.flirtOpen = true;
        shiftRelationship(state, mem, 6, 4, 2, -2, 'Complicité');
        reply = prefix + pickNonRepeating([
          'J’avoue que la pause ferait du bien après les journées studio… Tu penses à quel endroit tranquille ?',
          'Tu sais trouver le bon moment pour proposer ça. Quand ta semaine se calme, on se voit volontiers.'
        ], mem, seed);
      }
    } else if (intent === 'checkin_howareyou') {
      recordTopic(mem, 'personal', 'nouvelles personnelles', ctx.dayOffset);
      reply = prefix + pickNonRepeating([
        'Plutôt bien merci, je suis ' + mem.currentActivity + ' en ce moment. Et toi ' + ctx.playerName + ', ça avance comme tu veux' + (songName ? ' depuis « ' + songName + ' »' : '') + ' ?',
        'Ça roule à ' + profile.city + ', semaine dense mais bonne énergie. Tu bosses sur quoi cette semaine ?',
        'Franchement pas mal, même si ' + mem.currentActivity + ' me prend du temps. Raconte un peu ce qui se passe de ton côté.'
      ], mem, seed);
    } else if (intent === 'express_thanks') {
      reply = prefix + pickNonRepeating([
        'C’est sincère ' + ctx.playerName + '. Quand le travail est bien fait, il faut savoir le dire.',
        'Normal entre gens qui respectent la musique. On garde cet élan pour la suite.',
        'De rien — tu as fait le plus dur sur le terrain.'
      ], mem, seed);
    } else if (intent === 'greeting') {
      if (daysGap >= 5 || mem.totalPlayerMsgs <= 1) {
        reply = prefix + pickNonRepeating([
          'Salut ' + ctx.playerName + ' ! Je suis ' + mem.currentActivity + '. Qu’est-ce qui t’amène ?',
          'Hey ' + ctx.playerName + ', content de te lire. Tu viens parler d’un projet précis ou juste prendre des nouvelles ?',
          'Salut ! Dis-moi tout, j’ai quelques minutes devant moi.'
        ], mem, seed);
      } else {
        reply = pickNonRepeating([
          'Re-salut ' + ctx.playerName + '. Un truc nouveau à voir ensemble ?',
          'Yes, je suis là. Tu voulais reprendre quel point ?'
        ], mem, seed);
      }
    } else if (intent === 'disagree_pushback') {
      shiftRelationship(state, mem, -3, -2, 0, 8, 'Désaccord d’opinion');
      reply = prefix + pickNonRepeating([
        'Je comprends ton point de vue, même si je continue de voir un risque. Explique-moi pourquoi tu es aussi sûr de toi.',
        'On n’est pas obligés d’avoir le même avis à chaque étape — défends ton idée et je te dirai franchement si ça me fait changer d’angle.',
        'D’accord, j’entends ta réserve. Quelle alternative concrète tu proposerais à la place ?'
      ], mem, seed);
    } else {
      // Natural, non-repetitive substantive fallback anchored in persona + real context + open thread
      if (openThread && openThread.prompt && !openThread.nudged && openThread.topic !== 'general') {
        openThread.nudged = true;
        openThread.resolved = true;
        reply = prefix + 'Je vois ce que tu veux dire. Avant qu’on change complètement de sujet, tu avais pu trancher sur ' + openThread.prompt + ' ?';
      } else if (analysis.isQuestion) {
        reply = prefix + pickNonRepeating([
          'Bonne question. Honnêtement, vu là où tu en es (' + formatNumberCompact(ctx.fans) + ' fans), je privilégierais la cohérence avant la vitesse. Tu penses à un plan précis ?',
          'Difficile de répondre à moitié sans connaître ton objectif exact : tu vises surtout de la visibilité immédiate ou de la crédibilité sur le long terme ?',
          'Ça dépend beaucoup de ce que tu as déjà dans le tiroir au Studio. Précise-moi ce que tu as en tête et je te donne un vrai avis.'
        ], mem, seed);
      } else {
        reply = prefix + pickNonRepeating([
          'Je note ça. Là je suis ' + mem.currentActivity + ', mais tu peux détailler ton idée — qu’est-ce qui t’a fait pencher vers cette option ?',
          'Pas bête comme angle — par contre je me demande comment ton public va le percevoir après tes dernières actus. Tu le sens vraiment ?',
          'Vu de ' + profile.city + ', ça se défend si tu gardes un cap lisible. Tu comptes passer à l’action dès cette semaine ?',
          'J’entends ce que tu veux construire. Tu t’appuies plutôt sur un nouveau son au Studio ou sur une annonce autour de ton image ?'
        ], mem, seed);
      }
    }

    // Track open questions asked by NPC only for concrete actionable topics
    var trackablePrompt = intent === 'propose_feat' ? 'le featuring évoqué'
      : intent === 'propose_session' ? 'la session studio'
      : intent === 'ask_contract_label' ? 'les objectifs de contrat'
      : intent === 'propose_release_timing' ? 'la date de sortie'
      : intent === 'talk_album_project' ? 'la direction du projet'
      : intent === 'talk_tour_concert' ? 'les prochaines dates de concert'
      : '';
    if (reply.indexOf('?') >= 0 && trackablePrompt) {
      mem.openThreads.push({
        id: 'ot_' + nowTs,
        topic: intent,
        prompt: trackablePrompt,
        createdDay: ctx.dayOffset,
        resolved: false
      });
      if (mem.openThreads.length > 5) mem.openThreads = mem.openThreads.slice(-5);
    }

    mem.totalContactMsgs = (mem.totalContactMsgs || 0) + 1;
    recordReplySignature(mem, reply);
    return { text: reply, meta: nextMeta, analysis: analysis };
  }

  /* ==========================================================================
   * SMART CONTEXTUAL SUGGESTIONS (Section 10)
   * ========================================================================== */
  function getSmartSuggestions(state, contact, msgs) {
    if (!contact || !state) {
      return ['Comment ça avance ?', 'Parler d’un projet', 'Prendre des nouvelles'];
    }
    var isShared = contact.id === 'room_global' || contact.id === 'room_collab' || contact.isLivePlayer;
    if (isShared) {
      return ['Quelqu’un chaud pour un feat ?', 'Vous sortez quoi cette semaine ?', 'Des retours sur mon dernier son ?'];
    }
    var profile = getCharacterProfile(contact, state);
    var mem = ensureCharacterMemory(state, contact);
    var lastMsg = Array.isArray(msgs) && msgs.length > 0 ? msgs[msgs.length - 1] : null;
    var lastText = lastMsg ? stripAccents(normalizeText(lastMsg.text)) : '';
    var openProp = getOpenProposal(mem);

    if (openProp && (openProp.status === 'pending' || openProp.status === 'thinking')) {
      return [
        'On valide « ' + openProp.title.slice(0, 22) + ' ».',
        'Laisse-moi y réfléchir un peu.',
        'Quelles sont les conditions ?'
      ];
    }
    if (/contrat|termes|pourcentage|budget|deal|label|distribution|offre/.test(lastText)) {
      return ['Quels sont les termes ?', 'Envoie-moi les détails.', 'Je souhaite en discuter davantage.'];
    }
    if (/session|studio|prod|compo|instru|maquette|mix|beat/.test(lastText)) {
      return ['Parlons du projet.', 'Tu as déjà une composition ?', 'On pourrait organiser une session.'];
    }
    if (/tournee|concert|scene|date|ville|allticket/.test(lastText)) {
      return ['Comment se déroule la tournée ?', 'Tu passes dans ma ville ?', 'On prépare un truc ensemble ?'];
    }
    if (/pas certain|attendre|timing|risque|freinerai|doute/.test(lastText)) {
      return ['Pourquoi tu doutes du timing ?', 'On attend une semaine alors ?', 'Je préfère garder la date.'];
    }
    if (/feat|collab|duo|ensemble|couplet|refrain/.test(lastText)) {
      return ['J’ai un thème en tête.', 'Envoie ce que tu as déjà.', 'On se cale une session ?'];
    }
    if (/desaccord|ton professionnel|distances|remont|pardon/.test(lastText)) {
      return ['Désolé, repartons à zéro.', 'Explique-moi ton point de vue.', 'On fait un point posément.'];
    }
    if (profile.archetype === 'manager') {
      return ['Quel timing pour ma prochaine sortie ?', 'Bilan de mes chiffres actuels', 'On regarde les contrats possibles ?'];
    }
    if (profile.archetype === 'label_exec') {
      return ['Un partenariat distribution est possible ?', 'Quel regard sur mon évolution ?', 'Quels critères pour une signature ?'];
    }
    if (profile.archetype === 'producer') {
      return ['Tu bosses sur quelles prods ?', 'On se fait une session bientôt ?', 'Ton avis sur mon son actuel ?'];
    }
    if (profile.archetype === 'media') {
      return ['J’ai une exclu à partager.', 'Un article sur ma sortie ?', 'Quelles tendances dans les charts ?'];
    }
    if (profile.archetype === 'fan_community') {
      return ['Merci pour votre soutien !', 'Vous attendez un single ou un live ?', 'Une annonce arrive bientôt.'];
    }
    return ['Tu travailles sur quoi en ce moment ?', 'Ça te dirait qu’on collabore ?', 'Comment tu vas depuis la dernière fois ?'];
  }

  /* ==========================================================================
   * INITIATIVES & CAREER EVENT REACTIONS (Sections 5, 8, 9)
   * ========================================================================== */
  function appendIncomingMessage(state, contact, text, extraMeta) {
    if (!state || !contact || !text) return null;
    if (!state.chatThreads) state.chatThreads = {};
    if (!Array.isArray(state.chatThreads[contact.id])) state.chatThreads[contact.id] = [];

    var profile = getCharacterProfile(contact, state);
    var mem = ensureCharacterMemory(state, contact);
    var ctx = extractRealCareerContext(state);
    var nowTs = (extraMeta && extraMeta.ts) || Date.now();
    var clock = advanceClock(mem, profile, hashStr(text + nowTs));
    var dayVal = ctx.dayOffset;
    var label = formatGameDateTime(dayVal, clock.hour, clock.minute);

    mem.lastInteractionDay = dayVal;
    mem.lastInteractionHour = clock.hour;
    mem.lastInteractionMinute = clock.minute;
    mem.lastInteractionTs = nowTs;
    mem.totalContactMsgs = (mem.totalContactMsgs || 0) + 1;
    recordReplySignature(mem, text);

    var msgObj = {
      id: 'dm_ai_' + nowTs + '_' + Math.floor(Math.random() * 9999),
      sender: 'contact',
      senderName: contact.name,
      text: text,
      timeLabel: label,
      gameDay: dayVal,
      gameHour: clock.hour,
      gameMinute: clock.minute,
      ts: nowTs,
      kind: (extraMeta && extraMeta.kind) || 'normal'
    };
    state.chatThreads[contact.id].push(msgObj);
    if (state.chatThreads[contact.id].length > 100) {
      state.chatThreads[contact.id] = state.chatThreads[contact.id].slice(-100);
    }

    if (state.social && state.social.dmMeta && state.social.dmMeta.unreadById) {
      var skipUnread = Boolean(extraMeta && extraMeta.isViewingThread);
      if (!skipUnread) {
        state.social.dmMeta.unreadById[contact.id] = (state.social.dmMeta.unreadById[contact.id] || 0) + 1;
      }
    }
    return msgObj;
  }

  function flushDuePendingReplies(state, activeContactId) {
    if (!state || !state.chatMemory) return [];
    var nowTs = Date.now();
    var flushed = [];
    var ids = Object.keys(state.chatMemory);
    for (var i = 0; i < ids.length; i++) {
      var cid = ids[i];
      var mem = state.chatMemory[cid];
      if (!mem || !mem.pendingReply) continue;
      if (nowTs >= (mem.pendingReply.triggerAtTs || 0)) {
        var pending = mem.pendingReply;
        mem.pendingReply = null;
        var contact = { id: cid, name: pending.contactName || cid };
        var msg = appendIncomingMessage(state, contact, pending.replyText, {
          ts: nowTs,
          kind: 'reply',
          isViewingThread: activeContactId === cid
        });
        if (msg) flushed.push({ contactId: cid, message: msg });
      }
    }
    return flushed;
  }

  function scheduleReply(state, contact, playerMessage, activeContactId) {
    var profile = getCharacterProfile(contact, state);
    var mem = ensureCharacterMemory(state, contact);
    var ctx = extractRealCareerContext(state);
    var nowTs = Date.now();
    var built = buildContextualReply(state, contact, playerMessage, { ts: nowTs });
    var delayMs = computeReplyDelayMs(profile, mem, ctx, nowTs);

    mem.pendingReply = {
      id: 'pr_' + nowTs + '_' + Math.floor(Math.random() * 9999),
      contactName: contact.name,
      replyText: built.text,
      triggerAtTs: nowTs + delayMs,
      createdDay: ctx.dayOffset
    };

    return {
      delayMs: delayMs,
      pending: mem.pendingReply,
      text: built.text,
      meta: built.meta
    };
  }

  function tickDailyInitiatives(state, contactsList) {
    if (!state || !state.artist) return [];
    var ctx = extractRealCareerContext(state);
    var list = Array.isArray(contactsList) ? contactsList : [];
    var sent = [];

    // 1. Always check follow-ups on proposals left in 'thinking' or 'pending'
    for (var i = 0; i < list.length; i++) {
      var c = list[i];
      if (!c || c.isLivePlayer || c.id === 'room_global' || c.id === 'room_collab') continue;
      var mem = ensureCharacterMemory(state, c);
      var prop = getOpenProposal(mem);
      if (prop && (prop.status === 'thinking' || prop.status === 'pending') && prop.followUpDay && ctx.dayOffset >= prop.followUpDay && ctx.dayOffset - (mem.lastInitiativeDay || 0) >= 2) {
        prop.followUpDay = ctx.dayOffset + 5;
        mem.lastInitiativeDay = ctx.dayOffset;
        var fuText = pickNonRepeating([
          'Salut ' + ctx.playerName + ', je reviens sur « ' + prop.title + ' ». Tu as pu prendre une décision ?',
          'Hey, petit rappel tranquille concernant « ' + prop.title + ' » — toujours chaud ou tu préfères qu’on reporte ?'
        ], mem, hashStr(c.id + ctx.dayOffset));
        appendIncomingMessage(state, c, fuText, { kind: 'followup' });
        sent.push({ contactId: c.id, kind: 'followup' });
        if (sent.length >= 1) return sent; // max 1 spontaneous message per day tick
      }
    }

    // 2. Spontaneous outreach from core characters (low, natural rate)
    var candidatePool = list.filter(function (c) {
      return c && !c.isLivePlayer && CORE_PROFILES[c.id];
    });
    if (candidatePool.length === 0) return sent;

    var startIdx = Math.abs(hashStr('init|' + ctx.dayOffset)) % candidatePool.length;
    var chosen = candidatePool[startIdx];
    var chosenProfile = getCharacterProfile(chosen, state);
    var chosenMem = ensureCharacterMemory(state, chosen);
    var daysSinceInit = ctx.dayOffset - (chosenMem.lastInitiativeDay || 0);
    var daysSinceChat = chosenMem.lastInteractionDay >= 0 ? ctx.dayOffset - chosenMem.lastInteractionDay : 99;
    var roll = (hashStr('roll|' + chosen.id + '|' + ctx.dayOffset) % 100) / 100;

    if (chosenMem.relationship.stage === RELATIONSHIP_STAGES.BROKEN) return sent;
    if (daysSinceInit < 5 || daysSinceChat < 3) return sent;
    if (roll > (chosenProfile.initiativeChance || 0.16)) return sent;

    chosenMem.lastInitiativeDay = ctx.dayOffset;
    var outText = '';

    if (chosenProfile.archetype === 'producer') {
      var title = 'Prod inédite avec ' + chosen.name;
      chosenMem.proposals.push({
        id: 'prop_i_' + Date.now(),
        kind: 'collab',
        title: title,
        status: 'pending',
        createdDay: ctx.dayOffset,
        followUpDay: ctx.dayOffset + 4,
        source: 'contact'
      });
      outText = pickNonRepeating([
        'Salut ' + ctx.playerName + ', j’ai travaillé avec un beatmaker récemment et j’ai entendu une composition qui irait vraiment bien dans ton univers. Tu veux que je t’en parle ?',
        'Hey ' + ctx.playerName + ', j’ai un créneau studio qui s’est libéré cette semaine à ' + chosenProfile.city + '. Tu veux poser une maquette ?'
      ], chosenMem, hashStr(chosen.id + ctx.dayOffset));
    } else if (chosenProfile.archetype === 'manager') {
      outText = ctx.releasedCount === 0
        ? 'Petit point rapide ' + ctx.playerName + ' : tu devrais planifier ton premier single avant que la saison ne s’accélère. Dis-moi quand tu veux caler la feuille de route.'
        : 'Je viens de regarder la courbe de « ' + (ctx.topSong ? ctx.topSong.title : 'ton catalogue') + ' ». On a une vraie fenêtre pour optimiser ta prochaine action — tu veux qu’on fasse le point ?';
    } else if (chosenProfile.archetype === 'label_exec') {
      if (ctx.monthlyListeners < 1500) return sent;
      outText = 'Bonjour ' + ctx.playerName + ', ton évolution récente (' + formatNumberCompact(ctx.monthlyListeners) + ' auditeurs/mois) a été remarquée en interne. Si tu es ouvert à discuter distribution ou partenariat, fais-moi signe.';
    } else if (chosenProfile.archetype === 'accessible_artist') {
      outText = pickNonRepeating([
        'Hey ' + ctx.playerName + ' ! Ça faisait un moment — tu vas bien ? J’écoute pas mal de trucs nouveaux en ce moment, tu prépares une surprise ?',
        'Salut ! Je pensais à toi tout à l’heure en quittant le studio. Tout roule de ton côté ?'
      ], chosenMem, hashStr(chosen.id + ctx.dayOffset));
    } else if (chosenProfile.archetype === 'superstar') {
      if (ctx.fans < 5000 && chosenMem.relationship.score < 58) return sent;
      outText = 'Bien vu la progression ' + ctx.playerName + '. Si tu as un morceau solide en chantier, pense à me le faire écouter avant de figer la tracklist.';
    } else if (chosenProfile.archetype === 'media') {
      if (ctx.releasedCount === 0) return sent;
      outText = 'Salut ' + ctx.playerName + ', on prépare un focus artistes émergents cette semaine. Si tu as une sortie ou une annonce à mettre en avant, tiens-nous prêts.';
    }

    if (outText) {
      appendIncomingMessage(state, chosen, outText, { kind: 'initiative' });
      sent.push({ contactId: chosen.id, kind: 'initiative' });
    }
    return sent;
  }

  function notifyCareerEvent(state, eventObj, contactsList) {
    if (!state || !eventObj || !eventObj.type) return [];
    var ctx = extractRealCareerContext(state);
    var evKey = String(eventObj.key || (eventObj.type + '|' + (eventObj.title || '') + '|' + ctx.dayOffset));
    var list = Array.isArray(contactsList) ? contactsList : [];
    var reactions = [];

    var targetIds = [];
    if (eventObj.type === 'release_album' || eventObj.type === 'release_ep' || eventObj.type === 'release_single') {
      targetIds = ['contact_naya', 'contact_manager', 'contact_gabriel', 'contact_starfeed'];
    } else if (eventObj.type === 'certification' || eventObj.type === 'commercial_success' || eventObj.type === 'award') {
      targetIds = ['contact_manager', 'contact_label_dir', 'contact_kaelen', 'contact_naya'];
    } else if (eventObj.type === 'concert_played' || eventObj.type === 'tour_started') {
      targetIds = ['contact_fanclub', 'contact_manager', 'contact_naya'];
    } else if (eventObj.type === 'label_signed') {
      targetIds = ['contact_manager', 'contact_starfeed', 'contact_gabriel'];
    } else if (eventObj.type === 'controversy') {
      targetIds = ['contact_manager', 'contact_starfeed'];
    } else {
      targetIds = ['contact_naya', 'contact_manager'];
    }

    var maxCount = eventObj.type === 'release_album' || eventObj.type === 'certification' || eventObj.type === 'award' ? 2 : 1;
    var label = eventObj.title || (ctx.latestSong ? ctx.latestSong.title : 'ton dernier projet');

    for (var i = 0; i < targetIds.length && reactions.length < maxCount; i++) {
      var tid = targetIds[i];
      var c = null;
      for (var j = 0; j < list.length; j++) {
        if (list[j] && list[j].id === tid) { c = list[j]; break; }
      }
      if (!c) continue;
      var mem = ensureCharacterMemory(state, c);
      if (mem.relationship.stage === RELATIONSHIP_STAGES.BROKEN) continue;
      if (mem.lastEventReactedKeys.indexOf(evKey) >= 0) continue;
      mem.lastEventReactedKeys.push(evKey);
      if (mem.lastEventReactedKeys.length > 30) mem.lastEventReactedKeys = mem.lastEventReactedKeys.slice(-30);

      var text = '';
      if (eventObj.type === 'release_album' || eventObj.type === 'release_ep' || eventObj.type === 'release_single') {
        if (tid === 'contact_manager') {
          text = 'Sortie confirmée pour « ' + label + ' ». Surveille bien les 72 premières heures : c’est là que les playlists et le bouche-à-oreille décident de la suite.';
        } else if (tid === 'contact_naya') {
          text = 'Je viens d’écouter « ' + label + ' » ! Bravo ' + ctx.playerName + ', on sent vraiment que tu as poussé l’émotion un cran au-dessus.';
        } else if (tid === 'contact_gabriel') {
          text = ctx.playerName + ', je viens de parcourir « ' + label + ' ». La direction est solide et le rendu est propre — tu dois être content du résultat.';
        } else if (tid === 'contact_starfeed') {
          text = 'On vient de voir passer la sortie de « ' + label + ' ». Tu as deux minutes pour nous donner l’histoire derrière ce morceau ?';
        }
      } else if (eventObj.type === 'certification' || eventObj.type === 'award' || eventObj.type === 'commercial_success') {
        if (tid === 'contact_manager') {
          text = 'Félicitations pour « ' + label + ' » ! Ce cap change concrètement ton pouvoir de négociation pour la suite.';
        } else if (tid === 'contact_label_dir') {
          text = 'Les résultats autour de « ' + label + ' » sont impressionnants. On va clairement suivre ta trajectoire de près chez Horizon Records.';
        } else if (tid === 'contact_kaelen') {
          text = 'Respect pour « ' + label + ' ». Peu d’artistes tiennent ce rythme — continue comme ça.';
        } else if (tid === 'contact_naya') {
          text = 'Tellement heureuse pour toi ' + ctx.playerName + ' ! Tu mérites carrément ce qui arrive avec « ' + label + ' ».';
        }
      } else if (eventObj.type === 'concert_played' || eventObj.type === 'tour_started') {
        if (tid === 'contact_fanclub') {
          text = 'On a adoré suivre le live ! L’ambiance pour « ' + label + ' » avait l’air folle — dis-nous vite les prochaines villes.';
        } else if (tid === 'contact_manager') {
          text = 'Beau passage sur scène. Pense à récupérer vocalement et à vérifier le bilan billetterie dans All Ticket.';
        }
      } else if (eventObj.type === 'controversy') {
        if (tid === 'contact_manager') {
          text = 'Il faut gérer cette polémique avec sang-froid. Évite les réponses à chaud sur les réseaux : on se cale un message posé si besoin.';
        } else if (tid === 'contact_starfeed') {
          text = 'Ton nom circule beaucoup suite aux dernières réactions. Souhaites-tu faire une mise au point officielle ?';
        }
      } else {
        text = 'Bravo pour cette nouvelle étape (« ' + label + ' »). Ça ouvre de vraies perspectives.';
      }

      if (text) {
        shiftRelationship(state, mem, 3, 2, 3, -2, 'Événement : ' + eventObj.type);
        appendIncomingMessage(state, c, text, { kind: 'career_event' });
        reactions.push({ contactId: tid, text: text });
      }
    }
    return reactions;
  }

  global.StarzChatEngine = {
    RELATIONSHIP_STAGES: RELATIONSHIP_STAGES,
    CORE_PROFILES: CORE_PROFILES,
    getCharacterProfile: getCharacterProfile,
    ensureCharacterMemory: ensureCharacterMemory,
    getCharacterStatus: getCharacterStatus,
    buildContextualReply: buildContextualReply,
    scheduleReply: scheduleReply,
    flushDuePendingReplies: flushDuePendingReplies,
    getSmartSuggestions: getSmartSuggestions,
    tickDailyInitiatives: tickDailyInitiatives,
    notifyCareerEvent: notifyCareerEvent,
    formatGameDateTime: formatGameDateTime,
    shiftRelationship: shiftRelationship,
    computeRelationshipStage: computeRelationshipStage
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = global.StarzChatEngine;
  }
})(typeof window !== 'undefined' ? window : globalThis);
