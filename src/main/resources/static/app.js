// Base variables and session state tracking
const API = '/api';
let currentUser = null;
let typedText = '';
let allLiquids = [];
let hintToastTimer = null;
let inventoryItems = [];
let achievements = [];
let bookPage = 0;
const ITEMS_PER_PAGE = 6;

// Query selector helper shortcuts
const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => document.querySelectorAll(sel);

// Sound effects catalog configuration
const sounds = {
  key: new Audio('key.mp3'),
  space: new Audio('space.mp3'),
  keyboardOpen: new Audio('keyboard-open.mp3'),
  pour: new Audio('pour.mp3'),
  cupDrop: new Audio('cup-drop.mp3'),
  hint: new Audio('hint.mp3'),
  discovery: new Audio('discovery.ogg'),
  wrong: new Audio('wrong.ogg'),
  bookOpen: new Audio('book-open.ogg'),
  bookClose: new Audio('book-close.mp3')
};

sounds.pour.volume = 0.25;
sounds.hint.volume = 0.4;

/**
 * Triggers playback of a preloaded audio sample by name.
 */
function playSound(name) {
  try { sounds[name].currentTime = 0; sounds[name].play(); } catch(e) {}
}

const BREW_STEPS = [
  'Ставиться стаканчик...',
  'Подрібнюються інгредієнти...',
  'Нагрівається вода до 96\u00B0C...',
  'Змішуються компоненти...',
  'Збиваються вершки...',
  'Мелеться кава...',
  'Калібрується аномальний датчик...',
  'Синхронізуються виміри...',
  'Стабілізується температурний портал...',
  'Активується фільтр реальності...',
  'Збірка квантового екстракту...',
  'Налаштування молекулярної гармонії...',
  'Декантуються аномальні частинки...',
  'Ініціалізація субпросторового змішувача...',
  'Екстрагується сутність рідини...',
  'Згущується концентрат виміру...',
  'Транспонуються хвильові функції...',
  'Прокачується тиск у системі...',
  'Вирівнюється рівень ентропії...',
  'Фільтрується просторовий дистилят...'
];

const CATEGORY_PORTAL = {
  'Напої': 'Напоїв',
  'Їжа': 'Їжі',
  'Природні рідини': 'Природи',
  'Рідини тіла': 'Біоміру',
  'Хімічні речовини': 'Хімії'
};

const CATEGORY_CLASS_MAP = {
  'Напої': 'cat-drinks',
  'Їжа': 'cat-food',
  'Природні рідини': 'cat-nature',
  'Рідини тіла': 'cat-body',
  'Хімічні речовини': 'cat-chem'
};

/**
 * Toggles visibility of main application wrapper screen containers.
 */
function showScreen(id) {
  $$('.screen').forEach(s => s.classList.add('hidden'));
  $(`#${id}`).classList.remove('hidden');
}

/**
 * Displays error alerts on the authentication view layout.
 */
function showError(msg) {
  const el = $('#auth-error');
  el.textContent = msg;
  el.classList.remove('hidden');
  setTimeout(() => el.classList.add('hidden'), 4000);
}

/**
 * Updates text content and styles of the LED terminal display.
 */
function updateLed(text, status, isError, isPouring) {
  $('#led-text').textContent = text || '_';
  const statusEl = $('#led-status');
  statusEl.textContent = status || 'PRESS KEYBOARD';
  statusEl.className = 'led-status';
  if (isError) statusEl.classList.add('error');
  if (isPouring) statusEl.classList.add('pouring');
}

/**
 * Displays details of discovered anomaly in the pop-up modal.
 */
function showModal(name, fact, alreadyKnown, category) {
  $('#modal-title').textContent = name;
  const catEl = $('#modal-category');
  if (category && catEl) catEl.textContent = category;
  $('#modal-fact').textContent = fact;
  const dup = $('#modal-duplicate');
  if (alreadyKnown) {
    dup.classList.remove('hidden');
  } else {
    dup.classList.add('hidden');
  }
  $('#modal-overlay').classList.remove('hidden');
}

/**
 * Closes the anomaly details overlay modal.
 */
function hideModal() {
  $('#modal-overlay').classList.add('hidden');
}

