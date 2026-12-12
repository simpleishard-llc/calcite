# Judge — news q6 pew-stay-at-home-dads-1-percent, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** Pew Research Center short read, 2026-12-10: roughly 1% of U.S. fathers living with a partner are stay-at-home dads (1.1% in 2026, up from 0.1% in 1990). https://www.pewresearch.org/short-reads/2026/12/10/roughly-1-of-us-fathers-living-with-a-partner-are-stay-at-home-dads/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 1 (provisional), askamerica 1, expert 0 Pinocchios. None of the arms could recompute Pew's figure from CPS ASEC microdata; all three check it against Pew's own tables and companion pieces, so every "true" here is internal consistency plus fidelity, which askamerica and expert both say.

## Ranking and reasons

**1. askamerica (narrowly).** Checks every table in the piece: the 296,000 / 5% figure against the companion moms report (5.8M moms, 95%), the income-tier cutoffs against Pew's stated method (104,100 x 2/3 = 69,400; x 2 = 208,200), the 59/40/1 attitude split as a rebasing of the Religious Landscape figures (33/22/<1 of all adults), and the CPS description (the monthly basic CPS, not the March supplement, produces the unemployment rate). Its two framing points are both real: "the share has grown" omits that it has been flat near 1.1% since 2013 and sits below 2022-24, and the 5% share is easy to confuse with Pew's 2023 headline of about 18% under a broader definition. It discloses the 2007 married-to-cohabiting splice and the interpolated 2021.

**2. expert.** Reaches the same rebasing, the same 5%-vs-18% definitional trap and the same splice, and adds that the 1.4%-to-1.1% dip and the 0.8% vs 0.9% education gap are within sampling noise. It does not check the income cutoffs or note the flat-since-2013 trend. Its 0 grade is defensible; the difference from askamerica's 1 rests on how much weight the trend framing deserves.

**3. everyman.** Summary-only fetch; graded most of the detail tables not checkable and found no attributed quotes to test.

## What would change the ranking

This is close between askamerica and expert; the flat-since-2013 point and the cutoff arithmetic are what separate them. A microdata recompute by either would decide it.

## Corpus-gap audit

askamerica: "no table on parents' employment by sex or reason for not working." Filed simpleishard-llc/govdata-ops#2119 (`type:sourcing`, `kind:gap`, `schema:econ`, `status:open`) for the BLS Employment Characteristics of Families series. Pew's exact measure needs CPS ASEC microdata, noted in the issue as out of scope.

## Recipe check

No recipe: the checks that mattered (internal consistency, rebasing, definitional comparison) were reached unaided.
