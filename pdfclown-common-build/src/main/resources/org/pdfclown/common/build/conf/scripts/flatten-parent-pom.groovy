/*
  SPDX-FileCopyrightText: 2025-2026 Stefano Chizzolini and contributors

  SPDX-License-Identifier: LGPL-3.0-or-later

  This file (flatten-parent-pom.groovy) is part of pdfclown-common-build module in pdfClown Common
  project <https://github.com/pdfclown/pdfclown-common>

  DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER. If you reuse (entirely or partially)
  this file, you MUST add your own copyright notice in a separate comment block below this file
  header, listing the main changes you applied to the original source.
 */

/*-
  This script resolves the parent hierarchy of a POM (local via <relativePath>, default ../pom.xml,
  or remote via Maven coordinates) and merges, from the root POM down to the given POM, each POM
  into its parent.

  BINDING VARIABLES:
    - flattenPom        (OPTIONAL; default: current project's POM)
                        POM to flatten (path, relative to the project's basedir).
    - flattenOutput     (OPTIONAL; default: "${project.build.directory}/.flattened-pom.xml")
                        Output file (path, relative to the project's basedir).
    - flattenRemotePom  (OPTIONAL; default: false)
                        Flattens also  parents that are not found locally and must be resolved from
                        a repository. When false, the walk stops at the first remote parent, and its
                        `<parent>` coordinates are left in place in the resulting POM.
    - flattenUpdatePom  (OPTIONAL; default: true)
                        Points the project's POM file at the resulting flattened POM (see
                        `flattenOutput`), so that it is installed/deployed instead of the original.
                        Only applied when the flattened POM is the project's own POM (that is,
                        `flattenPom` is not set to another file).

  REQUIRES:
    - org.pdfclown:pdfclown-common-util
    - Maven Resolver through session's Plexus container (for remote parents resolution)

  This script only applies to POMs with packaging `pom`; for any other packaging it throws an
  exception. In order to work properly, its execution must be bound to a phase before `package`.

  The parent POM is preserved in its formatting, ordering and contents, comments inclusive. The
  child's definitions are then, depending on their semantics, either:
    - added (together with the comments directly preceding them)
    - merged into (replacing the parent's definition they override)
  The child's `<parent>` element is dropped, since it has been merged.

  Merge semantics follow Maven inheritance:
    - not inherited (removed from the parent before merging):
      - artifactId
      - name
      - description
      - packaging
      - modules
      - plugins/executions with `<inherited>false</inherited>`
    - merged by key:
      - dependencies (g:a:type:classifier)
      - plugins (g:a)
      - executions (id)
      - exclusions
      - extensions
      - repositories
      - pluginRepositories
      - profiles
      - reportSets
    - merged recursively by element name, honoring `combine.self="override"` and
      `combine.children="append"` (child's attributes win -- on an element that already exists in
      the parent, these attributes are consumed by the merge and not copied; on an element that is
      new to the parent, they are retained, because when a remote parent is kept
      (flattenRemotePom=false) Maven still applies them when merging the flattened POM into that
      parent, and dropping them would cut the inheritance):
      - configuration
    - replaced as a whole if the child defines them:
      - resources
      - testResources
      - filters
      - licenses
      - developers
      - contributors
      - mailingLists
    - everything else: merged recursively by element name, leaf values are replaced

  Private properties (names beginning with `private.`) are build internals which are not published:
  after merging, each reference to them (`${...}`, or `@{...}` late replacement) is replaced with
  their value, and their definitions are removed (together with the comments directly preceding
  them, and any `<properties>` element left empty).

  As private properties must be constant and project-independent, an exception is thrown if:
    - a profile overrides a private property with a different value
    - a private property value resolves to an absolute filesystem path, plain or as `file:` URI
      (such as `${project.basedir}` or `${user.home}`), which either exists or has an existing
      ancestor of at least 2 segments; relative paths are ignored

  Orphaned references to private properties, lacking an applicable definition to resolve from, are
  left as-is, and a warning is logged.

  Known limitations:
    - private properties are inlined from the POM definitions only; overrides from the command line
      or settings are ignored
    - references outside the POM (such as in filtered resources) are not rewritten
    - `<url>` and `<scm>` URLs are NOT path-adjusted per child like Maven does
    - `${project.parent.*}` expressions in a parent are NOT rewritten (if a remote parent is still
      inherited from, a warning is logged, otherwise an exception is thrown)
    - version ranges in `<parent>` are NOT supported
 */

