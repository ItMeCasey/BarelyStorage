package com.itmecasey.barelystorage.menu;

import org.jetbrains.annotations.Nullable;

/** A menu besides the terminal that shows the crafting queue. */
public interface QueueShower {
    /** The queue as the server sent it, or null until it came. */
    @Nullable
    TerminalPackets.Queue queue();

    void show(TerminalPackets.Queue queue);
}
