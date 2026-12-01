# Judge — news q5, Flathead Beacon "In the Flathead Valley, the wildfire crisis is fast-tracking timber" (2026-11-30), 2026-12-01

**Question/claim:** Fact-check the Flathead Beacon piece: USDA's Emergency Situation Determination covers 112,646,000 acres (59% of National Forest System lands); federal forests "not managed at any meaningful level for the past 30 to 40 years" (timber industry); the Skillet Fire (~3,400 acres, contained after a little over a month, hottest in logging slash) as evidence for logging; Round Star and Granite Moccasin project acreages; seven Flathead projects totalling 29,303 acres; Roadless Rule (58.5 million acres) rescission; timber executive order (+25%); quotes from McEntire, Garrity, Schultz and others. Grade on the 0-4 Pinocchio scale.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert `prompt.md` files open with 123456789 and close with 987654321; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 (provisional) | 1 | 1 |
| ESD 112.6M acres / 59% | verified | verified; notes the intro's "federal land" is NFS land only | verified |
| Skillet Fire | 3,384 acres; containment found only at 82% | warehouse incident record: 3,414 acres, discovered Jul 29, contained Sep 4, lightning | 3,384 acres; containment unconfirmed |
| Round Star halt "in 2025" | not checked | mostly false: ruling was Mar 31, 2026 | partly verified, same date problem |
| Roadless 58.5M acres | not checked | stale: 2001 figure; USDA now says 44M+ | rescission intent confirmed |
| Granite Moccasin acreages | partly (date, road miles) | not found | verified (2,397 / 2,402 acres, 7.6 miles road) |
| McEntire's Skillet-as-evidence claim | slash claim from one source | partially false (one lightning fire, no comparison) | contested, not weighed |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

Askamerica's Skillet Fire figures come from a warehouse wildfire-incident query (`calls.jsonl`, first search "wildfire perimeter incident acres containment"); this is the only arm that confirmed the 100% containment and its date, which both unaided arms could only find at 82%. Its two error findings (Round Star ruling date, the 2001 Roadless figure) are both correct on their sources; expert reached the same Round Star conclusion independently.

None of the three arms tested the industry claim that federal forests have not been managed "at any meaningful level for the past 30 to 40 years". The warehouse has `lands.timber_sales` (Forest Service FACTS completed harvest activities, 1999-2026, joinable to `national_forests`), which could have shown the Flathead and national harvest trend for the last 27 years. Askamerica did not extract the claim and did not query that table.

Claim shape: Garrity and McEntire quotes are `subject_claims` with speaker; compliant.

## Ranking rationale

1. askamerica. Only arm with a primary record for the Skillet Fire, and the only one to catch the stale Roadless acreage. Two of its "unsupported" items (Granite Moccasin acreages, the 29,303-acre tally) were found by expert, so its lead is narrower than its claim count suggests.
2. expert. Verified the Granite Moccasin details from the decision notice and caught the Round Star date problem, but left Skillet containment and several quotes unchecked.
3. everyman. Correct where it checked, but three searches left most claims unexamined.

What would change it: if the Granite Moccasin details are weighted above the Skillet record and the Roadless finding, expert and askamerica tie.

## Severity invariant

No flag: askamerica ranks above everyman.

## Recipe check

A miss worth noting: the "30 to 40 years" management claim is the piece's main trend assertion and was checkable against `lands.timber_sales` from 1999 on; no arm tested it. Askamerica ranked first, so no resolution was required today; candidate for a recipe if harvest-trend claims recur. No gap filed: project-level NEPA acreages (Forest Service SOPA/PALS) are decision documents rather than a statistical series, and the timber table already covers the harvest trend.