import java.nio.file.Path
import java.nio.file.Paths
import java.util.regex.Pattern
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.apache.maven.plugin.PluginParameterExpressionEvaluator
import org.eclipse.aether.RepositorySystem
import org.eclipse.aether.artifact.DefaultArtifact
import org.eclipse.aether.resolution.ArtifactRequest
import org.pdfclown.common.util.security.SecurityFeatureException
import org.pdfclown.common.util.xml.Xmls
import org.w3c.dom.Comment
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.NodeList


/*
  Gets the value of the binding variable associated to the given name.

  @return {@code defaultValue}, if the variable is null or blank.
  @throws IllegalArgumentException if unresolved interpolation (such as "${undefined.property}").
 */
def param = { String name, Object defaultValue ->
  if (!binding.hasVariable(name))
    return defaultValue

  def v = binding.getVariable(name)
  if (v == null || (v instanceof CharSequence && v.toString().trim().isEmpty()))
    return defaultValue
  else if (v instanceof CharSequence && v.toString().contains('${'))
    throw new IllegalArgumentException("Binding variable '${name}' has an unresolved value: ${v}")
  else
    return v
}
def flag = { String name, boolean defaultValue ->
  String s = String.valueOf(param(name, defaultValue)).trim()
  if (s.equalsIgnoreCase('true'))
    return true
  else if (s.equalsIgnoreCase('false'))
    return false
  else {
    log.warn("Binding variable '${name}' must be true or false, got '${s}'; using ${defaultValue}")
    return defaultValue
  }
}
def asFile = { Object v ->
  File f = v instanceof File ? (File) v : new File(String.valueOf(v))
  return f.isAbsolute() ? f : new File(project.basedir, f.path)
}

File givenPom = param('flattenPom', null) ? asFile(param('flattenPom', null))
    : project.file
File output = param('flattenOutput', null) ? asFile(param('flattenOutput', null))
    : new File(project.build.directory, '.flattened-pom.xml')
boolean updatePom = flag('flattenUpdatePom', true)
boolean flattenRemote = flag('flattenRemotePom', false)

/*
  1. POM hierarchy resolution.

  chain[0] = given POM ... chain[last] = root POM
 */
log.info("[1] POM hierarchy resolution")
List<Map> chain = []
Set<String> seen = [] as Set
File file = givenPom
boolean local = true
while (true) {
  if (!seen.add(file.canonicalPath))
    throw new IllegalStateException("Cyclic parent hierarchy at ${file}")

  Document doc = parsePom(file)
  chain << [file: file, doc: doc]
  if (chain.size() == 1) {
    // NOTE: Only parent POMs (`pom` packaging) are flattened.
    String packaging = PomMerger.text(doc.documentElement, 'packaging') ?: 'jar'
    if (packaging != 'pom')
      throw new IllegalStateException("${file} has packaging '${packaging}'; " +
          "this script only applies to projects with packaging 'pom'")
  }
  Element parentEl = PomMerger.first(doc.documentElement, 'parent')
  if (parentEl == null)
    break

  String g = PomMerger.text(parentEl, 'groupId')
  String a = PomMerger.text(parentEl, 'artifactId')
  String v = PomMerger.text(parentEl, 'version')
  File next = local ? findLocalParent(file, parentEl)
      : null // NOTE: Remote POMs never use `<relativePath>`
  // Local parent (to flatten)?
  if (next != null) {
    log.info("* parent `${g}:${a}:${v}` is LOCAL (to merge): ${next}")
  }
  // Remote parent, to keep?
  else if (!flattenRemote) {
    log.info("* parent `${g}:${a}:${v}` is REMOTE (to keep as <parent> -- `flattenRemotePom` " +
        "property is false)")
    break
  }
  // Remote parent, to flatten.
  else {
    next = resolveRemoteParent(session, project, g, a, v)
    local = false
    log.info("* parent `${g}:${a}:${v}` is REMOTE (to merge): ${next}")
  }
  file = next
}

/*
  2. POM merge (from the root down to the given POM).
 */
