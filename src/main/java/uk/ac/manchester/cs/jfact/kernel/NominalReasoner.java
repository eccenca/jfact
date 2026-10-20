package uk.ac.manchester.cs.jfact.kernel;

/* This file is part of the JFact DL reasoner
 Copyright 2011-2013 by Ignazio Palmisano, Dmitry Tsarkov, University of Manchester
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static uk.ac.manchester.cs.jfact.kernel.ClassifiableEntry.resolveSynonym;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import conformance.Original;
import conformance.PortedFrom;
import uk.ac.manchester.cs.jfact.dep.DepSet;
import uk.ac.manchester.cs.jfact.helpers.Helper;
import uk.ac.manchester.cs.jfact.helpers.Pair;
import uk.ac.manchester.cs.jfact.helpers.Templates;
import uk.ac.manchester.cs.jfact.kernel.options.JFactReasonerConfiguration;

/** nominal reasoner */
@PortedFrom(file = "ReasonerNom.h", name = "NominalReasoner")
public class NominalReasoner extends DlSatTester {

    /** all nominals defined in TBox */
    @PortedFrom(file = "ReasonerNom.h", name = "Nominals")
    protected final List<Individual> nominals = new ArrayList<>();
    /** the level that a test restores: the barrier above the nominal cloud */
    @Original
    private int barrierLevel = 1;

    /**
     * @param tbox tbox
     * @param options Options
     */
    public NominalReasoner(TBox tbox, JFactReasonerConfiguration options) {
        super(tbox, options);
        tBox.individuals().filter(ClassifiableEntry::isNotSynonym).forEach(nominals::add);
    }

    /** there are nominals */
    @Override
    @PortedFrom(file = "ReasonerNom.h", name = "hasNominals")
    public boolean hasNominals() {
        return true;
    }

    /** internal nominal reasoning interface */
    /**
     * create cache entry for given singleton
     * 
     * @param p p
     */
    @PortedFrom(file = "ReasonerNom.h", name = "registerNominalCache")
    protected void registerNominalCache(Individual p) {
        dlHeap.setCache(p.getpName(), createModelCache(p.getNode().resolvePBlocker()));
    }

    /**
     * init single nominal node
     * 
     * @param nom nom
     * @return true if inconsistent
     */
    @PortedFrom(file = "ReasonerNom.h", name = "initNominalNode")
    protected boolean initNominalNode(Individual nom) {
        DlCompletionTree node = cGraph.getNewNode();
        node.setNominalLevel();
        // init nominal with associated node
        nom.setNode(node);
        // ABox is inconsistent
        return initNewNode(node, DepSet.create(), nom.getpName());
    }

    /**
     * use classification information for the nominal P
     * 
     * @param p p
     */
    @PortedFrom(file = "ReasonerNom.h", name = "updateClassifiedSingleton")
    protected void updateClassifiedSingleton(Individual p) {
        registerNominalCache(p);
        if (p.getNode().isPBlocked()) {
            // BP of the individual P is merged to
            int bp =
                p.getNode().getBlocker().label().getSimpleConcepts().iterator().next().getConcept();
            Individual blocker = (Individual) dlHeap.get(bp).getConcept();
            assert blocker.getNode().equals(p.getNode().getBlocker());
            tBox.addSameIndividuals(p, new Pair(blocker, p.getNode().getPurgeDep().isEmpty()));
        }
    }

    /** prerpare Nominal Reasoner to a new job */
    @Override
    @PortedFrom(file = "ReasonerNom.h", name = "prepareReasoner")
    protected void prepareReasoner() {
        options.getLog().print("\nInitNominalReasoner:");
        restore(barrierLevel);
        // check whether branching op is not a barrier...
        if (!(bContext instanceof BCBarrier)) {
            // replace it with a barrier
            stack.pop();
            createBCBarrier();
        }
        // save the barrier (also remember the entry to be produced)
        save();
        // clear last session information
        resetSessionFlags();
    }

    /** @return check whether ontology with nominals is consistent */
    @PortedFrom(file = "ReasonerNom.h", name = "consistentNominalCloud")
    public boolean consistentNominalCloud() {
        options.getLog().print("\n\nChecking consistency of an ontology with individuals:\n");
        boolean result;
        // reserve the root for the forthcoming reasoning
        if (initNewNode(cGraph.getRoot(), DepSet.create(), Helper.BP_TOP) || initNominalCloud()) {
            // clash during initialisation
            options.getLog().print("\ninit done\n");
            result = false;
        } else {
            // perform a normal reasoning
            options.getLog().print("\nrunning sat...");
            result = runSat();
            options.getLog().print(" done: ");
            options.getLog().print(result);
            options.getLog().print("\n");
        }
        if (result && noBranchingOps()) {
            // all nominal cloud is classified w/o branching -- make a barrier
            options.getLog().print("InitNominalReasoner[");
            curNode = null;
            createBCBarrier();
            save();
            // the barrier doesn't introduce branching itself
            nonDetShift = 1;
            options.getLog().print("]");
        } else if (result && canKeepCloudChoices()) {
            keepCloudChoices();
        }
        options.getLog().printTemplate(Templates.CONSISTENT_NOMINAL,
            result ? "consistent" : "INCONSISTENT");
        if (!result) {
            return false;
        }
        // ABox is consistent . create cache for every nominal in KB
        nominals.forEach(this::updateClassifiedSingleton);
        return true;
    }

