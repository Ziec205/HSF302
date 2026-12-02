// Morning Leaf Cafe – generates every screen of the HSF302 group project in Figma.
// Run: Figma Desktop > Plugins > Development > Import plugin from manifest... > choose manifest.json,
// then Plugins > Development > Morning Leaf Cafe Screens.

// ---------------------------------------------------------------- design tokens
const C = {
  forest: '#118B50', sage: '#5DB996', lime: '#E3F0AF', cream: '#FBF6E9',
  primary: '#006D3C', onPrimary: '#FFFFFF', primaryContainer: '#C2FFD1',
  surface: '#FFFFFF', surfaceLow: '#FBF6E9', surfaceMid: '#F5F0E4', surfaceHigh: '#E7E2D6',
  onSurface: '#1D1C14', onSurfaceVariant: '#49473E', outline: '#7A776D', outlineVariant: '#E7E2D6',
  warning: '#B45309', warningBg: '#FEF3C7', error: '#BA1A1A', errorBg: '#FFDAD6', info: '#1D4ED8', infoBg: '#DBEAFE',
};

const FONT_WANTED = {
  display: { family: 'Alata', style: 'Regular' },
  body: { family: 'Instrument Sans', style: 'Regular' },
  bodyBold: { family: 'Instrument Sans', style: 'SemiBold' },
  mono: { family: 'Spline Sans Mono', style: 'Medium' },
};
const FONT_FALLBACK = {
  display: { family: 'Inter', style: 'Bold' },
  body: { family: 'Inter', style: 'Regular' },
  bodyBold: { family: 'Inter', style: 'Semi Bold' },
  mono: { family: 'Roboto Mono', style: 'Medium' },
};
const FONT = {};
const STRETCH = new WeakSet();
const GROW = new WeakSet();

const TYPE = {
  displayLg: ['display', 48, 56], headlineLg: ['display', 36, 44], headlineMd: ['display', 24, 30], headlineSm: ['display', 20, 26],
  titleLg: ['bodyBold', 18, 24], titleMd: ['bodyBold', 16, 22], bodyLg: ['body', 16, 24], bodyMd: ['body', 14, 20],
  labelLg: ['bodyBold', 14, 20], labelMd: ['bodyBold', 12, 16], labelSm: ['body', 11, 14], monoMd: ['mono', 14, 20], monoLg: ['mono', 20, 26],
};

const W = 1440;      // screen width
const INNER = 1280;  // max-w-7xl container

// ---------------------------------------------------------------- helpers
function rgb(hex) {
  const n = parseInt(hex.replace('#', ''), 16);
  return { r: ((n >> 16) & 255) / 255, g: ((n >> 8) & 255) / 255, b: (n & 255) / 255 };
}
function fill(hex) { return [{ type: 'SOLID', color: rgb(hex) }]; }

async function loadFonts() {
  for (const key of Object.keys(FONT_WANTED)) {
    try {
      await figma.loadFontAsync(FONT_WANTED[key]);
      FONT[key] = FONT_WANTED[key];
    } catch (e) {
      try {
        await figma.loadFontAsync(FONT_FALLBACK[key]);
        FONT[key] = FONT_FALLBACK[key];
      } catch (e2) {
        await figma.loadFontAsync({ family: 'Inter', style: 'Regular' });
        FONT[key] = { family: 'Inter', style: 'Regular' };
      }
    }
  }
}

/** Auto-layout frame. o: dir, gap, pad [t,r,b,l] | number, bg, radius, stroke, w, h, align, justify, grow, stretch, name */
function box(o, children) {
  const f = figma.createFrame();
  f.name = o.name || 'Frame';
  f.layoutMode = o.dir === 'row' ? 'HORIZONTAL' : 'VERTICAL';
  f.itemSpacing = o.gap == null ? 0 : o.gap;
  const p = o.pad == null ? 0 : o.pad;
  const [pt, pr, pb, pl] = Array.isArray(p) ? (p.length === 2 ? [p[0], p[1], p[0], p[1]] : p) : [p, p, p, p];
  f.paddingTop = pt; f.paddingRight = pr; f.paddingBottom = pb; f.paddingLeft = pl;
  f.fills = o.bg ? fill(o.bg) : [];
  if (o.radius) f.cornerRadius = o.radius;
  if (o.stroke) { f.strokes = fill(o.stroke); f.strokeWeight = o.strokeWeight || 1; }
  if (o.w) f.resize(o.w, o.h || 10);
  f.primaryAxisSizingMode = o.dir === 'row' ? (o.w ? 'FIXED' : 'AUTO') : (o.h ? 'FIXED' : 'AUTO');
  f.counterAxisSizingMode = o.dir === 'row' ? (o.h ? 'FIXED' : 'AUTO') : (o.w ? 'FIXED' : 'AUTO');
  if (o.h && o.dir !== 'row') f.resize(f.width, o.h);
  f.counterAxisAlignItems = o.align || (o.dir === 'row' ? 'CENTER' : 'MIN');
  f.primaryAxisAlignItems = o.justify || 'MIN';
  f.clipsContent = false;
  for (const c of children || []) {
    if (!c) continue;
    f.appendChild(c);
    if (STRETCH.has(c)) c.layoutAlign = 'STRETCH';
    if (GROW.has(c)) c.layoutGrow = 1;
  }
  if (o.stretch) STRETCH.add(f);
  if (o.grow) GROW.add(f);
  return f;
}

/** Text node. o: color, width (fixed wrap), stretch, align, strike */
function txt(str, type, o) {
  o = o || {};
  const [fontKey, size, lh] = TYPE[type || 'bodyMd'];
  const t = figma.createText();
  t.fontName = FONT[fontKey];
  t.characters = String(str);
  t.fontSize = size;
  t.lineHeight = { value: lh, unit: 'PIXELS' };
  t.fills = fill(o.color || C.onSurface);
  if (o.align) t.textAlignHorizontal = o.align;
  if (o.strike) t.textDecoration = 'STRIKETHROUGH';
  if (o.width) { t.resize(o.width, t.height); t.textAutoResize = 'HEIGHT'; }
  if (o.stretch) { t.textAutoResize = 'HEIGHT'; STRETCH.add(t); }
  if (o.grow) GROW.add(t);
  t.name = String(str).slice(0, 40);
  return t;
}

function icon(name, color, size) {
  // simple placeholder glyph for a Material Symbol (name kept so developers know which icon)
  const s = size || 20;
  const r = figma.createEllipse();
  r.resize(s, s);
  r.fills = fill(color || C.primary);
  r.opacity = 0.9;
  r.name = 'icon/' + name;
  return r;
}

function btn(label, variant, o) {
  o = o || {};
  const v = variant || 'primary';
  const styles = {
    primary: { bg: C.primary, fg: C.onPrimary, stroke: null },
    secondary: { bg: C.surfaceLow, fg: C.primary, stroke: C.outlineVariant },
    ghost: { bg: null, fg: C.primary, stroke: null },
    danger: { bg: C.error, fg: '#FFFFFF', stroke: null },
    outlineDanger: { bg: C.surface, fg: C.error, stroke: C.error },
    lime: { bg: C.lime, fg: '#171E00', stroke: null },
  }[v];
  const small = o.small;
  return box({ name: 'Button/' + label, dir: 'row', gap: 8, pad: small ? [6, 14] : [12, 24], bg: styles.bg, stroke: styles.stroke, radius: 999, justify: 'CENTER' },
    [o.icon ? icon(o.icon, styles.fg, 16) : null, txt(label, 'labelLg', { color: styles.fg })]);
}

function badge(label, tone) {
  const t = {
    green: [C.primaryContainer, '#00210E'], lime: [C.lime, '#171E00'], gray: [C.surfaceMid, C.onSurfaceVariant],
    warn: [C.warningBg, C.warning], red: [C.errorBg, C.error], blue: [C.infoBg, C.info],
  }[tone || 'lime'];
  return box({ name: 'Badge/' + label, dir: 'row', pad: [4, 12], bg: t[0], radius: 999 }, [txt(label, 'labelMd', { color: t[1] })]);
}

function statusBadge(s) {
  const map = {
    'Awaiting approval': 'warn', Pending: 'warn', Confirmed: 'blue', Preparing: 'blue', Ready: 'green', Completed: 'gray',
    Cancelled: 'red', Rejected: 'red', 'No-show': 'red', Expired: 'gray', Paid: 'green', Unpaid: 'warn', 'Deposit paid': 'blue',
    Refunded: 'gray', Success: 'green', Open: 'green', Closed: 'gray', Active: 'green', Locked: 'red', Available: 'green', 'Sold out': 'red',
    NORMAL: 'gray', BULK: 'warn', FOOD: 'lime', DRINK: 'blue', Late: 'red',
  };
  return badge(s, map[s] || 'lime');
}

function card(children, o) {
  o = o || {};
  return box({ name: o.name || 'Card', dir: o.dir || 'col', gap: o.gap == null ? 16 : o.gap, pad: o.pad == null ? 24 : o.pad,
    bg: o.bg || C.surface, stroke: o.stroke === false ? null : (o.stroke || C.outlineVariant), radius: o.radius || 20,
    w: o.w, h: o.h, stretch: o.stretch, grow: o.grow, align: o.align, justify: o.justify }, children);
}

