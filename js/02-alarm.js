(() => {
  const $ = s => document.querySelector(s);
  const $$ = s => [...document.querySelectorAll(s)];
  const DAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];

  const DEVICE_SOUNDS = [
    { id: 'silent', name: 'Im lặng' },
    { id: 'default', name: 'Mặc định (The Wind Fairy)' },
    { id: 'waves', name: 'Tiếng sóng đêm' },
    { id: 'rain', name: 'Mưa nhẹ' },
    { id: 'rise', name: 'Rise' },
    { id: 'timer_done', name: 'Bộ hẹn giờ đã hết hạn' },
  ];

  const WORLD_CITIES = [
    { name: 'Hà Nội', tz: 'Asia/Ho_Chi_Minh' },
    { name: 'Tokyo', tz: 'Asia/Tokyo' },
    { name: 'Seoul', tz: 'Asia/Seoul' },
    { name: 'Singapore', tz: 'Asia/Singapore' },
    { name: 'Bangkok', tz: 'Asia/Bangkok' },
    { name: 'London', tz: 'Europe/London' },
    { name: 'Paris', tz: 'Europe/Paris' },
    { name: 'New York', tz: 'America/New_York' },
    { name: 'Washington D.C.', tz: 'America/New_York' },
    { name: 'Los Angeles', tz: 'America/Los_Angeles' },
    { name: 'Sydney', tz: 'Australia/Sydney' },
  ];

  const readJson = (k, d) => { try { return JSON.parse(localStorage.getItem(k) || 'null') ?? d; } catch { return d; } };
  const writeJson = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} };

  let settings = ClockBridge.getSettings();
  let currentTab = 'alarm';
  let worldClocks = readJson('clock-world-cities', [{ name: 'Washington D.C.', tz: 'America/New_York' }]);
  let customSounds = readJson('clock-custom-sounds', []);
  let bedtime = readJson('clock-bedtime', {
    bedH: 22, bedM: 15, bedOn: true, bedDays: 127, reminderMin: 15,
    wakeH: 6, wakeM: 0, wakeOn: true, wakeDays: 127, sunrise: false, vibrate: true,
    soundId: 'waves',
  });

  // --- Helpers ---
  const pad = n => String(n).padStart(2, '0');
  const fmtTime = (h, m) => `${pad(h)}:${pad(m)}`;
  const soundName = id => {
    const c = customSounds.find(x => x.id === id);
    if (c) return c.name;
    const d = DEVICE_SOUNDS.find(x => x.id === id);
    return d ? d.name : 'Mặc định';
  };
  let toastTimer = null;
  function toast(msg) {
    const el = $('#toast');
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, 2200);
  }

  function makeSwitch(checked, label) {
    const sw = document.createElement('md-switch');
    sw.setAttribute('icons', '');
    sw.setAttribute('aria-label', label);
    sw.selected = !!checked;
    const on = document.createElement('span');
    on.className = 'material-symbols-rounded'; on.setAttribute('slot', 'on-icon'); on.textContent = 'check';
    const off = document.createElement('span');
    off.className = 'material-symbols-rounded'; off.setAttribute('slot', 'off-icon'); off.textContent = 'close';
    sw.append(on, off);
    return sw;
  }

  function daysLabel(mask) {
    if (mask === 0) return 'Chưa lên lịch';
    if (mask === 127) return 'Hằng ngày';
    if (mask === 31) return 'Thứ 2 - Thứ 6';
    if (mask === 15) return 'Thứ 2 - Thứ 5';
    if (mask === 112) return 'Thứ 6 - CN';
    return DAYS.filter((_, i) => (mask >> i) & 1).join(' ');
  }

  // --- Custom MD3E Modal Dialog (NO md-dialog) ---
  function openCustomDialog({ title, bodyEl, actions = [] }) {
    const ov = $('#c-dialog-overlay');
    $('#c-dialog-title').textContent = title;
    const body = $('#c-dialog-body');
    body.replaceChildren(bodyEl);
    const act = $('#c-dialog-actions');
    act.replaceChildren(...actions.map(a => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'pill-btn ' + (a.variant || 'tonal');
      btn.textContent = a.label;
      btn.onclick = () => {
        if (a.onClick) {
          const keep = a.onClick();
          if (keep === true) return;
        }
        closeCustomDialog();
      };
      return btn;
    }));
    ov.hidden = false;
    ov.onclick = e => { if (e.target === ov) closeCustomDialog(); };
  }
  function closeCustomDialog() { $('#c-dialog-overlay').hidden = true; }

  function openRadioDialog(title, options, current, onPick) {
    const wrap = document.createElement('div');
    options.forEach(opt => {
      const b = document.createElement('button');
      b.type = 'button';
      b.className = 'radio-row' + (opt.value === current ? ' selected' : '');
      b.innerHTML = `<span class="radio-dot"></span><span></span>`;
      b.lastElementChild.textContent = opt.label;
      b.onclick = () => {
        ClockBridge.haptic('tick');
        onPick(opt.value);
        closeCustomDialog();
      };
      wrap.append(b);
    });
    openCustomDialog({
      title,
      bodyEl: wrap,
      actions: [{ label: 'Huỷ', variant: 'tonal' }],
    });
  }

  function openPromptDialog(title, value, placeholder, onSave) {
    const input = document.createElement('input');
    input.type = 'text';
    input.className = 'c-text-input';
    input.value = value || '';
    input.placeholder = placeholder || '';
    input.maxLength = 80;
    setTimeout(() => input.focus(), 60);
    openCustomDialog({
      title,
      bodyEl: input,
      actions: [
        { label: 'Huỷ', variant: 'tonal' },
        { label: 'Lưu', variant: 'primary', onClick: () => onSave(input.value.trim()) },
      ],
    });
  }

  // --- Tabs & Header ---
  const TAB_TITLES = {
    alarm: 'Chuông báo',
    world: 'Đồng hồ thế giới',
    timer: 'Hẹn giờ',
    stopwatch: 'Bấm giờ',
    bedtime: 'Giờ đi ngủ',
  };
  function switchTab(tab) {
    currentTab = tab;
    ClockBridge.haptic('tick');
    $('#page-title').textContent = TAB_TITLES[tab];
    $$('.tab-view').forEach(v => { v.hidden = v.id !== 'view-' + tab; });
    $$('.nav-item').forEach(n => n.classList.toggle('active', n.dataset.tab === tab));
    $('#fab').hidden = (tab === 'stopwatch' || tab === 'bedtime' || (tab === 'timer' && timers.length === 0));
    if (tab === 'world') renderWorld();
    if (tab === 'bedtime') renderBedtime();
  }
  $$('.nav-item').forEach(n => n.onclick = () => switchTab(n.dataset.tab));

  $('#web-note').hidden = ClockBridge.isAndroid;

  // Popup menu
  $('#menu-btn').onclick = e => {
    e.stopPropagation();
    $('#popup-menu').hidden = !$('#popup-menu').hidden;
  };
  document.addEventListener('click', () => { $('#popup-menu').hidden = true; });
  $('#popup-menu').onclick = e => {
    const btn = e.target.closest('button[data-action]');
    if (!btn) return;
    $('#popup-menu').hidden = true;
    const act = btn.dataset.action;
    if (act === 'settings') openSettings();
    if (act === 'update') checkForUpdates(true);
  };

  // --- Always Dark + Android 12+ Material You Dynamic Colors ---
  const DYNAMIC_COLOR_MAP = {
    primary: '--md-sys-color-primary',
    onPrimary: '--md-sys-color-on-primary',
    primaryContainer: '--md-sys-color-primary-container',
    onPrimaryContainer: '--md-sys-color-on-primary-container',
    fab: '--md-sys-color-fab',
    onFab: '--md-sys-color-on-fab',
    secondaryContainer: '--md-sys-color-secondary-container',
    onSecondaryContainer: '--md-sys-color-on-secondary-container',
    surface: '--md-sys-color-surface',
    surfaceCard: '--md-sys-color-surface-card',
    surfaceHigh: '--md-sys-color-surface-high',
    nav: '--md-sys-color-nav',
    onSurface: '--md-sys-color-on-surface',
    onSurfaceVariant: '--md-sys-color-on-surface-variant',
    outline: '--md-sys-color-outline',
    accentGlow: '--accent-glow',
  };
  window.__applyDynamicColors = c => {
    if (!c || typeof c !== 'object') return;
    const rootStyle = document.documentElement.style;
    for (const [k, cssVar] of Object.entries(DYNAMIC_COLOR_MAP)) {
      if (typeof c[k] === 'string' && c[k]) rootStyle.setProperty(cssVar, c[k]);
    }
    const meta = $('#theme-meta');
    if (meta && c.surface) meta.setAttribute('content', c.surface);
  };

  // --- TAB 1: ALARMS ---
  function renderAlarms() {
    const alarms = Alarms.list().sort((a, b) => a.hour - b.hour || a.minute - b.minute);
    const wakeups = alarms.filter(a => a.isWakeup);
    const others = alarms.filter(a => !a.isWakeup);
    $('#wakeup-group').hidden = wakeups.length === 0;
    $('#other-header').hidden = wakeups.length === 0 || others.length === 0;
    $('#alarm-empty').hidden = alarms.length > 0;

    const buildCard = a => {
      const card = document.createElement('div');
      card.className = 'alarm-card' + (a.enabled ? ' on' : '');
      const openBtn = document.createElement('button');
      openBtn.type = 'button';
      openBtn.className = 'alarm-open';
      const sub = document.createElement('span');
      sub.className = 'alarm-sub';
      sub.textContent = daysLabel(a.days) + (a.days && a.skipHolidays ? ' · Bỏ qua lễ' : '');
      openBtn.append(sub);
      if (a.label) {
        const lbl = document.createElement('span');
        lbl.className = 'alarm-label-line';
        lbl.textContent = a.label;
        openBtn.append(lbl);
      }
      const tm = document.createElement('span');
      tm.className = 'alarm-time';
      tm.textContent = `${a.hour}:${pad(a.minute)}`;
      openBtn.append(tm);
      openBtn.onclick = () => openAlarmSheet(a);

      const sw = makeSwitch(a.enabled, `Bật hoặc tắt ${fmtTime(a.hour, a.minute)}`);
      sw.addEventListener('change', () => {
        ClockBridge.haptic(sw.selected ? 'toggle_on' : 'toggle_off');
        Alarms.save({ ...a, enabled: sw.selected });
        card.classList.toggle('on', sw.selected);
      });
      card.append(openBtn, sw);
      return card;
    };

    $('#wakeup-list').replaceChildren(...wakeups.map(buildCard));
    $('#alarm-list').replaceChildren(...others.map(buildCard));
  }

  let editingAlarm = null;
  let sheetMask = 0;
  let sheetLabel = '';
  let sheetSound = 'default';

  DAYS.forEach((d, i) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.textContent = d;
    b.onclick = () => {
      ClockBridge.haptic('tick');
      sheetMask ^= 1 << i;
      paintSheetDays();
    };
    $('#sheet-days').append(b);
  });

  function paintSheetDays() {
    [...$('#sheet-days').children].forEach((b, i) => b.setAttribute('aria-pressed', !!((sheetMask >> i) & 1)));
    $('#sheet-status-text').textContent = sheetMask === 0 ? 'Một lần' : daysLabel(sheetMask);
  }

  function openAlarmSheet(a) {
    editingAlarm = a;
    sheetMask = a ? a.days : 0;
    sheetLabel = a?.label || '';
    sheetSound = a?.sound || 'default';
    $('#time-input').value = a ? fmtTime(a.hour, a.minute) : '06:00';
    $('#sheet-time-display').textContent = $('#time-input').value;
    $('#sheet-label-val').textContent = sheetLabel || 'Chuông báo';
    $('#sheet-sound-val').textContent = soundName(sheetSound);
    $('#sheet-vibrate').selected = a?.vibrate ?? true;
    $('#sheet-skip').selected = a?.skipHolidays ?? true;
    $('#sheet-del').hidden = !a;
    paintSheetDays();
    $('#alarm-sheet').hidden = false;
  }
  function closeAlarmSheet() { $('#alarm-sheet').hidden = true; }
  $('#alarm-sheet').onclick = e => { if (e.target === $('#alarm-sheet')) closeAlarmSheet(); };
  $('#sheet-edit-time').onclick = () => {
    const ti = $('#time-input');
    if (ti.showPicker) try { ti.showPicker(); } catch { ti.click(); }
    else ti.click();
  };
  $('#time-input').oninput = () => { $('#sheet-time-display').textContent = $('#time-input').value || '06:00'; };
  $('#sheet-label-row').onclick = () => openPromptDialog('Tên chuông báo', sheetLabel, 'Nhập tên...', val => {
    sheetLabel = val;
    $('#sheet-label-val').textContent = val || 'Chuông báo';
  });
  $('#sheet-sound-row').onclick = () => openSoundPicker('Âm thanh chuông', sheetSound, id => {
    sheetSound = id;
    $('#sheet-sound-val').textContent = soundName(id);
  });
  $('#sheet-cancel').onclick = closeAlarmSheet;
  $('#sheet-del').onclick = () => {
    if (!editingAlarm) return;
    Alarms.remove(editingAlarm.id);
    closeAlarmSheet();
    renderAlarms();
  };
  $('#sheet-save').onclick = () => {
    const [hour, minute] = ($('#time-input').value || '06:00').split(':').map(Number);
    Alarms.save({
      id: editingAlarm?.id ?? 0,
      hour, minute,
      days: sheetMask,
      label: sheetLabel,
      sound: sheetSound,
      vibrate: $('#sheet-vibrate').selected,
      skipHolidays: $('#sheet-skip').selected,
      isWakeup: !!editingAlarm?.isWakeup,
      enabled: true,
    });
    closeAlarmSheet();
    renderAlarms();
  };

  // --- FAB Handler ---
  $('#fab').onclick = () => {
    if (currentTab === 'alarm') openAlarmSheet(null);
    else if (currentTab === 'world') openAddCityDialog();
    else if (currentTab === 'timer') {
      $('#timer-input-view').hidden = false;
      $('#timer-running-view').hidden = true;
      $('#fab').hidden = true;
    }
  };

  // --- TAB 2: WORLD CLOCK ---
  function renderWorldClockTime() {
    const now = new Date();
    const sec = settings.showSeconds ? `:${pad(now.getSeconds())}` : '';
    const isAnalog = settings.clockStyle === 'analog';
    $('#world-digital').hidden = isAnalog;
    $('#world-analog').hidden = !isAnalog;
    if (!isAnalog) {
      $('#world-digital').textContent = `${pad(now.getHours())}:${pad(now.getMinutes())}${sec}`;
    } else {
      const h = now.getHours() % 12, m = now.getMinutes(), s = now.getSeconds();
      const hA = (h + m / 60) * 30, mA = (m + s / 60) * 6, sA = s * 6;
      $('#world-analog').innerHTML = `<svg viewBox="0 0 200 200">
        <circle cx="100" cy="100" r="92" fill="var(--md-sys-color-surface-card)" stroke="var(--md-sys-color-outline-variant)" stroke-width="2"/>
        <line x1="100" y1="100" x2="100" y2="50" stroke="var(--md-sys-color-on-surface)" stroke-width="7" stroke-linecap="round" transform="rotate(${hA} 100 100)"/>
        <line x1="100" y1="100" x2="100" y2="30" stroke="var(--md-sys-color-primary)" stroke-width="5" stroke-linecap="round" transform="rotate(${mA} 100 100)"/>
        ${settings.showSeconds ? `<line x1="100" y1="108" x2="100" y2="24" stroke="var(--md-sys-color-stop)" stroke-width="2.5" stroke-linecap="round" transform="rotate(${sA} 100 100)"/>` : ''}
        <circle cx="100" cy="100" r="5" fill="var(--md-sys-color-primary)"/>
      </svg>`;
    }
    const weekdays = ['CN', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7'];
    $('#world-date').textContent = `${weekdays[now.getDay()]}, ${now.getDate()} thg ${now.getMonth() + 1}`;
    const enabled = Alarms.list().filter(a => a.enabled).sort((a, b) => a.hour - b.hour || a.minute - b.minute);
    $('#world-next-alarm').hidden = enabled.length === 0;
    if (enabled.length) $('#world-next-alarm-text').textContent = fmtTime(enabled[0].hour, enabled[0].minute);
  }

  function renderWorld() {
    renderWorldClockTime();
    const now = new Date();
    $('#world-list').replaceChildren(...worldClocks.map((c, idx) => {
      const card = document.createElement('div');
      card.className = 'world-card';
      const timeStr = new Intl.DateTimeFormat('en-GB', { hour: 'numeric', minute: '2-digit', hour12: false, timeZone: c.tz }).format(now);
      const cityDate = new Date(now.toLocaleString('en-US', { timeZone: c.tz }));
      const diffHrs = Math.round((cityDate - new Date(now.toLocaleString('en-US'))) / 3600000);
      const diffLabel = diffHrs === 0 ? 'Cùng giờ' : `${diffHrs > 0 ? '+' : ''}${diffHrs} giờ`;

      const left = document.createElement('div');
      left.className = 'world-city';
      left.innerHTML = `<strong></strong><span></span>`;
      left.firstElementChild.textContent = c.name;
      left.lastElementChild.textContent = diffLabel;

      const right = document.createElement('div');
      right.style.cssText = 'display:flex;align-items:center;gap:8px';
      const t = document.createElement('span');
      t.className = 'world-card-time';
      t.textContent = timeStr;
      const del = document.createElement('button');
      del.type = 'button';
      del.className = 'world-del';
      del.innerHTML = '<span class="material-symbols-rounded">close</span>';
      del.onclick = () => {
        worldClocks.splice(idx, 1);
        writeJson('clock-world-cities', worldClocks);
        renderWorld();
      };
      right.append(t, del);
      card.append(left, right);
      return card;
    }));
  }

  function openAddCityDialog() {
    const wrap = document.createElement('div');
    WORLD_CITIES.forEach(c => {
      const b = document.createElement('button');
      b.type = 'button';
      b.className = 'radio-row';
      b.textContent = `${c.name} (${c.tz})`;
      b.onclick = () => {
        if (!worldClocks.some(x => x.name === c.name)) {
          worldClocks.push(c);
          writeJson('clock-world-cities', worldClocks);
        }
        closeCustomDialog();
        renderWorld();
      };
      wrap.append(b);
    });
    openCustomDialog({ title: 'Thêm thành phố', bodyEl: wrap, actions: [{ label: 'Đóng', variant: 'tonal' }] });
  }

  // --- TAB 3: TIMER ---
  let timerDigits = '';
  let timers = [];
  let timerNextId = 1;

  function paintTimerInput() {
    const s = timerDigits.padStart(6, '0');
    $('#t-hh').textContent = s.slice(0, 2);
    $('#t-mm').textContent = s.slice(2, 4);
    $('#t-ss').textContent = s.slice(4, 6);
    const hasVal = Number(s) > 0;
    $('#timer-start-btn').classList.toggle('ready', hasVal);
    $$('.timer-col').forEach(c => c.classList.toggle('active', hasVal));
  }
  $('#timer-keypad').onclick = e => {
    const btn = e.target.closest('button[data-k]');
    if (!btn) return;
    ClockBridge.haptic('tick');
    const k = btn.dataset.k;
    if (k === 'back') timerDigits = timerDigits.slice(0, -1);
    else if (timerDigits.length < 6) timerDigits = (timerDigits + k).replace(/^0+/, '').slice(0, 6);
    paintTimerInput();
  };
  $$('.chip-btn[data-preset]').forEach(b => b.onclick = () => startTimer(Number(b.dataset.preset)));
  $('#timer-start-btn').onclick = () => {
    const s = timerDigits.padStart(6, '0');
    const total = Number(s.slice(0, 2)) * 3600 + Number(s.slice(2, 4)) * 60 + Number(s.slice(4, 6));
    if (total > 0) { timerDigits = ''; paintTimerInput(); startTimer(total); }
  };

  function startTimer(totalSec) {
    const label = totalSec >= 3600 ? `Hẹn giờ ${Math.round(totalSec / 3600)} giờ` : `Bộ hẹn giờ ${Math.round(totalSec / 60) || totalSec} ${totalSec >= 60 ? 'phút' : 'giây'}`;
    timers.push({ id: timerNextId++, label, totalMs: totalSec * 1000, remMs: totalSec * 1000, running: true, endAt: Date.now() + totalSec * 1000 });
    $('#timer-input-view').hidden = true;
    $('#timer-running-view').hidden = false;
    if (currentTab === 'timer') $('#fab').hidden = false;
    renderTimers();
  }

  function renderTimers() {
    if (!timers.length) {
      $('#timer-input-view').hidden = false;
      $('#timer-running-view').hidden = true;
      if (currentTab === 'timer') $('#fab').hidden = true;
      return;
    }
    const r = 98, circ = 2 * Math.PI * r;
    $('#timer-running-view').replaceChildren(...timers.map(t => {
      const card = document.createElement('div');
      card.className = 'timer-card';
      const head = document.createElement('div');
      head.className = 'timer-card-head';
      head.innerHTML = `<span></span><button type="button" class="icon-btn small" aria-label="Xóa"><span class="material-symbols-rounded">close</span></button>`;
      head.firstElementChild.textContent = t.label;
      head.lastElementChild.onclick = () => { timers = timers.filter(x => x.id !== t.id); renderTimers(); };

      const leftSec = Math.max(0, Math.ceil(t.remMs / 1000));
      const hh = Math.floor(leftSec / 3600), mm = Math.floor((leftSec % 3600) / 60), ss = leftSec % 60;
      const frac = Math.max(0, Math.min(1, t.remMs / Math.max(1, t.totalMs)));
      const ring = document.createElement('div');
      ring.className = 'timer-ring';
      ring.innerHTML = `
        <svg viewBox="0 0 220 220">
          <circle class="timer-ring-bg" cx="110" cy="110" r="${r}"/>
          <circle class="timer-ring-fg" cx="110" cy="110" r="${r}" stroke-dasharray="${circ}" stroke-dashoffset="${circ * (1 - frac)}"/>
        </svg>
        <div class="timer-ring-inner">
          <div class="timer-ring-time">${hh ? hh + ':' : ''}${pad(mm)}:${pad(ss)}</div>
          <button type="button" class="timer-ring-toggle"><span class="material-symbols-rounded">${t.running ? 'pause' : 'play_arrow'}</span></button>
        </div>`;
      ring.querySelector('.timer-ring-toggle').onclick = () => {
        t.running = !t.running;
        if (t.running) t.endAt = Date.now() + t.remMs;
        renderTimers();
      };

      const acts = document.createElement('div');
      acts.className = 'timer-card-actions';
      const add = document.createElement('button');
      add.type = 'button'; add.className = 'timer-add-min'; add.textContent = '+1:00';
      add.onclick = () => { t.totalMs += 60000; t.remMs += 60000; if (t.running) t.endAt += 60000; renderTimers(); };
      const rst = document.createElement('button');
      rst.type = 'button'; rst.className = 'timer-reset-btn';
      rst.innerHTML = '<span class="material-symbols-rounded">replay</span>';
      rst.onclick = () => { t.running = false; t.remMs = t.totalMs; renderTimers(); };
      acts.append(add, rst);
      card.append(head, ring, acts);
      return card;
    }));
  }

  function beepTimerDone() {
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const osc = ctx.createOscillator(), g = ctx.createGain();
      osc.type = 'sine'; osc.frequency.value = 880;
      g.gain.setValueAtTime(0.2, ctx.currentTime);
      g.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.6);
      osc.connect(g); g.connect(ctx.destination);
      osc.start(); osc.stop(ctx.currentTime + 0.6);
    } catch {}
    toast('Đã hết giờ hẹn!');
  }

  // --- TAB 4: STOPWATCH ---
  let swRunning = false, swStartAt = 0, swElapsed = 0, swLaps = [];
  const fmtSw = ms => {
    const cs = Math.floor(ms / 10) % 100;
    const s = Math.floor(ms / 1000) % 60;
    const m = Math.floor(ms / 60000);
    return `${pad(m)}:${pad(s)}.${pad(cs)}`;
  };
  function renderSwControls() {
    const main = $('#sw-main-btn');
    main.textContent = swRunning ? 'Dừng' : (swElapsed > 0 ? 'Tiếp tục' : 'Bắt đầu');
    main.className = 'sw-pill ' + (swRunning ? 'stop' : 'primary');
    $('#sw-reset-btn').hidden = swElapsed === 0 && !swRunning;
    $('#sw-lap-btn').hidden = !swRunning;
  }
  function renderLaps() {
    $('#sw-laps-section').hidden = swLaps.length === 0;
    const minDur = swLaps.reduce((m, l) => Math.min(m, l.lapMs), Infinity);
    $('#sw-laps-row').replaceChildren(...swLaps.map((l, i) => {
      const card = document.createElement('div');
      card.className = 'lap-card' + (swLaps.length > 1 && l.lapMs === minDur ? ' fastest' : '');
      card.innerHTML = `<span>${pad(i + 1)}</span><small>${fmtSw(l.lapMs)}</small><small>${fmtSw(l.totalMs)}</small>`;
      return card;
    }));
  }
  $('#sw-main-btn').onclick = () => {
    ClockBridge.haptic('tick');
    if (swRunning) {
      swElapsed += Date.now() - swStartAt;
      swRunning = false;
    } else {
      swStartAt = Date.now();
      swRunning = true;
    }
    renderSwControls();
  };
  $('#sw-reset-btn').onclick = () => {
    swRunning = false; swElapsed = 0; swLaps = [];
    $('#sw-time').textContent = '00:00.00';
    renderSwControls();
    renderLaps();
  };
  $('#sw-lap-btn').onclick = () => {
    const total = swElapsed + (swRunning ? Date.now() - swStartAt : 0);
    const prevTotal = swLaps.length ? swLaps[swLaps.length - 1].totalMs : 0;
    swLaps.push({ lapMs: total - prevTotal, totalMs: total });
    renderLaps();
    $('#sw-laps-row').scrollLeft = $('#sw-laps-row').scrollWidth;
  };
  $('#sw-lap-prev').onclick = () => $('#sw-laps-row').scrollBy({ left: -140, behavior: 'smooth' });
  $('#sw-lap-next').onclick = () => $('#sw-laps-row').scrollBy({ left: 140, behavior: 'smooth' });

  // --- TAB 5: BEDTIME ---
  function renderBedtime() {
    $('#bt-bed-display').textContent = fmtTime(bedtime.bedH, bedtime.bedM);
    $('#bt-wake-display').textContent = fmtTime(bedtime.wakeH, bedtime.wakeM);
    let diff = (bedtime.wakeH * 60 + bedtime.wakeM) - (bedtime.bedH * 60 + bedtime.bedM);
    if (diff <= 0) diff += 1440;
    const h = Math.floor(diff / 60), m = diff % 60;
    $('#bt-duration-text').textContent = `${h} h ${m} p · ${bedtime.wakeOn ? 'Đang bật' : 'Đã tắt'}`;
    $('#bt-sound-name').textContent = soundName(bedtime.soundId);

    // Digital Wellbeing / Usage Access
    const hasUsage = ClockBridge.hasUsagePermission();
    $('#bt-usage-perm').hidden = hasUsage;
    $('#bt-usage-chart-wrap').hidden = !hasUsage;
    if (hasUsage) {
      const stats = ClockBridge.getSleepUsageStats();
      const maxMin = Math.max(60, ...stats.map(s => s.minutes || 0));
      const todayApps = stats.length ? (stats[stats.length - 1].apps || []) : [];
      $('#bt-top-apps').replaceChildren(...todayApps.map(a => {
        const sp = document.createElement('span');
        sp.className = 'app-pill';
        sp.textContent = `${a.name} · ${a.minutes}p`;
        return sp;
      }));
      $('#bt-chart').replaceChildren(...stats.map(s => {
        const col = document.createElement('div');
        col.className = 'bt-bar-col';
        const pct = Math.min(100, Math.round(((s.minutes || 0) / maxMin) * 100));
        col.innerHTML = `<div class="bt-bar-track"><div class="bt-bar-fill" style="height:${pct}%"></div></div><span>${DAYS[s.dow] || ''}</span>`;
        return col;
      }));
    }

    // Calendar Events
    const now = new Date();
    $('#cal-month').textContent = `THG ${now.getMonth() + 1}`;
    $('#cal-day').textContent = now.getDate();
    const hasCal = ClockBridge.hasCalendarPermission();
    $('#bt-cal-perm').hidden = hasCal;
    $('#bt-cal-content').hidden = !hasCal;
    if (hasCal) {
      const events = ClockBridge.getUpcomingEvents();
      if (!events.length) {
        $('#cal-events').textContent = 'Không có sự kiện nào để hiển thị';
      } else {
        $('#cal-events').replaceChildren(...events.slice(0, 3).map(ev => {
          const d = new Date(ev.begin);
          const div = document.createElement('div');
          div.className = 'cal-ev';
          div.innerHTML = `<strong></strong><small>${ev.allDay ? 'Cả ngày' : fmtTime(d.getHours(), d.getMinutes())} · ${d.getDate()}/${d.getMonth() + 1}</small>`;
          div.firstElementChild.textContent = ev.title;
          return div;
        }));
      }
    }
  }
  $('#bt-grant-usage').onclick = () => ClockBridge.openUsageSettings();
  $('#bt-usage-info-btn').onclick = () => ClockBridge.openUsageSettings();
  $('#bt-grant-cal').onclick = () => ClockBridge.requestCalendarPermission();
  $('#bt-open-cal').onclick = () => ClockBridge.openCalendarApp();
  $('#bt-sound-pick').onclick = () => openSoundPicker('Âm thanh ru ngủ', bedtime.soundId, id => {
    bedtime.soundId = id;
    writeJson('clock-bedtime', bedtime);
    $('#bt-sound-name').textContent = soundName(id);
    $('#sp-title').textContent = soundName(id);
  });

  // Bedtime / Wake-up bottom sheets
  let btEditing = 'bed';
  DAYS.forEach((d, i) => {
    const b = document.createElement('button');
    b.type = 'button'; b.textContent = d;
    b.onclick = () => {
      if (btEditing === 'bed') bedtime.bedDays ^= 1 << i;
      else bedtime.wakeDays ^= 1 << i;
      writeJson('clock-bedtime', bedtime);
      paintBtSheetDays();
    };
    $('#bt-sheet-days').append(b);
  });
  function paintBtSheetDays() {
    const mask = btEditing === 'bed' ? bedtime.bedDays : bedtime.wakeDays;
    [...$('#bt-sheet-days').children].forEach((b, i) => b.setAttribute('aria-pressed', !!((mask >> i) & 1)));
  }
  function openBtSheet(mode) {
    btEditing = mode;
    $('#bt-sheet-tag').textContent = mode === 'bed' ? 'GIỜ ĐI NGỦ' : 'GIỜ DẬY';
    const val = mode === 'bed' ? fmtTime(bedtime.bedH, bedtime.bedM) : fmtTime(bedtime.wakeH, bedtime.wakeM);
    $('#bt-sheet-time-btn').textContent = val;
    $('#bt-sheet-time-input').value = val;
    $('#bt-sheet-enabled').selected = mode === 'bed' ? bedtime.bedOn : bedtime.wakeOn;
    paintBtSheetDays();

    const extra = $('#bt-sheet-extra');
    extra.replaceChildren();
    if (mode === 'bed') {
      const r1 = document.createElement('button');
      r1.type = 'button'; r1.className = 'stack-row';
      r1.innerHTML = `<span class="material-symbols-rounded">notifications</span><span class="stack-label">Thông báo nhắc nhở</span><span class="stack-val">${bedtime.reminderMin} phút trước</span>`;
      r1.onclick = () => openRadioDialog('Thông báo nhắc nhở', [
        { value: 0, label: 'Tắt' }, { value: 15, label: '15 phút trước' }, { value: 30, label: '30 phút trước' }, { value: 45, label: '45 phút trước' },
      ], bedtime.reminderMin, v => { bedtime.reminderMin = v; writeJson('clock-bedtime', bedtime); openBtSheet('bed'); });
      extra.append(r1);
    } else {
      const r1 = document.createElement('div');
      r1.className = 'stack-row';
      r1.innerHTML = `<span class="material-symbols-rounded">wb_sunny</span><span class="stack-label">Báo thức buổi sáng (sáng dần)</span>`;
      const sw1 = makeSwitch(bedtime.sunrise, 'Báo thức buổi sáng');
      sw1.addEventListener('change', () => { bedtime.sunrise = sw1.selected; writeJson('clock-bedtime', bedtime); });
      r1.append(sw1);
      const r2 = document.createElement('div');
      r2.className = 'stack-row';
      r2.innerHTML = `<span class="material-symbols-rounded">vibration</span><span class="stack-label">Rung</span>`;
      const sw2 = makeSwitch(bedtime.vibrate, 'Rung');
      sw2.addEventListener('change', () => { bedtime.vibrate = sw2.selected; writeJson('clock-bedtime', bedtime); });
      r2.append(sw2);
      extra.append(r1, r2);
    }
    $('#bt-sheet').hidden = false;
  }
  $('#bt-open-bed').onclick = () => openBtSheet('bed');
  $('#bt-open-wake').onclick = () => openBtSheet('wake');
  $('#bt-sheet-time-btn').onclick = () => {
    const ti = $('#bt-sheet-time-input');
    if (ti.showPicker) try { ti.showPicker(); } catch { ti.click(); }
    else ti.click();
  };
  $('#bt-sheet-time-input').oninput = () => {
    const [h, m] = ($('#bt-sheet-time-input').value || '06:00').split(':').map(Number);
    if (btEditing === 'bed') { bedtime.bedH = h; bedtime.bedM = m; }
    else { bedtime.wakeH = h; bedtime.wakeM = m; }
    $('#bt-sheet-time-btn').textContent = fmtTime(h, m);
    writeJson('clock-bedtime', bedtime);
  };
  $('#bt-sheet-enabled').addEventListener('change', () => {
    const on = $('#bt-sheet-enabled').selected;
    if (btEditing === 'bed') bedtime.bedOn = on;
    else bedtime.wakeOn = on;
    writeJson('clock-bedtime', bedtime);
  });
  $('#bt-sheet-close').onclick = () => { $('#bt-sheet').hidden = true; renderBedtime(); };
  $('#bt-sheet').onclick = e => { if (e.target === $('#bt-sheet')) { $('#bt-sheet').hidden = true; renderBedtime(); } };

  // --- Full-screen Starry Night Sleep Sound Player ---
  let spCtx = null, spNoise = null, spPlaying = false, spStopTimer = null, spStopMin = 30, starRaf = null;
  function startStars() {
    const canvas = $('#star-canvas');
    const ctx = canvas.getContext('2d');
    const resize = () => { canvas.width = innerWidth; canvas.height = innerHeight; };
    resize();
    const stars = Array.from({ length: 85 }, () => ({
      x: Math.random() * canvas.width,
      y: Math.random() * canvas.height,
      r: Math.random() * 1.6 + 0.4,
      p: Math.random() * Math.PI * 2,
      s: Math.random() * 0.02 + 0.008,
    }));
    const loop = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      for (const st of stars) {
        st.p += st.s;
        ctx.fillStyle = `rgba(255,255,255,${0.25 + 0.65 * Math.abs(Math.sin(st.p))})`;
        ctx.beginPath();
        ctx.arc(st.x, st.y, st.r, 0, Math.PI * 2);
        ctx.fill();
      }
      starRaf = requestAnimationFrame(loop);
    };
    loop();
  }
  function playAmbientNoise() {
    try {
      spCtx = spCtx || new (window.AudioContext || window.webkitAudioContext)();
      const len = spCtx.sampleRate * 2;
      const buf = spCtx.createBuffer(1, len, spCtx.sampleRate);
      const data = buf.getChannelData(0);
      let lastOut = 0;
      for (let i = 0; i < len; i++) {
        const white = Math.random() * 2 - 1;
        data[i] = (lastOut + 0.02 * white) / 1.02;
        lastOut = data[i];
        data[i] *= 0.8;
      }
      const src = spCtx.createBufferSource();
      src.buffer = buf; src.loop = true;
      const gain = spCtx.createGain();
      gain.gain.value = 0.25;
      src.connect(gain); gain.connect(spCtx.destination);
      src.start();
      spNoise = src;
      spPlaying = true;
    } catch { spPlaying = true; }
    $('#sp-toggle-icon').textContent = 'pause';
    resetSleepStopTimer();
  }
  function stopAmbientNoise() {
    try { if (spNoise) spNoise.stop(); } catch {}
    spNoise = null; spPlaying = false;
    $('#sp-toggle-icon').textContent = 'play_arrow';
    clearTimeout(spStopTimer);
  }
  function resetSleepStopTimer() {
    clearTimeout(spStopTimer);
    if (spPlaying && spStopMin > 0) {
      spStopTimer = setTimeout(stopAmbientNoise, spStopMin * 60000);
    }
  }
  $('#bt-sound-play').onclick = () => {
    $('#sp-title').textContent = soundName(bedtime.soundId);
    $('#sp-timer-label').textContent = `Dừng sau ${spStopMin} phút`;
    $('#sleep-player').hidden = false;
    startStars();
    playAmbientNoise();
  };
  $('#sp-toggle').onclick = () => spPlaying ? stopAmbientNoise() : playAmbientNoise();
  $('#sp-close').onclick = () => {
    stopAmbientNoise();
    cancelAnimationFrame(starRaf);
    $('#sleep-player').hidden = true;
  };
  $('#sp-timer-btn').onclick = () => openRadioDialog('Dừng sau', [
    { value: 10, label: '10 phút' },
    { value: 20, label: '20 phút' },
    { value: 30, label: '30 phút' },
    { value: 40, label: '40 phút' },
    { value: 50, label: '50 phút' },
    { value: 60, label: '1 giờ' },
  ], spStopMin, v => {
    spStopMin = v;
    $('#sp-timer-label').textContent = v === 60 ? 'Dừng sau 1 giờ' : `Dừng sau ${v} phút`;
    resetSleepStopTimer();
  });
  $('#sp-change-sound').onclick = () => openSoundPicker('Âm thanh ru ngủ', bedtime.soundId, id => {
    bedtime.soundId = id;
    writeJson('clock-bedtime', bedtime);
    $('#sp-title').textContent = soundName(id);
    $('#bt-sound-name').textContent = soundName(id);
  });

  // --- SOUND PICKER ---
  let soundPickCb = null, soundPickCurrent = 'default';
  function openSoundPicker(title, current, cb) {
    soundPickCb = cb; soundPickCurrent = current;
    $('#sound-page-title').textContent = title;
    renderSounds();
    $('#sound-page').hidden = false;
  }
  function renderSounds() {
    const mkRow = (id, name) => {
      const b = document.createElement('button');
      b.type = 'button'; b.className = 'sound-row';
      b.innerHTML = `<span class="sound-ico"><span class="material-symbols-rounded">${id === 'silent' ? 'notifications_off' : 'notifications_active'}</span></span><span class="sound-name"></span>${id === soundPickCurrent ? '<span class="material-symbols-rounded sound-check">check_circle</span>' : ''}`;
      b.querySelector('.sound-name').textContent = name;
      b.onclick = () => {
        soundPickCurrent = id;
        if (soundPickCb) soundPickCb(id);
        renderSounds();
        $('#sound-page').hidden = true;
      };
      return b;
    };
    $('#sound-custom-list').replaceChildren(...customSounds.map(s => mkRow(s.id, s.name)));
    $('#sound-device-list').replaceChildren(...DEVICE_SOUNDS.map(s => mkRow(s.id, s.name)));
  }
  $('#sound-back').onclick = () => { $('#sound-page').hidden = true; };
  $('#sound-add-btn').onclick = () => $('#sound-file-input').click();
  $('#sound-file-input').onchange = e => {
    const f = e.target.files?.[0];
    if (!f) return;
    const item = { id: 'custom_' + Date.now(), name: f.name.replace(/\.[^.]+$/, '') };
    customSounds.unshift(item);
    writeJson('clock-custom-sounds', customSounds);
    soundPickCurrent = item.id;
    if (soundPickCb) soundPickCb(item.id);
    renderSounds();
    toast('Đã thêm âm thanh: ' + item.name);
  };
  $$('.source-chip').forEach(ch => ch.onclick = () => {
    if (ch.dataset.src === 'ytm') toast('Mở YouTube Music để chọn nhạc (tích hợp sau)');
    if (ch.dataset.src === 'spotify') toast('Mở Spotify để chọn nhạc (tích hợp sau)');
  });

  // --- SETTINGS ---
  function syncSettingsUI() {
    $('#st-dismiss-val').textContent = settings.dismissMode === 'tap' ? 'Nhấn' : 'Vuốt';
    $('#st-silence-val').textContent = settings.silenceAfterMinutes ? `${settings.silenceAfterMinutes} phút` : 'Không bao giờ';
    $('#st-snooze-val').textContent = `${settings.snoozeMinutes} phút`;
    $('#st-fade-val').textContent = settings.fadeInSeconds ? `${settings.fadeInSeconds} giây` : 'Không bao giờ';
    const vbMap = { volume: 'Điều khiển âm lượng', snooze: 'Báo lại', dismiss: 'Dừng' };
    $('#st-volbtn-val').textContent = vbMap[settings.volumeButtonAction] || 'Điều khiển âm lượng';
    $('#st-weekstart-val').textContent = settings.weekStart === 0 ? 'Chủ nhật' : settings.weekStart === 6 ? 'Thứ bảy' : 'Thứ hai';
    $('#st-clockstyle-val').textContent = settings.clockStyle === 'analog' ? 'Đồng hồ kim' : 'Đồng hồ số';
    $('#st-show-seconds').selected = !!settings.showSeconds;
    $('#st-auto-home').selected = !!settings.autoHomeClock;
    $('#st-home-tz-val').textContent = settings.homeTimezone;
    $('#st-timer-sound-val').textContent = soundName(settings.timerSound);
    $('#st-timer-fade-val').textContent = settings.timerFadeInSeconds ? `${settings.timerFadeInSeconds} giây` : 'Không bao giờ';
    $('#st-timer-vibrate').selected = !!settings.timerVibrate;

    $('#st-perm-fs-val').textContent = ClockBridge.hasFullScreenIntentPermission() ? 'Đã cấp quyền' : 'Chưa cấp — nhấn để mở';
    $('#st-perm-usage-val').textContent = ClockBridge.hasUsagePermission() ? 'Đã cấp quyền' : 'Chưa cấp — nhấn để mở';
    $('#st-perm-cal-val').textContent = ClockBridge.hasCalendarPermission() ? 'Đã cấp quyền' : 'Chưa cấp — nhấn để cấp';
    syncVolumeSliderFromAndroid();
  }

  function syncVolumeSliderFromAndroid() {
    const max = ClockBridge.getAlarmMaxVolume();
    const cur = ClockBridge.getAlarmVolume();
    const slider = $('#st-volume-slider');
    slider.max = String(max);
    slider.value = String(cur);
    $('#st-volume-pct').textContent = `${Math.round((cur / Math.max(1, max)) * 100)}%`;
  }
  $('#st-volume-slider').oninput = e => {
    const v = Number(e.target.value);
    const max = Math.max(1, Number(e.target.max));
    $('#st-volume-pct').textContent = `${Math.round((v / max) * 100)}%`;
    ClockBridge.setAlarmVolume(v);
  };
  // 2-way callback from Android MainActivity BroadcastReceiver
  window.__onAndroidAlarmVolume = (cur, max) => {
    const slider = $('#st-volume-slider');
    if (!slider) return;
    slider.max = String(Math.max(1, max));
    slider.value = String(cur);
    $('#st-volume-pct').textContent = `${Math.round((cur / Math.max(1, max)) * 100)}%`;
  };
  window.__onCalendarPermission = granted => {
    toast(granted ? 'Đã cấp quyền Lịch!' : 'Chưa cấp quyền Lịch');
    renderBedtime();
    syncSettingsUI();
  };
  window.__onAppResume = () => {
    window.__applyDynamicColors(ClockBridge.getDynamicColors());
    renderAlarms();
    renderBedtime();
    syncSettingsUI();
  };

  function openSettings() { syncSettingsUI(); $('#settings-page').hidden = false; }
  $('#settings-back').onclick = () => { $('#settings-page').hidden = true; };

  function updateSetting(patch) {
    settings = { ...settings, ...patch };
    ClockBridge.saveSettings(settings);
    syncSettingsUI();
    renderWorldClockTime();
  }

  $('#st-dismiss-btn').onclick = () => {
    let pick = settings.dismissMode;
    const wrap = document.createElement('div');
    wrap.innerHTML = `<div class="dismiss-preview"><span>Báo lại</span><span class="dismiss-preview-badge"><span class="material-symbols-rounded">alarm</span></span><span>Dừng</span></div>
      <div class="dismiss-cards">
        <button type="button" class="dismiss-card ${pick === 'tap' ? 'selected' : ''}" data-m="tap"><span class="material-symbols-rounded">touch_app</span><span>Nhấn</span></button>
        <button type="button" class="dismiss-card ${pick === 'swipe' ? 'selected' : ''}" data-m="swipe"><span class="material-symbols-rounded">swipe</span><span>Vuốt</span></button>
      </div>`;
    wrap.querySelectorAll('.dismiss-card').forEach(c => c.onclick = () => {
      pick = c.dataset.m;
      wrap.querySelectorAll('.dismiss-card').forEach(x => x.classList.toggle('selected', x.dataset.m === pick));
    });
    openCustomDialog({
      title: 'Chọn cách tắt',
      bodyEl: wrap,
      actions: [
        { label: 'Huỷ', variant: 'tonal' },
        { label: 'Ok', variant: 'primary', onClick: () => updateSetting({ dismissMode: pick }) },
      ],
    });
  };
  $('#st-silence-btn').onclick = () => openRadioDialog('Im lặng sau', [
    ...[1, 5, 10, 15, 20, 25].map(v => ({ value: v, label: `${v} phút` })),
    { value: 0, label: 'Không bao giờ' },
  ], settings.silenceAfterMinutes, v => updateSetting({ silenceAfterMinutes: v }));
  $('#st-snooze-btn').onclick = () => openRadioDialog('Thời lượng báo lại',
    Array.from({ length: 20 }, (_, i) => ({ value: i + 1, label: `${i + 1} phút` })),
    settings.snoozeMinutes, v => updateSetting({ snoozeMinutes: v }));
  $('#st-fade-btn').onclick = () => openRadioDialog('Tăng dần âm lượng', [
    { value: 0, label: 'Không bao giờ' }, { value: 5, label: '5 giây' }, { value: 10, label: '10 giây' }, { value: 30, label: '30 giây' },
  ], settings.fadeInSeconds, v => updateSetting({ fadeInSeconds: v }));
  $('#st-volbtn-btn').onclick = () => openRadioDialog('Nút âm lượng khi kêu', [
    { value: 'volume', label: 'Điều khiển âm lượng' }, { value: 'snooze', label: 'Báo lại' }, { value: 'dismiss', label: 'Dừng' },
  ], settings.volumeButtonAction, v => updateSetting({ volumeButtonAction: v }));
  $('#st-weekstart-btn').onclick = () => openRadioDialog('Tuần bắt đầu vào', [
    { value: 1, label: 'Thứ hai' }, { value: 6, label: 'Thứ bảy' }, { value: 0, label: 'Chủ nhật' },
  ], settings.weekStart, v => updateSetting({ weekStart: v }));
  $('#st-clockstyle-btn').onclick = () => openRadioDialog('Kiểu đồng hồ', [
    { value: 'digital', label: 'Đồng hồ số' }, { value: 'analog', label: 'Đồng hồ kim' },
  ], settings.clockStyle, v => updateSetting({ clockStyle: v }));
  $('#st-show-seconds').addEventListener('change', () => updateSetting({ showSeconds: $('#st-show-seconds').selected }));
  $('#st-auto-home').addEventListener('change', () => updateSetting({ autoHomeClock: $('#st-auto-home').selected }));
  $('#st-home-tz-btn').onclick = () => openRadioDialog('Múi giờ cho nhà riêng',
    WORLD_CITIES.map(c => ({ value: c.tz, label: `${c.name} (${c.tz})` })),
    settings.homeTimezone, v => updateSetting({ homeTimezone: v }));
  $('#st-datetime-btn').onclick = () => ClockBridge.openDateTimeSettings();
  $('#st-timer-sound-btn').onclick = () => openSoundPicker('Âm thanh hẹn giờ', settings.timerSound, id => updateSetting({ timerSound: id }));
  $('#st-timer-fade-btn').onclick = () => openRadioDialog('Tăng dần âm lượng (Hẹn giờ)', [
    { value: 0, label: 'Không bao giờ' }, { value: 5, label: '5 giây' }, { value: 10, label: '10 giây' },
  ], settings.timerFadeInSeconds, v => updateSetting({ timerFadeInSeconds: v }));
  $('#st-timer-vibrate').addEventListener('change', () => updateSetting({ timerVibrate: $('#st-timer-vibrate').selected }));
  $('#st-perm-fullscreen').onclick = () => ClockBridge.openFullScreenIntentSettings();
  $('#st-perm-usage').onclick = () => ClockBridge.openUsageSettings();
  $('#st-perm-cal').onclick = () => ClockBridge.requestCalendarPermission();
  $('#st-check-update').onclick = () => checkForUpdates(true);

  // --- AUTO UPDATE CHECK (like music-player via GitHub Releases API) ---
  function compareVer(a, b) {
    const pa = String(a || '').replace(/^v/i, '').split('.').map(n => parseInt(n, 10) || 0);
    const pb = String(b || '').replace(/^v/i, '').split('.').map(n => parseInt(n, 10) || 0);
    for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
      if ((pa[i] || 0) !== (pb[i] || 0)) return (pa[i] || 0) - (pb[i] || 0);
    }
    return 0;
  }
  async function checkForUpdates(manual = false) {
    const curVer = ClockBridge.getAppVersion();
    $('#st-version-val').textContent = `Hiện tại: v${curVer}` + (manual ? ' (đang kiểm tra...)' : '');
    try {
      const res = await fetch('https://api.github.com/repos/Tuanphong3108/clock/releases/latest', { cache: 'no-store' });
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const data = await res.json();
      const latestTag = data.tag_name || '';
      const apk = (data.assets || []).find(a => /\.apk$/i.test(a.name));
      const dlUrl = apk ? apk.browser_download_url : data.html_url;
      if (latestTag && compareVer(latestTag, curVer) > 0) {
        $('#update-dot').hidden = false;
        $('#update-banner').hidden = false;
        $('#update-banner-title').textContent = `Có bản mới ${latestTag}`;
        $('#update-banner-desc').textContent = `Phiên bản hiện tại: v${curVer}`;
        $('#update-download-btn').onclick = () => ClockBridge.openExternalUrl(dlUrl);
        $('#st-version-val').textContent = `Hiện tại: v${curVer} · Có bản mới ${latestTag}`;
        if (manual) toast(`Đã tìm thấy bản cập nhật ${latestTag}!`);
      } else {
        $('#update-dot').hidden = true;
        $('#update-banner').hidden = true;
        $('#st-version-val').textContent = `v${curVer} · Mới nhất`;
        if (manual) toast('Bạn đang dùng phiên bản mới nhất!');
      }
    } catch {
      $('#st-version-val').textContent = `v${curVer} · Không kiểm tra được`;
      if (manual) toast('Không kiểm tra được cập nhật lúc này');
    }
  }

  // --- Main loop (world clock, stopwatch, timers) ---
  setInterval(() => {
    if (currentTab === 'world') renderWorldClockTime();
    if (swRunning) {
      $('#sw-time').textContent = fmtSw(swElapsed + (Date.now() - swStartAt));
    }
    let dirtyTimer = false;
    timers.forEach(t => {
      if (!t.running) return;
      t.remMs = t.endAt - Date.now();
      dirtyTimer = true;
      if (t.remMs <= 0) {
        t.remMs = 0;
        t.running = false;
        beepTimerDone();
      }
    });
    if (dirtyTimer && currentTab === 'timer') renderTimers();
  }, 100);

  // Init
  window.__applyDynamicColors(ClockBridge.getDynamicColors());
  renderAlarms();
  renderWorld();
  paintTimerInput();
  renderSwControls();
  setTimeout(() => checkForUpdates(false), 1500);
})();
