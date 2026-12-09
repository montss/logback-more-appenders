/*
 * Copyright (c) 2018 sndyuk <sanada@sndyuk.com>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ch.qos.logback.more.appenders;

import static ch.qos.logback.core.CoreConstants.CODES_URL;

import ch.qos.logback.classic.pattern.CallerDataConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.Layout;
import ch.qos.logback.core.encoder.Encoder;
import ch.qos.logback.core.encoder.LayoutWrappingEncoder;
import ch.qos.logback.more.appenders.marker.MapMarker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Marker;

/**
 * Base class for the Fluentd appenders. It turns each event into a record of fields, adding the
 * additional fields and leaving out the ignored ones.
 *
 * @param <E> the type of the logged events
 */
public abstract class FluentdAppenderBase<E> extends AppenderBase<E> {
  private static final String DATA_MESSAGE = "message";
  private static final String DATA_LOGGER = "logger";
  private static final String DATA_THREAD = "thread";
  private static final String DATA_LEVEL = "level";
  private static final String DATA_MARKER = "marker";
  private static final String DATA_CALLER = "caller";
  private static final String DATA_THROWABLE = "throwable";

  private Encoder<E> encoder;
  protected Map<String, String> additionalFields;
  private boolean flattenMapMarker;
  private String markerPrefix = DATA_MARKER;
  private String messageFieldKeyName = DATA_MESSAGE;
  private List<String> ignoredFields;

  /**
   * Turns the event into the record that is sent, with the additional fields added and the ignored
   * fields left out.
   *
   * @param event the logged event
   * @return the record's fields
   */
  protected Map<String, Object> createData(E event) {
    Map<String, Object> data = new HashMap<>();
    if (event instanceof ILoggingEvent loggingEvent) {
      data.put(
              messageFieldKeyName,
              encoder != null ? encoder.encode(event) : loggingEvent.getFormattedMessage());
      data.put(DATA_LOGGER, loggingEvent.getLoggerName());
      data.put(DATA_THREAD, loggingEvent.getThreadName());
      data.put(DATA_LEVEL, loggingEvent.getLevel().levelStr);

      List<Marker> markers = loggingEvent.getMarkerList();
      if (markers != null) {
        // An event can carry several markers (SLF4J 2). Every map marker adds its map; the other
        // markers go in the marker field, joined with ", " when there are several.
        List<String> markerNames = new ArrayList<>();
        for (Marker marker : markers) {
          if (marker instanceof MapMarker) {
            extractMapMarker((MapMarker) marker, data);
          } else {
            markerNames.add(marker.toString());
            if (marker.hasReferences()) {
              for (Iterator<Marker> iter = marker.iterator(); iter.hasNext(); ) {
                Marker nestedMarker = iter.next();
                if (nestedMarker instanceof MapMarker) {
                  extractMapMarker((MapMarker) nestedMarker, data);
                }
              }
            }
          }
        }
        if (!markerNames.isEmpty()) {
          data.put(markerName(), String.join(", ", markerNames));
        }
      }

      if (loggingEvent.hasCallerData()) {
        data.put(DATA_CALLER, new CallerDataConverter().convert(loggingEvent));
      }
      if (loggingEvent.getThrowableProxy() != null) {
        data.put(DATA_THROWABLE, ThrowableProxyUtil.asString(loggingEvent.getThrowableProxy()));
      }
      data.putAll(loggingEvent.getMDCPropertyMap());
    } else {
      data.put(messageFieldKeyName, encoder != null ? encoder.encode(event) : event.toString());
    }

    if (additionalFields != null) {
      data.putAll(additionalFields);
    }

    if (ignoredFields != null) {
      ignoredFields.forEach(data::remove);
    }

    return data;
  }

  /**
   * Adds the map of a map marker to the record: its entries as fields when {@code flattenMapMarker}
   * is set, otherwise the whole map as one field named after the marker.
   *
   * @param mapMarker the map marker
   * @param data the record's fields
   */
  protected void extractMapMarker(MapMarker mapMarker, Map<String, Object> data) {
    if (flattenMapMarker) {
      data.putAll(mapMarker.getMap());
    } else {
      data.put(mapMarkerName(mapMarker), mapMarker.getMap());
    }
  }