/**
 * Animates the physical cup dropping and filling with liquid colors.
 */
function showCup(name, category) {
  const zone = $('#cup-zone');
  const fill = $('#cup-fill');
  const cupName = $('#cup-name');
  const cupCategory = $('#cup-category');

  fill.className = 'cup-fill';
  const catClass = CATEGORY_CLASS_MAP[category] || 'cat-drinks';
  fill.classList.add(catClass);

  cupName.textContent = name;
  cupCategory.textContent = category;

  zone.classList.remove('hidden');
  fill.style.animation = 'none';
  void fill.offsetWidth;
  fill.style.animation = '';
  playSound('cupDrop');
}

/**
 * Universal backend API call wrapper handling session timeouts.
 */
async function apiCall(endpoint, method, body) {
  const opts = {
    method,
    headers: { 'Content-Type': 'application/json' },
    credentials: 'same-origin'
  };
  if (body) opts.body = JSON.stringify(body);
  const res = await fetch(`${API}${endpoint}`, opts);
  if (res.status === 401) {
    handleSessionExpired();
    throw new Error('Session expired');
  }
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Unknown error');
  return data;
}

/**
 * Clean up state and redirect to auth screen when session cookies expire.
 */
function handleSessionExpired() {
  currentUser = null;
  showScreen('auth-screen');
  showError('Session expired. Please login again.');
}

/**
 * Displays a random undiscovered liquid hint in a toast notification.
 * Filters out liquids already present in the player's discovery inventory.
 */
function showRandomHint() {
  if (allLiquids.length === 0) return;

  // Build a set of already-discovered names for fast lookup
  const knownNames = new Set(inventoryItems.map(item => item.name));

  // Only hint at liquids the player hasn't discovered yet
  const undiscovered = allLiquids.filter(liq => !knownNames.has(liq.name));

  // If everything is discovered, show a congratulatory message
  if (undiscovered.length === 0) {
    const toast = $('#hint-toast');
    const toastText = $('#hint-toast-text');
    toastText.textContent = 'Ти відкрив усі рідини! Неймовірно!';
    toast.classList.remove('hidden');
    toast.style.animation = 'none';
    void toast.offsetWidth;
    toast.style.animation = '';
    if (hintToastTimer) clearTimeout(hintToastTimer);
    hintToastTimer = setTimeout(() => { toast.classList.add('hidden'); }, 7000);
    return;
  }

  const liquid = undiscovered[Math.floor(Math.random() * undiscovered.length)];
  const hint = liquid.hint || liquid.category || '???';
  const toast = $('#hint-toast');
  const toastText = $('#hint-toast-text');
  toastText.textContent = hint;
  toast.classList.remove('hidden');
  toast.style.animation = 'none';
  void toast.offsetWidth;
  toast.style.animation = '';
  if (hintToastTimer) clearTimeout(hintToastTimer);
  hintToastTimer = setTimeout(() => {
    toast.classList.add('hidden');
  }, 7000);
}

/**
 * Loads baseline undiscovered liquids for hint evaluations.
 */
async function loadLiquids() {
  try {
    allLiquids = await apiCall('/machine/liquids', 'GET');
  } catch(e) {
    console.error('Failed to load liquids:', e);
  }
}

/**
 * Loads history of user discoveries and resets Almanac view page.
 */
async function loadInventory() {
  if (!currentUser) return;
  try {
    inventoryItems = await apiCall('/user/me/inventory', 'GET');
    inventoryItems.sort((a, b) => a.name.localeCompare(b.name, 'uk'));
    $('#inv-count').textContent = inventoryItems.length;
    bookPage = 0;
    renderBookPage();
    loadAchievements();
  } catch(e) {
    console.error('Failed to load inventory:', e);
  }
}

/**
 * Syncs user achievements and updates status badges in Almanac.
 */
async function loadAchievements() {
  if (!currentUser) return;
  try {
    achievements = await apiCall('/user/me/achievements', 'GET');
    renderAchievements();
  } catch(e) {
    console.error('Failed to load achievements:', e);
  }
}