log.info("[2] POM merge")
final def merger = new PomMerger()
Document result = chain.last().doc
for (int i = chain.size() - 2; i >= 0; i--) {
  log.info("* ${chain[i].file} --> ${chain[i + 1].file}")
  result = merger.merge(result, chain[i].doc)
}

/*
  3. Property flattening.
 */
log.info("[3] Property flattening")

/*
  3.1. Private properties.

  Each `private.`-prefixed property is inlined replacing its references, and its definition is
  removed.
 */
def evaluator = new PluginParameterExpressionEvaluator(session, mojoExecution)
new PrivateProperties(
    merger: merger,
    log: log,
    userProperties: session.userProperties,
    evaluate: { String name -> evaluator.evaluate('${' + name + '}') }
).inline(result)

// Serialize flattened POM!
String encoding = chain.last().doc.xmlEncoding ?: 'UTF-8'
String xml = PomMerger.serialize(result, encoding)

/*
  3.2. CI-friendly version.

  Project version is inlined replacing `${revision}` references.
 */
if (xml.contains('${revision}')) {
  String resolved = project.version
  if (resolved == null || resolved.contains('${'))
    throw new IllegalStateException("Cannot resolve `\${revision}`: project version is " +
        "'${resolved}'")

  xml = xml.replace('${revision}', resolved)
  log.info("* `revision` flattened as \"${resolved}\"")
}

/*
  4. Flattened POM persistence.
 */
log.info("[4] Flattened POM persistence")
output.parentFile.mkdirs()
output.setText(xml, encoding)
log.info("${chain.size()} POM(s) flattened into ${output}")

// Property check.
if (xml.contains('${project.parent.') || xml.contains('${parent.')) {
  if (PomMerger.first(result.documentElement, 'parent') != null) {
    log.warn('Flattened POM references ${project.parent.*}; it now refers to the retained remote ' +
        'parent, which may differ from the flattened local parent it referred to before')
  } else
    throw new IllegalStateException('Flattened POM still references ${project.parent.*}; those ' +
        'expressions are meaningless after flattening')
}

/*
  5. Project POM file replacement with flattened POM.

  Makes install/deploy the flattened POM instead of the original one.
 */
if (updatePom) {
  log.info("[5] Project POM file replacement")
  if (givenPom.canonicalFile == project.file.canonicalFile) {
    /*
      NOTE: `setPomFile` changes only `MavenProject.file`; `setFile` would also change `basedir`.
     */
    project.setPomFile(output.canonicalFile)
    log.info("Project POM file is now ${output} -- install/deploy will deliver it")
  } else {
    log.warn("`flattenPom` is not the project's POM -- project POM file left unchanged")
  }
}










/**
 * DOM based, formatting preserving POM merger.
 */
class PomMerger {
  static final List<String> NOT_INHERITED = [
      'artifactId', 'name', 'description', 'packaging', 'modules']

  static final Set<String> REPLACE_WHOLE = [
      'resources', 'testResources', 'filters', 'licenses', 'developers', 'contributors',
      'mailingLists', 'modules'] as Set

  static final List<String> ORDER = [
      'modelVersion', 'parent', 'groupId', 'artifactId', 'version', 'packaging', 'name',
      'description', 'url', 'inceptionYear', 'organization', 'licenses', 'developers',
      'contributors', 'mailingLists', 'prerequisites', 'modules', 'scm', 'issueManagement',
      'ciManagement', 'distributionManagement', 'properties', 'dependencyManagement',
      'dependencies', 'repositories', 'pluginRepositories', 'build', 'reporting', 'profiles']

  /**
   * Merge directives of the child. They are consumed (dropped) only on elements that have a
   * counterpart in the parent; on elements that are new to the parent they are retained, since
   * they must still apply when the flattened POM is merged into a retained remote parent.
   */
  static final List<String> CONSUMED_ATTRIBUTES = ['combine.self', 'combine.children']

  String unit = '    '

  /**
   * Returns a new document: a deep copy of parentDoc with childDoc merged into it.
   */
  Document merge(Document parentDoc, Document childDoc) {
    def result = (Document) parentDoc.cloneNode(true)
    Element target = result.documentElement
    unit = detectUnit(target)
    NOT_INHERITED.each { String n ->
      elements(target)
          .findAll { it.nodeName == n }
          .each { removeWithComments(it) }
    }
    stripNonInheritedPlugins(target)
    mergeByName(target, childDoc.documentElement, ['parent'] as Set)
    return result
  }

