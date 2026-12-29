(function () {
  const DB = window.FitSaathiDB;
  const STORAGE_KEY = 'fitsaathi_state_v1';

  function todayStr() {
    const d = new Date();
    return d.toISOString().slice(0, 10);
  }

  function daysAgoStr(n) {
    const d = new Date();
    d.setDate(d.getDate() - n);
    return d.toISOString().slice(0, 10);
  }

  function seedState() {
    const today = todayStr();
    return {
      theme: 'dark',
      profile: { ...DB.DEFAULT_PROFILE },
      meals: [
        { id: 'm1', date: today, mealType: 'Nashta', name: 'Boiled Egg (Ubla Anda)', qtyText: '2 eggs', calories: 156, protein: 12.6, carbs: 1.2, fat: 10.6, diet: 'egg', source: 'voice' },
        { id: 'm2', date: today, mealType: 'Nashta', name: 'Moong Dal Chilla (2 pcs)', qtyText: '2 pcs', calories: 240, protein: 14.0, carbs: 28.0, fat: 8.0, diet: 'veg', source: 'photo' },
        { id: 'm3', date: today, mealType: 'Lunch', name: 'Paneer Bhurji', qtyText: '1 katori', calories: 240, protein: 15.0, carbs: 6.0, fat: 17.0, diet: 'veg', source: 'search' },
        { id: 'm4', date: today, mealType: 'Lunch', name: 'Wheat Roti (Dry)', qtyText: '2 roti', calories: 208, protein: 6.2, carbs: 36.0, fat: 3.6, diet: 'veg', source: 'search' },
        { id: 'm5', date: today, mealType: 'Lunch', name: 'Dahi / Plain Curd', qtyText: '1 katori', calories: 95, protein: 5.5, carbs: 7.0, fat: 5.0, diet: 'veg', source: 'search' }
      ],
      activity: {
        [daysAgoStr(6)]: { steps: 6420, activeCalories: 285, distanceKm: 4.9, waterMl: 2500 },
        [daysAgoStr(5)]: { steps: 7850, activeCalories: 350, distanceKm: 6.0, waterMl: 2750 },
        [daysAgoStr(4)]: { steps: 5340, activeCalories: 240, distanceKm: 4.1, waterMl: 2250 },
        [daysAgoStr(3)]: { steps: 8620, activeCalories: 390, distanceKm: 6.6, waterMl: 3000 },
        [daysAgoStr(2)]: { steps: 9140, activeCalories: 410, distanceKm: 7.0, waterMl: 3250 },
        [daysAgoStr(1)]: { steps: 7210, activeCalories: 325, distanceKm: 5.5, waterMl: 2750 },
        [today]: { steps: 5480, activeCalories: 246, distanceKm: 4.2, waterMl: 1750 }
      },
      dailyCaloriesHistory: {
        [daysAgoStr(6)]: 2050,
        [daysAgoStr(5)]: 1920,
        [daysAgoStr(4)]: 2140,
        [daysAgoStr(3)]: 1880,
        [daysAgoStr(2)]: 1960,
        [daysAgoStr(1)]: 1910
      },
      weights: [
        { date: daysAgoStr(21), kg: 93.4 },
        { date: daysAgoStr(14), kg: 92.9 },
        { date: daysAgoStr(7), kg: 92.4 },
        { date: today, kg: 92.0 }
      ]
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return seedState();
      const parsed = JSON.parse(raw);
      return { ...seedState(), ...parsed, profile: { ...DB.DEFAULT_PROFILE, ...(parsed.profile || {}) } };
    } catch {
      return seedState();
    }
  }

  let state = loadState();
  let selectedMealType = 'Nashta';
  let selectedDietFilter = 'default';
  let uploadedPhotoDataUrl = null;
  let toastTimer = null;

  function saveState() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2600);
  }

  function applyTheme() {
    document.documentElement.setAttribute('data-theme', state.theme || 'dark');
  }

  function getTodayActivity() {
    const t = todayStr();
    if (!state.activity[t]) {
      state.activity[t] = { steps: 0, activeCalories: 0, distanceKm: 0, waterMl: 0 };
    }
    return state.activity[t];
  }

  function getTodayMeals() {
    const t = todayStr();
    return state.meals.filter((m) => m.date === t);
  }

  function sumMeals(meals) {
    return meals.reduce(
      (acc, m) => ({
        cal: acc.cal + (Number(m.calories) || 0),
        p: acc.p + (Number(m.protein) || 0),
        c: acc.c + (Number(m.carbs) || 0),
        f: acc.f + (Number(m.fat) || 0)
      }),
      { cal: 0, p: 0, c: 0, f: 0 }
    );
  }

  function switchTab(tabName) {
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.remove('active'));
    document.querySelectorAll('.nav-btn').forEach((b) => b.classList.remove('active'));
    const panel = document.getElementById(`tab-${tabName}`);
    const btn = document.querySelector(`.nav-btn[data-tab="${tabName}"]`);
    if (panel) panel.classList.add('active');
    if (btn) btn.classList.add('active');
    if (tabName === 'progress') renderCharts();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function addMealEntry(entry) {
    state.meals.unshift({
      id: 'm_' + Date.now() + '_' + Math.floor(Math.random() * 1000),
      date: todayStr(),
      mealType: entry.mealType || selectedMealType,
      name: entry.name,
      qtyText: entry.qtyText || '1 serving',
      calories: Math.round(entry.calories),
      protein: Number((entry.protein || 0).toFixed(1)),
      carbs: Number((entry.carbs || 0).toFixed(1)),
      fat: Number((entry.fat || 0).toFixed(1)),
      diet: entry.diet || 'veg',
      source: entry.source || 'manual'
    });
    saveState();
    renderAll();
  }

  function renderHeader() {
    const p = state.profile;
    const dietLbl = p.dietType === 'eggetarian' ? 'Eggetarian' : p.dietType === 'veg' ? 'Veg' : 'Non-Veg';
    document.getElementById('headerSubtitle').textContent =
      `${p.age} yrs · ${p.heightFt}'${p.heightIn}" · ${p.currentWeight} kg → ${p.targetWeight} kg (${dietLbl})`;
  }

  function renderDashboard() {
    const targets = DB.calculateTargets(state.profile);
    const act = getTodayActivity();
    const meals = getTodayMeals();
    const totals = sumMeals(meals);

    const watchBonus = state.profile.includeWatchCalories ? act.activeCalories : 0;
    const effectiveTarget = targets.calorieTarget + watchBonus;
    const remaining = effectiveTarget - totals.cal;

    document.getElementById('deficitBadge').textContent =
      targets.dailyDeficit > 0 ? `-${targets.dailyDeficit} kcal deficit` : 'Maintenance';
    document.getElementById('kpiMaint').textContent = targets.maintenanceCalories;
    document.getElementById('kpiTarget').textContent = effectiveTarget;
    document.getElementById('kpiEaten').textContent = totals.cal;

    const ring = document.getElementById('calRing');
    const circumference = 2 * Math.PI * 66;
    const ratio = Math.min(1, totals.cal / Math.max(1, effectiveTarget));
    ring.style.strokeDashoffset = (circumference * (1 - ratio)).toFixed(1);
    ring.style.stroke = remaining < 0 ? 'var(--danger)' : 'var(--primary)';

    document.getElementById('calRemaining').textContent = Math.abs(Math.round(remaining));
    document.getElementById('calRemainingLbl').textContent = remaining >= 0 ? 'kcal baaki' : 'kcal zyada!';

    document.getElementById('protStat').textContent = `${totals.p.toFixed(1)} / ${targets.proteinTarget} g`;
    document.getElementById('carbStat').textContent = `${totals.c.toFixed(1)} / ${targets.carbTarget} g`;
    document.getElementById('fatStat').textContent = `${totals.f.toFixed(1)} / ${targets.fatTarget} g`;

    document.getElementById('protBar').style.width = `${Math.min(100, (totals.p / Math.max(1, targets.proteinTarget)) * 100)}%`;
    document.getElementById('carbBar').style.width = `${Math.min(100, (totals.c / Math.max(1, targets.carbTarget)) * 100)}%`;
    document.getElementById('fatBar').style.width = `${Math.min(100, (totals.f / Math.max(1, targets.fatTarget)) * 100)}%`;

    // Samsung Watch card
    const goal = Number(state.profile.stepGoal) || 8000;
    const sPct = Math.min(100, Math.round((act.steps / goal) * 100));
    document.getElementById('stepsCount').textContent = act.steps.toLocaleString('en-IN');
    document.getElementById('stepsGoalLbl').textContent = `/ ${goal.toLocaleString('en-IN')} steps`;
    document.getElementById('stepsPct').textContent = `${sPct}%`;
    document.getElementById('stepsBar').style.width = `${sPct}%`;
    document.getElementById('watchActiveCal').textContent = act.activeCalories;
    document.getElementById('watchDistKm').textContent = Number(act.distanceKm).toFixed(1);
    document.getElementById('waterStat').textContent = `${((act.waterMl || 0) / 1000).toFixed(2)} L`;

    // Today's Meals
    document.getElementById('todayMealCount').textContent = `${meals.length} items`;
    const listEl = document.getElementById('todayMealsList');
    if (meals.length === 0) {
      listEl.innerHTML = `<p class="muted" style="margin:0;">Abhi tak koi meal log nahi hua. Photo, Voice ya Search se pehla meal jodo!</p>`;
    } else {
      const srcIcon = { voice: '🎙️', photo: '📸', search: '🍳', manual: '✏️' };
      listEl.innerHTML = meals.map((m) => `
        <div class="meal-item">
          <div class="meal-meta">
            <h4>${m.name} <span class="badge ${m.diet}" style="margin-left:4px;">${m.diet === 'egg' ? 'EGG' : m.diet === 'nonveg' ? 'OCCASIONAL' : 'VEG'}</span></h4>
            <p>${srcIcon[m.source] || '🍽️'} ${m.mealType} · ${m.qtyText} · C ${m.carbs}g · F ${m.fat}g</p>
          </div>
          <div class="meal-right">
            <div>
              <div class="meal-cals mono">${m.calories} kcal</div>
              <div class="meal-prot mono">${m.protein}g P</div>
            </div>
            <button class="icon-btn" data-del-meal="${m.id}" title="Delete" style="padding:6px 9px;">✕</button>
          </div>
        </div>
      `).join('');
      listEl.querySelectorAll('[data-del-meal]').forEach((btn) => {
        btn.addEventListener('click', () => {
          state.meals = state.meals.filter((x) => x.id !== btn.dataset.delMeal);
          saveState();
          renderAll();
          showToast('Meal hata diya gaya');
        });
      });
    }
  }

  function renderFoodDatabase() {
    const query = (document.getElementById('foodSearchInput').value || '').toLowerCase().trim();
    const grid = document.getElementById('foodDbGrid');

    const filtered = DB.FOODS.filter((f) => {
      if (selectedDietFilter === 'default' && f.diet === 'nonveg') return false;
      if (selectedDietFilter === 'veg' && f.diet !== 'veg') return false;
      if (selectedDietFilter === 'egg' && f.diet !== 'egg') return false;
      if (selectedDietFilter === 'nonveg' && f.diet !== 'nonveg') return false;
      if (!query) return true;
      return f.name.toLowerCase().includes(query) ||
        f.cat.toLowerCase().includes(query) ||
        f.aliases.some((a) => a.toLowerCase().includes(query));
    });

    if (filtered.length === 0) {
      grid.innerHTML = `<p class="muted">Koi item nahi mila — Custom Entry se add kar sakte ho!</p>`;
      return;
    }

    grid.innerHTML = filtered.map((f) => `
      <div class="food-card">
        <div>
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:6px;">
            <h4>${f.name}</h4>
            <span class="badge ${f.diet}">${f.diet === 'egg' ? 'EGG' : f.diet === 'nonveg' ? 'OCCASIONAL' : 'VEG'}</span>
          </div>
          <p class="mono">${f.cal} kcal · <strong>${f.p}g P</strong> · ${f.c}g C · ${f.f}g F (per ${f.unit})</p>
        </div>
        <div style="display:flex;gap:6px;">
          <button class="btn btn-primary btn-sm" style="flex:1;" data-add-food="${f.id}" data-qty="1">+1 ${f.unit}</button>
          <button class="btn btn-soft btn-sm" data-add-food="${f.id}" data-qty="2">+2</button>
        </div>
      </div>
    `).join('');

    grid.querySelectorAll('[data-add-food]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const food = DB.FOODS.find((x) => x.id === btn.dataset.addFood);
        const qty = Number(btn.dataset.qty) || 1;
        if (!food) return;
        addMealEntry({
          name: food.name,
          qtyText: `${qty} ${food.unit}`,
          calories: food.cal * qty,
          protein: food.p * qty,
          carbs: food.c * qty,
          fat: food.f * qty,
          diet: food.diet,
          source: 'search'
        });
        showToast(`✅ ${food.name} (${qty}) add ho gaya!`);
      });
    });
  }

  function renderSamplePhotoChips() {
    const wrap = document.getElementById('samplePhotoChips');
    wrap.innerHTML = DB.SAMPLE_PHOTO_MEALS.map((m, idx) =>
      `<button class="chip" data-sample-photo="${idx}">🖼️ ${m.label}</button>`
    ).join('');
    wrap.querySelectorAll('[data-sample-photo]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const meal = DB.SAMPLE_PHOTO_MEALS[Number(btn.dataset.samplePhoto)];
        renderDetectedItems(document.getElementById('photoResults'), meal.items, 'photo');
      });
    });
  }

  function renderDetectedItems(container, items, source) {
    if (!items || items.length === 0) {
      container.innerHTML = `<p class="muted" style="margin:6px 0 0;">Kuch samajh nahi aaya — try: "2 boiled egg aur 1 plate poha"</p>`;
      return;
    }
    const tot = sumMeals(items);
    container.innerHTML = `
      <div style="margin-top:8px;padding:12px;border-radius:14px;background:var(--surface);border:1px solid var(--border);">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
          <strong style="font-size:13px;">Detected: ${tot.cal} kcal · ${tot.p.toFixed(1)}g Protein</strong>
          <button class="btn btn-primary btn-sm" data-add-all>Sab Add Karo</button>
        </div>
        ${items.map((it) => `
          <div class="meal-item" style="margin-bottom:6px;">
            <div class="meal-meta">
              <h4>${it.name}</h4>
              <p>${it.portion || it.unit} · C ${it.carbs}g · F ${it.fat}g</p>
            </div>
            <div class="meal-right">
              <div>
                <div class="meal-cals mono">${it.calories} kcal</div>
                <div class="meal-prot mono">${it.protein}g P</div>
              </div>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    container.querySelector('[data-add-all]').addEventListener('click', () => {
      items.forEach((it) => addMealEntry({
        name: it.name,
        qtyText: it.portion || it.unit || '1 serving',
        calories: it.calories,
        protein: it.protein,
        carbs: it.carbs,
        fat: it.fat,
        diet: it.diet || 'veg',
        source
      }));
      showToast(`✅ ${items.length} items ${selectedMealType} me add ho gaye!`);
      container.innerHTML = '';
    });
  }

  function renderProfileForm() {
    const form = document.getElementById('profileForm');
    const p = state.profile;
    form.age.value = p.age;
    form.sex.value = p.sex;
    form.heightFt.value = p.heightFt;
    form.heightIn.value = p.heightIn;
    form.currentWeight.value = p.currentWeight;
    form.targetWeight.value = p.targetWeight;
    form.dietType.value = p.dietType;
    form.activityLevel.value = p.activityLevel;
    form.weeklyLossKg.value = String(p.weeklyLossKg);
    form.proteinPerKgTarget.value = String(p.proteinPerKgTarget);
    form.stepGoal.value = p.stepGoal;
    form.includeWatchCalories.checked = Boolean(p.includeWatchCalories);
    form.geminiApiKey.value = p.geminiApiKey || '';

    document.getElementById('photoAiMode').textContent =
      p.geminiApiKey ? 'Gemini Vision Active' : 'Offline Presets / Gemini';
  }

  function renderProgressSummary() {
    const t = DB.calculateTargets(state.profile);
    document.getElementById('progCurrentWt').textContent = `${state.profile.currentWeight} kg`;
    document.getElementById('progTargetWt').textContent = `${state.profile.targetWeight} kg`;
    document.getElementById('progBmi').textContent = `${t.currentBmi} → ${t.targetBmi}`;
    document.getElementById('etaBadge').textContent = t.weeksToGoal > 0 ? `~${t.weeksToGoal} weeks to goal` : 'Goal Reached!';
  }

  function renderCharts() {
    const styles = getComputedStyle(document.documentElement);
    const textCol = styles.getPropertyValue('--muted').trim() || '#93b0b5';
    const gridCol = styles.getPropertyValue('--border').trim() || '#253d44';
    const priCol = styles.getPropertyValue('--primary').trim() || '#14b8a6';
    const accCol = styles.getPropertyValue('--accent').trim() || '#f59e0b';
    const protCol = styles.getPropertyValue('--protein').trim() || '#38bdf8';

    // 1. Weight Trend Chart
    const wc = document.getElementById('weightChart');
    const wctx = wc.getContext('2d');
    wctx.clearRect(0, 0, wc.width, wc.height);
    const pts = [...state.weights].sort((a, b) => a.date.localeCompare(b.date));
    const targetWt = Number(state.profile.targetWeight) || 85;
    if (pts.length > 0) {
      const padL = 48, padR = 24, padT = 20, padB = 34;
      const cw = wc.width - padL - padR, ch = wc.height - padT - padB;
      const vals = pts.map((x) => x.kg).concat([targetWt]);
      const minV = Math.floor(Math.min(...vals) - 1);
      const maxV = Math.ceil(Math.max(...vals) + 1);
      const yOf = (v) => padT + ch - ((v - minV) / Math.max(1, maxV - minV)) * ch;

      // Grid & target line
      wctx.strokeStyle = gridCol; wctx.lineWidth = 1;
      for (let i = 0; i <= 4; i++) {
        const y = padT + (ch / 4) * i;
        wctx.beginPath(); wctx.moveTo(padL, y); wctx.lineTo(padL + cw, y); wctx.stroke();
        const lv = (maxV - ((maxV - minV) / 4) * i).toFixed(1);
        wctx.fillStyle = textCol; wctx.font = '12px sans-serif';
        wctx.fillText(lv, 6, y + 4);
      }

      // Target dashed line
      wctx.setLineDash([6, 5]); wctx.strokeStyle = accCol; wctx.lineWidth = 2;
      wctx.beginPath(); wctx.moveTo(padL, yOf(targetWt)); wctx.lineTo(padL + cw, yOf(targetWt)); wctx.stroke();
      wctx.setLineDash([]);
      wctx.fillStyle = accCol; wctx.fillText(`Goal ${targetWt} kg`, padL + 8, yOf(targetWt) - 6);

      // Weight line
      wctx.strokeStyle = priCol; wctx.lineWidth = 3; wctx.beginPath();
      pts.forEach((pt, idx) => {
        const x = pts.length === 1 ? padL + cw / 2 : padL + (cw / (pts.length - 1)) * idx;
        const y = yOf(pt.kg);
        if (idx === 0) wctx.moveTo(x, y); else wctx.lineTo(x, y);
      });
      wctx.stroke();

      pts.forEach((pt, idx) => {
        const x = pts.length === 1 ? padL + cw / 2 : padL + (cw / (pts.length - 1)) * idx;
        const y = yOf(pt.kg);
        wctx.fillStyle = priCol; wctx.beginPath(); wctx.arc(x, y, 5, 0, Math.PI * 2); wctx.fill();
        wctx.fillStyle = textCol; wctx.font = '11px sans-serif';
        wctx.fillText(pt.kg.toFixed(1), x - 12, y - 10);
        wctx.fillText(pt.date.slice(5), x - 16, wc.height - 10);
      });
    }

    // 2. 7-Day Calories Bar Chart
    const cc = document.getElementById('calChart');
    const cctx = cc.getContext('2d');
    cctx.clearRect(0, 0, cc.width, cc.height);
    const t = DB.calculateTargets(state.profile);
    const days = [6, 5, 4, 3, 2, 1, 0].map(daysAgoStr);
    const todayCal = sumMeals(getTodayMeals()).cal;
    const calVals = days.map((d) => (d === todayStr() ? todayCal : (state.dailyCaloriesHistory[d] || 0)));
    drawBarChart(cctx, cc.width, cc.height, days.map((d) => d.slice(5)), calVals, t.calorieTarget, priCol, accCol, textCol, gridCol);

    // 3. 7-Day Steps Bar Chart
    const sc = document.getElementById('stepsChart');
    const sctx = sc.getContext('2d');
    sctx.clearRect(0, 0, sc.width, sc.height);
    const stepVals = days.map((d) => (state.activity[d]?.steps || 0));
    drawBarChart(sctx, sc.width, sc.height, days.map((d) => d.slice(5)), stepVals, state.profile.stepGoal, protCol, accCol, textCol, gridCol);
  }

  function drawBarChart(ctx, w, h, labels, vals, goalVal, barCol, goalCol, textCol, gridCol) {
    const padL = 44, padR = 12, padT = 18, padB = 30;
    const cw = w - padL - padR, ch = h - padT - padB;
    const maxV = Math.max(goalVal * 1.25, ...vals, 100);
    ctx.strokeStyle = gridCol; ctx.lineWidth = 1;
    ctx.beginPath(); ctx.moveTo(padL, padT + ch); ctx.lineTo(w - padR, padT + ch); ctx.stroke();

    const gy = padT + ch - (goalVal / maxV) * ch;
    ctx.setLineDash([5, 4]); ctx.strokeStyle = goalCol; ctx.lineWidth = 1.6;
    ctx.beginPath(); ctx.moveTo(padL, gy); ctx.lineTo(w - padR, gy); ctx.stroke();
    ctx.setLineDash([]);
    ctx.fillStyle = textCol; ctx.font = '11px sans-serif';
    ctx.fillText(Math.round(goalVal), 4, gy + 4);

    const slot = cw / vals.length;
    const bw = slot * 0.58;
    vals.forEach((v, i) => {
      const bh = (v / maxV) * ch;
      const x = padL + i * slot + (slot - bw) / 2;
      const y = padT + ch - bh;
      ctx.fillStyle = barCol;
      ctx.fillRect(x, y, bw, bh);
      ctx.fillStyle = textCol; ctx.font = '10px sans-serif';
      ctx.fillText(labels[i], x - 2, h - 10);
    });
  }

  function handleCsvFile(file) {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const parsed = DB.parseSamsungHealthCsv(String(reader.result || ''));
      if (!parsed) {
        showToast('CSV format sahi nahi hai (step_count column chahiye)');
        return;
      }
      const t = todayStr();
      state.activity[t] = {
        ...getTodayActivity(),
        steps: parsed.latest.steps,
        activeCalories: parsed.latest.activeCalories,
        distanceKm: parsed.latest.distanceKm
      };
      document.getElementById('watchSyncBadge').textContent = 'CSV Synced';
      saveState();
      renderAll();
      showToast(`✅ Samsung Health synced: ${parsed.latest.steps.toLocaleString('en-IN')} steps`);
    };
    reader.readAsText(file);
  }

  function setupVoice() {
    const micBtn = document.getElementById('micBtn');
    const input = document.getElementById('voiceTextInput');
    const status = document.getElementById('voiceStatus');
    const resultsEl = document.getElementById('voiceParsedResults');

    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    let recognition = null;

    if (SpeechRecognition) {
      recognition = new SpeechRecognition();
      recognition.lang = 'hi-IN';
      recognition.interimResults = false;
      recognition.maxAlternatives = 1;

      recognition.onstart = () => {
        status.textContent = 'Sun raha hoon...';
        micBtn.textContent = '⏹️ Listening...';
      };
      recognition.onresult = (e) => {
        const text = e.results[0][0].transcript;
        input.value = text;
        status.textContent = 'Parsed!';
        renderDetectedItems(resultsEl, DB.parseVoiceCommand(text), 'voice');
      };
      recognition.onerror = () => {
        status.textContent = 'Type karke try karo';
        micBtn.textContent = '🎙️ Bolna Shuru Karo';
      };
      recognition.onend = () => {
        micBtn.textContent = '🎙️ Bolna Shuru Karo';
      };
    }

    micBtn.addEventListener('click', () => {
      if (!recognition) {
        showToast('Browser mic support nahi karta — neeche type karke Calculate dabao!');
        input.focus();
        return;
      }
      try { recognition.start(); } catch { recognition.stop(); }
    });

    document.getElementById('parseVoiceBtn').addEventListener('click', () => {
      renderDetectedItems(resultsEl, DB.parseVoiceCommand(input.value), 'voice');
    });

    document.querySelectorAll('#voiceExamples [data-sample]').forEach((chip) => {
      chip.addEventListener('click', () => {
        input.value = chip.dataset.sample;
        renderDetectedItems(resultsEl, DB.parseVoiceCommand(input.value), 'voice');
      });
    });
  }

  function setupPhoto() {
    const input = document.getElementById('photoInput');
    const previewWrap = document.getElementById('photoPreviewWrap');
    const previewImg = document.getElementById('photoPreviewImg');
    const analyzeBtn = document.getElementById('analyzePhotoBtn');
    const resultsEl = document.getElementById('photoResults');

    input.addEventListener('change', () => {
      const file = input.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        uploadedPhotoDataUrl = String(reader.result);
        previewImg.src = uploadedPhotoDataUrl;
        previewWrap.style.display = 'block';
        analyzeBtn.disabled = false;
      };
      reader.readAsDataURL(file);
    });

    analyzeBtn.addEventListener('click', async () => {
      if (!uploadedPhotoDataUrl) return;
      if (!state.profile.geminiApiKey) {
        showToast('Offline demo preset dikhaya gaya — real AI ke liye Profile me Gemini API Key jodein');
        renderDetectedItems(resultsEl, DB.SAMPLE_PHOTO_MEALS[0].items, 'photo');
        return;
      }
      analyzeBtn.disabled = true;
      analyzeBtn.textContent = 'Analyzing...';
      try {
        const items = await DB.analyzePhotoWithGemini(uploadedPhotoDataUrl, state.profile.geminiApiKey);
        renderDetectedItems(resultsEl, items, 'photo');
        showToast('✅ AI photo analysis complete!');
      } catch (err) {
        showToast(`AI Error: ${err.message}`);
      } finally {
        analyzeBtn.disabled = false;
        analyzeBtn.textContent = '✨ Analyze Photo';
      }
    });
  }

  function bindEvents() {
    document.getElementById('themeToggle').addEventListener('click', () => {
      state.theme = state.theme === 'dark' ? 'light' : 'dark';
      applyTheme(); saveState(); renderCharts();
    });

    document.querySelectorAll('.nav-btn').forEach((b) =>
      b.addEventListener('click', () => switchTab(b.dataset.tab))
    );

    document.querySelectorAll('[data-goto]').forEach((tile) => {
      tile.addEventListener('click', () => {
        switchTab(tile.dataset.goto);
        const focusId = tile.dataset.focus === 'photo' ? 'photoSection'
          : tile.dataset.focus === 'voice' ? 'voiceSection' : 'searchSection';
        setTimeout(() => document.getElementById(focusId)?.scrollIntoView({ behavior: 'smooth' }), 100);
      });
    });

    document.querySelectorAll('#mealTypeChips .chip').forEach((chip) => {
      chip.addEventListener('click', () => {
        document.querySelectorAll('#mealTypeChips .chip').forEach((c) => c.classList.remove('active'));
        chip.classList.add('active');
        selectedMealType = chip.dataset.meal;
      });
    });

    document.querySelectorAll('#dietFilterChips .chip').forEach((chip) => {
      chip.addEventListener('click', () => {
        document.querySelectorAll('#dietFilterChips .chip').forEach((c) => c.classList.remove('active'));
        chip.classList.add('active');
        selectedDietFilter = chip.dataset.filter;
        renderFoodDatabase();
      });
    });

    document.getElementById('foodSearchInput').addEventListener('input', renderFoodDatabase);

    document.getElementById('manualFoodForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      addMealEntry({
        name: String(fd.get('name')).trim(),
        qtyText: 'custom',
        calories: Number(fd.get('calories')),
        protein: Number(fd.get('protein')),
        carbs: Number(fd.get('carbs') || 0),
        fat: Number(fd.get('fat') || 0),
        diet: state.profile.dietType === 'nonveg' ? 'nonveg' : 'veg',
        source: 'manual'
      });
      e.target.reset();
      showToast('✅ Custom meal add ho gaya!');
    });

    document.getElementById('addWaterBtn').addEventListener('click', () => {
      const a = getTodayActivity();
      a.waterMl = (a.waterMl || 0) + 250;
      saveState(); renderDashboard();
      showToast('💧 +250ml paani logged!');
    });

    document.getElementById('quickStepEditBtn').addEventListener('click', () => {
      const a = getTodayActivity();
      const val = prompt('Aaj ke Samsung Watch Steps enter karo:', String(a.steps));
      if (val === null) return;
      const num = parseInt(val, 10);
      if (isNaN(num) || num < 0) return;
      a.steps = num;
      a.activeCalories = Math.round(num * 0.045);
      a.distanceKm = Number((num * 0.00078).toFixed(2));
      document.getElementById('watchSyncBadge').textContent = 'Manual Sync';
      saveState(); renderAll();
      showToast(`⌚ Steps updated: ${num.toLocaleString('en-IN')}`);
    });

    document.getElementById('csvUploadHome').addEventListener('change', (e) => handleCsvFile(e.target.files?.[0]));
    document.getElementById('csvUploadProfile').addEventListener('change', (e) => handleCsvFile(e.target.files?.[0]));

    document.getElementById('saveWeightBtn').addEventListener('click', () => {
      const input = document.getElementById('weightLogInput');
      const val = parseFloat(input.value);
      if (isNaN(val) || val < 30 || val > 250) {
        showToast('Sahi weight (kg) daalein');
        return;
      }
      const t = todayStr();
      const existing = state.weights.find((w) => w.date === t);
      if (existing) existing.kg = val; else state.weights.push({ date: t, kg: val });
      state.profile.currentWeight = val;
      input.value = '';
      saveState(); renderAll(); renderCharts();
      showToast(`⚖️ Weight saved: ${val} kg`);
    });

    document.getElementById('profileForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const ft = Number(fd.get('heightFt')) || 5;
      const inch = Number(fd.get('heightIn')) || 10.5;
      state.profile = {
        ...state.profile,
        age: Number(fd.get('age')) || 42,
        sex: String(fd.get('sex') || 'male'),
        heightFt: ft,
        heightIn: inch,
        heightCm: Number(((ft * 12 + inch) * 2.54).toFixed(2)),
        currentWeight: Number(fd.get('currentWeight')) || 92,
        targetWeight: Number(fd.get('targetWeight')) || 85,
        dietType: String(fd.get('dietType') || 'eggetarian'),
        activityLevel: String(fd.get('activityLevel') || 'light'),
        weeklyLossKg: Number(fd.get('weeklyLossKg')),
        proteinPerKgTarget: Number(fd.get('proteinPerKgTarget')) || 1.6,
        stepGoal: Number(fd.get('stepGoal')) || 8000,
        includeWatchCalories: e.target.includeWatchCalories.checked,
        geminiApiKey: String(fd.get('geminiApiKey') || '').trim()
      };
      saveState(); renderAll(); renderCharts();
      showToast('✅ Profile & Daily Targets update ho gaye!');
    });

    document.getElementById('exportJsonBtn').addEventListener('click', () => {
      const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = `fitsaathi-backup-${todayStr()}.json`;
      a.click();
    });

    document.getElementById('resetDataBtn').addEventListener('click', () => {
      if (!confirm('Kya aap demo data reset karna chahte hain?')) return;
      state = seedState();
      saveState(); renderAll(); renderCharts();
      showToast('Demo data reset ho gaya');
    });

    setupVoice();
    setupPhoto();
  }

  function renderAll() {
    applyTheme();
    renderHeader();
    renderDashboard();
    renderFoodDatabase();
    renderProgressSummary();
    renderProfileForm();
  }

  bindEvents();
  renderSamplePhotoChips();
  renderAll();

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
})();
