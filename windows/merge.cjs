'use strict'

const { isDeepStrictEqual: equal } = require('node:util')
const int = (n, min, max) => Number.isSafeInteger(n) && n >= min && n <= max
const day = n => int(n, -100000000, 100000000)
const nullable = check => value => value === null || check(value)
const string = value => typeof value === 'string'

function requireValid(ok) {
  if (!ok) throw new Error('Некорректный формат данных Чекопотама')
}

function index(rows, key) {
  requireValid(Array.isArray(rows))
  const result = new Map()
  for (const row of rows) {
    requireValid(row && typeof row === 'object' && !Array.isArray(row))
    const id = key(row)
    requireValid(!result.has(id))
    result.set(id, row)
  }
  return result
}

function validate(data) {
  requireValid(data?.format === 'chekopotam-backup' && data.version === 1 &&
    ['SYSTEM', 'DARK', 'LIGHT', 'GRAPHITE', 'COFFEE', 'AMOLED'].includes(data.theme))
  const entries = index(data.entries, e => {
    requireValid(Number.isSafeInteger(e.id) && e.id > 0 && string(e.title) && e.title.trim() &&
      ['HABIT', 'TASK'].includes(e.kind) && day(e.createdOn) &&
      nullable(day)(e.dueDate) && nullable(day)(e.taskCompletedOn) &&
      nullable(string)(e.tags) && nullable(string)(e.iconKey) &&
      nullable(n => int(n, -2147483648, 2147483647))(e.colorArgb) &&
      nullable(n => int(n, 0, 1439))(e.reminderMinuteOfDay))
    return e.id
  })
  function dated(rows, field, check) {
    return index(rows, row => {
      requireValid(entries.has(row.entryId) && day(row[field]) && check(row))
      return row.entryId + '/' + row[field]
    })
  }
  return {
    entries,
    schedules: dated(data.schedules, 'effectiveFrom', r => int(r.weekdaysMask, 0, 127)),
    statuses: dated(data.statuses, 'effectiveFrom', r => typeof r.archived === 'boolean'),
    completions: dated(data.completions, 'date', () => true)
  }
}

function conflict(key) {
  throw Object.assign(new Error('Конфликт синхронизации: ' + key), { code: 'CONFLICT' })
}

function choose(base, pc, phone, key) {
  if (equal(pc, phone) || equal(phone, base)) return pc
  if (equal(pc, base)) return phone
  conflict(key)
}

function mergeTags(base,pc,phone,key) {
  if (pc===phone || pc===base || phone===base) return choose(base,pc,phone,key)
  const parse=x=>x ? JSON.parse(x) : {}
  let a,b,c
  try { a=parse(base); b=parse(pc); c=parse(phone) } catch { conflict(key) }
  if (![a,b,c].every(x=>x && typeof x==='object' && !Array.isArray(x))) conflict(key)
  function combine(x={},y={},z={}) {
    return Object.fromEntries([...new Set([...Object.keys(x),...Object.keys(y),...Object.keys(z)])]
      .map(k=>[k,k==='counts'?combine(x[k],y[k],z[k]):choose(x[k],y[k],z[k],key+'/'+k)]))
  }
  return JSON.stringify(combine(a,b,c))
}

function merge(base, pc, phone) {
  const [previous, local, remote] = [base, pc, phone].map(validate)
  const result = { format: pc.format, version: pc.version, theme: pc.theme }
  for (const table of Object.keys(previous)) {
    const rows = result[table] = []
    const keys = new Set([...previous[table].keys(), ...local[table].keys(), ...remote[table].keys()])
    for (const key of keys) {
      const a = previous[table].get(key)
      const b = local[table].get(key)
      const c = remote[table].get(key)
      if (table === 'entries' && a) {
        // Entries are archived, never deleted. A missing entry suggests an unrelated database.
        if (!b || !c || b.kind !== a.kind || c.kind !== a.kind) conflict(key)
        rows.push(Object.fromEntries(Object.keys(a).map(field =>
          [field, (field==='tags'?mergeTags:choose)(a[field], b[field], c[field], key + '/' + field)])))
      } else {
        const row = choose(a, b, c, table + '/' + key)
        if (row) rows.push({ ...row })
      }
    }
  }
  return result
}

module.exports = { merge }
