package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Absorption turns {@code owl:Thing SubClassOf ObjectMaxCardinality(1 S)} into the domain
 * {@code <= 1 S}, which makes S functional, but only after the functionality of the roles was
 * passed to their sub-roles: a sub-role R of S wasn't functional, and two R-successors weren't
 * merged.
 */
class AbsorbedFunctionalityTest {

    private static OWLReasoner reasoner(String... axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Prefix(owl:=<http://www.w3.org/2002/07/owl#>)",
                "Ontology(<urn:test>", "SubObjectPropertyOf(:r :s)",
                "SubClassOf(owl:Thing ObjectMaxCardinality(1 :s))", String.join("\n", axioms), ")")));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldMakeSubRolesOfAnAbsorbedFunctionalRoleFunctional() throws OWLOntologyCreationException {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertTrue(reasoner().isEntailed(
            df.getOWLFunctionalObjectPropertyAxiom(df.getOWLObjectProperty(IRI.create("urn:test#r")))));
        assertEquals(false, reasoner("ClassAssertion(ObjectIntersectionOf(ObjectSomeValuesFrom(:r :C) "
            + "ObjectSomeValuesFrom(:r ObjectComplementOf(:C))) :i)").isConsistent());
    }
}
