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

- The search can take very long on some ontologies with nominals and general concept inclusions
  that can't be absorbed (e.g. a class defined both as `p some C` and as `p only D`): with 11
  axioms from a random test ontology, one satisfiability test backtracks about 229,000 times on a
  completion graph of 37 nodes and takes 12 seconds, where HermiT needs milliseconds. The
  dependency sets of the clashes contain up to 25 branching points, so backjumping hardly helps;
  this probably comes from the dependencies of merges of nominal nodes. JFact 5.0.3 has the same
  problem. The options `useDynamicBackjumping` and `improveSaveRestoreDepset` make it fast, but
  give wrong results on most random test ontologies, so they are off.
  Merges of nominal nodes in at-most restrictions have the same effect: their clashes depend on
  nearly every choice, so JFact tries every combination of merges. One random test ontology (33
  axioms) and a variant of it with 19 axioms don't finish in 30 minutes; HermiT finds them
  inconsistent within 20 seconds. Before pruned nodes stopped counting as successors (unreleased),
  JFact found the variant consistent within seconds, and ran out of memory on the other one.
- The asymmetry of a property can be missed when individuals referred to in class expressions
  (nominals) are involved: with `p` irreflexive, `p` a sub-property of `r` and the domain of `r`
  `{i}`, `p` is asymmetric, but JFact doesn't find it. In the test, both nodes get `{i}`, and the
  rule for it merges the first node into its own successor, which prunes the node it merges into,
  so the loop of `p` that makes the clash is lost. Stated as facts, `p(a, b)` and `p(b, a)` are
  found inconsistent.
- On one small random test ontology, JFact entails `r(i, i)` and that `i` is an instance of
  `r some {i}`, but not that `i` is an instance of `inverse(r) some {i}`, which means the same.
- On one random test ontology, JFact fails with a `StackOverflowError`, where HermiT gives a result.

## License

JFact is licensed under the [GNU Lesser General Public License 2.1](http://www.gnu.org/licenses/lgpl-2.1.html), and so are the changes in this fork.
