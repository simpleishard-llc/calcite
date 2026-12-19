# Judge — news q6 highereddive-federal-student-borrowing-drops-13, 2026-12-18

**Question/claim:** Fact-check Higher Ed Dive, "Federal student borrowing drops 13% amid new lending caps, analysis finds" (Dec. 16, 2026). Central claim: total federal student borrowing fell 13% (about $3.6B) in July-September 2026 versus a year earlier, per Urban Institute.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: askamerica ran the verbatim news-check dispatch prompt (no compose_prompt fingerprint by design); everyman and expert prompts were composed by compose_prompt.py today with fingerprints. A grep of the everyman and expert answers (agent.md, agent-report.html) for "askamerica" found no hits. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: Higher Ed Dive, Urban, EdTrust, Philly Fed and NSC coverage | Web fetches of the same sources plus the NSC and Philly Fed PDF; warehouse searched (no loan-volume table); IPEDS side query | Web only; Urban, NSC, ed.gov/NCSL, secondary Sallie Mae coverage |
| Vintage/window | Q1 2026-27 (Jul-Sep) | Q1 2026-27 (Jul-Sep) | Q1 2026-27 (Jul-Sep) |
| Headline figures | -13% / $3.6B; -7% / -14% / -23%; 119% | Same, plus $1.8B, $1.1B, sector pattern, 28%, NSC | Same core; 119% marked "not checkable" |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 0 Pinocchios (core), "at most 1" for soft spots |
| Claims graded | 11 | 15 in claims.json (13 author claims + 2 quote-fidelity); 2 unsupported | about 10 in the HTML table |
| Central claim verdict | Verified | True (central) | Verified |
| Visual | None | dashboard.png plus report.html (loan-type bar panel, claim table, honesty 95/100) | agent-dashboard.png plus agent-report.html |

Engine rating check (askamerica): report.html computes "0 Pinocchios", honesty 95/100, 9 true, 2 mostly true, 2 unsupported across 13 author claims. agent.md states "0 Pinocchios". No mismatch.

## Verification

