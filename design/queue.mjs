// Generates queue.html, the source of queue.fig: direction B in the university's blue. Run: node queue.mjs
import { writeFileSync } from 'node:fs'
import { ic, box, col, row, t, W, H, DISH, F, MEALS, WEEKS, EATEN, FACTS, hours, screen } from './mockups.mjs'
const wh = '#ffffff'
const light = { sheet: wh, ink: '#0d1f2d', mut: '#56646f', line: '#dfe7ed', btn: '#0d1f2d', onBtn: wh, acc: 'var(--blue)', soft: '#e6edf7', mid: '#a6bfde' }
const BLUE = { ...light, field: 'var(--blue)', pale: '#dbe7f6', past: '#5c80ad', next: '#a6bfde' }
const RED = { ...light, field: 'var(--red)', pale: '#ffe0de', past: '#d9565b', next: '#f0a3a3' }
const DARK = { sheet: '#12181f', ink: '#ebf0f7', mut: '#a3afbf', line: '#28323f', btn: '#9dbdea', onBtn: '#10233c', acc: '#9dbdea', soft: '#233a58', mid: '#4f6f99', field: '#1c3658', pale: '#cfdef2', past: '#36567f', next: '#7898c4' }

const status = (c, time = '12:40') => row({ width: W, height: 44, padding: '0 24px', 'justify-content': 'space-between' }, t(time, 15, c, 600), t('5G  82%', 14, c, 500))
const head = (k, s) => row({ width: W, height: 48, padding: '0 24px', 'justify-content': 'space-between' }, t(s, 17, k.pale, 600), ic('gear', wh, 24))
const sheet = (k, top, ...c) => col({ position: 'absolute', left: 0, top, width: W, height: H - top, background: k.sheet, 'border-radius': '32px 32px 0px 0px', padding: '24px 24px 0', gap: 18 }, ...c)
const nav = (k, a) => row({ position: 'absolute', left: 0, top: H - 84, width: W, height: 84, background: k.sheet, padding: '0 16px 12px', 'justify-content': 'space-between' },
  ...[['home', 'Home'], ['menu', 'Menu'], ['stats', 'Stats'], ['card', 'Card']].map(([i, l], n) => col({ width: 80, 'align-items': 'center', gap: 4 },
    row({ width: 60, height: 32, 'border-radius': 16, background: n === a ? k.soft : k.sheet, 'justify-content': 'center' }, ic(i, n === a ? k.acc : k.ink)), t(l, 13, k.ink, n === a ? 700 : 500))))
const bars = (k, now) => row({ height: 96, gap: 4.3, 'align-items': 'flex-end' }, ...F.map((v, i) => box({ width: 16, height: Math.round(v / 88 * 96), background: i === now ? wh : i < now ? k.past : k.next, 'border-radius': 3 })))
const button = (k, s) => row({ width: 342, height: 54, background: k.btn, 'border-radius': 27, 'justify-content': 'center' }, t(s, 17, k.onBtn, 600))
const balance = k => col({ 'align-items': 'flex-end' }, t('1,250', 24, k.ink, 700), t('RSD', 14, k.mut, 500))

const home = (name, k, title, min, icon, note, now) => screen(name, k.field, status(wh, now === 5 ? '12:15' : '12:40'), head(k, 'Lunch until 15:00'),
  col({ padding: '6px 24px' }, row({ width: 342, height: 44, 'justify-content': 'space-between' }, t(title, 26, wh, 600), row({ height: 44, padding: '0 18px', 'border-radius': 22, border: `2px solid ${k.next}` }, t('Report wait', 15, wh, 600))),
    row({ 'align-items': 'baseline', gap: 10 }, t(String(min), 120, wh, 700, { 'line-height': 1 }), t('min wait', 26, wh, 500)),
    row({ gap: 6, 'margin-top': 4 }, ic(icon, k.pale, 20), t(note, 16, k.pale, 500)), box({ height: 16 }), bars(k, now), box({ height: 8 }), hours(k.pale, 342)),
  sheet(k, 452, row({ width: 342, 'justify-content': 'space-between', 'align-items': 'flex-end' }, ...MEALS.map(([l, n], i) => col({}, t(String(n), i === 1 ? 52 : 36, i === 1 ? k.ink : k.mut, 700, { 'line-height': 1.1 }), t(l, 15, i === 1 ? k.ink : k.mut, i === 1 ? 700 : 500))), balance(k)),
    button(k, 'Use a lunch token'),
    col({ gap: 4 }, t('On the menu', 17, k.ink, 700), ...[`${DISH[0]}, ${DISH[2].toLowerCase()}`, DISH[1], DISH[3]].map(d => t(d, 16, k.mut)))),
  nav(k, 0))

