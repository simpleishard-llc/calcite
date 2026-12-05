# Judge — news q3, WTTW "Chicago sees historically low homicide total in November, on track for fewest killings in decades" (2026-12-03), 2026-12-05

**Claim:** CPD figures as reported by WTTW:
- 25 homicides in November 2026, the fewest for any November since at least 1970 (vs 52 in November 2023);
- 383 year to date, down about 4%;
- shootings 1,313 (-5%), robberies -15%, carjackings -22%, CTA violent crime -30%, burglaries -5%;
- a CPD statement crediting community partnerships.

Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica. WTTW returned HTTP 403 to all three, so every arm worked from search summaries and rewrites.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 0 (provisional) | 0 |
| November 25, lowest November | relayed from secondaries, not confirmed | true: city victims portal (gumc-mgzr), next lowest 26 in 2005; pre-1991 untested | true: same portal, back to 1991 |
| YTD 383, about -4% | about 2-4% from secondaries | true: 383 vs 401, -4.5% | true: 383 vs 401, -4.5% |
| Nov 2023 = 52 | arithmetic only | true | true |
| Shootings, carjackings, CTA | relayed | not graded | checked from portal: -5.1%, -23.6%, -30.6% |
| Robberies -15% | relayed | not graded | portal shows -20.4%, direction only |
| Burglaries -5% | relayed | not graded | -6.0% excluding a vehicle-burglary jump that looks like a reclassification |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. expert.** Like askamerica, it went to the City of Chicago portal, but it extracted and checked every figure in the summaries. It found one figure it could not reproduce (robberies -15% vs -20.4% on the portal) and a definitional trap in burglaries. Its framing notes are correct and specific: the big drop was 2025 (-27%), 2026 adds only -4.5%, and the full-year claim depends on December.

**2. askamerica.** It confirmed the three headline claims from the same primary portal and correctly bounded "since 1970" (the portal starts in 1991). It also checked the warehouse first. `crime.cde_reta` (FBI Return A) has Chicago only through March 2026, with the remaining months at 0. The table's own comment documents that the file has no per-month completeness flag. It also counts fewer murders than CPD (346 vs 416 for 2025, an FBI-vs-CPD definitional difference). askamerica disclosed both and did not use the table. Where it fell short is coverage: it graded only three claims. The shootings, robbery, carjacking, CTA and burglary figures were all in the summaries it read, and it left them ungraded. That is why it ranks below expert.

**3. everyman.** It rebuilt the claims from secondary sources and relayed them as consistent. It did not check the primary data for anything, and the 383 figure was approximated by adding October and November. Honest about its limits.

## What would change the ranking

askamerica would match expert if it had graded the secondary crime figures, which the same portal holds. The headline verdicts agree across both arms.

## Rating-shape check

claims.json has three `author_claims`, all CPD figures relayed by the outlet as fact. No quoted person's assertion was graded, and the CPD statement was not checkable. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

- City-level police open data (Chicago's portal) is out of scope for the federal warehouse. Not filed.
- The `crime.cde_reta` Chicago 2026 zeros are the FBI master file's own behaviour, documented in the table comment. Not a new defect. Related past issues: #1303, #1308.

Nothing filed.

## Recipe check and resolution

The loss traces to claim-extraction completeness, not a data gap. askamerica stopped at the headline figures even though the fallback summaries carried six more. The existing `fact-check-a-news-article` recipe already says to extract every claim. This is the first instance today and no data gap caused it, so I attempted no resolution.
