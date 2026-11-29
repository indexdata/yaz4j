/*
 * Copyright (c) 1995-2010, Index Data
 * All rights reserved.
 * See the file LICENSE for details.
 */
package org.yaz4j;

import org.yaz4j.exception.*;
import org.yaz4j.jni.SWIGTYPE_p_ZOOM_connection_p;
import org.yaz4j.jni.SWIGTYPE_p_ZOOM_record_p;
import org.yaz4j.jni.SWIGTYPE_p_p_char;
import org.yaz4j.jni.yaz4jlib;

/**
 * Utility class to map ZOOM errors into ZoomExceptions
 * @author jakub
 */
class ExceptionUtil {

  static final String ZOOM_SET = "ZOOM";
  static final String BIB1_SET = "Bib-1";
  static final String SRU_SET = "info:srw/diagnostic/1";
  static final String HTTP_SET = "HTTP";

  // What Bib1Diagnostic returns for codes missing from its table
  private static final String UNKNOWN_BIB1 = Bib1Diagnostic.getError(-1);

  static ZoomException getError(SWIGTYPE_p_ZOOM_connection_p zoomConnection,
    String host, int port) {
    int errorCode = yaz4jlib.ZOOM_connection_errcode(zoomConnection);
    if (errorCode == yaz4jlib.ZOOM_ERROR_NONE) {
      return null;
    }
    String fHost = host + (port == 0 ? "" : ":" + port);
    return getError(errorCode,
      emptyToNull(yaz4jlib.ZOOM_connection_errmsg(zoomConnection)),
      emptyToNull(yaz4jlib.ZOOM_connection_addinfo(zoomConnection)),
      emptyToNull(yaz4jlib.ZOOM_connection_diagset(zoomConnection)),
      fHost);
  }

  static ZoomException getError(int errorCode, String errMsg, String addinfo,
    String diagset, String fHost) {
    if (diagset == null || ZOOM_SET.equals(diagset)) {
      return getZoomError(errorCode, errMsg, addinfo, fHost);
    }
    if (BIB1_SET.equals(diagset)) {
      String name = Bib1Diagnostic.getError(errorCode);
      if (UNKNOWN_BIB1.equals(name) && errMsg != null) {
        // yaz4j's table is incomplete; YAZ knows all Bib-1 codes
        name = errMsg;
      }
      String message = "Bib1Exception: Error Code = " + errorCode + " ("
        + name + ")" + suffix(addinfo);
      return new Bib1Exception(message, errorCode, diagset, addinfo);
    }
    // SRU and HTTP errors are reported as Bib1Exception for compatibility
    // with earlier releases; getDiagnosticSet() tells them apart.
    String label;
    if (SRU_SET.equals(diagset)) {
      label = "SRU diagnostic";
    } else if (HTTP_SET.equals(diagset)) {
      label = "HTTP error";
    } else {
      label = "Diagnostic set " + diagset;
    }
    String message = label + ": Error Code = " + errorCode
      + (errMsg == null ? "" : " (" + errMsg + ")") + suffix(addinfo);
    return new Bib1Exception(message, errorCode, diagset, addinfo);
  }

  private static ZoomException getZoomError(int errorCode, String errMsg,
    String addinfo, String fHost) {
    String message;
    switch (errorCode) {
      case yaz4jlib.ZOOM_ERROR_CONNECT:
        // The additional information is the host, already in the message.
        message = String.format("Connection could not be made to %s", fHost);
        return new ConnectionUnavailableException(message, errorCode,
          ZOOM_SET, addinfo);
      case yaz4jlib.ZOOM_ERROR_INVALID_QUERY:
        message = "The query requested is not valid or not supported"
          + suffix(addinfo);
        return new InvalidQueryException(message, errorCode, ZOOM_SET,
          addinfo);
      case yaz4jlib.ZOOM_ERROR_CQL_PARSE:
      case yaz4jlib.ZOOM_ERROR_CQL_TRANSFORM:
      case yaz4jlib.ZOOM_ERROR_CCL_CONFIG:
      case yaz4jlib.ZOOM_ERROR_CCL_PARSE:
        message = "The query requested is not valid or not supported"
          + suffix(errMsg) + suffix(addinfo);
        return new InvalidQueryException(message, errorCode, ZOOM_SET,
          addinfo);
      case yaz4jlib.ZOOM_ERROR_INIT:
        message = String.format("Server %s rejected our init request", fHost)
          + suffix(addinfo);
        return new InitRejectedException(message, errorCode, ZOOM_SET,
          addinfo);
      case yaz4jlib.ZOOM_ERROR_TIMEOUT:
        message = String.format("Server %s timed out handling our request",
          fHost) + suffix(addinfo);
        return new ConnectionTimeoutException(message, errorCode, ZOOM_SET,
          addinfo);
      default:
        // ZOOM_ERROR_MEMORY, ENCODE, DECODE, CONNECTION_LOST, INTERNAL,
        // UNSUPPORTED_PROTOCOL, UNSUPPORTED_QUERY, ES_INVALID_*, MEMCACHED
        // and any code added in later YAZ versions.
        message = "A fatal error occurred in Yaz: " + errorCode
          + (errMsg == null ? "" : " - " + errMsg) + suffix(addinfo);
        return new ZoomImplementationException(message, errorCode, ZOOM_SET,
          addinfo);
    }
  }

  /**
   * Returns the surrogate diagnostic of a record as an exception.
   * @return the exception, or null if the record is not a diagnostic
   */
  static ZoomException getRecordError(SWIGTYPE_p_ZOOM_record_p record) {
    if (yaz4jlib.ZOOM_record_error(record, null, null, null) == 0) {
      return null;
    }
    SWIGTYPE_p_p_char msg = yaz4jlib.new_charpp();
    SWIGTYPE_p_p_char addinfo = yaz4jlib.new_charpp();
    SWIGTYPE_p_p_char diagset = yaz4jlib.new_charpp();
    try {
      int errorCode = yaz4jlib.ZOOM_record_error(record, msg, addinfo, diagset);
      String errMsg = emptyToNull(yaz4jlib.charpp_value(msg));
      String add = emptyToNull(yaz4jlib.charpp_value(addinfo));
      String set = emptyToNull(yaz4jlib.charpp_value(diagset));
      return getRecordError(errorCode, errMsg, add, set);
    } finally {
      yaz4jlib.delete_charpp(msg);
      yaz4jlib.delete_charpp(addinfo);
      yaz4jlib.delete_charpp(diagset);
    }
  }

  static ZoomException getRecordError(int errorCode, String errMsg,
    String addinfo, String diagset) {
    String message = "Record exception, code " + errorCode;
    if (diagset != null && errMsg != null) {
      message += " (" + diagset + ": " + errMsg + ")";
    } else if (diagset != null || errMsg != null) {
      message += " (" + (diagset != null ? diagset : errMsg) + ")";
    }
    return new ZoomException(message + suffix(addinfo), errorCode, diagset,
      addinfo);
  }

  private static String suffix(String addinfo) {
    return addinfo == null ? "" : ": " + addinfo;
  }

  private static String emptyToNull(String s) {
    return s == null || s.isEmpty() ? null : s;
  }
}