const DAYS = [['Mon', 21], ['Tue', 22], ['Wed', 23], ['Thu', 24], ['Fri', 25], ['Sat', 26]]
const DAYMENU = [['Breakfast', '07:00–10:00', ['Kajgana sa sirom', 'Jogurt']], ['Lunch', '11:00–15:00', DISH], ['Dinner', '17:00–20:30', ['Testenina sa tunjevinom', 'Zelena salata', 'Puding']]]
const menu = k => screen('Menu', k.field, status(wh), head(k, 'Menu'), col({ padding: '4px 24px', gap: 14 }, t('Wednesday', 38, wh, 700),
  row({ width: 342, 'justify-content': 'space-between' }, ...DAYS.map(([d, n], i) => col({ width: 50, height: 62, 'border-radius': 16, background: i === 2 ? wh : k.field, 'align-items': 'center', 'justify-content': 'center' }, t(d, 14, i === 2 ? k.acc : k.pale, 500), t(String(n), 20, i === 2 ? k.acc : wh, 700))))),
  sheet(k, 246, ...DAYMENU.map(([m, h, d], i) => col({ width: 342, gap: 4, ...(i ? { 'border-top': `1px solid ${k.line}`, 'padding-top': 14 } : {}) },
    row({ width: 342, height: 30, gap: 10 }, ic(MEALS[i][2], i === 1 ? k.acc : k.mut, 22), t(m, 19, k.ink, 700), ...(i === 1 ? [row({ height: 24, padding: '0 10px', background: k.soft, 'border-radius': 12 }, t('Now', 13, k.acc, 700))] : []), box({ 'flex-grow': 1 }), t(h, 14, k.mut, 500)), ...d.map(x => t(x, 16, k.mut))))),
  nav(k, 1))

const card = k => screen('Card', k.field, status(wh), head(k, 'Card'), col({ padding: '4px 24px' }, t('Ana Anić', 38, wh, 700), t('Faculty of Technical Sciences', 17, k.pale, 500), t('SV 12/2023', 17, k.pale, 500)),
  sheet(k, 236, row({ width: 342, height: 116, background: k.soft, 'border-radius': 24, padding: '0 22px', gap: 18 }, ic('nfc', k.acc, 44), col({ gap: 3 }, t('Hold card to phone', 19, k.ink, 700), t('Updates tokens and balance', 15, k.mut), t('Last read today at 08:12', 14, k.mut))),
    row({ width: 342, 'justify-content': 'space-between' }, ...MEALS.map(([l, n]) => col({}, t(String(n), 44, k.ink, 700, { 'line-height': 1.1 }), t(l, 15, k.mut, 500))), col({ 'justify-content': 'flex-end', height: 74 }, balance(k))),
    col({}, ...FACTS.map(([a, b]) => row({ width: 342, height: 50, 'justify-content': 'space-between', 'border-top': `1px solid ${k.line}` }, t(a, 16, k.mut), t(b, 16, k.ink, 600))))),
  nav(k, 3))

const stats = k => { const c = [k.mid, k.acc, k.ink]; return screen('Stats', k.field, status(wh), head(k, 'December'), col({ padding: '4px 24px' }, row({ 'align-items': 'baseline', gap: 10 }, t('27', 84, wh, 700, { 'line-height': 1 }), t('meals', 24, wh, 500)), t('2,646 RSD spent so far', 17, k.pale, 500)),
  sheet(k, 248, t('Meals by week', 19, k.ink, 700),
    row({ width: 342, 'justify-content': 'space-between', 'align-items': 'flex-end' }, ...WEEKS.map(x => col({ 'align-items': 'center', gap: 8, height: 222, 'justify-content': 'flex-end' }, t(String(x[1] + x[2] + x[3]), 17, k.ink, 700), col({ gap: 3 }, ...[3, 2, 1].map(m => box({ width: 62, height: x[m] * 18, background: c[m - 1], 'border-radius': 5 }))), t(x[0], 13, k.ink)))),
    col({}, ...MEALS.map(([l], i) => row({ width: 342, height: 46, gap: 12, 'border-top': `1px solid ${k.line}` }, box({ width: 14, height: 14, 'border-radius': 7, background: c[i] }), t(l, 16, k.ink, 500, { width: 280 }), t(String(EATEN[i]), 18, k.ink, 700))))),
  nav(k, 2)) }

