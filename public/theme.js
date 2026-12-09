(() => {
  const key = 'westprime:hub-theme';
  const modes = ['system', 'original', 'light', 'dark'];
  const dark = matchMedia('(prefers-color-scheme: dark)');
  const light = matchMedia('(prefers-color-scheme: light)');
  let mode = 'system';
  try {
    const stored = localStorage.getItem(key);
    if (modes.includes(stored)) mode = stored;
  } catch {}
  function apply() {
    const theme = mode === 'system' ? (dark.matches ? 'dark' : light.matches ? 'light' : 'original') : mode;
    document.documentElement.dataset.theme = theme;
    document.querySelector('meta[name="theme-color"]').content =
      {original:'#24445d', light:'#f2f6f8', dark:'#081321'}[theme];
  }
  apply();
  dark.addEventListener('change',apply);
  light.addEventListener('change',apply);
  document.addEventListener('DOMContentLoaded', () => {
    const picker = document.getElementById('hub-theme');
    picker.value = mode;
    picker.addEventListener('change', () => {
      mode = picker.value;
      try { localStorage.setItem(key,mode); } catch {}
      apply();
    });
  });
})();
