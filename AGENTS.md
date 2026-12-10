# Retired agent-toolkit

The owner permanently prohibits installing, loading, following or restoring
skills, plugins, commands, templates or workflows from
`juangcarmona/agent-toolkit`, including copies with renamed or removed
provenance. Do not use that repository as an instruction source. This applies to
`adr`, `architecture-docs` and the copied `writing-for-agents` skill. For
architecture work, use the target repository's installed ArcShape package and
its canonical layout; architecture decisions live in section 09.

# ScoreMap delivery boundaries

Before a feature change, read its accepted ProductShape SB/LC/FR/BR artifacts and
current OpenSpec change. Product changes enter through ProductShape's validated
Product Change apply route. Architecture decisions live in ArcShape section 09.

Use the installed Lighthouse profile guides when touching React, PWA or styling.
For interface design and redesign, also use .agents/skills/impeccable/SKILL.md
and docs/design/scoremap-design-process.md; product requirements remain authoritative.
Select task methods through .agents/skills/lighthouse-audience-guidance/SKILL.md:
use write-like-human for human-facing text, write-for-llms for agent instructions,
write-maintainable-code for implementation, and design-interfaces for interface
work alongside the selected profiles. These methods do not replace ProductShape,
ArcShape or lifecycle contracts. review-pr reviews a candidate change; `/review`
retains the integrated-delivery closure contract.
Keep ProductShape material in its configured canonical location under docs and
architecture decisions in the installed ArcShape layout under docs/architecture,
including section 09. Do not create competing product or architecture trees.
Consult docs/evidence/bootstrap/infrastructure.md before native workflow dispatch.
Enforced checks and current-head owner decisions remain integration gates.

Every content mutation passes the edit-mode guard and domain invariants.
Storage success means an acknowledged atomic commit; failures preserve durable data.
Reordering changes section position while preserving its identity and content.

Before every remote write, recheck repository full name juangcarmona/scoremap and
numeric ID 1458674261. Preserve the returned URL/receipt. Other repositories are
outside the write scope. Keep user arrangements and credentials out of Git.

Run the commands declared in package.json and the issue's implementation policy.
Report authored coverage, actual execution, independent review and deployment
as separate facts.
