# Judge — news q2 grist-eip-130-gas-plants-for-data-centers-up-76pct-since-april, 2026-12-18

**Question/claim:** Grist (Austin Corona, Dec 18, 2026): EIP counts 130 gas projects for data centers (up 76% since April), 191 GW, and up to 864M tons of emissions a year, which the article says could equal Canada's 2024 output. Fact-check it and grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (askamerica-news-desktop, no compose_prompt fingerprint by design); everyman and expert prompts composed by compose_prompt.py today with fingerprints. A grep of the everyman and expert answers (and expert agent-report.html) for "askamerica" found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: EIP page, BNEF page, one search. EIP PDF not opened | Web fetches of EIP page and PDF, BNEF, Cleanview, HARC, Trellis. Warehouse searched, no table found | Web only; EIP report page not retrieved; ECCC for Canada |
| Vintage | Dec 2026 | Dec 2026 | Dec 2026 |
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 13 (6 supported or plausible, 7 "not checkable" or "not checked") | 11 in claims.json (7 true, 1 mostly true, 3 unsupported) | 10 (6 supported, 2 partly, 2 not checkable, 1 not verified) |
| Central claim verdict | Largely supported, Canada total not verified | True: 864M short tons ≈ 784 Mt vs Canada 685 Mt CO2e | Supported with unit caveat: 784 Mt vs 685 Mt |
| Key catches | Short vs metric ton; "90%" is capacity not projects; Germany-only on EIP page | BNEF "half" is about 44% on different lists; BNEF cause-of-gap unsupported; Texas 53/130 | Short vs metric ton; "under half" fits better (40%); Hall title mismatch |
| Visual | none | report.html with claim table | agent-report.html and dashboard png |

## Verification

- Central claim. I fetched the EIP report page. It gives 130 plants, 76% since April, 191 GW. It says "as much greenhouse gas pollution as Germany" and names no Canada comparison, no tonnage, no Texas count and no Duggan quote. The EIP PDF came back as compressed binary, so I could not read the 864M and Canada wording myself. askamerica quotes the PDF as "more than Germany or Canada emitted in 2024" and gives Texas 53 of 130. Expert also reports "Canada or Germany". Everyman saw only the Germany wording. Open item: the PDF wording and Table 2 counts rest on askamerica's own fetch and should be checked by the orchestrator.
- The arithmetic holds across arms: 864M short tons × 0.907 ≈ 784 Mt; Canada 2024 ≈ 685 Mt CO2e (askamerica and expert both cite this; I did not re-fetch ECCC). All three arms support the central verdict at 1 Pinocchio. The primary page I could read supports the headline numbers and the 'could, at full capacity' framing.
- 76%: 74 to 130 is 75.7%. All arms agree.
- BNEF "roughly half": 345 Mt vs ~784 Mt is about 44% (askamerica, everyman); expert says 40% of 864 by mixing units. Expert's 40% compares metric to short tons and is slightly off; its "under half" wording is still fine.
- "Over 90%" is of BNEF's 181 GW capacity, not of projects. Everyman flagged this wording. Expert graded it "Supported" without noting it. askamerica graded it true and described it as "of its 181 GW".
- Texas "four in 10": askamerica 53/130 = 40.8% from the PDF. Everyman: not checkable. Expert: "not verified" and cited a Dallas Observer figure of 130 Texas projects that conflicts. Expert's conflicting figure is a confusion, not a counter-finding.
- Quotes: all three could not confirm Duggan; askamerica and expert could not confirm Hall. askamerica graded both "unsupported" in claims.json, which is a stronger label than "not checkable here" for a press-release quote it did not find. The agent.md text says 'could not locate', which is calibrated.
- Engine rating vs agent.md: report.html says "Rating: 1 Pinocchio". agent.md says "Rating: 1 Pinocchio." No mismatch. report.html headline says "1 claim could not be confirmed" while agent.md and claims.json show two unsupported quotes plus one unsupported causal claim. Minor wording mismatch, not a rating mismatch.
- Claims missed: everyman and expert did not check the cruise-ship and jet engine claim (everyman "not checked"; expert did not list it). Neither checked the Google geothermal claim. askamerica caught both. Expert caught the HARC NOx and nonattainment claim; askamerica folded HARC into one line ("supports the Texas air-quality improvement claim") and claims.json has no HARC nonattainment row. That is a small askamerica miss.

## Ranking rationale

1. askamerica. Reached the EIP PDF and pulled the primary Table 2 numbers, so Texas 53/130 and the 864M/Canada wording are sourced. Checked 11 claims against primary or named sources, and graded only quotes and one causal claim as unsupported. Caught that the BNEF cause-of-gap is not in BNEF's release. Used the warehouse search once and reported honestly that there is no matching table. Faults: no HARC nonattainment row; "unsupported" label for the two quotes; headline says "1 claim" while three are unsupported; claims.json repeats a few rows in the HTML.
2. expert. Calibrated and concise. Verified Canada 685 Mt via ECCC and flagged units. Caught HARC NOx range and the Hall title mismatch. But it did not retrieve the EIP report, left Texas unverified with a confusing conflicting source, and missed engine and Google claims.
3. everyman. Honest about limits, and flagged good wording issues (capacity vs projects, Germany-only page). But 7 of 13 claims are "not checked" or "not checkable", Canada's total was never verified, and the PDF was not opened. The "1 Pinocchio" rests mostly on secondary coverage.

What would change the ranking: if the PDF does not say "Germany or Canada" or Texas 53 of 130, askamerica loses its main edge and expert would move up. If the orchestrator finds the Duggan quote in an EIP press release, askamerica's "unsupported" label would be a miss and expert's "not checkable" would be the better call.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica used `fact-check-a-news-article` (served at seq 1 of calls.jsonl) and `surface-known-dissent-on-contested-claims`. The result was good. Two small patterns worth noting from the other arms: expert's HARC projection check (NOx 35% to nearly 400% by 2031) and both arms' unit check (short vs metric tons) — askamerica did the unit check too. No new recipe needed; the existing fact-check recipe covers the method. A possible tweak: ask for one row per attributed claim so HARC nonattainment is not folded into a summary line.

Proposed resolution: d — askamerica ranked first; no actionable cause.

## Corpus gaps stated

- "search_catalog found no table for data-center gas plant pipelines or Canada's national greenhouse gas inventory. The closest tables (EIA retail sales, eGRID, GHGRP) do not cover these claims."
- Duggan quote: "Wording not found in the EIP report PDF or by web search; EIP release page not located." (graded unsupported, not a warehouse gap)
- Hall quote: "Not in HARC's Oct. 20 release or report; likely from an interview with Grist with no published text." (graded unsupported)
- BNEF cause-of-gap: "BNEF full report PDF is for clients; press release fetched, silent on the cause." (graded unsupported)
