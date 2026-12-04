#!/usr/bin/env python3
"""Builds transport/fars-codebook.tsv, the decode tables for FARS years without *NAME columns.

Usage: python3 -I build-fars-codebook.py <download-dir> <output.tsv>

<download-dir> must hold, from static.nhtsa.gov/nhtsa/downloads/FARS/{year}/National/:
  FARS{year}NationalSAS.zip for 2008-2014 (the SAS value formats are the per-year code lists)
  FARS{year}NationalCSV.zip for 2015 on (state names; county and city names from 2016)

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
    rows = year_codes(download_dir) + geography(download_dir)
    with open(target, "w", encoding="utf-8", newline="\n") as handle:
        for row in rows:
            handle.write("\t".join(row) + "\n")
    print("%d entries" % len(rows))


if __name__ == "__main__":
    main()
