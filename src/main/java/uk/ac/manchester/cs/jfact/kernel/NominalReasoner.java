package uk.ac.manchester.cs.jfact.kernel;

/* This file is part of the JFact DL reasoner
 Copyright 2011-2013 by Ignazio Palmisano, Dmitry Tsarkov, University of Manchester
 This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation; either version 2.1 of the License, or (at your option) any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301 USA*/
import static uk.ac.manchester.cs.jfact.kernel.ClassifiableEntry.resolveSynonym;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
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
    /** true if tests can start from the cloud with its choices, which a fallback undoes */
    @Original
    private boolean cloudChoicesMade;
    /** the number of tests that still start from the cloud before its choices, after a fallback */
    @Original
    private int testsFromScratch;
    /** the number of tests from scratch after the next fallback */
    @Original
    private int nextTestsFromScratch = 1;
    /** true if the nominal cloud was built without choices: the barrier is above a whole model */
    @Original
    private boolean cloudWithoutChoices;
    /** counts the models of the cloud that tests start from; changes when its choices are made again */
    @Original
    private int cloudModelGeneration;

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
        dlHeap.setCache(p.getpName(), createModelCacheOfMerged(p.getNode()));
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
            // the node P is merged to, at the end of a chain of merges: e.g. i8 merged into i7,
            // which is merged into i2. With the direct blocker only, i8 counted as merged into
            // i7, and was never tested for being the same as i2. The merge is deterministic only
            // if every merge on the way is.
            DlCompletionTree node = p.getNode();
            boolean deterministic = true;
            while (node.isPBlocked()) {
                deterministic &= node.getPurgeDep().isEmpty();
                node = node.getBlocker();
            }
            // BP of the individual P is merged to
            int bp = node.label().getSimpleConcepts().iterator().next().getConcept();
            Individual blocker = (Individual) dlHeap.get(bp).getConcept();
            assert blocker.getNode().equals(node);
            tBox.addSameIndividuals(p, new Pair(blocker, deterministic));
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
            cloudWithoutChoices = true;
            options.getLog().print("]");
        } else if (result && canKeepCloudChoices() && !isRootMerged()) {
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
     * barrier would prevent backtracking to it, so the test is repeated, as before, from the
     * cloud's state before its first choice, and so are a few next tests before the cloud makes
     * its choices again (see retryOnCloudConflict). The choices aren't kept if the root, which
     * tests put their concepts on, was merged into another node.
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
        // a barrier of its own: the shared one may be at level 1 already, keeping the entry that
        // the cloud's first choice was made for, which making the choices again needs
        bContext = stack.pushOwnBarrier();
        save();
        barrierLevel = level;
        cloudChoicesMade = true;
        cloudModelGeneration++;
        // the levels up to the barrier are the cloud's
        nonDetShift = level;
        cloudChoiceLevel = level;
        options.getLog().print("]");
    }

    @Override
    @Original
    protected boolean retryOnCloudConflict(BooleanSupplier test) {
        if (cloudChoicesMade && cloudChoiceLevel == 0) {
            if (testsFromScratch > 0) {
                testsFromScratch--;
            } else {
                makeCloudChoicesAgain();
            }
        }
        cloudConflict = false;
        boolean unsat = test.getAsBoolean();
        if (!cloudConflict) {
            if (cloudChoiceLevel > 0) {
                nextTestsFromScratch = 1;
            }
            return unsat;
        }
        // The clash depends on a choice of the nominal cloud. The test is repeated from the
        // cloud's state before its first choice, as without the kept choices; tests above the
        // barrier left that state unchanged. So are the next tests, 1, 2, 4... up to 1024 of them
        // after fallbacks in a row, before the cloud makes its choices again.
        cloudConflict = false;
        barrierLevel = 1;
        nonDetShift = 0;
        cloudChoiceLevel = 0;
        testsFromScratch = nextTestsFromScratch;
        nextTestsFromScratch = Math.min(2 * nextTestsFromScratch, 1024);
        return test.getAsBoolean();
    }

    /**
     * Makes the choices of the nominal cloud again, from its state before the first choice, and
     * keeps them for the next tests. This doesn't necessarily give the same choices as the first
     * time: the reasoner uses the caches made since.
     */
    @Original
    private void makeCloudChoicesAgain() {
        // the barrier at level 1, put there by the test that fell back; it keeps the entry that
        // the first choice was made for, which runSat processes first
        prepareReasoner();
        if (runSat() && !isRootMerged()) {
            keepCloudChoices();
        } else {
            // tests keep starting from before the choices, as without them
            cloudChoicesMade = false;
        }
    }

    /**
     * Restores the completion graph to the model of the nominal cloud that tests start from, so
     * that facts about the individuals can be read off it, e.g. the edges between their nodes. In a
     * fallback, when tests start from the cloud before its choices, the choices are made again.
     * Facts that depend on no choice hold in every model.
     * 
     * @return the generation of the model, which changes when the cloud's choices are made again;
     *         -1 if the graph isn't a whole model of the cloud
     */
    @Original
    public int restoreCloudModel() {
        if (cloudWithoutChoices) {
            prepareReasoner();
            return cloudModelGeneration;
        }
        if (!cloudChoicesMade) {
            return -1;
        }
        if (cloudChoiceLevel == 0) {
            makeCloudChoicesAgain();
            if (!cloudChoicesMade) {
                return -1;
            }
            testsFromScratch = 0;
        }
        // as for a test: back to the barrier, which is saved again
        prepareReasoner();
        return cloudModelGeneration;
    }

    /** @return the nodes of the completion graph, after restoreCloudModel those of the model of the cloud */
    @Original
    public Stream<DlCompletionTree> cloudNodes() {
        return cGraph.nodes();
    }

    /**
     * @return true if the root, which a test puts its concepts on, was merged into another node:
     *         the test's concepts would then not depend on the merge, which may be a choice of
     *         the cloud
     */
    @Original
    private boolean isRootMerged() {
        return cGraph.getRoot().getId() != 0;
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
