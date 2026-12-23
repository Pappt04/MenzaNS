// Generates mockups.html, the source of mockups.fig. Run: node mockups.mjs
import { writeFileSync } from 'node:fs'
const I = {
  home: 'M3 10.5 12 3l9 7.5V21h-6v-6H9v6H3z', menu: 'M4 6h16M4 12h16M4 18h10', stats: 'M5 21V11M12 21V4M19 21v-7',
  card: 'M3 5h18v14H3zM3 10h18', gear: 'M4 7h10M18 7h2M4 17h2M10 17h10M16 4.5v5M8 14.5v5', down: 'M12 5v14M6 13l6 6 6-6', up: 'M12 19V5M6 11l6-6 6 6',
  cup: 'M4 9h12v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM16 11h2a2 2 0 0 1 0 5h-2M8 3v3M12 3v3',
  fork: 'M6 3v6a2 2 0 0 0 4 0V3M8 11v10M17 21V3c-3 1-4 5-4 9h4', moon: 'M20 14A8.5 8.5 0 1 1 10 4a7 7 0 0 0 10 10z',
  nfc: 'M6 8a8 8 0 0 1 0 8M10 6a12 12 0 0 1 0 12M14 4a16 16 0 0 1 0 16', plus: 'M12 5v14M5 12h14', minus: 'M5 12h14', right: 'M9 5l7 7-7 7',
}
const ic = (n, c, s = 24) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="${c}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="${I[n]}"/></svg>`
const css = o => Object.entries(o).map(([k, v]) => `${k}:${typeof v === 'number' && !/weight|grow|shrink|opacity|line-height/.test(k) ? v + 'px' : v}`).join(';')
const box = (o, ...c) => `<div style="${css({ display: 'flex', 'flex-shrink': 0, 'box-sizing': 'border-box', ...o })}">${c.join('')}</div>`
const col = (o, ...c) => box({ 'flex-direction': 'column', ...o }, ...c)
const row = (o, ...c) => box({ 'flex-direction': 'row', 'align-items': 'center', ...o }, ...c)
const t = (s, size, color, weight = 400, o = {}) => `<div style="${css({ 'font-size': size, color, 'font-weight': weight, 'line-height': 1.25, 'white-space': 'nowrap', 'flex-shrink': 0, ...o })}">${s}</div>`
const W = 390, H = 844
const DISH = ['Čorba od povrća', 'Pileći batak, pire krompir', 'Kupus salata', 'Jabuka']
const F = [20, 34, 52, 70, 84, 88, 76, 64, 52, 43, 36, 30, 25, 20, 15, 10, 5], NOW = 7
const MEALS = [['Breakfast', 12, 'cup'], ['Lunch', 18, 'fork'], ['Dinner', 15, 'moon']]
const WEEKS = [['1–6', 1, 4, 2], ['7–13', 2, 4, 2], ['14–20', 2, 4, 2], ['21–23', 1, 2, 1]]
const EATEN = [6, 14, 7]
const FACTS = [['Card number', '212345678'], ['Index', 'SV 12/2023'], ['Issued', '5 Oct 2025'], ['Renew by', '31 Oct 2027']]
const bars = (h, w, gap, on, past, next) => row({ height: h, gap, 'align-items': 'flex-end' }, ...F.map((v, i) => box({ width: w, height: Math.round(v / 88 * h), background: i === NOW ? on : i < NOW ? past : next, 'border-radius': 3 })))
const hours = (c, w) => row({ width: w, 'justify-content': 'space-between' }, ...['11:00', '12:00', '13:00', '14:00', '15:00'].map(x => t(x, 13, c)))
const stat = c => row({ width: W, height: 44, padding: '0 24px', 'justify-content': 'space-between' }, t('12:40', 15, c, 600), t('5G  82%', 14, c, 500))
const screen = (name, bg, ...c) => `<div data-name="${name}" title="${name}" style="${css({ position: 'relative', display: 'flex', 'flex-direction': 'column', width: W, height: H, background: bg, 'border-radius': 36, overflow: 'hidden', 'flex-shrink': 0 })}">${c.join('')}</div>`
const nav = (bg, fg, onBg, onFg, a) => row({ position: 'absolute', left: 0, top: H - 84, width: W, height: 84, background: bg, padding: '0 16px 12px', 'justify-content': 'space-between' },
  ...[['home', 'Home'], ['menu', 'Menu'], ['stats', 'Stats'], ['card', 'Card']].map(([i, l], k) => col({ width: 80, 'align-items': 'center', gap: 4 },
    row({ width: 60, height: 32, 'border-radius': 16, background: k === a ? onBg : bg, 'justify-content': 'center' }, ic(i, k === a ? onFg : fg)), t(l, 13, fg, k === a ? 700 : 500))))