  static String serialize(Document doc, String encoding) {
    def b = new StringBuilder()
    b.append('<?xml version="1.0" encoding="').append(encoding).append('"?>\n')
    for (Node n = doc.firstChild; n != null; n = n.nextSibling) {
      switch (n.nodeType) {
        case Node.COMMENT_NODE:
          b.append('<!--').append(n.nodeValue).append('-->\n')
          break
        case Node.PROCESSING_INSTRUCTION_NODE:
          b.append('<?').append(n.nodeName).append(' ').append(n.nodeValue).append('?>\n')
          break
        case Node.ELEMENT_NODE:
          def t = TransformerFactory.newInstance().newTransformer()
          t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, 'yes')
          t.setOutputProperty(OutputKeys.METHOD, 'xml')
          t.setOutputProperty(OutputKeys.ENCODING, encoding)
          def w = new StringWriter()
          t.transform(new DOMSource(n), new StreamResult(w))
          b.append(w).append('\n')
          break
        default:
          break
      }
    }
    return b.toString()
  }

  // ---- merge strategies -------------------------------------------------------------------------

  void mergeByName(Element t, Element s, Set<String> skip = []) {
    for (Element se : elements(s)) {
      if (skip.contains(se.nodeName))
        continue

      Element te = first(t, se.nodeName)
      if (te == null) {
        appendNew(t, se)
      } else if (REPLACE_WHOLE.contains(se.nodeName)) {
        replaceElements([te], [se])
      } else if (elements(se).isEmpty()) {
        // NOTE: Empty child element must not wipe a complex parent definition.
        if (!(elements(te).size() > 0 && se.textContent.trim().isEmpty())) {
          replaceElements([te], [se])
        }
      } else if (elements(te).isEmpty()) {
        replaceElements([te], [se])
      } else {
        mergeInto(te, se)
      }
    }
  }

  void mergeInto(Element te, Element se) {
    switch (te.nodeName) {
      case 'configuration':
        mergeConfig(te, se)
        break
      case 'goals':
        mergeGoals(te, se)
        break
      default:
        Closure k = keyFn(te.nodeName)
        if (k != null) {
          mergeKeyed(te, se, k)
        } else {
          mergeByName(te, se)
        }
    }
  }

  void mergeKeyed(Element t, Element s, Closure keyFn) {
    Map<String, Element> index = [:]
    elements(t).each { index.putIfAbsent((String) keyFn(it), it) }
    for (Element se : elements(s)) {
      Element te = index[(String) keyFn(se)]
      if (te == null) {
        appendNew(t, se)
      } else {
        mergeInto(te, se)
      }
    }
  }

  void mergeGoals(Element t, Element s) {
    Set<String> existing = elements(t).collect { it.textContent.trim() } as Set
    elements(s).each {
      if (!existing.contains(it.textContent.trim())) {
        appendNew(t, it)
      }
    }
  }

  void mergeConfig(Element t, Element s) {
    if (s.getAttribute('combine.self') == 'override') {
      replaceElements([t], [s])
      return
    }
    copyAttributes(t, s)
    if (s.getAttribute('combine.children') == 'append') {
      elements(s).each { appendNew(t, it) }
      return
    }
    elements(s)
        .collect { it.nodeName }
        .unique()
        .each { String name ->
          List<Element> sl = elements(s).findAll { it.nodeName == name }
          List<Element> tl = elements(t).findAll { it.nodeName == name }
          if (tl.isEmpty()) {
            sl.each { appendNew(t, it) }
          } else if (sl.size() == 1 && tl.size() == 1
              && !elements(sl[0]).isEmpty() && !elements(tl[0]).isEmpty()) {
            mergeConfig(tl[0], sl[0])
          } else {
            replaceElements(tl, sl)
          }
        }
  }

  static Closure keyFn(String container) {
    switch (container) {
      case 'dependencies':
        return { Element e ->
          [text(e, 'groupId'), text(e, 'artifactId'), text(e, 'type') ?: 'jar',
           text(e, 'classifier')].join(':')
        }
      case 'plugins':
        return { Element e ->
          (text(e, 'groupId') ?: 'org.apache.maven.plugins') + ':' + text(e, 'artifactId')
        }
      case ['extensions', 'exclusions']:
        return { Element e -> text(e, 'groupId') + ':' + text(e, 'artifactId') }
      case ['executions', 'reportSets']:
        return { Element e -> text(e, 'id') ?: 'default' }
      case ['repositories', 'pluginRepositories', 'profiles']:
        return { Element e -> text(e, 'id') }
      default:
        return null
    }
  }

  void stripNonInheritedPlugins(Element e) {
    if (e.nodeName == 'configuration' || e.nodeName == 'properties')
      return
    else if (e.nodeName == 'plugins') {
      elements(e).each { Element p ->
        if (text(p, 'inherited') == 'false') {
          removeWithComments(p)
        } else {
          Element ex = first(p, 'executions')
          if (ex != null) {
            elements(ex)
                .findAll { text(it, 'inherited') == 'false' }
                .each { removeWithComments(it) }
          }
        }
      }
    }
    elements(e).each { stripNonInheritedPlugins(it) }
  }

  // ---- DOM editing with formatting preservation -------------------------------------------------

  /**
   * Appends a copy of se (with its preceding comments) to t, at the canonical place for <project>.
   */
  void appendNew(Element t, Element se, Element counterpart = null) {
    Document d = t.ownerDocument
    String ci = childIndent(t)
    List<Node> nodes = commentsBefore(se).collect {
      d.importNode(it, true)
    }
    Element ne = importClean(d, se, counterpart)
    reformat(ne, ci)
    nodes << ne
    if (t.parentNode instanceof Document) {
      int r = rank(se.nodeName)
      Element ref = elements(t).find { rank(it.nodeName) > r }
      if (ref != null) {
        insertBefore(commentGroupStart(ref), nodes, ci)
        return
      }
    }
    append(t, nodes, ci)
  }

  /**
   * Replaces tl (same-named siblings) by copies of sl; the parent's comments stay in place.
   */
  void replaceElements(List<Element> tl, List<Element> sl) {
    Element first = tl[0]
    Node parent = first.parentNode
    Document d = first.ownerDocument
    String ind = indentOf(first)
    List<Node> nodes = []
    sl.each { Element se ->
      commentsBefore(se).each { nodes << d.importNode(it, true) }
      Element ne = importClean(d, se, first)
      reformat(ne, ind)
      nodes << ne
    }
    insertBefore(first, nodes, ind)
    tl.each { parent.removeChild(it) }
    squeeze(parent)
  }

  void insertBefore(Node ref, List<Node> nodes, String indent) {
    Node parent = ref.parentNode
    Document d = parent.ownerDocument
    nodes.each { Node n ->
      parent.insertBefore(n, ref)
      parent.insertBefore(d.createTextNode('\n' + indent), ref)
    }
  }

  void append(Element t, List<Node> nodes, String ci) {
    Document d = t.ownerDocument
    Node trailing = t.lastChild
    if (!(trailing != null && isWs(trailing) && trailing.nodeValue.contains('\n'))) {
      if (elements(t).isEmpty()) {
        while (t.firstChild != null) t.removeChild(t.firstChild)
      }
      trailing = t.appendChild(d.createTextNode('\n' + indentOf(t)))
    }
    nodes.each { Node n ->
      t.insertBefore(d.createTextNode('\n' + ci), trailing)
      t.insertBefore(n, trailing)
    }
  }

  /**
   * Re-indents an imported subtree (only elements that have element children and no mixed text).
   */
  void reformat(Element e, String indent) {
    List<Node> kids = children(e)
    if (!kids.any { it instanceof Element })
      return

    if (kids.any { !isWs(it) && !(it instanceof Element) && !(it instanceof Comment) })
      return

    kids.findAll { isWs(it) }.each { e.removeChild(it) }
    String ci = indent + unit
    Document d = e.ownerDocument
    children(e).each { Node k ->
      e.insertBefore(d.createTextNode('\n' + ci), k)
      if (k instanceof Element) {
        reformat((Element) k, ci)
      }
    }
    e.appendChild(d.createTextNode('\n' + indent))
  }

  void removeWithComments(Element e) {
    Node parent = e.parentNode
    commentsBefore(e).each { parent.removeChild(it) }
    parent.removeChild(e)
    squeeze(parent)
  }

  /**
   * Collapses runs of whitespace-only text nodes (keeping the last), avoiding blank lines after
   * removals.
   */
  void squeeze(Node parent) {
    Node n = parent.firstChild
    while (n != null) {
      Node next = n.nextSibling
      if (isWs(n) && next != null && isWs(next)) {
        parent.removeChild(n)
      }
      n = next
    }
  }

  /**
   * Copies s's attributes onto the existing t, except the merge directives, which t's merge
   * consumes.
   */
  void copyAttributes(Element t, Element s) {
    for (int i = 0; i < s.attributes.length; i++) {
      Node a = s.attributes.item(i)
      if (!CONSUMED_ATTRIBUTES.contains(a.nodeName)) {
        t.setAttribute(a.nodeName, a.nodeValue)
      }
    }
  }

  /**
   * Deep-imports a child element. Merge directives (combine.*) are dropped on every element of the
   * subtree that has a counterpart in the parent (matched by name along the path starting at
   * {@code counterpart}) and retained on the others; with no counterpart they are all retained.
   */
  Element importClean(Document d, Element se, Element counterpart) {
    Element ne = (Element) d.importNode(se, true)
    stripAgainst(ne, counterpart)
    return ne
  }

  void stripAgainst(Element ne, Element counterpart) {
    if (counterpart != null) {
      CONSUMED_ATTRIBUTES.each { if (ne.hasAttribute(it)) ne.removeAttribute(it) }
    }
    elements(ne).each { Element c ->
      stripAgainst(c, counterpart == null ? null : first(counterpart, c.nodeName))
    }
  }

  // ---- helpers ----------------------------------------------------------------------------------

  List<Node> commentsBefore(Element e) {
    List<Node> res = []
    for (Node p = e.previousSibling; p != null; p = p.previousSibling) {
      if (p.nodeType == Node.COMMENT_NODE) {
        res.add(0, p)
      } else if (!isWs(p))
        break
    }
    return res
  }

  Node commentGroupStart(Element e) {
    List<Node> c = commentsBefore(e)
    return c.isEmpty() ? e : c[0]
  }

  String childIndent(Element t) {
    List<Element> els = elements(t)
    return els.isEmpty() ? indentOf(t) + unit : indentOf(els[0])
  }

  String indentOf(Element e) {
    Node p = e.previousSibling
    if (p != null && isWs(p)) {
      String d = p.nodeValue
      int i = d.lastIndexOf('\n')
      if (i >= 0)
        return d.substring(i + 1)
    }
    int depth = 0
    for (Node a = e.parentNode; a instanceof Element; a = a.parentNode) {
      depth++
    }
    return unit * depth
  }

  static String detectUnit(Element root) {
    Element f = elements(root).find { true }
    Node p = f?.previousSibling
    if (p != null && isWs(p)) {
      String d = p.nodeValue
      String ind = d.substring(d.lastIndexOf('\n') + 1)
      if (!ind.isEmpty())
        return ind
    }
    return '    '
  }

  static int rank(String name) {
    int i = ORDER.indexOf(name)
    return i < 0 ? 999 : i
  }

  static boolean isWs(Node n) {
    return n.nodeType == Node.TEXT_NODE && n.nodeValue.trim().isEmpty()
  }

  static List<Node> children(Node n) {
    List<Node> r = []
    NodeList nl = n.childNodes
    for (int i = 0; i < nl.length; i++) {
      r << nl.item(i)
    }
    return r
  }

  static List<Element> elements(Node n) {
    children(n).findAll { it instanceof Element }.collect { (Element) it }
  }

  static Element first(Element e, String name) {
    return e == null ? null : elements(e).find { it.nodeName == name }
  }

  static String text(Element e, String name) {
    Element c = first(e, name)
    return c == null ? '' : c.textContent.trim()
  }
}

