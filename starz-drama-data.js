/* ==========================================================================
 * ALL STARZ — ALLDRAMA ENGINE 1.1 Data Catalog
 * Scenarios, decisions, tones, verification clues, badges & internationalization
 * Strict ES2019 (no optional chaining, no nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  var PHASE_DEFS = [
    { id: 1, key: 'emergence', label: 'Émergence', minH: 0, maxH: 6, desc: 'Première publication et détection de la source.' },
    { id: 2, key: 'escalation', label: 'Escalade', minH: 6, maxH: 24, desc: 'Hashtag en tendance, réactions en chaîne et 1re décision.' },
    { id: 3, key: 'peak', label: 'Pic médiatique', minH: 24, maxH: 48, desc: 'Médias, artistes, sponsors et 2e décision stratégique.' },
    { id: 4, key: 'resolution', label: 'Résolution', minH: 48, maxH: 72, desc: 'Bilan final, mise à jour des jauges, historique et badges.' },
  ];

  var TOTAL_CRISIS_HOURS = 72;

  var BUZZ_THRESHOLDS = [
    { min: 0, max: 30, id: 'low', label: 'Buzz faible', color: '#38bdf8' },
    { min: 31, max: 60, id: 'moderate', label: 'Buzz modéré', color: '#fbbf24' },
    { min: 61, max: 85, id: 'high', label: 'Buzz élevé', color: '#fb923c' },
    { min: 86, max: 100, id: 'critical', label: 'Buzz critique', color: '#fb7185' },
  ];

  var BAD_BUZZ_SCENARIOS = [
    {
      id: 'old_video',
      title: 'Ancienne vidéo ressortie',
      severity: 2,
      requires: 'any',
      hashtagBase: 'Archive',
      summary: 'Un ancien extrait vidéo refait surface sur les réseaux et divise les internautes.',
      rumorNote: 'Origine exacte du montage non confirmée — extrait sorti de son contexte.',
      originChannel: 'AllTok',
      streamEffect: 0.04,
    },
    {
      id: 'misinterpreted_quote',
      title: 'Déclaration mal interprétée',
      severity: 1,
      requires: 'any',
      hashtagBase: 'HorsContexte',
      summary: 'Une phrase prononcée par {artist} est tronquée et massivement relayée sur AllX.',
      rumorNote: 'Le passage intégral est en cours de vérification par plusieurs rédactions.',
      originChannel: 'AllX',
      streamEffect: 0.02,
    },
    {
      id: 'artist_clash',
      title: 'Clash avec {rival}',
      severity: 2,
      requires: 'rival',
      hashtagBase: 'Clash',
      summary: 'Une pique lancée par {rival} déclenche une guerre de commentaires entre fanbases.',
      rumorNote: 'Échange tendu entre entourages, aucune confirmation officielle d’un différend personnel.',
      originChannel: 'AllX',
      streamEffect: 0.06,
    },
    {
      id: 'concert_incident',
      title: 'Incident pendant le concert à {city}',
      severity: 3,
      requires: 'concert',
      hashtagBase: 'Live',
      summary: 'Un problème technique et une tension en fosse lors du concert à {city} font le tour des réseaux.',
      rumorNote: 'Les témoignages de spectateurs divergent sur l’origine exacte de l’incident.',
      originChannel: 'AllGram',
      streamEffect: 0.05,
    },
    {
      id: 'event_delay',
      title: 'Retard important lors d’un événement',
      severity: 1,
      requires: 'concert_or_fame',
      hashtagBase: 'EnRetard',
      summary: 'Un retard remarqué de {artist} avant une apparition publique irrite une partie du public.',
      rumorNote: 'Des sources proches évoquent des contraintes logistiques non confirmées.',
      originChannel: 'AllGram',
      streamEffect: -0.02,
    },
    {
      id: 'label_rumor',
      title: 'Rumeur de séparation avec {label}',
      severity: 2,
      requires: 'label',
      hashtagBase: 'RumeurLabel',
      summary: 'Plusieurs comptes spécialisés prétendent que {artist} voudrait rompre son contrat avec {label}.',
      rumorNote: 'Rumeur persistante : ni l’artiste ni {label} n’ont confirmé de départ.',
      originChannel: 'AllPress',
      streamEffect: 0.03,
    },
    {
      id: 'authenticity_accusation',
      title: 'Accusation de manque d’authenticité',
      severity: 2,
      requires: 'song',
      hashtagBase: 'Authentique',
      summary: 'Un débat éclate autour de l’image artistique de {artist} et de la direction de « {song} ».',
      rumorNote: 'Opinion polarisante alimentée par des influenceurs et chroniqueurs.',
      originChannel: 'AllTok',
      streamEffect: 0.03,
    },
    {
      id: 'song_controversy',
      title: 'Controverse autour de « {song} »',
      severity: 2,
      requires: 'song',
      hashtagBase: 'Debat',
      summary: 'Certaines paroles et l’esthétique du single « {song} » suscitent un vif débat public.',
      rumorNote: 'Les analyses divergent entre provocation artistique et maladresse.',
      originChannel: 'AllX',
      streamEffect: 0.08,
    },
    {
      id: 'interview_controversy',
      title: 'Passage controversé en interview',
      severity: 2,
      requires: 'fame25',
      hashtagBase: 'Interview',
      summary: 'Un extrait d’interview de {artist} relance une vive discussion chez les médias musicaux.',
      rumorNote: 'Citation reprise sans l’intégralité de la question initiale.',
      originChannel: 'AllPress',
      streamEffect: 0.03,
    },
    {
      id: 'industry_disagreement',
      title: 'Désaccord public avec une personnalité de l’industrie',
      severity: 3,
      requires: 'fame30',
      hashtagBase: 'Industrie',
      summary: 'Un désaccord de vision entre {artist} et une figure reconnue de l’industrie devient viral.',
      rumorNote: 'Différentes versions circulent dans la presse spécialisée.',
      originChannel: 'AllPress',
      streamEffect: 0.04,
    },
  ];

  var IMPERSONATION_TEMPLATES = [
    {
      id: 'fake_single_drop',
      title: 'Faux compte officiel & single frauduleux',
      severity: 2,
      summary: 'Un compte suspect utilise ton identité et vient de publier un nouveau morceau.',
      fakeTrackTitle: 'Édition Fantôme (Fuite)',
    },
    {
      id: 'deepfake_clip',
      title: 'Extrait deepfake attribué à {artist}',
      severity: 3,
      summary: 'Un compte non vérifié diffuse une séquence vocale synthétique imitée sur ta voix.',
      fakeTrackTitle: 'Session Secrète (IA)',
    },
    {
      id: 'fake_giveaway',
      title: 'Usurpation d’identité & fausse billetterie',
      severity: 2,
      summary: 'Un profil imitateur prétend représenter {artist} pour annoncer des accès exclusifs douteux.',
      fakeTrackTitle: 'Pass VIP Privé (Fake)',
    },
  ];

  var VERIFICATION_CLUES = [
    { id: 'uncertified', label: 'Absence de badge de certification', weight: 1, note: 'Signal utile mais insuffisant seul : certains comptes légitimes débutent sans badge.' },
    { id: 'recent_account', label: 'Compte créé très récemment', weight: 1, note: 'À croiser avec d’autres éléments avant de conclure à une fraude.' },
    { id: 'inconsistent_history', label: 'Historique de publications incohérent', weight: 2, note: 'Anciens messages sans lien avec le style ni la carrière réelle.' },
    { id: 'unusual_posts', label: 'Publications inhabituelles / syntaxe altérée', weight: 2, note: 'Tonalité et horaires incompatibles avec les habitudes officielles.' },
    { id: 'contradictory_profile', label: 'Informations de profil contradictoires', weight: 2, note: 'Ville, label ou dates de tournée contredisant les sources officielles.' },
    { id: 'fake_content', label: 'Contenu audio / visuel frauduleux attribué', weight: 3, note: 'Extrait absent du catalogue officiel et non distribué par le label.' },
  ];

  var ESCALATION_DECISIONS = [
    {
      id: 'humour',
      label: 'Humour et autodérision',
      badge: 'Risque modéré',
      desc: 'Tenter de désamorcer la polémique avec un ton léger et accessible.',
      preview: 'Pop. +2 à +5 si réussi · Risque rép. -5 · Chance de meme viral',
      inspirationCost: 0,
      cashCost: 0,
    },
    {
      id: 'artistic',
      label: 'Réponse artistique (Studio)',
      badge: 'Créatif · 15 Insp.',
      desc: 'Préparer un morceau en réponse via ton Studio existant.',
      preview: 'Coût 15 Inspiration · Buzz initial ↑ · Pop. +3 si bien reçu · 10% chance de tube viral',
      inspirationCost: 15,
      cashCost: 0,
    },
    {
      id: 'silence',
      label: 'Silence médiatique',
      badge: 'Prudent',
      desc: 'Ne rien publier et laisser retomber la discussion publique.',
      preview: 'Désescalade possible · Risque d’aggravation si les médias s’en emparent',
      inspirationCost: 0,
      cashCost: 0,
    },
  ];

  var PEAK_DECISIONS = {
    humour: [
      { id: 'publish_meme', label: 'Publier un meme viral', desc: 'Surfer sur la vague comique pour retourner le hashtag.', preview: 'Buzz varié · Pop. +1 à +4 · Risque d’image -4' },
      { id: 'make_statement', label: 'Faire une déclaration officielle', desc: 'Poser des limites claires tout en restant mesuré.', preview: 'Rép. média +2 à +5 · Buzz ↓ modéré' },
      { id: 'end_comms', label: 'Mettre fin à la communication', desc: 'Clore le sujet pour passer rapidement à autre chose.', preview: 'Buzz ↓ fort · Impact neutralisé' },
    ],
    artistic: [
      { id: 'defend_interview', label: 'Défendre le morceau en interview', desc: 'Expliquer ta démarche artistique devant les rédactions.', preview: 'Rép. média +3 à +6 · Pop. +2 · Vie -4' },
      { id: 'promo_campaign', label: 'Lancer une campagne de promotion', desc: 'Convertir le pic de curiosité en écoutes durables.', preview: 'Coût 450 € · Streams ↑↑ · Buzz ↑ modéré' , cashCost: 450 },
      { id: 'let_numbers_speak', label: 'Laisser les chiffres parler', desc: 'Rester concentré sur les classements et les retours fans.', preview: 'Rép. +1 à +4 · Buzz ↓ progressif · Zéro risque' },
    ],
    silence: [
      { id: 'press_release', label: 'Publier un communiqué officiel', desc: 'Rétablir les faits sobrement sur AllPress.', preview: 'Rép. média +3 à +6 · Buzz ↓ net · Sponsors rassurés' },
      { id: 'organize_interview', label: 'Organiser une interview', desc: 'Répondre directement aux questions des médias musicaux.', preview: 'Pop. +1 à +4 · Rép. -3 à +5 selon ton · Vie -5' },
      { id: 'keep_silence', label: 'Continuer à garder le silence', desc: 'Assumer la retenue totale jusqu’à la résolution.', preview: 'Buzz ↓ ou stagnation · Risque sponsors si critique' },
    ],
  };

  var IMPERSONATION_DECISIONS = [
    {
      id: 'legal_action',
      label: 'Procédure juridique',
      badge: '2 000 € · 24h',
      desc: 'Déposer une demande officielle de retrait et de vérification d’identité.',
      preview: 'Coût 2 000 € · Rép. média +5 si fondée · Résolution sous 24h (contestation possible)',
      cashCost: 2000,
    },
    {
      id: 'public_denounce',
      label: 'Dénonciation publique (modération)',
      badge: 'Gratuit · Buzz ↑',
      desc: 'Alerter calmement ton public et utiliser la procédure de signalement officielle.',
      preview: 'Mobilisation fans · Buzz ↑ · Risque de controverse · Jamais d’incitation au harcèlement',
      cashCost: 0,
    },
    {
      id: 'humour_fake',
      label: 'Réponse humoristique',
      badge: 'Viral',
      desc: 'Tourner l’imitation en dérision pour clarifier quel compte est le vrai.',
      preview: 'Pop. +1 à +4 possible · Chance de meme · Risque rép. -4',
      cashCost: 0,
    },
    {
      id: 'pro_pr',
      label: 'Gestion professionnelle (Com’)',
      badge: 'Équipe Com’',
      desc: 'Confier la vérification, le communiqué et le retrait au responsable de communication.',
      preview: 'Nécessite un Attaché de Presse / Responsable Com’ recruté · Haute fiabilité',
      requiresComm: true,
      cashCost: 0,
    },
  ];

  var STATEMENT_TONES = [
    { id: 'professionnel', label: 'Professionnel', repBonus: 3, buzzDelta: -8, popDelta: 0, sponsorTrust: 12 },
    { id: 'conciliant', label: 'Conciliant', repBonus: 4, buzzDelta: -10, popDelta: 1, sponsorTrust: 14 },
    { id: 'ferme', label: 'Ferme', repBonus: 2, buzzDelta: 4, popDelta: 2, sponsorTrust: 6 },
    { id: 'humoristique', label: 'Humoristique', repBonus: -1, buzzDelta: 7, popDelta: 3, sponsorTrust: -2 },
    { id: 'neutre', label: 'Neutre', repBonus: 1, buzzDelta: -6, popDelta: 0, sponsorTrust: 5 },
  ];

  var DRAMA_BADGES = [
    { id: 'bete_de_com', label: 'Bête de com’', icon: '🎤', desc: 'Résoudre 2 bad buzz avec un résultat positif (bien géré).' },
    { id: 'cible_medias', label: 'Cible des médias', icon: '📡', desc: 'Traverser une crise ayant atteint un Buzz critique (86+).' },
    { id: 'roi_du_clash', label: 'Roi du clash', icon: '🔥', desc: 'Sortir gagnant d’une crise de type clash ou réponse artistique virale.' },
    { id: 'authentique', label: 'Authentique', icon: '💎', desc: 'Conserver une réputation médiatique ≥ 75 après une crise majeure.' },
    { id: 'impermeable_fakes', label: 'Imperméable aux fakes', icon: '🛡️', desc: 'Résoudre avec succès une usurpation d’identité ou un deepfake.' },
    { id: 'survivant_mediatique', label: 'Survivant médiatique', icon: '⚡', desc: 'Surmonter 3 crises médiatiques complètes.' },
    { id: 'icone_controversee', label: 'Icône controversée', icon: '👑', desc: 'Transformer un pic médiatique élevé en gain de popularité.' },
  ];

  var ACCOUNT_ARCHETYPES = [
    { id: 'fan_loyal', label: 'Fan fidèle', verified: false, platform: 'allx' },
    { id: 'fan_disappointed', label: 'Fan déçu', verified: false, platform: 'allx' },
    { id: 'detractor', label: 'Détracteur', verified: false, platform: 'allx' },
    { id: 'music_media', label: 'Média musical', verified: true, platform: 'allpress' },
    { id: 'people_media', label: 'Média people', verified: true, platform: 'allgram' },
    { id: 'influencer', label: 'Influenceur', verified: true, platform: 'alltok' },
    { id: 'rival_artist', label: 'Artiste rival', verified: true, platform: 'allx' },
    { id: 'journalist', label: 'Journaliste', verified: true, platform: 'allpress' },
    { id: 'sponsor', label: 'Sponsor', verified: true, platform: 'allgram' },
    { id: 'official', label: 'Compte officiel', verified: true, platform: 'allx' },
  ];

  var INTERNATIONAL_MARKETS = [
    { code: 'FR', label: 'France', lang: 'fr', cities: ['paris', 'lyon', 'marseille', 'bordeaux', 'lille', 'toulouse'] },
    { code: 'BE', label: 'Belgique', lang: 'fr', cities: ['bruxelles', 'liège', 'anvers'] },
    { code: 'CH', label: 'Suisse', lang: 'fr', cities: ['genève', 'zurich', 'lausanne'] },
    { code: 'GA', label: 'Gabon', lang: 'fr', cities: ['libreville', 'port-gentil'] },
    { code: 'CI', label: 'Côte d’Ivoire', lang: 'fr', cities: ['abidjan', 'bouaké'] },
    { code: 'CA', label: 'Canada', lang: 'fr', cities: ['montréal', 'toronto', 'québec'] },
    { code: 'GB', label: 'Royaume-Uni', lang: 'en', cities: ['londres', 'london', 'manchester'] },
    { code: 'US', label: 'États-Unis', lang: 'en', cities: ['new york', 'los angeles', 'miami', 'atlanta'] },
  ];

  var POST_TEMPLATES_FR = {
    fan_loyal: [
      'On est toujours derrière {artist} ! {hashtag} ne nous fera pas lâcher.',
      'Les vrais savent ce que {artist} apporte à la musique. Soutien total sur {hashtag}.',
      'Avant de juger {artist} pour {hashtag}, écoutez « {song} » en boucle.',
      'Force à toi {artist}, les réseaux s’emballent pour rien encore une fois {hashtag}.',
    ],
    fan_disappointed: [
      'J’adore « {song} » mais j’avoue que {hashtag} me laisse un peu perplexe…',
      'On attend une vraie explication de {artist} sur {hashtag}, avec respect.',
      'Déçu de lire tout ça autour de {artist}. J’espère que la suite va clarifier {hashtag}.',
    ],
    detractor: [
      'Encore une polémique autour de {artist} ? {hashtag} résume tout.',
      'Difficile de prendre {artist} au sérieux après cette séquence {hashtag}.',
      'Quand les projecteurs montent, les incohérences ressortent vite… {hashtag}',
    ],
    music_media: [
      'Une nouvelle polémique touche actuellement {artist} : ce que l’on sait (et ce qui reste à confirmer) sur {hashtag}.',
      'Analyse : quel impact réel aura {hashtag} sur la dynamique de « {song} » dans AllCharts ?',
      'Point de situation sur {hashtag} — plusieurs rumeurs circulent sans confirmation officielle à ce stade.',
    ],
    people_media: [
      'À {city}, tout le monde parle de {hashtag}. {artist} va-t-il briser le silence ?',
      'Coulisses : la discussion autour de {artist} prend une ampleur inattendue ce soir {hashtag}.',
      'Extrait commenté des milliers de fois : le dossier {hashtag} enflamme les feeds.',
    ],
    influencer: [
      'Cette histoire {hashtag} prend une ampleur complètement inattendue sur AllTok.',
      'Mon avis nuancé sur {artist} et {hashtag} : attendons la version complète avant de conclure.',
      'Le nombre de réactions et de memes sur {hashtag} explose depuis ce matin.',
    ],
    rival_provoc: [
      'L’authenticité ne s’achète pas. Focus sur la musique pendant que certains alimentent {hashtag}.',
      'On laisse la scène parler à {city}. Pas besoin de drame pour faire des chiffres.',
    ],
    rival_support: [
      'On est tous humains sous la pression médiatique. Courage {artist} pour {hashtag}.',
      'Gros respect à {artist}. La musique finira toujours par reprendre sa place.',
    ],
    rival_neutral: [
      'Pas de commentaire sur {hashtag}, chacun trace sa route en studio.',
    ],
    journalist: [
      'Rappel déontologique : à ce stade, les éléments autour de {hashtag} relèvent encore de rumeurs ou d’extraits partiels.',
      'Nous avons contacté l’entourage de {artist} et {label} au sujet de {hashtag}. Réponse attendue.',
      'Enquête : comment l’algorithme amplifie une polémique musicale en moins de 24 heures ({hashtag}).',
    ],
    sponsor: [
      'Nous suivons avec attention l’évolution de {hashtag} et restons en contact avec l’équipe de {artist}.',
      'Notre priorité reste le dialogue et la transparence avec nos partenaires ({hashtag}).',
    ],
    official: [
      'Message officiel de {artist} : merci de vérifier vos sources concernant {hashtag}.',
      'Point officiel : nous privilégions la sérénité et la transparence face aux discussions autour de {hashtag}.',
    ],
  };

  var POST_TEMPLATES_EN = [
    'Trending worldwide now: {hashtag} involving {artist} is sparking debate across music feeds.',
    'International listeners reacting to {artist}’s latest buzz ({hashtag}) — unconfirmed rumors remain.',
    'From {city} to global charts: {hashtag} puts fresh eyes on « {song} ».',
  ];

  global.StarzDramaData = {
    PHASE_DEFS: PHASE_DEFS,
    TOTAL_CRISIS_HOURS: TOTAL_CRISIS_HOURS,
    BUZZ_THRESHOLDS: BUZZ_THRESHOLDS,
    BAD_BUZZ_SCENARIOS: BAD_BUZZ_SCENARIOS,
    IMPERSONATION_TEMPLATES: IMPERSONATION_TEMPLATES,
    VERIFICATION_CLUES: VERIFICATION_CLUES,
    ESCALATION_DECISIONS: ESCALATION_DECISIONS,
    PEAK_DECISIONS: PEAK_DECISIONS,
    IMPERSONATION_DECISIONS: IMPERSONATION_DECISIONS,
    STATEMENT_TONES: STATEMENT_TONES,
    DRAMA_BADGES: DRAMA_BADGES,
    ACCOUNT_ARCHETYPES: ACCOUNT_ARCHETYPES,
    INTERNATIONAL_MARKETS: INTERNATIONAL_MARKETS,
    POST_TEMPLATES_FR: POST_TEMPLATES_FR,
    POST_TEMPLATES_EN: POST_TEMPLATES_EN,
  };
})(typeof window !== 'undefined' ? window : globalThis);
