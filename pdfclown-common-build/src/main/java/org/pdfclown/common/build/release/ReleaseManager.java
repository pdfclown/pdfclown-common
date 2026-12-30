/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (ReleaseManager.java) is part of pdfclown-common-build module in pdfClown Common project
  <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */
package org.pdfclown.common.build.release;

import static java.nio.file.Files.exists;
import static java.util.Arrays.asList;
import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.containsWhitespace;
import static org.apache.commons.lang3.StringUtils.stripToEmpty;
import static org.apache.commons.lang3.SystemUtils.IS_OS_UNIX;
import static org.pdfclown.common.util.Exceptions.runtime;
import static org.pdfclown.common.util.Exceptions.unexpected;
import static org.pdfclown.common.util.Exceptions.wrongArg;
import static org.pdfclown.common.util.Exceptions.wrongState;
import static org.pdfclown.common.util.Strings.EMPTY;
import static org.pdfclown.common.util.collect.Collects.isEmpty;
import static org.pdfclown.common.util.collect.Collects.list;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.pdfclown.common.util.meta.SemVer;
import org.pdfclown.common.util.meta.SemVer1;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

/**
 * Release manager.
 * <p>
 * Lightweight alternative to <a href="https://maven.apache.org/maven-release/index.html">Maven
 * Release</a>, focused on
 * <a href="https://maven.apache.org/guides/mini/guide-maven-ci-friendly.html">Maven CI-Friendly
 * Versions</a>.
 * </p>
 * <p>
 * To maximize flexibility while still retaining a self-documenting version declaration, this
 * implementation assumes {@code revision} is specified through the corresponding parameter in
 * {@code .mvn/maven.config} instead of a property inside {@code pom.xml} (the latter proved
 * problematic in case of complex reactor hierarchies).
 * </p>
 * <p>
 * Build profiles can be activated for {@linkplain #getDeploymentProfiles() deployment} and
 * {@linkplain #getInstallationProfiles() installation}; their activation depends on whether
 * {@linkplain ReleaseManager#isRemotePushEnabled() remote push} is enabled or not, respectively.
 * </p>
 * <p>
 * To locally simulate the release without modifying the state of remote SCM and artifact
 * repositories, set {@link ReleaseManager#isRemotePushEnabled() remotePushEnabled} to {@code false}
 * (NOTE: afterward, this will require manual revert of local SCM commits and tagging in non-CI
 * environments, as no rollback has been implemented yet). To simulate the release without any side
 * effect, set {@link ReleaseManager#isDryRun() dryRun} to {@code true}.
 * </p>
 * <p>
 * This implementation assumes Unix (Bash shell) as OS, and Git as SCM.
 * </p>
 *
 * @author Stefano Chizzolini
 */
public class ReleaseManager {
  private static final Logger log = LoggerFactory.getLogger(ReleaseManager.class);

  static final String SCM_REF__HEAD = "HEAD";

  static final String SYSTEM_PROPERTY__TARGET_JDK_HOME = "target.jdk.home";

  private static final String MAVEN_EXEC__GLOBAL = "mvn";
  private static final String MAVEN_EXEC__WRAPPER = "./mvnw";

  static void checkOS() {
    if (!IS_OS_UNIX)
      throw wrongState("MUST run under a Unix system");
  }

  private static String checkProfiles(String value) {
    if (containsWhitespace(requireNonNull(value)))
      throw wrongArg("value", value, "MUST NOT contain whitespace");

    return value;
  }

