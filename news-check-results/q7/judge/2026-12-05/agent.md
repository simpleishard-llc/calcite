# Judge — news q7, National Review "Wisconsin officials cooked the books while students failed" (2026-12-05), 2026-12-05

**Claim:** National Review on Wisconsin Legislative Audit Bureau report 26-18:
- 95% of districts meet or exceed expectations on state report cards, while only about 48% of students are proficient in reading and 49% in math;
- DPI adjusted 2023-24 scores so no school or district score declined;
- DPI withheld required data.

Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers. askamerica ran the production news-check prompt verbatim. Neither everyman's nor expert's answer mentions askamerica. nationalreview.com returned 403 to every arm, so all three worked from partial text.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 2 (provisional) | 0 (headline and dek only) | 2 |
| Article text reached | snippets only | dek only (1news.me excerpt) | standfirst, key takeaways, first two paragraphs |
| Score adjustment ("declines impossible") | supported via press | true from the audit PDF itself (p. 45) | supported via press; about 64% of schools (reading) and 44% (math) affected; "impossible" overstates a one-time adjustment |
| Withheld required data | via press | mostly true: noncompliance, not concealment (audit) | AP and gap data omitted (press) |
| 95% of districts vs 48/49% proficient | 95% unverified; 48/49% stated | not graded (body unread) | verified: 358 of 377 districts rated 3-5 stars; Forward Exam 48.4% ELA, 48.7% math. Juxtaposition misleading because star ratings blend growth and other measures |
| Weak achievement | 48/49% | NAEP grade 4 reading 35.5% -> 32.6% -> 31.3% (2019-24) from `edu.naep_achievement_levels` | Forward Exam |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Ranking and reasons

**1. expert.** It reached more of the article than the others and checked the piece's central rhetorical move: putting 95% of districts at 3-5 stars beside 48% proficiency. It confirmed both numbers, then explained why the comparison misleads (star ratings combine achievement, growth, target-group outcomes and on-track measures). It also bounded "made declines impossible" with the affected-school shares and DPI's documented one-time rationale. Its weakness is that the audit findings came from press coverage, not the report.

**2. askamerica.** It read the primary document, which neither other arm did, and quoted the audit's own page-45 finding. It added a warehouse measure of weak achievement (Wisconsin NAEP grade 4 reading decline). Its framing caution on "cooked the books" is the same as expert's. But it graded only four headline and dek claims. The 95% vs 48% juxtaposition, the piece's core numbers, went ungraded because it never reached the body. Expert did reach those numbers, through the standfirst and takeaways.

**3. everyman.** It gave press-sourced support for the audit, flagged the "cooked the books" framing as a senator's phrase, and left the 95% figure unverified. The provisional grade is reasonable, but nothing was checked against a primary source.

## What would change the ranking

askamerica would move ahead if it had found the 95% / 48% figures, which were in the takeaways expert read. Its primary-source reading of the audit is stronger than expert's press-based version.

## Rating-shape check

There are four `author_claims`, all the piece's own assertions, with no quoted third party graded. The "cooked the books" claim is marked not checkable as a figure of speech. report.html and agent.md both state 0 Pinocchios. No resume needed.

## Corpus-gap audit

The only "not checkable" item is a figure of speech, which is not a data gap. District star ratings and Forward Exam proficiency are Wisconsin DPI state report card data, not a federal dataset. Nothing filed.

## Recipe check and resolution

The loss traces to text access and extraction (the body was paywalled), not to a warehouse gap. No resolution attempted. The pattern of reaching the claims by whatever partial text is available (standfirst, takeaways) is covered by the existing fact-check instructions. This is the first instance today.
