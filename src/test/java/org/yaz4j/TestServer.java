package org.yaz4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;

/**
 * Runs YAZ's test server, yaz-ztest, on a free local port for the tests.
 *
 * The server is started on first use and stopped when the JVM exits. It
 * serves dummy records from the "Default" database. A search for a numeric
 * term returns that many hits, e.g. "@attr 1=4 9" finds 9 records, and scan
 * terms come from the dummy-words file copied from the YAZ source tree.
 * yaz-ztest must be on the PATH; it is part of YAZ.
 */
public final class TestServer {

  private static final long START_TIMEOUT_MS = 10000;

  private static String hostPort;

  private TestServer() {
  }

  /**
   * @return host:port/Default of the running test server
   */
  public static String zurl() {
    return hostPort() + "/Default";
  }

  /**
   * @return host:port of the running test server
   */
  public static synchronized String hostPort() {
    if (hostPort == null) {
      try {
        hostPort = start();
      } catch (IOException e) {
        throw new IllegalStateException("Unable to start yaz-ztest: "
          + e.getMessage(), e);
      }
    }
    return hostPort;
  }

  /**
   * @return a local port that nothing listens on, for connection failures
   */
  public static int closedPort() {
    try {
      return freePort();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String start() throws IOException {
    String ztest = findZtest();
    final Path dir = Files.createTempDirectory("yaz4j-ztest");
    try (InputStream words =
      TestServer.class.getResourceAsStream("/ztest/dummy-words")) {
      if (words == null) {
        throw new IOException("test resource /ztest/dummy-words not found");
      }
      Files.copy(words, dir.resolve("dummy-words"),
        StandardCopyOption.REPLACE_EXISTING);
    }
    int port = freePort();
    // -S: serve all connections in one process, so destroy() stops them all
    ProcessBuilder pb = new ProcessBuilder(ztest, "-S", "-w", dir.toString(),
      "-l", dir.resolve("ztest.log").toString(), "tcp:127.0.0.1:" + port);
    pb.redirectErrorStream(true);
    pb.redirectOutput(dir.resolve("ztest.out").toFile());
    final Process process = pb.start();
    long deadline = System.currentTimeMillis() + START_TIMEOUT_MS;
    while (true) {
      try (Socket socket = new Socket()) {
        socket.connect(new InetSocketAddress("127.0.0.1", port), 200);
        break;
      } catch (IOException e) {
        if (!process.isAlive() || System.currentTimeMillis() > deadline) {
          stop(process);
          // keep the directory, so its log shows what went wrong
          throw new IOException("yaz-ztest did not start on port " + port
            + ", see " + dir);
        }
        sleep(100);
      }
    }
    Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
      @Override
      public void run() {
        stop(process);
        delete(dir);
      }
    }));
    return "127.0.0.1:" + port;
  }

  private static void stop(Process process) {
    process.destroy();
    try {
      if (!process.waitFor(5, TimeUnit.SECONDS)) {
        process.destroyForcibly();
      }
    } catch (InterruptedException e) {
      process.destroyForcibly();
      Thread.currentThread().interrupt();
    }
  }

  private static void delete(Path dir) {
    File[] files = dir.toFile().listFiles();
    if (files != null) {
      for (File file : files) {
        file.delete();
      }
    }
    dir.toFile().delete();
  }

  private static String findZtest() throws IOException {
    boolean windows = System.getProperty("os.name").startsWith("Windows");
    String name = windows ? "yaz-ztest.exe" : "yaz-ztest";
    String path = System.getenv("PATH");
    if (path != null) {
      for (String dir : path.split(File.pathSeparator)) {
        // Windows allows quoted PATH entries
        if (dir.length() >= 2 && dir.startsWith("\"") && dir.endsWith("\"")) {
          dir = dir.substring(1, dir.length() - 1);
        }
        if (dir.isEmpty()) {
          continue;
        }
        File file = new File(dir, name);
        if (file.isFile() && file.canExecute()) {
          return file.getAbsolutePath();
        }
      }
    }
    throw new IOException(name + " not found on PATH; install YAZ");
  }

  private static int freePort() throws IOException {
    try (ServerSocket socket = new ServerSocket(0)) {
      return socket.getLocalPort();
    }
  }

  private static void sleep(long ms) {
    try {
      TimeUnit.MILLISECONDS.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
