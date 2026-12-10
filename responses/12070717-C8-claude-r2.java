protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) {
        final List<String> tokens = new ArrayList<>();
        boolean eatTheRest = false;
        for (int i = 0; i < arguments.length; i++) {
            final String arg = arguments[i];
            if (arg != null) {
                if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(arg)) {
                    eatTheRest = true;
                    tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX);
                } else if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(arg)) {
                    tokens.add(OptionFormatter.DEFAULT_OPT_PREFIX);
                } else if (arg.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
                    eatTheRest = flattenOptionArgument(options, arg, stopAtNonOption, eatTheRest, tokens);
                } else {
                    tokens.add(arg);
                }
                if (eatTheRest) {
                    i = addRemainingArguments(arguments, i + 1, tokens) - 1;
                }
            }
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private boolean flattenOptionArgument(final Options options, final String arg, final boolean stopAtNonOption, final boolean eatTheRest,
            final List<String> tokens) {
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

    private int addRemainingArguments(final String[] arguments, final int start, final List<String> tokens) {
        int i = start;
        for (; i < arguments.length; i++) { // NOPMD
            tokens.add(arguments[i]);
        }
        return i;
    }