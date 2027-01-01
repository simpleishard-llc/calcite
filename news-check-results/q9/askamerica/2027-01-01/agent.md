# The FingerLakes1.com article's claims about New York prison staffing, the prison population and a forecast of falling admissions are accurate, with misleading framing; 11 claims in the article could not be confirmed.

**Rating: 1 Pinocchio (of 4).**

Article: https://www.fingerlakes1.com/2026/12/27/new-york-struggles-to-staff-prisons-as-study-projects-long-term-drop-in-admissions/
Checked 2027-01-01.

## Bottom line

The New York figures match their sources (DOCCS, the State Comptroller, the Correctional Association of New York). No figure that could be tested was shown to be wrong.

**Materially misleading omission: the National Guard is still in the prisons.** The article says Guard personnel "were deployed" during the 2025 strike and gives "roughly three incarcerated people per filled uniformed position", which counts no Guard members. The last headcount found is about 2,600, from August 2026. For December: the emergency order (EO 47.24) ran through Dec. 4, and a Guard member on duty at Eastern Correctional Facility was arrested on Dec. 23. The 2,600 is not a December figure.

**Other flags**
- **"Lifetime" risk is risk by age 38.** The 18% vs 33% figures for Black men born in 2001 and 1981 come from research measuring risk by age 38. By age 50 the estimates are 21.1% and 36.4% ([source](https://pmc.ncbi.nlm.nih.gov/articles/PMC10662370)). Graded mostly true.
- **Strike law:** it bars strikes by every public employee, not "most" ([law](https://newyork.public.law/laws/n.y._civil_service_law_section_210)). Graded mostly true.
- **Not mentioned:** DOCCS has said over 900 of the more than 2,000 fired officers were rehired ([CBS6](https://cbs6albany.com/news/local/a-year-after-wildcat-corrections-officer-strike-has-anything-changed-in-state-prisons-doccs-new-york-facilities-o-mara-martuscello-nyscopba-union-budget-national-guard-bargaining-22-days)).
- **Wording:** the union president's original says "many" have opted to retire or resign; the article says "some".

## What was checked where

- **AskAmerica data** covered two measures: New York state correctional-institution employment (QCEW, `econ.state_wages`: 28,819 in 2019, 23,357 in 2023, 19,617 in 2025) and state and local corrections spending (`fiscal.state_local_government_finances`).
- **No matching AskAmerica table** was found for prison population or admissions. Those, and the vacancy, overtime, recruitment and strike claims, were checked against outside primary and secondary sources.

## Claim by claim

Sources:
- [D] [DOCCS fact sheet, Dec. 2026](https://doccs.ny.gov/system/files/documents/2026/12/doccs-fact-sheet-december-2026.pdf)
- [C] [CANY release, Nov. 9, 2026](https://correctionalassociation.squarespace.com/press-releases-archive/cany-updates-dashboards-on-incarcerated-population-releases-and-staffing-levels-in-new-york-state-prisons)
- [O] [Comptroller overtime report](https://www.osc.ny.gov/files/reports/pdf/new-york-state-agency-use-of-overtime-and-state-workforce-trends-2016-2025.pdf)
- [R] [DOCCS recruiting page](https://doccs.ny.gov/recover-recruit-and-rebuild) and [joindoccs.com](https://www.joindoccs.com/)
- [A] [Annual Review abstract, archived](https://web.archive.org/web/2026/https://www.annualreviews.org/content/journals/10.1146/annurev-criminol-022222-034050)
- [U] [UAlbany announcement](https://www.albany.edu/news-center/news/2026-new-ualbany-research-shows-steep-and-continuing-decline-prison-population)
- [J] [Cockburn, Just Impact](https://justimpact.substack.com/p/mass-incarceration-will-not-end-itself) (a critique that reports figures from the paper)
- [S] [Spectrum News, April 2026](https://spectrumlocalnews.com/nys/rochester/news/2026/04/09/dinapoli--state-workforce-overtime-surged-23---driven-by-doccs--prison-strike)

### New York staffing and population

| Claim | Verdict | Evidence |
|---|---|---|
| Prisons struggle to keep workers while research points to fewer admissions | True | D, A, QCEW |
| Cayuga: more than 42% of security posts vacant; 31.7% support; highest in state | True | 42.3% and 31.7% as of Aug. 10 [C] |
| Incentives have not reversed workforce losses | True | D, O, QCEW |
| Statewide vacancies 26.2 / 28.7 / 15.6 / 15.1% | True | C |
| Vacancy rate fell 25% to 24%, largely because 737 posts were cut; headcount down about 280 | True | C (budget files not recomputed) |
| 33,891 held Dec. 1; peak 72,649 in 1999 | True | D |
| 27 facilities closed since 2011, for excess capacity and staffing shortages | True | D |
| Population up from 30,746 at end of 2021 | True | D (up 10.2%; [CANY's monthly chart](https://flo.uri.sh/visualisation/30426432/embed) shows a slightly lower 30,220 in April 2022) |
| Filled uniformed posts 15,143 (2023) to 11,158 | True | D (down 26%) |
| 3.2 per employee (2003), 2.2 (2023), about 3 now | True | D; excludes the Guard |
| Systemwide totals do not show unit-level staffing | True | [CANY dashboard](https://www.correctionalassociation.org/data/dashboard-staffing) |
| 8.7 million overtime hours, $708.9M, nearly 44% of state agencies' overtime | True | O (43.6%) |
| DOCCS workforce 22,866 to 20,144 | True | O |
| Average overtime 432 hours, up 32.7%; average includes those with none | True | O |
| Comptroller: figures affected by the strike | True | O |
| DOCCS acknowledged strike and departures | True | S |

### Strike, recruiting and national figures

| Claim | Verdict | Evidence |
|---|---|---|
| Three-week strike broke a ban on strikes by "most" public employees | Mostly true | Ban covers all |
| More than 2,000 fired; Guard deployed | True | [AP/Fortune](https://www.fortune.com/2025/03/11/national-guard-new-york-prisons-state-fires-2000-guards-illegal-22-day-strike/); omits that the Guard stayed |
| Pay-grade raise, $5,000 differential, $3,000 bonus in two parts | True | R |
| Minimum age 18, no residency rule, limits on under-21s | True | R |
| Regional hiring, advanced placement, retention bonuses | True | R |
| Pay starts at $66,365 | True | R |
| US incarceration rate down 28% from 2007 to 2023 | True | [BJS 2007](https://bjs.ojp.gov/content/pub/pdf/pim07.pdf): 762; [BJS 2023](https://bjs.ojp.gov/document/cpus23st.pdf): 550 per 100,000 |
| Inflation-adjusted corrections spending fell less than 2% | **Unsupported** | My CPI-U recompute is +1.6% ($68.1B in 2007, $69.2B in 2023, 2007 dollars; [2007 table](https://www2.census.gov/library/publications/2010/compendia/statab/130ed/tables/stlocgov.pdf)). Essentially flat, sign unresolved |

### The research review

| Claim | Verdict | Evidence |
|---|---|---|
| Admission rate could fall by more than half in 20 years | True (a projection) | A: a further 50%; J: 58% |
| Younger generations offend and are imprisoned less | True | A |
| Authors and affiliations | True | A |
| Admissions at ages 18 to 30 down 53% since 2000 | True | U |
| Bushway quote, "The generation that filled our prisons is aging out..." | True | U, verbatim |
| Imprisonment can fall even with tough sentencing laws | True | A |
| National Corrections Reporting Program data through 2023, birth-cohort method | True | A, U |
| "Conservative" model: 58% cut by 2043 | True, weakly | Only J for 58%; "conservative" label and 2043 unconfirmed |
| These are not forecasts of New York's population or costs | True | A, J |
| Researchers acknowledge uncertainty | True, weakly | Rests only on the abstract's "at least for the near future" qualifier |
| 16 of 19 states predict growth; none account for generations | True | U for the counts; "over five years" unconfirmed |
| Lifetime risk 18% vs 33% | Mostly true | Risk by age 38 |
| Recommendation: build generational change into forecasts | True | J, U |
| Youth offending down in police records and self-reports | Unsupported | Paper not readable |
| Change reaches adult prisons later than juvenile ones | Unsupported | Paper not readable |
| Causes of generational change unsettled; competing explanations | Unsupported | Paper not readable |
| Optimistic model: 75% reduction | Unsupported | Paper not readable |
| Lowest rate since 1978, by 2035 | Unsupported | A says only "levels last seen in the 1970s" |
| Budgets and buildings persist; political resistance to closures | Unsupported | J is consistent on budgets only |
| NY capacity cuts lagged; footnote on the strike | Unsupported | Paper not readable |
| Reassess risk tools; redirect savings | Unsupported | Paper not readable |

### Union claims

| Claim | Verdict | Evidence |
|---|---|---|
| Mandatory overtime hurts retention; some retired or resigned | Unsupported | He said it ("many"), but no exit data was found [S] |
| "Our members are without a work-life balance due to mandated overtime" | Unsupported (the causal content; the quote is verbatim) | No data on mandated hours [S, O] |

## The 11 unconfirmed claims

- **9** are details of the Annual Review of Criminology paper (spending, youth offending, juvenile vs adult timing, causes, 75%, 1978/2035, budgets and resistance, capacity and footnote, recommendations). The publisher refused the full text (HTTP 403) and the archive holds only the abstract.
- **2** are the union president's causal statements, because no exit or mandated-overtime data was found.

"Unsupported" means not verified, not shown false.
