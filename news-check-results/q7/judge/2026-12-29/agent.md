# Judge — news story q7, 2026-12-29

**Question/claim:** Fact-check the Daily Inter Lake story of Dec. 27, 2026, "Glacier National Park continues to seek ways to manage mounting visitation challenges". Central claim: about 3.4 million people visited in January-October 2026, above the 2017 full-year record of 3.3 million.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim.
Models: all three arms Sonnet 5.6; judge Opus 5.6.
Neither unaided arm cites askamerica.ai. A search of both answers and expert's report for "askamerica" found nothing.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Overall grade | 2 Pinocchios | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 47, plus a table of 9 quotes | 47 | 50, quotes included |
| Central claim | Mostly true (visits, not unique people) | True | True |
| Visit data | Press reports; the NPS viewer returned no numbers | `lands.nps_visitation` through 2025; press for 2026 | NPS statistics API through 2025; press for 2026 |
| Jan-Oct 2026 vs 2017 full year | 3,440,206 vs 3,305,512 | same | same |
| September 2026 vs 2017 | 643,543 vs 389,137, 1.65 times: False | same figures: Partially false | same figures: False |
| Sept. 7 shuttle quote | Error missed; "not checkable here" | Partially false | False |
| Avalanche Creek omission | Caught, main finding | Caught, in framing | Caught |
| Many Glacier rebound | Missed | Caught | Missed |
| Visual | None | Two bar panels | Six tiles and five panels |

## Verification

**Central claim.** The NPS statistics API gives 3,305,512 for 2017. Flathead Beacon (Nov. 30) gives 3,440,206 preliminary visits for January-October 2026. The claim holds. All three verdicts are supported. The 2026 figure is NPS data relayed by the press; the API has no 2026 rows according to expert.

**September.** The API gives 389,137 for September 2017. Flathead Beacon gives 643,543 for September 2026. The ratio is 1.654. "Nearly double" is wrong, and all three arms say so. All three name the 2017 fire.

**Sept. 7 quote.** The NPS release of Sept. 6 says shuttles would not run on Sept. 7, and that the alpine road would close at 5 p.m. on Sept. 6. This supports askamerica and expert. Everyman filed the quote as not checkable, though that release was public.
The reopening date has a conflict. The NPS release is dated Sept. 9 and says "this afternoon". Hungry Horse News says 2 p.m. Sept. 8, and KPAX says Tuesday, which was Sept. 8. NBC Montana says the road was open at 8 a.m. on Sept. 7. Askamerica states the date conflict in its answer. Expert's answer gives Sept. 8 and lists the NPS release as "dated Sept. 9" only in its sources.

**Avalanche Creek.** The NPS release of Dec. 18 says 2027 shuttles "will not stop at Avalanche Creek". All three are right about the omission.

**Many Glacier.** Flathead Beacon gives 393,292 visits, up 236,542, with the 2025 Swiftcurrent closure as the main reason. The API gives 3,086,857 for January-October 2025, so the parkwide gain is 353,349. The share is 67%. Askamerica's "about two-thirds" is right.

**Bison grant.** The application PDF, page 3, lists a free-roaming herd as a 12-month outcome. Askamerica opened it and graded the claim true. Everyman said it could not access the proposal. Expert said the proposal "is not public", which is wrong.

**Anderson's career.** The NPS podcast feed describes her as acting chief ranger at Glacier in April 2024. Askamerica and everyman found this. Expert graded the 2024 role "Unconfirmed".

**Permits.** NPS says 1,200-1,300 on most days, an average of 1,269, and about 100 an hour. Expert is right that 1,300 is not a documented peak. Its "False" for "more than 100" against "about 100" is harsh; the other two say mostly true. Askamerica graded the 1,300 claim plain true and did not raise the peak-versus-typical point.

**Summer record.** Expert's January-August gap of 5.4% below 2017 checks out (2,651,604 vs 2,803,044). Askamerica makes the same point with January-July. Everyman stopped at "not checkable here", although monthly NPS data settles much of it.

**Engine rating.** `report.html` says "Overall: 1 Pinocchio". `agent.md` says 1 Pinocchio. No mismatch. `claims.json` holds 47 claims: 23 true, 10 mostly true, 2 partially false, 6 unsupported, 6 not checkable here. The headline says 3 claims could not be confirmed, while six are graded unsupported. The answer explains that the headline counts only the reporter's own claims, but a reader of the headline alone gets the lower number.

**Vintage.** `lands.nps_visitation` ends in 2025, as does the API according to expert. No stale or wrong table was used.

## Ranking rationale

1. **askamerica.** It has the right central verdict and catches both factual errors. It alone found the Many Glacier rebound, which explains most of the gain over 2025. It alone settled the 12-month bison outcome from the primary document. It reports conflicting evidence on Sept. 7. It grades the unpublished trail and early-entry claims unsupported. Weak points: the 1 Pinocchio grade is lenient given two factual errors and several omissions, the headline undercounts unconfirmed claims, and calling a 2027 bison release "mostly true" is generous when no date exists.
2. **expert.** It has the clearest lead and the best visual, and it catches both errors. Its 2 Pinocchios is easier to defend than askamerica's 1. It places second because it left findable facts unconfirmed (the 2024 role, the 13 rangers), said a public grant application was not public, and missed Many Glacier. It also graded "crowding was evident once the plan ended" mostly true while noting that no daily counts exist.
3. **everyman.** Its September and Avalanche Creek findings are correct and well explained, and its suggested corrections are useful. It missed the Sept. 7 error, the storm closure and Many Glacier. Several rows rest on search summaries, which it admits. It has no visual.

**What would change the ranking.** The gap between first and second is small. If the overall grade were weighted above claim-level evidence, expert would lead. Proof that shuttles did run on Sept. 7 would remove a finding from both top arms and help everyman.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- `fact-check-a-news-article` covers this item and was served. Its step on testing a change against a second base period fits the September comparison, and askamerica applied it.
- Expert did one thing askamerica did not: it separated a season average from a claimed peak (1,269 a day against "at the summer's height"). A short addition to the same recipe would cover it: when a piece calls a figure a peak, check whether the source gives it as an average, a typical range or a maximum, and put any difference in `inaccuracy`.
- For park visitation, the warehouse method is `lands.nps_visitation` filtered on `unit_code`, summed over the same `visit_month` span in every year. Known trap: the table can end before the claim year, so the current year must come from the agency's preliminary count and be labelled so.
- No new recipe is needed. askamerica is #1, so no loss cause applies.

Proposed resolution: d — askamerica ranked first, so no fix is required; the average-versus-peak check is an optional addition to `fact-check-a-news-article`.

## Corpus gaps stated

- "No warehouse table covers the rest, which was checked against NPS releases and other outside sources." (everything except visitation history)
- `lands.nps_visitation`: "observed through 2025"; "table ends 2025". The 2026 months came from press reports of preliminary NPS counts.
- Six claims graded "not checkable here", all marked as opinion, not as missing data: the tension between popularity and ecosystems (Lundstrum); enjoyment depends on conservation (Lundstrum); "That's the dream" (Roemer); "giving visitors choices" (Roemer); "save something in reserve" (Roemer); "best shot at testing my skills" (Anderson).
- Graded "unsupported" for lack of published counts: entries before 6 a.m. ("no counts were published"); Highline and Hidden Lake use ("No trail counts published in the releases read"); Sept. 8 congestion ("No daily counts found").
