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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.StorageAwareDataProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProviderFactory;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * DataProvider for the Department of Justice's Foreign Agents Registration Act (FARA) eFile
 * bulk data at efile.fara.gov.
 *
 * <p>Each table is one zip holding one XML file of {@code <ROW>} elements, a complete current
 * dump that is regenerated daily, so every run downloads it again and replaces the table. The XML
 * declares no encoding and its bytes are Windows-1252. The CSV variants of the same files are not
 * read: they leave quotes inside fields unescaped, which shifts columns.
 *
 * <p>The source has no record identifier and repeats a few records, so each row carries
 * {@code record_seq}, its position among the file's records for the same registration number.
 *
 * <p>An element the table does not map, or a date that is not {@code MM/dd/yyyy}, fails the load.
 */
public class FaraBulkDataProvider implements StorageAwareDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FaraBulkDataProvider.class);

  private static final String ZIP_URL_TEMPLATE =
      "https://efile.fara.gov/bulk/zip/FARA_All_%s.xml.zip";

  /** The document file's URL value for a filing that has no online copy. */
  static final String OFFLINE_DOCUMENT = "Available-FARA-Public-Office";

  private static final DateTimeFormatter SOURCE_DATE =
      DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.US).withResolverStyle(ResolverStyle.STRICT);

  private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u00a0]+");

  /** How one source element becomes one column. */
  private enum Kind { TEXT, INTEGER, DATE, URL }

  /** One mapped source element. */
  private static final class Field {
    private final String column;
    private final Kind kind;

    private Field(String column, Kind kind) {
      this.column = column;
      this.kind = kind;
    }
  }

  /** One table: the bulk file it reads and its element-to-column mapping, in column order. */
  private static final class Source {
    private final String fileKey;
    private final Map<String, Field> fields = new LinkedHashMap<String, Field>();

    private Source(String fileKey) {
      this.fileKey = fileKey;
    }

    private Source map(String element, String column, Kind kind) {
      fields.put(element, new Field(column, kind));
      return this;
    }
  }

  private static final Map<String, Source> SOURCES = new HashMap<String, Source>();

  static {
    SOURCES.put("fara_registrants", new Source("Registrants")
        .map("Registration_Number", "registration_number", Kind.INTEGER)
        .map("Name", "registrant_name", Kind.TEXT)
        .map("Business_Name", "business_name", Kind.TEXT)
        .map("Registration_Date", "registration_date", Kind.DATE)
        .map("Termination_Date", "termination_date", Kind.DATE)
        .map("Address_1", "address_1", Kind.TEXT)
        .map("Address_2", "address_2", Kind.TEXT)
        .map("City", "city", Kind.TEXT)
        .map("State", "state", Kind.TEXT)
        .map("Zip", "zip", Kind.TEXT));
    SOURCES.put("fara_foreign_principals", new Source("ForeignPrincipals")
        .map("Registration_number", "registration_number", Kind.INTEGER)
        .map("Registrant_name", "registrant_name", Kind.TEXT)
        .map("Registration_date", "registrant_registration_date", Kind.DATE)
        .map("Foreign_principal", "foreign_principal", Kind.TEXT)
        .map("Country_location_represented", "country", Kind.TEXT)
        .map("FP_registration_date", "principal_registration_date", Kind.DATE)
        .map("FP_termination_date", "principal_termination_date", Kind.DATE)
        .map("Address_1", "address_1", Kind.TEXT)
        .map("Address_2", "address_2", Kind.TEXT)
        .map("City", "city", Kind.TEXT)
        .map("State", "state", Kind.TEXT)
        .map("Zip", "zip", Kind.TEXT));
    SOURCES.put("fara_short_form_registrants", new Source("ShortForms")
        .map("Registration_number", "registration_number", Kind.INTEGER)
        .map("Registrant_name", "registrant_name", Kind.TEXT)
        .map("Registration_date", "registrant_registration_date", Kind.DATE)
        .map("Short_form_last_name", "last_name", Kind.TEXT)
        .map("Short_form_first_name", "first_name", Kind.TEXT)
        .map("Short_form_date", "short_form_date", Kind.DATE)
        .map("Short_form_termination_date", "short_form_termination_date", Kind.DATE)
        .map("Address_1", "address_1", Kind.TEXT)
        .map("Address_2", "address_2", Kind.TEXT)
        .map("City", "city", Kind.TEXT)
        .map("State", "state", Kind.TEXT)
        .map("Zip", "zip", Kind.TEXT));
    SOURCES.put("fara_registrant_documents", new Source("RegistrantDocs")
        .map("REGISTRATION_NUMBER", "registration_number", Kind.INTEGER)
        .map("REGISTRANT_NAME", "registrant_name", Kind.TEXT)
        .map("CDATE_STAMPED", "date_stamped", Kind.DATE)
        .map("DOCUMENT_TYPE", "document_type", Kind.TEXT)
        .map("SHORT_FORM_NAME", "short_form_name", Kind.TEXT)
        .map("FOREIGN_PRINCIPAL_NAME", "foreign_principal", Kind.TEXT)
        .map("FOREIGN_PRINCIPAL_COUNTRY", "country", Kind.TEXT)
        .map("URL", "document_url", Kind.URL));
  }

  private StorageProvider storageProvider;
  private String cacheBaseDir;

  @Override public void setStorageProvider(StorageProvider sp, String cacheDir) {
    this.storageProvider = sp;
    this.cacheBaseDir = cacheDir;
  }

  private StorageProvider storageProvider() {
    if (storageProvider == null) {
      storageProvider = StorageProviderFactory.createForGovDataCache();
      cacheBaseDir = StorageProviderFactory.getGovDataCacheDir();
    }
    return storageProvider;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    Source source = SOURCES.get(table);
    if (source == null) {
      throw new GovDataException("FaraBulkDataProvider does not serve table '" + table + "'");
    }
    String url = String.format(Locale.US, ZIP_URL_TEMPLATE, source.fileKey);
    StorageProvider sp = storageProvider();
    String cachePath = sp.resolvePath(cacheBaseDir, "law/fara/" + source.fileKey);
    File tempDir =
        ZipDownloadUtils.downloadZipToTempDirRefreshed(url, null, "fara", cachePath, sp);
    File[] xmlFiles = tempDir.listFiles((d, n) -> n.toLowerCase(Locale.US).endsWith(".xml"));
    if (xmlFiles == null || xmlFiles.length != 1) {
      ZipDownloadUtils.deleteDirectory(tempDir);
      throw new IOException(table + ": expected exactly one XML file in " + url + " but found "
          + (xmlFiles == null ? 0 : xmlFiles.length));
    }
    LOGGER.info("{}: streaming {}", table, xmlFiles[0].getName());
    return new RowStream(table, source, xmlFiles[0], tempDir);
  }

  /** Streams the rows of one bulk XML file as rows of {@code table}; deletes {@code tempDir}
   *  (when not null) once the stream is exhausted or fails. Package-private for tests. */
  static Iterator<Map<String, Object>> stream(String table, File xmlFile, File tempDir)
      throws IOException {
    return new RowStream(table, SOURCES.get(table), xmlFile, tempDir);
  }

  /** Converts one element's text to its column value; null when the element is blank. */
  private static Object convert(Kind kind, String raw) {
    String value = WHITESPACE.matcher(raw).replaceAll(" ").trim();
    if (value.isEmpty()) {
      return null;
    }
    switch (kind) {
    case INTEGER:
      return Integer.valueOf(value);
    case DATE:
      return LocalDate.parse(value, SOURCE_DATE).toString();
    case URL:
      if (OFFLINE_DOCUMENT.equals(value)) {
        return null;
      }
      // A column value check, not a storage path: the source must give a web link here.
      if (!value.startsWith("https://")) { // justification: validates a data value
        throw new IllegalArgumentException("not a document URL: " + value);
      }
      return value;
    default:
      return value;
    }
  }

  /** Lazy iterator over the {@code <ROW>} elements of one file. */
  private static final class RowStream implements Iterator<Map<String, Object>> {
    private final String table;
    private final Source source;
    private final File tempDir;
    private final Map<Integer, Integer> sequences = new HashMap<Integer, Integer>();
    private final InputStream in;
    private final XMLStreamReader xml;
    private Map<String, Object> next;
    private long count;
    private boolean closed;

    private RowStream(String table, Source source, File xmlFile, File tempDir)
        throws IOException {
      this.table = table;
      this.source = source;
      this.tempDir = tempDir;
      // justification: local temp file extracted from the downloaded zip
      this.in = new BufferedInputStream(Files.newInputStream(xmlFile.toPath())); // justification
      Reader reader = new InputStreamReader(in, Charset.forName("windows-1252").newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT));
      XMLInputFactory factory = XMLInputFactory.newInstance();
      factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
      factory.setProperty(XMLInputFactory.IS_COALESCING, true);
      try {
        this.xml = factory.createXMLStreamReader(reader);
      } catch (XMLStreamException e) {
        close();
        throw new IOException(table + ": cannot read " + xmlFile.getName(), e);
      }
    }

    @Override public boolean hasNext() {
      if (next == null && !closed) {
        next = read();
        if (next == null) {
          close();
          if (count == 0) {
            throw new GovDataException(table + ": the bulk file holds no rows");
          }
          LOGGER.info("{}: read {} rows", table, count);
        }
      }
      return next != null;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = next;
      next = null;
      return row;
    }

    /** The next row, or null at the end of the file. */
    private Map<String, Object> read() {
      try {
        while (xml.hasNext()) {
          if (xml.next() == XMLStreamConstants.START_ELEMENT && "ROW".equals(xml.getLocalName())) {
            return readRow();
          }
        }
        return null;
      } catch (XMLStreamException e) {
        close();
        throw new GovDataException(table + ": malformed XML after row " + count, e);
      } catch (IllegalArgumentException | DateTimeParseException e) {
        close();
        throw new GovDataException(table + ": bad value in row " + (count + 1), e);
      }
    }

    private Map<String, Object> readRow() throws XMLStreamException {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      for (Field field : source.fields.values()) {
        row.put(field.column, null);
      }
      while (xml.nextTag() == XMLStreamConstants.START_ELEMENT) {
        String element = xml.getLocalName();
        Field field = source.fields.get(element);
        if (field == null) {
          throw new IllegalArgumentException("unmapped element <" + element + ">");
        }
        row.put(field.column, convert(field.kind, xml.getElementText()));
      }
      Integer registration = (Integer) row.get("registration_number");
      if (registration == null) {
        throw new IllegalArgumentException("row has no registration number");
      }
      Integer previous = sequences.get(registration);
      int seq = previous == null ? 1 : previous + 1;
      sequences.put(registration, seq);
      row.put("record_seq", seq);
      count++;
      return row;
    }

    private void close() {
      if (closed) {
        return;
      }
      closed = true;
      try {
        if (xml != null) {
          xml.close();
        }
        in.close();
      } catch (XMLStreamException | IOException e) {
        LOGGER.warn("{}: error closing bulk file", table, e);
      }
      if (tempDir != null) {
        ZipDownloadUtils.deleteDirectory(tempDir);
      }
    }
  }
}
