protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) {
        final List<String> tokens = new ArrayList<>();
        for (int i = 0; i < arguments.length; i++) {
            final String arg = arguments[i];
            if (arg != null && flattenArgument(options, arg, stopAtNonOption, tokens)) {
                for (int j = i + 1; j < arguments.length; j++) {
                    tokens.add(arguments[j]);
                }
                break;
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
        if (arg.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) && !options.hasOption(Util.stripLeadingHyphens(arg))) {
            if (splitOption(options, arg, tokens)) {
                return false;
            }
            tokens.add(arg);
            return stopAtNonOption;
        }
        tokens.add(arg);
        return false;
    }

    private boolean splitOption(final Options options, final String arg, final List<String> tokens) {
        final String opt = Util.stripLeadingHyphens(arg);
        final int equalPos = DefaultParser.indexOfEqual(opt);
        if (equalPos != -1 && options.hasOption(opt.substring(0, equalPos))) {
            final int separator = arg.indexOf(Char.EQUAL);
            tokens.add(arg.substring(0, separator));
            tokens.add(arg.substring(separator + 1));
            return true;
        }
        final String prefix = arg.substring(0, 2);
        if (options.hasOption(prefix)) {
            tokens.add(prefix);
            tokens.add(arg.substring(2));
            return true;
        }
        return false;
    }