# Judge — news q1 — chalkbeat-tennessee-public-enrollment-decade-low-nonpublic-up-48pct, 2026-12-19

**Question/claim:** Fact-check the Chalkbeat Tennessee article (2026-12-18): TN public enrollment was 955,796 in 2025-26, down 1.5% (nearly 15,000), a decade low; nonpublic enrollment 176,994, up 48%; Sumner County losses.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts composed by compose_prompt.py (fingerprint markers present); askamerica used the fixed news-check dispatch prompt. A grep of the everyman and expert answers for "askamerica" found no match, so no unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web only: NCES Digest table, TDOE 2025 report, Fox 17, WSMV | Warehouse (edu.ccd_districts, census.acs_age), NCES Digest, TDOE nonpublic deck, TDOE voucher release, Fox 17, WSMV | Urban Institute CCD API, TDOE ADM via search snippet, QuickFacts |
| Vintage | CCD to fall 2023; TDOE 2024-25 | CCD to 2024-25; ACS to 2024; TDOE May 2026 deck | CCD 2014-2024; ADM 2024-25 |
| Pinocchio grade | 2 (unresolved, leaning mixed) | 2 (provisional) | 2 (provisional) |
| Claims graded | 11 listed; 5 "not checked", 3 "not checkable" | 15 rows, each with a verdict; 9 graded by the engine plus the headline | 4 checked; about 10 lumped as "not checkable here" |
| Central claim verdict | Not confirmed; source conflict | Unsupported; basis conflict (CCD about 1.0M vs 955,796) | Unverified, not yet published |
| Headline numbers | 968,263 / 965,038 for 2024-25; 1.8% decade not matched (about -4%) | CCD 1,003,625 (2024-25); decade about -4.5% on CCD basis; 4 of 6 declines; nonpublic 119,428 to 176,994 (+48.2%); 31 of 50 states declined | ADM 967,166; CCD sum 995,475 (2014) to 1,003,625 (2024), +0.8%; Sumner 448/1,734 = 25.8% |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim, checked against the article text: it says the 955,796 and -1.5% come "according to data from the National Center for Education Statistics" and that Chalkbeat "compiled the 2025-26 enrollment data from the National Center for Education Statistics' Common Core of Data," with TDOE confirming. The 1.8% decade figure has no stated source. A web search for "955,796" returned only the Chalkbeat piece and a Substack citing it. I found no independent primary source for 2025-26. TDOE has delayed its release, and NCES 2025-26 CCD is not public in the table the article links.

So the central claim cannot be confirmed or refuted from a primary source today. All three arms reached "unverified" in substance. That supports each arm's provisional grade of 2.

Cross-arm numbers:
- CCD 2024-25 Tennessee total: askamerica "1,003,625"; expert "1,003,625". Match. Expert's 2014 "995,475" matches everyman's NCES 2014 "995,475".
- 2023 total: everyman "1,004,625"; askamerica "1,004,625". Match.
- Everyman's 2015 base "1,001,235" matches askamerica's Digest base "1,001,235". The claims.json warehouse value for 2015 reads "1,000,171", a small gap on a different table (warehouse versus Digest). Not an error in the verdict.
- Sumner split: askamerica "1,049 moved, 448 virtual or homeschool, 187 private" sums to 1,684, not 1,734. The residual (50) is not explained. Expert's "448/1,734 = 25.8%" matches the article's 26%. Open item, minor.
- TDOE 2024-25 base: everyman "968,263" first-month and "965,038" ADM; expert "967,166" ADM. These three TDOE figures disagree with each other, and the expert's value came from a search snippet. Neither is a clean base for the 1.5% claim.

Weak point in askamerica: it writes that 955,796 would be a "drop of about 48,000, or -4.8%" and that the decade drop "would be about -4.5%." These compare a 2025-26 number from an unknown basis against CCD totals that include pre-K. It says the numbers reconcile only on a different count, which is the right caveat, but claim 3 is then graded "partially false" partly on the mixed-basis -4.5%. Its own +0.3% (2015 to 2024, CCD) is the cleaner test. Expert's treatment ("different universe, does not refute") is better calibrated on this one point.

