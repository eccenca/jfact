package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The datatypes derived from owl:real share one value space: "3"^^xsd:int, "3"^^xsd:integer and
 * "3.0"^^xsd:decimal are the same value. xsd:float has a value space of its own.
 */
class NumericValueEqualityTest {

    private static boolean consistent(String axioms) throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n"
            + "Prefix(xsd:=<http://www.w3.org/2001/XMLSchema#>)\n" + "Ontology(\n"
            + "Declaration(NamedIndividual(:a)) Declaration(DataProperty(:dp)) Declaration(Class(:A))\n"
            + axioms + "\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        return new JFactFactory().createReasoner(o).isConsistent();
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
        // OWL 2 test "Consistent Datatype restrictions with Different Types": a must have a dp
        // filler in {3, 4} and in {2, 3} (shorts and ints are integers); it is 3, which is in both
        "true|SubClassOf(:A DataAllValuesFrom(:dp DataOneOf(\"3\"^^xsd:integer \"4\"^^xsd:int))) SubClassOf(:A DataAllValuesFrom(:dp DataOneOf(\"2\"^^xsd:short \"3\"^^xsd:int))) ClassAssertion(:A :a) ClassAssertion(DataSomeValuesFrom(:dp DataOneOf(\"3\"^^xsd:integer)) :a)",
        "true|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"3\"^^xsd:int)) :a) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)",
        "true|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"3\"^^xsd:int \"5\"^^xsd:int)) :a) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)",
        "true|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"3\"^^xsd:int) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)",
        "true|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"3\"^^xsd:short) DataPropertyAssertion(:dp :a \"3\"^^xsd:decimal)",
        "true|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer) DataPropertyAssertion(:dp :a \"3.0\"^^xsd:decimal)",
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"3\"^^xsd:int) DataPropertyAssertion(:dp :a \"4\"^^xsd:integer)",
        "false|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"4\"^^xsd:int)) :a) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)",
        // xsd:float is not derived from owl:real
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"3\"^^xsd:float) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)",
        "false|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"3\"^^xsd:float)) :a) DataPropertyAssertion(:dp :a \"3\"^^xsd:integer)"})
    void shouldCompareNumbersByValue(boolean expected, String axioms)
        throws OWLOntologyCreationException {
        assertEquals(expected, consistent(axioms));
    }
}
