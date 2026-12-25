# Judge — news q5 (TechTarget: Quest breach and healthcare ransomware up 14%), 2026-12-25

**Question/claim:** Fact-check TechTarget, "Quest breach highlights healthcare cyber-risks heading into 2027" (Dec. 22, 2026).

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
Neither unaided arm mentions or cites askamerica.ai (grep of everyman `agent.md`, expert `agent.md` and `agent-report.html`).

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web: 8-Ks, state letters, Comparitech, HIPAA Journal, trade press | Web plus `health.hhs_ocr_breaches` and `sec.cyber_incident_disclosures` | Web plus its own HHS portal pull |
| Window | HIPAA Jan-Oct 2025 and 2026 | HHS 2026 only for totals, rows through Nov. 25 | HHS Jan-Oct 2025 and 2026, rows through Nov. 25 |
| Grade | One Pinocchio | One Pinocchio | One Pinocchio |
| Claims graded | No total stated; claim tables plus 7 quote lines | 21 graded (19 author, 2 fidelity), 3 quote entries not checkable | 40 |
| Claim marked central | None marked | "Latest in a series of multimillion-person breaches": true | None marked |
| +14% ransomware claim | True, worldwide; scope unstated in the article | True, but worldwide | Misleading (worldwide, mostly unconfirmed) |
| Missing Aesto | Yes | Yes | Yes |
| Prior-year context | Count 690 to 699, people down 27.7% | None | 700 vs 690, people down 28%, up 12% without each year's largest |
| Visual | None | Two charts, good; the PNG title is cut off with an ellipsis | Dense dashboard with scope, list and year-over-year panels |

## Verification

**Central claim.** The item turns on the +14% figure. Askamerica's `claims.json` instead marks "latest in a series of multimillion-person breaches" as central and grades it true, which the HHS counts support. Comparitech's H1 2026 page gives 410 healthcare attacks against 360 in H2 2025 ("nearly 14 percent"), worldwide, with 77 confirmed and 333 unconfirmed. US provider attacks fell over 7 percent and US business attacks rose from 71 to 79. The 14% figure is quoted correctly and lacks its worldwide scope. All three arms say this. Everyman and askamerica grade the number true and flag the scope; expert calls it misleading. The substance is the same, and all three reach the same overall grade.

**Quest Dec. 18 8-K.** About 2.45 million people, Item 8.01. All three arms are right.

**HIPAA Journal October report.** 699 breaches against 690 in 2025, and 99,867,534 people against 138.2 million (down 27.7%). Everyman's figures match exactly. Expert's 700, 138.4M and 100.0M are close and come from its own HHS pull. Askamerica gives 700 for 2026 and no 2025 comparison.

**Quest filings.** The Oct. 22 8-K exists and reported the intrusion. Everyman is right that Dec. 18 was not the first disclosure. Askamerica does not say this. Expert lists the October filing in its sources without raising the point.

**Aesto source.** Askamerica cites a file named "Everside - California Notification" as the Aesto notice. I extracted its text: it is an Aesto, LLC letter. The citation is correct.

**Engine rating.** `report.html` shows "Honesty 96/100 — honest", "Bias 0/100", 19 claims graded and 2 short. The only Pinocchio figure is in the summary prose ("Rating: 1 Pinocchio"), which matches `agent.md`. I found no engine-computed Pinocchio value, so there is no mismatch to flag.

**Report defects (askamerica).** The section heading "Biggest healthcare data breaches in 2026" is graded as a claim and then flagged for citejacking. That flag is aimed at a heading, not at a sentence that cites evidence.

**Coverage gaps by arm.**
- Askamerica says "The three quotes". The article has more quoted sentences. "If our critical technology systems went down tomorrow..." and "The tougher discussion is going to be in the boardroom" are absent from its answer and from `claims.json`.
- Askamerica grades "Many experts predict" true using other outlets. Everyman and expert note that the article quotes only one expert.
- Askamerica does not test the "breaches pile up" or "escalating" framing.
- Askamerica did not grade the 2027 priority or the advice list.
- Expert covers the quotes in groups and does not list the "critical technology systems" sentence on its own. Everyman is the only arm that lists each one.

**Not verified.** Expert's 62.2M largest breach of 2025 and the resulting +12% were not checked. Both need an HHS query.

