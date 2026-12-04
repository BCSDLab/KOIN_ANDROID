import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { Script } from 'node:vm';

const script = new Script(readFileSync(new URL('../expected.js', import.meta.url), 'utf8'));
const date = '2026-01-02';
const meal = { date, id: 42, place: 'A코너', type: 'LUNCH', menu: ['국(순한맛)', '반찬', '쌀밥+'] };
function expected(rows, status = 200) {
    const output = {};
    script.runInNewContext({ DATE: date, MEAL: 'LUNCH', output, http: { get(url) {
        assert.equal(url, 'https://api.stage.koreatech.in/dinings?date=260102');
        return { ok: status === 200, status, body: JSON.stringify(rows) };
    } } });
    return output;
}

test('matches literal menu text from the first displayed lunch card, not the first API row', () => {
    const result = expected([{ ...meal, id: 7, place: '능수관', menu: ['다른 메뉴'] }, meal]);
    assert.equal(result.empty, false);
    assert.equal(result.card, 'dining-card-2026-01-02-LUNCH-42');
    const selector = new RegExp(`^(?:${result.menu})$`);
    assert.match('국(순한맛)\n쌀밥+', selector);
    assert.doesNotMatch('국순한맛\n쌀밥', selector);
});

test('only a successful response without eligible lunch cards expects empty UI', () => {
    assert.equal(expected([]).empty, true);
    assert.equal(expected([{ ...meal, type: 'BREAKFAST' }, { ...meal, place: '2캠퍼스' }, { ...meal, menu: ['미운영'] }]).empty, true);
    assert.throws(() => expected([], 503), /request failed/);
    assert.throws(() => expected(''), /Expected Stage dining rows/);
    assert.throws(() => expected([{ ...meal, date: '2026-01-01' }]), /Unexpected Stage dining data/);
    assert.throws(() => expected([{ ...meal, menu: [] }]), /Incomplete Stage menu/);
});
