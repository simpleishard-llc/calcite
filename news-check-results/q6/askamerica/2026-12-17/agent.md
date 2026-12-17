**The Governing article's claims about home insurance premiums, payouts and loss ratios are somewhat biased and mostly accurate, with misleading framing.**

**Rating: 1 Pinocchio.**

Article: Carl Smith, "What's Really Behind the Rise in Home Insurance Costs?", Governing, Dec. 15, 2026.

## Summary
The article relays the Americans for Financial Reform (AFR)/Public Citizen report's core figures correctly. Premiums rose 59% and payouts 28% over 2021-2025. Texas premiums rose 78% while payouts fell 23%. The 1990s average was 74 cents per dollar. The Yale survey figures also hold.

It has four problems:
- It dates the 55-cent payout and 45-cent "left over" figures to 2024. The report says 2025 (55.1%); 2024 was 61.5%.
- It defines loss ratio backwards, as "what's left over" rather than the payout share.
- Collins's "nearly 50 percent" rebuilding-cost rise could not be confirmed anywhere.
- It frames the story as insurers "paying out less" while national payouts rose.

## Claim by claim
| Claim | Verdict | Evidence |
|---|---|---|
| Premiums +59%, payouts +28%, 2021-2025 (central) | True | AFR: $113.9B to $181.2B; about $78.3B to $100B. The AFR report analyzes NAIC market-share data, so this is the advocacy group's own analysis (nominal dollars). The warehouse has no 2021-2025 NAIC data, so I could not reproduce it. |
| "In 2024 insurers paid out 55 cents... 74 cents in the 1990s" | Mostly false | AFR gives 55.1% for 2025. 2024 was 61.5% (the Vanderbilt paper also gives 61.51% for 2024). The 74 cents for the 1990s is right. |
| "45 cents left after payouts in 2024... more than twice as much" | Mostly false | The 45 cents is 2025. 2024 leaves about 38.5 cents. The 2.25x ratio is arithmetically right. |
| Loss ratio is "what's left over from premiums after payouts" | Mostly false | Loss ratio is claims paid divided by premiums. |
| Vanderbilt researcher "concluded" a fair loss ratio is 80% | Mostly true | Both Vanderbilt papers propose an 80% net (reinsurance-inclusive) loss-ratio floor. They point to 1980-2000 averages near 80% and ACA medical loss ratios of 80-85%. It is a policy proposal, not an empirical conclusion. |
| Texas premiums +78%, payouts -23% | Mostly true | Matches AFR Part 2. The 2021 base year was abnormal (Winter Storm Uri; AFR's own Texas loss ratio was 104.2%). The warehouse (Treasury FIO, `housing.homeowners_insurance_zip`) shows a Texas ZIP median paid loss ratio of 0.33 in 2020, 0.56 in 2021 and 0.37 in 2022. |
| Five largest insurers did not pay 44% of claims last year | Mostly true | The figure comes from a Wall Street Journal analysis, relayed by AFR. It counts claims closed without payment, not only denials. That includes claims below the deductible and withdrawn claims, and USAA disputed the analysis. The U.S. News link the article cites timed out. |
| "Almost seven in ten Americans believe storms, floods and fires are raising costs; about half blame global warming" | True | Yale/GMU May 2025 survey: 69% say disasters contribute, 48% say global warming does. The article's own Yale link 404s (typo in the URL). |
| Collins (APCIA): rebuilding and repair costs up "nearly 50 percent" in five years | Unsupported | I could not find the statement or the figure. Related industry figures were 35-43% for materials and labor. CPI-U rose 18.8% from 2021 to 2025 (warehouse), but that is not a construction index. |
| Schupak: pace of increases exceeds inflation, building costs or risk | Mostly true | Premium revenue +59% against CPI +18.8% supports the inflation part. The building-cost and risk parts are contested. Revenue also reflects exposure growth, and I tested no cost or risk series. |

## Misleading framing (flagged)
- **"Paying out less."** The dek says insurers are "paying out less," but the cited report shows national payouts rose 28%. That is about +8% in real terms by CPI. Only some states, such as Texas, show nominal declines.
- **Abnormal base year.** The Texas -23% starts from a storm-inflated 2021, so it overstates a trend.
- **Omitted context.** The article does not say the 80% benchmark is one advocate-aligned researcher's net-ratio proposal. It also omits that 2025 catastrophe losses were 35% below 2024 (AFR, citing Aon), which flatters the 2025 loss ratio.
- **Source weighting.** The article gives the industry reply, though not the "combined ratio" point's full weight. It does not independently test the advocacy report.

## Provenance and gaps
- I read the AFR report's introduction, Part 1 and Part 2 pages through the connector's fetch tool. I did not open the full PDF.
- The Vanderbilt PDFs and the Yale/GMU page were read directly.
- The article's other Governing links (related stories and section pages) were fetched and carry no claims used here.
- The Collins quote was not found in any outside source.

## Report
Local report page, which works only while this engine process runs: http://127.0.0.1:57868/a/49a486ee405c75cccb76f914aca895f2.html

The saved copy is at /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q6/askamerica/2026-12-17/report.html (report_id `20261217-120313-the-governing-article-s-claims-about-hom`).