/**
 * Inlines the private properties of a POM, removing their definitions.
 */
class PrivateProperties {
  static final int PATH_ANCESTOR_LEVEL__MIN = 2

  static final String PRIVATE_PROPERTY_PREFIX = 'private.'

  /** Matches `${private.*}` and `@{private.*}`; group 1 is the property name. */
  static final Pattern PATTERN__PRIVATE_REFERENCE =
      ~/[$@]\{(${Pattern.quote(PRIVATE_PROPERTY_PREFIX)}[^{}]*)\}/

  /** Matches any interpolation; group 1 is the expression. */
  static final Pattern PATTERN__REFERENCE =
      ~/[$@]\{([^{}]*)\}/

  /** Resolves a Maven expression (without delimiters); returns null if unknown. */
  Closure evaluate
  def log
  PomMerger merger
  /** Command-line properties. */
  Map userProperties

  private final Set<String> unresolved = new LinkedHashSet<>()

  void inline(Document doc) {
    Element project = doc.documentElement
    List<Element> profiles = PomMerger.elements(PomMerger.first(project, 'profiles') ?: project)
        .findAll { it.nodeName == 'profile' }
    Map<String, String> global = definitions(project, PRIVATE_PROPERTY_PREFIX)

    Map<String, String> allGlobal = definitions(project, '')
    checkPaths(global, allGlobal)
    logFlattening(global, global, '')

    // 1. Replace references to private properties with their resolved values!
    Map<Element, Map<String, String>> scopes = new IdentityHashMap<>()
    profiles.each { Element profile ->
      /*
        NOTE: Each profile sees its own definitions over the global ones.
       */
      String id = PomMerger.text(profile, 'id')
      Map<String, String> own = definitions(profile, PRIVATE_PROPERTY_PREFIX)
      own.each { String name, String value ->
        if (global.containsKey(name) && global[name] != value)
          throw new IllegalStateException("Profile '${id}' overrides `${name}`: properties " +
              "varying by profile MUST NOT be prefixed with `${PRIVATE_PROPERTY_PREFIX}`")
      }
      checkPaths(own, allGlobal + definitions(profile, ''))
      scopes.put(profile, global + own)
      logFlattening(own, global + own, " (profile '${id}')")
    }
    replace(project, global, scopes)

    // 2. Remove private property definitions!
    ([project] + profiles).each { removeDefinitions(it) }

    if (unresolved) {
      log.warn("ORPHANED private properties (referenced without an applicable definition): " +
          "${unresolved.join(', ')} -- left as-is")
    }
  }

