/* ==========================================================================
 * ALL STARZ — ALLDRAMA ENGINE 1.1 (UI Module)
 * Exposes window.StarzDramaUI
 * Theme-aware: respects active data-ui-style (dark_premium & liquid_glass)
 * Strict ES2019 (no optional chaining, no nullish coalescing)
 * ========================================================================== */
(function (global) {
  'use strict';

  function ENG() { return global.DramaEngine || global.StarzDramaEngine || null; }
  function DATA() { return global.StarzDramaData || null; }

  function esc(val) {
    return String(val === undefined || val === null ? '' : val)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function safeNum(v, fb) {
    var n = Number(v);
    return Number.isFinite(n) ? n : (fb !== undefined ? fb : 0);
  }

  function formatHoursLeft(evt) {
    if (!evt) return '0h';
    if (evt.type === 'impersonation') {
      var daysElapsed = Math.floor(safeNum(evt.elapsed_hours, 0) / 24);
      var left = Math.max(0, 7 - daysElapsed);
      return left + ' j avant impact';
    }
    var rem = Math.max(0, 72 - safeNum(evt.elapsed_hours, 0));
    return rem + 'h restantes';
  }

  function getActiveEvent(state, preferredId) {
    var de = state && state.dramaEngine;
    if (!de) return null;
    if (preferredId) {
      if (de.activeMajor && de.activeMajor.event_id === preferredId) return de.activeMajor;
      if (de.activeMinor && de.activeMinor.event_id === preferredId) return de.activeMinor;
    }
    return de.activeMajor || de.activeMinor || null;
  }

  function getPhaseMeta(phaseNum) {
    var d = DATA();
    var list = (d && d.PHASE_DEFS) || [];
    for (var i = 0; i < list.length; i++) {
      if (list[i].id === phaseNum) return list[i];
    }
    return { id: 1, label: 'Émergence', desc: '' };
  }

  function getActiveFeedCount(evt) {
    var g = (evt && Array.isArray(evt.generated_posts)) ? evt.generated_posts.length : 0;
    var m = (evt && Array.isArray(evt.multiplayer_reactions)) ? evt.multiplayer_reactions.length : 0;
    return g + m;
  }

  /* ------------------------------------------------------------------------
   * 1. Accueil Actualités Priority Card
   * ------------------------------------------------------------------------ */
  function buildNewsItem(state) {
    var de = state && state.dramaEngine;
    var eng = ENG();
    if (!de || !eng) return null;
    var ev = de.activeMajor || de.activeMinor;
    if (!ev) {
      if (de.offlineRecap && de.offlineRecap.headline) {
        return {
          id: 'drama_recap_' + (de.offlineRecap.at || 0),
          isDramaCard: true,
          isRecap: true,
          typeLabel: 'Récap absence',
          title: 'Évolution médiatique',
          detail: de.offlineRecap.headline,
          severity: 1,
          hashtag: 'AllDrama',
          buzz: 0,
          buzzColor: '#38bdf8',
          timeLeft: '',
          postCount: 0,
          badgeText: 'Voir historique',
          action: 'drama-open-modal',
          actionTab: 'historique',
        };
      }
      return null;
    }
    var th = eng.getBuzzThreshold(ev.buzz_meter);
    var sevLabels = { 1: 'Faible', 2: 'Modérée', 3: 'Critique' };
    return {
      id: 'drama_news_' + ev.event_id,
      isDramaCard: true,
      eventId: ev.event_id,
      typeLabel: ev.type === 'impersonation' ? 'Usurpation' : 'Bad Buzz',
      title: ev.title,
      detail: ev.summary,
      severity: ev.severity || 1,
      severityLabel: sevLabels[ev.severity] || 'Modérée',
      hashtag: ev.hashtag,
      buzz: Math.round(safeNum(ev.buzz_meter, 0)),
      buzzLabel: th.label,
      buzzColor: th.color,
      phaseLabel: getPhaseMeta(ev.current_phase).label,
      timeLeft: formatHoursLeft(ev),
      postCount: getActiveFeedCount(ev),
      badgeText: 'Gérer',
      action: 'drama-open-modal',
      actionTab: ev.type === 'impersonation' ? 'verification' : 'decisions',
      extraMinor: !!(de.activeMajor && de.activeMinor),
    };
  }

  function renderNewsCardHtml(item, escapeFn) {
    var e = typeof escapeFn === 'function' ? escapeFn : esc;
    if (!item) return '';
    if (item.isRecap) {
      return '<div class="drama-news-card drama-news-recap" role="region" aria-label="Récapitulatif AllDrama">' +
        '<div class="drama-news-top">' +
          '<span class="drama-chip drama-chip-info">AllDrama · Absence</span>' +
          '<button type="button" class="drama-btn-ghost" data-action="drama-dismiss-recap">Fermer</button>' +
        '</div>' +
        '<div class="drama-news-title">' + e(item.detail) + '</div>' +
        '<div class="drama-news-foot">' +
          '<button type="button" class="drama-btn-primary" data-action="drama-open-modal" data-drama-tab="historique">Voir le bilan</button>' +
        '</div>' +
      '</div>';
    }
    var pulseCls = item.buzz >= 61 ? ' drama-pulse-accent' : '';
    return '<div class="drama-news-card drama-sev-' + item.severity + pulseCls + '" role="region" aria-label="Crise AllDrama active">' +
      '<div class="drama-news-top">' +
        '<span class="drama-chip drama-chip-alert">' + e(item.typeLabel) + ' · ' + e(item.severityLabel) + '</span>' +
        '<span class="drama-news-time">' + e(item.timeLeft) + '</span>' +
      '</div>' +
      '<div class="drama-news-title">' + e(item.title) + '</div>' +
      '<div class="drama-news-meta">' +
        '<span class="drama-hashtag">' + e(item.hashtag) + '</span>' +
        '<span>Phase : ' + e(item.phaseLabel) + '</span>' +
        '<span>' + item.postCount + ' réactions</span>' +
      '</div>' +
      '<div class="drama-buzz-track" aria-label="Buzz ' + item.buzz + ' sur 100">' +
        '<div class="drama-buzz-fill" style="width:' + Math.max(4, Math.min(100, item.buzz)) + '%;background:' + e(item.buzzColor) + '"></div>' +
      '</div>' +
      '<div class="drama-news-foot">' +
        '<span class="drama-buzz-txt" style="color:' + e(item.buzzColor) + '">Buzz ' + item.buzz + '/100 · ' + e(item.buzzLabel) + '</span>' +
        '<button type="button" class="drama-btn-primary" data-action="drama-open-modal" data-drama-id="' + e(item.eventId) + '" data-drama-tab="' + e(item.actionTab) + '">Gérer</button>' +
      '</div>' +
      (item.extraMinor ? '<div class="drama-news-extra">+1 alerte d’usurpation d’identité active</div>' : '') +
    '</div>';
  }

  /* ------------------------------------------------------------------------
   * 2. Compact Contextual App Banners (AllX, AllGram, AllTok, AllPress, AllBank, AllCharts, Alltify)
   * ------------------------------------------------------------------------ */
  function renderAppBannerHtml(state, escapeFn, appId) {
    var e = typeof escapeFn === 'function' ? escapeFn : esc;
    var de = state && state.dramaEngine;
    var eng = ENG();
    if (!de || !eng) return '';
    var ev = de.activeMajor || de.activeMinor;
    var streamMult = eng.getStreamMultiplier(state);
    var streamPct = Math.round((streamMult - 1) * 100);
    var ticketMult = eng.getTicketDemandMultiplier(state);
    var ticketPct = Math.round((ticketMult - 1) * 100);

    var suspendedCount = 0;
    if (state.empire && Array.isArray(state.empire.brandDeals)) {
      for (var i = 0; i < state.empire.brandDeals.length; i++) {
        if (state.empire.brandDeals[i] && state.empire.brandDeals[i].dramaSuspended) suspendedCount++;
      }
    }

    var headline = '';
    var sub = '';
    var tab = 'decisions';

    if (appId === 'allbank') {
      if (!ev && suspendedCount === 0 && streamPct === 0) return '';
      headline = suspendedCount > 0
        ? suspendedCount + ' sponsor(s) temporairement suspendu(s)'
        : (ev ? 'Suivi financier AllDrama : ' + ev.hashtag : 'Impact médiatique actif');
      sub = (streamPct !== 0 ? 'Streams ' + (streamPct > 0 ? '+' : '') + streamPct + '% · ' : '') +
            (ticketPct !== 0 ? 'Billetterie ' + (ticketPct > 0 ? '+' : '') + ticketPct + '%' : (ev ? 'Contrats sous observation' : ''));
      tab = 'sponsors';
    } else if (appId === 'alltify' || appId === 'allcharts') {
      if (!ev && streamPct === 0) return '';
      if (de.activeMinor && appId === 'alltify') {
        headline = 'Alerte faux morceau : ' + (de.activeMinor.fakeAccount ? de.activeMinor.fakeAccount.fakeTrackTitle : de.activeMinor.title);
        sub = 'Vérifie l’usurpation pour éviter une confusion sur tes streams.';
        tab = 'verification';
      } else {
        headline = (ev ? 'Effet ' + ev.hashtag : 'Effet AllDrama') + (streamPct !== 0 ? ' (' + (streamPct > 0 ? '+' : '') + streamPct + '% streams)' : '');
        sub = ev ? 'Buzz ' + Math.round(safeNum(ev.buzz_meter, 0)) + '/100 — les classements réagissent à la tendance.' : (de.streamModifiers && de.streamModifiers.label) || '';
        tab = 'reactions';
      }
    } else if (appId === 'allpress') {
      if (!ev) return '';
      headline = 'Dossier média : ' + ev.title;
      sub = 'Rédactions en attente · Publie un communiqué officiel pour apaiser la crise.';
      tab = 'communique';
    } else {
      // allx, allgram, alltok
      if (!ev) return '';
      var prefix = appId === 'allx' ? 'Tendance AllX : ' : (appId === 'allgram' ? 'Stories AllGram : ' : 'Viral AllTok : ');
      headline = prefix + ev.hashtag;
      sub = 'Buzz ' + Math.round(safeNum(ev.buzz_meter, 0)) + '/100 · ' + getActiveFeedCount(ev) + ' réactions · ' + formatHoursLeft(ev);
      tab = 'reactions';
    }

    var th = ev ? eng.getBuzzThreshold(ev.buzz_meter) : { color: streamPct < 0 ? '#fb7185' : '#38bdf8' };
    return '<div class="drama-app-banner" role="status">' +
      '<div class="drama-app-banner-accent" style="background:' + e(th.color) + '"></div>' +
      '<div class="drama-app-banner-body">' +
        '<div class="drama-app-banner-title">' + e(headline) + '</div>' +
        (sub ? '<div class="drama-app-banner-sub">' + e(sub) + '</div>' : '') +
      '</div>' +
      '<button type="button" class="drama-btn-compact" data-action="drama-open-modal"' +
        (ev ? ' data-drama-id="' + e(ev.event_id) + '"' : '') +
        ' data-drama-tab="' + e(tab) + '">Gérer</button>' +
    '</div>';
  }

  /* ------------------------------------------------------------------------
   * 3. Profile / Settings Section (Réputation médiatique, Com', 7 Badges)
   * ------------------------------------------------------------------------ */
  function renderProfileSectionHtml(bridge, state) {
    var eng = ENG();
    var d = DATA();
    if (!eng || !d || !state) return '';
    var de = eng.ensureDramaState(state);
    var rep = eng.getMediaReputation(state);
    var comm = eng.getCommManagerProfile(state);
    var activeEv = de.activeMajor || de.activeMinor;
    var badgesHtml = d.DRAMA_BADGES.map(function (b) {
      var unlocked = de.badges.indexOf(b.id) !== -1;
      return '<div class="drama-badge-card' + (unlocked ? ' is-unlocked' : '') + '">' +
        '<span class="drama-badge-ico" aria-hidden="true">' + esc(b.icon) + '</span>' +
        '<div class="drama-badge-info">' +
          '<div class="drama-badge-name">' + esc(b.label) + '</div>' +
          '<div class="drama-badge-desc">' + esc(b.desc) + '</div>' +
        '</div>' +
        '<span class="drama-badge-state">' + (unlocked ? 'Obtenu' : 'Verrouillé') + '</span>' +
      '</div>';
    }).join('');

    var repColor = rep >= 70 ? '#34d399' : (rep >= 45 ? '#fbbf24' : '#fb7185');
    return '<section class="drama-profile-panel" aria-label="Réputation médiatique et AllDrama">' +
      '<div class="drama-panel-head">' +
        '<div>' +
          '<h3 class="drama-panel-title">Réputation médiatique & AllDrama</h3>' +
          '<p class="drama-panel-sub">' + (activeEv ? 'Crise en cours : ' + esc(activeEv.hashtag) : 'Aucune crise active · ' + de.stats.totalCrises + ' gérée(s)') + '</p>' +
        '</div>' +
        '<button type="button" class="drama-btn-compact" data-action="drama-open-modal" data-drama-tab="' + (activeEv ? 'decisions' : 'historique') + '">' +
          (activeEv ? 'Gérer la crise' : 'Historique') +
        '</button>' +
      '</div>' +
      '<div class="drama-stat-row">' +
        '<div class="drama-stat-box">' +
          '<span class="drama-stat-lbl">Réputation média</span>' +
          '<span class="drama-stat-val" style="color:' + repColor + '">' + rep + '/100</span>' +
          '<div class="drama-buzz-track"><div class="drama-buzz-fill" style="width:' + rep + '%;background:' + repColor + '"></div></div>' +
        '</div>' +
        '<div class="drama-stat-box">' +
          '<span class="drama-stat-lbl">Équipe Com’</span>' +
          '<span class="drama-stat-val">' + esc(comm.hired ? comm.level : 'Aucun') + '</span>' +
          '<span class="drama-stat-hint">' + (comm.hired ? esc(comm.name) + ' · Protection -' + comm.riskReduction + '% risque' : 'Recrute un Attaché de Presse') + '</span>' +
        '</div>' +
      '</div>' +
      '<div class="drama-badges-grid">' + badgesHtml + '</div>' +
    '</section>';
  }

  /* ------------------------------------------------------------------------
   * 4. Full Crisis Modal (6 Tabs + Decisions + Verification + Statement + Social + Sponsors + History)
   * ------------------------------------------------------------------------ */
  function renderTabDecisions(ev, state, d) {
    if (!ev) {
      return '<div class="drama-empty">Aucune crise médiatique active pour le moment. Consulte l’onglet Historique pour revoir tes bilans.</div>';
    }
    if (ev.type === 'impersonation') {
      var comm = ENG().getCommManagerProfile(state);
      var impCards = d.IMPERSONATION_DECISIONS.map(function (opt) {
        var locked = opt.requiresComm && !comm.hired;
        return '<div class="drama-choice-card' + (locked ? ' is-locked' : '') + '">' +
          '<div class="drama-choice-top">' +
            '<span class="drama-choice-title">' + esc(opt.label) + '</span>' +
            '<span class="drama-chip">' + esc(opt.badge) + '</span>' +
          '</div>' +
          '<p class="drama-choice-desc">' + esc(opt.desc) + '</p>' +
          '<p class="drama-choice-preview">' + esc(opt.preview) + '</p>' +
          '<button type="button" class="drama-btn-primary" data-action="drama-choose-imp" data-drama-option="' + esc(opt.id) + '"' + (locked ? ' disabled' : '') + '>' +
            (locked ? 'Attaché de Presse requis' : 'Appliquer') +
          '</button>' +
        '</div>';
      }).join('');
      return '<div class="drama-section-intro">' +
        '<strong>Compte suspect :</strong> ' + esc(ev.fakeAccount ? ev.fakeAccount.handle : '') +
        (ev.verificationDone
          ? ' <span class="drama-chip drama-chip-ok">Vérifié</span>'
          : ' <span class="drama-chip drama-chip-warn">À vérifier</span>') +
        '<p class="drama-muted">En cas d’inaction pendant 7 jours in-game, une confusion (faux album / deepfake) pourra réduire temporairement tes streams de 5 à 15 %.</p>' +
      '</div>' +
      '<div class="drama-choices-list">' + impCards + '</div>';
    }

    // Bad Buzz: Phase 2 (Escalation A/B/C) or Phase 3 (Peak Branching)
    var out = '';
    if (!ev.escalation_choice) {
      out += '<div class="drama-section-intro">' +
        '<strong>1re décision (Phase Escalade)</strong>' +
        '<p class="drama-muted">Choisis ta stratégie initiale. Les effets comportent une part d’incertitude liée à ta réputation et à ton équipe Com’.</p>' +
      '</div><div class="drama-choices-list">';
      d.ESCALATION_DECISIONS.forEach(function (opt) {
        out += '<div class="drama-choice-card">' +
          '<div class="drama-choice-top">' +
            '<span class="drama-choice-title">' + esc(opt.label) + '</span>' +
            '<span class="drama-chip">' + esc(opt.badge) + '</span>' +
          '</div>' +
          '<p class="drama-choice-desc">' + esc(opt.desc) + '</p>' +
          '<p class="drama-choice-preview">' + esc(opt.preview) + '</p>' +
          '<button type="button" class="drama-btn-primary" data-action="drama-choose-esc" data-drama-option="' + esc(opt.id) + '">Choisir</button>' +
        '</div>';
      });
      out += '</div>';
    } else if (!ev.peak_choice) {
      var branch = (d.PEAK_DECISIONS && d.PEAK_DECISIONS[ev.escalation_choice]) || [];
      out += '<div class="drama-section-intro">' +
        '<strong>2e décision (Pic médiatique)</strong>' +
        '<p class="drama-muted">Suite directe de ton choix initial (' + esc(ev.escalation_choice) + ') : cette décision conclut le cycle de 72h.</p>' +
      '</div><div class="drama-choices-list">';
      branch.forEach(function (opt) {
        out += '<div class="drama-choice-card">' +
          '<div class="drama-choice-top">' +
            '<span class="drama-choice-title">' + esc(opt.label) + '</span>' +
            (opt.cashCost ? '<span class="drama-chip">' + opt.cashCost + ' €</span>' : '') +
          '</div>' +
          '<p class="drama-choice-desc">' + esc(opt.desc) + '</p>' +
          '<p class="drama-choice-preview">' + esc(opt.preview) + '</p>' +
          '<button type="button" class="drama-btn-primary" data-action="drama-choose-peak" data-drama-option="' + esc(opt.id) + '">Exécuter</button>' +
        '</div>';
      });
      out += '</div>';
    }

    out += '<div class="drama-clock-bar">' +
      '<span class="drama-muted">Simuler le temps :</span>' +
      '<button type="button" class="drama-btn-compact" data-action="drama-advance-hours" data-hours="6">+6h</button>' +
      '<button type="button" class="drama-btn-compact" data-action="drama-advance-hours" data-hours="24">+24h</button>' +
    '</div>';
    return out;
  }

  function renderTabReactions(ev, ui, state) {
    if (!ev) return '<div class="drama-empty">Aucune réaction en cours.</div>';
    var posts = Array.isArray(ev.generated_posts) ? ev.generated_posts : [];
    var limit = Math.max(20, safeNum(ui && ui.dramaPostsLimit, 20));
    var visible = posts.slice(0, limit);
    var mp = Array.isArray(ev.multiplayer_reactions) ? ev.multiplayer_reactions : [];
    var auto = Array.isArray(ev.autonomous_reactions) ? ev.autonomous_reactions : [];

    var html = '';
    if (ev.rumorNote) {
      html += '<div class="drama-rumor-notice">Note éditoriale : ' + esc(ev.rumorNote) + '</div>';
    }

    // Multiplayer player reactions (if online or present)
    var canReactOnline = !!(state && state.playerId && global.AllStarzFirebaseRTDB && typeof global.AllStarzFirebaseRTDB.addDramaReaction === 'function');
    if (canReactOnline) {
      html += '<form class="drama-react-form" data-form="drama-react-form">' +
        '<input type="hidden" name="eventId" value="' + esc(ev.event_id) + '">' +
        '<input type="text" name="text" maxlength="160" placeholder="Publier une réaction (multijoueur)..." class="drama-input" required>' +
        '<button type="submit" class="drama-btn-compact">Envoyer</button>' +
      '</form>';
    }
    if (mp.length > 0) {
      html += '<div class="drama-subhead">Réactions de joueurs (' + mp.length + ')</div>';
      mp.forEach(function (r) {
        html += '<div class="drama-post-card is-player">' +
          '<div class="drama-post-head"><strong>' + esc(r.authorName || 'Artiste') + '</strong> <span class="drama-chip">' + esc(r.stance || 'Avis') + '</span></div>' +
          '<div class="drama-post-txt">' + esc(r.text) + '</div>' +
        '</div>';
      });
    }

    if (auto.length > 0) {
      html += '<div class="drama-subhead">Réactions de l’industrie</div>';
      auto.forEach(function (a) {
        html += '<div class="drama-post-card is-auto">' +
          '<div class="drama-post-head"><strong>' + esc(a.actor) + '</strong> <span class="drama-chip">' + esc(a.stance) + '</span></div>' +
          '<div class="drama-post-txt">' + esc(a.text) + '</div>' +
        '</div>';
      });
    }

    html += '<div class="drama-subhead">Fil social (' + posts.length + ' publications)</div>';
    visible.forEach(function (p) {
      var sentCls = p.sentiment === 'support' ? ' is-support' : (p.sentiment === 'negative' ? ' is-neg' : '');
      html += '<article class="drama-post-card' + sentCls + '">' +
        '<div class="drama-post-head">' +
          '<strong>' + esc(p.authorName) + (p.verified ? ' ✓' : '') + '</strong>' +
          '<span class="drama-muted">' + esc(p.authorHandle) + ' · ' + esc(p.platform) + '</span>' +
          (p.isRumor ? '<span class="drama-chip drama-chip-warn">Rumeur</span>' : '') +
        '</div>' +
        '<p class="drama-post-txt">' + esc(p.text) + '</p>' +
        '<div class="drama-post-foot"><span>' + safeNum(p.likes, 0) + ' j’aime</span><span>' + safeNum(p.reposts, 0) + ' partages</span>' + (p.lang === 'en' ? '<span>EN</span>' : '') + '</div>' +
      '</article>';
    });

    if (posts.length > limit) {
      html += '<button type="button" class="drama-btn-ghost drama-full-btn" data-action="drama-load-more-posts">Charger plus (' + (posts.length - limit) + ')</button>';
    }
    return html;
  }

  function renderTabSponsors(ev, state) {
    var deals = (state && state.empire && Array.isArray(state.empire.brandDeals)) ? state.empire.brandDeals : [];
    if (deals.length === 0) {
      return '<div class="drama-empty">Aucun contrat sponsor actif dans ton Empire. Les crises médiatiques n’affectent que tes partenariats réels.</div>';
    }
    var byId = {};
    if (ev && Array.isArray(ev.affected_contracts)) {
      ev.affected_contracts.forEach(function (c) { byId[c.dealId] = c; });
    }
    return '<div class="drama-choices-list">' + deals.map(function (deal) {
      var impact = byId[deal.id];
      var status = deal.dramaSuspended ? 'Suspendu (temporaire)' : (impact ? impact.reaction : 'Contrat maintenu');
      var cls = deal.dramaSuspended ? 'drama-chip-alert' : (impact && impact.statusTag !== 'maintained' ? 'drama-chip-warn' : 'drama-chip-ok');
      return '<div class="drama-choice-card">' +
        '<div class="drama-choice-top">' +
          '<span class="drama-choice-title">' + esc(deal.partner || 'Partenaire') + '</span>' +
          '<span class="drama-chip ' + cls + '">' + esc(status) + '</span>' +
        '</div>' +
        '<p class="drama-choice-desc">' + esc(deal.title || 'Partenariat marque') + '</p>' +
      '</div>';
    }).join('') + '</div>';
  }

  function renderTabVerification(ev, d) {
    if (!ev || ev.type !== 'impersonation') {
      return '<div class="drama-empty">Aucune vérification d’usurpation d’identité en attente.</div>';
    }
    var fa = ev.fakeAccount || {};
    return '<div class="drama-section-intro">' +
      '<strong>Analyse du compte suspect :</strong> ' + esc(fa.displayName || '') + ' (' + esc(fa.handle || '') + ')' +
      '<p class="drama-muted">Créé il y a ' + safeNum(fa.createdDaysAgo, 3) + ' jours · Contenu attribué : « ' + esc(fa.fakeTrackTitle || '') + ' ». Sélectionne les indices concordants (un compte récent ou non certifié seul ne suffit jamais).</p>' +
    '</div>' +
    '<form class="drama-verify-form" data-form="drama-verify-form">' +
      d.VERIFICATION_CLUES.map(function (cl) {
        return '<label class="drama-check-row">' +
          '<input type="checkbox" name="clues" value="' + esc(cl.id) + '">' +
          '<div><strong>' + esc(cl.label) + '</strong><div class="drama-muted">' + esc(cl.note) + '</div></div>' +
        '</label>';
      }).join('') +
      '<div class="drama-verify-foot">' +
        (ev.verificationDone ? '<span class="drama-chip drama-chip-ok">Confirmé (' + safeNum(ev.verificationScore, 0) + ' pts)</span>' : '') +
        '<button type="submit" class="drama-btn-primary">Vérifier les indices</button>' +
      '</div>' +
    '</form>';
  }

  function renderTabCommunique(ev, state, d) {
    if (!ev) return '<div class="drama-empty">Aucune crise active à commenter.</div>';
    var comm = ENG().getCommManagerProfile(state);
    return '<div class="drama-section-intro">' +
      '<strong>Publier un communiqué officiel (AllPress)</strong>' +
      '<p class="drama-muted">' + (comm.hired ? 'Appuyé par ' + esc(comm.name) + ' (' + esc(comm.level) + ') — bonus de qualité actif.' : 'Sans Attaché de Presse, l’impact dépend uniquement du ton choisi.') + '</p>' +
    '</div>' +
    '<form class="drama-statement-form" data-form="drama-statement-form">' +
      '<label class="drama-field-lbl" for="dramaToneSelect">Ton du communiqué</label>' +
      '<select id="dramaToneSelect" name="tone" class="drama-input">' +
        d.STATEMENT_TONES.map(function (t) {
          return '<option value="' + esc(t.id) + '">' + esc(t.label) + ' (Rép. ' + (t.repBonus >= 0 ? '+' : '') + t.repBonus + ', Buzz ' + (t.buzzDelta >= 0 ? '+' : '') + t.buzzDelta + ')</option>';
        }).join('') +
      '</select>' +
      '<label class="drama-field-lbl" for="dramaStmtText">Message (optionnel, 260 car. max)</label>' +
      '<textarea id="dramaStmtText" name="text" maxlength="260" rows="3" class="drama-textarea" placeholder="Explique ta position avec calme et clarté..."></textarea>' +
      '<button type="submit" class="drama-btn-primary">Diffuser sur AllPress</button>' +
    '</form>';
  }

  function renderTabHistorique(state, d) {
    var de = state && state.dramaEngine;
    var hist = (de && Array.isArray(de.history)) ? de.history : [];
    var st = (de && de.stats) || {};
    var summary = '<div class="drama-stat-row">' +
      '<div class="drama-stat-box"><span class="drama-stat-lbl">Crises résolues</span><span class="drama-stat-val">' + safeNum(st.totalCrises, 0) + '</span></div>' +
      '<div class="drama-stat-box"><span class="drama-stat-lbl">Bien gérées</span><span class="drama-stat-val" style="color:#34d399">' + safeNum(st.goodManaged, 0) + '</span></div>' +
      '<div class="drama-stat-box"><span class="drama-stat-lbl">Badges</span><span class="drama-stat-val">' + (de && Array.isArray(de.badges) ? de.badges.length : 0) + '/' + d.DRAMA_BADGES.length + '</span></div>' +
    '</div>';
    if (hist.length === 0) {
      return summary + '<div class="drama-empty">Aucune crise médiatique dans l’historique.</div>';
    }
    var list = hist.map(function (h) {
      var outCls = h.outcome === 'reussi' ? 'drama-chip-ok' : (h.outcome === 'echec' ? 'drama-chip-alert' : 'drama-chip-warn');
      var outLbl = h.outcome === 'reussi' ? 'Maîtrisée' : (h.outcome === 'echec' ? 'Échec' : 'Mitigée');
      return '<div class="drama-choice-card">' +
        '<div class="drama-choice-top">' +
          '<span class="drama-choice-title">' + esc(h.title) + '</span>' +
          '<span class="drama-chip ' + outCls + '">' + outLbl + '</span>' +
        '</div>' +
        '<p class="drama-choice-desc">' + esc(h.summary) + '</p>' +
        '<p class="drama-choice-preview">' + esc(h.hashtag) + ' · Pic Buzz ' + safeNum(h.peak_buzz, 0) + '/100' + (h.economicImpact ? ' · Coût ' + h.economicImpact + ' €' : '') + (h.internationalized ? ' · International' : '') + '</p>' +
      '</div>';
    }).join('');
    return summary + '<div class="drama-choices-list">' + list + '</div>';
  }

  function renderModalHtml(bridge, state, ui) {
    var eng = ENG();
    var d = DATA();
    if (!eng || !d || !state) return '';
    var de = eng.ensureDramaState(state);
    var ev = getActiveEvent(state, ui && ui.dramaEventId);
    var tab = (ui && ui.dramaTab) || (ev ? (ev.type === 'impersonation' ? 'verification' : 'decisions') : 'historique');
    var th = ev ? eng.getBuzzThreshold(ev.buzz_meter) : { label: 'Calme', color: '#38bdf8' };
    var markets = (ev && Array.isArray(ev.affected_markets)) ? ev.affected_markets.map(function (m) { return m.label; }).join(', ') : '';

    var switchHtml = '';
    if (de.activeMajor && de.activeMinor) {
      switchHtml = '<div class="drama-switcher">' +
        '<button type="button" class="drama-btn-compact' + (ev && ev.event_id === de.activeMajor.event_id ? ' is-active' : '') + '" data-action="drama-open-crisis-id" data-drama-id="' + esc(de.activeMajor.event_id) + '">Bad Buzz</button>' +
        '<button type="button" class="drama-btn-compact' + (ev && ev.event_id === de.activeMinor.event_id ? ' is-active' : '') + '" data-action="drama-open-crisis-id" data-drama-id="' + esc(de.activeMinor.event_id) + '">Usurpation</button>' +
      '</div>';
    }

    var timelineHtml = '';
    if (ev && ev.type === 'bad_buzz') {
      timelineHtml = '<div class="drama-timeline" aria-label="Phases de la crise">' +
        d.PHASE_DEFS.map(function (ph) {
          var cls = ph.id < ev.current_phase ? ' is-done' : (ph.id === ev.current_phase ? ' is-current' : '');
          return '<div class="drama-phase-step' + cls + '">' +
            '<span class="drama-phase-num">' + ph.id + '</span>' +
            '<span class="drama-phase-lbl">' + esc(ph.label) + '</span>' +
          '</div>';
        }).join('') +
      '</div>';
    }

    var tabs = [
      { id: 'decisions', label: 'Décisions' },
      { id: 'reactions', label: 'Réactions' },
      { id: 'sponsors', label: 'Sponsors' },
      { id: 'verification', label: 'Vérification' },
      { id: 'communique', label: 'Communiqué' },
      { id: 'historique', label: 'Historique' },
    ];
    var tabBarHtml = '<div class="drama-tabs" role="tablist">' +
      tabs.map(function (t) {
        return '<button type="button" role="tab" aria-selected="' + (tab === t.id ? 'true' : 'false') + '" class="drama-tab' + (tab === t.id ? ' is-active' : '') + '" data-action="drama-tab" data-drama-tab="' + t.id + '">' + esc(t.label) + '</button>';
      }).join('') +
    '</div>';

    var bodyHtml = '';
    if (tab === 'reactions') bodyHtml = renderTabReactions(ev, ui, state);
    else if (tab === 'sponsors') bodyHtml = renderTabSponsors(ev, state);
    else if (tab === 'verification') bodyHtml = renderTabVerification(ev, d);
    else if (tab === 'communique') bodyHtml = renderTabCommunique(ev, state, d);
    else if (tab === 'historique') bodyHtml = renderTabHistorique(state, d);
    else bodyHtml = renderTabDecisions(ev, state, d);

    var pulseCls = (ev && (ev.current_phase === 1 || ev.current_phase === 3 || ev.buzz_meter >= 86)) ? ' drama-modal-pulse' : '';
    return '<div class="drama-modal-backdrop" role="dialog" aria-modal="true" aria-label="Centre AllDrama">' +
      '<div class="drama-modal-sheet' + pulseCls + '">' +
        '<div class="drama-modal-head">' +
          '<div>' +
            '<div class="drama-chip drama-chip-alert">AllDrama Engine 1.1</div>' +
            '<h2 class="drama-modal-title">' + esc(ev ? ev.title : 'Historique médiatique') + '</h2>' +
            (ev ? '<div class="drama-news-meta"><span class="drama-hashtag">' + esc(ev.hashtag) + '</span><span>' + esc(formatHoursLeft(ev)) + '</span>' + (markets ? '<span>' + esc(markets) + '</span>' : '') + '</div>' : '') +
          '</div>' +
          '<button type="button" class="drama-close-btn" data-action="drama-close-modal" aria-label="Fermer">✕</button>' +
        '</div>' +
        switchHtml +
        (ev ? '<div class="drama-meter-box">' +
          '<div class="drama-meter-head"><span>Buzz médiatique</span><strong style="color:' + esc(th.color) + '">' + Math.round(safeNum(ev.buzz_meter, 0)) + '/100 · ' + esc(th.label) + '</strong></div>' +
          '<div class="drama-buzz-track"><div class="drama-buzz-fill" style="width:' + Math.max(4, Math.min(100, safeNum(ev.buzz_meter, 0))) + '%;background:' + esc(th.color) + '"></div></div>' +
        '</div>' : '') +
        timelineHtml +
        tabBarHtml +
        '<div class="drama-modal-body">' + bodyHtml + '</div>' +
      '</div>' +
    '</div>';
  }

  /* ------------------------------------------------------------------------
   * 5. Action & Form Delegation
   * ------------------------------------------------------------------------ */
  function toastMsg(bridge, msg, kind) {
    if (bridge && typeof bridge.toast === 'function') bridge.toast(msg, kind || 'info');
  }

  function commitState(bridge) {
    if (bridge && typeof bridge.commit === 'function') bridge.commit(false);
  }

  function handleAction(action, target, bridge, state, ui) {
    var eng = ENG();
    if (!eng || !action || action.indexOf('drama-') !== 0) return false;

    if (action === 'drama-open-modal') {
      ui.showDramaModal = true;
      var reqId = target && target.getAttribute ? target.getAttribute('data-drama-id') : '';
      var reqTab = target && target.getAttribute ? target.getAttribute('data-drama-tab') : '';
      ui.dramaEventId = reqId || null;
      ui.dramaTab = reqTab || null;
      ui.dramaPostsLimit = 20;
      if (bridge && typeof bridge.render === 'function') bridge.render();
      return true;
    }
    if (action === 'drama-close-modal') {
      ui.showDramaModal = false;
      if (bridge && typeof bridge.render === 'function') bridge.render();
      return true;
    }
    if (action === 'drama-tab') {
      ui.dramaTab = (target && target.getAttribute('data-drama-tab')) || 'decisions';
      if (bridge && typeof bridge.render === 'function') bridge.render();
      return true;
    }
    if (action === 'drama-open-crisis-id') {
      ui.dramaEventId = (target && target.getAttribute('data-drama-id')) || null;
      if (bridge && typeof bridge.render === 'function') bridge.render();
      return true;
    }
    if (action === 'drama-dismiss-recap') {
      if (state && state.dramaEngine) state.dramaEngine.offlineRecap = null;
      commitState(bridge);
      return true;
    }
    if (action === 'drama-load-more-posts') {
      ui.dramaPostsLimit = safeNum(ui.dramaPostsLimit, 20) + 20;
      if (bridge && typeof bridge.render === 'function') bridge.render();
      return true;
    }
    if (action === 'drama-advance-hours') {
      var hrs = Math.max(1, Math.min(24, safeNum(target && target.getAttribute('data-hours'), 6)));
      eng.advanceDramaHours(state, hrs, bridge);
      eng.processPendingConsequences(state, bridge);
      toastMsg(bridge, 'Temps médiatique avancé de +' + hrs + 'h.', 'info');
      commitState(bridge);
      return true;
    }
    if (action === 'drama-choose-esc') {
      var optEsc = target && target.getAttribute('data-drama-option');
      var resEsc = eng.chooseEscalationDecision(state, optEsc, bridge);
      toastMsg(bridge, resEsc.message, resEsc.ok ? 'success' : 'error');
      commitState(bridge);
      return true;
    }
    if (action === 'drama-choose-peak') {
      var optPk = target && target.getAttribute('data-drama-option');
      var resPk = eng.choosePeakDecision(state, optPk, bridge);
      toastMsg(bridge, resPk.message, resPk.ok ? 'success' : 'error');
      if (resPk.ok) ui.dramaTab = 'historique';
      commitState(bridge);
      return true;
    }
    if (action === 'drama-choose-imp') {
      var optImp = target && target.getAttribute('data-drama-option');
      var resImp = eng.resolveImpersonationAction(state, optImp, bridge);
      toastMsg(bridge, resImp.message, resImp.ok ? 'success' : 'error');
      if (resImp.ok && (!state.dramaEngine || !state.dramaEngine.activeMinor)) ui.dramaTab = 'historique';
      commitState(bridge);
      return true;
    }
    return false;
  }

  function handleSubmit(form, bridge, state, ui) {
    var eng = ENG();
    if (!eng || !form) return false;
    var fType = form.getAttribute('data-form') || '';
    if (fType.indexOf('drama-') !== 0) return false;

    if (fType === 'drama-verify-form') {
      var checks = form.querySelectorAll('input[name="clues"]:checked');
      var ids = [];
      for (var i = 0; i < checks.length; i++) ids.push(checks[i].value);
      var rv = eng.verifyImpersonationClues(state, ids);
      toastMsg(bridge, rv.message, rv.verified ? 'success' : 'warn');
      if (rv.verified) ui.dramaTab = 'decisions';
      commitState(bridge);
      return true;
    }
    if (fType === 'drama-statement-form') {
      var toneEl = form.querySelector('[name="tone"]');
      var txtEl = form.querySelector('[name="text"]');
      var rs = eng.submitOfficialStatement(state, toneEl ? toneEl.value : 'professionnel', txtEl ? txtEl.value : '', bridge);
      toastMsg(bridge, rs.message, rs.ok ? 'success' : 'error');
      commitState(bridge);
      return true;
    }
    if (fType === 'drama-react-form') {
      var eidEl = form.querySelector('[name="eventId"]');
      var rtxtEl = form.querySelector('[name="text"]');
      var eid = eidEl ? eidEl.value : '';
      var rtxt = rtxtEl ? String(rtxtEl.value || '').trim().slice(0, 160) : '';
      if (!rtxt || !eid) return true;
      var reactionObj = {
        id: 'mp_' + (state.playerId || 'anon') + '_' + Date.now(),
        playerId: String(state.playerId || ''),
        authorName: (state.artist && state.artist.stageName) || 'Artiste',
        stance: 'Réaction',
        text: rtxt,
        createdAt: Date.now(),
      };
      eng.mergeRemoteReaction(state, eid, reactionObj);
      if (global.AllStarzFirebaseRTDB && typeof global.AllStarzFirebaseRTDB.addDramaReaction === 'function') {
        try { global.AllStarzFirebaseRTDB.addDramaReaction(eid, reactionObj); } catch (_) {}
      }
      if (rtxtEl) rtxtEl.value = '';
      toastMsg(bridge, 'Réaction publiée.', 'success');
      commitState(bridge);
      return true;
    }
    return false;
  }

  global.StarzDramaUI = {
    buildNewsItem: buildNewsItem,
    renderNewsCardHtml: renderNewsCardHtml,
    renderAppBannerHtml: renderAppBannerHtml,
    renderProfileSectionHtml: renderProfileSectionHtml,
    renderModalHtml: renderModalHtml,
    handleAction: handleAction,
    handleSubmit: handleSubmit,
  };
})(typeof window !== 'undefined' ? window : globalThis);
