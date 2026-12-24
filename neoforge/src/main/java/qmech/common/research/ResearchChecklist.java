package qmech.common.research;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * What one experiment run would do for a player's research, as the Quantum Analyzer and the Photoelectric Cell show it:
 * each result of the run's kind an open research needs, counted already, passed by this run, or still open with the
 * checks that say why. It uses the criteria's own {@link ExperimentCriterion#checks checks}, so it agrees with what a
 * Research Station counts. A run that passes two open results of one research counts toward the first only.
 *
 * @param open      in tree order
 * @param locked    research whose prerequisites the player hasn't completed yet, in tree order
 * @param completed how many of these research the player has completed
 */
public record ResearchChecklist(List<Entry> open, List<Locked> locked, int completed) {

    public ResearchChecklist {
        open = List.copyOf(open);
        locked = List.copyOf(locked);
    }

    public static ResearchChecklist of(Map<ResourceLocation, ResearchDefinition> definitions, ResearchProgress progress, ExperimentResult result) {
        List<Entry> open = new ArrayList<>();
        List<Locked> locked = new ArrayList<>();
        int completed = 0;
        for (ResourceLocation research : Research.inTreeOrder(definitions)) {
            ResearchDefinition definition = definitions.get(research);
            if (definition.criteria().stream().noneMatch(criterion -> criterion.type() == result.type())) {
                continue;
            }
            if (progress.isComplete(research)) {
                completed++;
            } else if (Research.isAvailable(progress, research, definition)) {
                open.add(entry(research, definition, progress.metCriteria(research), result));
            } else {
                locked.add(new Locked(research, definition.prerequisites().stream().filter(prerequisite -> !progress.isComplete(prerequisite)).toList()));
            }
        }
        return new ResearchChecklist(open, locked, completed);
    }

    private static Entry entry(ResourceLocation research, ResearchDefinition definition, Set<Integer> met, ExperimentResult result) {
        List<Row> rows = new ArrayList<>();
        for (int index = 0; index < definition.criteria().size(); index++) {
            ExperimentCriterion criterion = definition.criteria().get(index);
            if (criterion.type() != result.type()) {
                continue;
            }
            if (met.contains(index)) {
                rows.add(new Row(index, criterion, State.COUNTED, List.of()));
            } else {
                List<Check> checks = criterion.checks(result);
                rows.add(new Row(index, criterion, checks.stream().allMatch(Check::passed) ? State.PASSES : State.OPEN, checks));
            }
        }
        return new Entry(research, met.size(), definition.criteria().size(), rows);
    }

    /**
     * @param met    how many of its results are counted, of every kind
     * @param needed how many results it needs, of every kind
     * @param rows   its results of the run's kind, in the definition's order
     */
    public record Entry(ResourceLocation research, int met, int needed, List<Row> rows) {

        public Entry {
            rows = List.copyOf(rows);
        }
    }

    /** {@code checks} is empty once the result is counted. */
    public record Row(int index, ExperimentCriterion criterion, State state, List<Check> checks) {

        public Row {
            checks = List.copyOf(checks);
        }

        @Nullable
        public Check firstFailed() {
            return checks.stream().filter(check -> !check.passed()).findFirst().orElse(null);
        }

        /** From the first failed check: the setup comes before the samples, and the samples before the reading. */
        @Nullable
        public Diagnosis diagnosis() {
            Check failed = firstFailed();
            return failed != null ? failed.diagnosis() : null;
        }
    }

    public enum State {
        COUNTED,
        /** The run passes every check: recorded, it counts. */
        PASSES,
        OPEN
    }

    /** {@code missing} holds the prerequisites the player hasn't completed. */
    public record Locked(ResourceLocation research, List<ResourceLocation> missing) {

        public Locked {
            missing = List.copyOf(missing);
        }
    }
}
