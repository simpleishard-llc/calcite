# Judge — news q4, 2026-12-30

**Question/claim:** Fact-check the Bridge Michigan (Capital News Service) story on the Upper Peninsula's aging workforce: https://bridgemi.com/business-watch/aging-workers-a-shifting-workplace-challenge-michigans-upper-peninsula/

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica used the product's own prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
A search of the everyman and expert answers for "askamerica" found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 29 | 30 (29 table rows in agent.md) | 30 |
| Central claim (declining, aging region with labor shortages, per Upjohn) | True | True | Accurate |
| Read the April Upjohn report itself | No (HTTP 403) | No (403; archive 429) | Yes, by its account, from an archive copy, with page cites |
| Population data | PEP 2014, 2020-2025 | ACS 310,243 (2014), 302,689 (2023); PEP 2020-2025; state projections to 2052 | ACS 310,243 and 302,689; PEP 2020-2025 |
| "Expected to keep declining" | Disputed and outdated | Mostly true | Needs context |
| "Many counties" under 10 permits | Matches Upjohn; Census not checked | Mostly false: 1 of 15 in 2023 and 2024, at most 3 in 2019-2025 | Inaccurate: 1, 1, 2 in 2023-2025, at most 5 in 2015-2025 |
| 50% of renters | Overstated or garbled | Partially false; 48.9% burdened (ACS 2020-24) | Inaccurate; 48.4% burdened (ACS 2019-23) |
| Ages 55-64 down 14% | Not checkable here; deck says 21% | Unsupported; deck says 21% | Correct for April (-2,940, 2026-30); deck 21% (2024-30) |
| Mine projects offset that loss | Likely wrong | Unsupported | Inaccurate |
| Visual | None | Four-panel board | Tiles plus six panels, including April vs May outlooks |

## Verification

**Central claim.** The story relays Upjohn. Upjohn's April release says the U.P. "has seen nearly consistent population decline since 2010" and that the labor force "is holding steady at 135,000 workers" until at least 2030. Slide 31 of the May deck puts residents 65+ at 24% and the 25-54 group down 16%. All three arms call the core picture sound, and the sources support them.

**Mine offset.** This is the story's worst sentence. Slide 42 says total employment demand falls "by only 345 jobs (~0.3%) by 2030" and that major projects "in mining, telecommunications, logistics, and professional services" offset most losses. Slide 41 gives the 55-64 decline separately. The story joined the two. All three arms found this. Expert's "inaccurate" is the best grade. Everyman's "likely wrong" is close. Askamerica explains the error correctly from slide 42 but grades it "unsupported". Everyman had the same deck and the same blocked report, and still reached a verdict.

**Permits.** I summed units for the 15 counties in the Census annual county files. Under 10 units: Luce (9) in 2023, Luce (9) in 2024, Keweenaw (6) and Luce (0) in 2025. That gives 1, 1 and 2, matching askamerica and expert exactly. Slide 36 does say "many counties issue fewer than 10 housing permits per year", so the story copied its source. Everyman stopped at that match and said it had not checked county data.

**Renters.** Slide 36 says nearly 50% are cost burdened (paying over 30% of income), "with wages often insufficient to support independent housing". All three caught the change in meaning. Askamerica (48.9%) and expert (48.4%) differ only by ACS vintage. Everyman has no independent figure.

**Outlook.** Slides 31 and 41 show population at 310,292 and the labor force at 140K in 2030, both preliminary. All three report this. Askamerica alone adds the November 2026 state projections (304,362 in 2032; 282,668 in 2052). That is useful evidence on "keep declining". I did not check the state file.

**Menominee.** Everyman calls this claim questionable, using HRSA scores from a third-party mirror. Askamerica (35 physicians per 100,000, second or third lowest) and expert (2,912 residents per physician) both support the story. Everyman's doubt was a choice of the weaker measure, though it said the report might use another.

**2014 population.** Everyman marked 310,243 down against annual estimates and guessed it was a five-year ACS value. The guess was right. The other two reproduced 310,243 exactly.

**14%.** Askamerica's "unsupported" is defined in its own report as "no evidence offered and none found". The story names its source, and that source could not be opened. Its text says so plainly, but the label reads harsher than the facts. Everyman's "not checkable here" is better calibrated. Expert reports the figure is in the April report.

**Expert's weak spots.** It grades "closure could present an opportunity to mitigate workforce disruption" as accurate; the other two rightly call the sentence garbled. It also grades the productivity half of the mining claim on the report alone, and says so.