const stack = (k, unit, w, colors) => col({ gap: 3, 'justify-content': 'flex-end' }, ...[3, 2, 1].map(m => box({ width: w, height: WEEKS[k][m] * unit, background: colors[m - 1], 'border-radius': 5 })))
const weekChart = (h, unit, w, colors, c, width) => row({ width, 'justify-content': 'space-between', 'align-items': 'flex-end' }, ...WEEKS.map((x, k) => col({ 'align-items': 'center', gap: 8, height: h, 'justify-content': 'flex-end' }, t(String(x[1] + x[2] + x[3]), 17, c, 700), stack(k, unit, w, colors), t(x[0], 13, c))))

// A: Tiles. The logo's four tiles become the home screen.
const cy = 'var(--a-cyan)', ink = 'var(--a-ink)', wh = '#ffffff', pale = '#b8f2ff'
const tile = (o, ...c) => col({ background: ink, padding: 18, ...o }, ...c)
const headA = s => row({ width: W, height: 60, padding: '0 20px', 'justify-content': 'space-between' }, t(s, 30, ink, 700), ic('gear', ink, 26))
const A = [
  screen('A Tiles / Home', cy, stat(ink), headA('Lunch until 15:00'), col({ padding: '4px 16px', gap: 10 },
    row({ gap: 10, 'align-items': 'stretch' },
      tile({ width: 219, height: 214, 'border-radius': '90px 40px 24px 40px', padding: '26px 24px', 'justify-content': 'flex-end' }, t('Wait now', 16, pale, 500), row({ 'align-items': 'baseline', gap: 6 }, t('12', 92, wh, 700, { 'line-height': 1 }), t('min', 24, wh, 500)), row({ gap: 6 }, ic('down', cy, 18), t('Getting shorter', 15, cy, 600))),
      tile({ width: 129, height: 214, 'border-radius': '0px 0px 48px 48px', 'align-items': 'center', 'justify-content': 'center', gap: 6 }, ic('fork', cy, 28), t('18', 56, wh, 700, { 'line-height': 1 }), t('lunches left', 15, pale, 500), row({ height: 44, padding: '0 16px', background: cy, 'border-radius': 22, 'margin-top': 8 }, t('Use one', 15, ink, 700)))),
    row({ gap: 10, 'align-items': 'stretch' },
      tile({ width: 129, height: 178, 'border-radius': '40px 0px 40px 0px', 'justify-content': 'space-between' }, ...[0, 2].map(i => col({}, t(String(MEALS[i][1]), 34, wh, 700, { 'line-height': 1.1 }), t(i ? 'dinners' : 'breakfasts', 14, pale, 500))), t('1,250 RSD', 16, cy, 700)),
      tile({ width: 219, height: 178, 'border-radius': '0px 40px 0px 0px', gap: 6 }, t('On the menu', 14, cy, 600), ...DISH.map(d => t(d, 15, wh, 500, { width: 183, 'white-space': 'normal' })))),
    tile({ width: 358, height: 190, 'border-radius': '24px 24px 40px 40px', gap: 12 }, row({ 'justify-content': 'space-between', width: 322 }, t('Quiet from 14:00', 19, wh, 700), t('Peak 12:15', 14, pale, 500)), bars(84, 15, 4, cy, '#4c4c4b', '#8b8b89'), hours(pale, 322))),
    nav(cy, ink, ink, cy, 0)),
  screen('A Tiles / Card', cy, stat(ink), headA('Card'), col({ padding: '4px 16px', gap: 10 },
    tile({ width: 358, height: 212, 'border-radius': '90px 40px 24px 40px', padding: '28px 28px 24px', 'justify-content': 'space-between' }, row({ 'justify-content': 'flex-end', width: 302 }, ic('nfc', cy, 34)), col({ gap: 2 }, t('Ana Anić', 32, wh, 700), t('Faculty of Technical Sciences', 16, pale, 500), t('SV 12/2023', 16, pale, 500))),
    row({ gap: 10 }, ...MEALS.map(([l, n, i], k) => tile({ width: 112.6, height: 132, 'border-radius': ['24px 24px 24px 48px', '0px', '24px 24px 48px 24px'][k], 'align-items': 'center', 'justify-content': 'center', gap: 4 }, ic(i, cy, 22), t(String(n), 42, wh, 700, { 'line-height': 1.1 }), t(l, 14, pale, 500)))),
    tile({ width: 358, 'border-radius': 24, padding: '8px 20px' }, ...FACTS.map(([a, b]) => row({ width: 318, height: 42, 'justify-content': 'space-between' }, t(a, 15, pale), t(b, 16, wh, 600)))),
    row({ width: 358, height: 72, background: wh, 'border-radius': 36, 'justify-content': 'center', gap: 14 }, ic('nfc', ink, 30), col({}, t('Hold card to phone to update', 17, ink, 700), t('Last read today at 08:12', 14, ink, 500)))),
    nav(cy, ink, ink, cy, 3)),
  screen('A Tiles / Stats', cy, stat(ink), headA('December'), col({ padding: '4px 16px', gap: 10 },
    row({ gap: 10 }, tile({ width: 174, height: 150, 'border-radius': '72px 32px 24px 32px', 'justify-content': 'flex-end' }, t('27', 62, wh, 700, { 'line-height': 1 }), t('meals eaten', 15, pale, 500)), tile({ width: 174, height: 150, 'border-radius': '0px 0px 40px 40px', 'justify-content': 'flex-end' }, t('2,646', 46, wh, 700, { 'line-height': 1.1 }), t('RSD spent', 15, pale, 500))),
    tile({ width: 358, height: 306, 'border-radius': 24, gap: 14 }, t('Meals by week', 19, wh, 700), weekChart(218, 17, 56, ['#8b8b89', cy, wh], wh, 322)),
    tile({ width: 358, 'border-radius': '24px 24px 40px 40px', padding: '10px 20px' }, ...MEALS.map(([l, , i], k) => row({ width: 318, height: 46, gap: 12 }, ic(i, ['#a9a9a7', cy, wh][k], 22), t(l, 16, wh, 500, { width: 230 }), t(String(EATEN[k]), 20, wh, 700))))),
    nav(cy, ink, ink, cy, 2)),
]

