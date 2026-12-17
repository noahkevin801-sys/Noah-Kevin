(function (global) {
  'use strict';

  function getD() {
    return global.StarzTourData;
  }

  function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
  }

  function toInt(v, fallback) {
    var n = Number(v);
    if (!Number.isFinite(n)) return fallback || 0;
    return Math.round(n);
  }

  var TourPersistence = {
    migrateTourV31: function (tour, state) {
      if (!tour || typeof tour !== 'object') return null;
      var D = getD();
      if (!tour.tourType) tour.tourType = 'international_tour';
      if (!tour.managementMode) tour.managementMode = 'assisted';
      if (!tour.phase) {
        var played = Array.isArray(tour.dates) ? tour.dates.filter(function (d) { return d.status === 'played'; }).length : 0;
        var scheduled = Array.isArray(tour.dates) ? tour.dates.filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; }).length : 0;
        if (tour.status === 'completed') tour.phase = 'bilan';
        else if (played > 0) tour.phase = 'execution';
        else if (scheduled > 0) tour.phase = 'booking';
        else tour.phase = 'conception';
      }
      if (!tour.description) tour.description = '';
      if (!tour.linkedProjectId) tour.linkedProjectId = '';
      if (!tour.posterUrl) tour.posterUrl = '';
      if (!tour.goals || typeof tour.goals !== 'object') {
        tour.goals = { targetRevenue: 15000, targetAttendance: 3000, targetQuality: 78, targetCountries: 3 };
      }
      if (!tour.regionalFame || typeof tour.regionalFame !== 'object') tour.regionalFame = {};
      if (!Array.isArray(tour.eventsLog)) tour.eventsLog = [];

      if (!tour.ticketConfig || typeof tour.ticketConfig !== 'object') {
        tour.ticketConfig = {
          dynamicPricing: true,
          categories: {
            standard: { price: 38, share: 0.62 },
            premium: { price: 78, share: 0.22 },
            vip: { price: 145, share: 0.11 },
            backstage: { price: 290, share: 0.05 },
          },
          globalSalesGoal: 5000,
        };
      }

      if (D) {
        D.ScheduleEngine.ensureScheduleStore(tour);
        D.SetlistEngine.ensureSetlistStore(tour, state);
        D.ShowEngine.ensureShowConfig(tour, null);
        D.ShowEngine.ensureMovieProject(tour, null);
      }

      if (Array.isArray(tour.dates)) {
        tour.dates.forEach(function (d) {
          if (!d.schedulePresetId) d.schedulePresetId = 'concert_standard';
          if (typeof d.vipPrice !== 'number') d.vipPrice = Math.round((d.ticketPrice || 35) * 2.2);
          if (typeof d.premiumPrice !== 'number') d.premiumPrice = Math.round((d.ticketPrice || 35) * 1.65);
          if (typeof d.backstagePrice !== 'number') d.backstagePrice = Math.round((d.ticketPrice || 35) * 4.5);
          if (!d.ticketDemandStatus) d.ticketDemandStatus = 'normal';
        });
      }

      return tour;
    },

    refreshPhase: function (tour) {
      if (!tour) return 'conception';
      var dates = Array.isArray(tour.dates) ? tour.dates : [];
      var active = dates.filter(function (d) { return d.status !== 'cancelled'; });
      var played = active.filter(function (d) { return d.status === 'played'; });
      var scheduled = active.filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });

      if (tour.status === 'completed' || (active.length > 0 && scheduled.length === 0 && played.length === active.length)) {
        tour.phase = 'bilan';
      } else if (played.length > 0) {
        tour.phase = 'execution';
      } else if (scheduled.length > 0) {
        var totalLocalPromo = scheduled.reduce(function (s, d) { return s + (d.localPromo || 0); }, 0);
        var totalPresold = scheduled.reduce(function (s, d) { return s + (d.ticketsSold || d.presoldTickets || 0); }, 0);
        tour.phase = (totalLocalPromo > 0 || totalPresold > 50) ? 'promotion' : 'booking';
      } else {
        tour.phase = 'conception';
      }
      return tour.phase;
    },
  };

  var TicketEngine = {
    getCategorySpecs: function (tour, dateObj) {
      var D = getD();
      var baseCats = D ? D.TICKET_CATEGORIES : [];
      var cfg = (tour && tour.ticketConfig && tour.ticketConfig.categories) || {};
      var cap = dateObj ? Math.max(50, toInt(dateObj.capacity, 800)) : 800;

      return baseCats.map(function (c) {
        var custom = cfg[c.key] || {};
        var price = dateObj && c.key === 'standard' && dateObj.ticketPrice
          ? toInt(dateObj.ticketPrice, c.defaultPrice)
          : toInt(custom.price, c.defaultPrice);
        if (dateObj) {
          if (c.key === 'premium' && dateObj.premiumPrice) price = toInt(dateObj.premiumPrice, price);
          if (c.key === 'vip' && dateObj.vipPrice) price = toInt(dateObj.vipPrice, price);
          if (c.key === 'backstage' && dateObj.backstagePrice) price = toInt(dateObj.backstagePrice, price);
        }
        var share = typeof custom.share === 'number' ? custom.share : c.defaultShare;
        var quota = Math.max(0, Math.round(cap * share));
        return {
          key: c.key,
          label: c.label,
          desc: c.desc,
          color: c.color,
          price: Math.max(5, price),
          share: share,
          quota: quota,
        };
      });
    },

    evaluateDateDemand: function (bridge, state, tour, dateObj) {
      var D = getD();
      if (!dateObj) return { status: 'normal', label: 'Demande normale', fillPct: 0, recommendedPrice: 35, actionHint: '' };
      var cap = Math.max(50, toInt(dateObj.capacity, 600));
      var sold = Math.min(cap, Math.max(0, toInt(dateObj.ticketsSold || dateObj.presoldTickets || 0, 0)));
      var fillPct = Math.round((sold / cap) * 100);

      var city = D && bridge ? D.VenueEngine.findCity(bridge, state, dateObj.cityId) : { id: dateObj.cityId, continent: dateObj.continent, costTier: 2 };
      var cityFame = D ? D.getCityFameScore(state, tour, city) : 25;
      var hype = state && state.artist ? clamp(toInt(state.artist.hype, 15), 0, 100) : 15;
      var promoBoost = Math.min(28, Math.round((dateObj.localPromo || 0) / 30));

      var recPrice = clamp(Math.round(22 + cityFame * 0.42 + hype * 0.25 + (cap >= 12000 ? 18 : (cap >= 3500 ? 8 : 0))), 15, 220);
      var currentPrice = Math.max(8, toInt(dateObj.ticketPrice, recPrice));
      var priceRatio = currentPrice / Math.max(12, recPrice);

      var velocityScore = clamp(Math.round(cityFame * 0.55 + hype * 0.45 + promoBoost - (priceRatio - 1) * 48), 5, 100);
      var status = 'normal';
      var label = 'Ventes régulières';
      var actionHint = '';

      if (fillPct >= 99) {
        status = 'sold_out';
        label = 'Complet (Sold Out)';
        actionHint = 'Salle pleine ! Envisage une 2e date ou une salle supérieure.';
      } else if (fillPct >= 85 || velocityScore >= 82) {
        status = 'almost_sold_out';
        label = 'Presque complet';
        actionHint = 'Forte traction : hausse tarifaire +12% recommandée.';
      } else if (velocityScore >= 65) {
        status = 'high';
        label = 'Forte demande';
        actionHint = 'Dynamique excellente : tu peux optimiser le prix VIP.';
      } else if (fillPct < 30 && priceRatio > 1.22) {
        status = 'low_fill';
        label = 'Faible remplissage';
        actionHint = 'Tarif trop élevé pour ta notoriété locale : baisse à ' + recPrice + ' € ou lance une promo.';
      } else if (velocityScore < 38) {
        status = 'slow';
        label = 'Ventes lentes';
        actionHint = 'Stimule cette ville via promo locale ou ajustement tarifaire (' + recPrice + ' €).';
      }

      dateObj.ticketDemandStatus = status;
      return {
        status: status,
        label: label,
        fillPct: fillPct,
        velocityScore: velocityScore,
        currentPrice: currentPrice,
        recommendedPrice: recPrice,
        actionHint: actionHint,
      };
    },

    applyRecommendedPricing: function (bridge, state, tour, dateId) {
      if (!tour || !Array.isArray(tour.dates)) return { ok: false, msg: 'Aucune tournée.' };
      var count = 0;
      tour.dates.forEach(function (d) {
        if (d.status === 'played' || d.status === 'cancelled') return;
        if (dateId && d.id !== dateId) return;
        var ev = TicketEngine.evaluateDateDemand(bridge, state, tour, d);
        var nextStd = ev.recommendedPrice;
        if (ev.status === 'almost_sold_out' || ev.status === 'high') {
          nextStd = Math.max(nextStd, Math.round(d.ticketPrice * 1.12));
        }
        d.ticketPrice = clamp(nextStd, 12, 240);
        d.premiumPrice = Math.round(d.ticketPrice * 1.75);
        d.vipPrice = Math.round(d.ticketPrice * 2.8);
        d.backstagePrice = Math.round(d.ticketPrice * 5.2);
        count += 1;
      });
      if (tour.dates.length > 0 && count > 0) {
        var sample = tour.dates.find(function (d) { return d.status !== 'cancelled'; });
        if (sample && tour.ticketConfig && tour.ticketConfig.categories) {
          tour.ticketConfig.categories.standard.price = sample.ticketPrice;
          tour.ticketConfig.categories.premium.price = sample.premiumPrice || Math.round(sample.ticketPrice * 1.75);
          tour.ticketConfig.categories.vip.price = sample.vipPrice || Math.round(sample.ticketPrice * 2.8);
          tour.ticketConfig.categories.backstage.price = sample.backstagePrice || Math.round(sample.ticketPrice * 5.2);
        }
      }
      return {
        ok: count > 0,
        count: count,
        msg: count > 0 ? 'Tarifs optimisés selon la demande sur ' + count + ' date(s).' : 'Aucune date modifiable.',
      };
    },
  };

  var BookingEngine = {
    pickBestVenueForArtist: function (bridge, state, tour, city, forcedScale) {
      var venues = bridge && bridge.getVenuesForCity ? bridge.getVenuesForCity(state, city.id) : [];
      if (!venues || venues.length === 0) return null;
      var D = getD();
      var fame = D ? D.getCityFameScore(state, tour, city) : 20;
      var fans = state && state.artist ? Math.max(0, toInt(state.artist.fans, 0)) : 0;
      var targetCap = 650;

      if (forcedScale === 'club') targetCap = 900;
      else if (forcedScale === 'theater') targetCap = 3200;
      else if (forcedScale === 'arena') targetCap = 14000;
      else if (forcedScale === 'stadium') targetCap = 45000;
      else {
        // Automatic scaling by artist fame & fanbase (from 300-cap clubs to 80,000+ stadiums)
        if (fans >= 800000 || fame >= 88) targetCap = 48000;
        else if (fans >= 220000 || fame >= 72) targetCap = 16000;
        else if (fans >= 45000 || fame >= 52) targetCap = 5200;
        else if (fans >= 8000 || fame >= 32) targetCap = 1800;
        else targetCap = 550;
      }

      var sorted = venues.slice().sort(function (a, b) {
        return Math.abs((a.capacity || 500) - targetCap) - Math.abs((b.capacity || 500) - targetCap);
      });
      return sorted[0];
    },

    autoBookTour: function (bridge, state, tour, opts) {
      if (!tour || !state) return { ok: false, msg: 'Aucune tournée active.' };
      var D = getD();
      TourPersistence.migrateTourV31(tour, state);

      var targetDates = clamp(toInt(opts && opts.targetDates, 12), 1, 240);
      var continentFilter = (opts && opts.continentFilter) || 'all';
      var spacingDays = clamp(toInt(opts && opts.spacingDays, 2), 1, 14);
      var venueScale = (opts && opts.venueScale) || 'auto';
      var replaceScheduled = !!(opts && opts.replaceScheduled);

      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      if (continentFilter !== 'all') {
        var contFiltered = cities.filter(function (c) { return c.continent === continentFilter; });
        if (contFiltered.length > 0) cities = contFiltered;
      }
      if (cities.length === 0) return { ok: false, msg: 'Aucune ville disponible pour ce filtre.' };

      // Sort cities by regional fame & continent cohesion so large 200+ tours stay realistic
      var scoredCities = cities.map(function (c) {
        return { city: c, fame: D ? D.getCityFameScore(state, tour, c) : 20 };
      }).sort(function (a, b) { return b.fame - a.fame; });

      var playedDates = replaceScheduled
        ? (tour.dates || []).filter(function (d) { return d.status === 'played'; })
        : (tour.dates || []).slice();

      var lastDay = playedDates.length > 0
        ? Math.max.apply(null, playedDates.map(function (d) { return d.dayOffset || 0; }))
        : (state.artist.dayOffset || 0);
      var cursorDay = Math.max(state.artist.dayOffset + 2, lastDay + spacingDays);

      // Determine starting anchor
      var createdDates = [];
      var usedCountsByCity = {};
      var cityPool = scoredCities.map(function (x) { return x.city; });
      // For Residency, focus on top 1-2 flagship cities
      if (tour.tourType === 'residency') {
        cityPool = cityPool.slice(0, 1);
      } else if (tour.tourType === 'national_tour') {
        var topCountry = cityPool[0].country;
        var sameCountry = cityPool.filter(function (c) { return c.country === topCountry; });
        if (sameCountry.length >= 2) cityPool = sameCountry;
      }

      // Build sequence minimizing jumps (nearest-neighbor walk over cityPool legs)
      var currentCity = cityPool[0];
      var legIdx = 0;

      for (var i = 0; i < targetDates; i++) {
        // Pick next city in proximity cluster when >1 cities
        if (cityPool.length > 1) {
          var bestCity = currentCity;
          var bestScore = Infinity;
          for (var cIdx = 0; cIdx < cityPool.length; cIdx++) {
            var cand = cityPool[cIdx];
            var repeats = usedCountsByCity[cand.id] || 0;
            var dist = D ? D.haversineKm(currentCity, cand) : 500;
            // Encourage visiting unvisited cities before returning for repeat arena nights
            var score = dist + repeats * 18000 - (D ? D.getCityFameScore(state, tour, cand) * 18 : 0);
            if (score < bestScore) {
              bestScore = score;
              bestCity = cand;
            }
          }
          currentCity = bestCity;
        }
        usedCountsByCity[currentCity.id] = (usedCountsByCity[currentCity.id] || 0) + 1;

        var venue = BookingEngine.pickBestVenueForArtist(bridge, state, tour, currentCity, venueScale);
        if (!venue) continue;

        if (i > 0) {
          var prev = createdDates[createdDates.length - 1];
          var prevCityObj = cities.find(function (c) { return c.id === prev.cityId; }) || currentCity;
          var legKm = D ? D.haversineKm(prevCityObj, currentCity) : 450;
          var neededGap = legKm === 0 ? spacingDays : (legKm > 3800 ? Math.max(spacingDays, 3) : (legKm > 1000 ? Math.max(spacingDays, 2) : spacingDays));
          cursorDay += neededGap;
        }

        var cityFame = D ? D.getCityFameScore(state, tour, currentCity) : 25;
        var price = clamp(Math.round((venue.recommendedPrice || 34) * (0.9 + cityFame / 250)), 14, 195);
        var cap = Math.max(200, toInt(venue.capacity, 800));
        var presaleRatio = clamp((cityFame * 0.45 + (state.artist.hype || 15) * 0.42) / 115, 0.14, 0.72);
        var presold = Math.round(cap * presaleRatio);

        var showType = venue.showType || (D ? D.getVenueCategoryFromCap(cap).id : 'club');
        var newStop = {
          id: 'tdate_' + Date.now() + '_' + legIdx + '_' + Math.floor(Math.random() * 9999),
          venueId: venue.id,
          cityId: currentCity.id,
          venueName: venue.name,
          city: currentCity.name,
          country: currentCity.country,
          continent: currentCity.continent,
          showType: showType,
          capacity: cap,
          customCapacity: 0,
          dayOffset: cursorDay,
          ticketPrice: price,
          premiumPrice: Math.round(price * 1.75),
          vipPrice: Math.round(price * 2.8),
          backstagePrice: Math.round(price * 5.2),
          localPromo: 0,
          ticketsSold: presold,
          presoldTickets: presold,
          status: 'scheduled',
          schedulePresetId: tour.tourType === 'festival_tour' ? 'festival' : (tour.tourType === 'residency' ? 'residence' : 'concert_standard'),
          transportTier: tour.defaultTransportTier || 'van',
          lodgingTier: tour.defaultLodgingTier || 'standard',
          productionTier: tour.defaultProductionTier || 'acoustic',
          ticketDemandStatus: 'normal',
          report: null,
        };
        createdDates.push(newStop);
        legIdx += 1;
      }

      tour.dates = playedDates.concat(createdDates);
      if (typeof bridge.recalculateTourMetrics === 'function') bridge.recalculateTourMetrics(tour);
      TourPersistence.refreshPhase(tour);

      return {
        ok: createdDates.length > 0,
        addedCount: createdDates.length,
        totalCount: tour.dates.length,
        msg: createdDates.length + ' date(s) générées et routées automatiquement (' + tour.dates.length + ' au total).',
      };
    },
  };

  var TourEconomyEngine = {
    computeLedger: function (bridge, state, tour, at) {
      var activeTour = tour || (state && state.activeTour) || null;
      var dates = activeTour && Array.isArray(activeTour.dates) ? activeTour.dates : [];
      var playedDates = dates.filter(function (d) { return d.status === 'played'; });
      var scheduledDates = dates.filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });

      var concertTicketRev = 0;
      var concertVipRev = 0;
      var concertMerchRev = 0;
      var concertSponsorRev = 0;
      var concertCostsTotal = 0;
      var totalAttendancePlayed = 0;

      playedDates.forEach(function (d) {
        var r = d.report;
        if (r) {
          concertTicketRev += toInt(r.ticketRevenue, 0);
          concertVipRev += toInt(r.vipRevenue, 0);
          concertMerchRev += toInt(r.merchRevenue, 0);
          concertSponsorRev += toInt(r.sponsorBonus, 0);
          concertCostsTotal += toInt(r.totalCosts, 0);
          totalAttendancePlayed += toInt(r.attendance, d.ticketsSold || 0);
        }
      });

      // Only count standalone Billetterie orders NOT tied to an already-played concert report (Zero double-counting!)
      var orders = at && at.tickets && Array.isArray(at.tickets.orders) ? at.tickets.orders : [];
      var directOrderRev = 0;
      var directOrderSold = 0;
      orders.forEach(function (o) {
        if (!o || o.status !== 'sold') return;
        if (o.linkedPlayedDateId) return; // already inside concert report
        directOrderRev += toInt(o.totalAmount, 0);
        directOrderSold += toInt(o.qty, 0);
      });

      var extraRevenues = at && at.finances && Array.isArray(at.finances.extraRevenues) ? at.finances.extraRevenues : [];
      var orgFees = at && at.finances && Array.isArray(at.finances.orgFees) ? at.finances.orgFees : [];

      var extraRevTotal = extraRevenues.reduce(function (s, r) { return s + toInt(r.amount, 0); }, 0);
      var orgFeesTotal = orgFees.reduce(function (s, f) { return s + toInt(f.amount, 0); }, 0);

      var D = getD();
      var movieProj = D && activeTour ? D.ShowEngine.ensureMovieProject(activeTour, at) : null;
      var movieRevenue = movieProj && movieProj.released ? toInt(movieProj.revenueGenerated, 0) : 0;
      var movieExpense = movieProj && movieProj.enabled ? toInt(movieProj.audiovisualBudget, 0) : 0;

      // Projected future revenue & costs from scheduled dates
      var prodSummary = D && activeTour ? D.ShowEngine.computeProductionSummary(activeTour.productionConfig, activeTour) : { costPerShow: 450 };
      var projectedFutureRev = 0;
      var projectedFutureCosts = 0;
      var projectedAttendance = 0;

      scheduledDates.forEach(function (d) {
        var estSales = Math.max(toInt(d.ticketsSold || d.presoldTickets, 0), Math.round((d.capacity || 500) * 0.58));
        var avgPrice = Math.round((d.ticketPrice || 35) * 1.18);
        projectedFutureRev += estSales * avgPrice;
        projectedAttendance += estSales;
        var baseStopCost = bridge && typeof bridge.computeConcertCosts === 'function'
          ? bridge.computeConcertCosts(state, activeTour, d, 380).totalCosts
          : Math.round((d.capacity || 500) * 0.45 + 380);
        projectedFutureCosts += baseStopCost + Math.round((prodSummary.costPerShow || 0) * 0.45);
      });

      var realizedRevenue = concertTicketRev + concertVipRev + concertMerchRev + concertSponsorRev + directOrderRev + extraRevTotal + movieRevenue;
      var realizedExpenses = concertCostsTotal + orgFeesTotal + movieExpense;
      var netProfit = realizedRevenue - realizedExpenses;

      var plannedBudget = at && at.finances ? toInt(at.finances.plannedBudget, 0) : (activeTour && activeTour.pro ? toInt(activeTour.pro.budgetLimit, 0) : 0);
      if (plannedBudget <= 0) plannedBudget = Math.max(4000, realizedExpenses + projectedFutureCosts);
      var budgetUsedPct = plannedBudget > 0 ? Math.round(((realizedExpenses + projectedFutureCosts) / plannedBudget) * 100) : 0;

      return {
        realizedRevenue: realizedRevenue,
        realizedExpenses: realizedExpenses,
        netProfit: netProfit,
        projectedFutureRev: projectedFutureRev,
        projectedFutureCosts: projectedFutureCosts,
        projectedTotalRev: realizedRevenue + projectedFutureRev,
        projectedTotalExpenses: realizedExpenses + projectedFutureCosts,
        projectedNetProfit: (realizedRevenue + projectedFutureRev) - (realizedExpenses + projectedFutureCosts),
        totalAttendancePlayed: totalAttendancePlayed,
        directOrderSold: directOrderSold,
        projectedTotalAttendance: totalAttendancePlayed + projectedAttendance,
        plannedBudget: plannedBudget,
        budgetUsedPct: budgetUsedPct,
        overBudgetRisk: budgetUsedPct > 105,
        breakdown: {
          tickets: concertTicketRev + directOrderRev,
          vip: concertVipRev,
          merch: concertMerchRev,
          sponsor: concertSponsorRev,
          movie: movieRevenue,
          extra: extraRevTotal,
          concertsCost: concertCostsTotal,
          orgFees: orgFeesTotal,
          movieBudget: movieExpense,
        },
      };
    },
  };

  var TourEventEngine = {
    generateContextualEvent: function (bridge, state, tour, nextDate) {
      if (!tour) return null;
      var cityName = nextDate ? nextDate.city : 'Tournée';
      var demandStatus = nextDate ? nextDate.ticketDemandStatus : 'normal';
      var pool = [];

      if (demandStatus === 'sold_out' || demandStatus === 'almost_sold_out') {
        pool.push({
          id: 'ev_soldout_' + Date.now(),
          kind: 'sold_out_surge',
          title: 'Billetterie en feu à ' + cityName + ' !',
          text: 'La date affiche presque complet. Ton promoteur propose d’ouvrir des places latérales / production ou d’augmenter le prix VIP.',
          choices: [
            { id: 'add_cap', label: 'Ouvrir +12% de capacité debout (+revenus)', cashDelta: 0, hypeDelta: 3, capBoostPct: 0.12, qualityDelta: 1 },
            { id: 'vip_upgrade', label: 'Ajouter un pack After-Show VIP (+600 € net)', cashDelta: 600, hypeDelta: 2, qualityDelta: 2 },
          ],
        });
      } else if (demandStatus === 'low_fill' || demandStatus === 'slow') {
        pool.push({
          id: 'ev_low_' + Date.now(),
          kind: 'low_sales_alert',
          title: 'Remplissage timide à ' + cityName,
          text: 'Les préventes stagnent pour ce concert. Une action promotionnelle ciblée peut sauver la soirée.',
          choices: [
            { id: 'flash_promo', label: 'Campagne radio/AllTok locale (-220 € · +18% ventes)', cashDelta: -220, hypeDelta: 3, promoBoost: 240, qualityDelta: 2 },
            { id: 'keep_cash', label: 'Économiser le budget & miser sur le bouche-à-oreille', cashDelta: 0, hypeDelta: -1, qualityDelta: 0 },
          ],
        });
      }

      pool.push(
        {
          id: 'ev_tech_' + Date.now(),
          kind: 'tech_glitch',
          title: 'Incident console lumière à ' + cityName,
          text: 'Un bloc d’alimentation LED montre des signes de faiblesse avant le concert.',
          choices: [
            { id: 'fix_pro', label: 'Remplacer en urgence (-280 € · +4 Qualité Show)', cashDelta: -280, hypeDelta: 1, qualityDelta: 4 },
            { id: 'minimal', label: 'Adapter la mise en scène sans frais (-3 Qualité)', cashDelta: 0, hypeDelta: 0, qualityDelta: -3 },
          ],
        },
        {
          id: 'ev_brand_' + Date.now(),
          kind: 'brand_deal',
          title: 'Partenariat marque locale à ' + cityName,
          text: 'Une maison audio propose de sponsoriser l’espace Backstage et la diffusion vidéo sur place.',
          choices: [
            { id: 'accept_brand', label: 'Signer le sponsor étape (+750 € · +2 Hype)', cashDelta: 750, hypeDelta: 2, qualityDelta: 1 },
            { id: 'refuse_brand', label: 'Préserver l’indépendance artistique (+4 Réputation)', cashDelta: 0, hypeDelta: 4, qualityDelta: 3 },
          ],
        },
        {
          id: 'ev_guest_' + Date.now(),
          kind: 'local_guest',
          title: 'Invité surprise local à ' + cityName,
          text: 'Un artiste très suivi dans le pays souhaite monter sur scène pour un morceau surprise.',
          choices: [
            { id: 'invite_guest', label: 'L’inviter sur le Rappel (-150 € prod · +5 Hype)', cashDelta: -150, hypeDelta: 5, qualityDelta: 5 },
            { id: 'solo_show', label: 'Rester fidèle à ta setlist solo (+2 Précision)', cashDelta: 0, hypeDelta: 1, qualityDelta: 2 },
          ],
        },
        {
          id: 'ev_delay_' + Date.now(),
          kind: 'transport_delay',
          title: 'Retard convoi matériel vers ' + cityName,
          text: 'Les camions ont 45 minutes de retard à la frontière. Le planning doit être décalé.',
          choices: [
            { id: 'shift_45', label: 'Décaler les blocs du planning (+45 min) sans pénalité', cashDelta: 0, hypeDelta: 0, delayMin: 45, qualityDelta: 0 },
            { id: 'express_crew', label: 'Renfort équipe montage rapide (-240 € · horaire sauvé)', cashDelta: -240, hypeDelta: 1, delayMin: 0, qualityDelta: 2 },
          ],
        }
      );

      return pool[Math.floor(Math.random() * pool.length)];
    },

    resolveEvent: function (bridge, state, tour, ev, choiceId, dateId) {
      if (!ev || !Array.isArray(ev.choices)) return { ok: false, msg: 'Événement invalide.' };
      var choice = ev.choices.find(function (c) { return c.id === choiceId; }) || ev.choices[0];
      if (!choice) return { ok: false, msg: 'Choix introuvable.' };

      if (choice.cashDelta < 0 && state.artist.cash < Math.abs(choice.cashDelta)) {
        return { ok: false, msg: 'Fonds insuffisants (' + Math.abs(choice.cashDelta) + ' € requis).' };
      }

      if (choice.cashDelta) {
        state.artist.cash += choice.cashDelta;
        if (choice.cashDelta > 0) state.artist.totalRevenue = (state.artist.totalRevenue || 0) + choice.cashDelta;
        else state.artist.totalExpenses = (state.artist.totalExpenses || 0) + Math.abs(choice.cashDelta);
      }
      if (choice.hypeDelta) {
        state.artist.hype = clamp((state.artist.hype || 0) + choice.hypeDelta, 0, 100);
      }

      var targetDate = dateId && tour && Array.isArray(tour.dates)
        ? tour.dates.find(function (d) { return d.id === dateId; })
        : null;

      if (targetDate) {
        if (choice.capBoostPct) {
          targetDate.capacity = Math.round(targetDate.capacity * (1 + choice.capBoostPct));
          targetDate.ticketsSold = Math.min(targetDate.capacity, Math.round((targetDate.ticketsSold || 0) * 1.1));
        }
        if (choice.promoBoost) {
          targetDate.localPromo = (targetDate.localPromo || 0) + choice.promoBoost;
          targetDate.ticketsSold = Math.min(targetDate.capacity, (targetDate.ticketsSold || 0) + Math.round(targetDate.capacity * 0.18));
        }
        if (choice.delayMin && getD()) {
          var blks = getD().ScheduleEngine.getBlocksForDate(tour, targetDate.id);
          var shifted = getD().ScheduleEngine.shiftBlocks(blks, choice.delayMin, 1);
          getD().ScheduleEngine.saveBlocksForDate(tour, targetDate.id, shifted, false);
        }
      }

      if (tour) {
        if (!Array.isArray(tour.eventsLog)) tour.eventsLog = [];
        tour.eventsLog.unshift({
          id: ev.id,
          title: ev.title,
          choiceLabel: choice.label,
          dayOffset: state.artist.dayOffset,
        });
        if (tour.eventsLog.length > 40) tour.eventsLog = tour.eventsLog.slice(0, 40);
      }

      return {
        ok: true,
        qualityBonus: choice.qualityDelta || 0,
        msg: 'Décision appliquée : ' + choice.label,
      };
    },
  };

  var TourSimulationEngine = {
    simulateSingleDate: function (bridge, state, dateId, opts) {
      var tour = state && state.activeTour;
      if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
      var D = getD();
      TourPersistence.migrateTourV31(tour, state);

      var dateObj = dateId
        ? tour.dates.find(function (d) { return d.id === dateId && (d.status === 'scheduled' || d.status === 'postponed'); })
        : tour.dates.find(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });

      if (!dateObj) return { ok: false, msg: 'Aucune date planifiée à simuler.' };

      // 1. Evaluate Schedule Run of Show (0-100) + Setlist (8-50) + Production
      var setEntries = D ? D.SetlistEngine.getEntriesForDate(tour, dateObj.id, state) : [];
      var setMetrics = D ? D.SetlistEngine.computeMetrics(setEntries, state, tour.productionConfig) : { count: 12, totalDurationMin: 85, vocalFatigueLoad: 14, flowScore: 72, overtimeRiskPct: 5 };
      var schedBlocks = D ? D.ScheduleEngine.getBlocksForDate(tour, dateObj.id) : [];

      var playedBefore = tour.dates.filter(function (d) { return d.status === 'played'; });
      var prevStop = playedBefore.length > 0 ? playedBefore[playedBefore.length - 1] : null;
      var cities = bridge && bridge.getAllCities ? bridge.getAllCities(state) : [];
      var curCity = cities.find(function (c) { return c.id === dateObj.cityId; });
      var prevCity = prevStop ? cities.find(function (c) { return c.id === prevStop.cityId; }) : null;
      var legKm = prevCity && curCity && D ? D.haversineKm(prevCity, curCity) : 350;

      var rosEval = D ? D.ScheduleEngine.evaluateSchedule(schedBlocks, setMetrics.totalDurationMin, legKm) : { score: 75, warnings: [] };
      var prodSummary = D ? D.ShowEngine.computeProductionSummary(tour.productionConfig, tour) : { costPerShow: 350, qualityBonus: 8, showLevelScore: 65 };

      // Combine into explicit quality modifier for core playTourDateById
      var rosBonus = Math.round((rosEval.score - 65) * 0.22);
      var setlistBonus = Math.round((setMetrics.flowScore - 65) * 0.18);
      var prodBonus = Math.round(prodSummary.qualityBonus * 0.25);
      var fatigueMalus = setMetrics.count > 36 ? Math.round((setMetrics.count - 36) * 0.45) : 0;
      var totalQualityMod = (opts && opts.eventQualityMod ? opts.eventQualityMod : 0) + rosBonus + setlistBonus + prodBonus - fatigueMalus;

      var res = bridge && typeof bridge.playTourDateById === 'function'
        ? bridge.playTourDateById(state, dateObj.id, {
            eventQualityMod: totalQualityMod,
            silentToast: !!(opts && opts.silent),
            extraProdCost: Math.round(prodSummary.costPerShow * 0.35),
          })
        : { ok: false, msg: 'Simulateur de date indisponible.' };

      if (!res || !res.ok) return res;

      // Enrich saved report with v3.1 Run-of-Show, Setlist, & Regional Fame data
      if (dateObj.report) {
        dateObj.report.runOfShowScore = rosEval.score;
        dateObj.report.runOfShowStatus = rosEval.statusLabel;
        dateObj.report.setlistCount = setMetrics.count;
        dateObj.report.setlistDurationMin = setMetrics.totalDurationMin;
        dateObj.report.setlistFlowScore = setMetrics.flowScore;
        dateObj.report.legDistanceKm = legKm;
      }

      // Regional fame gain
      if (!state.artist.cityFame || typeof state.artist.cityFame !== 'object') state.artist.cityFame = {};
      var gain = dateObj.report && dateObj.report.satisfaction >= 78 ? 6 : 3;
      state.artist.cityFame[dateObj.cityId] = clamp((state.artist.cityFame[dateObj.cityId] || 15) + gain, 0, 100);
      tour.regionalFame[dateObj.cityId] = state.artist.cityFame[dateObj.cityId];

      // Movie filming tracking if enabled
      if (D) {
        var mp = D.ShowEngine.ensureMovieProject(tour, null);
        if (mp.enabled) {
          var isTargeted = mp.filmedDateIds.indexOf(dateObj.id) !== -1 || (mp.filmedDateIds.length < 3 && dateObj.capacity >= 3000);
          if (isTargeted && mp.filmedDateIds.indexOf(dateObj.id) === -1) {
            mp.filmedDateIds.push(dateObj.id);
          }
        }
      }

      TourPersistence.refreshPhase(tour);
      return Object.assign({}, res, {
        runOfShowScore: rosEval.score,
        setlistCount: setMetrics.count,
      });
    },

    simulateBatch: function (bridge, state, maxDates) {
      var tour = state && state.activeTour;
      if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
      var limit = maxDates === 'all' ? 260 : clamp(toInt(maxDates, 5), 1, 260);
      var playedCount = 0;
      var totalAtt = 0;
      var totalNet = 0;
      var stopReason = '';

      for (var i = 0; i < limit; i++) {
        var nextStop = tour.dates.find(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });
        if (!nextStop) {
          stopReason = 'Toutes les dates restantes ont été simulées.';
          break;
        }
        // In auto/assisted batch, auto-rest if vocalHealth dips critically below 35
        if (tour.pro && tour.pro.vocalHealth < 35 && typeof bridge.takeTourRestDay === 'function') {
          bridge.takeTourRestDay(state);
        }
        var res = TourSimulationEngine.simulateSingleDate(bridge, state, nextStop.id, { silent: true });
        if (!res || !res.ok) {
          stopReason = res && res.msg ? res.msg : 'Simulation interrompue.';
          break;
        }
        playedCount += 1;
        if (nextStop.report) {
          totalAtt += toInt(nextStop.report.attendance, 0);
          totalNet += toInt(nextStop.report.netProfit, 0);
        }
      }

      if (playedCount === 0) {
        return { ok: false, msg: stopReason || 'Aucune date simulée.' };
      }
      var sign = totalNet >= 0 ? '+' : '-';
      return {
        ok: true,
        playedCount: playedCount,
        totalAttendance: totalAtt,
        totalNet: totalNet,
        msg: playedCount + ' concert(s) simulé(s) · ' + totalAtt.toLocaleString('fr-FR') + ' spectateurs · ' + sign + Math.abs(totalNet).toLocaleString('fr-FR') + ' € net.',
      };
    },

    releaseMovieProject: function (bridge, state, tour, at) {
      if (!tour) return { ok: false, msg: 'Aucune tournée active.' };
      var D = getD();
      var mp = D.ShowEngine.ensureMovieProject(tour, at);
      if (!mp.enabled) return { ok: false, msg: 'Active d’abord l’option Film dans l’onglet Movie.' };
      if (mp.released) return { ok: false, msg: 'Ce film de tournée est déjà sorti.' };

      var played = (tour.dates || []).filter(function (d) { return d.status === 'played'; });
      if (played.length === 0) return { ok: false, msg: 'Joue au moins un concert pour disposer d’images live.' };

      var budget = clamp(toInt(mp.audiovisualBudget, 1800), 300, 150000);
      if (state.artist.cash < budget) {
        return { ok: false, msg: 'Fonds insuffisants pour produire le film (' + budget + ' € requis).' };
      }

      state.artist.cash -= budget;
      state.artist.totalExpenses = (state.artist.totalExpenses || 0) + budget;

      var tierMult = mp.productionTier === 'imax_world' ? 2.45 : (mp.productionTier === 'cinema_4k' ? 1.75 : 1.25);
      var stratMult = mp.releaseStrategy === 'cinema_event' ? 1.35 : (mp.releaseStrategy === 'festival_premiere' ? 1.18 : 1.22);
      var avgAtt = played.reduce(function (s, d) { return s + (d.ticketsSold || 400); }, 0) / played.length;
      var popFactor = 0.6 + ((state.artist.popularity || state.artist.hype || 20) / 80);

      var rev = Math.round((budget * tierMult * stratMult * 0.72) + avgAtt * 1.45 * popFactor);
      var fansGain = Math.round(120 + avgAtt * 0.28 * tierMult);
      var hypeGain = clamp(Math.round(4 + tierMult * 3), 3, 14);

      state.artist.cash += rev;
      state.artist.totalRevenue = (state.artist.totalRevenue || 0) + rev;
      state.artist.fans = (state.artist.fans || 0) + fansGain;
      state.artist.hype = clamp((state.artist.hype || 0) + hypeGain, 0, 100);

      if (typeof bridge.addFinanceEntry === 'function') {
        state.finances = bridge.addFinanceEntry(state.finances, {
          week: state.artist.weeksActive || 1,
          label: 'Film Tournée : ' + (mp.filmName || tour.name),
          category: 'tour',
          amount: rev - budget,
        });
      }

      mp.released = true;
      mp.revenueGenerated = rev;
      mp.fansGenerated = fansGain;
      mp.hypeGenerated = hypeGain;

      return {
        ok: true,
        msg: 'Film « ' + mp.filmName + ' » sorti : +' + rev.toLocaleString('fr-FR') + ' € brut, +' + fansGain.toLocaleString('fr-FR') + ' fans, +' + hypeGain + ' Hype !',
      };
    },
  };

  var TourAnalytics = {
    computeSummary: function (bridge, state, tour, at) {
      var D = getD();
      var activeTour = tour || (state && state.activeTour);
      if (!activeTour) return null;
      var dates = Array.isArray(activeTour.dates) ? activeTour.dates : [];
      var activeDates = dates.filter(function (d) { return d.status !== 'cancelled'; });
      var played = activeDates.filter(function (d) { return d.status === 'played'; });
      var scheduled = activeDates.filter(function (d) { return d.status === 'scheduled' || d.status === 'postponed'; });

      var countriesMap = {};
      var citiesMap = {};
      activeDates.forEach(function (d) {
        if (d.country) countriesMap[d.country] = true;
        if (d.cityId || d.city) citiesMap[d.cityId || d.city] = true;
      });

      var totalCapPlayed = played.reduce(function (s, d) { return s + (d.capacity || 0); }, 0);
      var totalAttPlayed = played.reduce(function (s, d) { return s + (d.report ? d.report.attendance : (d.ticketsSold || 0)); }, 0);
      var avgFillPct = totalCapPlayed > 0 ? Math.round((totalAttPlayed / totalCapPlayed) * 100) : 0;

      var avgQuality = played.length > 0
        ? Math.round(played.reduce(function (s, d) { return s + (d.report ? (d.report.satisfaction || 70) : 70); }, 0) / played.length)
        : 0;
      var avgRunOfShow = played.length > 0
        ? Math.round(played.reduce(function (s, d) { return s + (d.report && d.report.runOfShowScore ? d.report.runOfShowScore : 75); }, 0) / played.length)
        : (D ? D.ScheduleEngine.evaluateSchedule(D.ScheduleEngine.getBlocksForDate(activeTour, null), 85, 350).score : 75);

      var sortedByNet = played.slice().sort(function (a, b) {
        var na = a.report ? a.report.netProfit : 0;
        var nb = b.report ? b.report.netProfit : 0;
        return nb - na;
      });

      var routeStats = D ? D.RoutePlanner.analyzeRoute(bridge, state, activeDates) : { totalKm: 0, efficiencyScore: 100, tightTurnarounds: 0 };
      var ledger = TourEconomyEngine.computeLedger(bridge, state, activeTour, at);

      var series = played.slice(-24).map(function (d, idx) {
        var rep = d.report || {};
        return {
          idx: idx + 1,
          city: d.city || 'Concert',
          attendance: toInt(rep.attendance, d.ticketsSold || 0),
          capacity: Math.max(1, toInt(d.capacity, 500)),
          netProfit: toInt(rep.netProfit, 0),
          revenue: toInt(rep.grossRevenue, 0),
          quality: toInt(rep.satisfaction, 70),
        };
      });

      return {
        totalDates: activeDates.length,
        playedCount: played.length,
        scheduledCount: scheduled.length,
        countriesCount: Object.keys(countriesMap).length,
        citiesCount: Object.keys(citiesMap).length,
        avgFillPct: avgFillPct,
        avgQuality: avgQuality,
        avgRunOfShow: avgRunOfShow,
        bestStop: sortedByNet[0] || null,
        worstStop: sortedByNet.length > 1 ? sortedByNet[sortedByNet.length - 1] : null,
        routeStats: routeStats,
        ledger: ledger,
        series: series,
      };
    },
  };

  global.StarzTourEngine = {
    TourPersistence: TourPersistence,
    BookingEngine: BookingEngine,
    TicketEngine: TicketEngine,
    TourEconomyEngine: TourEconomyEngine,
    TourEventEngine: TourEventEngine,
    TourSimulationEngine: TourSimulationEngine,
    TourAnalytics: TourAnalytics,
  };
})(typeof window !== 'undefined' ? window : globalThis);
