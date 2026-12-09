/*
 * Copyright (c) 2026 montss <montss.dev@gmail.com>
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

import ch.qos.logback.classic.LoggerContext;
import org.slf4j.MDC;

/** Logger contexts for tests. */
public final class TestLoggerContexts {

  private TestLoggerContexts() {}

  /**
   * A new context that shares SLF4J's MDC adapter, as the context Logback's SLF4J provider creates
   * does. Since Logback 1.3 a bare {@code new LoggerContext()} has no MDC adapter, and appending an
   * event then fails.
   */
  public static LoggerContext create() {
    LoggerContext context = new LoggerContext();
    context.setMDCAdapter(MDC.getMDCAdapter());
    return context;
  }
}
