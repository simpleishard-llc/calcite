# Judge — news story q9, 2026-12-29

**Question/claim:** Fact-check "The Exploitation Gap Is Widening — What 2027 Likely Holds" (Cisco Blogs, Jason Maynard, December 22, 2026), https://blogs.cisco.com/security/the-exploitation-gap-is-widening. Grade it on the 0-4 Pinocchio scale and flag anything materially misleading.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: OK for everyman and expert; askamerica was given the product's own news prompt verbatim. Neither everyman's nor expert's answer mentions askamerica or cites askamerica.ai.

Models: all three arms Sonnet 5.6; judge Opus 5.6.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 1 | 1 |
| Claims listed | 24 rows; 20 graded on fact, 4 marked opinion, not rated or not checkable | 28; 26 graded, 2 not checkable | 24; 23 graded, 1 not checkable |
| KEV source and vintage | NVD KEV-date filter through Dec 29, plus a CISA alert | `cyber_vuln.kev_catalog` through Dec 23 | CISA feed 2026.12.28, plus CISA's Dec 16 release |
| 366 through mid-December | True as of Dec 16 | True (364 by Dec 16, 367 by Dec 17) | True (exactly 366 in the Dec 16 release) |
| CVEs through Dec 12 | 117,211 without rejected records | 120,342; 12,146 critical; 47,530 high | 120,342; severity split "not checkable here" |
| "Zero-day" label | Partly wrong | Partially false | False |
| "Gap is widening" (headline) | Not graded as a row; says the data do not show it for 2026 | Mostly true; remediation data end October 2025 | Not graded as a row |
| "Impact rising faster than the catalog count" | Unsupported | Mostly true, but overreaching | Unsupported |
| Article's four charts | Could not read | Could not read | Read and graded |
| Visual | None | Board with 3 charts and a stat card | Board with 6 panels |

## Verification

**KEV counts.** I recounted CISA's live feed (catalog 2026.12.28, 1,870 entries).

- By year: 311, 555, 187, 186, 245, 386. All three arms agree with this for the years they give.
- 2026 to date: 342 by Dec 15, 364 by Dec 16, 367 by Dec 17, 383 by Dec 23, 386 by Dec 28. Every askamerica count matches.
- Expert explains the gap between 366 and 364: two Dec 4 entries were later removed. Those two CVEs are absent from today's feed, which fits. NVD still carries a KEV date for the one I checked, CVE-2026-80325.
- That also explains everyman's 344 by Dec 15 and 388 to date. Its NVD filter appears to count the removed entries, so its totals run 2 above CISA's file. Everyman does not note this.
- 2022 backfill: 412 of 555 have CVE years of 2020 or earlier (askamerica) and 464 are before 2022 (expert). Both are right.

**Central claim.** The headline says the gap is widening. The body rests this on "real-world impact rising faster than the catalog count alone."

- Verizon's release confirms 31% and "first time" in 19 years, on 2025 data. IBM's release confirms the 56% rise, for March 2025 to February 2026, and says the attacks were mostly deepfakes and AI-enabled malware.
- The fair test compares each figure with KEV growth over the same months. I recounted those windows from CISA's feed: 177 to 252 in Verizon's window (+42%) and 197 to 249 in IBM's (+26%). Both match askamerica exactly.
- So Verizon's share (+55%) and IBM's measure (+56%) did rise faster than KEV over their own periods. Mandiant's exploit share did not (33% to 32%). IBM's measure is not about exploitation, and shares are being compared with counts.
- This supports askamerica's finding: partly borne out, and overreaching. "Mostly true" is a lenient label for it. "Unsupported" is also a fair label, given the weak comparison.
- Expert's stated reason is wrong. It says the cited measures "are not faster in a matching window," but it set 2025 breach data against 2026 KEV growth (+58%). Its board does say "Windows differ." In the matching windows, two of the three were faster.
- Everyman makes the same 2026 comparison but says the periods are not comparable. That is accurate.

**Zero-day.** Microsoft's record shows release on Dec 8 and evidence of attacks "as of 12/9/2026". Talos says Microsoft had not detected exploitation at publication. All three arms caught the error. Expert's plain "False" is the clearest grade. Askamerica's "partially false" is softer, though its text says it was not a zero-day.

