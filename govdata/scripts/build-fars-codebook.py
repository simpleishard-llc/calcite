#!/usr/bin/env python3
"""Builds transport/fars-codebook.tsv, the decode tables for FARS years without *NAME columns.

Usage: python3 -I build-fars-codebook.py <download-dir> <output.tsv>

<download-dir> must hold, from static.nhtsa.gov/nhtsa/downloads/FARS/{year}/National/:
  FARS{year}NationalSAS.zip for 2008-2014 (the SAS value formats are the per-year code lists)
  FARS{year}NationalCSV.zip for 2015 on (state names; county and city names from 2016)

The code lists for 1975-2007 are written out below from NHTSA's FARS Analytical User's Manual,
1975 on (DOT HS 813 706), by the eras in which each code list was in force.

Rows are year<TAB>variable<TAB>key<TAB>label; year "*" applies to every year. Where NHTSA
only reworded a code in 2010, the 2008-2009 code is given the later wording so that values
group across years; codes whose meaning differs keep their own label.
"""
import csv
import io
import re
import sys
import zipfile
from pathlib import Path

CODE_YEARS = range(2008, 2015)

WEATHER_2008_2009 = {
    1: "Clear/Cloudy", 2: "Rain", 3: "Sleet or Hail", 4: "Snow or Blowing Snow",
    5: "Fog, Smog, Smoke", 6: "Severe Crosswinds", 7: "Blowing Sand, Soil, Dirt",
    8: "Other", 9: "Unknown"}
LIGHT_2008 = {
    1: "Daylight", 2: "Dark", 3: "Dark - Lighted", 4: "Dawn", 5: "Dusk", 9: "Unknown"}
LIGHT_2009 = {
    1: "Daylight", 2: "Dark - Not Lighted", 3: "Dark - Lighted", 4: "Dawn", 5: "Dusk",
    6: "Dark - Unknown Lighting", 7: "Other", 9: "Unknown"}
COLLISION_2008_2009 = {
    0: "Not a Collision with Motor Vehicle In-Transport", 1: "Front-to-Rear",
    2: "Front-to-Front", 3: "Front-to-Side, Same Direction",
    4: "Front-to-Side, Opposite Direction", 5: "Front-to-Side, Right Angle",
    6: "Front-to-Side/Angle, Direction Not Specified", 7: "Sideswipe - Same Direction",
    8: "Sideswipe - Opposite Direction", 9: "Rear-to-Side", 10: "Rear-to-Rear",
    11: "Other", 99: "Unknown"}
# 2008-2009 first harmful event codes that do not carry the 2010 wording.
HARMFUL_2008_2009_OWN = {
    13: "Motor Vehicle In-Transport on Other Roadway", 22: "Bridge Parapet End",
    23: "Bridge Rail", 26: "Other Longitudinal Barrier", 27: "Highway Sign Post",
    28: "Overhead Sign Support", 29: "Luminaire/Light Support", 30: "Utility Pole",
    35: "Embankment - Earth", 36: "Embankment - Rock, Stone or Concrete",
    37: "Embankment - Material Unknown", 47: "Vehicle Occupant Struck or Run Over by Own Vehicle",
    54: "Falling Cargo", 60: "Cargo/Equipment Loss or Shift"}
# 2008-2009 codes with the same meaning as the same code in the 2010 list.
HARMFUL_SHARED = (1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17, 18, 19, 20, 21,
                  24, 25, 31, 32, 33, 34, 38, 39, 40, 41, 42, 43, 44, 45, 46, 48, 49, 50,
                  51, 52, 53, 55, 57, 99)

EARLY_YEARS = range(1975, 2008)

DAYS = {1: "Sunday", 2: "Monday", 3: "Tuesday", 4: "Wednesday", 5: "Thursday", 6: "Friday",
        7: "Saturday", 9: "Unknown"}
# 1975-1979 and 1980-2006; 2007 uses the 2008-2009 list.
WEATHER_1975_1979 = {
    1: "Clear", 2: "Rain", 3: "Sleet", 4: "Snow", 7: "Cloudy", 5: "Fog", 8: "Other",
    9: "Unknown"}
WEATHER_1980_1981 = {
    1: "Clear/Cloudy", 2: "Rain", 3: "Sleet", 4: "Snow", 5: "Fog", 8: "Other", 9: "Unknown"}
WEATHER_1982_2006 = {
    1: "Clear/Cloudy", 2: "Rain", 3: "Sleet or Hail", 4: "Snow", 5: "Fog",
    6: "Rain and Fog", 7: "Sleet and Fog", 8: "Other", 9: "Unknown"}
