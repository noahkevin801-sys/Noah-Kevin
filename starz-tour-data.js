(function (global) {
  'use strict';

  var TOUR_TYPES = [
    { id: 'world_tour', label: 'World Tour', desc: 'Tournée mondiale multi-continents (stades & arenas)', minCities: 12, targetScale: 'arena' },
    { id: 'international_tour', label: 'International Tour', desc: 'Grandes capitales sur plusieurs pays', minCities: 8, targetScale: 'theater' },
    { id: 'european_tour', label: 'European Tour', desc: 'Circuit européen structuré et dense', minCities: 6, targetScale: 'theater' },
    { id: 'national_tour', label: 'National Tour', desc: 'Maillage territorial complet dans un pays', minCities: 5, targetScale: 'club' },
    { id: 'album_tour', label: 'Album Tour', desc: 'Défendre un projet studio sorti sur scène', minCities: 6, targetScale: 'theater' },
    { id: 'festival_tour', label: 'Festival Tour', desc: 'Série de plateaux festivals haute visibilité', minCities: 4, targetScale: 'festival' },
    { id: 'promotional_tour', label: 'Promotional Tour', desc: 'Showcases, médias, acoustiques & rencontres fans', minCities: 3, targetScale: 'club' },
    { id: 'residency', label: 'Résidence', desc: 'Plusieurs soirs consécutifs dans une ville phare', minCities: 1, targetScale: 'arena' },
    { id: 'mini_tour', label: 'Mini Tour', desc: 'Format court 2 à 5 dates ciblées', minCities: 2, targetScale: 'club' },
    { id: 'special_event', label: 'Special Event Tour', desc: 'Événement unique ou date anniversaire premium', minCities: 1, targetScale: 'arena' },
  ];

  var TOUR_PHASES = [
    { id: 'conception', num: 1, label: 'Conception' },
    { id: 'booking', num: 2, label: 'Booking' },
    { id: 'promotion', num: 3, label: 'Promotion' },
    { id: 'execution', num: 4, label: 'Exécution' },
    { id: 'bilan', num: 5, label: 'Bilan' },
  ];

  var MANAGEMENT_MODES = [
    { id: 'manual', label: 'Manuel', desc: 'Contrôle total : dates, horaires, prix, setlists et événements.' },
    { id: 'assisted', label: 'Assisté', desc: 'Alertes intelligentes, recommandations tarifaires et aide au routing.' },
    { id: 'auto', label: 'Automatique', desc: 'Simulation fluide assistée pour enchaîner jusqu’à 200+ dates.' },
  ];

  var TICKET_CATEGORIES = [
    { key: 'standard', label: 'Standard', desc: 'Fosse & gradins accès général', defaultPrice: 38, defaultShare: 0.62, color: '#38bdf8' },
    { key: 'premium', label: 'Premium', desc: 'Carré Or & placement privilégié', defaultPrice: 78, defaultShare: 0.22, color: '#8b5cf6' },
    { key: 'vip', label: 'VIP', desc: 'Entrée dédiée, merch exclusif & soundcheck', defaultPrice: 145, defaultShare: 0.11, color: '#f59e0b' },
    { key: 'backstage', label: 'Backstage', desc: 'Accès coulisses, loges & Meet & Greet', defaultPrice: 290, defaultShare: 0.05, color: '#10b981' },
  ];

  var SCHEDULE_CATEGORIES = [
    { id: 'voyage', label: 'Voyage', color: '#38bdf8', icon: 'plane', defaultMin: 120 },
    { id: 'arrivee', label: 'Arrivée', color: '#60a5fa', icon: 'map', defaultMin: 45 },
    { id: 'installation', label: 'Installation', color: '#94a3b8', icon: 'sliders', defaultMin: 180 },
    { id: 'repetition', label: 'Répétition', color: '#a78bfa', icon: 'music', defaultMin: 75 },
    { id: 'balance_son', label: 'Balance son', color: '#818cf8', icon: 'mic', defaultMin: 90 },
    { id: 'preparation', label: 'Préparation', color: '#c084fc', icon: 'sparkles', defaultMin: 60 },
    { id: 'conference_presse', label: 'Conférence de presse', color: '#fbbf24', icon: 'globe', defaultMin: 45 },
    { id: 'interview', label: 'Interview', color: '#f59e0b', icon: 'chat', defaultMin: 45 },
    { id: 'meet_greet', label: 'Meet & Greet', color: '#f472b6', icon: 'users', defaultMin: 45 },
    { id: 'ouverture_portes', label: 'Ouverture des portes', color: '#34d399', icon: 'ticket', defaultMin: 60 },
    { id: 'premiere_partie', label: 'Première partie', color: '#2dd4bf', icon: 'star', defaultMin: 45 },
    { id: 'concert_principal', label: 'Concert principal', color: '#10b981', icon: 'flame', defaultMin: 95 },
    { id: 'after_show', label: 'After-show', color: '#fb7185', icon: 'zap', defaultMin: 60 },
    { id: 'repos', label: 'Repos', color: '#64748b', icon: 'heart', defaultMin: 60 },
  ];

  var SCHEDULE_TEMPLATES = [
    {
      id: 'concert_standard',
      label: 'Concert standard',
      desc: 'Journée complète d’Arena ou Club avec balances, portes et première partie.',
      blocks: [
        { start: '09:30', end: '11:00', category: 'arrivee', title: 'Arrivée production & équipe', location: 'Quai artistes', priority: 'normal', notes: 'Déchargement matériel' },
        { start: '11:00', end: '14:00', category: 'installation', title: 'Montage scène, lumières & LED', location: 'Grande Salle', priority: 'high', notes: 'Rigging et tests DMX' },
        { start: '14:30', end: '16:00', category: 'balance_son', title: 'Balance sonore (Soundcheck)', location: 'Scène principale', priority: 'critical', notes: 'In-ear monitors et façade' },
        { start: '16:15', end: '17:15', category: 'repetition', title: 'Répétition titres & medleys', location: 'Scène principale', priority: 'high', notes: 'Enchaînements & rappels' },
        { start: '17:30', end: '18:30', category: 'meet_greet', title: 'Meet & Greet VIP / Backstage', location: 'Salon VIP', priority: 'normal', notes: 'Photos et signatures' },
        { start: '18:30', end: '19:15', category: 'preparation', title: 'Échauffement vocal & tenues', location: 'Loge principale', priority: 'high', notes: 'Hydratation et mise en scène' },
        { start: '19:00', end: '20:00', category: 'ouverture_portes', title: 'Ouverture des portes au public', location: 'Hall & Contrôle QR', priority: 'high', notes: 'Ouverture billetterie & merch' },
        { start: '20:00', end: '20:45', category: 'premiere_partie', title: 'Première partie / DJ Set', location: 'Scène principale', priority: 'normal', notes: 'Chauffe de la salle' },
        { start: '21:00', end: '22:45', category: 'concert_principal', title: 'Concert principal', location: 'Scène principale', priority: 'critical', notes: 'Setlist officielle' },
        { start: '23:00', end: '23:45', category: 'repos', title: 'Récupération post-show', location: 'Loges', priority: 'normal', notes: 'Débriefing & retour hôtel' },
      ],
    },
    {
      id: 'festival',
      label: 'Festival',
      desc: 'Créneau serré haute énergie avec balance express et presse.',
      blocks: [
        { start: '13:00', end: '14:00', category: 'arrivee', title: 'Arrivée site du festival', location: 'Entrée Artistes', priority: 'high', notes: 'Accréditations bracelets' },
        { start: '14:15', end: '15:00', category: 'interview', title: 'Interviews médias & TV', location: 'Village Presse', priority: 'normal', notes: 'Captations rapides' },
        { start: '16:00', end: '16:45', category: 'balance_son', title: 'Line-check & patch scène', location: 'Main Stage', priority: 'critical', notes: 'Timecode & écrans' },
        { start: '18:30', end: '19:45', category: 'preparation', title: 'Préparation & échauffement', location: 'Bungalow artiste', priority: 'high', notes: 'Mise en voix' },
        { start: '21:30', end: '22:45', category: 'concert_principal', title: 'Set Tête d’affiche Festival', location: 'Main Stage', priority: 'critical', notes: 'Tempo élevé, hits enchaînés' },
        { start: '23:00', end: '00:00', category: 'after_show', title: 'After-show Backstage VIP', location: 'Espace VIP Festival', priority: 'normal', notes: 'Networking artistes & labels' },
      ],
    },
    {
      id: 'concert_acoustique',
      label: 'Concert acoustique',
      desc: 'Format intimiste privilégiant voix, musiciens live et proximité.',
      blocks: [
        { start: '14:00', end: '15:30', category: 'installation', title: 'Installation piano & acoustique', location: 'Salle / Théâtre', priority: 'high', notes: 'Placement micros statiques' },
        { start: '15:30', end: '17:00', category: 'balance_son', title: 'Balance acoustique & cordes', location: 'Scène', priority: 'critical', notes: 'Équilibre naturel de la salle' },
        { start: '17:15', end: '18:00', category: 'repetition', title: 'Filage séquences acoustiques', location: 'Scène', priority: 'high', notes: 'Arrangements épurés' },
        { start: '18:30', end: '19:30', category: 'preparation', title: 'Calme & préparation vocale', location: 'Loge', priority: 'high', notes: 'Repos corde vocale' },
        { start: '19:30', end: '20:15', category: 'ouverture_portes', title: 'Accueil public assis', location: 'Foyer', priority: 'normal', notes: 'Placement salle' },
        { start: '20:30', end: '22:10', category: 'concert_principal', title: 'Concert Acoustique Intimiste', location: 'Scène', priority: 'critical', notes: 'Interaction directe public' },
      ],
    },
    {
      id: 'residence',
      label: 'Résidence',
      desc: 'Montage optimisé sur place, répétition affinée et VIP renforcé.',
      blocks: [
        { start: '13:30', end: '15:00', category: 'repetition', title: 'Ajustements scénographie & surprises', location: 'Scène résidence', priority: 'high', notes: 'Rotation titres du soir' },
        { start: '15:15', end: '16:30', category: 'balance_son', title: 'Balance son & invités locaux', location: 'Scène résidence', priority: 'critical', notes: 'Test guests du soir' },
        { start: '17:30', end: '18:30', category: 'meet_greet', title: 'Expérience Backstage & Expo', location: 'Lounge Résidence', priority: 'normal', notes: 'Visite décor exclusive' },
        { start: '18:45', end: '19:45', category: 'ouverture_portes', title: 'Ouverture portes & Pop-up Merch', location: 'Atrium', priority: 'high', notes: 'Capsule édition limitée' },
        { start: '20:30', end: '22:30', category: 'concert_principal', title: 'Show Résidence Officiel', location: 'Scène résidence', priority: 'critical', notes: 'Mise en scène intégrale' },
        { start: '22:45', end: '23:45', category: 'repos', title: 'Soins vocaux & repos', location: 'Suite hôtel', priority: 'high', notes: 'Préservation pour les soirs suivants' },
      ],
    },
    {
      id: 'journee_promo',
      label: 'Journée promotionnelle',
      desc: 'Conférence de presse, radios, TV & Meet & Greet sans concert lourd.',
      blocks: [
        { start: '09:30', end: '10:30', category: 'conference_presse', title: 'Conférence de presse lancement ville', location: 'Hôtel Central', priority: 'high', notes: 'Annonce dates & partenariat' },
        { start: '11:00', end: '13:00', category: 'interview', title: 'Tournée radios & médias locaux', location: 'Studios locaux', priority: 'high', notes: 'Live acoustique 2 titres' },
        { start: '14:30', end: '16:00', category: 'repos', title: 'Pause déjeuner & récupération', location: 'Hôtel', priority: 'normal', notes: 'Gestion fatigue' },
        { start: '16:30', end: '18:30', category: 'meet_greet', title: 'Séance dédicaces & pop-up store', location: 'AllShop Pop-Up', priority: 'high', notes: 'Ventes vinyles & merch' },
        { start: '19:30', end: '21:00', category: 'after_show', title: 'Showcase privé médias & VIP', location: 'Club privé', priority: 'normal', notes: '4 titres + listening party' },
      ],
    },
    {
      id: 'journee_voyage',
      label: 'Journée de voyage',
      desc: 'Transit logistique optimisé entre deux territoires ou continents.',
      blocks: [
        { start: '08:30', end: '11:30', category: 'voyage', title: 'Transit équipe & matériel', location: 'Route / Aéroport', priority: 'critical', notes: 'Convoi camions & passagers' },
        { start: '12:30', end: '14:00', category: 'arrivee', title: 'Arrivée & installation hôtel', location: 'Ville étape', priority: 'normal', notes: 'Check-in & briefing local' },
        { start: '15:00', end: '19:00', category: 'repos', title: 'Repos actif & récupération', location: 'Hôtel', priority: 'high', notes: 'Régénération voix & équipe' },
      ],
    },
    {
      id: 'jour_repos',
      label: 'Jour de repos',
      desc: 'Récupération vocale et physique indispensable entre séries intenses.',
      blocks: [
        { start: '10:30', end: '12:30', category: 'repos', title: 'Sommeil & hydratation vocale', location: 'Hôtel', priority: 'critical', notes: 'Zéro sollicitation vocale' },
        { start: '15:00', end: '17:00', category: 'preparation', title: 'Soins physiothérapeute & coach vocal', location: 'Loge / Spa', priority: 'high', notes: 'Récupération musculaire' },
        { start: '19:00', end: '21:30', category: 'repos', title: 'Soirée calme & visionnage rushes', location: 'Hôtel', priority: 'normal', notes: 'Ajustements mineurs setlist' },
      ],
    },
  ];

  var PRODUCTION_MODULES = [
    { key: 'screens', label: 'Écrans géants LED', costPerShow: 420, qualityBonus: 5, specBonus: 6 },
    { key: 'lighting', label: 'Lumières synchronisées', costPerShow: 320, qualityBonus: 4, specBonus: 5 },
    { key: 'vfx', label: 'Effets visuels & lasers', costPerShow: 380, qualityBonus: 4, specBonus: 6 },
    { key: 'scenography', label: 'Scénographie sur-mesure', costPerShow: 460, qualityBonus: 5, specBonus: 7 },
    { key: 'dancers', label: 'Troupe de danseurs', costPerShow: 390, qualityBonus: 4, specBonus: 6 },
    { key: 'musicians', label: 'Musiciens live & cuivres', costPerShow: 440, qualityBonus: 6, specBonus: 5 },
    { key: 'guests', label: 'Budget invités surprises', costPerShow: 500, qualityBonus: 5, specBonus: 6 },
    { key: 'medleys', label: 'Medleys & transitions DJ', costPerShow: 140, qualityBonus: 3, specBonus: 3 },
    { key: 'acousticSeq', label: 'Séquence acoustique centrale', costPerShow: 160, qualityBonus: 4, specBonus: 3 },
    { key: 'costumes', label: 'Changements de costumes', costPerShow: 240, qualityBonus: 3, specBonus: 4 },
    { key: 'soundSystem', label: 'Système son spatialisé', costPerShow: 360, qualityBonus: 6, specBonus: 4 },
    { key: 'sfx', label: 'Effets spéciaux / Pyro autorisée', costPerShow: 450, qualityBonus: 4, specBonus: 7 },
  ];

  var SETLIST_ACTS = [
    { id: 'ouverture', label: 'Ouverture' },
    { id: 'montee', label: 'Montée' },
    { id: 'climax', label: 'Climax' },
    { id: 'calme', label: 'Acoustique' },
    { id: 'rappel', label: 'Rappel' },
  ];

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!Number.isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  function parseTimeToMin(hhmm) {
    if (!hhmm || typeof hhmm !== 'string') return 0;
    var parts = hhmm.split(':');
    if (parts.length < 2) return 0;
    var h = clamp(toInt(parts[0], 0), 0, 23);
    var m = clamp(toInt(parts[1], 0), 0, 59);
    return h * 60 + m;
  }

  function formatMinToTime(totalMin) {
    var m = Math.round(totalMin) % 1440;
    if (m < 0) m += 1440;
    var h = Math.floor(m / 60);
    var mins = m % 60;
    return (h < 10 ? '0' : '') + h + ':' + (mins < 10 ? '0' : '') + mins;
  }

  function haversineKm(c1, c2) {
    if (!c1 || !c2) return 450;
    if (c1.id && c2.id && c1.id === c2.id) return 0;
    var lat1 = Number(c1.lat);
    var lng1 = Number(c1.lng);
    var lat2 = Number(c2.lat);
    var lng2 = Number(c2.lng);
    if (!Number.isFinite(lat1) || !Number.isFinite(lng1) || !Number.isFinite(lat2) || !Number.isFinite(lng2)) {
      return c1.continent === c2.continent ? 650 : 6200;
    }
    var toRad = function (deg) { return (deg * Math.PI) / 180; };
    var dLat = toRad(lat2 - lat1);
    var dLng = toRad(lng2 - lng1);
    var a =
      Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
    var c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return Math.round(6371 * c);
  }

  function getRegionalFameMap(tour, state) {
    var map = {};
    if (state && state.artist && state.artist.cityFame && typeof state.artist.cityFame === 'object') {
      Object.keys(state.artist.cityFame).forEach(function (k) {
        map[k] = toInt(state.artist.cityFame[k], 0);
      });
    }
    if (tour && tour.regionalFame && typeof tour.regionalFame === 'object') {
      Object.keys(tour.regionalFame).forEach(function (k) {
        map[k] = Math.max(map[k] || 0, toInt(tour.regionalFame[k], 0));
      });
    }
    return map;
  }

  function getCityFameScore(state, tour, cityObj) {
    if (!cityObj) return 10;
    var map = getRegionalFameMap(tour, state);
    var basePop = state && state.artist ? clamp(toInt(state.artist.popularity !== undefined ? state.artist.popularity : state.artist.hype, 10), 0, 100) : 10;
    var homeBonus = cityObj.continent === 'Europe' ? 10 : (cityObj.continent === 'Amérique du Nord' ? 6 : 2);
    var recorded = map[cityObj.id];
    if (typeof recorded === 'number' && recorded > 0) {
      return clamp(Math.round(recorded * 0.7 + basePop * 0.3), 1, 100);
    }
    return clamp(Math.round(basePop * 0.72 + homeBonus - (cityObj.costTier || 1) * 2), 2, 100);
  }

  function getVenueCategoryFromCap(cap) {
    if (cap >= 40000) return { id: 'stadium', label: 'Stade', prestigeBase: 90 };
    if (cap >= 12000) return { id: 'arena', label: 'Arena', prestigeBase: 76 };
    if (cap >= 4000) return { id: 'zenith', label: 'Zénith / Grande Salle', prestigeBase: 62 };
    if (cap >= 1500) return { id: 'theater', label: 'Théâtre / Hall', prestigeBase: 48 };
    return { id: 'club', label: 'Club', prestigeBase: 32 };
  }

  function resolveVenuePool(bridge, state) {
    if (bridge && typeof bridge.getAllCities === 'function') {
      var cities = bridge.getAllCities(state);
      var list = [];
      cities.forEach(function (city) {
        var vs = bridge.getVenuesForCity ? bridge.getVenuesForCity(state, city.id) : [];
        vs.forEach(function (v) {
          list.push({ city: city, venue: v });
        });
      });
      return { cities: cities, entries: list };
    }
    return { cities: [], entries: [] };
  }

  var VenueEngine = {
    getComparisonMatrix: function (bridge, state, tour, cityId) {
      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      var city = cities.find(function (c) { return c.id === cityId; }) || cities[0];
      if (!city) return [];
      var venues = bridge && bridge.getVenuesForCity ? bridge.getVenuesForCity(state, city.id) : [];
      var fame = getCityFameScore(state, tour, city);
      var fans = state && state.artist ? Math.max(0, toInt(state.artist.fans, 0)) : 0;
      var hype = state && state.artist ? clamp(toInt(state.artist.hype, 15), 0, 100) : 15;

      return venues.map(function (v, idx) {
        var cap = Math.max(250, toInt(v.capacity, 800));
        var scaleInfo = getVenueCategoryFromCap(cap);
        var rentalCost = Math.max(120, toInt(v.rentalCost, Math.round(cap * 0.42)));
        var recPrice = Math.max(18, toInt(v.recommendedPrice, 34));
        var demandRatio = clamp((fame * 0.55 + hype * 0.45 + Math.log10(Math.max(50, fans)) * 12) / (28 + Math.log10(cap) * 14), 0.18, 1.35);
        var estSales = Math.min(cap, Math.round(cap * clamp(demandRatio * 0.78, 0.18, 0.98)));
        var estGross = Math.round(estSales * recPrice * 1.12);
        var prestige = clamp(scaleInfo.prestigeBase + (city.costTier || 1) * 3 - idx * 2, 15, 99);
        var availSeed = ((city.id.length * 7 + idx * 13 + (state && state.artist ? state.artist.dayOffset : 1)) % 10);
        var availability = availSeed === 0 ? 'Tension forte' : (availSeed <= 3 ? 'Créneaux limités' : 'Disponible');
        var demandLabel = demandRatio >= 0.95 ? 'Très forte' : (demandRatio >= 0.65 ? 'Forte' : (demandRatio >= 0.42 ? 'Modérée' : 'Risque faible'));
        return {
          venueId: v.id,
          name: v.name,
          cityId: city.id,
          city: city.name,
          country: city.country,
          continent: city.continent,
          capacity: cap,
          showType: v.showType || scaleInfo.id,
          scaleLabel: scaleInfo.label,
          rentalCost: rentalCost,
          recommendedPrice: recPrice,
          prestige: prestige,
          demandScore: Math.round(demandRatio * 100),
          demandLabel: demandLabel,
          availability: availability,
          estSales: estSales,
          potentialRevenue: estGross,
          estNet: estGross - rentalCost - Math.round(cap * 0.18),
        };
      });
    },

    findCity: function (bridge, state, cityId) {
      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      return cities.find(function (c) { return c.id === cityId; }) || cities[0] || null;
    },
  };

  var RoutePlanner = {
    haversineKm: haversineKm,

    analyzeRoute: function (bridge, state, dates) {
      var list = Array.isArray(dates) ? dates.filter(function (d) { return d && d.status !== 'cancelled'; }) : [];
      var ordered = list.slice().sort(function (a, b) { return (a.dayOffset || 0) - (b.dayOffset || 0); });
      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      var byId = {};
      cities.forEach(function (c) { byId[c.id] = c; });

      var totalKm = 0;
      var longHauls = 0;
      var continentJumps = 0;
      var tightTurnarounds = 0;
      var segments = [];

      for (var i = 1; i < ordered.length; i++) {
        var prev = ordered[i - 1];
        var cur = ordered[i];
        var cPrev = byId[prev.cityId] || { id: prev.cityId, continent: prev.continent };
        var cCur = byId[cur.cityId] || { id: cur.cityId, continent: cur.continent };
        var km = haversineKm(cPrev, cCur);
        var gapDays = Math.max(0, (cur.dayOffset || 0) - (prev.dayOffset || 0));
        totalKm += km;
        if (km > 2500) longHauls += 1;
        if (prev.continent && cur.continent && prev.continent !== cur.continent) continentJumps += 1;
        if ((km > 1500 && gapDays < 2) || (km > 4500 && gapDays < 3)) tightTurnarounds += 1;
        segments.push({
          fromId: prev.id,
          toId: cur.id,
          fromCity: prev.city,
          toCity: cur.city,
          km: km,
          gapDays: gapDays,
          isTight: (km > 1500 && gapDays < 2) || (km > 4500 && gapDays < 3),
        });
      }

      var efficiency = ordered.length <= 1 ? 100 : clamp(Math.round(100 - continentJumps * 8 - tightTurnarounds * 12 - (totalKm / Math.max(1, ordered.length * 1600)) * 18), 22, 100);
      return {
        stopCount: ordered.length,
        totalKm: totalKm,
        longHauls: longHauls,
        continentJumps: continentJumps,
        tightTurnarounds: tightTurnarounds,
        efficiencyScore: efficiency,
        segments: segments,
      };
    },

    optimizeDates: function (bridge, state, tour) {
      if (!tour || !Array.isArray(tour.dates)) return { ok: false, msg: 'Aucune tournée active.' };
      var played = tour.dates.filter(function (d) { return d.status === 'played' || d.status === 'cancelled'; });
      var pending = tour.dates.filter(function (d) { return d.status !== 'played' && d.status !== 'cancelled'; });
      if (pending.length < 2) return { ok: false, msg: 'Ajoute au moins 2 dates à venir pour optimiser l’itinéraire.' };

      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      var byId = {};
      cities.forEach(function (c) { byId[c.id] = c; });

      var beforeStats = RoutePlanner.analyzeRoute(bridge, state, tour.dates);

      // Save sorted target dayOffsets so schedule slots keep logical progression
      var sortedSlots = pending.map(function (d) { return d.dayOffset; }).sort(function (a, b) { return a - b; });
      // Ensure minimum 1-2 day spacing on long hops during optimization
      var startAnchor = played.length > 0 ? played[played.length - 1] : null;
      var remaining = pending.slice();
      var orderedPending = [];
      var currentCity = startAnchor ? (byId[startAnchor.cityId] || startAnchor) : (byId[remaining[0].cityId] || remaining[0]);

      // Group nearest-neighbor with slight same-continent preference
      while (remaining.length > 0) {
        var bestIdx = 0;
        var bestCost = Infinity;
        for (var i = 0; i < remaining.length; i++) {
          var cand = remaining[i];
          var cObj = byId[cand.cityId] || cand;
          var dist = haversineKm(currentCity, cObj);
          var contPenalty = currentCity && cObj && currentCity.continent !== cObj.continent ? 2400 : 0;
          var score = dist + contPenalty;
          if (score < bestCost) {
            bestCost = score;
            bestIdx = i;
          }
        }
        var chosen = remaining.splice(bestIdx, 1)[0];
        orderedPending.push(chosen);
        currentCity = byId[chosen.cityId] || chosen;
      }

      // Reassign dayOffsets smoothly preserving start day & minimum sensible gaps
      var cursorDay = sortedSlots[0];
      for (var k = 0; k < orderedPending.length; k++) {
        var stop = orderedPending[k];
        if (k === 0) {
          stop.dayOffset = cursorDay;
        } else {
          var prevStop = orderedPending[k - 1];
          var dKm = haversineKm(byId[prevStop.cityId] || prevStop, byId[stop.cityId] || stop);
          var minGap = dKm === 0 ? 1 : (dKm > 3800 ? 3 : (dKm > 950 ? 2 : 1));
          var wantedSlot = sortedSlots[k] !== undefined ? sortedSlots[k] : (cursorDay + minGap);
          cursorDay = Math.max(cursorDay + minGap, wantedSlot);
          stop.dayOffset = cursorDay;
        }
      }

      tour.dates = played.concat(orderedPending);
      var afterStats = RoutePlanner.analyzeRoute(bridge, state, tour.dates);
      var savedKm = Math.max(0, beforeStats.totalKm - afterStats.totalKm);

      return {
        ok: true,
        beforeKm: beforeStats.totalKm,
        afterKm: afterStats.totalKm,
        savedKm: savedKm,
        efficiencyAfter: afterStats.efficiencyScore,
        msg: savedKm > 0
          ? 'Itinéraire optimisé : -' + savedKm.toLocaleString('fr-FR') + ' km économisés (score route ' + afterStats.efficiencyScore + '/100).'
          : 'Itinéraire trié par zones géographiques (score route ' + afterStats.efficiencyScore + '/100).',
      };
    },
  };

  function cloneBlocks(blocks) {
    if (!Array.isArray(blocks)) return [];
    return blocks.map(function (b, idx) {
      return {
        id: b.id || ('blk_' + Date.now() + '_' + idx + '_' + Math.floor(Math.random() * 999)),
        start: b.start || '12:00',
        end: b.end || '13:00',
        category: b.category || 'preparation',
        title: b.title || 'Bloc planning',
        location: b.location || '',
        priority: b.priority || 'normal',
        notes: b.notes || '',
      };
    });
  }

  var ScheduleEngine = {
    getCategoryMeta: function (catId) {
      return SCHEDULE_CATEGORIES.find(function (c) { return c.id === catId; }) || SCHEDULE_CATEGORIES[5];
    },

    getTemplates: function () {
      return SCHEDULE_TEMPLATES;
    },

    ensureScheduleStore: function (tour) {
      if (!tour) return null;
      if (!tour.scheduleTemplates || typeof tour.scheduleTemplates !== 'object') {
        tour.scheduleTemplates = {};
      }
      if (!tour.scheduleTemplates.defaultPreset) {
        tour.scheduleTemplates.defaultPreset = 'concert_standard';
      }
      if (!tour.scheduleTemplates.presets || typeof tour.scheduleTemplates.presets !== 'object') {
        tour.scheduleTemplates.presets = {};
      }
      if (!tour.scheduleTemplates.presets.concert_standard) {
        tour.scheduleTemplates.presets.concert_standard = cloneBlocks(SCHEDULE_TEMPLATES[0].blocks);
      }
      if (!tour.scheduleOverrides || typeof tour.scheduleOverrides !== 'object') {
        tour.scheduleOverrides = {};
      }
      return tour.scheduleTemplates;
    },

    getBlocksForDate: function (tour, dateId) {
      if (!tour) return cloneBlocks(SCHEDULE_TEMPLATES[0].blocks);
      ScheduleEngine.ensureScheduleStore(tour);
      if (dateId && Array.isArray(tour.scheduleOverrides[dateId])) {
        return cloneBlocks(tour.scheduleOverrides[dateId]).sort(function (a, b) {
          return parseTimeToMin(a.start) - parseTimeToMin(b.start);
        });
      }
      var dateObj = dateId && Array.isArray(tour.dates) ? tour.dates.find(function (d) { return d.id === dateId; }) : null;
      var presetKey = (dateObj && dateObj.schedulePresetId) || tour.scheduleTemplates.defaultPreset || 'concert_standard';
      var baseBlocks = tour.scheduleTemplates.presets[presetKey];
      if (!Array.isArray(baseBlocks)) {
        var tpl = SCHEDULE_TEMPLATES.find(function (t) { return t.id === presetKey; }) || SCHEDULE_TEMPLATES[0];
        baseBlocks = tpl.blocks;
      }
      return cloneBlocks(baseBlocks).sort(function (a, b) {
        return parseTimeToMin(a.start) - parseTimeToMin(b.start);
      });
    },

    saveBlocksForDate: function (tour, dateId, blocks, asDefault) {
      if (!tour) return;
      ScheduleEngine.ensureScheduleStore(tour);
      var sorted = cloneBlocks(blocks).sort(function (a, b) {
        return parseTimeToMin(a.start) - parseTimeToMin(b.start);
      });
      if (asDefault || !dateId) {
        var pKey = tour.scheduleTemplates.defaultPreset || 'concert_standard';
        tour.scheduleTemplates.presets[pKey] = sorted;
        if (dateId && tour.scheduleOverrides[dateId]) delete tour.scheduleOverrides[dateId];
      } else {
        tour.scheduleOverrides[dateId] = sorted;
      }
    },

    applyTemplateToDate: function (tour, dateId, templateKey, applyMode) {
      if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
      ScheduleEngine.ensureScheduleStore(tour);
      var tpl = SCHEDULE_TEMPLATES.find(function (t) { return t.id === templateKey; }) || SCHEDULE_TEMPLATES[0];
      var fresh = cloneBlocks(tpl.blocks);
      tour.scheduleTemplates.presets[tpl.id] = cloneBlocks(fresh);

      if (applyMode === 'all_remaining') {
        (tour.dates || []).forEach(function (d) {
          if (d.status !== 'played' && d.status !== 'cancelled') {
            d.schedulePresetId = tpl.id;
            if (tour.scheduleOverrides[d.id]) delete tour.scheduleOverrides[d.id];
          }
        });
        tour.scheduleTemplates.defaultPreset = tpl.id;
        return { ok: true, msg: 'Modèle « ' + tpl.label + ' » appliqué à toutes les dates restantes.' };
      }

      if (dateId) {
        tour.scheduleOverrides[dateId] = fresh;
        var dObj = (tour.dates || []).find(function (d) { return d.id === dateId; });
        if (dObj) dObj.schedulePresetId = tpl.id;
      } else {
        tour.scheduleTemplates.defaultPreset = tpl.id;
      }
      return { ok: true, msg: 'Modèle « ' + tpl.label + ' » chargé.' };
    },

    shiftBlocks: function (blocks, deltaMin, fromBlockIndex) {
      var startIdx = typeof fromBlockIndex === 'number' ? fromBlockIndex : 0;
      return cloneBlocks(blocks).map(function (b, idx) {
        if (idx < startIdx) return b;
        var s = parseTimeToMin(b.start) + deltaMin;
        var e = parseTimeToMin(b.end) + deltaMin;
        return Object.assign({}, b, {
          start: formatMinToTime(s),
          end: formatMinToTime(e),
        });
      });
    },

    syncConcertWithSetlist: function (tour, dateId, setlistDurationMin) {
      if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
      var blocks = ScheduleEngine.getBlocksForDate(tour, dateId);
      var concertIdx = blocks.findIndex(function (b) { return b.category === 'concert_principal'; });
      if (concertIdx === -1) {
        return { ok: false, msg: 'Ajoute un bloc Concert principal au planning pour synchroniser.' };
      }
      var dur = clamp(toInt(setlistDurationMin, 90), 25, 260);
      var target = blocks[concertIdx];
      var sMin = parseTimeToMin(target.start);
      target.end = formatMinToTime(sMin + dur);
      target.notes = 'Durée synchronisée avec setlist (' + dur + ' min)';
      ScheduleEngine.saveBlocksForDate(tour, dateId, blocks, false);
      return { ok: true, msg: 'Concert principal ajusté à ' + dur + ' min (' + target.start + ' → ' + target.end + ').' };
    },

    batchCopyToScope: function (tour, sourceDateId, scope, filterCountry) {
      if (!tour || !Array.isArray(tour.dates)) return { ok: false, count: 0, msg: 'Aucune date disponible.' };
      var sourceBlocks = ScheduleEngine.getBlocksForDate(tour, sourceDateId);
      var count = 0;
      tour.dates.forEach(function (d) {
        if (d.id === sourceDateId || d.status === 'played' || d.status === 'cancelled') return;
        if (scope === 'country' && filterCountry && d.country !== filterCountry) return;
        if (scope === 'same_type') {
          var src = tour.dates.find(function (x) { return x.id === sourceDateId; });
          if (src && src.showType !== d.showType) return;
        }
        tour.scheduleOverrides[d.id] = cloneBlocks(sourceBlocks);
        count += 1;
      });
      return {
        ok: count > 0,
        count: count,
        msg: count > 0 ? 'Planning copié sur ' + count + ' date(s).' : 'Aucune autre date éligible trouvée.',
      };
    },

    evaluateSchedule: function (blocks, setlistDurationMin, prevLegKm) {
      var sorted = cloneBlocks(blocks).sort(function (a, b) {
        return parseTimeToMin(a.start) - parseTimeToMin(b.start);
      });
      var warnings = [];
      var overlaps = 0;
      var shortBlocks = 0;
      var hasSoundcheck = false;
      var hasDoors = false;
      var hasConcert = false;
      var hasRestOrPrep = false;
      var hasTravelOrArrival = false;
      var concertDurMin = 0;
      var minStart = 1440;
      var maxEnd = 0;

      for (var i = 0; i < sorted.length; i++) {
        var cur = sorted[i];
        var s = parseTimeToMin(cur.start);
        var e = parseTimeToMin(cur.end);
        if (e <= s) e += 1440;
        var dur = e - s;
        if (s < minStart) minStart = s;
        if (e > maxEnd) maxEnd = e;

        if (dur < 10) {
          shortBlocks += 1;
          warnings.push('Créneau très court (' + cur.title + ' : ' + dur + ' min).');
        }
        if (cur.category === 'balance_son' || cur.category === 'repetition') hasSoundcheck = true;
        if (cur.category === 'ouverture_portes') hasDoors = true;
        if (cur.category === 'concert_principal') {
          hasConcert = true;
          concertDurMin += dur;
        }
        if (cur.category === 'repos' || cur.category === 'preparation') hasRestOrPrep = true;
        if (cur.category === 'voyage' || cur.category === 'arrivee') hasTravelOrArrival = true;

        if (i > 0) {
          var prev = sorted[i - 1];
          var ps = parseTimeToMin(prev.start);
          var pe = parseTimeToMin(prev.end);
          if (pe <= ps) pe += 1440;
          if (s < pe && prev.category !== 'ouverture_portes' && cur.category !== 'preparation') {
            overlaps += 1;
            warnings.push('Chevauchement : ' + prev.title + ' (' + prev.end + ') / ' + cur.title + ' (' + cur.start + ').');
          }
        }
      }

      if (!hasSoundcheck && hasConcert) {
        warnings.push('Aucune balance son ou répétition planifiée avant le concert.');
      }
      if (!hasRestOrPrep && sorted.length > 0) {
        warnings.push('Aucun bloc préparation ou repos pour préserver l’artiste.');
      }
      if (prevLegKm && prevLegKm > 600 && !hasTravelOrArrival) {
        warnings.push('Long trajet (' + prevLegKm + ' km) sans créneau Voyage/Arrivée.');
      }
      if (setlistDurationMin && hasConcert && concertDurMin > 0 && Math.abs(concertDurMin - setlistDurationMin) > 20) {
        warnings.push('Durée concert (' + concertDurMin + ' min) décalée par rapport à la setlist (' + setlistDurationMin + ' min).');
      }
      var daySpanMin = sorted.length > 0 ? (maxEnd - minStart) : 0;
      if (daySpanMin > 960) {
        warnings.push('Journée extrêmement chargée (' + Math.round(daySpanMin / 60) + 'h amplitude).');
      }

      var score = 52;
      if (sorted.length >= 4) score += 10;
      if (hasSoundcheck) score += 14;
      if (hasDoors) score += 7;
      if (hasConcert) score += 10;
      if (hasRestOrPrep) score += 7;
      if (prevLegKm && prevLegKm <= 600) score += 4;
      else if (hasTravelOrArrival) score += 4;

      score -= overlaps * 10;
      score -= shortBlocks * 5;
      if (daySpanMin > 960) score -= 8;
      if (setlistDurationMin && hasConcert && Math.abs(concertDurMin - setlistDurationMin) > 20) score -= 6;
      if (sorted.length === 0) score = 20;

      score = clamp(Math.round(score), 15, 100);
      var statusLabel = score >= 85 ? 'Optimal' : (score >= 68 ? 'Solide' : (score >= 50 ? 'Perfectible' : 'Désorganisé'));
      return {
        score: score,
        statusLabel: statusLabel,
        overlaps: overlaps,
        warnings: warnings.slice(0, 6),
        concertDurMin: concertDurMin,
        daySpanHours: Number((daySpanMin / 60).toFixed(1)),
        checklist: {
          hasSoundcheck: hasSoundcheck,
          hasDoors: hasDoors,
          hasConcert: hasConcert,
          hasRestOrPrep: hasRestOrPrep,
          hasTravelOrArrival: hasTravelOrArrival,
        },
      };
    },
  };

  var SetlistEngine = {
    MIN_SONGS: 8,
    MAX_SONGS: 50,

    getCatalogSongs: function (state) {
      var list = state && Array.isArray(state.songs) ? state.songs : [];
      var released = list.filter(function (s) { return s && s.released; });
      if (released.length >= SetlistEngine.MIN_SONGS) return released;
      // Include unreleased finished/studio songs so user can plan setlists up to 8-50 even early if needed
      var others = list.filter(function (s) { return s && !s.released; });
      return released.concat(others);
    },

    buildDefaultEntries: function (state, countWanted) {
      var songs = SetlistEngine.getCatalogSongs(state).slice().sort(function (a, b) {
        return (b.totalStreams || 0) - (a.totalStreams || 0);
      });
      var cap = clamp(toInt(countWanted, 12), SetlistEngine.MIN_SONGS, SetlistEngine.MAX_SONGS);
      var picks = songs.slice(0, Math.min(cap, songs.length));
      var total = picks.length;
      return picks.map(function (s, idx) {
        var ratio = total <= 1 ? 0 : idx / (total - 1);
        var act = ratio < 0.16 ? 'ouverture' : (ratio < 0.5 ? 'montee' : (ratio < 0.72 ? 'climax' : (ratio < 0.86 ? 'calme' : 'rappel')));
        return {
          uid: 'sl_' + idx + '_' + s.id,
          songId: s.id,
          act: act,
          acoustic: act === 'calme',
          medley: false,
          transitionMin: act === 'climax' ? 2 : 1,
        };
      });
    },

    ensureSetlistStore: function (tour, state) {
      if (!tour) return;
      if (!Array.isArray(tour.setlistSongIds)) tour.setlistSongIds = [];
      if (!Array.isArray(tour.setlistEntries) || tour.setlistEntries.length === 0) {
        if (tour.setlistSongIds.length > 0) {
          var len = tour.setlistSongIds.length;
          tour.setlistEntries = tour.setlistSongIds.slice(0, SetlistEngine.MAX_SONGS).map(function (sid, idx) {
            var ratio = len <= 1 ? 0 : idx / (len - 1);
            var act = ratio < 0.16 ? 'ouverture' : (ratio < 0.5 ? 'montee' : (ratio < 0.72 ? 'climax' : (ratio < 0.86 ? 'calme' : 'rappel')));
            return {
              uid: 'sl_' + idx + '_' + sid,
              songId: sid,
              act: (tour.setlistActs && tour.setlistActs[sid]) || act,
              acoustic: act === 'calme',
              medley: false,
              transitionMin: 1,
            };
          });
        } else {
          tour.setlistEntries = SetlistEngine.buildDefaultEntries(state, 12);
          tour.setlistSongIds = tour.setlistEntries.map(function (e) { return e.songId; });
        }
      }
      if (!Array.isArray(tour.setlistPresets) || tour.setlistPresets.length === 0) {
        tour.setlistPresets = [
          {
            id: 'slp_main',
            name: 'Setlist Principale',
            entries: tour.setlistEntries.slice(),
          },
        ];
      }
      if (!tour.setlistOverrides || typeof tour.setlistOverrides !== 'object') {
        tour.setlistOverrides = {};
      }
    },

    getEntriesForDate: function (tour, dateId, state) {
      if (!tour) return [];
      SetlistEngine.ensureSetlistStore(tour, state);
      if (dateId && Array.isArray(tour.setlistOverrides[dateId])) {
        return tour.setlistOverrides[dateId].map(function (e) { return Object.assign({}, e); });
      }
      var dateObj = dateId && Array.isArray(tour.dates) ? tour.dates.find(function (d) { return d.id === dateId; }) : null;
      if (dateObj && dateObj.setlistPresetId) {
        var preset = tour.setlistPresets.find(function (p) { return p.id === dateObj.setlistPresetId; });
        if (preset && Array.isArray(preset.entries)) {
          return preset.entries.map(function (e) { return Object.assign({}, e); });
        }
      }
      return tour.setlistEntries.map(function (e) { return Object.assign({}, e); });
    },

    saveEntriesForDate: function (tour, dateId, entries, applyToAllRemaining) {
      if (!tour) return;
      var capped = (entries || []).slice(0, SetlistEngine.MAX_SONGS).map(function (e, idx) {
        return Object.assign({}, e, { uid: e.uid || ('sl_' + Date.now() + '_' + idx) });
      });
      if (applyToAllRemaining || !dateId) {
        tour.setlistEntries = capped;
        tour.setlistSongIds = capped.map(function (e) { return e.songId; });
        var actsMap = {};
        capped.forEach(function (e) { actsMap[e.songId] = e.act || 'montee'; });
        tour.setlistActs = actsMap;
        if (tour.setlistPresets && tour.setlistPresets[0]) {
          tour.setlistPresets[0].entries = capped.map(function (e) { return Object.assign({}, e); });
        }
        if (applyToAllRemaining && tour.setlistOverrides) {
          (tour.dates || []).forEach(function (d) {
            if (d.status !== 'played' && d.status !== 'cancelled' && tour.setlistOverrides[d.id]) {
              delete tour.setlistOverrides[d.id];
            }
          });
        }
      } else {
        tour.setlistOverrides[dateId] = capped;
      }
    },

    computeMetrics: function (entries, state, productionConfig) {
      var list = Array.isArray(entries) ? entries : [];
      var songsById = {};
      var allSongs = state && Array.isArray(state.songs) ? state.songs : [];
      allSongs.forEach(function (s) { songsById[s.id] = s; });

      var catalogAvail = SetlistEngine.getCatalogSongs(state).length;
      var songsDurationSec = 0;
      var transitionMin = 0;
      var qualitySum = 0;
      var actCounts = { ouverture: 0, montee: 0, climax: 0, calme: 0, rappel: 0 };

      list.forEach(function (e) {
        var s = songsById[e.songId];
        var baseDur = s && s.durationSec ? toInt(s.durationSec, 190) : 190;
        var effDur = e.medley ? Math.round(baseDur * 0.58) : baseDur;
        songsDurationSec += effDur;
        transitionMin += toInt(e.transitionMin, 1);
        qualitySum += s ? toInt(s.quality, 55) : 55;
        if (actCounts[e.act] !== undefined) actCounts[e.act] += 1;
      });

      var count = list.length;
      var intermissions = count >= 34 ? 2 : (count >= 20 ? 1 : 0);
      var intermissionMin = intermissions * 8;
      var totalDurationMin = Math.max(0, Math.round(songsDurationSec / 60 + transitionMin + intermissionMin));

      var acousticReduction = list.filter(function (e) { return e.acoustic; }).length * 0.6;
      var medleyReduction = list.filter(function (e) { return e.medley; }).length * 0.5;
      var vocalFatigueLoad = clamp(Math.round(6 + count * 0.85 - acousticReduction - medleyReduction), 4, 48);
      var prodModules = productionConfig ? Object.keys(productionConfig).filter(function (k) { return !!productionConfig[k]; }).length : 2;
      var productionLoad = clamp(Math.round(18 + count * 1.15 + prodModules * 4), 10, 100);
      var overtimeRiskPct = count <= 18 ? 4 : (count <= 28 ? 14 : (count <= 38 ? 28 : 44));

      var hasStart = actCounts.ouverture > 0;
      var hasPeak = actCounts.climax > 0;
      var hasEncore = actCounts.rappel > 0;
      var avgQ = count > 0 ? Math.round(qualitySum / count) : 40;
      var countScore = count >= 8 && count <= 50 ? 28 : (count > 0 ? Math.round((count / 8) * 18) : 0);
      var structBonus = (hasStart ? 8 : 0) + (hasPeak ? 8 : 0) + (hasEncore ? 8 : 0) + (actCounts.calme > 0 ? 4 : 0);
      var marathonPenalty = count > 40 ? (count - 40) * 0.8 : 0;
      var flowScore = clamp(Math.round(countScore + structBonus + avgQ * 0.44 - marathonPenalty), 15, 100);

      var isValid = count <= SetlistEngine.MAX_SONGS && (catalogAvail < SetlistEngine.MIN_SONGS ? count >= Math.min(1, catalogAvail) : count >= SetlistEngine.MIN_SONGS);
      var meetsStrictMin = count >= SetlistEngine.MIN_SONGS;

      var statusLabel = !meetsStrictMin
        ? (catalogAvail < SetlistEngine.MIN_SONGS ? 'Catalogue limité (' + catalogAvail + ' titres dispo)' : 'Minimum 8 titres requis')
        : (count <= 14 ? 'Set Serré' : (count <= 24 ? 'Set Standard' : (count <= 35 ? 'Grand Show' : 'Marathon Légendaire')));

      return {
        count: count,
        catalogAvail: catalogAvail,
        isValid: isValid,
        meetsStrictMin: meetsStrictMin,
        meetsMax: count <= SetlistEngine.MAX_SONGS,
        totalDurationMin: totalDurationMin,
        songsDurationMin: Math.round(songsDurationSec / 60),
        intermissions: intermissions,
        vocalFatigueLoad: vocalFatigueLoad,
        productionLoad: productionLoad,
        overtimeRiskPct: overtimeRiskPct,
        flowScore: flowScore,
        avgSongQuality: avgQ,
        actCounts: actCounts,
        statusLabel: statusLabel,
      };
    },
  };

  var ShowEngine = {
    ensureShowConfig: function (tour, at) {
      var defaultCfg = {
        screens: false,
        lighting: true,
        vfx: false,
        scenography: false,
        dancers: false,
        musicians: true,
        guests: false,
        medleys: true,
        acousticSeq: false,
        costumes: false,
        soundSystem: true,
        sfx: false,
      };
      if (tour) {
        if (!tour.productionConfig || typeof tour.productionConfig !== 'object') {
          tour.productionConfig = Object.assign({}, defaultCfg);
        }
        if (typeof tour.artisticDirection !== 'string') {
          tour.artisticDirection = (at && at.concept && at.concept.artisticConcept) || 'Scénographie immersive et narration musicale progressive';
        }
      }
      return tour ? tour.productionConfig : defaultCfg;
    },

    computeProductionSummary: function (prodConfig, tour) {
      var cfg = prodConfig || {};
      var costPerShow = 0;
      var qualityBonus = 0;
      var spectacleBonus = 0;
      var enabledKeys = [];

      PRODUCTION_MODULES.forEach(function (m) {
        if (cfg[m.key]) {
          costPerShow += m.costPerShow;
          qualityBonus += m.qualityBonus;
          spectacleBonus += m.specBonus;
          enabledKeys.push(m.key);
        }
      });

      var crewCount = tour && tour.pro && Array.isArray(tour.pro.crew) ? tour.pro.crew.length : 0;
      var showLevelScore = clamp(Math.round(30 + qualityBonus * 1.35 + crewCount * 4), 20, 100);
      return {
        costPerShow: costPerShow,
        qualityBonus: qualityBonus,
        spectacleBonus: spectacleBonus,
        enabledCount: enabledKeys.length,
        showLevelScore: showLevelScore,
      };
    },

    ensureMovieProject: function (tour, at) {
      var base = {
        enabled: false,
        filmName: (tour && tour.name ? tour.name + ' — Le Film' : 'Concert Film Officiel'),
        filmedDateIds: [],
        productionTier: 'docu_light', // docu_light | cinema_4k | imax_world
        audiovisualBudget: 1800,
        releaseStrategy: 'streaming_platform', // streaming_platform | festival_premiere | cinema_event
        released: false,
        revenueGenerated: 0,
        hypeGenerated: 0,
        fansGenerated: 0,
      };
      if (tour) {
        if (!tour.movieProject || typeof tour.movieProject !== 'object') {
          tour.movieProject = Object.assign({}, base);
        } else {
          tour.movieProject = Object.assign({}, base, tour.movieProject);
          if (!Array.isArray(tour.movieProject.filmedDateIds)) tour.movieProject.filmedDateIds = [];
        }
        return tour.movieProject;
      }
      if (at && at.movie) {
        if (!at.movie.project || typeof at.movie.project !== 'object') {
          at.movie.project = Object.assign({}, base);
        }
        return at.movie.project;
      }
      return base;
    },
  };

  global.StarzTourData = {
    TOUR_TYPES: TOUR_TYPES,
    TOUR_PHASES: TOUR_PHASES,
    MANAGEMENT_MODES: MANAGEMENT_MODES,
    TICKET_CATEGORIES: TICKET_CATEGORIES,
    SCHEDULE_CATEGORIES: SCHEDULE_CATEGORIES,
    SCHEDULE_TEMPLATES: SCHEDULE_TEMPLATES,
    PRODUCTION_MODULES: PRODUCTION_MODULES,
    SETLIST_ACTS: SETLIST_ACTS,
    parseTimeToMin: parseTimeToMin,
    formatMinToTime: formatMinToTime,
    haversineKm: haversineKm,
    getCityFameScore: getCityFameScore,
    getVenueCategoryFromCap: getVenueCategoryFromCap,
    resolveVenuePool: resolveVenuePool,
    VenueEngine: VenueEngine,
    RoutePlanner: RoutePlanner,
    ScheduleEngine: ScheduleEngine,
    SetlistEngine: SetlistEngine,
    ShowEngine: ShowEngine,
  };
})(typeof window !== 'undefined' ? window : globalThis);