function renderAchievements() {
  const grid = $('#ach-grid');
  grid.innerHTML = '';
  achievements.forEach(ach => {
    const el = document.createElement('div');
    el.className = 'ach-item ' + (ach.unlocked ? 'unlocked' : 'locked');
    el.textContent = ach.unlocked ? '\u2605 ' + ach.name : ach.name;
    grid.appendChild(el);
  });
}

function showAchievementToast(name) {
  const toast = $('#ach-toast');
  const text = $('#ach-toast-text');
  text.textContent = name;
  toast.classList.remove('hidden');
  toast.style.animation = 'none';
  void toast.offsetWidth;
  toast.style.animation = '';
  setTimeout(() => toast.classList.add('hidden'), 5500);
}

/**
 * Renders discoveries in the Almanac panel according to current page index.
 */
function renderBookPage() {
  const grid = $('#book-pages');
  const total = inventoryItems.length;
  const totalPages = Math.max(1, Math.ceil(total / ITEMS_PER_PAGE));
  if (bookPage >= totalPages) bookPage = totalPages - 1;
  if (bookPage < 0) bookPage = 0;

  const start = bookPage * ITEMS_PER_PAGE;
  const pageItems = inventoryItems.slice(start, start + ITEMS_PER_PAGE);

  if (total === 0) {
    grid.innerHTML = '<p class="empty-msg">Empty...</p>';
  } else {
    grid.innerHTML = '';
    pageItems.forEach(item => {
      const entry = document.createElement('div');
      entry.className = 'book-entry';
      const nameEl = document.createElement('div');
      nameEl.className = 'book-entry-name';
      nameEl.textContent = item.name;
      const catEl = document.createElement('div');
      catEl.className = 'book-entry-cat';
      catEl.textContent = item.category || '';
      const factEl = document.createElement('div');
      factEl.className = 'book-entry-fact';
      factEl.textContent = item.fact;
      entry.appendChild(nameEl);
      entry.appendChild(catEl);
      entry.appendChild(factEl);
      grid.appendChild(entry);
    });
  }

  $('#book-page-ind').textContent = `${bookPage + 1} / ${totalPages}`;
  $('#book-prev').disabled = bookPage === 0;
  $('#book-next').disabled = bookPage >= totalPages - 1;
}

/**
 * Slide opens the Almanac panel and plays a page turn audio.
 */
function openBook() {
  playSound('bookOpen');
  $('#book-panel').classList.add('open');
  $('#book-tab').classList.add('hidden');
}

/**
 * Slide closes the Almanac panel and reveals the tab.
 */
function closeBook() {
  playSound('bookClose');
  $('#book-panel').classList.remove('open');
  setTimeout(() => {
    $('#book-tab').classList.remove('hidden');
  }, 400);
}

/**
 * Synchronizes typed text display box and LED screen status.
 */
function updateTypedDisplay() {
  $('#typed-display').textContent = typedText;
  updateLed(typedText || '_', typedText ? 'TYPING...' : 'PRESS KEYBOARD');
}

/**
 * Resets buffer and opens virtual typewriter dialog window.
 */
function openKeyboardModal() {
  typedText = '';
  updateTypedDisplay();
  playSound('keyboardOpen');
  $('#keyboard-modal').classList.remove('hidden');
}

/**
 * Closes virtual keyboard overlay.
 */
function closeKeyboardModal() {
  $('#keyboard-modal').classList.add('hidden');
  typedText = '';
}

/**
 * Shuffles and selects random steps for the brewing simulator.
 */
function pickBrewSteps(count) {
  const shuffled = [...BREW_STEPS].sort(() => Math.random() - 0.5);
  return shuffled.slice(0, count);
}

/**
 * Runs the step-by-step progress simulation loading overlay during drink brewing.
 */
