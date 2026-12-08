package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Realisation found the same individuals only among an individual and the one it was merged into
 * in the ABox model, which the taxonomy search doesn't test: the model merged i4, i6 and i7 into
 * i1 because of a choice, so i6 = i1 and i7 = i1 were tested and don't hold, but i6 = i7, which
 * holds in both cases of C14 (each makes i4 a C13, so i4 is i1 and has at most one r-value), was
 * never tested.
 */
class SameIndividualsMergedTest {

    @Test
    void shouldFindTheSameIndividualsMergedIntoTheSameNode() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "TransitiveObjectProperty(:s)",
                "EquivalentClasses(:C13 ObjectOneOf(:i1))",
                "SubClassOf(:C13 ObjectMaxCardinality(1 :r))",
                "EquivalentClasses(:C14 ObjectUnionOf(ObjectAllValuesFrom(:p :C13) ObjectAllValuesFrom(:s :C13)))",
                "SubClassOf(:C14 ObjectSomeValuesFrom(:s :C3))",
                "ClassAssertion(:C13 :i0)",
                "ObjectPropertyAssertion(:s :i0 :i7)",
                "ObjectPropertyAssertion(:s :i1 :i4)",
                "ClassAssertion(:C14 :i3)",
                "ObjectPropertyAssertion(:p :i3 :i4)",
                "ObjectPropertyAssertion(:r :i4 :i6)",
                "ObjectPropertyAssertion(:r :i4 :i7)", ")")));
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLNamedIndividual i6 = df.getOWLNamedIndividual(IRI.create("urn:test#i6"));
        OWLNamedIndividual i7 = df.getOWLNamedIndividual(IRI.create("urn:test#i7"));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        Set<String> same = r.getSameIndividuals(i6).entities().map(i -> i.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("i6", "i7"), same);
        assertTrue(r.isEntailed(df.getOWLSameIndividualAxiom(i6, i7)));
    }

    @Test
    void shouldNotTakeTheInstancesOfAnEnumerationForTheSame() throws OWLOntologyCreationException {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLOntology o = OWLManager.createOWLOntologyManager().createOntology(IRI.create("urn:test"));
        OWLClass color = df.getOWLClass(IRI.create("urn:test#Color"));
        o.add(df.getOWLEquivalentClassesAxiom(color,
            df.getOWLObjectOneOf(df.getOWLNamedIndividual(IRI.create("urn:test#red")),
                df.getOWLNamedIndividual(IRI.create("urn:test#green")),
                df.getOWLNamedIndividual(IRI.create("urn:test#blue")))));
        for (int i = 0; i < 50; i++) {
            o.add(df.getOWLClassAssertionAxiom(color,
                df.getOWLNamedIndividual(IRI.create("urn:test#x" + i))));
        }
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        o.individualsInSignature().forEach(i -> assertEquals(Set.of(i.getIRI().getShortForm()),
            r.getSameIndividuals(i).entities().map(j -> j.getIRI().getShortForm())
                .collect(Collectors.toSet())));
    }
}
