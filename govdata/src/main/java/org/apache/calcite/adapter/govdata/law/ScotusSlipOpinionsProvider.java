/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * DataProvider for {@code scotus_slip_opinions}: the opinions of the Court from supremecourt.gov
 * for Court terms 2017 onward, the terms the bound United States Reports on GovInfo do not cover.
 *
 * <p>The {@code year} dimension is the Court term. A term's listing
 * ({@code /opinions/slipopinion/24}, see {@link ScotusSlipListing}) names each case, its docket
 * number, the Court's one-line statement of the holding and where its opinion is. Recent terms
 * have one PDF per opinion. Terms 2017 to 2019 (and the oldest opinions of 2020) link into a
 * volume PDF at a page; those PDFs are downloaded once and cut into cases by
 * {@link ScotusCasePages}, so a volume's cases are held together only until its rows are emitted.
 *
 * <p>A case the listing links as a per-opinion PDF but cites by volume and page is read from the
 * United States Reports instead wherever the Court's United States Reports page links a file of
 * that volume holding it (see {@link ScotusReportsVolumes}): the published page replaces the slip
 * opinion, which is subject to revision. The case is found there by its printed page; one that no
 * file holds is read from its linked PDF.
 *
 * <p>Where a linked preliminary print has been superseded and now returns 404, the bound volume
 * {@code /opinions/boundvolumes/{volume}BV.pdf} of the cited United States Reports volume is used
 * instead, and each case is found by its printed page. If that is missing too, or a per-opinion
 * PDF that has to be read is absent, the term fails: it is counted as a failed batch, the table
 * keeps the term's committed rows, and the next run reads it again.
 *
 * <p>The docket numbers and disposition are read from the opinion text
 * ({@link ScotusDocketNumbers}, {@link ScotusDispositionParser}); the case name, date, author
 * initials, citation and holding summary are the listing's own.
 */