  /**
   * Rejects definitions which resolve to filesystem paths (see isExistingPath).
   */
  private void checkPaths(Map<String, String> definitions, Map<String, String> scope) {
    definitions.each { String name, String value ->
      String resolvedValue = value.replaceAll(PATTERN__REFERENCE) { String match, String expression ->
        resolve(expression, scope, [] as Set) ?: match
      }
      if (isExistingPath(resolvedValue))
        throw new IllegalStateException("`${name}` property value (${resolvedValue}) is rooted " +
            "in an existing path -- such value is NOT allowed to be flattened")
    }
  }

  /**
   * Replaces the private references in the text, recursively (as values may reference other
   * private properties).
   */
  private String expand(String text, Map<String, String> scope, List<String> path) {
    return text.replaceAll(PATTERN__PRIVATE_REFERENCE) { String match, String name ->
      if (path.contains(name))
        throw new IllegalStateException(
            "Cyclic property reference: ${(path + name).join(' -> ')}")

      String value = match
      if (scope.containsKey(name)) {
        value = expand(scope[name], scope, path + name)
      } else {
        unresolved << name
      }
      return value
    }
  }

  private void logFlattening(Map<String, String> definitions, Map<String, String> scope,
                             String context) {
    definitions.each { String name, String value ->
      log.info("* `${name}`${context} flattened as \"${expand(value, scope, [name])}\"")
    }
  }

