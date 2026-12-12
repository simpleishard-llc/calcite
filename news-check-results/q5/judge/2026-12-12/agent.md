# Judge — news q5 reason-economist-teen-mental-health-screen-time, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** Reason, 2026-12-09, "The screen-time theory of teen mental decline is falling apart", built on The Economist's finding that 48 of 50 teen mental-health indicators improved since 2021, with Jean Twenge's response. https://reason.com/2026/12/09/the-screen-time-theory-of-teen-mental-decline-is-falling-apart/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

everyman 1, askamerica 2, expert 1 Pinocchio. All three confirm the Twenge quotes, the Healthy Minds sample (84,000+ college students) and the UK 26 May 2027 date, and all three say "falling apart" overreaches because a post-2021 decline is what a pandemic recovery predicts.

## Ranking and reasons

**1. askamerica.** Goes past the claims to the article's use of its own source: Twenge's essay, which the piece cites, also shows girls' suicide rate not falling 2021-2025, self-harm ED visits for ages 10-14 nearly 5x 2009, and suicide-attempt ED visits 69% above 2019. That makes "even in the data Twenge shares, no such simple narrative emerges" partially false, and makes "responded dismissively" spin (her essay calls the gains "unquestionably great news"). These are the strongest findings across the three arms and they explain its 2-Pinocchio grade. It also catches that the UK rule covers only feed/persuasive-design services (not "all users"), finds the SF Standard and Houston bill quotes verbatim, and notes the "Stephen" Pinker misspelling. It grades the Economist figures unsupported because economist.com was blocked and only Reason's repost was found, rather than relaying them.

**2. expert.** Solid numbers: YRBS sadness 42% (2021), 40% (2023), 33% (2025); suicide consideration 14% in 2025 vs 18.8% in 2019; Monitoring the Future girls' high depressive symptoms 40.6% to 30.7% (2021-2025); and the omitted point that 2025 sadness (33%) is still above 2015 (30%). It does not check the article's characterization of Twenge's data, which is where the piece is weakest.

**3. everyman.** Summary-only fetch; its YRBS figures stop at 2023, it treats the Economist figures as confirmed from secondary coverage, and it says Monitoring the Future is not checkable.

## What would change the ranking

expert would draw level by reading Twenge's essay beyond the quotes. The top two are closer on the survey numbers than on the framing.

## Corpus-gap audit

askamerica: "no YRBS, Monitoring the Future, NSDUH, Healthy Minds or age 10-19 suicide table." YRBS and NSDUH are public federal datasets with no existing issue; filed simpleishard-llc/govdata-ops#2118 (`type:sourcing`, `kind:gap`, `schema:health`, `status:open`). Monitoring the Future and Healthy Minds are university surveys, out of scope. The youth suicide-rate point may be reachable from `health.cdc_wonder_cause_of_death_2018_2024`; noted in the issue, not filed separately.

## Recipe check

Nothing new to teach: askamerica's "read the cited source past the quoted line" behaviour was its own.
