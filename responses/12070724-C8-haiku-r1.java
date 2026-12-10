@Override
    protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) {
        final List<String> tokens = new ArrayList<>();
        boolean eatTheRest = false;
        for (int i = 0; i < arguments.length; i++) {
            final String arg = arguments[i];
            if (arg != null) {
                if (flattenArgument(options, arg, stopAtNonOption, tokens)) {
                    eatTheRest = true;
                }
                if (eatTheRest) {
                    addRemainingArguments(arguments, i + 1, tokens);
                    break;
                }
            }
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private boolean flattenArgument(final Options options, final String arg, final boolean stopAtNonOption,
            final List<String> tokens) {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(arg)) {
            tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX);
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(arg)) {
            tokens.add(OptionFormatter.DEFAULT_OPT_PREFIX);
            return false;
        }
        if (arg.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            return flattenOptionArgument(options, arg, stopAtNonOption, tokens);
        }
        tokens.add(arg);
        return false;
    }

    private boolean flattenOptionArgument(final Options options, final String arg, final boolean stopAtNonOption,
            final List<String> tokens) {
        final String opt = Util.stripLeadingHyphens(arg);
        if (options.hasOption(opt)) {
            tokens.add(arg);
            return false;
        }
        final int equalPos = DefaultParser.indexOfEqual(opt);
        if (equalPos != -1 && options.hasOption(opt.substring(0, equalPos))) {
            tokens.add(arg.substring(0, arg.indexOf(Char.EQUAL)));
            tokens.add(arg.substring(arg.indexOf(Char.EQUAL) + 1));
            return false;
        }
        if (options.hasOption(arg.substring(0, 2))) {
            tokens.add(arg.substring(0, 2));
            tokens.add(arg.substring(2));
            return false;
        }
        tokens.add(arg);
        return stopAtNonOption;
    }

    private void addRemainingArguments(final String[] arguments, final int from, final List<String> tokens) {
        for (int i = from; i < arguments.length; i++) {
            tokens.add(arguments[i]);
        }
    }