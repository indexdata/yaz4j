package org.yaz4j;

import org.junit.*;
import static org.junit.Assert.*;
import org.yaz4j.exception.*;

@SuppressWarnings("deprecation")
public class ExceptionsTest {

  @Test
  public void testNullPointers4() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new CQLQuery(null));
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("query string cannot be null", npe.getMessage());
    }
  }
  
  @Test
  public void testNullPointers5() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new PrefixQuery(null));
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("query string cannot be null", npe.getMessage());
    }
  }

  @Test
  public void testNullPointers15() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new PrefixQuery("@attr 1=4 water"));
      s.sort(null, null);
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("sort type cannot be null", npe.getMessage());
    }
  }
  
  @Test
  public void testNullPointers16() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new PrefixQuery("@attr 1=4 water"));
      s.sort("some", null);
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("sort spec cannot be null", npe.getMessage());
    }
  }
  
  @Test
  public void testNullPointers17() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new PrefixQuery("@attr 1=4 water"));
      Record r = s.getRecord(0);
      r.get(null);
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("type cannot be null", npe.getMessage());
    }
  }
  
  @Test
  public void testRecordUnknownType() {
    try {
      Connection conn = new Connection(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      ResultSet s = conn.search(new PrefixQuery("@attr 1=4 water"));
      Record r = s.getRecord(0);
      byte[] b = r.get("unknownType");
      String str = new String(b);
      assertEquals("", str);
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    }
  }
  
  @Test
  public void testNullPointers19() {
    try {
      ConnectionExtended conn = new ConnectionExtended(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      Package p = conn.getPackage(null);
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("type cannot be null", npe.getMessage());
    }
  }
  
  @Test
  public void testPackageOptionValueNull() {
    try {
      ConnectionExtended conn = new ConnectionExtended(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      Package p = conn.getPackage("some");
      p.option("some", null);
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    }
  }
  
  @Test
  public void testPackageNameNull() {
    try {
      ConnectionExtended conn = new ConnectionExtended(TestServer.zurl(), 0);
      conn.setSyntax("sutrs");
      conn.connect();
      Package p = conn.getPackage("some");
      p.option(null);
      fail("NPE not raised");
    } catch (ZoomException ze) {
      fail(ze.getMessage());
    } catch (IllegalArgumentException npe) {
      assertEquals("option name cannot be null", npe.getMessage());
    }
  }

  @Test
  public void bib1DiagnosticWithAdditionalInfo() {
    // yaz-ztest only serves the Default, db* and Slow databases
    try (Connection conn = new Connection(TestServer.hostPort() + "/nosuchdb", 0)) {
      conn.connect();
      conn.search(new PrefixQuery("@attr 1=4 9"));
      fail("search should fail");
    } catch (ZoomException ze) {
      assertTrue(ze instanceof Bib1Exception);
      assertEquals("Bib1Exception: Error Code = 109 (DatabaseUnavailable): nosuchdb",
        ze.getMessage());
      assertEquals(109, ze.getCode());
      assertEquals("Bib-1", ze.getDiagnosticSet());
      assertEquals("nosuchdb", ze.getAdditionalInfo());
    }
  }

  @Test
  public void sruDiagnostic() {
    // The SRU server rejects the unknown URL parameter foo
    String url = "http://" + TestServer.hostPort() + "/Default?foo=1";
    try (Connection conn = new Connection(url, 0)) {
      conn.option("sru", "get");
      conn.connect();
      conn.search(new CQLQuery("9"));
      fail("search should fail");
    } catch (ZoomException ze) {
      // Still a Bib1Exception, for compatibility with earlier releases.
      assertTrue(ze instanceof Bib1Exception);
      assertEquals("SRU diagnostic: Error Code = 8 (Unsupported parameter): foo",
        ze.getMessage());
      assertEquals(8, ze.getCode());
      assertEquals("info:srw/diagnostic/1", ze.getDiagnosticSet());
      assertEquals("foo", ze.getAdditionalInfo());
    }
  }

  @Test
  public void httpError() {
    // yaz-ztest answers SRU requests for unknown databases with 404
    String url = "http://" + TestServer.hostPort() + "/nosuchdb";
    try (Connection conn = new Connection(url, 0)) {
      conn.option("sru", "get");
      conn.connect();
      conn.search(new CQLQuery("9"));
      fail("search should fail");
    } catch (ZoomException ze) {
      // Still a Bib1Exception, for compatibility with earlier releases.
      assertTrue(ze instanceof Bib1Exception);
      assertEquals("HTTP error: Error Code = 404 (Not Found)", ze.getMessage());
      assertEquals(404, ze.getCode());
      assertEquals("HTTP", ze.getDiagnosticSet());
      assertNull(ze.getAdditionalInfo());
    }
  }

  @Test
  public void connectionError() {
    String hostPort = "127.0.0.1:" + TestServer.closedPort();
    try (Connection conn = new Connection(hostPort, 0)) {
      conn.connect();
      fail("connect should fail");
    } catch (ZoomException ze) {
      assertTrue(ze instanceof ConnectionUnavailableException);
      assertEquals("Connection could not be made to " + hostPort, ze.getMessage());
      assertEquals(10000, ze.getCode());
      assertEquals("ZOOM", ze.getDiagnosticSet());
    }
  }
}
