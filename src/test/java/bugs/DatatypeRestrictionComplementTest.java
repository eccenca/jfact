package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLClassExpression;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLDataProperty;
import org.semanticweb.owlapi.model.OWLDataRange;
import org.semanticweb.owlapi.model.OWLDatatype;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.reasoner.InferenceType;
import org.semanticweb.owlapi.reasoner.OWLReasoner;
import org.semanticweb.owlapi.vocab.OWLFacet;

import uk.ac.manchester.cs.jfact.JFactFactory;

/**
 * The complement of a datatype restriction: not xsd:integer[>= 400] still contains the integers
 * below 400 (#27).
 */
class DatatypeRestrictionComplementTest {
    private static final String NS = "http://example.org/facet#";

    private final OWLOntologyManager m = OWLManager.createOWLOntologyManager();
    private final OWLDataFactory df = m.getOWLDataFactory();
    private final OWLDataProperty kcal = df.getOWLDataProperty(IRI.create(NS + "kcal"));
    private final OWLDatatype integer = df.getIntegerOWLDatatype();
    private final OWLDatatype decimal = df.getOWLDatatype(IRI.create("http://www.w3.org/2001/XMLSchema#decimal"));

    private OWLDataRange min(OWLDatatype d, int value) {
        return df.getOWLDatatypeRestriction(d, OWLFacet.MIN_INCLUSIVE, df.getOWLLiteral(value));
    }

    private OWLDataRange max(OWLDatatype d, int value) {
        return df.getOWLDatatypeRestriction(d, OWLFacet.MAX_INCLUSIVE, df.getOWLLiteral(value));
    }

    private OWLClassExpression some(OWLDataRange r) {
        return df.getOWLDataSomeValuesFrom(kcal, r);
    }

    /** kcal only (not r) */
    private OWLClassExpression onlyNot(OWLDataRange r) {
        return df.getOWLDataAllValuesFrom(kcal, df.getOWLDataComplementOf(r));
    }

    private OWLClassExpression value(int v) {
        return df.getOWLDataHasValue(kcal, df.getOWLLiteral(v));
    }

    private OWLClassExpression and(OWLClassExpression... operands) {
        return df.getOWLObjectIntersectionOf(operands);
    }

    private OWLReasoner reasoner() throws OWLOntologyCreationException {
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLDeclarationAxiom(kcal));
        return new JFactFactory().createReasoner(o);
    }

    @Test
    void shouldNotInferSubsumptionByAFacetRestriction() throws OWLOntologyCreationException {
        OWLClass c = df.getOWLClass(IRI.create(NS + "C"));
        OWLClass high = df.getOWLClass(IRI.create(NS + "High"));
        OWLOntology o = m.createOntology();
        m.addAxiom(o, df.getOWLSubClassOfAxiom(c, some(integer)));
        m.addAxiom(o, df.getOWLEquivalentClassesAxiom(high, some(min(integer, 400))));
        OWLReasoner r = new JFactFactory().createReasoner(o);
        assertFalse(r.isEntailed(df.getOWLSubClassOfAxiom(c, high)));
        assertTrue(r.isSatisfiable(and(c, df.getOWLObjectComplementOf(high))));
        r.precomputeInferences(InferenceType.CLASS_HIERARCHY);
        assertFalse(r.getSuperClasses(c, false).containsEntity(high));
    }

    @Test
    void shouldKeepTheValuesOutsideTheFacets() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner();
        assertTrue(r.isSatisfiable(and(some(integer), onlyNot(min(integer, 400)))));
        assertTrue(r.isSatisfiable(df.getOWLDataSomeValuesFrom(kcal,
            df.getOWLDataIntersectionOf(integer, df.getOWLDataComplementOf(min(integer, 400))))));
        assertTrue(r.isSatisfiable(and(value(100), onlyNot(min(integer, 400)))));
        assertTrue(r.isSatisfiable(and(some(min(integer, 400)), onlyNot(min(integer, 500)))));
    }

    @Test
    void shouldStillFindClashesWithNegatedRestrictions() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner();
        assertFalse(r.isSatisfiable(and(value(500), onlyNot(min(integer, 400)))));
        assertFalse(r.isSatisfiable(and(some(min(integer, 400)), onlyNot(min(integer, 400)))));
        assertFalse(r.isSatisfiable(and(some(min(integer, 400)), onlyNot(min(integer, 300)))));
        // a negation over a supertype also excludes the values of a subtype
        assertFalse(r.isSatisfiable(and(some(min(integer, 400)), onlyNot(min(decimal, 400)))));
        // plain negation of a datatype, as before
        assertFalse(r.isSatisfiable(and(some(integer), onlyNot(integer))));
    }

    @Test
    void shouldExcludeAllValuesOfAnEnumerationToClash() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner();
        OWLClassExpression oneOrTwo = df.getOWLDataSomeValuesFrom(kcal,
            df.getOWLDataOneOf(df.getOWLLiteral(1), df.getOWLLiteral(2)));
        assertTrue(r.isSatisfiable(and(oneOrTwo, onlyNot(min(integer, 2)))));
        assertFalse(r.isSatisfiable(and(oneOrTwo, onlyNot(min(integer, 1)))));
    }

    @Test
    void shouldOnlyCountIntegersForIntegerTypes() throws OWLOntologyCreationException {
        OWLReasoner r = reasoner();
        // [1, 3] without [2, ...) and without (..., 1] leaves (1, 2): no integer, but decimals
        OWLDataRange oneToThree = df.getOWLDatatypeRestriction(integer,
            df.getOWLFacetRestriction(OWLFacet.MIN_INCLUSIVE, df.getOWLLiteral(1)),
            df.getOWLFacetRestriction(OWLFacet.MAX_INCLUSIVE, df.getOWLLiteral(3)));
        assertFalse(r.isSatisfiable(
            and(some(oneToThree), onlyNot(min(integer, 2)), onlyNot(max(integer, 1)))));
        OWLDataRange oneToThreeDecimal = df.getOWLDatatypeRestriction(decimal,
            df.getOWLFacetRestriction(OWLFacet.MIN_INCLUSIVE, df.getOWLLiteral(1)),
            df.getOWLFacetRestriction(OWLFacet.MAX_INCLUSIVE, df.getOWLLiteral(3)));
        assertTrue(r.isSatisfiable(
            and(some(oneToThreeDecimal), onlyNot(min(decimal, 2)), onlyNot(max(decimal, 1)))));
    }
}
