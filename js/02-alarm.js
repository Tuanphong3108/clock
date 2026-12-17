const $ = s => document.querySelector(s);
const DAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];
let editing = null, mask = 0;

$('#web-note').hidden = !!window.AndroidClock;

const fmt = a => String(a.hour).padStart(2, '0') + ':' + String(a.minute).padStart(2, '0');
const describe = a => [
  a.label,
  a.days === 0 ? 'Một lần' : a.days === 127 ? 'Mỗi ngày' : DAYS.filter((_, i) => a.days >> i & 1).join(' '),
  a.days && a.skipHolidays ? 'Bỏ qua lễ' : '',
].filter(Boolean).join(' · ');

function makeSwitch(checked, ariaLabel) {
  const sw = document.createElement('md-switch');
  sw.setAttribute('icons', '');
  sw.setAttribute('aria-label', ariaLabel);
  sw.selected = !!checked;
  const on = document.createElement('span');
  on.className = 'material-symbols-rounded';
  on.setAttribute('slot', 'on-icon');
  on.textContent = 'check';
  const off = document.createElement('span');
  off.className = 'material-symbols-rounded';
  off.setAttribute('slot', 'off-icon');
  off.textContent = 'close';
  sw.append(on, off);
  return sw;
}

function updateSummary(alarms) {
  const activeCount = alarms.filter(a => a.enabled).length;
  $('#empty').hidden = alarms.length > 0;
  $('#alarm-summary').textContent = alarms.length
    ? (activeCount ? `${activeCount}/${alarms.length} đang bật` : `${alarms.length} báo thức đã tắt`)
    : '';
}

function render() {
  const alarms = Alarms.list().sort((a, b) => a.hour - b.hour || a.minute - b.minute);
  updateSummary(alarms);

  $('#list').replaceChildren(...alarms.map((a, idx) => {
    const el = document.createElement('div');
    el.className = 'alarm' + (a.enabled ? ' on' : '');
    el.style.animationDelay = `${Math.min(idx, 8) * 35}ms`;

    const openBtn = document.createElement('button');
    openBtn.type = 'button';
    openBtn.className = 'open';
    const b = document.createElement('b');
    b.textContent = fmt(a);
    const small = document.createElement('small');
    small.textContent = describe(a);
    openBtn.append(b, small);
    openBtn.onclick = () => openEditor(a);

    const sw = makeSwitch(a.enabled, `Bật hoặc tắt báo thức ${fmt(a)}`);
    sw.addEventListener('change', () => {
      Alarms.save({ ...a, enabled: sw.selected });
      el.classList.toggle('on', sw.selected);
      updateSummary(Alarms.list());
    });

    el.append(openBtn, sw);
    return el;
  }));
}

function paintDays() {
  [...$('#days').children].forEach((b, i) => b.setAttribute('aria-pressed', !!(mask >> i & 1)));
}

DAYS.forEach((d, i) => {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = d;
  b.onclick = () => { mask ^= 1 << i; paintDays(); };
  $('#days').append(b);
});

function openEditor(a) {
  editing = a;
  mask = a?.days ?? 0;
  $('#editor-title').textContent = a ? 'Sửa báo thức' : 'Thêm báo thức';
  $('#time').value = a ? fmt(a) : '06:00';
  $('#label').value = a?.label ?? '';
  $('#skip').selected = a?.skipHolidays ?? true;
  $('#del').hidden = !a;
  paintDays();
  const dlg = $('#editor');
  if (typeof dlg.show === 'function') dlg.show();
  else dlg.open = true;
}

function closeEditor() {
  const dlg = $('#editor');
  if (typeof dlg.close === 'function') dlg.close();
  else dlg.open = false;
}

$('#fab').onclick = () => openEditor(null);
$('#cancel').onclick = closeEditor;
$('#del').onclick = () => {
  if (!editing) return;
  Alarms.remove(editing.id);
  closeEditor();
  render();
};
$('#ok').onclick = () => {
  const val = $('#time').value;
  if (!val) return;
  const [hour, minute] = val.split(':').map(Number);
  const ok = Alarms.save({
    id: editing?.id ?? 0,
    hour,
    minute,
    days: mask,
    label: ($('#label').value || '').trim(),
    skipHolidays: $('#skip').selected,
    enabled: true,
  });
  if (!ok) return alert('Không lưu được báo thức');
  closeEditor();
  render();
};

// Theme toggle (light / dark) matching music-player tokens
function syncThemeIcon() {
  const root = document.documentElement;
  const isLight = root.classList.contains('theme-light')
    || (!root.classList.contains('theme-dark') && window.matchMedia('(prefers-color-scheme: light)').matches);
  $('#theme-icon').textContent = isLight ? 'light_mode' : 'dark_mode';
  const meta = $('#theme-meta');
  if (meta) meta.setAttribute('content', isLight ? '#FEF7FF' : '#1C1B1F');
}

$('#theme-btn').onclick = () => {
  const root = document.documentElement;
  const isLight = root.classList.contains('theme-light')
    || (!root.classList.contains('theme-dark') && window.matchMedia('(prefers-color-scheme: light)').matches);
  const next = isLight ? 'dark' : 'light';
  root.classList.remove('theme-light', 'theme-dark');
  root.classList.add('theme-' + next);
  try { localStorage.setItem('clock-theme', next); } catch (e) {}
  syncThemeIcon();
};

window.matchMedia('(prefers-color-scheme: light)').addEventListener('change', syncThemeIcon);
document.addEventListener('visibilitychange', () => document.hidden || render());
syncThemeIcon();
render();
