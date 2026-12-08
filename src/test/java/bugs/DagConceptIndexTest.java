package bugs;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static uk.ac.manchester.cs.jfact.helpers.Helper.BP_INVALID;

import org.junit.jupiter.api.Test;

import uk.ac.manchester.cs.jfact.datatypes.Datatype;
import uk.ac.manchester.cs.jfact.datatypes.DatatypeEntry;
import uk.ac.manchester.cs.jfact.datatypes.DatatypeFactory;
import uk.ac.manchester.cs.jfact.helpers.DLVertex;
import uk.ac.manchester.cs.jfact.kernel.DLDag;
import uk.ac.manchester.cs.jfact.kernel.DagTag;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/**
 * The DAG finds the vertex of a concept through an index instead of scanning the heap, and
 * removing a query only removes the query's entries from it: the DAG has a vertex per individual,
 * and every query (getTypes etc.) used to scan all of them, so asking for all individuals' types
 * was quadratic.
 */
class DagConceptIndexTest {

    private final DLDag dag = new DLDag(new JFactReasonerConfiguration());

    private int add(Datatype<?> type, boolean knownNew) {
        DLVertex v = new DLVertex(DagTag.DATATYPE, dag);
        v.setConcept(new DatatypeEntry(type));
        return dag.directAdd(v, knownNew);
    }

    @Test
    void shouldFindTheFirstVertexOfAConcept() {
        int string = add(DatatypeFactory.STRING, false);
        int bool = add(DatatypeFactory.BOOLEAN, false);
        assertEquals(string, dag.index(new DatatypeEntry(DatatypeFactory.STRING)));
        assertEquals(bool, dag.index(new DatatypeEntry(DatatypeFactory.BOOLEAN)));
        assertEquals(BP_INVALID, dag.index(new DatatypeEntry(DatatypeFactory.ANYURI)));
        // a vertex of a known concept is not added again, unless it is known to be new
        assertEquals(string, add(DatatypeFactory.STRING, false));
        int size = dag.size();
        assertEquals(size, add(DatatypeFactory.STRING, true));
        assertEquals(string, dag.index(new DatatypeEntry(DatatypeFactory.STRING)));
    }

    @Test
    void shouldForgetOnlyTheConceptsOfARemovedQuery() {
        int string = add(DatatypeFactory.STRING, false);
        dag.setFinalSize();
        int finalSize = dag.size();
        for (int round = 0; round < 3; round++) {
            assertEquals(string, add(DatatypeFactory.STRING, false));
            assertEquals(finalSize, add(DatatypeFactory.BOOLEAN, false));
            assertEquals(finalSize, dag.index(new DatatypeEntry(DatatypeFactory.BOOLEAN)));
            dag.removeQuery();
            assertEquals(finalSize, dag.size());
            assertEquals(string, dag.index(new DatatypeEntry(DatatypeFactory.STRING)));
            assertEquals(BP_INVALID, dag.index(new DatatypeEntry(DatatypeFactory.BOOLEAN)));
        }
    }

    @Test
    void shouldFindAReplacedVertex() {
        int string = add(DatatypeFactory.STRING, false);
        dag.replaceVertex(string, new DLVertex(DagTag.DATATYPE, dag),
            new DatatypeEntry(DatatypeFactory.BOOLEAN));
        assertEquals(BP_INVALID, dag.index(new DatatypeEntry(DatatypeFactory.STRING)));
        assertEquals(string, dag.index(new DatatypeEntry(DatatypeFactory.BOOLEAN)));
    }
}
