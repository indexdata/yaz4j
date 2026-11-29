package org.yaz4j.exception;

public class ZoomImplementationException extends ZoomException {

  private static final long serialVersionUID = 1L;

  public ZoomImplementationException() {
    super();
  }

  public ZoomImplementationException(String message) {
    super(message);
  }

  public ZoomImplementationException(String message, int code, String diagnosticSet,
    String additionalInfo) {
    super(message, code, diagnosticSet, additionalInfo);
  }
}