LIGHT_1975_1979 = {
    1: "Daylight", 2: "Dark", 3: "Dark - Lighted", 6: "Dawn or Dusk", 9: "Unknown"}
COLLISION_1975_2001 = {
    0: "Not a Collision with Motor Vehicle In-Transport", 1: "Front-to-Rear",
    2: "Front-to-Front", 3: "Rear-to-Rear", 4: "Angle", 5: "Sideswipe - Same Direction",
    6: "Sideswipe - Opposite Direction", 7: "Sideswipe - Direction Not Specified",
    9: "Unknown"}
HARMFUL_1975_1981 = {
    1: "Rollover/Overturn", 2: "Fire/Explosion", 3: "Immersion", 4: "Gas Inhalation",
    5: "Fell/Jumped from Vehicle", 6: "Injured In Vehicle (Non-Collision)",
    7: "Other Non-Collision", 8: "Pedestrian", 9: "Pedalcyclist", 10: "Railway Vehicle",
    11: "Live Animal", 12: "Motor Vehicle In-Transport",
    13: "Motor Vehicle In-Transport on Other Roadway", 14: "Parked Motor Vehicle",
    15: "Other Type Non-Motorist", 16: "Other Object", 17: "Bridge or Overpass",
    18: "Building", 19: "Culvert", 20: "Curb or Wall", 21: "Divider", 22: "Embankment",
    23: "Fence", 24: "Guardrail", 25: "Light Support", 26: "Sign Post",
    27: "Tree/Shrubbery", 28: "Utility Pole", 29: "Other Pole or Support",
    30: "Impact Attenuator/Crash Cushion", 31: "Other Fixed Object",
    32: "Bridge or Overpass (Passing Under)", 33: "Bridge or Overpass (Passing Over)",
    99: "Unknown"}
FUNCTION_1981_1986 = {
    1: "Principal Arterial - Interstate",
    2: "Principal Arterial - Other Urban Freeways and Expressways",
    3: "Principal Arterial - Other", 4: "Minor Arterial", 5: "Urban Collector",
    6: "Major Rural Collector", 7: "Minor Rural Collector", 8: "Local Road or Street",
    9: "Unknown"}

SENTINELS = {
    "COUNTY": {0: "NOT APPLICABLE (000)", 997: "OTHER (997)", 998: "Not Reported",
               999: "UNKNOWN (999)"},
    "CITY": {0: "NOT APPLICABLE", 9997: "Other", 9998: "Not Reported", 9999: "Unknown"}}


def sas_formats(path):
    """Parses the VALUE blocks of the .sas format program inside a FARS SAS zip."""
    with zipfile.ZipFile(path) as z:
        names = sorted(n for n in z.namelist() if n.lower().endswith(".sas"))
        text = z.read(names[0]).decode("latin-1")
    text = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
    entry = re.compile(r"\s*([^=;'\"]+?)\s*=\s*('(?:[^']|'')*'|\"[^\"]*\")")
    formats = {}
    for start in re.finditer(r"\bVALUE\s+(\$?\w+)", text, re.I):
        pos = re.compile(r"\s*(?:\([^)]*\)\s*)?").match(text, start.end()).end()
        values = {}
        found = entry.match(text, pos)
        while found:
            code = found.group(1)
            if code.isdigit():
                values[int(code)] = found.group(2)[1:-1].replace("''", "'").strip()
            found = entry.match(text, found.end())
        formats[start.group(1).upper()] = values
    return formats


def accident_rows(path):
    with zipfile.ZipFile(path) as z:
        name = [n for n in z.namelist() if re.search(r"(^|/)accident\.csv$", n, re.I)][0]
        data = z.read(name)
    try:
        text = data.decode("utf-8-sig")
    except UnicodeDecodeError:
        text = data[3 if data[:3] == b"\xef\xbb\xbf" else 0:].decode("cp1252")
    return list(csv.DictReader(io.StringIO(text)))


