## v0.12.0 (2026-12-30)

### BREAKING CHANGE

- - `BuiltinStep.RELEASE_CHANGELOG_UPDATE` replaced by `RELEASE_PREPARE`
  - custom CHANGELOG template moved to common resources (local configuration now ignored)

### Feat

- **build**:
  - generalize release preparation step (`BuiltinStep.RELEASE_PREPARE`)

### Fix

- **build**:
  - run `BuiltinStep.RELEASE_PREPARE` on root project only

## v0.11.0 (2026-12-28)

### BREAKING CHANGE

- `@internal-pom` profile and `.profile.internal-pom` activation file renamed as `@internal` and `.profile.internal`, respectively

### Feat

- **base**:
  - add `@full-pom` profile
  - add support to private property flattening (`@full-pom` profile)
- **build**:
  - add CSS stylesheet for Javadoc 25
- **super**:
  - improve restricted deployment profiles
- **util**:
  - add `Clis::parseLocation`
  - improve class name utilities (`Objects`)

### Fix

- **base**:
  - enable javadoc (`@internal` profile)
  - fix main jar links from test-jar javadoc
- **build**:
  - improve javadoc CSS
  - improve javadoc CSS/2
  - improve log messages (`flatten-parent-pom` script)
  - support projects without third-party assets (`check-reuse` script)
