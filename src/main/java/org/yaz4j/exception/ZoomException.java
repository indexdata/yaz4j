/*
 * Copyright (c) 1995-2010, Index Data
 * All rights reserved.
 * See the file LICENSE for details.
 */
package org.yaz4j.exception;

/**
 * Generic exception representing any ZOOM-C error situation.
 *
 * Exceptions created by yaz4j from a YAZ error carry the error code, the
 * diagnostic set it belongs to and the additional information, if any.
 * @author jakub
 */
public class ZoomException extends Exception {

  private static final long serialVersionUID = 1L;

  private final int code;
  private final String diagnosticSet;
  private final String additionalInfo;

  public ZoomException() {
    this(null, 0, null, null);
  }

  public ZoomException(String msg) {
    this(msg, 0, null, null);
  }

  /**
   * @param msg exception message
   * @param code error code within the diagnostic set
   * @param diagnosticSet diagnostic set name, e.g. "Bib-1"
   * @param additionalInfo additional information, or null if none
   */
  public ZoomException(String msg, int code, String diagnosticSet,
    String additionalInfo) {
    super(msg);
    this.code = code;
    this.diagnosticSet = diagnosticSet;
    this.additionalInfo = additionalInfo;
  }

  /**
   * Error code, interpreted within {@link #getDiagnosticSet()}.
   * @return the code, or 0 if unknown
   */
  public int getCode() {
    return code;
  }

  /**
   * Diagnostic set of the error, as reported by YAZ: "ZOOM" for errors
   * detected by YAZ itself, "Bib-1" for Z39.50 diagnostics,
   * "info:srw/diagnostic/1" for SRU diagnostics and "HTTP" for HTTP
   * status codes.
   * @return the set name, or null if unknown
   */
  public String getDiagnosticSet() {
    return diagnosticSet;
  }

  /**
   * Additional information returned with the error, such as the name of an
   * unsupported index.
   * @return the additional information, or null if none
   */
  public String getAdditionalInfo() {
    return additionalInfo;
  }
}
