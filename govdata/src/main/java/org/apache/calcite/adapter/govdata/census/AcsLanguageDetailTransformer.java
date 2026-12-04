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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.govdata.geo.CensusResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Response transformer for {@code acs_language_detail} and {@code acs1_language_detail}: turns the
 * wide ACS detailed table B16001 (Language Spoken at Home by Ability to Speak English for the
 * Population 5 Years and Over) into one row per geography and language.
 *
 * <p>B16001 has two line layouts. Vintages through 2015 list 39 language categories and vintages
 * from 2016 list 42. In both, each language occupies three consecutive lines starting at line 3:
 * total speakers, speakers of English "very well", and speakers of English less than "very well".
 * Line 1 is the population 5 years and over.
 *
 * <p>A language the Census Bureau does not publish for a geography (null speaker estimate) yields
 * no row. A published zero yields a row with {@code speakers = 0}.
 */
public class AcsLanguageDetailTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(AcsLanguageDetailTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern YEAR_IN_URL = Pattern.compile("/data/(\\d{4})/acs/acs[15]\\?");
  private static final String METRO_FIELD =
      "metropolitan statistical area/micropolitan statistical area";
  static final int FIRST_VINTAGE_OF_2016_LAYOUT = 2016;
  static final String SCHEME_2005 = "2005-2015";
  static final String SCHEME_2016 = "2016-present";

  /** {language_key, Census label}, in line order, for vintages through 2015. */
  private static final String[][] LANGUAGES_2005 = {
      {"spanish", "Spanish or Spanish Creole"},
      {"french", "French (incl. Patois, Cajun)"},
      {"french_creole", "French Creole"},
      {"italian", "Italian"},
      {"portuguese_or_portuguese_creole", "Portuguese or Portuguese Creole"},
      {"german", "German"},
      {"yiddish", "Yiddish"},
      {"other_west_germanic", "Other West Germanic languages"},
      {"scandinavian", "Scandinavian languages"},
      {"greek", "Greek"},
      {"russian", "Russian"},
      {"polish", "Polish"},
      {"serbo_croatian", "Serbo-Croatian"},
      {"other_slavic", "Other Slavic languages"},
      {"armenian", "Armenian"},
      {"persian", "Persian"},
      {"gujarati", "Gujarati"},
      {"hindi", "Hindi"},
      {"urdu", "Urdu"},
      {"other_indic", "Other Indic languages"},
      {"other_indo_european_2005_scheme", "Other Indo-European languages"},
      {"chinese", "Chinese"},
      {"japanese", "Japanese"},
      {"korean", "Korean"},
      {"mon_khmer_cambodian", "Mon-Khmer, Cambodian"},
      {"hmong", "Hmong"},
      {"thai", "Thai"},
      {"laotian", "Laotian"},
      {"vietnamese", "Vietnamese"},
      {"other_asian", "Other Asian languages"},
      {"tagalog", "Tagalog"},
      {"other_pacific_island", "Other Pacific Island languages"},
      {"navajo", "Navajo"},
      {"other_native_north_american", "Other Native North American languages"},
      {"hungarian", "Hungarian"},
      {"arabic", "Arabic"},
      {"hebrew", "Hebrew"},
      {"african", "African languages"},
      {"other_and_unspecified_2005_scheme", "Other and unspecified languages"}
  };

  /** {language_key, Census label}, in line order, for vintages from 2016. */
  private static final String[][] LANGUAGES_2016 = {
      {"spanish", "Spanish"},
      {"french", "French (incl. Cajun)"},
      {"haitian", "Haitian"},
      {"italian", "Italian"},
      {"portuguese", "Portuguese"},
      {"german", "German"},
      {"yiddish_pennsylvania_dutch_other_west_germanic",
          "Yiddish, Pennsylvania Dutch or other West Germanic languages"},
      {"greek", "Greek"},
      {"russian", "Russian"},
      {"polish", "Polish"},
      {"serbo_croatian", "Serbo-Croatian"},
      {"ukrainian_or_other_slavic", "Ukrainian or other Slavic languages"},
      {"armenian", "Armenian"},
      {"persian", "Persian (incl. Farsi, Dari)"},
      {"gujarati", "Gujarati"},
      {"hindi", "Hindi"},
      {"urdu", "Urdu"},
      {"punjabi", "Punjabi"},
      {"bengali", "Bengali"},
      {"nepali_marathi_other_indic", "Nepali, Marathi, or other Indic languages"},
      {"other_indo_european_2016_scheme", "Other Indo-European languages"},
      {"telugu", "Telugu"},
      {"tamil", "Tamil"},
      {"malayalam_kannada_other_dravidian",
          "Malayalam, Kannada, or other Dravidian languages"},
      {"chinese", "Chinese (incl. Mandarin, Cantonese)"},
      {"japanese", "Japanese"},
      {"korean", "Korean"},
      {"hmong", "Hmong"},
      {"vietnamese", "Vietnamese"},
      {"khmer", "Khmer"},
      {"thai_lao_other_tai_kadai", "Thai, Lao, or other Tai-Kadai languages"},
      {"other_languages_of_asia", "Other languages of Asia"},
      {"tagalog", "Tagalog (incl. Filipino)"},
      {"ilocano_samoan_hawaiian_other_austronesian",
          "Ilocano, Samoan, Hawaiian, or other Austronesian languages"},
      {"arabic", "Arabic"},
      {"hebrew", "Hebrew"},
      {"amharic_somali_other_afro_asiatic",
          "Amharic, Somali, or other Afro-Asiatic languages"},
      {"yoruba_twi_igbo_other_western_africa",
          "Yoruba, Twi, Igbo, or other languages of Western Africa"},
      {"swahili_other_central_eastern_southern_africa",
          "Swahili or other languages of Central, Eastern, and Southern Africa"},
      {"navajo", "Navajo"},
      {"other_native_north_american", "Other Native languages of North America"},
      {"other_and_unspecified_2016_scheme", "Other and unspecified languages"}
  };

  private final CensusResponseTransformer census = new CensusResponseTransformer();

  @Override public String transform(String response, RequestContext context) {
    String objects = census.transform(response, context);
    Matcher m = YEAR_IN_URL.matcher(context.getUrl());
    if (!m.find()) {
      throw new IllegalStateException("B16001: no data year in the request URL path");
    }
    int vintage = Integer.parseInt(m.group(1));
    boolean layout2016 = vintage >= FIRST_VINTAGE_OF_2016_LAYOUT;
    String[][] languages = layout2016 ? LANGUAGES_2016 : LANGUAGES_2005;
    String scheme = layout2016 ? SCHEME_2016 : SCHEME_2005;
    try {
      JsonNode rows = MAPPER.readTree(objects);
      if (!rows.isArray()) {
        throw new IllegalStateException("B16001 " + vintage + ": response is not an array of rows");
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode row : rows) {
        addLanguageRows(out, row, languages, scheme, vintage);
      }
      LOGGER.info("B16001 {}: {} geographies -> {} language rows",
          Integer.valueOf(vintage), Integer.valueOf(rows.size()), Integer.valueOf(out.size()));
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("B16001 " + vintage + ": unparsable response", e);
    }
  }

  private static void addLanguageRows(ArrayNode out, JsonNode row, String[][] languages,
      String scheme, int vintage) {
    String name = text(row, "NAME");
    String state = row.has("state") ? text(row, "state") : null;
    String county = row.has("county") ? text(row, "county") : null;
    String cbsa = row.has(METRO_FIELD) ? text(row, METRO_FIELD) : null;
    Long population = value(row, 1, 'E', vintage);
    Long populationMoe = value(row, 1, 'M', vintage);
    for (int i = 0; i < languages.length; i++) {
      int line = 3 + 3 * i;
      Long speakers = value(row, line, 'E', vintage);
      if (speakers == null) {
        continue;
      }
      ObjectNode record = out.addObject();
      record.put("geo_name", name);
      record.put("state", state);
      record.put("county_fips", county == null ? null : state + county);
      record.put("cbsa_code", cbsa);
      record.put("language_key", languages[i][0]);
      record.put("language", languages[i][1]);
      record.put("category_scheme", scheme);
      record.put("census_variable", variable(line, 'E'));
      record.put("speakers", speakers);
      record.put("speakers_moe", value(row, line, 'M', vintage));
      record.put("speaks_english_very_well", value(row, line + 1, 'E', vintage));
      record.put("speaks_english_very_well_moe", value(row, line + 1, 'M', vintage));
      record.put("speaks_english_less_than_very_well", value(row, line + 2, 'E', vintage));
      record.put("speaks_english_less_than_very_well_moe", value(row, line + 2, 'M', vintage));
      record.put("population_5_plus", population);
      record.put("population_5_plus_moe", populationMoe);
    }
  }

  private static String variable(int line, char suffix) {
    return String.format(Locale.ROOT, "B16001_%03d%c", line, suffix);
  }

  private static String text(JsonNode row, String field) {
    JsonNode v = row.get(field);
    if (v == null || v.isNull()) {
      throw new IllegalStateException("B16001: row without '" + field + "'");
    }
    return v.asText();
  }

  /**
   * One B16001 cell. The variable must be present in the response. Null when the API returned null
   * or one of its negative annotation codes (estimates and margins are never negative).
   */
  private static Long value(JsonNode row, int line, char suffix, int vintage) {
    String variable = variable(line, suffix);
    JsonNode v = row.get(variable);
    if (v == null) {
      throw new IllegalStateException(
          "B16001 " + vintage + ": response lacks variable " + variable);
    }
    if (v.isNull()) {
      return null;
    }
    long n = Long.parseLong(v.asText());
    return n < 0 ? null : Long.valueOf(n);
  }
}
