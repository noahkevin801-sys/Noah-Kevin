(function (global) {
  'use strict';

  var EXECUTIVE_ROLES = [
    {
      id: 'manager',
      title: 'Manager Général',
      shortTitle: 'Manager',
      desc: 'Optimise les deals, l’agenda et la rentabilité globale.',
      bonusLabel: 'Revenus +8% · Négociation +10',
      candidates: [
        { id: 'mgr_claire', name: 'Claire Delacroix', exp: '12 ans · Ex-Mercury', salary: 950, skill: 84, specialty: 'Contrats majeurs', bio: 'Architecte de trois carrières disque de diamant en Europe.' },
        { id: 'mgr_karim', name: 'Karim Benali', exp: '8 ans · Indie Powerhouse', salary: 620, skill: 74, specialty: 'Développement rapide', bio: 'Spécialiste des lancements viraux et tournées autofinancées.' },
        { id: 'mgr_soren', name: 'Soren Lindqvist', exp: '16 ans · Global Talent', salary: 1650, skill: 93, specialty: 'International', bio: 'Réseau direct aux États-Unis, Japon et Royaume-Uni.' },
      ],
    },
    {
      id: 'art_director',
      title: 'Directeur Artistique',
      shortTitle: 'DA',
      desc: 'Renforce la cohérence de l’univers d’album et la signature sonore.',
      bonusLabel: 'Cohérence +12 · Qualité +4',
      candidates: [
        { id: 'da_zoe', name: 'Zoé Mercier', exp: '9 ans · Visuel & Scène', salary: 720, skill: 82, specialty: 'Concepts albums', bio: 'Connue pour ses pochettes iconiques et ses directions de clips.' },
        { id: 'da_ren', name: 'Ren Takahashi', exp: '14 ans · Brutaliste Chic', salary: 1380, skill: 92, specialty: 'Identité globale', bio: 'Fait passer les artistes indépendants au statut d’icône mode.' },
        { id: 'da_leila', name: 'Leïla Mansour', exp: '6 ans · Digitale', salary: 520, skill: 71, specialty: 'Clips & Reels', bio: 'Esthétique rapide pensée pour AllTok, Snap Starz et AllGram.' },
      ],
    },
    {
      id: 'cfo',
      title: 'Directeur Financier',
      shortTitle: 'CFO',
      desc: 'Protège la trésorerie, optimise les droits et réduit les coûts fixes.',
      bonusLabel: 'Charges -10% · Royalties +6%',
      candidates: [
        { id: 'cfo_marc', name: 'Marc-Antoine Roche', exp: '15 ans · Catalogues', salary: 1100, skill: 88, specialty: 'Éditions & Masters', bio: 'Ancien banquier médias spécialisé dans la valorisation de catalogue.' },
        { id: 'cfo_nadia', name: 'Nadia Oukaci', exp: '7 ans · Startups Culture', salary: 640, skill: 76, specialty: 'Gestion de cash', bio: 'Maîtrise les budgets serrés et les avances stratégiques.' },
        { id: 'cfo_elena', name: 'Elena Novak', exp: '11 ans · M&A Musique', salary: 1420, skill: 91, specialty: 'Acquisitions', bio: 'Pilote les rachats de catalogues et les partenariats corporate.' },
      ],
    },
    {
      id: 'marketing',
      title: 'Responsable Marketing',
      shortTitle: 'Marketing',
      desc: 'Déclenche la croissance organique, les playlists et les ventes.',
      bonusLabel: 'Streams +12% · Promo +15%',
      candidates: [
        { id: 'mkt_lucas', name: 'Lucas Meyer', exp: '8 ans · Streaming Growth', salary: 680, skill: 80, specialty: 'Alltify & AllTok', bio: 'Transforme les extraits de 15s en hits durables.' },
        { id: 'mkt_aya', name: 'Aya Diallo', exp: '11 ans · Campagnes 360', salary: 1080, skill: 89, specialty: 'Lancements albums', bio: 'Orchestres de sorties mondiales coordonnées.' },
        { id: 'mkt_tom', name: 'Thomas Girard', exp: '5 ans · Guérilla Promo', salary: 480, skill: 69, specialty: 'Street & Communauté', bio: 'Fort ancrage urbain et campagnes à petit budget.' },
      ],
    },
    {
      id: 'comms',
      title: 'Responsable Communication',
      shortTitle: 'Comms',
      desc: 'Gère l’image publique, les crises médiatiques et les relations presse.',
      bonusLabel: 'Réputation +15% · Crises -30%',
      candidates: [
        { id: 'com_ines', name: 'Inès Bensaïd', exp: '10 ans · RP Culture', salary: 740, skill: 84, specialty: 'Presse & Galas', bio: 'Ouvre les portes d’AllPress, All Forbes et des cérémonies.' },
        { id: 'com_david', name: 'David Laurent', exp: '13 ans · Crisis Desk', salary: 1200, skill: 90, specialty: 'Gestion de crise', bio: 'Désamorce les polémiques avant qu’elles ne touchent les ventes.' },
        { id: 'com_chloe', name: 'Chloé Moreau', exp: '6 ans · Social Media', salary: 540, skill: 73, specialty: 'AllX & AllGram', bio: 'Maîtrise le storytelling de révélation et les teasings.' },
      ],
    },
    {
      id: 'touring',
      title: 'Responsable des Tournées',
      shortTitle: 'Tournées',
      desc: 'Amplifie l’expansion territoriale et la présence scénique mondiale.',
      bonusLabel: 'Expansion +18% · Billetterie +8%',
      candidates: [
        { id: 'trn_yann', name: 'Yannick Perrot', exp: '12 ans · Arénas Europe', salary: 880, skill: 85, specialty: 'Logistique Live', bio: 'A produit plus de 400 dates européennes sans annulation.' },
        { id: 'trn_maria', name: 'María Silva', exp: '14 ans · World Promoter', salary: 1450, skill: 92, specialty: 'Marches Amériques', bio: 'Solide implantation en Amérique du Nord et Latine.' },
        { id: 'trn_hugo', name: 'Hugo Lambert', exp: '6 ans · Clubs & Festivals', salary: 560, skill: 72, specialty: 'Émergence Live', bio: 'Excelle dans les tournées clubs rentables et festivals.' },
      ],
    },
  ];

  var GLOBAL_TERRITORIES = [
    { id: 'france', name: 'France', code: 'FR', region: 'Europe', potential: 92, trendGenres: ['rap', 'pop', 'urban', 'french'], rival: 'Kaelen', unlockCost: 0, promoCost: 2200, baseDemand: 80, radioPower: 86 },
    { id: 'uk', name: 'Royaume-Uni', code: 'UK', region: 'Europe', potential: 89, trendGenres: ['pop', 'electro', 'hiphop', 'rnb'], rival: 'Naya', unlockCost: 4500, promoCost: 3400, baseDemand: 58, radioPower: 90 },
    { id: 'germany', name: 'Allemagne', code: 'DE', region: 'Europe', potential: 84, trendGenres: ['electro', 'rap', 'pop', 'rock'], rival: 'Soren K', unlockCost: 4000, promoCost: 3100, baseDemand: 54, radioPower: 82 },
    { id: 'spain', name: 'Espagne & Latam', code: 'ES', region: 'Europe / Latam', potential: 88, trendGenres: ['latin', 'urban', 'pop', 'afro'], rival: 'Solana', unlockCost: 4800, promoCost: 3200, baseDemand: 56, radioPower: 84 },
    { id: 'usa', name: 'États-Unis', code: 'US', region: 'Amérique du Nord', potential: 98, trendGenres: ['hiphop', 'pop', 'rnb', 'trap'], rival: 'Darius V', unlockCost: 12000, promoCost: 6500, baseDemand: 48, radioPower: 96 },
    { id: 'canada', name: 'Canada', code: 'CA', region: 'Amérique du Nord', potential: 81, trendGenres: ['rnb', 'pop', 'hiphop', 'indie'], rival: 'Noah Sky', unlockCost: 6500, promoCost: 3900, baseDemand: 50, radioPower: 79 },
    { id: 'africa', name: 'Afrique de l’Ouest', code: 'NG', region: 'Afrique', potential: 86, trendGenres: ['afro', 'urban', 'pop', 'rnb'], rival: 'Temson', unlockCost: 3800, promoCost: 2600, baseDemand: 62, radioPower: 80 },
    { id: 'japan', name: 'Japon & Corée', code: 'JP', region: 'Asie', potential: 91, trendGenres: ['pop', 'electro', 'rnb', 'rock'], rival: 'Mina Sato', unlockCost: 10500, promoCost: 5800, baseDemand: 46, radioPower: 88 },
  ];

  var BRAND_PARTNERS = [
    { id: 'brd_maison_noir', name: 'Maison Noir Paris', sector: 'Luxe & Couture', tier: 'prestige', budget: 48000, minFame: 45, minRep: 60, logoColor: '#18181b', accent: '#f5d08a', desc: 'Défilés, campagne visuelle internationale et capsule limitée.' },
    { id: 'brd_aurora_audio', name: 'Aurora Audio', sector: 'Casques & Audio Hi-Fi', tier: 'major', budget: 24000, minFame: 20, minRep: 40, logoColor: '#0f172a', accent: '#38bdf8', desc: 'Édition signature d’écouteurs et placements dans les clips.' },
    { id: 'brd_volt_drink', name: 'Volt Energy', sector: 'Boissons & Festivals', tier: 'major', budget: 19500, minFame: 15, minRep: 35, logoColor: '#14532d', accent: '#4ade80', desc: 'Activation tournée, contenus courts AllTok et loges VIP.' },
    { id: 'brd_velours_beauty', name: 'Velours Cosmetics', sector: 'Beauté & Parfums', tier: 'prestige', budget: 36000, minFame: 35, minRep: 55, logoColor: '#4a044e', accent: '#f0abfc', desc: 'Lancement d’un parfum signature lié à l’ère d’album.' },
    { id: 'brd_stratos_auto', name: 'Stratos Electric', sector: 'Automobile Électrique', tier: 'elite', budget: 72000, minFame: 62, minRep: 68, logoColor: '#111827', accent: '#60a5fa', desc: 'Spot mondial diffusé aux cérémonies et droits sync exclusifs.' },
    { id: 'brd_kinetix_wear', name: 'Kinetix Street', sector: 'Mode Urbaine', tier: 'starter', budget: 9500, minFame: 5, minRep: 20, logoColor: '#27272a', accent: '#f97316', desc: 'Drop streetwear numéroté co-signé avec les fans.' },
    { id: 'brd_lumina_tech', name: 'Lumina Mobile', sector: 'Smartphones & Tech', tier: 'elite', budget: 64000, minFame: 55, minRep: 60, logoColor: '#1e1b4b', accent: '#a78bfa', desc: 'Pré-chargement exclusif du prochain single et keynote live.' },
    { id: 'brd_soleil_watch', name: 'Horlogerie Soleil', sector: 'Haute Horlogerie', tier: 'prestige', budget: 54000, minFame: 50, minRep: 65, logoColor: '#451a03', accent: '#fbbf24', desc: 'Ambassadeur officiel tapis rouge et éditions privées.' },
  ];

  var RADIO_STATIONS = [
    { id: 'rad_star_fm', name: 'Star FM 98.4', freq: '98.4', country: 'France', genre: 'Pop / Hits', reach: 4200000, color: '#ef4444', type: 'National', tagline: 'Les hits numéro 1 en continu.' },
    { id: 'rad_urban_wave', name: 'Urban Wave 102.7', freq: '102.7', country: 'France', genre: 'Rap / Urban', reach: 3600000, color: '#f59e0b', type: 'National', tagline: 'La référence rap, trap & R&B.' },
    { id: 'rad_nova_pulse', name: 'Nova Pulse', freq: '101.5', country: 'France', genre: 'Indie / Electro', reach: 1850000, color: '#8b5cf6', type: 'Culturel', tagline: 'Découvertes avant tout le monde.' },
    { id: 'rad_bbc_starz', name: 'London Air 1', freq: '97.2', country: 'Royaume-Uni', genre: 'Global Pop', reach: 6400000, color: '#0ea5e9', type: 'International', tagline: 'Breaking UK & worldwide premieres.' },
    { id: 'rad_ny_hot', name: 'NYC Sound 105.1', freq: '105.1', country: 'États-Unis', genre: 'Hip-Hop / R&B', reach: 8900000, color: '#ec4899', type: 'International', tagline: 'New York’s biggest premiere station.' },
    { id: 'rad_tokyo_beat', name: 'Tokyo Beat FM', freq: '81.3', country: 'Japon', genre: 'Pop / Electro', reach: 5100000, color: '#14b8a6', type: 'International', tagline: 'Late-night futuristic rotations.' },
    { id: 'rad_afro_gold', name: 'AfroGold Radio', freq: '94.9', country: 'Afrique', genre: 'Afrobeats', reach: 3900000, color: '#eab308', type: 'International', tagline: 'Lagos to Paris nonstop rhythms.' },
    { id: 'rad_midnight_rnb', name: 'Velvet 91.6', freq: '91.6', country: 'Europe', genre: 'R&B / Soul', reach: 2150000, color: '#6366f1', type: 'Thématique', tagline: 'Nocturnes doux et voix feutrées.' },
  ];

  var AWARD_CEREMONIES = [
    {
      id: 'awd_allstar_music',
      name: 'AllStar Music Awards',
      shortName: 'ASMA',
      month: 'Novembre',
      prestige: 96,
      city: 'Paris',
      desc: 'La plus grande nuit musicale de l’année : votes critiques et impact commercial.',
      categories: [
        { id: 'song_year', name: 'Chanson de l’année' },
        { id: 'album_year', name: 'Album de l’année' },
        { id: 'artist_year', name: 'Artiste de l’année' },
        { id: 'collab_year', name: 'Meilleure collaboration' },
        { id: 'revelation', name: 'Révélation & Impact' },
      ],
    },
    {
      id: 'awd_global_beat',
      name: 'Global Beat Honors',
      shortName: 'GBH',
      month: 'Février',
      prestige: 92,
      city: 'Londres',
      desc: 'Récompense les productions visionnaires, le Studio DNA et les tournées mondiales.',
      categories: [
        { id: 'best_prod', name: 'Meilleure production studio' },
        { id: 'best_live', name: 'Tournée & Performance live' },
        { id: 'best_visual', name: 'Direction artistique & Univers' },
        { id: 'intl_break', name: 'Succès international' },
      ],
    },
    {
      id: 'awd_golden_mic',
      name: 'Ceremonie du Micro d’Or',
      shortName: 'Micro d’Or',
      month: 'Juin',
      prestige: 84,
      city: 'Lyon',
      desc: 'Distinction critique consacrée à l’écriture, l’authenticité et l’audace sonore.',
      categories: [
        { id: 'best_writing', name: 'Meilleur texte' },
        { id: 'indie_excellence', name: 'Excellence indépendante' },
        { id: 'critics_choice', name: 'Grand Prix de la critique' },
      ],
    },
  ];

  var EXPERIMENT_PRESETS = [
    { id: 'exp_hyper_jazz', title: 'Fusion Electro-Jazz', genreA: 'electro', genreB: 'jazz', arrangement: 'Cuivres analogiques + synthés granulaires', risk: 42, reward: 78, cost: 1600, desc: 'Un pont audacieux qui séduit la presse et ouvre des playlists éditoriales.' },
    { id: 'exp_afro_symph', title: 'Afro-Orchestral', genreA: 'afro', genreB: 'pop', arrangement: 'Percussions organiques + quatuor à cordes', risk: 36, reward: 82, cost: 2400, desc: 'Grandeur cinématographique idéale pour un lead single d’album.' },
    { id: 'exp_trap_acoustic', title: 'Trap Acoustique Brut', genreA: 'trap', genreB: 'indie', arrangement: 'Guitare sèche close-mic + 808 saturée', risk: 51, reward: 86, cost: 1900, desc: 'Contraste viral fort potentiel AllTok, mais polarisation possible.' },
    { id: 'exp_retro_synth', title: 'Néo-Synthwave 80s', genreA: 'pop', genreB: 'electro', arrangement: 'Boîtes à rythmes vintage + reverb hall', risk: 24, reward: 66, cost: 1300, desc: 'Formule radio rassurante à forte rotation internationale.' },
    { id: 'exp_rnb_drill', title: 'R&B Drill Nocturne', genreA: 'rnb', genreB: 'hiphop', arrangement: 'Basses glissantes + harmonies vocales', risk: 44, reward: 84, cost: 2100, desc: 'Mélange urbain tendance à forte traction jeunes auditeurs.' },
  ];

  var CREATIVE_CRISIS_DECK = [
    {
      id: 'cr_producer_clash',
      title: 'Conflit avec le producteur',
      severity: 'high',
      desc: 'Ton producteur principal refuse la nouvelle direction du refrain et menace de quitter la session.',
      options: [
        { id: 'compromise', label: 'Négocier un compromis créatif', cost: 800, qualityDelta: 4, repDelta: 2, progressDelta: 4, moraleDelta: 6, note: 'Session sauvée et son équilibré.' },
        { id: 'pay_bonus', label: 'Verser une prime d’exclusivité', cost: 2600, qualityDelta: 9, repDelta: 4, progressDelta: 10, moraleDelta: 10, note: 'Le producteur se donne à 120%.' },
        { id: 'replace', label: 'Changer de direction et repartir seul', cost: 400, qualityDelta: -5, repDelta: -2, progressDelta: -8, moraleDelta: -4, note: 'Liberté totale mais retard en studio.' },
      ],
    },
    {
      id: 'cr_leak_demo',
      title: 'Fuite d’une maquette non finalisée',
      severity: 'high',
      desc: 'Un extrait de 22 secondes circule sur AllX et Snap Starz avant la révélation officielle.',
      options: [
        { id: 'turn_promo', label: 'Assumer et lancer le teasing massif', cost: 1200, qualityDelta: 1, repDelta: 4, progressDelta: 6, moraleDelta: 8, buzzDelta: 18, note: 'Le buzz explose avant la sortie.' },
        { id: 'takedown', label: 'Bloquer via avocats & droits', cost: 1900, qualityDelta: 0, repDelta: 3, progressDelta: 0, moraleDelta: 2, buzzDelta: -4, note: 'Fuite contenue proprement.' },
        { id: 'rework', label: 'Revoir entièrement l’arrangement', cost: 2400, qualityDelta: 8, repDelta: 5, progressDelta: -10, moraleDelta: 0, buzzDelta: 6, note: 'Les fans auront une vraie surprise.' },
      ],
    },
    {
      id: 'cr_collab_drop',
      title: 'Désistement d’un featuring',
      severity: 'medium',
      desc: 'L’invité prévu annonce un conflit d’agenda à quelques jours de la clôture du mixage.',
      options: [
        { id: 'rush_alt', label: 'Appeler un remplaçant de prestige', cost: 2200, qualityDelta: 6, repDelta: 3, progressDelta: -4, moraleDelta: 4, note: 'Nouveau couplet livré en urgence.' },
        { id: 'solo_cut', label: 'Transformer le morceau en solo fort', cost: 300, qualityDelta: 3, repDelta: 2, progressDelta: 8, moraleDelta: 6, note: 'Version plus personnelle et cohérente.' },
        { id: 'delay_save', label: 'Décaler pour garder le duo original', cost: 900, qualityDelta: 7, repDelta: 1, progressDelta: -12, moraleDelta: -2, note: 'Timing repoussé mais affiche intacte.' },
      ],
    },
    {
      id: 'cr_concept_doubt',
      title: 'Doute sur la cohérence artistique',
      severity: 'medium',
      desc: 'Ton Directeur Artistique estime que deux morceaux brisent l’identité sonore du projet.',
      options: [
        { id: 'vault_two', label: 'Basculer ces titres vers le Coffre', cost: 0, qualityDelta: 6, repDelta: 4, progressDelta: -5, moraleDelta: 5, note: 'Album resserré et ultra cohérent.' },
        { id: 'rearrange', label: 'Ré-enregistrer avec le Studio DNA', cost: 1800, qualityDelta: 10, repDelta: 5, progressDelta: -6, moraleDelta: 8, note: 'Signature sonore renforcée.' },
        { id: 'keep_eclectic', label: 'Assumer l’éclectisme', cost: 0, qualityDelta: -1, repDelta: 0, progressDelta: 6, moraleDelta: 0, buzzDelta: 5, note: 'Public partagé mais sorties à l’heure.' },
      ],
    },
  ];

  var INDUSTRY_ARCHIVE_SEED = [
    { id: 'arch_1', year: 2021, kind: 'album', title: 'Nébuleuse d’Argent', artist: 'Kaelen', impact: 'Redéfinit le son pop-urbain francophone avec plus de 180M de streams.' },
    { id: 'arch_2', year: 2022, kind: 'record', title: '42 semaines n°1 AllCharts', artist: 'Naya', impact: 'Record absolu de longévité pour un single indépendant en Europe.' },
    { id: 'arch_3', year: 2023, kind: 'collab', title: 'Minuit sur Tokyo', artist: 'Mina Sato × Darius V', impact: 'Première collaboration Europe-Asie-US certifiée Diamant simultané.' },
    { id: 'arch_4', year: 2024, kind: 'trend', title: 'Vague Afro-Symphone', artist: 'Scène Mondiale', impact: 'Explosion des arrangements hybrides organiques et percussions d’Afrique de l’Ouest.' },
    { id: 'arch_5', year: 2025, kind: 'award', title: 'Grand Chelem ASMA', artist: 'Solana', impact: 'Cinq trophées majeurs en une seule cérémonie AllStar Music Awards.' },
  ];

  var INDUSTRY_PROS = [
    { id: 'pro_1', name: 'Laurent Vassal', role: 'Directeur A&R', company: 'Horizon Records', city: 'Paris', verified: true, clout: 88, bio: 'Signe les artistes avant leur percée internationale. Toujours à l’écoute de démos solides.' },
    { id: 'pro_2', name: 'Samira Haddad', role: 'Fondatrice', company: 'Atlas Publishing', city: 'Bruxelles', verified: true, clout: 82, bio: 'Édition indépendante, sync cinéma et protection des droits masters.' },
    { id: 'pro_3', name: 'Devon Brooks', role: 'Executive Producer', company: 'Chrome Sound Lab', city: 'Londres', verified: true, clout: 91, bio: 'Derrière 12 albums Top 5 UK. Recherche des signatures vocales singulières.' },
    { id: 'pro_4', name: 'Camille Ferrand', role: 'Head of Partnerships', company: 'Maison Noir Paris', city: 'Paris', verified: true, clout: 86, bio: 'Connecte la haute couture avec la nouvelle génération musicale.' },
    { id: 'pro_5', name: 'Yuki Tanaka', role: 'Curatrice Editorial', company: 'Alltify Global', city: 'Tokyo', verified: true, clout: 94, bio: 'Pilote les playlists mondiales pop, R&B et électro.' },
    { id: 'pro_6', name: 'Benoît Marchand', role: 'Agent de Tournées', company: 'Pulse Live Group', city: 'Lyon', verified: false, clout: 76, bio: 'Booking clubs, festivals d’été et résidences privées.' },
  ];

  var FORBES_BASE_FIGURES = [
    { id: 'fb_darius', name: 'Darius V', category: 'Artistes', role: 'Icône Rap / Entrepreneur', netWorth: 18500000, annualRev: 4200000, label: 'Crown Republic', influence: 95 },
    { id: 'fb_naya', name: 'Naya', category: 'Artistes', role: 'Star Pop Internationale', netWorth: 14200000, annualRev: 3400000, label: 'Aura Sound', influence: 92 },
    { id: 'fb_kaelen', name: 'Kaelen', category: 'Artistes', role: 'Producteur & Hitmaker', netWorth: 9800000, annualRev: 2650000, label: 'Horizon Records', influence: 89 },
    { id: 'fb_solana', name: 'Solana', category: 'Artistes', role: 'Reine Afro-Pop', netWorth: 8100000, annualRev: 2100000, label: 'Soleil Global', influence: 88 },
    { id: 'fb_horizon', name: 'Horizon Records', category: 'Labels', role: 'Major Indépendant Europe', netWorth: 62000000, annualRev: 18400000, label: 'Groupe Horizon', influence: 96 },
    { id: 'fb_pulse', name: 'Pulse Live Group', category: 'Entrepreneurs', role: 'Promoteur & Arénas', netWorth: 44000000, annualRev: 12900000, label: 'Pulse Holdings', influence: 90 },
    { id: 'fb_atlas', name: 'Atlas Publishing', category: 'Labels', role: 'Éditions & Droits', netWorth: 28000000, annualRev: 7800000, label: 'Atlas Capital', influence: 84 },
    { id: 'fb_devon', name: 'Devon Brooks', category: 'Influents', role: 'Producteur Exécutif', netWorth: 11500000, annualRev: 2900000, label: 'Chrome Sound Lab', influence: 91 },
  ];

  global.StarzEmpireData = {
    EXECUTIVE_ROLES: EXECUTIVE_ROLES,
    GLOBAL_TERRITORIES: GLOBAL_TERRITORIES,
    BRAND_PARTNERS: BRAND_PARTNERS,
    RADIO_STATIONS: RADIO_STATIONS,
    AWARD_CEREMONIES: AWARD_CEREMONIES,
    EXPERIMENT_PRESETS: EXPERIMENT_PRESETS,
    CREATIVE_CRISIS_DECK: CREATIVE_CRISIS_DECK,
    INDUSTRY_ARCHIVE_SEED: INDUSTRY_ARCHIVE_SEED,
    INDUSTRY_PROS: INDUSTRY_PROS,
    FORBES_BASE_FIGURES: FORBES_BASE_FIGURES,
  };
})(typeof window !== 'undefined' ? window : globalThis);
