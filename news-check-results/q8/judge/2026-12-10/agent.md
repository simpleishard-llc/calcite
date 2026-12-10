# Judge — news q8 governing-nebraska-snap-steepest-drop, 2026-12-10

**Question/claim:** Nebraska's SNAP participation fell 6% from July to August 2026, tying Kansas for the steepest one-month drop in the country, and fell nearly 27% over the year versus 13.4% nationally.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). A grep of the everyman and expert answers for "askamerica" found no match, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | WOWT copy, NE DHHS release, CBPP snippets; USDA tables 403 | Warehouse fiscal.snap_benefits_by_geography plus USDA snap-persons-11.pdf read directly; CRS R48552; NE Legislature Tax Rate Review | USDA snap-persons-11.xlsx read directly; WOWT; NE DHHS |
| Vintage / window | Aug 2026 (preliminary) | Jul-Aug 2026, Aug25-Aug26, May-Aug 2026, Jun-Jul 2026 | Jul-Aug 2026, Aug25-Aug26 |
| Headline figures | 109,684/116,703 = -6.0%; ~-26.9%; tie "not independently verified" | NE -6.01%, KS -6.00%, AK -4.92%; NE -26.65%, AZ -48.8%; US -13.4% (41,419,876 to 35,864,510) | NE -6.01%, KS -6.00%, AK -4.92%, OK -4.77%; NE -26.65%; US -13.41% |
| Overall grade | 1 Pinocchio | 0 Pinocchios (engine and agent.md agree) | 0 Pinocchios |
| Claims graded | 11 rows | 14 in claims.json | 9 rows |
| Central verdict | Supported by reporting only; tie unverified | True, checked on USDA data (tie is 0.02 points) | True, High confidence, noted rounding tie |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

- Central claim: I fetched the article (Governing, Nebraska Examiner by Cindy Gonzalez, Dec 4) and the WOWT/States Newsroom copy. Both state the 6% July-August fall, the Kansas tie, the ~27% year drop, 13.4% national, 109,684 / 116,703 / ~150,000. The USDA PDF and xlsx returned 403 to me, so I could not open the agency table myself. Two arms (askamerica and expert) read it independently and report the same values: NE 116,703 to 109,684 (-6.01%), KS -6.00%. That agreement, plus the warehouse match in askamerica, supports a "true" verdict. Both ran the arithmetic: 109,684 / 116,703 = 0.9399, a 6.01% fall. I confirmed that sum myself.
- Year figure: arms give NE -26.65% / -26.6% (149,527 to 109,684). Article says "nearly 27%". Consistent. Everyman's -26.9% used "about 150,000", a rounded base, but the verdict is the same.
- National 13.4%: askamerica and expert both quote 41,419,876 to 35,864,510 (-13.41%). Strip-commas substring check: both sides read 41419876 and 35864510. Match.
- Everyman's Pinocchio grade of 1 rests on points that are real caveats (preliminary data, unsourced deficit) but it graded the central tie "not independently verified" because it never reached USDA. That is a calibrated "not checkable", but it means it lacked evidence the other two found.
- askamerica claims.json vs report: the report.html rating is "0 Pinocchios" (engine-computed from claim scores) and agent.md states "0 Pinocchios". No mismatch. agent.md adds that its own read sits at the top edge of 0 to 1; the stated grade stays 0.
- Claims askamerica caught that others did not: the $1.124B deficit (matched to the Nebraska Legislature Tax Rate Review Committee, Nov 2026); cost share timing (75% admin from FY2027, 5/10/15% benefits from FY2028, CRS R48552); the Jun-Jul "second-largest drop" claim (ND -6.41%, NE -6.11%); the Wisconsin window mismatch (Wisconsin -1.08% Aug-to-Aug but +0.03% Jul 2025 to Aug 2026); the CBO $187B figure covers the whole Nutrition subtitle; the "28 states 10%+" count recomputes to 26.
- Expert missed or left unchecked: the deficit ($1.124B, "no primary source reached"), the Jun-Jul claim, the CBO claim, the "lowest in 17 years" series check (Medium), and the Wisconsin claim (Low; it noted Jul 2025 data not in file). It graded error rate from search results (5.90%), which everyman also found via the NE DHHS release; askamerica did not state the 5.9% figure.
- Everyman missed: USDA primary data, the Wisconsin window issue, the 26-versus-28 states recompute, and the Jun-Jul claim. It verified the deficit as "not verified", which is honest.
- Over-grading check: no arm graded a claim true or false with no evidence. askamerica marked Powell's cause claim "unsupported" (no cause breakdown exists), which is correct. The Savaiano/Rubel quotes and "half are children" were left unchecked by all three; each gave a reason.
- Open item for the orchestrator: askamerica's recompute "26 jurisdictions fell 10%+ vs CBPP's 28" depends on a live warehouse query on a Jul 2025 baseline (and the 51-jurisdiction set excluded Guam and the Virgin Islands). It cannot be checked from the files. It is graded "mostly true", so the stakes are low.

## Ranking rationale

1. askamerica. Correct central verdict on primary USDA data, plus the warehouse series. Widest coverage (14 claims). Found the Wisconsin window mismatch and the CBO scope point, which the others did not. Verified the deficit and cost share to primary documents. Calibrated unsupported grade on the causal quote.
2. expert. Correct central verdict on the USDA xlsx with the ranking list (AK, OK next). Concise, good confidence labels. Fewer claims, left the deficit and CBO unchecked, and gave Wisconsin only a Low grade.
3. everyman. No access to USDA data, so the central tie was not independently verified. Grade of 1 Pinocchio is defensible but weaker evidence. Useful framing notes (Arizona larger; cause contested).

What would change the ranking: if the live query shows askamerica's 26-versus-28 recompute or the Wisconsin figure is wrong, it still stays above everyman but could fall to level with expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Patterns askamerica used well: warehouse series for the month and year windows, direct USDA table read to cross-check, recompute of CBPP's counts, window-choice caveat on the Wisconsin claim. This matches the existing recipe `the-unit-of-aggregation-is-a-choice-that-changes-the-answer` and `report-what-an-exclusion-changed-not-only-that-you-made-one` (askamerica reported the Guam/Virgin Islands exclusion).
- Nothing the unaided arms did that askamerica did not reach. Expert's direct USDA xlsx read was matched by askamerica's PDF read.
- Minor gap: askamerica did not cite the Nebraska FY2025 error rate (5.9%) that everyman and expert found. The cost-share claim was still graded true on CRS.
- askamerica is #1, so no cause classification is needed.

Proposed resolution: d — askamerica is first; no actionable cause.

## Corpus gaps stated

- "The warehouse age table ends at FY2024" (reason the "children are about half of the decline" claim could not be checked).
- "the Nebraska DHHS SNAP page loaded empty and no DHHS release with a cause split was found" (Powell causal claim graded unsupported).
- CBPP page returned 403; Nebraska Examiner original returned 403 (so Savaiano/Rubel interview statements could not be checked).
- "National sums in the warehouse dropped Guam and the Virgin Islands: 35.81M without them versus USDA's 35.86M with them" (an exclusion note, not a gap in coverage; the -13.4% is the same).
