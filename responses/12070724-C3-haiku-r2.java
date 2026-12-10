public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        resetOptionValues(options);
        setOptions(options);
        cmd = CommandLine.builder().get();
        final List<String> tokenList = flattenTokens(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption);
        final ListIterator<String> iterator = tokenList.listIterator();
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null && processFlattenedToken(token, iterator, stopAtNonOption)) {
                addRemainingArguments(iterator);
            }
        }
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }

    private static void resetOptionValues(final Options options) {
        options.helpOptions().forEach(Option::clearValues);
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
    }

    private List<String> flattenTokens(final Options options, final String[] arguments, final boolean stopAtNonOption) throws ParseException {
        return Arrays.asList(flatten(options, arguments, stopAtNonOption));
    }

    private boolean processFlattenedToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            if (stopAtNonOption) {
                return true;
            }
            cmd.addArg(token);
            return false;
        }
        if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            return processOptionToken(token, iterator, stopAtNonOption);
        }
        cmd.addArg(token);
        return stopAtNonOption;
    }

    private boolean processOptionToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        if (stopAtNonOption && !getOptions().hasOption(token)) {
            cmd.addArg(token);
            return true;
        }
        processOption(token, iterator);
        return false;
    }

    private void addRemainingArguments(final ListIterator<String> iterator) {
        iterator.forEachRemaining(str -> {
            if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
                cmd.addArg(str);
            }
        });
    }