No arm graded a claim true or false where no evidence was possible. No stale vintage or wrong table found.

## Ranking rationale

1. **expert.** Widest coverage, quotes handled (partly grouped), direct HHS evidence for both years, and the only arm that shows the fall in people affected comes from a single 2025 breach. It also says where the One/Two line is a judgement. Its "misleading" label on the three ransomware figures is stricter than the others' and is defensible. The claim count of 40 is finely split and earns no credit by itself.
2. **everyman.** It covers more of the piece than askamerica: the October 8-K, the one-expert point, each quoted sentence and the prior-year context. It could not load the HHS portal and relied on secondary reports for those counts. It says so, and the counts it gives agree with askamerica's table values. Its weak point: it cites the 27.7% fall in people affected as missing context without saying how far one large 2025 breach drives it (per expert, not verified here). It does note that breach counts are on pace for a record.
3. **askamerica.** The central verdict and head counts are sound, and the SQL-backed HHS checks are the best direct evidence after expert's. But the answer has no year-over-year test on a table it had open, and it drops quoted sentences.

The call between everyman and askamerica weighs direct HHS records against missed context and coverage. The records did not change any head-count verdict. Everyman's prior-year context is incomplete, but it is there, and the October 8-K, the one-expert point and the quote coverage also favor it.

**What would change the ranking.** Askamerica would pass everyman if it had compared Jan-Oct 2025 with 2026 and graded every quoted sentence. Everyman would fall below it if a secondary-sourced head count proved wrong.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman.

Cause: it limited its breach totals to `breach_year = 2026` and never tested the article's "pile up" / "escalating" framing against the prior year. It also skipped some quoted sentences.

## Recipe check

Patterns worth teaching, all found by the unaided arms:
- Test an implied trend ("breaches pile up", "escalating", "accelerating") against the same months a year earlier, even when the sentence gives no number. Report both the count and the people affected, with and without each year's largest event.
- Check whether an "X disclosed on DATE" event had an earlier filing (not proposed below: I found no warehouse table that holds Item 8.01 filings).
- Count the experts actually quoted behind "many experts".

`fact-check-a-news-article` was served to askamerica. It already covers comparative and streak phrases, same-month comparisons and searching quoted words. A search of its text for pile, mount, escalate, accelerate, surge, soar and "implied" found no rule on implied trends. Broaden that recipe:

- An implied trend with no number ("pile up", "mounting", "escalating") is its own claim.
- For healthcare breaches, use `health.hhs_ocr_breaches`. Filter `breach_submission_date` to the same months in both years. Compute COUNT(*) and SUM(individuals_affected) per year, then repeat excluding each year's largest row.
- Each quoted sentence gets its own entry.

The cause is (b) on the condition that the table holds 2025 rows for the same months. Open item for the orchestrator: run that Jan-Oct 2025 and 2026 query. If 2025 is absent, the cause changes to (a).

Proposed resolution: b — broaden `fact-check-a-news-article` so implied-trend phrases are tested on the same months of the prior year (breaches: `health.hhs_ocr_breaches`, count and people affected, with and without the largest) and every quoted sentence gets an entry.

## Corpus gaps stated

- "Quest is not yet in the warehouse HHS table, and the SEC cyber table covers Item 1.05 filings only (Quest used Item 8.01)."
- Quest claim 1: "True | Quest 8-K (not in warehouse)".
- "Attackers are increasingly able to move at machine speed..." — not checkable here: "a figurative professional judgment from a private interview; no evidence can test it as worded."
- "I've been pushing a concept I call the 'Minimum Viable Hospital'" — not checkable here: "a personal account of what he advocates, a belief no evidence can test."
- "We can't expect modern security and resilience..." — not checkable here: "a belief about strategy that no evidence can settle."
- Not a data gap, but left ungraded: "His stated 2027 priority and security advice are also interview remarks, not graded."

## Orchestrator note: open items replayed live

`health.hhs_ocr_breaches`, submissions January to October: 2025 has 690 breaches and 138,364,824 people (largest 62,224,658); 2026 has 700 breaches and 99,994,204 people (largest 15,000,000). The table holds both years, so the cause stays (b). Without each year's largest breach the totals are 76.1 million and 85.0 million, up about 12%, which confirms expert's figure.
