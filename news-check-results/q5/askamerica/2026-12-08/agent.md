# The Fox News article's claims about Memphis crime and the Memphis Safe Task Force are mostly accurate.

**Rating: 1 Pinocchio.** Article: https://www.foxnews.com/us/memphis-track-lowest-crime-rate-25-years-trumps-task-force-tops-15k-arrests-wh-says (fetched directly, no block). Report: http://127.0.0.1:62853/a/0756e61fed40f9a6ec00b543bc600291.html (saved copy /Users/kennethstott/.askamerica/reports/20261208-074850-the-fox-news-article-s-claims-about-memp.html). Scores describe this article only.

## Answer
The piece relays White House figures faithfully, and the direction and rough size hold against FBI Return A data for Memphis PD (warehouse table crime.cde_reta, ori TNMPD00). Several category drops are larger than the FBI data show, the December arrest and seizure totals have no source I could find, and the framing credits the task force for a decline that began before it.

## Warehouse results (Return A, Memphis PD)
- Part I offenses: 2024 57,744; 2025 41,352 (-28.4%; claimed 28%, matches). 2025 is the lowest in the series, which starts in 1985 (the prior low was 51,033 in 1999). So "lowest in 25 years" is true and understated, though it is a count, not a rate.
- Murders: 189 in 2025, first year under 200 since 2019 (196). True.
- Jan-Oct 2026 vs Jan-Oct 2025 (Nov 2026 is partial and excluded): overall -31.2% (claimed 36%); murder -25% (claimed 35%); robbery -39% (43%); aggravated assault -21% (26%); burglary -27% (27%, matches); vehicle theft -51% (57%); larceny -31%.
- 2025 vs 2024 by category: robbery -31.0% (claimed 31%, matches); aggravated assault -26.4% (claimed 22%); murder -24.7% (26%); burglary -22.9% (21%).
- The article's category percentages match the White House Sept 15, 2026 release and the MPD figures in Fox's companion article (MVT -64%, robbery -45%, homicide -36%, burglary -28%). Return A may differ from MPD's own counts. Shootings and shoplifting are not Return A categories and were not tested.

## Claim grades
1. Central claim, "on track for lowest crime rate in 25 years": mostly true.
2. Fewer than 200 murders in 2025, first since 2019: true.
3. Overall crime -36% year over year under the task force (White House): mostly true. Return A shows -31%.
4. More than 15,000 arrests and 2,400 firearms: unsupported. The Marshals reported 12,105 arrests and 2,066 firearms on Aug 26, 2026. The White House said 12,747 and 2,160 on Sept 15. The December totals are plausible at that pace but no source states them, and 2,400 is also the D.C. task force's firearm total.
5. 162 homicide arrests, 1,500+ drug arrests, 1,600+ gang members, 201 missing children found: unsupported. Aug 26 Marshals figures were 122, 1,312, 1,327 and 186.
6. 2026 category drops (auto theft 57%, robbery 43%, shoplifting 44%, murder 35%, burglary 27%, aggravated assault 26%): true as a relay of the White House and MPD figures. FBI data show smaller drops for murder, aggravated assault, vehicle theft and robbery.
7. 2025 vs 2024 drops (28/40/31/26/22/21/17%): mostly true. Aggravated assault, murder and burglary differ by 2-4 points from Return A.
8. Officials attributed the gains to local-federal collaboration: mostly true as reported, but causality is not established.
9. D.C. figures (46 homicide suspects, 2,400+ firearms, 32 missing children): true as a relay of the White House release, per Fox's own D.C. article. This proves fidelity only.

## Misleading framing
- The decline pre-dates the task force. Jan-Aug 2025 was already 22% below Jan-Aug 2024 (30,813 vs 39,637). Vehicle theft peaked in 2023.
- The 2026 year-over-year drop is mostly a step change in Sept 2025. For Sept-Oct, when the task force operated in both years, the decline was only about 9% (5,124 vs 5,628). A before/after comparison cannot isolate the task force.
- The piece carries no dissent. A search surfaced NPR reporting that many task-force immigration arrests lacked criminal convictions; I did not re-verify it.
- "Lowest in 25 years" is an on-pace projection for a partial year.

## Method and caveats
- Warehouse first: crime.cde_reta, queried for 1985-2026.
- Independent sources read: White House release (Sept 15, 2026), U.S. Marshals releases (Aug 26 and Sept 1, 2026), Fox's D.C. and Memphis companion articles, and the other links in the article.
- Not found: any source stating the December totals.
- Not verified: AG Blanche's quote. Search confirmed his Oct 2026 Memphis roundtable and the "25-year low" statement, but I did not read a transcript.
- The engine set the rating at 1 Pinocchio from the claim scores. My own judgment would have been closer to 2 on the framing alone.
