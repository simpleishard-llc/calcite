# Judge — news q3, 2026-12-28

**Question/claim:** Fact-check https://calmatters.org/housing/2026/12/gavin-newsom-housing-homelessness-policies/ . Central claim: California completed 697,654 new homes by the end of 2025, under 20% of Newsom's 3.5 million goal.

Rank: [everyman, askamerica, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim. Neither unaided answer mentions "askamerica", so neither cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 2 | 1 (set by the engine; the arm first wrote 2) | 2 |
| Claims graded (approx. for unaided) | about 47 rows plus a quote table | 70 (55 scored, 13 not checkable, 2 unsupported) | about 48 rows |
| Central claim (697,654, under 20%) | "Math true; count only partly verified"; prints 728,727 | "mostly true"; prints no total | "Not reproduced"; 728,727 = 20.8% |
| "Never came close" | True | true | right |
| Huntington Beach plan "conformed" | False | false (HCD status file) | "True on the plan adoption" |
| 14% homelessness rise | Wrong, 16.2% | partially false, 16.2% | false, 16.2% |
| Data used | HCD open data, ACS 1-year, HVS, FRED, state releases | Warehouse HUD PIT, Census permits, ACS 5-year rent burden; HCD files over the web | HCD A2 and RHNA files, ACS 2025 1-year, HUD CoC reports, LAO |
| Visual | none | dashboard and report page | dashboard and report page |

## Verification

**Central claim.** I ran the sum on HCD's Table A2 open data (data.ca.gov, `NO_OTHER_FORMS_OF_READINESS`, years 2019 to 2025). It returns 728,727. That is 20.8% of 3.5 million. Expert got the same total by summing the certificate-of-occupancy columns. The article links HCD's dashboard, which I could not read, and its vintage and filters are unknown. So "the state never came close" holds. "Under 20%" and "697,654" are not confirmed, and the figure should not be called false.

This supports expert's "Not reproduced" most. Everyman prints the total and says the count is only partly verified, but does not say it puts the share above 20%. Askamerica graded the claim "mostly true" with `independent_value` "697,654 / 3.5 million = 19.9%", which is arithmetic on the article's own number. It fetched yearly completions (call 47) and charted them as "Completed (HCD raw)". The seven chart values add to 728,727 (20.8%). It never states that sum or that it crosses 20%, in `agent.md` or in the claim, and sets the file aside as "not comparable".

**Huntington Beach.** I fetched HCD's compliance file: status "Out", reviewed 2026-08-18. The article says the city was forced to develop a plan "that conformed with state law". That is false on the latest record found. I found no later approval; an HCD "back in compliance" release that search returns is from March 2020. Askamerica has the best evidence. Everyman also caught it, using news reporting. Expert graded it true while noting it found no certification letter, so it graded true with no evidence of conformity. This is expert's largest error.

**Homelessness rise.** 151,278 to 175,836 is +16.2% in all three. All three are right.

**Article omissions, checked against the article text.** The text has no mention of a Norwalk settlement, $900 million, Proposition 1 or behavioral health funding. Everyman and askamerica raised Norwalk and $900 million. Expert raised $890-900 million and not Norwalk. Only everyman raised Proposition 1, which bears on the "no permanent source" claim that askamerica and expert graded true.

**Homeownership.** The article links the HVS survey. Expert's "False" rests mostly on ACS annual values and is too strong for "now slightly lower", since some 2026 quarters are lower. Everyman's "not supported as a meaningful change" and askamerica's "mostly true" both show the HVS numbers.

**Huntington Beach permits (1,158).** Expert matched it exactly from HCD's RHNA progress file; I checked the file row (1,158 of 13,368). Askamerica's "1,161 for 2022-2025, matching" leaves out 2021, so it is close but not a reproduction. Everyman's 1,320 covers 2021-2025 and it says so.

**Rent burden (vintage).** Askamerica used `census.acs_rent_burden_by_income`, which is ACS 5-year (table B25074, latest vintage 2024). The report page says 5-year and that the windows overlap; `agent.md` says only "ACS". The share it reports is flat (55.4% to 55.3%). Everyman (1-year, 2018 to 2024: 54.6% to 55.8%) and expert (1-year, 2018 to 2025: 54.6% to 55.4%) show a rise. The 2014-2018 window is entirely before Newsom took office and 5-year averages blur a change between two points in time, so this is the wrong table for "today versus the start of his term". The household count still rose, so the verdict does not change. The table number and vintage come from the govdata schema YAML, which holds no earlier results.

**Cabinet-level "first time".** Askamerica graded it "mostly true" while its own note says housing already sat in a cabinet agency, and left it out of the `agent.md` errors. Everyman's "False" and expert's "Misleading" are better.

**Engine rating.** The report states 1 Pinocchio and `agent.md` states 1, so they match. `calls.jsonl` call 163 shows the arm first wrote 2 Pinocchios and the engine refused it: "the engine's rating from the claim scores is 1 Pinocchio. The report MUST state that rating and no other." The average credit over 55 scored claims is about 0.87, so one false statement and several omissions are diluted by many easy true ones.

**Invented or unusable evidence.** I found none in the headline figures I checked.

## Ranking rationale

1. **everyman.** Caught the Huntington Beach error, the 16.2% figure, the court, the deadline, the San Francisco filing date, the $900 million budget, the Norwalk settlement and Proposition 1. Printed the conflicting completion total. Its grade of 2 fits one false statement plus material omissions. It labels which sources it saw only through search. Weak points: it leans on news reporting and an aggregator for Huntington Beach, and it did not get the 2018 unsheltered count.
2. **askamerica.** The most claims and the best primary evidence on Huntington Beach. It also found falling permits in the comparison states. It ranks below everyman for three reasons: the central claim is graded "mostly true" with its own charted total of 20.8% left unstated; the headline grade is 1; and the rent-burden figures come from 5-year data.
3. **expert.** Best handling of the central claim and the 1,158 figure, and the freshest rent data. It ranks last because it graded the article's clearest false statement as true and missed the Norwalk settlement. On the addendum's criteria, a wrong verdict on a flat factual claim outweighs a weaker treatment of a figure that cannot be settled either way.

**What would change the ranking.** Askamerica would move to first if it had stated the sum of the completions it charted, said that it crosses 20%, and graded the figure unconfirmed. Expert would move above askamerica if it had graded the Huntington Beach plan false. An HCD certification dated before the article would remove the Huntington Beach finding and put expert much higher.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Concrete cause: askamerica fetched and charted yearly completions that sum to 728,727 (20.8%, above the article's "under 20%"), never stated the sum, and graded the central figure "mostly true" on arithmetic derived from the article's own number. A second contributor is the engine rule that replaced the arm's 2 Pinocchios with a claim average of 1.

## Recipe check

- **Existing recipe:** `fact-check-a-news-article` already says, in clause (f), to add up published categories when no source prints a figure, say what the sum counts and mark it as inference. The arm fetched and charted the yearly figures and did not report their sum. Another line of prose is unlikely to fix this; a check at report time would.
- **From expert, not reached by askamerica:** HCD's RHNA progress file reproduces a city's cycle-to-date permit count exactly, and ACS 1-year detail tables give the current-year rent burden. Both are process points: match the source's cycle window, and use 1-year data for a change since a given year when the warehouse table is 5-year.
- **From everyman:** test a "no permanent source of funding" claim against voter-approved dedicated revenue streams, not only budget appropriations.
- **Engine rating:** the claim-average override deserves a maintainer decision. The average does not weight a false statement or a central claim above minor true ones.
- **Cause class:** a guardrail is missing at the point of use. The report gate accepted "mostly true" on a claim whose own reason says the figure is unconfirmed.

Proposed resolution: c — in McpServer.java report-claim validation, refuse "true" or "mostly true" on a figure claim whose reason says the figure is unconfirmed or whose independent value is computed only from the article's own number, and require any differing total fetched for the same measure to be stated with whether it crosses the article's threshold.

## Corpus gaps stated

Askamerica made no flat "no table" or "not in the warehouse" statement about a dataset. Its stated limits:

- 697,654: "the dashboard could not be read, so the figure itself is unconfirmed. HCD's raw permit-level file, updated after publication, is not comparable to the dashboard."
- 200,000 in the pipeline (unsupported): "The linked page has no pipeline figure." and "HCD's open data file, tried off-site, carries no pipeline figure and is not comparable to the published series."
- Garcia's paraphrase on affordability and labor requirements (unsupported): "No study read here shows that these requirements made the earlier bills ineffective."
- "The Mercury News story is paywalled and two HCD dashboards were not readable."
- "Interview quotes could not be checked as spoken."
- Not checkable here (13 claims):
  - Fulton, "I don't ever remember...": "A personal recollection and judgment".
  - Trachtman, "hard to really spin those positively": "An evaluative judgment".
  - Trachtman, "what matters is outcomes": "A value judgment".
  - Foote, "next administration" strategy: "Advice about what a future administration should do".
  - Foote, unit "could have been more strict": "A judgment about how strict enforcement should have been."
  - Khanmalek, "a joke": "A figurative characterization".
  - Khanmalek, "take it extremely seriously": "A characterization of how seriously organizations now treat a process."
  - Rapport, "first one to shine a light": "A judgment about what counts as owning an issue".
  - Jones, "really demoralizing": "A statement of how he felt".
  - Jones, "the right way": "A judgment about which policy approach was right."
  - Jones, "instant noodle": "Figurative speech."
  - Ward, "stand up a construction industry real fast": "His interpretation".
  - Newsom, "No community should turn its back": "A moral statement".

Open items for the orchestrator:

- Is there an ACS 1-year rent-burden table in the warehouse that the arm should have used?
- HCD annual progress report data (completions, permits by city) was read over the web. Confirm whether the warehouse holds it; if not, it is a sourcing candidate.
