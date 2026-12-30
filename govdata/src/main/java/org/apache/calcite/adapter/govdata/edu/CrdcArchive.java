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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * One CRDC collection zip, read by HTTP range requests.
 * civilrightsdata.ed.gov serves one URL from load-balanced
 * backends that hold different builds of the file (different ETag, length and central directory),
 * so every request after the first carries the first response's load-balancer cookie and its
 * ETag as {@code If-Match}; a request answered by another build fails instead of being read as
 * part of the same zip.
 */
final class CrdcArchive {

  private static final int EOCD_SIG = 0x06054b50;
  private static final int CEN_SIG = 0x02014b50;
  private static final int LOC_SIG = 0x04034b50;

  private final String url;
  private String cookie;
  private String etag;
  private byte[] directory;

  /** @param year the school year's starting calendar year (2023 is 2023-24) */
  CrdcArchive(int year) {
    this.url = String.format(Locale.ROOT,
        "https://civilrightsdata.ed.gov/assets/ocr/docs/%d-%02d-crdc-data.zip",
        year, (year + 1) % 100);
  }

  String url() {
    return url;
  }

  /**
   * Downloads and decompresses one school-level CSV (for example {@code Enrollment.csv}) out of
   * the collection zip, without downloading the rest of the archive.
   */
  byte[] readSchoolCsv(String fileName) throws IOException {
    if (directory == null) {
      directory = readDirectory();
    }
    int pos = 0;
    while (pos + 46 <= directory.length && le32(directory, pos) == CEN_SIG) {
      int method = le16(directory, pos + 10);
      long compSize = le32(directory, pos + 20) & 0xFFFFFFFFL;
      long size = le32(directory, pos + 24) & 0xFFFFFFFFL;
      int nameLen = le16(directory, pos + 28);
      int extraLen = le16(directory, pos + 30);
      int commentLen = le16(directory, pos + 32);
      long localOffset = le32(directory, pos + 42) & 0xFFFFFFFFL;
      String name = new String(directory, pos + 46, nameLen, StandardCharsets.UTF_8);
      pos += 46 + nameLen + extraLen + commentLen;
      if (!isSchoolFile(name, fileName)) {
        continue;
      }
      // The local header repeats the name and extra lengths (which may differ from the central
      // directory's), so read it to find where the data starts.
      byte[] local = range("bytes=" + localOffset + "-" + (localOffset + 29));
      if (le32(local, 0) != LOC_SIG) {
        throw new IOException("CRDC: bad local header for " + name + " in " + url);
      }
      long dataStart = localOffset + 30 + le16(local, 26) + le16(local, 28);
      byte[] data = range("bytes=" + dataStart + "-" + (dataStart + compSize - 1));
      if (method == 0) {
        return data;
      }
      if (method == 8) {
        return inflate(data, size, name);
      }
      throw new IOException("CRDC: unsupported zip method " + method + " for " + name + " in "
          + url);
    }
    throw new IOException("CRDC: no school-level " + fileName + " in " + url);
  }

  /** Tail: end-of-central-directory record, which locates the central directory. */
  private byte[] readDirectory() throws IOException {
    byte[] tail = range("bytes=-65536");
    int eocd = -1;
    for (int i = tail.length - 22; i >= 0; i--) {
      if (le32(tail, i) == EOCD_SIG) {
        eocd = i;
        break;
      }
    }
    if (eocd < 0) {
      throw new IOException("CRDC: no end-of-central-directory record in " + url);
    }
    long cdSize = le32(tail, eocd + 12) & 0xFFFFFFFFL;
    long cdOffset = le32(tail, eocd + 16) & 0xFFFFFFFFL;
    if (cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
      throw new IOException("CRDC: zip64 archive not supported: " + url);
    }
    return range("bytes=" + cdOffset + "-" + (cdOffset + cdSize - 1));
  }

  /**
   * School-level entry paths: {@code SCH/x.csv} (2021-22, 2023-24), {@code CRDC/School/x.csv}
   * (2020-21) and {@code .../SCH/CRDC/CSV/x.csv} (2017-18).
   */
  private static boolean isSchoolFile(String entry, String fileName) {
    return entry.endsWith("SCH/" + fileName) || entry.endsWith("School/" + fileName)
        || entry.endsWith("SCH/CRDC/CSV/" + fileName);
  }

  private static byte[] inflate(byte[] data, long size, String name) throws IOException {
    Inflater inflater = new Inflater(true);
    try {
      inflater.setInput(data);
      ByteArrayOutputStream out = new ByteArrayOutputStream((int) size);
      byte[] buf = new byte[65536];
      while (!inflater.finished()) {
        int n = inflater.inflate(buf);
        if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
          throw new IOException("CRDC: truncated deflate stream for " + name);
        }
        out.write(buf, 0, n);
      }
      if (out.size() != size) {
        throw new IOException("CRDC: inflated " + out.size() + " bytes for "
            + name + ", central directory says " + size);
      }
      return out.toByteArray();
    } catch (DataFormatException e) {
      throw new IOException("CRDC: corrupt deflate stream for " + name, e);
    } finally {
      inflater.end();
    }
  }

  private static int le16(byte[] b, int off) {
    return ByteBuffer.wrap(b, off, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
  }

  private static int le32(byte[] b, int off) {
    return ByteBuffer.wrap(b, off, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
  }

  byte[] range(String range) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(180000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    conn.setRequestProperty("Range", range);
    if (etag != null) {
      conn.setRequestProperty("If-Match", etag);
      conn.setRequestProperty("Cookie", cookie);
    }
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != HttpURLConnection.HTTP_PARTIAL) {
      throw new IOException("HTTP " + status + " (expected 206 for " + range + ") from " + url);
    }
    if (etag == null) {
      String tag = conn.getHeaderField("ETag");
      if (tag == null) {
        throw new IOException("CRDC: no ETag on " + url);
      }
      StringBuilder cookies = new StringBuilder();
      List<String> setCookies = conn.getHeaderFields().get("Set-Cookie");
      if (setCookies != null) {
        for (String sc : setCookies) {
          if (cookies.length() > 0) {
            cookies.append("; ");
          }
          cookies.append(sc.substring(0, sc.indexOf(';') < 0 ? sc.length() : sc.indexOf(';')));
        }
      }
      etag = tag;
      cookie = cookies.toString();
    }
    try (InputStream is = CompleteBody.of(conn);
         ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
      return baos.toByteArray();
    }
  }
}