public class ScotusSlipOpinionsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ScotusSlipOpinionsProvider.class);

  static final String TABLE = "scotus_slip_opinions";

  private static final String SITE = "https://www.supremecourt.gov";
  private static final int DOCKET_PAGES = 3;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("ScotusSlipOpinionsProvider does not serve table '"
          + config.getName() + "'");
    }
    String yearValue = variables.get("year");
    if (yearValue == null || yearValue.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' (Court term) dimension is required");
    }
    int term = Integer.parseInt(yearValue);

    String listingUrl = SITE + "/opinions/slipopinion/" + String.format("%02d", term % 100);
    String html = SupremeCourtSite.DEFAULT.getHtml(listingUrl);
    List<ScotusSlipListing.Entry> entries = ScotusSlipListing.parse(html);
    ScotusSlipListing.requireTerm(entries, term, listingUrl);
    if (entries.isEmpty()) {
      LOGGER.warn("{}: term {} lists no opinions ({}); expected only at the start of a term",
          TABLE, term, listingUrl);
    } else {
      LOGGER.info("{}: term {} lists {} opinions", TABLE, term, entries.size());
    }

    Deque<Task> tasks = new ArrayDeque<Task>();
    Map<String, List<ScotusSlipListing.Entry>> volumePdfs =
        new LinkedHashMap<String, List<ScotusSlipListing.Entry>>();
    Map<Integer, Map<Integer, ScotusSlipListing.Entry>> cited =
        new LinkedHashMap<Integer, Map<Integer, ScotusSlipListing.Entry>>();
    for (ScotusSlipListing.Entry entry : entries) {
      if (entry.pdfPage == null) {
        if (!addCited(cited, entry)) {
          tasks.addLast(Task.linked(entry));
        }
      } else {
        List<ScotusSlipListing.Entry> group = volumePdfs.get(entry.pdfPath());
        if (group == null) {
          group = new ArrayList<ScotusSlipListing.Entry>();
          volumePdfs.put(entry.pdfPath(), group);
        }
        group.add(entry);
      }
    }
    for (Map.Entry<String, List<ScotusSlipListing.Entry>> e : volumePdfs.entrySet()) {
      tasks.addLast(new Task(e.getKey(), e.getValue()));
    }
    addReportsTasks(cited, tasks);
    return new RowIterator(term, tasks);
  }

  /**
   * Files a case under its cited volume and page. False where it has no page citation, or another
   * case is already filed under that page, so a printed page cannot tell the two apart.
   */
  private static boolean addCited(Map<Integer, Map<Integer, ScotusSlipListing.Entry>> cited,
      ScotusSlipListing.Entry entry) {
    if (entry.volume == null || entry.firstPage == null) {
      return false;
    }
    Map<Integer, ScotusSlipListing.Entry> byPage = cited.get(entry.volume);
    if (byPage == null) {
      byPage = new LinkedHashMap<Integer, ScotusSlipListing.Entry>();
      cited.put(entry.volume, byPage);
    }
    if (byPage.containsKey(entry.firstPage)) {
      return false;
    }
    byPage.put(entry.firstPage, entry);
    return true;
  }

  /** One task per cited volume that has files, and one per case of a volume that has none. */
  private static void addReportsTasks(Map<Integer, Map<Integer, ScotusSlipListing.Entry>> cited,
      Deque<Task> tasks) throws IOException {
    if (cited.isEmpty()) {
      return;
    }
    String indexUrl = SITE + ScotusReportsVolumes.PATH;
    String index;
    try {
      index = SupremeCourtSite.DEFAULT.getHtml(indexUrl);
    } catch (SupremeCourtSite.NotFoundException gone) {
      throw SupremeCourtSite.brokenLink("the United States Reports page " + indexUrl
          + " is gone", gone);
    }
    for (Map.Entry<Integer, Map<Integer, ScotusSlipListing.Entry>> e : cited.entrySet()) {
      List<String> files = ScotusReportsVolumes.opinionFiles(index, e.getKey().intValue());
      if (files.isEmpty()) {
        for (ScotusSlipListing.Entry entry : e.getValue().values()) {
          tasks.addLast(Task.linked(entry));
        }
      } else {
        tasks.addLast(new Task(files, e.getValue()));
      }
    }
  }

  /**
   * Either one linked PDF and the listed cases it holds (a per-opinion PDF holds one), or the
   * files of one United States Reports volume and the cases to look for in them by printed page.
   */
  private static final class Task {
    final String pdfPath;
    final List<ScotusSlipListing.Entry> entries;
    final List<String> volumeFiles;
    final Map<Integer, ScotusSlipListing.Entry> byCitedPage;

    Task(String pdfPath, List<ScotusSlipListing.Entry> entries) {
      this.pdfPath = pdfPath;
      this.entries = entries;
      this.volumeFiles = null;
      this.byCitedPage = null;
    }

    Task(List<String> volumeFiles, Map<Integer, ScotusSlipListing.Entry> byCitedPage) {
      this.pdfPath = null;
      this.entries = null;
      this.volumeFiles = volumeFiles;
      this.byCitedPage = byCitedPage;
    }

    static Task linked(ScotusSlipListing.Entry entry) {
      return new Task(entry.pdfPath(), Collections.singletonList(entry));
    }
  }

  /** Works through the PDFs lazily, holding only the rows of the PDF being read. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final int term;
    private final Deque<Task> tasks;
    private final Deque<Map<String, Object>> rows = new ArrayDeque<Map<String, Object>>();

    RowIterator(int term, Deque<Task> tasks) {
      this.term = term;
      this.tasks = tasks;
    }

    @Override public boolean hasNext() {
      while (rows.isEmpty() && !tasks.isEmpty()) {
        Task task = tasks.removeFirst();
        try {
          if (task.volumeFiles == null) {
            read(term, task, rows);
          } else {
            readReportsVolume(task, rows, tasks);
          }
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      }
      return !rows.isEmpty();
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return rows.removeFirst();
    }
  }

  private static void read(int term, Task task, Deque<Map<String, Object>> out)
      throws IOException {
    if (task.entries.size() == 1 && task.entries.get(0).pdfPage == null) {
      readWholePdf(term, task.entries.get(0), out);
    } else {
      readVolumePdf(task, out);
    }
  }

  /** A per-opinion PDF is one case from its first page to its last. */
  private static void readWholePdf(int term, final ScotusSlipListing.Entry entry,
      Deque<Map<String, Object>> out) throws IOException {
    String url = SITE + entry.pdfPath();
    File pdf = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("scotus-slip-", ".pdf");
    try {
      try {
        SupremeCourtSite.DEFAULT.download(url, pdf);
      } catch (SupremeCourtSite.NotFoundException gone) {
        throw SupremeCourtSite.brokenLink("the term " + term + " listing links " + url
            + " for '" + entry.caseName + "'", gone);
      }
      final List<String> pages = new ArrayList<String>();
      PdfPageTexts.forEachPage(pdf, new PdfPageTexts.PageSink() {
        @Override public void page(int pageNumber, String text) {
          pages.add(text);
        }
      });
      out.addLast(row(entry, url, null, pages));
    } finally {
      Files.deleteIfExists(pdf.toPath());
    }
  }

  /**
   * Cuts the wanted cases out of a volume's files, reading no further file once all are found.
   * Cases no file holds are queued to be read from their linked PDFs.
   */
  private static void readReportsVolume(Task task, Deque<Map<String, Object>> out,
      Deque<Task> tasks) throws IOException {
    Map<Integer, ScotusSlipListing.Entry> wanted =
        new LinkedHashMap<Integer, ScotusSlipListing.Entry>(task.byCitedPage);
    for (String path : task.volumeFiles) {
      if (wanted.isEmpty()) {
        break;
      }
      String url = SITE + path;
      File pdf =
          org.apache.calcite.adapter.file.StagingDirectory.newTempFile("scotus-volume-", ".pdf");
      try {
        try {
          SupremeCourtSite.DEFAULT.download(url, pdf);
        } catch (SupremeCourtSite.NotFoundException gone) {
          throw SupremeCourtSite.brokenLink("the United States Reports page links the absent "
              + url, gone);
        }
        for (Integer page : sliceByPrintedPage(wanted, url, pdf, out)) {
          wanted.remove(page);
        }
      } finally {
        Files.deleteIfExists(pdf.toPath());
      }
    }
    for (ScotusSlipListing.Entry entry : wanted.values()) {
      LOGGER.info("{}: no United States Reports file holds {}; reading {}", TABLE,
          entry.usCitation(), entry.pdfPath());
      tasks.addFirst(Task.linked(entry));
    }
  }

  /** A volume PDF is downloaded once and cut into the listed cases. */
  private static void readVolumePdf(Task task, final Deque<Map<String, Object>> out)
      throws IOException {
    String url = SITE + task.pdfPath;
    File pdf = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("scotus-volume-", ".pdf");
    try {
      try {
        SupremeCourtSite.DEFAULT.download(url, pdf);
        sliceByListedPage(task, url, pdf, out);
      } catch (SupremeCourtSite.NotFoundException gone) {
        // Only a 404 or 410 means the preliminary print was superseded. A 403, a 429 or a server
        // error is a refusal (SupremeCourtSite retries it and then fails), and is not a reason to
        // read a different file.
        sliceBoundVolume(task, url, pdf, out, gone);
      }
    } finally {
      Files.deleteIfExists(pdf.toPath());
    }
  }

  private static void sliceByListedPage(Task task, final String url, File pdf,
      final Deque<Map<String, Object>> out) throws IOException {
    final Map<Integer, ScotusSlipListing.Entry> byPage =
        new HashMap<Integer, ScotusSlipListing.Entry>();
    for (ScotusSlipListing.Entry e : task.entries) {
      byPage.put(e.pdfPage, e);
    }
    ScotusCasePages.Slicer slicer = ScotusCasePages.slicer(
        new ScotusCasePages.StartRule() {
          @Override public boolean startsCase(int pdfPage, String head) {
            return byPage.containsKey(pdfPage);
          }
        },
        new ScotusCasePages.CaseSink() {
          @Override public void accept(ScotusCasePages.CasePages c) {
            out.addLast(row(byPage.get(c.startPage), url, Integer.valueOf(c.startPage), c.pages));
          }
        });
    PdfPageTexts.forEachPage(pdf, slicer);
    slicer.finish();
    requireAll(task, url, byPage.size(), out);
  }

  /**
   * The linked preliminary print is gone; the cited volume's bound volume has the same opinions,
   * found by printed page. Every case in the group must cite the same volume.
   */
  private static void sliceBoundVolume(Task task, String goneUrl, File pdf,
      final Deque<Map<String, Object>> out, SupremeCourtSite.NotFoundException gone)
      throws IOException {
    Integer volume = task.entries.get(0).volume;
    Map<Integer, ScotusSlipListing.Entry> byCitedPage =
        new HashMap<Integer, ScotusSlipListing.Entry>();
    for (ScotusSlipListing.Entry e : task.entries) {
      if (e.volume == null || !e.volume.equals(volume) || e.firstPage == null) {
        throw new IOException(goneUrl + " is gone and case '" + e.caseName
            + "' has no page citation in volume " + volume + " to find it in the bound volume",
            gone);
      }
      byCitedPage.put(e.firstPage, e);
    }
    final String url = SITE + "/opinions/boundvolumes/" + volume + "BV.pdf";
    LOGGER.info("{}: {} is gone; reading bound volume {}", TABLE, goneUrl, url);
    try {
      SupremeCourtSite.DEFAULT.download(url, pdf);
    } catch (SupremeCourtSite.NotFoundException also) {
      throw SupremeCourtSite.brokenLink(goneUrl + " is gone and so is its bound volume " + url,
          also);
    }

    sliceByPrintedPage(byCitedPage, url, pdf, out);
    requireAll(task, url, byCitedPage.size(), out);
  }

  /**
   * Cuts the cases that begin on the given printed pages out of a volume PDF.
   *
   * @return the printed pages whose cases were found
   */
  private static Set<Integer> sliceByPrintedPage(
      final Map<Integer, ScotusSlipListing.Entry> byCitedPage, final String url, File pdf,
      final Deque<Map<String, Object>> out) throws IOException {
    final Set<Integer> found = new HashSet<Integer>();
    final ScotusCasePages.PrintedPageRule rule = ScotusCasePages.printedPages(
        new HashSet<Integer>(byCitedPage.keySet()));
    ScotusCasePages.Slicer slicer = ScotusCasePages.slicer(rule,
        new ScotusCasePages.CaseSink() {
          @Override public void accept(ScotusCasePages.CasePages c) {
            Integer cited = rule.citedPageAt(c.startPage);
            found.add(cited);
            ScotusSlipListing.Entry entry = byCitedPage.get(cited);
            out.addLast(row(entry, url, Integer.valueOf(c.startPage), c.pages));
          }
        });
    PdfPageTexts.forEachPage(pdf, slicer);
    slicer.finish();
    return found;
  }

  /** Every listed case in the PDF must have been found; a missing one means a layout change. */
  private static void requireAll(Task task, String url, int expected,
      Deque<Map<String, Object>> out) throws IOException {
    int found = 0;
    for (Map<String, Object> row : out) {
      if (url.equals(row.get("pdf_url"))) {
        found++;
      }
    }
    if (found != expected) {
      throw new IOException(url + ": found " + found + " of " + expected + " listed cases ("
          + task.entries.get(0).caseName + " ...)");
    }
  }

  private static Map<String, Object> row(ScotusSlipListing.Entry entry, String pdfUrl,
      Integer pdfPage, List<String> pages) {
    List<String> opening = pages.subList(0, Math.min(ScotusDispositionParser.MAX_PAGES,
        pages.size()));
    StringBuilder text = new StringBuilder();
    for (String page : pages) {
      text.append(page);
    }

    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("release", entry.release);
    row.put("decision_date", entry.decisionDate);
    row.put("listing_docket", entry.docket);
    row.put("docket_numbers", ScotusDocketNumbers.parse(
        opening.subList(0, Math.min(DOCKET_PAGES, opening.size()))));
    row.put("case_name", entry.caseName);
    if (entry.holdingSummary != null) {
      row.put("holding_summary", entry.holdingSummary);
    }
    row.put("author_initials", entry.authorInitials);
    if (entry.volume != null) {
      row.put("volume", entry.volume);
    }
    if (entry.firstPage != null) {
      row.put("first_page", entry.firstPage);
      row.put("us_citation", entry.usCitation());
    }
    ScotusDispositionParser.Result outcome = ScotusDispositionParser.parse(opening);
    if (outcome.kind != ScotusDispositionParser.Kind.NONE) {
      row.put("disposition", outcome.disposition);
      row.put("disposition_source", "opinion_text");
    }
    if (outcome.decisionType != null) {
      row.put("decision_type", outcome.decisionType);
    }
    row.put("pdf_url", pdfUrl);
    if (pdfPage != null) {
      row.put("pdf_page", pdfPage);
    }
    row.put("page_count", Integer.valueOf(pages.size()));
    row.put("opinion_text", text.toString());
    return row;
  }
}