function img(w, h, label, o) {
  o = o || {};
  const f = box({ name: 'Image/' + label, dir: 'col', w, h, bg: C.surfaceMid, radius: o.radius || 16, justify: 'CENTER', align: 'CENTER' },
    [icon('image', C.sage, 28), txt(label, 'labelSm', { color: C.outline })]);
  if (o.stretch) STRETCH.add(f);
  return f;
}

function input(label, placeholder, o) {
  o = o || {};
  const field = box({ name: 'Input', dir: 'row', pad: [12, 16], bg: C.surface, stroke: o.error ? C.error : C.outlineVariant, radius: 12, stretch: true, gap: 8 },
    [txt(placeholder || '', 'bodyMd', { color: o.value ? C.onSurface : C.outline, grow: true }), o.select ? icon('expand_more', C.outline, 14) : null]);
  return box({ name: 'Field/' + label, dir: 'col', gap: 6, stretch: !o.w, w: o.w, grow: o.grow }, [
    txt(label, 'labelLg', { color: C.onSurfaceVariant }), field,
    o.error ? txt(o.error, 'labelMd', { color: C.error }) : null,
    o.hint ? txt(o.hint, 'labelSm', { color: C.outline }) : null,
  ]);
}

function row(children, gap, o) {
  o = o || {};
  return box({ name: o.name || 'Row', dir: 'row', gap: gap == null ? 16 : gap, stretch: o.stretch !== false, align: o.align || 'CENTER', justify: o.justify, wrap: o.wrap }, children);
}
function col(children, gap, o) {
  o = o || {};
  return box({ name: o.name || 'Col', dir: 'col', gap: gap == null ? 16 : gap, stretch: o.stretch, grow: o.grow, w: o.w }, children);
}
function spacer() { const s = box({ name: 'Spacer', dir: 'row' }, []); GROW.add(s); return s; }

/** Data table. cols: [{t, w}] ; rows: array of arrays of (string | node) */
function table(cols, rows, o) {
  o = o || {};
  const head = box({ name: 'Table/Head', dir: 'row', pad: [12, 16], bg: C.surfaceLow, stretch: true, gap: 12 },
    cols.map(c => { const t = txt(c.t, 'labelMd', { color: C.onSurfaceVariant }); return cellWrap(t, c.w); }));
  const body = rows.map((r, i) => box({ name: 'Table/Row', dir: 'row', pad: [14, 16], bg: C.surface, stretch: true, gap: 12, stroke: null },
    r.map((v, j) => cellWrap(typeof v === 'string' ? txt(v, cols[j].mono ? 'monoMd' : 'bodyMd', { color: cols[j].mono ? C.primary : C.onSurface }) : v, cols[j].w))));
  const parts = [head];
  body.forEach((b, i) => { parts.push(divider()); parts.push(b); });
  return card(parts, { pad: 0, gap: 0, stretch: true, name: o.name || 'Table' });
}
function cellWrap(node, w) {
  const c = box({ name: 'Cell', dir: 'row', w: w || 120, gap: 6 }, [node]);
  return c;
}
function divider() {
  const d = figma.createRectangle();
  d.resize(100, 1);
  d.fills = fill(C.outlineVariant);
  d.name = 'Divider';
  STRETCH.add(d);
  return d;
}
function actions(labels) {
  return row(labels.map(l => txt(l, 'labelLg', { color: l === 'Delete' || l === 'Lock' || l === 'Reject' ? C.error : C.primary })), 12, { stretch: false });
}

function money(v, o) { return txt('$' + Number(v).toFixed(2), o && o.lg ? 'monoLg' : 'monoMd', { color: (o && o.color) || C.primary }); }

function flash(msg, tone) {
  const t = tone === 'error' ? [C.errorBg, C.error] : [C.primaryContainer, '#00210E'];
  return box({ name: 'Flash', dir: 'row', gap: 12, pad: [12, 16], bg: t[0], radius: 12, stretch: true }, [icon(tone === 'error' ? 'error' : 'check_circle', t[1], 18), txt(msg, 'bodyMd', { color: t[1] })]);
}

function statCard(label, value, sub, ic) {
  return card([row([icon(ic || 'insights', C.primary, 22), txt(label, 'labelLg', { color: C.onSurfaceVariant })], 10),
    txt(value, 'headlineLg', { color: C.onSurface }), sub ? txt(sub, 'labelMd', { color: C.forest }) : null], { grow: true, gap: 10, bg: C.surfaceLow });
}

function pageTitle(title, sub, right) {
  return row([col([txt(title, 'headlineLg'), sub ? txt(sub, 'bodyMd', { color: C.onSurfaceVariant }) : null], 4, { grow: true }), right || null], 16, { align: 'MAX' });
}

function tabs(items, active) {
  return box({ name: 'Tabs', dir: 'row', gap: 6, pad: 6, bg: C.surfaceLow, radius: 999, stroke: C.outlineVariant },
    items.map(i => box({ dir: 'row', pad: [8, 18], radius: 999, bg: i === active ? C.lime : null }, [txt(i, 'labelLg', { color: i === active ? '#171E00' : C.onSurfaceVariant })])));
}

// ---------------------------------------------------------------- shell
const NAV = {
  GUEST: ['Homepage', 'Menu & Branch', 'Login', 'Register'],
  CUSTOMER: ['Homepage', 'Menu & Branch', 'Cart', 'Orders', 'Profile'],
  STAFF: ['Order Queue', 'Sold-out', 'Profile'],
  MANAGER: ['Dashboard', 'Order Queue', 'Staff', 'Branch Menu', 'Pickup Slots', 'Bulk Orders', 'Flagged', 'Reports'],
  ADMIN: ['Dashboard', 'Branches', 'Accounts', 'Categories', 'Menu Items', 'Combos', 'Reports'],
};
const ROLE_LABEL = { GUEST: '', CUSTOMER: 'Maya Lin', STAFF: 'Staff • Botanical Park', MANAGER: 'Manager • Botanical Park', ADMIN: 'Admin' };

function header(role, active) {
  const logo = row([box({ dir: 'row', w: 40, h: 40, radius: 999, bg: C.primary, justify: 'CENTER' }, [icon('eco', '#FFFFFF', 18)]),
    txt('Morning Leaf Cafe', 'headlineSm', { color: C.primary })], 8, { stretch: false });
  const nav = box({ name: 'Nav', dir: 'row', gap: 4 }, NAV[role].map(n => box({ dir: 'row', pad: [8, 12], radius: 999, bg: n === active ? C.lime : null, gap: 6 },
    [n === 'Cart' ? icon('shopping_bag', C.onSurfaceVariant, 14) : null, txt(n, 'labelLg', { color: n === active ? '#171E00' : C.onSurfaceVariant }), n === 'Cart' ? badge('2') : null])));
  const user = role === 'GUEST' ? btn('Order Now', 'primary', { small: true })
    : row([box({ dir: 'row', w: 32, h: 32, radius: 999, bg: C.sage, justify: 'CENTER' }, [txt(ROLE_LABEL[role][0], 'labelMd', { color: '#FFFFFF' })]),
      txt(ROLE_LABEL[role], 'labelMd', { color: C.onSurfaceVariant }), txt('Logout', 'labelLg', { color: C.primary })], 8, { stretch: false });
  const inner = box({ name: 'Header/inner', dir: 'row', w: INNER, h: 72, gap: 24 }, [logo, spacer(), nav, user]);
  return box({ name: 'Header', dir: 'col', w: W, bg: C.surface, stroke: C.outlineVariant, align: 'CENTER' }, [inner]);
}

function footer() {
  const inner = box({ dir: 'row', w: INNER, h: 72, gap: 12 }, [icon('eco', C.primary, 24),
    txt('Morning Leaf Cafe • Fresh coffee & breakfast across 3 neighborhood branches.', 'bodyMd', { color: C.onSurfaceVariant }), spacer(),
    txt('© HSF302 Group Project', 'labelMd', { color: C.outline })]);
  return box({ name: 'Footer', dir: 'col', w: W, bg: C.surfaceLow, stroke: C.outlineVariant, align: 'CENTER' }, [inner]);
}

const placed = {};
function screen(page, title, role, active, body, note) {
  const main = box({ name: 'Main', dir: 'col', w: INNER, gap: 32, pad: [32, 0, 48, 0] }, body);
  main.children.forEach(c => { if (c.type === 'FRAME' || c.type === 'TEXT') { try { c.layoutAlign = 'STRETCH'; } catch (e) {} } });
  const frame = box({ name: title, dir: 'col', w: W, bg: C.surface, align: 'CENTER' }, [header(role, active),
    box({ name: 'Body', dir: 'col', w: W, align: 'CENTER' }, [main]), footer()]);
  const i = placed[page.id] = (placed[page.id] || 0);
  frame.x = (i % 4) * (W + 160);
  frame.y = Math.floor(i / 4) * 2600;
  placed[page.id] = i + 1;
  page.appendChild(frame);
  if (note) {
    const n = txt(note, 'labelLg', { color: C.primary, width: W });
    n.x = frame.x; n.y = frame.y - 48;
    page.appendChild(n);
  }
  return frame;
}

