**The Fortune article's claims about Brookings' Riedl, high-earner Social Security and Medicare benefits, and trust fund depletion are accurate, with misleading framing; 1 claim could not be confirmed.**

**Rating: 1 Pinocchio.**

Article: https://fortune.com/2026/12/09/social-security-medicare-high-earners-brookings-riedl/ (fetched in full). Local report: http://127.0.0.1:63478/a/9946fce3ab42e1d2d9ae11926dbe4cfe.html. Saved copy: /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q1/askamerica/2026-12-12/report.html.

## Verdict
The Fortune piece relays Jessica Riedl's Brookings figures faithfully. Nearly every number and attribution checks out. The problems are framing and two unconfirmed items.

## Claims that held up
- **Brookings figures:** Riedl's $5.6T over 10 years ($4.3T Social Security plus $1.2T Medicare subsidies), the $847B 2026 shortfall, the $157T 30-year shortfall, the 12.4%-of-GDP annual gap, the "three-quarters / one-third" wealth shares, and the 3.5%/2.5%-of-GDP tax estimate all match the three Brookings posts and the October report.
- **Maximum benefit:** $5,181 a month at age 70, doubled and annualized, gives $10,362 and $124,344. Brookings' report states the same annual figure. The SSA page itself refused fetch, so the monthly maximum rests on AARP.
- **Trust fund:** The warehouse table `econ.social_security_trustees_projections` shows 2026 OASI depletion in 2032 with 78% of benefits payable. It also shows combined OASDI depletion in 2034 at 83%, which the article omits. The "fourth quarter" timing rests on Fortune's own June 9 story, because SSA's pages refused fetch.
- **Medicare financing and MedPAC:**
  - Boston College's Center for Retirement Research gives 73% (Part B) and 81% (Part D) general-revenue financing.
  - MedPAC's March 2026 report says spending growth in 2023 and 2024 was partly due to Part D changes that shifted costs to the federal government.
- **Payroll tax cap:** The $184,500 cap is confirmed. Warren and Moreno's June 23, 2026 New York Times op-ed proposed removing it; I found no bill introduced.
- **Sanders plan:** I read SSA's actual Feb. 13, 2023 letter. The plan taxes earnings above $250,000 and adds a 12.4% tax on investment income. Scheduled benefits would be payable in full for 75 years. The warehouse shows the actuarial deficit has grown from 3.42% of payroll (2022 report) to 4.42% (2026 report).
- **Goss testimony:** Goss's 2024 testimony that Social Security has no borrowing authority is confirmed from search excerpts. SSA's pages refused fetch.
- **Riedl quote:** "trimming benefits for higher-earning retirees should be a priority" appears verbatim in Brookings.

## Problems found
1. **Misstated statistic.** The article says Social Security and Medicare spending "has risen to 3.8% of GDP." Brookings says it rose by 3.8% of GDP, from 4.7% to 8.6%. Discretionary spending fell from 9.8% to 5.9% of GDP, which is the "nearly 40%".
2. **Lead overgeneralizes.** "A married couple worth millions can retire... with more than $100,000" ties the benefit to wealth. It actually requires two 35-year maximum-taxable earners who delay claiming to 70. The article itself later calls such a couple "the outlier."
3. **Omitted basis.** The $5.6T is inflation-adjusted, which the article does not say.
4. **Unconfirmed wording.** "Medicare reform is enormously complicated" and "should be an easy decision" appear in none of the Brookings text I read. The substance matches her published position. The "Simply taxing the rich is not enough... Middle-class taxes would need to rise steeply too" wording is also not in Brookings, though the substance is. All three are probably from a Fortune interview.
5. **Unsupported.** I could not find the Josh Bivens remarks (epi.org refused fetch). I also could not find support for "a growing push in Congress, from both parties." I found only the Warren-Moreno pair and no bill.
6. **Minor source inconsistency.** A Brookings report footnote says claiming at 65, which conflicts with the age-70 maximum. Fortune's version is correct.

## What Fortune did well
It included the counterpoints: Goss's point that Social Security cannot borrow, the automatic cut once reserves run out, and the caveat that Riedl's projections assume Congress pays full benefits.

## Method note
I checked the warehouse first. Only the Trustees projections table carries a matching measure; the taxable maximum, benefit amounts and Brookings estimates are not in it. The rest was graded from primary documents. SSA, Sanders and EPI pages returned HTTP 403, and I note each place a claim rests on a search excerpt, a Sanders-hosted copy or a prior Fortune report instead.
