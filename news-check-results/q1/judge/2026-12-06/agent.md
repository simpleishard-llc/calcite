# Judge — news q1, Common Dreams (relaying WSJ) "US workers' income falls below 50% of GDP", 2026-12-06

**Question/claim:** Workers' wages and benefits were 49.6% of gross domestic income in Q3 2026, and 2026 is on track to be the first year since 1929 with workers below half of national income.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md both open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim (no markers apply). Grep of everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | FRED/BEA compensation and GDI (16,474.4 / 33,228.5) | Warehouse econ.national_accounts T11200/T10105 (compensation / GDP), FRED annual GDI share, web | FRED COE and GDI quarterly, BEA release |
| Vintage | Q3 2026 | Q3 2026; annual 1929-2025 | Q3 2026; quarterly 1947-2026 |
| Headline | 49.58% | 49.77% of GDP (proxy for GDI); 1929 = 49.5%, 1970 = 58.4% | 49.51% of GDI; Q2 49.87%, Q1 50.42%; 1970 = 58.4% |
| Claims graded | 6 (grouped) | 11 | 7 |
| Overall grade | 1 Pinocchio | 0 Pinocchios | 1 Pinocchio |
| Central claim | Verified | True | Largely supported |
| "On track" / 1929 | Partly verified; 1929 not checked | 1929 true; "on track" unsupported (forecast) | Partly checkable; 1929 not verified |
| Visual | none | dashboard.png, report.html | dashboard png, report html |

## Verification

Central claim, checked myself against FRED (BEA data): COE Q3 2026 = 16,451.902; GDI Q3 2026 = 33,228.451. Ratio = 49.51%. Q2: 16,318.717 / 32,721.521 = 49.87%. Q1: 16,163.342 / 32,058.712 = 50.42%. FRED annual share of GDI: 1929 = 49.5, 1930 = 50.9, 1970 = 58.4, 2025 = 50.9. So the 49.6% figure is right (within 0.1 point), the 1929 comparison is right, and 1970 = 58% is right. All three arms support the article's central number.

- expert matches my numbers exactly (49.51%, 49.87%, 50.42%) and correctly notes Q2 was already below 50% on a GDI basis. It left 1929 unverified, though the FRED annual series gives it.
- everyman used compensation 16,474.4, which does not match the current FRED value 16,451.9 (gives 49.58%). Small, probably a vintage difference. It did not check 1929 or 1970.
- askamerica used compensation / GDP from the warehouse (49.77%), not GDI, and said so. It verified 1929 and 1970 through FRED. Its Q2 (50.12%) is on a GDP basis; on a GDI basis Q2 is below 50%. Its "unsupported" verdict on "on track" holds as a forecast, but on GDI the Q1-Q3 average is about 49.9%, so "unsupported" is a little strict. Not a wrong grade, since 2026 needs Q4.
- Open item for the orchestrator: askamerica's warehouse numbers (49.77%, 50.66/50.12/49.77, profits 4,915,491 vs 4,052,447) can only be checked by a live query.

Claim coverage: askamerica caught the most (Democrats' midterm win, inequality ranking with a vintage caveat, profits record, OBBBA, union membership, dissent from ITIF and Cato). expert alone noted the "Thursday" date mismatch. everyman and expert did not check the profits record with primary data (expert cited BEA +$206.0bn). No arm graded something true or false without evidence. All three marked the WSJ, Gould, Quintanilla and Shuler items as not checkable, which is calibrated.

askamerica claims.json versus report: report.html states "Rating: 0 Pinocchios" and agent.md states the same. No mismatch. The grade is lenient next to the other two arms (1 Pinocchio), given its own "unsupported" on the "on track" claim, the two "unsupported" claims and the headline's GDP/GDI mix-up, which the engine did not mention. The top line of agent.md ("very biased and accurate") is awkward wording.

## Ranking rationale

1. askamerica: widest claim coverage, primary data for the central number and for profits, FRED for 1929 and 1970, calibrated "unsupported" and "not checkable" use, surfaces dissent. Weak points: GDP proxy because GDI is not loaded, and a 0-Pinocchio rating that is a bit generous.
2. expert: the most exact central number and the best quarterly insight (Q2 already below 50%). It left 1929 unverified and covered fewer claims.
3. everyman: correct core number but a slightly off compensation value, no 1929 or 1970 check, thin claim handling.

What would change the ranking: a live check showing the warehouse ratios are wrong would drop askamerica below expert. A 1 Pinocchio rating being the better call would narrow the gap further.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the workflow. The new gap is that the central claim is a share of GDI and the warehouse has compensation and GDP but not GDI. expert and everyman got GDI from FRED on the web. A warehouse-native method needs GDI loaded (NIPA T11000, filed as govdata-ops #1990). Until then, a recipe note should say to use GDP as a labeled proxy, and to compare it to the GDI figure from BEA before grading "on track". Union membership is filed as #1991.

Proposed resolution: a — load NIPA T11000 (GDI) in econ.national_accounts so labor-share claims use GDI directly (#1990).

## Corpus gaps stated

- "GDI itself is not loaded." (claim 1, central)
- "The warehouse has no CBO dollar score." (OBBBA claim; "law.bill_cbo_cost_estimates has no dollar columns")
- "The warehouse has no union-membership series." (union claim; "search_catalog returned none")
- Gould quote: "Not checkable (opinion)", a causal judgment.
- Shuler quote: "Not verified", AFL-CIO page returned HTTP 403.
