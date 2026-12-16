# Judge — news q1 governing-oregon-child-homelessness-7th-highest-rate, 2026-12-16

**Question/claim:** Governing/TNS, "Oregon struggles to address one of the nation's highest rates of child homelessness". Central claim: in 2025, homeless families with children in Oregon were more likely to be unsheltered than in any state except Idaho.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py; askamerica ran the production news prompt (askamerica-news-desktop), no fingerprint applies. A grep for "askamerica" in the everyman and expert answers and report found no hits, so no unaided arm cites askamerica.ai. Note: askamerica was resumed once only to move claim 9 to subject_claims; verdicts unchanged, not counted either way.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only (PSU, Axios/KATU on the 2024 AHAR, ODE summary, Street Roots) | Warehouse `housing.hud_pit_counts_by_state` (HUD 2025 PIT) plus ODE 2025-26 report card, HUD summaries | Web only (ODE 2025 report card, PSU, NAEH fact sheet, Street Roots, OPB) |
| Vintage | Central claim tested against 2024 AHAR reporting | 2025 PIT for the central claim; ODE 2025-26 | ODE 2024-25; NAEH 2025 sheet; federal tables not retrieved |
| Headline figures | 21,122 students; Oregon "first, ~56% unsheltered" (2024) | Idaho 51.5%, Oregon 38.4% (1,412 of 3,678), next AR 25.4%; ODE 21,122 then 18,896 in 2025-26; unsheltered 2,832; grad gap 20.5 pts | 21,122 (3.9%); grad 61.3% vs 63% (older cohort); rank and Idaho not confirmed |
| Pinocchio grade | 1, "provisional" | 1 | 1 |
| Claims graded | 12 (7 not checkable, 1 disputed) | 9 (8 author, 1 subject); 3 unsupported, 1 not checkable | about 10 table rows; 6 not confirmed or not checkable |
| Verdict on central claim | "Disputed/unverified"; says 2024 reporting put Oregon first | True, with recomputed shares from the HUD table | "Not confirmed", HUD 2025 tables not retrieved |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim. askamerica's table values check against an independent source. My web search found the NAEH 2025 Oregon fact sheet reporting 3,678 people in families with children, the same 3,678 askamerica used as the Oregon denominator. KFF's HUD-sourced table lists Idaho at 1,004 of 2,697 people in families, which is a total, not an unsheltered share. A search result also noted the news report's Idaho claim, which fits Idaho being the leader. I could not get the unsheltered-by-state figures from a primary HUD file, so Idaho 51.5% and Oregon 38.4% stay as an open item for a live query by the orchestrator. They are internally consistent: the measure is people in families, a stated proxy, and askamerica said so.

Which arm the evidence supports: askamerica's "true" is the only verdict backed by the agency table for the right year. everyman's "disputed" rests on 2024 AHAR data (Oregon first) and a different year; it did not find Idaho. That is a mismatch of vintage, not a refutation, and it graded the claim against the wrong year. expert did not retrieve the table.

Other claims. ODE 21,122 (2024-25) is confirmed by all three. Only askamerica found the 2025-26 value of 18,896 and used it to flag that the "more than 20,000" lead omits a latest-year decline. That is a real catch the others missed. askamerica also checked the 2,800 unsheltered and 70% couch-surf figures (2,832; 67.9%) against ODE 2025-26; everyman called those not checkable and expert called them not checkable. askamerica checked the 63% graduation claim (62.5% vs 83.0%); expert found 61.3% from an older cohort and left it unreconciled; everyman did not cover it.

Gaps. askamerica graded the 7th-rank, eviction and 15-year-rank claims unsupported (no evidence read), which is calibrated. expert said Oregon at 3.9% exceeds the national 3.1%, consistent with a high rank, but did not grade it true. everyman added useful context on the eviction series starting at a moratorium low and on the student-versus-HUD definition mismatch, and expert noted the same definition difference. neither unaided arm graded a claim true or false without evidence, except everyman's "supported" for the HUD Family Options claim without a re-fetch (it admitted so).

askamerica's rating check: report.html shows Honesty 95/100 for the author, 8 claims graded, 4 fell short, and agent.md states 1 Pinocchio. No mismatch. The report lists the central claim as claim 9 in claims.json (the settlement-plan claim is marked central too) while agent.md calls claim 1 central; claim 1 is marked central, and the Riggs claim is also flagged central in claims.json. This is a small labelling quirk, not a verdict problem.

## Ranking rationale

1. askamerica. It verified the central claim from the warehouse with the correct year and recomputed shares, checked more claims against ODE (2,832, 67.9%, graduation, the 2025-26 decline), and found a framing defect nobody else saw. Unsupported grades were stated with reasons.
2. expert. Correct overall grade and good calibration, with a claim table and sources. It never retrieved the federal tables, so the central claim stays unconfirmed. The 63% versus 61.3% mismatch is likely a stale cohort.
3. everyman. Same grade, but it tested the central claim against the 2024 count and called it disputed, a weak and partly misleading verdict. It left most figures not checkable.

What would change the ranking: if a live query shows the HUD 2025 shares are wrong (for example Idaho not first), askamerica would drop below expert. If the central claim were false in the 2025 table, everyman's "disputed" would rank higher.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers this flow. askamerica used the warehouse for the HUD claim and ODE and HUD web sources for the rest. Patterns worth keeping: it reported a latest-year decline against a "more than N" lead, and it recomputed a share from raw counts rather than citing a headline. everyman's note that a time series starting at a moratorium low exaggerates growth is a framing check that askamerica missed for the eviction claim, but askamerica could not read the series at all. askamerica is #1 so no cause classification is needed beyond (d).

Proposed resolution: d — askamerica ranked first; no action beyond optionally adding the "series starts at a policy-depressed baseline" framing check to `fact-check-a-news-article`.

## Corpus gaps stated

- "The warehouse holds only HUD point-in-time counts. It has no student counts and no Oregon eviction data."
- Claim 6 (eviction filings): "no warehouse eviction table."
- Claims 4, 6, 8 ungraded: sources returned 403, 404 or no readable text, "not because they are false."
- Claim 9: "Not checkable here. A future advocacy plan that no data can test."
- Funding figures (United Way 300,000, $25M, $5M, $191M, $41.4M, 55%, 7%, $8,000): "could not be checked from any readable source."
- Quotes from Tuck, Marcal, Sisto-Lopez, Weber: "interview quotes with no published source to match."
