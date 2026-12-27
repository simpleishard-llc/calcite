from pgwire_calcite import dialect
from pgwire_calcite.dialect import transpile_pg_to_calcite


def _with_db(name, sql):
    old = dialect._database_name
    dialect.set_database_name(name)
    try:
        return transpile_pg_to_calcite(sql)
    finally:
        dialect.set_database_name(old)


def test_own_database_qualifier_is_dropped():
    out = _with_db("govdata", 'SELECT * FROM "govdata"."econ"."inflation_metrics" FETCH FIRST 5 ROWS ONLY')
    assert "govdata" not in out.replace("econ", "") and '"econ"."inflation_metrics"' in out


def test_column_qualifier_is_dropped():
    out = _with_db("govdata", 'SELECT govdata.econ.t.a FROM govdata.econ.t')
    assert out.count("govdata") == 0


def test_other_database_qualifier_is_kept():
    out = _with_db("govdata", "SELECT * FROM other.econ.t")
    assert "other" in out
