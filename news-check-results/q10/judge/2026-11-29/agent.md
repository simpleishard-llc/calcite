# Judge — news q10, Idaho Business Review "Older homeowners now the largest group; 30-somethings rent more" (RentCafe analysis, 2026-11-25), 2026-11-29

**Question/claim:** Fact-check the article's relay of a RentCafe analysis of Census microdata (2005-2023): homeowners in their 60s "more than doubled" from 2.6 million to 5.4 million and are now the largest owner bloc nationwide; 30-somethings are the largest renter group, up more than 20%; median renter age 42 and owner age 57; owners in their 40s, 30s and 20s down 19%, 6% and 16%; 40-somethings "locked in" by low mortgage rates; first-time buyer median age 40, the oldest recorded, vs late 20s 40+ years ago (NAR). Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim. Neither unaided agent.md mentions askamerica.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | RentCafe page; NAR 2025 profile | Yahoo and AOL copies quoting RentCafe (rentcafe.com 403); Census HVS Table 12; warehouse `housing.hvs_homeownership_by_age` | RentCafe page (IPUMS ACS 2005-2023); NAR 2025 profile |
| Overall grade | 2 | 3 (engine-computed) | 2 |
| 60s owners "doubled" to 5.4M | contradicted: RentCafe says nearly 70%; no source for the counts | **false**: 2.6M to 5.4M is renter households in their 60s; owners rose about 68.5% to about 18.7M | conflation: renters in their 60s doubled; owners nearly 70% |
| Independent check | none | HVS: owners 60-69 10.9M to 18.1M (+66%), 2005-2023 | none |
| Renters 30s "more than 20%" | about 20% | mostly true; national CPS shows +36%, so the study's metro figure is not national | about 20% |
| 105 metros | RentCafe says 100 | "nationwide" overstates a 105-metro study | RentCafe says 100 |
| First-time buyer age 40 | matches NAR | mostly true: NAR says it "remains at record high of 40" (tied with 2025) | record 40 |
| Lock-in cause | not checkable, cause without support | unsupported; population aging explains much of the 60s growth | RentCafe's interpretation, untested |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

All three found that the article's central figure is wrong in kind. Askamerica and expert both identified the specific error: the 2.6M-to-5.4M doubling belongs to renters in their 60s, and owners in that group grew about 70%. Everyman saw the 70% figure but did not locate where the article's counts came from.

Askamerica alone tested the trend against federal data: CPS/HVS owner households aged 60-69 went from 10.9M to 18.1M (+66%), 2005-2023, consistent with RentCafe's owner figure and inconsistent with the article's "5.4 million" owners by a factor of more than three. It also showed the renter-30s growth is larger nationally (+36%) than in the metro sample, and gave the cohort-aging explanation the article omits. I did not rerun the HVS query; it is in calls.jsonl.

On metro count, everyman and expert say RentCafe's page reads 100 metros; askamerica accepted 105 without comment. Minor, but a miss.

Grade: the central (and "At a Glance") figure is false; the remaining figures are mostly accurate. Askamerica's 3 reflects a false headline figure; the unaided arms' 2 weights the accurate remainder. Both are defensible; askamerica's text explains its basis.

Shape: no named quotes; RentCafe/NAR figures are relayed as fact and graded as `author_claims`. Compliant. No new corpus gap: the HVS series the claim compares against is in the warehouse.

## Ranking rationale

1. askamerica. Pinpointed the renter/owner conflation and confirmed it against an independent federal series, quantified how far off the national picture the metro sample is, and supplied the missing cohort explanation. Missed 100 vs 105 metros.
2. expert. Same diagnosis of the central error from RentCafe's own page, caught the metro count and the 2023 data end. No independent data.
3. everyman. Caught that the central figure contradicts RentCafe and the metro count, but did not identify what the 2.6M/5.4M counts actually measure.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Nothing new to teach: askamerica cross-checked a private study against the federal series in the warehouse, which is the intended pattern. Askamerica is #1, so no loss resolution applies.
