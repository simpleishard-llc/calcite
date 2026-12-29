# Judge — news story q2, 2026-12-29

**Question/claim:** Fact-check Fortune, Dec. 27, 2026: "Costco's 2-week apocalypse: Cyber's 'Black October' sparked a rice, generator and canned food boom, but the real money was in gun sales" (https://fortune.com/2026/12/27/costco-panic-buying-gun-sales-background-checks-midterms-smith-wesson/).

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim. A grep of the everyman and expert answers finds no mention of "askamerica", so neither cites askamerica.ai.
Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 2 Pinocchios | 1 Pinocchio |
| Claims graded | 32, plus the photo caption | 44 in `claims.json` (42 rows in `agent.md`) | 30 |
| "Real money was in gun sales" | No dollar comparison; misleading | Unsupported (marked central) | Unsupported |
| "Black October sparked a boom" | Headline leans on the hacks; politics is the stronger driver for guns. The Costco cause is not graded as a claim | Unsupported as a cause | Misleading on scale and cause |
| November checks | 1,816,213 vs 1,408,230, +29.0% | Same | Same |
| Midterm record | True; adjusted series, 2002-2026 | True; raw FBI series, 2002-2026 | True; adjusted series, 2002-2026 |
| Weak 2025 base | Caught: about +20% on 2024; Black Friday week about +11% | Caught, same figures, charted | Missed |
| Own-brand outlook "still" 10-15% | Said it did not check "still" | Caught: raised from 5-7% | Caught: raised from 5-7% |
| $681M outlook | Caught: company gave percentages only | Noted as derived; graded true | Caught: needs context |
| Suppressors | Says part of the rise likely reflects the $0 tax | True as quoted; not counted | Tested the size: 124,742 NFA checks, 6.9% of the total |
| Data used | Transcripts, SEC, NSSF, a monthly series on GitHub, many search excerpts | Transcripts, SEC, NSSF, FBI, archived Axios, two warehouse SEC tables | Transcripts, SEC, FBI PDFs, monthly series, some search copies |
| Visual | None | Three-panel board | Six tiles and four charts |

## Verification

**Central claim.** The headline says the larger money was in guns. NSSF's November figures, as printed by SGB Media, are 1,816,213 adjusted checks, up 29.0% from 1,408,230. The same page says the statistics do not represent firearms sold or sales dollars. The article gives no dollar figure for either side. "Unsupported" is the right verdict. All three arms support it.

**Costco.** The call transcript has the quoted words. It then says the demand "would have helped the comp during the quarter a little bit". The CFO names no cause there. This supports askamerica and expert on the "sparked a boom" half. Everyman quotes the "little bit" line but does not grade the cause.

**Record claims.** I read the monthly adjusted series. No month between March 2021 (2,044,136) and November 2026 is higher than 1,816,213. The closest is December 2021 (1,792,797). "Highest since March 2021" is true. The midterm changes from that series run from -9.8% to +9.7% before 2026, which matches everyman and expert.

**askamerica's raw series.** It tested the midterm claim on raw FBI counts (+12.7% in 2006, +24.9% in 2026), while the article's 29% is the adjusted count. The verdict holds on both. The adjusted series is the better match. The +24.9% is NSSF's unadjusted figure (2,504,482). A search summary also gave 2,636,639, up 26.1%, from the FBI month-by-year table. I did not resolve the gap. The midterm verdict holds on either.

**Weak base.** The Reload reports November 2025 down 7% and Black Friday week 2025 down 13.6%. The monthly series has November 2024 at 1,514,773, so November 2026 is 19.9% above it. Everyman and askamerica are right. This is the main missing context in the body of the article, and expert mentions it in neither `agent.md` nor `agent-report.html`.

**Smith & Wesson.** The September release says "approximately 5-7%". The December release says "approximately 30%" in total and "between 10-15%" without Savage. So "still expected" is wrong in tone, and $681M is arithmetic on a percentage. Expert states both points most clearly.

**Suppressors.** NFA checks were 124,742 in November 2026 and 79,524 a year earlier (AmmoLand figures, seen in a search summary; the page refused my fetch). That is a rise of 45,218. The adjusted total rose by 407,983. Even if every NFA-process check sat inside the total, that rise would be at most about 11% of the total's rise. This ceiling covers NFA-process checks only. Expert says some suppressor sales since an Oct. 9 ATF change may sit inside the total as type "Other", so the full share is unknown. I did not verify that change. Expert's size test is useful and labelled as inference, but rating an accurate quote "misleading" on it is a little strong. Everyman says part of the rise likely reflects the $0 tax and that it could not measure the share. That is a fair caveat, without the size test.

**Weak or missing evidence.** Everyman marked Tractor Supply "not checkable here" because it could not open Business Insider. The other two arms read the syndicated Yahoo copy. Everyman also rests about ten rows on search excerpts and says so. Expert read Axios only through search. askamerica read an archived copy.

**askamerica rating match.** `report.html` says "Two Pinocchios" in its summary and `agent.md` says 2. No mismatch. The engine prints no separate Pinocchio number. Its computed labels are Honesty 98/100 and Bias +100/100 for the author. The title "very biased and accurate, with misleading framing" is hard to read, and the bias score rests on three claims that fell short. `agent.md` explains the label. The labels also sit oddly together: "honest" at 98/100 beside 2 Pinocchios and an unsupported central claim. The report's key says "unsupported" is not scored, which is the likely reason the score stays high.

**Grade.** The body is accurate and the faults are in the headline and context. One Pinocchio fits best. Two is defensible, since both halves of the headline fail and the base year is left out, but it is on the harsh side.

No number in any arm looks invented. No stale vintage was used for a headline figure.

**Open items for a live query:** (1) askamerica says `sec.earnings_transcripts` holds nothing from December for Costco, Academy or Tractor Supply. If so, that may be a freshness gap. (2) askamerica reports Smith & Wesson fiscal 2026 revenue of $523.845M from `sec.financial_line_items`. It agrees with the $523.8M both other arms took from filings, so the risk is low.

## Ranking rationale

1. **askamerica.** Its edge over expert is the weak 2025 base plus wider coverage (44 claims against 30). Expert matches it on both halves of the headline, the "still" wording, the Survival Frog basis and the omitted Academy outlook. Its edge over everyman is the graded Costco cause, the "still" finding, the Academy omission and more pages read directly. Against it: a harsh grade, a confusing title, the raw series for the midterm test, and no size test of suppressors.
2. **expert.** It has the best primary evidence on the counts and on Smith & Wesson, and the only size test of the suppressor remark. It also graded both halves of the headline. It misses the weak 2025 base, which changes how a reader sees the 29% and the Black Friday figure. That keeps it from first.
3. **everyman.** It gives a sound grade and catches the base year and the $681M point. It places last because it leaves "still" unchecked, fails to find a readable copy for Tractor Supply, does not grade the Costco cause, and leans on search excerpts.

**What would change the ranking.** If expert had made the two-year comparison it would be first. Second and third are close: a reader who values the base-year point above source quality could swap them. A stricter view of the 2-Pinocchio grade would narrow askamerica's lead over expert.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Base year.** The existing recipe `fact-check-a-news-article` (step 9) requires a two-years-earlier comparison. askamerica did this and it was the deciding point.
- **Pattern from expert that askamerica did not reach: size the caveat.** When a piece says a component is "behind many" of a count, find the component's own count for both periods. Compare its change with the change in the total, and check whether the total includes it. Step 21 of `fact-check-a-news-article` covers named drivers of an aggregate and step 26 covers mix in a share. Neither covers a component quoted as a caveat, so step 21 could be broadened. Method: `search_catalog` for the component and the total, `query` both at the same unit and period, and `describe_table` for what the total excludes. For gun checks this needs the missing table below.
- **"Still" and company outlooks.** Already covered. Step 55 splits "still" into a second claim about the earlier period and step 24 reads a target in its full source sentence. askamerica found the 5-7% prior range but graded the sentence "mostly true"; step 55 caps a wrong "still" at "partially false". Expert's "misleading" is closer to that rule.
- **Match the series.** Test a record claim on the same series as the figure it is attached to (adjusted or raw). Step 41 is close: it grades against the named source's own number first.

askamerica is #1, so no loss needs a cause. The missing background-check table is a real gap, but it did not cost the rank, and the arm filed a sourcing request during the run.

Proposed resolution: d — askamerica ranked first, so no fix is required; the background-check table request and a broader step 21 in `fact-check-a-news-article` are optional.

## Corpus gaps stated

- "AskAmerica holds no FBI or NSSF background-check table. A data request was sent" (`agent.md`; the report summary says the same).
- `sec.earnings_transcripts`: "That table holds nothing from December for Costco, Academy or Tractor Supply."
- "Survival Frog is in the business of saying so": not checkable here. Reason: "An opinion, a figurative caution about the seller's interest, that no evidence can test."
- "In other words, customers who felt safe": not checkable here. Reason: "An opinion: the author's figurative gloss on the filing that no evidence can test."
- Suppressors: "True as quoted; not independently counted" (graded, with a stated limit).
