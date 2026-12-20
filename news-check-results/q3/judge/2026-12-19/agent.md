# Judge — news q3 — housingwire-single-family-starts-lowest-since-may-2020, 2026-12-19

**Question/claim:** HousingWire (Tyler Williams, Dec 2026), "Single-family starts plunge to COVID-level low, with no relief in sight": November single-family starts fell to 786,000 SAAR, the slowest pace since May 2020.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. A grep for "askamerica" in the everyman and expert agent.md and the expert report found no hit, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web: NAHB, Census via NAHB, NAR, Freddie Mac, Pew. Census PDF not parsed | Warehouse econ.fred_indicators (HOUST1F, MSPNHSUS, MORTGAGE30US, EXHOSLUSM495S) plus Census PDF, NAHB, NAR, Pew, Realtor.com | Census PDF (parsed, saved as nrc.txt), NAHB, Marketplace, NAR, Pew, Freddie Mac |
| Vintage | Nov 2026 release (Dec 17) | Nov 2026 release; 25-month HOUST1F series | Nov 2026 release (CB26-201) |
| Claims graded | 19 rows | 23 (11 author, 2+2+1+1 quoted people, source audit) | about 21 rows |
| Overall grade | 1 Pinocchio | 0 Pinocchios (engine and agent.md agree) | 1 Pinocchio |
| Central verdict | True (786k, slowest since May 2020) | True; adds that margin over next-lowest month (791k) is thin | True |
| Headline figures | 786k, -6.5% m/m, -15.4% y/y | Same, plus MOE (+/-10.2 m/m, +/-11.1 y/y), 740k May 2020 | Same, plus MOE |
| Visual | none | dashboard.png + report.html | agent-dashboard.png + agent-report.html |

## Verification

Central claim checked against the Census/HUD release text (the Census PDF saved in the expert directory as nrc.txt; I did not run a separate live web fetch): "Single-family housing starts in November were at a rate of 786,000; this is 6.5 percent (±10.2 percent)* below the revised October figure of 841,000." Total starts "7.1 percent (±12.6 percent)* below ... 1,282,000 and ... 9.7 percent (±11.9 percent)* below ... 1,319,000." Permits "Single-family authorizations ... 743,000; 4.4 percent below ... 777,000." Completions "Single-family ... 741,000." All three arms' central verdict (true) is supported.

Other checks:
- SF completions -26.4%: 1,007 to 741 gives -26.4%. Total completions -23.1% (Census). Everyman and askamerica note it is single-family only; expert too.
- -9.7% total starts: everyman says "Not checked"; Census text above confirms it. A miss by everyman on a figure that was in the primary release.
- HMI: askamerica says 24 is the lowest since April 2012; expert says tied lowest since Dec 2011. The two disagree. Not resolved here; open item.
- Apollo 65% of GDP growth: askamerica grades it unsupported (IBTimes cites roughly half); expert grades it confirmed as Slok's high-end figure; everyman did not address it. Open item; I did not find a primary source here.
- NAHB 2027 -2.1%/-3.7%: all three fail to find a published NAHB figure. Askamerica "unsupported", expert "partly" (Dietz about -2%, Marketplace -5%), everyman "unconfirmed". Consistent.
- Fannie Mae -0.9%: all three could not verify. Everyman found an older edition. Consistent and properly marked.
- Pew: all three confirm 45% negative and 16% positive. Only askamerica corrects "the rest are unsure" (30% equal mix, 9% unsure). Everyman notes the society-versus-economy framing.
- Warehouse figures from askamerica (HOUST1F 786, 841, 929; MSPNHSUS Oct 2026 391.3 vs 404.2; MORTGAGE30US 7.15 and 7.23) match the Census text and the other arms' figures (7.15 Dec 17). Expert gives 7.21 for Dec 10 against askamerica 7.23 and everyman 7.23; small gap, not material. A live warehouse query is not possible for me; the HOUST1F values agree with Census so I treat them as checked.
- Askamerica agent.md and report.html both say 0 Pinocchios. claims.json has 23 claims: 18 true or mostly true, 4 unsupported (NAHB -2.1%/-3.7%, Fannie Mae, Apollo, Berner price-band shares), 0 false. No mismatch between the engine rating and agent.md.
- Askamerica's agent.md dates the article Dec 18; everyman says Dec 17 and expert says Dec 17. Census release was Dec 17. Minor; article date not checkable by me.

## Ranking rationale

1. askamerica. Broadest coverage (23 claims, including the Hepp, Berner and Kushi quotes and Hovnanian, which the others skipped or called not checkable). Checked starts, price, rate and existing sales against warehouse series and the Census PDF. Adds the margin-of-error context and the thin 791k margin. Marks the unverifiable items as unsupported rather than false. The 0 Pinocchio grade is on the generous side given four unsupported items and a significance caveat, but unsupported is not false and the article's data claims all hold.
2. expert. Primary-source Census parsing and the same margin-of-error context. Good catch that Marketplace reports -5% for NAHB 2027. Its 1 Pinocchio is reasonable. Fewer claims, no quote-by-quote grading, and it accepted Apollo 65% where askamerica could not find it.
3. everyman. Right central verdict and a decent table, but it could not parse the Census PDF, left -9.7% unchecked though the release has it, missed margin-of-error context, and covered no Apollo claim. Its "10 years" down-payment note matches expert.

What would change the ranking: if a live check shows the Apollo 65% is a published Slok figure, expert gains on that item, and askamerica's "unsupported" would be a miss. If the HMI "lowest since" date is wrong in askamerica, that is a small error against it. Neither would likely move it below expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the method. `close-ranking-needs-a-significance-test-not-just-moe` and `surface-known-dissent-on-contested-claims` are related and askamerica applied the spirit of both (MOE and the 791k margin). Nothing the other arms did is missing from askamerica, except the Marketplace -5% dissent on NAHB, which askamerica did not find. A minor reminder in the recipe to search trade press for a dissenting forecast figure when the agency table is unavailable would cover it.

Proposed resolution: d — askamerica ranks first; no actionable cause.

## Corpus gaps stated

- None stated as warehouse gaps. Askamerica noted that EXHOSLUSM495S "holds only about 13 months, so the 'since 2010' part is read from NAR" (a history limit, not a missing table).
- Unverified items were due to source access, not corpus: Fannie Mae PDF returned 403; NAHB December forecast table is an unparseable .xls; NAR's own page redirected; interview and conference quote wording (Hepp, Berner, Kushi) unpublished.
