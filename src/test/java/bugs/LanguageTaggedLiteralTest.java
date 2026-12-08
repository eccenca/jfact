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
 * A literal with a language tag is an rdf:PlainLiteral with that tag, and not an xsd:string.
 * OWLAPI types it as rdf:langString, which had no datatype in JFact: it became an rdfs:Literal
 * without its tag, so "M"@de and "M"@en were the same value, and "M"@de was a string (ORE 2015
 * ore_ont_8941).
 */
class LanguageTaggedLiteralTest {

    private static boolean consistent(String axioms) throws OWLOntologyCreationException {
        String ontology = "Prefix(:=<http://example.org/>)\n"
            + "Prefix(xsd:=<http://www.w3.org/2001/XMLSchema#>)\n"
            + "Prefix(rdf:=<http://www.w3.org/1999/02/22-rdf-syntax-ns#>)\n" + "Ontology(\n"
            + "Declaration(NamedIndividual(:a)) Declaration(DataProperty(:dp))\n" + axioms + "\n)";
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new ByteArrayInputStream(ontology.getBytes()));
        return new JFactFactory().createReasoner(o).isConsistent();
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
        "false|DataPropertyRange(:dp xsd:string) DataPropertyAssertion(:dp :a \"M\"@de)",
        "false|DataPropertyRange(:dp xsd:normalizedString) DataPropertyAssertion(:dp :a \"M\"@de)",
        "false|FunctionalDataProperty(:dp) ClassAssertion(DataSomeValuesFrom(:dp xsd:string) :a) DataPropertyAssertion(:dp :a \"M\"@de)",
        "true|DataPropertyRange(:dp xsd:string) DataPropertyAssertion(:dp :a \"M\")",
        "true|DataPropertyRange(:dp rdf:PlainLiteral) DataPropertyAssertion(:dp :a \"M\"@de)",
        "true|DataPropertyRange(:dp rdfs:Literal) DataPropertyAssertion(:dp :a \"M\"@de)",
        "true|DataPropertyRange(:dp DataComplementOf(xsd:string)) DataPropertyAssertion(:dp :a \"M\"@de)",
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"M\"@de) DataPropertyAssertion(:dp :a \"M\"@en)",
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"M\"@de) DataPropertyAssertion(:dp :a \"M\")",
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"Mde\") DataPropertyAssertion(:dp :a \"M\"@de)",
        "false|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"a@b\") DataPropertyAssertion(:dp :a \"a\"@b)",
        // language tags are case insensitive
        "true|FunctionalDataProperty(:dp) DataPropertyAssertion(:dp :a \"M\"@de) DataPropertyAssertion(:dp :a \"M\"@DE)",
        "true|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"M\"@de \"N\")) :a) DataPropertyAssertion(:dp :a \"M\"@de)",
        "false|ClassAssertion(DataAllValuesFrom(:dp DataOneOf(\"M\"@en \"N\")) :a) DataPropertyAssertion(:dp :a \"M\"@de)"})
    void shouldKeepLanguageTags(boolean expected, String axioms)
        throws OWLOntologyCreationException {
        assertEquals(expected, consistent(axioms));
    }
}
