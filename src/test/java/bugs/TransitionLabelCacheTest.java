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
 * A transition of a role automaton cached the roles it applies to when they were first asked for,
 * and adding roles to it later (addIfNew) left the cache as it was: with R [= S and a transitive
 * sub-role of R, the automaton of S didn't apply to R-edges, so a universal restriction on S
 * wasn't propagated along them.
 */
class TransitionLabelCacheTest {

    private static final String HIERARCHY = String.join("\n", "SubObjectPropertyOf(:r :s)",
        "TransitiveObjectProperty(:p)", "SubObjectPropertyOf(:p :r)");

    private static OWLReasoner reasoner(String axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<urn:test#>)", "Ontology(<urn:test>", HIERARCHY, axioms, ")")));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldPropagateAlongEdgesOfASubRoleWithATransitiveSubRole()
        throws OWLOntologyCreationException {
        assertEquals(false, reasoner(String.join("\n", "ObjectPropertyAssertion(:r :i :j)",
            "ClassAssertion(:C :j)", "ClassAssertion(ObjectAllValuesFrom(:s ObjectComplementOf(:C)) :i)"))
                .isConsistent());
    }

    @Test
    void shouldFindTheReflexivityOfASuperRole() throws OWLOntologyCreationException {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        assertTrue(reasoner("ReflexiveObjectProperty(:r)").isEntailed(
            df.getOWLReflexiveObjectPropertyAxiom(df.getOWLObjectProperty(IRI.create("urn:test#s")))));
    }
}
