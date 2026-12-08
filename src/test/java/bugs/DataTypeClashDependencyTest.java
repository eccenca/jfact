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
 * A clash between a datatype and the negation of its supertype depends on both. The choose-rule
 * of an at-most restriction on a data property first tries the negated filler on the value; that
 * clash must depend on the choice, so that the reasoner tries the filler next. Which of the two
 * types came first depended on hash codes, and in one order the clash had none of their
 * dep-sets: e.g. "false" with at most one value was inconsistent, "true" was not (ORE 2015
 * ore_ont_11016, ore_ont_6934, ore_ont_12653).
 */
class DataTypeClashDependencyTest {

    private static boolean consistent(String axioms) throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n"
            + "Prefix(xsd:=<http://www.w3.org/2001/XMLSchema#>)\n" + "Ontology(\n"
            + "Declaration(NamedIndividual(:a)) Declaration(DataProperty(:dp)) Declaration(Class(:A)) Declaration(Class(:B))\n"
            + axioms + "\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        return new JFactFactory().createReasoner(o).isConsistent();
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
        "true|ClassAssertion(DataMaxCardinality(1 :dp) :a) DataPropertyAssertion(:dp :a \"false\")",
        "true|ClassAssertion(DataMaxCardinality(1 :dp) :a) DataPropertyAssertion(:dp :a \"true\")",
        "true|ClassAssertion(DataMaxCardinality(1 :dp) :a) DataPropertyAssertion(:dp :a \"1\"^^xsd:integer)",
        "true|ClassAssertion(DataMaxCardinality(1 :dp xsd:string) :a) DataPropertyAssertion(:dp :a \"a\")",
        "true|ClassAssertion(DataMaxCardinality(1 :dp xsd:integer) :a) DataPropertyAssertion(:dp :a \"false\")",
        // ore_ont_11016: the restriction is inherited
        "true|SubClassOf(:B :A) SubClassOf(:A DataMaxCardinality(1 :dp)) ClassAssertion(:B :a) DataPropertyAssertion(:dp :a \"false\")",
        // ore_ont_12653: A was unsatisfiable
        "true|SubClassOf(:A DataExactCardinality(1 :dp xsd:integer)) SubClassOf(:A DataHasValue(:dp \"3\"^^xsd:integer)) ClassAssertion(:A :a)",
        "true|SubClassOf(:A DataMaxCardinality(1 :dp xsd:string)) SubClassOf(:A DataHasValue(:dp \"3\")) ClassAssertion(:A :a)",
        "false|ClassAssertion(DataMaxCardinality(1 :dp) :a) DataPropertyAssertion(:dp :a \"false\") DataPropertyAssertion(:dp :a \"true\")",
        "false|ClassAssertion(DataMaxCardinality(1 :dp xsd:string) :a) DataPropertyAssertion(:dp :a \"a\") DataPropertyAssertion(:dp :a \"b\")",
        "false|ClassAssertion(DataMaxCardinality(0 :dp xsd:integer) :a) DataPropertyAssertion(:dp :a \"1\"^^xsd:integer)"})
    void shouldBacktrackDatatypeClashes(boolean expected, String axioms)
        throws OWLOntologyCreationException {
        assertEquals(expected, consistent(axioms));
    }
}
