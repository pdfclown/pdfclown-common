/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (ClisTest.java) is part of pdfclown-common-util module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.util.system;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pdfclown.common.build.test.assertion.Verifiers.COMBINATION;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.pdfclown.common.util.__test.BaseTest;

/**
 * @author Stefano Chizzolini
 */
@SuppressWarnings("Convert2MethodRef")
class ClisTest extends BaseTest {
  /**
   * {@link Clis#parseLocation(String)} tests.
   */
  @Nested
  @DisplayName("parseLocation()")
  class ParseLocation {
    @Nested
    class AbsolutePath {
      @TempDir
      Path tempDir;

      @Test
      void nativePathIsParsedAsPath() {
        Path expected = tempDir.resolve("file.pdf");

        Path path = assertInstanceOf(Path.class, Clis.parseLocation(expected.toString()));

        assertEquals(expected, path);
        assertTrue(path.isAbsolute());
      }
    }

    @Nested
    class AbsoluteUri {
      @ParameterizedTest
      @ValueSource(strings = {
          "http://example.com/file.pdf",
          "https://example.com:8080/docs/file.pdf?page=2#top",
          "HTTPS://example.com/file.pdf",
          "ftp://example.com/file.pdf",
          "file:///tmp/file.pdf",
          "jar:file:/tmp/archive.jar!/file.pdf",
          "mailto:someone@example.com"
      })
      void isParsedAsUri(String value) {
        URI uri = assertInstanceOf(URI.class, Clis.parseLocation(value));

        assertEquals(URI.create(value), uri);
        assertTrue(uri.isAbsolute());
      }

      @ParameterizedTest
      @ValueSource(strings = {
          "http://example.com/my file.pdf",
          "http://example.com/100%.pdf",
          "http://[invalid",
          "ab://"
      })
      void withBadSyntaxIsRejected(String value) {
        assertRejected(value, URISyntaxException.class);
      }

      @ParameterizedTest
      @ValueSource(strings = {
          "foo://example.com/file.pdf",
          // Shortest scheme not mistaken for a drive letter.
          "ab://docs"
      })
      void withUnknownProtocolIsRejected(String value) {
        assertRejected(value, MalformedURLException.class);
      }
    }

    /**
     * Values resembling schemes or Windows paths, which the Windows-like path check does not match.
     */
    @Nested
    class NearMiss {
      @ParameterizedTest
      @ValueSource(strings = {
          "C:",
          "C:file.pdf",
          "urn:isbn:0451450523",
          "foo:bar",
          "AB:/docs",
          "1:/docs",
          "://docs",
          "docs/C:/file.pdf",
          "docs/12:30.log",
          "\\docs\\file.pdf",
          "//server/share/file.pdf"
      })
      @EnabledOnOs({ OS.LINUX, OS.MAC })
      void isParsedAsPathOnUnix(String value) {
        Path path = assertInstanceOf(Path.class, Clis.parseLocation(value));

        assertEquals(Path.of(value), path);
      }

      @ParameterizedTest
      @ValueSource(strings = {
          "urn:isbn:0451450523",
          "foo:bar",
          "AB:/docs",
          "1:/docs",
          "://docs",
          "docs/C:/file.pdf",
          "docs/12:30.log"
      })
      @EnabledOnOs(OS.WINDOWS)
      void withStrayColonIsRejectedOnWindows(String value) {
        assertRejected(value, InvalidPathException.class);
      }
    }

    @Nested
    class RelativeValue {
      @ParameterizedTest
      @ValueSource(strings = {
          "",
          "file.pdf",
          "docs/file.pdf",
          "./file.pdf",
          "../docs/file.pdf",
          // Invalid as URI, valid as path
          "my docs/file.pdf",
          "100%.pdf"
      })
      void isParsedAsRelativePath(String value) {
        Path path = assertInstanceOf(Path.class, Clis.parseLocation(value));

        assertEquals(Path.of(value), path);
        assertFalse(path.isAbsolute());
      }
    }

    @Nested
    class WindowsLikeAbsolutePath {
      @ParameterizedTest
      @ValueSource(strings = {
          "C:/docs/file.pdf",
          "C:\\docs\\file.pdf",
          "c:/",
          "Z:\\",
          // "://" at index 1 denotes a drive letter, not a scheme.
          "C://docs",
          // UNC
          "\\\\server\\share\\file.pdf"
      })
      @EnabledOnOs(OS.WINDOWS)
      void isParsedAsPathOnWindows(String value) {
        Path path = assertInstanceOf(Path.class, Clis.parseLocation(value));

        assertEquals(Path.of(value), path);
        assertTrue(path.isAbsolute());
      }

      @ParameterizedTest
      @ValueSource(strings = {
          "C:/docs/file.pdf",
          "C:\\docs\\file.pdf",
          "c:/",
          "Z:\\",
          "C://docs",
          "\\\\server\\share\\file.pdf"
      })
      @EnabledOnOs({ OS.LINUX, OS.MAC })
      void isRejectedOnUnix(String value) {
        assertThrows(IllegalArgumentException.class, () -> Clis.parseLocation(value));
      }
    }

    private static void assertRejected(String value, Class<? extends Exception> causeType) {
      var ex = assertThrows(IllegalArgumentException.class, () -> Clis.parseLocation(value));

      assertInstanceOf(causeType, ex.getCause());
    }

    @Test
    void invalidPathIsRejected() {
      // NUL is illegal in both URIs and paths on any platform.
      assertRejected("file\0.pdf", InvalidPathException.class);
    }

    @Test
    @SuppressWarnings("DataFlowIssue")
    void nullIsRejected() {
      assertThrows(NullPointerException.class, () -> Clis.parseLocation(null));
    }
  }

  @Test
  void parseArgs() {
    COMBINATION.verify(
        (argsString) -> Clis.parseArgs(argsString),
        List.of("argsString"),
        // argsString
        asList(
            // Quoted arguments embracing whitespace.
            "val1 val2 \"val3 (dquote)\" 'val4 (squote)'",
            // Quoted arguments with inner escaping.
            "val1 \"val2 (\\\"dquote\\\")\" 'val3 (\\'squote\\')'",
            // Quoted argument continuing on missing closing quote.
            "val1 \"val2 (\\\"dquote\\\") 'val3 (\\'squote\\')'",
            // Quoted argument continuing on contiguous quoted chunks without whitespace in between.
            "val1 \"val2 (\\\"dquote\\\")\"'val3 (\\'squote\\')'",
            // Multi-line arguments.
            "\"Multi-\nLine\nArgument\" \"val2\"",
            // Escaped backslashes.
            "val1 C:\\\\Some\\\\Random\\\\Path\\\\"));
  }
}