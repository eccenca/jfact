package uk.ac.manchester.cs.jfact.kernel.todolist;

/* This file is part of the JFact DL reasoner
 Copyright 2026 eccenca GmbH
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import uk.ac.manchester.cs.jfact.kernel.ConceptWDep;
import uk.ac.manchester.cs.jfact.kernel.DlCompletionTree;
import uk.ac.manchester.cs.jfact.kernel.SaveStackRare;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/**
 * An entry for a node of a lower nominal level is put before the entries of higher levels, after
 * saving a restorer with a copy of the queue. The restorer kept the queue itself instead of a copy,
 * so restoring left the inserted entry in place and dropped an older one: the reasoner went on with
 * an entry of a branch it had left, whose clashes pointed to branching levels that no longer
 * existed, and the search didn't end.
 */
class QueueQueueRestoreTest {

    @Test
    void shouldRemoveAnEntryInsertedBeforeOthers() {
        SaveStackRare rare = new SaveStackRare();
        QueueQueue queue = new QueueQueue(rare);
        JFactReasonerConfiguration options = new JFactReasonerConfiguration();
        DlCompletionTree high = new DlCompletionTree(1, options);
        high.setNominalLevel(2);
        DlCompletionTree low = new DlCompletionTree(2, options);
        low.setNominalLevel(1);
        queue.add(high, new ConceptWDep(5));
        TODOListSaveState state = new TODOListSaveState();
        queue.save(state);
        int level = 1;
        rare.incLevel();
        // goes before the entry of the higher level
        queue.add(low, new ConceptWDep(7));
        rare.restore(level);
        queue.restore(state);
        ToDoEntry entry = queue.get();
        assertSame(high, entry.getNode());
        assertEquals(5, entry.getOffsetConcept());
        assertTrue(queue.isEmpty());
    }
}