// ---------------------------------------------------------------- shared data
const BRANCHES = [
  ['Botanical Park Branch', '142 Willow Grove Ave', '06:30 AM – 02:00 PM', 'Open', 'Hannah Vo'],
  ['Riverside Terrace Branch', '88 Riverwalk Ave', '07:00 AM – 03:00 PM', 'Open', 'Minh Tran'],
  ['Sunlit Courtyard Branch', '215 Cedar Market Sq', '06:30 AM – 01:30 PM', 'Open', 'Lan Pham'],
];
const ITEMS = [
  ['Oat Honey Latte', 'DRINK', 'Coffee', 5.80], ['Matcha Yuzu Tonic', 'DRINK', 'Tea', 6.20], ['Flat White', 'DRINK', 'Coffee', 4.90],
  ['Avocado Sourdough', 'FOOD', 'Toast', 9.40], ['Butter Croissant', 'FOOD', 'Bakery', 3.90], ['Berry Granola Bowl', 'FOOD', 'Bowls', 7.50],
];
const COMBOS = [['Sunrise Combo', 'Flat White + Butter Croissant + Berry cup', 12.80, 14.60], ['Garden Brunch', 'Oat Honey Latte + Avocado Sourdough', 13.90, 15.20], ['Brunch Box for Two', '2 Flat White + 2 Croissant + Granola Bowl', 24.50, 25.10]];
const SLOTS = ['06:30 AM – 07:00 AM', '07:00 AM – 07:30 AM', '07:30 AM – 08:00 AM', '08:00 AM – 08:30 AM', '08:30 AM – 09:00 AM', '09:00 AM – 09:30 AM'];

function menuCard(name, tag, price, desc, o) {
  o = o || {};
  return card([img(280, 180, name, { stretch: true }),
    row([col([badge(tag), txt(name, 'titleLg')], 8, { grow: true }), col([money(price), o.original ? txt('$' + o.original.toFixed(2), 'labelMd', { color: C.outline, strike: true }) : null], 2)], 12, { align: 'MIN' }),
    txt(desc, 'bodyMd', { color: C.onSurfaceVariant, stretch: true }),
    divider(),
    row([o.soldOut ? statusBadge('Sold out') : txt(o.left || 'Available Today • 24 left', 'labelMd', { color: C.primary }), spacer(), btn(o.soldOut ? 'Unavailable' : 'Order Now', o.soldOut ? 'secondary' : 'primary', { small: true })], 8)],
  { grow: true, gap: 14, pad: 20 });
}

function summaryRow(label, value, o) {
  o = o || {};
  return row([txt(label, o.bold ? 'titleMd' : 'bodyMd', { color: o.bold ? C.onSurface : C.onSurfaceVariant }), spacer(), money(value, { lg: o.bold, color: o.color })], 8);
}

