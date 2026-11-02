# JFact, with fixes

This is a fork of [JFact](https://github.com/owlcs/jfact), the Java port of the FaCT++ OWL 2 DL reasoner, for OWLAPI 5. It fixes bugs that make JFact 5.0.3 give wrong or incomplete results, for use in eccenca-reasoner, the reasoner of the Corporate Memory plugin [cmem-plugin-reason](https://github.com/eccenca/cmem-plugin-reason). The fixes are listed in [CHANGELOG.md](CHANGELOG.md).

It is based on the `version5` branch of owlcs/jfact at a800202, which is JFact 5.0.3 plus five later commits. Each fix is meant to be proposed upstream; once all of them are merged and released, this fork is no longer needed.

## Branches

- `version5`: upstream, unchanged.
- `run-junit5-tests`: `version5` with the test setup fixed, so that the tests run. The fix branches start from here.
- `fix-*`: one branch per fix, with a single commit and a regression test, named after the upstream issue where there is one. These are the branches for pull requests, so they contain nothing specific to this fork.
- `develop`: `run-junit5-tests` with all fix branches merged, plus this README and the changelog. Releases of the fork are built from here.

## Versions

Releases of the fork are versioned as `<upstream version>-eccenca.<n>`, e.g. `5.0.4-eccenca.1`, so that they can't be mistaken for upstream releases.

## Building

```
mvn package
```

The test suite passes. To build without running the tests, use `mvn package -DskipTests`.

## Known issues

- On 3 of 2,000 random test ontologies with many property axioms, some queries fail with an
  exception, where HermiT answers them: the characteristics of the properties
  (`IndexOutOfBoundsException`, two ontologies), the disjoint classes and the property values
  (`NoSuchElementException`, one and two ontologies). Not investigated yet. (The other 121 of
  these ontologies that fail are rejected as not regular, as by HermiT.)

## License

JFact is licensed under the [GNU Lesser General Public License 2.1](http://www.gnu.org/licenses/lgpl-2.1.html), and so are the changes in this fork.
