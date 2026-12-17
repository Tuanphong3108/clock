// Bridge thống nhất giữa Web & Android native (fallback localStorage khi xem thử trên web)
(function () {
  const A = window.AndroidClock;
  const readJson = (k, def) => {
    try { return JSON.parse(localStorage.getItem(k) || 'null') ?? def; } catch { return def; }
  };
  const writeJson = (k, v) => {
    try { localStorage.setItem(k, JSON.stringify(v)); } catch {}
  };

  let webAlarms = readJson('clock-web-alarms', [
    { id: 1, hour: 6, minute: 0, days: 127, label: 'Giờ dậy', skipHolidays: true, enabled: true, vibrate: true, isWakeup: true, sound: 'default' },
    { id: 2, hour: 13, minute: 30, days: 15, label: '', skipHolidays: true, enabled: true, vibrate: true, sound: 'default' },
    { id: 3, hour: 14, minute: 0, days: 0, label: 'Chuông báo', skipHolidays: false, enabled: false, vibrate: true, sound: 'default' },
  ]);
  let webNext = webAlarms.reduce((m, x) => Math.max(m, x.id || 0), 0) + 1;
  let webVol = Number(localStorage.getItem('clock-web-vol') || 80);

  window.Alarms = A ? {
    list: () => { try { return JSON.parse(A.list()); } catch { return []; } },
    save: a => A.save(JSON.stringify(a)),
    remove: id => A.remove(id),
  } : {
    list: () => structuredClone(webAlarms),
    save: a => {
      if (!a.id) a.id = webNext++;
      webAlarms = webAlarms.filter(x => x.id !== a.id).concat(a);
      writeJson('clock-web-alarms', webAlarms);
      return true;
    },
    remove: id => {
      webAlarms = webAlarms.filter(x => x.id !== id);
      writeJson('clock-web-alarms', webAlarms);
    },
  };

  window.ClockBridge = {
    isAndroid: !!A,
    getSettings: () => {
      const def = {
        dismissMode: 'swipe',
        silenceAfterMinutes: 25,
        snoozeMinutes: 5,
        fadeInSeconds: 5,
        volumeButtonAction: 'volume',
        weekStart: 1,
        clockStyle: 'digital',
        showSeconds: true,
        autoHomeClock: false,
        homeTimezone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Ho_Chi_Minh',
        timerSound: 'default',
        timerFadeInSeconds: 0,
        timerVibrate: false,
      };
      const local = readJson('clock-settings', {});
      if (A && typeof A.getSettings === 'function') {
        try { return { ...def, ...local, ...JSON.parse(A.getSettings()) }; } catch {}
      }
      return { ...def, ...local };
    },
    saveSettings: s => {
      writeJson('clock-settings', s);
      if (A && typeof A.saveSettings === 'function') {
        try { A.saveSettings(JSON.stringify(s)); } catch {}
      }
    },
    getDynamicColors: () => {
      if (A && typeof A.getDynamicColors === 'function') {
        try { return JSON.parse(A.getDynamicColors()); } catch {}
      }
      return {};
    },
    getAlarmVolume: () => (A && typeof A.getAlarmVolume === 'function') ? A.getAlarmVolume() : webVol,
    getAlarmMaxVolume: () => (A && typeof A.getAlarmMaxVolume === 'function') ? Math.max(1, A.getAlarmMaxVolume()) : 100,
    setAlarmVolume: v => {
      if (A && typeof A.setAlarmVolume === 'function') { A.setAlarmVolume(v); }
      else { webVol = v; try { localStorage.setItem('clock-web-vol', String(v)); } catch {} }
    },
    haptic: kind => {
      if (A && typeof A.haptic === 'function') { try { A.haptic(kind); } catch {} }
    },
    hasFullScreenIntentPermission: () => (A && typeof A.hasFullScreenIntentPermission === 'function') ? A.hasFullScreenIntentPermission() : true,
    openFullScreenIntentSettings: () => A && A.openFullScreenIntentSettings && A.openFullScreenIntentSettings(),
    hasUsagePermission: () => (A && typeof A.hasUsagePermission === 'function') ? A.hasUsagePermission() : true,
    openUsageSettings: () => A && A.openUsageSettings && A.openUsageSettings(),
    getSleepUsageStats: () => {
      if (A && typeof A.getSleepUsageStats === 'function') {
        try { return JSON.parse(A.getSleepUsageStats()); } catch { return []; }
      }
      // Demo nhẹ trên web
      return [
        { dow: 3, minutes: 55, apps: [] },
        { dow: 4, minutes: 72, apps: [] },
        { dow: 5, minutes: 48, apps: [] },
        { dow: 6, minutes: 94, apps: [] },
        { dow: 0, minutes: 60, apps: [] },
        { dow: 1, minutes: 40, apps: [] },
        { dow: 2, minutes: 79, apps: [{ name: 'YouTube', minutes: 42 }, { name: 'Chrome', minutes: 25 }] },
      ];
    },
    hasCalendarPermission: () => (A && typeof A.hasCalendarPermission === 'function') ? A.hasCalendarPermission() : true,
    requestCalendarPermission: () => A && A.requestCalendarPermission && A.requestCalendarPermission(),
    getUpcomingEvents: () => {
      if (A && typeof A.getUpcomingEvents === 'function') {
        try { return JSON.parse(A.getUpcomingEvents()); } catch { return []; }
      }
      return [];
    },
    openCalendarApp: () => {
      if (A && A.openCalendarApp) A.openCalendarApp();
      else window.open('https://calendar.google.com', '_blank', 'noopener');
    },
    openDateTimeSettings: () => A && A.openDateTimeSettings && A.openDateTimeSettings(),
    getAppVersion: () => (A && typeof A.getAppVersion === 'function') ? A.getAppVersion() : '1.0.0',
    openExternalUrl: url => {
      if (A && A.openExternalUrl) A.openExternalUrl(url);
      else window.open(url, '_blank', 'noopener');
    },
  };
})();
