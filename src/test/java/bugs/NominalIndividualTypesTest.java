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
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Realisation took an individual without related individuals as completely defined, so it only
 * got its told types, also if the TBox uses it as a nominal: every C11 has an s-successor that is
 * a C11 and a C8, so it has i1 as an s-value, which makes i1 a C0; and i20 makes C11 non-empty.
 */
class NominalIndividualTypesTest {

    @Test
    void shouldRealiseANominalOfTheTBox() throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>",
                "EquivalentClasses(:C11 ObjectUnionOf(ObjectUnionOf(:C1 :C6) ObjectMaxCardinality(1 :r)))",
                "EquivalentClasses(:C11 ObjectSomeValuesFrom(:s ObjectIntersectionOf(:C11 :C8)))",
                "SubClassOf(:C11 ObjectHasValue(:s :i1))",
                "EquivalentClasses(:C8 ObjectAllValuesFrom(:s :C0))",
                "ClassAssertion(ObjectSomeValuesFrom(:s :C1) :i20)", ")")));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY, InferenceType.CLASS_ASSERTIONS);
        Set<String> types = r
            .getTypes(OWLManager.getOWLDataFactory().getOWLNamedIndividual(IRI.create("urn:test#i1")), true)
            .entities().map(c -> c.getIRI().getShortForm()).collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("C0"), types);
    }
}
