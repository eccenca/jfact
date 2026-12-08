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
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The functionality of a data role was tested with a fresh literal, a string, as one of two values:
 * every data role with a range that excludes strings, e.g. xsd:integer, was found functional (wine's
 * yearValue, with the range xsd:positiveInteger). It is now tested with at least two values.
 */
class FunctionalDataRoleTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = { "DataPropertyRange(:p xsd:integer)|false",
        "DataPropertyRange(:p xsd:positiveInteger)|false", "DataPropertyRange(:p xsd:string)|false",
        "Declaration(DataProperty(:p))|false", "FunctionalDataProperty(:p)|true",
        "DataPropertyRange(:p xsd:integer) FunctionalDataProperty(:p)|true",
        "SubDataPropertyOf(:p :f) FunctionalDataProperty(:f)|true" })
    void shouldFindOnlyFunctionalDataRolesFunctional(String axioms, boolean functional)
        throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Prefix(xsd:=<http://www.w3.org/2001/XMLSchema#>)",
                "Ontology(<urn:test>", "Declaration(DataProperty(:f))", axioms, ")")));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertEquals(functional, new JFactFactory().createReasoner(o).isEntailed(
            df.getOWLFunctionalDataPropertyAxiom(df.getOWLDataProperty(IRI.create("urn:test#p")))), axioms);
    }
}
