"""Exercise SQL from the Android bridge in disposable desktop SQLite databases."""
from pathlib import Path
import re
import sqlite3
import tempfile
import unittest

source = (Path(__file__).resolve().parents[1] / "java/Main.java").read_text("utf8")
queries = re.findall(r'"((?:CREATE TABLE|DELETE FROM|SELECT|INSERT)[^"]+)"', source)


def sql(prefix):
    matches = [q for q in queries if q.startswith(prefix)]
    if len(matches) != 1:
        raise ValueError("Review bridge query: " + prefix)
    return matches[0]


class LedgerTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.db = sqlite3.connect(Path(folder.name) / "test.db")
        self.addCleanup(self.db.close)
        self.db.executescript("""
            CREATE TABLE ledger(id INTEGER PRIMARY KEY, payload TEXT);
            CREATE TABLE config(id INTEGER PRIMARY KEY, rev INTEGER, payload TEXT);
            INSERT INTO config VALUES(1,7,'{"tags":["旧标签"]}');
            INSERT INTO ledger VALUES(1,'{"v":-878}');
            INSERT INTO ledger VALUES(0,'{"v":-1600}');
        """)
        for _ in range(2):
            for table in ("ledger", "config", "previous"):
                self.db.execute(sql("CREATE TABLE IF NOT EXISTS " + table))

    def state(self):
        return tuple(self.db.execute("SELECT * FROM " + t + " ORDER BY id").fetchall()
                     for t in ("ledger", "config", "previous"))

    def save(self, rows, clear=False):
        with self.db as db:
            rev = db.execute(sql("SELECT coalesce")).fetchone()[0]
            db.execute(sql("DELETE FROM previous"))
            if not clear:
                db.execute(sql("INSERT INTO previous SELECT -1"))
                db.execute(sql("INSERT INTO previous SELECT id"))
            db.execute(sql("DELETE FROM ledger"), (len(rows),))
            for i, value in enumerate(rows):
                db.execute(sql("INSERT OR REPLACE INTO ledger"), (i, value, i, value))
            db.execute(sql("INSERT OR REPLACE INTO config"), (rev + 1, "{}"))

    def test_upgrade_snapshot_and_clear(self):
        original = [('{"v":-1600}',), ('{"v":-878}',)]
        self.assertEqual(self.db.execute(sql("SELECT payload FROM ledger")).fetchall(), original)
        self.save(['{"v":-451}'])
        self.assertEqual(self.db.execute(sql("SELECT payload FROM previous WHERE id>")).fetchall(), original)
        self.assertEqual(self.db.execute(sql("SELECT payload FROM previous WHERE id=-1")).fetchone()[0],
                         '{"tags":["旧标签"]}')
        self.assertEqual(self.state()[:2], ([(0, '{"v":-451}')], [(1, 8, '{}')]))
        self.save([], clear=True)
        self.assertEqual(self.state(), ([], [(1, 9, '{}')], []))

    def test_failed_write_keeps_both_versions(self):
        self.save(['{"v":-451}'])
        before = self.state()
        self.db.execute("""CREATE TRIGGER fail BEFORE INSERT ON config
                           BEGIN SELECT RAISE(ABORT,'write failure'); END""")
        with self.assertRaisesRegex(sqlite3.IntegrityError, "write failure"):
            self.save(['{"v":-999}', '{"v":-100}'])
        self.assertEqual(self.state(), before)


if __name__ == "__main__":
    unittest.main()
