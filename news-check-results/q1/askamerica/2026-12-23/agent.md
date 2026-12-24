# The MS NOW article's claims about DHS detention center purchases, their prices and CoreCivic insider stock sales are biased and mostly accurate, with misleading framing.

**Rating: 1 Pinocchio** (mostly right, with real errors).

Article: https://www.ms.now/news/trump-dhs-buying-immigration-detention-centers
Checked 2026-12-23. Dollars are nominal.

## Summary

The six listed prices and dates are right. They sum to $3,608.8 million, taken from CoreCivic and GEO filings and releases. CoreCivic's roughly $1.6 billion net proceeds, the CEO's $4 million stock sale and the $16.6 million insider total also check out.

"$3.6 billion so far" and "four states" hold only for the six listed deals. The Associated Press reported on Dec. 15 that the government had bought nine facilities in five states for more than $3.9 billion. I could not confirm a ninth purchase from any filing, so the article's totals may be incomplete.

## Partially false

1. **"Six facilities."** Six sites, but eight facilities: the $950 million Adelanto deal was three (GEO release).
2. **"Roughly $600 million per facility."** About $451 million per facility. About $601 million is the average per site.
3. **"Biggest cash-out by company executives in two decades."** The record holds for all insiders, including directors. Officers alone sold $11.05 million in Q3 2026, below $11.48 million in Q3 2013.
4. **Both stocks "erased their postelection gains" by late February.** Only GEO did ($13.26 against $14.18 before the election). CoreCivic's low of $16.21 was still 23% above $13.19.
5. **Cash "without sacrificing a dollar in revenue," attributed to CEO Mayberry.** I found no such statement in the Nov. 5 call transcript. Contracts are not yet changed, but the company's guidance assumes modified terms. The "more than half of market value" part holds (about 52% to 65%).
6. **CoreCivic's rebuttal that the $75 million price dated to nearly a decade earlier.** A May 2025 email restated $75 million, including the upgrades needed to reactivate the prison (KARE 11).

## Mostly true, with the gap

- California City was a CoreCivic-owned building leased to the state, not a state prison.
- "Does not expand detention space": Appleton had been idle, and its ICE contract came the day before the sale. AP counts about 1,600 added beds.
- California's private prison ban was struck down only as applied to immigration detention.
- "Ownership would shield the federal government and the company": the protection for the company is a paraphrase of the GEO CEO's remarks.
- County assessments "in the tens of millions": Otay Mesa was assessed at $164.9 million and California City at $171.5 million.
- "More than half" of CoreCivic's debt paid off: about 45% at the time of the August call, more later.
- No matching contract adjustment: true for now, but the same 10-Q expects one.
- The CFO's sales "nearly as much" as the prior 10 years: $3.51 million against about $4.3 million to $4.6 million.
- "How the government arrived at those prices remains something of a mystery": DHS and CoreCivic have described a replacement-cost method, though the appraisals are unpublished.
- Company spokesperson on sales timing: one officer's July 1 and Aug. 3 sales, under a 10b5-1 plan, preceded the Aug. 10 buyback announcement.

## Unsupported

- A former official's statement that buying the centers was discussed during the Biden administration. The source is anonymous and I found nothing to corroborate it.

## Not checkable (opinion)

Statements by Sen. Warren, Jessica Tillipman, Scott Amey, Ben Silverman, Lindsay Koshgarian, Lenore Palladino, Rep. Garcia, Sen. Hassan and Rep. Vargas, and the article's "experts say" line on public benefit. The facts underneath them are graded separately. GAO reports that ownership is not expected to save money.

## Checked out

- **Deals:** the six prices and dates; $1.47 billion for the first two; CoreCivic's four sales netting about $1.6 billion.
- **Insider sales:** $16,589,459 in Q3 2026, the largest quarter since 2010 (next: $15.8 million in Q1 2013); 496,787 shares, the most in a decade; Mayberry's 120,000 shares for $3.99 million on Aug. 12, 44.6% of her holdings and her largest since 2010; director Emkes's two sales.
- **Buybacks and debt:** CoreCivic's $500 million authorization (more than the $444.2 million it repurchased over May 2022 to Aug. 2026); GEO's debt redemption and program increase to $1.25 billion.
- **Stocks:** post-election rise (CoreCivic +65%, GEO +97% to year-end 2024) and the rebound from February to late June 2026.
- **Call quotes:** the Mayberry, CFO Garfinkle and GEO's Zoley quotes. Zoley said "will place," where the article has "would place."
- **Other:** $45 billion in H.R.1 and about triple annual funding (GAO); Oklahoma $312 million (2025) and Georgia $130 million (2022), at about $116,000 and $66,000 per bed against $231,000 to $371,000 federal; the $75 million Appleton offer and the 6.6-fold price; the former state corrections commissioner's view; NBC's Lewandowski reporting; Trump's holdings in both companies; the revolving door; the three Democrats' incoming roles; the DHS quotes; no clear precedent for a federal purchase at this scale.

## Materially misleading

- **Executives versus insiders.** The article moves from a record for "company executives" to a $16.6 million figure for "insiders", which includes $5.5 million sold by non-officers, mainly directors.
- **Revenue.** The opening suggests no revenue was given up, while the company's guidance assumes modified contract terms. The article notes expected rate cuts only much later.
- **"A mystery."** The article says DHS did not answer on pricing. Its own linked source, KARE 11, carries a DHS replacement-cost explanation. The article does give CoreCivic's matching account.

## Method and limits

- No warehouse table holds facility sale prices. Those were checked against SEC filings, company releases and news reports. Insider sales and stock prices were computed from `sec.insider_transactions` and `sec.stock_prices`.
- The data starts in 2010, so the "20 years" and "23-year career" records are only partly tested.
- The Star Tribune page the article links returned HTTP 429 and was not read.
- Call transcripts are Motley Fool machine transcripts.
- Oklahoma's bed count comes from Wikipedia. Price per bed compares different years and building conditions and is not an appraisal.
- Prison Legal News supports the eight-facility count; its total ($3.633 billion) differs slightly from the filing-based sum used here.
- The warehouse flagged the share-count columns (shares, shares_transacted, shares_owned_after, total_shares) as out of domain. I judge this a false positive: they are ordinary share counts consistent with the reported dollar amounts. It was reported for review.
- After the report page was built, I ran a web search for VerityData or Silverman commentary on these sales. It found no VerityData or Silverman material, so his remarks rest on the article alone. They are graded as opinion, and the underlying sale figures were checked separately.

Local report page: http://127.0.0.1:61713/a/344fa4d6f75ea1dc817996159b4cb6b3.html