    @PortedFrom(file = "ReasonerNom.h", name = "initNominalCloud")
    private boolean initNominalCloud() {
        if (nominals.stream().anyMatch(this::initNominalNode)) {
            return true;
        }
        if (tBox.getRelatedI().stream().anyMatch(this::initRelatedNominals)) {
            return true;
        }
        if (tBox.getDifferent().isEmpty()) {
            return false;
        }
        DepSet dummy = DepSet.create();
        for (List<Individual> r : tBox.getDifferent()) {
            cGraph.initIR();
            if (r.stream().anyMatch(p -> cGraph.setCurIR(resolveSynonym(p).getNode(), dummy))) {
                return true;
            }
            cGraph.finiIR();
        }
        return false;
    }

    @PortedFrom(file = "ReasonerNom.h", name = "initRelatedNominals")
    private boolean initRelatedNominals(Related rel) {
        DlCompletionTree from = resolveSynonym(rel.getA()).getNode();
        DlCompletionTree to = resolveSynonym(rel.getB()).getNode();
        Role r = resolveSynonym(rel.getRole());
        DepSet dep = DepSet.create();
        if (r.isDisjoint() && checkDisjointRoleClash(from, to, r, dep)) {
            return true;
        }
        DlCompletionTreeArc pA = cGraph.addRoleLabel(from, to, false, r, dep);
        return setupEdge(pA, dep, 0);
    }

    /**
     * Tests start from the model of the nominal cloud, behind a barrier. If the cloud made choices
     * (e.g. for a disjunction at every individual), a test used to start from the cloud without
     * them and make them again, for every individual: with n individuals, realisation took n
     * tests of O(n) each. A test now keeps the choices. If it finds a model, that's a model of
     * the KB with the test concept. If a clash depends on one of the cloud's choices, the
     * barrier would prevent backtracking to it, so the test is repeated, and all later tests
     * run, as before: from the cloud's state before its first choice.
     * Needs backjumping, which tells the levels a clash depends on, and nodes saved at the current
     * level, so that restoring the barrier undoes the test.
     * 
     * @return true if the cloud's choices can be kept
     */
    @Original
    private boolean canKeepCloudChoices() {
        return options.getuseBackjumping() && !options.isImproveSaveRestoreDepset();
    }

    /** put a barrier above the choices of the nominal cloud, and make tests start from it */
    @Original
    private void keepCloudChoices() {
        options.getLog().print("InitNominalReasoner[");
        curNode = null;
        int level = getBranchingLevel();
        createBCBarrier();
        save();
        barrierLevel = level;
        // the levels up to the barrier are the cloud's
        nonDetShift = level;
        cloudChoiceLevel = level;
        options.getLog().print("]");
    }

    @Override
    @Original
    protected boolean retryOnCloudConflict(BooleanSupplier test) {
        cloudConflict = false;
        boolean unsat = test.getAsBoolean();
        if (!cloudConflict) {
            return unsat;
        }
        // The clash depends on a choice of the nominal cloud. From now on, tests start from the
        // cloud's state before its first choice, as without this cache; tests above the barrier
        // left that state unchanged. Building the cloud again would not give the same state: it
        // would use the caches made since, and the time a test takes can depend a lot on the
        // order in which the cloud was built.
        cloudConflict = false;
        barrierLevel = 1;
        nonDetShift = 0;
        cloudChoiceLevel = 0;
        return test.getAsBoolean();
    }

    /** create BC for the barrier */
    @PortedFrom(file = "Reasoner.h", name = "createBCBarrier")
    private void createBCBarrier() {
        bContext = stack.pushBarrier();
    }

    /** @return true if unsatisfiable */
    @PortedFrom(file = "ConjunctiveQueryFolding.cpp", name = "checkExtraCond")
    public boolean checkExtraCond() {
        return retryOnCloudConflict(this::checkExtraCondOnce);
    }

    @Original
    private boolean checkExtraCondOnce() {
        prepareReasoner();
        DepSet dummy = DepSet.create();
        for (int i = 0; i < tBox.getIV().size(); i++) {
            if (addToDoEntry(tBox.getIV().get(i).getNode(),
                tBox.getConceptsForQueryAnswering().get(i), dummy, "QA")) {
                // conservatively: the clash set isn't known here
                cloudConflict |= cloudChoiceLevel > 0;
                return true;
            }
        }
        return !checkSatisfiability();
    }
}
