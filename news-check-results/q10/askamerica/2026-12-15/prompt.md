Using the AskAmerica connector, fact-check this news report the way a professional fact-checker
would: https://www.breitbart.com/entertainment/2026/12/12/report-hollywood-is-mostly-targeting-women-with-layoffs-sometimes-after-they-file-workplace-complaints/. Extract every factual claim and attributed quote in the piece; check each one
against AskAmerica's own warehouse data first (search_catalog, then query), and if no matching
table exists, verify it against independent primary sources instead and say so. If the
connector's own fetch of https://www.breitbart.com/entertainment/2026/12/12/report-hollywood-is-mostly-targeting-women-with-layoffs-sometimes-after-they-file-workplace-complaints/ itself fails (some publishers block automated fetches with an
HTTP 403 or similar) — don't stop the check: search for the same story reported by another
outlet, or for the underlying claims directly, and verify what you can find that way; grade only
the specific claims you truly cannot access anywhere as 'not checkable here', rather than
abandoning the whole report. Grade the piece's overall accuracy on the Washington Post Fact
Checker's 0-4 Pinocchio scale, and flag anything materially misleading even if the individual
facts check out.

## Where the answer goes

You have no filesystem tool. Call `preview_report` with run_subpath="q10/askamerica/2026-12-15"
(MUST match this exact shape, not a descriptive slug) before
you finish, and `deliver_report` with the same run_subpath and your complete verdict as markdown
when done. Both are required, per your standing instructions.
