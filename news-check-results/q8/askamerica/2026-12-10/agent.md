The Governing/Nebraska Examiner article's claims about Nebraska's SNAP participation drop, state rankings and national totals are accurate.

Source: https://www.governing.com/policy/nebraska-ties-kansas-for-the-steepest-one-month-snap-drop-in-the-country (fetched in full).

**Rating: 0 Pinocchios** (engine rating from claim scores). My own read is that it sits at the top edge of 0 to 1 because of a few small framing slips.

**Method.** I checked each claim against fiscal.snap_benefits_by_geography (USDA FNS persons participating, by state and month). I also read USDA's own August 2026 state table (snap-persons-11.pdf), and it matches the warehouse.

**Verified true**
- Nebraska fell 6.01% from July to August (116,703 to 109,684). Kansas fell 6.00%, so the tie is real. Alaska was next at -4.9%.
- Nebraska was second in the June to July drop (North Dakota -6.41%, Nebraska -6.11%).
- Nebraska's August-to-August drop was 26.6% (149,527 to 109,684), a loss of 39,843. Only Arizona (-48.8%) fell more. Oklahoma was -26.0%.
- The national drop was 13.4% (USDA total row 41,419,876 to 35,864,510).
- Rosenbaum's May to August figures hold: Nebraska -15.7% against -2.3% nationally.
- CBPP's "lowest in 17 years, 35.9M" holds. USDA's total is 35,864,510. The warehouse series sat below that level only in mid-2009, and Feb 2020 was 36.8M.
- The $1.124B projected deficit matches the Nebraska Legislature's Tax Rate Review Committee, Nov 2026.
- The cost-share claim holds. States pay 75% of administrative costs from FY2027, and 5/10/15% of benefit costs from FY2028 at error rates of 6% and up (CRS R48552, Utah GOPB).

**Mostly true, with caveats**
- The subhead says "Enrollment fell in every state but Wisconsin." That only holds on CBPP's July 2025 baseline. On the headline's own August-to-August window, Wisconsin fell 1.1%.
- CBPP's "10%+ in 28 states" recomputes to 26 jurisdictions. The 20%+ (10) and 25%+ (3: AZ, NE, OK) counts match. I could not read CBPP's page (403), so its method is unknown.
- The CBO "nearly $187 billion" figure (-$186.65B) is for the whole Nutrition subtitle, which includes more than SNAP, per CRS. "Largest cut ever" was not found in any source I read.
- The lead says Nebraska "tops the nation." The body correctly says it ties Kansas, by 0.02 points.

**Unsupported (not false)**
- Powell's (Nebraska DHHS) statement that most of the loss is due to the federal law. No data splits the decline by cause. The DHHS page loaded empty.
- The Savaiano and Rubel interview statements, and that children are about half the decline, could not be checked. The warehouse age table ends at FY2024, and the Nebraska Examiner original and CBPP page returned 403.

**Misleading-framing check.** The headline and body are fair. The causal dispute is presented as advocates versus the state, not asserted as fact. The August figures are flagged as preliminary. Arizona's 49% drop is an outlier the piece mentions only in passing.

**Exclusions.** Queries dropped the per-state fiscal-year Total rows (month IS NOT NULL). National sums in the warehouse dropped Guam and the Virgin Islands: 35.81M without them versus USDA's 35.86M with them. The -13.4% national change is the same either way.

Report: http://127.0.0.1:51442/a/ab6174104af13a8a144e509dbc503e87.html (report_id 20261210-075123-the-governing-nebraska-examiner-article)