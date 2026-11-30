/*
 * Copyright (c) 1995-2026, Index Data
 * All rights reserved.
 * See the file LICENSE for details.
 */
package org.yaz4j.exception;

/**
 * An SRU diagnostic (diagnostic set info:srw/diagnostic/1) returned by the server.
 */
public class SRUDiagnosticException extends ZoomException {

  private static final long serialVersionUID = 1L;

  public SRUDiagnosticException(String message, int code, String diagnosticSet,
    String additionalInfo) {
    super(message, code, diagnosticSet, additionalInfo);
  }
}
