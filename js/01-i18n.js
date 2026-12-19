// Localization engine for Clock web & Android UI (vi, en, ja, zh, ko + system)
(function () {
  const SUPPORTED = ['vi', 'en', 'ja', 'zh', 'ko'];

  const DICTS = {
    vi: {
      appTitle: 'Đồng hồ',
      tabAlarm: 'Chuông báo',
      tabWorld: 'Đồng hồ',
      tabWorldFull: 'Đồng hồ thế giới',
      tabTimer: 'Hẹn giờ',
      tabStopwatch: 'Bấm giờ',
      menuSettings: 'Cài đặt',
      menuUpdate: 'Kiểm tra cập nhật',
      settingsTitle: 'Cài đặt',
      groupAlarm: 'Chuông báo',
      groupWorld: 'Đồng hồ thế giới',
      groupTimer: 'Bộ hẹn giờ',
      groupAppearance: 'Giao diện',
      groupApp: 'Quyền & Ứng dụng',
      stSilence: 'Im lặng sau',
      stSnooze: 'Thời lượng báo lại',
      stVolume: 'Âm lượng chuông báo',
      stFade: 'Tăng dần âm lượng',
      stVolBtn: 'Nút âm lượng khi chuông báo đang kêu',
      stWeekStart: 'Tuần bắt đầu vào',
      stClockStyle: 'Kiểu',
      stShowSeconds: 'Hiển thị thời gian với số giây',
      stAutoHome: 'Đồng hồ chính tự động',
      stAutoHomeDesc: 'Tự động thêm đồng hồ múi giờ chính',
      stHomeTz: 'Múi giờ cho nhà riêng',
      stDateTime: 'Thay đổi ngày và giờ',
      stDateTimeDesc: 'Mở cài đặt hệ thống',
      stTimerSound: 'Âm thanh hẹn giờ',
      stTimerVibrate: 'Bộ hẹn giờ rung',
      stTheme: 'Chủ đề',
      stLanguage: 'Ngôn ngữ',
      stPermFs: 'Thông báo toàn màn hình khoá',
      stTimerDiag: 'Độ trễ hẹn giờ gần nhất',
      stCheckUpdate: 'Kiểm tra cập nhật',
      langSystem: 'Theo hệ thống',
      themeSystem: 'Hệ thống',
      themeLight: 'Sáng',
      themeDark: 'Tối',
      styleDigital: 'Đồng hồ số',
      styleAnalog: 'Đồng hồ kim',
      volActionVolume: 'Điều khiển âm lượng',
      volActionSnooze: 'Báo lại',
      volActionDismiss: 'Tắt',
      lowVolTitle: 'Âm lượng chuông báo nhỏ',
      lowVolDesc: 'Âm lượng chuông báo nhỏ nên bạn có thể không nghe thấy',
      lowVolHide: 'Không hiện lại',
      lowVolBoost: 'Tăng âm lượng',
      wakeupGroup: 'Giờ dậy',
      otherGroup: 'Khác',
      alarmEmptyTitle: 'Chưa có chuông báo',
      alarmEmptyDesc: 'Nhấn nút + để thêm báo thức mới',
      locationHeader: 'Vị trí',
      hours: 'Giờ',
      minutes: 'Phút',
      seconds: 'Giây',
      start: 'Bắt đầu',
      stop: 'Dừng',
      resume: 'Tiếp tục',
      reset: 'Đặt lại',
      lap: 'Vòng',
      edit: 'Chỉnh sửa',
      cancel: 'Huỷ',
      save: 'Lưu',
      done: 'Xong',
      del: 'Xoá',
      today: 'Hôm nay',
      dateHint: 'Hẹn báo thức',
      alarmLabel: 'Tên chuông báo',
      sound: 'Âm thanh',
      vibrate: 'Rung',
      pickTime: 'Chọn giờ',
      newTimer: 'Hẹn giờ mới',
      searchCity: 'Tìm kiếm thành phố',
      sameTime: 'Cùng giờ',
      homeTzTag: 'Múi giờ nhà',
      homePrefix: 'Nhà',
      soundTabSound: 'Âm thanh',
      soundAddNew: 'Thêm âm thanh mới',
      soundYourAudio: 'Âm thanh của bạn',
      soundSystemAudio: 'Âm thanh hệ thống',
      soundSourceTitle: 'Thêm âm thanh từ',
      soundSourceFile: 'Tệp từ máy',
      recommended: 'Đề xuất',
      updateTitle: 'Đã có bản cập nhật mới',
      updateDownload: 'Tải về',
      webNote: 'Bản web để xem thử UI. Chuông báo & quyền Android chỉ hoạt động đầy đủ trong app.',
      daysShort: ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'],
      never: 'Không bao giờ',
      unitMin: 'phút',
      unitSec: 'giây',
      unitHourShort: 'giờ',
      presetMin: 'ph',
      weekMon: 'Thứ hai',
      weekSat: 'Thứ bảy',
      weekSun: 'Chủ nhật',
      toastAudioAdded: 'Đã thêm âm thanh: {name}',
      toastAudioError: 'Không lưu được file âm thanh này',
      toastLowVolHidden: 'Đã ẩn cảnh báo âm lượng nhỏ',
      toastLowVolBoosted: 'Đã tăng âm lượng báo thức lên {pct}%',
      toastRangeNeedDay: 'Vui lòng chọn ít nhất một ngày báo trong tuần',
      toastCityAdded: 'Đã thêm {name} ({tz})',
      toastCityExists: '{name} đã có trong danh sách',
      toastHomeTzSet: 'Đã đặt múi giờ nhà: {tz}',
      toastTimerDone: 'Đã hết giờ hẹn!',
      permGranted: 'Đã cấp quyền',
      permMissing: 'Chưa cấp — nhấn để mở',
      diagNoData: 'Chưa có dữ liệu',
      diagLatency: 'Hệ thống báo trễ {recv}, chuông kêu thêm {ring}',
      diagLatencyRecv: 'Hệ thống báo trễ {recv}',
      updCurrent: 'Hiện tại: v{ver}',
      updChecking: ' (đang kiểm tra...)',
      updFoundTitle: 'Có bản mới {tag}',
      updFoundVal: 'Hiện tại: v{ver} · Có bản mới {tag}',
      updFoundToast: 'Đã tìm thấy bản cập nhật {tag}!',
      updLatestVal: 'v{ver} · Mới nhất',
      updLatestToast: 'Bạn đang dùng phiên bản mới nhất!',
      updFailVal: 'v{ver} · Không kiểm tra được',
      updFailToast: 'Không kiểm tra được cập nhật lúc này',
      cityEmptyNone: 'Không tìm thấy thành phố phù hợp',
      tzEmptyNone: 'Không tìm thấy múi giờ phù hợp',
      tzSelected: 'Đang chọn',
    },
    en: {
      appTitle: 'Clock',
      tabAlarm: 'Alarm',
      tabWorld: 'Clock',
      tabWorldFull: 'World clock',
      tabTimer: 'Timer',
      tabStopwatch: 'Stopwatch',
      menuSettings: 'Settings',
      menuUpdate: 'Check for updates',
      settingsTitle: 'Settings',
      groupAlarm: 'Alarms',
      groupWorld: 'Clock',
      groupTimer: 'Timers',
      groupAppearance: 'Appearance',
      groupApp: 'Permissions & App',
      stSilence: 'Silence after',
      stSnooze: 'Snooze length',
      stVolume: 'Alarm volume',
      stFade: 'Gradually increase volume',
      stVolBtn: 'Volume buttons',
      stWeekStart: 'Start week on',
      stClockStyle: 'Style',
      stShowSeconds: 'Display time with seconds',
      stAutoHome: 'Automatic home clock',
      stAutoHomeDesc: 'Automatically add home timezone clock',
      stHomeTz: 'Home time zone',
      stDateTime: 'Change date & time',
      stDateTimeDesc: 'Open system settings',
      stTimerSound: 'Timer sound',
      stTimerVibrate: 'Timer vibrate',
      stTheme: 'Theme',
      stLanguage: 'Language',
      stPermFs: 'Full-screen notifications',
      stTimerDiag: 'Latest timer latency',
      stCheckUpdate: 'Check for updates',
      langSystem: 'Follow system',
      themeSystem: 'System',
      themeLight: 'Light',
      themeDark: 'Dark',
      styleDigital: 'Digital',
      styleAnalog: 'Analog',
      volActionVolume: 'Control volume',
      volActionSnooze: 'Snooze',
      volActionDismiss: 'Dismiss',
      lowVolTitle: 'Alarm volume is low',
      lowVolDesc: 'Alarm volume is low, so you may not hear it',
      lowVolHide: "Don't show again",
      lowVolBoost: 'Turn up volume',
      wakeupGroup: 'Wake up',
      otherGroup: 'Other',
      alarmEmptyTitle: 'No alarms',
      alarmEmptyDesc: 'Tap + to add a new alarm',
      locationHeader: 'Locations',
      hours: 'Hours',
      minutes: 'Minutes',
      seconds: 'Seconds',
      start: 'Start',
      stop: 'Stop',
      resume: 'Resume',
      reset: 'Reset',
      lap: 'Lap',
      edit: 'Edit',
      cancel: 'Cancel',
      save: 'Save',
      done: 'Done',
      del: 'Delete',
      today: 'Today',
      dateHint: 'Schedule alarm',
      alarmLabel: 'Label',
      sound: 'Sound',
      vibrate: 'Vibrate',
      pickTime: 'Select time',
      newTimer: 'New timer',
      searchCity: 'Search for a city',
      sameTime: 'Same time',
      homeTzTag: 'Home time zone',
      homePrefix: 'Home',
      soundTabSound: 'Sounds',
      soundAddNew: 'Add new',
      soundYourAudio: 'Your sounds',
      soundSystemAudio: 'Device sounds',
      soundSourceTitle: 'Add sound from',
      soundSourceFile: 'Device file',
      recommended: 'Recommended',
      updateTitle: 'Update available',
      updateDownload: 'Download',
      webNote: 'Web preview mode. Alarms and Android permissions work fully in the app.',
      daysShort: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
      never: 'Never',
      unitMin: 'minutes',
      unitSec: 'seconds',
      unitHourShort: 'hrs',
      presetMin: 'm',
      weekMon: 'Monday',
      weekSat: 'Saturday',
      weekSun: 'Sunday',
      toastAudioAdded: 'Added sound: {name}',
      toastAudioError: 'Could not save this audio file',
      toastLowVolHidden: 'Low alarm volume warning hidden',
      toastLowVolBoosted: 'Alarm volume increased to {pct}%',
      toastRangeNeedDay: 'Please select at least one day of the week',
      toastCityAdded: 'Added {name} ({tz})',
      toastCityExists: '{name} is already in your list',
      toastHomeTzSet: 'Home time zone set: {tz}',
      toastTimerDone: "Time's up!",
      permGranted: 'Granted',
      permMissing: 'Not granted — tap to open',
      diagNoData: 'No data yet',
      diagLatency: 'System delayed {recv}, ringing took +{ring}',
      diagLatencyRecv: 'System delayed {recv}',
      updCurrent: 'Current: v{ver}',
      updChecking: ' (checking...)',
      updFoundTitle: 'New version {tag}',
      updFoundVal: 'Current: v{ver} · New: {tag}',
      updFoundToast: 'Update {tag} available!',
      updLatestVal: 'v{ver} · Up to date',
      updLatestToast: 'You are using the latest version!',
      updFailVal: 'v{ver} · Could not check',
      updFailToast: 'Could not check for updates right now',
      cityEmptyNone: 'No matching cities found',
      tzEmptyNone: 'No matching time zones found',
      tzSelected: 'Selected',
    },
    ja: {
      appTitle: '時計',
      tabAlarm: 'アラーム',
      tabWorld: '時計',
      tabWorldFull: '世界時計',
      tabTimer: 'タイマー',
      tabStopwatch: 'ストップウォッチ',
      menuSettings: '設定',
      menuUpdate: 'アップデートを確認',
      settingsTitle: '設定',
      groupAlarm: 'アラーム',
      groupWorld: '時計',
      groupTimer: 'タイマー',
      groupAppearance: '外観',
      groupApp: '権限とアプリ',
      stSilence: 'サイレントにするまでの時間',
      stSnooze: 'スヌーズの長さ',
      stVolume: 'アラームの音量',
      stFade: '音量を徐々に上げる',
      stVolBtn: '音量ボタン',
      stWeekStart: '週の開始曜日',
      stClockStyle: 'スタイル',
      stShowSeconds: '秒を表示',
      stAutoHome: '自宅の時計を自動表示',
      stAutoHomeDesc: '自宅のタイムゾーン時計を自動追加',
      stHomeTz: '自宅のタイムゾーン',
      stDateTime: '日付と時刻を変更',
      stDateTimeDesc: 'システム設定を開く',
      stTimerSound: 'タイマーのサウンド',
      stTimerVibrate: 'タイマーのバイブレーション',
      stTheme: 'テーマ',
      stLanguage: '言語',
      stPermFs: '全画面通知',
      stTimerDiag: '最新のタイマー遅延',
      stCheckUpdate: 'アップデートを確認',
      langSystem: 'システムに従う',
      themeSystem: 'システム',
      themeLight: 'ライト',
      themeDark: 'ダーク',
      styleDigital: 'デジタル',
      styleAnalog: 'アナログ',
      volActionVolume: '音量調節',
      volActionSnooze: 'スヌーズ',
      volActionDismiss: '停止',
      lowVolTitle: 'アラーム音量が小さくなっています',
      lowVolDesc: 'アラーム音が聞こえない可能性があります',
      lowVolHide: '今後表示しない',
      lowVolBoost: '音量を上げる',
      wakeupGroup: '起床',
      otherGroup: 'その他',
      alarmEmptyTitle: 'アラームはありません',
      alarmEmptyDesc: '+ ボタンで新しいアラームを追加',
      locationHeader: '地域',
      hours: '時間',
      minutes: '分',
      seconds: '秒',
      start: '開始',
      stop: '停止',
      resume: '再開',
      reset: 'リセット',
      lap: 'ラップ',
      edit: '編集',
      cancel: 'キャンセル',
      save: '保存',
      done: '完了',
      del: '削除',
      today: '今日',
      dateHint: '日付を指定',
      alarmLabel: 'ラベル',
      sound: 'サウンド',
      vibrate: 'バイブレーション',
      pickTime: '時刻を選択',
      newTimer: '新しいタイマー',
      searchCity: '都市を検索',
      sameTime: '同じ時刻',
      homeTzTag: '自宅のタイムゾーン',
      homePrefix: '自宅',
      soundTabSound: 'サウンド',
      soundAddNew: '新規追加',
      soundYourAudio: 'マイサウンド',
      soundSystemAudio: 'デバイスサウンド',
      soundSourceTitle: '追加元を選択',
      soundSourceFile: '端末のファイル',
      recommended: 'おすすめ',
      updateTitle: 'アップデートがあります',
      updateDownload: 'ダウンロード',
      webNote: 'Web プレビュー版です。アラームと権限はアプリ版で動作します。',
      daysShort: ['月', '火', '水', '木', '金', '土', '日'],
      never: 'なし',
      unitMin: '分',
      unitSec: '秒',
      unitHourShort: '時間',
      presetMin: '分',
      weekMon: '月曜日',
      weekSat: '土曜日',
      weekSun: '日曜日',
      toastAudioAdded: 'サウンドを追加しました: {name}',
      toastAudioError: 'この音声ファイルを保存できませんでした',
      toastLowVolHidden: '低音量警告を非表示にしました',
      toastLowVolBoosted: 'アラーム音量を {pct}% に上げました',
      toastRangeNeedDay: '曜日を1つ以上選択してください',
      toastCityAdded: '{name} ({tz}) を追加しました',
      toastCityExists: '{name} はすでに追加されています',
      toastHomeTzSet: '自宅のタイムゾーンを設定しました: {tz}',
      toastTimerDone: '時間です！',
      permGranted: '許可済み',
      permMissing: '未許可 — タップして開く',
      diagNoData: 'データなし',
      diagLatency: 'システム遅延 {recv}、鳴動まで +{ring}',
      diagLatencyRecv: 'システム遅延 {recv}',
      updCurrent: '現在: v{ver}',
      updChecking: ' (確認中...)',
      updFoundTitle: '新しいバージョン {tag}',
      updFoundVal: '現在: v{ver} · 最新: {tag}',
      updFoundToast: 'アップデート {tag} が利用可能です！',
      updLatestVal: 'v{ver} · 最新',
      updLatestToast: '最新バージョンを使用しています！',
      updFailVal: 'v{ver} · 確認できませんでした',
      updFailToast: '現在アップデートを確認できません',
      cityEmptyNone: '一致する都市が見つかりません',
      tzEmptyNone: '一致するタイムゾーンが見つかりません',
      tzSelected: '選択中',
    },
    zh: {
      appTitle: '时钟',
      tabAlarm: '闹钟',
      tabWorld: '时钟',
      tabWorldFull: '世界时钟',
      tabTimer: '计时器',
      tabStopwatch: '秒表',
      menuSettings: '设置',
      menuUpdate: '检查更新',
      settingsTitle: '设置',
      groupAlarm: '闹钟',
      groupWorld: '时钟',
      groupTimer: '计时器',
      groupAppearance: '外观',
      groupApp: '权限与应用',
      stSilence: '静音前响铃时长',
      stSnooze: '延后响铃时长',
      stVolume: '闹钟音量',
      stFade: '音量渐强',
      stVolBtn: '音量键功能',
      stWeekStart: '每周起始日',
      stClockStyle: '样式',
      stShowSeconds: '显示秒数',
      stAutoHome: '自动显示家乡时钟',
      stAutoHomeDesc: '自动添加家乡时区时钟',
      stHomeTz: '家乡时区',
      stDateTime: '更改日期和时间',
      stDateTimeDesc: '打开系统设置',
      stTimerSound: '计时器铃声',
      stTimerVibrate: '计时器振动',
      stTheme: '主题',
      stLanguage: '语言',
      stPermFs: '全屏通知权限',
      stTimerDiag: '最近计时器延迟',
      stCheckUpdate: '检查更新',
      langSystem: '跟随系统',
      themeSystem: '跟随系统',
      themeLight: '浅色',
      themeDark: '深色',
      styleDigital: '数字时钟',
      styleAnalog: '模拟时钟',
      volActionVolume: '调节音量',
      volActionSnooze: '稍后提醒',
      volActionDismiss: '关闭',
      lowVolTitle: '闹钟音量较低',
      lowVolDesc: '闹钟音量较低，您可能无法听到',
      lowVolHide: '不再提示',
      lowVolBoost: '调高音量',
      wakeupGroup: '起床',
      otherGroup: '其他',
      alarmEmptyTitle: '暂无闹钟',
      alarmEmptyDesc: '点击 + 添加新闹钟',
      locationHeader: '地点',
      hours: '时',
      minutes: '分',
      seconds: '秒',
      start: '开始',
      stop: '停止',
      resume: '继续',
      reset: '重置',
      lap: '计次',
      edit: '编辑',
      cancel: '取消',
      save: '保存',
      done: '完成',
      del: '删除',
      today: '今天',
      dateHint: '选择日期',
      alarmLabel: '标签',
      sound: '铃声',
      vibrate: '振动',
      pickTime: '选择时间',
      newTimer: '新建计时器',
      searchCity: '搜索城市',
      sameTime: '时间相同',
      homeTzTag: '家乡时区',
      homePrefix: '家乡',
      soundTabSound: '铃声',
      soundAddNew: '添加铃声',
      soundYourAudio: '你的铃声',
      soundSystemAudio: '系统铃声',
      soundSourceTitle: '添加铃声来源',
      soundSourceFile: '本地文件',
      recommended: '推荐',
      updateTitle: '发现新版本',
      updateDownload: '下载',
      webNote: '当前为网页预览版。闹钟与 Android 权限仅在应用内完整可用。',
      daysShort: ['一', '二', '三', '四', '五', '六', '日'],
      never: '从不',
      unitMin: '分钟',
      unitSec: '秒',
      unitHourShort: '小时',
      presetMin: '分',
      weekMon: '星期一',
      weekSat: '星期六',
      weekSun: '星期日',
      toastAudioAdded: '已添加铃声：{name}',
      toastAudioError: '无法保存此音频文件',
      toastLowVolHidden: '已隐藏低音量提醒',
      toastLowVolBoosted: '已将闹钟音量提高至 {pct}%',
      toastRangeNeedDay: '请至少选择一周中的一天',
      toastCityAdded: '已添加 {name} ({tz})',
      toastCityExists: '{name} 已在列表中',
      toastHomeTzSet: '已设置家乡时区：{tz}',
      toastTimerDone: '时间到！',
      permGranted: '已授权',
      permMissing: '未授权 — 点击打开',
      diagNoData: '暂无数据',
      diagLatency: '系统延迟 {recv}，响铃耗时 +{ring}',
      diagLatencyRecv: '系统延迟 {recv}',
      updCurrent: '当前：v{ver}',
      updChecking: '（检查中...）',
      updFoundTitle: '发现新版本 {tag}',
      updFoundVal: '当前：v{ver} · 新版本：{tag}',
      updFoundToast: '发现新版本 {tag}！',
      updLatestVal: 'v{ver} · 已是最新',
      updLatestToast: '您当前使用的是最新版本！',
      updFailVal: 'v{ver} · 检查失败',
      updFailToast: '暂时无法检查更新',
      cityEmptyNone: '未找到匹配的城市',
      tzEmptyNone: '未找到匹配的时区',
      tzSelected: '已选择',
    },
    ko: {
      appTitle: '시계',
      tabAlarm: '알람',
      tabWorld: '시계',
      tabWorldFull: '세계 시계',
      tabTimer: '타이머',
      tabStopwatch: '스톱워치',
      menuSettings: '설정',
      menuUpdate: '업데이트 확인',
      settingsTitle: '설정',
      groupAlarm: '알람',
      groupWorld: '시계',
      groupTimer: '타이머',
      groupAppearance: '화면',
      groupApp: '권한 및 앱',
      stSilence: '자동 무음 전환 시간',
      stSnooze: '다시 알림 간격',
      stVolume: '알람 음량',
      stFade: '점점 커지는 음량',
      stVolBtn: '음량 버튼 동작',
      stWeekStart: '한 주의 시작 요일',
      stClockStyle: '스타일',
      stShowSeconds: '초 단위 표시',
      stAutoHome: '자동 홈 시계',
      stAutoHomeDesc: '홈 시간대 시계 자동 추가',
      stHomeTz: '홈 시간대',
      stDateTime: '날짜 및 시간 변경',
      stDateTimeDesc: '시스템 설정 열기',
      stTimerSound: '타이머 소리',
      stTimerVibrate: '타이머 진동',
      stTheme: '테마',
      stLanguage: '언어',
      stPermFs: '전체 화면 알림',
      stTimerDiag: '최근 타이머 지연',
      stCheckUpdate: '업데이트 확인',
      langSystem: '시스템 설정 따름',
      themeSystem: '시스템',
      themeLight: '라이트',
      themeDark: '다크',
      styleDigital: '디지털',
      styleAnalog: '아날로그',
      volActionVolume: '음량 조절',
      volActionSnooze: '다시 알림',
      volActionDismiss: '해제',
      lowVolTitle: '알람 음량이 낮습니다',
      lowVolDesc: '알람 소리가 들리지 않을 수 있습니다',
      lowVolHide: '다시 표시 안 함',
      lowVolBoost: '음량 높이기',
      wakeupGroup: '기상',
      otherGroup: '기타',
      alarmEmptyTitle: '알람 없음',
      alarmEmptyDesc: '+ 버튼을 눌러 알람 추가',
      locationHeader: '위치',
      hours: '시간',
      minutes: '분',
      seconds: '초',
      start: '시작',
      stop: '중지',
      resume: '계속',
      reset: '초기화',
      lap: '구간 기록',
      edit: '편집',
      cancel: '취소',
      save: '저장',
      done: '완료',
      del: '삭제',
      today: '오늘',
      dateHint: '날짜 예약',
      alarmLabel: '라벨',
      sound: '소리',
      vibrate: '진동',
      pickTime: '시간 선택',
      newTimer: '새 타이머',
      searchCity: '도시 검색',
      sameTime: '동일한 시간',
      homeTzTag: '홈 시간대',
      homePrefix: '홈',
      soundTabSound: '소리',
      soundAddNew: '새로 추가',
      soundYourAudio: '내 소리',
      soundSystemAudio: '기기 소리',
      soundSourceTitle: '소리 추가',
      soundSourceFile: '기기 파일',
      recommended: '추천',
      updateTitle: '새 업데이트 있음',
      updateDownload: '다운로드',
      webNote: '웹 미리보기 버전입니다. 알람과 Android 권한은 앱에서 정상 작동합니다.',
      daysShort: ['월', '화', '수', '목', '금', '토', '일'],
      never: '안 함',
      unitMin: '분',
      unitSec: '초',
      unitHourShort: '시간',
      presetMin: '분',
      weekMon: '월요일',
      weekSat: '토요일',
      weekSun: '일요일',
      toastAudioAdded: '소리 추가됨: {name}',
      toastAudioError: '이 오디오 파일을 저장할 수 없습니다',
      toastLowVolHidden: '낮은 음량 경고를 숨겼습니다',
      toastLowVolBoosted: '알람 음량을 {pct}%로 높였습니다',
      toastRangeNeedDay: '요일을 하나 이상 선택하세요',
      toastCityAdded: '{name} ({tz}) 추가됨',
      toastCityExists: '{name}은(는) 이미 목록에 있습니다',
      toastHomeTzSet: '홈 시간대 설정됨: {tz}',
      toastTimerDone: '시간 종료!',
      permGranted: '허용됨',
      permMissing: '미허용 — 탭하여 열기',
      diagNoData: '데이터 없음',
      diagLatency: '시스템 지연 {recv}, 울림까지 +{ring}',
      diagLatencyRecv: '시스템 지연 {recv}',
      updCurrent: '현재: v{ver}',
      updChecking: ' (확인 중...)',
      updFoundTitle: '새 버전 {tag}',
      updFoundVal: '현재: v{ver} · 최신: {tag}',
      updFoundToast: '업데이트 {tag} 사용 가능!',
      updLatestVal: 'v{ver} · 최신 버전',
      updLatestToast: '최신 버전을 사용 중입니다!',
      updFailVal: 'v{ver} · 확인 불가',
      updFailToast: '지금 업데이트를 확인할 수 없습니다',
      cityEmptyNone: '일치하는 도시를 찾을 수 없습니다',
      tzEmptyNone: '일치하는 시간대를 찾을 수 없습니다',
      tzSelected: '선택됨',
    },
  };

  function resolveLang(mode) {
    const m = String(mode || 'system').trim().toLowerCase();
    if (SUPPORTED.includes(m)) return m;
    const raw = (window.ClockBridge && window.ClockBridge.getSystemLanguage)
      ? window.ClockBridge.getSystemLanguage()
      : (navigator.language || 'en');
    const code = String(raw || 'en').toLowerCase().slice(0, 2);
    return SUPPORTED.includes(code) ? code : 'en';
  }

  let currentMode = 'system';
  let currentLang = 'vi';

  function setText(sel, text) {
    const el = document.querySelector(sel);
    if (el && typeof text === 'string') el.textContent = text;
  }

  function setPlaceholder(sel, text) {
    const el = document.querySelector(sel);
    if (el && typeof text === 'string') el.placeholder = text;
  }

  function t(key, vars) {
    const d = DICTS[currentLang] || DICTS.en;
    let out = (key in d) ? d[key] : ((key in DICTS.vi) ? DICTS.vi[key] : key);
    if (vars && typeof out === 'string') {
      Object.keys(vars).forEach(k => {
        out = out.replaceAll(`{${k}}`, String(vars[k]));
      });
    }
    return out;
  }

  function langDisplayName(mode) {
    const m = String(mode || 'system').trim().toLowerCase();
    if (m === 'vi') return 'Tiếng Việt';
    if (m === 'en') return 'English';
    if (m === 'ja') return '日本語';
    if (m === 'zh') return '中文';
    if (m === 'ko') return '한국어';
    return t('langSystem');
  }

  function applyDom(mode) {
    currentMode = mode || 'system';
    currentLang = resolveLang(currentMode);
    document.documentElement.lang = currentLang;
    document.title = t('appTitle');

    setText('#loading-title', t('appTitle'));
    setText('#web-note > span:last-child', t('webNote'));
    setText('#update-banner-title', t('updateTitle'));
    setText('#update-download-btn', t('updateDownload'));

    setText('.nav-item[data-tab="alarm"] .nav-label', t('tabAlarm'));
    setText('.nav-item[data-tab="world"] .nav-label', t('tabWorld'));
    setText('.nav-item[data-tab="timer"] .nav-label', t('tabTimer'));
    setText('.nav-item[data-tab="stopwatch"] .nav-label', t('tabStopwatch'));

    const mSet = document.querySelector('#popup-menu button[data-action="settings"]');
    if (mSet) mSet.innerHTML = `<span class="material-symbols-rounded">settings</span> ${t('menuSettings')}`;
    const mUpd = document.querySelector('#popup-menu button[data-action="update"]');
    if (mUpd) mUpd.innerHTML = `<span class="material-symbols-rounded">system_update</span> ${t('menuUpdate')}`;

    setText('#low-vol-card h3', t('lowVolTitle'));
    setText('#low-vol-card p', t('lowVolDesc'));
    setText('#low-vol-hide', t('lowVolHide'));
    setText('#low-vol-boost', t('lowVolBoost'));
    setText('#wakeup-group .group-header span:last-child', t('wakeupGroup'));
    setText('#other-header span', t('otherGroup'));
    setText('#alarm-empty .empty-title', t('alarmEmptyTitle'));
    setText('#alarm-empty .empty-desc', t('alarmEmptyDesc'));
    setText('#view-world .group-header span', t('locationHeader'));

    const tCols = document.querySelectorAll('#timer-input-view .timer-col small');
    if (tCols.length === 3) {
      tCols[0].textContent = t('hours');
      tCols[1].textContent = t('minutes');
      tCols[2].textContent = t('seconds');
    }
    const presets = document.querySelectorAll('#timer-input-view .preset-chips .chip-btn');
    [1, 5, 10, 15].forEach((m, i) => {
      if (presets[i]) presets[i].textContent = `${m}${t('presetMin')}`;
    });
    setText('#timer-start-btn', t('start'));
    setText('#sw-reset-btn', t('reset'));
    setText('#sw-lap-btn', t('lap'));

    // Settings
    setText('#settings-page .subpage-bar h2', t('settingsTitle'));
    const stTitles = document.querySelectorAll('#settings-page .st-group-title');
    if (stTitles.length >= 5) {
      stTitles[0].textContent = t('groupAlarm');
      stTitles[1].textContent = t('groupWorld');
      stTitles[2].textContent = t('groupTimer');
      stTitles[3].textContent = t('groupAppearance');
      stTitles[4].textContent = t('groupApp');
    }
    setText('#st-silence-btn strong', t('stSilence'));
    setText('#st-snooze-btn strong', t('stSnooze'));
    setText('#settings-page .st-volume-head strong', t('stVolume'));
    setText('#st-fade-btn strong', t('stFade'));
    setText('#st-volbtn-btn strong', t('stVolBtn'));
    setText('#st-weekstart-btn strong', t('stWeekStart'));
    setText('#st-clockstyle-btn strong', t('stClockStyle'));
    const secRow = document.querySelector('#st-show-seconds')?.closest('.st-row')?.querySelector('strong');
    if (secRow) secRow.textContent = t('stShowSeconds');
    const autoRow = document.querySelector('#st-auto-home')?.closest('.st-row');
    if (autoRow) {
      const s = autoRow.querySelector('strong');
      const sp = autoRow.querySelector('div > span');
      if (s) s.textContent = t('stAutoHome');
      if (sp) sp.textContent = t('stAutoHomeDesc');
    }
    setText('#st-home-tz-btn strong', t('stHomeTz'));
    setText('#st-datetime-btn strong', t('stDateTime'));
    setText('#st-datetime-btn span', t('stDateTimeDesc'));
    setText('#st-timer-sound-btn strong', t('stTimerSound'));
    setText('#st-timer-fade-btn strong', t('stFade'));
    const tvRow = document.querySelector('#st-timer-vibrate')?.closest('.st-row')?.querySelector('strong');
    if (tvRow) tvRow.textContent = t('stTimerVibrate');
    setText('#st-theme-btn strong', t('stTheme'));
    setText('#st-lang-btn strong', t('stLanguage'));
    setText('#st-lang-val', langDisplayName(currentMode));
    setText('#st-perm-fullscreen strong', t('stPermFs'));
    setText('#st-timer-diag strong', t('stTimerDiag'));
    setText('#st-check-update strong', t('stCheckUpdate'));

    // Alarm sheet & dialogs
    setText('#sheet-edit-time', t('edit'));
    setText('#sheet-label-row .stack-label', t('alarmLabel'));
    setText('#sheet-sound-row .stack-label', t('sound'));
    const vibLbl = document.querySelector('#sheet-vibrate')?.closest('.stack-row')?.querySelector('.stack-label');
    if (vibLbl) vibLbl.textContent = t('vibrate');
    setText('#sheet-del', t('del'));
    setText('#sheet-cancel', t('cancel'));
    setText('#sheet-save', t('save'));
    setText('#tp-title', t('pickTime'));
    setText('#tp-cancel', t('cancel'));
    setText('#tp-ok', t('done'));
    const tpUnits = document.querySelectorAll('#time-picker-overlay .tp-unit small');
    if (tpUnits.length === 2) {
      tpUnits[0].textContent = t('hours');
      tpUnits[1].textContent = t('minutes');
    }
    setText('#timer-sheet-title', t('newTimer'));
    setPlaceholder('#city-search-input', t('searchCity'));
    setText('#city-search-empty-text', t('searchCity'));
    setText('.sound-tab[data-stab="sound"] > span:last-child', t('soundTabSound'));
    const soundTitles = document.querySelectorAll('#sound-tab-sound .st-group-title');
    if (soundTitles.length >= 2) {
      soundTitles[0].textContent = t('soundYourAudio');
      soundTitles[1].textContent = t('soundSystemAudio');
    }
    setText('#sound-add-btn .sound-name', t('soundAddNew'));
    setText('#sound-source-title', t('soundSourceTitle'));
    setText('#sound-source-file .sound-name', t('soundSourceFile'));
    const recPill = document.querySelector('#sound-source-mp .sound-pill');
    if (recPill) recPill.innerHTML = `<span class="material-symbols-rounded" aria-hidden="true">auto_awesome</span>${t('recommended')}`;
  }

  window.ClockI18n = {
    SUPPORTED,
    resolveLang,
    t,
    langDisplayName,
    applyDom,
    getLang: () => currentLang,
    getMode: () => currentMode,
    options: () => [
      { id: 'system', label: t('langSystem') },
      { id: 'vi', label: 'Tiếng Việt' },
      { id: 'en', label: 'English' },
      { id: 'ja', label: '日本語' },
      { id: 'zh', label: '中文' },
      { id: 'ko', label: '한국어' },
    ],
  };
})();
