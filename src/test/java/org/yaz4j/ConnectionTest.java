package org.yaz4j;

import org.junit.*;
import static org.junit.Assert.*;
import org.yaz4j.exception.*;
import java.util.List;
import java.util.logging.Logger;

@SuppressWarnings("deprecation")
public class ConnectionTest {

  static Logger logger = Logger.getLogger("ConnectionTest");

  static final String DUMMY_SUTRS = "This is dummy SUTRS record number ";

  @Test
  public void testConnectionScan() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNotNull(con);
      con.setSyntax("sutrs");
      con.connect();
      // yaz-ztest scans the terms in its dummy-words file
      ScanSet s = con.scan(new PrefixQuery("@attr 1=4 value"));
      assertNotNull(s);
      assertEquals(20, s.getSize());
      ScanTerm rec = s.get(0);
      assertNotNull(rec);
      assertEquals("VALUE", rec.getTerm());
      assertEquals(39, rec.getOccurences());
      // read scan entries check that they are sorted
      String p = "";
      for (ScanTerm r : s) {
        assertNotNull(r);
        String term = r.getTerm();
        assertTrue(p.compareTo(term) < 0);
        p = term;
      }
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    }
  }

  @Test
  public void testConnectionSorting() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNotNull(con);
      con.setSyntax("sutrs");
      con.connect();
      ResultSet s = con.search("@attr 1=4 9", Connection.QueryType.PrefixQuery);
      assertNotNull(s);
      assertEquals(s.getHitCount(), 9);


      for (Record r : s) {
        assertNotNull(r);
        assertTrue(new String(r.getContent()).startsWith(DUMMY_SUTRS));
        assertEquals("SUTRS", r.getSyntax());
      }
      // yaz-ztest accepts sort requests but does not sort, so this only
      // checks that the request succeeds
      s.sort("yaz", "1=4 <i");
      List<Record> all = s.getRecords(0, (int) s.getHitCount());
      assertEquals(9, all.size());
      for (Record r : all) {
        assertTrue(new String(r.getContent()).startsWith(DUMMY_SUTRS));
      }
      s.close();
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    }
  }

  @Test
  public void testConnectionSortBy() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNotNull(con);
      con.setSyntax("sutrs");
      con.connect();
      Query query = new PrefixQuery("@attr 1=4 9");
      query.sortBy("z3950", "1=4 <i");

      ResultSet s = con.search(query);
      assertNotNull(s);
      assertEquals(s.getHitCount(), 9);


      // yaz-ztest does not sort, so this only checks that the search with
      // a sort specification succeeds
      List<Record> all = s.getRecords(0, (int) s.getHitCount());
      assertEquals(9, all.size());
      for (Record r : all) {
        assertTrue(new String(r.getContent()).startsWith(DUMMY_SUTRS));
      }
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    }
  }

  @Test
  public void recordError() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNotNull(con);
      String failMessage = "";
      ZoomException error = null;
      try {
        // yaz-ztest returns PostScript records from part.N.ps files in its
        // working directory, and a surrogate diagnostic if there is none
        con.setSyntax("postscript");
        con.connect();
        ResultSet s = con.search(new PrefixQuery("@attr 1=4 9"));
        assertNotNull(s);
        assertEquals(9, s.getHitCount());
        s.getRecord(0);
      } catch (ZoomException ze) {
        error = ze;
        failMessage = ze.getMessage();
      }
      assertEquals("Record exception, code 14 "
        + "(Bib-1: System error in presenting records)", failMessage);
      assertNotNull(error);
      assertEquals(14, error.getCode());
      assertEquals("Bib-1", error.getDiagnosticSet());
    }
  }

  @Test
  public void testRecords() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNotNull(con);
      try {
        con.setSyntax("usmarc");
        con.connect();
        ResultSet s = con.search(new PrefixQuery("@attr 1=4 9"));
        assertNotNull(s);
        assertEquals(9, s.getHitCount());
        Record record1 = s.getRecord(0);
        assertNotNull(record1);
        Record record2 = record1.clone();
        record1.close();
        s.close();
        record2.close();
      } catch (ZoomException ze) {
        fail(ze.getMessage());
      }
    }
  }

  @Test
  public void connectionFailsConnectPort0() {
    String msg = "";
    String hostPort = "127.0.0.1:" + TestServer.closedPort();
    try (Connection con = new Connection(hostPort, 0)) {
      assertNotNull(con);
      con.option("timeout", "1");
      con.connect();
    } catch (ZoomException ze) {
      msg = ze.getMessage();
    }
    assertTrue(msg, msg.contains(hostPort));
  }

  @Test
  public void connectionFailsConnectSeparatePort() {
    String msg = "";
    int port = TestServer.closedPort();
    try (Connection con = new Connection("127.0.0.1", port)) {
      assertNotNull(con);
      con.option("timeout", "1");
      con.connect();
    } catch (ZoomException ze) {
      msg = ze.getMessage();
    }
    assertTrue(msg, msg.contains("127.0.0.1:" + port));
  }

  @Test
  public void connectionFailsSearchBadQuery() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.search(null, Connection.QueryType.PrefixQuery);
    } catch (IllegalArgumentException | ZoomException e) {
      msg = e.getMessage();
    }
    assertEquals("query cannot be null", msg);
  }

  @Test
  public void connectionFailsSearchBadQueryType() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.search("utah", null);
    } catch (IllegalArgumentException | ZoomException e) {
      msg = e.getMessage();
    }
    assertEquals("queryType cannot be null", msg);
  }

  @Test
  public void connectionFailsSearchBadQueryObject() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.search(null);
    } catch (IllegalArgumentException|ZoomException e) {
      msg = e.getMessage();
    }
    assertEquals("query cannot be null", msg);
  }

  @Test
  public void connectionFailsScanBadQueryString() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.scan((String) null);
    } catch (IllegalArgumentException|ZoomException e) {
      msg = e.getMessage();
    }
    assertEquals("query cannot be null", msg);
  }

  @Test
  public void connectionFailsScanBadQueryObject() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.scan((Query) null);
    } catch (IllegalArgumentException|ZoomException e) {
      msg = e.getMessage();
    }
    assertEquals("query cannot be null", msg);
  }

  @Test
  public void connectionNullHost() {
    String msg = "";
    try {
      new Connection(null, 0);
    } catch (IllegalArgumentException e) {
      msg = e.getMessage();
    }
    assertEquals("host cannot be null", msg);
  }

  @Test
  public void connectionClosed() {
    Connection con = new Connection(TestServer.zurl(), 0);
    con.close();
    String msg = "";
    try {
      con.option("timeout", "1");
    } catch (IllegalStateException e) {
      msg = e.getMessage();
    } finally {
      con.close();
    }
    assertEquals("Connection is closed", msg);
  }

  @Test
  public void connectionOptionInvalid1() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.option(null, null);
    } catch (IllegalArgumentException e) {
      msg = e.getMessage();
    }
    assertEquals("option name cannot be null", msg);
  }

  @Test
  public void connectionOptionInvalid2() {
    String msg = "";
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.option(null);
    } catch (IllegalArgumentException e) {
      msg = e.getMessage();
    }
    assertEquals("option name cannot be null", msg);
  }

  @Test
  public void connectionOptionGetSet() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      assertNull(con.option("v1"));
      con.option("n1", "v1");
      assertEquals("v1", con.option("n1"));
      con.setPassword("pass");
      assertEquals("pass", con.getPassword());
      con.setUsername("user");
      assertEquals("user", con.getUsername());
      assertNull(con.getDatabaseName());
      con.setDatabaseName("db");
      assertEquals("db", con.getDatabaseName());
      con.setSyntax("grs-1");
      assertEquals("grs-1", con.getSyntax());
    }
  }
}
