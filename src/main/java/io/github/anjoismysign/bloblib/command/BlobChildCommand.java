package io.github.anjoismysign.bloblib.command;

import java.util.Optional;

public class BlobChildCommand {
    private final String name;
    private final String[] args;
    private final int index;

    /**
     * Will construct a child command by passing
     * arguments and the index of the child command.
     * You need to be sure that the index is a valid
     * and contains a not null String.
     *
     * @param args  The arguments, provided inside onCommand() method.
     * @param index The index of the child command of the arguments.
     */
    public BlobChildCommand(String[] args, int index) {
        this.name = args[index];
        this.args = args;
        this.index = index;
    }

    /**
     * Will attempt to retrieve a child command.
     * If the child command does not exist, because arguments
     * length doesn't allow it, or because the child command
     * is not the same as inputted, it will return an empty
     * Optional. Otherwise, will provide the child command.
     *
     * @param childCommand The child command to retrieve.
     * @return The child command, or empty if it does not match.
     */
    public Optional<BlobChildCommand> isChildCommand(String childCommand) {
        int size = index + 1;
        if (args.length <= size)
            return Optional.empty();
        if (!args[size].equalsIgnoreCase(childCommand))
            return Optional.empty();
        return Optional.of(new BlobChildCommand(args, size));
    }
}
