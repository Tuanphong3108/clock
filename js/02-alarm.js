(() => {
  const $ = s => document.querySelector(s);
  const $$ = s => [...document.querySelectorAll(s)];
  const DAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];

  // Chỉ giữ lại các mục hệ thống tối thiểu để nối phát/nhập âm thanh native thật sau
  const DEVICE_SOUNDS = [
    { id: 'silent', name: 'Im lặng' },
    { id: 'default', name: 'Mặc định' },
  ];

  // APK cũ chưa có file âm thanh thì ẩn, tránh chọn xong lại kêu chuông mặc định
  const hasStock = !ClockBridge.isAndroid || !!window.AndroidClock?.hasStockSounds;
  const STOCK_SOUNDS = !hasStock ? { alarm: [], timer: [] } : {
    alarm: [
      { id: 'stock_alarm_sunrise', name: 'Bình minh' },
      { id: 'stock_alarm_chime', name: 'Chuông gió' },
      { id: 'stock_alarm_marimba', name: 'Marimba' },
      { id: 'stock_alarm_digital', name: 'Điện tử' },
      { id: 'stock_erika_german_march', name: 'Erika' },
    ],
    timer: [
      { id: 'stock_oz', name: 'Bộ hẹn giờ đã hết hạn' },
      { id: 'stock_timer_ding', name: 'Ting' },
      { id: 'stock_timer_kitchen', name: 'Nhà bếp' },
      { id: 'stock_timer_pop', name: 'Bong bóng' },
      { id: 'stock_timer_pulse', name: 'Nhịp' },
    ],
  };

  const SOUND_NAME_KEYS = {
    silent: 'soundSilent',
    default: 'soundDefault',
    stock_alarm_sunrise: 'soundAlarmSunrise',
    stock_alarm_chime: 'soundAlarmChime',
    stock_alarm_digital: 'soundAlarmDigital',
    stock_oz: 'soundTimerExpired',
    stock_timer_ding: 'soundTimerDing',
    stock_timer_kitchen: 'soundTimerKitchen',
    stock_timer_pop: 'soundTimerPop',
    stock_timer_pulse: 'soundTimerPulse',
  };
  const soundItemLabel = s => {
    if (!s) return '';
    const k = SOUND_NAME_KEYS[s.id];
    return (k && window.ClockI18n) ? ClockI18n.t(k) : s.name;
  };

  const WORLD_CITIES = [
    { name: 'Hà Nội', country: 'Việt Nam', tz: 'Asia/Ho_Chi_Minh' },
    { name: 'TP. Hồ Chí Minh', country: 'Việt Nam', tz: 'Asia/Ho_Chi_Minh' },
    { name: 'Đà Nẵng', country: 'Việt Nam', tz: 'Asia/Ho_Chi_Minh' },
    { name: 'Bangkok', country: 'Thái Lan', tz: 'Asia/Bangkok' },
    { name: 'Singapore', country: 'Singapore', tz: 'Asia/Singapore' },
    { name: 'Kuala Lumpur', country: 'Malaysia', tz: 'Asia/Kuala_Lumpur' },
    { name: 'Jakarta', country: 'Indonesia', tz: 'Asia/Jakarta' },
    { name: 'Manila', country: 'Philippines', tz: 'Asia/Manila' },
    { name: 'Tokyo', country: 'Nhật Bản', tz: 'Asia/Tokyo' },
    { name: 'Osaka', country: 'Nhật Bản', tz: 'Asia/Tokyo' },
    { name: 'Seoul', country: 'Hàn Quốc', tz: 'Asia/Seoul' },
    { name: 'Busan', country: 'Hàn Quốc', tz: 'Asia/Seoul' },
    { name: 'Bắc Kinh', country: 'Trung Quốc', tz: 'Asia/Shanghai' },
    { name: 'Thượng Hải', country: 'Trung Quốc', tz: 'Asia/Shanghai' },
    { name: 'Hồng Kông', country: 'Trung Quốc', tz: 'Asia/Hong_Kong' },
    { name: 'Đài Bắc', country: 'Đài Loan', tz: 'Asia/Taipei' },
    { name: 'New Delhi', country: 'Ấn Độ', tz: 'Asia/Kolkata' },
    { name: 'Mumbai', country: 'Ấn Độ', tz: 'Asia/Kolkata' },
    { name: 'Dubai', country: 'UAE', tz: 'Asia/Dubai' },
    { name: 'Riyadh', country: 'Ả Rập Xê Út', tz: 'Asia/Riyadh' },
    { name: 'Istanbul', country: 'Thổ Nhĩ Kỳ', tz: 'Europe/Istanbul' },
    { name: 'Moskva', country: 'Nga', tz: 'Europe/Moscow' },
    { name: 'London', country: 'Anh', tz: 'Europe/London', aliases: ['Luân Đôn'] },
    { name: 'Dublin', country: 'Ireland', tz: 'Europe/Dublin' },
    { name: 'Paris', country: 'Pháp', tz: 'Europe/Paris' },
    { name: 'Berlin', country: 'Đức', tz: 'Europe/Berlin' },
    { name: 'Amsterdam', country: 'Hà Lan', tz: 'Europe/Amsterdam' },
    { name: 'Brussels', country: 'Bỉ', tz: 'Europe/Brussels' },
    { name: 'Zurich', country: 'Thuỵ Sĩ', tz: 'Europe/Zurich' },
    { name: 'Madrid', country: 'Tây Ban Nha', tz: 'Europe/Madrid' },
    { name: 'Rome', country: 'Ý', tz: 'Europe/Rome' },
    { name: 'Vienna', country: 'Áo', tz: 'Europe/Vienna' },
    { name: 'Warsaw', country: 'Ba Lan', tz: 'Europe/Warsaw' },
    { name: 'Stockholm', country: 'Thuỵ Điển', tz: 'Europe/Stockholm' },
    { name: 'Athens', country: 'Hy Lạp', tz: 'Europe/Athens' },
    { name: 'Cairo', country: 'Ai Cập', tz: 'Africa/Cairo' },
    { name: 'Johannesburg', country: 'Nam Phi', tz: 'Africa/Johannesburg' },
    { name: 'New York', country: 'Hoa Kỳ', tz: 'America/New_York', aliases: ['Nữu Ước'] },
    { name: 'Washington D.C.', country: 'Hoa Kỳ', tz: 'America/New_York' },
    { name: 'Boston', country: 'Hoa Kỳ', tz: 'America/New_York' },
    { name: 'Miami', country: 'Hoa Kỳ', tz: 'America/New_York' },
    { name: 'Chicago', country: 'Hoa Kỳ', tz: 'America/Chicago' },
    { name: 'Denver', country: 'Hoa Kỳ', tz: 'America/Denver' },
    { name: 'Los Angeles', country: 'Hoa Kỳ', tz: 'America/Los_Angeles' },
    { name: 'San Francisco', country: 'Hoa Kỳ', tz: 'America/Los_Angeles' },
    { name: 'Seattle', country: 'Hoa Kỳ', tz: 'America/Los_Angeles' },
    { name: 'Honolulu', country: 'Hoa Kỳ', tz: 'Pacific/Honolulu' },
    { name: 'Toronto', country: 'Canada', tz: 'America/Toronto' },
    { name: 'Vancouver', country: 'Canada', tz: 'America/Vancouver' },
    { name: 'Mexico City', country: 'Mexico', tz: 'America/Mexico_City' },
    { name: 'São Paulo', country: 'Brazil', tz: 'America/Sao_Paulo' },
    { name: 'Buenos Aires', country: 'Argentina', tz: 'America/Argentina/Buenos_Aires' },
    { name: 'Sydney', country: 'Úc', tz: 'Australia/Sydney' },
    { name: 'Melbourne', country: 'Úc', tz: 'Australia/Melbourne' },
    { name: 'Auckland', country: 'New Zealand', tz: 'Pacific/Auckland' },
  ];

  // Toàn bộ múi giờ thế giới (IANA) có sẵn trong trình duyệt/WebView — hoạt động 100% offline
  function normTzId(tz) {
    const t = String(tz || '').trim();
    if (t === 'Asia/Saigon') return 'Asia/Ho_Chi_Minh';
    return t;
  }
  function sameTz(a, b) {
    return !!a && !!b && normTzId(a) === normTzId(b);
  }
  function getAllTimezones() {
    const sysTz = ClockBridge.getSystemTimezone ? ClockBridge.getSystemTimezone() : '';
    const extra = [...WORLD_CITIES.map(c => c.tz), ...(sysTz ? [sysTz] : [])];
    try {
      if (typeof Intl.supportedValuesOf === 'function') {
        const list = Intl.supportedValuesOf('timeZone');
        if (Array.isArray(list) && list.length) {
          return [...new Set([...list, ...extra])].sort();
        }
      }
    } catch {}
    return [...new Set(extra)].sort();
  }
  const ALL_TIMEZONES = getAllTimezones();
  function tzOffsetLabel(tz, now = new Date()) {
    try {
      const part = new Intl.DateTimeFormat('en-US', { timeZone: tz, timeZoneName: 'shortOffset' })
        .formatToParts(now).find(p => p.type === 'timeZoneName');
      return part ? part.value : '';
    } catch { return ''; }
  }
  function tzOffsetMinutes(tz, now = new Date()) {
    try {
      const parts = new Intl.DateTimeFormat('en-US', {
        timeZone: tz,
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hourCycle: 'h23',
      }).formatToParts(now);
      const get = type => Number(parts.find(p => p.type === type)?.value || 0);
      const asUtc = Date.UTC(get('year'), get('month') - 1, get('day'), get('hour'), get('minute'), get('second'));
      const refUtc = Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate(), now.getUTCHours(), now.getUTCMinutes(), now.getUTCSeconds());
      return Math.round((asUtc - refUtc) / 60000);
    } catch {
      return null;
    }
  }
  function formatTzDiff(tz, now = new Date()) {
    const targetMin = tzOffsetMinutes(tz, now);
    if (targetMin == null) return '';
    const localMin = -now.getTimezoneOffset();
    const diffMin = targetMin - localMin;
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    if (diffMin === 0) return tr('sameTime');
    const sign = diffMin > 0 ? '+' : '-';
    const abs = Math.abs(diffMin);
    const h = Math.floor(abs / 60);
    const m = abs % 60;
    return m ? `${sign}${h}:${String(m).padStart(2, '0')}` : `${sign}${h} ${tr('unitHourShort')}`;
  }
  function formatCityTime(tz, now = new Date()) {
    const { h, m } = cityHM(tz, now);
    return ClockBridge.is24Hour() ? `${h}:${pad(m)}` : `${h12of(h)}:${pad(m)}${h >= 12 ? ' ' + pmLab() : ''}`;
  }
  // Giờ thành phố có chữ PM nhỏ khi máy dùng 12 giờ
  function setCityTime(el, tz, now) {
    const { h, m } = cityHM(tz, now);
    setClockText(el, h, m, { padHour: false });
  }

  const readJson = (k, d) => { try { return JSON.parse(localStorage.getItem(k) || 'null') ?? d; } catch { return d; } };
  const writeJson = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} };

  let settings = ClockBridge.getSettings();
  let currentTab = 'alarm';
  let worldClocks = readJson('clock-world-cities', [{ name: 'Washington D.C.', tz: 'America/New_York' }]);
  let customSounds = (ClockBridge.isAndroid && ClockBridge.listCustomAudios()) || readJson('clock-custom-sounds', []);

  // --- IndexedDB storage cho file âm thanh tải lên (tránh giới hạn 5MB của localStorage) ---
  function openAudioDb() {
    return new Promise((resolve, reject) => {
      try {
        const req = indexedDB.open('clock-audio-db', 1);
        req.onupgradeneeded = () => {
          const db = req.result;
          if (!db.objectStoreNames.contains('sounds')) db.createObjectStore('sounds');
        };
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
      } catch (e) { reject(e); }
    });
  }
  async function saveAudioBlob(id, blob) {
    const db = await openAudioDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction('sounds', 'readwrite');
      tx.objectStore('sounds').put(blob, id);
      tx.oncomplete = () => resolve(true);
      tx.onerror = () => reject(tx.error);
    });
  }
  async function getAudioBlob(id) {
    const db = await openAudioDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction('sounds', 'readonly');
      const req = tx.objectStore('sounds').get(id);
      req.onsuccess = () => resolve(req.result || null);
      req.onerror = () => reject(req.error);
    });
  }
  async function deleteAudioBlob(id) {
    try {
      const db = await openAudioDb();
      const tx = db.transaction('sounds', 'readwrite');
      tx.objectStore('sounds').delete(id);
    } catch {}
  }
  let previewAudio = null;
  let previewUrl = null;
  let previewStopTimer = null;
  function stopPreview() {
    if (previewStopTimer) {
      clearTimeout(previewStopTimer);
      previewStopTimer = null;
    }
    if (ClockBridge.isAndroid) ClockBridge.stopAudioPreview();
    if (previewAudio) {
      try { previewAudio.pause(); previewAudio.src = ''; } catch {}
      previewAudio = null;
    }
    if (previewUrl) {
      try { URL.revokeObjectURL(previewUrl); } catch {}
      previewUrl = null;
    }
  }
  async function playSoundById(id, maxMs = 30000) {
    stopPreview();
    if (!id || id === 'silent') return false;
    if (id === 'default') {
      if (ClockBridge.isAndroid) {
        const ok = ClockBridge.previewCustomAudio('default');
        if (ok && maxMs > 0) previewStopTimer = setTimeout(stopPreview, maxMs);
        return ok;
      }
      return false;
    }
    if (/^(custom|stock|mp)_/.test(id)) {
      if (ClockBridge.isAndroid) {
        const ok = ClockBridge.previewCustomAudio(id);
        if (ok && maxMs > 0) previewStopTimer = setTimeout(stopPreview, maxMs);
        return ok;
      }
      try {
        if (id.startsWith('stock_')) {
          previewAudio = new Audio(`android/app/src/main/assets/sounds/${id.slice(6)}.ogg`);
        } else {
          const blob = await getAudioBlob(id);
          if (!blob) return false;
          previewUrl = URL.createObjectURL(blob);
          previewAudio = new Audio(previewUrl);
        }
        previewAudio.volume = Math.max(0.05, Math.min(1, ClockBridge.getAlarmVolume() / Math.max(1, ClockBridge.getAlarmMaxVolume())));
        await previewAudio.play();
        if (maxMs > 0) previewStopTimer = setTimeout(stopPreview, maxMs);
        return true;
      } catch { return false; }
    }
    return false;
  }

  function defaultSoundDisplayName(kind = 'alarm') {
    const def = window.ClockI18n ? ClockI18n.t('soundDefault') : 'Mặc định';
    const raw = ClockBridge.getDefaultSoundTitle(kind);
    if (!raw) return def;
    const short = raw.length > 24 ? raw.slice(0, 23).trimEnd() + '…' : raw;
    return `${def} (${short})`;
  }

  // --- Helpers ---
  const pad = n => String(n).padStart(2, '0');
  // Giờ theo chế độ 12/24 giờ của máy. 12 giờ: buổi chiều (từ 12:00) thêm chữ PM nhỏ.
  const h12of = h => (h % 12) || 12;
  // Nhãn AM/PM theo ngôn ngữ app (vi: SA/CH, en: AM/PM, ...)
  const AMPM = { vi: ['SA', 'CH'], en: ['AM', 'PM'], ja: ['午前', '午後'], 'zh-CN': ['上午', '下午'], 'zh-TW': ['上午', '下午'], ko: ['오전', '오후'] };
  const ampmLab = () => { let l = 'vi'; try { l = window.ClockI18n.getLang(); } catch (e) {} return AMPM[l] || AMPM.en; };
  const pmLab = () => ampmLab()[1];
  const fmtTime = (h, m) => ClockBridge.is24Hour() ? `${pad(h)}:${pad(m)}` : `${h12of(h)}:${pad(m)}${h >= 12 ? ' ' + pmLab() : ''}`;
  // Ghi giờ vào phần tử: 24h thì "hh:mm"; 12h thì "h:mm" + <span.ampm>PM</span> nếu là buổi chiều
  function setClockText(el, h, m, opts) {
    const o = opts || {};
    const is24 = ClockBridge.is24Hour();
    const hh = is24 ? (o.padHour === false ? String(h) : pad(h)) : String(h12of(h));
    el.textContent = `${hh}:${pad(m)}${o.suffix || ''}`;
    if (!is24 && h >= 12) {
      const s = document.createElement('span');
      s.className = 'ampm'; s.textContent = pmLab();
      el.append(s);
    }
  }
  const soundName = (id, kind = 'alarm') => {
    if (!id || id === 'default') return defaultSoundDisplayName(kind);
    if (/^mp_/.test(id)) {
      const local = readJson('clock-mp-names', {})[id];
      if (local) return local;
      const nativeName = ClockBridge.getMpSourceName && ClockBridge.getMpSourceName(id);
      if (nativeName) return nativeName;
      return 'Media Player';
    }
    const c = customSounds.find(x => x.id === id);
    if (c) return c.t || c.name;
    const d = [...DEVICE_SOUNDS, ...STOCK_SOUNDS.alarm, ...STOCK_SOUNDS.timer].find(x => x.id === id);
    return d ? soundItemLabel(d) : defaultSoundDisplayName(kind);
  };
  let toastTimer = null, toastHideTimer = null;
  function toast(msg) {
    const el = $('#toast');
    el.textContent = msg;
    clearTimeout(toastTimer); clearTimeout(toastHideTimer);
    el.classList.remove('show', 'out');
    el.hidden = false;
    void el.offsetWidth;
    el.classList.add('show');
    toastTimer = setTimeout(() => {
      el.classList.remove('show'); el.classList.add('out');
      toastHideTimer = setTimeout(() => { el.hidden = true; el.classList.remove('out'); }, 320);
    }, 2400);
  }

  function makeSwitch(checked, label) {
    const wrap = document.createElement('label');
    wrap.className = 'c-switch';
    const inp = document.createElement('input');
    inp.type = 'checkbox';
    inp.checked = !!checked;
    inp.setAttribute('aria-label', label);
    const track = document.createElement('span');
    track.className = 'c-switch-track';
    track.innerHTML = '<span class="c-switch-thumb"><span class="material-symbols-rounded c-sw-on" aria-hidden="true">check</span><span class="material-symbols-rounded c-sw-off" aria-hidden="true">close</span></span>';
    wrap.append(inp, track);
    Object.defineProperty(wrap, 'selected', {
      get: () => inp.checked,
      set: v => { inp.checked = !!v; },
    });
    return wrap;
  }

  function oneShotLabel(hour, minute) {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    const now = new Date();
    const targetMin = hour * 60 + minute;
    const nowMin = now.getHours() * 60 + now.getMinutes();
    return targetMin > nowMin ? tr('today') : tr('tomorrow');
  }

  function daysLabel(mask) {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    const shortDays = (window.ClockI18n && Array.isArray(ClockI18n.t('daysShort'))) ? ClockI18n.t('daysShort') : DAYS;
    if (mask === 0) return tr('notScheduled');
    if (mask === 127) return tr('everyDay');
    if (mask === 31) return tr('weekdaysMonFri');
    if (mask === 15) return tr('weekdaysMonThu');
    if (mask === 112) return tr('weekdaysFriSun');
    return shortDays.filter((_, i) => (mask >> i) & 1).join(' ');
  }

  function dateKey(d) {
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  }

  function parseDateKey(s) {
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(s || ''));
    if (!m) return null;
    return { y: Number(m[1]), m: Number(m[2]), d: Number(m[3]) };
  }

  function formatDateRange(startDate, endDate) {
    const s = parseDateKey(startDate);
    if (!s) return '';
    const e = parseDateKey(endDate);
    if (!e || endDate === startDate) {
      const curY = new Date().getFullYear();
      return s.y === curY ? `${s.d}/${s.m}` : `${s.d}/${s.m}/${s.y}`;
    }
    if (s.y === e.y) return `${s.d}/${s.m} - ${e.d}/${e.m}`;
    return `${s.d}/${s.m} - ${e.d}/${e.m}/${e.y}`;
  }

  function alarmSubLabel(a) {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    const rangeStr = formatDateRange(a.startDate, a.endDate);
    if (a.days === 0) {
      if (a.enabled && a.snoozeAt > Date.now()) return tr('today');
      if (rangeStr) return rangeStr;
      return a.enabled ? oneShotLabel(a.hour, a.minute) : tr('notScheduled');
    }
    return rangeStr ? `${daysLabel(a.days)} · ${rangeStr}` : daysLabel(a.days);
  }

  function nextAlarmTriggerMs(a, now = Date.now()) {
    if (!a || !a.enabled) return -1;
    const days = a.days || 0;
    const skipUntil = a.skipUntil || 0;
    const startDate = String(a.startDate || '').trim();
    const endDate = String(a.endDate || '').trim();
    for (let off = 0; off < 800; off++) {
      const k = new Date(now);
      k.setDate(k.getDate() + off);
      k.setHours(a.hour, a.minute, 0, 0);
      const dk = dateKey(k);
      if (startDate && dk < startDate) continue;
      if (endDate && dk > endDate) break;
      const t = k.getTime();
      if (t <= now) continue;
      if (skipUntil > 0 && t < skipUntil) continue;
      if (days === 0) return t;
      const bit = (k.getDay() + 6) % 7; // T2=0 .. CN=6
      if ((days & (1 << bit)) === 0) continue;
      return t;
    }
    return -1;
  }

  // Toast "Sẽ báo sau 1 ngày 22 giờ 5 phút" (bỏ phần bằng 0; dưới 1 phút thì ghi "dưới 1 phút")
  function toastAlarmEta(a) {
    const tr = (k, v) => (window.ClockI18n ? ClockI18n.t(k, v) : k);
    const next = nextAlarmTriggerMs(a);
    if (next < 0) return;
    const totalMin = Math.floor((next - Date.now()) / 60000);
    if (totalMin < 1) { toast(tr('etaUnderMin')); return; }
    const d = Math.floor(totalMin / 1440), h = Math.floor((totalMin % 1440) / 60), m = totalMin % 60;
    const parts = [];
    if (d) parts.push(tr('etaDay', { n: d }));
    if (h) parts.push(tr('etaHour', { n: h }));
    if (m) parts.push(tr('etaMin', { n: m }));
    toast(tr('etaPrefix') + parts.join(' '));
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
    const sel = body.querySelector('.radio-row.selected');
    if (sel) requestAnimationFrame(() => sel.scrollIntoView({ block: 'center' }));
  }
  // Đóng có animation: thêm class .closing rồi mới ẩn thật. kind: 'sheet' | 'page' | 'dialog'. Nếu bị mở lại giữa chừng thì huỷ.
  const CLOSE_MS = { sheet: 290, page: 270, dialog: 210 };
  const closingTimers = new WeakMap();
  const reduceMotion = () => window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)').matches;
  function bkRelease(el) {
    if (!el) return;
    el.style.animation = '';
    el.querySelectorAll('.c-dialog, .c-sheet').forEach(x => { x.style.animation = ''; });
  }
  function hideAnimated(el, kind, done) {
    if (!el || el.hidden) { if (done) done(); return; }
    bkRelease(el);
    if (el.classList.contains('closing')) return;
    if (reduceMotion()) { el.hidden = true; if (done) done(); return; }
    el.classList.add('closing');
    const t = setTimeout(() => {
      closingTimers.delete(el);
      el.classList.remove('closing');
      el.hidden = true;
      if (done) done();
    }, CLOSE_MS[kind] || 250);
    closingTimers.set(el, t);
  }
  // Mở lại khi đang đóng (đặt hidden=false kể cả khi phần tử chưa ẩn thật): huỷ đóng để timer không ẩn mất hộp thoại mới
  function cancelClose(el) {
    if (closingTimers.has(el)) { clearTimeout(closingTimers.get(el)); closingTimers.delete(el); }
    el.classList.remove('closing');
  }
  ['#settings-page', '#sound-page', '#city-search-page', '#alarm-sheet', '#timer-sheet', '#time-picker-overlay', '#c-dialog-overlay', '#sound-source-sheet', '#alarm-more-sheet', '#battery-sheet'].forEach(sel => {
    const el = $(sel);
    if (!el) return;
    Object.defineProperty(el, 'hidden', {
      configurable: true,
      get() { return this.hasAttribute('hidden'); },
      set(v) { if (v) { this.setAttribute('hidden', ''); bkRelease(this); } else { cancelClose(this); this.removeAttribute('hidden'); } if (window.__syncBack) window.__syncBack(); },
    });
  });


  function closeCustomDialog() { hideAnimated($('#c-dialog-overlay'), 'dialog'); }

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
      actions: [{ label: window.ClockI18n ? ClockI18n.t('cancel') : 'Huỷ', variant: 'tonal' }],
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
        { label: window.ClockI18n ? ClockI18n.t('cancel') : 'Huỷ', variant: 'tonal' },
        { label: window.ClockI18n ? ClockI18n.t('save') : 'Lưu', variant: 'primary', onClick: () => onSave(input.value.trim()) },
      ],
    });
  }

  // --- Tabs & Header ---
  const TAB_TITLES = {
    alarm: 'Chuông báo',
    world: 'Đồng hồ thế giới',
    timer: 'Hẹn giờ',
    stopwatch: 'Bấm giờ',
  };
  let tapSwitchAt = 0;
  function switchTab(tab) {
    if (editMode) setEditMode(false);
    currentTab = tab;
    // Phản hồi hình ảnh trước (đổi tab + nút đang chọn), phần nặng và rung để sau khung hình đầu để chạm là thấy phản hồi ngay
    const titleKeyMap = { alarm: 'tabAlarm', world: 'tabWorldFull', timer: 'tabTimer', stopwatch: 'tabStopwatch' };
    $('#page-title').textContent = window.ClockI18n ? ClockI18n.t(titleKeyMap[tab] || 'tabAlarm') : TAB_TITLES[tab];
    // Thanh tab chạy hoạt ảnh trước; đổi nội dung (layout nặng) sang khung hình kế tiếp để hoạt ảnh không bị khựng
    $$('.nav-item').forEach(n => n.classList.toggle('active', n.dataset.tab === tab));
    requestAnimationFrame(() => {
      if (currentTab !== tab) return;
      $$('.tab-view').forEach(v => { v.hidden = v.id !== 'view-' + tab; });
      const tv = document.querySelector('.tab-views'); if (tv) tv.scrollTop = 0;
    });
    $('#fab').hidden = (tab === 'stopwatch' || (tab === 'timer' && timers.length === 0));
    if (tab === 'stopwatch') ensureSwLoop(); else stopSwLoop();
    requestAnimationFrame(() => {
      if (currentTab !== tab) return;
      ClockBridge.haptic('tick');
      if (window.__syncBack) window.__syncBack();
      if (tab === 'world') renderWorld();
      if (tab === 'timer') { renderTimers(); ensureWavyLoop(); }
    });
  }
  $$('.nav-item').forEach(n => n.onclick = () => { if (Date.now() - tapSwitchAt < 600) return; switchTab(n.dataset.tab); });

  // Rung khi bắt đầu chọn chữ trong ô nhập liệu (WebView đã tắt rung tự động ở mọi chỗ khác)
  let hadSel = false;
  document.addEventListener('selectionchange', () => {
    const t = document.activeElement;
    const isBox = t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA');
    let has = false;
    try { has = !!isBox && t.selectionStart !== t.selectionEnd; } catch {}
    if (has && !hadSel) ClockBridge.haptic('long');
    hadSel = has;
  });

  // Nhấn giữ thanh điều hướng rồi trượt: viên thuốc chạy theo ngón, bong bóng hiện tên tab, thả tay thì chọn tab đó
  (() => {
    const nav = $('.bottom-nav');
    if (!nav) return;
    const items = $$('.nav-item');
    const pill = document.createElement('div'); pill.className = 'nav-scrub-pill';
    const bubble = document.createElement('div'); bubble.className = 'nav-scrub-bubble';
    nav.append(pill, bubble);
    let timer = null, on = false, sx = 0, sy = 0, idx = -1, pid = null;
    const isVert = () => getComputedStyle(nav).flexDirection === 'column';
    const centers = vert => items.map(n => {
      const r = n.getBoundingClientRect();
      return vert ? (r.top + r.height / 2) : (r.left + r.width / 2);
    });
    const nearest = (pos, vert) => {
      const c = centers(vert);
      let b = 0;
      c.forEach((v, i) => { if (Math.abs(v - pos) < Math.abs(c[b] - pos)) b = i; });
      return b;
    };
    function move(x, y) {
      const vert = isVert();
      const pos = vert ? y : x;
      const c = centers(vert), nr = nav.getBoundingClientRect();
      const cp = Math.max(c[0], Math.min(c[c.length - 1], pos));
      if (vert) {
        pill.style.translate = `${(nr.width - pill.offsetWidth) / 2}px ${cp - nr.top - pill.offsetHeight / 2}px`;
      } else {
        pill.style.translate = `${cp - nr.left - pill.offsetWidth / 2}px ${(nr.height - pill.offsetHeight) / 2}px`;
      }
      const i = nearest(pos, vert);
      if (i !== idx) {
        idx = i;
        items.forEach((n, k) => n.classList.toggle('scrub', k === i));
        bubble.textContent = items[i].querySelector('.nav-label').textContent;
        if (vert) {
          bubble.style.translate = `0 ${c[i] - nr.top - bubble.offsetHeight / 2}px`;
        } else {
          bubble.style.translate = `${c[i] - nr.left - bubble.offsetWidth / 2}px 0`;
        }
        ClockBridge.haptic('tick');
      }
    }
    function enter() {
      on = true;
      nav.classList.add('scrubbing');
      idx = -1;
      pill.style.transition = 'none'; bubble.style.transition = 'none';   // lần đầu đặt thẳng vào chỗ, không trượt từ góc
      move(sx, sy);
      void pill.offsetWidth;
      pill.style.transition = ''; bubble.style.transition = '';
      // Không setPointerCapture: cảm ứng đã tự bắt vào nút lúc chạm, sự kiện nổi bọt lên nav. Gọi capture sang nav sẽ nhả capture cũ, sinh lostpointercapture nổi bọt lên và tắt chế độ ngay.
    }
    function exit(select) {
      clearTimeout(timer);
      if (on) {
        const pick = idx;
        on = false;
        nav.classList.remove('scrubbing');
        items.forEach(n => n.classList.remove('scrub'));
        idx = -1;
        // chặn click do thả tay sinh ra
        const stop = e => { e.stopPropagation(); e.preventDefault(); };
        nav.addEventListener('click', stop, { capture: true, once: true });
        setTimeout(() => nav.removeEventListener('click', stop, true), 400);
        if (select && pick >= 0 && items[pick].dataset.tab !== currentTab) switchTab(items[pick].dataset.tab);
      }
      pid = null;
    }
    nav.addEventListener('pointerdown', e => {
      if (e.pointerType === 'mouse' && e.button !== 0) return;
      pid = e.pointerId; sx = e.clientX; sy = e.clientY;
      clearTimeout(timer);
      timer = setTimeout(() => { ClockBridge.haptic('long'); enter(); }, 320);
    });
    nav.addEventListener('pointermove', e => {
      if (e.pointerId !== pid) return;
      if (on) { move(e.clientX, e.clientY); return; }
      if (Math.hypot(e.clientX - sx, e.clientY - sy) > 8) {   // chạm rồi di chuyển là kích hoạt luôn, không cần giữ
        clearTimeout(timer);
        ClockBridge.haptic('long');
        enter();
        move(e.clientX, e.clientY);
      }
    });
    nav.addEventListener('pointerup', e => {
      if (e.pointerId !== pid) return;
      const wasScrub = on;
      exit(true);
      // Chạm nhanh: chuyển tab ngay lúc nhả tay, không chờ sự kiện click
      if (!wasScrub && e.pointerType !== 'mouse') {
        const it = e.target.closest && e.target.closest('.nav-item');
        if (it && it.dataset.tab !== currentTab) { tapSwitchAt = Date.now(); switchTab(it.dataset.tab); }
      }
    });
    nav.addEventListener('pointercancel', () => exit(false));
    nav.addEventListener('contextmenu', e => e.preventDefault());
  })();
  window.__openTab = tab => { if (TAB_TITLES[tab]) switchTab(tab); };

  $('#web-note').hidden = ClockBridge.isAndroid;

  // Popup menu
  $('#menu-btn').onclick = e => {
    e.stopPropagation();
    $('#popup-menu [data-action="edit"]').hidden = currentTab !== 'alarm' || Alarms.list().length === 0;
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
    if (act === 'edit') setEditMode(true);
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

  // --- Theme (Hệ thống / Sáng / Tối, mặc định Hệ thống) ---
  const THEME_LABELS = { system: 'Hệ thống', light: 'Sáng', dark: 'Tối' };
  const darkMq = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;
  function resolveIsDark(mode) {
    if (mode === 'light') return false;
    if (mode === 'dark') return true;
    return darkMq ? darkMq.matches : true;
  }
  function applyTheme(mode) {
    const m = (mode === 'light' || mode === 'dark') ? mode : 'system';
    const isDark = resolveIsDark(m);
    document.documentElement.dataset.theme = isDark ? 'dark' : 'light';
    const csMeta = $('#color-scheme-meta');
    if (csMeta) csMeta.setAttribute('content', isDark ? 'dark' : 'light');
    if (ClockBridge.setTheme) ClockBridge.setTheme(m);
    const colors = ClockBridge.getDynamicColorsForTheme
      ? ClockBridge.getDynamicColorsForTheme(isDark)
      : (isDark ? ClockBridge.getDynamicColors() : {});
    if (colors && Object.keys(colors).length) {
      window.__applyDynamicColors(colors);
    } else {
      const rootStyle = document.documentElement.style;
      for (const cssVar of Object.values(DYNAMIC_COLOR_MAP)) rootStyle.removeProperty(cssVar);
      const meta = $('#theme-meta');
      if (meta) meta.setAttribute('content', isDark ? '#121216' : '#FBF8FD');
    }
  }
  if (darkMq) {
    const onSchemeChange = () => {
      if (!settings.theme || settings.theme === 'system') applyTheme('system');
    };
    if (typeof darkMq.addEventListener === 'function') darkMq.addEventListener('change', onSchemeChange);
    else if (typeof darkMq.addListener === 'function') darkMq.addListener(onSchemeChange);
  }

  // --- TAB 1: ALARMS ---
  let alarmRenderTimer = null;
  let editMode = false, editAllIds = [];
  const editSel = new Set();
  let suppressAlarmRenderUntil = 0;
  function renderAlarms() {
    const nowMs = Date.now();
    const todayKey = dateKey(new Date(nowMs));
    const alarms = Alarms.list().map(a => {
      const hasRange = !!(String(a.startDate || '').trim() || String(a.endDate || '').trim());
      if (a.enabled && hasRange && !(a.snoozeAt > nowMs) && nextAlarmTriggerMs(a, nowMs) < 0) {
        const disabled = { ...a, enabled: false, startDate: '', endDate: '' };
        Alarms.save(disabled);
        return disabled;
      }
      return a;
    }).sort((a, b) => a.hour - b.hour || a.minute - b.minute);
    const wakeups = alarms.filter(a => a.isWakeup);
    const others = alarms.filter(a => !a.isWakeup);
    $('#wakeup-group').hidden = wakeups.length === 0;
    $('#other-header').hidden = wakeups.length === 0 || others.length === 0;
    $('#alarm-empty').hidden = alarms.length > 0;

    const buildCard = a => {
      const card = document.createElement('div');
      const isFutureRange = !!(a.enabled && a.startDate && String(a.startDate).trim() > todayKey);
      card.className = 'alarm-card' + (a.enabled ? ' on' : '') + (isFutureRange ? ' future-range' : '');
      const openBtn = document.createElement('button');
      openBtn.type = 'button';
      openBtn.className = 'alarm-open';
      if (a.label) {
        const lbl = document.createElement('span');
        lbl.className = 'alarm-label-line';
        lbl.textContent = a.label;
        openBtn.append(lbl);
      } else if (a.startDate || a.endDate) {
        const subTop = document.createElement('span');
        subTop.className = 'alarm-sub';
        subTop.textContent = formatDateRange(a.startDate, a.endDate);
        openBtn.append(subTop);
      }
      const tm = document.createElement('span');
      tm.className = 'alarm-time';
      if (ClockBridge.is24Hour()) {
        tm.classList.add('is-24h');
        const hEl = document.createElement('span'); hEl.className = 'at-h'; hEl.textContent = pad(a.hour);
        const mEl = document.createElement('span'); mEl.className = 'at-m'; mEl.textContent = pad(a.minute);
        tm.append(hEl, mEl);
      } else {
        tm.classList.add('is-12h');
        const hEl = document.createElement('span'); hEl.className = 'at-h'; hEl.textContent = String(h12of(a.hour)).padStart(2, '0');
        const side = document.createElement('span'); side.className = 'at-side';
        const mEl = document.createElement('span'); mEl.className = 'at-m'; mEl.textContent = pad(a.minute);
        const ap = document.createElement('span'); ap.className = 'at-ampm'; ap.textContent = ampmLab()[a.hour >= 12 ? 1 : 0];
        side.append(mEl, ap);
        tm.append(hEl, side);
        // Số phút dãn dọc xuống sát nhãn AM/PM (như Google Clock)
        const stretchM = () => {
          mEl.style.transform = '';
          const room = hEl.offsetHeight - ap.offsetHeight - 6, nat = mEl.offsetHeight;
          if (room > 0 && nat > 0) mEl.style.transform = 'scaleY(' + Math.max(1, Math.min(2, room / nat)).toFixed(3) + ')';
        };
        requestAnimationFrame(() => { stretchM(); if (window.ResizeObserver) new ResizeObserver(stretchM).observe(tm); });
      }
      openBtn.append(tm);
      let lpTimer = 0, lpMoved = false, lpFired = false, lpX = 0, lpY = 0;
      const clearLp = () => { if (lpTimer) { clearTimeout(lpTimer); lpTimer = 0; } };
      card.addEventListener('pointerdown', e => {
        if (e.target.closest('.c-switch, .alarm-skip-btn') || editMode || (e.pointerType === 'mouse' && e.button !== 0)) return;
        lpMoved = false; lpFired = false; lpX = e.clientX; lpY = e.clientY;
        clearLp();
        lpTimer = setTimeout(() => {
          lpTimer = 0;
          if (lpMoved || editMode) return;
          lpFired = true;
          ClockBridge.haptic('long');
          setEditMode(true);
          editSel.add(String(a.id));
          paintEditUi();
        }, 450);
      });
      card.addEventListener('pointermove', e => {
        if (!lpTimer) return;
        if (Math.hypot(e.clientX - lpX, e.clientY - lpY) > 10) { lpMoved = true; clearLp(); }
      });
      card.addEventListener('pointerup', clearLp);
      card.addEventListener('pointercancel', clearLp);
      card.addEventListener('pointerleave', clearLp);
      card.addEventListener('contextmenu', e => e.preventDefault());

      const nowMs = Date.now();
      const snoozed = a.enabled && a.snoozeAt > nowMs;
      const nextMs = nextAlarmTriggerMs(a, nowMs);
      if (snoozed || (a.enabled && nextMs > nowMs && (nextMs - nowMs) <= 4 * 3600_000)) {
        const skipRow = document.createElement('div');
        skipRow.className = 'alarm-skip-row';
        if (snoozed) {
          const d = new Date(a.snoozeAt);
          const chip = document.createElement('span');
          chip.className = 'alarm-snooze-chip';
          chip.innerHTML = '<span class="material-symbols-rounded" aria-hidden="true">snooze</span><span></span>';
          chip.lastElementChild.textContent = window.ClockI18n
            ? ClockI18n.t('snoozedUntil', { time: fmtTime(d.getHours(), d.getMinutes()) })
            : `Hoãn đến ${fmtTime(d.getHours(), d.getMinutes())}`;
          skipRow.append(chip);
        }
        const skipBtn = document.createElement('button');
        skipBtn.type = 'button';
        skipBtn.className = 'alarm-skip-btn';
        skipBtn.innerHTML = '<span class="material-symbols-rounded" aria-hidden="true">alarm_off</span><span></span>';
        skipBtn.lastElementChild.textContent = window.ClockI18n ? ClockI18n.t('skip') : 'Bỏ qua';
        skipBtn.onclick = e => {
          e.stopPropagation();
          ClockBridge.haptic('tick');
          Alarms.skip(a.id, nextMs);
          toast(window.ClockI18n
            ? (snoozed ? ClockI18n.t('toastSnoozeCancelled') : ClockI18n.t('toastAlarmSkipped', { time: fmtTime(a.hour, a.minute) }))
            : (snoozed ? 'Đã huỷ hoãn báo thức' : `Đã bỏ qua báo thức ${fmtTime(a.hour, a.minute)}`));
          renderAlarms();
        };
        skipRow.append(skipBtn);
        openBtn.append(skipRow);
      }

      const foot = document.createElement('div');
      foot.className = 'alarm-card-foot';
      const footLeft = document.createElement('div');
      footLeft.className = 'alarm-foot-left';
      const paintFootLeft = (al) => {
        if (al.days > 0) {
          const strip = document.createElement('span');
          strip.className = 'alarm-days-strip';
          const shortDays = (window.ClockI18n && Array.isArray(ClockI18n.t('daysShort'))) ? ClockI18n.t('daysShort') : DAYS;
          getOrderedDayIndices().forEach(idx => {
            const sp = document.createElement('span');
            const active = !!((al.days >> idx) & 1);
            sp.className = active ? 'on' : '';
            const raw = String(shortDays[idx] || '');
            // Compact weekday letter for the card footer strip
            sp.textContent = raw.length > 2 ? raw.slice(0, 1) : raw.replace(/^T/, '');
            strip.append(sp);
          });
          footLeft.replaceChildren(strip);
        } else {
          const sub = document.createElement('span');
          sub.className = 'alarm-sub-inline';
          sub.textContent = alarmSubLabel(al);
          footLeft.replaceChildren(sub);
        }
      };
      paintFootLeft(a);
      // Chữ ở chân thẻ (hàng thứ / nhãn ngày) tự thu nhỏ vừa chỗ, không đè lên công tắc
      const fitFoot = () => {
        const el = footLeft.firstElementChild; if (!el) return;
        el.style.fontSize = '';
        const avail = footLeft.clientWidth; if (!avail) return;
        const need = el.scrollWidth;
        if (need > avail) {
          const base = parseFloat(getComputedStyle(el).fontSize) || 12;
          el.style.fontSize = Math.max(base * 0.5, base * (avail / need) * 0.97) + 'px';
        }
      };
      if (window.ResizeObserver) new ResizeObserver(fitFoot).observe(footLeft);
      requestAnimationFrame(fitFoot);

      const sw = makeSwitch(a.enabled, window.ClockI18n
        ? ClockI18n.t('toggleAlarmAria', { time: fmtTime(a.hour, a.minute) })
        : `Bật hoặc tắt ${fmtTime(a.hour, a.minute)}`);
      sw.addEventListener('change', () => {
        const on = sw.selected;
        ClockBridge.haptic(on ? 'toggle_on' : 'toggle_off');
        const updated = { ...a, enabled: on };
        // Giữ nguyên node DOM để switch chạy hết animation spring overshoot 500ms
        card.classList.toggle('on', on);
        card.classList.toggle('future-range', on && !!(updated.startDate && String(updated.startDate).trim() > todayKey));
        paintFootLeft(updated);
        suppressAlarmRenderUntil = Date.now() + 550;
        clearTimeout(alarmRenderTimer);
        Alarms.save(updated);
        if (on) toastAlarmEta(updated);
        alarmRenderTimer = setTimeout(() => {
          suppressAlarmRenderUntil = 0;
          renderAlarms();
        }, 520);
      });
      const chk = document.createElement('span');
      chk.className = 'alarm-check';
      chk.innerHTML = '<md-checkbox aria-hidden="true" tabindex="-1"></md-checkbox>';
      chk.firstChild.checked = editMode && editSel.has(String(a.id));
      foot.append(footLeft, sw, chk);
      card.append(openBtn, foot);
      card.classList.toggle('editing', editMode);
      card.classList.toggle('selected', editMode && editSel.has(String(a.id)));
      card.dataset.id = String(a.id);
      // Bấm bất cứ đâu trên thẻ (trừ công tắc và nút Bỏ qua) đều mở sửa / chọn
      card.onclick = e => {
        if (lpFired) { lpFired = false; return; }
        if (e.target.closest('.c-switch, .alarm-skip-btn')) return;
        if (editMode) toggleSel(String(a.id)); else openAlarmSheet(a);
      };
      
      return card;
    };
    editAllIds = alarms.map(a => String(a.id));
    for (const id of [...editSel]) if (!editAllIds.includes(id)) editSel.delete(id);

    $('#wakeup-list').replaceChildren(...wakeups.map(buildCard));
    $('#alarm-list').replaceChildren(...others.map(buildCard));
  }

  // --- Chế độ Sửa (chọn nhiều chuông báo) ---
  function tt(k, fb) { return window.ClockI18n ? ClockI18n.t(k) : fb; }
  function selectedAlarms() { const ids = editSel; return Alarms.list().filter(a => ids.has(String(a.id))); }
  function paintEditUi() {
    const n = editSel.size;
    $('#page-title').textContent = editMode ? (n ? tt('editSelected', 'Đã chọn {n}').replace('{n}', n) : tt('editPick', 'Chọn chuông báo')) : tt('tabAlarm', 'Chuông báo');
    $$('#view-alarm .alarm-card').forEach(c => {
      c.classList.toggle('editing', editMode);
      c.classList.toggle('selected', editMode && editSel.has(c.dataset.id));
      { const mc = c.querySelector('.alarm-check md-checkbox'); if (mc) mc.checked = editMode && editSel.has(c.dataset.id); }
    });
    $$('#alarm-edit-bar button').forEach(b => { b.disabled = n === 0; });
    const all = $('#edit-all-btn');
    if (all) all.querySelector('span').textContent = (editAllIds.length && n === editAllIds.length) ? 'deselect' : 'select_all';
  }
  let editBarTimer = 0;
  function setEditMode(on) {
    on = !!on;
    if (on === editMode) return;
    editMode = on;
    editSel.clear();
    const bar = $('#alarm-edit-bar');
    clearTimeout(editBarTimer);
    if (editMode) {
      document.body.classList.add('alarm-editing');   // thanh 4 nút + FAB trượt xuống
      bar.classList.remove('leaving');
      bar.hidden = false;                              // thanh Sửa nở từ giữa ra hai bên
    } else {
      bar.classList.add('leaving');                    // thu hẹp về giữa rồi mới trượt thanh tab lên lại
      editBarTimer = setTimeout(() => {
        bar.hidden = true; bar.classList.remove('leaving');
        document.body.classList.remove('alarm-editing');
      }, 420);
    }
    $('#edit-all-btn').hidden = !editMode;
    $('#edit-done-btn').hidden = !editMode;
    $('#menu-btn').hidden = editMode;
    renderAlarms();
    paintEditUi();
    if (window.__syncBack) setTimeout(window.__syncBack, 0);
  }
  function toggleSel(id) {
    ClockBridge.haptic('tick');
    if (editSel.has(id)) editSel.delete(id); else editSel.add(id);
    paintEditUi();
  }
  $('#edit-done-btn').onclick = () => setEditMode(false);
  $('#edit-all-btn').onclick = () => {
    ClockBridge.haptic('tick');
    if (editSel.size === editAllIds.length) editSel.clear(); else editAllIds.forEach(id => editSel.add(id));
    paintEditUi();
  };
  function needSel() { if (!editSel.size) { toast(tt('editNeedSel', 'Chọn ít nhất 1 chuông báo')); return false; } return true; }
  function bulkSave(fn) {
    selectedAlarms().forEach(a => { const u = fn({ ...a }); if (u) Alarms.save(u); });
    renderAlarms(); paintEditUi();
  }
  // Giữ cho dải ngày và thứ trong tuần luôn khớp nhau (cùng quy tắc với bottom sheet)
  function normalizeDays(a) {
    const st = dayStateOf(a.startDate, a.endDate);
    if (st.mode === 'single') a.days = 0;
    else if (st.mode === 'range') { a.days = (a.days & st.allowed) || (st.allowed === 127 ? 0 : st.allowed); }
    return a;
  }
  $('#edit-del').onclick = () => {
    if (!needSel()) return;
    const n = editSel.size;
    const body = document.createElement('p');
    body.textContent = tt('editDelConfirm', 'Xoá {n} chuông báo đã chọn?').replace('{n}', n);
    openCustomDialog({ title: tt('del', 'Xoá'), bodyEl: body, actions: [
      { label: tt('cancel', 'Huỷ'), variant: 'tonal' },
      { label: tt('del', 'Xoá'), variant: 'danger', onClick: () => {
        selectedAlarms().forEach(a => Alarms.remove(a.id));
        editSel.clear();
        renderAlarms(); paintEditUi();
        if (!Alarms.list().length) setEditMode(false);
      } },
    ] });
  };
  function openEditWeekdaysDialog(rangeStart, rangeEnd) {
    const hasRange = !!(rangeStart && rangeEnd);
    const rangeSt = hasRange ? dayStateOf(rangeStart, rangeEnd) : { mode: 'free', allowed: 127 };
    let mask = (hasRange && rangeSt.allowed !== 127) ? rangeSt.allowed : 0;
    const row = document.createElement('div');
    row.className = 'days-row';
    const shortDays = (window.ClockI18n && Array.isArray(ClockI18n.t('daysShort'))) ? ClockI18n.t('daysShort') : DAYS;
    getOrderedDayIndices().forEach(i => {
      const ok = !hasRange || ((rangeSt.allowed >> i) & 1);
      const b = document.createElement('button');
      b.type = 'button';
      b.textContent = shortDays[i];
      b.disabled = !ok;
      b.classList.toggle('dim', !ok);
      b.setAttribute('aria-pressed', String(ok && !!((mask >> i) & 1)));
      if (ok) {
        b.onclick = () => {
          ClockBridge.haptic('tick');
          mask ^= (1 << i);
          b.setAttribute('aria-pressed', String(!!((mask >> i) & 1)));
        };
      }
      row.append(b);
    });
    openCustomDialog({ title: tt('editWeekdays', 'Ngày báo trong tuần'), bodyEl: row, actions: [
      { label: tt('cancel', 'Huỷ'), variant: 'tonal' },
      { label: tt('done', 'Xong'), variant: 'primary', onClick: () => {
        if (hasRange) {
          const finalMask = mask & rangeSt.allowed;
          if (rangeSt.mode === 'range' && finalMask === 0) {
            ClockBridge.haptic('tick');
            toast(tt('toastRangeNeedDay', 'Vui lòng chọn ít nhất một ngày báo trong tuần'));
            return true;
          }
          bulkSave(a => { a.startDate = rangeStart; a.endDate = rangeEnd; a.days = finalMask; return a; });
        } else {
          bulkSave(a => {
            const st = dayStateOf(a.startDate, a.endDate);
            if (st.mode === 'single') return null; // ngày đơn: không dùng thứ trong tuần
            a.days = mask & st.allowed;
            return a;
          });
        }
      } },
    ] });
  }
  $('#edit-days').onclick = () => {
    if (!needSel()) return;
    openEditWeekdaysDialog('', '');
  };
  $('#edit-dates').onclick = () => {
    if (!needSel()) return;
    openDateRangeDialog({ start: '', end: '', onApply: (st, en) => {
      if (st && en && en !== st) {
        openEditWeekdaysDialog(st, en);
        return true;
      }
      bulkSave(a => { a.startDate = st; a.endDate = en; return normalizeDays(a); });
    } });
  };
  $('#edit-more').onclick = () => { if (!needSel()) return; $('#more-vibrate-sw').checked = selectedAlarms().every(a => a.vibrate); $('#alarm-more-sheet').hidden = false; };
  $('#alarm-more-sheet').onclick = e => { if (e.target === $('#alarm-more-sheet')) hideAnimated($('#alarm-more-sheet'), 'sheet'); };
  $('#more-sound').onclick = () => {
    hideAnimated($('#alarm-more-sheet'), 'sheet');
    const first = selectedAlarms()[0];
    sheetShuffle = !!(first && first.shuffle);
    openSoundPicker(tt('soundAlarmPicker', 'Âm thanh chuông'), (first && first.sound) || 'default', id => {
      const sh = !!sheetShuffle;
      bulkSave(a => { a.sound = id; a.shuffle = sh; return a; });
    }, false, true);
  };
  $('#more-vibrate').onclick = e => {
    if (e.target.closest('.c-switch')) return;
    $('#more-vibrate-sw').click();
  };
  $('#more-vibrate-sw').onchange = e => {
    const on = e.target.checked;
    ClockBridge.haptic(on ? 'toggle_on' : 'toggle_off');
    bulkSave(a => { a.vibrate = on; return a; });
  };

  let editingAlarm = null;
  let sheetHour = 6;
  let sheetMinute = 0;
  let sheetMask = 0;
  let sheetStartDate = '';
  let sheetEndDate = '';
  let sheetLabel = '';
  let sheetSound = 'default';
  let sheetShuffle = false;
  let returnToAlarmSheet = false;

  function getOrderedDayIndices() {
    if (settings.weekStart === 0) return [6, 0, 1, 2, 3, 4, 5]; // CN đầu tuần
    if (settings.weekStart === 6) return [5, 6, 0, 1, 2, 3, 4]; // T7 đầu tuần
    return [0, 1, 2, 3, 4, 5, 6]; // T2 đầu tuần
  }

  function renderSheetDays() {
    const shortDays = (window.ClockI18n && Array.isArray(ClockI18n.t('daysShort'))) ? ClockI18n.t('daysShort') : DAYS;
    const container = $('#sheet-days');
    container.replaceChildren(...getOrderedDayIndices().map(i => {
      const b = document.createElement('button');
      b.type = 'button';
      b.dataset.dayIdx = String(i);
      b.textContent = shortDays[i];
      b.onclick = () => {
        ClockBridge.haptic('tick');
        sheetMask ^= 1 << i;
        paintSheetDays();
      };
      return b;
    }));
    paintSheetDays();
  }

  // Trạng thái chọn thứ theo dải ngày: không dải → tự do; 1 ngày → khoá hết (báo đúng ngày đó); dưới 7 ngày → chỉ cho thứ có trong dải
  function sheetDayState() { return dayStateOf(sheetStartDate, sheetEndDate); }
  function dayStateOf(startDate, endDate) {
    const s = parseDateKey(startDate);
    if (!s) return { mode: 'free', allowed: 127 };
    const e = parseDateKey(endDate);
    const d0 = new Date(s.y, s.m - 1, s.d);
    if (!e || endDate === startDate) return { mode: 'single', allowed: 0 };
    const d1 = new Date(e.y, e.m - 1, e.d);
    const n = Math.round((d1 - d0) / 86400000) + 1;
    if (n >= 7) return { mode: 'range', allowed: 127 };
    let allowed = 0;
    for (let k = 0; k < n; k++) {
      const d = new Date(d0); d.setDate(d.getDate() + k);
      allowed |= 1 << ((d.getDay() + 6) % 7);
    }
    return { mode: 'range', allowed };
  }
  function effectiveSheetMask() {
    const st = sheetDayState();
    return st.mode === 'single' ? 0 : (sheetMask & st.allowed);
  }

  function paintSheetDays() {
    const st = sheetDayState();
    const eff = effectiveSheetMask();
    [...$('#sheet-days').children].forEach(b => {
      const i = Number(b.dataset.dayIdx);
      const ok = st.mode !== 'single' && ((st.allowed >> i) & 1);
      b.disabled = !ok;
      b.classList.toggle('dim', !ok);
      b.setAttribute('aria-pressed', !!((eff >> i) & 1));
    });
    $('#sheet-days').classList.toggle('dim', st.mode === 'single');
    const rangeStr = formatDateRange(sheetStartDate, sheetEndDate);
    const dateBtn = $('#sheet-date-btn');
    const dateVal = $('#sheet-date-val');
    if (dateVal) dateVal.textContent = rangeStr || (window.ClockI18n ? ClockI18n.t('dateHint') : 'Hẹn báo thức');
    if (dateBtn) dateBtn.classList.toggle('has-range', !!rangeStr);
    if (eff === 0) {
      $('#sheet-status-text').textContent = rangeStr || oneShotLabel(sheetHour, sheetMinute);
    } else {
      $('#sheet-status-text').textContent = daysLabel(eff);
    }
  }

  function openDateRangeDialog(opts) {
    const today = new Date();
    const todayKey = dateKey(today);
    const initS = opts ? (opts.start || '') : sheetStartDate;
    const initE = opts ? (opts.end || '') : sheetEndDate;
    let pickStart = initS && initS >= todayKey ? initS : '';
    let pickEnd = initE && initE >= todayKey ? initE : '';
    if (pickStart && pickEnd && pickEnd < pickStart) {
      const tmp = pickStart; pickStart = pickEnd; pickEnd = tmp;
    }
    const initParts = parseDateKey(pickStart);
    let viewY = initParts ? initParts.y : today.getFullYear();
    let viewM = initParts ? initParts.m - 1 : today.getMonth();

    const wrap = document.createElement('div');
    wrap.className = 'drp-wrap';
    const summary = document.createElement('div');
    summary.className = 'drp-summary';
    const head = document.createElement('div');
    head.className = 'drp-head';
    const prevBtn = document.createElement('button');
    prevBtn.type = 'button';
    prevBtn.className = 'icon-btn small';
    prevBtn.setAttribute('aria-label', window.ClockI18n ? ClockI18n.t('prevMonth') : 'Tháng trước');
    prevBtn.innerHTML = '<span class="material-symbols-rounded">chevron_left</span>';
    const monthLbl = document.createElement('span');
    monthLbl.className = 'drp-month-label';
    const nextBtn = document.createElement('button');
    nextBtn.type = 'button';
    nextBtn.className = 'icon-btn small';
    nextBtn.setAttribute('aria-label', window.ClockI18n ? ClockI18n.t('nextMonth') : 'Tháng sau');
    nextBtn.innerHTML = '<span class="material-symbols-rounded">chevron_right</span>';
    head.append(prevBtn, monthLbl, nextBtn);

    const weekdays = document.createElement('div');
    weekdays.className = 'drp-weekdays';
    const orderedIdx = getOrderedDayIndices();
    const shortDays = (window.ClockI18n && Array.isArray(ClockI18n.t('daysShort'))) ? ClockI18n.t('daysShort') : DAYS;
    orderedIdx.forEach(i => {
      const s = document.createElement('span');
      s.textContent = shortDays[i];
      weekdays.append(s);
    });
    const grid = document.createElement('div');
    grid.className = 'drp-grid';
    wrap.append(summary, head, weekdays, grid);

    function renderCal() {
      const minY = today.getFullYear(), minM = today.getMonth();
      prevBtn.disabled = (viewY < minY || (viewY === minY && viewM <= minM));
      prevBtn.style.opacity = prevBtn.disabled ? '0.35' : '';
      try {
        const loc = window.ClockI18n ? ClockI18n.t('locale') : 'vi-VN';
        monthLbl.textContent = new Intl.DateTimeFormat(loc, { month: 'long', year: 'numeric' }).format(new Date(viewY, viewM, 1));
      } catch {
        monthLbl.textContent = `Tháng ${viewM + 1}, ${viewY}`;
      }

      if (!pickStart) {
        summary.textContent = window.ClockI18n ? ClockI18n.t('pickStartDate') : 'Chọn ngày bắt đầu';
        summary.classList.remove('ready');
      } else if (!pickEnd) {
        summary.textContent = `${formatDateRange(pickStart, '')} · ${window.ClockI18n ? ClockI18n.t('pickEndDate') : 'Chọn ngày kết thúc'}`;
        summary.classList.add('ready');
      } else {
        summary.textContent = formatDateRange(pickStart, pickEnd);
        summary.classList.add('ready');
      }

      const firstDay = new Date(viewY, viewM, 1);
      const firstBit = (firstDay.getDay() + 6) % 7; // T2=0 .. CN=6
      const leadEmpty = orderedIdx.indexOf(firstBit);
      const daysInMonth = new Date(viewY, viewM + 1, 0).getDate();

      grid.replaceChildren();
      for (let i = 0; i < Math.max(0, leadEmpty); i++) {
        const sp = document.createElement('span');
        sp.className = 'drp-empty';
        grid.append(sp);
      }
      for (let d = 1; d <= daysInMonth; d++) {
        const dk = `${viewY}-${pad(viewM + 1)}-${pad(d)}`;
        const isPast = dk < todayKey;
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'drp-cell';
        if (isPast) {
          btn.disabled = true;
          btn.classList.add('past');
        }
        if (dk === todayKey) btn.classList.add('today');
        const isStart = pickStart && dk === pickStart;
        const isEnd = pickEnd && dk === pickEnd;
        const hasBoth = !!(pickStart && pickEnd && pickStart !== pickEnd);
        if (isStart) {
          btn.classList.add('range-start');
          if (hasBoth) btn.classList.add('has-end');
        }
        if (isEnd) {
          btn.classList.add('range-end');
          if (hasBoth) btn.classList.add('has-start');
        }
        if (hasBoth && dk > pickStart && dk < pickEnd) btn.classList.add('in-range');

        const inner = document.createElement('span');
        inner.textContent = String(d);
        btn.append(inner);

        if (!isPast) {
          btn.onclick = () => {
            ClockBridge.haptic('tick');
            if (!pickStart || pickEnd) {
              pickStart = dk;
              pickEnd = '';
            } else if (dk < pickStart) {
              pickEnd = pickStart;
              pickStart = dk;
            } else {
              pickEnd = dk;
            }
            renderCal();
          };
        }
        grid.append(btn);
      }
    }

    prevBtn.onclick = () => {
      ClockBridge.haptic('tick');
      viewM--;
      if (viewM < 0) { viewM = 11; viewY--; }
      renderCal();
    };
    nextBtn.onclick = () => {
      ClockBridge.haptic('tick');
      viewM++;
      if (viewM > 11) { viewM = 0; viewY++; }
      renderCal();
    };

    renderCal();
    openCustomDialog({
      title: window.ClockI18n ? ClockI18n.t('dateHint') : 'Hẹn báo thức',
      bodyEl: wrap,
      actions: [
        {
          label: window.ClockI18n ? ClockI18n.t('del') : 'Xoá',
          variant: 'danger',
          onClick: () => {
            if (opts) { opts.onApply('', ''); return; }
            sheetStartDate = '';
            sheetEndDate = '';
            paintSheetDays();
          },
        },
        { label: window.ClockI18n ? ClockI18n.t('cancel') : 'Huỷ', variant: 'tonal' },
        {
          label: window.ClockI18n ? ClockI18n.t('done') : 'Xong',
          variant: 'primary',
          onClick: () => {
            if (opts) { return opts.onApply(pickStart, pickStart ? (pickEnd || pickStart) : ''); }
            sheetStartDate = pickStart;
            sheetEndDate = pickEnd || pickStart;
            if (!sheetStartDate) sheetEndDate = '';
            paintSheetDays();
          },
        },
      ],
    });
  }

  // --- Custom MD3 Expressive Time Picker (24h Clock Dial + Keyboard Mode) ---
  let tpHour = 6;
  let tpMinute = 0;
  let tpUnit = 'hour'; // 'hour' | 'minute'
  let tpKeyboard = false;
  let tpDragActive = false;

  function buildTimePickerDial() {
    const dial = $('#tp-dial');
    if (!dial) return;
    dial.querySelectorAll('.tp-dial-num').forEach(el => el.remove());
    const cx = 128, cy = 128;
    const isHour = tpUnit === 'hour';
    const is24 = ClockBridge.is24Hour();
    const items = isHour
      ? [
          ...Array.from({ length: 12 }, (_, i) => ({ val: i === 0 ? 12 : i, label: is24 ? pad(i === 0 ? 12 : i) : String(i === 0 ? 12 : i), idx: i, r: 96, inner: false })),
          ...(is24 ? Array.from({ length: 12 }, (_, i) => ({ val: i === 0 ? 0 : i + 12, label: pad(i === 0 ? 0 : i + 12), idx: i, r: 62, inner: true })) : []),
        ]
      : Array.from({ length: 12 }, (_, i) => ({ val: i * 5, label: pad(i * 5), idx: i, r: 96, inner: false }));

    items.forEach(it => {
      const ang = (it.idx * 30 - 90) * (Math.PI / 180);
      const span = document.createElement('span');
      span.className = 'tp-dial-num' + (it.inner ? ' inner' : '');
      span.dataset.val = String(it.val);
      span.textContent = it.label;
      span.style.left = (cx + it.r * Math.cos(ang)).toFixed(1) + 'px';
      span.style.top = (cy + it.r * Math.sin(ang)).toFixed(1) + 'px';
      dial.append(span);
    });
  }

  function paintTimePicker(rebuildDial = false) {
    if (rebuildDial) buildTimePickerDial();
    const is24 = ClockBridge.is24Hour();
    const hShow = is24 ? pad(tpHour) : String(h12of(tpHour));
    $('#tp-hour-box').textContent = hShow;
    $('#tp-min-box').textContent = pad(tpMinute);
    $('#tp-ampm').hidden = is24;
    $('#tp-am').textContent = ampmLab()[0]; $('#tp-pm').textContent = ampmLab()[1];
    $('#tp-am').classList.toggle('on', tpHour < 12);
    $('#tp-pm').classList.toggle('on', tpHour >= 12);
    $('#tp-hour-in').value = is24 ? pad(tpHour) : hShow;
    $('#tp-min-in').value = pad(tpMinute);
    $('#tp-hour-box').classList.toggle('active', tpUnit === 'hour');
    $('#tp-min-box').classList.toggle('active', tpUnit === 'minute');

    $('#tp-hour-box').hidden = tpKeyboard;
    $('#tp-min-box').hidden = tpKeyboard;
    $('#tp-hour-in').hidden = !tpKeyboard;
    $('#tp-min-in').hidden = !tpKeyboard;
    $('#tp-dial').hidden = tpKeyboard;
    $('#tp-title').textContent = tpKeyboard ? (window.ClockI18n ? ClockI18n.t('tpEnter') : 'Nhập thời gian') : (window.ClockI18n ? ClockI18n.t('pickTime') : 'Chọn giờ');
    $('#tp-mode-btn').hidden = tpKeyboard;
    const modeIcon = $('#tp-mode-btn .material-symbols-rounded');
    if (modeIcon) modeIcon.textContent = tpKeyboard ? 'schedule' : 'keyboard';
    $('#tp-mode-btn').setAttribute('aria-label', tpKeyboard ? 'Chuyển sang mặt đồng hồ' : 'Nhập bàn phím');

    if (tpKeyboard) return;
    const cx = 128, cy = 128;
    const isHour = tpUnit === 'hour';
    const val = isHour ? (is24 ? tpHour : h12of(tpHour)) : tpMinute;
    const isInner = is24 && isHour && (val === 0 || val >= 13);
    const radius = isInner ? 62 : 96;
    const deg = isHour ? ((val % 12) * 30) : (val * 6);
    const rad = (deg - 90) * (Math.PI / 180);

    const hand = $('#tp-dial-hand');
    hand.style.height = radius + 'px';
    hand.style.transform = `translateX(-50%) rotate(${deg - 180}deg)`;

    const sel = $('#tp-dial-selector');
    sel.style.left = (cx + radius * Math.cos(rad)).toFixed(1) + 'px';
    sel.style.top = (cy + radius * Math.sin(rad)).toFixed(1) + 'px';

    $('#tp-dial').querySelectorAll('.tp-dial-num').forEach(el => {
      el.classList.toggle('selected', Number(el.dataset.val) === val);
    });
  }

  function setTimePickerUnit(unit) {
    if (tpUnit === unit) return;
    tpUnit = unit;
    paintTimePicker(true);
  }

  function handleDialPointer(clientX, clientY, isFinal = false) {
    const dial = $('#tp-dial');
    const rect = dial.getBoundingClientRect();
    const dx = clientX - (rect.left + rect.width / 2);
    const dy = clientY - (rect.top + rect.height / 2);
    const dist = Math.hypot(dx, dy);
    let deg = Math.atan2(dy, dx) * (180 / Math.PI) + 90;
    if (deg < 0) deg += 360;

    if (tpUnit === 'hour') {
      const idx = Math.round(deg / 30) % 12;
      const is24 = ClockBridge.is24Hour();
      const isInner = is24 && dist < rect.width * 0.31; // < ~79px trên 256px
      const nextH = is24
        ? (isInner ? (idx === 0 ? 0 : idx + 12) : (idx === 0 ? 12 : idx))
        : (idx % 12) + (tpHour >= 12 ? 12 : 0);
      if (nextH !== tpHour) {
        tpHour = nextH;
        ClockBridge.haptic('tick');
        paintTimePicker(false);
      }
      if (isFinal) {
        tpUnit = 'minute';
        paintTimePicker(true);
      }
    } else {
      const nextM = Math.round(deg / 6) % 60;
      if (nextM !== tpMinute) {
        tpMinute = nextM;
        ClockBridge.haptic('tick');
        paintTimePicker(false);
      }
    }
  }

  const tpDialEl = $('#tp-dial');
  if (tpDialEl) {
    tpDialEl.addEventListener('pointerdown', e => {
      e.preventDefault();
      tpDragActive = true;
      tpDialEl.classList.add('dragging');
      try { tpDialEl.setPointerCapture(e.pointerId); } catch {}
      handleDialPointer(e.clientX, e.clientY, false);
    });
    tpDialEl.addEventListener('pointermove', e => {
      if (!tpDragActive) return;
      handleDialPointer(e.clientX, e.clientY, false);
    });
    const endDial = e => {
      if (!tpDragActive) return;
      tpDragActive = false;
      tpDialEl.classList.remove('dragging');
      handleDialPointer(e.clientX, e.clientY, true);
    };
    tpDialEl.addEventListener('pointerup', endDial);
    // Hệ thống huỷ cảm ứng (vd. nhấn giữ lâu): chỉ dừng kéo, không tự nhảy sang phút
    tpDialEl.addEventListener('pointercancel', () => { tpDragActive = false; tpDialEl.classList.remove('dragging'); });
    ['contextmenu', 'selectstart', 'dragstart'].forEach(ev => tpDialEl.addEventListener(ev, e => e.preventDefault()));
  }

  $('#tp-hour-box').onclick = () => { ClockBridge.haptic('tick'); setTimePickerUnit('hour'); };
  $('#tp-min-box').onclick = () => { ClockBridge.haptic('tick'); setTimePickerUnit('minute'); };

  // Giờ nhập tay: 24h thì 0–23; 12h thì 1–12 kết hợp AM/PM đang chọn
  function hourFromInput(raw) {
    const n = parseInt(raw, 10) || 0;
    if (ClockBridge.is24Hour()) return Math.max(0, Math.min(23, n));
    return (Math.max(1, Math.min(12, n || 12)) % 12) + (tpHour >= 12 ? 12 : 0);
  }
  const tpSetPm = pm => {
    ClockBridge.haptic('tick');
    tpHour = (tpHour % 12) + (pm ? 12 : 0);
    paintTimePicker(false);
  };
  $('#tp-am').onclick = () => tpSetPm(false);
  $('#tp-pm').onclick = () => tpSetPm(true);
  function syncKeyboardInputsToState() {
    const rawH = ($('#tp-hour-in').value || '').replace(/\D/g, '');
    const rawM = ($('#tp-min-in').value || '').replace(/\D/g, '');
    if (rawH !== '') tpHour = hourFromInput(rawH);
    if (rawM !== '') tpMinute = Math.max(0, Math.min(59, parseInt(rawM, 10) || 0));
  }
  $('#tp-hour-in').oninput = e => {
    const digits = e.target.value.replace(/\D/g, '').slice(0, 2);
    e.target.value = digits;
    if (digits !== '') tpHour = hourFromInput(digits);
    if (digits.length === 2) {
      e.target.value = ClockBridge.is24Hour() ? pad(tpHour) : String(h12of(tpHour));
      $('#tp-min-in').focus();
      $('#tp-min-in').select();
    }
  };
  $('#tp-min-in').oninput = e => {
    const digits = e.target.value.replace(/\D/g, '').slice(0, 2);
    e.target.value = digits;
    if (digits !== '') tpMinute = Math.max(0, Math.min(59, parseInt(digits, 10) || 0));
    if (digits.length === 2) e.target.value = pad(tpMinute);
  };
  $('#tp-mode-btn').onclick = () => {
    ClockBridge.haptic('tick');
    if (tpKeyboard) syncKeyboardInputsToState();
    tpKeyboard = !tpKeyboard;
    paintTimePicker(!tpKeyboard);
    if (tpKeyboard) {
      setTimeout(() => {
        const target = tpUnit === 'minute' ? $('#tp-min-in') : $('#tp-hour-in');
        target.focus();
        target.select();
      }, 40);
    }
  };

  function openCustomTimePicker(startKeyboard = false) {
    tpHour = sheetHour;
    tpMinute = sheetMinute;
    tpUnit = 'hour';
    tpKeyboard = !!startKeyboard;
    paintTimePicker(!tpKeyboard);
    $('#time-picker-overlay').hidden = false;
    if (tpKeyboard) {
      setTimeout(() => {
        const target = $('#tp-hour-in');
        if (target) { target.focus(); target.select(); }
      }, 60);
    }
  }
  function closeCustomTimePicker() {
    tpDragActive = false;
    $('#tp-dial').classList.remove('dragging');
    hideAnimated($('#time-picker-overlay'), 'dialog');
  }
  $('#time-picker-overlay').onclick = e => { if (e.target === $('#time-picker-overlay')) closeCustomTimePicker(); };
  $('#tp-cancel').onclick = closeCustomTimePicker;
  $('#tp-ok').onclick = () => {
    if (tpKeyboard) syncKeyboardInputsToState();
    sheetHour = tpHour;
    sheetMinute = tpMinute;
    paintBsTimePicker(false);
    ClockBridge.haptic('tick');
    closeCustomTimePicker();
  };

  // --- Inline Collapsible Time Picker inside Alarm Editor Bottom Sheet ---
  let bsUnit = 'hour'; // 'hour' | 'minute'
  let bsKeyboard = false;
  let bsDialOpen = false;
  let bsDragActive = false;

  function buildBsDial() {
    const dial = $('#bs-tp-dial');
    if (!dial) return;
    dial.querySelectorAll('.tp-dial-num').forEach(el => el.remove());
    const cx = 120, cy = 120;
    const isHour = bsUnit === 'hour';
    const is24 = ClockBridge.is24Hour();
    const items = isHour
      ? [
          ...Array.from({ length: 12 }, (_, i) => ({ val: i === 0 ? 12 : i, label: is24 ? pad(i === 0 ? 12 : i) : String(i === 0 ? 12 : i), idx: i, r: 90, inner: false })),
          ...(is24 ? Array.from({ length: 12 }, (_, i) => ({ val: i === 0 ? 0 : i + 12, label: pad(i === 0 ? 0 : i + 12), idx: i, r: 58, inner: true })) : []),
        ]
      : Array.from({ length: 12 }, (_, i) => ({ val: i * 5, label: pad(i * 5), idx: i, r: 90, inner: false }));
    items.forEach(it => {
      const ang = (it.idx * 30 - 90) * (Math.PI / 180);
      const span = document.createElement('span');
      span.className = 'tp-dial-num' + (it.inner ? ' inner' : '');
      span.dataset.val = String(it.val);
      span.textContent = it.label;
      span.style.left = (cx + it.r * Math.cos(ang)).toFixed(1) + 'px';
      span.style.top = (cy + it.r * Math.sin(ang)).toFixed(1) + 'px';
      dial.append(span);
    });
  }

  function paintBsTimePicker(rebuildDial = false) {
    const hBtn = $('#bs-tp-hour'), mBtn = $('#bs-tp-min');
    const hIn = $('#bs-tp-hour-in'), mIn = $('#bs-tp-min-in');
    if (!hBtn || !mBtn) return;
    if (rebuildDial) buildBsDial();
    const is24 = ClockBridge.is24Hour();
    const hShow = is24 ? pad(sheetHour) : String(h12of(sheetHour)).padStart(2, '0');
    hBtn.textContent = hShow;
    mBtn.textContent = pad(sheetMinute);
    $('#bs-tp-ampm').hidden = is24;
    $('#bs-tp-am').textContent = ampmLab()[0];
    $('#bs-tp-pm').textContent = ampmLab()[1];
    $('#bs-tp-am').classList.toggle('on', sheetHour < 12);
    $('#bs-tp-pm').classList.toggle('on', sheetHour >= 12);
    hIn.value = hShow;
    mIn.value = pad(sheetMinute);
    hBtn.classList.toggle('active', bsUnit === 'hour');
    mBtn.classList.toggle('active', bsUnit === 'minute');
    hBtn.hidden = bsKeyboard;
    mBtn.hidden = bsKeyboard;
    hIn.hidden = !bsKeyboard;
    mIn.hidden = !bsKeyboard;
    const dialWrap = $('#bs-tp-dial-wrap');
    if (dialWrap) dialWrap.hidden = !bsDialOpen;
    const dial = $('#bs-tp-dial');
    if (dial) dial.hidden = bsKeyboard;
    const modeIcon = $('#bs-tp-mode-btn .material-symbols-rounded');
    if (modeIcon) modeIcon.textContent = bsKeyboard ? 'schedule' : 'keyboard';
    paintSheetDays();
    if (!bsDialOpen || bsKeyboard || !dial) return;
    const cx = 120, cy = 120;
    const isHour = bsUnit === 'hour';
    const val = isHour ? (is24 ? sheetHour : h12of(sheetHour)) : sheetMinute;
    const isInner = is24 && isHour && (val === 0 || val >= 13);
    const radius = isInner ? 58 : 90;
    const deg = isHour ? ((val % 12) * 30) : (val * 6);
    const rad = (deg - 90) * (Math.PI / 180);
    const hand = $('#bs-tp-dial-hand');
    hand.style.height = radius + 'px';
    hand.style.transform = `translateX(-50%) rotate(${deg - 180}deg)`;
    const sel = $('#bs-tp-dial-selector');
    sel.style.left = (cx + radius * Math.cos(rad)).toFixed(1) + 'px';
    sel.style.top = (cy + radius * Math.sin(rad)).toFixed(1) + 'px';
    dial.querySelectorAll('.tp-dial-num').forEach(el => {
      el.classList.toggle('selected', Number(el.dataset.val) === val);
    });
  }

  function handleBsDialPointer(clientX, clientY, isFinal = false) {
    const dial = $('#bs-tp-dial');
    const rect = dial.getBoundingClientRect();
    const dx = clientX - (rect.left + rect.width / 2);
    const dy = clientY - (rect.top + rect.height / 2);
    const dist = Math.hypot(dx, dy);
    let deg = Math.atan2(dy, dx) * (180 / Math.PI) + 90;
    if (deg < 0) deg += 360;
    if (bsUnit === 'hour') {
      const idx = Math.round(deg / 30) % 12;
      const is24 = ClockBridge.is24Hour();
      const isInner = is24 && dist < rect.width * 0.31;
      const nextH = is24
        ? (isInner ? (idx === 0 ? 0 : idx + 12) : (idx === 0 ? 12 : idx))
        : (idx % 12) + (sheetHour >= 12 ? 12 : 0);
      if (nextH !== sheetHour) {
        sheetHour = nextH;
        ClockBridge.haptic('tick');
        paintBsTimePicker(false);
      }
      if (isFinal) {
        bsUnit = 'minute';
        paintBsTimePicker(true);
      }
    } else {
      const nextM = Math.round(deg / 6) % 60;
      if (nextM !== sheetMinute) {
        sheetMinute = nextM;
        ClockBridge.haptic('tick');
        paintBsTimePicker(false);
      }
    }
  }

  const bsDialEl = $('#bs-tp-dial');
  if (bsDialEl) {
    bsDialEl.addEventListener('pointerdown', e => {
      e.preventDefault();
      bsDragActive = true;
      bsDialEl.classList.add('dragging');
      try { bsDialEl.setPointerCapture(e.pointerId); } catch {}
      handleBsDialPointer(e.clientX, e.clientY, false);
    });
    bsDialEl.addEventListener('pointermove', e => {
      if (!bsDragActive) return;
      handleBsDialPointer(e.clientX, e.clientY, false);
    });
    const endBsDial = e => {
      if (!bsDragActive) return;
      bsDragActive = false;
      bsDialEl.classList.remove('dragging');
      handleBsDialPointer(e.clientX, e.clientY, true);
    };
    bsDialEl.addEventListener('pointerup', endBsDial);
    bsDialEl.addEventListener('pointercancel', () => { bsDragActive = false; bsDialEl.classList.remove('dragging'); });
    ['contextmenu', 'selectstart', 'dragstart'].forEach(ev => bsDialEl.addEventListener(ev, e => e.preventDefault()));
  }

  function bsHourFromInput(raw) {
    const n = parseInt(raw, 10) || 0;
    if (ClockBridge.is24Hour()) return Math.max(0, Math.min(23, n));
    return (Math.max(1, Math.min(12, n || 12)) % 12) + (sheetHour >= 12 ? 12 : 0);
  }
  function syncBsKeyboardInputs() {
    const rawH = ($('#bs-tp-hour-in').value || '').replace(/\D/g, '');
    const rawM = ($('#bs-tp-min-in').value || '').replace(/\D/g, '');
    if (rawH !== '') sheetHour = bsHourFromInput(rawH);
    if (rawM !== '') sheetMinute = Math.max(0, Math.min(59, parseInt(rawM, 10) || 0));
  }
  $('#bs-tp-hour').onclick = () => {
    ClockBridge.haptic('tick');
    bsDialOpen = true;
    bsUnit = 'hour';
    bsKeyboard = false;
    paintBsTimePicker(true);
  };
  $('#bs-tp-min').onclick = () => {
    ClockBridge.haptic('tick');
    bsDialOpen = true;
    bsUnit = 'minute';
    bsKeyboard = false;
    paintBsTimePicker(true);
  };
  $('#bs-tp-am').onclick = () => { ClockBridge.haptic('tick'); sheetHour = sheetHour % 12; paintBsTimePicker(false); };
  $('#bs-tp-pm').onclick = () => { ClockBridge.haptic('tick'); sheetHour = (sheetHour % 12) + 12; paintBsTimePicker(false); };
  $('#bs-tp-hour-in').oninput = e => {
    const digits = e.target.value.replace(/\D/g, '').slice(0, 2);
    e.target.value = digits;
    if (digits !== '') sheetHour = bsHourFromInput(digits);
    if (digits.length === 2) {
      e.target.value = ClockBridge.is24Hour() ? pad(sheetHour) : String(h12of(sheetHour)).padStart(2, '0');
      $('#bs-tp-min-in').focus();
      $('#bs-tp-min-in').select();
    }
    paintSheetDays();
  };
  $('#bs-tp-min-in').oninput = e => {
    const digits = e.target.value.replace(/\D/g, '').slice(0, 2);
    e.target.value = digits;
    if (digits !== '') sheetMinute = Math.max(0, Math.min(59, parseInt(digits, 10) || 0));
    if (digits.length === 2) e.target.value = pad(sheetMinute);
    paintSheetDays();
  };
  $('#bs-tp-mode-btn').onclick = () => {
    ClockBridge.haptic('tick');
    openCustomTimePicker(true);
  };

  function syncBsVibrateBtn(on) {
    $('#sheet-vibrate').checked = !!on;
    const vb = $('#sheet-vibrate-btn');
    if (vb) {
      vb.classList.toggle('on', !!on);
      vb.setAttribute('aria-pressed', String(!!on));
    }
  }
  $('#sheet-vibrate-btn').onclick = () => {
    const next = !$('#sheet-vibrate').checked;
    ClockBridge.haptic(next ? 'toggle_on' : 'toggle_off');
    syncBsVibrateBtn(next);
  };
  $('#sheet-label-input').oninput = e => { sheetLabel = e.target.value; };

  function openAlarmSheet(a) {
    editingAlarm = a;
    const dflt = new Date(Date.now() + 3600_000);
    sheetHour = a ? a.hour : dflt.getHours();
    sheetMinute = a ? a.minute : dflt.getMinutes();
    sheetMask = a ? a.days : 0;
    sheetStartDate = a?.startDate || '';
    sheetEndDate = a?.endDate || '';
    sheetLabel = a?.label || '';
    sheetSound = a?.sound || 'default';
    sheetShuffle = !!a?.shuffle;
    bsUnit = 'hour';
    bsKeyboard = false;
    bsDialOpen = true;
    $('#sheet-label-input').value = sheetLabel;
    $('#sheet-sound-val').textContent = soundName(sheetSound);
    syncBsVibrateBtn(a?.vibrate ?? true);
    $('#sheet-del').hidden = !a;
    renderSheetDays();
    paintBsTimePicker(true);
    $('#alarm-sheet').hidden = false;
  }
  function closeAlarmSheet() {
    bsDragActive = false;
    const d = $('#bs-tp-dial'); if (d) d.classList.remove('dragging');
    hideAnimated($('#alarm-sheet'), 'sheet');
  }
  $('#alarm-sheet').onclick = e => { if (e.target === $('#alarm-sheet')) closeAlarmSheet(); };
  $('#sheet-date-btn').onclick = () => {
    ClockBridge.haptic('tick');
    openDateRangeDialog();
  };
  $('#sheet-sound-row').onclick = () => {
    // Ẩn bottom sheet khi mở màn hình chọn âm thanh, chọn xong hoặc back sẽ tự hiện lại
    returnToAlarmSheet = true;
    $('#alarm-sheet').hidden = true;
    openSoundPicker(window.ClockI18n ? ClockI18n.t('soundAlarmPicker') : 'Âm thanh chuông', sheetSound, id => {
      sheetSound = id;
      $('#sheet-sound-val').textContent = soundName(id);
    }, true);
  };
  $('#sheet-cancel').onclick = closeAlarmSheet;
  $('#sheet-del').onclick = () => {
    if (!editingAlarm) return;
    Alarms.remove(editingAlarm.id);
    closeAlarmSheet();
    renderAlarms();
  };
  $('#sheet-save').onclick = () => {
    if (bsKeyboard) syncBsKeyboardInputs();
    const dayState = sheetDayState();
    const saveMask = effectiveSheetMask();
    if (dayState.mode === 'range' && saveMask === 0) {
      ClockBridge.haptic('tick');
      toast(window.ClockI18n ? ClockI18n.t('toastRangeNeedDay') : 'Vui lòng chọn ít nhất một ngày báo trong tuần');
      return;
    }
    const toSave = {
      id: editingAlarm?.id ?? 0,
      hour: sheetHour,
      minute: sheetMinute,
      days: saveMask,
      startDate: sheetStartDate || '',
      endDate: sheetEndDate || '',
      label: ($('#sheet-label-input').value || '').trim(),
      sound: sheetSound,
      shuffle: !!sheetShuffle,
      vibrate: $('#sheet-vibrate').checked,
      isWakeup: !!editingAlarm?.isWakeup,
      enabled: true,
    };
    Alarms.save(toSave);
    toastAlarmEta(toSave);
    closeAlarmSheet();
    renderAlarms();
  };

  // --- FAB Handler ---
  $('#fab').onclick = () => {
    if (currentTab === 'alarm') openAlarmSheet(null);
    else if (currentTab === 'world') openCitySearchPage();
    else if (currentTab === 'timer') openTimerSheet();
  };

  // --- TAB 2: WORLD CLOCK ---
  function renderWorldClockTime() {
    const now = new Date();
    const sec = settings.showSeconds ? `:${pad(now.getSeconds())}` : '';
    const isAnalog = settings.clockStyle === 'analog';
    $('#world-digital').hidden = isAnalog;
    $('#world-analog').hidden = !isAnalog;
    if (!isAnalog) {
      setClockText($('#world-digital'), now.getHours(), now.getMinutes(), { suffix: sec });
    } else {
      const h = now.getHours() % 12, m = now.getMinutes(), s = now.getSeconds();
      const hA = (h + m / 60) * 30, mA = (m + s / 60) * 6, sA = s * 6;
      $('#world-analog').innerHTML = `<svg viewBox="0 0 200 200">
        <circle cx="100" cy="100" r="92" fill="var(--md-sys-color-surface-card)" stroke="var(--md-sys-color-outline-variant)" stroke-width="2"/>
        <line x1="100" y1="100" x2="100" y2="50" stroke="var(--md-sys-color-on-surface)" stroke-width="7" stroke-linecap="round" transform="rotate(${hA} 100 100)"/>
        <line x1="100" y1="100" x2="100" y2="30" stroke="var(--md-sys-color-primary)" stroke-width="5" stroke-linecap="round" transform="rotate(${mA} 100 100)"/>
        ${settings.showSeconds ? `<line x1="100" y1="108" x2="100" y2="24" stroke="var(--md-sys-color-stop)" stroke-width="2.5" stroke-linecap="round" transform="rotate(${sA} 100 100)"/>` : ''}
        ${worldCityHandsSvg(now)}
        <circle cx="100" cy="100" r="5" fill="var(--md-sys-color-primary)"/>
      </svg>`;
    }
    try {
      const loc = window.ClockI18n ? ClockI18n.t('locale') : 'vi-VN';
      $('#world-date').textContent = new Intl.DateTimeFormat(loc, { weekday: 'short', day: 'numeric', month: 'short' }).format(now);
    } catch {
      const weekdays = ['CN', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7'];
      $('#world-date').textContent = `${weekdays[now.getDay()]}, ${now.getDate()} thg ${now.getMonth() + 1}`;
    }
    const nowMs = now.getTime();
    const upcoming = Alarms.list()
      .filter(a => a.enabled)
      .map(a => {
        const snooze = a.snoozeAt > nowMs ? a.snoozeAt : -1;
        const sched = nextAlarmTriggerMs(a, nowMs);
        return snooze > 0 && (sched < 0 || snooze < sched) ? snooze : sched;
      })
      .filter(ms => ms > nowMs)
      .sort((a, b) => a - b);
    $('#world-next-alarm').hidden = upcoming.length === 0;
    if (upcoming.length) {
      const nd = new Date(upcoming[0]);
      $('#world-next-alarm-text').textContent = fmtTime(nd.getHours(), nd.getMinutes());
    }
  }

  // Kim giờ của từng thành phố đã thêm (tối đa 3), đầu kim có nhãn tên dạng viên thuốc xoay theo hướng kim
  function cityHM(tz, now) {
    const cache = cityHM.cache || (cityHM.cache = new Map());
    let f = cache.get(tz);
    if (!f) { f = new Intl.DateTimeFormat('en-GB', { timeZone: tz, hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }); cache.set(tz, f); }
    const parts = f.formatToParts(now);
    return { h: Number(parts.find(p => p.type === 'hour').value) % 24, m: Number(parts.find(p => p.type === 'minute').value) };
  }
  function escSvg(t) { return String(t).replace(/[&<>"]/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[ch])); }
  function worldCityHandsSvg(now) {
    const colors = ['var(--md-sys-color-tertiary, #b36a8a)', 'var(--md-sys-color-secondary, #7a6fa8)', 'var(--md-sys-color-outline, #888)'];
    return worldClocks.slice(0, 3).map((c, i) => {
      let hm;
      try { hm = cityHM(c.tz, now); } catch { return ''; }
      const ang = ((hm.h % 12) + hm.m / 60) * 30;
      const name = String(c.name || '');
      const label = name.length > 11 ? name.slice(0, 10) + '…' : name;
      const w = Math.max(18, label.length * 4.1 + 10), L = 42 + w / 2; // đầu nhãn tối đa ≈ 97 < 100 để không bị cắt khỏi khung
      const flip = ang > 180 && ang < 360; // nửa trái mặt đồng hồ: lật chữ để không bị ngược
      const col = colors[i % colors.length];
      return `<g transform="rotate(${ang.toFixed(2)} 100 100)">
        <line x1="100" y1="100" x2="100" y2="${(100 - L).toFixed(1)}" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
        <g transform="translate(100 ${(100 - L).toFixed(1)}) rotate(${flip ? 90 : -90})">
          <rect x="${(-w / 2).toFixed(1)}" y="-6.5" width="${w.toFixed(1)}" height="13" rx="6.5" fill="${col}"/>
          <text x="0" y="2.4" text-anchor="middle" font-size="6.6" font-weight="600" fill="var(--md-sys-color-surface, #fff)" style="font-family:'Google Sans Flex',var(--app-font);font-stretch:85%;font-variation-settings:'ROND' 100">${escSvg(label)}</text>
        </g></g>`;
    }).join('');
  }

  function dayNightIconEl(tz, now) {
    let h = 12;
    try { h = cityHM(tz, now).h; } catch {}
    const isDay = h >= 6 && h < 18;
    const el = document.createElement('span');
    el.className = 'world-daynight ' + (isDay ? 'day' : 'night');
    el.setAttribute('aria-hidden', 'true');
    el.innerHTML = isDay
      ? '<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><circle cx="12" cy="12" r="4.5"/><path d="M12 2v3M12 19v3M4.93 4.93l2.12 2.12M16.95 16.95l2.12 2.12M2 12h3M19 12h3M4.93 19.07l2.12-2.12M16.95 7.05l2.12-2.12" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>'
      : '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>';
    return el;
  }

  function renderWorld() {
    renderWorldClockTime();
    const now = new Date();
    const cards = [];
    if (settings.autoHomeClock && settings.homeTimezone) {
      try {
        const homeTz = settings.homeTimezone;
        const cityMeta = WORLD_CITIES.find(x => x.tz === homeTz);
        const homePrefix = window.ClockI18n ? ClockI18n.t('homePrefix') : 'Nhà';
        const homeTzTag = window.ClockI18n ? ClockI18n.t('homeTzTag') : 'Múi giờ nhà';
        const homeName = cityMeta ? `${homePrefix} · ${cityMeta.name}` : `${homePrefix} · ${homeTz}`;
        const diffText = formatTzDiff(homeTz, now);
        const diffLabel = diffText ? `${diffText} · ${homeTzTag}` : homeTzTag;

        const homeCard = document.createElement('div');
        homeCard.className = 'world-card';
        homeCard.style.cursor = 'pointer';
        homeCard.onclick = () => openTimezonePickerPage();
        const lead = dayNightIconEl(homeTz, now);
        const left = document.createElement('div');
        left.className = 'world-city';
        left.innerHTML = `<strong></strong><span></span>`;
        left.firstElementChild.textContent = homeName;
        left.lastElementChild.textContent = diffLabel;
        const t = document.createElement('span');
        t.className = 'world-card-time';
        setCityTime(t, homeTz, now);
        homeCard.append(lead, left, t);
        cards.push(homeCard);
      } catch {}
    }
    worldClocks.forEach((c, idx) => {
      const card = document.createElement('div');
      card.className = 'world-card';
      const diffLabel = formatTzDiff(c.tz, now);

      const lead = dayNightIconEl(c.tz, now);
      const left = document.createElement('div');
      left.className = 'world-city';
      left.innerHTML = `<strong></strong><span></span>`;
      left.firstElementChild.textContent = c.name;
      left.lastElementChild.textContent = diffLabel;

      const right = document.createElement('div');
      right.style.cssText = 'display:flex;align-items:center;gap:6px;flex:none';
      const t = document.createElement('span');
      t.className = 'world-card-time';
      setCityTime(t, c.tz, now);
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
      card.append(lead, left, right);
      cards.push(card);
    });
    $('#world-list').replaceChildren(...cards);
  }

  let searchPageMode = 'city'; // 'city' | 'home-tz'
  let citySearchDebounce = null;
  let citySearchReqId = 0;

  function normSearch(s) {
    return String(s || '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/đ/gi, 'd')
      .toLowerCase()
      .trim();
  }

  // Trạng thái chờ API: hiện loading indicator (giống màn hình chờ), ẩn kết quả
  function setCitySearchLoading(on) {
    const emptyEl = $('#city-search-empty');
    const resultsEl = $('#city-search-results');
    if (!emptyEl) return;
    let ld = emptyEl.querySelector('.city-loader');
    if (on) {
      if (!ld) {
        ld = document.createElement('m3e-loader');
        ld.className = 'city-loader';
        emptyEl.prepend(ld);
      }
      ld.hidden = false;
      emptyEl.classList.add('loading');
      $('#city-search-empty-text').textContent = '';
      emptyEl.hidden = false;
      resultsEl.hidden = true;
      resultsEl.replaceChildren();
    } else {
      emptyEl.classList.remove('loading');
      if (ld) ld.hidden = true;
    }
  }

  function renderCityResultsList(matches, isHomeTz = false) {
    setCitySearchLoading(false);
    const emptyEl = $('#city-search-empty');
    const emptyText = $('#city-search-empty-text');
    const resultsEl = $('#city-search-results');
    if (!matches.length) {
      emptyText.textContent = window.ClockI18n
        ? ClockI18n.t(isHomeTz ? 'tzEmptyNone' : 'cityEmptyNone')
        : (isHomeTz ? 'Không tìm thấy múi giờ phù hợp' : 'Không tìm thấy thành phố phù hợp');
      emptyEl.querySelector('.material-symbols-rounded').textContent = 'search_off';
      emptyEl.hidden = false;
      resultsEl.hidden = true;
      resultsEl.replaceChildren();
      return;
    }
    const now = new Date();
    resultsEl.replaceChildren(...matches.map(c => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'city-result-row';
      let timeStr = '';
      try {
        timeStr = formatCityTime(c.tz, now);
      } catch {}
      const meta = document.createElement('div');
      meta.className = 'city-result-meta';
      const title = document.createElement('strong');
      title.textContent = isHomeTz ? c.tz.replace(/_/g, ' ') : c.name;
      const sub = document.createElement('span');
      if (isHomeTz) {
        const off = tzOffsetLabel(c.tz, now);
        sub.textContent = [off, sameTz(c.tz, settings.homeTimezone) ? (window.ClockI18n ? ClockI18n.t('tzSelected') : 'Đang chọn') : ''].filter(Boolean).join(' · ');
      } else {
        const off = tzOffsetLabel(c.tz, now);
        const diffLabel = formatTzDiff(c.tz, now);
        sub.textContent = [c.country, c.admin1, off, diffLabel].filter(Boolean).join(' · ');
      }
      meta.append(title, sub);
      const lead = document.createElement('span');
      lead.className = 'city-result-lead material-symbols-rounded';
      lead.setAttribute('aria-hidden', 'true');
      lead.textContent = isHomeTz ? 'public' : 'location_city';
      const tm = document.createElement('span');
      tm.className = 'city-result-time';
      tm.textContent = timeStr;
      btn.append(lead, meta, tm);
      btn.onclick = () => {
        ClockBridge.haptic('tick');
        if (isHomeTz) {
          updateSetting({ homeTimezone: c.tz });
          toast(window.ClockI18n ? ClockI18n.t('toastHomeTzSet', { tz: c.tz }) : `Đã đặt múi giờ nhà: ${c.tz}`);
          closeCitySearchPage();
        } else {
          // Lưu tên thành phố + múi giờ vào localStorage để offline vẫn dùng được
          if (!worldClocks.some(x => x.name === c.name && x.tz === c.tz)) {
            worldClocks.push({ name: c.name, country: c.country || '', tz: c.tz });
            writeJson('clock-world-cities', worldClocks);
            const tzLbl = tzOffsetLabel(c.tz, now) || c.tz;
            toast(window.ClockI18n ? ClockI18n.t('toastCityAdded', { name: c.name, tz: tzLbl }) : `Đã thêm ${c.name} (${tzLbl})`);
          } else {
            toast(window.ClockI18n ? ClockI18n.t('toastCityExists', { name: c.name }) : `${c.name} đã có trong danh sách`);
          }
          closeCitySearchPage();
          renderWorld();
        }
      };
      return btn;
    }));
    emptyEl.hidden = true;
    resultsEl.hidden = false;
  }

  function localCityMatches(q) {
    return WORLD_CITIES.filter(c =>
      normSearch(c.name).includes(q) ||
      normSearch(c.country || '').includes(q) ||
      normSearch(c.tz.replace(/_/g, ' ')).includes(q) ||
      (Array.isArray(c.aliases) && c.aliases.some(a => normSearch(a).includes(q)))
    );
  }

  async function searchCitiesOnline(query, reqId) {
    // Không có mạng: dùng danh sách nội bộ ngay, khỏi chờ
    if (navigator.onLine === false) {
      if (reqId !== citySearchReqId || searchPageMode !== 'city') return;
      renderCityResultsList(localCityMatches(normSearch(query)), false);
      return;
    }
    const ctrl = new AbortController();
    const to = setTimeout(() => ctrl.abort(), 7000);
    try {
      const apiLang = window.ClockI18n ? ClockI18n.getLang() : 'vi';
      const url = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(query)}&count=20&language=${encodeURIComponent(apiLang)}&format=json`;
      const res = await fetch(url, { signal: ctrl.signal });
      clearTimeout(to);
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const data = await res.json();
      if (reqId !== citySearchReqId || searchPageMode !== 'city') return;
      const qNorm = normSearch(query);
      const items = (data.results || [])
        .filter(r => r && r.name && r.timezone)
        .sort((a, b) => {
          const aExact = normSearch(a.name) === qNorm ? 1 : 0;
          const bExact = normSearch(b.name) === qNorm ? 1 : 0;
          if (aExact !== bExact) return bExact - aExact;
          return (b.population || 0) - (a.population || 0);
        })
        .map(r => ({
          name: r.name,
          country: r.country || r.country_code || '',
          admin1: r.admin1 || '',
          tz: r.timezone,
        }));
      // API trả về rồi thì chỉ dùng kết quả của API (không có thì báo không tìm thấy)
      renderCityResultsList(items, false);
    } catch {
      clearTimeout(to);
      if (reqId !== citySearchReqId || searchPageMode !== 'city') return;
      // Fallback offline dùng danh sách nội bộ
      renderCityResultsList(localCityMatches(normSearch(query)), false);
    }
  }

  function renderCitySearch(query = '') {
    const clearBtn = $('#city-search-clear');
    const emptyEl = $('#city-search-empty');
    const emptyText = $('#city-search-empty-text');
    const resultsEl = $('#city-search-results');
    if (clearBtn) clearBtn.hidden = !query.length;
    const q = normSearch(query);

    if (searchPageMode === 'home-tz') {
      const tq = q.replace(/_/g, ' ').replace(/\s+/g, ' ').trim();
      const filtered = tq ? ALL_TIMEZONES.filter(tz => {
        const name = normSearch(tz.replace(/_/g, ' '));
        const off = normSearch(tzOffsetLabel(tz));
        return name.includes(tq) || off.includes(tq) ||
          ((tq.includes('ho chi minh') || tq.includes('saigon')) && (name.includes('ho chi minh') || name.includes('saigon')));
      }) : [...ALL_TIMEZONES].sort((a, b) => {
        const sa = sameTz(a, settings.homeTimezone) ? 0 : 1;
        const sb = sameTz(b, settings.homeTimezone) ? 0 : 1;
        return sa !== sb ? sa - sb : a.localeCompare(b);
      });
      renderCityResultsList(filtered.map(tz => ({ tz })), true);
      return;
    }

    if (!q) {
      citySearchReqId++;
      clearTimeout(citySearchDebounce);
      setCitySearchLoading(false);
      emptyText.textContent = window.ClockI18n ? ClockI18n.t('searchCity') : 'Tìm kiếm thành phố';
      emptyEl.querySelector('.material-symbols-rounded').textContent = 'search';
      emptyEl.hidden = false;
      resultsEl.hidden = true;
      resultsEl.replaceChildren();
      return;
    }

    // Chờ Open-Meteo Geocoding API (tên + múi giờ IANA chuẩn) với loading indicator; chỉ khi mất mạng/quá hạn mới dùng danh sách nội bộ
    setCitySearchLoading(true);
    const reqId = ++citySearchReqId;
    clearTimeout(citySearchDebounce);
    citySearchDebounce = setTimeout(() => searchCitiesOnline(query.trim(), reqId), 280);
  }

  function openCitySearchPage() {
    searchPageMode = 'city';
    const page = $('#city-search-page');
    const input = $('#city-search-input');
    input.placeholder = window.ClockI18n ? ClockI18n.t('searchCity') : 'Tìm kiếm thành phố';
    input.value = '';
    renderCitySearch('');
    page.hidden = false;
    setTimeout(() => input.focus(), 80);
  }
  function openTimezonePickerPage() {
    searchPageMode = 'home-tz';
    const page = $('#city-search-page');
    const input = $('#city-search-input');
    input.placeholder = window.ClockI18n
      ? ClockI18n.t('searchTimezone', { n: ALL_TIMEZONES.length })
      : `Tìm trong ${ALL_TIMEZONES.length} múi giờ thế giới`;
    input.value = '';
    renderCitySearch('');
    page.hidden = false;
    setTimeout(() => input.focus(), 80);
  }
  function closeCitySearchPage() {
    citySearchReqId++;
    clearTimeout(citySearchDebounce);
    hideAnimated($('#city-search-page'), 'page');
    $('#city-search-input').blur();
  }
  $('#city-search-back').onclick = closeCitySearchPage;
  $('#city-search-input').oninput = e => renderCitySearch(e.target.value);
  $('#city-search-clear').onclick = () => {
    $('#city-search-input').value = '';
    renderCitySearch('');
    $('#city-search-input').focus();
  };

  // --- TAB 3: TIMER ---
  const TIMERS_STORAGE_KEY = 'clock-timers';
  const STOPWATCH_STORAGE_KEY = 'clock-stopwatch';
  function normalizeTimers(saved) {
    if (!Array.isArray(saved)) return [];
    const now = Date.now();
    return saved
      .filter(t => t && typeof t === 'object' && Number(t.origMs) > 0)
      .map((t, idx) => {
        const origMs = Number(t.origMs);
        const totalMs = Math.max(origMs, Number(t.totalMs) || origMs);
        const endAt = Number(t.endAt) || 0;
        let remMs = Number.isFinite(Number(t.remMs)) ? Number(t.remMs) : origMs;
        const defTimerLbl = window.ClockI18n ? ClockI18n.t('tabTimer') : 'Bộ hẹn giờ';
        if (t.expired && endAt > 0) {
          return { id: Number(t.id) || (idx + 1), label: String(t.label || defTimerLbl), origMs, totalMs, remMs: endAt - now, running: false, expired: true, endAt };
        }
        if (t.running && endAt > 0) {
          remMs = endAt - now;
          if (remMs <= 0) {
            return { id: Number(t.id) || (idx + 1), label: String(t.label || defTimerLbl), origMs, totalMs, remMs, running: false, expired: true, endAt };
          }
          return { id: Number(t.id) || (idx + 1), label: String(t.label || defTimerLbl), origMs, totalMs, remMs, running: true, expired: false, endAt };
        }
        return { id: Number(t.id) || (idx + 1), label: String(t.label || defTimerLbl), origMs, totalMs, remMs: Math.max(0, remMs), running: false, expired: false, endAt: 0 };
      });
  }
  // Ghi dữ liệu / gọi cầu nối native sau khi khung hình đã vẽ xong và gộp nhiều lần gọi thành một, để bấm không bị khựng
  const deferred = new Map();
  const afterPaint = (key, fn) => {
    if (deferred.has(key)) { deferred.set(key, fn); return; }
    deferred.set(key, fn);
    requestAnimationFrame(() => setTimeout(() => { const f = deferred.get(key); deferred.delete(key); try { f(); } catch (e) {} }, 0));
  };
  const flushDeferred = () => { const all = [...deferred.values()]; deferred.clear(); all.forEach(f => { try { f(); } catch (e) {} }); };
  document.addEventListener('visibilitychange', () => { if (document.hidden) flushDeferred(); });
  window.addEventListener('pagehide', flushDeferred);
  function saveTimers() {
    afterPaint('saveTimers', () => {
      writeJson(TIMERS_STORAGE_KEY, timers);
      if (ClockBridge.saveTimersState) ClockBridge.saveTimersState(timers);
    });
  }
  function loadTimers() {
    return normalizeTimers(readJson(TIMERS_STORAGE_KEY, []));
  }
  let timerDigits = '';
  let timers = loadTimers();
  let timerNextId = timers.reduce((m, t) => Math.max(m, (Number(t.id) || 0) + 1), 1);
  let timerBeepLoop = null;

  function stopWebTimerBeepLoop() {
    if (timerBeepLoop) {
      clearInterval(timerBeepLoop);
      timerBeepLoop = null;
    }
  }
  function stopExpiredTimerAlertIfNone() {
    if (!timers.some(x => x.expired)) {
      stopWebTimerBeepLoop();
      stopPreview();
      if (ClockBridge.stopTimerAlert) ClockBridge.stopTimerAlert();
    }
  }
  function startWebTimerBeepLoop() {
    if (ClockBridge.isAndroid) return;
    if (timerBeepLoop) return;
    timerBeepLoop = setInterval(() => {
      if (!timers.some(x => x.expired)) {
        stopWebTimerBeepLoop();
        return;
      }
      beepTimerDone(true);
    }, 1500);
  }

  function isTimerActiveForLive(t) {
    if (!t || t.expired) return false;
    if (t.running) return true;
    // Tạm dừng nhưng đã chạy được 1 lúc (khác mức ban đầu origMs) thì vẫn giữ Live Update
    return t.remMs > 0 && t.remMs !== t.origMs;
  }

  function syncTimerLiveNotif() { afterPaint('syncTimerNotif', syncTimerLiveNotifNow); }
  function syncTimerLiveNotifNow() {
    const active = timers
      .filter(isTimerActiveForLive)
      .sort((a, b) => (Number(b.running) - Number(a.running)) || ((a.endAt || 0) - (b.endAt || 0)));
    if (active.length === 0) {
      ClockBridge.cancelTimerNotification();
      return;
    }
    ClockBridge.syncTimerNotifications(active.map(t => ({
      id: t.id,
      running: !!t.running,
      endAt: t.endAt || 0,
      label: t.label,
      remMs: Math.max(0, Math.round(t.remMs)),
    })));
  }

  // Thao tác dùng chung cho thẻ trong app và nút trên thông báo Live Update
  function timerToggle(t) {
    t.running = !t.running;
    if (t.running) t.endAt = Date.now() + t.remMs;
    saveTimers();
  }
  function timerReset(t) {
    t.running = false;
    t.totalMs = t.origMs;
    t.remMs = t.origMs;
    t.endAt = 0;
    saveTimers();
  }
  function timerAddMin(t) {
    t.totalMs += 60000;
    t.remMs += 60000;
    if (t.running) t.endAt += 60000;
    saveTimers();
  }
  // Bộ hẹn giờ mặc định khi APK cũ không gửi timerId
  const liveTimer = () => timers.filter(t => t.running).sort((a, b) => a.endAt - b.endAt)[0]
    || timers.find(isTimerActiveForLive) || null;
  window.__onLiveTimer = (op, id) => {
    const numId = Number(id) || 0;
    const t = numId > 0 ? timers.find(x => x.id === numId) : liveTimer();
    if (!t || t.expired) return;
    if (op === 'toggle') timerToggle(t);
    else if (op === 'reset') timerReset(t);
    else if (op === 'add') timerAddMin(t);
    renderTimers();
    syncTimerLiveNotif();
  };

  function paintTimerInput() {
    const s = timerDigits.padStart(6, '0');
    const hh = s.slice(0, 2), mm = s.slice(2, 4), ss = s.slice(4, 6);
    $('#t-hh').textContent = hh;
    $('#t-mm').textContent = mm;
    $('#t-ss').textContent = ss;
    const hasH = Number(hh) > 0;
    const hasM = hasH || Number(mm) > 0;
    const hasVal = Number(s) > 0;
    $('#timer-start-btn').classList.toggle('ready', hasVal);
    const cols = $$('.timer-col');
    if (cols[0]) cols[0].classList.toggle('active', hasH);
    if (cols[1]) cols[1].classList.toggle('active', hasM);
    if (cols[2]) cols[2].classList.toggle('active', hasVal);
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

  function openTimerSheet() {
    const sheet = $('#timer-sheet');
    const slot = $('#timer-sheet-slot');
    const inputView = $('#timer-input-view');
    if (!sheet || !slot || !inputView) return;
    timerDigits = '';
    paintTimerInput();
    inputView.hidden = false;
    slot.appendChild(inputView);
    sheet.hidden = false;
  }
  function closeTimerSheet() {
    const sheet = $('#timer-sheet');
    const inputView = $('#timer-input-view');
    const viewTimer = $('#view-timer');
    const runningView = $('#timer-running-view');
    const restore = () => {
      if (inputView && viewTimer && inputView.parentElement !== viewTimer) {
        viewTimer.insertBefore(inputView, runningView);
      }
      if (inputView) inputView.hidden = timers.length > 0;
    };
    if (sheet && !sheet.hidden) hideAnimated(sheet, 'sheet', restore); else restore();
  }
  $('#timer-sheet-close').onclick = closeTimerSheet;
  $('#timer-sheet').addEventListener('click', e => {
    if (e.target.id === 'timer-sheet') closeTimerSheet();
  });

  function startTimer(totalSec) {
    const newId = timerNextId++;
    const tr = (k, v) => (window.ClockI18n ? ClockI18n.t(k, v) : k);
    const label = totalSec < 60
      ? tr('timerLabelSec', { n: totalSec })
      : totalSec >= 3600
        ? tr('timerLabelHour', { n: Math.round(totalSec / 3600) })
        : tr('timerLabelMin', { n: Math.round(totalSec / 60) });
    timers.push({ id: newId, label, origMs: totalSec * 1000, totalMs: totalSec * 1000, remMs: totalSec * 1000, running: true, endAt: Date.now() + totalSec * 1000 });
    saveTimers();
    closeTimerSheet();
    $('#timer-running-view').hidden = false;
    if (currentTab === 'timer') $('#fab').hidden = false;
    renderTimers();
    syncTimerLiveNotif();
    requestAnimationFrame(() => {
      const card = document.querySelector(`.timer-card[data-timer-id="${newId}"]`);
      if (card) card.scrollIntoView({ behavior: 'smooth', block: 'center' });
    });
  }

  function buildWavyRingPaths(frac, amp, phase) {
    const cx = 112, cy = 112, baseR = 94, waves = 11, TAU = Math.PI * 2;
    const f = Math.max(0, Math.min(1, frac));
    const start0 = -Math.PI / 2;
    const activeSpan = f * TAU;
    const gap = (f > 0.015 && f < 0.985) ? 0.11 : 0;

    let fg = '';
    if (f > 0.002) {
      const fgSpan = f >= 0.999 ? TAU : Math.max(0.01, activeSpan);
      const steps = Math.max(24, Math.round(140 * (fgSpan / TAU)));
      const parts = [];
      for (let i = 0; i <= steps; i++) {
        const u = i / steps;
        const ang = start0 + u * fgSpan;
        // Không bóp biên (edgeFade) để cả đầu và đuôi đều gợn sóng liên tục chuẩn MD3E
        const r = baseR + amp * Math.sin(waves * (u * fgSpan) - phase);
        const x = cx + r * Math.cos(ang);
        const y = cy + r * Math.sin(ang);
        parts.push((i === 0 ? 'M' : 'L') + x.toFixed(2) + ' ' + y.toFixed(2));
      }
      if (f >= 0.999) parts.push('Z');
      fg = parts.join(' ');
    }

    let bg = '';
    if (f < 0.985) {
      const bgStart = start0 + activeSpan + gap;
      const bgEnd = start0 + TAU - gap;
      if (bgEnd > bgStart + 0.02) {
        const span = bgEnd - bgStart;
        const large = span > Math.PI ? 1 : 0;
        const x1 = cx + baseR * Math.cos(bgStart);
        const y1 = cy + baseR * Math.sin(bgStart);
        const x2 = cx + baseR * Math.cos(bgEnd);
        const y2 = cy + baseR * Math.sin(bgEnd);
        bg = `M${x1.toFixed(2)} ${y1.toFixed(2)} A${baseR} ${baseR} 0 ${large} 1 ${x2.toFixed(2)} ${y2.toFixed(2)}`;
      }
    }
    return { fg, bg };
  }

  const WAVY_MAX_AMP = 5.2;
  const timerWaveAmp = new Map();
  let wavyPhase = 0;
  let wavyLastNow = 0;
  let wavyRafId = 0;
  function getTimerWaveAmp(t) {
    if (!timerWaveAmp.has(t.id)) timerWaveAmp.set(t.id, t.running ? WAVY_MAX_AMP : 0);
    return timerWaveAmp.get(t.id);
  }
  function formatExpiredTimer(t, nowMs) {
    const overSec = Math.max(0, Math.floor((nowMs - t.endAt) / 1000));
    const hh = Math.floor(overSec / 3600), mm = Math.floor((overSec % 3600) / 60), ss = overSec % 60;
    return `-${hh ? hh + ':' : ''}${pad(mm)}:${pad(ss)}`;
  }
  function tickWavyRings(now) {
    wavyRafId = 0;
    if (currentTab !== 'timer' || document.hidden) { wavyLastNow = 0; return; }
    const dt = wavyLastNow ? Math.min(0.08, (now - wavyLastNow) / 1000) : 0.016;
    wavyLastNow = now;
    const nowMs = Date.now();
    const aliveIds = new Set(timers.map(t => t.id));
    for (const id of timerWaveAmp.keys()) { if (!aliveIds.has(id)) timerWaveAmp.delete(id); }

    let anyMoving = false;
    let finishedTimer = false;
    const anyRunning = timers.some(t => t.running && !t.expired);
    const anyExpired = timers.some(t => t.expired);
    if (anyRunning) wavyPhase += dt * 3.8;

    timers.forEach(t => {
      const card = document.querySelector(`.timer-card[data-timer-id="${t.id}"]`);
      if (t.expired) {
        t.remMs = t.endAt - nowMs;
        if (card) {
          const expEl = card.querySelector('.timer-expired-time');
          const txt = formatExpiredTimer(t, nowMs);
          if (expEl && expEl.textContent !== txt) {
            expEl.textContent = txt;
            expEl.classList.toggle('has-hours', txt.length > 6);
          }
        }
        return;
      }
      if (t.running) {
        t.remMs = t.endAt - nowMs;
        if (card) setTimerFrame(card.querySelector('.timer-frame'), t.remMs / Math.max(1, t.totalMs));
        if (t.remMs <= 0) {
          t.running = false;
          t.expired = true;
          finishedTimer = true;
          if (ClockBridge.triggerTimerAlert) ClockBridge.triggerTimerAlert(t.label, t.endAt);
          beepTimerDone();
          startWebTimerBeepLoop();
          return;
        }
      }
      const target = t.running ? WAVY_MAX_AMP : 0;
      let cur = getTimerWaveAmp(t);
      const diff = target - cur;
      if (Math.abs(diff) > 0.03) {
        cur += diff * Math.min(1, dt * 8.5);
        timerWaveAmp.set(t.id, cur);
        anyMoving = true;
      } else if (cur !== target) {
        cur = target;
        timerWaveAmp.set(t.id, cur);
      }
      if (t.running || anyMoving || cur > 0.01) {
        const frac = Math.max(0, Math.min(1, t.remMs / Math.max(1, t.totalMs)));
        const { fg, bg } = buildWavyRingPaths(frac, cur, wavyPhase);
        if (card) {
          const fgEl = card.querySelector('.timer-ring-fg');
          const bgEl = card.querySelector('.timer-ring-bg');
          if (fgEl) fgEl.setAttribute('d', fg);
          if (bgEl) bgEl.setAttribute('d', bg);
          if (t.running) {
            const tmEl = card.querySelector('.timer-ring-time');
            const nextTxt = fmtTimerInApp(Math.max(0, Math.ceil(t.remMs / 1000)));
            if (tmEl && tmEl.textContent !== nextTxt) {
              tmEl.textContent = nextTxt;
              tmEl.classList.toggle('has-hours', nextTxt.length > 5);
            }
          }
        }
      }
    });
    if (finishedTimer) {
      saveTimers();
      renderTimers();
      syncTimerLiveNotif();
    }
    if (anyRunning || anyExpired || anyMoving || finishedTimer) {
      wavyRafId = requestAnimationFrame(tickWavyRings);
    } else {
      wavyLastNow = 0;
    }
  }
  function ensureWavyLoop() {
    if (wavyRafId || document.hidden) return;
    const need = currentTab === 'timer' && timers.some(t => t.expired || t.running || Math.abs((t.running ? WAVY_MAX_AMP : 0) - getTimerWaveAmp(t)) > 0.03);
    if (need) wavyRafId = requestAnimationFrame(tickWavyRings);
  }
  function stopWavyLoop() {
    if (wavyRafId) {
      cancelAnimationFrame(wavyRafId);
      wavyRafId = 0;
    }
    wavyLastNow = 0;
  }

  function fmtTimerInApp(totalSec) {
    const s = Math.max(0, totalSec);
    const hh = Math.floor(s / 3600), mm = Math.floor((s % 3600) / 60), ss = s % 60;
    if (hh > 0) return `${pad(hh)}:${pad(mm)}:${pad(ss)}`;
    if (mm > 0) return `${pad(mm)}:${pad(ss)}`;
    return String(ss);
  }

  function setTimerFrame(svg, frac) {
    const fg = svg && svg.querySelector('.timer-frame-fg');
    if (!fg) return;
    const f = Math.max(0, Math.min(1, frac));
    fg.style.strokeDasharray = `${f.toFixed(4)} 1`;
    fg.style.visibility = f <= 0.001 ? 'hidden' : 'visible';
  }

  function renderTimers() {
    if (!timers.length) {
      closeTimerSheet();
      $('#timer-input-view').hidden = false;
      $('#timer-running-view').hidden = true;
      if (currentTab === 'timer') $('#fab').hidden = true;
      return;
    }
    if ($('#timer-sheet').hidden) $('#timer-input-view').hidden = true;
    $('#timer-running-view').hidden = false;
    if (currentTab === 'timer') $('#fab').hidden = false;
    // Thẻ đang hoạt động (hết giờ đang kêu, rồi đang chạy) lên đầu; tạm dừng xuống dưới. Từ 2 thẻ trở lên thì xếp 2 cột như tab Chuông báo
    const timerRank = t => (t.expired ? 0 : t.running ? 1 : 2);
    const shownTimers = timers.map((t, i) => ({ t, i })).sort((a, b) => timerRank(a.t) - timerRank(b.t) || a.i - b.i).map(x => x.t);
    $('#timer-running-view').classList.toggle('multi', shownTimers.length >= 2);
    // FLIP: nhớ vị trí cũ của từng thẻ để trượt sang vị trí mới khi đổi thứ tự
    const oldRects = new Map();
    document.querySelectorAll('#timer-running-view .timer-card').forEach(el => oldRects.set(el.dataset.timerId, el.getBoundingClientRect()));
    $('#timer-running-view').replaceChildren(...shownTimers.map(t => {
      const card = document.createElement('div');
      card.className = 'timer-card' + (t.expired ? ' expired' : '') + (t.running && !t.expired ? ' run' : '');
      card.dataset.timerId = String(t.id);
      const head = document.createElement('div');
      head.className = 'timer-card-head';
      head.innerHTML = `<button type="button" class="timer-label-btn" aria-label="Đổi tên bộ hẹn giờ"></button><button type="button" class="icon-btn small" aria-label="Xóa"><span class="material-symbols-rounded">close</span></button>`;
      head.firstElementChild.textContent = t.label;
      head.firstElementChild.onclick = () => {
        ClockBridge.haptic('tick');
        openPromptDialog('Đổi tên bộ hẹn giờ', t.label, 'Nhập tên...', val => {
          t.label = val || t.label;
          saveTimers();
          renderTimers();
          syncTimerLiveNotif();
        });
      };
      head.lastElementChild.onclick = () => {
        ClockBridge.haptic('tick');
        timers = timers.filter(x => x.id !== t.id);
        saveTimers();
        stopExpiredTimerAlertIfNone();
        renderTimers();
        syncTimerLiveNotif();
      };

      if (t.expired) {
        const overSec = Math.max(0, Math.floor((Date.now() - t.endAt) / 1000));
        const hh = Math.floor(overSec / 3600), mm = Math.floor((overSec % 3600) / 60), ss = overSec % 60;
        const circleBtn = document.createElement('button');
        circleBtn.type = 'button';
        circleBtn.className = 'timer-expired-circle';
        circleBtn.setAttribute('aria-label', 'Dừng hẹn giờ');
        const expTxt = `-${hh ? hh + ':' : ''}${pad(mm)}:${pad(ss)}`;
        circleBtn.innerHTML = `<span class="timer-expired-time${expTxt.length > 6 ? ' has-hours' : ''}">${expTxt}</span><span class="timer-stop-sq" aria-hidden="true"></span>`;
        circleBtn.onclick = () => {
          ClockBridge.haptic('tick');
          // Dừng -> giữ nguyên bộ hẹn giờ trong danh sách và đặt lại về thời gian ban đầu (origMs)
          t.expired = false;
          t.running = false;
          t.totalMs = t.origMs;
          t.remMs = t.origMs;
          t.endAt = 0;
          saveTimers();
          stopExpiredTimerAlertIfNone();
          renderTimers();
          syncTimerLiveNotif();
        };

        const acts = document.createElement('div');
        acts.className = 'timer-card-actions';
        const add = document.createElement('button');
        add.type = 'button'; add.className = 'timer-add-min'; add.textContent = '+1:00';
        add.onclick = () => {
          ClockBridge.haptic('tick');
          t.expired = false;
          t.running = true;
          t.totalMs = 60000;
          t.remMs = 60000;
          t.endAt = Date.now() + 60000;
          saveTimers();
          stopExpiredTimerAlertIfNone();
          renderTimers();
          syncTimerLiveNotif();
        };
        acts.append(add);
        card.append(head, circleBtn, acts);
        return card;
      }

      const leftSec = Math.max(0, Math.ceil(t.remMs / 1000));
      const frac = Math.max(0, Math.min(1, t.remMs / Math.max(1, t.totalMs)));
      const { fg, bg } = buildWavyRingPaths(frac, getTimerWaveAmp(t), wavyPhase);
      const ring = document.createElement('div');
      ring.className = 'timer-ring';
      ring.innerHTML = `
        <svg viewBox="0 0 224 224">
          <path class="timer-ring-bg" d="${bg}"/>
          <path class="timer-ring-fg" d="${fg}"/>
        </svg>
        <div class="timer-ring-inner">
          <div class="timer-ring-time${fmtTimerInApp(leftSec).length > 5 ? ' has-hours' : ''}">${fmtTimerInApp(leftSec)}</div>
        </div>`;

      const acts = document.createElement('div');
      acts.className = 'timer-card-actions';
      const tog = document.createElement('button');
      tog.type = 'button';
      tog.className = 'timer-toggle-pill ' + (t.running ? 'running' : 'paused');
      tog.innerHTML = `<span class="material-symbols-rounded" aria-hidden="true">${t.running ? 'pause' : 'play_arrow'}</span><span></span>`;
      tog.lastElementChild.textContent = t.running ? tt('stop', 'Dừng') : tt('resume', 'Tiếp tục');
      tog.onclick = () => {
        ClockBridge.haptic('tick');
        timerToggle(t);
        renderTimers();
        syncTimerLiveNotif();
      };
      const add = document.createElement('button');
      add.type = 'button'; add.className = 'timer-add-min'; add.textContent = '+1:00';
      add.onclick = () => {
        ClockBridge.haptic('tick');
        timerAddMin(t);
        renderTimers();
        syncTimerLiveNotif();
      };
      acts.append(tog, add);

      const rst = document.createElement('button');
      rst.type = 'button'; rst.className = 'timer-reset-wide';
      rst.innerHTML = '<span class="material-symbols-rounded" aria-hidden="true">replay</span><span></span>';
      rst.lastElementChild.textContent = tt('reset', 'Đặt lại');
      rst.onclick = () => {
        ClockBridge.haptic('tick');
        timerReset(t);
        renderTimers();
        syncTimerLiveNotif();
      };
      // Viền tiến độ quanh khung thẻ (chỉ hiện khi xếp 2 cột)
      const frame = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
      frame.setAttribute('class', 'timer-frame');
      frame.setAttribute('aria-hidden', 'true');
      frame.innerHTML = '<rect class="timer-frame-bg" pathLength="1"/><rect class="timer-frame-fg" pathLength="1"/>';
      setTimerFrame(frame, frac);
      card.append(frame, head, ring, acts, rst);
      return card;
    }));
    if (oldRects.size && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
      document.querySelectorAll('#timer-running-view .timer-card').forEach(el => {
        const o = oldRects.get(el.dataset.timerId);
        if (!o) return;
        const n = el.getBoundingClientRect();
        const dx = o.left - n.left, dy = o.top - n.top;
        if (Math.abs(dx) < 2 && Math.abs(dy) < 2) return;
        el.style.zIndex = '1';
        el.animate([{ transform: `translate(${dx}px, ${dy}px)` }, { transform: 'translate(0, 0)' }],
          { duration: 420, easing: 'cubic-bezier(0.2, 0, 0, 1)' }).onfinish = () => { el.style.zIndex = ''; };
      });
    }
    ensureWavyLoop();
  }

  function beepTimerDone(silentToast = false) {
    if (settings.timerSound === 'silent') {
      if (!silentToast) toast(window.ClockI18n ? ClockI18n.t('toastTimerDone') : 'Đã hết giờ hẹn!');
      return;
    }
    if (settings.timerSound && /^(custom|stock|mp)_/.test(settings.timerSound)) {
      if (!silentToast) playSoundById(settings.timerSound, 6000);
      if (!silentToast) toast(window.ClockI18n ? ClockI18n.t('toastTimerDone') : 'Đã hết giờ hẹn!');
      return;
    }
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const osc = ctx.createOscillator(), g = ctx.createGain();
      osc.type = 'sine'; osc.frequency.value = 880;
      g.gain.setValueAtTime(0.2, ctx.currentTime);
      g.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.6);
      osc.connect(g); g.connect(ctx.destination);
      osc.start(); osc.stop(ctx.currentTime + 0.6);
    } catch {}
    if (!silentToast) toast(window.ClockI18n ? ClockI18n.t('toastTimerDone') : 'Đã hết giờ hẹn!');
  }

  window.__onTimerAddMinute = () => {
    const t = timers.find(x => x.expired);
    if (!t) return;
    t.expired = false;
    t.running = true;
    t.totalMs = 60000;
    t.remMs = 60000;
    t.endAt = Date.now() + 60000;
    saveTimers();
    stopExpiredTimerAlertIfNone();
    renderTimers();
    syncTimerLiveNotif();
  };
  window.__onTimerStop = () => {
    if (!timers.some(x => x.expired)) return;
    // Dừng từ màn hình riêng / thông báo -> giữ lại bộ hẹn giờ và đặt lại thời gian ban đầu
    timers.forEach(t => {
      if (t.expired) {
        t.expired = false;
        t.running = false;
        t.totalMs = t.origMs;
        t.remMs = t.origMs;
        t.endAt = 0;
      }
    });
    saveTimers();
    stopWebTimerBeepLoop();
    stopPreview();
    renderTimers();
    syncTimerLiveNotif();
  };

  // --- TAB 4: STOPWATCH ---
  let swRunning = false, swStartAt = 0, swElapsed = 0, swLaps = [];
  let swRafId = 0;
  function currentSwMs() {
    return swElapsed + (swRunning && swStartAt > 0 ? Math.max(0, Date.now() - swStartAt) : 0);
  }
  const setTxt = (el, v) => { if (el.__t !== v) { el.__t = v; el.textContent = v; } };
  function paintSwTime() {
    const ms = currentSwMs();
    const p1 = $('#sw-p1'), p2 = $('#sw-p2'), p3 = $('#sw-p3');
    if (p1 && p2 && p3) {
      const totalSec = Math.floor(ms / 1000);
      const hh = Math.floor(totalSec / 3600);
      const mm = Math.floor((totalSec % 3600) / 60);
      const ss = totalSec % 60;
      const cs = Math.floor(ms / 10) % 100;
      const sep3 = p3.previousElementSibling;
      if (hh > 0) {
        setTxt(p1, pad(hh));
        setTxt(p2, pad(mm));
        setTxt(p3, pad(ss));
        if (sep3) setTxt(sep3, ':');
      } else {
        setTxt(p1, pad(mm));
        setTxt(p2, pad(ss));
        setTxt(p3, pad(cs));
        if (sep3) setTxt(sep3, '.');
      }
      return;
    }
    const timeEl = $('#sw-time');
    if (timeEl) setTxt(timeEl, fmtSw(ms));
  }
  function stopSwLoop() {
    if (swRafId) {
      cancelAnimationFrame(swRafId);
      swRafId = 0;
    }
  }
  function tickStopwatch() {
    swRafId = 0;
    if (!swRunning || currentTab !== 'stopwatch' || document.hidden) return;
    paintSwTime();
    swRafId = requestAnimationFrame(tickStopwatch);
  }
  function ensureSwLoop() {
    if (!swRunning || currentTab !== 'stopwatch' || document.hidden) {
      stopSwLoop();
      paintSwTime();
      return;
    }
    if (!swRafId) swRafId = requestAnimationFrame(tickStopwatch);
  }
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) {
      stopSwLoop();
      stopWavyLoop();
    } else {
      ensureSwLoop();
      ensureWavyLoop();
    }
  });
  function saveStopwatch() {
    const st = { running: !!swRunning, startAt: swStartAt || 0, elapsed: Math.max(0, swElapsed || 0), laps: swLaps.slice() };
    afterPaint('saveSw', () => {
      writeJson(STOPWATCH_STORAGE_KEY, st);
      if (ClockBridge.saveStopwatchState) ClockBridge.saveStopwatchState(st);
    });
  }
  function applyStopwatchState(st) {
    if (!st || typeof st !== 'object') return;
    swRunning = !!st.running;
    swStartAt = Number(st.startAt) || 0;
    swElapsed = Math.max(0, Number(st.elapsed) || 0);
    swLaps = Array.isArray(st.laps) ? st.laps : [];
    paintSwTime();
    writeJson(STOPWATCH_STORAGE_KEY, { running: swRunning, startAt: swStartAt, elapsed: swElapsed, laps: swLaps });
    renderSwControls();
    renderLaps();
    ensureSwLoop();
  }
  function pullNativeLiveState() {
    if (!ClockBridge.isAndroid) return;
    if (ClockBridge.getTimersState) {
      const nt = ClockBridge.getTimersState();
      if (Array.isArray(nt)) {
        timers = normalizeTimers(nt);
        timerNextId = timers.reduce((m, t) => Math.max(m, (Number(t.id) || 0) + 1), 1);
        writeJson(TIMERS_STORAGE_KEY, timers);
        stopExpiredTimerAlertIfNone();
        renderTimers();
      }
    }
    if (ClockBridge.getStopwatchState) {
      const ns = ClockBridge.getStopwatchState();
      if (ns && typeof ns === 'object') applyStopwatchState(ns);
    }
  }
  window.__onNativeLiveSync = pullNativeLiveState;
  const fmtSw = ms => {
    const cs = Math.floor(ms / 10) % 100;
    const s = Math.floor(ms / 1000) % 60;
    const m = Math.floor(ms / 60000);
    return `${pad(m)}:${pad(s)}.${pad(cs)}`;
  };
  function syncSwLiveNotif() {
    const run = swRunning, el = swElapsed, now = Date.now();
    afterPaint('syncSwNotif', () => {
      if (run) ClockBridge.updateStopwatchNotification(true, now - el, el);
      else if (el > 0) ClockBridge.updateStopwatchNotification(false, 0, el);
      else ClockBridge.cancelStopwatchNotification();
    });
  }
  function renderSwControls() {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    const main = $('#sw-main-btn');
    const lbl = swRunning ? tr('stop') : (swElapsed > 0 ? tr('resume') : tr('start'));
    const ico = swRunning ? 'pause' : 'play_arrow';
    if (!main.__built) { main.innerHTML = '<span class="material-symbols-rounded" aria-hidden="true"></span><span class="lbl"></span>'; main.__built = true; }
    if (main.firstElementChild.textContent !== ico) main.firstElementChild.textContent = ico;
    if (main.lastElementChild.textContent !== lbl) main.lastElementChild.textContent = lbl;
    const cls = 'sw-pill ' + (swRunning ? 'stop' : 'primary');
    if (main.className !== cls) main.className = cls;
    const resetBtn = $('#sw-reset-btn');
    const lapBtn = $('#sw-lap-btn');
    if (resetBtn) resetBtn.disabled = swElapsed === 0 && !swRunning;
    if (lapBtn) lapBtn.disabled = !swRunning;
  }
  function renderLaps() {
    $('#sw-laps-section').hidden = swLaps.length === 0;
    const minDur = swLaps.reduce((m, l) => Math.min(m, l.lapMs), Infinity);
    const maxDur = swLaps.reduce((m, l) => Math.max(m, l.lapMs), -Infinity);
    const showExtremes = swLaps.length > 1 && minDur !== maxDur;
    $('#sw-laps-row').replaceChildren(...swLaps.map((l, i) => {
      const card = document.createElement('div');
      const cls = showExtremes
        ? (l.lapMs === minDur ? ' fastest' : (l.lapMs === maxDur ? ' slowest' : ''))
        : '';
      card.className = 'lap-card' + cls;
      card.innerHTML = `<span>${pad(i + 1)}</span><small>${fmtSw(l.lapMs)}</small><small>${fmtSw(l.totalMs)}</small>`;
      return card;
    }));
  }
  function swToggle(atMs) {
    // Dùng thời điểm ngón tay chạm (không phải lúc xử lý xong) để số đo không lệch khi máy bận
    const now = Math.min(Date.now(), atMs || Date.now());
    if (swRunning) {
      swElapsed += Math.max(0, now - swStartAt);
      swRunning = false;
      swStartAt = 0;
    } else {
      swStartAt = now;
      swRunning = true;
    }
    renderSwControls();
    ensureSwLoop();
    saveStopwatch();
    syncSwLiveNotif();
    afterPaint('hapticSw', () => ClockBridge.haptic('tick'));
  }
  function swReset() {
    swRunning = false; swStartAt = 0; swElapsed = 0; swLaps = [];
    stopSwLoop();
    paintSwTime();
    saveStopwatch();
    renderSwControls();
    renderLaps();
    syncSwLiveNotif();
  }
  let swDownAt = 0;
  $('#sw-main-btn').addEventListener('pointerdown', () => { swDownAt = performance.timeOrigin + performance.now(); }, { passive: true });
  $('#sw-main-btn').onclick = () => {
    const t = (swDownAt && Date.now() - swDownAt < 1500) ? swDownAt : 0;
    swDownAt = 0;
    swToggle(t);
  };
  $('#sw-reset-btn').onclick = swReset;
  window.__onLiveStopwatch = op => {
    if (op === 'toggle') swToggle();
    else if (op === 'reset') swReset();
  };
  $('#sw-lap-btn').onclick = () => {
    const total = swElapsed + (swRunning ? Date.now() - swStartAt : 0);
    const prevTotal = swLaps.length ? swLaps[swLaps.length - 1].totalMs : 0;
    swLaps.push({ lapMs: total - prevTotal, totalMs: total });
    saveStopwatch();
    renderLaps();
    $('#sw-laps-row').scrollLeft = $('#sw-laps-row').scrollWidth;
  };
  $('#sw-lap-prev').onclick = () => $('#sw-laps-row').scrollBy({ left: -140, behavior: 'smooth' });
  $('#sw-lap-next').onclick = () => $('#sw-laps-row').scrollBy({ left: 140, behavior: 'smooth' });

  // --- SOUND PICKER ---
  let soundPickCb = null, soundPickCurrent = 'default', soundPickKind = 'alarm', soundPickShuffle = false;
  function switchSoundTab(tab) {
    const isMedia = tab === 'media' || tab === 'media-md1';
    if (isMedia) activeMpEd = tab === 'media-md1' ? 'md1' : 'std';
    $$('.sound-tab').forEach(b => {
      const active = b.dataset.stab === tab;
      b.classList.toggle('active', active);
      b.setAttribute('aria-selected', String(active));
    });
    $('#sound-tab-sound').hidden = isMedia;
    $('#sound-tab-media').hidden = !isMedia;
    if (isMedia) { stopPreview(); renderMedia(true); } else mpKillFrame();
    const sc = $('#sound-page .sound-scroll');
    if (sc) sc.scrollTop = 0;
    const tabsWrap = $('.sound-tabs');
    const activeTab = tabsWrap && tabsWrap.querySelector(`.sound-tab[data-stab="${tab}"]`);
    if (tabsWrap && activeTab && tabsWrap.scrollWidth > tabsWrap.clientWidth) {
      const maxScroll = tabsWrap.scrollWidth - tabsWrap.clientWidth;
      const target = activeTab.offsetLeft - (tabsWrap.clientWidth - activeTab.offsetWidth) / 2;
      const clamped = Math.max(0, Math.min(maxScroll, target));
      if (Math.abs(tabsWrap.scrollLeft - clamped) > 1) {
        tabsWrap.scrollTo({ left: clamped, behavior: 'smooth' });
      }
    }
  }
  $$('.sound-tab').forEach(b => b.onclick = () => {
    ClockBridge.haptic('tick');
    switchSoundTab(b.dataset.stab);
  });

  // --- Tab Media Player: chọn bài lẻ / danh sách phát từ app Media Player làm chuông ---
  let activeMpEd = 'std', mpQuery = '';
  const mpLibs = { std: null, md1: null };
  const mpMd1Available = () => !!(ClockBridge.isAndroid && ClockBridge.mpMd1Installed && ClockBridge.mpMd1Installed());
  const MP_MAX_ROWS = 150;
  const mpHash = str => { let h = 5381; for (let i = 0; i < str.length; i++) h = ((h * 33) ^ str.charCodeAt(i)) >>> 0; return h.toString(36); };
  const mpNorm = str => String(str || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
  const MP_PAGE_URL = 'https://tuanphong3108.github.io/music-player/';
  // Trang tải Media Player nhúng khi app chưa được cài; luôn gỡ hẳn iframe khi rời tab, back hoặc thoát app
  function mpKillFrame() {
    const w = $('#mp-frame-wrap');
    if (!w) return;
    const f = w.querySelector('iframe');
    if (f) { try { f.src = 'about:blank'; } catch {} f.remove(); }
    w.hidden = true;
  }
  function mpShowFrame() {
    const w = $('#mp-frame-wrap');
    if (w.querySelector('iframe')) { w.hidden = false; return; }
    const f = document.createElement('iframe');
    f.title = window.ClockI18n ? ClockI18n.t('mpFrameTitle') : 'Tải Media Player';
    f.loading = 'lazy';
    f.referrerPolicy = 'no-referrer';
    f.src = MP_PAGE_URL;
    w.replaceChildren(f);
    w.hidden = false;
  }
  document.addEventListener('visibilitychange', () => { if (document.hidden) mpKillFrame(); });
  window.addEventListener('pagehide', mpKillFrame);
  function mpShowEmpty(title, text, canRetry) {
    $('#mp-content').hidden = true;
    $('#mp-empty').hidden = false;
    $('#mp-empty-title').textContent = title;
    $('#mp-empty-text').textContent = text;
    $('#mp-refresh').hidden = !canRetry;
  }
  function mpRow(icon, title, sub, id, onPick, opts = {}) {
    const row = document.createElement('div');
    row.className = 'sound-row' + (id === soundPickCurrent ? ' selected' : '');
    row.style.cursor = 'pointer';
    const ico = document.createElement('span');
    ico.className = 'sound-ico';
    if (opts.variant === 'pl') ico.classList.add('mp-pl');
    else if (opts.variant === 'pl-smart') ico.classList.add('mp-pl', 'smart');
    else if (opts.variant === 'pl-ai') ico.classList.add('mp-pl', 'ai');
    else if (opts.variant === 'pl-liked') ico.classList.add('mp-pl', 'liked');
    else if (opts.variant === 'ar') ico.classList.add('mp-ar');
    const fallbackIcon = () => {
      ico.classList.remove('mp-art');
      ico.innerHTML = `<span class="material-symbols-rounded">${icon}</span>`;
    };
    const coverUrl = opts.coverPath && ClockBridge.isAndroid && ClockBridge.mpCoverUrl
      ? ClockBridge.mpCoverUrl(opts.coverPath, activeMpEd)
      : '';
    if (coverUrl) {
      ico.classList.add('mp-art');
      const img = document.createElement('img');
      img.className = 'mp-cover';
      img.loading = 'lazy';
      img.decoding = 'async';
      img.alt = '';
      img.src = coverUrl;
      img.onerror = fallbackIcon;
      ico.append(img);
    } else {
      fallbackIcon();
    }
    const label = document.createElement('span');
    label.className = 'sound-name';
    const t = document.createElement('span');
    t.textContent = title || (window.ClockI18n ? ClockI18n.t('mpUntitled') : 'Không có tên');
    label.append(t);
    if (sub) {
      const sm = document.createElement('small');
      sm.className = 'sound-sub';
      sm.textContent = sub;
      label.append(sm);
    }
    row.append(ico, label);
    if (id === soundPickCurrent) {
      const chk = document.createElement('span');
      chk.className = 'material-symbols-rounded sound-check';
      chk.textContent = 'check_circle';
      row.append(chk);
    }
    row.onclick = onPick;
    return row;
  }
  function mpPick(id, name, src) {
    src.sh = !!soundPickShuffle;
    src.ed = activeMpEd;
    if (!ClockBridge.saveMpSource(id, src)) { toast(window.ClockI18n ? ClockI18n.t('mpPickError') : 'Không chọn được nhạc này'); return; }
    const names = readJson('clock-mp-names', {});
    names[id] = name || (activeMpEd === 'md1' ? 'Media Player MD1' : 'Media Player');
    writeJson('clock-mp-names', names);
    soundPickCurrent = id;
    if (soundPickCb) soundPickCb(id);
    renderMedia(false);
    playSoundById(id, 30000);
  }
  function renderMedia(reload) {
    const tr = (k, v) => (window.ClockI18n ? ClockI18n.t(k, v) : k);
    if (!ClockBridge.isAndroid) {
      mpShowEmpty(tr('mpAndroidOnlyTitle'), tr('mpAndroidOnlyDesc'), false);
      return;
    }
    const ed = activeMpEd;
    const idPfx = ed === 'md1' ? 'mp_md1_' : 'mp_';
    if (reload || mpLibs[ed] === null) mpLibs[ed] = ClockBridge.mpLibrary(ed);
    const lib = mpLibs[ed];
    if (!lib || !Array.isArray(lib.tracks)) {
      const installed = ed === 'md1' ? mpMd1Available() : ClockBridge.mpInstalled();
      if (!installed) {
        mpShowEmpty(tr('mpNotInstalledTitle'), tr('mpNotInstalledDesc'), true);
        if (ed !== 'md1') mpShowFrame(); else mpKillFrame();
        return;
      }
      mpKillFrame();
      mpShowEmpty(tr('mpDisconnectedTitle'), tr('mpDisconnectedDesc'), true);
      return;
    }
    $('#mp-empty').hidden = true;
    mpKillFrame();
    $('#mp-content').hidden = false;
    const MP_MAX_GROUPS = 80;
    const q = mpNorm(mpQuery.trim());
    const match = (...f) => !q || f.some(x => mpNorm(x).includes(q));
    const likedPaths = Array.isArray(lib.liked) ? lib.liked : [];
    const likedLabel = tr('mpLikedSongs');
    const likedId = idPfx + 'liked';
    const showLiked = likedPaths.length > 0 && match(likedLabel, 'Bài hát đã thích', 'Yêu thích', 'Liked Songs');
    $('#mp-liked-title').hidden = !showLiked;
    $('#mp-liked-list').replaceChildren(...(showLiked ? [
      mpRow('favorite', likedLabel, tr('mpTrackCount', { n: likedPaths.length }), likedId,
        () => mpPick(likedId, likedLabel, { k: 'liked', n: likedLabel, p: likedPaths }),
        { variant: 'pl-liked' })
    ] : []));
    const formatMpArtist = raw => {
      const s = String(raw || '').trim();
      if (!s || /^(unknown artist|chưa biết tác giả|không rõ nghệ sĩ|nghệ sĩ không xác định|アーティスト不明|未知作者|未知艺术家|未知藝術家|未知演出者|알 수 없는 아티스트)$/i.test(s)) {
        return tr('unknownArtist');
      }
      if (/^(various artists?|nhiều nghệ sĩ|オムニバス|様々なアーティスト|さまざまなアーティスト|群星|群星\s*\/\s*合輯|合輯|合集|여러 아티스트|다양한 아티스트)$/i.test(s)) {
        return tr('variousArtists');
      }
      return s;
    };
    const pls = (lib.playlists || []).filter(p => match(p.n));
    const als = (lib.albums || []).filter(a => match(a.n, a.a, a.a ? formatMpArtist(a.a) : ''));
    const ars = (lib.artists || []).filter(ar => match(ar.n));
    const trs = (lib.tracks || []).filter(t => match(t.t, t.a, formatMpArtist(t.a), t.al));
    const plFallback = tr('mpSecPlaylists');
    const alFallback = tr('mpSecAlbums');
    const arFallback = tr('mpArtistFallback');
    const trFallback = tr('mpTrackFallback');
    $('#mp-pl-title').hidden = !pls.length;
    $('#mp-pl-list').replaceChildren(...pls.map(p => {
      const id = idPfx + 'p_' + mpHash(String(p.id));
      const variant = p.k === 'smart' ? 'pl-smart' : (p.k === 'ai' ? 'pl-ai' : 'pl');
      const plIcon = p.k ? 'auto_awesome' : 'playlist_play';
      const prefix = p.k === 'smart' ? tr('mpSmartPrefix') : (p.k === 'ai' ? tr('mpAiPrefix') : '');
      return mpRow(plIcon, p.n || plFallback, `${prefix}${tr('mpTrackCount', { n: p.p.length })}`, id,
        () => mpPick(id, p.n || plFallback, { k: 'p', n: p.n || '', pl: String(p.id), p: p.p }),
        { variant });
    }));
    $('#mp-al-title').hidden = !als.length;
    $('#mp-al-list').replaceChildren(...als.slice(0, MP_MAX_GROUPS).map(a => {
      const id = idPfx + 'al_' + mpHash(String(a.id));
      const artistLabel = a.a ? formatMpArtist(a.a) : '';
      const sub = `${artistLabel ? artistLabel + ' · ' : ''}${tr('mpTrackCount', { n: a.p.length })}`;
      return mpRow('album', a.n || alFallback, sub, id,
        () => mpPick(id, a.n || alFallback, { k: 'album', n: a.n || '', pl: String(a.id), p: a.p }),
        { coverPath: a.p && a.p[0], variant: 'pl' });
    }));
    $('#mp-ar-title').hidden = !ars.length;
    $('#mp-ar-list').replaceChildren(...ars.slice(0, MP_MAX_GROUPS).map(ar => {
      const id = idPfx + 'ar_' + mpHash(String(ar.id));
      return mpRow('person', ar.n || arFallback, tr('mpTrackCount', { n: ar.p.length }), id,
        () => mpPick(id, ar.n || arFallback, { k: 'artist', n: ar.n || '', pl: String(ar.id), p: ar.p }),
        { variant: 'ar' });
    }));
    $('#mp-tr-title').hidden = !trs.length;
    const shown = trs.slice(0, MP_MAX_ROWS);
    $('#mp-tr-list').replaceChildren(...shown.map(t => {
      const id = idPfx + 't_' + mpHash(String(t.p));
      return mpRow('music_note', t.t, formatMpArtist(t.a), id,
        () => mpPick(id, t.t || trFallback, { k: 't', n: t.t || '', p: [t.p] }),
        { coverPath: t.p });
    }));
    const more = $('#mp-more');
    more.hidden = trs.length <= MP_MAX_ROWS;
    more.textContent = tr('mpMoreTracks', { n: trs.length - MP_MAX_ROWS });
    if (!showLiked && !pls.length && !als.length && !ars.length && !trs.length) {
      more.hidden = false;
      more.textContent = q ? tr('mpNoResults') : tr('mpNoTracks');
    }
  }
  $('#mp-shuffle').checked = false;
  $('#mp-shuffle').onchange = e => {
    soundPickShuffle = !!e.target.checked;
    if (soundPickKind === 'alarm') {
      sheetShuffle = soundPickShuffle;
    } else {
      updateSetting({ timerShuffle: soundPickShuffle });
    }
  };
  $('#mp-refresh').onclick = () => renderMedia(true);
  $('#mp-search').oninput = e => {
    mpQuery = e.target.value;
    renderMedia(false);
    const sc = $('#sound-page .sound-scroll');
    if (sc) sc.scrollTop = 0;
  };

  function openSoundPicker(title, current, cb, fromAlarmSheet = false, bulkAlarm = false) {
    soundPickKind = (fromAlarmSheet || bulkAlarm) ? 'alarm' : 'timer';
    soundPickCb = cb;
    soundPickCurrent = current;
    soundPickShuffle = (fromAlarmSheet || bulkAlarm) ? !!sheetShuffle : !!settings.timerShuffle;
    $('#mp-shuffle').checked = soundPickShuffle;
    returnToAlarmSheet = !!fromAlarmSheet;
    $('#sound-page-title').textContent = title;
    renderSounds();
    const md1Tab = $('.sound-tab[data-stab="media-md1"]');
    const hasMd1 = mpMd1Available();
    if (md1Tab) md1Tab.hidden = !hasMd1;
    $('#sound-page').hidden = false;
    const initTab = (/^mp_md1_/.test(current || '') && hasMd1) ? 'media-md1' : (/^mp_/.test(current || '') ? 'media' : 'sound');
    switchSoundTab(initTab);
  }
  function closeSoundPicker() {
    stopPreview();
    mpKillFrame();
    hideAnimated($('#sound-page'), 'page');
    if (returnToAlarmSheet) {
      returnToAlarmSheet = false;
      $('#sheet-sound-val').textContent = soundName(sheetSound);
      $('#alarm-sheet').hidden = false;
    }
  }
  function renderSounds() {
    if (ClockBridge.isAndroid) {
      const nativeList = ClockBridge.listCustomAudios();
      if (Array.isArray(nativeList)) customSounds = nativeList;
    }
    const unkArtist = () => (window.ClockI18n ? ClockI18n.t('unknownArtist') : 'Chưa biết tác giả');
    const mkRow = (id, name, isCustom, extra = {}) => {
      const row = document.createElement('div');
      row.className = 'sound-row' + (id === soundPickCurrent ? ' selected' : '');
      row.style.cursor = 'pointer';
      const ico = document.createElement('span');
      ico.className = 'sound-ico';
      const fallbackIco = () => {
        ico.classList.remove('mp-art');
        ico.innerHTML = `<span class="material-symbols-rounded">${id === 'silent' ? 'notifications_off' : (isCustom ? 'music_note' : 'notifications_active')}</span>`;
      };
      fallbackIco();
      if (extra.cover && ClockBridge.isAndroid && ClockBridge.sndCoverUrl) {
        ico.classList.add('mp-art');
        const img = document.createElement('img');
        img.className = 'mp-cover';
        img.loading = 'lazy';
        img.decoding = 'async';
        img.alt = '';
        img.onerror = fallbackIco;
        img.src = ClockBridge.sndCoverUrl(id);
        ico.replaceChildren(img);
      }
      const label = document.createElement('span');
      label.className = 'sound-name';
      if (extra.sub) {
        const t = document.createElement('span');
        t.textContent = name;
        const sm = document.createElement('small');
        sm.className = 'sound-sub';
        sm.textContent = extra.sub;
        label.append(t, sm);
      } else {
        label.textContent = name;
      }
      row.append(ico, label);
      if (id === soundPickCurrent) {
        const chk = document.createElement('span');
        chk.className = 'material-symbols-rounded sound-check';
        chk.textContent = 'check_circle';
        row.append(chk);
      }
      if (isCustom) {
        const del = document.createElement('button');
        del.type = 'button';
        del.className = 'icon-btn small';
        del.setAttribute('aria-label', window.ClockI18n ? ClockI18n.t('soundDeleteAria') : 'Xoá âm thanh');
        del.innerHTML = '<span class="material-symbols-rounded">delete</span>';
        del.onclick = e => {
          e.stopPropagation();
          if (ClockBridge.isAndroid) {
            ClockBridge.deleteCustomAudio(id);
            customSounds = ClockBridge.listCustomAudios() || customSounds.filter(x => x.id !== id);
          } else {
            customSounds = customSounds.filter(x => x.id !== id);
            writeJson('clock-custom-sounds', customSounds);
            deleteAudioBlob(id);
          }
          if (soundPickCurrent === id) {
            soundPickCurrent = 'default';
            if (soundPickCb) soundPickCb('default');
          }
          renderSounds();
          toast(window.ClockI18n ? ClockI18n.t('toastSoundDeleted') : 'Đã xoá âm thanh');
        };
        row.append(del);
      }
      row.onclick = () => {
        soundPickCurrent = id;
        if (soundPickCb) soundPickCb(id);
        renderSounds();
        // Ở lại trang chọn âm thanh: Im lặng thì dừng phát, còn lại phát preview 30s
        if (id === 'silent') stopPreview();
        else playSoundById(id, 30000);
      };
      return row;
    };
    const stockList = STOCK_SOUNDS[soundPickKind];
    const timerOz = soundPickKind === 'timer' ? stockList.find(s => s.id === 'stock_oz') : null;
    const restStock = timerOz ? stockList.filter(s => s.id !== 'stock_oz') : stockList;
    const devList = [
      DEVICE_SOUNDS[0],
      ...(timerOz ? [timerOz] : []),
      DEVICE_SOUNDS[1],
      ...restStock,
    ].map(s => ({
      ...s,
      name: s.id === 'default' ? defaultSoundDisplayName(soundPickKind) : soundItemLabel(s),
    }));
    const defMeta = ClockBridge.getDefaultSoundMeta();
    $('#sound-custom-list').replaceChildren(...customSounds.map(s => mkRow(s.id, s.t || s.name, true,
      ClockBridge.isAndroid ? { cover: !!s.cv, sub: s.a || unkArtist() } : {})));
    $('#sound-device-list').replaceChildren(...devList.map(s => {
      if (s.id === 'default') return mkRow(s.id, s.name, false, defMeta ? { cover: !!defMeta.cv, sub: defMeta.a || unkArtist() } : {});
      if (/^stock_/.test(s.id) && ClockBridge.isAndroid) return mkRow(s.id, s.name, false, { cover: true });
      return mkRow(s.id, s.name, false);
    }));
  }
  $('#sound-back').onclick = closeSoundPicker;
  function pickLocalSoundFile() {
    if (ClockBridge.isAndroid && ClockBridge.pickCustomAudio()) return;
    $('#sound-file-input').value = '';
    $('#sound-file-input').click();
  }
  // Lần đầu vào app (hoặc sau 7 ngày nếu chọn "Lúc khác"): nhắc tắt tối ưu hóa pin
  const BATT_KEY = 'clock.battLaterAt';
  function battLater() {
    try { localStorage.setItem(BATT_KEY, String(Date.now())); } catch {}
    hideAnimated($('#battery-sheet'), 'sheet');
  }
  function maybeShowBatterySheet() {
    if (!ClockBridge.isAndroid || ClockBridge.isIgnoringBatteryOptimizations()) return;
    try { const t = Number(localStorage.getItem(BATT_KEY) || 0); if (t && Date.now() - t < 7 * 86400_000) return; } catch {}
    $('#battery-sheet').hidden = false;
  }
  $('#batt-later').onclick = battLater;
  $('#batt-ok').onclick = () => { hideAnimated($('#battery-sheet'), 'sheet'); ClockBridge.requestIgnoreBatteryOptimizations(); };
  $('#battery-sheet').onclick = e => { if (e.target === $('#battery-sheet')) battLater(); };
  setTimeout(maybeShowBatterySheet, 1600);
  function closeSoundSourceSheet() { hideAnimated($('#sound-source-sheet'), 'sheet'); }
  // Cuộn tab Media Player xuống phần "Bài hát" (chừa chỗ cho thanh tìm kiếm dính ở trên)
  function mpScrollToTracks() {
    const sc = $('#sound-page .sound-scroll'), t = $('#mp-tr-title'), content = $('#mp-content');
    if (!sc || !t || t.hidden || !content || content.hidden) return;
    const stick = $('.mp-sticky');
    const top = sc.scrollTop + t.getBoundingClientRect().top - sc.getBoundingClientRect().top - (stick ? stick.offsetHeight : 0);
    sc.scrollTo({ top: Math.max(0, top), behavior: 'smooth' });
  }
  $('#sound-add-btn').onclick = () => {
    // Có ít nhất một bản Media Player khả dụng thì cho chọn nguồn; không thì mở chọn tệp luôn
    const hasStd = ClockBridge.isAndroid && ClockBridge.mpInstalled();
    const hasMd1 = mpMd1Available();
    if (!(hasStd || hasMd1)) { pickLocalSoundFile(); return; }
    const mpBtn = $('#sound-source-mp');
    const md1Btn = $('#sound-source-mp-md1');
    if (mpBtn) mpBtn.hidden = !hasStd;
    if (md1Btn) md1Btn.hidden = !hasMd1;
    ClockBridge.haptic('tick');
    $('#sound-source-sheet').hidden = false;
  };
  $('#sound-source-sheet').onclick = e => { if (e.target === $('#sound-source-sheet')) closeSoundSourceSheet(); };
  $('#sound-source-file').onclick = () => { closeSoundSourceSheet(); pickLocalSoundFile(); };
  $('#sound-source-mp').onclick = () => {
    closeSoundSourceSheet();
    switchSoundTab('media');
    setTimeout(mpScrollToTracks, 120);
  };
  const mpMd1SrcBtn = $('#sound-source-mp-md1');
  if (mpMd1SrcBtn) mpMd1SrcBtn.onclick = () => {
    closeSoundSourceSheet();
    switchSoundTab('media-md1');
    setTimeout(mpScrollToTracks, 120);
  };
  window.__onAndroidAudioPicked = item => {
    if (!item || !item.id) return;
    const nativeList = ClockBridge.listCustomAudios();
    customSounds = Array.isArray(nativeList) ? nativeList : [item, ...customSounds.filter(x => x.id !== item.id)];
    soundPickCurrent = item.id;
    if (soundPickCb) soundPickCb(item.id);
    renderSounds();
    playSoundById(item.id, 3000);
    toast(window.ClockI18n ? ClockI18n.t('toastAudioAdded', { name: item.name || '' }) : ('Đã thêm âm thanh: ' + (item.name || 'Âm thanh tuỳ chỉnh')));
  };
  window.__onAndroidAudioError = () => toast(window.ClockI18n ? ClockI18n.t('toastAudioError') : 'Không lưu được file âm thanh này');
  $('#sound-file-input').onchange = async e => {
    const f = e.target.files?.[0];
    if (!f) return;
    const id = 'custom_' + Date.now();
    const name = f.name.replace(/\.[^.]+$/, '');
    try {
      await saveAudioBlob(id, f);
      customSounds.unshift({ id, name });
      writeJson('clock-custom-sounds', customSounds);
      soundPickCurrent = id;
      if (soundPickCb) soundPickCb(id);
      renderSounds();
      playSoundById(id, 3000);
      toast(window.ClockI18n ? ClockI18n.t('toastAudioAdded', { name }) : ('Đã thêm âm thanh: ' + name));
    } catch {
      toast(window.ClockI18n ? ClockI18n.t('toastAudioError') : 'Không lưu được file âm thanh này');
    }
  };

  // --- SETTINGS ---
  function syncSettingsUI() {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    $('#st-silence-val').textContent = settings.silenceAfterMinutes ? `${settings.silenceAfterMinutes} ${tr('unitMin')}` : tr('never');
    $('#st-snooze-val').textContent = `${settings.snoozeMinutes} ${tr('unitMin')}`;
    $('#st-fade-val').textContent = settings.fadeInSeconds ? `${settings.fadeInSeconds} ${tr('unitSec')}` : tr('never');
    const vbMap = { volume: tr('volActionVolume'), snooze: tr('volActionSnooze'), dismiss: tr('volActionDismiss') };
    // Đang yêu cầu xác thực thì nút âm lượng bị khoá ở "điều chỉnh âm lượng" (giữ nguyên giá trị đã lưu để trả lại khi tắt)
    const volLocked = !!settings.requireAuthLock;
    $('#st-volbtn-btn').classList.toggle('locked', volLocked);
    $('#st-volbtn-btn').setAttribute('aria-disabled', volLocked ? 'true' : 'false');
    $('#st-volbtn-val').textContent = volLocked ? tr('stVolBtnLocked') : (vbMap[settings.volumeButtonAction] || tr('volActionVolume'));
    $('#st-weekstart-val').textContent = settings.weekStart === 0 ? tr('weekSun') : settings.weekStart === 6 ? tr('weekSat') : tr('weekMon');
    $('#st-clockstyle-val').textContent = settings.clockStyle === 'analog' ? tr('styleAnalog') : tr('styleDigital');
    $('#st-show-seconds').checked = !!settings.showSeconds;
    $('#st-auto-home').checked = !!settings.autoHomeClock;
    $('#st-home-tz-val').textContent = settings.homeTimezone;
    $('#st-timer-sound-val').textContent = soundName(settings.timerSound);
    $('#st-timer-fade-val').textContent = settings.timerFadeInSeconds ? `${settings.timerFadeInSeconds} ${tr('unitSec')}` : tr('never');
    $('#st-timer-vibrate').checked = !!settings.timerVibrate;
    $('#st-require-auth').checked = !!settings.requireAuthLock;

    const themeVal = $('#st-theme-val');
    if (themeVal) {
      const thKey = settings.theme === 'light' ? 'themeLight' : settings.theme === 'dark' ? 'themeDark' : 'themeSystem';
      themeVal.textContent = tr(thKey);
    }
    const dg = ClockBridge.getTimerDiag && ClockBridge.getTimerDiag();
    const dgEl = $('#st-timer-diag-val');
    if (dgEl) {
      if (dg && dg.end > 0 && dg.recv > 0) {
        const f = ms => (Math.round(ms / 100) / 10).toFixed(1) + ' ' + tr('unitSec');
        dgEl.textContent = dg.ring >= dg.recv
          ? (window.ClockI18n ? ClockI18n.t('diagLatency', { recv: f(dg.recv - dg.end), ring: f(dg.ring - dg.recv) }) : `Hệ thống báo trễ ${f(dg.recv - dg.end)}, chuông kêu thêm ${f(dg.ring - dg.recv)}`)
          : (window.ClockI18n ? ClockI18n.t('diagLatencyRecv', { recv: f(dg.recv - dg.end) }) : `Hệ thống báo trễ ${f(dg.recv - dg.end)}`);
      } else dgEl.textContent = tr('diagNoData');
    }
    $('#st-battery').checked = ClockBridge.isIgnoringBatteryOptimizations();
    $('#st-perm-fs-val').textContent = ClockBridge.hasFullScreenIntentPermission() ? tr('permGranted') : tr('permMissing');
    syncVolumeSliderFromAndroid();
  }

  // --- Low Alarm Volume Warning Card ---
  let lowVolDismissed = false;
  function syncLowVolumeCard() {
    const card = $('#low-vol-card');
    if (!card) return;
    let hiddenForever = false;
    try { hiddenForever = localStorage.getItem('clock-hide-low-vol') === '1'; } catch {}
    if (hiddenForever || lowVolDismissed) {
      card.hidden = true;
      return;
    }
    const max = Math.max(1, ClockBridge.getAlarmMaxVolume());
    const cur = ClockBridge.getAlarmVolume();
    card.hidden = (cur / max) >= 0.3;
  }
  const lowVolClose = $('#low-vol-close');
  if (lowVolClose) lowVolClose.onclick = () => {
    lowVolDismissed = true;
    $('#low-vol-card').hidden = true;
  };
  const lowVolHide = $('#low-vol-hide');
  if (lowVolHide) lowVolHide.onclick = () => {
    try { localStorage.setItem('clock-hide-low-vol', '1'); } catch {}
    $('#low-vol-card').hidden = true;
    toast(window.ClockI18n ? ClockI18n.t('toastLowVolHidden') : 'Đã ẩn cảnh báo âm lượng nhỏ');
  };
  const lowVolBoost = $('#low-vol-boost');
  if (lowVolBoost) lowVolBoost.onclick = () => {
    const max = Math.max(1, ClockBridge.getAlarmMaxVolume());
    const target = Math.max(1, Math.round(max * 0.8));
    ClockBridge.setAlarmVolume(target);
    syncVolumeSliderFromAndroid();
    $('#low-vol-card').hidden = true;
    const pct = Math.round((target / max) * 100);
    toast(window.ClockI18n ? ClockI18n.t('toastLowVolBoosted', { pct }) : `Đã tăng âm lượng báo thức lên ${pct}%`);
  };

  function paintVolumeSlider(cur, max) {
    // Vị trí núm trượt của input là (giá trị - min) / (max - min); vẽ theo đúng công thức đó để núm không bị nhảy
    const slider = $('#st-volume-slider');
    const mn = slider ? Number(slider.min) || 0 : 0;
    const span = Math.max(1, max - mn);
    const pct = Math.max(0, Math.min(1, (cur - mn) / span));
    const wrap = $('#st-volume-wrap');
    if (wrap) wrap.style.setProperty('--pct', String(pct));
    const dot = $('#st-volume-dot');
    if (dot) dot.hidden = pct >= 0.96;
    const pctEl = $('#st-volume-pct');
    if (pctEl) pctEl.textContent = `${Math.round(pct * 100)}%`;
  }
  function syncVolumeSliderFromAndroid() {
    const max = ClockBridge.getAlarmMaxVolume();
    const cur = ClockBridge.getAlarmVolume();
    const slider = $('#st-volume-slider');
    slider.min = String(ClockBridge.getAlarmMinVolume());
    slider.max = String(max);
    slider.value = String(cur);
    paintVolumeSlider(cur, max);
  }
  $('#st-volume-slider').oninput = e => {
    const v = Number(e.target.value);
    const max = Math.max(1, Number(e.target.max));
    paintVolumeSlider(v, max);
    ClockBridge.setAlarmVolume(v);
    syncLowVolumeCard();
  };

  // --- Android native callbacks ---
  window.__onAndroidAlarmVolume = (cur, max) => {
    const slider = $('#st-volume-slider');
    if (!slider) return;
    slider.min = String(ClockBridge.getAlarmMinVolume());
    slider.max = String(Math.max(1, max));
    slider.value = String(cur);
    paintVolumeSlider(cur, max);
    syncLowVolumeCard();
  };
  function syncNotifPermissionUI() {
    const granted = !ClockBridge.isAndroid || !ClockBridge.hasNotificationPermission || ClockBridge.hasNotificationPermission();
    ['#view-alarm', '#view-timer'].forEach(sel => {
      const view = $(sel);
      if (view) view.classList.toggle('no-notif-perm', !granted);
    });
    ['#notif-perm-overlay', '#timer-notif-perm-overlay'].forEach(sel => {
      const ov = $(sel);
      if (ov) ov.hidden = granted;
    });
  }
  ['#notif-perm-btn', '#timer-notif-perm-btn'].forEach(sel => {
    const btn = $(sel);
    if (btn) btn.onclick = () => {
      ClockBridge.haptic('tick');
      if (ClockBridge.openNotificationSettings) ClockBridge.openNotificationSettings();
    };
  });
  window.__syncRequireAuthFromNative = () => {
    try { settings = { ...settings, requireAuthLock: !!ClockBridge.getSettings().requireAuthLock }; } catch (e) {}
    syncSettingsUI();
  };
  window.__onAppResume = () => {
    window.__syncRequireAuthFromNative();
    applyTheme(settings.theme);
    if (window.ClockI18n) ClockI18n.applyDom(settings.language || 'system');
    pullNativeLiveState();
    renderAlarms();
    syncSettingsUI();
    syncLowVolumeCard();
    syncNotifPermissionUI();
  };
  window.__onAlarmChanged = () => {
    if (Date.now() < suppressAlarmRenderUntil) return;
    renderAlarms();
  };
  // Android hardware back -> lùi từng lớp trong WebView
  // ----- Dự đoán cử chỉ quay lại: lớp trên cùng co lại và dịch theo tay, thả tay thì đóng tiếp từ đúng trạng thái đó -----
  function backSurface() {
    const pick = (sel, kind, inner) => { const el = $(sel); return el && !el.hidden && !el.classList.contains('closing') ? { el, kind, tgt: inner ? el.querySelector(inner) : el } : null; };
    return pick('#c-dialog-overlay', 'dialog', '.c-dialog') || pick('#battery-sheet', 'sheet', '.c-sheet') || pick('#sound-source-sheet', 'sheet', '.c-sheet') || pick('#time-picker-overlay', 'dialog', '.c-dialog')
      || pick('#city-search-page', 'page') || pick('#sound-page', 'page') || pick('#alarm-sheet', 'sheet', '.c-sheet')
      || pick('#alarm-more-sheet', 'sheet', '.c-sheet') || pick('#timer-sheet', 'sheet', '.c-sheet') || pick('#settings-page', 'page');
  }
  let bk = null;
  // keepNoAnim: khi huỷ cử chỉ thì giữ `animation: none` đã đặt lúc bắt đầu; gỡ ra sẽ làm animation MỞ chạy lại.
  // Phần giữ lại được gỡ khi lớp đó đóng/ẩn (bkRelease).
  function bkClear(b, keepNoAnim) {
    if (!b) return;
    ['transform', 'transformOrigin', 'borderRadius', 'opacity', 'transition', 'willChange', 'animation', 'overflow'].filter(k => !(keepNoAnim && k === 'animation')).forEach(k => { b.tgt.style[k] = ''; b.el.style[k] = ''; });
    ['--bk-from', '--bk-dir', '--bk-op'].forEach(k => { b.tgt.style.removeProperty(k); b.el.style.removeProperty(k); });
  }
  function bkApply(b, p, edge) {
    const dir = edge === 1 ? -1 : 1;           // vuốt từ mép phải: nội dung dịch sang trái
    if (b.kind === 'page') {
      const x = dir * p * innerWidth * 0.07, sc = 1 - 0.1 * p;
      b.tgt.style.transform = `translateX(${x}px) scale(${sc})`;
      b.tgt.style.borderRadius = `${Math.round(32 * Math.min(1, p * 3))}px`;
      b.tgt.style.overflow = 'hidden';
    } else if (b.kind === 'sheet') {
      b.tgt.style.transform = `translateY(${p * 3}%) scale(${1 - 0.12 * p})`;   // thu nhỏ dần quanh đáy
      b.el.style.opacity = String(1 - 0.5 * p);
    } else {
      b.tgt.style.transform = `scale(${1 - 0.1 * p})`;
      b.tgt.style.opacity = String(1 - 0.35 * p);
    }
  }
  window.__backStart = edge => {
    bkClear(bk);
    const t = backSurface();
    bk = t ? { ...t, edge } : null;
    if (!bk) return;
    bk.tgt.style.transition = 'none'; bk.tgt.style.animation = 'none'; bk.tgt.style.willChange = 'transform, opacity';
    bk.tgt.style.transformOrigin = bk.kind === 'sheet' ? '50% 100%' : '50% 50%';
    if (bk.kind === 'sheet') bk.el.style.transition = 'none';
  };
  window.__backProg = (p, edge) => { if (bk) bkApply(bk, p, edge); };
  window.__backCancel = () => {
    const b = bk; bk = null;
    if (!b) return;
    b.tgt.style.transition = 'transform 0.25s cubic-bezier(0.2, 0.9, 0.25, 1), opacity 0.25s, border-radius 0.25s';
    b.el.style.transition = 'opacity 0.25s';
    b.tgt.style.transform = ''; b.tgt.style.opacity = ''; b.tgt.style.borderRadius = ''; b.el.style.opacity = '';
    setTimeout(() => bkClear(b, true), 280);
  };
  window.__backCommit = () => {
    const b = bk; bk = null;
    if (b) {
      // đóng tiếp từ đúng tư thế hiện tại (CSS .closing đọc --bk-from), hướng trượt theo mép vuốt
      const cs = b.tgt.style;
      const from = cs.transform || '';
      const op = cs.opacity || b.el.style.opacity || '';
      b.tgt.style.animation = ''; b.tgt.style.transition = '';
      if (from) b.tgt.style.setProperty('--bk-from', from);
      if (op) { b.tgt.style.setProperty('--bk-op', op); b.el.style.setProperty('--bk-op', op); }
      b.tgt.style.setProperty('--bk-dir', b.edge === 1 ? '-1' : '1');
      cs.transform = ''; cs.opacity = ''; b.el.style.opacity = ''; b.el.style.transition = '';
      setTimeout(() => bkClear(b), 400);
    }
    return window.__handleBack();
  };
  // Báo native khi có/không còn lớp để Back đóng (để hệ thống tự lo animation về Home ở màn hình chính)
  let backState = null;
  function syncBack() {
    const has = !!backSurface() || !$('#popup-menu').hidden || editMode || currentTab !== 'alarm';
    if (has !== backState) { backState = has; ClockBridge.setBackEnabled(has); }
  }
  window.__syncBack = syncBack;
  ['#popup-menu'].forEach(sel => {
    const el = $(sel);
    if (!el) return;
    Object.defineProperty(el, 'hidden', {
      configurable: true,
      get() { return this.hasAttribute('hidden'); },
      set(v) { if (v) this.setAttribute('hidden', ''); else this.removeAttribute('hidden'); syncBack(); },
    });
  });

  setTimeout(syncBack, 0);
  window.__handleBack = () => {
    if (!$('#c-dialog-overlay').hidden) { closeCustomDialog(); return true; }
    if (!$('#battery-sheet').hidden) { battLater(); return true; }
    if (!$('#sound-source-sheet').hidden) { closeSoundSourceSheet(); return true; }
    if (!$('#alarm-more-sheet').hidden) { hideAnimated($('#alarm-more-sheet'), 'sheet'); return true; }
    if (!$('#time-picker-overlay').hidden) { closeCustomTimePicker(); return true; }
    if (!$('#city-search-page').hidden) { closeCitySearchPage(); return true; }
    if (!$('#sound-page').hidden) { closeSoundPicker(); return true; }
    if (!$('#alarm-sheet').hidden) { closeAlarmSheet(); return true; }
    if (!$('#timer-sheet').hidden) { closeTimerSheet(); return true; }
    if (!$('#settings-page').hidden) { hideAnimated($('#settings-page'), 'page'); return true; }
    if (!$('#popup-menu').hidden) { $('#popup-menu').hidden = true; return true; }
    if (editMode) { setEditMode(false); return true; }
    if (currentTab !== 'alarm') { switchTab('alarm'); return true; }
    return false;
  };

  function openSettings() {
    syncSettingsUI();
    $('#settings-page').hidden = false;
    const sc = $('#settings-page .settings-scroll');
    if (sc) sc.scrollTop = 0;
  }
  $('#settings-back').onclick = () => hideAnimated($('#settings-page'), 'page');

  function applyLanguage(mode) {
    if (!window.ClockI18n) return;
    ClockI18n.applyDom(mode || 'system');
    const titleKey = { alarm: 'tabAlarm', world: 'tabWorldFull', timer: 'tabTimer', stopwatch: 'tabStopwatch' }[currentTab] || 'tabAlarm';
    const pt = $('#page-title');
    if (pt) pt.textContent = ClockI18n.t(titleKey);
    renderAlarms();
    renderSwControls();
    syncNotifPermissionUI();
  }

  function updateSetting(patch) {
    settings = { ...settings, ...patch };
    ClockBridge.saveSettings(settings);
    if (Object.prototype.hasOwnProperty.call(patch, 'theme')) applyTheme(settings.theme);
    if (Object.prototype.hasOwnProperty.call(patch, 'language')) {
      ClockBridge.setLanguage(settings.language);
      applyLanguage(settings.language);
    }
    syncSettingsUI();
    renderSheetDays();
    renderWorld();
  }

  $('#st-silence-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stSilence'), [
      ...[1, 5, 10, 15, 20, 25].map(v => ({ value: v, label: `${v} ${tr('unitMin')}` })),
      { value: 0, label: tr('never') },
    ], settings.silenceAfterMinutes, v => updateSetting({ silenceAfterMinutes: v }));
  };
  $('#st-snooze-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stSnooze'),
      Array.from({ length: 20 }, (_, i) => ({ value: i + 1, label: `${i + 1} ${tr('unitMin')}` })),
      settings.snoozeMinutes, v => updateSetting({ snoozeMinutes: v }));
  };
  $('#st-fade-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stFade'), [
      { value: 0, label: tr('never') }, { value: 5, label: `5 ${tr('unitSec')}` }, { value: 10, label: `10 ${tr('unitSec')}` }, { value: 30, label: `30 ${tr('unitSec')}` },
    ], settings.fadeInSeconds, v => updateSetting({ fadeInSeconds: v }));
  };
  $('#st-volbtn-btn').onclick = () => {
    if (settings.requireAuthLock) return;
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stVolBtn'), [
      { value: 'volume', label: tr('volActionVolume') }, { value: 'snooze', label: tr('volActionSnooze') }, { value: 'dismiss', label: tr('volActionDismiss') },
    ], settings.volumeButtonAction, v => updateSetting({ volumeButtonAction: v }));
  };
  $('#st-weekstart-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stWeekStart'), [
      { value: 1, label: tr('weekMon') }, { value: 6, label: tr('weekSat') }, { value: 0, label: tr('weekSun') },
    ], settings.weekStart, v => updateSetting({ weekStart: v }));
  };
  $('#st-clockstyle-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(tr('stClockStyle'), [
      { value: 'digital', label: tr('styleDigital') }, { value: 'analog', label: tr('styleAnalog') },
    ], settings.clockStyle, v => updateSetting({ clockStyle: v }));
  };
  $('#st-show-seconds').addEventListener('change', () => updateSetting({ showSeconds: $('#st-show-seconds').checked }));
  $('#st-auto-home').addEventListener('change', () => updateSetting({ autoHomeClock: $('#st-auto-home').checked }));
  $('#st-home-tz-btn').onclick = () => openTimezonePickerPage();
  $('#st-datetime-btn').onclick = () => ClockBridge.openDateTimeSettings();
  $('#st-timer-sound-btn').onclick = () => openSoundPicker(window.ClockI18n ? ClockI18n.t('stTimerSound') : 'Âm thanh hẹn giờ', settings.timerSound, id => updateSetting({ timerSound: id }), false);
  $('#st-timer-fade-btn').onclick = () => {
    const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
    openRadioDialog(`${tr('stFade')} (${tr('tabTimer')})`, [
      { value: 0, label: tr('never') }, { value: 5, label: `5 ${tr('unitSec')}` }, { value: 10, label: `10 ${tr('unitSec')}` },
    ], settings.timerFadeInSeconds, v => updateSetting({ timerFadeInSeconds: v }));
  };
  $('#st-timer-vibrate').addEventListener('change', () => updateSetting({ timerVibrate: $('#st-timer-vibrate').checked }));
  $('#st-require-auth').addEventListener('change', () => {
    const sw = $('#st-require-auth');
    if (sw.checked) {
      // Bật: hiện hộp thoại nhắc trước, chỉ bật thật khi người dùng đồng ý
      sw.checked = false;
      const tr = k => (window.ClockI18n ? ClockI18n.t(k) : k);
      const p = document.createElement('p');
      p.className = 'c-dialog-text';
      p.textContent = tr('stRequireAuthBody');
      openCustomDialog({
        title: tr('stRequireAuth'),
        bodyEl: p,
        actions: [
          { label: tr('cancel'), variant: 'tonal' },
          { label: tr('stRequireAuthEnable'), variant: 'primary', onClick: () => { sw.checked = true; updateSetting({ requireAuthLock: true }); } },
        ],
      });
      return;
    }
    // Tắt tính năng: phải xác thực 1 lần trước, nếu không thì giữ nguyên trạng thái bật
    sw.checked = true;
    const A = window.AndroidClock;
    if (!A || !A.confirmDeviceCredential) { sw.checked = false; updateSetting({ requireAuthLock: false }); return; }
    // Native tự tắt khi xác thực thành công; web chỉ đọc lại trạng thái từ native
    window.__credDone = () => window.__syncRequireAuthFromNative();
    try { A.confirmDeviceCredential('__credDone', (window.ClockI18n?.t?.('stRequireAuth') || 'Clock')); }
    catch (e) {
      // APK cũ chưa có hàm 2 tham số: thử bản 1 tham số, không được thì giữ nguyên trạng thái bật (không tắt vòng qua xác thực)
      try { A.confirmDeviceCredential('__credDone'); } catch (e2) { window.__credDone = null; }
    }
  });
  const stThemeBtn = $('#st-theme-btn');
  if (stThemeBtn) stThemeBtn.onclick = () => openRadioDialog(window.ClockI18n ? ClockI18n.t('stTheme') : 'Chủ đề', [
    { value: 'system', label: window.ClockI18n ? ClockI18n.t('themeSystem') : 'Hệ thống' },
    { value: 'light', label: window.ClockI18n ? ClockI18n.t('themeLight') : 'Sáng' },
    { value: 'dark', label: window.ClockI18n ? ClockI18n.t('themeDark') : 'Tối' },
  ], settings.theme || 'system', v => updateSetting({ theme: v }));
  const stLangBtn = $('#st-lang-btn');
  if (stLangBtn) stLangBtn.onclick = () => {
    const opts = window.ClockI18n
      ? ClockI18n.options().map(o => ({ value: o.id, label: o.label }))
      : [
          { value: 'system', label: 'Theo hệ thống' },
          { value: 'vi', label: 'Tiếng Việt' },
          { value: 'en', label: 'English' },
          { value: 'ja', label: '日本語' },
          { value: 'zh', label: '中文' },
          { value: 'ko', label: '한국어' },
        ];
    openRadioDialog(window.ClockI18n ? ClockI18n.t('stLanguage') : 'Ngôn ngữ', opts, settings.language || 'system', v => updateSetting({ language: v }));
  };
  $('#st-battery').addEventListener('change', () => {
    ClockBridge.requestIgnoreBatteryOptimizations();
    $('#st-battery').checked = ClockBridge.isIgnoringBatteryOptimizations();   // trạng thái thật cập nhật lại khi quay về app
  });
  $('#st-perm-fullscreen').onclick = () => ClockBridge.openFullScreenIntentSettings();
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
    const tr = (k, v) => (window.ClockI18n ? ClockI18n.t(k, v) : k);
    const curVer = ClockBridge.getAppVersion();
    $('#st-version-val').textContent = tr('updCurrent', { ver: curVer }) + (manual ? tr('updChecking') : '');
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
        $('#update-banner-title').textContent = tr('updFoundTitle', { tag: latestTag });
        $('#update-banner-desc').textContent = tr('updCurrent', { ver: curVer });
        $('#update-download-btn').onclick = () => ClockBridge.openExternalUrl(dlUrl);
        $('#st-version-val').textContent = tr('updFoundVal', { ver: curVer, tag: latestTag });
        if (manual) toast(tr('updFoundToast', { tag: latestTag }));
      } else {
        $('#update-dot').hidden = true;
        $('#update-banner').hidden = true;
        $('#st-version-val').textContent = tr('updLatestVal', { ver: curVer });
        if (manual) toast(tr('updLatestToast'));
      }
    } catch {
      $('#st-version-val').textContent = tr('updFailVal', { ver: curVer });
      if (manual) toast(tr('updFailToast'));
    }
  }

  // --- Main loop (world clock & background timer expiry fallback) ---
  setInterval(() => {
    if (currentTab === 'world') renderWorldClockTime();
    let finishedTimer = false;
    const nowMs = Date.now();
    timers.forEach(t => {
      if (t.expired) {
        t.remMs = t.endAt - nowMs;
        return;
      }
      if (!t.running) return;
      t.remMs = t.endAt - nowMs;
      if (t.remMs <= 0) {
        t.running = false;
        t.expired = true;
        finishedTimer = true;
        if (ClockBridge.triggerTimerAlert) ClockBridge.triggerTimerAlert(t.label, t.endAt);
        beepTimerDone();
        startWebTimerBeepLoop();
      }
    });
    if (finishedTimer) {
      saveTimers();
      if (currentTab === 'timer') renderTimers();
      syncTimerLiveNotif();
    }
  }, 500);

  // Init
  applyTheme(settings.theme);
  applyLanguage(settings.language || 'system');
  renderAlarms();
  syncLowVolumeCard();
  syncNotifPermissionUI();
  renderWorld();
  paintTimerInput();
  pullNativeLiveState();
  renderTimers();
  if (timers.length) syncTimerLiveNotif();
  renderSwControls();
  renderLaps();
  ensureSwLoop();
  setTimeout(() => checkForUpdates(false), 1500);

  // Cài đặt: thanh tiêu đề lớn thu nhỏ theo cuộn (chữ trượt lên cạnh nút Back)
  (function settingsCollapsingBar() {
    const page = $('#settings-page');
    const sc = page && page.querySelector('.settings-scroll');
    const bar = page && page.querySelector('.subpage-bar');
    const back = $('#settings-back');
    const h2 = bar && bar.querySelector('h2');
    if (!sc || !bar || !back || !h2) return;
    let measured = false, d = 60, raf = 0;
    function measure() {
      page.style.setProperty('--p', '0');
      const bt = bar.getBoundingClientRect().top;
      const h0 = bar.offsetHeight;
      const bb = back.getBoundingClientRect();
      const collapsed = (bb.bottom - bt) + 10;
      if (!h0 || !bb.height) { measured = false; return; } // trang chưa hiển thị/chưa dựng xong: đo lại lần sau
      d = Math.max(0, h0 - collapsed);
      const hc = h2.getBoundingClientRect();
      const ty = ((bb.top + bb.height / 2) - (hc.top + hc.height / 2)) + d;
      page.style.setProperty('--h0', h0 + 'px');
      page.style.setProperty('--d', d + 'px');
      page.style.setProperty('--ty', ty + 'px');
      measured = d > 8; // d quá nhỏ = đo sai (đang animation/chưa nạp font) → đo lại
    }
    function update() {
      raf = 0;
      if (!measured) measure();
      const p = d > 8 ? Math.min(1, Math.max(0, sc.scrollTop / d)) : 0;
      page.style.setProperty('--p', p.toFixed(3));
    }
    sc.addEventListener('scroll', () => { if (!raf) raf = requestAnimationFrame(update); }, { passive: true });
    new MutationObserver(() => { measured = false; if (!page.hidden) requestAnimationFrame(update); }).observe(page, { attributes: true, attributeFilter: ['hidden'] });
    window.addEventListener('resize', () => { measured = false; update(); });
    if (window.ResizeObserver) new ResizeObserver(() => { measured = false; }).observe(bar);
    if (document.fonts && document.fonts.ready) document.fonts.ready.then(() => { measured = false; });
  })();
})();
