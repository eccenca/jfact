# Changelog

Changes of this fork of [JFact](https://github.com/owlcs/jfact), relative to its `version5` branch at a800202 (after the 5.0.3 release). Upstream JFact has no changelog; its changes are in the commit history.

The format is based on [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

## [5.0.4-eccenca.15] 2026-12-08

### Added

- `Taskfile.yaml` for the local build: `task build` builds the jars without running the tests, `task test` runs the test suite, and `task check` does both; `task version` and `task release-notes` print the version and the section of this changelog that belongs to it. `task` alone lists them. It needs [Task](https://taskfile.dev/), Java 25 (the Java version of the environment this reasoner runs in) and Maven 3.9 or later.
- A GitHub Actions pipeline that runs `task check` on every push to `develop` and on every pull request, and keeps the jars of the run for 90 days. A tag `jfact-<version>` publishes the artifacts to the GitHub package registry of this repository and creates a release whose notes are the section of this changelog of that version. The tests are not repeated when the build of the same commit is already green; when the commit and the tag are pushed together, the release waits for that build.

### Changed

- The artifacts are published to the GitHub package registry of this repository (`https://maven.pkg.github.com/eccenca/jfact`) instead of the Sonatype OSS repository, which has been shut down. Resolving them needs a token with the `read:packages` scope. The `nexus-staging-maven-plugin`, which deployed to that repository, is removed.

### Removed

- `.travis.yml`: Travis has not built this fork, and the pipeline above replaces it.

## [5.0.4-eccenca.14] 2026-12-01

### Fixed

- With a property chain such as `r o r [= t`, a universal restriction over the inverse of `t`, which JFact also adds for a domain of `t`, reaches back along `r`. Only `t` and its super-properties counted as used by the restriction, not the properties of the chain. A test that took its features from the general axioms alone then had `r` and the inverse of `t`, but no property used in both directions, so JFact used subset blocking: it blocked the first `r`-successor by its predecessor before the `r`-`r` path that gives the predecessor the domain was built. With `owl:Thing SubClassOf r some owl:Thing`, `r o r SubPropertyOf t` and `ObjectPropertyDomain(t D)`, JFact missed that every individual is a `D`. The properties of a chain now count as used too. In the property test ontology `p22_0802`, `C2` and `C4` are now equivalent to `owl:Thing`, as HermiT finds. On the three random corpora (11,000 ontologies), `p22_0802` is the only one whose results change. On the benchmarks, and on the 19 of the 46 ORE 2015 classification ontologies with property chains that JFact classifies within 5 minutes, the results and the times are the same. In 5.0.3 already.

## [5.0.4-eccenca.13] 2026-11-30

### Fixed

Found with the ORE 2015 classification track (315 ontologies), where JFact gave 5 hierarchies different from HermiT's, Konclude's and Openllet's; now all 5 are the same. On 3,000 random ontologies with nominals (in three orders of the axioms) and 2,000 with many property axioms, the results are still the same as HermiT's wherever both finish.

- A clash between a datatype and the negation of its supertype was reported with the dependencies of the wrong occurrences when the two types came in the other order, which depends on hash codes: the clash then depended on nothing, and the choose-rule of an at-most restriction on a data property, which first tries the negated filler on a value, didn't go on to the filler. An individual with at most one value and the value `"false"` was inconsistent (`"true"` was not), and a class with exactly one integer value and the value 3 was unsatisfiable. The clash now depends on the occurrences that cause it. In 5.0.3 already for strings; for numbers since 5.0.4-eccenca.2, which made literals of the datatypes derived from `owl:real` hash by value.
- A class and an individual with the same IRI (punning) were the same entry, so the individual got the DAG vertex of the class, and a defined class lost its told superclass when that superclass was also used as an individual: `A ≡ ∃r.B ⊔ ∃r.C`, `A ⊑ D` and an individual `D` put A directly under `owl:Thing`. In 5.0.3 already.
- A literal with a language tag, which OWLAPI types as `rdf:langString`, became an `rdfs:Literal` without its tag: `"M"@de` and `"M"@en` were the same value, and `"M"@de` was accepted as an `xsd:string`. It is now an `rdf:PlainLiteral` that keeps its tag (case insensitive), and is not in `xsd:string` or a datatype derived from it. Plain literals and strings were also compared with every `@` removed, so that `"Mde"` was equal to `"M"@de`. In 5.0.3 already.
- Building the DAG translated the definition of a class inside the definition that refers to it, and the statistics of the DAG and the search for cyclic definitions also followed chains of definitions by recursion: a long chain overflowed the stack (`StackOverflowError`), e.g. on ORE 2015 ore_ont_10621 (FMA, chains of more than 400 classes) with the default stack of 1 MB. Definitions nested more than 64 deep are now translated after the outermost one, and the other two walks keep their own stack. Below that depth the DAG is built in the same order as before, so the search, the results and the times are the same on the benchmarks and both random corpora. JFact no longer fails on ore_ont_10621, but doesn't finish it within 20 minutes either. The translation and the statistics in 5.0.3 already.

## [5.0.4-eccenca.12] 2026-11-02

### Fixed

- Merging a node into another one added the dependencies of the merge to every concept of the node merged into, although they held there without it (FaCT++ has the same code, with "TODO!! check whether this is really necessary"). When many nodes were merged into the node of an individual, every concept of it depended on every merge, so did every clash there, and backjumping went back over none of them: JFact tried every combination of merges. The concepts of the node merged into now keep their dependencies; a concept that the merged node brings in depends on the merge. On 3,000 random ontologies with nominals, three that didn't finish in 20 seconds now take 0.02 to 10 seconds, the ones that finished take 24 instead of 65 seconds in all, and one with 11 axioms (formerly 12 seconds for one satisfiability test, 229,000 backtracks) now takes less than a second. The results are the same as this fork of HermiT's on all of them where both finish, and on 2,000 random ontologies with many property axioms, where it also fixes a property characteristic missed before and three ontologies that failed or didn't finish. In 5.0.3 already.
- The model cache of a test whose root was merged into another node by a choice (e.g. into a nominal for `C = {i4, i5, i8}`) took the label of that node as deterministic, as the dependencies of the merge were kept for nominal nodes only: `C` was found equivalent to `{i8}`, and `i4` and `i5` weren't instances of `C`. This only showed up with the fix above, which no longer adds the dependencies of the merge to the label.
- When the at-most rule merged two neighbours and the merge failed, the rule went on with the next pair without remembering that the two can't be merged, and after a merge it was applied again to all pairs: the same merges were tried in every order, and the failed ones again in every branch. Now the nodes of a failed merge are made different, with the dependencies of the failure, as for different individuals. On 3,000 random ontologies with nominals, one that didn't finish in 20 seconds (p a sub-property of its inverse, so symmetric, and `q max 2`) takes 0.05 to 1.4 seconds, and another one 3.5 instead of 10 in one order of the axioms. A third one and two ontologies reduced from it, which didn't finish in 30 minutes, are found inconsistent in less than 2 seconds, as by HermiT. In 5.0.3 already.
- With a class equivalent both to an individual and to a complex class (`C = {i}` and `C = D`), whichever axiom came first became the definition of C, and the other one two GCIs. With `C = D` the definition, `C [= {i}` could only be absorbed into disjunctions, e.g. into the ranges of the roles in D, and a test as simple as whether C is a subclass of `{i}` searched through the choices for the individuals for minutes. Now `C = {i}` is always the definition. On 3,000 random ontologies with nominals, one that didn't finish in 5 minutes in two of three orders of the axioms takes 1.7 to 12.5 seconds, and the whole run 15 to 20% less time; in all three orders, all of them finish within 20 seconds, with the same results as HermiT. In 5.0.3 already.
- On 4 of 2,000 random ontologies with many property axioms, some queries failed (property characteristics, disjoint classes, property values), with an `IndexOutOfBoundsException`, a `NoSuchElementException`, a `StackOverflowError` or a `NullPointerException`; they now give the same answers as HermiT. Three causes:
  - The features of role domains and ranges counted only for the ontology, not for each test, although they apply to every edge: a test that reached an individual only through a domain ran in the reasoner without the nominal cloud, merged its root into the node of the individual in the other reasoner's graph, where the change outlived the test, and a later model cache read concepts of a removed query from it.
  - The clash of an irreflexive role restriction with a loop that a merge brings didn't depend on the restriction (as in FaCT++): with `C = q Self` and `C [= {i}`, not C was found unsatisfiable, Thing a subclass of C, and the class taxonomy got a cycle. In 5.0.3 already.
  - Since 5.0.4-eccenca.10, the test of disjoint roles (e.g. for asymmetry) made the node of an individual blockable when the root of the tests was merged into it, and the next test didn't finish.

## [5.0.4-eccenca.11] 2026-10-30

### Fixed

- Since 5.0.4-eccenca.10, merging or pruning a node checks the nodes it blocks again, and looked for them among all nodes of the graph, which took time quadratic in the number of nodes with many merges: with 20,000 pizzas linked to their toppings, classification took 124 seconds instead of 7.6. Only the nodes that were blocked since the graph was cleared are looked at now.

## [5.0.4-eccenca.10] 2026-10-30

This release made classification with many merges much slower (20,000 pizzas linked to their toppings: 124 seconds instead of 7.6); use 5.0.4-eccenca.11, which fixes it.

### Changed

- The values of a property R for an individual i were the instances of the query concept `∃R⁻.{i}`, and classifying the query tested every individual: asking for all property values took time quadratic in the number of individuals, 53 seconds for 800 pizzas linked to their toppings, and didn't finish in 30 minutes for 4,000. They are now read off the model of the individuals that tests start from, where the node of every value is a neighbour of the node of i (for a role with a transitive sub-role, at the end of a path); only the values that depend on a choice of the model are tested. With role chains, or a path through a node the model doesn't expand, the values are still found by the query. 800 pizzas: 0.3 seconds. In 12 of 2,000 random ontologies with many property axioms, values that were missed before are now found, the same as HermiT's.
- The classes disjoint with a named class C were the subclasses of the query concept `¬C`, whose classification searched through the individuals too: up to 38 seconds for one class on 4,000 pizzas. A class is now tested for being disjoint with C from the top of the taxonomy down, after merging the model caches of the two classes, which decides most pairs without a test: 1.5 seconds for all classes on 4,000 pizzas, 1.0 on a tree of 1,023 classes with 40,000 individuals.

### Fixed

On 2,000 random ontologies with many property axioms, JFact missed inconsistencies, characteristics of properties and property values that HermiT finds; now its property characteristics, property values and disjoint classes are the same as this fork of HermiT's in all of them where both finish.

- The loop that an existential self restriction (`ObjectHasSelf`), a reflexive role or a value restriction `∃R.{i}` on the node of i itself adds to a node wasn't checked against disjoint roles: a loop of a role disjoint with another loop's role, or of an asymmetric role, made no clash, so inconsistent ontologies were found consistent (17 of the 2,000).
- Of two disjoint roles R and S, a sub-role of R wasn't disjoint with a sub-role of S, so a sub-role of an asymmetric role was found neither asymmetric nor irreflexive.
- Every data role with a range that excludes strings (e.g. `xsd:integer`) was found functional, as functionality was tested with a fresh string value. A data role is now functional if and only if `≥ 2 R` is unsatisfiable. In 5.0.3 already.
- A transition of a role automaton kept the set of roles it applies to cached without the roles added to it later: with R ⊑ S where R has a transitive sub-role, `∀S.C` wasn't applied along R-edges, and inconsistencies and inferences were missed, e.g. the reflexivity of S for a reflexive R. In 5.0.3 already.
- A role made functional by absorbing `owl:Thing ⊑ ≤1 S` didn't pass its functionality to its sub-roles, so two successors of a sub-role weren't merged. In 5.0.3 already.
- Cycles of told subsumers closed by the singleton transformation or by absorption weren't removed, and 12 of 5,000 random ontologies failed with a `StackOverflowError` (5.0.3 failed on some of them with a `NullPointerException`).
- Deserializing a reasoner failed with a `NullPointerException`: an entry reached again through its entity was put into a hash set before its name, its hash code, was set. In 5.0.3 already.
- Merging a node prunes its blockable successors, but an edge to a pruned node from another node (e.g. a nominal node that got it when a successor of the pruned node was merged into it) stayed valid: the pruned node still satisfied an existential of that node, so inconsistent ontologies were found consistent, and the at-most rule merged the pruned node again. Such edges are now removed too, and the existentials of the node that lost the successor are applied again; the at-most rule also merges a node into its ancestor, not into a descendant, which pruned the node it merged into. An ontology reduced from a random one is now inconsistent, as with HermiT; a variant of it no longer gets a wrong answer in 3 seconds but doesn't finish in 30 minutes, as the clashes of merges of nominal nodes depend on nearly every choice and backjumping skips none. In 5.0.3 already.
- With anywhere blocking, a node can be blocked by a node that isn't one of its ancestors. When the blocker was merged into another node or pruned, the blocked node stayed blocked and its existentials were never expanded: an individual `i` was found an instance of `r some {i}` but not of `inverse(r) some {i}`, which means the same. The nodes blocked by a node are now checked again when it is merged or pruned. On 3,000 random ontologies, one that timed out now gives the same result as HermiT, and the whole run takes 10% less time. In 5.0.3 already.
- The query concept of the last query was reused for a query with the same expression after it had been removed from the DAG (e.g. when the taxonomy was created), and the answer was read from another DAG entry: after asking whether `r(i, c)` is entailed (no), `i` was an instance of `r value c` (yes). With assertions enabled, the second query failed with an `AssertionError`. In 5.0.3 already.
- The check against cycles of synonyms missed that the new synonym of a concept can be the concept itself or lead back to it: with three classes equivalent through equivalences and a told cycle (`C7 = C6`, `C6 = C4`, `C7 ⊑ C4`, `C4 ⊑ C7`), a concept became its own synonym, and resolving it failed with a `StackOverflowError`. Since 5.0.4-eccenca.4, which loads the axioms in a fixed order; 5.0.3 had the same check, but didn't reach this case in its order.
- Asymmetry is tested as the disjointness of a property and its inverse, on a root with an edge of each to a fresh node. With an individual only in the domain or range of a property that no class refers to (e.g. `p` irreflexive, `p ⊑ r` and the domain of `r` `{i}`, where `p` is asymmetric), the test ran without the nominal cloud, as the features of the ontology were gathered from the classes and the GCIs only; in the nominal cloud, merging a node of the test into the node of the individual pruned the other one, and the restrictions the root had from the cloud weren't applied along the new edges. The features now include the domains and ranges of all properties, the nodes of the test are nominal nodes with nominals, and the restrictions are applied along its edges. In 5.0.3 already.
- When an entry for a nominal node was put before older entries in the to-do list, the restorer saved for backtracking kept the list itself instead of a copy, so backtracking left the entry in the list and dropped an older one. The reasoner then went on with an entry of a branch it had left, whose clashes depended on branching levels that no longer existed, and restored the wrong saved states: on an ontology reduced from a random one (an at-most restriction on nominal nodes with inverse roles), the search grew until the memory ran out (5.0.3 failed there earlier with a `ConcurrentModificationException`). In 5.0.3 already.

## [5.0.4-eccenca.9] 2026-10-28

### Added

- The configuration option `axiomOrderSeed`, also read from the system property `jfact.axiomOrderSeed`, loads the axioms in another order given by the seed, the same in every run. Without it, the order stays the sorted one. It is for testing: JFact's results must not depend on the order, but they did (see below). Axioms added or removed later (`flush()`) are now given to the kernel in the same order as at the first load, not in the order of a set.

### Changed

- After a test whose clash depended on a choice of the model of the individuals, every later test started from that model without its choices and made them all again, as without the change in 5.0.4-eccenca.5: classifying the wine ontology took 6.5 seconds, now 1.7. As in this fork of HermiT, only the next 1, 2, 4… tests (up to 1,024 after such clashes in a row) now start without the choices; then the choices are made again and kept for the tests after. The model's choices are no longer kept if they merge the node that tests put their concepts on into an individual, as the concepts of a test would then not depend on that merge.

### Fixed

On 3,000 random ontologies with nominals, JFact gave a different answer from HermiT for 50, in 20 of them "consistent" for an inconsistent ontology; now for none, in the sorted, the reversed and two shuffled orders of the axioms. Almost all of these bugs are in upstream JFact too (no upstream issues yet).

- Definitions in a cycle (e.g. `A = r some B`, `B = s some A`) were unfolded as if they were not cyclic, which gave wrong subsumptions and unsatisfiable classes. A cycle through non-primitive definitions is now turned into a primitive definition and a GCI. Whether a concept is referenced by others missed references in universal and maximum restrictions and in data ranges.
- Classes were classified by their told subsumers alone ("completely defined") also when GCIs, or a reflexive role with range and domain, could add subsumers, so that subsumptions were missed.
- A merge that moved a loop of a node (an edge to itself) applied universal restrictions only along one of the two arcs, and a merge did not carry an edge's dependencies when it moved the edge, so that backjumping could skip a choice that a clash depended on.
- A fact derived through a functional (at most one) neighbour did not depend on the restriction that made it functional, with the same effect.
- A GCI whose left side is a union of nominals was absorbed in a way that lost some of its consequences; it is now split into one GCI per nominal.
- Generating restrictions (`some` and `min`) had different priorities, so that a node could keep generating successors for `some` and never reach the `min` of an ancestor, and the search did not end. They now have the same priority, and the blocking of SHIQ falls back to pairwise blocking when its optimised conditions don't block a node.
- A class defined as a complex concept and a nominal at the same time (e.g. `C = {i}` and `C = r some D`) was turned into a definition of the nominal by the complex concept, and a nominal could become its own told subsumer, which lost axioms or failed with a stack overflow.
- An individual merged into another one that is itself merged further (a chain of merges) was taken as the same as the first one only, and such a merge counted as deterministic even when it depended on a choice.
- The model cache of a node that was merged into an individual by a choice was taken as deterministic, so that later tests reused a model that no longer held.

## [5.0.4-eccenca.8] 2026-10-24

### Fixed

- Classifying an ontology with many individuals of one class took time quadratic in their number: 200,000 individuals of one class took 6 minutes, now 0.4 seconds. Realisation puts every individual into the taxonomy as a child of its types, and the check whether a class is a direct parent of the individual being classified went through all of the class's children, i.e. all individuals realised before. The vertices known to be above the individual, which are usually few, are now looked up among the children instead (no upstream issue yet).
- Realising individuals whose told types don't settle their place in the taxonomy (e.g. with data values, or links to other individuals and defined classes) took time quadratic in their number: 40,000 individuals with an age and a class defined by an age restriction took 65 seconds to classify, now 0.6; 20,000 pizzas linked to their toppings 41 seconds, now 8. The top-down search for the parents of each individual went through all children of every class it reached, including every individual realised so far, although an individual that is not a nominal of the TBox is never a parent of another entry. These children are now skipped (no upstream issue yet).
- The consistency check of an individual related to many others took time quadratic in their number: 40,000 related individuals took 15 seconds, now 0.7. Adding a role to an edge searched all edges of the node for an existing edge to the other node; it now searches the edges of whichever of the two nodes has fewer, through the reverse edges (no upstream issue yet).

## [5.0.4-eccenca.7] 2026-10-21

### Changed

- The dependencies are updated: OWLAPI 5.1.13 → 5.5.1, joda-time 2.9.7 → 2.15.0, RoaringBitmap 0.6.32 → 1.6.25 (which no longer needs its `shims` module), and for the tests JUnit Jupiter 5.7.1 → 6.1.3. The unused test dependency on Mockito (`mockito-all` 2.0.2-beta) is removed.

## [5.0.4-eccenca.6] 2026-10-21

### Fixed

- `getSubClasses` of a class equivalent to `owl:Nothing`, and of `owl:Nothing` itself, gave the bottom node, i.e. the class itself, instead of an empty set as `OWLReasoner` requires.
- The direct superclasses of `owl:Nothing` (and of unsatisfiable classes) could include a class that has subclasses, e.g. `C4` with `C4 = C8`, `C0 SubClassOf C4` and individuals of both, and an empty node.
- Loading failed with an `UnreachableSituationException` when a class is a subclass of a nominal and has another superclass expression, and an individual is an instance of it (e.g. `C9 SubClassOf {i15}`, `C9 SubClassOf (q some C1 or q some C11)`, `i21 : C9`).
- Realisation gave an individual that the TBox uses as a nominal (e.g. in `ObjectHasValue(s i1)`) only its told types when it has no related individuals, so it missed types that follow through the nominal (e.g. `i1 : C0`).
- `getSameIndividuals` and the entailment of `SameIndividual` missed individuals that are the same when the model of the ABox had merged them, together with others they aren't the same as, into a third individual (e.g. `i6` and `i7` merged into `i1` because of a choice, with `i6 = i7` entailed but not `i6 = i1`): an individual was only tested against the one it was merged into. All individuals in the same node are now candidates; each test either finds two of them the same or separates them by the nodes of its model, so that `n` instances of an enumeration such as `{red, green, blue}` still take about `n` tests.

## [5.0.4-eccenca.5] 2026-10-20

### Fixed

- Realising individuals (their types) took time quadratic in their number: 40,000 individuals that only have types took 4 minutes, now 9 seconds. `getTypes` classified the query `{i}` for every individual, with a satisfiability test over the completion graph, although realisation had already put the individual into the taxonomy; it now reads the types from there. Every query also rebuilt the DAG's set of concepts and searched the DAG linearly, the search for an individual's subsumees went through every individual realised before, and after every test the blocking status of every node of the completion graph was checked again.
- With individuals linked by properties and nominals in the TBox, every test started from the model of the individuals without its choices and made them all again, e.g. a disjunction at every pizza from the pizza ontology's `RealItalianPizza`: 800 pizzas took 10 seconds, now 2; 20,000 did not finish in 30 minutes, now 51 seconds. Tests now keep the choices; a test whose clash depends on one of them is repeated, and all later tests run, as before. Of the options of a disjunction, the ones that hold without adding anything are tried first, so the model commits to less.
- Queries about an individual or property that the ontology doesn't mention crashed (`individual not initialized`, `IndexOutOfBoundsException`, `Unable to register ... as a role`) or gave wrong answers: `getTypes` gave `owl:Nothing`, `{u}` was unsatisfiable, `getObjectPropertyValues` gave another individual's values. They are now declared before the query. With `FreshEntityPolicy.DISALLOW`, they are rejected with a `FreshEntitiesException`.
- Merging a node into its neighbour could throw a `ConcurrentModificationException` (applying universal restrictions to the loop that the merge creates); 6 of 380 random test ontologies with individuals failed this way.

## [5.0.4-eccenca.4] 2026-10-20

### Fixed

- The time to classify an ontology could differ by orders of magnitude between runs: wine took between 5 seconds and many minutes, food up to 95 seconds. The axioms were loaded in the order of OWLAPI's collections, which can differ between runs, and absorption and the tableau depend on that order. They are now loaded sorted, so the same ontology always takes the same time (no upstream issue yet).
- For ontologies like wine (more than 100 individuals, more references to them than individuals), satisfiability tests tried the alternatives of a disjunction largest first, as FaCT++ chooses for them. Tuned for FaCT++'s fixed order of axioms, with others this made the consistency check of wine take many minutes. Smallest first, as for other ontologies, classifies wine and food in about 5 seconds (no upstream issue yet).

## [5.0.4-eccenca.3] 2026-10-14

### Fixed

- Property values through inverse properties failed, e.g. for `p` with `InverseObjectProperties(p q)`, and so did those of the super-properties of `p`: an inverse role could become the representative of told role synonyms. This is a regression in the `version5` branch after JFact 5.0.3 (commit 348d6ce); 5.0.3 itself is not affected (no upstream issue yet).

## [5.0.4-eccenca.2] 2026-10-14

### Fixed

- Equal values of different numeric datatypes were taken for different values, e.g. `"3"^^xsd:int` and `"3"^^xsd:integer`, so a consistent ontology could be found inconsistent, e.g. with a functional data property. The datatypes derived from owl:real (`owl:rational`, `xsd:decimal`, `xsd:integer`, `xsd:int` etc.) share one value space; `xsd:float` and `xsd:double` keep their own (no upstream issue yet).

## [5.0.4-eccenca.1] 2026-10-14

### Fixed

- Two classes with the same definition were found to be one below the other instead of equivalent: every class got owl:Thing as a parent before classification, so the search for its subclasses could stop too early ([#16](https://github.com/owlcs/jfact/issues/16)).
- Subsumptions were missing from the class hierarchy, e.g. `giraffe SubClassOf vegetarian`, although `isEntailed` before classification found them: the cached model of a node only had the first concept of its label ([#26](https://github.com/owlcs/jfact/issues/26)).
- Wrong subsumptions with datatype restrictions: a negated restriction such as `not xsd:integer[>= 400]` was treated as `not xsd:integer`, so `C SubClassOf (p some xsd:integer)` implied `C SubClassOf (p some xsd:integer[>= 400])` ([#27](https://github.com/owlcs/jfact/issues/27)).
- After the class hierarchy was computed, `isEntailed(SubClassOf(C D))` for named classes returned true for any two different classes and false for `C SubClassOf C` (no upstream issue yet).
- With inverse roles and number restrictions (e.g. functional and inverse functional properties), satisfiability depended on the order of expansion, which varied between runs: unsatisfiable classes were found satisfiable in about half of the runs. A node could be blocked although its blocker lacked the successors that blocking condition B4 requires (no upstream issue yet).
- `owl:rational` literals in their lexical form `numerator/denominator` (e.g. `"5/8"^^owl:rational`) failed with a `NumberFormatException` ([#3](https://github.com/owlcs/jfact/issues/3)).
- Logging to a stream failed with a `StackOverflowError` at the first line end ([#13](https://github.com/owlcs/jfact/issues/13)).

### Changed

- The JUnit 5 tests run again: Surefire 2.19.1 found none of them, so no tests had run since the move to JUnit 5.
- Builds with current Maven versions: maven-javadoc-plugin 2.10.4 could not be loaded and failed the build.
