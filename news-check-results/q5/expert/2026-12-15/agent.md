# Fact-check: SecurityWeek Vite CVE-2026-140097 article

**Answer:** 1 Pinocchio. Technical claims verified; the "exploited before CVE publication" framing is weak on the dates.

## Step 1: Technical claims
- **Answer:** True. CVSS v4 9.1, CWE-116, affected and fixed versions, virtual modules, vite-plus 1.5.1 all match.
- **Key Values:** affected 4.0.0-6.4.5 and following ranges; fixed 6.4.6, 7.3.8, 8.1.7, 8.2.5, 8.3.7.
- **Sources:** GitHub GHSA-p4f5-76q4-ffq7.
- **Confidence:** high, primary advisory.

## Step 2: KEV and Unit 42
- **Answer:** True. KEV added 2026-12-11, due 2026-12-14, BOD 26-04. Unit 42 (Dec 10) describes the Rust loader and Havoc Demon.
- **Sources:** CISA KEV; Unit 42 report.
- **Confidence:** high.

## Step 3: Timeline
- **Answer:** Discrepant. Article: patches Nov 9, CVE published Nov 30. Advisory dated Nov 10; SecurityOnline lists CVE published Nov 10; no source found for Nov 30.
- **Confidence:** low; NVD page unloadable.

## Step 4: VulnCheck claims
- **Answer:** Not checkable here (24 hours, 700+ IPs, Dec 2 backdoor, SSH key, Docker; two-week-early attempts). The source is a LinkedIn post, which I could not access.
- **Confidence:** n/a.

Misleading risk: the headline depends on the unverified Nov 30 date. Outputs: agent-dashboard.png, agent-report.html.