Central claim, checked myself at the primary source (Urban Institute post, https://www.urban.org/urban-wire/federal-data-indicates-student-borrowing-down-13-percent-fall): total federal disbursements down about 13%, roughly $3.6B; undergraduate -7%; graduate -14%, about $1.8B; Parent PLUS -23%, about $1.1B; larger than the $2.8B drop in 2020-21; the "plausible ... new caps" quote appears word for word; data preliminary, revisable for about two years, not causal. All three arms' central verdict (true) is supported.

Other checks:
- Sallie Mae +119%: the EdTrust page (published Nov 19, 2026) says "The growth was fueled by a 119% increase in graduate loan originations." It gives no $576M figure. everyman and askamerica are right on 119%. expert marked the EdTrust attribution "NOT CHECKABLE" and said the 119% was not located in the brief. That is a miss: the figure is on the page. expert also relied on a secondary "$1.4B" figure it did not tie to anything in the article.
- $576M: not on the EdTrust page text. askamerica graded it unsupported; everyman graded it "not checkable here". Both are calibrated. expert did not list it as a separate claim.
- $5.9B / $7B / $700M: not in Urban's page text (Urban gives no public/private dollar split for graduate). askamerica graded unsupported; everyman "not checkable here". expert did not list it. Note that the arithmetic check askamerica gave ($1.1B + $0.7B = $1.8B) is its own consistency check, not evidence for the claim. It left the grade at unsupported, which is right.
- Philly Fed 28%: askamerica read the PDF and landing page (December 2025, about 28%). everyman confirmed the share but not the report month. expert said the page now says "about one in three" and could not reconcile. Not independently resolved here; askamerica has the most direct evidence.
- NSC -1.6% / -3.7%: all three match.
- Record quarters: EdTrust page supports Sallie Mae and SoFi records. For Navient it says Q3 in-school originations beat Navient's highest annual record ($401M), not a quarterly "record" in so many words. expert's "Navient record unconfirmed" is a fair partial. askamerica graded "mostly true" and noted the SoFi refinance caveat, which is a valid imprecision.
- Pandemic comparison: askamerica flagged that Urban compares first-quarter volume while the article words $2.8B as an academic-year drop. Only askamerica caught this. expert graded it plain "Verified".
- Warehouse: per orchestrator facts, no FSA Title IV loan-volume table exists (govdata-ops #2216), so the article's figures cannot be checked against warehouse data. askamerica's negative IPEDS sums came from an engine defect (SUM over an INTEGER column wraps at 2^31, #2213). askamerica correctly flagged them as suspect and filed a defect. It drew no conclusion from the wrapped number and graded all claims from web primary pages. No open live-query items.

Unsupported grades: no arm graded true or false where no evidence was possible. everyman's "Verified" on the Sallie Mae +119% and NSC items is backed by sources.

## Ranking rationale

1. askamerica. Correct central verdict, widest claim coverage (15 entries, including two quote-fidelity checks), primary-page evidence for each, and the finest calibration: two claims left ungraded as unsupported with stated reasons, plus two real imprecisions found that the others missed (pandemic comparison basis; SoFi refinance caveat). Engine rating and stated grade agree. It also logged a real warehouse gap and a real engine defect. Weakness: the 0 Pinocchio grade omits the headline's "amid" causal lean that everyman raised; askamerica judged framing "None" because the article carries Urban's non-causal caveat, which is defensible.
2. everyman. Correct central verdict, 11 claims, exact-quote checks, honest "not checkable here" on the two unreachable figures, and sensible context on small-base percentages. Misses: no pandemic-basis or SoFi caveat; the 1 Pinocchio rests on a headline-wording point the article's own caveat mostly answers. It also admits it read pages through a summarizer.
3. expert. Correct central verdict and good primary use of Urban and NSC, but the thinnest answer, and one wrong "not checkable" (119% is on the EdTrust page). It missed or skipped the $5.9B/$7B/$700M and $576M claims. Its Philly Fed "one in three" note is a useful lead but left unresolved. A shell did not produce better evidence here.

What would change the ranking: if the Philly Fed PDF text does not say 28% (askamerica's grade would drop and the "one in three" lead from expert would gain weight); or if the $5.9B/$7B/$700M figures turn up in an Urban chart that contradicts them.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

askamerica followed the existing recipe `fact-check-a-news-article` (served at seq 2, with `surface-known-dissent-on-contested-claims`). It searched the catalog, found no loan-volume table, filed a sourcing issue, and fell back to primary web pages, which is the intended path. Nothing the unaided arms did was worth adding: expert's "one in three" Philly Fed lead and "quarter after caps took effect" timing point are both minor. One small teachable item: askamerica's pandemic-basis and SoFi-refinance catches are good patterns the recipe already covers under "mostly true" imprecisions; no change needed.

askamerica is #1, so no cause classification applies other than the standing data gap (a): no ED Title IV quarterly loan-volume table (#2216), and the IPEDS INTEGER SUM wrap (#2213).

Proposed resolution: d — askamerica ranks first; the only open items are the existing data gap #2216 and engine defect #2213.

## Corpus gaps stated

- "No AskAmerica table holds the Education Department's quarterly Title IV loan volume." Reason: catalog search returned only edu.ipeds_financial_aid, which covers first-time undergraduates through 2024 and cannot test 2026 claims. Sourcing request filed (#2216).
- "$5.9B vs $7B and $700M" graded unsupported: "not in Urban's page text ... probably in a chart I could not read."
- "Sallie Mae's $576M in graduate lending" graded unsupported: "I found the figure nowhere I could read" (Sallie Mae release fetch timed out; SEC copy returned 403).
- Report summary: "No AskAmerica table holds ED quarterly loan volume."
