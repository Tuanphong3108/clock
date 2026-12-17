// Trong app: gọi native. Trên web: mảng trong bộ nhớ để xem thử UI.
window.Alarms = window.AndroidClock ? {
  list: () => JSON.parse(AndroidClock.list()),
  save: a => AndroidClock.save(JSON.stringify(a)),
  remove: id => AndroidClock.remove(id),
} : (() => {
  let l = [], next = 1;
  return {
    list: () => structuredClone(l),
    save: a => { a.id ||= next++; l = l.filter(x => x.id !== a.id).concat(a); return true; },
    remove: id => { l = l.filter(x => x.id !== id); },
  };
})();
