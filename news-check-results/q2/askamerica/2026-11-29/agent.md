**The ProPublica article's claims about ectopic pregnancy deaths, abortion-ban states and federal inaction are balanced and mostly accurate; 4 claims could not be confirmed.**

Rating: **1 Pinocchio**.

Local report: http://127.0.0.1:51278/a/8b3c0a1b06ff154844be0aa6e08c68ab.html (saved at /Users/kennethstott/.askamerica/reports/20261129-062146-the-propublica-article-s-claims-about-ec.html; report_id 20261129-062146-the-propublica-article-s-claims-about-ec)

Article: https://www.propublica.org/article/ectopic-pregnancy-data-analysis (Agnel Philip, Dispatches newsletter, 2026-11-25). It is a methods note on the main story at https://www.propublica.org/article/ectopic-pregnancy-deaths-doubled-analysis. I fetched both.

## Central claim: mostly true
The article says about 200 women died after ectopic pregnancies in 2020-25, nearly twice the prior six years. The main story's methodology gives 196 vs 106, which is 1.85x. The count uses any-mention ICD-10 O00 in CDC WONDER.

The warehouse has only a national underlying-cause proxy, ICD-10 O00-O07, which is broader than ectopic. It shows 143 deaths in 2014-19 and 197 in 2020-24. That is 23.8 vs 39.4 per year, or 1.65x. The direction matches, and the exact figures could not be reproduced.

Warehouse births fall from 3.95M in 2016 to 3.61M in 2025, so a rate increase would be somewhat larger than the count increase.

## Misleading framing
- **Timing.** The article says deaths "nearly doubled after abortion bans came into effect." The national series (O00-O07) runs 27 in 2020, 48 in 2021, 33 in 2022, 52 in 2023 and 37 in 2024. The jump began in 2021, before Dobbs in June 2022. The article itself concedes that the rise also occurred in non-ban states, that COVID likely contributed, and that causation is not established. The headline and that sentence still imply more than the data show. I graded this claim partially false.
- **Measure.** Any-mention O00 coding means deaths "involving" an ectopic pregnancy, not necessarily caused by one. Counts are small (suppression threshold of 10), so the three-year groupings are sensitive.
- **Group design.** ProPublica defined the ban and no-ban groups and excluded six states (Arizona, Nebraska, North Carolina, Ohio, Utah, Wisconsin). The 13.1 vs 7.1 per million comparison could not be recomputed, because the CDC WONDER API (the source of these figures) is national-only for mortality. Graded unsupported.
- **Internal inconsistency.** The Dispatch says 2020-2025; the linked methodology says "2020 to 2026." The 2025 data are likely provisional.
- **Untestable framing.** "No one was aware but us" and "hadn't been reported before" cannot be tested.

## Other claims
- **True:** the most recent nationwide study ends in 2013. The linked CDC paper (Mann et al. 2020) covers 2006-2013.
- **True:** ectopic pregnancy affects "up to 2%" of pregnancies. That study's ED ratio is 11.0-13.7 per 1,000 live births, about 1.1-1.4%.
- **True:** the UK response to a similar spike. MBRRACE-UK, via the Miscarriage Association, reports ectopic deaths rising from 5 (2019 report) to 12 (2021-22). The Ectopic Pregnancy Trust uses a baseline of 8.
- **Unsupported:** the national rate of 9.8 per million births. This is not recomputable here.
- **Unsupported:** ectopic as the leading cause of first-trimester death. No source stating it was read.
- **Unsupported:** CDC's Division of Reproductive Health "lost most of its 100 employees." The cited complaint (D.R.I. 1:25-cv-00196, Doc. 94) was fetched and describes the division. The 100-employee figure was not found in the pages read, and the cdc.gov page returned empty.
- **Unsupported:** the interview-based claim that more than a dozen experts were unaware.

## Limits
Several linked ProPublica sub-stories returned only page chrome in the first 1,500 characters read. The warehouse check is a proxy. The score_claim tool was not run.

Sources: health.cdc_wonder_cause_of_death_1999_2024; health.cdc_wonder_natality; ProPublica main analysis; Mann et al. 2020 (https://pmc.ncbi.nlm.nih.gov/articles/PMC6983328/); https://miscarriageassociation.org.uk/blog/mbrrace-uk-report-highlights-concerning-figures-ectopic-pregnancy; https://storage.courtlistener.com/recap/gov.uscourts.rid.59507/gov.uscourts.rid.59507.94.0.pdf