package com.itmecasey.barelystorage.menu;

import com.itmecasey.barelystorage.CraftPlan;
import com.itmecasey.barelystorage.CraftScheduler;
import com.itmecasey.barelystorage.Hardware;
import com.itmecasey.barelystorage.ItemKey;
import com.itmecasey.barelystorage.Keys;
import com.itmecasey.barelystorage.StorageNetwork;
import com.itmecasey.barelystorage.block.RackBlockEntity;
import com.itmecasey.barelystorage.menu.TerminalPackets.Status;
import com.itmecasey.barelystorage.menu.TerminalPackets.Tone;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Puts the crafting queue into words for a terminal. */
final class QueueView {
    private QueueView() {
    }

    static TerminalPackets.Queue of(int menu, StorageNetwork net, int watched) {
        RackBlockEntity lead = net.leader();
        Hardware hardware = net.hardware();
        List<TerminalPackets.Job> jobs = new ArrayList<>();
        List<TerminalPackets.Step> steps = new ArrayList<>();
        int threads = 0;
        int ram = 0;
        if (lead != null) {
            CraftScheduler scheduler = lead.scheduler();
            CraftScheduler.Job head = scheduler.head();
            CraftScheduler.Job looked = null;
            for (CraftScheduler.Job job : scheduler.jobs()) {
                looked = job.id == watched || looked == null ? job : looked;
                threads += (int) job.steps.stream().filter(s -> s.active > 0).count();
                jobs.add(new TerminalPackets.Job(job.id, Keys.stack(job.target, 1, net.registries()), job.amount, job.made(), job.runsDone(), job.runs(), job.paused,
                        status(net, job, hardware)));
            }
            ram = head != null && head.state == CraftScheduler.State.RUNNING ? head.plan.ram : 0;
            if (looked != null) {
                watched = looked.id;
                int top = looked.steps.stream().mapToInt(s -> s.height).max().orElse(0);
                for (int i = looked.steps.size() - 1; i >= 0; i--) {
                    CraftScheduler.StepState step = looked.steps.get(i);
                    ItemKey makes = step.pattern.outputs().getFirst().key();
                    steps.add(new TerminalPackets.Step(top - step.height, Keys.stack(makes, 1, net.registries()), status(net, looked, step)));
                }
            }
        }
        return new TerminalPackets.Queue(menu, threads, hardware.threads(), ram, hardware.ram(), jobs, watched, steps);
    }

    /** Why a plan does not fit the racks; empty when it does. */
    static Component problem(CraftPlan plan, Hardware hardware) {
        return switch (plan.error) {
            case NONE -> Component.empty();
            case NO_PATTERN -> text("no_pattern");
            case MISSING -> text("missing");
            case CYCLE -> text("loop");
            case NO_CORE -> text("no_core");
            case THREAD_EXHAUSTION -> plan.parallelism > hardware.threads() ? text("threads", plan.parallelism, hardware.threads()) : text("depth", plan.depth, hardware.maxDepth());
            case OUT_OF_MEMORY -> text("ram", plan.ram, hardware.ram());
        };
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui.barelystorage.job." + key, values);
    }

    private static Status status(StorageNetwork net, CraftScheduler.Job job, Hardware hardware) {
        if (job.paused) {
            return new Status(text("paused"), Tone.QUIET);
        }
        if (job.state == CraftScheduler.State.HALTED) {
            return new Status(problem(job.plan, hardware), Tone.BAD);
        }
        if (job.state != CraftScheduler.State.RUNNING) {
            return new Status(text("waiting"), Tone.QUIET);
        }
        Status stuck = null;
        for (CraftScheduler.StepState step : job.steps) {
            if (step.done()) {
                continue;
            }
            Status status = status(net, job, step);
            if (status.tone() == Tone.PLAIN) {
                return status;
            }
            if (stuck == null || status.tone().ordinal() > stuck.tone().ordinal()) {
                stuck = status;
            }
        }
        return stuck == null ? new Status(text("done"), Tone.GOOD) : stuck;
    }

    private static Status status(StorageNetwork net, CraftScheduler.Job job, CraftScheduler.StepState step) {
        if (step.done()) {
            return new Status(text("done"), Tone.GOOD);
        }
        if (step.active > 0) {
            return new Status(net.worker(step.pattern), Tone.PLAIN);
        }
        for (int needed : step.deps) {
            if (!job.steps.get(needed).done()) {
                return new Status(text("waiting"), Tone.QUIET);
            }
        }
        return net.obstacle(step.pattern);
    }
}
