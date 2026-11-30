package org.yaz4j;

import org.junit.Test;
import static org.junit.Assert.*;
import org.yaz4j.exception.*;

/**
 * Tests the mapping of YAZ errors to exceptions without a server.
 */
public class ExceptionUtilTest {

  private static final String HOST = "example.com:210";

  private static ZoomException error(int code, String errMsg, String addinfo,
    String diagset) {
    return ExceptionUtil.getError(code, errMsg, addinfo, diagset, HOST);
  }

  private static void assertDetails(ZoomException e, int code, String set,
    String addinfo) {
    assertEquals(code, e.getCode());
    assertEquals(set, e.getDiagnosticSet());
    assertEquals(addinfo, e.getAdditionalInfo());
  }

  @Test
  public void bib1() {
    ZoomException e = error(114, "Unsupported Use attribute", "9999", "Bib-1");
    assertEquals(Bib1Exception.class, e.getClass());
    assertEquals("Bib1Exception: Error Code = 114 (UnsupportedUseAttribute): 9999",
      e.getMessage());
    assertDetails(e, 114, "Bib-1", "9999");
  }

  @Test
  public void bib1WithoutAdditionalInfo() {
    ZoomException e = error(114, "Unsupported Use attribute", null, "Bib-1");
    assertEquals("Bib1Exception: Error Code = 114 (UnsupportedUseAttribute)",
      e.getMessage());
  }

  @Test
  public void bib1MissingFromTableUsesYazMessage() {
    ZoomException e = error(1005,
      "Response records in Search response not supported", null, "Bib-1");
    assertEquals("Bib1Exception: Error Code = 1005 "
      + "(Response records in Search response not supported)", e.getMessage());
  }

  @Test
  public void bib1MissingFromTableWithoutYazMessage() {
    ZoomException e = error(1005, null, null, "Bib-1");
    assertEquals("Bib1Exception: Error Code = 1005 (Unknown Error)",
      e.getMessage());
  }

  @Test
  public void sru() {
    ZoomException e = error(16, "Unsupported index", "dc.foo",
      "info:srw/diagnostic/1");
    assertEquals(SRUDiagnosticException.class, e.getClass());
    assertEquals("SRU diagnostic: Error Code = 16 (Unsupported index): dc.foo",
      e.getMessage());
    assertDetails(e, 16, "info:srw/diagnostic/1", "dc.foo");
  }

  @Test
  public void sruUnknownToYaz() {
    ZoomException e = error(9999, null, null, "info:srw/diagnostic/1");
    assertEquals(SRUDiagnosticException.class, e.getClass());
    assertEquals("SRU diagnostic: Error Code = 9999", e.getMessage());
  }

  @Test
  public void http() {
    ZoomException e = error(401, "Unauthorized", null, "HTTP");
    assertEquals(HTTPException.class, e.getClass());
    assertEquals("HTTP error: Error Code = 401 (Unauthorized)", e.getMessage());
    assertDetails(e, 401, "HTTP", null);
  }

  @Test
  public void otherDiagnosticSet() {
    ZoomException e = error(3, "Unknown error and diagnostic set", null,
      "diag-1");
    assertEquals(Bib1Exception.class, e.getClass());
    assertEquals("Diagnostic set diag-1: Error Code = 3 "
      + "(Unknown error and diagnostic set)", e.getMessage());
  }

  @Test
  public void connect() {
    ZoomException e = error(10000, "Connect failed", HOST, "ZOOM");
    assertEquals(ConnectionUnavailableException.class, e.getClass());
    assertEquals("Connection could not be made to " + HOST, e.getMessage());
    assertDetails(e, 10000, "ZOOM", HOST);
  }

  @Test
  public void zoomErrorWithoutDiagnosticSet() {
    ZoomException e = error(10000, "Connect failed", null, null);
    assertEquals(ConnectionUnavailableException.class, e.getClass());
    assertEquals("ZOOM", e.getDiagnosticSet());
  }

  @Test
  public void init() {
    ZoomException e = error(10005, "Init rejected", "bad password", "ZOOM");
    assertEquals(InitRejectedException.class, e.getClass());
    assertEquals("Server " + HOST + " rejected our init request: bad password",
      e.getMessage());
  }

  @Test
  public void timeout() {
    ZoomException e = error(10007, "Timeout", null, "ZOOM");
    assertEquals(ConnectionTimeoutException.class, e.getClass());
    assertEquals("Server " + HOST + " timed out handling our request",
      e.getMessage());
  }

  @Test
  public void invalidQuery() {
    ZoomException e = error(10010, "Invalid query", "@attr", "ZOOM");
    assertEquals(InvalidQueryException.class, e.getClass());
    assertEquals("The query requested is not valid or not supported: @attr",
      e.getMessage());
  }

  @Test
  public void queryParseErrors() {
    for (int code = 10011; code <= 10014; code++) {
      ZoomException e = error(code, "CQL parsing error", "a and", "ZOOM");
      assertEquals(InvalidQueryException.class, e.getClass());
      assertEquals("The query requested is not valid or not supported: "
        + "CQL parsing error: a and", e.getMessage());
      assertDetails(e, code, "ZOOM", "a and");
    }
  }

  @Test
  public void implementationErrors() {
    int[] codes = {10001, 10002, 10003, 10004, 10006, 10008, 10009,
      10015, 10016, 10017, 10018, 10099};
    for (int code : codes) {
      ZoomException e = error(code, "Some error", null, "ZOOM");
      assertEquals(ZoomImplementationException.class, e.getClass());
      assertEquals("A fatal error occurred in Yaz: " + code + " - Some error",
        e.getMessage());
    }
  }

  @Test
  public void implementationErrorWithoutMessage() {
    ZoomException e = error(10004, null, HOST, "ZOOM");
    assertEquals("A fatal error occurred in Yaz: 10004: " + HOST,
      e.getMessage());
  }

  @Test
  public void recordError() {
    ZoomException e = ExceptionUtil.getRecordError(238,
      "Record not available in requested syntax", "1.2.840.10003.5.109.3",
      "Bib-1");
    assertEquals(ZoomException.class, e.getClass());
    assertEquals("Record exception, code 238 (Bib-1: Record not available in "
      + "requested syntax): 1.2.840.10003.5.109.3", e.getMessage());
    assertDetails(e, 238, "Bib-1", "1.2.840.10003.5.109.3");
  }

  @Test
  public void recordErrorPartialDetails() {
    assertEquals("Record exception, code 14 (Bib-1)",
      ExceptionUtil.getRecordError(14, null, null, "Bib-1").getMessage());
    assertEquals("Record exception, code 14 (System error)",
      ExceptionUtil.getRecordError(14, "System error", null, null).getMessage());
    assertEquals("Record exception, code 14",
      ExceptionUtil.getRecordError(14, null, null, null).getMessage());
  }
}
