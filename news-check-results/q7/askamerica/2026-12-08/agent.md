**The Hill article's claims about Dow's 1,4-dioxane release into the Mississippi River are biased and partly false; 1 claim could not be confirmed.**

**Rating: 2 Pinocchios** (unchanged after regrouping).

Regrouping: the White House quote ("President Trump recognizes that overly restrictive environmental regulations...") and both Dow statements are now `subject_claims` with `speaker` set to "White House" and "Dow Chemical". Verdicts are unchanged except one correction explained below. The session had restarted, so I re-fetched all sources and re-ran the key queries before rebuilding the report.

Note: thehill.com returned HTTP 403. Claims were extracted from The Hill's AMP copy, which loaded. The underlying Floodlight, Guardian, Yale, Yale E360 and White House pages were read directly.

## Verdict
The core story holds. Floodlight and the Guardian report that Union Carbide/Dow's St. Charles (Hahnville, LA) plant released a record amount of 1,4-dioxane in 2024. The Hill's headline and lede put the record in the wrong place, and its wording about the river is garbled.

## Warehouse check (environment.tri_releases, EPA TRI, 2024, pounds; re-run this session)
- Union Carbide St. Charles: air 55,557 fugitive + 6,367 stack = 61,924; river (water) 25,651; total 87,575 lb, about 43.8 short tons.
- Air: the highest of any facility in TRI 2008-2024. The next largest is Eastman, TN, 2011, at 32,736 lb.
- Water: APG Polytech WV (44,406 lb), Eastman TN (33,440) and Alpek SC (29,684) all exceed 25,651. This matches Floodlight's "only three other facilities".

## Claims
1. Central: "record amount of toxic chemical waste into the Mississippi River". **Partially false.** The record is for air. The river got 25,651 lb and at least three facilities have exceeded that.
2. "Illegally polluted the river with over 40 tons ... after pouring it into the air". **Mostly false.** The 40-plus tons is the air and river combined. About 12.8 tons went to the river.
3. "Largest discharge ... in nearly 30 years". **Mostly true.** It holds for air in a single year. Floodlight says three facilities have released more to water since 1999.
4. "Dow reported ... at the time". **Mostly true.** EPA inspectors spotted the vapor cloud in September 2024. More than a month passed before Dow tested, then about two weeks of "validating" before notification.
5. More than 40 states have 1,4-dioxane water rules and Louisiana does not. **True.** The Guardian says the same.
6. Dow Chemical statement (subject claim): internal sampling for an air permit renewal found the problem. **Mostly true.** Floodlight and the Guardian quote the same statement and add that EPA's camera detected the cloud first.
7. Dow Chemical statement (subject claim): "We made all required notifications...". **Mostly true.** The timeline shows delays, and the release was not logged as an emergency.
8. Animal studies, liver and kidney cancer, and detergent byproduct. **True.** The Yale FAQ was read directly.
9. Dow and Union Carbide among the exempted companies. **True.** The July 17, 2025 proclamation Annex I lists Hahnville. The exemption concerns the HON chemical rule, not the 2024 release.
10. "About 50 polluters ... 96 percent". **Mostly true. This is the one correction.** Yale E360 reports EPA's estimate that the HON rule would cut cancer risk in communities near HON plants by 96 percent, and that exemptions went to more than 50 facilities. The "within 6 miles" detail was not verified. The 96 percent is EPA's estimate of the benefit forgone, not a measured outcome.
11. "Over 100 companies" exempted. **Unsupported.** The Hill's linked page returned 403. The AOL syndicated copy returned 404.
12. White House quote (subject claim, speaker White House). **Unsupported.** The linked July 2025 proclamation page was read in full and the phrase "overly restrictive" is not on it. It may be in a sibling proclamation or fact sheet not fetched.

## Misleading framing
- The headline "record toxins into the Mississippi River" turns an air record into a river record.
- The piece pairs the incident with the 2025 HON exemption. It does not say the exemption is a different rule from the one at issue in the 2024 release.
- It omits that neither EPA nor LDEQ has fined Dow for the release, that EPA cited 14 Clean Air Act violations, and that LDEQ raised Dow's permitted air limit.

Report: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q7/askamerica/2026-12-08/report.html

Sources: environment.tri_releases (EPA TRI); https://floodlightnews.org/dow-dioxane-mississippi-river-louisiana/; https://www.theguardian.com/environment/2026/dec/07/dow-chemical-cancer-causing-toxins-mississippi-river-louisiana; https://ysph.yale.edu/superfund-research-center/resources/faq-14-dioxane/; https://e360.yale.edu/features/hon-rule; https://www.whitehouse.gov/presidential-actions/2025/07/regulatory-relief-for-certain-stationary-sources-to-promote-american-chemical-manufacturing-security/
