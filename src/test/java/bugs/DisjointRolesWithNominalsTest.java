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
 * Asymmetry is tested as the disjointness of a property and its inverse, on a node with an edge of
 * each to a fresh node. With an individual only in the domain or range of a property that no class
 * refers to, the features of the ontology had no nominals, and the test ran without the nominal
 * cloud, where the rule for {i} merged into a node of another graph; in the nominal cloud, merging
 * a node of the test into the node of the individual pruned the other one, and the restrictions the
 * root had from the cloud weren't applied along the new edges. Here p is asymmetric, as p(x, y) and
 * p(y, x) would make x and y the individual i2, and p is irreflexive.
 */
class DisjointRolesWithNominalsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "SubObjectPropertyOf(:p :r)|ObjectPropertyDomain(:r ObjectOneOf(:i2))|true",
        "SubObjectPropertyOf(ObjectPropertyChain(:p :p) :r)|ObjectPropertyDomain(:r ObjectOneOf(:i2))|true",
        "SubObjectPropertyOf(ObjectPropertyChain(:p :p) :r)|ObjectPropertyRange(:r ObjectOneOf(:i2))|true",
        "SubObjectPropertyOf(ObjectPropertyChain(:p :p) :r)|ObjectPropertyDomain(:r :D) SubClassOf(:D ObjectOneOf(:i2))|true",
        // two individuals: p(i2, i3) and p(i3, i2) are possible
        "SubObjectPropertyOf(:p :r)|ObjectPropertyDomain(:r ObjectOneOf(:i2 :i3))|false" })
    void shouldFindTheAsymmetry(String inclusion, String domain, boolean asymmetric)
        throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:f#>)", "Ontology(<urn:test>", "Declaration(ObjectProperty(:p))",
                "Declaration(ObjectProperty(:r))", "IrreflexiveObjectProperty(:p)", inclusion, domain,
                ")")));
        OWLDataFactory df = o.getOWLOntologyManager().getOWLDataFactory();
        assertEquals(asymmetric, new JFactFactory().createReasoner(o).isEntailed(
            df.getOWLAsymmetricObjectPropertyAxiom(df.getOWLObjectProperty(IRI.create("urn:f#p")))));
    }
}