// ---------------------------------------------------------------- CUSTOMER screens
function customerScreens(page) {
  // C01 Homepage (with Three.js scroll note)
  screen(page, 'C01 Homepage', 'CUSTOMER', 'Homepage', [
    card([row([col([badge('Open Across 3 Morning Branches'), txt('Fresh Morning Coffee & Warm Breakfast, Ready When You Arrive', 'displayLg', { width: 560 }),
      txt('Pick your nearest Morning Leaf branch, order breakfast, drinks or combos ahead and pick up in your slot.', 'bodyLg', { color: C.onSurfaceVariant, width: 520 }),
      row([btn('Browse Menu', 'primary', { icon: 'local_cafe' }), btn('View Cart (2)', 'secondary', { icon: 'shopping_bag' }), btn('Check Orders', 'ghost')], 12, { stretch: false })], 24, { grow: true }),
      box({ name: 'Three.js canvas (scroll scene)', dir: 'col', w: 560, h: 380, radius: 20, bg: C.primaryContainer, justify: 'CENTER', align: 'CENTER', gap: 8 },
        [icon('view_in_ar', C.primary, 48), txt('Three.js scroll scene', 'titleLg', { color: C.primary }), txt('coffee beans • leaves • cup move with scroll progress', 'labelMd', { color: C.forest })])], 32)],
    { bg: C.surfaceLow, pad: 40 }),
    pageTitle('Quick Branch Selector', 'Select a neighborhood cafe to see live morning availability and pickup slots.', badge('Selected: Botanical Park Branch')),
    row(BRANCHES.map((b, i) => card([row([col([txt('Open Now • ~8 min prep', 'labelMd', { color: C.primary }), txt(b[0], 'titleLg')], 4, { grow: true }), icon(i === 0 ? 'check_circle' : 'arrow_forward', i === 0 ? C.primary : C.outline, 22)], 8, { align: 'MIN' }),
      txt(b[1] + ' • ' + b[2], 'bodyMd', { color: C.onSurfaceVariant })], { grow: true, bg: C.surfaceLow, stroke: i === 0 ? C.primary : C.outlineVariant, strokeWeight: 2 })), 24),
    pageTitle('Featured Morning Combos & Drinks', 'Handcrafted to order—tap any favorite to order for your next pickup slot.', txt('View full branch menu →', 'labelLg', { color: C.primary })),
    row([menuCard('Sunrise Combo', 'Morning Combo', 12.80, 'Velvety flat white, cultured-butter croissant and seasonal berry cup.', { original: 14.60 }),
      menuCard('Oat Honey Latte', 'Signature Drink', 5.80, 'Double-shot espresso with wildflower honey and barista oat milk.'),
      menuCard('Avocado Sourdough', 'Warm Breakfast', 9.40, 'Country sourdough, smashed avocado, soft-boiled farm egg and herb oil.')], 24),
  ], 'P2 + P3 (Phúc) – Three.js canvas sits behind the hero; respects prefers-reduced-motion');

  // C02 Menu & Branch
  screen(page, 'C02 Menu & Branch', 'CUSTOMER', 'Menu & Branch', [
    pageTitle('Menu & Branch Ordering', 'Showing what Botanical Park Branch sells today. Quotas update live.', null),
    row([tabs(['Botanical Park', 'Riverside Terrace', 'Sunlit Courtyard'], 'Botanical Park'), spacer(), input('Pickup date', 'Wed, 03 Dec 2026', { w: 220, select: true })], 16),
    tabs(['Breakfast', 'Drinks', 'Combos'], 'Breakfast'),
    row([menuCard('Avocado Sourdough', 'Toast', 9.40, 'Country sourdough, smashed avocado, soft-boiled egg.', { left: 'Available Today • 18 left' }),
      menuCard('Butter Croissant', 'Bakery', 3.90, 'Cultured-butter croissant, baked every morning.', { left: 'Available Today • 41 left' }),
      menuCard('Berry Granola Bowl', 'Bowls', 7.50, 'House granola, Greek yogurt and fresh berries.', { soldOut: true })], 24),
    row([menuCard('Sunrise Combo', 'Combo • save $1.80', 12.80, 'Flat White + Butter Croissant + Berry cup', { original: 14.60 }),
      menuCard('Garden Brunch', 'Combo • save $1.30', 13.90, 'Oat Honey Latte + Avocado Sourdough', { original: 15.20 }),
      menuCard('Matcha Yuzu Tonic', 'Tea', 6.20, 'Ceremonial matcha over yuzu tonic.', { left: 'Available Today • 30 left' })], 24),
  ], 'P4 (Phúc) – /menu?branchId=&tab=FOOD|DRINK|COMBO&day= • items off/out of quota show Sold out (BR07, S7)');

  // C03 Item & combo detail
  screen(page, 'C03 Item & Combo Detail', 'CUSTOMER', 'Menu & Branch', [
    txt('Menu & Branch  ›  Combos  ›  Sunrise Combo', 'labelMd', { color: C.outline }),
    row([img(620, 460, 'Sunrise Combo photo'), col([badge('Morning Combo'), txt('Sunrise Combo', 'displayLg'),
      row([money(12.80, { lg: true }), txt('$14.60', 'bodyLg', { color: C.outline, strike: true }), badge('You save $1.80', 'green')], 12, { stretch: false }),
      txt('Velvety flat white paired with a warm cultured-butter croissant and a seasonal berry cup.', 'bodyLg', { color: C.onSurfaceVariant, stretch: true }),
      card([txt('Included Menu Items (3)', 'titleMd'), ...[['Flat White', 1, 4.90], ['Butter Croissant', 1, 3.90], ['Berry cup', 1, 5.80]].map(r => row([img(48, 48, ''), txt(r[1] + ' × ' + r[0], 'bodyMd', { grow: true }), money(r[2])], 12))], { bg: C.surfaceLow, stretch: true }),
      row([txt('Quantity', 'labelLg'), box({ dir: 'row', gap: 16, pad: [8, 16], radius: 999, stroke: C.outlineVariant }, [txt('–', 'titleLg'), txt('1', 'monoMd'), txt('+', 'titleLg')]), spacer(), btn('Order Now', 'primary', { icon: 'add_shopping_cart' })], 16),
      txt('Available at Botanical Park Branch today • 24 portions left', 'labelMd', { color: C.primary })], 20, { grow: true })], 40, { align: 'MIN' }),
  ], 'P5 (Phúc) – /items/{id} and /combos/{id} • original price struck through, saving = BR08');

  // C04 Cart
  screen(page, 'C04 Cart', 'CUSTOMER', 'Cart', [
    pageTitle('Your Morning Cart', 'Botanical Park Branch • prices are recalculated on checkout', btn('Continue browsing', 'secondary', { small: true })),
    flash('Your cart was switched to Botanical Park Branch, items from the previous branch were removed.'),
    row([col([...[['Sunrise Combo', 'Combo • Flat White, Croissant, Berry cup', 2, 12.80], ['Matcha Yuzu Tonic', 'Drink', 1, 6.20], ['Avocado Sourdough', 'Breakfast', 1, 9.40]].map(r =>
      card([row([img(96, 96, ''), col([txt(r[0], 'titleLg'), txt(r[1], 'bodyMd', { color: C.onSurfaceVariant }), txt('Remove', 'labelLg', { color: C.error })], 6, { grow: true }),
        box({ dir: 'row', gap: 16, pad: [8, 16], radius: 999, stroke: C.outlineVariant }, [txt('–', 'titleLg'), txt(String(r[2]), 'monoMd'), txt('+', 'titleLg')]), money(r[2] * r[3])], 20)], { stretch: true })),
      card([row([statusBadge('NORMAL'), txt('4 items • orders over 20 items (or 10 of one item) become BULK: 24h ahead + 50% deposit + manager approval.', 'bodyMd', { color: C.onSurfaceVariant, grow: true })], 12)], { bg: C.surfaceLow, stretch: true })], 16, { grow: true }),
    card([txt('Order Summary', 'headlineSm'), summaryRow('Subtotal', 50.80), summaryRow('Combo savings', -3.60, { color: C.forest }), divider(), summaryRow('Total', 47.20, { bold: true }),
      btn('Proceed to Checkout', 'primary', { icon: 'arrow_forward' }), txt('Pickup slot and payment are chosen on the next step.', 'labelMd', { color: C.outline, stretch: true })], { w: 380, bg: C.surfaceLow })], 32, { align: 'MIN' }),
  ], 'P7 (Phúc) – cart in HttpSession, one branch per cart (BR07), prices from DB (BR13)');

  // C05 Checkout
  screen(page, 'C05 Checkout – Pickup Slot & Payment', 'CUSTOMER', 'Cart', [
    pageTitle('Choose Pickup Slot & Payment', 'Botanical Park Branch • 4 items • NORMAL order', null),
    row([col([card([txt('1. Pickup date', 'titleLg'), row(['Today', 'Thu 04', 'Fri 05', 'Sat 06', 'Sun 07', 'Mon 08', 'Tue 09'].map((d, i) => box({ dir: 'row', pad: [10, 16], radius: 999, bg: i === 1 ? C.lime : C.surface, stroke: C.outlineVariant }, [txt(d, 'labelLg')])), 8, { stretch: false })], { stretch: true }),
      card([txt('2. Pickup slot', 'titleLg'), row(SLOTS.slice(0, 3).map((s, i) => slotPill(s, i === 1 ? 'selected' : 'ok', i === 0 ? null : '22 portions left')), 12),
        row(SLOTS.slice(3).map((s, i) => slotPill(s, i === 0 ? 'full' : 'ok', i === 0 ? 'Slot is full' : '35 portions left')), 12)], { stretch: true }),
      card([txt('3. Payment method', 'titleLg'), row([radio('Cash at pickup', false, 'New customers: cash up to $30.00'), radio('Bank transfer (QR)', true, 'Pay within 15 minutes'), radio('E-wallet (QR)', false, 'MoMo / ZaloPay')], 12),
        input('Note for the barista', 'Less ice, less sugar', { value: true })], { stretch: true })], 20, { grow: true }),
    card([txt('Order Summary', 'headlineSm'), txt('Thu 04 Dec • 07:00 AM – 07:30 AM', 'labelLg', { color: C.primary }), summaryRow('Subtotal', 50.80), summaryRow('Combo savings', -3.60, { color: C.forest }), divider(), summaryRow('Total', 47.20, { bold: true }),
      btn('Place Order', 'primary'), txt('You can have at most 2 open orders at a time.', 'labelMd', { color: C.outline, stretch: true })], { w: 380, bg: C.surfaceLow })], 32, { align: 'MIN' }),
    flash('Pickup Slot 07:00 AM – 07:30 AM is now full. Please choose another slot.', 'error'),
  ], 'A6 (Gia Anh) – slot capacity BR11, 15 min / 24 h rules BR12, one-time checkout token, S2/S5/S6');

  // C06 QR Payment
  screen(page, 'C06 QR Payment', 'CUSTOMER', 'Orders', [
    pageTitle('QR Payment', 'Order #ML-0042 • Botanical Park Branch • Thu 04 Dec, 07:00 AM – 07:30 AM', statusBadge('Unpaid')),
    row([card([box({ dir: 'col', w: 280, h: 280, radius: 16, bg: C.surfaceMid, justify: 'CENTER', align: 'CENTER' }, [icon('qr_code_2', C.onSurface, 120)]),
      txt('Scan with your banking or e-wallet app', 'bodyMd', { color: C.onSurfaceVariant }), row([txt('Time left', 'labelLg'), txt('14:32', 'monoLg', { color: C.warning })], 8, { stretch: false })], { w: 400, align: 'CENTER', bg: C.surfaceLow }),
    col([card([txt('Payment details', 'titleLg'), summaryRow('Amount to pay (FULL)', 47.20, { bold: true }), row([txt('Transfer content', 'bodyMd', { color: C.onSurfaceVariant }), spacer(), txt('ML0042', 'monoMd')], 8),
      row([txt('Account', 'bodyMd', { color: C.onSurfaceVariant }), spacer(), txt('Morning Leaf Cafe • 0123 456 789', 'monoMd')], 8)], { stretch: true }),
      card([txt('Already paid?', 'titleLg'), input('Transaction code', 'e.g. FT26338ABC123', { error: 'This transaction code was already used (BR22)' }), btn('Confirm Payment', 'primary')], { stretch: true }),
      card([icon('hourglass_top', C.info, 24), txt('Waiting for staff to verify your transfer. Your slot is held.', 'bodyMd', { color: C.info })], { dir: 'row', bg: C.infoBg, stroke: false, stretch: true })], 16, { grow: true })], 32, { align: 'MIN' }),
  ], 'F2 (Tiến Phát) – FULL or DEPOSIT amount, countdown to paymentDeadline (S4), unique transaction code');

  // C07 Orders
  screen(page, 'C07 My Orders', 'CUSTOMER', 'Orders', [
    pageTitle('Your Morning Orders', 'Track every order from Pending to Ready.', tabs(['Active', 'Completed', 'All'], 'Active')),
    table([{ t: 'Order', w: 120, mono: true }, { t: 'Branch', w: 220 }, { t: 'Pickup', w: 260 }, { t: 'Type', w: 100 }, { t: 'Total', w: 110, mono: true }, { t: 'Status', w: 170 }, { t: 'Payment', w: 140 }, { t: '', w: 80 }], [
      ['#ML-0042', 'Botanical Park', 'Thu 04 Dec • 07:00 – 07:30', statusBadge('NORMAL'), '$47.20', statusBadge('Pending'), statusBadge('Unpaid'), txt('View', 'labelLg', { color: C.primary })],
      ['#ML-0039', 'Riverside Terrace', 'Wed 03 Dec • 08:00 – 08:30', statusBadge('NORMAL'), '$18.70', statusBadge('Ready'), statusBadge('Paid'), txt('View', 'labelLg', { color: C.primary })],
      ['#ML-0031', 'Botanical Park', 'Fri 05 Dec • 07:30 – 08:00', statusBadge('BULK'), '$412.00', statusBadge('Awaiting approval'), statusBadge('Deposit paid'), txt('View', 'labelLg', { color: C.primary })],
      ['#ML-0020', 'Sunlit Courtyard', 'Mon 01 Dec • 06:30 – 07:00', statusBadge('NORMAL'), '$9.40', statusBadge('Completed'), statusBadge('Paid'), txt('View', 'labelLg', { color: C.primary })],
    ]),
  ], 'A7 (Gia Anh) – customer only sees own orders');

  // C08 Order detail
  screen(page, 'C08 Order Detail', 'CUSTOMER', 'Orders', [
    pageTitle('Order #ML-0042', 'Botanical Park Branch • pickup Thu 04 Dec, 07:00 AM – 07:30 AM', row([statusBadge('Pending'), btn('Cancel Order', 'outlineDanger', { small: true })], 8, { stretch: false })),
    row([col([card([txt('Items', 'titleLg'), ...[['2 × Sunrise Combo', 25.60], ['1 × Matcha Yuzu Tonic', 6.20], ['1 × Avocado Sourdough', 9.40]].map(r => row([txt(r[0], 'bodyMd', { grow: true }), money(r[1])], 8)),
      divider(), summaryRow('Subtotal', 50.80), summaryRow('Combo savings', -3.60, { color: C.forest }), summaryRow('Total', 47.20, { bold: true }), txt('Note: Less ice, less sugar', 'labelMd', { color: C.outline })], { stretch: true }),
      card([txt('Payments', 'titleLg'), table([{ t: 'Type', w: 110 }, { t: 'Method', w: 140 }, { t: 'Amount', w: 100, mono: true }, { t: 'Code', w: 160 }, { t: 'Status', w: 110 }], [['FULL', 'Bank transfer', '$47.20', 'FT26338ABC123', statusBadge('Pending')]])], { stretch: true })], 20, { grow: true }),
    card([txt('Status history', 'titleLg'), ...[['Order placed', '06:41 AM • by Maya Lin'], ['Transaction code submitted', '06:44 AM • by Maya Lin'], ['Waiting for staff confirmation', '—']].map((h, i) =>
      row([box({ dir: 'row', w: 14, h: 14, radius: 999, bg: i < 2 ? C.primary : C.surfaceHigh }, []), col([txt(h[0], 'labelLg'), txt(h[1], 'labelMd', { color: C.outline })], 2, { grow: true })], 12, { align: 'MIN' }))], { w: 380, bg: C.surfaceLow })], 32, { align: 'MIN' }),
  ], 'A7 (Gia Anh) – cancel only while Pending / Awaiting approval (BR15), timeline = OrderStatusHistory (BR18)');

  // C09 Profile
  screen(page, 'C09 Profile', 'CUSTOMER', 'Profile', [
    pageTitle('Customer Profile', 'Manage your details and password.', null),
    row([card([row([box({ dir: 'row', w: 72, h: 72, radius: 999, bg: C.sage, justify: 'CENTER' }, [txt('M', 'headlineMd', { color: '#FFFFFF' })]), col([txt('Maya Lin', 'headlineMd'), txt('Member since Nov 2026 • 12 completed orders', 'bodyMd', { color: C.onSurfaceVariant })], 4)], 16),
      input('Full name', 'Maya Lin', { value: true }), input('Email', 'maya.lin@example.com', { value: true }), input('Phone', '0901234567', { value: true }), btn('Save Profile', 'primary')], { grow: true }),
    card([txt('Change password', 'titleLg'), input('Current password', '••••••••', { value: true, error: 'Current password is not correct' }), input('New password', '••••••••', { value: true }), input('Confirm new password', '••••••••', { value: true }), btn('Update Password', 'secondary')], { w: 420 })], 32, { align: 'MIN' }),
  ], 'V5 (Việt) – shared by every role');
}

