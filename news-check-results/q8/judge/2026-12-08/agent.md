# Judge — news q8 kffhealthnews-medicaid-fair-share-employers, 2026-12-08

**Question/claim:** Fact-check the KFF Health News article (Dec. 7, 2026) on states seeking employer "fair share" Medicaid fees (New Jersey law, California proposal, Becerra). Extract claims, verify, grade 0-4 Pinocchio.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both compose_prompt.py fingerprint markers; askamerica received the product's own news-check prompt verbatim. (Not re-derived by me; a grep of the two prompt.md files for the words "fingerprint" or "marker" returned nothing, so the markers are not literal text. Taken as given.) No unaided arm cites askamerica.ai: grep for "askamerica" in everyman agent.md, expert agent.md and expert agent-report.html returned 0 each.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web search summaries; no primary document opened (says so) | Warehouse census.acs1_income (1 claim); TIGTA PDF, KFF page, CA Assembly sheet read; AP via search | Web search plus NJ statute link, NJ Monitor, RAND, KFF, TIGTA link (did not find the figure) |
| Vintage | Current (2026 sources) | ACS 1-year 2025 ($102,159), current web | Current |
| Claims graded | 18 listed; 5 verified, 13 "not checked" | 11 graded | 36 extracted; 22 matched, 3 imprecise, 2 unverified, 9 unchecked quotes |
| Central verdict | NJ law and suit supported; "up to $725" fine | NJ suit TRUE; NJ threshold partially false | NJ threshold confirmed at 50 employees (wrong); nothing refuted |
| Pinocchio | 1 (provisional) | 1 | 1 (provisional) |
| Visual | none | dashboard.png plus report.html | agent-dashboard.png plus agent-report.html |

## Verification

Central claim (NJ enacted a fee on employers of 50 or more, upheld by ongoing ERISA suit). I fetched NJ P.L.2026 c.23 (pub.njleg.gov/Bills/2026/PL26/23_.HTM). It defines "Employer" as one that "employed 50 or more employees who receive health benefits coverage through the State Medicaid program". Tiers: $325 for 50-249, $525 for 250-499, $725 for 500+ Medicaid-covered employees, per employee and per dependent. So the threshold counts Medicaid-covered employees, not all employees. The article's "50 or more employees" wording is loose.
- askamerica: correct (partially false, cites AP).
- expert: wrong. Says "The 50-employee threshold ... confirmed." Its own tier text is about Medicaid-enrolled counts, yet it did not catch it.
- everyman: noted the tiers key off Medicaid-enrolled employees and dependents and flagged the phrasing difference, but graded the claim "Supported, with nuance."

Treasury $8B. I opened the TIGTA 2020 report (oversight.gov 202043028fr.pdf) and extracted text: "estimated revenues from ESRPs would be $167 billion for the 10-year period starting in Fiscal Year 2016" and "we forecast that the IRS will collect nearly $8 billion for the entire 10-year period." The article's "Treasury revised" is loose (TIGTA is Treasury's inspector general, a forecast at current rates), but both figures are real.
- askamerica: correct, read the report.
- expert: says it found no source in "the 2020 TIGTA report" and listed the same URL. It missed the figure. Unverified is calibrated, but the figure was findable.
- everyman: did not address it (not in its claim list).

1 in 5 California workers / $36B: askamerica graded "unsupported" because cited documents gave 403; expert found Labor Center data (22% of low-wage workers vs 6% of others; $36B FY26-27 matches) and flagged it imprecise. everyman marked it supported via Labor Center. Expert did best here. Askamerica's "unsupported" is calibrated but a miss on reachable evidence.

askamerica engine rating versus agent.md: report.html summary says "1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. claims.json holds 11 claims; verdicts true x7-8, mostly true x1, partially false x1, unsupported x1 (consistent with the stated grade).

Warehouse figure: ACS 1-year 2025 California median household income $102,159 in the report chart; I cannot query the warehouse. Open item for the orchestrator: confirm census.acs1_income value for state '06', year 2025.

## Ranking rationale

1. askamerica: gets the one real error (NJ threshold) right with the statute-consistent reading, verifies the $8B with the primary report, and uses the warehouse for one checkable number. Weakness: only 11 claims; left the 1-in-5 / $36B unresolved after 403s; did not use the low-wage Labor Center nuance.
2. expert: widest coverage (36 claims) and the best find on the 1-in-5 figure. But it affirmatively confirmed the wrong NJ threshold (a graded error where the statute says otherwise) and missed the TIGTA figure.
3. everyman: honest about not opening primary documents, but 13 of 18 claims unchecked, so the 1 Pinocchio rests on little. It did flag the NJ phrasing nuance and the mismatched 1-in-5 / $36B bases.

What would change the ranking: if the expert's NJ error were counted as minor and coverage weighted more, expert and askamerica would swap. A warehouse query showing the ACS figure wrong would lower askamerica.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers this task. Patterns worth adding: (1) when an article states a threshold for a statute, read the statute text and test whether the count is of firms or of enrolled people; (2) for "1 in 5 workers" claims, check whether the source's share is for all workers or a subgroup (expert's low-wage finding); (3) askamerica should try the primary PDF extraction route for reports, which it did for TIGTA. Askamerica is #1, so no cause classification is required for the rank; for the coverage gap (11 claims versus 36), the cause is (d), expert had a shell and more time, plus a small (b) element in not enumerating more claims.

Proposed resolution: d — askamerica ranked first; no change needed beyond optionally nudging the recipe to enumerate more claims and subgroup denominators.

## Corpus gaps stated

- "$36 billion this fiscal year / 1 in 5 California workers on Medi-Cal": graded unsupported. Reason: "Not verified; 'tens of billions' is consistent but is not a confirmation. The warehouse holds only history (health.medicaid_expenditures_by_state_quarter ends June 2025)." Cited CHCF and eScholarship documents returned 403.
- RAND 7.6M: "RAND page returned HTTP 403; graded from search summaries." (web access issue, not a warehouse gap)
- Census profile page "returned empty" (web issue).
- agent.md "Not verified": Massachusetts and Washington repeal history, Maryland ruling detail, "22 other states" count.
