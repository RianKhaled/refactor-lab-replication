protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) {
        final List<String> tokens = new ArrayList<>();
        for (int i = 0; i < arguments.length; i++) {
            final String arg = arguments[i];
            if (arg != null && appendArgument(options, arg, stopAtNonOption, tokens)) {
                for (int j = i + 1; j < arguments.length; j++) {
                    tokens.add(arguments[j]);
                }
                break;
            }
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private boolean appendArgument(final Options options, final String arg, final boolean stopAtNonOption,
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
            return appendOption(options, arg, stopAtNonOption, tokens);
        }
        tokens.add(arg);
        return false;
    }

    private boolean appendOption(final Options options, final String arg, final boolean stopAtNonOption,
            final List<String> tokens) {
        final String opt = Util.stripLeadingHyphens(arg);
        if (options.hasOption(opt)) {
            tokens.add(arg);
            return false;
        }
        final int equalPos = DefaultParser.indexOfEqual(opt);
        if (equalPos != -1 && options.hasOption(opt.substring(0, equalPos))) {
            final int separator = arg.indexOf(Char.EQUAL);
            tokens.add(arg.substring(0, separator));
            tokens.add(arg.substring(separator + 1));
            return false;
        }
        final String shortOption = arg.substring(0, 2);
        if (options.hasOption(shortOption)) {
            tokens.add(shortOption);
            tokens.add(arg.substring(2));
            return false;
        }
        tokens.add(arg);
        return stopAtNonOption;
    }