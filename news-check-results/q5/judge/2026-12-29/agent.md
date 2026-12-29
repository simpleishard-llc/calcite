# Judge — news story q5, 2026-12-29

**Question/claim:** Fact-check CalMatters, "A by-the-numbers look at California's economy at the end of the Newsom era" (https://calmatters.org/economy/2026/12/gavin-newsom-record-economy/). Central claim: by some common economic indicators, Newsom leaves California better off than in January 2019. The lede offers three proofs: fourth-largest economy, "consistently tops" the Fortune 500 states, and almost 3.5 million new businesses.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim. A search of the everyman and expert answers for "askamerica" found nothing, so no unaided arm cites askamerica.ai.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 2 Pinocchios | 2 Pinocchios, says 3 is arguable |
| Claims graded | About 50, plus a table of quotes | 66 assessed; 7 of them opinions marked not checkable | 49 |
| Central claim | Mostly true; unemployment is worse | Mostly true, overreaches its support | No row of its own; says the lede overstates and all three proofs have problems |
| Fourth-largest economy | Mostly true; IMF tables not checked | Mostly true; fifth in 2025 ($4.30T vs $4.45T), fourth on 2026 partial data | Misleading; same numbers |
| Overtook Japan in 2024 | True | Partially false on revised data | Misleading on revised data |
| Consistently tops Fortune 500 | False | False | False, with all eight years counted |
| 3.5 million new businesses | Misleading; 3,446,319 applications (seasonally adjusted) | Partially false; 3,442,545 applications | False; 3,442,545 applications, about 302,000 become employers within four quarters |
| 17,000 small businesses | Unsupported as worded; program count | Partially false; program count | False; program count, traced to the advocate's report |
| Top state GDP for six decades | True, by income proxy | True, by income proxy | Mostly true; New York was larger 1963-1970 |
| Tax-veto counts | Not checkable | Unsupported | True; about 40 from the state bill database |
| Real GDP growth | 15.5%, 2019-2025 | 15.5% vs U.S. 15.6%; per person 16.1% vs 11.7% | 22.0% vs U.S. 20.7%, Q1 2019-Q3 2026 |
| Visual | None | Four-panel board and report | Nine-panel board with number tiles, and report |

## Verification

**Central claim.** I checked the agencies' own data.

- GDP (BEA via FRED, CANQGSP): $4.53T in Q2 2026 and $4.59T in Q3. All three arms match.
- Japan (IMF DataMapper, NGDPD): $4.208T in 2024, $4.453T in 2025, $4.342T projected for 2026. California was $4.05T in 2024 and $4.30T in 2025. So California is fifth on 2025 data, and the 2024 overtaking is reversed by revisions. This supports askamerica and expert. It contradicts everyman's "True" on the 2024 claim.
- Unemployment (CAUR): 4.09% average in 2019, 5.0% in November 2026. All three match. This indicator is worse, not better.
- The hedged central claim survives on GDP per person, which only askamerica computed. Its three stated proofs do not hold as written. "Two Pinocchios" is a fair grade from all three arms.

**Business applications.** From the Census monthly file for California, all sectors, 2019-2025:

- Unadjusted applications: 3,442,545. This matches askamerica and expert exactly.
- Seasonally adjusted: 3,446,319. This matches everyman exactly. The gap is only the adjustment.
- Formations within four quarters (spliced actual and projected): 301,620. This matches expert exactly. Neither other arm reported a formation figure. Askamerica had one in hand: its first query on the table asked for `BF_SBF8Q` (formations within eight quarters) and returned 27 rows, which fits three series over nine years. It did not report it.
- January-November 2026: up 12.4% unadjusted (expert) and 14.4% adjusted (everyman's "about 14%"). Both are right.

**Six decades of top GDP.** BEA's 1963-1997 state file has New York ahead of California in every year from 1963 to 1970. For 1970 it is $112.3B against $112.0B. California leads from 1971. Expert is right. Askamerica and everyman both used personal income as a proxy and graded the claim "True". Askamerica also wrote that the proxy "agrees". For GDP itself it does not. Both arms did disclose the proxy.

**Fortune 500, 2022.** The arms disagree. Everyman and askamerica say 50. Expert says 51, counted from Fortune's ranking page. Fortune's own June 2022 article says "California alone has 50 Fortune 500 companies." The count published at the time supports 50, so expert's "True" on "51 to 58" is doubtful. I did not recount the list. The error does not touch the main verdict: Texas led in 2022 on either count.

**Tax increases signed.** Expert cites CalTax for 67 in 2025-26 and says it took the figure from search summaries. My search found the same 67 of 156 in two secondary outlets, not in a CalTax text. Askamerica graded the comparison "unsupported" and said no count was found. A count was reachable by web search.

**Veto tally.** Expert's 1,051 total matches the Capitol Weekly figure the other two cite. Its "about 40" tax vetoes is its own screen of bill titles, and it says so. I did not rerun it.

**Askamerica's rating.** The report's summary and `agent.md` both say Two Pinocchios, so there is no mismatch in what the reader sees. The only Pinocchio grade in the report is in that summary paragraph, and the logged arguments do not show whether the engine or the arm set it. The scores shown as computed are Honesty 75/100, capped by the central claim, and Bias +40/100 for the author's claims. The headline says three claims could not be confirmed while the body lists five; the Limits section explains the difference.

**A weak grade.** Askamerica marked "about as many subtractions as additions" true from net counts (53 in 2020, 56 in 2026). A net change cannot show that. Expert compared list membership: 18 added, 16 gone.

**Nothing looks fabricated.** Every headline figure I tested matched a source, apart from the 2022 count above.

**Uncheckable claims.** Askamerica kept "not checkable here" for opinions, which is right. It graded "We saw it in the polling" as true on public polls; expert's "not checkable" is safer, because the speaker may mean private polling.

**Open items for the orchestrator (live query needed):**

1. Askamerica says IMF national GDP is "not in the warehouse". An existing recipe names `econ.imf_weo_indicators` with indicator `NGDPD`. The call log shows no catalog search for it. Check that the table answers in production, and that the recipe was in the build this arm used. I read the current recipes file, not the production one.
2. Confirm the `BF_SBF8Q` rows for California in `econ.business_formation_statistics`, and whether `BF_SBF4Q` is also loaded.
3. `describe_table` on `econ.business_formation_statistics` returned an error saying its column metadata is missing.

## Ranking rationale

**1. expert.** It has the strongest evidence on the most disputed claims. It alone showed how few applications become employers, found New York ahead in the 1960s, counted all eight Fortune lists, and tested the veto tally. It also caught that Newsom vetoed striker benefits in 2023, and that the vetoed tax bills were mostly credits. It gave a clear reason for two Pinocchios over three. Weak points: no separate verdict on the central sentence, a doubtful 2022 count, and some secondary sources.

**2. askamerica.** It has the widest coverage and the clearest verdict on the central sentence. It checked California against Japan on current IMF data and caught both the 2025 rank and the reversed 2024 claim. It put real growth beside the U.S. and per person. It loses to expert on three claims left "unsupported" that could be tested, on the six-decades proxy, and on giving no formation figure for the 3.5 million.

**3. everyman.** It is careful and honest about its limits. It found the same main faults: Fortune, applications, the 17,000 and nominal dollars. It added useful context on Prop. 22 and PPIC's 17.4% for 2024. But it passed the 2024 Japan claim as true and did not check the IMF tables for the rank, which is one of the three lede proofs. It has no visual.

**What would change the ranking.** Askamerica would challenge expert if it had reported formations, tested the veto and tax-increase counts, and used direct GDP for the 1960s. Everyman would pass askamerica only if the Japan comparison were set aside.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

Patterns worth teaching, expert's first:

1. **Applications are not starts.** When a piece says businesses "started", report applications and formations together. Use `econ.business_formation_statistics` with `geo_code`, `naics_sector = 'TOTAL'`, one value of `seasonally_adjusted`, and `series_code` `BA_BA` beside `BF_SBF8Q` (or `BF_SBF4Q` if loaded). Say that recent formation months are projections and that businesses without employees are not counted. No recipe mentions this table. A new recipe or a new step is warranted.
2. **State GDP before 1997.** `econ.state_gdp` starts in 1997. For a longer claim, state that floor. `econ.state_personal_income` goes back further but is a different measure and can give a different first-place year. Label it a proxy and do not grade "true" on it alone. No recipe covers this.
3. **State against country.** `state-or-country-overtook-another-economy-recompute-both-sides` already covers this and names `econ.imf_weo_indicators`. It exists in the current recipes file. The log shows it was not served to askamerica. The arm reached the right answer from the IMF site instead, then reported a warehouse gap the recipe contradicts. `fact-check-a-news-article` should point to it.
4. **An official's record of signing and vetoing.** Look for an outside count of the opposite action, such as increases signed against bills vetoed, and check whether the vetoed bills raise or cut taxes. This belongs as a step in `fact-check-a-news-article`.

Everyman's Prop. 22 point fits the fourth item: when a quote blames an official, check whether voters or a court settled the matter.

Cause: (b). The main miss was formation data askamerica had already pulled and did not report. Others were one web search away. Missing state GDP before 1997 is a smaller, separate data gap.

Proposed resolution: b — add a recipe step that pairs business applications (`BA_BA`) with formations (`BF_SBF8Q`) in `econ.business_formation_statistics`, bars an income proxy from settling a pre-1997 GDP rank, and links `fact-check-a-news-article` to the existing overtook-another-economy recipe.

## Corpus gaps stated

- "Fortune 500 counts, Census state supplemental poverty tables and IMF national GDP are not in the warehouse; outside primary sources were used for them." The IMF part conflicts with an existing recipe; see open item 1.
- "No Secretary of State filing totals or per-bill tax classification could be obtained; five claims are graded unsupported, not false."
- Three veto and tax claims, graded unsupported: at least three dozen tax vetoes ("No independent tally found"), almost 40 tax-related ("No independent tally found"), fewer than the increases signed ("No count found; no group named").
- Two Secretary of State claims, graded unsupported: starts up almost 63% ("No published totals found"), and down 0.8% in 2026 ("Same").
- State GDP before 1997: "1997-2025 direct; earlier years by personal-income proxy".
- "Outside" in the claim table is defined as "no matching table was used and primary or independent sources were read instead". It marks most policy, ballot and labor claims.
- Graded "not checkable here" as opinion, not as data gaps: Jimenez on the healthcare legacy; Golombek on the relationship, the backstop and the "silent tax"; Gonzalez on "joins the parade", recovering money from Uber and Lyft, and striker benefits.
