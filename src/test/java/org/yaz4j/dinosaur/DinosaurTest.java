package org.yaz4j.dinosaur;

import org.junit.*;
import org.yaz4j.Connection;
import org.yaz4j.PrefixQuery;
import org.yaz4j.Record;
import org.yaz4j.TestServer;
import org.yaz4j.ResultSet;
import org.yaz4j.exception.ZoomException;

public class DinosaurTest {
  @Test
  public void test() {
    try (Connection con = new Connection(TestServer.zurl(), 0)) {
      con.setSyntax("usmarc");
      con.connect();
      ResultSet set = con.search(new PrefixQuery("@attr 1=7 0253333490"));
      Record rec = set.getRecord(0);
      Assert.assertNotNull(rec);
      Assert.assertEquals("USmarc", rec.getSyntax());
      Assert.assertTrue(rec.render().contains("245 10 $a How to program a computer"));
    } catch (ZoomException ze) {
      Assert.fail(ze.getMessage());
    }
  }
}
