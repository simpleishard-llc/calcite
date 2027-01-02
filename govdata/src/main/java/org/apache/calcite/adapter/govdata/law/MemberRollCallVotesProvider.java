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
// storage-provider-guard:ignore-file - audited: every filesystem op here targets a local temp
// file from StagingDirectory.newTempFile, never an object-store URI.

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.StorageAwareDataProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProviderFactory;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * DataProvider for {@code member_roll_call_votes}: how each member of the House and Senate voted
 * on each roll call, one row per member per vote.
 *
 * <p>Sources are the chambers' own roll-call XML, no key needed. The House Clerk publishes
 * {@code clerk.house.gov/evs/{year}/roll{NNN}.xml} (1990 onward), numbered from 1 within the
 * calendar year. Its vote listing, {@code clerk.house.gov/Votes/MemberVotes}, shows the newest
 * roll first, which gives the last number of a year; the error answers for a roll that does not
 * exist are not used to find the end, because the same answers are given for one that cannot be
 * served. The Clerk serves no XML for a roll numbered above {@link #LAST_HOUSE_XML_ROLL}, so
 * those are read from the vote's page, {@code clerk.house.gov/Votes/{year}{NNNN}}. The
 * Senate publishes {@code senate.gov/legislative/LIS/roll_call_votes/vote{congress}{session}/
 * vote_{congress}_{session}_{NNNNN}.xml} (101st Congress, 1989 onward) and a per-session menu,
 * {@code roll_call_lists/vote_menu_{congress}_{session}.xml}, that lists the vote numbers; a
 * missing Senate vote file answers with a redirect to an HTML page rather than a 404, so the menu
 * is the only safe way to enumerate. A menu URL for a session with no menu yet is answered with
 * the menu of an earlier session, so the Congress and session the menu states are checked against
 * the ones requested. The {@code year} dimension is the calendar year of the session; the
 * Congress and session follow from it.
 *
 * <p>The Senate's site refuses some requests from a crawl, so each Senate vote file is kept in
 * the raw cache and re-requested only while the Senate may still be revising it (see
 * {@link #isReusable}); live requests are spaced apart. A file is cached as soon as it parses, so
 * a run that fails part way leaves its progress for the next one.
 *
 * <p>A file that cannot be fetched or parsed throws: the Senate menu names every vote, and the
 * House numbers every roll from 1 to its last, so a missing roll is a fault to fix, not a vote
 * to skip.
 */
public class MemberRollCallVotesProvider implements StorageAwareDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(MemberRollCallVotesProvider.class);

  static final String TABLE = "member_roll_call_votes";

  /** First calendar year of the House Clerk's roll-call XML (verified live 2026-11-15). */
  static final int HOUSE_FIRST_YEAR = 1990;

  /** First calendar year of the Senate's roll-call XML, the 101st Congress (verified live). */
  static final int SENATE_FIRST_YEAR = 1989;

  private static final String HOUSE_SITE = "https://clerk.house.gov/evs";
  private static final String HOUSE_VOTES = "https://clerk.house.gov/Votes";
  private static final String SENATE_SITE = "https://www.senate.gov/legislative/LIS";

  /** The House Clerk prints the month in capitals in its older files ("3-JAN-2001"). */
  private static final DateTimeFormatter HOUSE_DATE =
      new DateTimeFormatterBuilder().parseCaseInsensitive()
          .appendPattern("d-MMM-uuuu").toFormatter(Locale.US);
  private static final DateTimeFormatter HOUSE_PAGE_DATE =
      DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);
  private static final DateTimeFormatter SENATE_DATE =
      DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.US);

  /** Highest roll number the Clerk serves as XML; higher ones answer 404 (2007, to 1186). */
  static final int LAST_HOUSE_XML_ROLL = 999;

  private static final int PAGE_ATTEMPTS = 4;
  private static final long PAGE_PAUSE_MS = 500L;

  private static final Pattern BIOGUIDE = Pattern.compile("[A-Z]\\d{6}$");

  private static final String SENATE_CACHE = "law/senate_roll_call_votes";

  /** A vote this recent is still being corrected, so its cached copy is not used. */
  static final int REVISION_DAYS = 14;

  /** Longest a cached Senate vote is used before it is requested again, for late corrections. */
  static final int CACHE_DAYS = 30;

  /** Pause before each live Senate vote request. */
  private static final long SENATE_REQUEST_PAUSE_MS = 1000L;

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

  /**
   * Whether a cached Senate vote file still stands for the published one: the vote is older than
   * {@link #REVISION_DAYS} and the copy is younger than {@link #CACHE_DAYS}.
   */
  static boolean isReusable(LocalDate voteDate, LocalDate cachedOn, LocalDate today) {
    return voteDate.isBefore(today.minusDays(REVISION_DAYS))
        && cachedOn.isAfter(today.minusDays(CACHE_DAYS));
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("MemberRollCallVotesProvider does not serve table '"
          + config.getName() + "'");
    }
    String yearText = variables.get("year");
    if (yearText == null || yearText.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' dimension is required");
    }
    int year = Integer.parseInt(yearText);
    if (year < SENATE_FIRST_YEAR) {
      throw new IOException(TABLE + ": no roll-call XML before " + SENATE_FIRST_YEAR
          + " (requested " + year + ")");
    }
    int congress = congressOf(year);
    int session = year % 2 == 1 ? 1 : 2;

    List<Integer> senateRolls = fetchSenateRollNumbers(year, congress, session);
    LOGGER.info("{}: {} Senate menu lists {} roll calls", TABLE, year, senateRolls.size());
    int lastHouseRoll = year < HOUSE_FIRST_YEAR ? 0 : fetchLastHouseRoll(year, congress, session);
    LOGGER.info("{}: {} House has {} roll calls", TABLE, year, lastHouseRoll);
    return new RowIterator(year, congress, session, senateRolls, lastHouseRoll);
  }

  /** The Congress sitting in a calendar year: the 1st met in 1789, one per two years. */
  static int congressOf(int year) {
    return (year - 1789) / 2 + 1;
  }

  private static List<Integer> fetchSenateRollNumbers(int year, int congress, int session)
      throws IOException {
    String url = SENATE_SITE + "/roll_call_lists/vote_menu_" + congress + "_" + session + ".xml";
    File xml = StagingDirectory.newTempFile("senate-vote-menu-", ".xml");
    try {
      ZipDownloadUtils.downloadToFile(url, null, xml);
      try (InputStream in = new FileInputStream(xml)) {
        return senateRollNumbers(in, url, year, LocalDate.now(ZoneId.systemDefault()).getYear());
      } catch (XMLStreamException e) {
        throw new IOException(url + ": failed to parse the vote menu", e);
      }
    } finally {
      Files.deleteIfExists(xml.toPath());
    }
  }

  /**
   * The vote numbers of a year's Senate menu; none when the answer is an earlier session's menu,
   * which only a year that is not yet over can get, having no menu of its own.
   */
  static List<Integer> senateRollNumbers(InputStream in, String url, int year, int currentYear)
      throws XMLStreamException, IOException {
    XMLStreamReader r = newReader(in);
    Integer menuCongress = null;
    Integer menuSession = null;
    List<Integer> numbers = new ArrayList<Integer>();
    while (r.hasNext()) {
      if (r.next() != XMLStreamConstants.START_ELEMENT) {
        continue;
      }
      switch (r.getLocalName()) {
      case "congress": menuCongress = Integer.valueOf(r.getElementText().trim()); break;
      case "session": menuSession = Integer.valueOf(r.getElementText().trim()); break;
      case "vote_number": numbers.add(Integer.valueOf(r.getElementText().trim())); break;
      default: break;
      }
    }
    if (menuCongress == null || menuSession == null) {
      throw new IOException(url + ": the vote menu states no congress and session");
    }
    int congress = congressOf(year);
    int session = year % 2 == 1 ? 1 : 2;
    if (menuCongress.intValue() == congress && menuSession.intValue() == session) {
      return numbers;
    }
    boolean earlier = menuCongress.intValue() < congress
        || menuCongress.intValue() == congress && menuSession.intValue() < session;
    if (earlier && year >= currentYear) {
      LOGGER.info("{}: no Senate menu for {} yet; answered with Congress {} session {}", TABLE,
          year, menuCongress, menuSession);
      return new ArrayList<Integer>();
    }
    throw new IOException(url + ": answered with the menu of Congress " + menuCongress
        + " session " + menuSession);
  }

  private static int fetchLastHouseRoll(int year, int congress, int session)
      throws IOException {
    String url = HOUSE_VOTES + "/MemberVotes?CongressNum=" + congress + "&Session="
        + (session == 1 ? "1st" : "2nd");
    return lastHouseRoll(loadPage(url), url, year,
        LocalDate.now(ZoneId.systemDefault()).getYear());
  }

  /**
   * The newest roll number of a year on the Clerk's vote listing; 0 when the listing says there
   * are no votes, which only a year that is not yet over can say.
   */
  static int lastHouseRoll(Document listing, String url, int year, int currentYear)
      throws IOException {
    Pattern link = Pattern.compile("^/Votes/" + year + "(\\d+)(\\?.*)?$");
    int last = 0;
    for (Element a : listing.select("a[href^=/Votes/" + year + "]")) {
      Matcher m = link.matcher(a.attr("href"));
      if (m.matches()) {
        last = Math.max(last, Integer.parseInt(m.group(1)));
      }
    }
    if (last == 0 && (year < currentYear || !listing.text().contains("No Votes Found"))) {
      throw new IOException(url + ": lists no roll call of " + year);
    }
    return last;
  }

  private static Document loadPage(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= PAGE_ATTEMPTS; attempt++) {
      try {
        Thread.sleep(PAGE_PAUSE_MS * attempt);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted before requesting " + url, ie);
      }
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      try {
        conn.setRequestProperty("User-Agent", "Apache-Calcite-GovData/1.0");
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(60000);
        NetworkOutageWait.connect(conn);
        int status = conn.getResponseCode();
        if (status != HttpURLConnection.HTTP_OK) {
          last = new IOException("HTTP " + status + " from " + url);
          continue;
        }
        try (InputStream in = conn.getInputStream()) {
          return Jsoup.parse(in, StandardCharsets.UTF_8.name(), url);
        }
      } catch (IOException e) {
        last = e;
      } finally {
        conn.disconnect();
      }
    }
    throw new IOException("Failed after " + PAGE_ATTEMPTS + " attempts: " + url, last);
  }

  private static XMLStreamReader newReader(InputStream in) throws XMLStreamException {
    XMLInputFactory f = XMLInputFactory.newInstance();
    f.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
    f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
    return f.createXMLStreamReader(in);
  }

  /** Reads the Senate votes named by the menu, then the House rolls up to the listed last one. */
  private final class RowIterator implements Iterator<Map<String, Object>> {
    private final int year;
    private final int congress;
    private final int session;
    private final Deque<Integer> senateRolls;
    private final int lastHouseRoll;
    private int nextHouseRoll = 1;
    private final Deque<Map<String, Object>> rows = new ArrayDeque<Map<String, Object>>();

    RowIterator(int year, int congress, int session, List<Integer> senateRolls,
        int lastHouseRoll) {
      this.year = year;
      this.congress = congress;
      this.session = session;
      this.senateRolls = new ArrayDeque<Integer>(senateRolls);
      this.lastHouseRoll = lastHouseRoll;
    }

    @Override public boolean hasNext() {
      while (rows.isEmpty()) {
        try {
          if (!senateRolls.isEmpty()) {
            readSenate(senateRolls.removeFirst().intValue(), rows);
          } else if (nextHouseRoll <= lastHouseRoll) {
            readHouse(nextHouseRoll++, rows);
          } else {
            return false;
          }
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
      }
      return true;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return rows.removeFirst();
    }

    private void readSenate(int roll, Deque<Map<String, Object>> out) throws IOException {
      String name = String.format(Locale.ROOT, "vote_%d_%d_%05d.xml", congress, session, roll);
      String url = SENATE_SITE + "/roll_call_votes/vote" + congress + session + "/" + name;
      StorageProvider sp = storageProvider();
      String cachePath = sp.resolvePath(cacheBaseDir,
          SENATE_CACHE + "/" + congress + "_" + session + "/" + name);
      File xml = StagingDirectory.newTempFile("senate-vote-", ".xml");
      try {
        if (sp.exists(cachePath)) {
          try (InputStream in = sp.openInputStream(cachePath)) {
            Files.copy(in, xml.toPath(), StandardCopyOption.REPLACE_EXISTING);
          }
          Deque<Map<String, Object>> cached = new ArrayDeque<Map<String, Object>>();
          parseSenateFile(xml, url, roll, cached);
          LocalDate cachedOn =
              Instant.ofEpochMilli(sp.getMetadata(cachePath).getLastModified())
                  .atZone(ZoneId.systemDefault()).toLocalDate();
          if (isReusable(LocalDate.parse((String) cached.getFirst().get("vote_date")), cachedOn,
              LocalDate.now(ZoneId.systemDefault()))) {
            out.addAll(cached);
            return;
          }
        }
        pauseBeforeSenateRequest(url);
        ZipDownloadUtils.downloadToFile(url, null, xml);
        parseSenateFile(xml, url, roll, out);
        try (InputStream in = new FileInputStream(xml)) {
          sp.writeFile(cachePath, in);
        }
      } finally {
        Files.deleteIfExists(xml.toPath());
      }
    }

    private void parseSenateFile(File xml, String url, int roll, Deque<Map<String, Object>> out)
        throws IOException {
      try (InputStream in = new FileInputStream(xml)) {
        parseSenate(in, url, year, congress, session, roll, out);
      } catch (XMLStreamException e) {
        throw new IOException(url + ": failed to parse", e);
      }
    }

    private void readHouse(int roll, Deque<Map<String, Object>> out) throws IOException {
      if (roll > LAST_HOUSE_XML_ROLL) {
        String page = HOUSE_VOTES + "/" + year + roll;
        parseHousePage(loadPage(page), page, year, congress, session, roll, out);
        return;
      }
      String url = String.format(Locale.ROOT, "%s/%d/roll%03d.xml", HOUSE_SITE, year, roll);
      File xml = StagingDirectory.newTempFile("house-roll-", ".xml");
      try {
        ZipDownloadUtils.downloadToFile(url, null, xml);
        try (InputStream in = new FileInputStream(xml)) {
          parseHouse(in, url, year, congress, session, roll, out);
        } catch (XMLStreamException e) {
          throw new IOException(url + ": failed to parse", e);
        }
      } finally {
        Files.deleteIfExists(xml.toPath());
      }
    }
  }

  private static void pauseBeforeSenateRequest(String url) throws IOException {
    try {
      Thread.sleep(SENATE_REQUEST_PAUSE_MS);
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted before requesting " + url, ie);
    }
  }

  /** Parses one Senate roll-call XML into one row per member. */
  static void parseSenate(InputStream in, String url, int year, int congress, int session,
      int roll, Deque<Map<String, Object>> out) throws XMLStreamException, IOException {
    XMLStreamReader r = newReader(in);
    String voteDate = null;
    String question = null;
    String result = null;
    String document = null;
    List<Map<String, Object>> members = new ArrayList<Map<String, Object>>();
    Map<String, Object> member = null;
    List<String> path = new ArrayList<String>();
    while (r.hasNext()) {
      int ev = r.next();
      if (ev == XMLStreamConstants.START_ELEMENT) {
        String name = r.getLocalName();
        path.add(name);
        if ("member".equals(name)) {
          member = new LinkedHashMap<String, Object>();
        } else if (member != null) {
          String text = r.getElementText().trim();
          path.remove(path.size() - 1);
          switch (name) {
          case "last_name": member.put("member_last_name", text); break;
          case "first_name": member.put("member_first_name", text); break;
          case "party": member.put("party", text); break;
          case "state": member.put("state", text); break;
          case "vote_cast": member.put("vote_cast", text); break;
          case "lis_member_id": member.put("lis_member_id", text); break;
          default: break;
          }
        } else if ("vote_date".equals(name) && path.size() == 2) {
          voteDate = r.getElementText().trim();
          path.remove(path.size() - 1);
        } else if ("question".equals(name) && path.size() == 2) {
          question = r.getElementText().trim();
          path.remove(path.size() - 1);
        } else if ("vote_result".equals(name) && path.size() == 2) {
          result = r.getElementText().trim();
          path.remove(path.size() - 1);
        } else if ("document_name".equals(name)) {
          document = r.getElementText().trim();
          path.remove(path.size() - 1);
        }
      } else if (ev == XMLStreamConstants.END_ELEMENT) {
        if ("member".equals(r.getLocalName()) && member != null) {
          members.add(member);
          member = null;
        }
        if (!path.isEmpty()) {
          path.remove(path.size() - 1);
        }
      }
    }
    if (members.isEmpty()) {
      throw new IOException(url + ": no <member> elements; the Senate roll-call XML changed shape");
    }
    if (voteDate == null) {
      throw new IOException(url + ": no <vote_date>");
    }
    String isoDate = isoDate(voteDate.split(",")[0] + "," + voteDate.split(",")[1], SENATE_DATE,
        url);
    for (Map<String, Object> m : members) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(year));
      row.put("chamber", "Senate");
      row.put("congress", Integer.valueOf(congress));
      row.put("session_number", Integer.valueOf(session));
      row.put("roll_number", Integer.valueOf(roll));
      row.put("vote_date", isoDate);
      putIfSet(row, "vote_question", question);
      putIfSet(row, "vote_result", result);
      putIfSet(row, "legis_num", document);
      row.putAll(m);
      row.put("source_url", url);
      out.addLast(row);
    }
  }

  /** Parses one House roll-call XML into one row per recorded vote. */
  static void parseHouse(InputStream in, String url, int year, int congress, int session,
      int roll, Deque<Map<String, Object>> out) throws XMLStreamException, IOException {
    XMLStreamReader r = newReader(in);
    String voteDate = null;
    String question = null;
    String result = null;
    String legisNum = null;
    String voteDesc = null;
    List<Map<String, Object>> members = new ArrayList<Map<String, Object>>();
    Map<String, Object> member = null;
    while (r.hasNext()) {
      if (r.next() != XMLStreamConstants.START_ELEMENT) {
        continue;
      }
      String name = r.getLocalName();
      switch (name) {
      case "action-date": voteDate = r.getElementText().trim(); break;
      case "vote-question": question = r.getElementText().trim(); break;
      case "vote-result": result = r.getElementText().trim(); break;
      case "legis-num": legisNum = r.getElementText().trim(); break;
      case "vote-desc": voteDesc = r.getElementText().trim(); break;
      case "recorded-vote": member = new LinkedHashMap<String, Object>(); break;
      case "legislator":
        if (member == null) {
          throw new IOException(url + ": <legislator> outside <recorded-vote>");
        }
        putIfSet(member, "bioguide_id", r.getAttributeValue(null, "name-id"));
        putIfSet(member, "party", r.getAttributeValue(null, "party"));
        putIfSet(member, "state", r.getAttributeValue(null, "state"));
        member.put("member_last_name", r.getElementText().trim());
        break;
      case "vote":
        if (member == null) {
          throw new IOException(url + ": <vote> outside <recorded-vote>");
        }
        member.put("vote_cast", r.getElementText().trim());
        members.add(member);
        member = null;
        break;
      default: break;
      }
    }
    if (members.isEmpty() && voteDesc != null && voteDesc.contains("was vacated")) {
      // The Clerk keeps the number of a roll that was vacated by unanimous consent and publishes
      // it with no recorded votes; it records no member's vote, so it contributes no rows.
      return;
    }
    if (members.isEmpty()) {
      throw new IOException(url + ": no <recorded-vote> elements; the House roll-call XML "
          + "changed shape");
    }
    if (voteDate == null) {
      throw new IOException(url + ": no <action-date>");
    }
    String isoDate = isoDate(voteDate, HOUSE_DATE, url);
    for (Map<String, Object> m : members) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(year));
      row.put("chamber", "House");
      row.put("congress", Integer.valueOf(congress));
      row.put("session_number", Integer.valueOf(session));
      row.put("roll_number", Integer.valueOf(roll));
      row.put("vote_date", isoDate);
      putIfSet(row, "vote_question", question);
      putIfSet(row, "vote_result", result);
      putIfSet(row, "legis_num", legisNum);
      row.putAll(m);
      row.put("source_url", url);
      out.addLast(row);
    }
  }

  /**
   * Parses the Clerk's page for one roll call into one row per member, in the words of the XML:
   * party as its initial and the measure number without periods ("H R 505").
   */
  static void parseHousePage(Document page, String url, int year, int congress, int session,
      int roll, Deque<Map<String, Object>> out) throws IOException {
    Element heading = page.selectFirst(".roll-call-first-col .first-row.heading");
    if (heading == null) {
      throw new IOException(url + ": no vote heading; the House vote page changed shape");
    }
    String[] dateParts = heading.text().split("\\|")[0].split(",");
    if (dateParts.length < 2) {
      throw new IOException(url + ": unreadable vote date '" + heading.text() + "'");
    }
    String isoDate = isoDate(dateParts[0] + "," + dateParts[1], HOUSE_PAGE_DATE, url);
    String question = null;
    String result = null;
    for (Element label : page.select(".roll-call-first-col p > label")) {
      if ("Vote Question:".equals(label.text())) {
        question = label.parent().ownText().trim();
      } else if ("Status:".equals(label.text())) {
        result = label.parent().ownText().trim();
      }
    }
    Element measure = page.selectFirst("h1#pageDetail span.legisNum");
    String legisNum = measure == null ? null
        : measure.text().replace(".", "").toUpperCase(Locale.ROOT).trim();
    List<Element> members = page.select("tbody#member-votes > tr:not(:has(td#nomatch))");
    if (members.isEmpty()) {
      throw new IOException(url + ": no member vote rows; the House vote page changed shape");
    }
    for (Element m : members) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(year));
      row.put("chamber", "House");
      row.put("congress", Integer.valueOf(congress));
      row.put("session_number", Integer.valueOf(session));
      row.put("roll_number", Integer.valueOf(roll));
      row.put("vote_date", isoDate);
      putIfSet(row, "vote_question", question);
      putIfSet(row, "vote_result", result);
      putIfSet(row, "legis_num", legisNum);
      Element profile = m.selectFirst("td[data-label=member] > a");
      if (profile != null) {
        Matcher id = BIOGUIDE.matcher(profile.attr("href"));
        if (id.find()) {
          row.put("bioguide_id", id.group());
        }
      }
      String party = cell(m, "td[data-label=party]", url);
      row.put("party", party.substring(0, 1));
      row.put("state", cell(m, "td[data-label=state].visible-sm", url));
      row.put("member_last_name", cell(m, "td[data-label=member]", url));
      row.put("vote_cast", cell(m, "td[data-label=vote]", url));
      row.put("source_url", url);
      out.addLast(row);
    }
  }

  private static String cell(Element row, String selector, String url) throws IOException {
    Element cell = row.selectFirst(selector);
    if (cell == null || cell.text().isEmpty()) {
      throw new IOException(url + ": a member vote row has no " + selector);
    }
    return cell.text();
  }

  private static void putIfSet(Map<String, Object> row, String key, String value) {
    if (value != null && !value.isEmpty()) {
      row.put(key, value);
    }
  }

  private static String isoDate(String text, DateTimeFormatter format, String url)
      throws IOException {
    try {
      return LocalDate.parse(text.trim(), format).toString();
    } catch (java.time.format.DateTimeParseException e) {
      throw new IOException(url + ": unparseable vote date '" + text + "'", e);
    }
  }
}
