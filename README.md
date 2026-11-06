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

- An incomplete classification with a transitive property in a property chain. In the property test
  ontology `p22_0802` (reference corpus, `properties/ontologies`), every individual has an `r`-`r` path:
  through `C4 SubClassOf r some (r some C4)` if it is a `C4`, through `C4 EquivalentTo r only C4` if it
  isn't. With `r o r SubPropertyOf t` and `ObjectPropertyDomain(t C2)`, every individual is a `C2`, and
  so `C2` and `C4` are equivalent to `owl:Thing`. HermiT finds this; JFact (since at least
  5.0.4-eccenca.12) and Openllet 2.6.5 keep them below `owl:Thing`.

On the random test ontologies (3,000 with nominals, in three orders of the axioms, and 2,000 with many
property axioms), JFact otherwise gives the same results as this fork of HermiT, and finishes on all of
them within 20 seconds, as HermiT does since 1.4.6.519-eccenca.13, apart from those whose property
axioms aren't regular, which each of them rejects by its own check.

## License

JFact is licensed under the [GNU Lesser General Public License 2.1](http://www.gnu.org/licenses/lgpl-2.1.html), and so are the changes in this fork.