function showBrewing(category) {
  return new Promise(resolve => {
    const overlay = $('#brew-overlay');
    const stepText = $('#brew-step-text');
    const progressBar = $('#brew-progress-bar');

    overlay.classList.remove('hidden');
    progressBar.style.width = '0%';

    const steps = pickBrewSteps(4);
    const portalTarget = CATEGORY_PORTAL[category] || 'Невідомого';
    steps.push(`\u0412\u0456\u0434\u043A\u0440\u0438\u0432\u0430\u0454\u0442\u044C\u0441\u044F \u043F\u043E\u0440\u0442\u0430\u043B \u0443 \u0432\u0438\u043C\u0456\u0440 ${portalTarget}...`);
    steps.push('\u041D\u0430\u043F\u0456\u0439 \u0433\u043E\u0442\u043E\u0432\u0438\u0439!');

    const totalSteps = steps.length;
    let current = 0;

    function nextStep() {
      if (current >= totalSteps) {
        overlay.classList.add('hidden');
        resolve();
        return;
      }
      stepText.textContent = steps[current];
      progressBar.style.width = `${((current + 1) / totalSteps) * 100}%`;
      current++;
      setTimeout(nextStep, 900);
    }

    nextStep();
  });
}

let brewAbort = false;

/**
 * Initiates drink pouring request:
 * 1. Checks validation with backend API first.
 * 2. If valid, triggers dispenser glow and plays cup drop and brew animations.
 * 3. Shows details modal, updates user inventory list and handles unlocked achievements toasts.
 */
async function submitPour() {
  if (!typedText.trim()) {
    updateLed('_', 'ENTER A NAME!', true);
    playSound('wrong');
    return;
  }
  if (!currentUser) return;

  const drinkName = typedText.trim();
  closeKeyboardModal();
  updateLed(drinkName, 'CHECKING...', false, true);

  $('#cup-zone').classList.add('hidden');

  brewAbort = false;

  // Call API first and wait for result
  let apiResult;
  try {
    apiResult = await apiCall('/machine/pour', 'POST', { name: drinkName });
  } catch (e) {
    if (e.message === 'Session expired') return;
    apiResult = { error: e.message };
  }

  // If error — immediately show error, no brewing animation
  if (apiResult && apiResult.error) {
    playSound('wrong');
    updateLed(drinkName, apiResult.error, true);
    setTimeout(() => updateLed('_', 'PRESS KEYBOARD'), 3000);
    return;
  }

  if (!apiResult) {
    playSound('wrong');
    updateLed(drinkName, 'Unknown error', true);
    setTimeout(() => updateLed('_', 'PRESS KEYBOARD'), 3000);
    return;
  }

  // Success — now play brewing animation
  updateLed(drinkName, 'POURING...', false, true);

  const glow = $('#dispenser-glow');
  glow.classList.remove('pour');
  void glow.offsetWidth;
  glow.classList.add('pour');

  playSound('pour');

  await showBrewing(apiResult.category || '');

  sounds.pour.pause();
  sounds.pour.currentTime = 0;

  const result = apiResult;

  if (result.alreadyKnown) {
    playSound('wrong');
  } else {
    playSound('discovery');
  }

  updateLed(result.name, 'DONE!', false);
  showCup(result.name, result.category);

  setTimeout(() => {
    showModal(result.name, result.fact, result.alreadyKnown, result.category);
  }, 800);

  setTimeout(() => updateLed('_', 'PRESS KEYBOARD'), 2500);
  loadInventory();

  if (result.newAchievements && result.newAchievements.length > 0) {
    result.newAchievements.forEach((ach, i) => {
      setTimeout(() => showAchievementToast(ach), 1500 + i * 1500);
    });
  }
}

/**
 * Handles virtual keyboard key clicks to append character.
 */
function handleKbChar(char) {
  if (char === ' ') {
    playSound('space');
  } else {
    playSound('key');
  }
  typedText += char;
  updateTypedDisplay();
}

/**
 * Handles backspace action deleting last character.
 */
function handleKbBack() {
  playSound('key');
  typedText = typedText.slice(0, -1);
  updateTypedDisplay();
}

/**
 * Clears typewriter input buffer.
 */
function handleKbClear() {
  playSound('key');
  typedText = '';
  updateTypedDisplay();
}

// ===== AUTH LOGIC =====

$$('.tab-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    $$('.tab-btn').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    const tab = btn.dataset.tab;
    $('#login-form').classList.toggle('hidden', tab !== 'login');
    $('#register-form').classList.toggle('hidden', tab !== 'register');
    $('#auth-error').classList.add('hidden');
  });
});

$('#login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const username = $('#login-username').value.trim();
  const password = $('#login-password').value;
  try {
    const res = await apiCall('/auth/login', 'POST', { username, password });
    currentUser = { username: res.username };
    onLogin();
  } catch(err) {
    playSound('wrong');
    showError(err.message);
  }
});