def year_codes(download_dir):
    out = []
    formats = {y: sas_formats(download_dir / ("FARS%dNationalSAS.zip" % y)) for y in CODE_YEARS}
    harmful_2010 = formats[2010]["FHE10F"]
    for year in CODE_YEARS:
        f = formats[year]
        if year < 2010:
            days = f["FDAYS"]
            weather = WEATHER_2008_2009
            light = LIGHT_2008 if year == 2008 else LIGHT_2009
            collision = COLLISION_2008_2009
            harmful = {c: harmful_2010[c] for c in HARMFUL_SHARED if c in harmful_2010}
            harmful.update(HARMFUL_2008_2009_OWN)
            function = formats[2010]["RFUN10F"]
        else:
            suffix = "%02dF" % (year % 100)
            days = f["DAYWK" + suffix]
            weather = f["ATMCD" + suffix]
            light = f["LGTCD" + suffix]
            collision = f["MCOLL" + suffix]
            harmful = f["FHE" + suffix]
            function = f["RFUN" + suffix]
        for variable, values in (("DAY_WEEK", days), ("WEATHER", weather), ("LGT_COND", light),
                                 ("MAN_COLL", collision), ("HARM_EV", harmful),
                                 ("ROAD_FNC", function)):
            if not values:
                raise SystemExit("no %s format for %d" % (variable, year))
            out.extend((str(year), variable, str(c), values[c]) for c in sorted(values))
    return out


def early_year_codes(harmful_2010, function_2010):
    out = []
    for year in EARLY_YEARS:
        if year < 1980:
            weather, light = WEATHER_1975_1979, LIGHT_1975_1979
        elif year < 1982:
            weather, light = WEATHER_1980_1981, LIGHT_2008
        elif year < 2007:
            weather, light = WEATHER_1982_2006, LIGHT_2008
        else:
            weather, light = WEATHER_2008_2009, LIGHT_2008
        collision = COLLISION_1975_2001 if year < 2002 else COLLISION_2008_2009
        if year < 1982:
            harmful = HARMFUL_1975_1981
        else:
            harmful = {c: harmful_2010[c] for c in HARMFUL_SHARED if c in harmful_2010}
            harmful.update(HARMFUL_2008_2009_OWN)
            if year < 2004:
                harmful[15] = "Other Type Non-Motorist"
                harmful[45] = "Transport Device Used as Equipment"
            if 2005 <= year <= 2007:
                harmful[55] = "Other Not In-Transport Motor Vehicle"
        lists = [("DAY_WEEK", DAYS), ("WEATHER", weather), ("LGT_COND", light),
                 ("MAN_COLL", collision), ("HARM_EV", harmful)]
        # The road function element is in the 1975-1980 files but was never filled in.
        if year >= 1987:
            lists.append(("ROAD_FNC", function_2010))
        elif year >= 1981:
            lists.append(("ROAD_FNC", FUNCTION_1981_1986))
        for variable, values in lists:
            out.extend((str(year), variable, str(c), values[c]) for c in sorted(values))
    return out


def geography(download_dir):
    states = {}
    for row in accident_rows(download_dir / "FARS2015NationalCSV.zip"):
        states[int(row["STATE"])] = row["STATENAME"]
    out = [("*", "STATE", str(c), states[c]) for c in sorted(states)]
    # Each county and city takes the name of the first file year that publishes it, the
    # vintage closest to the years being decoded.
    names = {"COUNTY": {}, "CITY": {}}
    years = sorted(int(m.group(1)) for m in
                   (re.match(r"FARS(\d{4})NationalCSV\.zip$", p.name) for p in
                    download_dir.iterdir()) if m and int(m.group(1)) >= 2016)
    if not years:
        raise SystemExit("no 2016+ CSV zips in %s" % download_dir)
    for year in years:
        counts = {"COUNTY": {}, "CITY": {}}
        for row in accident_rows(download_dir / ("FARS%dNationalCSV.zip" % year)):
            for variable in counts:
                key = (int(row["STATE"]), int(row[variable]))
                label = row[variable + "NAME"].strip()
                if key[1] not in SENTINELS[variable] and label:
                    tally = counts[variable].setdefault(key, {})
                    tally[label] = tally.get(label, 0) + 1
        for variable, found in counts.items():
            for key, tally in found.items():
                names[variable].setdefault(key, max(sorted(tally), key=tally.get))
    for variable in ("COUNTY", "CITY"):
        out.extend(("*", variable, str(c), label)
                   for c, label in sorted(SENTINELS[variable].items()))
        out.extend(("*", variable, "%d-%d" % key, label)
                   for key, label in sorted(names[variable].items()))
    return out


def main():
    download_dir, target = Path(sys.argv[1]), Path(sys.argv[2])
    formats_2010 = sas_formats(download_dir / "FARS2010NationalSAS.zip")
    rows = (early_year_codes(formats_2010["FHE10F"], formats_2010["RFUN10F"])
            + year_codes(download_dir) + geography(download_dir))
    with open(target, "w", encoding="utf-8", newline="\n") as handle:
        for row in rows:
            handle.write("\t".join(row) + "\n")
    print("%d entries" % len(rows))


if __name__ == "__main__":
    main()
