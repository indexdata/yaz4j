package org.yaz4j.exception;

public class InitRejectedException extends ZoomException {

  public InitRejectedException() {
    super();
  }

  public InitRejectedException(String message) {
    super(message);
  }

  public InitRejectedException(String message, int code, String diagnosticSet,
    String additionalInfo) {
    super(message, code, diagnosticSet, additionalInfo);
  }
}
