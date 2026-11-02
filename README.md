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

- The search can take very long with general concept inclusions that can't be absorbed, together
  with merges into the nodes of individuals. On one of 3,000 random test ontologies, classification
  takes 3.5 seconds in one order of the axioms and doesn't finish in 5 minutes in two others, where
  HermiT takes 0.2 seconds. Reduced to 17 axioms: `C0 = q only C2` with `C0 SubClassOf C3` makes
  every node either have a q-successor that isn't C2 or be C3; `C3 = p only {i4, i11, i8}` merges
  the p-successors of every C3 node into one of three individuals; and `i7` has at most two
  q-neighbours. The clashes depend on 20 to 25 of about 60 choices, as the dependencies add up
  along the chains of merges, so backjumping skips few of them.

## License

JFact is licensed under the [GNU Lesser General Public License 2.1](http://www.gnu.org/licenses/lgpl-2.1.html), and so are the changes in this fork.