  /**
   * Resolves the next development version according to
   * <a href="https://maven.apache.org/pom.html#Version_Order_Specification">Maven's Version Order
   * Specification</a>.
   * <p>
   * Such version will have {@code SNAPSHOT} as pre-release suffix, while its incremental identifier
   * will be calculated as follows:
   * </p>
   * <ul>
   * <li>if {@code releaseVersion} is regular (say, {@code 2.0.0}), increment its patch (say,
   * {@code 2.0.1-SNAPSHOT})</li>
   * <li>otherwise ({@code releaseVersion} is pre-release — say, {@code 2.0.0-alpha-1}), increment
   * its pre-release number (say, {@code 2.0.0-alpha-2-SNAPSHOT})</li>
   * </ul>
   */
  private static SemVer1 nextDevVersion(SemVer1 releaseVersion) {
    return (releaseVersion.isRegular() ? releaseVersion.next(SemVer.Id.PATCH)
        : releaseVersion.next(SemVer.Id.PRERELEASE))
            .withPrereleaseSuffix(-1, "SNAPSHOT");
  }

  private static String scmTag(String version) {
    return "v" + version;
  }

  private final Path baseDir;
  private String deploymentProfiles = EMPTY;
  private final String devVersion;
  private boolean dryRun;
  private String installationProfiles = EMPTY;
  private final String mavenExec;
  private String preparationProfiles = EMPTY;
  private String releaseBranchStartPoint = EMPTY;
  private final String releaseTag;
  private final String releaseVersion;
  private boolean remotePushEnabled = true;
  private final List<Step> steps = new ArrayList<>(asList(BuiltinStep.values()));

  /**
   * @param releaseVersion
   *          (SemVer1)
   */
  public ReleaseManager(Path baseDir, String releaseVersion) {
    checkOS();

    var releaseVer = SemVer1.of(requireNonNull(releaseVersion, "`releaseVersion`"));

    this.baseDir = requireNonNull(baseDir, "`baseDir`");
    this.releaseVersion = releaseVer.toString();

    this.devVersion = nextDevVersion(releaseVer).toString();
    this.releaseTag = scmTag(this.releaseVersion);
    this.mavenExec = exists(Path.of(MAVEN_EXEC__WRAPPER)) ? MAVEN_EXEC__WRAPPER
        : MAVEN_EXEC__GLOBAL;
  }

  /**
   * Executes a release.
   * <p>
   * A release comprises its preparation and deployment.
   * </p>
   *
   * @implNote In case of {@link #isDryRun() dryRun}, the initial read-only steps are executed,
   *           whilst the other ones are simulated.
   */
  public void execute() {
    log.info(
        """
            Execution details:
            - release branch start point: {}
            - release version (tag): {} ({})
            - next development version: {}
            - deployment profiles: {}
            - installation profiles: {}
            - remote push: {}
            - dry run: {}""",
        getReleaseBranchStartPoint().isEmpty() ? SCM_REF__HEAD : getReleaseBranchStartPoint(),
        getReleaseVersion(), getReleaseTag(),
        getDevVersion(),
        getDeploymentProfiles(),
        getInstallationProfiles(),
        isRemotePushEnabled()
            ? "YES (publishing + remote SCM push)"
            : "NO (local installation + local SCM commit)",
        isDryRun());

    var dryExecutable = true;
    for (var it = steps.listIterator(); it.hasNext();) {
      var i = it.nextIndex() + 1;
      var e = it.next();

      log.info("Step {} ({})", i, e.getName());

      if (!e.isReadOnly()) {
        dryExecutable = false;
      }
      if (!dryRun || dryExecutable) {
        try {
          e.execute(this);
        } catch (Exception ex) {
          if (dryRun) {
            log.warn("Step {} ({}) FAILED", i, e.getName(), ex);
          } else
            throw runtime("Step {} ({}) FAILED", i, e.getName(), ex);
        }
      }
    }
  }

  /**
   * Root project directory.
   */
  public Path getBaseDir() {
    return baseDir;
  }

  /**
   * Build profiles to activate on deploy.
   *
   * @return Comma-separated list.
   */
  public String getDeploymentProfiles() {
    return deploymentProfiles;
  }

  /**
   * Next development version.
   */
  public String getDevVersion() {
    return devVersion;
  }

