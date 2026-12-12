# Judge — news q8 kffhealthnews-aca-signups-decline-identity-proofing, 2026-12-12 (blind, three arms)

Rank: [askamerica, expert, everyman]

**Article:** KFF Health News (Julie Appleby), 2026-12-09, "ACA Sign-Ups Expected To Decline Again With Enrollees Encountering New Hurdles": enrollment fell 2.6M to 19.2M, 760,000 people's coverage canceled, navigator funding cut 90%. https://kffhealthnews.org/insurance/obamacare-aca-marketplace-open-enrollment-new-rules-proof-identity/

## Fingerprint check

everyman and expert prompts: fingerprint markers present. askamerica: the product's own news prompt, verbatim.

## Grades

All three: 1 Pinocchio. All three confirm the 760,000 cancellations (about 315,000 enrollments, August 31), the navigator cut and the CBO immigrant-eligibility estimate as KFF reports it, and all three leave the California 12%/14% declines unconfirmed.

## Spot check

`health.aca_effectuated_enrollment_monthly`, national, all platforms, February, queried by me: 2025 = 21,776,626; 2026 = 19,169,147 (a 2.61M drop). askamerica's figures match.

## Ranking and reasons

**1. askamerica.** Read the full article and computes the central figure from federal data: the 2.61M (12.0%) drop between February 2025 and February 2026 effectuated enrollment, which settles a point expert left as "partly confirmed" because CBPP's baseline (22.1M) implied 2.9M. It reads CMS's fact sheet (CMS says "confirmed unauthorized", stronger than the article's "potentially improper"), GAO-26-108297, the November 25 special-enrollment guidance, the HAFA white paper and both letters, and finds two real problems: "most recently in 2021" for an open-enrollment extension (it found 2016 and 2019 extensions; 2021 was a special enrollment period), and "29 states" on HealthCare.gov (30 in plan year 2026). It grades Ronnell Nolan's 30% renewals figure unsupported rather than true. Quoted people are `subject_claims` with speakers.

**2. expert.** Confirms the identity-proofing and immigrant-eligibility rules in CMS documents and notes the navigator cut dates to February 2025, a fair context point. But it worked from a summary of the article, could not settle the 2.6M figure, and did not check CBO, the 2021 extension line or the state count.

**3. everyman.** Summary-only fetch, found no source for the 2.6M drop, and left the quotes, California and the special enrollment period unchecked.

## What would change the ranking

Not close at the top. The warehouse enrollment series answered the article's headline number directly, which neither unaided arm could do.

## Corpus-gap audit

askamerica said California is not in the warehouse's HealthCare.gov-only data. The county plan-selection file is HealthCare.gov-only by CMS design, and the California figures in the article are 2027 interim counts no federal file carries yet. Nothing to file.

## Recipe check

Nothing new to teach.