const round = (k, i) => row({ width: 72, height: 72, 'border-radius': 36, background: k.soft, 'justify-content': 'center' }, ic(i, k.acc, 30))
const token = k => screen('Phones without NFC: edit tokens', k.field, status(wh), head(k, 'Lunch until 15:00'), col({ padding: '6px 24px' }, row({ height: 44 }, t('Short queue', 26, wh, 600)), row({ 'align-items': 'baseline', gap: 10 }, t('12', 120, wh, 700, { 'line-height': 1 }), t('min wait', 26, wh, 500))),
  sheet(k, 330, row({ width: 342, 'justify-content': 'space-between' }, col({}, t('Lunch tokens', 26, k.ink, 700), t('11:00–15:00, 120 RSD each', 16, k.mut)), t('Close', 16, k.acc, 700)),
    row({ width: 342, height: 130, 'justify-content': 'space-between' }, round(k, 'minus'), t('18', 104, k.ink, 700, { 'line-height': 1 }), round(k, 'plus')),
    row({ width: 342, 'justify-content': 'space-between' }, t('Return, +120 RSD', 14, k.mut, 500), t('Buy, −120 RSD', 14, k.mut, 500)),
    button(k, 'Use a lunch token'), row({ width: 342, height: 50, 'justify-content': 'space-between', 'border-top': `1px solid ${k.line}` }, t('Balance', 16, k.mut), t('1,250 RSD', 16, k.ink, 700))))

const field = (k, l, v) => col({ width: 342, gap: 6 }, t(l, 15, k.mut, 500), row({ width: 342, height: 60, padding: '0 18px', 'border-radius': 16, border: `2px solid ${v ? k.acc : k.mut}` }, t(v, 22, k.ink, 600)))
const report = k => screen('Report wait', k.field, status(wh), head(k, 'Lunch until 15:00'), col({ padding: '6px 24px' }, row({ height: 44 }, t('Short queue', 26, wh, 600)), row({ 'align-items': 'baseline', gap: 10 }, t('12', 120, wh, 700, { 'line-height': 1 }), t('min wait', 26, wh, 500))),
  sheet(k, 330, row({ width: 342, 'justify-content': 'space-between' }, col({}, t('Report wait', 26, k.ink, 700), t('Fill in one or both', 16, k.mut)), t('Close', 16, k.acc, 700)),
    field(k, 'Your wait, in minutes', '10'), field(k, 'People in the queue', ''), button(k, 'Send')))
const toggle = (k, on) => row({ width: 52, height: 32, 'border-radius': 16, background: on ? k.acc : k.mut, padding: 4, 'justify-content': on ? 'flex-end' : 'flex-start' }, box({ width: 24, height: 24, 'border-radius': 12, background: k.sheet }))
const SET = [['Look', [['Language', 'English'], ['Dark theme', false], ['Match phone colours', false]]], ['Meals', [['Prices', 'Budget'], ['Warn when tokens run low', '5 left'], ['Busy above', '70%']]], ['At the canteen', [['Detect visits', true], ['Use tokens automatically', true], ['Detection area and timing', '']]], ['More', [['Permissions', ''], ['Useful links', '']]]]
const settings = k => screen('Settings', k.field, status(wh), row({ width: W, height: 64, padding: '0 24px', 'justify-content': 'space-between' }, t('Settings', 30, wh, 700), t('Done', 17, wh, 700)),
  sheet({ ...k }, 120, ...SET.map(([h, r]) => col({ width: 342 }, t(h, 15, k.acc, 700), ...r.map(([a, b]) => row({ width: 342, height: 44, 'justify-content': 'space-between' }, t(a, 17, k.ink, 500), typeof b === 'boolean' ? toggle(k, b) : row({ gap: 6 }, ...(b ? [t(b, 16, k.mut)] : []), ic('right', k.mut, 18)))))), t('Student project, not affiliated with the University', 14, k.mut)))

const SHORT = ['Short queue', 12, 'down', 'Getting shorter. Quiet from 14:00.', 7]
const LANES = [
  ['Home', home('Home', BLUE, ...SHORT), home('Home, long queue', RED, 'Long queue', 34, 'up', 'Getting longer. Quiet from 14:00.', 5), home('Home, dark', DARK, ...SHORT)],
  ['Other tabs', menu(BLUE), card(BLUE), stats(BLUE)],
  ['Details', report(BLUE), settings(BLUE), token(BLUE)],
]
const cap = s => { const n = s.match(/data-name="([^"]+)"/)[1]; return col({ gap: 14 }, t(n, 22, '#3c3c42', 600), s) }
writeFileSync(new URL('queue.html', import.meta.url), `<!doctype html><html><head><meta charset="utf-8"><title>MenzaNS Queue</title>
<style>@import url('https://fonts.googleapis.com/css2?family=Outfit:wght@400;500;600;700&display=swap');
:root{--blue:#365f91;--red:#c4141c}
body{margin:0;font-family:Outfit,sans-serif;background:#dcdce0}</style></head><body>
${col({ width: 1370, padding: 60, gap: 70, background: '#dcdce0' }, ...LANES.map(([, ...s]) => row({ gap: 40, 'align-items': 'flex-start' }, ...s.map(cap))))}
</body></html>`)
