(function (global) {
  'use strict';

  var SINGLE_CHARTS = [
    { id: 'hot100', name: 'AllCharts Hot 100', short: 'Hot 100', desc: 'Classement référence pondéré : streams (50%), radio (25%), ventes digitales (15%) et viralité (10%).' },
    { id: 'global200', name: 'Global 200', short: 'Global 200', desc: 'Performances internationales pondérées selon la présence mondiale.' },
    { id: 'streaming', name: 'Streaming Songs', short: 'Streaming', desc: 'Titres les plus écoutés de la semaine sur Alltify.' },
    { id: 'sales', name: 'Digital Sales', short: 'Ventes', desc: 'Téléchargements et achats directs de singles.' },
    { id: 'radio', name: 'Radio Songs', short: 'Radio', desc: 'Titres les plus diffusés sur le réseau AllRadio.' },
    { id: 'viral', name: 'Viral Songs', short: 'Viral', desc: 'Titres en plus forte accélération sociale (AllTok / AllX / Snap Starz).' },
    { id: 'emerging', name: 'Emerging Artists', short: 'Émergents', desc: 'Nouveaux talents en forte progression cette semaine.' },
  ];

  var ALBUM_CHARTS = [
    { id: 'alb200', name: 'AllCharts 200', short: 'Top 200', desc: 'Classement officiel des albums, EP et mixtapes.' },
    { id: 'alb_stream', name: 'Top Streaming Albums', short: 'Streaming', desc: 'Projets cumulant le plus d’écoutes hebdomadaires.' },
    { id: 'alb_sales', name: 'Top Selling Albums', short: 'Ventes', desc: 'Ventes physiques, vinyles et digitales.' },
    { id: 'alb_new', name: 'Top New Albums', short: 'Nouveautés', desc: 'Meilleures sorties récentes.' },
    { id: 'alb_rnb', name: 'Top R&B Albums', short: 'R&B', desc: 'Sélection officielle R&B & Soul.' },
    { id: 'alb_rap', name: 'Top Rap Albums', short: 'Rap', desc: 'Sélection officielle Rap, Trap & Hip-Hop.' },
    { id: 'alb_pop', name: 'Top Pop Albums', short: 'Pop', desc: 'Sélection officielle Pop & Synth-Pop.' },
    { id: 'alb_intl', name: 'Top International Albums', short: 'International', desc: 'Albums rayonnant au-delà des frontières.' },
  ];

  var DEAL_TYPES = [
    { id: 'recording', label: 'Contrat d’enregistrement' },
    { id: 'distribution', label: 'Distribution musicale' },
    { id: 'license', label: 'Accord de licence' },
    { id: 'production', label: 'Contrat de production' },
    { id: 'collab', label: 'Collaboration commerciale' },
    { id: 'sponsor', label: 'Accord de sponsoring' },
    { id: 'promo', label: 'Prestation promotionnelle' },
    { id: 'partner', label: 'Partenariat professionnel' },
    { id: 'intl_dist', label: 'Distribution internationale' },
  ];

  var DEAL_MARKETPLACE = [
    { id: 'mkt_1', kind: 'distribution', partner: 'Horizon Records', title: 'Distribution Europe & Playlists Alltify', baseAmount: 18500, revSharePct: 18, durationWeeks: 16, obligations: 'Exclusivité distribution numérique Europe · 1 projet minimum.' },
    { id: 'mkt_2', kind: 'license', partner: 'Lumière Cinéma', title: 'Licence Bande Originale Long-Métrage', baseAmount: 14000, revSharePct: 10, durationWeeks: 24, obligations: 'Utilisation non-exclusive d’un titre au générique et bande-annonce.' },
    { id: 'mkt_3', kind: 'production', partner: 'Chrome Sound Lab', title: 'Co-production Série Studio (4 titres)', baseAmount: 11200, revSharePct: 12, durationWeeks: 10, obligations: 'Livraison de 4 maquettes masterisées sous 10 semaines.' },
    { id: 'mkt_4', kind: 'sponsor', partner: 'Volt Festivals', title: 'Sponsoring Officiel Scène Été', baseAmount: 22000, revSharePct: 0, durationWeeks: 12, obligations: 'Présence scénique et visibilité logo sur AllTicket.' },
    { id: 'mkt_5', kind: 'intl_dist', partner: 'Tokyo Beat Network', title: 'Pacte Distribution Asie-Pacifique', baseAmount: 28000, revSharePct: 22, durationWeeks: 20, obligations: 'Campagne de lancement Japon & Corée avec traductions promo.' },
    { id: 'mkt_6', kind: 'collab', partner: 'Atlas Publishing', title: 'Co-édition Catalogue & Sync Pub', baseAmount: 16500, revSharePct: 15, durationWeeks: 26, obligations: 'Placement catalogue auprès des agences publicitaires européennes.' },
    { id: 'mkt_7', kind: 'promo', partner: 'Pulse Live Group', title: 'Showcase Privé VIP Paris', baseAmount: 9800, revSharePct: 0, durationWeeks: 4, obligations: 'Performance acoustique de 35 minutes devant les partenaires.' },
    { id: 'mkt_8', kind: 'recording', partner: 'Aura Sound Group', title: 'Avance Album Signature (1 projet)', baseAmount: 42000, revSharePct: 24, durationWeeks: 30, obligations: 'Livraison d’un album 10 titres · Masters partagés 50/50.' },
    { id: 'mkt_9', kind: 'partner', partner: 'Kinetix Culture', title: 'Partenariat Capsule Collector', baseAmount: 15400, revSharePct: 14, durationWeeks: 14, obligations: 'Édition limitée vinyle + textile co-signée.' },
  ];

  var RADIO_STATIONS_V2 = [
    { id: 'rad_star_fm', code: 'ST', name: 'Star FM 98.4', freq: '98.4', country: 'France', city: 'Paris', genre: 'Pop', reach: 4200000, color: '#e11d48', type: 'National', pop: 96, rank: 1, fee: 1200, minPop: 15, schedule: 'Rotation Top 20 · 07h–23h', editorial: 'La station pop numéro 1 en France, orientée hits grand public et nouveautés fortes.' },
    { id: 'rad_urban_wave', code: 'UW', name: 'Urban Wave 102.7', freq: '102.7', country: 'France', city: 'Paris', genre: 'Rap', reach: 3600000, color: '#f59e0b', type: 'National', pop: 93, rank: 2, fee: 1100, minPop: 12, schedule: 'Prime Rap · 16h–02h', editorial: 'Référence rap, trap et cultures urbaines francophones.' },
    { id: 'rad_nova_pulse', code: 'NP', name: 'Nova Pulse', freq: '101.5', country: 'France', city: 'Lyon', genre: 'Dance', reach: 1850000, color: '#8b5cf6', type: 'Culturel', pop: 84, rank: 6, fee: 750, minPop: 5, schedule: 'Sélection Découvertes · 20h–01h', editorial: 'Défricheur électro, indie et fusions audacieuses.' },
    { id: 'rad_velvet_rnb', code: 'VR', name: 'Velvet 91.6', freq: '91.6', country: 'France', city: 'Marseille', genre: 'R&B', reach: 2150000, color: '#6366f1', type: 'Thématique', pop: 86, rank: 5, fee: 850, minPop: 8, schedule: 'Nocturnes Soul · 21h–03h', editorial: 'Voix feutrées, R&B contemporain et ballades nocturnes.' },
    { id: 'rad_jazz_atelier', code: 'JA', name: 'Atelier Jazz 89.9', freq: '89.9', country: 'France', city: 'Bordeaux', genre: 'Jazz', reach: 940000, color: '#0d9488', type: 'Culturel', pop: 76, rank: 10, fee: 550, minPop: 0, schedule: 'Sessions Live · 18h–23h', editorial: 'Jazz moderne, néo-soul et instrumentations organiques.' },
    { id: 'rad_rock_line', code: 'RL', name: 'RockLine 104.3', freq: '104.3', country: 'Belgique', city: 'Bruxelles', genre: 'Rock', reach: 1620000, color: '#dc2626', type: 'National', pop: 80, rank: 8, fee: 800, minPop: 8, schedule: 'Drive Guitare · 17h–22h', editorial: 'Rock alternatif, indie électrique et live sessions.' },
    { id: 'rad_london_air', code: 'LA', name: 'London Air 1', freq: '97.2', country: 'Royaume-Uni', city: 'Londres', genre: 'Pop', reach: 6400000, color: '#0284c7', type: 'International', pop: 97, rank: 1, fee: 2400, minPop: 28, schedule: 'UK Top 40 · 24/7', editorial: 'Premières mondiales britanniques et pop internationale.' },
    { id: 'rad_ny_hot', code: 'NY', name: 'NYC Sound 105.1', freq: '105.1', country: 'États-Unis', city: 'New York', genre: 'Rap', reach: 8900000, color: '#ec4899', type: 'International', pop: 99, rank: 1, fee: 3200, minPop: 35, schedule: 'NYC Drive · 15h–22h', editorial: 'La fréquence hip-hop & R&B la plus influente d’Amérique du Nord.' },
    { id: 'rad_afro_gold', code: 'AG', name: 'AfroGold Radio', freq: '94.9', country: 'Nigeria', city: 'Lagos', genre: 'Afrobeats', reach: 5200000, color: '#eab308', type: 'International', pop: 92, rank: 3, fee: 1650, minPop: 14, schedule: 'Lagos–Paris Nonstop', editorial: 'Le pont officiel Afrobeats, Amapiano et pop africaine.' },
    { id: 'rad_tokyo_beat', code: 'TB', name: 'Tokyo Beat FM', freq: '81.3', country: 'Japon', city: 'Tokyo', genre: 'Dance', reach: 5100000, color: '#14b8a6', type: 'International', pop: 90, rank: 4, fee: 2200, minPop: 24, schedule: 'Shibuya Late Night', editorial: 'Pop futuriste, électro et collaborations internationales.' },
    { id: 'rad_berlin_club', code: 'BC', name: 'Berlin Pulse 99.1', freq: '99.1', country: 'Allemagne', city: 'Berlin', genre: 'Dance', reach: 3100000, color: '#3b82f6', type: 'International', pop: 88, rank: 4, fee: 1400, minPop: 16, schedule: 'Club Rotation · 22h–05h', editorial: 'Référence européenne dance, house et pop électronique.' },
    { id: 'rad_madrid_sol', code: 'MS', name: 'Sol Madrid 96.5', freq: '96.5', country: 'Espagne', city: 'Madrid', genre: 'Pop', reach: 3800000, color: '#f97316', type: 'International', pop: 89, rank: 3, fee: 1500, minPop: 18, schedule: 'Exitos Mundiales', editorial: 'Hits pop, latin et crossovers européens.' },
  ];

  var AWARD_CEREMONIES_V2 = [
    {
      id: 'awd_asma',
      shortName: 'ASMA',
      name: 'All Starz Music Awards',
      date: '14 Novembre',
      monthIdx: 11,
      city: 'Paris · Accord Arena',
      prestige: 98,
      accent: '#fbbf24',
      desc: 'La cérémonie reine de l’année musicale : jury critique, performances live et votes du public.',
      publicVote: true,
      categories: [
        { id: 'artist_year', name: 'Artiste de l’année', metric: 'overall' },
        { id: 'album_year', name: 'Album de l’année', metric: 'album' },
        { id: 'single_year', name: 'Single de l’année', metric: 'single' },
        { id: 'revelation', name: 'Révélation de l’année', metric: 'emerging' },
        { id: 'best_collab', name: 'Meilleure collaboration', metric: 'collab' },
        { id: 'best_tour', name: 'Meilleure tournée', metric: 'tour' },
      ],
    },
    {
      id: 'awd_gmh',
      shortName: 'GMH',
      name: 'Global Music Honors',
      date: '21 Février',
      monthIdx: 2,
      city: 'Londres · Royal Hall',
      prestige: 95,
      accent: '#38bdf8',
      desc: 'Honore l’impact international, l’excellence de production et les clips marquants.',
      publicVote: false,
      categories: [
        { id: 'intl_perf', name: 'Meilleure performance internationale', metric: 'intl' },
        { id: 'best_prod', name: 'Meilleur producteur', metric: 'quality' },
        { id: 'best_clip', name: 'Meilleur clip', metric: 'viral' },
      ],
    },
    {
      id: 'awd_ipa',
      shortName: 'IPA',
      name: 'International Pop Awards',
      date: '12 Avril',
      monthIdx: 4,
      city: 'Stockholm · Globe',
      prestige: 89,
      accent: '#f472b6',
      desc: 'Célèbre l’écriture pop, les refrains mondiaux et les phénomènes streaming.',
      publicVote: true,
      categories: [
        { id: 'best_pop', name: 'Meilleur artiste pop', metric: 'pop' },
        { id: 'single_year', name: 'Single pop de l’année', metric: 'single' },
      ],
    },
    {
      id: 'awd_uma',
      shortName: 'UMA',
      name: 'Urban Music Awards',
      date: '8 Juin',
      monthIdx: 6,
      city: 'Lyon · Halle Tony',
      prestige: 90,
      accent: '#f97316',
      desc: 'La grande nuit du rap, du R&B et des cultures urbaines contemporaines.',
      publicVote: true,
      categories: [
        { id: 'best_rap', name: 'Meilleur artiste rap', metric: 'rap' },
        { id: 'best_rnb', name: 'Meilleur artiste R&B', metric: 'rnb' },
        { id: 'best_collab', name: 'Meilleure collaboration urbaine', metric: 'collab' },
      ],
    },
    {
      id: 'awd_ama',
      shortName: 'AMA',
      name: 'African Music Awards',
      date: '19 Septembre',
      monthIdx: 9,
      city: 'Lagos · Eko Dome',
      prestige: 91,
      accent: '#10b981',
      desc: 'Met en lumière l’essor mondial de l’Afrobeats, de l’Amapiano et des ponts Europe-Afrique.',
      publicVote: true,
      categories: [
        { id: 'afro_artist', name: 'Artiste mondial Afro', metric: 'intl' },
        { id: 'best_collab', name: 'Collaboration continentale', metric: 'collab' },
      ],
    },
    {
      id: 'awd_waa',
      shortName: 'WAA',
      name: 'World Artist Awards',
      date: '18 Décembre',
      monthIdx: 12,
      city: 'Los Angeles · Starz Theater',
      prestige: 96,
      accent: '#c084fc',
      desc: 'Le bilan planétaire de fin d’année réunissant les leaders du classement AllCharts Global.',
      publicVote: false,
      categories: [
        { id: 'artist_year', name: 'Artiste mondial de l’année', metric: 'overall' },
        { id: 'album_year', name: 'Album planétaire', metric: 'album' },
        { id: 'intl_perf', name: 'Performance scénique mondiale', metric: 'tour' },
      ],
    },
  ];

  var INDUSTRY_COMPANIES = [
    { id: 'cmp_horizon', name: 'Horizon Records', type: 'Major Indépendant', city: 'Paris', employees: 184, valuation: 62000000, verified: true, desc: 'Maison de disques leader en Europe dédiée aux artistes à forte identité artistique.', openRoles: ['Artiste Pop/R&B', 'Directeur Artistique'] },
    { id: 'cmp_chrome', name: 'Chrome Sound Lab', type: 'Studio & Production', city: 'Londres', employees: 42, valuation: 14500000, verified: true, desc: 'Complexe de mixage et mastering Atmos utilisé par 12 albums Top 5 UK.', openRoles: ['Ingénieur Mixage', 'Co-producteur'] },
    { id: 'cmp_pulse', name: 'Pulse Live Group', type: 'Promoteur de Concerts', city: 'Lyon', employees: 96, valuation: 44000000, verified: true, desc: 'Organisation de tournées Zénith, Arénas et festivals européens.', openRoles: ['Tournée Été', 'Booking Agent'] },
    { id: 'cmp_atlas', name: 'Atlas Publishing', type: 'Édition & Droits', city: 'Bruxelles', employees: 58, valuation: 28000000, verified: true, desc: 'Gestion de catalogues, sync cinéma/publicité et protection internationale.', openRoles: ['Placement Sync'] },
    { id: 'cmp_aura', name: 'Aura Sound Group', type: 'Maison de Disques', city: 'Paris', employees: 132, valuation: 51000000, verified: true, desc: 'Incubateur de talents pop et électroniques avec distribution globale.', openRoles: ['Contrat Album 2027'] },
    { id: 'cmp_maison', name: 'Maison Noir Agency', type: 'Agence de Communication', city: 'Paris', employees: 34, valuation: 9800000, verified: true, desc: 'RP luxe, image de marque et lancements média 360°.', openRoles: ['Responsable RP'] },
  ];

  var INDUSTRY_PROS_V2 = [
    { id: 'pro_1', name: 'Laurent Vassal', role: 'Directeur A&R', companyId: 'cmp_horizon', company: 'Horizon Records', city: 'Paris', verified: true, exp: '14 ans · Ex-Sony / Horizon', skills: ['Scouting', 'Direction Album', 'Négociation'], projects: ['Nébuleuse d’Argent', 'Top 10 Europe'], bio: 'Signe les artistes avant leur percée internationale. Toujours à l’écoute de démos solides.' },
    { id: 'pro_2', name: 'Samira Haddad', role: 'Fondatrice & CEO', companyId: 'cmp_atlas', company: 'Atlas Publishing', city: 'Bruxelles', verified: true, exp: '11 ans · Édition & Droits', skills: ['Masters', 'Sync Cinéma', 'Publishing'], projects: ['Catalogue Indie 2024', 'Campagnes Luxe'], bio: 'Édition indépendante, sync cinéma et protection des droits masters.' },
    { id: 'pro_3', name: 'Devon Brooks', role: 'Executive Producer', companyId: 'cmp_chrome', company: 'Chrome Sound Lab', city: 'Londres', verified: true, exp: '16 ans · Production Audio', skills: ['Mix Atmos', 'Arrangement', 'Sound Design'], projects: ['12 Albums Top 5 UK'], bio: 'Derrière 12 albums Top 5 UK. Recherche des signatures vocales singulières.' },
    { id: 'pro_4', name: 'Camille Ferrand', role: 'Head of Partnerships', companyId: 'cmp_maison', company: 'Maison Noir Agency', city: 'Paris', verified: true, exp: '9 ans · Marques & Luxe', skills: ['Ambassadeurs', 'PR', 'Events'], projects: ['Défilés Couture', 'Capsules Audio'], bio: 'Connecte la haute couture avec la nouvelle génération musicale.' },
    { id: 'pro_5', name: 'Yuki Tanaka', role: 'Curatrice Éditoriale', companyId: 'cmp_aura', company: 'Aura Sound Group', city: 'Tokyo', verified: true, exp: '8 ans · Stratégie Streaming', skills: ['Playlists', 'Pop Asie', 'Data'], projects: ['Global Pulse FR-JP'], bio: 'Pilote les sélections éditoriales pop, R&B et électro entre l’Europe et l’Asie.' },
    { id: 'pro_6', name: 'Benoît Marchand', role: 'Agent de Tournées', companyId: 'cmp_pulse', company: 'Pulse Live Group', city: 'Lyon', verified: false, exp: '10 ans · Live Booking', skills: ['Arénas', 'Festivals', 'Billetterie'], projects: ['Tournée Europe 2025'], bio: 'Booking clubs, festivals d’été et résidences privées.' },
  ];

  var INDUSTRY_JOBS = [
    { id: 'job_1', companyId: 'cmp_horizon', company: 'Horizon Records', title: 'Signature Développement Pop / Urban', type: 'Contrat', budget: 24000, location: 'Paris / Hybride', desc: 'Recherche un artiste prêt à porter un projet 8–12 titres avec univers visuel affirmé.' },
    { id: 'job_2', companyId: 'cmp_pulse', company: 'Pulse Live Group', title: 'Tête d’affiche Festival Été', type: 'Tournée', budget: 18000, location: 'Europe', desc: 'Programmation scène principale avec captation live et billetterie AllTicket.' },
    { id: 'job_3', companyId: 'cmp_atlas', company: 'Atlas Publishing', title: 'Placement Sync Bande-Annonce', type: 'Licence', budget: 12500, location: 'International', desc: 'Sélection de titres atmosphériques pour une campagne cinéma mondiale.' },
    { id: 'job_4', companyId: 'cmp_chrome', company: 'Chrome Sound Lab', title: 'Résidence Production & Mixage', type: 'Collaboration', budget: 9500, location: 'Londres', desc: 'Invitation en résidence studio pour enregistrer 3 titres exclusifs.' },
  ];

  var BRAND_SECTORS = ['Tous', 'Mode', 'Luxe', 'Beauté', 'Technologie', 'Automobile', 'Joaillerie', 'Téléphonie', 'Sport', 'Boissons', 'Distribution', 'Cosmétique'];

  var BRAND_CONTRACT_TYPES = [
    'Ambassadeur mondial', 'Ambassadeur régional', 'Campagne publicitaire',
    'Égérie', 'Sponsoring', 'Collaboration exclusive',
    'Collection capsule', 'Placement de produit', 'Participation événementielle',
  ];

  var BRAND_CATALOG_V2 = [
    { id: 'brd_maison_noir', code: 'MN', name: 'Maison Noir Paris', sector: 'Luxe', value: 420000000, fame: 94, positioning: 'Haute Couture & Avant-garde', budget: 48000, minFame: 42, minRep: 58, accent: '#e5c07b', desc: 'Défilés parisiens, campagnes presse mondiale et collections capsules numérotées.' },
    { id: 'brd_kinetix', code: 'KX', name: 'Kinetix Street', sector: 'Mode', value: 118000000, fame: 78, positioning: 'Streetwear urbain premium', budget: 14500, minFame: 5, minRep: 20, accent: '#f97316', desc: 'Drops textiles limités pensés pour les fans et les lancements de tournées.' },
    { id: 'brd_velours', code: 'VL', name: 'Velours Paris', sector: 'Beauté', value: 265000000, fame: 87, positioning: 'Parfums & Soins Signature', budget: 36000, minFame: 32, minRep: 50, accent: '#f0abfc', desc: 'Création d’une fragrance signature liée à l’ère de ton album.' },
    { id: 'brd_aurora', code: 'AA', name: 'Aurora Audio', sector: 'Technologie', value: 310000000, fame: 85, positioning: 'Audio Hi-Fi & Casques', budget: 24000, minFame: 18, minRep: 35, accent: '#38bdf8', desc: 'Édition spéciale écouteurs studio et intégrations clips.' },
    { id: 'brd_stratos', code: 'ST', name: 'Stratos Electric', sector: 'Automobile', value: 890000000, fame: 92, positioning: 'Mobilité électrique de luxe', budget: 72000, minFame: 58, minRep: 64, accent: '#60a5fa', desc: 'Spot international diffusé lors des cérémonies AllAwards.' },
    { id: 'brd_soleil', code: 'HS', name: 'Horlogerie Soleil', sector: 'Joaillerie', value: 540000000, fame: 91, positioning: 'Haute Horlogerie Genève', budget: 54000, minFame: 48, minRep: 62, accent: '#fbbf24', desc: 'Ambassadeur tapis rouge et montres de collection gravées.' },
    { id: 'brd_lumina', code: 'LM', name: 'Lumina Mobile', sector: 'Téléphonie', value: 760000000, fame: 93, positioning: 'Smartphones Créateurs', budget: 64000, minFame: 52, minRep: 58, accent: '#a78bfa', desc: 'Pré-lancement exclusif de single et keynote musicale.' },
    { id: 'brd_apex', code: 'AP', name: 'Apex Athletics', sector: 'Sport', value: 620000000, fame: 90, positioning: 'Performance & Lifestyle', budget: 41000, minFame: 34, minRep: 48, accent: '#34d399', desc: 'Ligne sneakers co-signée et sponsoring de festivals.' },
    { id: 'brd_volt', code: 'VT', name: 'Volt Drink', sector: 'Boissons', value: 195000000, fame: 84, positioning: 'Énergie & Événements', budget: 19500, minFame: 12, minRep: 30, accent: '#4ade80', desc: 'Partenaire loges VIP, tournées et campagnes AllTok.' },
    { id: 'brd_galerie', code: 'GC', name: 'Galerie Centrale', sector: 'Distribution', value: 480000000, fame: 88, positioning: 'Retail Culturel & Vinyles', budget: 29000, minFame: 24, minRep: 42, accent: '#fb7185', desc: 'Vitrine nationale et séances de dédicaces exclusives.' },
    { id: 'brd_eclat', code: 'EC', name: 'Éclat Botanique', sector: 'Cosmétique', value: 152000000, fame: 79, positioning: 'Cosmétique durable', budget: 21500, minFame: 16, minRep: 40, accent: '#2dd4bf', desc: 'Campagne digitale engagée à fort capital sympathie.' },
  ];

  var FORBES_RANKINGS = [
    { id: 'richest_artists', label: 'Richest Artists' },
    { id: 'richest_musicians', label: 'Richest Musicians' },
    { id: 'youngest', label: 'Youngest Millionaires' },
    { id: 'billionaires', label: 'Billionaires List' },
    { id: 'highest_paid', label: 'Highest-Paid Artists' },
    { id: 'executives', label: 'Richest Executives' },
    { id: 'companies', label: 'Music Companies' },
  ];

  var FORBES_PEOPLE_V2 = [
    { id: 'fb_darius', name: 'Darius V', age: 31, role: 'Artiste & Fondateur Crown Republic', category: 'artist', netWorth: 185000000, annualRev: 42000000, cash: 22000000, companies: ['Crown Republic', 'V-Wear'], sources: ['Streaming', 'Tournées', 'Mode'], trend: '+14%', bio: 'Bâtit son empire en conservant ses masters dès son deuxième album.' },
    { id: 'fb_naya', name: 'Naya', age: 25, role: 'Pop Star Internationale', category: 'artist', netWorth: 142000000, annualRev: 34000000, cash: 19500000, companies: ['Aura Sound', 'Naya Beauty'], sources: ['Streaming', 'Cosmétique', 'Tournées'], trend: '+21%', bio: 'Plus jeune artiste européenne à franchir le cap des 140 M€ de patrimoine.' },
    { id: 'fb_kaelen', name: 'Kaelen', age: 28, role: 'Artiste, Auteur & Producteur', category: 'musician', netWorth: 98000000, annualRev: 26500000, cash: 14200000, companies: ['Kaelen Sound Lab'], sources: ['Droits Publishing', 'Streaming'], trend: '+9%', bio: 'Revenus récurrents tirés d’un catalogue multi-platine et de productions tierces.' },
    { id: 'fb_solana', name: 'Solana', age: 24, role: 'Icône Afro-Pop', category: 'young', netWorth: 81000000, annualRev: 21000000, cash: 11800000, companies: ['Soleil Global'], sources: ['Tournées Mondiales', 'Starz Brands'], trend: '+28%', bio: 'Croissance la plus rapide de l’année portée par ses contrats de luxe.' },
    { id: 'fb_marcus', name: 'Marcus Chen', age: 52, role: 'PDG Horizon Holdings', category: 'executive', netWorth: 1240000000, annualRev: 184000000, cash: 145000000, companies: ['Horizon Records', 'Pulse Live'], sources: ['Participation Label', 'Dividendes'], trend: '+6%', bio: 'Figure milliardaire ayant consolidé trois labels indépendants majeurs.' },
    { id: 'fb_elena', name: 'Éléna Moretti', age: 44, role: 'Présidente Maison Noir Group', category: 'executive', netWorth: 1680000000, annualRev: 215000000, cash: 210000000, companies: ['Maison Noir Paris', 'Velours Paris'], sources: ['Luxe', 'Partenariats Musique'], trend: '+11%', bio: 'A transformé les collaborations artistes-couture en moteur de croissance mondial.' },
    { id: 'fb_devon', name: 'Devon Brooks', age: 36, role: 'Producteur Exécutif', category: 'musician', netWorth: 115000000, annualRev: 29000000, cash: 16400000, companies: ['Chrome Sound Lab'], sources: ['Production', 'Catalogues'], trend: '+12%', bio: 'Co-détenteur de droits sur plus de 40 tubes internationaux.' },
  ];

  var FORBES_ARTICLES = [
    { id: 'art_1', date: 'Semaine en cours', author: 'Rédaction All Forbes', title: 'Pourquoi les artistes indépendants valorisent mieux leurs catalogues en 2026', tag: 'ÉCONOMIE', summary: 'La maîtrise des masters et des droits d’édition crée un multiple de valorisation supérieur à 14× les revenus annuels.', body: 'Selon les données d’All Forbes, les artistes qui financent leurs productions tout en conservant leurs droits masters enregistrent une croissance patrimoniale 2,4 fois plus rapide sur trois ans. Les deals hybrides distribution + licences sync deviennent la nouvelle norme pour éviter la dilution.' },
    { id: 'art_2', date: 'Édition spéciale', author: 'Clarisse Laurent', title: 'L’essor des alliances musique-luxe : le cas Maison Noir & Velours Paris', tag: 'BRANDS', summary: 'Les contrats d’ambassadeurs mondiaux surpassent désormais les avances traditionnelles des majors.', body: 'Dans Starz Brands, les budgets dédiés aux égéries musicales ont bondi de 32%. Les maisons privilégient désormais les artistes cohérents dans leur direction artistique et actifs sur Snap Starz et AllAwards.' },
    { id: 'art_3', date: 'Dossier marchés', author: 'Thomas Véra', title: 'Radio & streaming : le duo gagnant pour sécuriser le Top 10 AllCharts', tag: 'INDUSTRIE', summary: 'Malgré la domination du streaming, une rotation soutenue sur AllRadio allonge de 6 semaines la durée de vie d’un single.', body: 'Les titres combinant forte rétention Alltify et diffusion sur au moins trois stations nationales ou internationales affichent un taux de présence dans le Hot 100 nettement supérieur.' },
  ];

  var SNAP_FILTERS = [
    { id: 'none', label: 'Normal', css: 'none' },
    { id: 'bw', label: 'N&B', css: 'grayscale(1) contrast(1.15)' },
    { id: 'vintage', label: 'Vintage', css: 'sepia(0.45) contrast(1.05) saturate(1.15)' },
    { id: 'neon', label: 'Néon', css: 'contrast(1.22) saturate(1.65) hue-rotate(-14deg)' },
    { id: 'warm', label: 'Chaud', css: 'sepia(0.18) saturate(1.35) brightness(1.05)' },
    { id: 'cool', label: 'Froid', css: 'hue-rotate(18deg) saturate(1.15) brightness(1.03)' },
  ];

  var SNAP_STICKERS = ['🔥', '🎤', '💿', '✨', '👑', '🎧', '🎶', '💜', '⚡', '🏆', '📸', '🖤'];

  var SNAP_DISCOVER = [
    { id: 'disc_1', title: 'Coulisses : le retour des sessions analogiques', channel: 'AllStarz Studio', tag: 'MUSIQUE', color: '#4f46e5', views: '142K' },
    { id: 'disc_2', title: 'Top 5 des looks remarqués aux AllAwards', channel: 'Starz Fashion', tag: 'STYLE', color: '#be185d', views: '98K' },
    { id: 'disc_3', title: 'Comment un teaser de 15s déclenche le Viral Chart', channel: 'AllCharts Lab', tag: 'TENDANCES', color: '#0f766e', views: '215K' },
    { id: 'disc_4', title: 'Tournée d’arénas : 24h dans le bus de production', channel: 'Live Insider', tag: 'COULISSES', color: '#b45309', views: '164K' },
  ];

  global.StarzAppsData = {
    SINGLE_CHARTS: SINGLE_CHARTS,
    ALBUM_CHARTS: ALBUM_CHARTS,
    DEAL_TYPES: DEAL_TYPES,
    DEAL_MARKETPLACE: DEAL_MARKETPLACE,
    RADIO_STATIONS_V2: RADIO_STATIONS_V2,
    AWARD_CEREMONIES_V2: AWARD_CEREMONIES_V2,
    INDUSTRY_COMPANIES: INDUSTRY_COMPANIES,
    INDUSTRY_PROS_V2: INDUSTRY_PROS_V2,
    INDUSTRY_JOBS: INDUSTRY_JOBS,
    BRAND_SECTORS: BRAND_SECTORS,
    BRAND_CONTRACT_TYPES: BRAND_CONTRACT_TYPES,
    BRAND_CATALOG_V2: BRAND_CATALOG_V2,
    FORBES_RANKINGS: FORBES_RANKINGS,
    FORBES_PEOPLE_V2: FORBES_PEOPLE_V2,
    FORBES_ARTICLES: FORBES_ARTICLES,
    SNAP_FILTERS: SNAP_FILTERS,
    SNAP_STICKERS: SNAP_STICKERS,
    SNAP_DISCOVER: SNAP_DISCOVER,
  };
})(typeof window !== 'undefined' ? window : globalThis);
