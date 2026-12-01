# Introduction

[yaz4j] is a Java binding for the
high-level, client-side portion of the [YAZ] toolkit known as the ZOOM API.
With yaz4j you can program clients for YAZ-supported protocols like Z39.50,
SRU/W and Solr. yaz4j calls the YAZ shared library directly using the
Java Foreign Function and Memory API, so it is pure Java and needs no
native component of its own. It requires a 64-bit Java 22 or later and
a 64-bit YAZ library.

yaz4j is covered by the
[Revised BSD](https://www.indexdata.com/licences/revised-bsd) license.
That should be same as the
[BSD 3 Clause License](https://opensource.org/licenses/BSD-3-Clause).


```java

package org.yaz4j.dinosaur;

import org.junit.*;
import org.yaz4j.Connection;
import org.yaz4j.PrefixQuery;
import org.yaz4j.Record;
import org.yaz4j.ResultSet;
import org.yaz4j.exception.ZoomException;

public class DinosaurTest {
  @Test
  public void test() {
    try (Connection con = new Connection("lx2.loc.gov/LCDB", 0)) {
      con.setSyntax("usmarc");
      con.connect();
      ResultSet set = con.search(new PrefixQuery("@attr 1=7 0253333490"));
      Record rec = set.getRecord(0);
      System.out.println(rec.render());
    } catch (ZoomException ze) {
      Assert.fail(ze.getMessage());
    }
  }
}

```

# Installation

yaz4j is a Java library that you add to your application as a Maven or
Gradle dependency. It also needs the 64-bit [YAZ] runtime library on the
machine where the application runs.

## YAZ runtime library

- Debian/Ubuntu: `sudo apt install libyaz5`. For the latest YAZ, enable
  Index Data's APT repository first (see the
  [Debian](https://ftp.indexdata.com/pub/yaz/debian/README) or
  [Ubuntu](https://ftp.indexdata.com/pub/yaz/ubuntu/README) README).
- macOS: `brew install yaz`.
- Windows: install the
  [64-bit YAZ package for Windows](https://ftp.indexdata.com/pub/yaz/win64/).
  32-bit YAZ cannot be used, because yaz4j requires a 64-bit JVM.

See [Running](#running) for how yaz4j finds the library.

## Maven

yaz4j is published to Index Data's Maven repository. Add the repository
under `<repositories>` in your pom.xml:

    <repository>
      <id>indexdata</id>
      <name>Index Data</name>
      <url>https://maven.indexdata.com/</url>
    </repository>

and the dependency under `<dependencies>`:

    <dependency>
      <groupId>org.yaz4j</groupId>
      <artifactId>yaz4j</artifactId>
      <version>VERSION</version>
    </dependency>

## Gradle

    repositories {
      maven { url = uri("https://maven.indexdata.com/") }
    }

    dependencies {
      implementation("org.yaz4j:yaz4j:VERSION")
    }

## Web applications

A web application can include yaz4j in its WAR like any other
dependency. Any number of web applications in the same servlet container
can use yaz4j, and be redeployed, because the Foreign Function and Memory
API, unlike JNI in yaz4j 1.x, can load the YAZ library from more than one
class loader. Alternatively, place the yaz4j JAR in the servlet
container's `lib` directory and declare the dependency with
`<scope>provided</scope>`, to share one copy between web applications.
Either way, start the servlet container with
`--enable-native-access=ALL-UNNAMED`.

yaz4j includes a trivial HTTP to Z39.50 gateway under `examples/zgate`
that shows how to use yaz4j in a servlet.

# Compilation from source

You will need JDK 22 or later and [Maven](https://maven.apache.org).
The tests also need the [YAZ] shared library installed (for example,
`apt install libyaz5` or `brew install yaz`). No C compiler, SWIG or
YAZ development headers are required.

For compilation of YAZ please consult YAZ [manual].

[yaz4j] can be cloned the [GitHub][yaz4jgithub] repository:

    git clone https://github.com/indexdata/yaz4j.git

Compile, test and package with:

    mvn install

The result is the Java archive `target/yaz4j-VERSION.jar`. The same JAR
works on every 64-bit platform where YAZ is installed.

The tests start YAZ's test server, `yaz-ztest`, on a free local port,
so they don't need network access. `yaz-ztest` is part of YAZ and must
be on the `PATH`; on Debian and Ubuntu it is in the `yaz` package. Use
`mvn -DskipTests install` to build without it.

# Running

yaz4j loads the YAZ shared library at runtime. It looks for the usual
library names (`libyaz.so.5` on Linux, `libyaz.5.dylib` on macOS,
`yaz5.dll` on Windows) in each `java.library.path` directory, a few
common install locations (Homebrew on macOS, `C:\Program Files\YAZ\bin`
on Windows) and the system's dynamic linker search path. If YAZ is
installed elsewhere, or to use a specific YAZ installation, add its
library directory to `java.library.path`, which is searched first:

    java -Djava.library.path=/opt/yaz/lib ...

On Windows, yaz4j loads the DLLs that YAZ depends on, such as
`libxml2.dll`, from the directory of `yaz5.dll` before searching `PATH`,
so YAZ does not need to be on `PATH`.

Calling native code is a restricted operation. To avoid JDK warnings
(and, in future JDKs, errors), run applications with:

    java --enable-native-access=ALL-UNNAMED ...

or, when yaz4j is on the module path, where its module name is
`org.yaz4j`:

    java --enable-native-access=org.yaz4j ...

The yaz4j JAR's manifest already
enables native access when it is run directly with `java -jar`.

## Threads

yaz4j calls block the calling thread inside YAZ until the server responds.
This includes connecting, searching, scanning, retrieving records and sending
packages. Use a connection, and the result sets, records and scan sets
created from it, from one thread at a time. Different connections may be used
from different threads.

Do not call yaz4j from virtual threads. A virtual thread that is blocked in
native code cannot release its carrier thread, so each pending yaz4j call
occupies one of the few carrier threads (by default, one per CPU core). A few
slow servers can then stall every other virtual thread in the application.
This also applies to servlet containers and frameworks configured to handle
requests on virtual threads. Run yaz4j calls on platform threads instead, for
example on a fixed-size thread pool:

```java
ExecutorService yazPool = Executors.newFixedThreadPool(16);

String record = yazPool.submit(() -> {
  try (Connection con = new Connection("z3950.indexdata.com/gils", 0)) {
    con.setSyntax("sutrs");
    con.connect();
    return con.search(new PrefixQuery("@attr 1=4 utah")).getRecord(0).render();
  }
}).get();
```

Copy the data you need, as `render()` does here, before the connection is
closed, because closing a connection also closes its result sets and records.

[yaz4j]: https://www.indexdata.com/yaz4j

[yaz4jgithub]: https://github.com/indexdata/yaz4j

[YAZ]: https://www.indexdata.com/yaz "YAZ"

[manual]: https://www.indexdata.com/yaz/doc/installation.html



