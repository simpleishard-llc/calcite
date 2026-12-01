The Yahoo News article's claims about FEMA aid for South Florida flooding, county designations and declaration speed are mostly accurate; 1 claim could not be confirmed.

**Rating: 1 Pinocchio.**

Article: https://www.yahoo.com/news/us/articles/fema-unlocks-aid-south-florida-193451712.html (fetched successfully).

## Checks against primary data
Warehouse `disasters.disaster_declarations` ends 2026-04-23, so it cannot see this declaration. I used the live OpenFEMA DisasterDeclarationsSummaries API instead.

| Claim | Verdict | Evidence |
|---|---|---|
| Major disaster declared for Florida flooding from Nov. 16, with aid for Broward and Brevard residents (central claim) | True | DR-4957-FL, declared 2026-11-26, severe storms and flooding, incident start 2026-11-16 with no end date. Individual assistance is declared only for Broward and Brevard. |
| Public assistance in Brevard, Broward, Flagler, Indian River, Orange, Putnam, Seminole and Volusia | True | All eight carry the public assistance flag in DR-4957. I did not read the "emergency protective measures" wording on FEMA's release. |
| FEMA's Friday statement lists housing, repairs and low-cost loans | Unsupported | fema.gov returned 403. OpenFEMA confirms the individual assistance program is declared, which is consistent with the statement, but I did not read the statement itself. |
| About 80% of Floridians are not insured against flood | Mostly true | The article matches its source, the Miami Herald ("roughly 80%"). I found no government series that measures it directly. |
| Individual assistance grants average under $5,000 per a congressional report | True | CRS IF13127 (read in full): average IHP award is $3,446 for 2002-2024, and $3,029 after the 2018 reform law. |
| Trump approved an "emergency declaration" "only six days after" DeSantis requested it | Partially false | It is a major disaster declaration, as the lede says. FEMA's record shows the request on 2026-11-23 and the declaration on 2026-11-26, which is 3 days. |
| Unusually fast, per an AP analysis | Mostly true | The AP page returned 403. The Herald says declarations now take more than twice as long as before. FEMA's own intervals support "fast" here: 3 days for DR-4957, 12 for Isaias (DR-4955) and 15 for DR-4956. |

## Misleading framing
- The piece reads as if one request produced all the aid. A separate, earlier request (DR-4956-FL, requested Nov. 9, declared Nov. 24, 15 days) already covered Brevard and other counties, including individual assistance. That one was not fast, and the article does not say so.
- The closing sentence contradicts the lede by calling the action an "emergency declaration".
- The 80% figure is the Herald's estimate, relayed without attribution.

## Limits
The FEMA press release, the AP analysis and the article's two tracking links could not be read (403/302). Those claims were graded on OpenFEMA records and the Miami Herald's description of AP.

Local report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q9/askamerica/2026-12-01/report.html

Sources:
- [OpenFEMA DisasterDeclarationsSummaries](https://www.fema.gov/api/open/v2/DisasterDeclarationsSummaries)
- [Miami Herald, DeSantis asks FEMA to declare South Florida flood disaster](https://www.miamiherald.com/news/politics-government/state-politics/article318216368.html)
- [CRS IF13127](https://www.everycrsreport.com/reports/IF13127.html)