  /**
   * Check if string is null or empty.
   *
   * @param string to check
   * @return true if null or empty
   */
  public static boolean emptyString(String string) {
    return ((string == null) || (string.isEmpty()));
  }

  /**
   * Get marker name (if not a map).
   *
   * @return marker name
   */
  protected String markerName() {
    return (emptyString(markerPrefix)) ? DATA_MARKER : markerPrefix;
  }

  /**
   * Get map marker name if map is provided.
   *
   * @param mapMarker the map marker, may be null
   * @return the field name for the map marker
   */
  protected String mapMarkerName(MapMarker mapMarker) {
    if ((mapMarker == null) || (emptyString(mapMarker.getName()))) {
      return markerName();
    }
    if (emptyString(markerPrefix)) {
      return mapMarker.getName();
    }
    return markerPrefix + "." + mapMarker.getName();
  }

  /** A field (key and value) added to every record. */
  public static class Field {
    private String key;
    private String value;

    public String getKey() {
      return key;
    }

    public void setKey(String key) {
      this.key = key;
    }

    public String getValue() {
      return value;
    }

    public void setValue(String value) {
      this.value = value;
    }
  }

  /* formerly duplicated code */

  private String tag;
  private String remoteHost;
  private int port;
  private boolean useEventTime; // Flag to enable/disable usage of eventtime

  /**
   * Adds a field to every record sent.
   *
   * @param field the key and value to add
   */
  public void addAdditionalField(Field field) {
    if (additionalFields == null) {
      additionalFields = new HashMap<>();
    }
    additionalFields.put(field.getKey(), field.getValue());
  }

  /**
   * Leaves a field out of every record sent.
   *
   * @param fieldName the name of the field to leave out
   */
  public void addIgnoredField(String fieldName) {
    if (ignoredFields == null) {
      ignoredFields = new ArrayList<>();
    }
    ignoredFields.add(fieldName);
  }

  /**
   * Wraps the layout in a {@link LayoutWrappingEncoder}.
   *
   * @param layout the layout to use
   * @deprecated set an encoder instead.
   */
  @Deprecated
  public void setLayout(Layout<E> layout) {
    addWarn("This appender no longer admits a layout as a sub-component, set an encoder instead.");
    addWarn("To ensure compatibility, wrapping your layout in LayoutWrappingEncoder.");
    addWarn("See also " + CODES_URL + "#layoutInsteadOfEncoder for details");
    LayoutWrappingEncoder<E> lwe = new LayoutWrappingEncoder<>();
    lwe.setLayout(layout);
    lwe.setContext(context);
    this.setEncoder(lwe);
  }

  public String getTag() {
    return tag;
  }

  public void setTag(String tag) {
    this.tag = tag;
  }

  public String getRemoteHost() {
    return remoteHost;
  }

  public void setRemoteHost(String remoteHost) {
    this.remoteHost = remoteHost;
  }

  public int getPort() {
    return port;
  }

  public void setPort(int port) {
    this.port = port;
  }

  /**
   * Get the value for EventTime usage.
   *
   * @return true if EventTime is used, false otherwise
   */
  public boolean isUseEventTime() {
    return this.useEventTime;
  }

  /**
   * Set the value for EventTime usage.
   *
   * @param useEventTime the new value
   */
  public void setUseEventTime(boolean useEventTime) {
    this.useEventTime = useEventTime;
  }

  public Encoder<E> getEncoder() {
    return encoder;
  }

  public void setEncoder(Encoder<E> encoder) {
    this.encoder = encoder;
  }

  public String getMessageFieldKeyName() {
    return messageFieldKeyName;
  }

  public void setMessageFieldKeyName(String messageFieldKeyName) {
    this.messageFieldKeyName = messageFieldKeyName;
  }

  public boolean isFlattenMapMarker() {
    return flattenMapMarker;
  }

  public void setFlattenMapMarker(boolean flattenMapMarker) {
    this.flattenMapMarker = flattenMapMarker;
  }

  public String getMarkerPrefix() {
    return markerPrefix;
  }

  /**
   * Set Marker Prefix.
   *
   * @param markerPrefix - string representing marker prefix. If null, use default. If blank, no
   *     prefix is used.
   */
  public void setMarkerPrefix(String markerPrefix) {
    this.markerPrefix = (markerPrefix != null) ? markerPrefix : DATA_MARKER;
  }
}
