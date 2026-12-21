// Verification status view: relates recorded test evidence to each verification entry of the
// product model, following the PDaC 0.5.0 coverage-view rules (spec/verification-evidence.md,
// "Coverage views"; RFC 0183). Derived and read-only: it never changes the model or the evidence.
//
// Usage: node scripts/verification-status.mjs [--evidence <file>] [--html <file>] [--summary <file>] [--markdown <file>]
// --summary appends the Markdown table (for example to "$GITHUB_STEP_SUMMARY"); --markdown writes it to its own file.
import fs from 'node:fs/promises';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { parseArgs } from 'node:util';
import YAML from 'yaml';

const { values } = parseArgs({
  options: {
    evidence: { type: 'string', default: 'docs/evidence/mvp/verification-evidence.json' },
    html: { type: 'string' },
    summary: { type: 'string' },
    markdown: { type: 'string' },
  },
});

async function exists(file) {
  try {
    await fs.access(file);
    return true;
  } catch {
    return false;
  }
}

if (!(await exists(values.evidence))) {
  const note = `Verification status: no evidence at \`${values.evidence}\`, so no view was produced.\n`;
  if (values.summary) await fs.appendFile(values.summary, note);
  if (values.markdown) await fs.writeFile(values.markdown, note);
  console.log(note.trim());
  process.exit(0);
}

// Model: every artifact's front matter, keyed by ID.
const modelRoot = 'docs/product/model';
const artifacts = new Map();
for (const entry of await fs.readdir(modelRoot, { recursive: true, withFileTypes: true })) {
  if (!entry.isFile() || !entry.name.endsWith('.md')) continue;
  const text = await fs.readFile(path.join(entry.parentPath, entry.name), 'utf8');
  const match = /^---\r?\n([\s\S]*?)\r?\n---/.exec(text);
  if (!match) continue;
  const frontMatter = YAML.parse(match[1]);
  if (frontMatter?.id) artifacts.set(frontMatter.id, frontMatter);
}

// Evidence, plus the citation status of each result from the implementation's own verifier.
const raw = JSON.parse(await fs.readFile(values.evidence, 'utf8'));
// The evidence file is committed, so a run that failed before re-recording it still finds an older one.
const head = process.env.GITHUB_SHA || execFileSync('git', ['rev-parse', 'HEAD'], { encoding: 'utf8' }).trim();
const evidenceForHead = raw.revision === head;
const verified = JSON.parse(
  execFileSync('npx', ['--no-install', 'prodshape', 'evidence', 'verify', values.evidence, '--format', 'json'], {
    encoding: 'utf8',
    maxBuffer: 64 * 1024 * 1024,
  }),
);
const statusesByTest = new Map(
  verified.documents.flatMap((document) => document.evidenceResults.map((result) => [result.testId, result.citationStatuses])),
);

// Support: a result citation supports exactly one kind of entry (artifact ID plus optional anchor).
const support = new Map();
for (const result of raw.results) {
  const statuses = statusesByTest.get(result['test-id']) ?? [];
  result.citations.forEach((citation, index) => {
    const key = `${citation.id}#${citation.anchor ?? ''}`;
    if (!support.has(key)) support.set(key, []);
    support.get(key).push({
      test: result['test-id'],
      level: result.level,
      outcome: result.outcome,
      status: statuses[index] ?? 'unknown',
    });
  });
}

const count = (items) => items.reduce((acc, item) => ({ ...acc, [item]: (acc[item] ?? 0) + 1 }), {});

function entryState(results) {
  const current = results.filter((r) => r.status === 'current');
  const stale = results.filter((r) => r.status === 'stale');
  let state = 'none';
  if (current.some((r) => r.outcome === 'failed' || r.outcome === 'inconclusive')) state = 'attention';
  else if (current.some((r) => r.outcome === 'passed')) state = 'passing';
  else if (stale.length) state = 'outdated';
  return {
    state,
    outcomes: count(current.map((r) => r.outcome)),
    passedLevels: count(current.filter((r) => r.outcome === 'passed').map((r) => r.level)),
    stale: stale.length,
    notPassed: current.filter((r) => r.outcome !== 'passed').map((r) => ({ test: r.test, level: r.level, outcome: r.outcome })),
  };
}

function entries(artifact) {
  return (artifact.verification ?? []).map((entry, index) => {
    if (entry['scenario-ref']) {
      const id = entry['scenario-ref'];
      return { position: index + 1, ref: id, label: artifacts.get(id)?.title ?? id, ...entryState(support.get(`${id}#`) ?? []) };
    }
    const anchor = entry.id ?? '';
    return {
      position: index + 1,
      ref: anchor ? `${artifact.id}#${anchor}` : artifact.id,
      label: entry.scenario,
      ...entryState(support.get(`${artifact.id}#${anchor}`) ?? []),
    };
  });
}

const STATUS_ORDER = ['active', 'draft', 'deprecated'];
const byId = (a, b) => (a.id < b.id ? -1 : a.id > b.id ? 1 : 0);
const requirements = [...artifacts.values()]
  .filter((a) => ['active', 'draft', 'deprecated'].includes(a.status) && (a.type === 'functional-requirement' || a.type === 'quality-requirement'))
  .sort((a, b) => STATUS_ORDER.indexOf(a.status) - STATUS_ORDER.indexOf(b.status) || byId(a, b))
  .map((a) => ({
    id: a.id,
    type: a.type,
    title: a.title,
    status: a.status,
    useCases: (a['derived-from'] ?? []).filter((id) => artifacts.get(id)?.type === 'use-case'),
    entries: entries(a),
  }));
