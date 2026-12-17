# The Washington Examiner article's claims about the third failed NDAA vote and a "GOP revolt" are mostly accurate, with misleading framing.

**Rating: 2 Pinocchios.**

Article: https://www.washingtonexaminer.com/news/house/4837167/gop-revolt-sinks-ndaa-annual-defense-bill/

## Summary
Every number in the piece checks out. The headline's blame does not. The House Clerk's roll 366 shows Republicans voted 200-15 for the bill and Democrats voted 4-201 against it. That means 201 of the 216 no votes were Democratic.

## Claims and grades
1. Johnson's last-ditch effort failed Wednesday night. **True.** The Clerk lists the vote at 16-Dec-2026, 10:38 PM, result Failed. "Last-ditch" is the author's characterization.
2. The House voted 205-216 to reject the NDAA. **True.** The Clerk shows 205 yeas, 216 nays and 11 not voting.
3. This was the third failed vote on the bill in two weeks. **True.** The first two were rule votes:
   - Dec. 10: rule failed 197-224, with 14 Republicans voting no (Stars and Stripes).
   - Dec. 15: rule failed 212-216, with four Republicans voting no (Stars and Stripes).
   - Dec. 16: the suspension vote above.
4. The bill was brought up under suspension, which needs two-thirds. **True.** The Clerk lists "On Motion to Suspend the Rules and Pass, 2/3 YEA-AND-NAY".
5. (Central) Headline: "GOP revolt sinks annual defense bill for third time." **Partially false.**
   - The Republican split was 200 yea and 15 nay. Republicans supplied 200 of the 205 yeas. The Democratic split was 4 yea and 201 nay.
   - The "revolt" label fits the two earlier rule votes, which needed only a majority and were sunk by Republican defectors.
   - It does not fit this two-thirds vote. Even if all 15 Republican no votes had flipped, the tally would have been 220 to 201, about 52%, well short of two-thirds.
   - The visible text gives no party split.

## Misleading framing
The headline puts the blame on Republicans for a vote where Democratic opposition was decisive, and it omits the party split.

## Method and limits
- **Paywall.** Only the headline, lede and tags were readable. No quotations appeared. The five linked pages were fetched and add no claims about this vote.
- **Warehouse.** law.member_roll_call_votes returned no rows for House roll 366, so the party split comes from the Clerk's XML (https://clerk.house.gov/evs/2026/roll366.xml).
- **Earlier votes.** The counts for the Dec. 10 and Dec. 15 votes come from Stars and Stripes, not the Clerk.

Local report page: http://127.0.0.1:58279/a/c06e891509cf365087a1129b6871859b.html (report_id `20261217-124739-the-washington-examiner-article-s-claims`).

Sources:
- https://clerk.house.gov/evs/2026/roll366.xml
- https://www.stripes.com/theaters/us/2026-12-10/house-defense-policy-bill-in-jeopardy-23723760.html
- https://www.stripes.com/theaters/us/2026-12-15/house-procedural-vote-defense-bill-fails-23770812.html
