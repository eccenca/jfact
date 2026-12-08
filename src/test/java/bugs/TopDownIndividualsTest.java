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
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The top-down search of the taxonomy skips the children that are plain individuals (primitive and
 * not nominals of the TBox): they subsume nothing, but the children of a class include every
 * individual realised so far under it, so going through them for every new entry made realising n
 * individuals O(n^2). Individuals that are nominals of the TBox are still searched.
 */
class TopDownIndividualsTest {

    private static final String NS = "urn:test#";
    private static final OWLDataFactory DF = OWLManager.getOWLDataFactory();

    private static Set<String> names(Stream<? extends OWLEntity> entities) {
        return entities.map(e -> e.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> set(String... names) {
        return new TreeSet<>(Set.of(names));
    }

    private static OWLReasoner reasoner(CharSequence axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(
                "Prefix(:=<" + NS + ">)\nPrefix(xsd:=<http://www.w3.org/2001/XMLSchema#>)\n"
                    + "Ontology(<urn:test>\n" + axioms + "\n)"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        return r;
    }

    private static Set<String> types(OWLReasoner r, String individual, boolean direct) {
        return names(r.getTypes(DF.getOWLNamedIndividual(IRI.create(NS + individual)), direct)
            .entities());
    }

    @Test
    void shouldRealiseIndividualsThatAreInstancesOfADefinedClass() throws Exception {
        StringBuilder axioms = new StringBuilder(String.join("\n",
            "EquivalentClasses(:Adult ObjectIntersectionOf(:Person "
                + "DataSomeValuesFrom(:age DatatypeRestriction(xsd:integer xsd:minInclusive \"18\"^^xsd:integer))))",
            "EquivalentClasses(:Parent ObjectIntersectionOf(:Person ObjectSomeValuesFrom(:hasChild :Person)))"));
        for (int k = 0; k < 60; k++) {
            axioms.append("\nClassAssertion(:Person :p").append(k).append(')');
            axioms.append("\nDataPropertyAssertion(:age :p").append(k).append(" \"").append(k)
                .append("\"^^xsd:integer)");
            if (k > 0) {
                axioms.append("\nObjectPropertyAssertion(:hasChild :p").append(k - 1).append(" :p")
                    .append(k).append(')');
            }
        }
        OWLReasoner r = reasoner(axioms);
        assertEquals(set("Parent"), types(r, "p5", true));
        assertEquals(set("Adult", "Parent"), types(r, "p30", true));
        assertEquals(set("Adult"), types(r, "p59", true));
        assertEquals(set("Adult", "Parent", "Person", "Thing"), types(r, "p30", false));
        assertEquals(42, r.getInstances(DF.getOWLClass(IRI.create(NS + "Adult")), false)
            .entities().count());
        assertEquals(59, r.getInstances(DF.getOWLClass(IRI.create(NS + "Parent")), false)
            .entities().count());
    }

    @Test
    void shouldStillFindAClassEquivalentToANominalBelowOtherIndividuals() throws Exception {
        StringBuilder axioms = new StringBuilder(String.join("\n", "SubClassOf(:Mozzarella :Cheese)",
            "EquivalentClasses(:Solo ObjectOneOf(:solo))", "ClassAssertion(:Mozzarella :solo)",
            "SameIndividual(:x :solo)", "SameIndividual(:a :b)", "ClassAssertion(:Mozzarella :a)"));
        for (int k = 0; k < 30; k++) {
            axioms.append("\nClassAssertion(:Mozzarella :m").append(k).append(')');
        }
        axioms.append("\nClassAssertion(:Mozzarella :x)");
        OWLReasoner r = reasoner(axioms);
        assertEquals(set("Solo"), types(r, "x", true));
        assertEquals(set("Cheese", "Mozzarella", "Solo", "Thing"), types(r, "x", false));
        assertEquals(set("Mozzarella"), types(r, "b", true));
        assertEquals(set("a", "b"),
            names(r.getSameIndividuals(DF.getOWLNamedIndividual(IRI.create(NS + "a"))).entities()));
        assertEquals(set("Mozzarella"), names(r.getSuperClasses(
            DF.getOWLClass(IRI.create(NS + "Solo")), true).entities()));
        assertEquals(set("solo", "x"),
            names(r.getInstances(DF.getOWLClass(IRI.create(NS + "Solo")), false).entities()));
        assertEquals(34, r.getInstances(DF.getOWLClass(IRI.create(NS + "Cheese")), false)
            .entities().count());
    }
}