  /**
   * Build profiles to activate on installation.
   *
   * @return Comma-separated list.
   * @see #isRemotePushEnabled()
   */
  public String getInstallationProfiles() {
    return installationProfiles;
  }

  /**
   * Prepares a Maven CI command.
   *
   * @param args
   *          Maven arguments (phases, goals, options).
   */
  public List<String> getMavenCommand(String... args) {
    if (isEmpty(args))
      throw wrongArg("args", null, "MUST be NOT empty");

    return list(getMavenExec(), "--batch-mode", "--errors").andAll(List.of(args));
  }

  /**
   * Maven executable.
   *
   * @implNote Local Maven Wrapper ({@code ./mvnw}) has priority over global counterpart
   *           ({@code mvn}).
   */
  public String getMavenExec() {
    return mavenExec;
  }

  /**
   * Build profiles to activate on release preparation.
   *
   * @return Comma-separated list.
   */
  public String getPreparationProfiles() {
    return preparationProfiles;
  }

  /**
   * SCM reference to the commit the release branch is created from.
   * <p>
   * Typically a branch, either default (current version line) or specific to an older version line
   * (for example, "2.x").
   * </p>
   *
   * @return Empty, if HEAD on default branch.
   */
  public String getReleaseBranchStartPoint() {
    return releaseBranchStartPoint;
  }

  /**
   * Release tag.
   */
  public String getReleaseTag() {
    return releaseTag;
  }

  /**
   * Release version.
   */
  public String getReleaseVersion() {
    return releaseVersion;
  }

  /**
   * Release steps to execute.
   * <p>
   * By default, corresponds to the whole sequence of {@link BuiltinStep}.
   * </p>
   */
  public List<Step> getSteps() {
    return steps;
  }

  /**
   * Whether the execution is only simulated.
   */
  public boolean isDryRun() {
    return dryRun;
  }

  /**
   * Whether remote SCM and artifact repositories can be updated.
   * <p>
   * Disable to locally simulate the release (installation, commits and tagging to local
   * repositories).
   * </p>
   */
  public boolean isRemotePushEnabled() {
    return remotePushEnabled;
  }

  /**
   * Logs an event.
   */
  public void log(Level level, String message, Object... args) {
    /*
     * NOTE: Modern `Logger::atLevel` method may not be supported by SLF4J implementations like
     * `MavenSimpleLogger`, so we have to fall back to legacy specialized methods.
     */
    switch (level) {
      case TRACE -> log.trace(message, args);
      case INFO -> log.info(message, args);
      case DEBUG -> log.debug(message, args);
      case WARN -> log.warn(message, args);
      case ERROR -> log.error(message, args);
      default -> throw unexpected(level);
    }
  }

  /**
   * Sets {@link #getDeploymentProfiles() deploymentProfiles}.
   */
  public ReleaseManager setDeploymentProfiles(String value) {
    deploymentProfiles = checkProfiles(value);
    return this;
  }

  /**
   * Sets {@link #isDryRun() dryRun}.
   */
  public ReleaseManager setDryRun(boolean value) {
    dryRun = value;
    return this;
  }

  /**
   * Sets {@link #getInstallationProfiles() installationProfiles}.
   */
  public ReleaseManager setInstallationProfiles(String value) {
    installationProfiles = checkProfiles(value);
    return this;
  }

  /**
   * Sets {@link #getPreparationProfiles() preparationProfiles}.
   */
  public ReleaseManager setPreparationProfiles(String value) {
    preparationProfiles = value;
    return this;
  }

  /**
   * Sets {@link #getReleaseBranchStartPoint() releaseBranchStartPoint}.
   */
  public ReleaseManager setReleaseBranchStartPoint(@Nullable String value) {
    releaseBranchStartPoint = stripToEmpty(value);
    return this;
  }

  /**
   * Sets {@link #isRemotePushEnabled() remotePushEnabled}.
   */
  public ReleaseManager setRemotePushEnabled(boolean value) {
    remotePushEnabled = value;
    return this;
  }
}
