# The Bridge Michigan article's claims about GLP-1 savings, Medicaid eligibility rules and obesity in Michigan are mostly accurate, with misleading framing; 8 claims in the article could not be confirmed.

**Correction, January 1, 2027:** This page graded the counts of Michigan Medicaid patients on GLP-1 drugs (54,258 in December, 44,646 in February and 34,632 in October) "unsupported". They match the state data shown in the article's own chart, which our check could not read at the time. We have not seen the state's file itself. The rating is unchanged.

**Rating: Two Pinocchios.**

Article: https://bridgemi.com/michigan-health-watch/michigan-aimed-to-shave-drug-costs-by-limiting-glp-1s-it-worked-but-only-a-bit/ (Robin Erb, Dec. 28, 2026). The article loaded directly. Checked Jan. 1, 2027.

Local report page: http://127.0.0.1:58810/a/55318cae8ac4fcd4eff1ae5d23c9c43d.html (report_id `20270101-072306-the-bridge-michigan-article-s-claims-abo`)

## Answer
The core story holds: Michigan narrowed Medicaid GLP-1 coverage on Jan. 1, 2026, and use and spending fell. The Medicare figures check out. The headline comparison is the weak point, and two statements are wrong.

## Misleading framing
The headline sets a $240 million budget reduction against a $40 million state estimate and concludes the policy worked "only a bit."

- The state's actuary (Milliman) projected a $100.4 million reduction for managed care alone in January to September 2026, two and a half times the $40 million.
- $240 million is the all-funds total ($235 million federal, $5 million state general fund). The budget document does not say whether it is before or after drug rebates.
- The $40 million has no stated basis or period definition, and we found no published document for it.
- If the state's quoted rebate rates (65% to 80%) are roughly right, which we could not confirm, $240 million looks like a pre-rebate figure worth about $48 million to $84 million after rebates. $40 million would then be roughly half or more of it. This is our arithmetic.
- CMS data show GLP-1 spending before rebates down by an annualized $104 million (vs. Q2 2025) to $188 million (vs. Q4 2025).

## Data coverage
The AskAmerica warehouse covered two things: 2023 Michigan Medicaid drug spending (`health.medicaid_drug_utilization`) and obesity rates (`health.cdc_brfss`). No matching table covers the policy, the budget, the savings, other years of drug spending or the Medicare Bridge. Those were checked against outside sources (CMS, MDHHS, House Fiscal Agency, KFF, NPR) and are not warehouse results.

## Claim by claim
| Claim | Verdict | Finding |
|---|---|---|
| Headline: limiting GLP-1s worked, "but only a bit" | Partially false | The one-sixth ratio compares figures not shown to be on the same basis |
| Budget documents: $240M reduction | Mostly true | Correct figure; mostly federal money |
| On pace to save about $40M (state) | Unsupported | No published basis; not contradicted |
| Some 20,000 may have lost coverage (state) | Mostly true | Net fall in all GLP-1 users, including diabetes patients and eligible people who stopped |
| 35% of adults have BMI 35 or higher | **False** | 35.4% (2023) and 36.15% (2024) have BMI **30** or higher |
| One of just 16 states by 2022 | Unsupported | Michigan's 2022 coverage is confirmed; the 16-state counts read are from 2024 and 2025, none for 2022 |
| Insurers including BCBSM restricted coverage | True | AJMC and Bridge 2024 reporting |
| $393M paid by 2023 | True | Warehouse $392.1M; includes diabetes drugs (obesity brands about $118M) |
| $89M in 2021 | True | CMS: about $87.1M |
| Rebates about 80%, later 65% (state) | Unsupported | No published state document found for the 65% |
| Coverage limited to morbidly obese, BMI 40+ | True | MDHHS letter L 25-73 and prior-authorization criteria |
| Diabetes, documented failed interventions, or sleep apnea/heart disease also qualify | Partially false | Failed interventions are required **in addition to** morbid obesity and averting bariatric surgery; not a separate route |
| Medicare GLP-1 Bridge, July, $50 | True | CMS |
| Nearly 46,000 Michigan Medicare users | True | CMS: 45,687 |
| 54,258 in December to 44,646 in February | Unsupported | Not published where we could read it; prescriptions fell about 16%, consistent |
| 34,632 in October | Unsupported | Public data read run through Q2 2026 |
| Some eligible people stopped, reasons unclear (state) | Unsupported | Internal review, nothing published |
| Fewer rebates and reimbursement changes explain $40M (state) | Unsupported | No published analysis apportions it |