$('#register-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const username = $('#reg-username').value.trim();
  const password = $('#reg-password').value;
  try {
    const res = await apiCall('/auth/register', 'POST', { username, password });
    currentUser = { username: res.username };
    onLogin();
  } catch(err) {
    playSound('wrong');
    showError(err.message);
  }
});

function onLogin() {
  $('#user-display').textContent = '\u2605 ' + currentUser.username;
  showScreen('machine-screen');
  updateLed('_', 'PRESS KEYBOARD');
  loadLiquids();
  loadInventory();
}

$('#logout-btn').addEventListener('click', async () => {
  try {
    await fetch(`${API}/auth/logout`, { method: 'POST', credentials: 'same-origin' });
  } catch(e) {}
  currentUser = null;
  closeBook();
  showScreen('auth-screen');
  $('#login-username').value = '';
  $('#login-password').value = '';
  $('#reg-username').value = '';
  $('#reg-password').value = '';
});

// ===== HINT BUTTON =====

$('#hint-btn').addEventListener('click', () => {
  playSound('hint');
  showRandomHint();
});

// ===== KEYBOARD BUTTON ON MACHINE =====

$('#keyboard-btn').addEventListener('click', () => {
  playSound('key');
  openKeyboardModal();
});

// ===== VIRTUAL KEYBOARD =====

$$('.kb-key[data-char]').forEach(btn => {
  btn.addEventListener('click', () => handleKbChar(btn.dataset.char));
});

$$('.kb-key[data-action]').forEach(btn => {
  btn.addEventListener('click', () => {
    const action = btn.dataset.action;
    if (action === 'back') handleKbBack();
    else if (action === 'clear') handleKbClear();
    else if (action === 'submit') submitPour();
  });
});

$('#keyboard-modal-close').addEventListener('click', closeKeyboardModal);

$('#keyboard-modal').addEventListener('click', (e) => {
  if (e.target === $('#keyboard-modal')) closeKeyboardModal();
});

document.addEventListener('keydown', (e) => {
  if ($('#keyboard-modal').classList.contains('hidden')) return;

  if (e.key === 'Escape') {
    closeKeyboardModal();
    return;
  }

  if (e.key === 'Enter') {
    submitPour();
    return;
  }

  if (e.key === 'Backspace') {
    e.preventDefault();
    handleKbBack();
    return;
  }

  if (e.key.length === 1 && !e.ctrlKey && !e.metaKey) {
    e.preventDefault();
    handleKbChar(e.key.toUpperCase());
  }
});

// ===== RESULT MODAL =====

$('#modal-close').addEventListener('click', hideModal);
$('#modal-overlay').addEventListener('click', (e) => {
  if (e.target === $('#modal-overlay')) hideModal();
});

// ===== BOOK PANEL =====

$('#book-tab').addEventListener('click', openBook);
$('#book-close-btn').addEventListener('click', closeBook);

$('#book-prev').addEventListener('click', () => {
  if (bookPage > 0) {
    bookPage--;
    renderBookPage();
  }
});

$('#book-next').addEventListener('click', () => {
  const totalPages = Math.max(1, Math.ceil(inventoryItems.length / ITEMS_PER_PAGE));
  if (bookPage < totalPages - 1) {
    bookPage++;
    renderBookPage();
  }
});

// ===== THEME TOGGLE =====

/**
 * Retrieves the saved visual theme preference (defaulting to dark theme).
 */
function getTheme() {
  return localStorage.getItem('acm-theme') || 'dark';
}

/**
 * Applies the visual theme data attribute on root HTML node.
 */
function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  localStorage.setItem('acm-theme', theme);
}

/**
 * Toggles current active theme state.
 */
function toggleTheme() {
  const current = getTheme();
  const next = current === 'dark' ? 'light' : 'dark';
  applyTheme(next);
}

// Apply saved theme on page load
applyTheme(getTheme());

// Both toggle buttons do the same thing
$('#auth-theme-toggle').addEventListener('click', toggleTheme);
$('#machine-theme-toggle').addEventListener('click', toggleTheme);
