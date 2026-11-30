/*
 * Copyright (c) 1995-2026, Index Data
 * All rights reserved.
 * See the file LICENSE for details.
 */
package org.yaz4j.exception;

/**
 * An HTTP error status returned by an SRU or Solr server; the code is the HTTP status.
 */
public class HTTPException extends ZoomException {

  private static final long serialVersionUID = 1L;

  public HTTPException(String message, int code, String diagnosticSet,
    String additionalInfo) {
    super(message, code, diagnosticSet, additionalInfo);
  }
}
