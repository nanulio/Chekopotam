'use strict'
const test = require('node:test')
const assert = require('node:assert/strict')
const { merge } = require('./merge.cjs')
const empty = () => ({
  format: 'chekopotam-backup', version: 1, theme: 'SYSTEM',
  entries: [], schedules: [], statuses: [], completions: []
})
function snapshot(id = 1) {
  const data = empty()
  data.entries.push({ id, title: 'Чтение', kind: 'HABIT', createdOn: 1,
    dueDate: null, taskCompletedOn: null, iconKey: null, tags: null,
    colorArgb: null, reminderMinuteOfDay: null })
  data.schedules.push({ entryId: id, effectiveFrom: 1, weekdaysMask: 127 })
  data.completions.push({ entryId: id, date: 2 })
  return data
}

test('first pairing preserves both sets and local theme', () => {
  const pc = snapshot(1234567890)
  pc.theme = 'DARK'
  const synced = merge(empty(), pc, snapshot())
  assert.equal(synced.entries.length, 2)
  assert.equal(synced.completions.length, 2)
  assert.equal(synced.theme, 'DARK')
  assert.deepEqual(merge(synced, synced, synced), synced)
})

test('independent edits, unchecking, archive and schedule', () => {
  const pc = snapshot(), phone = snapshot()
  pc.entries[0].title = 'Книга'
  phone.entries[0].reminderMinuteOfDay = 540
  pc.completions = []
  phone.completions.push({ entryId: 1, date: 3 })
  phone.statuses.push({ entryId: 1, effectiveFrom: 4, archived: true })
  pc.schedules[0].weekdaysMask = 31
  const result = merge(snapshot(), pc, phone)
  assert.deepEqual(result.entries[0], { ...pc.entries[0], reminderMinuteOfDay: 540 })
  assert.deepEqual(result.completions, [{ entryId: 1, date: 3 }])
  assert.deepEqual(result.statuses, phone.statuses)
  assert.deepEqual(result.schedules, pc.schedules)
})

test('conflicting edits and missing records are refused', () => {
  const pc = snapshot(), phone = snapshot()
  pc.entries[0].title = 'A'
  phone.entries[0].title = 'B'
  for (const args of [[snapshot(), pc, phone], [empty(), pc, phone], [snapshot(), pc, empty()]]) {
    assert.throws(() => merge(...args), { code: 'CONFLICT' })
  }
})

test('reject duplicate, orphan and malformed data', () => {
  for (const invalid of [{ entryId: 1, date: 2 }, { entryId: 7, date: 1 }, { entryId: 1, date: '3' }]) {
    const phone = snapshot()
    phone.completions.push(invalid)
    assert.throws(() => merge(snapshot(), snapshot(), phone), /формат/)
  }
})


test('independent daily quantities and category edits survive pairing',()=>{
  const base=snapshot(),pc=snapshot(),phone=snapshot()
  pc.entries[0].tags=JSON.stringify({goal:5,counts:{3:1},order:2})
  phone.entries[0].tags=JSON.stringify({goal:5,counts:{4:3}})
  phone.theme='COFFEE'
  assert.deepEqual(JSON.parse(merge(base,pc,phone).entries[0].tags),{goal:5,counts:{3:1,4:3},order:2})
  phone.entries[0].tags=JSON.stringify({goal:5,counts:{3:3}})
  assert.throws(()=>merge(base,pc,phone),{code:'CONFLICT'})
})