function slotPill(label, state, sub) {
  const s = { selected: [C.lime, C.primary], ok: [C.surface, C.outlineVariant], full: [C.surfaceMid, C.outlineVariant] }[state];
  return box({ name: 'Slot', dir: 'col', gap: 2, pad: [12, 16], radius: 16, bg: s[0], stroke: s[1], strokeWeight: state === 'selected' ? 2 : 1, grow: true },
    [txt(label, 'monoMd', { color: state === 'full' ? C.outline : C.onSurface }), sub ? txt(sub, 'labelSm', { color: state === 'full' ? C.error : C.primary }) : null]);
}
function radio(label, on, sub) {
  return box({ dir: 'row', gap: 10, pad: [12, 16], radius: 16, stroke: on ? C.primary : C.outlineVariant, strokeWeight: on ? 2 : 1, bg: on ? C.surfaceLow : C.surface, grow: true },
    [box({ dir: 'row', w: 18, h: 18, radius: 999, stroke: C.primary, bg: on ? C.primary : C.surface }, []), col([txt(label, 'labelLg'), txt(sub, 'labelSm', { color: C.outline })], 2)]);
}

// ---------------------------------------------------------------- AUTH + ERROR screens
function authScreens(page) {
  const authCard = (title, sub, fields, cta, foot) => row([spacer(), card([box({ dir: 'row', w: 56, h: 56, radius: 999, bg: C.primary, justify: 'CENTER' }, [icon('eco', '#FFFFFF', 26)]),
    txt(title, 'headlineLg'), txt(sub, 'bodyMd', { color: C.onSurfaceVariant }), ...fields, btn(cta, 'primary'), foot], { w: 480, pad: 40, gap: 18, bg: C.surfaceLow }), spacer()], 0);
  screen(page, 'G01 Login', 'GUEST', 'Login', [
    authCard('Welcome back', 'Log in to order ahead at any Morning Leaf branch.', [flash('Invalid username or password, or the account is locked.', 'error'), input('Username', 'maya.lin'), input('Password', '••••••••')], 'Log In',
      txt('New here? Create an account', 'labelLg', { color: C.primary }))], 'V4 (Việt) – Spring Security form login, redirect by role');
  screen(page, 'G02 Register', 'GUEST', 'Register', [
    authCard('Create your account', 'Customers only – staff accounts are created by managers.', [input('Username', 'maya.lin'), input('Full name', 'Maya Lin'), input('Email', 'maya.lin@example.com', { error: 'Email is already used by another account' }), input('Phone', '0901234567'),
      row([input('Password', '••••••••', { grow: true }), input('Confirm password', '••••••••', { grow: true, error: 'Passwords do not match' })], 12)], 'Create Account', txt('Already have an account? Log in', 'labelLg', { color: C.primary }))], 'V4 (Việt) – @Valid RegisterDTO, errors under each field');
  screen(page, 'G03 Access Denied (403)', 'CUSTOMER', '', [
    row([spacer(), card([icon('lock', C.error, 56), txt('You do not have access to this page', 'headlineLg'), txt('This area is for another role. Go back to where you were.', 'bodyLg', { color: C.onSurfaceVariant }), btn('Back to Homepage', 'primary')],
      { w: 560, pad: 48, align: 'CENTER', bg: C.surfaceLow }), spacer()], 0)], 'V7 (Việt) – /error/403 and error/error.html');
}

// ---------------------------------------------------------------- STAFF screens
function staffScreens(page) {
  screen(page, 'S01 Order Queue', 'STAFF', 'Order Queue', [
    pageTitle('Today’s Order Queue', 'Botanical Park Branch • Thu 04 Dec 2026', row([input('', 'Search order code / phone', { w: 280 }), tabs(['All', 'Pending', 'Preparing', 'Ready'], 'All')], 12, { stretch: false })),
    row([statCard('Pending', '6', 'needs confirmation', 'pending_actions'), statCard('Preparing', '4', null, 'coffee_maker'), statCard('Ready', '3', '1 late', 'notifications'), statCard('Completed', '27', null, 'task_alt')], 20),
    ...SLOTS.slice(0, 3).map((s, i) => col([row([txt(s, 'monoLg'), badge((8 - i * 2) + ' orders • ' + (24 - i * 5) + ' / 40 items', 'gray')], 12, { stretch: false }),
      table([{ t: 'Order', w: 110, mono: true }, { t: 'Customer', w: 180 }, { t: 'Items', w: 280 }, { t: 'Type', w: 90 }, { t: 'Payment', w: 150 }, { t: 'Status', w: 150 }, { t: 'Next action', w: 200 }], [
        ['#ML-0042', 'Maya Lin', '2 Sunrise Combo, 1 Matcha…', statusBadge('NORMAL'), statusBadge('Unpaid'), statusBadge('Pending'), row([btn('Confirm', 'primary', { small: true }), txt('Reject', 'labelLg', { color: C.error })], 8, { stretch: false })],
        ['#ML-0040', 'Khoa Le', '1 Flat White', statusBadge('NORMAL'), statusBadge('Paid'), statusBadge('Preparing'), btn('Mark Ready', 'lime', { small: true })],
        ['#ML-0036', 'An Ngo', '1 Garden Brunch', statusBadge('NORMAL'), statusBadge('Paid'), row([statusBadge('Ready'), i === 0 ? statusBadge('Late') : null], 6, { stretch: false }), row([btn('Completed', 'primary', { small: true }), txt('No-show', 'labelLg', { color: C.error })], 8, { stretch: false })],
      ])], 12, { stretch: true })),
  ], 'F3 (Tiến Phát) – only own branch, grouped by slot, Late = Ready 60 min after slot end');

  screen(page, 'S02 Order Detail & Payment', 'STAFF', 'Order Queue', [
    pageTitle('Order #ML-0042', 'Maya Lin • 0901234567 • Thu 04 Dec, 07:00 AM – 07:30 AM', row([statusBadge('Pending'), statusBadge('Unpaid')], 8, { stretch: false })),
    row([col([card([txt('Items', 'titleLg'), ...[['2 × Sunrise Combo', 'Flat White, Butter Croissant, Berry cup', 25.60], ['1 × Matcha Yuzu Tonic', '', 6.20], ['1 × Avocado Sourdough', '', 9.40]].map(r => row([col([txt(r[0], 'labelLg'), r[1] ? txt(r[1], 'labelSm', { color: C.outline }) : null], 2, { grow: true }), money(r[2])], 8)),
      card([icon('sticky_note_2', C.warning, 20), txt('Customer note: Less ice, less sugar', 'bodyMd', { color: C.warning })], { dir: 'row', bg: C.warningBg, stroke: false, stretch: true, pad: 12 }), divider(), summaryRow('Total', 47.20, { bold: true })], { stretch: true }),
      card([txt('Payments', 'titleLg'), table([{ t: 'Type', w: 90 }, { t: 'Method', w: 130 }, { t: 'Amount', w: 90, mono: true }, { t: 'Code', w: 150 }, { t: 'Status', w: 100 }, { t: 'Verify', w: 170 }], [
        ['FULL', 'Bank transfer', '$47.20', 'FT26338ABC123', statusBadge('Pending'), row([btn('Verify', 'primary', { small: true }), txt('Reject', 'labelLg', { color: C.error })], 8, { stretch: false })]]),
        row([txt('Collect at counter:', 'labelLg'), tabs(['Cash', 'Transfer code'], 'Cash'), spacer(), btn('Record $47.20', 'secondary', { small: true })], 12)], { stretch: true })], 20, { grow: true }),
    card([txt('Move order', 'titleLg'), btn('Confirm order', 'primary'), btn('Start preparing', 'secondary'), btn('Mark ready', 'lime'), btn('Completed', 'secondary'), divider(),
      input('Reject reason', 'Avocado ran out today'), btn('Reject order', 'danger'), btn('Mark no-show', 'outlineDanger'),
      txt('Completed needs full payment (BR25). Transfer orders need PAID before Confirm.', 'labelMd', { color: C.outline, stretch: true })], { w: 360, bg: C.surfaceLow })], 32, { align: 'MIN' }),
  ], 'F4 (Tiến Phát) – status only moves forward (BR17); refund on reject (BR23)');

  screen(page, 'S03 Sold-out Today', 'STAFF', 'Sold-out', [
    pageTitle('Sold-out Switch', 'Turn an item off the moment it runs out. Customers see “Sold out” immediately.', null),
    table([{ t: 'Item', w: 300 }, { t: 'Category', w: 160 }, { t: 'Quota today', w: 150 }, { t: 'Ordered', w: 140 }, { t: 'Left', w: 120 }, { t: 'Status', w: 140 }, { t: 'Switch', w: 140 }],
      ITEMS.map((it, i) => [it[0], statusBadge(it[1]), '50', String(10 + i * 6), String(40 - i * 6), statusBadge(i === 5 ? 'Sold out' : 'Available'), toggle(i !== 5)])),
  ], 'F5 (Tiến Phát) – BranchMenuService.toggleAvailable');
}
function toggle(on) {
  return box({ name: 'Toggle', dir: 'row', w: 48, h: 26, radius: 999, bg: on ? C.primary : C.surfaceHigh, pad: 3, justify: on ? 'MAX' : 'MIN' }, [box({ dir: 'row', w: 20, h: 20, radius: 999, bg: '#FFFFFF' }, [])]);
}