// B: Queue. The queue colours the screen; everything else sits on a sheet.
const go = 'var(--b-go)', mint = '#c9f5dd', bi = 'var(--b-ink)', mut = '#5b6660', line = '#e3e8e5'
const sheet = (top, ...c) => col({ position: 'absolute', left: 0, top, width: W, height: H - top, background: wh, 'border-radius': '32px 32px 0px 0px', padding: '24px 24px 0', gap: 18 }, ...c)
const headB = s => row({ width: W, height: 48, padding: '0 24px', 'justify-content': 'space-between' }, t(s, 17, mint, 600), ic('gear', wh, 24))
const navB = a => nav(wh, bi, '#d5f3e2', go, a)
const B = [
  screen('B Queue / Home', go, stat(wh), headB('Lunch until 15:00'),
    col({ padding: '6px 24px' }, t('Short queue', 26, wh, 600), row({ 'align-items': 'baseline', gap: 10 }, t('12', 128, wh, 700, { 'line-height': 1 }), t('min wait', 26, wh, 500)), row({ gap: 6, 'margin-top': 4 }, ic('down', mint, 20), t('Getting shorter. Quiet from 14:00.', 16, mint, 500)), box({ height: 18 }), bars(96, 16, 4.3, wh, '#2f8a68', '#6cb898'), box({ height: 8 }), hours(mint, 342)),
    sheet(444, row({ width: 342, 'justify-content': 'space-between', 'align-items': 'flex-end' }, ...MEALS.map(([l, n], k) => col({ 'align-items': 'flex-start' }, t(String(n), k === 1 ? 52 : 36, k === 1 ? bi : mut, 700, { 'line-height': 1.1 }), t(l, 15, k === 1 ? bi : mut, k === 1 ? 700 : 500))), col({ 'align-items': 'flex-end' }, t('1,250', 24, bi, 700), t('RSD', 14, mut, 500))),
      row({ width: 342, height: 54, background: bi, 'border-radius': 27, 'justify-content': 'center' }, t('Use a lunch token', 17, wh, 600)),
      col({ gap: 5 }, t('On the menu', 17, bi, 700), ...[`${DISH[0]}, ${DISH[2].toLowerCase()}`, DISH[1], DISH[3]].map(d => t(d, 16, mut)))),
    navB(0)),
  screen('B Queue / Card', go, stat(wh), headB('Card'), col({ padding: '4px 24px' }, t('Ana Anić', 38, wh, 700), t('Faculty of Technical Sciences', 17, mint, 500), t('SV 12/2023', 17, mint, 500)),
    sheet(236, row({ width: 342, height: 116, background: '#e8f8ef', 'border-radius': 24, padding: '0 22px', gap: 18 }, ic('nfc', go, 44), col({ gap: 3 }, t('Hold card to phone', 19, bi, 700), t('Updates tokens and balance', 15, mut), t('Last read today at 08:12', 14, mut))),
      row({ width: 342, 'justify-content': 'space-between' }, ...MEALS.map(([l, n]) => col({}, t(String(n), 44, bi, 700, { 'line-height': 1.1 }), t(l, 15, mut, 500))), col({ 'align-items': 'flex-end', 'justify-content': 'flex-end', height: 74 }, t('1,250', 24, bi, 700), t('RSD', 14, mut, 500))),
      col({}, ...FACTS.map(([a, b]) => row({ width: 342, height: 50, 'justify-content': 'space-between', 'border-top': `1px solid ${line}` }, t(a, 16, mut), t(b, 16, bi, 600))))),
    navB(3)),
  screen('B Queue / Stats', go, stat(wh), headB('December'), col({ padding: '4px 24px' }, row({ 'align-items': 'baseline', gap: 10 }, t('27', 84, wh, 700, { 'line-height': 1 }), t('meals', 24, wh, 500)), t('2,646 RSD spent so far', 17, mint, 500)),
    sheet(248, t('Meals by week', 19, bi, 700), weekChart(226, 18, 62, ['#a5dcc1', go, bi], bi, 342), col({}, ...MEALS.map(([l], k) => row({ width: 342, height: 46, gap: 12, 'border-top': `1px solid ${line}` }, box({ width: 14, height: 14, 'border-radius': 7, background: ['#a5dcc1', go, bi][k] }), t(l, 16, bi, 500, { width: 280 }), t(String(EATEN[k]), 18, bi, 700))))),
    navB(2)),
]