**Engine rating versus stated grade.** The engine computed Honesty 88/100, "mostly honest", on 18 author claims. The report shows no engine-computed Pinocchio grade; "One Pinocchio" appears once, in the summary text. `agent.md` says 1 Pinocchio, which agrees with the summary and fits the score. No mismatch. `claims.json` holds 30 claims: 20 true, 6 mostly true, 1 partially false, 1 mostly false, 2 unsupported. The claim marked central is the headline, which is a soft choice for a story built on the Upjohn findings.

**Not verified by me.** The Internet Archive refused my requests (HTTP 429), so I did not read the April report. Expert's page cites, the 294,838 population figure and the "some counties" wording on permits rest on its account. The parts that overlap the deck and the release are consistent with them. Its `agent-report.html` gives the same grade, counts and April figures as its `agent.md`.

No fabricated numbers found in any arm.

**Open items for a live query:** `health.ahrf_physician_supply` (Ontonagon 1 physician for 5,824 residents; expert's County Health Rankings ratio of 2,934 implies 2, probably a vintage difference).

## Ranking rationale

1. **expert.** It is the only arm that reports reading the study the story summarises. That let it settle the 14% figure, the date window behind it, and the mine-offset sentence, where the others had to hedge. It also recomputed the 25-54 decline (-16.8%), permits, rent burden and seasonal share. It disclosed the Lundin Foundation link. Two Pinocchios is defensible with three wrong statements and an outdated outlook.
2. **askamerica.** It tested more claims against primary data than everyman: the exact ACS population match, permits, rent burden, physicians per resident, and shortage designations in 15 of 15 counties. It overturned the permit claim, which everyman let stand. It added state projections. It loses to expert on the two claims it left "unsupported", and it omits the Lundin commission.
3. **everyman.** It has the best plain account of the mine sentence and of the limits on the Copperwood option, and it is honest about what it could not open. But it passed the permit claim unchecked, doubted Menominee on a weaker measure, and marked down a population figure that is exact. It has no visual.

**What would change the ranking.** If expert's April report cites proved wrong, askamerica would lead. If the permit counts were wrong, everyman and askamerica would be close; I confirmed 2023-2025 from Census files.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Reading the cited report through an archive copy** (expert). Covered by `fact-check-a-news-article` and `known-official-source-403-try-wayback-before-giving-up`. Askamerica followed them: its log shows three archive requests over about four minutes, and it reports a 429 refusal. This was not a skipped step.
- **Checking a source's own summary against raw data** (askamerica and expert, on permits). Askamerica already did this with `housing.building_permits`. No change needed.
- **Who commissioned the study** (everyman and expert). Askamerica did not mention it. This is a small omission and did not decide the rank.
- **Grading a relayed finding from a later document by the same authors** (everyman and expert). Askamerica did not reach this on the mine-offset claim. It held slides 41 and 42, which show two separate findings, and wrote the right explanation, but gave no verdict. `fact-check-a-news-article` tells it to use "unsupported" when the document that states a figure was not read. That fits the 14% figure. It does not cover a claim whose logic can be tested on a later document.
- **Proposed broadening of `fact-check-a-news-article`:** when the cited report is blocked but a later release or deck by the same authors covers the same finding, compare what each finding measures (labor supply by age, or job demand by industry). If the piece joins two separate findings, grade the claim on that document and state its date and status. Keep "unsupported" for a figure that no readable document addresses. For local context on the supply side, sum the area's counties in `census.acs_age` and `census.acs_employment`.

The blocked PDF explains the 14% claim and part of expert's lead. The mine-offset grade was within reach. Fixing it would narrow the gap but might not change the rank on its own.

Proposed resolution: b — broaden `fact-check-a-news-article` so a relayed finding is graded on a later document by the same authors when the cited report is blocked, instead of being left "unsupported".

## Corpus gaps stated

No explicit "no table" or "not in the warehouse" statement, and no claim graded "not checkable here". Related statements:

- "Seasonal homes and the 25-54 count came from Census Reporter" (`agent.md`). The report adds: "Census seasonal-housing and age-band tables were read through Census Reporter." Neither says why the warehouse was not used.
- "No 2010 age-band data were available, so the change since 2010 is Upjohn's."
- "state projections from the Michigan county projections file" (outside the warehouse).
- Ages 55-64 down 14%, graded unsupported: "The April report refused access (HTTP 403), so 14% could not be confirmed."
- Mine projects offsetting the loss, graded unsupported: "The April report was not read."
- "The April-specific figures (16.9%, 14%) were not compared with the report itself."
