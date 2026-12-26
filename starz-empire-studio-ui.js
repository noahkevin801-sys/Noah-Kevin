(function (global) {
  'use strict';

  function D() { return global.StarzEmpireData; }
  function E() { return global.StarzEmpireEngine; }

  var STUDIO_EXT_MODULES = [
    { id: 'genesis', label: 'Project Genesis' },
    { id: 'dna', label: 'Studio DNA' },
    { id: 'universe', label: 'Album Universe' },
    { id: 'vault', label: 'Coffre Inédit' },
    { id: 'lab', label: 'Labo Musical' },
    { id: 'secret', label: 'Collabs Secrètes' },
    { id: 'reinvention', label: 'Réinvention' },
    { id: 'autopsy', label: 'Autopsie' },
    { id: 'crisis', label: 'Crise Créative' },
    { id: 'contracts', label: 'Contrats IA' },
    { id: 'influence', label: 'Influence' },
    { id: 'archive', label: 'Archive' },
  ];

  var MGMT_MODULES = [
    { id: 'exec', label: 'Direction' },
    { id: 'timeline', label: 'Chronologie' },
    { id: 'market', label: 'Marché' },
    { id: 'board', label: 'Board' },
    { id: 'rights', label: 'Droits' },
    { id: 'global', label: 'Expansion' },
    { id: 'planner', label: 'Stratégie' },
    { id: 'rep6', label: 'Réputation' },
    { id: 'revival', label: 'Revival' },
    { id: 'legacy', label: 'Héritage' },
    { id: 'seasons', label: 'Saisons & Pass' },
  ];

  function bar(val, color) {
    var v = Math.max(0, Math.min(100, Math.round(Number(val) || 0)));
    return '<div class="emp-bar"><div class="emp-bar-fill" style="width:' + v + '%;background:' + (color || '#6366f1') + '"></div></div>';
  }

  function renderStudioLauncherStrip(bridge, state, ui) {
    var emp = E().ensureEmpireState(state);
    var crisisCount = emp.pendingCrisis ? 1 : 0;
    return [
      '<div class="emp-launcher">',
      '  <div class="emp-launcher-head">',
      '    <div>',
      '      <div class="emp-eyebrow">Extension Studio & Empire</div>',
      '      <div class="emp-launcher-sub">DNA : ' + bridge.escapeHtml(emp.dna.signatureName) + ' · Cohérence <span class="mono">' + emp.dna.coherence + '/100</span> · Héritage <span class="mono">' + emp.legacy.score + ' pts</span></div>',
      '    </div>',
      (crisisCount ? '<button type="button" class="emp-alert-btn" data-action="emp-open-hub" data-mode="studio" data-mod="crisis">Crise créative active</button>' : ''),
      '  </div>',
      '  <div class="emp-launcher-actions">',
      '    <button type="button" class="emp-btn-primary" data-action="emp-open-hub" data-mode="studio" data-mod="genesis">Project Genesis (5 étapes)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-open-hub" data-mode="studio" data-mod="dna">Laboratoires Studio (12)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-open-hub" data-mode="mgmt" data-mod="exec">Dashboard Direction (10)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-open-hub" data-mode="mgmt" data-mod="seasons">Saison & Pass Gratuit (30 niv.)</button>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function renderStudioGenesis(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var d = emp.genesisDraft;
    var step = Math.max(1, Math.min(5, Number(d.step) || 1));
    var steps = ['Naissance', 'Direction', 'Musique', 'Dévelop.', 'Validation'];
    var stepBar = '<div class="emp-steps">' + steps.map(function (s, i) {
      var n = i + 1;
      return '<button type="button" class="emp-step ' + (n === step ? 'active' : (n < step ? 'done' : '')) + '" data-action="emp-gen-step" data-step="' + n + '"><span>' + n + '</span>' + s + '</button>';
    }).join('') + '</div>';

    var body = '';
    if (step === 1) {
      body = [
        '<div class="emp-grid-2">',
        '  <label class="emp-field"><span>Titre du projet</span><input name="title" class="emp-inp" value="' + esc(d.title || '') + '" placeholder="Ex : Éclipse Dorée" /></label>',
        '  <label class="emp-field"><span>Format stratégique</span><select name="format" class="emp-inp"><option value="single" ' + (d.format === 'single' ? 'selected' : '') + '>Single</option><option value="ep" ' + (d.format === 'ep' ? 'selected' : '') + '>EP</option><option value="album" ' + (d.format === 'album' ? 'selected' : '') + '>Album</option><option value="mixtape" ' + (d.format === 'mixtape' ? 'selected' : '') + '>Mixtape</option></select></label>',
        '</div>',
        '<div class="emp-field"><span>Genre principal</span><input name="genre" class="emp-inp" value="' + esc(d.genre || state.artist.genre || 'pop') + '" /></div>',
      ].join('');
    } else if (step === 2) {
      body = [
        '<div class="emp-grid-2">',
        '  <label class="emp-field"><span>Thème & Narration</span><input name="theme" class="emp-inp" value="' + esc(d.theme || '') + '" /></label>',
        '  <label class="emp-field"><span>Ambiance émotionnelle</span><input name="mood" class="emp-inp" value="' + esc(d.mood || '') + '" /></label>',
        '</div>',
        '<div class="emp-note">Direction liée automatiquement à ton Studio DNA (« ' + esc(emp.dna.signatureName) + ' »).</div>',
      ].join('');
    } else if (step === 3) {
      body = [
        '<div class="emp-grid-2">',
        '  <label class="emp-field"><span>Nombre de titres</span><input name="trackCount" type="number" min="1" max="24" class="emp-inp mono" value="' + (d.trackCount || 8) + '" /></label>',
        '  <label class="emp-field"><span>Budget de production (€)</span><input name="targetBudget" type="number" min="1500" max="250000" step="500" class="emp-inp mono" value="' + (d.targetBudget || 8500) + '" /></label>',
        '</div>',
      ].join('');
    } else if (step === 4) {
      body = [
        '<div class="emp-grid-2">',
        '  <label class="emp-field"><span>Plan promotionnel</span><select name="promoPlan" class="emp-inp"><option value="multi_canal" ' + (d.promoPlan === 'multi_canal' ? 'selected' : '') + '>360° Alltify + AllPress + Radio</option><option value="viral" ' + (d.promoPlan === 'viral' ? 'selected' : '') + '>Viral AllTok & Snap Starz</option><option value="prestige" ' + (d.promoPlan === 'prestige' ? 'selected' : '') + '>Éditorial & Galas</option></select></label>',
        '  <label class="emp-field"><span>Semaine de sortie cible</span><input name="releaseWeek" type="number" min="1" class="emp-inp mono" value="' + (d.releaseWeek || (state.artist.weeksActive + 4)) + '" /></label>',
        '</div>',
      ].join('');
    } else {
      body = [
        '<div class="emp-summary">',
        '  <div class="emp-kv"><span>Projet</span><strong>' + esc(d.title || 'Sans titre') + ' (' + esc(String(d.format || 'album').toUpperCase()) + ')</strong></div>',
        '  <div class="emp-kv"><span>Direction</span><strong>' + esc(d.theme || '') + ' · ' + esc(d.mood || '') + '</strong></div>',
        '  <div class="emp-kv"><span>Budget engagé</span><strong class="mono">' + bridge.formatCurrency(d.targetBudget || 8500) + '</strong></div>',
        '  <div class="emp-kv"><span>Connexion directe</span><strong>Studio · AllFinance · Alltify · AllCharts · AllPress</strong></div>',
        '</div>',
      ].join('');
    }

    return [
      '<div class="emp-card">',
      '  <div class="emp-card-head"><h3>Project Genesis — Assistant 5 étapes</h3><span class="emp-meta mono">Étape ' + step + '/5</span></div>',
      stepBar,
      '  <form id="emp-genesis-form" class="emp-stack">',
      body,
      '    <div class="emp-row-between">',
      (step > 1 ? '<button type="button" class="emp-btn" data-action="emp-gen-step" data-step="' + (step - 1) + '">Précédent</button>' : '<span></span>'),
      (step < 5 ? '<button type="submit" class="emp-btn-primary">Enregistrer & Suivant</button>' : '<button type="button" class="emp-btn-primary" data-action="emp-gen-launch">Valider & Lancer la sortie</button>'),
      '    </div>',
      '  </form>',
      '</div>',
    ].join('');
  }

  function renderStudioDna(bridge, emp) {
    var esc = bridge.escapeHtml;
    var dna = emp.dna;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Studio DNA — Identité Sonore</h3><span class="emp-meta mono">Cohérence ' + dna.coherence + '/100</span></div>',
      '  <form id="emp-dna-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Nom de la signature</span><input name="signatureName" class="emp-inp" value="' + esc(dna.signatureName) + '" /></label>',
      '      <label class="emp-field"><span>Genre dominant</span><input name="primaryGenre" class="emp-inp" value="' + esc(dna.primaryGenre) + '" /></label>',
      '    </div>',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Chaleur analogique (<span class="mono">' + dna.warmth + '</span>)</span><input type="range" min="0" max="100" name="warmth" value="' + dna.warmth + '" /></label>',
      '      <label class="emp-field"><span>Énergie / Brut (<span class="mono">' + dna.aggression + '</span>)</span><input type="range" min="0" max="100" name="aggression" value="' + dna.aggression + '" /></label>',
      '      <label class="emp-field"><span>Innovation (<span class="mono">' + dna.innovation + '</span>)</span><input type="range" min="0" max="100" name="innovation" value="' + dna.innovation + '" /></label>',
      '      <label class="emp-field"><span>Accessibilité radio (<span class="mono">' + dna.mainstream + '</span>)</span><input type="range" min="0" max="100" name="mainstream" value="' + dna.mainstream + '" /></label>',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Sceller l’ADN sonore</button>',
      '  </form>',
      (dna.history.length ? '<div class="emp-list"><div class="emp-eyebrow">Évolutions enregistrées</div>' + dna.history.slice(0, 5).map(function (h) {
        return '<div class="emp-list-row"><span>S' + h.week + ' · <strong>' + esc(h.signature) + '</strong></span><span class="mono">' + h.coherence + '/100</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStudioUniverse(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Album Universe — Direction Artistique</h3><span class="emp-meta mono">' + emp.universes.length + ' univers</span></div>',
      '  <form id="emp-universe-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Titre de l’ère / Album</span><input name="title" class="emp-inp" placeholder="Ex : Nuit Chromée" required /></label>',
      '      <label class="emp-field"><span>Thème central</span><input name="theme" class="emp-inp" placeholder="Ex : Liberté & Néons" /></label>',
      '      <label class="emp-field"><span>Direction visuelle</span><input name="artDirection" class="emp-inp" placeholder="Ex : Brutalisme argenté" /></label>',
      '      <label class="emp-field"><span>Palette dominante</span><input name="palette" type="color" class="emp-inp" value="#38bdf8" /></label>',
      '    </div>',
      '    <label class="emp-field"><span>Concept & Angle promo</span><input name="concept" class="emp-inp" placeholder="Comment les morceaux et clips se répondent…" /></label>',
      '    <button type="submit" class="emp-btn-primary">Créer l’univers d’album</button>',
      '  </form>',
      '  <div class="emp-grid-2">' + (emp.universes.length ? emp.universes.map(function (u) {
        return '<div class="emp-mini-card" style="border-top:3px solid ' + esc(u.palette || '#38bdf8') + '"><strong>' + esc(u.title) + '</strong><div class="emp-sub">' + esc(u.theme) + ' · ' + esc(u.artDirection) + '</div><div class="emp-meta mono">Cohérence ' + u.coherence + '/100 · S' + u.week + '</div></div>';
      }).join('') : '<div class="emp-empty">Aucun univers créé pour le moment.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderStudioVault(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>The Unreleased Vault — Coffre des Inédits</h3><span class="emp-meta mono">' + emp.vault.length + ' démo(s)</span></div>',
      '  <form id="emp-vault-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Titre de l’inédit</span><input name="title" class="emp-inp" placeholder="Ex : Horizon Perdu" required /></label>',
      '      <label class="emp-field"><span>Producteur</span><input name="producer" class="emp-inp" placeholder="Nom producteur" /></label>',
      '      <label class="emp-field"><span>Raison de mise au coffre</span><input name="reason" class="emp-inp" placeholder="À garder pour la Deluxe" /></label>',
      '      <label class="emp-field"><span>Avancement (%)</span><input name="progress" type="number" min="10" max="100" class="emp-inp mono" value="55" /></label>',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Archiver dans le Coffre</button>',
      '  </form>',
      '  <div class="emp-list">' + (emp.vault.length ? emp.vault.map(function (v) {
        return [
          '<div class="emp-item">',
          '  <div><strong>' + esc(v.title) + '</strong> <span class="emp-meta mono">' + esc(v.version) + ' · ' + v.progress + '%</span><div class="emp-sub">' + esc(v.status) + ' · ' + esc(v.producer) + ' — ' + esc(v.reason) + '</div></div>',
          '  <div class="emp-actions">',
          '    <button type="button" class="emp-btn" data-action="emp-vault-work" data-id="' + esc(v.id) + '">Travailler (600 €)</button>',
          '    <button type="button" class="emp-btn-primary" data-action="emp-vault-release" data-id="' + esc(v.id) + '">Sortir</button>',
          '  </div>',
          '</div>',
        ].join('');
      }).join('') : '<div class="emp-empty">Le Coffre est vide. Archive des maquettes pour tes prochaines éditions Deluxe.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderStudioLab(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Music Experiment Lab — Prototypes Sonores</h3><span class="emp-meta mono">Innovation ' + emp.dna.innovation + '/100</span></div>',
      '  <div class="emp-grid-2">' + D().EXPERIMENT_PRESETS.map(function (p) {
        return [
          '<div class="emp-mini-card emp-stack">',
          '  <div class="emp-row-between"><strong>' + esc(p.title) + '</strong><span class="mono emp-meta">' + bridge.formatCurrency(p.cost) + '</span></div>',
          '  <div class="emp-sub">' + esc(p.arrangement) + '</div>',
          '  <div class="emp-sub">Risque ' + p.risk + '% · Potentiel ' + p.reward + '/100</div>',
          '  <button type="button" class="emp-btn-primary" data-action="emp-run-exp" data-id="' + esc(p.id) + '">Lancer le test</button>',
          '</div>',
        ].join('');
      }).join('') + '</div>',
      (emp.experiments.length ? '<div class="emp-list"><div class="emp-eyebrow">Historique du laboratoire</div>' + emp.experiments.slice(0, 6).map(function (e) {
        return '<div class="emp-list-row"><span><strong>' + esc(e.title) + '</strong> — ' + esc(e.outcome) + '</span><span class="' + (e.success ? 'emp-ok' : 'emp-warn') + '">' + (e.success ? 'Percée' : 'Mitigé') + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStudioSecret(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Secret Collaborations — Projets Confidentiels</h3><span class="emp-meta mono">' + emp.secretCollabs.length + ' projet(s)</span></div>',
      '  <form id="emp-secret-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Artiste invité</span><input name="guest" class="emp-inp" placeholder="Ex : Naya / Kaelen" required /></label>',
      '      <label class="emp-field"><span>Nom de code du titre</span><input name="title" class="emp-inp" placeholder="Ex : Projet Minuit" required /></label>',
      '      <label class="emp-field"><span>Cachet confidentiel (€)</span><input name="fee" type="number" min="1000" max="35000" class="emp-inp mono" value="3500" /></label>',
      '      <label class="emp-field"><span>Révélation dans (semaines)</span><input name="weeksDelay" type="number" min="1" max="12" class="emp-inp mono" value="2" /></label>',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Signer le NDA & Lancer</button>',
      '  </form>',
      '  <div class="emp-list">' + (emp.secretCollabs.length ? emp.secretCollabs.map(function (c) {
        return '<div class="emp-item"><div><strong>' + esc(c.title) + ' × ' + esc(c.guest) + '</strong><div class="emp-sub">Hype potentielle ' + c.hypePotential + '/100 · Confidentialité ' + c.confidentiality + '% · Cible S' + c.revealWeek + '</div></div>' + (c.revealed ? '<span class="emp-ok">Révélé</span>' : '<button type="button" class="emp-btn-primary" data-action="emp-secret-reveal" data-id="' + esc(c.id) + '">Révéler maintenant</button>') + '</div>';
      }).join('') : '<div class="emp-empty">Aucune collaboration secrète en cours.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderStudioReinvention(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Artistic Reinvention</h3><span class="emp-meta">Ère active : ' + esc(emp.reinvention.activeEra) + '</span></div>',
      '  <form id="emp-reinvent-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Nom de la nouvelle ère</span><input name="eraName" class="emp-inp" placeholder="Ex : Ère Cristal" required /></label>',
      '      <label class="emp-field"><span>Nouveau genre dominant</span><input name="genre" class="emp-inp" value="' + esc(state.artist.genre || 'pop') + '" /></label>',
      '      <label class="emp-field"><span>Stratégie</span><select name="strategy" class="emp-inp"><option value="progressive">Transition progressive (2 800 €)</option><option value="radical">Virage radical (6 500 €)</option></select></label>',
      '      <label class="emp-field"><span>Nouvelle identité visuelle</span><input name="visual" class="emp-inp" placeholder="Ex : Argent métallique & ombres" /></label>',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Déclencher la réinvention</button>',
      '  </form>',
      (emp.reinvention.eras.length ? '<div class="emp-list">' + emp.reinvention.eras.map(function (er) {
        return '<div class="emp-list-row"><span><strong>' + esc(er.name) + '</strong> (' + esc(er.genre) + ' · ' + esc(er.strategy) + ')</span><span class="mono">S' + er.week + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStudioAutopsy(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Project Autopsy — Rapports Post-Sortie</h3><span class="emp-meta mono">' + emp.autopsies.length + ' rapport(s)</span></div>',
      (emp.autopsies.length ? emp.autopsies.map(function (a) {
        return [
          '<div class="emp-mini-card emp-stack">',
          '  <div class="emp-row-between"><strong>' + esc(a.title) + '</strong><span class="mono ' + (a.vsForecastPct >= 0 ? 'emp-ok' : 'emp-warn') + '">' + (a.vsForecastPct >= 0 ? '+' : '') + a.vsForecastPct + '% vs prévision</span></div>',
          '  <div class="emp-grid-3 emp-meta mono"><span>Streams: ' + bridge.formatCompactNumber(a.streams) + '</span><span>Revenu: ' + bridge.formatCurrency(a.revenue) + '</span><span>Profit: ' + bridge.formatCurrency(a.profit) + '</span></div>',
          '  <div class="emp-sub">Critique ' + a.criticalScore + '/100 · Public ' + a.audienceScore + '/100 · Marché fort : ' + esc(a.bestTerritory) + '</div>',
          '  <div class="emp-sub">Point fort : ' + esc(a.strength) + ' | Point faible : ' + esc(a.weakness) + '</div>',
          '</div>',
        ].join('');
      }).join('') : '<div class="emp-empty">Sors un single ou lance Project Genesis pour obtenir une autopsie détaillée basée sur les vraies ventes.</div>'),
      '</div>',
    ].join('');
  }

  function renderStudioCrisis(bridge, emp) {
    var esc = bridge.escapeHtml;
    var c = emp.pendingCrisis;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>The Creative Crisis</h3>' + (!c ? '<button type="button" class="emp-btn" data-action="emp-sim-crisis">Simuler un imprévu</button>' : '<span class="emp-warn">Décision requise</span>') + '</div>',
      (c ? [
        '<div class="emp-crisis-box emp-stack">',
        '  <strong>' + esc(c.title) + '</strong>',
        '  <div class="emp-sub">' + esc(c.desc) + '</div>',
        '  <div class="emp-stack">' + c.options.map(function (o) {
          return '<button type="button" class="emp-option-btn" data-action="emp-crisis-resolve" data-id="' + esc(o.id) + '"><span>' + esc(o.label) + '</span><span class="mono emp-meta">' + (o.cost > 0 ? bridge.formatCurrency(o.cost) : 'Gratuit') + '</span></button>';
        }).join('') + '</div>',
        '</div>',
      ].join('') : '<div class="emp-empty">Aucune crise créative active en studio.</div>'),
      (emp.crisisHistory.length ? '<div class="emp-list"><div class="emp-eyebrow">Décisions passées</div>' + emp.crisisHistory.slice(0, 5).map(function (h) {
        return '<div class="emp-list-row"><span><strong>' + esc(h.title) + '</strong> : ' + esc(h.choice) + '</span><span class="mono">S' + h.week + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStudioContracts(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Contract Intelligence — Négociation</h3><span class="emp-meta mono">Masters : ' + emp.rights.ownedMasterPct + '%</span></div>',
      '  <form id="emp-contract-form" class="emp-stack">',
      '    <div class="emp-grid-2">',
      '      <label class="emp-field"><span>Partenaire / Label</span><input name="partner" class="emp-inp" value="Horizon Records" /></label>',
      '      <label class="emp-field"><span>Durée (années)</span><input name="durationYears" type="number" min="1" max="5" class="emp-inp mono" value="2" /></label>',
      '      <label class="emp-field"><span>Part artiste (%)</span><input name="revShare" type="number" min="10" max="45" class="emp-inp mono" value="25" /></label>',
      '      <label class="emp-field"><span>Projets prévus</span><input name="projectsCount" type="number" min="1" max="6" class="emp-inp mono" value="2" /></label>',
      '    </div>',
      '    <div class="emp-row-wrap">',
      '      <label class="emp-check"><input type="checkbox" name="keepMasters" checked /> Conserver 100% Masters</label>',
      '      <label class="emp-check"><input type="checkbox" name="keepPublishing" checked /> Conserver Édition</label>',
      '      <label class="emp-check"><input type="checkbox" name="exclusive" /> Exclusivité</label>',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Signer le contrat négocié</button>',
      '  </form>',
      '  <div class="emp-list">' + (emp.contracts.length ? emp.contracts.map(function (c) {
        return '<div class="emp-list-row"><span><strong>' + esc(c.partner) + '</strong> · ' + c.durationYears + ' ans · Risque ' + c.riskScore + '/100</span><span class="mono emp-ok">+' + bridge.formatCurrency(c.advance) + '</span></div>';
      }).join('') : '<div class="emp-empty">Aucun contrat négocié dans l’historique.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderStudioInfluence(bridge, emp) {
    var esc = bridge.escapeHtml;
    var inf = emp.influence;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Industry Influence — ' + esc(inf.labelName) + '</h3><span class="emp-meta mono">Score ' + inf.score + '/100</span></div>',
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Niveau label</span><strong class="mono">Niv. ' + inf.labelLevel + '</strong></div>',
      '    <div class="emp-kpi"><span>Valorisation</span><strong class="mono">' + bridge.formatCurrency(inf.labelValue) + '</strong></div>',
      '    <div class="emp-kpi"><span>Talents signés</span><strong class="mono">' + inf.backedArtists.length + '</strong></div>',
      '  </div>',
      '  <div class="emp-row-wrap">',
      '    <button type="button" class="emp-btn-primary" data-action="emp-inf-upgrade">Agrandir le label (' + bridge.formatCurrency(15000 * inf.labelLevel) + ')</button>',
      '    <button type="button" class="emp-btn" data-action="emp-inf-back">Financer un talent (5 000 €)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-inf-trend">Pousser une tendance (3 500 €)</button>',
      '  </div>',
      (inf.backedArtists.length ? '<div class="emp-list">' + inf.backedArtists.map(function (b) {
        return '<div class="emp-list-row"><span><strong>' + esc(b.name) + '</strong> — ' + esc(b.status) + '</span><span class="mono">' + bridge.formatCurrency(b.invested) + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderStudioArchive(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Music Industry Archive</h3><span class="emp-meta mono">' + emp.archive.length + ' entrée(s)</span></div>',
      '  <div class="emp-list">' + emp.archive.map(function (a) {
        return '<div class="emp-item"><div><span class="emp-meta mono">' + a.year + ' · ' + esc(a.kind.toUpperCase()) + (a.isPlayer ? ' ★' : '') + '</span><div class="emp-strong">' + esc(a.title) + ' — ' + esc(a.artist) + '</div><div class="emp-sub">' + esc(a.impact) + '</div></div></div>';
      }).join('') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtExec(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var snap = E().getExecutiveSnapshot(state);
    var fin = E().getFinancialReport(state);
    var maxSrc = Math.max(1, fin.byCat.streaming, fin.byCat.tour, fin.byCat.brand, fin.byCat.rights, fin.byCat.studio, fin.byCat.marketing);
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Financial Empire — Direction</h3><span class="emp-meta">' + esc(snap.legacyTier) + ' · Marge ' + fin.marginPct + '%</span></div>',
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Trésorerie</span><strong class="mono">' + bridge.formatCurrency(snap.cash) + '</strong></div>',
      '    <div class="emp-kpi"><span>Valeur catalogue</span><strong class="mono">' + bridge.formatCurrency(snap.catalogValue) + '</strong></div>',
      '    <div class="emp-kpi"><span>Fortune nette</span><strong class="mono">' + bridge.formatCurrency(snap.netWorth) + '</strong></div>',
      '    <div class="emp-kpi"><span>Revenus cumulés</span><strong class="mono">' + bridge.formatCurrency(snap.revenue) + '</strong></div>',
      '    <div class="emp-kpi"><span>Dépenses totales</span><strong class="mono">' + bridge.formatCurrency(snap.expenses) + '</strong></div>',
      '    <div class="emp-kpi"><span>Prévision S+1</span><strong class="mono">' + bridge.formatCurrency(snap.forecastNextWeek) + '</strong></div>',
      '  </div>',
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Flux mensuel est.</span><strong class="mono">' + bridge.formatCurrency(fin.monthlyForecast) + '</strong></div>',
      '    <div class="emp-kpi"><span>Flux annuel est.</span><strong class="mono">' + bridge.formatCurrency(fin.annualForecast) + '</strong></div>',
      '    <div class="emp-kpi"><span>Royalties / sem.</span><strong class="mono">' + bridge.formatCurrency(fin.weeklyCatalogYield) + '</strong></div>',
      '  </div>',
      '  <div class="emp-list"><div class="emp-eyebrow">Répartition réelle des flux</div>',
      '    <div><div class="emp-row-between"><span>Streaming</span><strong class="mono emp-ok">+' + bridge.formatCurrency(fin.byCat.streaming) + '</strong></div>' + bar((fin.byCat.streaming / maxSrc) * 100, '#10b981') + '</div>',
      '    <div><div class="emp-row-between"><span>Tournées & Billetterie</span><strong class="mono emp-ok">+' + bridge.formatCurrency(fin.byCat.tour) + '</strong></div>' + bar((fin.byCat.tour / maxSrc) * 100, '#38bdf8') + '</div>',
      '    <div><div class="emp-row-between"><span>Partenariats & Deals</span><strong class="mono emp-ok">+' + bridge.formatCurrency(fin.byCat.brand) + '</strong></div>' + bar((fin.byCat.brand / maxSrc) * 100, '#f59e0b') + '</div>',
      '    <div><div class="emp-row-between"><span>Droits & Licences</span><strong class="mono emp-ok">+' + bridge.formatCurrency(fin.byCat.rights) + '</strong></div>' + bar((fin.byCat.rights / maxSrc) * 100, '#8b5cf6') + '</div>',
      '    <div><div class="emp-row-between"><span>Studio & Production</span><strong class="mono emp-warn">-' + bridge.formatCurrency(fin.byCat.studio) + '</strong></div>' + bar((fin.byCat.studio / maxSrc) * 100, '#ef4444') + '</div>',
      '    <div><div class="emp-row-between"><span>Marketing & Promo</span><strong class="mono emp-warn">-' + bridge.formatCurrency(fin.byCat.marketing) + '</strong></div>' + bar((fin.byCat.marketing / maxSrc) * 100, '#f472b6') + '</div>',
      '  </div>',
      (fin.songRevenues.length ? '<div class="emp-list"><div class="emp-eyebrow">Top revenus par morceau</div>' + fin.songRevenues.map(function (s) {
        return '<div class="emp-list-row"><span><strong>' + esc(s.title) + '</strong> · ' + bridge.formatCompactNumber(s.totalStreams) + ' streams</span><span class="mono emp-ok">' + bridge.formatCurrency(s.revenue) + '</span></div>';
      }).join('') + '</div>' : ''),
      (fin.albumRevenues.length ? '<div class="emp-list"><div class="emp-eyebrow">Revenus par projet / album</div>' + fin.albumRevenues.map(function (p) {
        return '<div class="emp-list-row"><span><strong>' + esc(p.title) + '</strong> (' + esc(p.type) + ')</span><span class="mono emp-ok">' + bridge.formatCurrency(p.revenue) + '</span></div>';
      }).join('') + '</div>' : ''),
      '  <div class="emp-list"><div class="emp-eyebrow">Historique des performances hebdomadaires</div>' + emp.kpiHistory.slice(0, 6).map(function (k) {
        return '<div class="emp-list-row"><span>Semaine ' + k.week + ' · ' + bridge.formatCompactNumber(k.fans) + ' fans</span><span class="mono">Cash ' + bridge.formatCurrency(k.cash) + '</span></div>';
      }).join('') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtTimeline(bridge, emp, ui) {
    var esc = bridge.escapeHtml;
    var activeCat = (ui && ui.tlKind) || 'all';
    var activeYear = (ui && ui.tlYear) || 'all';
    var yearsMap = {};
    emp.timeline.forEach(function (t) {
      var y = 2026 + Math.floor(Math.max(0, (Number(t.week) || 1) - 1) / 52);
      yearsMap[y] = true;
    });
    var years = Object.keys(yearsMap).sort();
    var cats = [
      { id: 'all', label: 'Tous' },
      { id: 'release', label: 'Sorties' },
      { id: 'deal', label: 'Contrats' },
      { id: 'rights', label: 'Droits' },
      { id: 'expansion', label: 'Global' },
      { id: 'revival', label: 'Revival' },
      { id: 'image', label: 'Image' },
    ];
    var filtered = emp.timeline.filter(function (t) {
      var y = String(2026 + Math.floor(Math.max(0, (Number(t.week) || 1) - 1) / 52));
      var okY = activeYear === 'all' || y === activeYear;
      var okC = activeCat === 'all' || String(t.kind || '').toLowerCase() === activeCat;
      return okY && okC;
    });
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Career Timeline — Chronologie Interactive</h3><span class="emp-meta mono">' + filtered.length + '/' + emp.timeline.length + ' jalon(s)</span></div>',
      '  <div class="emp-row-wrap">' + cats.map(function (c) {
        return '<button type="button" class="' + (activeCat === c.id ? 'emp-btn-primary' : 'emp-btn') + '" data-action="emp-tl-kind" data-kind="' + c.id + '">' + c.label + '</button>';
      }).join('') + '</div>',
      (years.length > 1 ? '<div class="emp-row-wrap"><button type="button" class="' + (activeYear === 'all' ? 'emp-btn-primary' : 'emp-btn') + '" data-action="emp-tl-year" data-year="all">Toutes années</button>' + years.map(function (y) {
        return '<button type="button" class="' + (activeYear === y ? 'emp-btn-primary' : 'emp-btn') + '" data-action="emp-tl-year" data-year="' + y + '">' + y + '</button>';
      }).join('') + '</div>' : ''),
      '  <div class="emp-timeline">' + (filtered.length ? filtered.slice(0, 40).map(function (t) {
        var yr = 2026 + Math.floor(Math.max(0, (Number(t.week) || 1) - 1) / 52);
        return '<div class="emp-tl-row"><span class="emp-tl-week mono">S' + t.week + '</span><div><strong>' + esc(t.title) + '</strong><div class="emp-sub">' + esc(t.detail) + ' · ' + yr + '</div></div><span class="emp-meta">' + esc(t.impact) + '</span></div>';
      }).join('') : '<div class="emp-empty">Aucun événement pour ce filtre.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtMarket(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var intel = E().getMarketIntelligence(state);
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Music Industry Intelligence</h3><span class="emp-meta mono">Maj S' + emp.market.lastWeek + '</span></div>',
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Genre dominant</span><strong>' + esc(intel.topGenre.name) + '</strong></div>',
      '    <div class="emp-kpi"><span>Croissance est.</span><strong class="mono ' + (intel.growthForecastPct >= 0 ? 'emp-ok' : 'emp-warn') + '">' + (intel.growthForecastPct >= 0 ? '+' : '') + intel.growthForecastPct + '%</strong></div>',
      '    <div class="emp-kpi"><span>Territoires actifs</span><strong class="mono">' + intel.unlockedTerritories + '/8</strong></div>',
      '  </div>',
      '  <div class="emp-list"><div class="emp-eyebrow">Tendances des genres</div>' + emp.market.genres.map(function (g) {
        return '<div class="emp-item"><div class="emp-flex-1"><div class="emp-row-between"><strong>' + esc(g.name) + '</strong><span class="mono ' + (g.trend >= 0 ? 'emp-ok' : 'emp-warn') + '">' + (g.trend >= 0 ? '+' : '') + g.trend + ' · ' + esc(g.status) + '</span></div>' + bar(g.share * 3, g.trend >= 2 ? '#10b981' : (g.trend < 0 ? '#ef4444' : '#38bdf8')) + '</div></div>';
      }).join('') + '</div>',
      '  <div class="emp-list"><div class="emp-eyebrow">Recommandations stratégiques</div>' + intel.recommendations.map(function (r) {
        return '<div class="emp-list-row"><span>' + esc(r) + '</span></div>';
      }).join('') + '</div>',
      (intel.rivals.length ? '<div class="emp-list"><div class="emp-eyebrow">Concurrence observée</div>' + intel.rivals.map(function (rv) {
        return '<div class="emp-list-row"><span><strong>' + esc(rv.name || rv.stageName || 'Artiste') + '</strong> (' + esc(rv.genre || 'pop') + ')</span><span class="mono">' + bridge.formatCompactNumber(rv.monthlyListeners || rv.fans || 0) + ' aud.</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderMgmtBoard(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Artist Management Board — 6 Dirigeants</h3><span class="emp-meta mono">' + Object.keys(emp.board).length + '/6 actifs</span></div>',
      '  <div class="emp-grid-2">' + D().EXECUTIVE_ROLES.map(function (r) {
        var cur = emp.board[r.id];
        return [
          '<div class="emp-mini-card emp-stack">',
          '  <div class="emp-row-between"><strong>' + esc(r.title) + '</strong><span class="emp-meta">' + esc(r.shortTitle) + '</span></div>',
          '  <div class="emp-sub">' + esc(r.bonusLabel) + '</div>',
          (cur
            ? '<div class="emp-ok">En poste : ' + esc(cur.name) + ' (' + cur.skill + '/100 · ' + bridge.formatCurrency(cur.salary) + '/sem)</div><button type="button" class="emp-btn" data-action="emp-board-fire" data-role="' + r.id + '">Libérer le poste</button>'
            : '<div class="emp-stack">' + r.candidates.map(function (c) {
              return '<button type="button" class="emp-option-btn" data-action="emp-board-hire" data-role="' + r.id + '" data-cand="' + c.id + '"><span>' + esc(c.name) + ' (' + c.skill + ')</span><span class="mono emp-meta">' + bridge.formatCurrency(c.salary) + '/sem</span></button>';
            }).join('') + '</div>'),
          '</div>',
        ].join('');
      }).join('') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtRights(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var val = E().computeCatalogValue(state);
    var weeklyYield = emp.rights.acquiredCatalogs.reduce(function (s, c) { return s + (Number(c.weeklyYield) || 0); }, 0);
    var hist = Array.isArray(emp.rights.history) ? emp.rights.history : [];
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Music Rights Empire</h3><span class="emp-meta mono">' + bridge.formatCurrency(val) + '</span></div>',
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Masters détenus</span><strong class="mono">' + emp.rights.ownedMasterPct + '%</strong></div>',
      '    <div class="emp-kpi"><span>Édition détenue</span><strong class="mono">' + emp.rights.ownedPublishingPct + '%</strong></div>',
      '    <div class="emp-kpi"><span>Royalties cumulées</span><strong class="mono">' + bridge.formatCurrency(emp.rights.totalRoyaltiesEarned) + '</strong></div>',
      '  </div>',
      '  <div class="emp-sub mono">Revenus récurrents catalogues acquis : ' + bridge.formatCurrency(weeklyYield) + '/sem · Projection annuelle : ' + bridge.formatCurrency(weeklyYield * 52) + '</div>',
      '  <div class="emp-row-wrap">',
      '    <button type="button" class="emp-btn-primary" data-action="emp-rights-buyback">Racheter 10% Masters (18 000 €)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-rights-acquire">Acquérir un catalogue indé (26 000 €)</button>',
      '    <button type="button" class="emp-btn" data-action="emp-rights-license">Céder une licence sync</button>',
      '  </div>',
      (emp.rights.acquiredCatalogs.length ? '<div class="emp-list"><div class="emp-eyebrow">Catalogues acquis (' + emp.rights.acquiredCatalogs.length + ')</div>' + emp.rights.acquiredCatalogs.map(function (c) {
        return '<div class="emp-item"><div><strong>' + esc(c.title) + '</strong><div class="emp-sub mono">+' + bridge.formatCurrency(c.weeklyYield) + '/sem · Valeur ' + bridge.formatCurrency(c.value) + '</div></div><button type="button" class="emp-btn" data-action="emp-rights-sell-cat" data-id="' + esc(c.id) + '">Revendre</button></div>';
      }).join('') + '</div>' : ''),
      (hist.length ? '<div class="emp-list"><div class="emp-eyebrow">Historique des droits & licences</div>' + hist.slice(0, 8).map(function (h) {
        return '<div class="emp-list-row"><span>S' + h.week + ' · ' + esc(h.label) + '</span><span class="mono ' + (h.amount >= 0 ? 'emp-ok' : 'emp-warn') + '">' + (h.amount >= 0 ? '+' : '') + bridge.formatCurrency(h.amount) + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderMgmtGlobal(bridge, emp) {
    var esc = bridge.escapeHtml;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Global Market Expansion — 8 Territoires</h3></div>',
      '  <div class="emp-grid-2">' + D().GLOBAL_TERRITORIES.map(function (t) {
        var st = emp.territories[t.id] || { unlocked: false, presence: 0, listeners: 0 };
        return [
          '<div class="emp-mini-card emp-stack">',
          '  <div class="emp-row-between"><strong>' + esc(t.code) + ' · ' + esc(t.name) + '</strong><span class="mono emp-meta">Pot. ' + t.potential + '</span></div>',
          '  <div class="emp-sub">Rival : ' + esc(t.rival) + ' · Présence ' + st.presence + '/100</div>',
          bar(st.presence, st.unlocked ? '#10b981' : '#64748b'),
          st.unlocked
            ? '<button type="button" class="emp-btn-primary" data-action="emp-terr-promo" data-id="' + t.id + '">Campagne locale (' + bridge.formatCurrency(t.promoCost) + ')</button>'
            : '<button type="button" class="emp-btn" data-action="emp-terr-unlock" data-id="' + t.id + '">S’implanter (' + bridge.formatCurrency(t.unlockCost) + ')</button>',
          '</div>',
        ].join('');
      }).join('') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtPlanner(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    if (E().syncPlannerObjectives) E().syncPlannerObjectives(state);
    var doneCount = emp.planner.filter(function (p) { return p && p.done; }).length;
    var rate = emp.planner.length ? Math.round((doneCount / emp.planner.length) * 100) : 0;
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Career Strategy Planner</h3><span class="emp-meta mono">' + doneCount + '/' + emp.planner.length + ' (' + rate + '%)</span></div>',
      bar(rate, '#10b981'),
      '  <form id="emp-planner-form" class="emp-stack">',
      '    <div class="emp-grid-3">',
      '      <input name="title" class="emp-inp" placeholder="Ex : Lead Single Europe" required />',
      '      <select name="kind" class="emp-inp"><option value="release">Sortie</option><option value="tour">Tournée</option><option value="brand">Partenariat</option><option value="collab">Collab</option><option value="expansion">Expansion</option></select>',
      '      <input name="week" type="number" min="1" class="emp-inp mono" value="' + (state.artist.weeksActive + 3) + '" />',
      '    </div>',
      '    <button type="submit" class="emp-btn-primary">Ajouter au calendrier stratégique</button>',
      '  </form>',
      '  <div class="emp-list">' + (emp.planner.length ? emp.planner.map(function (p) {
        return '<div class="emp-item"><div><strong class="mono">S' + p.week + '</strong> · ' + (p.done ? '<span class="emp-ok">✓ ' : '<span>') + esc(p.title) + '</span><div class="emp-sub">' + esc(p.kind) + ' · ' + esc(p.priority) + (p.conflict ? ' · <span class="emp-warn">[Conflit]</span>' : '') + (p.done && p.completedWeek ? ' · Atteint S' + p.completedWeek : ' · Suivi auto actif') + '</div></div><div class="emp-actions"><button type="button" class="emp-btn" data-action="emp-pln-toggle" data-id="' + esc(p.id) + '">' + (p.done ? 'Rouvrir' : 'Valider') + '</button><button type="button" class="emp-btn" data-action="emp-pln-del" data-id="' + esc(p.id) + '">Retirer</button></div></div>';
      }).join('') : '<div class="emp-empty">Aucun objectif programmé.</div>') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtRep6(bridge, emp) {
    var esc = bridge.escapeHtml;
    var axes = [
      { k: 'artistique', label: 'Artistique', c: '#a78bfa' },
      { k: 'commerciale', label: 'Commerciale', c: '#10b981' },
      { k: 'professionnelle', label: 'Professionnelle', c: '#38bdf8' },
      { k: 'mediatique', label: 'Médiatique', c: '#f472b6' },
      { k: 'internationale', label: 'Internationale', c: '#f59e0b' },
      { k: 'entrepreneuriale', label: 'Entrepreneuriale', c: '#6366f1' },
    ];
    var postures = (E().PUBLIC_POSTURES || []);
    var curPosture = emp.publicPosture || 'accessible';
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Industry Reputation — 6 Dimensions</h3></div>',
      '  <div class="emp-stack">' + axes.map(function (a) {
        var v = emp.reputation6[a.k] || 0;
        return '<div><div class="emp-row-between"><span>' + a.label + '</span><strong class="mono">' + v + '/100</strong></div>' + bar(v, a.c) + '</div>';
      }).join('') + '</div>',
      '  <div class="emp-eyebrow" style="margin-top:8px">Posture publique active</div>',
      '  <div class="emp-grid-2">' + postures.map(function (p) {
        var active = curPosture === p.id;
        return [
          '<div class="emp-mini-card emp-stack" style="' + (active ? 'border-color:#6366f1;' : '') + '">',
          '  <div class="emp-row-between"><strong>' + esc(p.label) + '</strong>' + (active ? '<span class="emp-meta mono">Active</span>' : '') + '</div>',
          '  <div class="emp-sub">' + esc(p.desc) + '</div>',
          '  <div class="emp-meta">' + esc(p.effectLabel) + '</div>',
          '  <button type="button" class="' + (active ? 'emp-btn' : 'emp-btn-primary') + '" data-action="emp-posture" data-id="' + esc(p.id) + '">' + (active ? 'Posture active' : 'Adopter cette posture') + '</button>',
          '</div>',
        ].join('');
      }).join('') + '</div>',
      '</div>',
    ].join('');
  }

  function renderMgmtRevival(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var released = (state.songs || []).filter(function (s) { return s.released; });
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Catalog Revival — Rééditions & Vinyles</h3><span class="emp-meta mono">' + emp.revivals.length + ' réédition(s)</span></div>',
      (released.length ? '<div class="emp-list">' + released.slice(0, 8).map(function (s) {
        return [
          '<div class="emp-item">',
          '  <div><strong>' + esc(s.title) + '</strong><div class="emp-sub mono">' + bridge.formatCompactNumber(s.totalStreams || 0) + ' streams</div></div>',
          '  <div class="emp-actions">',
          '    <button type="button" class="emp-btn" data-action="emp-revival" data-song="' + esc(s.id) + '" data-kind="remaster">Remaster</button>',
          '    <button type="button" class="emp-btn" data-action="emp-revival" data-song="' + esc(s.id) + '" data-kind="vinyl">Vinyle</button>',
          '    <button type="button" class="emp-btn-primary" data-action="emp-revival" data-song="' + esc(s.id) + '" data-kind="deluxe">Deluxe</button>',
          '  </div>',
          '</div>',
        ].join('');
      }).join('') + '</div>' : '<div class="emp-empty">Sors au moins un titre pour lancer des rééditions.</div>'),
      (emp.revivals.length ? '<div class="emp-list"><div class="emp-eyebrow">Comparaison Avant / Après relance</div>' + emp.revivals.slice(0, 8).map(function (rv) {
        var beforeW = rv.beforeWeekly !== undefined ? bridge.formatCompactNumber(rv.beforeWeekly) : '—';
        var afterW = rv.afterWeekly !== undefined ? bridge.formatCompactNumber(rv.afterWeekly) : '—';
        return '<div class="emp-list-row"><span><strong>' + esc(rv.title) + '</strong> (' + esc(rv.kind) + ' · S' + rv.week + ') · Hebdo : ' + beforeW + ' → ' + afterW + '</span><span class="mono emp-ok">+' + bridge.formatCompactNumber(rv.addedStreams || 0) + ' · +' + bridge.formatCurrency(rv.revenue || 0) + '</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderMgmtLegacy(bridge, state, emp) {
    var esc = bridge.escapeHtml;
    var leg = emp.legacy;
    var rep = E().getLegacyReport(state);
    return [
      '<div class="emp-card emp-stack">',
      '  <div class="emp-card-head"><h3>Music Legacy & Hall of Fame</h3><span class="emp-meta">' + esc(leg.tier) + '</span></div>',
      '  <div class="emp-legacy-score"><strong class="mono">' + leg.score + '</strong><span>points d’héritage culturel</span></div>',
      bar(Math.min(100, leg.score / 6), '#fbbf24'),
      '  <div class="emp-grid-3">',
      '    <div class="emp-kpi"><span>Trophées</span><strong class="mono">' + emp.awardsExt.wins.length + '</strong></div>',
      '    <div class="emp-kpi"><span>Certifications</span><strong class="mono">' + rep.certifications + '</strong></div>',
      '    <div class="emp-kpi"><span>Années actives</span><strong class="mono">' + rep.activeYears + '</strong></div>',
      '    <div class="emp-kpi"><span>Record hebdo</span><strong class="mono">' + bridge.formatCompactNumber(rep.bestWeekStreams) + '</strong></div>',
      '    <div class="emp-kpi"><span>Meilleure qualité</span><strong class="mono">' + rep.bestQuality + '/99</strong></div>',
      '    <div class="emp-kpi"><span>Streams cumulés</span><strong class="mono">' + bridge.formatCompactNumber(rep.totalStreams) + '</strong></div>',
      '  </div>',
      (rep.topSongs.length ? '<div class="emp-list"><div class="emp-eyebrow">Morceaux les plus influents</div>' + rep.topSongs.map(function (s, i) {
        return '<div class="emp-list-row"><span><strong>#' + (i + 1) + ' ' + esc(s.title) + '</strong></span><span class="mono">' + bridge.formatCompactNumber(s.totalStreams || 0) + ' streams</span></div>';
      }).join('') + '</div>' : ''),
      (rep.iconicAlbums.length ? '<div class="emp-list"><div class="emp-eyebrow">Albums & Projets emblématiques</div>' + rep.iconicAlbums.map(function (p) {
        return '<div class="emp-list-row"><span><strong>' + esc(p.title) + '</strong> (' + esc(p.type) + ' · S' + p.week + ')</span><span class="mono">' + bridge.formatCompactNumber(p.streams) + ' streams</span></div>';
      }).join('') + '</div>' : ''),
      '</div>',
    ].join('');
  }

  function renderHubModal(bridge, state, ui) {
    if (!ui.empHubOpen) return '';
    var emp = E().ensureEmpireState(state);
    var mode = ui.empHubMode || 'studio';
    var mod = ui.empHubMod || (mode === 'studio' ? 'genesis' : 'exec');
    var list = mode === 'studio' ? STUDIO_EXT_MODULES : MGMT_MODULES;

    var content = '';
    if (mode === 'studio') {
      if (mod === 'genesis') content = renderStudioGenesis(bridge, state, emp);
      else if (mod === 'dna') content = renderStudioDna(bridge, emp);
      else if (mod === 'universe') content = renderStudioUniverse(bridge, emp);
      else if (mod === 'vault') content = renderStudioVault(bridge, emp);
      else if (mod === 'lab') content = renderStudioLab(bridge, emp);
      else if (mod === 'secret') content = renderStudioSecret(bridge, state, emp);
      else if (mod === 'reinvention') content = renderStudioReinvention(bridge, state, emp);
      else if (mod === 'autopsy') content = renderStudioAutopsy(bridge, emp);
      else if (mod === 'crisis') content = renderStudioCrisis(bridge, emp);
      else if (mod === 'contracts') content = renderStudioContracts(bridge, emp);
      else if (mod === 'influence') content = renderStudioInfluence(bridge, emp);
      else if (mod === 'archive') content = renderStudioArchive(bridge, emp);
    } else {
      if (mod === 'exec') content = renderMgmtExec(bridge, state, emp);
      else if (mod === 'timeline') content = renderMgmtTimeline(bridge, emp, ui);
      else if (mod === 'market') content = renderMgmtMarket(bridge, state, emp);
      else if (mod === 'board') content = renderMgmtBoard(bridge, emp);
      else if (mod === 'rights') content = renderMgmtRights(bridge, state, emp);
      else if (mod === 'global') content = renderMgmtGlobal(bridge, emp);
      else if (mod === 'planner') content = renderMgmtPlanner(bridge, state, emp);
      else if (mod === 'rep6') content = renderMgmtRep6(bridge, emp);
      else if (mod === 'revival') content = renderMgmtRevival(bridge, state, emp);
      else if (mod === 'legacy') content = renderMgmtLegacy(bridge, state, emp);
      else if (mod === 'seasons') content = global.StarzSeasons ? global.StarzSeasons.renderSeasonPanel(bridge, state, ui) : '<div class="emp-empty">Module Saisons indisponible.</div>';
    }

    return [
      '<div class="emp-modal-backdrop" role="dialog" aria-modal="true" aria-label="Centre Empire & Studio">',
      '  <div class="emp-modal">',
      '    <header class="emp-modal-head">',
      '      <div class="emp-mode-switch">',
      '        <button type="button" class="emp-mode-btn ' + (mode === 'studio' ? 'active' : '') + '" data-action="emp-hub-mode" data-mode="studio">Laboratoires Studio</button>',
      '        <button type="button" class="emp-mode-btn ' + (mode === 'mgmt' ? 'active' : '') + '" data-action="emp-hub-mode" data-mode="mgmt">Management & Industrie</button>',
      '      </div>',
      '      <button type="button" class="emp-close-btn" data-action="emp-close-hub" aria-label="Fermer">✕</button>',
      '    </header>',
      '    <nav class="emp-subnav">' + list.map(function (it) {
        return '<button type="button" class="emp-subnav-btn ' + (mod === it.id ? 'active' : '') + '" data-action="emp-hub-mod" data-mod="' + it.id + '">' + bridge.escapeHtml(it.label) + '</button>';
      }).join('') + '</nav>',
      '    <div class="emp-modal-body">' + content + '</div>',
      '  </div>',
      '</div>',
    ].join('');
  }

  function handleAction(action, target, bridge, state, ui) {
    if (action && action.indexOf('sea-') === 0 && global.StarzSeasons && typeof global.StarzSeasons.handleAction === 'function') {
      return global.StarzSeasons.handleAction(action, target, bridge, state, ui);
    }
    if (!action || action.indexOf('emp-') !== 0) return false;
    var emp = E().ensureEmpireState(state);
    var res = null;

    if (action === 'emp-open-hub') {
      ui.empHubOpen = true;
      ui.empHubMode = target.getAttribute('data-mode') || 'studio';
      ui.empHubMod = target.getAttribute('data-mod') || (ui.empHubMode === 'studio' ? 'genesis' : 'exec');
      bridge.renderApp();
      return true;
    }
    if (action === 'emp-close-hub') { ui.empHubOpen = false; bridge.renderApp(); return true; }
    if (action === 'emp-hub-mode') {
      ui.empHubMode = target.getAttribute('data-mode') || 'studio';
      ui.empHubMod = ui.empHubMode === 'studio' ? 'genesis' : 'exec';
      bridge.renderApp();
      return true;
    }
    if (action === 'emp-hub-mod') { ui.empHubMod = target.getAttribute('data-mod') || 'genesis'; bridge.renderApp(); return true; }
    if (action === 'emp-gen-step') { emp.genesisDraft.step = Number(target.getAttribute('data-step') || 1); bridge.renderApp(); return true; }
    if (action === 'emp-gen-launch') res = E().launchProjectGenesis(state, bridge);
    else if (action === 'emp-vault-work') res = E().advanceVaultTrack(state, target.getAttribute('data-id'), 'work', bridge);
    else if (action === 'emp-vault-release') res = E().advanceVaultTrack(state, target.getAttribute('data-id'), 'release', bridge);
    else if (action === 'emp-run-exp') res = E().runExperiment(state, target.getAttribute('data-id'), bridge);
    else if (action === 'emp-secret-reveal') res = E().revealSecretCollab(state, target.getAttribute('data-id'));
    else if (action === 'emp-sim-crisis') { E().triggerCreativeCrisis(state); bridge.renderApp(); return true; }
    else if (action === 'emp-crisis-resolve') res = E().resolveCreativeCrisis(state, target.getAttribute('data-id'), bridge);
    else if (action === 'emp-inf-upgrade') res = E().runInfluenceAction(state, 'upgrade_label', {}, bridge);
    else if (action === 'emp-inf-back') res = E().runInfluenceAction(state, 'back_artist', { name: 'Talent #' + (emp.influence.backedArtists.length + 1) }, bridge);
    else if (action === 'emp-inf-trend') res = E().runInfluenceAction(state, 'push_trend', { genre: state.artist.genre || 'pop' }, bridge);
    else if (action === 'emp-board-hire') res = E().hireExecutive(state, target.getAttribute('data-role'), target.getAttribute('data-cand'), bridge);
    else if (action === 'emp-board-fire') res = E().fireExecutive(state, target.getAttribute('data-role'));
    else if (action === 'emp-rights-buyback') res = E().rightsAction(state, 'buyback_masters', {}, bridge);
    else if (action === 'emp-rights-acquire') res = E().rightsAction(state, 'acquire_catalog', { title: 'Catalogue Indie ' + (emp.rights.acquiredCatalogs.length + 1), price: 26000 }, bridge);
    else if (action === 'emp-rights-license') res = E().rightsAction(state, 'sell_license', { partner: 'Studio Ciné Europe' }, bridge);
    else if (action === 'emp-rights-sell-cat') res = E().rightsAction(state, 'sell_acquired_catalog', { id: target.getAttribute('data-id') }, bridge);
    else if (action === 'emp-terr-unlock') res = E().expandTerritory(state, target.getAttribute('data-id'), 'unlock', bridge);
    else if (action === 'emp-terr-promo') res = E().expandTerritory(state, target.getAttribute('data-id'), 'promo', bridge);
    else if (action === 'emp-revival') res = E().launchCatalogRevival(state, target.getAttribute('data-song'), target.getAttribute('data-kind'), bridge);
    else if (action === 'emp-posture') res = E().setPublicPosture(state, target.getAttribute('data-id'));
    else if (action === 'emp-pln-toggle') res = E().togglePlannerItem(state, target.getAttribute('data-id'));
    else if (action === 'emp-pln-del') res = E().removePlannerItem(state, target.getAttribute('data-id'));
    else if (action === 'emp-tl-kind') { ui.tlKind = target.getAttribute('data-kind') || 'all'; bridge.renderApp(); return true; }
    else if (action === 'emp-tl-year') { ui.tlYear = target.getAttribute('data-year') || 'all'; bridge.renderApp(); return true; }

    if (res) {
      bridge.showToast(res.message || 'Mis à jour.', res.ok ? 'ok' : 'warn');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state) {
    if (!form || !form.id || form.id.indexOf('emp-') !== 0) return false;
    var fd = new FormData(form);
    var emp = E().ensureEmpireState(state);
    var res = null;

    if (form.id === 'emp-genesis-form') {
      fd.forEach(function (v, k) {
        if (k === 'trackCount' || k === 'targetBudget' || k === 'releaseWeek') emp.genesisDraft[k] = Number(v);
        else emp.genesisDraft[k] = String(v);
      });
      emp.genesisDraft.step = Math.min(5, (Number(emp.genesisDraft.step) || 1) + 1);
      bridge.commit(false);
      return true;
    }
    if (form.id === 'emp-dna-form') {
      res = E().updateStudioDna(state, bridge, {
        signatureName: fd.get('signatureName'),
        primaryGenre: fd.get('primaryGenre'),
        warmth: fd.get('warmth'),
        aggression: fd.get('aggression'),
        innovation: fd.get('innovation'),
        mainstream: fd.get('mainstream'),
      });
    } else if (form.id === 'emp-universe-form') {
      res = E().saveAlbumUniverse(state, {
        title: fd.get('title'),
        theme: fd.get('theme'),
        artDirection: fd.get('artDirection'),
        palette: fd.get('palette'),
        concept: fd.get('concept'),
      });
    } else if (form.id === 'emp-vault-form') {
      res = E().addVaultTrack(state, {
        title: fd.get('title'),
        producer: fd.get('producer'),
        reason: fd.get('reason'),
        progress: fd.get('progress'),
      });
    } else if (form.id === 'emp-secret-form') {
      res = E().createSecretCollab(state, {
        guest: fd.get('guest'),
        title: fd.get('title'),
        fee: fd.get('fee'),
        weeksDelay: fd.get('weeksDelay'),
      }, bridge);
    } else if (form.id === 'emp-reinvent-form') {
      res = E().triggerReinvention(state, {
        eraName: fd.get('eraName'),
        genre: fd.get('genre'),
        strategy: fd.get('strategy'),
        visual: fd.get('visual'),
      }, bridge);
    } else if (form.id === 'emp-contract-form') {
      res = E().negotiateContract(state, {
        partner: fd.get('partner'),
        durationYears: fd.get('durationYears'),
        revShare: fd.get('revShare'),
        projectsCount: fd.get('projectsCount'),
        keepMasters: !!fd.get('keepMasters'),
        keepPublishing: !!fd.get('keepPublishing'),
        exclusive: !!fd.get('exclusive'),
      }, bridge);
    } else if (form.id === 'emp-planner-form') {
      res = E().addPlannerItem(state, {
        title: fd.get('title'),
        kind: fd.get('kind'),
        week: fd.get('week'),
      });
    }

    if (res) {
      bridge.showToast(res.message || 'Enregistré.', res.ok ? 'ok' : 'warn');
      bridge.commit(false);
      return true;
    }
    return false;
  }

  global.StarzEmpireStudioUI = {
    renderStudioLauncherStrip: renderStudioLauncherStrip,
    renderHubModal: renderHubModal,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
  };
})(typeof window !== 'undefined' ? window : globalThis);