// C: Bonovi. Tokens are paper meal vouchers you tear off.
const y = 'var(--c-breakfast)', r = 'var(--c-lunch)', v = 'var(--c-dinner)', ci = '#231a1c', cm = '#6c5f62', cl = '#eee6e8'
const TC = [y, r, v], TF = [ci, wh, wh]
const notch = (x, yy) => box({ position: 'absolute', left: x, top: yy, width: 20, height: 20, 'border-radius': 10, background: wh })
const ticket = (k, h, big) => row({ position: 'relative', width: 350, height: h, background: TC[k], 'border-radius': 14, overflow: 'hidden' },
  col({ width: 238, height: h, padding: '14px 20px', 'justify-content': big ? 'space-between' : 'center' }, row({ gap: 10 }, ic(MEALS[k][2], TF[k], 22), t(MEALS[k][0], big ? 24 : 20, TF[k], 700)), ...(big ? [col({ gap: 1 }, ...DISH.slice(0, 3).map(d => t(d, 15, TF[k], 500)))] : [])),
  col({ width: 112, height: h, 'border-left': `2px dashed ${TF[k]}`, 'align-items': 'center', 'justify-content': 'center' }, t(String(MEALS[k][1]), big ? 58 : 38, TF[k], 700, { 'line-height': 1.05 }), ...(big ? [t('Use one', 15, TF[k], 700)] : [])), notch(228, -10), notch(228, h - 10))
