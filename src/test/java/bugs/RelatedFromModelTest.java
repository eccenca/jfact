package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectPropertyExpression;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The property values of an individual were the instances of the query concept
 * {@code \exists R^-.{i}}, which classifying the query tested for every individual: asking for
 * all property values of n individuals took time quadratic in n (800 pizzas linked to their
 * toppings: 53 s). They are now read off the model of the nominal cloud, where the node of every
 * value is a neighbour, or for a role that isn't simple at the end of a path, of the individual's
 * node; only the candidates that depend on a choice of the cloud are tested.
 */
class RelatedFromModelTest {

    private static final String NS = "urn:test#";

    private static Map<String, String> values(String... axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>", String.join("\n", axioms), ")")));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        OWLReasoner r = new JFactFactory().createReasoner(o);
        Map<String, String> result = new TreeMap<>();
        for (OWLNamedIndividual i : o.getIndividualsInSignature()) {
            o.objectPropertiesInSignature().forEach(p -> {
                for (OWLObjectPropertyExpression pe : new OWLObjectPropertyExpression[] { p, df.getOWLObjectInverseOf(p) }) {
                    String v = r.getObjectPropertyValues(i, pe).entities()
                        .map(x -> x.getIRI().getShortForm()).sorted().collect(Collectors.joining(" "));
                    if (!v.isEmpty()) {
                        result.put(i.getIRI().getShortForm() + " " + (pe.isAnonymous() ? "inv-" : "")
                            + pe.getNamedProperty().getIRI().getShortForm(), v);
                    }
                }
            });
        }
        r.dispose();
        return result;
    }

    @Test
    void shouldFindValuesThroughInversesSubPropertiesAndMerges() throws OWLOntologyCreationException {
        Map<String, String> v = values(
            // individuals in a class expression, so that the reasoner builds the nominal cloud
            "EquivalentClasses(:FromItaly ObjectHasValue(:from :italy))",
            "SubObjectPropertyOf(:has :contains)", "InverseObjectProperties(:has :isIn)",
            "FunctionalObjectProperty(:base)",
            "ObjectPropertyAssertion(:has :p1 :t1)", "ObjectPropertyAssertion(:isIn :t2 :p1)",
            "ObjectPropertyAssertion(:from :p1 :italy)",
            // b1 and b2 are the same, stated and inferred
            "SameIndividual(:t1 :t3)", "ObjectPropertyAssertion(:base :p1 :b1)",
            "ObjectPropertyAssertion(:base :p1 :b2)");
        assertEquals("b1 b2", v.get("p1 base"));
        assertEquals("t1 t2 t3", v.get("p1 has"));
        assertEquals("t1 t2 t3", v.get("p1 contains"));
        assertEquals("p1", v.get("t1 isIn"));
        assertEquals("p1", v.get("t3 inv-has"));
        assertEquals("p1", v.get("t2 inv-contains"));
        assertEquals("p1", v.get("b2 inv-base"));
        assertEquals("p1", v.get("italy inv-from"));
    }

    @Test
    void shouldTestValuesThatDependOnAChoice() throws OWLOntologyCreationException {
        // a has b or c as a value, and not c: in a model where the choice was c, the value b is
        // missing, in the other one b depends on the choice; b holds in every model
        Map<String, String> v = values(
            "ClassAssertion(ObjectUnionOf(ObjectHasValue(:p :b) ObjectHasValue(:p :c)) :a)",
            "NegativeObjectPropertyAssertion(:p :a :c)",
            // d has e or f as a value: neither holds in every model
            "ClassAssertion(ObjectUnionOf(ObjectHasValue(:p :e) ObjectHasValue(:p :f)) :d)");
        assertEquals("b", v.get("a p"));
        assertEquals(null, v.get("d p"));
        assertEquals("a", v.get("b inv-p"));
    }

    @Test
    void shouldFindValuesAlongPathsOfATransitiveProperty() throws OWLOntologyCreationException {
        Map<String, String> v = values(
            "EquivalentClasses(:FromItaly ObjectHasValue(:from :italy))",
            "TransitiveObjectProperty(:partOf)", "SubObjectPropertyOf(:directlyIn :partOf)",
            "ObjectPropertyAssertion(:directlyIn :a :b)", "ObjectPropertyAssertion(:partOf :b :c)",
            // through an anonymous individual: d is part of something that is part of e
            "ClassAssertion(ObjectSomeValuesFrom(:partOf ObjectHasValue(:partOf :e)) :d)",
            "ObjectPropertyAssertion(:from :a :italy)");
        assertEquals("b c", v.get("a partOf"));
        assertEquals("e", v.get("d partOf"));
        assertEquals("a b", v.get("c inv-partOf"));
        assertEquals("d", v.get("e inv-partOf"));
        assertEquals("b", v.get("a directlyIn"));
    }
}