Askamerica checks that went further than the others and hold up in the logged evidence: nonpublic 119,428 to 176,994 = +48.2% (TDOE deck, with a component sum of 177,016 flagged); independent homeschool fell 16,265 to 13,569; 31 of 50 states declined 2014-2024 (own recompute; NYT page was 403). The 5-of-6 claim: CCD shows 2021 and 2022 rising, which agrees with everyman's reading of NCES data.

Askamerica engine rating versus agent.md: report.html says "Rating: 2 Pinocchios (provisional)" and agent.md says "Rating: 2 Pinocchios (provisional)." No mismatch. Report honesty 82/100 for the author, 9 claims graded, 5 fell short; claims.json carries 16 rows including duplicates of the headline claim.

Calibration problems elsewhere:
- Everyman marked claims 5, 6, 7, 11 "Not checked" without trying (Census, State Board PDF, TDOE voucher data, Knox/Millington). That is skipped work, not a "not checkable" call.
- Expert lumped the 30-states claim as "not computed," although the CCD API it pulled could have produced it. It also labeled nonpublic, voucher, Sumner, and quotes "not checkable here" after not retrieving documents that askamerica read.

## Ranking rationale

1. askamerica: widest primary-source coverage. It graded the nonpublic +48%, the voucher count, the 30-states claim, the Census growth, and the Sumner split against named sources, and it caught the headline causal overreach. Its central verdict (unsupported, basis conflict, provisional) is the correct call given no 2025-26 primary data. Deduct for the mixed-basis -4.8% and -4.5% figures and the unexplained 1,684 versus 1,734.
2. expert: correct central verdict, a real data pull (CCD 2014-2024), a good "different universe" caveat, and a useful alternative explanation (births, counting changes). But it checked only about four claims and called the rest "not checkable here" without retrieving the documents.
3. everyman: correct central verdict and a useful Sumner corroboration via Fox 17, plus good framing flags. Five claims left "Not checked" and no warehouse-grade data; its "-4.0%" and "-4.5%" decade tests have the same mixed-basis issue as askamerica without the offsetting coverage.

What would change the ranking: if the late-January TDOE report shows a total near 955,796 on the CCD basis, askamerica's "unsupported" central verdict would look too harsh and expert's "unverified, not yet published" would look better calibrated. If the 1,684 versus 1,734 gap turns out to be a transcription error in a graded claim, askamerica's Sumner "true" verdict weakens but the rank holds.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Existing recipe `fact-check-a-news-article` covers the workflow. Askamerica used it correctly (claim extraction, warehouse series, provisional rating). One point worth adding to that recipe or a related one: when the cited series is the same CCD table the warehouse holds but the article's number is for a year the warehouse lacks, do not compute an implied percent drop against a differently scoped total (CCD with pre-K) and then grade a derived claim "partially false" on it. Report the like-for-like window (2015 to 2024, +0.3%) and state the basis difference, as the expert did.

Expert and everyman found nothing askamerica missed, except the expert's alternative-cause note (births, counting changes in homeschool), which askamerica partly covered with the homeschool 16,265 to 13,569 change.

Proposed resolution: d — askamerica ranks first; no actionable cause, with a small wording fix to the fact-check recipe about mixed-basis implied percentages.

## Corpus gaps stated

- "2025-26 CCD is not loaded in the warehouse (coverage ends 2024-25)" — reason: the 2025-26 NCES figure could not be read; central claim graded unsupported, rating provisional.
- "search_catalog returns edu.ccd_districts (2010-2024 only); 955,796 not found in any source read."
- "2025-26 CCD is not loaded and TDOE membership data was not reachable."
- "Millington at about 96% capacity — Unsupported — No source found."
- Langford quote: "exact wording appears in no source I could read (board video page returned 403)."
- "2025 not loaded" for ACS 5-year (under-18 claim graded "mostly true" on 2015 to 2024).
- NYT (403) and Knox News (402) not read; the 30-states claim was graded true on its own recompute.
