const $ = s => document.querySelector(s);
const DAYS = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];
let editing = null, mask = 0;
$('#web-note').hidden = !!window.AndroidClock;
const fmt = a => String(a.hour).padStart(2, '0') + ':' + String(a.minute).padStart(2, '0');
const describe = a => [a.label, a.days === 0 ? 'Một lần' : a.days === 127 ? 'Mỗi ngày' : DAYS.filter((_, i) => a.days >> i & 1).join(' '), a.days && a.skipHolidays ? 'bỏ qua lễ' : ''].filter(Boolean).join(' · ');
function render() {
  $('#list').replaceChildren(...Alarms.list().sort((a, b) => a.hour - b.hour || a.minute - b.minute).map(a => {
    const el = document.createElement('div');
    el.className = 'alarm' + (a.enabled ? ' on' : '');
    el.innerHTML = '<button class="open"><b></b><small></small></button><input type="checkbox" role="switch">';
    el.querySelector('b').textContent = fmt(a);
    el.querySelector('small').textContent = describe(a);
    el.querySelector('.open').onclick = () => open(a);
    const sw = el.querySelector('input');
    sw.checked = a.enabled;
    sw.onchange = () => { Alarms.save({ ...a, enabled: sw.checked }); render(); };
    return el;
  }));
}
function paintDays() {
  [...$('#days').children].forEach((b, i) => b.setAttribute('aria-pressed', !!(mask >> i & 1)));
}
DAYS.forEach((d, i) => {
  const b = document.createElement('button');
  b.type = 'button'; b.textContent = d;
  b.onclick = () => { mask ^= 1 << i; paintDays(); };
  $('#days').append(b);
});
function open(a) {
  editing = a; mask = a?.days ?? 0;
  $('#time').value = a ? fmt(a) : '06:00';
  $('#label').value = a?.label ?? '';
  $('#skip').checked = a?.skipHolidays ?? true;
  $('#del').hidden = !a;
  paintDays(); $('#editor').showModal();
}
$('#fab').onclick = () => open(null);
$('#cancel').onclick = () => $('#editor').close();
$('#del').onclick = () => { Alarms.remove(editing.id); $('#editor').close(); render(); };
$('#ok').onclick = () => {
  if (!$('#time').value) return;
  const [hour, minute] = $('#time').value.split(':').map(Number);
  if (!Alarms.save({ id: editing?.id ?? 0, hour, minute, days: mask, label: $('#label').value.trim(), skipHolidays: $('#skip').checked, enabled: true })) return alert('Không lưu được báo thức');
  $('#editor').close(); render();
};
document.addEventListener('visibilitychange', () => document.hidden || render());
render();