## Quotes and people
Whether a quote was spoken was not tested.

| Claim or quote | Verdict |
|---|---|
| Lauren Oshman is a family doctor and obesity specialist at UM | True (profile pages refused our fetch; supported by co-authorship record and search results) |
| Oshman: patients call saying they lost coverage | Unsupported (first-hand anecdote) |
| Oshman: "so much red tape" | Opinion, not checkable |
| Oshman: paring back by severity makes budget sense, worries about lower BMIs | Opinion, not checkable |
| Oshman: "what if your insurance changes?" | Opinion, not checkable |
| Fendrick: Michigan restricted, then Medicare expanded | True (Jan. 1 and July 1, 2026) |
| Fendrick: "most impressive medical innovations" | Opinion, not checkable |
| Fendrick directs V-BID; he and Oshman studied GLP-1 costs | True |

## Other notes
- Typos: "67,00" for 67,000; the caption says "Laura Oshman", the text "Lauren Oshman".
- Spending history in the article stops at 2023. Bridge's own 2025 story reported $409 million and 90,324 patients for fiscal 2024.
- A search summary says Fendrick and Oshman co-wrote a Detroit News op-ed urging lawmakers to revisit the restriction. We did not read the op-ed, so it does not affect the rating.

## What could change this
- A state calculation showing $40 million and $240 million are on the same basis would remove the main framing problem.
- 2026 CMS data can still be revised as late claims arrive, which would shrink the measured drop.

## Sources
- [House Fiscal Agency analysis](https://www.legislature.mi.gov/documents/2025-2026/billanalysis/House/pdf/2025-HLA-4706-DNKJV45B.pdf)
- [MDHHS letter L 25-73](https://www.michigan.gov/mdhhs/-/media/Project/Websites/mdhhs/Assistance-Programs/Medicaid-BPHASA/2025-L-Letters/Numbered-Letter-L-25-73-Pharmacy-Final.pdf)
- [Michigan prior-authorization criteria](https://mi.primetherapeutics.com/provider/external/medicaid/mi/doc/en-us/MIRx_Miscellaneous_Anti-Obesity_Agents_NonPreferred_GLP1s.pdf)
- [Milliman rate certification amendment](https://www.michigan.gov/mdhhs/-/media/Project/Websites/mdhhs/Assistance-Programs/Medicaid-BPHASA/Other-Prov-Specific-Page-Docs/January-2026-CHCP-Rate-Certification-Amendment.pdf?rev=43a75ee9cca74437a8e76340bad71acc&hash=28BC58BD79A261966F5BFC64B78EB879)
- [CMS State Drug Utilization Data 2025](https://data.medicaid.gov/api/1/datastore/query/158a1baa-5506-400a-8ec3-97756f0b0536/0)
- [CMS State Drug Utilization Data 2026](https://data.medicaid.gov/api/1/datastore/query/2957a7f9-9a15-453e-9afd-3bbdcbac8fd3/0)
- [CMS State Drug Utilization Data 2021](https://data.medicaid.gov/api/1/datastore/query/eec7fbe6-c4c4-5915-b3d0-be5828ef4e9d/0)
- [CMS Medicare GLP-1 Bridge](https://www.cms.gov/medicare/coverage/prescription-drug-coverage/medicare-glp-1-bridge)
- [CMS December 2026 Bridge utilization report](https://www.cms.gov/files/document/december-2026-medicare-glp-1-bridge-monthly-utilization-report.xlsx)
- [KFF 50-state Medicaid budget survey](https://www.kff.org/medicaid/50-state-medicaid-budget-survey-fy-2025-2026/)
- [NPR, May 2024](https://www.npr.org/2024/05/07/1249694778/states-consider-whether-to-add-coverage-for-some-obesity-medicines)
- [Fendrick CV](https://vbidcenter.org/wp-content/uploads/2025/12/Fendrick-AM-CV-12.8.25.docx)
