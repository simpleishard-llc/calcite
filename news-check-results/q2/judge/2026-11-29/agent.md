# Judge — news q2, ProPublica "ectopic pregnancy deaths" data analysis (2026-11-25), 2026-11-29

**Question/claim:** Fact-check ProPublica's analysis: almost 200 women died after ectopic pregnancies in 2020-2025, nearly double the prior six years; 2023-25 rates of 13.1 (strict-ban states) vs 7.1 (no-ban states) vs 9.8 national deaths per million live births; deaths "nearly doubled after abortion bans came into effect"; the last national study ended in 2013; CDC's reproductive health division lost most of its ~100 staff; UK response. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | ProPublica pages and republications | ProPublica pages; Mann et al. 2020; MBRRACE-UK; D.R.I. complaint; warehouse `health.cdc_wonder_cause_of_death_1999_2024` (O00-O07 by year) and `cdc_wonder_natality` | ProPublica methodology page; Texas Tribune and NPR copies; 2025 reporting on CDC staff cuts |
| Overall grade | 1 (provisional) | 1 | 1 (provisional) |
| Headline 196 vs 106 | matches ProPublica's own pages | mostly true; proxy O00-O07 shows 143 (2014-19) vs 197 (2020-24), 1.65x | matches methodology (ICD O00, any mention, women 10-54) |
| 13.1 / 9.8 / 7.1 rates | not checkable | unsupported (no state data) | matches methodology; uncontrolled comparison |
| "Doubled after bans" timing | causal-lean flagged generally | partially false: national series jumps in 2021, before Dobbs | causation unproven (article says so) |
| CDC staff ~100 | not checkable | unsupported (figure not found) | supported by 2025 reporting |
| Quotes | not checkable | not extracted | not checkable |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

I reran askamerica's warehouse query on the engine-dev stack. `cdc_wonder_cause_of_death_2018_2024`, O00-O07: 2018 29, 2019 26, 2020 27, 2021 48, 2022 33, 2023 52, 2024 37. These match askamerica's figures exactly. The 2021 jump (27 to 48) predates Dobbs (June 2022) and most bans. O00-O07 is broader than ectopic pregnancy (O00), and it counts underlying cause only, while ProPublica counts any mention, so the series is a proxy. The timing point does not depend on the proxy: ProPublica's own comparison pools 2020-2025 against 2014-2019, so the "after bans" framing includes two pre-Dobbs years in the "after" window.

Side finding from the rerun: every 2024 row stores `year = '2024 '` with a trailing space, so `WHERE year = '2024'` returns nothing. Filed as defect #1650.

Both expert and askamerica caught the 2020-2025 vs 2020-2026 date inconsistency between article and methodology. Expert alone tied the rates to ProPublica's stated method (ICD O00, three-year pools, ages 10-54), which is a self-consistency check, not independent confirmation. Expert also found 2025 reporting supporting the CDC staff claim that askamerica left unsupported.

Askamerica extracted no quotes from named people; both unaided arms listed the quotes as not checkable. That is a completeness gap in askamerica's claim extraction, not a wrong grade.

## Ranking rationale

1. askamerica. The only arm with independent data on the central claim, and the data produced a substantive finding: the rise starts in 2021, before bans, which undercuts the "after bans" framing beyond the article's own causation disclaimer. Weak points: a broader ICD proxy, the CDC staff claim left unsupported when reporting existed, and quotes not extracted.
2. expert. Accurate restatement with the clearest account of ProPublica's method and the best sourcing on the CDC staff claim. No independent data, so the headline rests on the publisher's own numbers. If the timing finding were judged an artifact of the proxy, expert would move to first.
3. everyman. Correct on what it confirmed, sensible framing flags, but every figure rests on the publisher and republications, and more claims left unchecked.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Askamerica's move worth keeping (already happening uncoached): when an article claims a change "after" a policy date, pull the annual series and check where the break falls. Its miss: no quotes extracted. One instance; no recipe change. Gaps filed: #1649 (WONDER deaths by detailed ICD-10 code, national), #1650 (2024 year trailing space). State-level WONDER mortality is a documented API restriction, not filed. Askamerica is #1, so no loss resolution applies.
