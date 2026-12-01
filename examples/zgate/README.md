# Building a simple HTTP-to-Z39.50 gateway using yaz4j and Tomcat

[yaz4j](https://www.indexdata.com/yaz4j) is a wrapper library over the
client-specific parts of YAZ, a C-based Z39.50 toolkit, and allows you to use
the ZOOM API directly from Java. The initial version of yaz4j has been written
by Rob Styles from [Talis](https://talis.com) and the project is now
developed and maintained at Index Data.
[ZOOM](http://zoom.z3950.org/api/zoom-current.html) is a relatively straightforward
API, and with a few lines of code you can write a basic application that can
establish a connection to a Z39.50 server.
Here we will build a very simple HTTP-to-Z39.50 gateway using yaz4j and
the Java Servlet technology.

## Compiling and installing yaz4j

yaz4j is a pure-Java library. It calls the YAZ shared library directly using
the Java Foreign Function and Memory API, so there is no native component of
yaz4j itself to build or install. All you need at runtime is Java 22 or later
and the YAZ runtime library.

(See the complete build instructions in the [README](../../README.md) of
yaz4j.)

As a prerequisite, to complete the build process you will need JDK 22 or later,
Apache Maven and the YAZ runtime library installed on your machine. On
Debian/Ubuntu you can get the YAZ library via apt:

```sh
apt-get install libyaz5
```

On macOS with Homebrew use `brew install yaz`. On Windows use the YAZ Windows
installer.

The yaz4j source code can be checked out from our
[GitHub repository](https://github.com/indexdata/yaz4j). Assuming that
you have Git installed on your machine, you can do that with:

```sh
git clone https://github.com/indexdata/yaz4j.git
```

To build the library and install it into your local Maven repository, invoke
the following commands:

```sh
cd yaz4j
mvn install
```

That's it. If the build has completed successfully, you end up with a single,
OS-independent jar archive (`yaz4j/target/yaz4j-VERSION.jar`). If we were
writing a command line Java application, like any other external Java library,
the jar would have to be placed on your application classpath. yaz4j finds the
YAZ library in the standard system locations. If YAZ is installed elsewhere,
add its library directory to the `java.library.path` system property. Calling
native code is a restricted operation in Java, so also enable native access to
avoid warnings:

```sh
java --enable-native-access=ALL-UNNAMED -cp /path/to/yaz4j-*.jar MyApp
java --enable-native-access=ALL-UNNAMED \
  -Djava.library.path=/path/to/yaz/lib -cp /path/to/yaz4j-*.jar MyApp
```

## Setting up the development environment

Setting up a development/runtime environment for a web (servlet) application is
a bit more complicated, because you are not invoking the JVM directly, but the
servlet container (e.g. Apache Tomcat) run-script is doing that for you.

The yaz4j jar is packaged inside the web application's .war file, like any
other dependency. Several web applications in the same Tomcat can each include
their own copy, and be redeployed, because they all share the one YAZ library
loaded in the JVM. Alternatively, place the yaz4j jar in Tomcat's `lib`
directory (`CATALINA_HOME/lib`) and declare the dependency with the `provided`
scope, so that all web applications share one copy of yaz4j too.

### Enabling native access

yaz4j calls YAZ through restricted methods of the Java Foreign Function and
Memory API. Unless native access is enabled for the code that calls them,
Java 22 to 25 print a warning the first time yaz4j loads YAZ:

```
WARNING: A restricted method in java.lang.foreign.SymbolLookup has been called
WARNING: java.lang.foreign.SymbolLookup::libraryLookup has been called by org.yaz4j.ZoomNative in an unnamed module (file:.../yaz4j-VERSION.jar)
WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
WARNING: Restricted methods will be blocked in a future release unless native access is enabled
```

Classes loaded from a web application's `WEB-INF/lib` or from Tomcat's `lib`
directory belong to unnamed modules, so the only option that enables native
access for them is `--enable-native-access=ALL-UNNAMED`. It applies to all
code in unnamed modules, including every web application in the container.
Naming the yaz4j module, `--enable-native-access=org.yaz4j`, has no effect
there: Java prints `Unknown module: org.yaz4j` and the warning above.

Tomcat 11 already starts the JVM with `--enable-native-access=ALL-UNNAMED`
(see `catalina.sh` and `catalina.bat`), so there is nothing to do. For Tomcat 9
and 10.1, edit (create it if it does not exist) the
`CATALINA_HOME/bin/setenv.sh` script and put the following lines in there:

```sh
CATALINA_OPTS="$CATALINA_OPTS --enable-native-access=ALL-UNNAMED"
export CATALINA_OPTS
```

On Windows, put this in `CATALINA_HOME\bin\setenv.bat`:

```bat
set CATALINA_OPTS=%CATALINA_OPTS% --enable-native-access=ALL-UNNAMED
```

If YAZ is not installed in a standard system location, also add
`-Djava.library.path=/path/to/yaz/lib` to `CATALINA_OPTS`.

To enable native access for yaz4j only, load it from the JVM's module path
instead, where it is the named module `org.yaz4j`:

```sh
CATALINA_OPTS="$CATALINA_OPTS --module-path /path/to/yaz4j.jar --add-modules org.yaz4j --enable-native-access=org.yaz4j"
```

Web applications then use this copy of yaz4j, so they must not include their
own: declare the dependency with the `provided` scope and leave the jar out of
Tomcat's `lib` directory. This makes no difference on Tomcat 11, whose scripts
enable native access for all unnamed modules anyway.

## Writing a servlet-based gateway

With your servlet environment set up, all that is left is to write the actual
application (peanuts :)). At Index Data we use Maven for managing builds of our
Java software components, but Maven is also a great tool for quickly starting up
a project. To generate a skeleton for our webapp use the Maven archetype plugin:

```sh
mvn -DarchetypeVersion=1.0.1 -Darchetype.interactive=false \
  -DarchetypeArtifactId=webapp-jee5 -DarchetypeGroupId=org.codehaus.mojo.archetypes \
  -Dpackage=com.indexdata.zgate -DgroupId=com.indexdata -DartifactId=zgate \
  archetype:generate --batch-mode
```

This will generate a basic webapp project structure:

```
|-- pom.xml
`-- src
    |-- main
    |   |-- java
    |   |   `-- com
    |   |       `-- indexdata
    |   |           `-- zgate
    |   `-- webapp
    |       |-- WEB-INF
    |       |   `-- web.xml
    |       `-- index.jsp
    `-- test
        `-- java
            `-- com
                `-- indexdata
                    `-- zgate
```

Maven has already added basic JEE APIs for web development as the project
dependencies, we need to do the same for yaz4j, so edit the `pom.xml` and
add the following lines in the `dependencies` section:

```xml
<dependency>
  <groupId>org.yaz4j</groupId>
  <artifactId>yaz4j</artifactId>
  <version>VERSION</version>
</dependency>
```

The implementation of our simple gateway will be contained in a single servlet,
`ZgateServlet`, which we need to place under
`src/main/java/com/indexdata/zgate`. The gateway will work by answering HTTP
GET requests and will be controlled solely by HTTP parameters. The servlet's
`doGet` method is shown below:

```java
protected void doGet(HttpServletRequest request, HttpServletResponse response)
  throws ServletException, IOException {
    String zurl = request.getParameter("zurl");
    if (zurl == null || zurl.isEmpty()) {
      response.sendError(400, "Missing parameter 'zurl'");
      return;
    }

    String query = request.getParameter("query");
    if (query == null || query.isEmpty()) {
      response.sendError(400, "Missing parameter 'query'");
      return;
    }

    String syntax = request.getParameter("syntax");
    if (syntax == null || syntax.isEmpty()) {
      response.sendError(400, "Missing parameter 'syntax'");
      return;
    }

    int maxrecs=10;
    if (request.getParameter("maxrecs") != null
      && !request.getParameter("maxrecs").isEmpty()) {
      try {
        maxrecs = Integer.parseInt(request.getParameter("maxrecs"));
      } catch (NumberFormatException nfe) {
        response.sendError(400, "Malformed parameter 'maxrecs'");
        return;
      }
    }

    response.getWriter().println("SEARCH PARAMETERS");
    response.getWriter().println("zurl: " + zurl);
    response.getWriter().println("query: " + query);
    response.getWriter().println("syntax: " + syntax);
    response.getWriter().println("maxrecs: " + maxrecs);
    response.getWriter().println();

    Connection con = new Connection(zurl, 0);
    con.setSyntax(syntax);
    try {
      con.connect();
      ResultSet set = con.search(query, Connection.QueryType.PrefixQuery);
      response.getWriter().println("Showing " + maxrecs + " of "+set.getSize());
      response.getWriter().println();
      for(int i=0; i<set.getSize() && i<maxrecs; i++) {
        Record rec = set.getRecord(i);
        response.getWriter().print(rec.render());
      }
    } catch (ZoomException ze) {
      throw new ServletException(ze);
    } finally {
      con.close();
    }
  }
```

With the code in place we can try to compile the project:

```sh
mvn compile
```

If all is OK, the next step is to register our servlet and map it to a URL in
`src/main/webapp/WEB-INF/web.xml`:

```xml
<servlet>
  <servlet-name>ZgateServlet</servlet-name>
  <servlet-class>com.indexdata.zgate.ZgateServlet</servlet-class>
</servlet>
<servlet-mapping>
  <servlet-name>ZgateServlet</servlet-name>
  <url-pattern>/zgate</url-pattern>
</servlet-mapping>
```

On top of that, we will also make sure that our servlet is automatically
triggered when accessing the root path of our application:

```xml
<welcome-file-list>
  <welcome-file>zgate</welcome-file>
  <welcome-file>index.jsp</welcome-file>
</welcome-file-list>
```

Now we are ready to build our webapp:

```sh
mvn package
```

The resulting .war archive is located under `target/zgate.war`, we can deploy
it on Tomcat (e.g. by using the `/admin` Tomcat admin console) and test by
issuing the following request with your browser or curl
(assuming Tomcat is running on localhost:8080):

    http://localhost:8080/zgate/?zurl=z3950.loc.gov:7090/voyager&query=@attr%201=7%200253333490&syntax=usmarc

That's it! You just built yourself a HTTP-to-Z39.50 gateway! Just be careful
with exposing it to the outside world - it's not very secure and could be
easily exploited. The complete source code and Maven project of the gateway
are in this directory (`examples/zgate` in the yaz4j Git repository).
