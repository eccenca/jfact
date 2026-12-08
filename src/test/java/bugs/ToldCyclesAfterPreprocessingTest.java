package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Cycles of told subsumers are made synonyms before the singleton hierarchy is transformed and
 * the axioms are absorbed, but both can close new cycles: making concepts and individuals
 * synonyms of an individual, and the auxiliary concepts of absorption. The depth of the told
 * subsumers then followed the cycle until the stack overflowed.
 */
class ToldCyclesAfterPreprocessingTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // i4 [= C4 [= C6 [= C3 = {i4}, with i2 the same as i4
        "SubObjectPropertyOf(:s :p) EquivalentObjectProperties(:s :r) ObjectPropertyRange(:p :C3) SymmetricObjectProperty(:r) SubClassOf(:C4 :C6) SubClassOf(:C3 ObjectOneOf(:i4)) EquivalentClasses(:C6 ObjectIntersectionOf(ObjectMinCardinality(1 :q) ObjectIntersectionOf(ObjectSomeValuesFrom(:r :C1) ObjectIntersectionOf(:C0 :C1)))) ClassAssertion(:C4 :i2) ObjectPropertyAssertion(:s :i2 :i7)|true",
        // C2 [= aux [= C7 [= C2 after absorption, and C4 = not C4 makes it inconsistent
        "EquivalentClasses(:C2 ObjectSomeValuesFrom(:t :C4)) SubClassOf(:C2 :C7) EquivalentClasses(:C4 ObjectComplementOf(:C4)) SubClassOf(:C7 :C2)|false" })
    void shouldRemoveToldCyclesMadeByPreprocessing(String axioms, boolean consistent)
        throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>", axioms, ")")));
        assertEquals(consistent, new JFactFactory().createReasoner(o).isConsistent(), axioms);
    }
}
