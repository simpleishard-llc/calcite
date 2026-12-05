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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Flattens one page of openFDA FAERS adverse event results.
 *
 * <p>Key nesting: patient demographics under {@code patient.*}, drug info from
 * the first suspect drug in {@code patient.drug[]}, and reactions from
 * {@code patient.reaction[].reactionmeddrapt} joined with commas.
 *
 * <p>The request URL is one publication quarter's directory. openFDA can publish a report
 * twice within a quarter, the two entries differing in {@code transmissiondate}; the table
 * holds the one transmitted last (the later entry in file order when the dates are equal). All
 * of the quarter's files are therefore downloaded and indexed by report ID before any row is
 * produced.
 *
 * <p>Streaming: each file is requested once and its rows are produced as they are parsed.
 */
public class FdaAdverseEventsResponseTransformer extends AbstractOpenFdaResponseTransformer
    implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FdaAdverseEventsResponseTransformer.class);
  private static final String ENDPOINT = "results.drug.event";

  private final String indexUrl;

  public FdaAdverseEventsResponseTransformer() {
    this(OpenFdaPartitionResolver.DOWNLOAD_JSON);
  }

  FdaAdverseEventsResponseTransformer(String indexUrl) {
    this.indexUrl = indexUrl;
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String directory = context.getUrl();
    List<String> urls = OpenFdaPartitionResolver.filesInDirectory(
        readIndex(context.getRateLimit()), ENDPOINT, directory);
    if (urls.isEmpty()) {
      throw new IOException("openFDA download.json lists no " + ENDPOINT + " files under "
          + directory);
    }
    return new QuarterRows(directory, urls, context.getRateLimit());
  }

  private JsonNode readIndex(HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    File index = download(indexUrl, ".json", rateLimit);
    try {
      return MAPPER.readTree(index);
    } finally {
      delete(index);
    }
  }

  /** Where the retained transmission of a report is, and when it was transmitted. */
  private static final class Transmission {
    private final String date;
    private final int file;
    private final int position;

    Transmission(String date, int file, int position) {
      this.date = date;
      this.file = file;
      this.position = position;
    }
  }

  /** The rows of one quarter's files, one per report. */
  private final class QuarterRows implements Iterator<Map<String, Object>>, Closeable {
    private final List<String> urls;
    private final List<File> zips = new ArrayList<File>();
    private final List<BitSet> superseded = new ArrayList<BitSet>();
    private Iterator<Map<String, Object>> current;
    private int next;

    QuarterRows(String directory, List<String> urls, HttpSourceConfig.RateLimitConfig rateLimit)
        throws IOException {
      this.urls = urls;
      boolean indexed = false;
      try {
        Map<String, Transmission> reports = new HashMap<String, Transmission>();
        int dropped = 0;
        for (int i = 0; i < urls.size(); i++) {
          zips.add(download(urls.get(i), ".zip", rateLimit));
          superseded.add(new BitSet());
          dropped += index(i, reports);
        }
        LOGGER.info("openFDA quarter {}: {} file(s), {} report(s), {} earlier transmission(s) "
            + "dropped", directory, urls.size(), reports.size(), dropped);
        indexed = true;
      } finally {
        if (!indexed) {
          close();
        }
      }
    }

    /** Adds one file's reports to {@code reports} and returns how many entries it superseded. */
    private int index(final int file, final Map<String, Transmission> reports)
        throws IOException {
      final String url = urls.get(file);
      final int[] dropped = new int[1];
      scanPartition(url, zips.get(file), new RecordVisitor() {
        @Override public void visit(int position, JsonNode record) throws IOException {
          String id = text(record, "safetyreportid");
          if (id == null) {
            throw new IOException("Record " + position + " has no safetyreportid in " + url);
          }
          Transmission entry =
              new Transmission(text(record, "transmissiondate"), file, position);
          Transmission other = reports.put(id, entry);
          if (other == null) {
            return;
          }
          if (entry.date == null || other.date == null) {
            throw new IOException("Report " + id + " appears twice and an entry has no "
                + "transmissiondate in " + url);
          }
          Transmission loser = other;
          if (entry.date.compareTo(other.date) < 0) {
            reports.put(id, other);
            loser = entry;
          }
          superseded.get(loser.file).set(loser.position);
          dropped[0]++;
        }
      });
      return dropped[0];
    }

    @Override public boolean hasNext() {
      while (current == null || !current.hasNext()) {
        if (next >= zips.size()) {
          return false;
        }
        try {
          current = readPartition(urls.get(next), zips.get(next), superseded.get(next));
        } catch (IOException e) {
          throw new UncheckedIOException("Failed reading openFDA partition " + urls.get(next), e);
        }
        next++;
      }
      return true;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return current.next();
    }

    @Override public void close() throws IOException {
      try {
        if (current instanceof Closeable) {
          ((Closeable) current).close();
        }
      } finally {
        for (File zip : zips) {
          delete(zip);
        }
        next = zips.size();
        current = null;
      }
    }
  }

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "FdaAdverseEventsResponseTransformer is a streaming transformer");
  }

  @Override
  protected void flattenRecord(JsonNode record, ObjectNode row) {
    put(row, "safety_report_id", text(record, "safetyreportid"));
    put(row, "receive_date", text(record, "receivedate"));

    String receiveDate = text(record, "receivedate");
    if (receiveDate != null && receiveDate.length() >= 4) {
      put(row, "receive_year", receiveDate.substring(0, 4));
    } else {
      row.putNull("receive_year");
    }

    put(row, "serious", text(record, "serious"));
    put(row, "serious_death", text(record, "seriousnessdeath"));

    JsonNode patient = record.path("patient");
    put(row, "patient_age", text(patient, "patientonsetage"));
    put(row, "patient_age_unit", text(patient, "patientonsetageunit"));
    put(row, "patient_sex", text(patient, "patientsex"));

    // Primary (first suspect) drug
    JsonNode drugs = patient.path("drug");
    JsonNode primaryDrug = MAPPER.createObjectNode();
    if (drugs.isArray()) {
      for (JsonNode drug : drugs) {
        // characterization: 1=suspect, 2=concomitant, 3=interacting
        String char_ = text(drug, "drugcharacterization");
        if ("1".equals(char_)) {
          primaryDrug = drug;
          break;
        }
      }
    }
    put(row, "primary_drug", text(primaryDrug, "medicinalproduct"));
    put(row, "drug_indication", text(primaryDrug, "drugindication"));
    put(row, "drug_route", text(primaryDrug, "drugadministrationroute"));

    // Reactions: join all reactionmeddrapt values
    JsonNode reactions = patient.path("reaction");
    if (reactions.isArray() && reactions.size() > 0) {
      StringBuilder sb = new StringBuilder();
      for (JsonNode rx : reactions) {
        String term = text(rx, "reactionmeddrapt");
        if (term != null) {
          if (sb.length() > 0) {
            sb.append(", ");
          }
          sb.append(term);
        }
      }
      put(row, "reactions", sb.length() > 0 ? sb.toString() : null);
    } else {
      row.putNull("reactions");
    }

    put(row, "reporter_country", text(record, "occurcountry"));

    row.put("type", "fda_adverse_events");
  }
}
