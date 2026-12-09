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

package ch.qos.logback.more.appenders.filter;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.AbstractMatcherFilter;
import ch.qos.logback.core.spi.FilterReply;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Marker;

/**
 * Simple marker filter for Appender.
 *
 * <pre>{@code
 * <filter class="ch.qos.logback.more.appenders.filter.AppendersMarkerFilter">
 *    <marker>NOTIFY_ADMIN</marker>
 *    <!-- Accept multiple markers -->
 *    <marker>TRANSACTION_FAILURE</marker>
 *    <!--[Optional] OnMismatch/OnMatch-->
 *    <OnMismatch>DENY</OnMismatch>
 *    <OnMatch>NEUTRAL</OnMatch>
 *  </filter>
 * }</pre>
 *
 * @author sndyuk
 */
public class AppendersMarkerFilter extends AbstractMatcherFilter<ILoggingEvent> {

  private final List<String> markers = new ArrayList<>();

  /**
   * Creates the filter. Events with a configured marker pass on ({@code NEUTRAL}); the others are
   * denied.
   */
  public AppendersMarkerFilter() {
    setOnMatch(FilterReply.NEUTRAL);
    setOnMismatch(FilterReply.DENY);
  }

  /**
   * Adds a marker name to accept.
   *
   * @param markerStr the marker name
   */
  public void addMarker(String markerStr) {
    markers.add(markerStr);
  }

  @Override
  public void start() {
    if (!markers.isEmpty()) {
      super.start();
    } else {
      String name = this.getName();
      addError("No marker set for filter " + (name != null ? name : this.getClass()));
    }
  }

  @Override
  public FilterReply decide(ILoggingEvent event) {
    if (!isStarted()) {
      return FilterReply.NEUTRAL;
    }
    List<Marker> eventMarkers = event.getMarkerList();
    if (eventMarkers == null) {
      return onMismatch;
    }

    // An event can carry several markers (SLF4J 2). Any of them, or a marker they reference,
    // matches.
    for (Marker eventMarker : eventMarkers) {
      for (String markerStr : markers) {
        if (eventMarker.contains(markerStr)) {
          return onMatch;
        }
      }
    }
    return onMismatch;
  }
}
