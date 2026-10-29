package bugs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * Of two disjoint roles R and S, R was disjoint with S and the sub-roles of S, but the sub-roles
 * of R weren't disjoint with S or its sub-roles: with R [= T and T asymmetric (disjoint with its
 * inverse), R was neither asymmetric nor irreflexive.
 */
class DisjointSubRolesTest {

    private static final String NS = "urn:test#";

    private static OWLReasoner reasoner(String... axioms) throws OWLOntologyCreationException {
        OWLOntology o = OWLManager.createOWLOntologyManager()
            .loadOntologyFromOntologyDocument(new StringDocumentSource(String.join("\n",
                "Prefix(:=<" + NS + ">)", "Ontology(<urn:test>", String.join("\n", axioms), ")")));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldMakeSubRolesOfAnAsymmetricRoleAsymmetric() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner("SubObjectPropertyOf(:r :t)", "AsymmetricObjectProperty(:t)",
            "Declaration(ObjectProperty(:u))");
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLObjectProperty sub = df.getOWLObjectProperty(IRI.create(NS + "r"));
        OWLObjectProperty other = df.getOWLObjectProperty(IRI.create(NS + "u"));
        assertTrue(r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(sub)));
        assertTrue(r.isEntailed(df.getOWLIrreflexiveObjectPropertyAxiom(sub)));
        assertFalse(r.isEntailed(df.getOWLAsymmetricObjectPropertyAxiom(other)));
    }

    @Test
    void shouldMakeSubRolesOfDisjointRolesDisjoint() throws OWLOntologyCreationException {
        OWLDataFactory df = OWLManager.getOWLDataFactory();
        OWLReasoner r = reasoner("DisjointObjectProperties(:a :b)", "SubObjectPropertyOf(:c :a)",
            "SubObjectPropertyOf(:d :b)");
        assertTrue(r.isEntailed(df.getOWLDisjointObjectPropertiesAxiom(
            df.getOWLObjectProperty(IRI.create(NS + "c")), df.getOWLObjectProperty(IRI.create(NS + "d")))));
        assertEquals(false, reasoner("DisjointObjectProperties(:a :b)", "SubObjectPropertyOf(:c :a)",
            "SubObjectPropertyOf(:d :b)", "ObjectPropertyAssertion(:c :i :j)",
            "ObjectPropertyAssertion(:d :i :j)").isConsistent());
    }
}