// ---------------------------------------------------------------- MANAGER screens
function managerScreens(page) {
  screen(page, 'M01 Manager Dashboard', 'MANAGER', 'Dashboard', [
    pageTitle('Botanical Park Branch', 'Good morning, Hannah. Here is today at a glance.', btn('Open Order Queue', 'primary', { icon: 'list_alt' })),
    row([statCard('Orders today', '43', '+12% vs last Thu', 'receipt_long'), statCard('Revenue today', '$612.40', 'completed orders', 'payments'), statCard('Bulk waiting', '2', 'approve before 6 PM', 'inventory_2'), statCard('No-show rate', '1.8%', 'target < 2%', 'person_off')], 20),
    row([card([txt('Slots filling up today', 'titleLg'), ...SLOTS.slice(0, 5).map((s, i) => row([txt(s, 'monoMd', { grow: true }), bar([35, 28, 40, 18, 9][i] / 40), txt([35, 28, 40, 18, 9][i] + ' / 40', 'monoMd')], 12))], { grow: true }),
      card([txt('Revenue – last 7 days', 'titleLg'), chart()], { grow: true })], 24, { align: 'MIN' }),
  ], 'F8 (Tiến Phát) – /manager dashboard');

  screen(page, 'M02 Staff Accounts', 'MANAGER', 'Staff', [
    pageTitle('Branch Staff', 'Managers create and lock staff of their own branch (BR03).', null),
    row([table([{ t: 'Name', w: 200 }, { t: 'Username', w: 140 }, { t: 'Email', w: 220 }, { t: 'Phone', w: 130 }, { t: 'Status', w: 110 }, { t: '', w: 80 }], [
      ['Bao Nguyen', 'staff1', 'bao@morningleaf.vn', '0902000001', statusBadge('Active'), actions(['Lock'])],
      ['Thu Ha', 'staff2', 'thuha@morningleaf.vn', '0902000002', statusBadge('Locked'), actions(['Unlock'])]]),
    card([txt('Add staff', 'titleLg'), input('Username', 'staff3'), input('Full name', 'Quang Vu'), input('Email', 'quang@morningleaf.vn'), input('Phone', '0902000003'), input('Password', '••••••••'), btn('Create Staff', 'primary')], { w: 360, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'V9 (Việt)');

  screen(page, 'M03 Branch Menu & Quota', 'MANAGER', 'Branch Menu', [
    pageTitle('Branch Menu', 'Choose which master-menu items this branch sells and how many portions per day.', null),
    row([table([{ t: 'Item', w: 230 }, { t: 'Type', w: 100 }, { t: 'Price', w: 90, mono: true }, { t: 'Daily quota', w: 130 }, { t: 'Left today', w: 110 }, { t: 'Available', w: 110 }, { t: '', w: 130 }],
      ITEMS.map((it, i) => [it[0], statusBadge(it[1]), '$' + it[3].toFixed(2), box({ dir: 'row', pad: [6, 12], radius: 10, stroke: C.outlineVariant }, [txt('50', 'monoMd')]), String(40 - i * 6), toggle(i !== 5), actions(['Save', 'Remove'])])),
    card([txt('Add item to branch', 'titleLg'), input('Menu item', 'Flat White', { select: true }), input('Daily quota', '50'), row([toggle(true), txt('Available today', 'labelLg')], 10), btn('Add to Branch Menu', 'primary'),
      txt('A combo shows at this branch only when every item inside it is sold here (BR09).', 'labelMd', { color: C.outline, stretch: true })], { w: 360, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'P8 (Phúc) – BranchMenuItem (Sells N:M)');

  screen(page, 'M04 Pickup Slots', 'MANAGER', 'Pickup Slots', [
    pageTitle('Pickup Slots', 'Daily time windows and their capacity. Counting items stops one big order from overloading a slot (BR11).', null),
    row([table([{ t: 'Slot', w: 230, mono: true }, { t: 'Max items', w: 110 }, { t: 'Max orders', w: 110 }, { t: 'Booked today', w: 150 }, { t: 'Active', w: 90 }, { t: '', w: 140 }],
      SLOTS.map((s, i) => [s, '40', '15', (30 - i * 4) + ' items / ' + (11 - i) + ' orders', toggle(i !== 5), actions(['Edit', 'Delete'])])),
    card([txt('Add / edit slot', 'titleLg'), row([input('Start', '09:30', { grow: true }), input('End', '10:00', { grow: true, error: 'Overlaps 09:00 – 09:30' })], 12), row([input('Max items', '40', { grow: true }), input('Max orders', '15', { grow: true })], 12), btn('Save Slot', 'primary'),
      txt('Slots with orders cannot be deleted, only switched off.', 'labelMd', { color: C.outline, stretch: true })], { w: 380, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'A2 (Gia Anh)');

  screen(page, 'M05 Bulk Order Approval', 'MANAGER', 'Bulk Orders', [
    pageTitle('Bulk Orders Waiting for Approval', 'More than 20 items or more than 10 of one item. Need 24 h notice and a 50% deposit.', null),
    ...[['#ML-0031', 'Saigon Tech Co.', 'Fri 05 Dec • 07:30 – 08:00', '60 × Flat White, 40 × Butter Croissant', 412.00, 206.00, true], ['#ML-0033', 'Lotus School', 'Sat 06 Dec • 08:00 – 08:30', '35 × Garden Brunch', 486.50, 0, false]].map(b =>
      card([row([txt(b[0], 'monoLg'), statusBadge('BULK'), statusBadge(b[6] ? 'Deposit paid' : 'Unpaid'), spacer(), txt(b[2], 'labelLg', { color: C.primary })], 10),
        row([col([txt(b[1], 'titleLg'), txt(b[3], 'bodyMd', { color: C.onSurfaceVariant })], 4, { grow: true }), col([summaryRow('Total', b[4], { bold: true }), summaryRow('Deposit paid', b[5], { color: C.forest })], 6, { w: 300 })], 24, { align: 'MIN' }),
        row([input('Reject reason', 'Not enough croissants for that morning', { grow: true }), btn('Reject & refund deposit', 'outlineDanger'), btn(b[6] ? 'Approve' : 'Waiting for deposit', b[6] ? 'primary' : 'secondary')], 12, { align: 'MAX' })], { stretch: true })),
  ], 'F6 (Tiến Phát) – approve needs DEPOSIT_PAID (BR21)');

  screen(page, 'M06 Flagged Customers', 'MANAGER', 'Flagged', [
    pageTitle('Flagged Customers', 'Many cancellations or no-shows (S8). 2 no-shows → must prepay, 3 → locked until reviewed (S5).', null),
    table([{ t: 'Customer', w: 220 }, { t: 'Phone', w: 140 }, { t: 'No-shows', w: 120 }, { t: 'Cancellations', w: 140 }, { t: 'Completed', w: 120 }, { t: 'Status', w: 120 }, { t: '', w: 120 }], [
      ['Tuan Do', '0903111222', '3', '1', '4', statusBadge('Locked'), actions(['Unlock'])],
      ['Vy Tran', '0903333444', '2', '0', '9', statusBadge('Active'), actions(['Lock'])],
      ['Nam Ho', '0903555666', '0', '4', '1', statusBadge('Active'), actions(['Lock'])]]),
  ], 'V9 (Việt)');

  screen(page, 'M07 Branch Report', 'MANAGER', 'Reports', reportBody('Botanical Park Branch report', false), 'F8 (Tiến Phát)');
}
function bar(p) {
  const outer = box({ name: 'Bar', dir: 'row', w: 260, h: 10, radius: 999, bg: C.surfaceMid }, [box({ dir: 'row', w: Math.max(6, 260 * p), h: 10, radius: 999, bg: p >= 1 ? C.error : p > 0.8 ? C.warning : C.sage }, [])]);
  return outer;
}
function chart() {
  const vals = [420, 510, 380, 600, 640, 720, 612];
  return box({ name: 'Chart (Chart.js)', dir: 'row', gap: 18, h: 200, align: 'MAX', stretch: true }, vals.map((v, i) => col([box({ dir: 'row', w: 36, h: v / 4, radius: 8, bg: i === 6 ? C.primary : C.sage }, []), txt(['M', 'T', 'W', 'T', 'F', 'S', 'S'][i], 'labelSm', { color: C.outline })], 6)));
}
function reportBody(title, admin) {
  return [pageTitle(title, 'Completed orders only. Filter by date range' + (admin ? ' and branch.' : '.'), row([admin ? input('Branch', 'All branches', { w: 220, select: true }) : null, input('From', '2026-11-27', { w: 160 }), input('To', '2026-12-03', { w: 160 }), btn('Apply', 'primary', { small: true })], 12, { stretch: false, align: 'MAX' })),
    row([statCard('Revenue', admin ? '$11,284.60' : '$3,912.40', '+9% vs previous week', 'payments'), statCard('Orders', admin ? '1,206' : '402', null, 'receipt_long'), statCard('Orders with combo', '34%', 'target ≥ 30%', 'restaurant'), statCard('No-show rate', '1.6%', 'target < 2%', 'person_off')], 20),
    row([card([txt('Revenue by day', 'titleLg'), chart()], { grow: true }), card([txt('Top items & combos', 'titleLg'), ...[['Flat White', 312], ['Sunrise Combo', 228], ['Butter Croissant', 205], ['Oat Honey Latte', 187], ['Avocado Sourdough', 140]].map(r => row([txt(r[0], 'bodyMd', { grow: true }), bar(r[1] / 312), txt(String(r[1]), 'monoMd')], 12))], { grow: true })], 24, { align: 'MIN' }),
    admin ? table([{ t: 'Branch', w: 260 }, { t: 'Revenue', w: 160, mono: true }, { t: 'Orders', w: 120 }, { t: 'Avg order', w: 140, mono: true }, { t: 'No-show', w: 120 }, { t: 'Combo share', w: 140 }],
      [['Botanical Park', '$3,912.40', '402', '$9.73', '1.8%', '36%'], ['Riverside Terrace', '$4,102.20', '431', '$9.52', '1.2%', '33%'], ['Sunlit Courtyard', '$3,270.00', '373', '$8.77', '1.9%', '32%']]) : null];
}

// ---------------------------------------------------------------- ADMIN screens
function adminScreens(page) {
  screen(page, 'A01 Admin Dashboard', 'ADMIN', 'Dashboard', [
    pageTitle('Chain Overview', 'Morning Leaf Cafe • 3 branches', null),
    row([statCard('Open branches', '3 / 3', null, 'storefront'), statCard('Orders today', '128', null, 'receipt_long'), statCard('Revenue today', '$1,742.90', null, 'payments'), statCard('Flagged customers', '5', 'review in Accounts', 'flag')], 20),
    row(['Branches', 'Accounts', 'Categories', 'Menu Items', 'Combos', 'Reports'].map(n => card([icon('arrow_forward', C.primary, 28), txt(n, 'titleLg'), txt('Manage ' + n.toLowerCase(), 'labelMd', { color: C.outline })], { grow: true, gap: 10 })), 16),
  ], 'L8 (Gia Long)');

  screen(page, 'A02 Branches', 'ADMIN', 'Branches', [
    pageTitle('Branches', 'Admin manages all branches and appoints one manager per branch (BR01).', btn('Add Branch', 'primary', { icon: 'add' })),
    flash('Cannot close Botanical Park Branch: it still has open orders. Complete or cancel them first (BR05).', 'error'),
    table([{ t: 'Branch', w: 230 }, { t: 'Address', w: 220 }, { t: 'Hours', w: 200 }, { t: 'Manager', w: 140 }, { t: 'Open orders', w: 110 }, { t: 'Status', w: 100 }, { t: '', w: 130 }],
      BRANCHES.map((b, i) => [b[0], b[1], b[2], b[4], String([6, 3, 0][i]), statusBadge(b[3]), actions(['Edit', 'Close'])])),
  ], 'L2 (Gia Long)');

  screen(page, 'A03 Branch Form', 'ADMIN', 'Branches', [
    pageTitle('Edit Branch', 'Riverside Terrace Branch', null),
    card([row([input('Branch name', 'Riverside Terrace Branch', { value: true, grow: true }), input('Phone', '0283 888 1234', { value: true, grow: true })], 16),
      input('Address', '88 Riverwalk Ave', { value: true }),
      row([input('Open time', '07:00', { value: true, grow: true }), input('Close time', '06:30', { value: true, grow: true, error: 'Close time must be after open time' })], 16),
      row([input('Image URL', 'https://…', { grow: true }), input('Branch manager', 'Minh Tran', { value: true, select: true, grow: true, hint: 'Only managers without a branch are listed' })], 16),
      row([spacer(), btn('Back', 'secondary'), btn('Save Branch', 'primary')], 12)], { stretch: true }),
  ], 'L2 (Gia Long) – @Valid BranchDTO');

  screen(page, 'A04 Accounts', 'ADMIN', 'Accounts', [
    pageTitle('Accounts', 'Admin creates Branch Managers and can lock any non-admin account.', row([tabs(['All', 'Managers', 'Staff', 'Customers'], 'All'), btn('New Manager', 'primary', { icon: 'person_add' })], 12, { stretch: false })),
    row([table([{ t: 'Name', w: 180 }, { t: 'Username', w: 120 }, { t: 'Role', w: 110 }, { t: 'Branch', w: 170 }, { t: 'No-show', w: 90 }, { t: 'Status', w: 100 }, { t: '', w: 90 }], [
      ['Hannah Vo', 'manager1', badge('MANAGER', 'green'), 'Botanical Park', '—', statusBadge('Active'), actions(['Lock'])],
      ['Bao Nguyen', 'staff1', badge('STAFF', 'blue'), 'Botanical Park', '—', statusBadge('Active'), actions(['Lock'])],
      ['Maya Lin', 'customer1', badge('CUSTOMER', 'lime'), '—', '0', statusBadge('Active'), actions(['Lock'])],
      ['Tuan Do', 'customer4', badge('CUSTOMER', 'lime'), '—', '3', statusBadge('Locked'), actions(['Unlock'])]]),
    card([txt('Create Branch Manager', 'titleLg'), input('Branch', 'Sunlit Courtyard Branch', { select: true, hint: 'Only branches without a manager' }), input('Username', 'manager4'), input('Full name', 'Lan Pham'), input('Email', 'lan@morningleaf.vn'), input('Phone', '0904000004'), input('Password', '••••••••'), btn('Create Manager', 'primary')], { w: 360, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'V8 (Việt)');

  screen(page, 'A05 Categories', 'ADMIN', 'Categories', [
    pageTitle('Categories', 'Each category is FOOD (breakfast) or DRINK (BR06).', null),
    row([table([{ t: 'Category', w: 260 }, { t: 'Type', w: 120 }, { t: 'Items', w: 100 }, { t: 'Status', w: 120 }, { t: '', w: 140 }], [
      ['Coffee', statusBadge('DRINK'), '6', statusBadge('Active'), actions(['Edit', 'Hide'])], ['Tea', statusBadge('DRINK'), '3', statusBadge('Active'), actions(['Edit', 'Hide'])],
      ['Toast', statusBadge('FOOD'), '4', statusBadge('Active'), actions(['Edit', 'Hide'])], ['Bakery', statusBadge('FOOD'), '5', statusBadge('Active'), actions(['Edit', 'Hide'])], ['Bowls', statusBadge('FOOD'), '2', statusBadge('Active'), actions(['Edit', 'Hide'])]]),
    card([txt('Add category', 'titleLg'), input('Category name', 'Smoothies', { error: 'Category name already exists' }), input('Type', 'DRINK', { select: true }), btn('Save Category', 'primary')], { w: 360, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'L3 (Gia Long)');

  screen(page, 'A06 Menu Items', 'ADMIN', 'Menu Items', [
    pageTitle('Master Menu', 'Shared by all branches. Branches choose what to sell in Branch Menu.', row([tabs(['All', 'Breakfast', 'Drinks'], 'All'), btn('Add Item', 'primary', { icon: 'add' })], 12, { stretch: false })),
    table([{ t: '', w: 70 }, { t: 'Item', w: 240 }, { t: 'Category', w: 140 }, { t: 'Type', w: 100 }, { t: 'Price', w: 100, mono: true }, { t: 'Status', w: 110 }, { t: '', w: 140 }],
      ITEMS.map((it, i) => [img(48, 48, '', { radius: 10 }), it[0], it[2], statusBadge(it[1]), '$' + it[3].toFixed(2), statusBadge(i === 5 ? 'Closed' : 'Active'), actions(['Edit', i === 5 ? 'Show' : 'Hide'])])),
  ], 'L5 (Gia Long)');

  screen(page, 'A07 Menu Item Form', 'ADMIN', 'Menu Items', [
    pageTitle('Add Menu Item', null, null),
    row([card([input('Item name', 'Oat Honey Latte', { value: true }), row([input('Category', 'Coffee', { value: true, select: true, grow: true }), input('Price ($)', '0', { value: true, grow: true, error: 'Price must be greater than 0' })], 16),
      input('Description', 'Double-shot espresso with wildflower honey and barista oat milk.', { value: true }), input('Image URL', 'https://…'), row([toggle(true), txt('Active', 'labelLg')], 10),
      row([spacer(), btn('Back', 'secondary'), btn('Save Item', 'primary')], 12)], { grow: true }), img(360, 300, 'Image preview')], 24, { align: 'MIN' }),
  ], 'L5 (Gia Long) – @Valid MenuItemDTO');

  screen(page, 'A08 Combos', 'ADMIN', 'Combos', [
    pageTitle('Combos', 'Chain-wide sets sold below the sum of their items (BR08).', btn('Add Combo', 'primary', { icon: 'add' })),
    row(COMBOS.map(c => card([img(300, 160, c[0], { stretch: true }), row([txt(c[0], 'titleLg', { grow: true }), statusBadge('Active')], 8), txt(c[1], 'bodyMd', { color: C.onSurfaceVariant, stretch: true }),
      row([money(c[2], { lg: true }), txt('$' + c[3].toFixed(2), 'bodyMd', { color: C.outline, strike: true }), badge('save $' + (c[3] - c[2]).toFixed(2), 'green'), spacer(), actions(['Edit', 'Hide'])], 10)], { grow: true })), 24),
  ], 'L7 (Gia Long)');

  screen(page, 'A09 Combo Form', 'ADMIN', 'Combos', [
    pageTitle('Edit Combo', 'Sunrise Combo', null),
    row([card([input('Combo name', 'Sunrise Combo', { value: true }), input('Description', 'Flat White + Butter Croissant + Berry cup', { value: true }),
      row([input('Start date', '2026-12-01', { value: true, grow: true }), input('End date', '2026-12-31', { value: true, grow: true })], 16),
      txt('Items in this combo', 'titleMd'), table([{ t: 'Menu item', w: 260 }, { t: 'Price', w: 100, mono: true }, { t: 'Quantity', w: 140 }], ITEMS.map((it, i) => [it[0], '$' + it[3].toFixed(2), box({ dir: 'row', gap: 14, pad: [6, 12], radius: 999, stroke: C.outlineVariant }, [txt('–', 'titleMd'), txt(String([1, 0, 1, 0, 1, 0][i]), 'monoMd'), txt('+', 'titleMd')])]))], { grow: true }),
    card([txt('Price check', 'titleLg'), summaryRow('Original price (sum of items)', 14.60), input('Combo price ($)', '14.90', { value: true, error: 'Combo price must be lower than the original price $14.60' }), summaryRow('Saving shown to customers', 0, { color: C.forest }),
      txt('At least 2 portions in total. Original price is recalculated on the server.', 'labelMd', { color: C.outline, stretch: true }), btn('Save Combo', 'primary'), btn('Back', 'secondary')], { w: 380, bg: C.surfaceLow })], 24, { align: 'MIN' }),
  ], 'L7 (Gia Long) – ComboDTO with lines[i].quantity');

  screen(page, 'A10 Chain Reports', 'ADMIN', 'Reports', reportBody('Chain Reports', true), 'F8 (Tiến Phát)');
}

// ---------------------------------------------------------------- cover / index page
function coverPage(page) {
  const swatches = [['Primary', C.primary], ['Forest', C.forest], ['Sage', C.sage], ['Lime', C.lime], ['Cream', C.cream], ['Surface', C.surface], ['Error', C.error]];
  const groups = [
    ['Customer & Guest', 'C01 Homepage (Three.js) • C02 Menu & Branch • C03 Item/Combo Detail • C04 Cart • C05 Checkout • C06 QR Payment • C07 My Orders • C08 Order Detail • C09 Profile • G01 Login • G02 Register • G03 403'],
    ['Staff', 'S01 Order Queue • S02 Order Detail & Payment • S03 Sold-out Today'],
    ['Branch Manager', 'M01 Dashboard • M02 Staff • M03 Branch Menu & Quota • M04 Pickup Slots • M05 Bulk Approval • M06 Flagged Customers • M07 Branch Report'],
    ['Admin', 'A01 Dashboard • A02 Branches • A03 Branch Form • A04 Accounts • A05 Categories • A06 Menu Items • A07 Item Form • A08 Combos • A09 Combo Form • A10 Chain Reports'],
  ];
  const f = box({ name: 'Cover', dir: 'col', w: W, gap: 32, pad: 64, bg: C.surfaceLow }, [
    row([box({ dir: 'row', w: 64, h: 64, radius: 999, bg: C.primary, justify: 'CENTER' }, [icon('eco', '#FFFFFF', 30)]), col([txt('Morning Leaf Cafe – Screen Map', 'displayLg'), txt('HSF302 Group Project • Coffee & Breakfast Ordering System (multi-branch) • 32 screens', 'bodyLg', { color: C.onSurfaceVariant })], 6)], 20),
    txt('Colors', 'headlineMd'),
    row(swatches.map(s => col([box({ dir: 'row', w: 140, h: 80, radius: 16, bg: s[1], stroke: C.outlineVariant }, []), txt(s[0], 'labelLg'), txt(s[1], 'monoMd', { color: C.outline })], 6)), 16, { stretch: false }),
    txt('Type', 'headlineMd'),
    col([txt('Display – Alata 48', 'displayLg'), txt('Headline – Alata 24', 'headlineMd'), txt('Title – Instrument Sans 18 SemiBold', 'titleLg'), txt('Body – Instrument Sans 14', 'bodyMd'), txt('$12.80 • #ML-0042 – Spline Sans Mono', 'monoLg', { color: C.primary })], 8),
    txt('Components', 'headlineMd'),
    row([btn('Order Now', 'primary'), btn('Secondary', 'secondary'), btn('Ghost', 'ghost'), btn('Reject', 'outlineDanger'), statusBadge('Pending'), statusBadge('Ready'), statusBadge('BULK'), statusBadge('Sold out'), toggle(true), toggle(false)], 12, { stretch: false }),
    txt('Pages in this file', 'headlineMd'),
    ...groups.map(g => card([txt(g[0], 'titleLg', { color: C.primary }), txt(g[1], 'bodyMd', { stretch: true })], { stretch: true, gap: 8 })),
    txt('Each frame has a green note above it with the task code (Excel: Project/Phan_Cong_Nhiem_Vu.xlsx) and the business rules it follows. Icons are placeholders named icon/<material-symbol>.', 'bodyMd', { color: C.onSurfaceVariant, width: W - 128 }),
  ]);
  page.appendChild(f);
}

// ---------------------------------------------------------------- main
async function main() {
  await loadFonts();
  const make = (name) => { const p = figma.createPage(); p.name = name; return p; };
  const cover = make('00 · Cover & Design System');
  const cust = make('01 · Customer & Guest');
  const staff = make('02 · Staff');
  const mgr = make('03 · Branch Manager');
  const admin = make('04 · Admin');

  coverPage(cover);
  customerScreens(cust);
  authScreens(cust);
  staffScreens(staff);
  managerScreens(mgr);
  adminScreens(admin);

  await figma.setCurrentPageAsync(cover);
  figma.viewport.scrollAndZoomIntoView(cover.children);
  figma.notify('Morning Leaf Cafe: 32 screens generated on 5 pages');
  figma.closePlugin();
}

main().catch(err => {
  console.error(err);
  figma.closePlugin('Error: ' + (err && err.message ? err.message : err));
});