const headC = (a, b) => row({ width: W, height: 60, padding: '0 20px', 'justify-content': 'space-between' }, t(a, 30, ci, 700), b)
const navC = a => nav(wh, ci, ci, wh, a)
const C = [
  screen('C Bonovi / Home', wh, stat(ci), headC('Wednesday', row({ height: 36, padding: '0 14px', background: cl, 'border-radius': 18 }, t('1,250 RSD', 15, ci, 700))),
    col({ padding: '4px 20px', gap: 10 }, ticket(0, 88), ticket(1, 184, 1), ticket(2, 88),
      col({ width: 350, 'margin-top': 14, gap: 12 }, row({ width: 350, 'justify-content': 'space-between', 'align-items': 'flex-end' }, col({}, t('Queue right now', 16, cm, 500), row({ 'align-items': 'baseline', gap: 6 }, t('12', 60, ci, 700, { 'line-height': 1 }), t('min', 22, ci, 500))), col({ 'align-items': 'flex-end' }, row({ gap: 4 }, ic('down', r, 18), t('Getting shorter', 16, r, 700)), t('Quiet from 14:00', 15, cm, 500))),
        bars(86, 16, 4.8, r, cl, '#c9bcbf'), hours(cm, 350))),
    navC(0)),
  screen('C Bonovi / Card', wh, stat(ci), headC('Card', ic('gear', ci, 26)), col({ padding: '4px 20px', gap: 16 },
    col({ width: 350, height: 206, background: ci, 'border-radius': 20, overflow: 'hidden', 'justify-content': 'space-between' }, row({ width: 350, padding: '22px 22px 0', 'justify-content': 'space-between', 'align-items': 'flex-start' }, col({ gap: 2 }, t('Ana Anić', 30, wh, 700), t('Faculty of Technical Sciences', 15, '#d9cdd0', 500), t('SV 12/2023', 15, '#d9cdd0', 500)), ic('nfc', wh, 30)), row({}, ...MEALS.map(([l, n], k) => row({ width: 116.7, height: 64, background: TC[k], 'justify-content': 'center', gap: 8 }, ic(MEALS[k][2], TF[k], 20), t(String(n), 30, TF[k], 700))))),
    row({ width: 350, height: 92, 'border-radius': 20, border: `2px dashed ${r}`, padding: '0 20px', gap: 16 }, ic('nfc', r, 38), col({ gap: 2 }, t('Hold card to phone', 19, ci, 700), t('Last read today at 08:12', 15, cm))),
    col({}, ...[['Cash balance', '1,250 RSD'], ...FACTS].map(([a, b]) => row({ width: 350, height: 50, 'justify-content': 'space-between', 'border-bottom': `1px solid ${cl}` }, t(a, 16, cm), t(b, 16, ci, 600))))),
    navC(3)),
  screen('C Bonovi / Stats', wh, stat(ci), headC('December', ic('gear', ci, 26)), col({ padding: '4px 20px', gap: 18 },
    row({ width: 350, 'justify-content': 'space-between', 'align-items': 'flex-end' }, row({ 'align-items': 'baseline', gap: 8 }, t('27', 76, ci, 700, { 'line-height': 1 }), t('meals', 22, ci, 500)), col({ 'align-items': 'flex-end' }, t('2,646 RSD', 22, ci, 700), t('spent so far', 15, cm))),
    row({ width: 350, gap: 4 }, ...EATEN.map((n, k) => row({ width: Math.round(342 * n / 27), height: 60, background: TC[k], 'border-radius': 10, 'justify-content': 'center', gap: 8 }, ic(MEALS[k][2], TF[k], 20), t(String(n), 24, TF[k], 700)))),
    t('Meals by week', 19, ci, 700), weekChart(360, 34, 66, TC, ci, 350)),
    navC(2)),
]
const lane = (name, note, s) => col({ gap: 24 }, col({ gap: 4 }, t(name, 40, '#1d1d1f', 700), t(note, 20, '#55555a')), row({ gap: 40, 'align-items': 'flex-start' }, ...s))
writeFileSync(new URL('mockups.html', import.meta.url), `<!doctype html><html><head><meta charset="utf-8"><title>MenzaNS mockups</title>
<style>@import url('https://fonts.googleapis.com/css2?family=Outfit:wght@400;500;600;700&display=swap');
:root{--a-cyan:#00d1ff;--a-ink:#272727;--b-go:#0b6b4a;--b-ink:#14211b;--c-breakfast:#ffc83d;--c-lunch:#d93a2b;--c-dinner:#3d3a94}
body{margin:0;font-family:Outfit,sans-serif;background:#dcdce0}</style></head><body>
${col({ width: 1410, padding: 60, gap: 80, background: '#dcdce0' }, lane('A. Tiles', "The logo's four tiles are the home screen", A), lane('B. Queue', 'The queue fills the screen and sets its colour', B), lane('C. Bonovi', 'Tokens are meal vouchers you tear off', C))}
</body></html>`)
export { ic, box, col, row, t, W, H, DISH, F, MEALS, WEEKS, EATEN, FACTS, hours, screen }