  private void removeDefinitions(Element owner) {
    Element properties = PomMerger.first(owner, 'properties')
    if (properties == null)
      return

    List<Element> doomed = PomMerger.elements(properties)
        .findAll { it.nodeName.startsWith(PRIVATE_PROPERTY_PREFIX) }
    if (!doomed)
      return

    doomed.each { merger.removeWithComments(it) }
    // Drop the element if nothing but whitespace is left.
    if (PomMerger.children(properties).every { PomMerger.isWs(it) }) {
      merger.removeWithComments(properties)
    }
  }

  private void replace(Node node, Map<String, String> scope,
                       Map<Element, Map<String, String>> scopes) {
    if (node instanceof Element) {
      scope = scopes.get(node) ?: scope
      for (int i = 0; i < node.attributes.length; i++) {
        Node attribute = node.attributes.item(i)
        attribute.nodeValue = expand(attribute.nodeValue, scope, [])
      }
      PomMerger.children(node).each { replace(it, scope, scopes) }
    } else if (node.nodeType == Node.TEXT_NODE || node.nodeType == Node.CDATA_SECTION_NODE) {
      node.nodeValue = expand(node.nodeValue, scope, [])
    }
  }

  /**
   * Resolves an expression, giving precedence to the command line, then to the merged POM, then to
   * Maven; returns null if unknown.
   */
  private String resolve(String name, Map<String, String> scope, Set<String> visited) {
    String value = userProperties.get(name)
    if (value == null) {
      value = scope.containsKey(name) ? scope[name] : evaluate(name)?.toString()
    }
    if (value == null || !visited.add(name))
      return null

    String result = value.replaceAll(PATTERN__REFERENCE) { String match, String nested ->
      resolve(nested, scope, visited) ?: match
    }
    visited.remove(name)
    return result
  }