**Severity split.** Askamerica got 12,146 critical and 47,530 high, within about 2% of the article, using CVSS 3.1 and then 4.0. I cannot rerun this query. Expert called the split not checkable after trying only NVD's own-score filter (2,301 / 6,005). That was a usable test missed.

**Charts.** I viewed two of the article's images. The 2027 bar of 520 is labeled "illustrative (~30% growth...)... Not a forecast." The impact chart puts percentages and days on one axis, with ransomware "~40-60%" drawn at 50. Expert describes both correctly. The other two arms missed the ransomware and 520 claims, and both said they could not read the images.

**Omitted context.** Everyman found that Cisco's own Talos report has CVEs up 105% but KEV additions up 37%. I confirmed both figures. Askamerica makes a similar point from its own data: KEV additions per 100 CVEs fell from about 0.49 to 0.30. Those two figures use CVE counts "as loaded".

**Grade match.** Askamerica's `report.html` and `agent.md` both say 1 Pinocchio. The engine scored honesty 88/100 ("mostly honest") and bias +88 ("very biased"). No mismatch. `claims.json` holds 28 claims: 19 true, 6 mostly true, 1 partially false, 2 not checkable.

**Vintage.** Askamerica's KEV table stops at Dec 23, five days behind the feed. It says so and changes no verdict. It read the feed's total of 1,870 and gave about 386 in `claims.json`. I found no wrong-table pick and no fabricated figure in any arm.

## Ranking rationale

1. **askamerica.** It ran the only correct matched-period test of the article's main synthesis. It read the full Verizon report and gave data years for each source. It tested the severity split and graded the headline itself. Its weak points are the lenient "mostly true" on the synthesis line, the soft zero-day grade, and the unread charts.
2. **expert.** It has the best chart coverage, the exact 366 match and a useful check that the 2026 rise is not backfill. It loses first place on the synthesis line, where its stated reason fails in the matching windows. It also marked a testable figure not checkable. The margin is narrow.
3. **everyman.** Its verdicts are sound and its Talos finding is valuable. It leaned on secondary coverage for the remediation, 2022 and 2024 figures and did not open the Verizon report. It has no visual, did not read the charts, and its KEV totals run 2 high.

**What would change the ranking:** Expert would lead if chart coverage counted for more than the matched-window test, or if askamerica's "mostly true" were read without its "overreaching" note. A failed rerun of askamerica's severity query would also narrow the gap.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Matched windows (askamerica's own pattern).** When a piece says one series rises faster than another, recompute the countable series over each cited report's own data period. `fact-check-a-news-article` covers same-period tests for partial-year figures. I found no rule there for this cross-source case. Broaden it: take each report's data period, count `cyber_vuln.kev_catalog` by `date_added` for that period and the one before, and compare growth rates. State when a share is set beside a count.
- **Chart images (expert's pattern).** Claims that appear only in an article's images were missed. The same recipe covers charts with a data file, not flat images. Askamerica fetched all four images and could not read them, so this needs a tool that returns the image or its text. A recipe step alone will not fix it.
- **Publisher's own research (everyman's pattern).** Search the publisher's own research arm for a finding that cuts against the piece. This is a small addition to the same recipe.
- **Removed KEV entries.** The current catalog drops withdrawn entries, so a past count can differ by a few from the figure printed at the time. Say so when a dated count is slightly off.

Proposed resolution: d — askamerica ranked first, so no loss needs fixing; the matched-window step and image reading are optional improvements.

## Corpus gaps stated

- Verizon, Mandiant, CrowdStrike, IBM and agentic-framework claims: "Checked against primary sources, because the warehouse does not hold these measures."
- "AI is an accelerant, not a new technique": "Not checkable", reason "Opinion". `claims.json`: "A judgment about how to characterize AI's role, which no measurement settles."
- "Containment window shorter than response processes were built for": "Not checkable", reason "Opinion". `claims.json`: "A judgment about what response processes were designed for, with no measurable standard."
- Access limits, not warehouse gaps: "The four chart images in the article could not be read." and, for the cvetodo page, "its December 12 snapshot could not be retrieved."