- **deps**:
  - bump com.github.javaparser:javaparser-core from 3.28.2 to 3.29.0 (#228)
  - bump errorprone.version from 2.53.0 to 2.54.0 (#234)
  - bump groovy.version from 6.0.1 to 6.0.2 (#236)
  - bump io.github.classgraph:classgraph from 4.8.200 to 4.8.201 (#224)
  - bump io.github.git-commit-id:git-commit-id-maven-plugin from 10.1.0 to 10.1.1 (#237)
  - bump io.github.git-commit-id:git-commit-id-maven-plugin from 10.0.2 to 10.1.0 (#229)
  - bump io.github.git-commit-id:git-commit-id-maven-plugin from 10.0.1 to 10.0.2 (#226)
  - bump jada.version from 0.5.0 to 0.6.0
  - bump jada.version from 0.4.1 to 0.5.0
  - bump maven.version from 3.10.2 to 3.10.3 (#227)
  - bump me.fabriciorby:maven-surefire-junit5-tree-reporter from 2.2.0 to 2.2.1 (#232)
  - bump org.apache.maven.plugins:maven-failsafe-plugin from 3.6.1 to 3.7.0 (#231)
  - bump org.apache.maven.plugins:maven-surefire-plugin from 3.6.1 to 3.7.0 (#233)
  - bump org.codehaus.mojo:license-maven-plugin from 2.10.0 to 2.10.1 (#225)

### Refactor

- **build**:
  - update javadoc resource layout to JDK 25

## v0.10.0 (2026-12-09)

### BREAKING CHANGE

- Removed from `build` module:
  - `JavaParsers`
  - `Tuple*`

### Refactor

- swap dependency order between `build` and `util` modules

## v0.9.0 (2026-12-07)

### BREAKING CHANGE

- - `ContentAsserter::doAssertEquals` replaced `expectedResourceName` parameter with `expectedResourceBasename`, and added `fileExtension` parameter
  - `ModelAsserter::assertEquals` replaced `expectedResourceName` parameter with `expectedResourceBasename`
- - `elseGet` renamed as `elseGetOrNull`
  - `toStringStable` renamed as `toStableString`
- `Aggregation` renamed as `Collective`; `Aggregations` renamed as `Collectives`; `XtCollection/XtMap::with` renamed as `and`; `XtCollection/XtMap::withAll` renamed as `andAll`; `XtCollection/XtMap::without` renamed as `but`; `XtCollection::withoutAll` renamed as `butAll`; `XtCollection/XtMap::withoutAny` renamed as `none`; `XtList::withReplace` renamed as `instead`; `XtList::withPlace` renamed as `anyway`;
- `Aggregations::emptyToNull` renamed as `nullIfEmpty`; `Aggregations::nullToEmpty` renamed as `emptyIfNull`; `Strings::emptyToNull` renamed as `nullIfEmpty`; `Strings::nullToEmpty` renamed as `emptyIfNull`
- `Aggregations::size` overloads redefined
- `ArgumentException` semantics for `null` value changed (`ARG_VALUE__OMITTED` sentinel introduced)
- `Asserter.ErrorMessageBuilder::pageError` removed
- `Asserter::evalAssertionError` renamed as `evalAssertionResult`; `Asserter::isUpdatable` signature changed
- `BiFunction` matchers replaced by `BiPredicate`
- `build.test.model` subpackage moved to `build.test.assertion.model`
- `Builds::runScript` renamed as `runHook`; `src/conf/scripts` hook directory renamed as `src/conf/hooks`
- `Builds` moved to `org.pdfclown.common.build`; `Runtimes` moved to `org.pdfclown.common.build.system`
- `Cloneable` renamed as `XtCloneable`
- `Collectives` renamed as `Collects`
- `Conditions.requireElement()` renamed as `requireSuch`, and counterpart `Exceptions.missing()` renamed as `missingSuch`; `Conditions.requireElement(...)` and counterpart `Exceptions.missing(...)` changed thrown exception to `ElementNotFoundException`; `ResourceNotFoundException` moved to `net` subpackage
- `Conditions::require*Range` renamed as `Conditions::requireWithin*`
- `Conditions::requireAddIndexRange` redefined as `Collectives::checkIndexForAdd`; `Conditions::requireNormal` redefined as `Normalizations::normalizeToNonEmpty`; `Conditions::requireWithinByte` removed
- `Conditions::requireElement` semantics changed (`description` parameter redefined as `typeDescription`); `ElementNotFoundException` constructors changed (`typeDescription` parameter added); `Exceptions::missing` changed (`typeDescription` parameter added)
- `Conditions::requirePresent` renamed as `requireElement`
- `DefaultLogCaptorProvider` redefined as `Log4jCaptor.Provider`
- `DependsOn` replaced by `RequiresDependencies`; `Needs` removed
- `Derived` annotation removed
- `DynamicMap::putRelated` replaced by `putDynamic` (parameter order changed)
- `ElementNotFoundException::getRef` return type redefined as nullable
- `ElementNotFoundException` superclass changed (`NoSuchElementException`); `Exceptions::missingSuch` renamed as `missing`; `Conditions::requireSuch` renamed as `requireElement`; `Conditions::require*` (unchecked) thrown types explicitly declared
- `Enums.get(String)` removed
- `Exceptions::missingClass` renamed as `brokenDependency`; `Requires` annotation renamed as `Needs`
- `Exceptions::missingPath` renamed as `missingFile`
- `Exceptions::unexpected` signature changed (`name` parameter added)
- `Exceptions::wrongArg(String, Object...)` overload removed; default argument name in `ArgumentException` removed
- `expectedObjResourceBasename` (former `expectedDiffResourceBasename`) of `ModelAsserter::assertDiffEquals` changed its semantics, causing a common "_diff" suffix to be added on filename resolution
- `Files::baseName` renamed as `basename`
- `Files::relativize` and `Uris::relativize` parameters swapped and renamed (`from` as `base`, `to` as `path`/`uri`) `Uris::normalize` renamed as `normal`
- `Functions::let` replaced by `peek` and `ifPresent`; `Functions::tryLet` replaced by `peekQuietly` and `ifPresentTry`
- `Functions::peek` renamed as `tap`; `Functions::peekQuietly` renamed as `tapQuietly`; `Strings::emptyIfNull`  renamed as `emptyOr`; `Strings::nullIfEmpty` renamed as `nullOr`; `Collects::emptyIfNull`  renamed as `emptyOr`; `Collects::nullIfEmpty` renamed as `nullOr`; `Charsets::getBytesOrNull`  renamed as `bytesOrNull`; `Charsets::tryGetBytes`  renamed as `tryBytes`
- `Functions` API methods renamed: `to` as `toOrNull`, `toElseGet` as `toElseGetOrNull`, `toElseGetNonNull` as `toElseGet`, `toNonNull` as `to`, `tryToElseGet` as `tryToElseGetOrNull`, `tryToElseGetNonNull` as `tryToElseGet`
- `get` renamed as `tryGet`; `getOrThrow` renamed as `get`
- `HierarchicalTypeComparator` moved into `Comparators`; `HierarchicalTypeComparator::get` replaced by `Comparators::hierarchicalType`
- `InitNonNull` replaced by `Initializer`; `LazyNonNull` redefined as `MonotonicNonNull`
- `java.version` property replaced with `target.jdk`; `jdk.version` property replaced with `build.jdk`
- `LogCaptorProvider` removed default API members (implementations are forced to explicitly declare their actual state)
- `LogManager.APPENDER_NAME__ASSERT` renamed as `APPENDER_NAME__ASSERTION`; `LogManager::bindLogger` removed
- `MapAdapter` redefined as `Aggregations::mapOn`; `Aggregations::hashSet` removed (redundant)
- `ModelAsserter::assertDiffEquals` and related parametric types (`TMapDiff`, `TDiff`) removed; `ModelDiffer` removed
- `ModelComparator` renamed as `ModelDiffer`
- `Normalizations` removed
- `Objects.OBJ_ARRAY__EMPTY`, `Strings.STR_ARRAY__EMPTY` removed
- `Objects::closeQuietly` renamed as `tryClose`; `Objects::init` renamed as `tryInit` with different return type (`Class` instead of `boolean`); `Objects::initElseThrow` renamed as `init` with different return type (`Class` instead of `boolean`); `Objects::loaderOf` redefined as `loader` with different semantics (`obj` parameter replaced by `loadingHint` where `null` corresponds to current class loader); `Objects::type` redefined as `tryType` with different semantics (loading only, NOT initialization); `Objects::typeElseThrow` redefined as `type` with different semantics (loading only, NOT initialization); `Objects::typeOf` renamed as `type`
- `Objects::equalsOrContains` moved to `Aggregations`; `Objects::equalsOrNull` removed
- `Objects::splitFqn` replaced with `Objects.FQName`
- `Objects::tryClose` renamed as `closeQuietly`
- `onRelease` build event renamed as `onReleaseBegin`
- `PagedMediaAsserter.ChecksumList::get` changed return value if undefined (empty array instead of null)
- `PagedMediaAsserter::buildDiffImage` redefined as `diff`; `PagedMediaAsserter` checksum-related members (`buildChecksum`, `readExpectedChecksums`, `writeExpectedChecksums`) removed
- `PagedMediaAsserter::imageFile` redefined as `getImageFile` (default filename syntax changed)
- `ProcessException.command` property removed
- `Reflects::call` renamed as `tryCall`; `Reflects::callOrThrow` renamed as `call`; `Reflects::methodFqn` renamed as `fqn`
- `Reflects::call` return type changed to `void` (use `Reflects::get` to get the return value instead); `Reflects::tryCall` return type changed to `boolean` (use `Reflects::tryGet` to get the return value instead)
- `Reflects` object-invocation methods removed (use `org.joor.Reflect` instead); `Reflects::method` renamed as `stackMethod`
- `ReleaseManager::getMavenCommand` signature redefined
- `Resource` API redefined; `Clis.parseResource(name, fileResolver)` replaced by `Clis.parseResource(name, cl)`
- `Resource` factories' return type flattened from `Optional` to plain `@Nullable`
- `Resource` factory methods do not return `null` references anymore; instead, `Resource::exists` is the way to check resource existence
- `ResourceNames::fromPath` semantics changed (`baseDir` argument is always required)
- `reuse` tool required on dependant projects' deployment
- `Systems::parsePropertyBoolean` renamed as `parseBooleanProperty`
- `test.expected.update` system property type changed from `boolean` to `Asserter.UpdateMode`
- `TextAsserter` and related `Assertions::assertTextEquals` removed
- `Texts.TextCoords` renamed as `Texts.TextPosition`
- `Texts.TextPosition` moved to `text` subpackage; `Texts` removed; `Strings::coords` return value changed to plain `TextPosition`
- `Times` utilities don't accept null values anymore
- `UnmodifiableView` replaced with `ReadOnly`
- `Verifiers` singleton names stripped of "VERIFIER__" prefix
- `Visitable::accept` type parameters removed
- `Xmls::applyFeature` moved to `Securities`; `Xmls.FeatureSetter` redefined as `Securities.FeatureApplier`;
- `Xmls` factory methods fail fast in case of security features incompatible with the chosen XML processor implementation
- `XtList::withElse` renamed as `withReplace`, `XtList::withElseSafe` renamed as `withPlace`, `XtList::withoutSafe` renamed as `withoutTry`
- `XtMap::getAny` renamed as `getFirst`
- Error Prone option files (`src/conf/errorprone/options`, `src/conf/errorprone/test-options`) replaced with corresponding properties (`lint.errorprone`, `lint.errorprone.test`)
- Object equivalence implementation for `ClasspathResource`, `FileResource`, `Indent`, `Range`, `Tuple`, `WebResource` changed to honor the Liskov Substitution Principle
- remove `LogManager::isLevelOverridden`
- Type argument removed from `Class`-typed parameters to simplfy API usage

### Feat

- **build**:
  - add `PagedMediaAsserter`
  - add forbidden licenses check to `check-reuse` script
  - add support to shared resources in test environment
  - consolidate `Asserter` hierarchy
  - consolidate `LogManager` (automatic configuration discovery and composition)
  - consolidate `ReleaseManager`
  - consolidate `ServiceProvider` implementations
  - consolidate license and copyright notice management
  - consolidate test domain modelling
  - flatten `Class` parameters in `ModelMapper`
  - implement perceptual page image diff (`PagedMediaAsserter`)
  - improve `BootstrapLog`
  - improve `ContentAsserter` hierarchy
  - improve `LogCaptorProvider`
  - improve `ModelAsserter`
  - improve `PagedMediaAsserter`
  - improve assertion resources update (`Asserter`)
  - improve build scripts
  - improve logging management
  - improve script support (`Builds`)
  - improve test harness
  - move test model-related code to `test.assertion.model` subpackage
  - redefine `test.expected.update` system property type
  - remove `TextAsserter`
  - rename `assert.*` system properties as `test.*`
  - simplify `Verifiers` singleton names
- **super**:
  - consolidate Javadoc checks
  - improve compiler lint configuration
  - improve packaging
  - redefine build configuration (Java setup and linting)
  - rename `onRelease` build event
  - replace Error Prone option files with configuration properties
- **util**:
  - add `Charsets`
  - add `Conditions::requirePresent`
  - add `Exceptions::EOF` overload
  - add `Experimental` annotation
  - add `Snapshot` annotation
  - add `Streams::zip`
  - add `Strings::stripToNull`
  - add `XtOutputStream`
  - add instantiation methods to `Reflects`
  - add neutral case transformations (`Strings`)
  - add predicates support to `Functions`
  - add resource resolution (`Objects`)
  - add SPDX utilities
  - add string-related `splitAll` utilities
  - change missing resource semantics (`Resource`)
  - consolidate `Charsets`
  - consolidate `Conditions`
  - consolidate `Enums`
  - consolidate `Exceptions::wrongArg`
  - consolidate `Exceptions`
  - consolidate `Functions`
  - consolidate `Objects`
  - consolidate `Reflects`
  - consolidate `Resource` hierarchy
  - consolidate mutability annotations
  - consolidate system properties resolution
  - consolidate text position utilities
  - harmonize classpath resource resolution
  - improve `ArgumentException`
  - improve `Bytes`
  - improve `Chars`
  - improve `Collects`
  - improve `Conditions::requirePresent`
  - improve `Conditions`
  - improve `Enums`
  - improve `Files`
  - improve `Functions`
  - improve `measure` subpackage
  - improve `net` package
  - improve `Objects`
  - improve `ProcessException`
  - improve `Reflects`
  - improve `ResourceNames`
  - improve `TextPosition`
  - improve annotations
  - improve dependency annotations
  - improve dynamic aggregations
  - improve exception handling (`Conditions` and `Exceptions`)
  - improve IO package
  - improve nullness annotations
  - improve SPI
  - move aggregation-related classes to `util.collect` package
  - move text-related utilities to `text` subpackage
  - normalize `Functions` API
  - normalize nullness (`Times`)
  - normalize signatures of path relativization methods
  - redefine `Aggregation` hierarchy as `Collective`
  - redefine `Enums`
  - redefine `Reflects`
  - redefine optional dependencies support (`RequiresDependencies`)
  - refactor `HierarchicalTypeComparator`
  - remove `Derived` annotation
  - remove empty-array constants
  - rename `Cloneable` as `XtCloneable`
  - rename `Conditions::require*Range`
  - rename empty/null object conversion methods
  - replace `Objects::splitFqn` with `Objects.FQName`
  - simplify `Visitable::accept`
  - support full globbing (`Patterns`)

### Fix

- **build**:
  - fix `commitDirty` parameter (`init-build-info` script)
  - fix `pick-jar-licenses` script
  - fix assertion model ordering
  - fix integration test selection CLI argument (`-Dit.test`)
  - fix return type of `PagedMediaAsserter.ChecksumList::get`
  - improve `checkstyle-checks`
  - let `AssertionError` propagate (`CallVerifier`)
  - restore map entries default format (`ModelMapper`)
  - update checkstyle configuration
- **deps**:
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.11.0 to 3.12.0 (#215)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.10.4 to 3.11.0 (#202)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.10.3 to 3.10.4 (#182)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.10.2 to 3.10.3 (#176)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.10.0 to 3.10.2 (#164)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.9.0 to 3.10.0 (#148)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.8.0 to 3.9.0 (#138)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.7.0 to 3.8.0 (#122)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.6.0 to 3.7.0 (#120)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.5.1 to 3.6.0 (#111)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.4.0 to 3.5.1 (#104)
  - bump com.github.javaparser:javaparser-core from 3.28.1 to 3.28.2 (#114)
  - bump com.google.guava:guava to 33.8.0-jre
  - bump com.google.jimfs:jimfs from 1.3.1 to 1.3.2 (#147)
  - bump com.puppycrawl.tools:checkstyle from 14.4.0 to 14.5.0 (#219)
  - bump com.puppycrawl.tools:checkstyle from 14.3.0 to 14.4.0 (#201)
  - bump com.puppycrawl.tools:checkstyle from 14.1.0 to 14.3.0 (#178)
  - bump com.puppycrawl.tools:checkstyle from 14.0.0 to 14.1.0 (#162)
  - bump com.puppycrawl.tools:checkstyle from 12.3.1 to 14.0.0 (#149)
  - bump com.uber.nullaway:nullaway from 0.14.3 to 0.14.4 (#212)
  - bump com.uber.nullaway:nullaway from 0.14.2 to 0.14.3 (#191)
  - bump com.uber.nullaway:nullaway from 0.14.1 to 0.14.2 (#179)
  - bump com.uber.nullaway:nullaway from 0.14.0 to 0.14.1 (#157)
  - bump com.uber.nullaway:nullaway from 0.13.8 to 0.14.0 (#152)
  - bump com.uber.nullaway:nullaway from 0.13.7 to 0.13.8 (#129)
  - bump commons-codec:commons-codec from 1.22.1 to 1.23.0 (#185)
  - bump commons-codec:commons-codec from 1.22.0 to 1.22.1 (#134)
  - bump error-prone.version from 2.49.0 to 2.50.0 (#117)
  - bump errorprone.version from 2.52.0 to 2.53.0 (#211)
  - bump errorprone.version from 2.51.0 to 2.52.0 (#198)
  - bump errorprone.version from 2.50.0 to 2.51.0 (#192)
  - bump groovy.version from 6.0.0 to 6.0.1 (#220)
  - bump io.github.classgraph:classgraph from 4.8.199 to 4.8.200 (#204)
  - bump io.github.classgraph:classgraph from 4.8.197 to 4.8.199 (#196)
  - bump io.github.classgraph:classgraph from 4.8.196 to 4.8.197 (#180)
  - bump io.github.classgraph:classgraph from 4.8.195 to 4.8.196 (#174)
  - bump io.github.classgraph:classgraph from 4.8.194 to 4.8.195 (#165)
  - bump io.github.classgraph:classgraph from 4.8.192 to 4.8.194 (#154)
  - bump io.github.classgraph:classgraph from 4.8.190 to 4.8.192 (#145)
  - bump io.github.classgraph:classgraph from 4.8.186 to 4.8.190 (#143)
  - bump io.github.classgraph:classgraph from 4.8.184 to 4.8.186 (#137)
  - bump io.github.git-commit-id:git-commit-id-maven-plugin from 10.0.0 to 10.0.1 (#158)
  - bump junit.version from 6.1.2 to 6.1.3 (#144)
  - bump junit.version from 6.1.1 to 6.1.2 (#128)
  - bump junit.version from 6.1.0 to 6.1.1 (#124)
  - bump junit.version from 6.0.3 to 6.1.0 (#116)
  - bump maven.version from 3.10.1 to 3.10.2 (#214)
  - bump maven.version from 3.10.0 to 3.10.1 (#210)
  - bump maven.version from 3.9.16 to 3.10.0 (#175)
  - bump maven.version from 3.9.15 to 3.9.16 (#105)
  - bump me.fabriciorby:maven-surefire-junit5-tree-reporter from 2.1.0 to 2.2.0 (#203)
  - bump me.fabriciorby:maven-surefire-junit5-tree-reporter from 2.0.0 to 2.1.0 (#188)
  - bump me.fabriciorby:maven-surefire-junit5-tree-reporter from 1.5.1 to 2.0.0 (#186)
  - bump net.bytebuddy:byte-buddy from 1.18.16 to 1.18.17 (#199)
  - bump net.bytebuddy:byte-buddy from 1.18.15 to 1.18.16 (#194)
  - bump net.bytebuddy:byte-buddy from 1.18.14 to 1.18.15 (#187)
  - bump net.bytebuddy:byte-buddy from 1.18.13 to 1.18.14 (#166)
  - bump net.bytebuddy:byte-buddy from 1.18.12 to 1.18.13 (#160)
  - bump net.bytebuddy:byte-buddy from 1.18.11 to 1.18.12 (#146)
  - bump net.bytebuddy:byte-buddy from 1.18.10 to 1.18.11 (#125)
  - bump net.bytebuddy:byte-buddy from 1.18.8 to 1.18.10 (#113)
  - bump org.apache.commons:commons-lang3 from 3.21.0 to 3.22.0 (#206)
  - bump org.apache.commons:commons-lang3 from 3.20.0 to 3.21.0 (#177)
  - bump org.apache.groovy:groovy from 5.1.2 to 6.0.0 (#171)
  - bump org.apache.groovy:groovy from 5.1.1 to 5.1.2 (#167)
  - bump org.apache.groovy:groovy from 5.1.0 to 5.1.1 (#153)
  - bump org.apache.groovy:groovy from 5.0.8 to 5.1.0 (#142)
  - bump org.apache.groovy:groovy from 5.0.7 to 5.0.8 (#133)
  - bump org.apache.groovy:groovy from 5.0.6 to 5.0.7 (#123)
  - bump org.apache.logging.log4j:log4j-bom from 2.26.0 to 2.26.1 (#127)
  - bump org.apache.maven.plugin-tools:maven-plugin-annotations from 3.15.2 to 3.16.0 (#163)
  - bump org.apache.maven.plugins:maven-compiler-plugin from 3.15.0 to 3.16.0 (#155)
  - bump org.apache.maven.plugins:maven-dependency-plugin from 3.10.0 to 3.11.0 (#109)
  - bump org.apache.maven.plugins:maven-enforcer-plugin from 3.6.3 to 3.7.0 (#197)
  - bump org.apache.maven.plugins:maven-enforcer-plugin from 3.6.2 to 3.6.3 (#106)
  - bump org.apache.maven.plugins:maven-failsafe-plugin from 3.6.0 to 3.6.1 (#195)
  - bump org.apache.maven.plugins:maven-failsafe-plugin from 3.5.6 to 3.6.0 (#161)
  - bump org.apache.maven.plugins:maven-failsafe-plugin from 3.5.5 to 3.5.6 (#112)
  - bump org.apache.maven.plugins:maven-jar-plugin from 3.5.0 to 3.5.1 (#132)
  - bump org.apache.maven.plugins:maven-surefire-plugin from 3.6.0 to 3.6.1 (#193)
  - bump org.apache.maven.plugins:maven-surefire-plugin from 3.5.6 to 3.6.0 (#159)
  - bump org.apache.maven.plugins:maven-surefire-plugin from 3.5.5 to 3.5.6 (#110)
  - bump org.apache.maven.plugins:maven-toolchains-plugin from 3.2.0 to 3.3.0 (#135)
  - bump org.codehaus.gmavenplus:gmavenplus-plugin from 5.0.0 to 5.1.0 (#126)
  - bump org.codehaus.gmavenplus:gmavenplus-plugin from 4.3.1 to 5.0.0 (#115)
  - bump org.codehaus.mojo:flatten-maven-plugin from 1.10.0 to 1.10.1 (#223)
  - bump org.codehaus.mojo:flatten-maven-plugin from 1.9.0 to 1.10.0 (#217)
  - bump org.codehaus.mojo:flatten-maven-plugin from 1.8.0 to 1.9.0 (#208)
  - bump org.codehaus.mojo:flatten-maven-plugin from 1.7.3 to 1.8.0 (#130)
  - bump org.codehaus.mojo:license-maven-plugin from 2.9.0 to 2.10.0 (#213)
  - bump org.codehaus.mojo:xml-maven-plugin from 1.4.0 to 1.4.1 (#222)
  - bump org.codehaus.mojo:xml-maven-plugin from 1.2.2 to 1.4.0 (#207)
  - bump org.codehaus.mojo:xml-maven-plugin from 1.2.1 to 1.2.2 (#168)
  - bump org.jooq:joor from 0.9.16 to 0.9.17 (#209)
  - bump org.jooq:joor from 0.9.15 to 0.9.16 (#183)
  - bump org.jsoup:jsoup from 1.23.2 to 1.24.1 (#200)
  - bump org.jsoup:jsoup from 1.23.1 to 1.23.2 (#151)
  - bump org.jsoup:jsoup from 1.22.2 to 1.23.1 (#141)
  - bump org.jspecify:jspecify from 1.0.0 to 1.0.1 (#140)
  - bump org.pdfclown:pdfclown-common-util from 0.7.0 to 0.8.0
  - bump org.slf4j:slf4j-bom from 2.0.19 to 2.0.20 (#173)
  - bump org.slf4j:slf4j-bom from 2.0.18 to 2.0.19 (#169)
  - bump org.slf4j:slf4j-bom from 2.0.17 to 2.0.18 (#103)
  - bump org.sonatype.central:central-publishing-maven-plugin from 0.11.0 to 0.12.0 (#184)
  - bump org.sonatype.central:central-publishing-maven-plugin from 0.10.0 to 0.11.0 (#119)
  - bump prettier for spotless-maven-plugin from 2.0.5 to 3.8.3
  - bump tech.units:indriya from 2.2.3 to 2.2.4 (#108)
  - redefine reflection dependencies
- **super**:
  - fix resource copy order
  - restore `publish` profile
  - update lint configuration
- **util**:
  - consolidate aggregations
  - consolidate aggregations/2
  - consolidate aggregations/3
  - consolidate aggregations/4
  - consolidate aggregations/5
  - consolidate aggregations/6
  - enforce XML security features (`Xmls`)
  - fix `Objects::equalsAny` nullness
  - fix literal representation of floating-point numbers (`Objects`)
  - harmonize `NotImplementedException` message
  - harmonize exception message handling
  - improve `ElementNotFoundException`
  - improve `ElementNotFoundException`/2
  - improve `Objects::equalsAny` varargs signature
  - improve `ServiceProvider`
  - make `BaseXnum` thread-safe
- normalize object equivalence implementations

### Refactor

- **build**:
  - clean up code
  - consolidate `init-build-info` script
  - consolidate `ProjectDirId`
  - consolidate `release` Groovy script as resource
  - consolidate SPI implementations
  - decouple page image comparison from `PagedMediaAsserter`
  - normalize codebase
  - refine `ModelAsserter`
  - relocate classes from redundant `org.pdfclown.common.build.util.system` package
- **util**:
  - clean up code (`Objects`)
  - consolidate `collects` subpackage
  - consolidate `Objects`
  - consolidate `Xmls` API
  - consolidate `XtMap`
  - consolidate exceptions
  - improve `DualQuantity`
  - improve `Enums`
  - redefine `Exceptions::missingPath`
  - refine `Spdx`
  - refine `Spdx`/2
  - remove `Normalizations`
  - streamline API method names
- clean up code
- lint code
- lint code (Error Prone)
- lint code (NullAway)
- lint code (RequireExplicitNullMarking)
- normalize object equivalence implementations
- normalize object equivalence implementations/2
- normalize object equivalence implementations/3
- refine logging
- simplify internal state of `Tuple` hierarchy

## v0.8.0 (2026-05-14)

### BREAKING CHANGE

- `Aggregations::stream` removed
- `Asserter.SYSTEM_PROPERTY__FILES_UPDATE` replaced by `SYSTEM_PROPERTY__UPDATE_EXPECTED`
- `Assertions::assertParameterized` and related API removed
- `Clis` removed from `build` module
- `Objects::basicLiteral` semantics changed
- `org.pdfclown.common.build.util.io.ResourceNames` moved to `org.pdfclown.common.util.io.ResourceNames`
- `Reflects::method` changed return type to `Optional<Method>`
- `RelatedMap` renamed as `DynamicMap`; `RelatedSet` renamed as `DynamicSet`
- `ResourceNames::toTypeName` semantics changed (file extension removed, dotted folder parts not allowed)
- `TestUnit::localName` changed semantics (test unit-specific resources are placed in directory of the same name)
- redefine `Verifier.Namer` as `Verifier.DefaultNamer`; move `Verifier::verifyResponse` to `CallVerifier`

### Feat

- **build**:
  - harmonize `Asserter`s to approval files' naming conventions
  - implement support to ApprovalTests
  - improve `ResourceNames` (class names semantics)
  - improve `Verifier` hierarchy
  - improve test resources layout
  - remove `Clis`
  - replace `Asserter.SYSTEM_PROPERTY__FILES_UPDATE`
- **util**:
  - add `Clis.InclusionFilter` hierarchy
  - add `defaultValue` support to `Systems::getBooleanProperty`
  - improve `Objects` (non-basic literal formatters)
  - improve `Reflects` (optional return types)
  - remove `Aggregations::stream`
  - rename dynamic aggregations
- move `ResourceNames` to `util` module
- replace parametric assertions (`Assertions::assertParameterized`) with approvals (`Verifier`)

### Fix

- **deps**:
  - bump com.github.javaparser:javaparser-core from 3.28.0 to 3.28.1 (#101)
  - bump groovy.version from 5.0.5 to 5.0.6 (#99)
  - bump jada.version from 0.3.0 to 0.4.1
  - bump org.apache.logging.log4j:log4j-bom from 2.25.4 to 2.26.0 (#98)
  - bump org.pdfclown:pdfclown-common-util from 0.6.0 to 0.7.0
- **util**:
  - fix `Objects::toStringStable`
  - generalize `Patterns::globToRegex`
  - improve `ResourceNames::fromPath`

### Refactor

- **build**:
  - consolidate `CallVerifier` hierarchy
- **util**:
  - improve `Objects` (nullness annotations)

## v0.7.0 (2026-04-25)

### BREAKING CHANGE

- `averageLineLength` parameter replaced by `maxLength`; `marker` parameter length included in `maxLength`
- `Fluent` removed
- `IndentPrintWriter` removed (use `IndentWriter` instead)
- `Objects::objCast` renamed as `tryCast`
- `Objects` API redefined (`any` renamed as `anyThat` to emphasize functional use; `Locale`-related methods removed (`locale`, `localeNorm`) in favor of Apache Commons Lang3 equivalents (`LocaleUtils::toLocale`); `superTypes` return type changed to `Stream<Class>` to harmonize with other type hierarchy-related methods)
- `Objects` utilities `tryGet` and `tryGetElse` moved to `Functions`
- `Objects` utilities redefined:
  - `objDo` moved to `Functions::let`
  - `objElseGet` renamed as `elseGet`
  - `objTo` moved to `Functions::to`
  - `objToElse` moved to `Functions::toElse`
  - `objToElseGet` moved to `Functions::toElseGet`
  - `objToElseGetNonNull` moved to `Functions::toElseGetNonNull`
  - `quiet` renamed as `quietly`
- `ProjectPathResolver`, `MavenPathResolver` parameterless constructors removed
- `ResourceNames::isDir` removed
- `Strings::indexOfElse` and `Strings::lastIndexOfElse` changed `defaultIndex` parameter semantics (`Strings::STR_LENGTH`, instead of out-of-bound value, to return string length); `Strings::strToInteger` removed
- `TestUnit` API redefined (`getTestName` renamed as `getTestLabel`; `getTestMethodName` renamed as `getTestName`)

### Feat

- **build**:
  - improve `ResourceNames`
  - improve `TestUnit`
- **util**:
  - change `Strings::abbreviateMultiline` semantics
  - consolidate indentation-capable writers
  - improve `IndentWriter`
  - improve `Objects`
  - improve `Strings`
  - move functional utilities to `Functions`
  - move functional utilities to `Functions`/2
  - remove `Fluent`

### Fix

- **build**:
  - fix `Assertions.ExpectedGeneration`
  - fix `ModelMapper` on null key
  - improve `Asserter` hierarchy on assertion error
  - improve `checkstyle-checks`
  - initialize `LogManager` on test startup
  - update Jada bibliography
- **deps**:
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.3.0 to 3.4.0 (#87)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.2.1 to 3.3.0 (#82)
  - bump commons-io:commons-io from 2.21.0 to 2.22.0 (#94)
  - bump groovy.version from 5.0.4 to 5.0.5 (#90)
  - bump io.github.git-commit-id:git-commit-id-maven-plugin from 9.0.2 to 10.0.0 (#91)
  - bump maven.version from 3.9.14 to 3.9.15 (#92)
  - bump maven.version from 3.9.12 to 3.9.14 (#85)
  - bump net.bytebuddy:byte-buddy from 1.18.7 to 1.18.8 (#89)
  - bump net.bytebuddy:byte-buddy from 1.18.5 to 1.18.7 (#83)
  - bump org.apache.logging.log4j:log4j-bom from 2.25.3 to 2.25.4 (#88)
  - bump org.apache.maven.plugins:maven-shade-plugin from 3.6.1 to 3.6.2 (#84)
  - bump org.jsoup:jsoup from 1.22.1 to 1.22.2 (#95)
- **util**:
  - fix `Strings::abbreviateMultiline`
  - improve `Enums`
  - improve aggregation nullness declarations
- clean up nullness annotations

### Refactor

- **build**:
  - remove temporary pdfclown-common-util code
- normalize the codebase
- specify `ExpectedGeneration` type parameter

## v0.6.0 (2026-03-03)

### BREAKING CHANGE

- - `ResourceNames.based(Path,...)` renamed as `fromPath`
  - `ResourceNames::path` renamed as `toPath`
  - `TestEnvironment::resolveName` renamed as `name`
- `indexOfElseEnd` replaced by `indexOfElse`.
- `ParamMessage.format(String, Object[], int)` removed.
- failure message mapping API redefined in `Assertions`.

### Feat

- **build**:
  - add `log.level` system property
  - add `Mocks::mockFileSystems`
  - consolidate resource names support (`ResourceNames`)
  - improve parameterized tests portability and automation (`Assertions`)
  - improve resource resolution (`TestUnit::getTestResourcePath`)
- **util**:
  - add `Objects::enclosingTypes`
  - consolidate `Xmls::toString` overloads
  - improve `Objects`
  - improve `Strings`
  - update fluent collections

### Fix

- **build**:
  - improve Javadoc page layout
  - normalize assertion system properties
  - update javadoc bibliographic entries (CSS 2.2)
- **deps**:
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.2.0 to 3.2.1 (#69)
  - bump com.diffplug.spotless:spotless-maven-plugin from 3.1.0 to 3.2.0 (#68)
  - bump groovy.version from 5.0.3 to 5.0.4 (#65)
  - bump net.bytebuddy:byte-buddy from 1.18.4 to 1.18.5 (#71)
  - bump org.apache.maven.plugins:maven-dependency-plugin from 3.9.0 to 3.10.0 (#72)
  - bump org.apache.maven.plugins:maven-failsafe-plugin from 3.5.4 to 3.5.5 (#77)
  - bump org.apache.maven.plugins:maven-surefire-plugin from 3.5.4 to 3.5.5 (#76)
  - bump org.codehaus.gmavenplus:gmavenplus-plugin from 4.3.0 to 4.3.1 (#73)
  - bump org.codehaus.gmavenplus:gmavenplus-plugin from 4.2.1 to 4.3.0 (#66)
  - bump org.codehaus.mojo:xml-maven-plugin from 1.2.0 to 1.2.1 (#67)
  - bump org.pdfclown:jada-maven-plugin from 0.2.2 to 0.3.0 (#79)
  - bump org.pdfclown:jada-maven-plugin from 0.2.0 to 0.2.2 (#64)
  - bump org.pdfclown:pdfclown-common-util from 0.4.0 to 0.5.0
- **util**:
  - consolidate `Throwable` argument (`ParamMessage`)
  - improve `Objects::toString...` methods

## v0.5.0 (2026-01-17)

### BREAKING CHANGE

- `Builds` API redefined.
- `org.pdfclown.common.build.meta` replaced by `org.pdfclown.common.util.meta`.
- `Processes` API redefined.
- `ReleaseManager` constructor redefined.

### Feat

- **build**:
  - add support to `onRelease` script hook
- **util**:
  - add support to interactive shell execution (`Processes`)

### Fix

- **build**:
  - improve `Builds`
  - support local maven executable resolution (`Builds::classpath`)
- **deps**:
  - bump net.bytebuddy:byte-buddy from 1.18.3 to 1.18.4 (#63)
  - bump org.pdfclown:pdfclown-common-util from 0.2.2 to 0.4.0
- **super**:
  - fix Javadoc links
- **util**:
  - improve `Processes`

## v0.4.0 (2026-01-11)

### BREAKING CHANGE

- `SemVer` renamed to `SemVer2`, its API redefined.
- `ServiceProvider` API breaks compatibility because of changed return types.
- API references to shaded pdfclown-common-util (`org.pdfclown.common.build.util`) have been remapped to `org.pdfclown.common.build.shaded.util`.
- Execution identifiers redefined:
  - default-test-javadoc-> generate-test-javadoc-jar
  - execute-jar-init -> init-build-info
  - flatten -> flatten-pom
  - get-git-commit-info -> init-git-commit-info
  - help-mojo-generate -> generate-help-mojo
  - integration-test -> run-integration-test
  - javadoc-jar-generate -> generate-javadoc-jar
  - mojo-descriptor-generate -> generate-plugin-descriptor
  - sisu-index-generate -> generate-sisu-index
  - sources-attach -> generate-sources-jar
  - sources-checkstyle -> check-sources-style

### Feat

- **build**:
  - define `LogCaptorProvider` (SPI)
- **util**:
  - add support to `Appendable` for `Objects::toStringWith...`
  - add support to `byte[]` stream (`IntStream`)
  - add support to unsigned `byte[]` stream (`IntStream`)
  - consolidate `ServiceProvider`
- expand versioning metadata model

### Fix

- **build**:
  - improve javadoc table rows contrast
  - simplify pdfclown-common-util shade mapping
- **deps**:
  - bump com.github.javaparser:javaparser-core from 3.27.1 to 3.28.0 (#59)
  - bump com.puppycrawl.tools:checkstyle from 12.3.0 to 12.3.1 (#56)
  - bump org.jsoup:jsoup from 1.21.2 to 1.22.1 (#55)
  - bump org.owasp:dependency-check-maven from 12.1.9 to 12.2.0 (#61)
  - bump org.sonatype.central:central-publishing-maven-plugin from 0.9.0 to 0.10.0 (#57)
- **super**:
  - improve POM (execution identifiers)
- **util**:
  - improve `Object::toString`-related utilities

### Refactor

- **util**:
  - clean up code (`ServiceProvider`)
- normalize `Object::toString` implementations
- normalize derived fields

## v0.3.0 (2025-12-30)

### BREAKING CHANGE

- old API references to the temporary bootstrap copy of pdfclown-common-util (`org.pdfclown.common.build.internal.util_`) have been remapped to `org.pdfclown.common.build.util`.

### Fix

- **build**:
  - restore default javadoc table row styles
  - shade pdfclown-common-util
- **deps**:
  - bump maven.version from 3.9.11 to 3.9.12 (#51)
  - bump net.bytebuddy:byte-buddy from 1.18.2 to 1.18.3 (#50)
  - bump org.pdfclown:jada-maven-plugin from 0.1.3 to 0.2.0 (#54)
  - bump org.pdfclown:jada-maven-plugin from 0.1.2 to 0.1.3 (#53)
- **super**:
  - fix `MANIFEST.MF` generation

## v0.2.2 (2025-12-24)

### Fix

- improve `internal-pom` profile

## v0.2.1 (2025-12-22)

### Fix

- **deps**:
  - bump jada.version from 0.1.0 to 0.1.2

## v0.2.0 (2025-12-22)

### Feat

- add Jada to enhance Javadoc

## v0.1.1 (2025-12-22)

### Fix

- **build**:
  - fix default release sequence (`DEPLOY_SCM_CHECKOUT` step)
  - fix default release sequence (`DEPLOY` step)
- **deps**:
  - bump log4j.version from 2.25.2 to 2.25.3 (#49)

## v0.1.0 (2025-12-20)
