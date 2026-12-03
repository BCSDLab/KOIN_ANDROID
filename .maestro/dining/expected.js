// Read the same public Stage day as the QA app; never infer emptiness from a timeout.
const compactDate = DATE.slice(2).replace(/-/g, '');
const response = http.get('https://api.stage.koreatech.in/dinings?date=' + compactDate);
if (!response.ok) throw new Error('Stage dining request failed: ' + response.status);
const rows = JSON.parse(response.body);
if (!Array.isArray(rows)) throw new Error('Expected Stage dining rows for ' + DATE);
const places = ['A코너', 'B코너', 'C코너', '능수관'];
function rank(place) {
    const i = places.indexOf(place);
    return i === -1 ? places.length : i;
}
let first = null;
for (const row of rows) {
    if (row.date !== DATE || !['BREAKFAST', 'LUNCH', 'DINNER'].includes(row.type) || !Array.isArray(row.menu)) {
        throw new Error('Unexpected Stage dining data for ' + DATE);
    }
    // Match the Android list's non-operating/campus filter and display order.
    if (row.type !== MEAL || row.place === '2캠퍼스' || row.menu[0] === '미운영') continue;
    if (!row.menu.length || !row.menu.every(item => typeof item === 'string' && item.trim()) || !Number.isInteger(row.id)) {
        throw new Error('Incomplete Stage menu for ' + DATE + ' ' + MEAL);
    }
    if (first === null || rank(row.place) < rank(first.place)) first = row;
}
output.empty = first === null;
if (first !== null) {
    output.card = 'dining-card-' + DATE + '-' + MEAL + '-' + first.id;
    // DiningItemMenu lays alternating dishes in two Text columns. Quote literal API text.
    const quote = text => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    output.menu = quote(first.menu.filter((_, i) => i % 2 === 0).join('\n'));
}
