# Judge — news q4 — David Bier (Cato) Substack, "New paper: US citizens were 81% of drug trafficking convictions", 2026-12-14

**Question/claim:** Fact-check https://www.alexnowrasteh.com/p/new-paper-us-citizens-were-81-of. Central claim: US citizens were 81% of drug trafficking convictions in FY2025 (13,071 of 16,141).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files carry both composer fingerprints (123456789 / 987654321); askamerica ran the verbatim askamerica-validate extension prompt (news mode), which carries no fingerprint by design. Grep of everyman and expert agent.md and agent-report.html for "askamerica": no hits. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 9 rows | 16 (claims.json) | 6 bullets |
| Central claim verdict | Confirmed (USSC Quick Facts 81%) | True (USSC Table 9 80.9%, Quick Facts 81%) | Verified, high confidence |
| Data used | USSC Quick Facts, CBP, AIC | USSC Table 9 and Quick Facts, UnoTV relay, warehouse `health.cdc_drug_overdose_deaths_by_drug`, `census.acs1_nativity` | USSC Quick Facts, Cato posts, CDC NCHS briefs, GAO, AIC |
| Vintage | FY2025 | FY2025; overdose through 2025 provisional | FY2025 |
| Not checkable / unsupported | 84% fentanyl, 13%, prior-year 80%, FOIA counts | 8 claims unsupported | 84%, 13% |
| Visual | none | dashboard.png, report.html | dashboard png, report html |

## Verification

Central claim. I fetched USSC Quick Facts (ussc.gov/research/quick-facts/drug-trafficking): "16,144 cases involved drug trafficking, and 81% ... were United States citizens." Cato's 13,071/16,141 = 80.98%. The central claim holds. All three arms reach the same verdict, so it does not separate them.

Count mismatch. askamerica quotes USSC Table 9 as 13,110 of 16,202 (80.9%). Quick Facts says 16,144. everyman and expert use 16,144. Table 9 may use a different scope. I could not open Table 9 to confirm 16,202. Open item for the orchestrator. It does not change the percentage.

Prior-year figure (the expert item). Cato's 2024 post (cato.org/blog/us-citizens-were-80-all-convicted-drug-traffickers-2024) returned HTTP 403 on both fetches. Search snippets show its title and slug say "80" and 2024, while its body gives 78% (9,362 of 12,004), worded "still made up 78 percent". I could not establish which fiscal year the 78% refers to. A title of 80% with body text of 78% suggests the 78% may be a comparison year such as FY2023, but I cannot confirm that. So expert's "inconsistent" flag is not confirmed and not refuted. I neither credit nor penalise any arm on it. expert at least surfaced it and labelled it unreconciled, which is honest. askamerica and everyman graded the "80% prior year" as unsupported / not checkable, which is also fair.

Other numbers:
- Noncitizen 3,070 vs 3,092: askamerica noted the 3,092/16,202 = 19.1% vs the post's 19.0%. Fine.
- Overdose +55% (2020), +25% (2021): askamerica gives warehouse values 35,473, 55,820 (+57.4%), 70,523 (+26.3%) with the SQL logged in claims.json. everyman did not verify. expert called it "consistent" with CDC NCHS briefs and a 24% fentanyl rate rise, with no numbers shown. askamerica's check is the only one with numbers.
- 84% fentanyl: askamerica relayed 3,268 of 3,890 from a UnoTV account of the paper (secondary), USSC lists 3,892. everyman and expert called it not checkable. askamerica's grade "true" rests on a relay of the paper itself, so it is weak primary evidence. It stated the limit.
- 87% ports: all three could not confirm. everyman and expert gave ranges (about 85%, 80-92%). askamerica graded unsupported. Calibrated in all three.
- 99% of opioid consumers claim and the causal "crisis worsened" claim: only askamerica extracted and graded these, with ACS 6.8% noncitizen share from `census.acs1_nativity`. everyman and expert noted the causal leap only in general terms.

askamerica engine vs stated grade. report.html states "Rating: 1 Pinocchio", honesty 91, bias +30, "16 claims graded, 0 not gradable, 10 fell short". agent.md states 1 Pinocchio and "8 claims could not be confirmed". claims.json has 8 entries graded "unsupported". No mismatch.

## Ranking rationale

1. askamerica. Correct central verdict, widest claim coverage (16 vs 9 vs 6), the only arm to run warehouse queries (overdose, ACS), and it graded the 99% and causal claims others skipped. It flagged framing issues (federal-only, deportation instead of prosecution, naturalized citizens, share of convictions vs share of smuggling). Weakness: leaned on a secondary relay (UnoTV) for the 84% claim and used Table 9 counts that differ from Quick Facts. Both were stated.
2. everyman. Correct verdict, nine claims, checked the arithmetic (1999 to 2025, -55%, -27%), used AIC and CBP context, honest "not checkable" use, good framing notes. Did not verify overdose numbers.
3. expert. Correct verdict and calibrated confidence labels, but the fewest claims, no numbers for the overdose check, and an unresolved prior-year flag. Terse. Length is not a merit, but coverage is thinner and the FY2024 point was left open.

What would change the ranking: if Table 9 does not show 16,202, askamerica's counts would be wrong and its lead narrows. If the 2024 Cato post turns out to state a genuinely conflicting FY2024 figure, expert's flag would gain value and could move it above everyman.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method; `surface-known-dissent-on-contested-claims` and `immigration-and-crime-relationship-test` cover the framing and denominator points. askamerica applied them (dissent search, denominator). Nothing found by everyman or expert that askamerica missed, except the prior-year Cato 78% point, which no arm resolved. A possible small addition: when a post cites its own earlier post, read both and state which fiscal year each figure covers. The warehouse holds no USSC or CBP tables (askamerica's own statement), so the source tables are not warehouse-native.

Proposed resolution: a — the warehouse lacks USSC federal sentencing (citizenship, drug type) and CBP seizure tables, which is why the central figure and 8 claims were checked only on the web.

## Corpus gaps stated

- "No USSC table in warehouse" (central claim; checked on the web instead).
- "the warehouse holds no USSC or CBP seizure tables."
- 13% unauthorized share: "USSC Table 9 does not split unauthorized status"; "stated only by the paper and its relay."
- 87% / 8% ports vs Border Patrol: "No CBP series read."
- 81% FOIA figure: "Only Cato holds the data."
- Border Patrol 15,978 / 30 of 12.3M: "No CBP or OHSS page loaded; GAO returned 403."
- CBP 2.6% cocaine: "Not found in any source read."
- Background figures: "No page read for these background figures."
- 99% consumer claim: "no table gives citizenship of overdose victims or consumers."
- Causal claim: "no control for pandemic or supply shifts."
