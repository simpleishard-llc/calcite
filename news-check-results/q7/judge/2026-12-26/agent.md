# Judge — news q7, 2026-12-26

**Question/claim:** Fact-check the Chronicle of Philanthropy article "Federal grants to nonprofits fell by nearly 24% in two years, analysis shows" (SciRise analysis: $53.6B to $40.9B, FY2024 to FY2026).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither everyman nor expert mentions "askamerica" in its answer (nor does expert's report), so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Article charts, web pages; no award data | Warehouse `fiscal.usaspending_assistance` and contracts | USAspending API, own pull |
| Window | FY2024-26 (article's figures) | FY2022-26 | FY2023-26 |
| Grant dollars FY24 to FY26 | Not reproduced | $51.0B to $38.9B (-23.8%) | $53.3B to $37.1B (-30%) |
| Funded groups | 20,269 to 16,332 (from the article's chart) | 20,880 to 16,650 | 19,707 to 15,919 |
| Pinocchio grade | 1 | 1 | 1 |
| Claims graded (table rows) | 32 | 36 | 30 |
| Central claim | Arithmetic right, direction supported, dollars not reproduced | True; FY2024 base confirmed, FY2026 level not | Direction true, fall larger than reported |
| Visual | None | Report page with charts, dashboard | Board image and report |

askamerica's `report.html` shows "One Pinocchio", the same as `agent.md`. No mismatch. The engine's computed scores are Honesty 93/100 and Bias +50 ("biased"); it does not compute a Pinocchio number.

## Verification

**Central claim, checked by me.** I queried the USAspending API (`spending_over_time`, recipient type "nonprofit", assistance types 02-05, F001, F002):

- All nonprofit grants: FY2024 $73.28B, FY2025 $43.07B, FY2026 $37.07B.
- Minus programs 66.957 and 66.960: FY2024 $53.31B.
- Minus 66.957, 66.959 and 66.960: FY2024 $51.0B.

The FY2024 base matches the article's $53.6B closely. FY2026 is $37.07B against the article's $40.9B. This recipient type is not the article's scope (it does not drop universities or foreign recipients), so it does not test $40.9B exactly. The large fall is supported. The exact 24% depends on the definition. The article's own numbers give 23.7%. This supports expert's arithmetic on its filter, and askamerica's and everyman's verdict that the direction holds. No arm's central verdict is wrong.

My check confirms askamerica's $51.0B FY2024 base and the large fall, but not its $38.9B FY2026 or exact -23.8%. With all three climate programs removed, the API gives -27%. Keeping Solar for All in or out of the base explains the step from -30% to -27% in expert's case. The remaining $1.8B FY2026 gap between askamerica ($38.9B) and the API and expert ($37.1B) is unexplained. askamerica's filter is narrower, so keeping universities does not account for it.

**Article's chart.** I fetched the embedded chart everyman cites (id 4402231598865). It shows 21,038 / 20,394 / 20,269 / 16,709 / 16,332 for FY2022-26. Its notes (returned to me as a summary) say the count covers new direct awards and excludes colleges and universities, formula and block grants, pass-through funding and earmark-only groups. Only everyman found this. askamerica and expert both wrote that SciRise's definition is unpublished, and both kept formula and block grants in their counts. The note sits on the recipient-count chart. Their state results, including "Maine -31% does not reproduce", may be on a wider scope than the article's and are not settled. askamerica's "Unsupported" on the method statement overlooks this note.

**Four organizations and CRS.** API, USAID awards, FY2024 to FY2026:

| Recipient search | USAID FY24 to FY26 | State FY26 |
|---|---|---|
| FHI (Family Health International) | $470M to $0 | $330M |
| Research Triangle Institute | $220M to $0 | $0 |
| Mercy Corps | $200M to $20M | $10M |
| Save the Children | $210M to $0 | $30M |
| Catholic Relief Services | $520M to $10M | $230M |

- askamerica: "FHI 360 $471M, RTI $224M, Mercy Corps $197M, Save the Children $190M". This fits the article's $190M to $471M.
- expert: "FHI $228M, Save $204M, Mercy Corps $172M, RTI $156M", graded "Partly reproduced". The API does not support these as USAID losses, so this is an expert filter or netting problem, not an article error.
- expert also reports USAID as $4.8B to $159M against the article's $3.7B to $25M. askamerica gets $3.66B to $22M. expert's main totals keep universities, which the article excludes. It removed university-like names only as a side test.
- CRS: askamerica grades "$510M to essentially nothing" True and never mentions State money. expert ("State gave $170M") and everyman ("more than $240M", June 2026 award) both caught it. The API shows $230M. This is askamerica's largest miss. No arm noted the State money to FHI.

**Other points.**
- VA +162% to $1B: askamerica $397M to $1.04B (+162%), expert $382M to $1.03B (+171%). everyman says it is probably award timing and labels that as inference. Neither data arm tested timing.
- "Nearly three in 10": only askamerica ran a prior-year baseline (30% before, 37% after). The point is useful. Calling it misleading framing is stronger than the evidence, since its definition differs from SciRise's and the two periods use different type codes, which it discloses.
- askamerica's opening line calls the claims "biased". The only error leaning toward the thesis in `claims.json` is the 25% page title. That wording is poorly calibrated.
- askamerica's -23.8% filter was reached after earlier, broader definitions (US-only and foreign-awardee exclusions were added later in `calls.jsonl`). The other results (-25.7% to -26.4%) are disclosed, but the answer does not say the headline filter was refined along the way.
- askamerica's reader-facing text carries internal wording ("broken_field") and a report link on 127.0.0.1.
- No arm graded the two quotes True or False without evidence. askamerica's "True" on "some nonprofits are closing or cutting staff" rests on survey reporting, which supports the substance, not the quote.

## Ranking rationale

1. **askamerica.** The API supports its USAID losses for the four organizations and CRS, where expert's four-organization figures miss. It also reproduces USAID and VA closely and covers the most claims and adds a turnover baseline and prior-year context. Weaknesses: the CRS omission, the missed chart notes, and the "biased" headline.
2. **expert.** Independent primary data, the CRS State money, useful alternative filters and clear limits. But its main totals keep universities and the Solar for All base, against the article's scope, and its headline says the fall is larger than reported. Its USAID and four-organization figures are off. Its FY2026 total does match my API pull.
3. **everyman.** Best on the source's method and the VA and CRS context, with honest labels. It reproduced no dollar totals and left many claims "Not checkable here" that award data can test.

**What would change the ranking.** If rerunning askamerica's counts and dollars on the chart's exclusions moved its results far from the article, or if the CRS omission were judged more serious than expert's scope and organization errors, expert would go first. If expert had applied the university exclusion to its main figures and matched the USAID numbers, it would also go first.

**Open item for the orchestrator (needs a live query):** rerun askamerica's state counts and totals without formula and block grants (assistance types 02 and 03, and whichever F codes correspond). Check Maine, the 11-state count and FY2026 dollars. Also compare its $38.9B FY2026 with the API's $37.07B by assistance type and recipient flag.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Two patterns are worth teaching. Recipe `fact-check-a-news-article` is the home for both. It has steps for the named source's own number and for data files on a report page. I found no step for the notes under a news article's embedded charts, or for a cross-agency check on an organization's lost funding.

1. **Chart notes set the scope (found by everyman).** Before rebuilding a figure, web_fetch each chart or table embedded in the article and read its notes. Apply the stated inclusions and exclusions in `fiscal.usaspending_assistance`: check `assistance_type_code` with `assistance_type_description`, drop formula and block types if the notes exclude them, and apply `business_types_code` for university exclusions. Report which stated exclusions the table cannot apply. Do not call a method unpublished until the chart notes have been read.
2. **Lost funding from one agency (found by everyman and expert).** When a claim says a named organization lost one agency's grants, also query that recipient (`recipient_uei` and name variants) across every `awarding_agency_name` in the same years, and report replacement awards beside the loss.

A related station-weather recipe already says to read article charts; that step is not reached from a grants fact-check.

Proposed resolution: b — Broaden `fact-check-a-news-article` to read embedded chart notes for scope before rebuilding, and to check a named recipient across all awarding agencies before grading a funding-loss claim.

## Corpus gaps stated

askamerica named no missing table or warehouse coverage gap. Limits it stated:

- "A program-based proxy fell 61%; not the same classification" (climate, energy, environment groups).
- "HHS proxy: 6,182, 5,726, 5,692" and "HHS is not the same as health care" (health care groups).
- "SciRise's report is not on its public reports page" (source not published; not a warehouse gap).
- "FY2026 records can still be revised; Defense contract data posts about 90 days late."
- "The data check flagged the computed state percent-change column (pct) as broken_field. The flag came from negative values, not bad data." (a diagnostic on a computed column, not a corpus gap).

`calls.jsonl` also shows one contracts query cancelled at the 180-second limit (seq 18). The answer does not report it as a gap.