  private static Map<String, String> definitions(Element owner, String prefix) {
    Element properties = PomMerger.first(owner, 'properties')
    if (properties == null)
      return [:]

    return PomMerger.elements(properties)
        .findAll { it.nodeName.startsWith(prefix) }
        .collectEntries { [(it.nodeName): it.textContent.trim()] }
  }

  /**
   * Gets whether the value represents an absolute path which either exists or has an existing
   * ancestor.
   * <p>Ancestor evaluation ensures that paths yet to be created, such as build output, are detected
   * too. However, in order to minimize the chance of colliding with values which are not paths, yet
   * whose syntax accidentally matches actual paths (for example, "/opt/reg/val"), ancestors are
   * evaluated only as long as they have at least 2 segments.</p>
   */
  private static boolean isExistingPath(String value) {
    String text = value?.trim()
    if (!text)
      return false

    Path path
    try {
      path = text.startsWith('file:') ? Paths.get(URI.create(text)) : Paths.get(text)
    } catch (IllegalArgumentException ex) {
      return false
    }
    if (!path.absolute)
      return false

    for (Path p = path; p != null && p.nameCount >= PATH_ANCESTOR_LEVEL__MIN; p = p.parent) {
      if (p.toFile().exists())
        return true
    }
    return false
  }
}

// -------------------------------------------------------------------------------------------------
// POM loading / parent resolution
// -------------------------------------------------------------------------------------------------

Document parsePom(File f) {
  DocumentBuilderFactory dbf
  try {
    dbf = Xmls.documentFactory()
  } catch (SecurityFeatureException ex) {
    throw new IllegalStateException("XML parser hardening failed", ex)
  }
  dbf.setNamespaceAware(false) // Keeps `xmlns` & co as plain attributes, serialized verbatim
  return dbf.newDocumentBuilder().parse(f)
}

/**
 * Local parent lookup through <relativePath> (default ../pom.xml); null if absent or not matching.
 */
File findLocalParent(File childFile, Element parentEl) {
  Element rpEl = PomMerger.first(parentEl, 'relativePath')
  String rp = rpEl == null ? '../pom.xml' : rpEl.textContent.trim()
  if (rp.isEmpty())
    return null // NOTE: `<relativePath/>` means do not look on the file system

  File c = new File(childFile.absoluteFile.parentFile, rp)
  if (c.isDirectory()) c = new File(c, 'pom.xml')
  if (!c.isFile())
    return null

  Element r = parsePom(c).documentElement
  Element rParent = PomMerger.first(r, 'parent')
  String g = PomMerger.text(r, 'groupId') ?: PomMerger.text(rParent, 'groupId')
  String v = PomMerger.text(r, 'version') ?: PomMerger.text(rParent, 'version')
  String wantG = PomMerger.text(parentEl, 'groupId')
  String wantA = PomMerger.text(parentEl, 'artifactId')
  String wantV = PomMerger.text(parentEl, 'version')
  boolean ok = g == wantG && PomMerger.text(r, 'artifactId') == wantA &&
      (wantV.contains('${') || v.contains('${') || v == wantV)
  return ok ? c.canonicalFile : null
}

File resolveRemoteParent(def session, def project, String g, String a, String v) {
  RepositorySystem repoSystem = session.container.lookup(RepositorySystem)
  def request = new ArtifactRequest(new DefaultArtifact(g, a, 'pom', v),
      project.remoteProjectRepositories, 'flatten-parent')
  return repoSystem.resolveArtifact(session.repositorySession, request).artifact.file
}
