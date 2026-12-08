package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Tests start from the model of the nominal cloud with its choices. A test whose clash depends on
 * one of these choices is repeated without them, as before, and so are a few next tests; then the
 * cloud makes its choices again. The expected results are HermiT's.
 */
class NominalCloudChoicesTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
            "Prefix(:=<" + NS + ">)\nOntology(<urn:test>\n" + axioms + "\n)"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        return r;
    }

    private static Set<String> types(OWLReasoner r, String individual) {
        return r
            .getTypes(OWLManager.getOWLDataFactory()
                .getOWLNamedIndividual(IRI.create(NS + individual)), true)
            .entities().map(c -> c.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> superClasses(OWLReasoner r, String c) {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        return r.getSuperClasses(df.getOWLClass(IRI.create(NS + c)), true).entities()
            .map(x -> x.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void shouldRealiseIndividualsThatDependOnAChoice() throws OWLOntologyCreationException {
        // as in the pizza ontology: every pizza is either not Italian or has a thin and crispy
        // base, a choice in the model of every pizza
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "SubClassOf(:Pizza ObjectSomeValuesFrom(:hasBase :PizzaBase))",
            "SubClassOf(:ThinAndCrispyBase :PizzaBase)",
            "EquivalentClasses(:ThinAndCrispyPizza ObjectIntersectionOf(:Pizza "
                + "ObjectAllValuesFrom(:hasBase :ThinAndCrispyBase)))",
            "EquivalentClasses(:RealItalianPizza ObjectIntersectionOf(:Pizza "
                + "ObjectHasValue(:hasCountryOfOrigin :Italy)))",
            "SubClassOf(:RealItalianPizza ObjectAllValuesFrom(:hasBase :ThinAndCrispyBase))",
            "ObjectPropertyAssertion(:hasCountryOfOrigin :p0 :Italy)"));
        for (int i = 0; i < 10; i++) {
            axioms.append("\nClassAssertion(:Pizza :p").append(i).append(')');
        }
        OWLReasoner r = reasoner(axioms.toString());
        assertEquals(Set.of("RealItalianPizza"), types(r, "p0"));
        for (int i = 1; i < 10; i++) {
            assertEquals(Set.of("Pizza"), types(r, "p" + i));
        }
    }

    @Test
    void shouldRepeatATestThatClashesWithAChoice() throws OWLOntologyCreationException {
        // i3 is i4 (r is functional), C2 is empty, so i3 is a C3; C8 makes i0 i4 or i2, a choice
        OWLReasoner r = reasoner(String.join("\n", "SubClassOf(:C4 ObjectComplementOf(:C0))",
            "SubClassOf(:C4 :C9)", "SubClassOf(:C6 :C1)",
            "SubClassOf(:C9 ObjectComplementOf(:C3))", "SubClassOf(:C8 ObjectOneOf(:i4 :i2))",
            "SubClassOf(:C2 ObjectIntersectionOf(ObjectIntersectionOf(:C10 :C9) "
                + "ObjectIntersectionOf(:C3 :C9)))",
            "SubClassOf(:C7 :C6)", "DisjointClasses(:C10 :C2)", "DisjointClasses(:C11 :C0)",
            "FunctionalObjectProperty(:r)", "ClassAssertion(ObjectIntersectionOf(:C8 :C7) :i0)",
            "ObjectPropertyAssertion(:r :i0 :i3)", "ObjectPropertyAssertion(:q :i0 :i0)",
            "ClassAssertion(ObjectAllValuesFrom(:q :C0) :i1)",
            "ObjectPropertyAssertion(:q :i1 :i3)", "ClassAssertion(:C3 :i2)",
            "ObjectPropertyAssertion(:r :i2 :i4)", "ClassAssertion(ObjectUnionOf(:C2 :C3) :i3)",
            "ObjectPropertyAssertion(:p :i3 :i1)",
            "ClassAssertion(ObjectAllValuesFrom(:q :C10) :i4)",
            "ObjectPropertyAssertion(:r :i4 :i4)", "ObjectPropertyAssertion(:r :i4 :i3)"));
        assertEquals(Set.of("C0", "C3"), types(r, "i3"));
        assertEquals(Set.of("C0", "C3"), types(r, "i4"));
    }

    @Test
    void shouldKeepTheEntryOfTheFirstChoiceWhenMakingTheChoicesAgain()
        throws OWLOntologyCreationException {
        // making the choices again overwrote the barrier that keeps the entry of the cloud's first
        // choice, so later tests left out that disjunction and found models that aren't
        OWLReasoner r = reasoner(String.join("\n",
            "EquivalentClasses(:C9 ObjectOneOf(:i2 :i1))",
            "SubClassOf(:C10 :C1)",
            "EquivalentClasses(:C4 :C6)",
            "SubClassOf(:C7 ObjectSomeValuesFrom(:s ObjectComplementOf(:C3)))",
            "SubClassOf(:C2 ObjectOneOf(:i0 :i4 :i3))",
            "EquivalentClasses(:C4 :C5)",
            "SubClassOf(:C9 ObjectSomeValuesFrom(:p ObjectIntersectionOf(ObjectOneOf(:i1 :i4 "
                + ":i3) :C8)))",
            "DisjointClasses(:C10 :C6)",
            "SubClassOf(:C1 :C8)",
            "SubClassOf(:C7 :C3)",
            "SubClassOf(:C3 ObjectSomeValuesFrom(:s ObjectUnionOf(:C11 ObjectSomeValuesFrom(:p "
                + ":C9))))",
            "SubClassOf(:C3 ObjectComplementOf(:C6))",
            "EquivalentClasses(:C10 :C2)",
            "EquivalentClasses(:C6 ObjectUnionOf(ObjectComplementOf(:C9) :C0))",
            "SubClassOf(:C9 ObjectSomeValuesFrom(:r ObjectMaxCardinality(2 :s)))",
            "SubClassOf(:C0 ObjectHasValue(:r :i1))",
            "SubObjectPropertyOf(:p :r)",
            "FunctionalObjectProperty(:s)",
            "ObjectPropertyAssertion(:r :i1 :i3)",
            "ClassAssertion(ObjectHasValue(:q :i2) :i2)",
            "ClassAssertion(:C8 :i1)",
            "ObjectPropertyAssertion(:r :i3 :i3)",
            "ClassAssertion(ObjectAllValuesFrom(:s ObjectUnionOf(:C6 :C0)) :i4)",
            "ClassAssertion(ObjectIntersectionOf(ObjectAllValuesFrom(:r :C0) :C10) :i4)",
            "ObjectPropertyAssertion(:q :i2 :i0)",
            "ClassAssertion(:C10 :i1)",
            "ObjectPropertyAssertion(:s :i4 :i0)",
            "ClassAssertion(:C10 :i4)",
            "ObjectPropertyAssertion(:r :i0 :i3)"));
        assertEquals(Set.of("C4", "C5", "C6"), types(r, "i0"));
        assertEquals(Set.of("i1", "i4"), r
            .getSameIndividuals(OWLManager.getOWLDataFactory()
                .getOWLNamedIndividual(IRI.create(NS + "i1")))
            .entities().map(i -> i.getIRI().getShortForm()).collect(Collectors.toSet()));
    }

    @Test
    void shouldNotKeepChoicesThatMergeTheRoot() throws OWLOntologyCreationException {
        // the choices made again merged the root, which tests put their concepts on, into a
        // nominal; the concepts didn't depend on that merge, so a clash with them was taken for
        // unsatisfiability: Thing came out as a subclass of C8
        OWLReasoner r = reasoner(String.join("\n",
            "EquivalentClasses(:C8 ObjectUnionOf(ObjectSomeValuesFrom(:p ObjectOneOf(:i1 :i2)) "
                + "ObjectIntersectionOf(:C1 ObjectUnionOf(:C6 :C10))))",
            "DisjointClasses(:C1 :C11)",
            "EquivalentClasses(:C13 :C1)",
            "SubClassOf(:C6 :C2)",
            "EquivalentClasses(:C2 :C7)",
            "SubClassOf(:C12 ObjectComplementOf(:C5))",
            "EquivalentClasses(:C0 ObjectSomeValuesFrom(:p ObjectSomeValuesFrom(:q :C3)))",
            "EquivalentClasses(:C12 ObjectComplementOf(:C13))",
            "SubClassOf(:C0 ObjectComplementOf(:C12))",
            "EquivalentClasses(:C1 ObjectIntersectionOf(ObjectComplementOf(:C7) "
                + "ObjectComplementOf(:C2)))",
            "SubClassOf(:C1 ObjectUnionOf(ObjectIntersectionOf(ObjectIntersectionOf(:C11 :C1) "
                + "ObjectComplementOf(:C5)) ObjectOneOf(:i3)))",
            "InverseObjectProperties(:q :p)",
            "SubObjectPropertyOf(:p :q)",
            "ClassAssertion(ObjectUnionOf(:C4 ObjectUnionOf(:C3 :C4)) :i0)",
            "ObjectPropertyAssertion(:p :i1 :i3)",
            "ClassAssertion(ObjectIntersectionOf(ObjectAllValuesFrom(:p :C12) "
                + "ObjectUnionOf(:C3 :C2)) :i3)",
            "ClassAssertion(:C3 :i3)"));
        assertEquals(Set.of("Thing"), superClasses(r, "C10"));
        assertEquals(Set.of("C3", "C8"), superClasses(r, "C0"));
    }
}
