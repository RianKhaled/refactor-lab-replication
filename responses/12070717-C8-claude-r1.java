protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) {
        final List<String> tokens = new ArrayList<>();
        boolean eatTheRest = false;
        for (int i = 0; i < arguments.length; i++) {
            final String arg = arguments[i];
            if (arg != null) {
                eatTheRest = processArgument(options, arg, stopAtNonOption, tokens, eatTheRest);
                if (eatTheRest) {
                    i = addRemainingArguments(arguments, i, tokens);
                }
            }
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private boolean processArgument(final Options options, final String arg, final boolean stopAtNonOption, final List<String> tokens,
            final boolean eatTheRest) {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(arg)) {
            tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX);
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(arg)) {
            tokens.add(OptionFormatter.DEFAULT_OPT_PREFIX);
            return eatTheRest;
        }
        if (arg.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            return processOptionArgument(options, arg, stopAtNonOption, tokens, eatTheRest);
        }
        tokens.add(arg);
        return eatTheRest;
    }

    private boolean processOptionArgument(final Options options, final String arg, final boolean stopAtNonOption, final List<String> tokens,
            final boolean eatTheRest) {
        final String opt = Util.stripLeadingHyphens(arg);
        if (options.hasOption(opt)) {
            tokens.add(arg);
            return eatTheRest;
        }
        final int equalPos = DefaultParser.indexOfEqual(opt);
        if (equalPos != -1 && options.hasOption(opt.substring(0, equalPos))) {
            // the format is --foo=value or -foo=value
            tokens.add(arg.substring(0, arg.indexOf(Char.EQUAL))); // --foo
            tokens.add(arg.substring(arg.indexOf(Char.EQUAL) + 1)); // value
            return eatTheRest;
        }
        if (options.hasOption(arg.substring(0, 2))) {
            // the format is a special properties option (-Dproperty=value)
            tokens.add(arg.substring(0, 2)); // -D
            tokens.add(arg.substring(2)); // property=value
            return eatTheRest;
        }
        tokens.add(arg);
        return stopAtNonOption;
    }

    private int addRemainingArguments(final String[] arguments, final int index, final List<String> tokens) {
        int i = index;
        for (i++; i < arguments.length; i++) { // NOPMD
            tokens.add(arguments[i]);
        }
        return i;
    }