const useCaseTitle = (id) => artifacts.get(id)?.title ?? id;
const all = requirements.flatMap((r) => r.entries);
const totals = count(all.map((e) => e.state));
const view = {
  schema: 'scoremap/verification-status/v1',
  rules: 'PDaC 0.5.0 coverage views (RFC 0183)',
  head,
  evidenceForHead,
  evidence: { file: values.evidence, revision: raw.revision, run: raw['run-id'], provider: raw.provider, results: raw.results.length },
  totals: { entries: all.length, ...totals },
  requirements,
};

const STATES = {
  passing: { label: 'Passing', mark: '🟦' },
  attention: { label: 'Failed or inconclusive', mark: '🟥' },
  outdated: { label: 'Outdated', mark: '🟧' },
  none: { label: 'No evidence', mark: '⬜' },
};
const ORDER = ['passing', 'attention', 'outdated', 'none'];
const tally = (r) => count(r.entries.map((e) => e.state));
const countText = (r) => {
  const c = tally(r);
  return [`${c.passing ?? 0} of ${r.entries.length} passing`, ...ORDER.slice(1).filter((s) => c[s]).map((s) => `${c[s]} ${STATES[s].label.toLowerCase()}`)].join(', ');
};
const reason = (e) => {
  if (e.state === 'passing')
    return 'Passed: ' + Object.entries(e.passedLevels).map(([level, n]) => `${n} ${level}`).join(', ') + (e.stale ? `; ${e.stale} outdated` : '');
  if (e.state === 'attention')
    return e.notPassed.map((r) => `${r.outcome} (${r.level})${/^deferred:issue-(\d+)/.test(r.test) ? `, deferred to issue #${r.test.match(/^deferred:issue-(\d+)/)[1]}` : ''}`).join('; ');
  if (e.state === 'outdated') return 'Only results citing an earlier version of this entry';
  return 'No test result cites this entry';
};

// Markdown table for the workflow run page and the pull request comment.
if (values.summary || values.markdown) {
  const md = (s) => String(s).replace(/[|\\`*_<>[\]]/g, (c) => `\\${c}`);
  const lines = [
    '## Verification status',
    '',
    ...(evidenceForHead ? [] : [`> [!WARNING]\n> The evidence was recorded at \`${md(String(raw.revision).slice(0, 7))}\`, not at this commit \`${md(head.slice(0, 7))}\`. It was not re-recorded in this run.`, '']),
    `**${totals.passing ?? 0} of ${all.length}** verification entries have current passing evidence` +
      ORDER.slice(1).filter((s) => totals[s]).map((s) => `, **${totals[s]}** ${STATES[s].label.toLowerCase()}`).join('') + '.',
    '',
  ];
  for (const status of STATUS_ORDER) {
    const group = requirements.filter((r) => r.status === status);
    if (!group.length) continue;
    const groupEntries = group.flatMap((r) => r.entries);
    lines.push(
      `### ${status[0].toUpperCase() + status.slice(1)} requirements: ${groupEntries.filter((e) => e.state === 'passing').length} of ${groupEntries.length} entries passing`,
      '',
      '| | Requirement | Use case | Entries |',
      '| --- | --- | --- | --- |',
      ...group.map((r) => `| ${r.entries.map((e) => STATES[e.state].mark).join('')} | ${md(r.id)} ${md(r.title)} | ${md(r.useCases.map(useCaseTitle).join(', ') || 'none')} | ${md(countText(r))} |`),
      '',
    );
  }
  const attention = requirements.filter((r) => r.status === 'active').flatMap((r) => r.entries.filter((e) => e.state !== 'passing').map((e) => `- ${STATES[e.state].mark} ${md(r.id)}: ${md(e.label)} (${md(e.ref)}). ${md(reason(e))}`));
  if (attention.length) lines.push('### Active entries not passing', '', ...attention, '');
  lines.push(
    `Evidence: \`${md(values.evidence)}\`, ${raw.results.length} results at revision \`${md(String(raw.revision).slice(0, 7))}\`. Rules: PDaC 0.5.0 coverage views. Each square is one verification entry. This shows what the recorded tests claim, not proof that the product is complete.`,
    '',
  );
  if (values.summary) await fs.appendFile(values.summary, lines.join('\n'));
  if (values.markdown) await fs.writeFile(values.markdown, lines.join('\n'));
}

if (values.html) {
  const template = await fs.readFile(new URL('./verification-status.html', import.meta.url), 'utf8');
  const data = JSON.stringify({ ...view, useCaseTitles: Object.fromEntries(requirements.flatMap((r) => r.useCases).map((id) => [id, useCaseTitle(id)])) }).replace(/</g, '\\u003c');
  await fs.writeFile(values.html, template.replace('__VERIFICATION_STATUS__', () => data));
}

console.log(`Verification status: ${totals.passing ?? 0} of ${all.length} entries passing.`);
