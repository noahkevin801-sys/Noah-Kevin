(function (global) {
  'use strict';

  var PRODUCER_CATEGORIES = [
    { id: 'debutant', label: 'Débutant', rank: 1, feeMult: 1.0 },
    { id: 'independant', label: 'Indépendant', rank: 2, feeMult: 1.6 },
    { id: 'professionnel', label: 'Professionnel', rank: 3, feeMult: 2.8 },
    { id: 'repute', label: 'Réputé', rank: 4, feeMult: 5.2 },
    { id: 'elite', label: 'Élite', rank: 5, feeMult: 9.5 },
  ];

  var PRODUCTION_TYPES = [
    { id: 'originale', label: 'Production originale', costMult: 1.15, qualityBonus: 5 },
    { id: 'type_beat', label: 'Type Beat retravaillé', costMult: 0.72, qualityBonus: 0 },
    { id: 'live_band', label: 'Live Band & Cuivres', costMult: 1.38, qualityBonus: 7 },
    { id: 'sample_chop', label: 'Sample & Chop', costMult: 1.05, qualityBonus: 4 },
    { id: 'analogique', label: 'Synthés & Analogique', costMult: 1.25, qualityBonus: 6 },
    { id: 'acoustique', label: 'Session acoustique', costMult: 0.9, qualityBonus: 3 },
  ];

  var MUSICAL_STYLES = [
    'Moderne & texturé',
    'Minimaliste & nocturne',
    'Cinématographique',
    'Brut & organique',
    'Club & percussif',
    'Mélodique & aérien',
    'Rétro-futuriste',
    'Acoustique épuré',
  ];

  var TRACK_STATUSES = [
    { id: 'en_preparation', label: 'En préparation', pct: 12, tone: 'muted' },
    { id: 'en_production', label: 'En production', pct: 35, tone: 'sky' },
    { id: 'enregistrement_termine', label: 'Enregistrement terminé', pct: 58, tone: 'violet' },
    { id: 'en_mixage', label: 'En mixage', pct: 74, tone: 'amber' },
    { id: 'en_mastering', label: 'En mastering', pct: 88, tone: 'amber' },
    { id: 'en_pause', label: 'En pause', pct: 30, tone: 'amber' },
    { id: 'finalise', label: 'Finalisé', pct: 100, tone: 'emerald' },
    { id: 'archive', label: 'Archivé', pct: 100, tone: 'muted' },
  ];

  var SERVICE_TIERS = [
    {
      id: 'standard',
      label: 'Standard',
      mixCost: 140,
      masterCost: 110,
      mixBonus: 5,
      masterBonus: 5,
      mixDays: 1,
      masterDays: 1,
      desc: 'Équilibre propre et diffusion conforme aux plateformes.',
    },
    {
      id: 'professionnel',
      label: 'Professionnel',
      mixCost: 420,
      masterCost: 340,
      mixBonus: 12,
      masterBonus: 11,
      mixDays: 2,
      masterDays: 1,
      desc: 'Dynamique précise, voix mise en avant et clarté radio.',
    },
    {
      id: 'premium',
      label: 'Premium',
      mixCost: 1150,
      masterCost: 890,
      mixBonus: 20,
      masterBonus: 18,
      mixDays: 3,
      masterDays: 2,
      desc: 'Finition analogique, espace stéréo large et mastering Dolby.',
    },
  ];

  var CONTRACT_TYPES = [
    { id: 'single_track', label: 'Production 1 morceau', tracksCount: 1, discountPct: 8, durationDays: 14, minCat: 'debutant', desc: 'Tarif préférentiel sur un titre unique.' },
    { id: 'multi_track', label: 'Pack plusieurs morceaux', tracksCount: 4, discountPct: 16, durationDays: 35, minCat: 'independant', desc: '4 titres produits à tarif réduit.' },
    { id: 'album_deal', label: 'Contrat Album', tracksCount: 10, discountPct: 24, durationDays: 60, minCat: 'professionnel', desc: 'Direction sonore cohérente sur tout un projet.' },
    { id: 'multi_project', label: 'Contrat multi-projets', tracksCount: 20, discountPct: 30, durationDays: 120, minCat: 'repute', desc: 'Partenariat exclusif sur plusieurs sorties.' },
  ];

  var PRODUCERS_CATALOG = [
    {
      id: 'prod_nino_b',
      name: 'Nino Beaulieu',
      identity: 'Beatmaker émergent · Lyon',
      category: 'debutant',
      specialties: ['urban', 'trap', 'hiphop'],
      experience: 28,
      creativity: 58,
      technical: 44,
      reputation: 22,
      baseFee: 180,
      negotiableMin: 140,
      toneIdx: 0,
      genreRatings: { pop: 46, urban: 64, hiphop: 62, rnb: 44, afrobeat: 48, electro: 40, trap: 66, soul: 36, indie: 34, latin: 42 },
    },
    {
      id: 'prod_clara_v',
      name: 'Clara Vermeulen',
      identity: 'Productrice Pop & Indé · Lille',
      category: 'debutant',
      specialties: ['pop', 'indie'],
      experience: 32,
      creativity: 62,
      technical: 48,
      reputation: 25,
      baseFee: 210,
      negotiableMin: 165,
      toneIdx: 3,
      genreRatings: { pop: 67, urban: 34, hiphop: 36, rnb: 50, afrobeat: 38, electro: 52, trap: 30, soul: 48, indie: 68, latin: 40 },
    },
    {
      id: 'prod_yanis_k',
      name: 'Yanis Khoury',
      identity: 'Architecte R&B & Soul · Marseille',
      category: 'independant',
      specialties: ['rnb', 'soul'],
      experience: 54,
      creativity: 72,
      technical: 63,
      reputation: 46,
      baseFee: 460,
      negotiableMin: 370,
      toneIdx: 1,
      genreRatings: { pop: 58, urban: 48, hiphop: 54, rnb: 82, afrobeat: 56, electro: 44, trap: 42, soul: 80, indie: 41, latin: 50 },
    },
    {
      id: 'prod_tessa_m',
      name: 'Tessa Moreau',
      identity: 'Sound Designer Électro · Bruxelles',
      category: 'independant',
      specialties: ['electro', 'pop'],
      experience: 52,
      creativity: 76,
      technical: 69,
      reputation: 48,
      baseFee: 510,
      negotiableMin: 410,
      toneIdx: 2,
      genreRatings: { pop: 72, urban: 38, hiphop: 40, rnb: 48, afrobeat: 46, electro: 84, trap: 44, soul: 42, indie: 58, latin: 54 },
    },
    {
      id: 'prod_koffi_a',
      name: 'Koffi Adjei',
      identity: 'Arrangeur Afrobeat & Latin · Abidjan / Paris',
      category: 'independant',
      specialties: ['afrobeat', 'latin'],
      experience: 58,
      creativity: 78,
      technical: 65,
      reputation: 52,
      baseFee: 540,
      negotiableMin: 440,
      toneIdx: 4,
      genreRatings: { pop: 62, urban: 56, hiphop: 52, rnb: 62, afrobeat: 86, electro: 52, trap: 54, soul: 58, indie: 38, latin: 82 },
    },
    {
      id: 'prod_julien_r',
      name: 'Julien Roche',
      identity: 'Ingénieur & Producteur Rock / Indé · Bordeaux',
      category: 'professionnel',
      specialties: ['indie', 'soul'],
      experience: 72,
      creativity: 76,
      technical: 80,
      reputation: 64,
      baseFee: 890,
      negotiableMin: 740,
      toneIdx: 5,
      genreRatings: { pop: 68, urban: 36, hiphop: 40, rnb: 56, afrobeat: 44, electro: 58, trap: 32, soul: 76, indie: 89, latin: 42 },
    },
    {
      id: 'prod_samir_d',
      name: 'Samir Darwich',
      identity: 'Producteur Rap & Trap · Paris 19e',
      category: 'professionnel',
      specialties: ['urban', 'trap', 'hiphop'],
      experience: 75,
      creativity: 80,
      technical: 82,
      reputation: 68,
      baseFee: 980,
      negotiableMin: 810,
      toneIdx: 1,
      genreRatings: { pop: 58, urban: 90, hiphop: 86, rnb: 66, afrobeat: 62, electro: 50, trap: 91, soul: 54, indie: 40, latin: 58 },
    },
    {
      id: 'prod_elena_s',
      name: 'Elena Soler',
      identity: 'Directrice Musicale Pop & Latin · Madrid',
      category: 'professionnel',
      specialties: ['pop', 'latin', 'afrobeat'],
      experience: 70,
      creativity: 83,
      technical: 79,
      reputation: 66,
      baseFee: 940,
      negotiableMin: 780,
      toneIdx: 4,
      genreRatings: { pop: 88, urban: 52, hiphop: 48, rnb: 70, afrobeat: 79, electro: 68, trap: 46, soul: 64, indie: 52, latin: 90 },
    },
    {
      id: 'prod_marcus_t',
      name: 'Marcus Toussaint',
      identity: 'Producteur Multi-Platine R&B · Montréal',
      category: 'repute',
      specialties: ['rnb', 'soul', 'pop'],
      experience: 86,
      creativity: 88,
      technical: 89,
      reputation: 82,
      baseFee: 1950,
      negotiableMin: 1620,
      toneIdx: 2,
      genreRatings: { pop: 84, urban: 64, hiphop: 72, rnb: 94, afrobeat: 68, electro: 62, trap: 60, soul: 92, indie: 58, latin: 64 },
    },
    {
      id: 'prod_vktor_l',
      name: 'Viktor Lindholm',
      identity: 'Architecte Électro & Pop · Stockholm',
      category: 'repute',
      specialties: ['electro', 'pop', 'indie'],
      experience: 88,
      creativity: 90,
      technical: 92,
      reputation: 84,
      baseFee: 2150,
      negotiableMin: 1780,
      toneIdx: 0,
      genreRatings: { pop: 93, urban: 48, hiphop: 52, rnb: 66, afrobeat: 60, electro: 95, trap: 52, soul: 62, indie: 82, latin: 66 },
    },
    {
      id: 'prod_dre_m',
      name: 'Andréa « A-Wave » M.',
      identity: 'Légende Urbaine & Crossover · Paris / Atlanta',
      category: 'elite',
      specialties: ['urban', 'trap', 'hiphop', 'afrobeat'],
      experience: 95,
      creativity: 94,
      technical: 95,
      reputation: 94,
      baseFee: 4200,
      negotiableMin: 3500,
      toneIdx: 5,
      genreRatings: { pop: 80, urban: 97, hiphop: 95, rnb: 84, afrobeat: 88, electro: 72, trap: 96, soul: 78, indie: 56, latin: 76 },
    },
    {
      id: 'prod_helene_c',
      name: 'Hélène Castelli',
      identity: 'Maestro Pop, Soul & Cinéma · Londres',
      category: 'elite',
      specialties: ['pop', 'soul', 'rnb', 'indie'],
      experience: 96,
      creativity: 96,
      technical: 96,
      reputation: 96,
      baseFee: 4600,
      negotiableMin: 3850,
      toneIdx: 3,
      genreRatings: { pop: 98, urban: 62, hiphop: 66, rnb: 94, afrobeat: 72, electro: 84, trap: 58, soul: 97, indie: 90, latin: 74 },
    },
  ];

  var STUDIOS_CATALOG = [
    {
      id: 'home',
      name: 'Home Studio',
      subtitle: 'Carte son compacte & cabine traitée',
      level: 1,
      capacity: 2,
      rentCost: 0,
      buyCost: 0,
      energyCost: 14,
      qualityBonus: 0,
      installQuality: 48,
      minFans: 0,
      defaultOwned: true,
      baseEquipment: ['Interface audio USB', 'Micro dynamique'],
    },
    {
      id: 'indie',
      name: 'Studio Bastille',
      subtitle: 'Ingénieur son & préamplis à lampes',
      level: 2,
      capacity: 4,
      rentCost: 420,
      buyCost: 6500,
      energyCost: 12,
      qualityBonus: 12,
      installQuality: 68,
      minFans: 300,
      defaultOwned: false,
      baseEquipment: ['Cabine voix isolée', 'Préamplis lampes', 'Monitoring 2 voies'],
    },
    {
      id: 'pro',
      name: 'Studio Grande Armée',
      subtitle: 'Console analogique 48 pistes & live room',
      level: 3,
      capacity: 8,
      rentCost: 1350,
      buyCost: 24000,
      energyCost: 10,
      qualityBonus: 24,
      installQuality: 85,
      minFans: 8000,
      defaultOwned: false,
      baseEquipment: ['Console analogique SSL', 'Live Room acoustique', 'Compresseurs rack'],
    },
    {
      id: 'prestige',
      name: 'Domaine Miraval',
      subtitle: 'Résidence complète & Mastering Dolby Atmos',
      level: 4,
      capacity: 14,
      rentCost: 3400,
      buyCost: 72000,
      energyCost: 9,
      qualityBonus: 34,
      installQuality: 96,
      minFans: 80000,
      defaultOwned: false,
      baseEquipment: ['Salle Dolby Atmos 7.1.4', 'Parc micros vintage', 'Résidence artistique'],
    },
  ];

  var EQUIPMENT_UPGRADES = [
    { id: 'eq_mic_tube', name: 'Micro condensateur à lampe', cost: 480, qualityBonus: 4, costReductionPct: 0, sessionSpeedBonus: 0, capacityBonus: 0, minLevel: 1, desc: 'Prises vocales plus riches et chaleureuses.' },
    { id: 'eq_acoustic', name: 'Traitement acoustique pro', cost: 720, qualityBonus: 5, costReductionPct: 3, sessionSpeedBonus: 0, capacityBonus: 1, minLevel: 1, desc: 'Moins de réverbérations parasites, meilleures prises.' },
    { id: 'eq_preamp', name: 'Chaîne de préamplis analogiques', cost: 1150, qualityBonus: 6, costReductionPct: 0, sessionSpeedBonus: 10, capacityBonus: 0, minLevel: 1, desc: 'Grain analogique immédiat et moins de retouches.' },
    { id: 'eq_monitors', name: 'Moniteurs de référence 3 voies', cost: 1650, qualityBonus: 6, costReductionPct: 5, sessionSpeedBonus: 0, capacityBonus: 1, minLevel: 2, desc: 'Écoute chirurgicale pour le mixage.' },
    { id: 'eq_synth_rack', name: 'Rack synthétiseurs analogiques', cost: 2400, qualityBonus: 7, costReductionPct: 4, sessionSpeedBonus: 12, capacityBonus: 1, minLevel: 2, desc: 'Textures originales sans location externe.' },
    { id: 'eq_automation', name: 'Console hybride & automation', cost: 3900, qualityBonus: 8, costReductionPct: 8, sessionSpeedBonus: 20, capacityBonus: 2, minLevel: 3, desc: 'Accélère les sessions et baisse les coûts horaires.' },
    { id: 'eq_atmos_array', name: 'Système immersif Dolby Atmos', cost: 7500, qualityBonus: 10, costReductionPct: 6, sessionSpeedBonus: 15, capacityBonus: 2, minLevel: 3, desc: 'Standard mondial streaming haute résolution.' },
    { id: 'eq_master_suite', name: 'Suite mastering dédiée', cost: 11000, qualityBonus: 11, costReductionPct: 10, sessionSpeedBonus: 25, capacityBonus: 3, minLevel: 4, desc: 'Finition prête pour les classements mondiaux.' },
  ];

  var COLLAB_ROSTER_EXTRA = [
    { name: 'Soren', genre: 'indie', cost: 1800, minFans: 3500, boost: 14, fame: 36 },
    { name: 'Yara', genre: 'pop', cost: 2600, minFans: 8000, boost: 16, fame: 42 },
    { name: 'Rami', genre: 'afrobeat', cost: 4200, minFans: 20000, boost: 20, fame: 52 },
    { name: 'Camille V', genre: 'soul', cost: 5800, minFans: 35000, boost: 22, fame: 58 },
  ];

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  function clampDurationParts(minutes, seconds) {
    var m = clamp(toInt(minutes, 3), 1, 10);
    var s = clamp(toInt(seconds, 0), 0, 59);
    if (m === 10 && s > 59) s = 59;
    return { minutes: m, seconds: s };
  }

  function durationToSeconds(minutes, seconds) {
    var p = clampDurationParts(minutes, seconds);
    return p.minutes * 60 + p.seconds;
  }

  function secondsToParts(totalSec) {
    var clamped = clamp(toInt(totalSec, 195), 60, 659);
    return {
      minutes: Math.floor(clamped / 60),
      seconds: clamped % 60,
    };
  }

  function formatDurationMMSS(totalSec) {
    var p = secondsToParts(totalSec);
    var mm = p.minutes < 10 ? ('0' + p.minutes) : String(p.minutes);
    var ss = p.seconds < 10 ? ('0' + p.seconds) : String(p.seconds);
    return mm + ':' + ss;
  }

  function computeDurationFactor(totalSec) {
    var sec = clamp(toInt(totalSec, 195), 60, 659);
    var ratio = sec / 180;
    var costMult = clamp(0.75 + ratio * 0.28, 0.82, 1.9);
    var sessionHours = Math.max(1, Math.round((sec / 90) * 10) / 10);
    var sessionDays = sec >= 420 ? 2 : 1;
    return {
      costMult: Math.round(costMult * 100) / 100,
      sessionHours: sessionHours,
      sessionDays: sessionDays,
    };
  }

  function getProducerById(id) {
    return PRODUCERS_CATALOG.find(function (p) { return p.id === id; }) || PRODUCERS_CATALOG[0];
  }

  function getCategoryMeta(id) {
    return PRODUCER_CATEGORIES.find(function (c) { return c.id === id; }) || PRODUCER_CATEGORIES[0];
  }

  function getStudioById(id) {
    return STUDIOS_CATALOG.find(function (s) { return s.id === id; }) || STUDIOS_CATALOG[0];
  }

  function getEquipmentById(id) {
    return EQUIPMENT_UPGRADES.find(function (e) { return e.id === id; }) || null;
  }

  function getServiceTier(id) {
    return SERVICE_TIERS.find(function (t) { return t.id === id; }) || SERVICE_TIERS[0];
  }

  function getStatusMeta(id) {
    return TRACK_STATUSES.find(function (s) { return s.id === id; }) || TRACK_STATUSES[0];
  }

  function getProductionTypeMeta(id) {
    return PRODUCTION_TYPES.find(function (p) { return p.id === id; }) || PRODUCTION_TYPES[0];
  }

  function getContractTypeMeta(id) {
    return CONTRACT_TYPES.find(function (c) { return c.id === id; }) || CONTRACT_TYPES[0];
  }

  var PRODUCTION_STAGES = [
    { id: 'conceptualisation', order: 1, label: 'Conceptualisation', baseCost: 0, baseDays: 1, energyCost: 4, desc: 'Direction artistique, thème, public cible et promesse sonore.' },
    { id: 'composition', order: 2, label: 'Composition', baseCost: 90, baseDays: 1, energyCost: 6, desc: 'Accords, mélodie principale, tempo et structure harmonique.' },
    { id: 'ecriture', order: 3, label: 'Écriture', baseCost: 60, baseDays: 1, energyCost: 6, desc: 'Paroles, refrain mémorable, narration et signature vocale.' },
    { id: 'production', order: 4, label: 'Production', baseCost: 0, baseDays: 1, energyCost: 6, desc: 'Arrangement, sound design et choix du producteur.' },
    { id: 'enregistrement', order: 5, label: 'Enregistrement', baseCost: 0, baseDays: 1, energyCost: 8, desc: 'Prises vocales et instruments en studio.' },
    { id: 'mixage', order: 6, label: 'Mixage', baseCost: 0, baseDays: 1, energyCost: 4, desc: 'Équilibre des pistes, espace stéréo et clarté vocale.' },
    { id: 'mastering', order: 7, label: 'Mastering', baseCost: 0, baseDays: 1, energyCost: 3, desc: 'Finition sonore, loudness et préparation plateformes.' },
    { id: 'validation', order: 8, label: 'Validation finale', baseCost: 0, baseDays: 0, energyCost: 2, desc: 'Contrôle qualité final, sélection de version et mise au coffre.' },
  ];

  var STAGE_APPROACHES = {
    conceptualisation: [
      { id: 'intime', label: 'Intime & authentique', originality: 6, coherence: 8, commercial: -2, cultural: 6, international: 0, costMult: 1.0 },
      { id: 'mainstream', label: 'Radio & grand public', originality: -2, coherence: 4, commercial: 10, cultural: 0, international: 6, costMult: 1.15 },
      { id: 'avant_garde', label: 'Avant-garde & expérimental', originality: 12, coherence: 3, commercial: -4, cultural: 10, international: 4, costMult: 1.25 },
      { id: 'global', label: 'Crossover international', originality: 2, coherence: 5, commercial: 7, cultural: 3, international: 12, costMult: 1.3 },
    ],
    composition: [
      { id: 'hook_first', label: 'Accroche instantanée', originality: 0, coherence: 4, commercial: 10, cultural: 2, international: 6, costMult: 1.1 },
      { id: 'harmonique', label: 'Riche & complexe', originality: 9, coherence: 8, commercial: -1, cultural: 8, international: 2, costMult: 1.25 },
      { id: 'minimaliste', label: 'Épurée & hypnotique', originality: 6, coherence: 7, commercial: 3, cultural: 5, international: 5, costMult: 0.9 },
    ],
    ecriture: [
      { id: 'personnel', label: 'Storytelling personnel', originality: 8, coherence: 9, commercial: 2, cultural: 9, international: -1, costMult: 1.0 },
      { id: 'universel', label: 'Thème universel', originality: 2, coherence: 6, commercial: 8, cultural: 4, international: 9, costMult: 1.1 },
      { id: 'percutant', label: 'Punchlines & viral', originality: 5, coherence: 4, commercial: 9, cultural: 7, international: 3, costMult: 1.05 },
    ],
  };

  var SONG_VERSION_TYPES = [
    { id: 'demo', label: 'Demo', short: 'DEMO', durDelta: -15, cost: 0, commercialDelta: -10, originalityDelta: 4, desc: 'Première maquette brute sauvegardée pour référence.' },
    { id: 'original', label: 'Original Version', short: 'ORIG', durDelta: 0, cost: 0, commercialDelta: 0, originalityDelta: 0, desc: 'Version principale fidèle à la direction artistique.' },
    { id: 'revised', label: 'Revised Version', short: 'REV', durDelta: 0, cost: 180, commercialDelta: 4, originalityDelta: 2, desc: 'Révision d’arrangement, structure ou voix.' },
    { id: 'remix', label: 'Remix', short: 'RMX', durDelta: 12, cost: 340, commercialDelta: 7, originalityDelta: 6, desc: 'Relecture club, électronique ou urbaine.' },
    { id: 'radio_edit', label: 'Radio Edit', short: 'RADIO', durDelta: -32, cost: 140, commercialDelta: 9, originalityDelta: -2, desc: 'Format condensé optimisé pour les radios et playlists.' },
    { id: 'extended', label: 'Extended Version', short: 'EXT', durDelta: 65, cost: 220, commercialDelta: -2, originalityDelta: 7, desc: 'Version longue avec intro/outro et développement instrumental.' },
    { id: 'final_master', label: 'Final Master', short: 'MASTER', durDelta: 0, cost: 260, commercialDelta: 6, originalityDelta: 2, desc: 'Master validé prêt pour la publication officielle.' },
  ];

  var SONG_IDENTITY_AXES = [
    { id: 'originality', label: 'Originalité', color: '#a855f7' },
    { id: 'sonicIdentity', label: 'Identité sonore', color: '#38bdf8' },
    { id: 'artisticCoherence', label: 'Cohérence artistique', color: '#818cf8' },
    { id: 'compositionQuality', label: 'Composition', color: '#60a5fa' },
    { id: 'productionQuality', label: 'Production', color: '#6366f1' },
    { id: 'recordingQuality', label: 'Enregistrement', color: '#0ea5e9' },
    { id: 'mixingQuality', label: 'Mixage', color: '#f59e0b' },
    { id: 'masteringQuality', label: 'Mastering', color: '#10b981' },
    { id: 'commercialPotential', label: 'Potentiel commercial', color: '#f97316' },
    { id: 'internationalPotential', label: 'Potentiel international', color: '#14b8a6' },
    { id: 'culturalPotential', label: 'Potentiel culturel', color: '#ec4899' },
    { id: 'audienceFit', label: 'Compatibilité public', color: '#34d399' },
  ];

  var VAULT_STATUSES = [
    { id: 'demo', label: 'Démo', tone: 'sky' },
    { id: 'paused', label: 'En pause', tone: 'amber' },
    { id: 'archived', label: 'Archivé', tone: 'muted' },
    { id: 'ready', label: 'Prêt à sortir', tone: 'emerald' },
    { id: 'abandoned', label: 'Abandonné', tone: 'rose' },
  ];

  function getStageMeta(id) {
    return PRODUCTION_STAGES.find(function (s) { return s.id === id; }) || PRODUCTION_STAGES[0];
  }

  function getVersionTypeMeta(id) {
    return SONG_VERSION_TYPES.find(function (v) { return v.id === id; }) || SONG_VERSION_TYPES[1];
  }

  function getVaultStatusMeta(id) {
    return VAULT_STATUSES.find(function (v) { return v.id === id; }) || VAULT_STATUSES[2];
  }

  var GENRE_PILLS_213 = [
    { id: 'pop', label: 'Pop', genreId: 'pop', subGenres: ['Pop-dance', 'Electro-pop', 'Indie pop', 'Synth-pop', 'Hyperpop'] },
    { id: 'hiphop', label: 'Hip-Hop', genreId: 'hiphop', subGenres: ['Boom-bap', 'Rap français', 'Cloud rap', 'Drill', 'Conscious'] },
    { id: 'rock', label: 'Rock', genreId: 'indie', subGenres: ['Pop-rock', 'Rock alternatif', 'Indie rock', 'Post-punk', 'Garage'] },
    { id: 'rnb', label: 'R&B', genreId: 'rnb', subGenres: ['R&B alternatif', 'Neo-soul', 'Slow jam', 'R&B urbain', 'Trap-soul'] },
    { id: 'reggae', label: 'Reggae', genreId: 'afrobeat', subGenres: ['Dancehall', 'Roots', 'Dub', 'Shatta', 'Reggae fusion'] },
    { id: 'gospel', label: 'Gospel', genreId: 'soul', subGenres: ['Gospel urbain', 'Chorale moderne', 'Soul spirituelle', 'Acoustic gospel'] },
    { id: 'country', label: 'Country', genreId: 'indie', subGenres: ['Country pop', 'Folk moderne', 'Americana', 'Acoustic country'] },
    { id: 'electronique', label: 'Electronique', genreId: 'electro', subGenres: ['House', 'Techno', 'French touch', 'Drum & Bass', 'Deep house'] },
    { id: 'jazz', label: 'Jazz', genreId: 'soul', subGenres: ['Nu-jazz', 'Lo-fi jazz', 'Jazz fusion', 'Smooth jazz', 'Bossa'] },
    { id: 'latin', label: 'Latin', genreId: 'latin', subGenres: ['Reggaeton', 'Latin pop', 'Bachata', 'Salsa moderne', 'Dembow'] },
    { id: 'kpop', label: 'K-Pop', genreId: 'pop', subGenres: ['K-Pop dance', 'K-R&B', 'K-Hip-Hop', 'Ballade K-Pop'] },
    { id: 'afrobeats', label: 'Afrobeats', genreId: 'afrobeat', subGenres: ['Amapiano', 'Afro-pop', 'Afro-fusion', 'Afro-trap', 'Alté'] },
    { id: 'trap', label: 'Trap', genreId: 'trap', subGenres: ['Melodic trap', 'Drill', 'Dark trap', 'Rage', 'Plugg'] },
    { id: 'blues', label: 'Blues', genreId: 'soul', subGenres: ['Blues moderne', 'Soul-blues', 'Blues rock', 'Delta acoustique'] },
  ];

  var THEME_OPTIONS_213 = [
    'Amour', 'Rupture', 'Richesse', 'Succès', 'Ambition',
    'Liberté', 'Nuit urbaine', 'Résilience', 'Fête', 'Nostalgie',
    'Révolte', 'Famille', 'Rêves', 'Solitude', 'Ego-trip',
  ];

  var DURATION_PRESETS_SEC = [135, 165, 185, 215, 245, 276, 296, 330];

  var PLATFORMS_213 = [
    { id: 'alltify', label: 'Alltify', short: 'AT', desc: 'Streaming leader mondial' },
    { id: 'allmusic', label: 'AllMusic', short: 'AM', desc: 'Streaming Hi-Fi & éditorial' },
    { id: 'allcloud', label: 'AllCloud', short: 'AC', desc: 'Communauté & découvertes' },
    { id: 'allradio', label: 'AllRadio', short: 'AR', desc: 'Diffusion radio & playlists' },
    { id: 'alltub', label: 'AllTub', short: 'TB', desc: 'Audio & vidéo HD' },
  ];

  var STUDIO_PROMO_METHODS = [
    { id: 'social', label: 'Réseaux sociaux', desc: 'AllGram, AllTok et AllX' },
    { id: 'ads', label: 'Campagne publicitaire', desc: 'Visibilité payante ciblée' },
    { id: 'interviews', label: 'Interviews médiatiques', desc: 'Presse et médias spécialisés' },
    { id: 'radio', label: 'Promotion radio', desc: 'Rotation sur AllRadio' },
    { id: 'clips', label: 'Clips musicaux', desc: 'Mise en avant des singles du projet' },
    { id: 'billboards', label: 'Affichage publicitaire', desc: 'Affiches et panneaux urbains' },
  ];

  var MONTHS_FR = [
    'Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin',
    'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre',
  ];

  var WEEKDAYS_FR = ['Dimanche', 'Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi'];

  var RANDOM_SINGLE_TITLES = [
    'Minuit Doré', 'Sans Détour', 'Ciel Liquide', 'Écho Sauvage', 'Nuit Claire',
    'Ombre & Cristal', 'Faux Départ', 'Ligne 13', 'Velours Noir', 'Ondes Bleues',
    'Welcome back', 'Money', 'Solstice', 'Altitude', 'Mirage', 'Dernier Train',
    'Lune Haute', 'Feu Froid', 'Brume d’Or', 'Vitesse Max', 'Horizon', 'Aube Cobalt',
  ];

  function getGenrePill213(idOrLabel) {
    var needle = String(idOrLabel || '').toLowerCase();
    return GENRE_PILLS_213.find(function (g) {
      return g.id === needle || g.label.toLowerCase() === needle || g.genreId === needle;
    }) || GENRE_PILLS_213[0];
  }

  function getPromoMethodMeta(id) {
    return STUDIO_PROMO_METHODS.find(function (m) { return m.id === id; }) || null;
  }

  global.StarzStudioData = {
    PRODUCER_CATEGORIES: PRODUCER_CATEGORIES,
    PRODUCTION_TYPES: PRODUCTION_TYPES,
    MUSICAL_STYLES: MUSICAL_STYLES,
    TRACK_STATUSES: TRACK_STATUSES,
    PRODUCTION_STAGES: PRODUCTION_STAGES,
    STAGE_APPROACHES: STAGE_APPROACHES,
    SONG_VERSION_TYPES: SONG_VERSION_TYPES,
    SONG_IDENTITY_AXES: SONG_IDENTITY_AXES,
    VAULT_STATUSES: VAULT_STATUSES,
    SERVICE_TIERS: SERVICE_TIERS,
    CONTRACT_TYPES: CONTRACT_TYPES,
    PRODUCERS_CATALOG: PRODUCERS_CATALOG,
    STUDIOS_CATALOG: STUDIOS_CATALOG,
    EQUIPMENT_UPGRADES: EQUIPMENT_UPGRADES,
    COLLAB_ROSTER_EXTRA: COLLAB_ROSTER_EXTRA,
    GENRE_PILLS_213: GENRE_PILLS_213,
    THEME_OPTIONS_213: THEME_OPTIONS_213,
    DURATION_PRESETS_SEC: DURATION_PRESETS_SEC,
    PLATFORMS_213: PLATFORMS_213,
    STUDIO_PROMO_METHODS: STUDIO_PROMO_METHODS,
    MONTHS_FR: MONTHS_FR,
    WEEKDAYS_FR: WEEKDAYS_FR,
    RANDOM_SINGLE_TITLES: RANDOM_SINGLE_TITLES,
    getGenrePill213: getGenrePill213,
    getPromoMethodMeta: getPromoMethodMeta,
    clampDurationParts: clampDurationParts,
    durationToSeconds: durationToSeconds,
    secondsToParts: secondsToParts,
    formatDurationMMSS: formatDurationMMSS,
    computeDurationFactor: computeDurationFactor,
    getProducerById: getProducerById,
    getCategoryMeta: getCategoryMeta,
    getStudioById: getStudioById,
    getEquipmentById: getEquipmentById,
    getServiceTier: getServiceTier,
    getStatusMeta: getStatusMeta,
    getStageMeta: getStageMeta,
    getVersionTypeMeta: getVersionTypeMeta,
    getVaultStatusMeta: getVaultStatusMeta,
    getProductionTypeMeta: getProductionTypeMeta,
    getContractTypeMeta: getContractTypeMeta,
  };
})(typeof window !== 'undefined' ? window : globalThis);
