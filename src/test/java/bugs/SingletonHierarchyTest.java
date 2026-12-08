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
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * With C9 SubClassOf {i15} and i21 : C9, preprocessing makes C9 and i21 synonyms of i15, and
 * i15's description then contains C9. Its singleton parent made i15 have one too, although the
 * synonym stands for i15 itself, so the next round found no chain to a singleton and failed with
 * an UnreachableSituationException.
 */
class SingletonHierarchyTest {

    @Test
    void shouldResolveASynonymOfItselfAmongTheToldSubsumers() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "SubClassOf(:C9 ObjectUnionOf(ObjectSomeValuesFrom(:q :C1) ObjectSomeValuesFrom(:q :C11)))",
                "SubClassOf(:C9 ObjectOneOf(:i15))", "ClassAssertion(:C9 :i21)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLNamedIndividual i21 = df.getOWLNamedIndividual(IRI.create("urn:test#i21"));
        Set<String> same = r.getSameIndividuals(i21).entities().map(i -> i.getIRI().getShortForm())
            .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("i15", "i21"), same);
        assertTrue(r.getTypes(i21, false).containsEntity(df.getOWLClass(IRI.create("urn:test#C9"))));
    }
}
