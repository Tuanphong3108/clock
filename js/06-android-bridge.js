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
    { id: 1, hour: 6, minute: 0, days: 127, label: 'Giờ dậy', enabled: true, vibrate: true, isWakeup: true, sound: 'default' },
    { id: 2, hour: 13, minute: 30, days: 15, label: '', enabled: true, vibrate: true, sound: 'default' },
    { id: 3, hour: 14, minute: 0, days: 0, label: 'Chuông báo', enabled: false, vibrate: true, sound: 'default' },
  ]);
  let webNext = webAlarms.reduce((m, x) => Math.max(m, x.id || 0), 0) + 1;
  let webVol = Number(localStorage.getItem('clock-web-vol') || 80);

  window.Alarms = A ? {
    list: () => { try { return JSON.parse(A.list()); } catch { return []; } },
    save: a => A.save(JSON.stringify(a)),
    remove: id => A.remove(id),
    skip: id => { if (typeof A.skipAlarm === 'function') A.skipAlarm(id); },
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
    skip: (id, nextTriggerMs) => {
      webAlarms = webAlarms.map(x => {
        if (x.id !== id) return x;
        if (x.snoozeAt > Date.now()) return { ...x, snoozeAt: 0, enabled: x.days ? x.enabled : false };
        if (!x.days) return { ...x, enabled: false, skipUntil: 0 };
        return { ...x, skipUntil: (nextTriggerMs || Date.now()) + 1000 };
      });
      writeJson('clock-web-alarms', webAlarms);
    },
  };

  window.ClockBridge = {
    isAndroid: !!A,
    is24Hour: (() => {
      let v = true, t = 0;
      return () => {
        const n = Date.now();
        if (n - t < 3000) return v;
        t = n;
        try {
          if (A && typeof A.is24Hour === 'function') v = !!A.is24Hour();
          else v = !/AM|PM/i.test(new Intl.DateTimeFormat(navigator.language, { hour: 'numeric' }).format(new Date(2000, 0, 1, 15)));
        } catch { v = true; }
        return v;
      };
    })(),
    getSystemTimezone: () => {
      if (A && typeof A.getSystemTimezone === 'function') {
        try {
          const tz = String(A.getSystemTimezone() || '').trim();
          if (tz) return tz;
        } catch {}
      }
      try {
        const tz = String(Intl.DateTimeFormat().resolvedOptions().timeZone || '').trim();
        if (tz) return tz;
      } catch {}
      return 'Asia/Ho_Chi_Minh';
    },
    getSettings: () => {
      const sysTz = window.ClockBridge.getSystemTimezone();
      const def = {
        silenceAfterMinutes: 10,
        snoozeMinutes: 10,
        fadeInSeconds: 5,
        volumeButtonAction: 'volume',
        requireAuthLock: false,
        weekStart: 1,
        clockStyle: 'digital',
        showSeconds: true,
        autoHomeClock: false,
        homeTimezone: sysTz,
        timerSound: 'stock_oz',
        timerFadeInSeconds: 0,
        timerVibrate: false,
        theme: 'system',
        language: 'system',
      };
      const local = readJson('clock-settings', {});
      let native = {};
      if (A && typeof A.getSettings === 'function') {
        try { native = JSON.parse(A.getSettings()) || {}; } catch {}
      }
      const merged = { ...def, ...local, ...native };
      const hasSavedTz = !!(String(local.homeTimezone || '').trim() || String(native.homeTimezone || '').trim());
      if (!hasSavedTz) {
        merged.homeTimezone = sysTz;
        window.ClockBridge.saveSettings(merged);
      }
      return merged;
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
    getDynamicColorsForTheme: isDark => {
      if (A && typeof A.getDynamicColorsForTheme === 'function') {
        try { return JSON.parse(A.getDynamicColorsForTheme(!!isDark)); } catch {}
      }
      return {};
    },
    setTheme: mode => {
      if (A && typeof A.setTheme === 'function') {
        try { A.setTheme(String(mode || 'system')); } catch {}
      }
    },
    getSystemLanguage: () => {
      if (A && typeof A.getSystemLanguage === 'function') {
        try {
          const lang = String(A.getSystemLanguage() || '').trim();
          if (lang) return lang;
        } catch {}
      }
      return String(navigator.language || 'en').slice(0, 2);
    },
    setLanguage: lang => {
      if (A && typeof A.setLanguage === 'function') {
        try { A.setLanguage(String(lang || 'system')); } catch {}
      }
    },
    // Âm thanh tuỳ chỉnh (Android native: ACTION_OPEN_DOCUMENT + device-protected storage)
    pickCustomAudio: () => {
      if (A && typeof A.pickCustomAudio === 'function') { try { A.pickCustomAudio(); return true; } catch {} }
      return false;
    },
    listCustomAudios: () => {
      if (A && typeof A.listCustomAudios === 'function') {
        try { return JSON.parse(A.listCustomAudios()); } catch {}
      }
      return null;
    },
    deleteCustomAudio: id => {
      if (A && typeof A.deleteCustomAudio === 'function') { try { A.deleteCustomAudio(String(id)); } catch {} }
    },
    // Liên kết Media Player: thư viện bài/danh sách phát được chia sẻ (null nếu chưa cài / chưa mở / lỗi)
    mpLibrary: ed => {
      if (ed === 'md1') {
        if (A && typeof A.mpLibraryFor === 'function') {
          try { const j = String(A.mpLibraryFor('md1') || ''); return j ? JSON.parse(j) : null; } catch {}
        }
        return null;
      }
      if (A && typeof A.mpLibrary === 'function') {
        try { const j = String(A.mpLibrary() || ''); return j ? JSON.parse(j) : null; } catch {}
      }
      return null;
    },
    setBackEnabled: on => {
      if (A && typeof A.setBackEnabled === 'function') { try { A.setBackEnabled(!!on); } catch {} }
    },
    mpInstalled: () => {
      if (A && typeof A.mpInstalled === 'function') { try { return !!A.mpInstalled(); } catch {} }
      return true;
    },
    mpMd1Installed: () => {
      if (A && typeof A.mpMd1Installed === 'function') { try { return !!A.mpMd1Installed(); } catch {} }
      return false;
    },
    setMpShuffle: (id, on) => {
      if (A && typeof A.setMpShuffle === 'function') { try { A.setMpShuffle(String(id), !!on); return true; } catch {} }
      return false;
    },
    saveMpSource: (id, src) => {
      if (A && typeof A.saveMpSource === 'function') { try { A.saveMpSource(String(id), JSON.stringify(src)); return true; } catch {} }
      return false;
    },
    getMpSourceName: id => {
      if (A && typeof A.getMpSourceName === 'function') { try { return String(A.getMpSourceName(String(id)) || '').trim(); } catch {} }
      return '';
    },
    mpCoverUrl: (path, ed) => path ? 'https://appassets.androidplatform.net/__mpcover/?p=' + encodeURIComponent(String(path)) + (ed === 'md1' ? '&ed=md1' : '') : '',
    getDefaultSoundTitle: kind => {
      if (A && typeof A.getDefaultSoundTitle === 'function') {
        try { return String(A.getDefaultSoundTitle(String(kind || 'alarm')) || '').trim(); } catch {}
      }
      return '';
    },
    sndCoverUrl: id => id ? 'https://appassets.androidplatform.net/__sndcover/?s=' + encodeURIComponent(String(id)) : '',
    getDefaultSoundMeta: () => {
      if (A && typeof A.getDefaultSoundMeta === 'function') {
        try { return JSON.parse(A.getDefaultSoundMeta()); } catch {}
      }
      return null;
    },
    previewCustomAudio: id => {
      if (A && typeof A.previewCustomAudio === 'function') { try { A.previewCustomAudio(String(id)); return true; } catch {} }
      return false;
    },
    stopAudioPreview: () => {
      if (A && typeof A.stopAudioPreview === 'function') { try { A.stopAudioPreview(); } catch {} }
    },
    // Đồng bộ 2 chiều trạng thái Hẹn giờ & Bấm giờ với native SharedPreferences
    getTimersState: () => {
      if (A && typeof A.getTimersState === 'function') {
        try { return JSON.parse(A.getTimersState()); } catch { return null; }
      }
      return null;
    },
    saveTimersState: list => {
      const arr = Array.isArray(list) ? list : [];
      if (A && typeof A.saveTimersState === 'function') {
        try { A.saveTimersState(JSON.stringify(arr)); return true; } catch {}
      }
      return false;
    },
    getTimerDiag: () => {
      if (A && typeof A.getTimerDiag === 'function') { try { return JSON.parse(A.getTimerDiag()); } catch {} }
      return null;
    },
    getStopwatchState: () => {
      if (A && typeof A.getStopwatchState === 'function') {
        try { return JSON.parse(A.getStopwatchState()); } catch { return null; }
      }
      return null;
    },
    saveStopwatchState: state => {
      const o = state && typeof state === 'object' ? state : { running: false, startAt: 0, elapsed: 0, laps: [] };
      if (A && typeof A.saveStopwatchState === 'function') {
        try { A.saveStopwatchState(JSON.stringify(o)); return true; } catch {}
      }
      return false;
    },
    // Live Updates (Cảnh báo trực tiếp) cho Bấm giờ & Hẹn giờ
    updateStopwatchNotification: (running, baseEpochMs, elapsedMs) => {
      if (A && typeof A.updateStopwatchNotification === 'function') {
        try { A.updateStopwatchNotification(!!running, Math.round(baseEpochMs), Math.round(elapsedMs)); } catch {}
      }
    },
    cancelStopwatchNotification: () => {
      if (A && typeof A.cancelStopwatchNotification === 'function') {
        try { A.cancelStopwatchNotification(); } catch {}
      }
    },
    syncTimerNotifications: list => {
      const arr = Array.isArray(list) ? list : [];
      if (A && typeof A.syncTimerNotifications === 'function') {
        try { A.syncTimerNotifications(JSON.stringify(arr)); } catch {}
        return;
      }
      // Fallback cho APK cũ chỉ hỗ trợ 1 thông báo hẹn giờ
      if (arr.length > 0) {
        const first = arr[0];
        if (A && typeof A.updateTimerNotification === 'function') {
          try { A.updateTimerNotification(!!first.running, Math.round(first.endAt || 0), String(first.label || 'Hẹn giờ'), Math.round(first.remMs || 0)); } catch {}
        }
      } else if (A && typeof A.cancelTimerNotification === 'function') {
        try { A.cancelTimerNotification(); } catch {}
      }
    },
    updateTimerNotification: (running, endEpochMs, label, remainingMs) => {
      if (A && typeof A.updateTimerNotification === 'function') {
        try { A.updateTimerNotification(!!running, Math.round(endEpochMs), String(label || 'Hẹn giờ'), Math.round(remainingMs)); } catch {}
      }
    },
    cancelTimerNotification: () => {
      if (A && typeof A.cancelTimerNotification === 'function') {
        try { A.cancelTimerNotification(); } catch {}
      }
    },
    triggerTimerAlert: (label, endAt) => {
      if (A && typeof A.triggerTimerAlert === 'function') {
        try { A.triggerTimerAlert(String(label || 'Hết giờ hẹn!'), Math.round(endAt)); } catch {}
      }
    },
    stopTimerAlert: () => {
      if (A && typeof A.stopTimerAlert === 'function') {
        try { A.stopTimerAlert(); } catch {}
      }
    },
    getAlarmVolume: () => (A && typeof A.getAlarmVolume === 'function') ? A.getAlarmVolume() : webVol,
    getAlarmMinVolume: () => (A && typeof A.getAlarmMinVolume === 'function') ? A.getAlarmMinVolume() : 0,
    getAlarmMaxVolume: () => (A && typeof A.getAlarmMaxVolume === 'function') ? Math.max(1, A.getAlarmMaxVolume()) : 100,
    setAlarmVolume: v => {
      if (A && typeof A.setAlarmVolume === 'function') { A.setAlarmVolume(v); }
      else { webVol = v; try { localStorage.setItem('clock-web-vol', String(v)); } catch {} }
    },
    haptic: kind => {
      if (A && typeof A.haptic === 'function') { requestAnimationFrame(() => { try { A.haptic(kind); } catch {} }); }
    },
    isIgnoringBatteryOptimizations: () => (A && typeof A.isIgnoringBatteryOptimizations === 'function') ? !!A.isIgnoringBatteryOptimizations() : false,
    requestIgnoreBatteryOptimizations: () => A && A.requestIgnoreBatteryOptimizations && A.requestIgnoreBatteryOptimizations(),
    hasNotificationPermission: () => (A && typeof A.hasNotificationPermission === 'function') ? !!A.hasNotificationPermission() : true,
    openNotificationSettings: () => A && A.openNotificationSettings && A.openNotificationSettings(),
    hasFullScreenIntentPermission: () => (A && typeof A.hasFullScreenIntentPermission === 'function') ? A.hasFullScreenIntentPermission() : true,
    openFullScreenIntentSettings: () => A && A.openFullScreenIntentSettings && A.openFullScreenIntentSettings(),
    openDateTimeSettings: () => A && A.openDateTimeSettings && A.openDateTimeSettings(),
    getAppVersion: () => (A && typeof A.getAppVersion === 'function') ? A.getAppVersion() : '1.0.0',
    openExternalUrl: url => {
      if (A && A.openExternalUrl) A.openExternalUrl(url);
      else window.open(url, '_blank', 'noopener');
    },
  };
})();
